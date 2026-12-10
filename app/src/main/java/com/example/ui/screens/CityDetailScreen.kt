package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AppLanguage
import com.example.model.SavedCity
import com.example.model.UserSettings
import com.example.model.WeatherCodeMapper
import com.example.model.WeatherConditionType
import com.example.model.WeatherData
import com.example.model.WeatherFormatters
import com.example.ui.CityDetailUiState
import com.example.ui.components.AnimatedHourlySplineChart
import com.example.ui.components.AnimatedHumidityWave
import com.example.ui.components.AnimatedRadialGauge
import com.example.ui.components.AnimatedRangeBar
import com.example.ui.components.AnimatedSunArc
import com.example.ui.components.AnimatedTemperatureText
import com.example.ui.components.AnimatedWeatherBackground
import com.example.ui.components.AnimatedWeatherIcon
import com.example.ui.components.AnimatedWindCompass
import com.example.ui.strings.LocalAppStrings

@Composable
fun CityDetailScreen(
    detailState: CityDetailUiState,
    savedCities: List<SavedCity>,
    settings: UserSettings,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onToggleSaveCity: (SavedCity) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val target = detailState.target
    val weather = detailState.weather

    val cityId = target?.let { SavedCity.buildId(it.latitude, it.longitude) }.orEmpty()
    val isSaved = savedCities.any { it.id == cityId }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 860.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Hero Header Card
            item {
                val condition = if (weather != null) {
                    WeatherCodeMapper.toConditionType(weather.weatherCode, weather.isDay)
                } else {
                    WeatherConditionType.PARTLY_CLOUDY_DAY
                }
                Card(
                    shape = RoundedCornerShape(30.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        AnimatedWeatherBackground(
                            condition = condition,
                            animationsEnabled = settings.animationsEnabled,
                            modifier = Modifier.matchParentSize(),
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color.Black.copy(alpha = 0.14f),
                                            Color.Black.copy(alpha = 0.38f),
                                        )
                                    )
                                )
                        )

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                IconButton(
                                    onClick = onBack,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.20f))
                                        .testTag("detail_back_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                        contentDescription = strings.back,
                                        tint = Color.White,
                                    )
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (target != null && !target.isPrimaryLocation) {
                                        IconButton(
                                            onClick = {
                                                onToggleSaveCity(
                                                    SavedCity(
                                                        id = cityId,
                                                        name = target.name,
                                                        country = target.country,
                                                        admin1 = target.admin1,
                                                        latitude = target.latitude,
                                                        longitude = target.longitude,
                                                        sortOrder = savedCities.size,
                                                    )
                                                )
                                            },
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .clip(CircleShape)
                                                .background(Color.White.copy(alpha = 0.20f))
                                                .testTag("detail_save_toggle_button"),
                                        ) {
                                            Icon(
                                                imageVector = if (isSaved) Icons.Rounded.BookmarkAdded else Icons.Rounded.BookmarkAdd,
                                                contentDescription = if (isSaved) strings.addedToHome else strings.addToHome,
                                                tint = Color.White,
                                            )
                                        }
                                    }

                                    IconButton(
                                        onClick = onRefresh,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.20f)),
                                    ) {
                                        if (detailState.isLoading) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(18.dp),
                                                strokeWidth = 2.dp,
                                                color = Color.White,
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Rounded.Refresh,
                                                contentDescription = strings.refresh,
                                                tint = Color.White,
                                            )
                                        }
                                    }
                                }
                            }

                            if (weather != null) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = weather.cityName,
                                            style = MaterialTheme.typography.headlineMedium,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        if (weather.regionLabel.isNotBlank()) {
                                            Text(
                                                text = weather.regionLabel,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = Color.White.copy(alpha = 0.82f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(8.dp))
                                        AnimatedTemperatureText(
                                            tempC = weather.temperatureC,
                                            tempUnit = settings.tempUnit,
                                            style = MaterialTheme.typography.displayLarge,
                                            color = Color.White,
                                        )
                                        Text(
                                            text = WeatherCodeMapper.describe(weather.weatherCode, settings.language),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = Color.White,
                                        )
                                        Text(
                                            text = "${strings.feelsLike} ${WeatherFormatters.formatTemp(weather.apparentTemperatureC, settings.tempUnit)} · " +
                                                "${WeatherFormatters.formatTempShort(weather.todayMinC, settings.tempUnit)} / ${WeatherFormatters.formatTempShort(weather.todayMaxC, settings.tempUnit)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color.White.copy(alpha = 0.84f),
                                        )
                                    }

                                    AnimatedWeatherIcon(
                                        condition = condition,
                                        animationsEnabled = settings.animationsEnabled,
                                        modifier = Modifier.size(104.dp),
                                    )
                                }
                            } else if (detailState.errorMessage != null) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(strings.weatherErrorTitle, style = MaterialTheme.typography.titleMedium, color = Color.White)
                                    Text(detailState.errorMessage, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.8f))
                                    Button(onClick = onRefresh) { Text(strings.retry) }
                                }
                            } else {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 28.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    CircularProgressIndicator(color = Color.White)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(strings.loadingWeather, color = Color.White)
                                }
                            }
                        }
                    }
                }
            }

            if (weather != null) {
                // Hourly Forecast Chart + Strip
                item {
                    HourlyForecastCard(weather = weather, settings = settings)
                }

                // 7-Day Forecast
                item {
                    DailyForecastCard(weather = weather, settings = settings)
                }

                // Animated Metrics Grid (Wind, Humidity, Pressure, UV, Sunrise/Sunset, Cloud/Precip)
                item {
                    AnimatedMetricsGrid(weather = weather, settings = settings)
                }
            }
        }
    }
}

