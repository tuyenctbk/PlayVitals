package com.example.system

import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

data class TrackingDrillState(
    val isActive: Boolean = false,
    val targetX: Float = 0.5f,
    val targetY: Float = 0.5f,
    val isPointerActive: Boolean = false,
    val isOnTarget: Boolean = false,
    val onTargetTicks: Int = 0,
    val totalTicks: Int = 0,
    val currentHoldStreakMs: Long = 0L,
    val bestHoldStreakMs: Long = 0L,
    val timeRemainingMs: Long = TrackingTargetEngine.DRILL_DURATION_MS,
    val lastAccuracyPercent: Int? = null,
    val lastBestStreakMs: Long? = null,
    val lastRankBadge: String? = null
) {
    val liveAccuracyPercent: Int
        get() = if (totalTicks <= 0) 0 else ((onTargetTicks * 100f) / totalTicks).toInt().coerceIn(0, 100)
}

object TrackingTargetEngine {

    const val DRILL_DURATION_MS = 20_000L
    const val DEFAULT_HIT_RADIUS_NORM = 0.135f

    /**
     * Computes smooth bounded normalized coordinates [0.16..0.84, 0.18..0.82]
     * using combined sinusoidal frequencies whose speed increases gently over time.
     */
    fun computeTargetPosition(elapsedMs: Long, phaseOffsetRad: Double = 0.0): Pair<Float, Float> {
        val sec = elapsedMs.coerceAtLeast(0L) / 1000.0
        val speedFactor = 1.0 + (sec / 20.0) * 0.42
        val t = sec * speedFactor + phaseOffsetRad
        val xNorm = 0.5 + 0.31 * sin(t * 1.45) + 0.05 * cos(t * 3.1)
        val yNorm = 0.5 + 0.28 * cos(t * 1.15) + 0.06 * sin(t * 2.65)
        return xNorm.toFloat().coerceIn(0.14f, 0.86f) to yNorm.toFloat().coerceIn(0.16f, 0.84f)
    }

    fun isPointOnTarget(
        pointerXNorm: Float,
        pointerYNorm: Float,
        targetXNorm: Float,
        targetYNorm: Float,
        hitRadiusNorm: Float = DEFAULT_HIT_RADIUS_NORM
    ): Boolean {
        val dist = hypot((pointerXNorm - targetXNorm).toDouble(), (pointerYNorm - targetYNorm).toDouble())
        return dist <= hitRadiusNorm.toDouble()
    }
}
