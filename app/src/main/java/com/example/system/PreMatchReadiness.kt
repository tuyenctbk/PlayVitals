package com.example.system

import com.example.data.model.HudSettings
import kotlin.math.roundToInt

enum class ReadinessGrade {
    READY,
    CAUTION,
    NOT_READY
}

data class PreMatchReadinessResult(
    val score: Int,
    val grade: ReadinessGrade,
    val ramScore: Int,
    val thermalScore: Int,
    val pingScore: Int,
    val batteryScore: Int,
    val needsRamBoost: Boolean,
    val needsCooling: Boolean,
    val needsBetterNetwork: Boolean,
    val isBatteryLow: Boolean
)

object PreMatchReadiness {

    fun evaluate(
        stats: LiveDeviceStats,
        hudSettings: HudSettings = HudSettings()
    ): PreMatchReadinessResult {
        val ramWarn = hudSettings.warnLowRamThreshold.coerceIn(5, 45)
        val tempWarn = hudSettings.warnHighTempThreshold.coerceIn(32f, 50f)
        val pingWarn = hudSettings.warnHighPingThreshold.coerceIn(40, 200)

        val ramScore = when {
            stats.freeRamPercent <= 0 -> 70
            stats.freeRamPercent >= 40 -> 100
            stats.freeRamPercent >= ramWarn -> {
                val ratio = (stats.freeRamPercent - ramWarn).toFloat() / (40 - ramWarn).coerceAtLeast(1)
                (65 + ratio * 35f).roundToInt().coerceIn(65, 100)
            }
            else -> ((stats.freeRamPercent.toFloat() / ramWarn.coerceAtLeast(1)) * 60f).roundToInt().coerceIn(20, 60)
        }

        val thermalScore = when {
            stats.batteryTempC <= 0f -> 85
            stats.batteryTempC <= 34f -> 100
            stats.batteryTempC < tempWarn -> {
                val ratio = (tempWarn - stats.batteryTempC) / (tempWarn - 34f).coerceAtLeast(1f)
                (65 + ratio * 35f).roundToInt().coerceIn(65, 100)
            }
            else -> {
                val over = (stats.batteryTempC - tempWarn) * 10f
                (58f - over).roundToInt().coerceIn(15, 58)
            }
        }

        val pingScore = when {
            stats.networkLatencyMs <= 0 -> 75
            stats.networkLatencyMs <= 35 -> 100
            stats.networkLatencyMs < pingWarn -> {
                val ratio = (pingWarn - stats.networkLatencyMs).toFloat() / (pingWarn - 35).coerceAtLeast(1)
                (65 + ratio * 35f).roundToInt().coerceIn(65, 100)
            }
            else -> {
                val over = (stats.networkLatencyMs - pingWarn) * 0.45f
                (58f - over).roundToInt().coerceIn(15, 58)
            }
        }

        val batteryScore = when {
            stats.batteryLevel <= 0 -> 85
            stats.batteryLevel >= 40 || stats.isCharging -> 100
            stats.batteryLevel >= 20 -> 75
            else -> 40
        }

        val weighted = (ramScore * 0.30f + thermalScore * 0.30f + pingScore * 0.25f + batteryScore * 0.15f)
            .roundToInt()
            .coerceIn(0, 100)

        val needsRamBoost = stats.freeRamPercent in 1 until (ramWarn + 6)
        val needsCooling = stats.batteryTempC >= tempWarn
        val needsBetterNetwork = stats.networkLatencyMs >= pingWarn
        val isBatteryLow = stats.batteryLevel in 1..20 && !stats.isCharging

        val grade = when {
            weighted >= 80 && !needsCooling && !needsBetterNetwork -> ReadinessGrade.READY
            weighted >= 60 -> ReadinessGrade.CAUTION
            else -> ReadinessGrade.NOT_READY
        }

        return PreMatchReadinessResult(
            score = weighted,
            grade = grade,
            ramScore = ramScore,
            thermalScore = thermalScore,
            pingScore = pingScore,
            batteryScore = batteryScore,
            needsRamBoost = needsRamBoost,
            needsCooling = needsCooling,
            needsBetterNetwork = needsBetterNetwork,
            isBatteryLow = isBatteryLow
        )
    }
}
