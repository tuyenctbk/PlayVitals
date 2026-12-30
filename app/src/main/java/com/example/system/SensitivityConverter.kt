package com.example.system

import kotlin.math.roundToInt

enum class FpsGameSensitivity(
    val displayName: String,
    val yawDegPerCount: Double
) {
    VALORANT("Valorant", 0.07),
    CS2("CS2 / CS:GO", 0.022),
    APEX_LEGENDS("Apex Legends", 0.022),
    OVERWATCH_2("Overwatch 2", 0.0066),
    FORTNITE("Fortnite", 0.005555),
    COD_WARZONE("COD / Warzone", 0.0066),
    R6_SIEGE("R6 Siege", 0.005729578),
    PUBG("PUBG", 0.002222)
}

data class SensitivityConversionResult(
    val convertedSensitivity: Double,
    val eDpi: Double,
    val cmPer360: Double,
    val inchesPer360: Double
)

object SensitivityConverter {

    private const val CM_PER_INCH = 2.54

    fun convert(
        sourceGame: FpsGameSensitivity,
        targetGame: FpsGameSensitivity,
        sourceSensitivity: Double,
        sourceDpi: Int,
        targetDpi: Int = sourceDpi
    ): SensitivityConversionResult? {
        if (sourceSensitivity <= 0.0 || sourceDpi <= 0 || targetDpi <= 0) return null
        val degreesPerInchSource = sourceDpi * sourceSensitivity * sourceGame.yawDegPerCount
        if (degreesPerInchSource <= 0.0) return null

        val inchesPer360 = 360.0 / degreesPerInchSource
        val cmPer360 = inchesPer360 * CM_PER_INCH
        val convertedSensitivity = (sourceSensitivity * sourceGame.yawDegPerCount * sourceDpi) /
            (targetGame.yawDegPerCount * targetDpi)
        val eDpi = convertedSensitivity * targetDpi

        return SensitivityConversionResult(
            convertedSensitivity = (convertedSensitivity * 1000.0).roundToInt() / 1000.0,
            eDpi = (eDpi * 10.0).roundToInt() / 10.0,
            cmPer360 = (cmPer360 * 100.0).roundToInt() / 100.0,
            inchesPer360 = (inchesPer360 * 100.0).roundToInt() / 100.0
        )
    }
}