@Composable
private fun HourlyForecastCard(
    weather: WeatherData,
    settings: UserSettings,
) {
    val strings = LocalAppStrings.current
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = strings.hourlyForecast,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )

            AnimatedHourlySplineChart(
                hourly = weather.hourly,
                tempUnit = settings.tempUnit,
                animationsEnabled = settings.animationsEnabled,
                modifier = Modifier.fillMaxWidth(),
            )

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(weather.hourly) { point ->
                    val cond = WeatherCodeMapper.toConditionType(point.weatherCode, point.isDay)
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = WeatherFormatters.extractHourMinute(point.timeIso),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            AnimatedWeatherIcon(
                                condition = cond,
                                animationsEnabled = settings.animationsEnabled,
                                modifier = Modifier.size(30.dp),
                            )
                            AnimatedTemperatureText(
                                tempC = point.temperatureC,
                                tempUnit = settings.tempUnit,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                short = true,
                            )
                            Text(
                                text = "${point.precipitationProbability}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyForecastCard(
    weather: WeatherData,
    settings: UserSettings,
) {
    val strings = LocalAppStrings.current
    val weekMin = weather.daily.minOfOrNull { it.tempMinC } ?: 0.0
    val weekMax = weather.daily.maxOfOrNull { it.tempMaxC } ?: 20.0

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = strings.sevenDayForecast,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )

            weather.daily.forEachIndexed { idx, day ->
                val cond = WeatherCodeMapper.toConditionType(day.weatherCode, true)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = WeatherFormatters.formatDayLabel(day.dateIso, idx, settings.language),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.width(96.dp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    AnimatedWeatherIcon(
                        condition = cond,
                        animationsEnabled = settings.animationsEnabled,
                        modifier = Modifier.size(28.dp),
                    )
                    Text(
                        text = "${day.precipitationProbMax}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.width(34.dp),
                    )
                    Text(
                        text = WeatherFormatters.formatTempShort(day.tempMinC, settings.tempUnit),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.width(34.dp),
                    )
                    AnimatedRangeBar(
                        dayMinC = day.tempMinC,
                        dayMaxC = day.tempMaxC,
                        weekMinC = weekMin,
                        weekMaxC = weekMax,
                        animationsEnabled = settings.animationsEnabled,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = WeatherFormatters.formatTempShort(day.tempMaxC, settings.tempUnit),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.width(34.dp),
                    )
                }
                if (idx < weather.daily.lastIndex) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                }
            }
        }
    }
}

