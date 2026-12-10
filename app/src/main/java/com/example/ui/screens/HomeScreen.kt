package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddLocationAlt
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.SavedCity
import com.example.model.UserSettings
import com.example.model.WeatherCodeMapper
import com.example.model.WeatherConditionType
import com.example.model.WeatherFormatters
import com.example.ui.CityCardWeatherState
import com.example.ui.CityDetailTarget
import com.example.ui.PrimaryWeatherUiState
import com.example.ui.components.AnimatedTemperatureText
import com.example.ui.components.AnimatedWeatherBackground
import com.example.ui.components.AnimatedWeatherIcon
import com.example.ui.strings.LocalAppStrings

@Composable
fun HomeScreen(
    primaryState: PrimaryWeatherUiState,
    savedCities: List<SavedCity>,
    cityWeatherCards: Map<String, CityCardWeatherState>,
    settings: UserSettings,
    onRequestLocationPermission: () -> Unit,
    onRefresh: () -> Unit,
    onOpenDetail: (CityDetailTarget) -> Unit,
    onRemoveCity: (String) -> Unit,
    onNavigateToSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 860.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Top Primary City Card (Wide rounded rectangle)
            item(span = { GridItemSpan(2) }) {
                PrimaryCityHeroCard(
                    state = primaryState,
                    settings = settings,
                    onRequestLocationPermission = onRequestLocationPermission,
                    onRefresh = onRefresh,
                    onNavigateToSearch = onNavigateToSearch,
                    onClick = {
                        primaryState.weather?.let { w ->
                            onOpenDetail(
                                CityDetailTarget(
                                    name = w.cityName,
                                    regionLabel = w.regionLabel,
                                    latitude = w.latitude,
                                    longitude = w.longitude,
                                    isPrimaryLocation = true,
                                )
                            )
                        }
                    },
                )
            }

            // Section Header
            item(span = { GridItemSpan(2) }) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp, bottom = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = strings.savedCitiesTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    FilledTonalButton(
                        onClick = onNavigateToSearch,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("home_add_city_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AddLocationAlt,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.addFromSearch, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            if (savedCities.isEmpty()) {
                item(span = { GridItemSpan(2) }) {
                    EmptySavedCitiesCard(
                        onOpenSearch = onNavigateToSearch,
                    )
                }
            } else {
                items(
                    items = savedCities,
                    key = { it.id },
                ) { city ->
                    val cardState = cityWeatherCards[city.id]
                    AnimatedVisibility(
                        visible = true,
                        enter = fadeIn() + scaleIn(initialScale = 0.94f),
                    ) {
                        SavedCitySquareCard(
                            city = city,
                            cardState = cardState,
                            settings = settings,
                            onClick = {
                                val region = listOf(city.admin1, city.country)
                                    .filter { it.isNotBlank() }
                                    .distinct()
                                    .joinToString(", ")
                                onOpenDetail(
                                    CityDetailTarget(
                                        name = city.name,
                                        regionLabel = region,
                                        latitude = city.latitude,
                                        longitude = city.longitude,
                                        country = city.country,
                                        admin1 = city.admin1,
                                        isPrimaryLocation = false,
                                    )
                                )
                            },
                            onRemove = { onRemoveCity(city.id) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PrimaryCityHeroCard(
    state: PrimaryWeatherUiState,
    settings: UserSettings,
    onRequestLocationPermission: () -> Unit,
    onRefresh: () -> Unit,
    onNavigateToSearch: () -> Unit,
    onClick: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val weather = state.weather
    val condition = if (weather != null) {
        WeatherCodeMapper.toConditionType(weather.weatherCode, weather.isDay)
    } else {
        WeatherConditionType.PARTLY_CLOUDY_DAY
    }

    Card(
        shape = RoundedCornerShape(28.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .clickable(enabled = weather != null, onClick = onClick)
            .testTag("primary_city_card"),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            AnimatedWeatherBackground(
                condition = condition,
                animationsEnabled = settings.animationsEnabled,
                modifier = Modifier.matchParentSize(),
            )

            // Readability vignette
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.Black.copy(alpha = 0.12f),
                                Color.Black.copy(alpha = 0.36f),
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White.copy(alpha = 0.20f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.30f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = if (state.isUsingFallback) Icons.Rounded.LocationOn else Icons.Rounded.MyLocation,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = if (state.isUsingFallback) strings.fallbackLocationHint else strings.myLocationLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    IconButton(
                        onClick = onRefresh,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.18f))
                            .testTag("primary_refresh_button"),
                    ) {
                        if (state.isLoading) {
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
                            Spacer(modifier = Modifier.height(6.dp))
                            AnimatedTemperatureText(
                                tempC = weather.temperatureC,
                                tempUnit = settings.tempUnit,
                                style = MaterialTheme.typography.displayLarge,
                                color = Color.White,
                            )
                            Text(
                                text = WeatherCodeMapper.describe(weather.weatherCode, settings.language),
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White.copy(alpha = 0.94f),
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
                            modifier = Modifier.size(92.dp),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        MetricGlassPill(
                            icon = Icons.Rounded.Air,
                            text = WeatherFormatters.formatWind(weather.windSpeedMs, settings.windUnit, settings.language),
                            modifier = Modifier.weight(1f),
                        )
                        MetricGlassPill(
                            icon = Icons.Rounded.WaterDrop,
                            text = "${weather.humidityPercent}%",
                            modifier = Modifier.weight(1f),
                        )
                        MetricGlassPill(
                            icon = null,
                            text = WeatherFormatters.formatPressure(weather.pressureHpa, settings.pressureUnit, settings.language),
                            modifier = Modifier.weight(1.3f),
                        )
                    }
                } else if (state.errorMessage != null) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = strings.weatherErrorTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                        )
                        Text(
                            text = state.errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.8f),
                        )
                        Button(onClick = onRefresh) {
                            Text(strings.retry)
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(28.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(strings.loadingWeather, color = Color.White, style = MaterialTheme.typography.bodyLarge)
                    }
                }

                if (state.isUsingFallback) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (!state.hasLocationPermission) {
                            AssistChip(
                                onClick = onRequestLocationPermission,
                                label = {
                                    Text(
                                        strings.grantLocationAccess,
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.Rounded.MyLocation,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                },
                                colors = AssistChipDefaults.assistChipColors(
                                    containerColor = Color.White.copy(alpha = 0.22f),
                                    labelColor = Color.White,
                                    leadingIconContentColor = Color.White,
                                ),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                                modifier = Modifier.testTag("grant_location_chip"),
                            )
                        }
                        AssistChip(
                            onClick = onNavigateToSearch,
                            label = {
                                Text(
                                    strings.changeFallbackCity,
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                )
                            },
                            colors = AssistChipDefaults.assistChipColors(
                                containerColor = Color.White.copy(alpha = 0.16f),
                                labelColor = Color.White,
                            ),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SavedCitySquareCard(
    city: SavedCity,
    cardState: CityCardWeatherState?,
    settings: UserSettings,
    onClick: () -> Unit,
    onRemove: () -> Unit,
) {
    val weather = cardState?.weather
    val condition = if (weather != null) {
        WeatherCodeMapper.toConditionType(weather.weatherCode, weather.isDay)
    } else {
        WeatherConditionType.PARTLY_CLOUDY_DAY
    }
    val cardScale by animateFloatAsState(
        targetValue = 1f,
        animationSpec = spring(dampingRatio = 0.8f),
        label = "square_card_scale",
    )

    Card(
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onClick)
            .testTag("saved_city_card_${city.id}"),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AnimatedWeatherBackground(
                condition = condition,
                animationsEnabled = settings.animationsEnabled,
                modifier = Modifier.fillMaxSize(),
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.Black.copy(alpha = 0.10f),
                                Color.Black.copy(alpha = 0.44f),
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = city.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (city.country.isNotBlank()) {
                            Text(
                                text = city.country,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.78f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    IconButton(
                        onClick = onRemove,
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.22f))
                            .testTag("remove_city_${city.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = LocalAppStrings.current.removeFromHome,
                            tint = Color.White.copy(alpha = 0.90f),
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }

                if (weather != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AnimatedTemperatureText(
                            tempC = weather.temperatureC,
                            tempUnit = settings.tempUnit,
                            style = MaterialTheme.typography.displaySmall,
                            color = Color.White,
                            short = true,
                        )
                        AnimatedWeatherIcon(
                            condition = condition,
                            animationsEnabled = settings.animationsEnabled,
                            modifier = Modifier.size(46.dp),
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = WeatherCodeMapper.describe(weather.weatherCode, settings.language),
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.95f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${WeatherFormatters.formatWind(weather.windSpeedMs, settings.windUnit, settings.language)} · ${weather.humidityPercent}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.80f),
                            maxLines = 1,
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(
                            color = Color.White,
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.dp,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricGlassPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector?,
    text: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = Color.White.copy(alpha = 0.16f),
        border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.25f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(15.dp),
                )
                Spacer(modifier = Modifier.width(5.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun EmptySavedCitiesCard(
    onOpenSearch: () -> Unit,
) {
    val strings = LocalAppStrings.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            AnimatedWeatherIcon(
                condition = WeatherConditionType.CLEAR_DAY,
                animationsEnabled = true,
                modifier = Modifier.size(56.dp),
            )
            Text(
                text = strings.noSavedCitiesTitle,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = strings.noSavedCitiesDesc,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(
                onClick = onOpenSearch,
                modifier = Modifier.testTag("empty_state_search_button"),
            ) {
                Text(strings.addFromSearch)
            }
        }
    }
}
