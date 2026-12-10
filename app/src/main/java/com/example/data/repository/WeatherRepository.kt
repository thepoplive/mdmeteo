package com.example.data.repository

import com.example.data.remote.OpenMeteoClient
import com.example.data.remote.OpenMeteoForecastResponse
import com.example.model.AppLanguage
import com.example.model.CitySearchResult
import com.example.model.DailyPoint
import com.example.model.HourlyPoint
import com.example.model.WeatherData
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

class WeatherRepository {
    private val cache = ConcurrentHashMap<String, WeatherData>()

    private fun cacheKey(lat: Double, lon: Double): String {
        val latRounded = kotlin.math.round(lat * 100) / 100.0
        val lonRounded = kotlin.math.round(lon * 100) / 100.0
        return "${latRounded}_${lonRounded}"
    }

    suspend fun getWeather(
        cityName: String,
        regionLabel: String,
        latitude: Double,
        longitude: Double,
        forceRefresh: Boolean = false,
    ): Result<WeatherData> = withContext(Dispatchers.IO) {
        val key = cacheKey(latitude, longitude)
        val cached = cache[key]
        if (!forceRefresh && cached != null && System.currentTimeMillis() - cached.fetchedAtMillis < 10 * 60 * 1000L) {
            return@withContext Result.success(
                cached.copy(cityName = cityName, regionLabel = regionLabel)
            )
        }
        return@withContext try {
            val response = OpenMeteoClient.forecastApi.getForecast(
                latitude = latitude,
                longitude = longitude,
            )
            val data = mapResponseToDomain(cityName, regionLabel, response)
            cache[key] = data
            Result.success(data)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (cached != null) {
                Result.success(cached.copy(cityName = cityName, regionLabel = regionLabel))
            } else {
                Result.failure(e)
            }
        }
    }

    suspend fun searchCities(query: String, language: AppLanguage): Result<List<CitySearchResult>> =
        withContext(Dispatchers.IO) {
            val trimmed = query.trim()
            if (trimmed.length < 2) return@withContext Result.success(emptyList())
            return@withContext try {
                val langCode = if (language == AppLanguage.RU) "ru" else "en"
                val response = OpenMeteoClient.geocodingApi.searchCities(
                    query = trimmed,
                    language = langCode,
                )
                val items = response.results.orEmpty().map { dto ->
                    CitySearchResult(
                        id = dto.id,
                        name = dto.name,
                        country = dto.country.orEmpty(),
                        admin1 = dto.admin1.orEmpty(),
                        latitude = dto.latitude,
                        longitude = dto.longitude,
                        countryCode = dto.countryCode.orEmpty(),
                    )
                }
                Result.success(items)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    private fun mapResponseToDomain(
        cityName: String,
        regionLabel: String,
        resp: OpenMeteoForecastResponse,
    ): WeatherData {
        val current = resp.current
        val hourlyDto = resp.hourly
        val dailyDto = resp.daily

        val currentTimePrefix = current?.time?.take(13) ?: ""
        val hourlyList = mutableListOf<HourlyPoint>()
        if (hourlyDto != null) {
            val count = minOf(hourlyDto.time.size, hourlyDto.temperature2m.size, hourlyDto.weatherCode.size)
            val startIdx = if (currentTimePrefix.isNotEmpty()) {
                hourlyDto.time.indexOfFirst { it.startsWith(currentTimePrefix) }.coerceAtLeast(0)
            } else 0
            val endIdx = minOf(startIdx + 24, count)
            for (i in startIdx until endIdx) {
                hourlyList += HourlyPoint(
                    timeIso = hourlyDto.time[i],
                    temperatureC = hourlyDto.temperature2m[i],
                    weatherCode = hourlyDto.weatherCode[i],
                    precipitationProbability = hourlyDto.precipitationProbability.getOrNull(i) ?: 0,
                    isDay = (hourlyDto.isDay.getOrNull(i) ?: 1) == 1,
                )
            }
        }

        val dailyList = mutableListOf<DailyPoint>()
        if (dailyDto != null) {
            val count = minOf(
                dailyDto.time.size,
                dailyDto.weatherCode.size,
                dailyDto.temperature2mMax.size,
                dailyDto.temperature2mMin.size,
            )
            for (i in 0 until count) {
                dailyList += DailyPoint(
                    dateIso = dailyDto.time[i],
                    weatherCode = dailyDto.weatherCode[i],
                    tempMaxC = dailyDto.temperature2mMax[i],
                    tempMinC = dailyDto.temperature2mMin[i],
                    sunriseIso = dailyDto.sunrise.getOrNull(i).orEmpty(),
                    sunsetIso = dailyDto.sunset.getOrNull(i).orEmpty(),
                    uvIndexMax = dailyDto.uvIndexMax.getOrNull(i) ?: 0.0,
                    precipitationProbMax = dailyDto.precipitationProbabilityMax.getOrNull(i) ?: 0,
                    windSpeedMaxMs = dailyDto.windSpeed10mMax.getOrNull(i) ?: 0.0,
                )
            }
        }

        val today = dailyList.firstOrNull()
        return WeatherData(
            cityName = cityName,
            regionLabel = regionLabel,
            latitude = resp.latitude,
            longitude = resp.longitude,
            temperatureC = current?.temperature2m ?: hourlyList.firstOrNull()?.temperatureC ?: 0.0,
            apparentTemperatureC = current?.apparentTemperature ?: current?.temperature2m ?: 0.0,
            humidityPercent = current?.relativeHumidity2m ?: 0,
            precipitationMm = current?.precipitation ?: 0.0,
            weatherCode = current?.weatherCode ?: 0,
            isDay = (current?.isDay ?: 1) == 1,
            cloudCoverPercent = current?.cloudCover ?: 0,
            pressureHpa = current?.surfacePressure ?: 1013.0,
            windSpeedMs = current?.windSpeed10m ?: 0.0,
            windDirectionDeg = current?.windDirection10m ?: 0,
            todayMinC = today?.tempMinC ?: current?.temperature2m ?: 0.0,
            todayMaxC = today?.tempMaxC ?: current?.temperature2m ?: 0.0,
            uvIndexMax = today?.uvIndexMax ?: 0.0,
            sunriseIso = today?.sunriseIso.orEmpty(),
            sunsetIso = today?.sunsetIso.orEmpty(),
            hourly = hourlyList,
            daily = dailyList,
        )
    }
}
