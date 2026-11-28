package com.example.rgr.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.rgr.data.local.entity.StationEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface StationDao {
    @Query("SELECT * FROM stations ORDER BY id ASC")
    fun observeAll(): Flow<List<StationEntity>>

    @Query("SELECT * FROM stations WHERE isActive = 1 LIMIT 1")
    fun observeActiveStation(): Flow<StationEntity?>

    @Query("SELECT * FROM stations WHERE id = :id LIMIT 1")
    suspend fun getById(id: Int): StationEntity?

    @Query("SELECT COUNT(*) FROM stations")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(stations: List<StationEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(station: StationEntity): Long

    @Query("UPDATE stations SET isActive = 0")
    suspend fun clearActive()

    @Query("UPDATE stations SET isActive = 1 WHERE id = :stationId")
    suspend fun markActive(stationId: Int)

    @Transaction
    suspend fun setActiveStation(stationId: Int) {
        clearActive()
        markActive(stationId)
    }

    @Query("UPDATE stations SET mode = :mode WHERE id = :stationId")
    suspend fun updateMode(stationId: Int, mode: String)

    @Delete
    suspend fun delete(station: StationEntity)
}