@Composable
private fun AnimatedMetricsGrid(
    weather: WeatherData,
    settings: UserSettings,
) {
    val strings = LocalAppStrings.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            MetricTileCard(
                title = strings.wind,
                primaryValue = WeatherFormatters.formatWind(weather.windSpeedMs, settings.windUnit, settings.language),
                secondaryValue = WeatherFormatters.formatWindDirection(weather.windDirectionDeg, settings.language),
                modifier = Modifier.weight(1f),
            ) {
                AnimatedWindCompass(
                    windDirectionDeg = weather.windDirectionDeg,
                    animationsEnabled = settings.animationsEnabled,
                )
            }

            MetricTileCard(
                title = strings.humidity,
                primaryValue = "${weather.humidityPercent}%",
                secondaryValue = "${strings.cloudCover}: ${weather.cloudCoverPercent}%",
                modifier = Modifier.weight(1f),
            ) {
                AnimatedHumidityWave(
                    humidityPercent = weather.humidityPercent,
                    animationsEnabled = settings.animationsEnabled,
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val pressureNorm = ((weather.pressureHpa - 960.0) / 90.0).toFloat().coerceIn(0.05f, 1f)
            MetricTileCard(
                title = strings.pressure,
                primaryValue = WeatherFormatters.formatPressureValueOnly(weather.pressureHpa, settings.pressureUnit),
                secondaryValue = WeatherFormatters.pressureUnitLabel(settings.pressureUnit, settings.language),
                modifier = Modifier.weight(1f),
            ) {
                AnimatedRadialGauge(
                    fraction = pressureNorm,
                    accentColor = MaterialTheme.colorScheme.primary,
                    animationsEnabled = settings.animationsEnabled,
                )
            }

            val uvRating = when {
                weather.uvIndexMax < 3.0 -> strings.uvLow
                weather.uvIndexMax < 6.0 -> strings.uvModerate
                weather.uvIndexMax < 8.0 -> strings.uvHigh
                else -> strings.uvVeryHigh
            }
            val uvColor = when {
                weather.uvIndexMax < 3.0 -> Color(0xFF4CAF50)
                weather.uvIndexMax < 6.0 -> Color(0xFFFFB300)
                weather.uvIndexMax < 8.0 -> Color(0xFFFF7043)
                else -> Color(0xFFE53935)
            }
            MetricTileCard(
                title = strings.uvIndex,
                primaryValue = String.format("%.1f", weather.uvIndexMax),
                secondaryValue = uvRating,
                modifier = Modifier.weight(1f),
            ) {
                AnimatedRadialGauge(
                    fraction = (weather.uvIndexMax / 11.0).toFloat().coerceIn(0.05f, 1f),
                    accentColor = uvColor,
                    animationsEnabled = settings.animationsEnabled,
                )
            }
        }

        // Sunrise & Sunset Animated Solar Arc Card
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WbSunny,
                            contentDescription = null,
                            tint = Color(0xFFFFB74D),
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = strings.daylightArc,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WaterDrop,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "${strings.precipitation}: ${weather.precipitationMm} ${if (settings.language == AppLanguage.RU) "мм" else "mm"}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                AnimatedSunArc(
                    progress = WeatherFormatters.calculateDayProgress(weather.sunriseIso, weather.sunsetIso),
                    animationsEnabled = settings.animationsEnabled,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Text(
                            text = strings.sunrise,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = WeatherFormatters.extractHourMinute(weather.sunriseIso),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = strings.sunset,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = WeatherFormatters.extractHourMinute(weather.sunsetIso),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricTileCard(
    title: String,
    primaryValue: String,
    secondaryValue: String,
    modifier: Modifier = Modifier,
    visual: @Composable () -> Unit,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = primaryValue,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = secondaryValue,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            visual()
        }
    }
}
