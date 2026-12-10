package com.example.model

enum class ThemeMode {
    SYSTEM, LIGHT, DARK
}

enum class AccentColorOption {
    SYSTEM, SKY_BLUE, OCEAN_TEAL, AMBER_SUN, AURORA_VIOLET, CORAL_SUNSET
}

enum class TempUnit {
    CELSIUS, FAHRENHEIT
}

enum class WindUnit {
    MS, KMH
}

enum class PressureUnit {
    MMHG, HPA
}

enum class AppLanguage {
    RU, EN
}

data class UserSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val accentColor: AccentColorOption = AccentColorOption.SYSTEM,
    val tempUnit: TempUnit = TempUnit.CELSIUS,
    val windUnit: WindUnit = WindUnit.MS,
    val pressureUnit: PressureUnit = PressureUnit.MMHG,
    val animationsEnabled: Boolean = true,
    val language: AppLanguage = AppLanguage.RU,
)

data class SavedCity(
    val id: String,
    val name: String,
    val country: String,
    val admin1: String,
    val latitude: Double,
    val longitude: Double,
    val sortOrder: Int = 0,
) {
    companion object {
        fun buildId(latitude: Double, longitude: Double): String {
            val latInt = kotlin.math.round(latitude * 10000).toLong()
            val lonInt = kotlin.math.round(longitude * 10000).toLong()
            val latTag = if (latInt < 0) "S${-latInt}" else "N$latInt"
            val lonTag = if (lonInt < 0) "W${-lonInt}" else "E$lonInt"
            return "city_${latTag}_${lonTag}"
        }
    }
}

data class CitySearchResult(
    val id: Long,
    val name: String,
    val country: String,
    val admin1: String,
    val latitude: Double,
    val longitude: Double,
    val countryCode: String,
) {
    fun stableCityId(): String = SavedCity.buildId(latitude, longitude)
}

enum class WeatherConditionType {
    CLEAR_DAY,
    CLEAR_NIGHT,
    PARTLY_CLOUDY_DAY,
    PARTLY_CLOUDY_NIGHT,
    OVERCAST,
    FOG,
    DRIZZLE,
    RAIN,
    HEAVY_RAIN,
    SNOW,
    THUNDERSTORM,
}

data class HourlyPoint(
    val timeIso: String,
    val temperatureC: Double,
    val weatherCode: Int,
    val precipitationProbability: Int,
    val isDay: Boolean,
)

data class DailyPoint(
    val dateIso: String,
    val weatherCode: Int,
    val tempMaxC: Double,
    val tempMinC: Double,
    val sunriseIso: String,
    val sunsetIso: String,
    val uvIndexMax: Double,
    val precipitationProbMax: Int,
    val windSpeedMaxMs: Double,
)

data class WeatherData(
    val cityName: String,
    val regionLabel: String,
    val latitude: Double,
    val longitude: Double,
    val temperatureC: Double,
    val apparentTemperatureC: Double,
    val humidityPercent: Int,
    val precipitationMm: Double,
    val weatherCode: Int,
    val isDay: Boolean,
    val cloudCoverPercent: Int,
    val pressureHpa: Double,
    val windSpeedMs: Double,
    val windDirectionDeg: Int,
    val todayMinC: Double,
    val todayMaxC: Double,
    val uvIndexMax: Double,
    val sunriseIso: String,
    val sunsetIso: String,
    val hourly: List<HourlyPoint>,
    val daily: List<DailyPoint>,
    val fetchedAtMillis: Long = System.currentTimeMillis(),
)

object WeatherCodeMapper {
    fun toConditionType(code: Int, isDay: Boolean): WeatherConditionType {
        return when (code) {
            0 -> if (isDay) WeatherConditionType.CLEAR_DAY else WeatherConditionType.CLEAR_NIGHT
            1, 2 -> if (isDay) WeatherConditionType.PARTLY_CLOUDY_DAY else WeatherConditionType.PARTLY_CLOUDY_NIGHT
            3 -> WeatherConditionType.OVERCAST
            45, 48 -> WeatherConditionType.FOG
            51, 53, 55, 56, 57 -> WeatherConditionType.DRIZZLE
            61, 63, 66, 80, 81 -> WeatherConditionType.RAIN
            65, 67, 82 -> WeatherConditionType.HEAVY_RAIN
            71, 73, 75, 77, 85, 86 -> WeatherConditionType.SNOW
            95, 96, 99 -> WeatherConditionType.THUNDERSTORM
            else -> if (isDay) WeatherConditionType.PARTLY_CLOUDY_DAY else WeatherConditionType.PARTLY_CLOUDY_NIGHT
        }
    }

    fun describe(code: Int, language: AppLanguage): String {
        val ru = language == AppLanguage.RU
        return when (code) {
            0 -> if (ru) "Ясно" else "Clear sky"
            1 -> if (ru) "Преимущественно ясно" else "Mainly clear"
            2 -> if (ru) "Переменная облачность" else "Partly cloudy"
            3 -> if (ru) "Пасмурно" else "Overcast"
            45, 48 -> if (ru) "Туман" else "Fog"
            51, 53 -> if (ru) "Лёгкая морось" else "Light drizzle"
            55, 56, 57 -> if (ru) "Морось" else "Dense drizzle"
            61 -> if (ru) "Небольшой дождь" else "Slight rain"
            63 -> if (ru) "Умеренный дождь" else "Moderate rain"
            65 -> if (ru) "Сильный дождь" else "Heavy rain"
            66, 67 -> if (ru) "Ледяной дождь" else "Freezing rain"
            71 -> if (ru) "Небольшой снег" else "Slight snow"
            73 -> if (ru) "Умеренный снег" else "Moderate snow"
            75 -> if (ru) "Сильный снегопад" else "Heavy snow"
            77 -> if (ru) "Снежные зёрна" else "Snow grains"
            80, 81 -> if (ru) "Ливневый дождь" else "Rain showers"
            82 -> if (ru) "Сильный ливень" else "Violent showers"
            85, 86 -> if (ru) "Снегопад" else "Snow showers"
            95 -> if (ru) "Гроза" else "Thunderstorm"
            96, 99 -> if (ru) "Гроза с градом" else "Thunderstorm with hail"
            else -> if (ru) "Переменная погода" else "Variable"
        }
    }
}
