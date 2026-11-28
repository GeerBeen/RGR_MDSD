package com.example.rgr.data.remote

import com.example.rgr.data.remote.dto.ForecastPointDto
import com.example.rgr.data.remote.dto.ModeRequestDto
import com.example.rgr.data.remote.dto.StationDto
import com.example.rgr.data.remote.dto.TelemetryDto
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

interface TelemetryApi {
    @GET("api/stations")
    suspend fun getStations(): List<StationDto>

    @GET("api/stations/{id}/telemetry")
    suspend fun getTelemetry(@Path("id") stationId: Int): TelemetryDto

    @POST("api/stations/{id}/mode")
    suspend fun setStationMode(
        @Path("id") stationId: Int,
        @Body request: ModeRequestDto
    ): StationDto

    @GET("api/stations/{id}/forecast")
    suspend fun getForecast(@Path("id") stationId: Int): List<ForecastPointDto>
}
