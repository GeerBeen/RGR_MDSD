package com.example.rgr

import com.example.rgr.domain.calculator.ElectricalCalculator
import com.example.rgr.domain.calculator.LoadMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ElectricalCalculatorUnitTest {

    private val calculator = ElectricalCalculator()

    @Test
    fun `calculate single phase active power correctly`() {
        val power = calculator.calculateActivePowerKw(
            voltage = 220.0,
            current = 10.0,
            powerFactor = 0.95,
            threePhase = false
        )
        assertEquals(2.09, power, 0.01)
    }

    @Test
    fun `calculate three phase active, apparent and reactive power correctly`() {
        val p = calculator.calculateActivePowerKw(220.0, 500.0, 0.8, threePhase = true)
        val s = calculator.calculateApparentPowerKva(220.0, 500.0, threePhase = true)
        val q = calculator.calculateReactivePowerKvar(s, p)

        assertEquals(264.0, p, 0.01)
        assertEquals(330.0, s, 0.01)
        assertEquals(198.0, q, 0.01)
    }

    @Test
    fun `validateInput catches negative voltage and invalid cos phi`() {
        assertNotNull(calculator.validateInput(-10.0, 100.0, 0.9))
        assertNotNull(calculator.validateInput(220.0, 100.0, 1.2))
        assertNotNull(calculator.validateInput(null, 100.0, 0.9))
        assertNull(calculator.validateInput(220.0, 150.0, 0.92))
    }

    @Test
    fun `determineLoadMode classifies IDLE, ECO, NORMAL and OVERLOAD`() {
        assertEquals(LoadMode.IDLE, calculator.determineLoadMode(0.0, 400.0))
        assertEquals(LoadMode.ECO, calculator.determineLoadMode(150.0, 400.0))
        assertEquals(LoadMode.NORMAL, calculator.determineLoadMode(300.0, 400.0))
        assertEquals(LoadMode.OVERLOAD, calculator.determineLoadMode(420.0, 400.0))
    }

    @Test
    fun `evaluateTelemetryViolations detects overload and DSTU EN 50160 voltage sag`() {
        val violations = calculator.evaluateTelemetryViolations(
            voltage = 190.0,
            frequency = 50.0,
            powerFactor = 0.78,
            powerKw = 410.0,
            nominalPowerKw = 400.0,
            overloadThresholdRatio = 0.95
        )
        assertEquals(3, violations.size)
        assertTrue(violations.any { it.severity == "CRITICAL" && it.message.contains("Перевантаження") })
        assertTrue(violations.any { it.severity == "CRITICAL" && it.message.contains("напруги") })
        assertTrue(violations.any { it.severity == "WARNING" && it.message.contains("cos") })
    }

    @Test
    fun `calculateFull marks compliant parameters as standardCompliant`() {
        val result = calculator.calculateFull(
            voltage = 220.0,
            current = 400.0,
            powerFactor = 0.92,
            nominalPowerKw = 400.0,
            threePhase = true
        )
        assertTrue(result.standardCompliant)
        assertEquals(LoadMode.NORMAL, result.loadMode)
        assertFalse(result.warnings.isNotEmpty())
    }
}
