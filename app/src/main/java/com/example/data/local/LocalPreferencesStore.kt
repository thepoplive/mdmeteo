package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.mdMeteoDataStore by preferencesDataStore(name = "mdmeteo_prefs")

data class FallbackLocation(
    val name: String,
    val region: String,
    val latitude: Double,
    val longitude: Double,
)

class LocalPreferencesStore(private val context: Context) {
    private object Keys {
        val LOCAL_MODE_SKIPPED = booleanPreferencesKey("local_mode_skipped")
        val FALLBACK_NAME = stringPreferencesKey("fallback_name")
        val FALLBACK_REGION = stringPreferencesKey("fallback_region")
        val FALLBACK_LAT = doublePreferencesKey("fallback_lat")
        val FALLBACK_LON = doublePreferencesKey("fallback_lon")
    }

    val localModeSkipped: Flow<Boolean> = context.mdMeteoDataStore.data.map { prefs ->
        prefs[Keys.LOCAL_MODE_SKIPPED] ?: false
    }

    val fallbackLocation: Flow<FallbackLocation> = context.mdMeteoDataStore.data.map { prefs ->
        val name = prefs[Keys.FALLBACK_NAME] ?: "Москва"
        val region = prefs[Keys.FALLBACK_REGION] ?: "Россия"
        val lat = prefs[Keys.FALLBACK_LAT] ?: 55.7558
        val lon = prefs[Keys.FALLBACK_LON] ?: 37.6173
        FallbackLocation(name, region, lat, lon)
    }

    suspend fun setLocalModeSkipped(skipped: Boolean) {
        context.mdMeteoDataStore.edit { prefs ->
            prefs[Keys.LOCAL_MODE_SKIPPED] = skipped
        }
    }

    suspend fun setFallbackLocation(location: FallbackLocation) {
        context.mdMeteoDataStore.edit { prefs ->
            prefs[Keys.FALLBACK_NAME] = location.name
            prefs[Keys.FALLBACK_REGION] = location.region
            prefs[Keys.FALLBACK_LAT] = location.latitude
            prefs[Keys.FALLBACK_LON] = location.longitude
        }
    }
}
