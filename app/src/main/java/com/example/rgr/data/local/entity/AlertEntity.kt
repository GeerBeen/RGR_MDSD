package com.example.rgr.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "alerts",
    foreignKeys = [
        ForeignKey(
            entity = StationEntity::class,
            parentColumns = ["id"],
            childColumns = ["stationId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["stationId"])]
)
data class AlertEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val stationId: Int,
    val timestamp: Long,
    val severity: String,
    val message: String,
    val isAcknowledged: Boolean = false
)
