package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.model.AccentColorOption
import com.example.model.AppLanguage
import com.example.model.PressureUnit
import com.example.model.SavedCity
import com.example.model.TempUnit
import com.example.model.ThemeMode
import com.example.model.UserSettings
import com.example.model.WindUnit

@Entity(tableName = "weather_cities")
data class LocalCityEntity(
    @PrimaryKey val id: String,
    val name: String,
    val country: String,
    val admin1: String,
    val latitude: Double,
    val longitude: Double,
    val sortOrder: Int,
    val createdAtMillis: Long = System.currentTimeMillis(),
) {
    fun toDomain(): SavedCity = SavedCity(
        id = id,
        name = name,
        country = country,
        admin1 = admin1,
        latitude = latitude,
        longitude = longitude,
        sortOrder = sortOrder,
    )

    companion object {
        fun fromDomain(city: SavedCity): LocalCityEntity = LocalCityEntity(
            id = city.id,
            name = city.name,
            country = city.country,
            admin1 = city.admin1,
            latitude = city.latitude,
            longitude = city.longitude,
            sortOrder = city.sortOrder,
        )
    }
}

@Entity(tableName = "weather_settings")
data class LocalSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val themeMode: String = ThemeMode.SYSTEM.name,
    val accentColor: String = AccentColorOption.SYSTEM.name,
    val tempUnit: String = TempUnit.CELSIUS.name,
    val windUnit: String = WindUnit.MS.name,
    val pressureUnit: String = PressureUnit.MMHG.name,
    val animationsEnabled: Boolean = true,
    val language: String = AppLanguage.RU.name,
) {
    fun toDomain(): UserSettings = UserSettings(
        themeMode = enumValues<ThemeMode>().firstOrNull { it.name == themeMode } ?: ThemeMode.SYSTEM,
        accentColor = enumValues<AccentColorOption>().firstOrNull { it.name == accentColor } ?: AccentColorOption.SYSTEM,
        tempUnit = enumValues<TempUnit>().firstOrNull { it.name == tempUnit } ?: TempUnit.CELSIUS,
        windUnit = enumValues<WindUnit>().firstOrNull { it.name == windUnit } ?: WindUnit.MS,
        pressureUnit = enumValues<PressureUnit>().firstOrNull { it.name == pressureUnit } ?: PressureUnit.MMHG,
        animationsEnabled = animationsEnabled,
        language = enumValues<AppLanguage>().firstOrNull { it.name == language } ?: AppLanguage.RU,
    )

    companion object {
        fun fromDomain(settings: UserSettings): LocalSettingsEntity = LocalSettingsEntity(
            id = 1,
            themeMode = settings.themeMode.name,
            accentColor = settings.accentColor.name,
            tempUnit = settings.tempUnit.name,
            windUnit = settings.windUnit.name,
            pressureUnit = settings.pressureUnit.name,
            animationsEnabled = settings.animationsEnabled,
            language = settings.language.name,
        )
    }
}
