package com.example.rgr.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.rgr.data.local.entity.MeasurementEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MeasurementDao {
    @Query("SELECT * FROM measurements WHERE stationId = :stationId ORDER BY timestamp DESC LIMIT :limit")
    fun observeRecent(stationId: Int, limit: Int = 30): Flow<List<MeasurementEntity>>

    @Query("SELECT * FROM measurements WHERE stationId = :stationId ORDER BY timestamp DESC LIMIT 1")
    fun observeLatest(stationId: Int): Flow<MeasurementEntity?>

    @Query("SELECT * FROM measurements WHERE stationId = :stationId ORDER BY timestamp ASC")
    suspend fun getAllForStation(stationId: Int): List<MeasurementEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(measurement: MeasurementEntity)

    @Query("DELETE FROM measurements WHERE stationId = :stationId AND id NOT IN (SELECT id FROM measurements WHERE stationId = :stationId ORDER BY timestamp DESC LIMIT :keepCount)")
    suspend fun trimOld(stationId: Int, keepCount: Int = 200)

    @Query("DELETE FROM measurements")
    suspend fun clearAll()
}
