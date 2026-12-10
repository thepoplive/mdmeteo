package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [LocalCityEntity::class, LocalSettingsEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class MdMeteoDatabase : RoomDatabase() {
    abstract fun weatherLocalDao(): WeatherLocalDao

    companion object {
        @Volatile
        private var INSTANCE: MdMeteoDatabase? = null

        fun getInstance(context: Context): MdMeteoDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MdMeteoDatabase::class.java,
                    "mdmeteo_local.db",
                ).build().also { INSTANCE = it }
            }
        }
    }
}
