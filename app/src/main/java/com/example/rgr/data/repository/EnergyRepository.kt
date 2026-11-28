package com.example.rgr.data.repository

import com.example.rgr.data.local.dao.AlertDao
import com.example.rgr.data.local.dao.MeasurementDao
import com.example.rgr.data.local.dao.StationDao
import com.example.rgr.data.local.entity.AlertEntity
import com.example.rgr.data.local.entity.MeasurementEntity
import com.example.rgr.data.local.entity.StationEntity
import com.example.rgr.data.remote.TelemetryApi
import com.example.rgr.data.remote.dto.ForecastPointDto
import com.example.rgr.data.remote.dto.ModeRequestDto
import com.example.rgr.data.remote.dto.TelemetryDto
import com.example.rgr.domain.calculator.ElectricalCalculator
import kotlinx.coroutines.flow.Flow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class EnergyRepository(
    private val stationDao: StationDao,
    private val measurementDao: MeasurementDao,
    private val alertDao: AlertDao,
    private val apiProvider: () -> TelemetryApi,
    private val calculator: ElectricalCalculator = ElectricalCalculator(),
    private val overloadThresholdRatioProvider: () -> Double = { 0.95 }
) {
    private var lastAlertTimeByKey: MutableMap<String, Long> = mutableMapOf()

    fun observeStations(): Flow<List<StationEntity>> = stationDao.observeAll()

    fun observeActiveStation(): Flow<StationEntity?> = stationDao.observeActiveStation()

    fun observeRecentMeasurements(stationId: Int, limit: Int = 30): Flow<List<MeasurementEntity>> =
        measurementDao.observeRecent(stationId, limit)

    fun observeLatestMeasurement(stationId: Int): Flow<MeasurementEntity?> =
        measurementDao.observeLatest(stationId)

    fun observeAlerts(criticalOnly: Boolean = false): Flow<List<AlertEntity>> =
        if (criticalOnly) alertDao.observeCritical() else alertDao.observeAll()

    suspend fun ensureSeedStations() {
        if (stationDao.count() == 0) {
            stationDao.insertAll(
                listOf(
                    StationEntity(id = 1, name = "Головний ввід КТП-1", nominalPowerKw = 400.0, mode = "NORMAL", isActive = true),
                    StationEntity(id = 2, name = "Компресорна станція №1", nominalPowerKw = 180.0, mode = "NORMAL", isActive = false),
                    StationEntity(id = 3, name = "Індукційна піч Ц-2", nominalPowerKw = 320.0, mode = "ECO", isActive = false),
                    StationEntity(id = 4, name = "Насосна установка НС-4", nominalPowerKw = 110.0, mode = "NORMAL", isActive = false)
                )
            )
        }
    }

    suspend fun syncStationsFromServer(): Result<Unit> = runCatching {
        val remote = apiProvider().getStations()
        val existingCount = stationDao.count()
        remote.forEachIndexed { idx, dto ->
            val current = stationDao.getById(dto.id)
            stationDao.insert(
                StationEntity(
                    id = dto.id,
                    name = dto.name,
                    nominalPowerKw = dto.nominalPowerKw,
                    mode = dto.mode,
                    isActive = current?.isActive ?: (existingCount == 0 && idx == 0)
                )
            )
        }
    }

    suspend fun syncTelemetry(stationId: Int): Result<TelemetryDto> = runCatching {
        val dto = apiProvider().getTelemetry(stationId)
        val entity = MeasurementEntity(
            stationId = stationId,
            timestamp = dto.timestamp,
            voltage = dto.voltage,
            current = dto.current,
            powerKw = dto.powerKw,
            frequency = dto.frequency,
            powerFactor = dto.powerFactor
        )
        measurementDao.insert(entity)
        measurementDao.trimOld(stationId, keepCount = 200)
        stationDao.updateMode(stationId, dto.mode)

        val station = stationDao.getById(stationId)
        val nominal = station?.nominalPowerKw ?: 200.0
        val violations = calculator.evaluateTelemetryViolations(
            voltage = dto.voltage,
            frequency = dto.frequency,
            powerFactor = dto.powerFactor,
            powerKw = dto.powerKw,
            nominalPowerKw = nominal,
            overloadThresholdRatio = overloadThresholdRatioProvider()
        )
        val now = System.currentTimeMillis()
        for (v in violations) {
            val dedupKey = "${stationId}_${v.severity}_${v.message.take(18)}"
            val prev = lastAlertTimeByKey[dedupKey] ?: 0L
            if (now - prev >= 15_000L) {
                lastAlertTimeByKey[dedupKey] = now
                alertDao.insert(
                    AlertEntity(
                        stationId = stationId,
                        timestamp = dto.timestamp,
                        severity = v.severity,
                        message = "${station?.name ?: "Установка #$stationId"}: ${v.message}"
                    )
                )
            }
        }
        dto
    }

    suspend fun changeStationMode(stationId: Int, newMode: String): Result<Unit> {
        stationDao.updateMode(stationId, newMode)
        return runCatching {
            apiProvider().setStationMode(stationId, ModeRequestDto(mode = newMode))
            Unit
        }
    }

    suspend fun fetchForecast(stationId: Int): Result<List<ForecastPointDto>> = runCatching {
        apiProvider().getForecast(stationId)
    }

    suspend fun selectActiveStation(stationId: Int) {
        stationDao.setActiveStation(stationId)
    }

    suspend fun addStation(name: String, nominalPowerKw: Double): Long {
        return stationDao.insert(
            StationEntity(
                name = name.trim(),
                nominalPowerKw = nominalPowerKw,
                mode = "NORMAL",
                isActive = false
            )
        )
    }

    suspend fun deleteStation(station: StationEntity) {
        stationDao.delete(station)
    }

    suspend fun acknowledgeAlert(alertId: Long) {
        alertDao.acknowledge(alertId)
    }

    suspend fun clearAlerts() {
        alertDao.clearAll()
    }

    suspend fun exportMeasurementsCsv(stationId: Int): String {
        val station = stationDao.getById(stationId)
        val rows = measurementDao.getAllForStation(stationId)
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
        val sb = StringBuilder()
        sb.appendLine("# Station: ${station?.name ?: "ID $stationId"} (Nominal: ${station?.nominalPowerKw ?: 0.0} kW)")
        sb.appendLine("timestamp,voltage_v,current_a,power_kw,frequency_hz,cos_phi")
        for (m in rows) {
            sb.appendLine(
                "${sdf.format(Date(m.timestamp))},${m.voltage},${m.current},${m.powerKw},${m.frequency},${m.powerFactor}"
            )
        }
        return sb.toString()
    }
}
