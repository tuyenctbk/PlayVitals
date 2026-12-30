package com.example.system

import kotlin.math.roundToInt

data class ThermalSample(
    val timestampMs: Long,
    val tempC: Float,
    val batteryLevel: Int,
    val isCharging: Boolean
)

enum class ThermalTrend {
    COOLING,
    HEATING,
    STEADY,
    SAMPLING
}

data class ThermalBatterySummary(
    val samples: List<ThermalSample> = emptyList(),
    val currentTempC: Float = 0f,
    val minTempC: Float = 0f,
    val maxTempC: Float = 0f,
    val tempRatePerMin: Float? = null,
    val trend: ThermalTrend = ThermalTrend.SAMPLING,
    val cooldownMinutesToTarget: Int? = null,
    val drainRatePercentPerHour: Float? = null,
    val estimatedMinutesRemaining: Int? = null,
    val isCharging: Boolean = false
) {
    val hasValidTemp: Boolean
        get() = currentTempC > 0f
}

object ThermalBatteryAnalyzer {

    const val TARGET_COOL_TEMP_C = 35.0f
    const val WARM_THRESHOLD_C = 38.0f
    const val HOT_THRESHOLD_C = 42.0f

    fun analyze(
        samples: List<ThermalSample>,
        currentTempC: Float,
        currentBatteryLevel: Int,
        isCharging: Boolean
    ): ThermalBatterySummary {
        val validTempSamples = samples.filter { it.tempC > 0f }
        if (currentTempC <= 0f && validTempSamples.isEmpty()) {
            return ThermalBatterySummary(isCharging = isCharging)
        }

        val activeTemp = if (currentTempC > 0f) currentTempC else validTempSamples.last().tempC
        val minTemp = validTempSamples.minOfOrNull { it.tempC }?.let { minOf(it, activeTemp) } ?: activeTemp
        val maxTemp = validTempSamples.maxOfOrNull { it.tempC }?.let { maxOf(it, activeTemp) } ?: activeTemp

        var tempRatePerMin: Float? = null
        var trend = ThermalTrend.SAMPLING
        var cooldownMinutes: Int? = null

        if (validTempSamples.size >= 3) {
            val firstTime = validTempSamples.first().timestampMs
            val spanMinutes = (validTempSamples.last().timestampMs - firstTime) / 60_000.0
            if (spanMinutes >= 0.25) {
                val xs = validTempSamples.map { (it.timestampMs - firstTime) / 60_000.0 }
                val ys = validTempSamples.map { it.tempC.toDouble() }
                val meanX = xs.average()
                val meanY = ys.average()
                var num = 0.0
                var den = 0.0
                for (i in xs.indices) {
                    val dx = xs[i] - meanX
                    num += dx * (ys[i] - meanY)
                    den += dx * dx
                }
                if (den > 1e-6) {
                    val slope = (num / den).toFloat()
                    tempRatePerMin = slope
                    trend = when {
                        slope <= -0.15f -> ThermalTrend.COOLING
                        slope >= 0.15f -> ThermalTrend.HEATING
                        else -> ThermalTrend.STEADY
                    }
                    if (trend == ThermalTrend.COOLING && activeTemp > TARGET_COOL_TEMP_C) {
                        val mins = ((activeTemp - TARGET_COOL_TEMP_C) / -slope).roundToInt()
                        if (mins in 1..180) {
                            cooldownMinutes = mins
                        }
                    }
                }
            }
        }

        var drainRatePerHour: Float? = null
        var estMinutesRemaining: Int? = null
        if (!isCharging && currentBatteryLevel > 0) {
            val dischargingSamples = samples.filter { !it.isCharging && it.batteryLevel > 0 }
            if (dischargingSamples.size >= 2) {
                val first = dischargingSamples.first()
                val last = dischargingSamples.last()
                val hoursElapsed = (last.timestampMs - first.timestampMs) / 3_600_000.0
                val dropPercent = first.batteryLevel - last.batteryLevel
                if (hoursElapsed >= (1.0 / 60.0) && dropPercent >= 1) {
                    val rate = (dropPercent / hoursElapsed).toFloat()
                    if (rate in 1f..95f) {
                        drainRatePerHour = rate
                        val hoursLeft = currentBatteryLevel / rate
                        val minsLeft = (hoursLeft * 60f).roundToInt()
                        if (minsLeft in 1..1440) {
                            estMinutesRemaining = minsLeft
                        }
                    }
                }
            }
        }

        return ThermalBatterySummary(
            samples = validTempSamples,
            currentTempC = activeTemp,
            minTempC = minTemp,
            maxTempC = maxTemp,
            tempRatePerMin = tempRatePerMin,
            trend = trend,
            cooldownMinutesToTarget = cooldownMinutes,
            drainRatePercentPerHour = drainRatePerHour,
            estimatedMinutesRemaining = estMinutesRemaining,
            isCharging = isCharging
        )
    }
}
