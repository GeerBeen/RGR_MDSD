package com.example.rgr

import com.example.rgr.data.local.dao.AlertDao
import com.example.rgr.data.local.dao.MeasurementDao
import com.example.rgr.data.local.dao.StationDao
import com.example.rgr.data.local.entity.AlertEntity
import com.example.rgr.data.local.entity.MeasurementEntity
import com.example.rgr.data.local.entity.StationEntity
import com.example.rgr.data.remote.TelemetryApi
import com.example.rgr.data.remote.dto.ForecastPointDto
import com.example.rgr.data.remote.dto.ModeRequestDto
import com.example.rgr.data.remote.dto.StationDto
import com.example.rgr.data.remote.dto.TelemetryDto
import com.example.rgr.data.repository.EnergyRepository
import com.example.rgr.ui.viewmodel.AnalyticsViewModel
import com.example.rgr.ui.viewmodel.StationsViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class EnergyRepositoryAndViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private lateinit var stationDao: FakeStationDao
    private lateinit var measurementDao: FakeMeasurementDao
    private lateinit var alertDao: FakeAlertDao
    private lateinit var fakeApi: FakeTelemetryApi
    private lateinit var repository: EnergyRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        stationDao = FakeStationDao()
        measurementDao = FakeMeasurementDao()
        alertDao = FakeAlertDao()
        fakeApi = FakeTelemetryApi()
        repository = EnergyRepository(
            stationDao = stationDao,
            measurementDao = measurementDao,
            alertDao = alertDao,
            apiProvider = { fakeApi }
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `syncTelemetry stores measurement and triggers alert on overload`() = runTest {
        repository.ensureSeedStations()
        fakeApi.nextTelemetry = TelemetryDto(
            stationId = 1,
            timestamp = 1700000000000L,
            voltage = 195.0,
            current = 700.0,
            powerKw = 420.0,
            frequency = 50.0,
            powerFactor = 0.88,
            mode = "OVERLOAD"
        )

        val res = repository.syncTelemetry(1)
        assertTrue(res.isSuccess)

        val measurements = repository.observeRecentMeasurements(1).first()
        assertEquals(1, measurements.size)
        assertEquals(420.0, measurements.first().powerKw, 0.01)

        val alerts = repository.observeAlerts(criticalOnly = true).first()
        assertTrue(alerts.size >= 2)
    }

    @Test
    fun `syncTelemetry returns failure gracefully when server offline`() = runTest {
        repository.ensureSeedStations()
        fakeApi.shouldFail = true

        val res = repository.syncTelemetry(1)
        assertTrue(res.isFailure)
    }

    @Test
    fun `exportMeasurementsCsv formats header and rows`() = runTest {
        repository.ensureSeedStations()
        repository.syncTelemetry(1)

        val csv = repository.exportMeasurementsCsv(1)
        assertTrue(csv.contains("timestamp,voltage_v,current_a,power_kw,frequency_hz,cos_phi"))
        assertTrue(csv.contains("280.0"))
    }

    @Test
    fun `StationsViewModel adds and selects station`() = runTest {
        val vm = StationsViewModel(repository)
        advanceUntilIdle()

        val initialCount = vm.uiState.value.stations.size
        assertEquals(4, initialCount)

        val err = vm.addStation("Нова підстанція ТП-9", "500")
        assertEquals(null, err)
        advanceUntilIdle()

        assertEquals(5, vm.uiState.value.stations.size)
    }

    @Test
    fun `AnalyticsViewModel computes power and loads forecast`() = runTest {
        repository.ensureSeedStations()
        val vm = AnalyticsViewModel(repository)
        advanceUntilIdle()

        assertEquals(2, vm.uiState.value.forecast.size)

        vm.onVoltageChanged("220")
        vm.onCurrentChanged("300")
        vm.onCosPhiChanged("0.9")
        vm.calculate()

        val calc = vm.uiState.value.calcResult
        assertNotNull(calc)
        assertEquals(178.2, calc!!.activePowerKw, 0.1)
    }
}

private class FakeStationDao : StationDao {
    private val items = MutableStateFlow<List<StationEntity>>(emptyList())
    private var nextId = 1

    override fun observeAll(): Flow<List<StationEntity>> = items
    override fun observeActiveStation(): Flow<StationEntity?> = items.map { list -> list.firstOrNull { it.isActive } }
    override suspend fun getById(id: Int): StationEntity? = items.value.firstOrNull { it.id == id }
    override suspend fun count(): Int = items.value.size

