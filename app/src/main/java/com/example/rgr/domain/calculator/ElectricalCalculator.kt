package com.example.rgr.domain.calculator

import kotlin.math.max
import kotlin.math.sqrt

data class PowerCalculationResult(
    val activePowerKw: Double,
    val apparentPowerKva: Double,
    val reactivePowerKvar: Double,
    val loadMode: LoadMode,
    val standardCompliant: Boolean,
    val warnings: List<String>
)

data class TelemetryViolation(
    val severity: String,
    val message: String
)

/**
 * Чиста бізнес-логіка розрахунку параметрів промислової електроустановки
 * та перевірки відповідності стандарту ДСТУ EN 50160.
 */
class ElectricalCalculator {

    companion object {
        const val NOMINAL_VOLTAGE_V = 220.0
        const val MIN_VOLTAGE_V = 198.0   // -10% згідно ДСТУ EN 50160
        const val MAX_VOLTAGE_V = 242.0   // +10% згідно ДСТУ EN 50160
        const val MIN_FREQUENCY_HZ = 49.5
        const val MAX_FREQUENCY_HZ = 50.5
        const val MIN_RECOMMENDED_COS_PHI = 0.85
    }

    fun validateInput(voltage: Double?, current: Double?, powerFactor: Double?): String? {
        if (voltage == null || voltage.isNaN() || current == null || current.isNaN() || powerFactor == null || powerFactor.isNaN()) {
            return "Усі поля мають містити коректні числові значення"
        }
        if (voltage < 0.0 || voltage > 1000.0) {
            return "Напруга має бути в межах 0..1000 В"
        }
        if (current < 0.0 || current > 5000.0) {
            return "Струм має бути в межах 0..5000 А"
        }
        if (powerFactor < 0.0 || powerFactor > 1.0) {
            return "Коефіцієнт потужності (cos φ) має бути від 0.0 до 1.0"
        }
        return null
    }

    /**
     * Активна потужність P (кВт).
     * Для трифазної мережі (фазна напруга U_ф): P = 3 * U_ф * I * cos(φ) / 1000.
     * Для однофазної мережі: P = U * I * cos(φ) / 1000.
     */
    fun calculateActivePowerKw(
        voltage: Double,
        current: Double,
        powerFactor: Double,
        threePhase: Boolean = true
    ): Double {
        if (voltage <= 0.0 || current <= 0.0 || powerFactor <= 0.0) return 0.0
        val phaseMultiplier = if (threePhase) 3.0 else 1.0
        return (phaseMultiplier * voltage * current * powerFactor) / 1000.0
    }

    /**
     * Повна потужність S (кВА).
     */
    fun calculateApparentPowerKva(
        voltage: Double,
        current: Double,
        threePhase: Boolean = true
    ): Double {
        if (voltage <= 0.0 || current <= 0.0) return 0.0
        val phaseMultiplier = if (threePhase) 3.0 else 1.0
        return (phaseMultiplier * voltage * current) / 1000.0
    }

    /**
     * Реактивна потужність Q (кВАр): Q = sqrt(S^2 - P^2).
     */
    fun calculateReactivePowerKvar(apparentPowerKva: Double, activePowerKw: Double): Double {
        val diff = apparentPowerKva * apparentPowerKva - activePowerKw * activePowerKw
        return sqrt(max(0.0, diff))
    }

    fun determineLoadMode(
        activePowerKw: Double,
        nominalPowerKw: Double,
        overloadThresholdRatio: Double = 1.0
    ): LoadMode {
        val safeNominal = max(1.0, nominalPowerKw)
        val thresholdKw = safeNominal * overloadThresholdRatio
        return when {
            activePowerKw <= 0.5 -> LoadMode.IDLE
            activePowerKw > thresholdKw -> LoadMode.OVERLOAD
            activePowerKw <= safeNominal * 0.5 -> LoadMode.ECO
            else -> LoadMode.NORMAL
        }
    }

    fun calculateFull(
        voltage: Double,
        current: Double,
        powerFactor: Double,
        nominalPowerKw: Double,
        threePhase: Boolean = true,
        overloadThresholdRatio: Double = 1.0
    ): PowerCalculationResult {
        val active = calculateActivePowerKw(voltage, current, powerFactor, threePhase)
        val apparent = calculateApparentPowerKva(voltage, current, threePhase)
        val reactive = calculateReactivePowerKvar(apparent, active)
        val mode = determineLoadMode(active, nominalPowerKw, overloadThresholdRatio)

        val warnings = mutableListOf<String>()
        if (voltage > 0.0 && (voltage < MIN_VOLTAGE_V || voltage > MAX_VOLTAGE_V)) {
            warnings.add("Напруга %.1f В виходить за межі ДСТУ EN 50160 (198–242 В)".format(voltage))
        }
        if (powerFactor > 0.0 && powerFactor < MIN_RECOMMENDED_COS_PHI) {
            warnings.add("Низький cos φ (%.2f < 0.85) — потрібна компенсація реактивної потужності".format(powerFactor))
        }
        if (mode == LoadMode.OVERLOAD) {
            warnings.add("Перевантаження: %.1f кВт перевищує поріг %.1f кВт".format(active, nominalPowerKw * overloadThresholdRatio))
        }

        return PowerCalculationResult(
            activePowerKw = active,
            apparentPowerKva = apparent,
            reactivePowerKvar = reactive,
            loadMode = mode,
            standardCompliant = warnings.isEmpty(),
            warnings = warnings
        )
    }

    fun evaluateTelemetryViolations(
        voltage: Double,
        frequency: Double,
        powerFactor: Double,
        powerKw: Double,
        nominalPowerKw: Double,
        overloadThresholdRatio: Double = 0.95
    ): List<TelemetryViolation> {
        val violations = mutableListOf<TelemetryViolation>()
        val limitKw = max(1.0, nominalPowerKw) * overloadThresholdRatio

        if (powerKw > limitKw) {
            violations.add(
                TelemetryViolation(
                    severity = "CRITICAL",
                    message = "Перевантаження: %.1f кВт (ліміт %.1f кВт)".format(powerKw, limitKw)
                )
            )
        }
        if (voltage > 0.0 && (voltage < MIN_VOLTAGE_V || voltage > MAX_VOLTAGE_V)) {
            violations.add(
                TelemetryViolation(
                    severity = "CRITICAL",
                    message = "Відхилення напруги: %.1f В (норма 198–242 В)".format(voltage)
                )
            )
        }
        if (frequency > 0.0 && (frequency < MIN_FREQUENCY_HZ || frequency > MAX_FREQUENCY_HZ)) {
            violations.add(
                TelemetryViolation(
                    severity = "WARNING",
                    message = "Відхилення частоти: %.2f Гц (норма 49.5–50.5 Гц)".format(frequency)
                )
            )
        }
        if (powerKw > 1.0 && powerFactor < MIN_RECOMMENDED_COS_PHI) {
            violations.add(
                TelemetryViolation(
                    severity = "WARNING",
                    message = "Низький коефіцієнт потужності: cos φ = %.2f".format(powerFactor)
                )
            )
        }
        return violations
    }
}
