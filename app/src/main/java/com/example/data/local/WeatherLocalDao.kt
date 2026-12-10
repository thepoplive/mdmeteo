package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface WeatherLocalDao {
    @Query("SELECT * FROM weather_cities ORDER BY sortOrder ASC, createdAtMillis ASC")
    fun observeCities(): Flow<List<LocalCityEntity>>

    @Query("SELECT * FROM weather_cities ORDER BY sortOrder ASC, createdAtMillis ASC")
    suspend fun getCitiesOnce(): List<LocalCityEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCity(city: LocalCityEntity)

    @Query("DELETE FROM weather_cities WHERE id = :cityId")
    suspend fun deleteCityById(cityId: String)

    @Query("SELECT * FROM weather_settings WHERE id = 1")
    fun observeSettings(): Flow<LocalSettingsEntity?>

    @Query("SELECT * FROM weather_settings WHERE id = 1")
    suspend fun getSettingsOnce(): LocalSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettings(settings: LocalSettingsEntity)
}
