package com.example.system

import androidx.compose.ui.geometry.Offset
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

enum class TouchTier {
    STANDARD_60HZ,
    SMOOTH_120HZ,
    ESPORTS_240HZ_PLUS
}

data class TouchSampleSnapshot(
    val liveHz: Int = 0,
    val peakHz: Int = 0,
    val avgIntervalMs: Float = 0f,
    val minIntervalMs: Float = 0f,
    val edgeReachPercent: Int = 0,
    val minEdgeMarginDp: Float = 0f,
    val totalSamples: Int = 0,
    val tier: TouchTier = TouchTier.STANDARD_60HZ,
    val recentPoints: List<Offset> = emptyList()
)

object TouchHardwareAnalyzer {

    private const val MIN_SAMPLE_DELTA_MS = 1L
    private const val MAX_SAMPLE_DELTA_MS = 120L

    fun computeHzFromInterval(intervalMs: Float): Int {
        if (intervalMs <= 0.5f) return 0
        return (1000f / intervalMs).roundToInt().coerceIn(15, 1000)
    }

    fun computeIntervalHz(intervalsMs: List<Long>): Int {
        val valid = intervalsMs.filter { it in MIN_SAMPLE_DELTA_MS..MAX_SAMPLE_DELTA_MS }
        if (valid.isEmpty()) return 0
        // Use 20% trimmed mean to eliminate OS dispatch jitter spikes
        val sorted = valid.sorted()
        val trimCount = (sorted.size * 0.15f).toInt()
        val trimmed = if (sorted.size >= 6 && trimCount > 0) {
            sorted.subList(trimCount, sorted.size - trimCount)
        } else {
            sorted
        }
        val avg = trimmed.average().toFloat()
        return computeHzFromInterval(avg)
    }

    fun classifyTier(peakHz: Int): TouchTier {
        return when {
            peakHz >= 200 -> TouchTier.ESPORTS_240HZ_PLUS
            peakHz >= 100 -> TouchTier.SMOOTH_120HZ
            else -> TouchTier.STANDARD_60HZ
        }
    }

    fun computeEdgeDeadzone(
        positions: List<Offset>,
        widthPx: Float,
        heightPx: Float,
        density: Float
    ): Pair<Int, Float> {
        if (positions.isEmpty() || widthPx <= 0f || heightPx <= 0f || density <= 0f) {
            return 0 to 0f
        }

        var minLeftPx = widthPx
        var minRightPx = widthPx
        var minTopPx = heightPx
        var minBottomPx = heightPx

        for (pos in positions) {
            val leftDist = pos.x.coerceAtLeast(0f)
            val rightDist = (widthPx - pos.x).coerceAtLeast(0f)
            val topDist = pos.y.coerceAtLeast(0f)
            val bottomDist = (heightPx - pos.y).coerceAtLeast(0f)

            if (leftDist < minLeftPx) minLeftPx = leftDist
            if (rightDist < minRightPx) minRightPx = rightDist
            if (topDist < minTopPx) minTopPx = topDist
            if (bottomDist < minBottomPx) minBottomPx = bottomDist
        }

        val minMarginPx = minOf(minLeftPx, minRightPx, minTopPx, minBottomPx)
        val minMarginDp = ((minMarginPx / density) * 10f).roundToInt() / 10f

        // Check reach into 4 edge proximity zones (within 15% of each boundary)
        val edgeToleranceX = widthPx * 0.15f
        val edgeToleranceY = heightPx * 0.15f
        var reachedEdges = 0
        if (minLeftPx <= edgeToleranceX) reachedEdges++
        if (minRightPx <= edgeToleranceX) reachedEdges++
        if (minTopPx <= edgeToleranceY) reachedEdges++
        if (minBottomPx <= edgeToleranceY) reachedEdges++

        val coveragePercent = ((reachedEdges * 100f) / 4f).roundToInt().coerceIn(0, 100)
        return coveragePercent to minMarginDp
    }
}
