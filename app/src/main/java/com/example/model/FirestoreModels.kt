package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class FirestoreCity(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val country: String = "",
    val admin1: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val sortOrder: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toDomain(): SavedCity = SavedCity(
        id = id.ifBlank { SavedCity.buildId(latitude, longitude) },
        name = name,
        country = country,
        admin1 = admin1,
        latitude = latitude,
        longitude = longitude,
        sortOrder = sortOrder.toInt(),
    )
}

@Keep
@IgnoreExtraProperties
data class FirestoreSettings(
    @DocumentId val id: String = "",
    val userId: String = "",
    val themeMode: String = ThemeMode.SYSTEM.name,
    val accentColor: String = AccentColorOption.SYSTEM.name,
    val tempUnit: String = TempUnit.CELSIUS.name,
    val windUnit: String = WindUnit.MS.name,
    val pressureUnit: String = PressureUnit.MMHG.name,
    val animationsEnabled: Boolean = true,
    val language: String = AppLanguage.RU.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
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
}
