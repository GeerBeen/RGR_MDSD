package com.example.rgr.data.remote.dto

data class StationDto(
    val id: Int,
    val name: String,
    val nominalPowerKw: Double,
    val mode: String
)

data class TelemetryDto(
    val stationId: Int,
    val timestamp: Long,
    val voltage: Double,
    val current: Double,
    val powerKw: Double,
    val frequency: Double,
    val powerFactor: Double,
    val mode: String
)

data class ModeRequestDto(
    val mode: String
)

data class ForecastPointDto(
    val timeLabel: String,
    val expectedPowerKw: Double
)
