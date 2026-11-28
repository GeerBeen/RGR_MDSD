package com.example.rgr.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.rgr.data.local.dao.AlertDao
import com.example.rgr.data.local.dao.MeasurementDao
import com.example.rgr.data.local.dao.StationDao
import com.example.rgr.data.local.entity.AlertEntity
import com.example.rgr.data.local.entity.MeasurementEntity
import com.example.rgr.data.local.entity.StationEntity

@Database(
    entities = [
        StationEntity::class,
        MeasurementEntity::class,
        AlertEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun stationDao(): StationDao
    abstract fun measurementDao(): MeasurementDao
    abstract fun alertDao(): AlertDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "rgr_energy.db"
                ).fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