    override suspend fun insertAll(stations: List<StationEntity>) {
        val updated = items.value.toMutableList()
        stations.forEach { st ->
            val id = if (st.id == 0) nextId++ else {
                nextId = maxOf(nextId, st.id + 1)
                st.id
            }
            updated.removeAll { it.id == id }
            updated.add(st.copy(id = id))
        }
        items.value = updated.sortedBy { it.id }
    }

    override suspend fun insert(station: StationEntity): Long {
        val id = if (station.id == 0) nextId++ else {
            nextId = maxOf(nextId, station.id + 1)
            station.id
        }
        val updated = items.value.filterNot { it.id == id } + station.copy(id = id)
        items.value = updated.sortedBy { it.id }
        return id.toLong()
    }

    override suspend fun clearActive() {
        items.value = items.value.map { it.copy(isActive = false) }
    }

    override suspend fun markActive(stationId: Int) {
        items.value = items.value.map { if (it.id == stationId) it.copy(isActive = true) else it }
    }

    override suspend fun updateMode(stationId: Int, mode: String) {
        items.value = items.value.map { if (it.id == stationId) it.copy(mode = mode) else it }
    }

    override suspend fun delete(station: StationEntity) {
        items.value = items.value.filterNot { it.id == station.id }
    }
}

private class FakeMeasurementDao : MeasurementDao {
    private val items = MutableStateFlow<List<MeasurementEntity>>(emptyList())
    private var nextId = 1L

    override fun observeRecent(stationId: Int, limit: Int): Flow<List<MeasurementEntity>> =
        items.map { list -> list.filter { it.stationId == stationId }.sortedByDescending { it.timestamp }.take(limit) }

    override fun observeLatest(stationId: Int): Flow<MeasurementEntity?> =
        observeRecent(stationId, 1).map { it.firstOrNull() }

    override suspend fun getAllForStation(stationId: Int): List<MeasurementEntity> =
        items.value.filter { it.stationId == stationId }.sortedBy { it.timestamp }

    override suspend fun insert(measurement: MeasurementEntity) {
        val id = if (measurement.id == 0L) nextId++ else measurement.id
        items.value = items.value + measurement.copy(id = id)
    }

    override suspend fun trimOld(stationId: Int, keepCount: Int) {
        // no-op for small unit tests
    }

    override suspend fun clearAll() {
        items.value = emptyList()
    }
}

private class FakeAlertDao : AlertDao {
    private val items = MutableStateFlow<List<AlertEntity>>(emptyList())
    private var nextId = 1L

    override fun observeAll(): Flow<List<AlertEntity>> = items
    override fun observeCritical(): Flow<List<AlertEntity>> = items.map { list -> list.filter { it.severity == "CRITICAL" } }

    override suspend fun insert(alert: AlertEntity) {
        val id = if (alert.id == 0L) nextId++ else alert.id
        items.value = listOf(alert.copy(id = id)) + items.value
    }

    override suspend fun acknowledge(alertId: Long) {
        items.value = items.value.map { if (it.id == alertId) it.copy(isAcknowledged = true) else it }
    }

    override suspend fun clearAll() {
        items.value = emptyList()
    }
}

private class FakeTelemetryApi : TelemetryApi {
    var shouldFail: Boolean = false
    var nextTelemetry: TelemetryDto = TelemetryDto(
        stationId = 1,
        timestamp = 1700000000000L,
        voltage = 220.0,
        current = 460.0,
        powerKw = 280.0,
        frequency = 50.0,
        powerFactor = 0.92,
        mode = "NORMAL"
    )

    override suspend fun getStations(): List<StationDto> {
        if (shouldFail) throw IOException("Offline")
        return listOf(StationDto(1, "Головний ввід КТП-1", 400.0, "NORMAL"))
    }

    override suspend fun getTelemetry(stationId: Int): TelemetryDto {
        if (shouldFail) throw IOException("Offline")
        return nextTelemetry.copy(stationId = stationId)
    }

    override suspend fun setStationMode(stationId: Int, request: ModeRequestDto): StationDto {
        if (shouldFail) throw IOException("Offline")
        return StationDto(stationId, "Головний ввід КТП-1", 400.0, request.mode)
    }

    override suspend fun getForecast(stationId: Int): List<ForecastPointDto> {
        if (shouldFail) throw IOException("Offline")
        return listOf(
            ForecastPointDto("14:00", 310.0),
            ForecastPointDto("15:00", 325.0)
        )
    }
}
