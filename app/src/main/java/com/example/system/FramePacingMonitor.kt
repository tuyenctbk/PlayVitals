package com.example.system

import android.os.Handler
import android.os.Looper
import android.view.Choreographer
import kotlin.math.roundToInt

enum class FrameStabilityGrade {
    SMOOTH,
    MINOR_JANK,
    STUTTERING
}

data class FramePacingSnapshot(
    val fps: Int = 0,
    val avgFrameTimeMs: Float = 0f,
    val p95FrameTimeMs: Float = 0f,
    val jankPercent: Int = 0,
    val targetRefreshHz: Int = 60,
    val recentFrameTimesMs: List<Float> = emptyList(),
    val grade: FrameStabilityGrade = FrameStabilityGrade.SMOOTH
)

object FramePacingAnalyzer {

    private const val MAX_FRAME_DELTA_MS = 250f
    private const val MIN_FRAME_DELTA_MS = 1f

    fun computeSnapshot(
        frameDeltasMs: List<Float>,
        targetRefreshHz: Int = 60,
        barSampleCount: Int = 20
    ): FramePacingSnapshot {
        val safeTargetHz = targetRefreshHz.coerceIn(30, 240)
        val valid = frameDeltasMs.filter { it in MIN_FRAME_DELTA_MS..MAX_FRAME_DELTA_MS }
        if (valid.isEmpty()) {
            return FramePacingSnapshot(targetRefreshHz = safeTargetHz)
        }

        val avgMs = valid.average().toFloat().coerceAtLeast(MIN_FRAME_DELTA_MS)
        val measuredFps = (1000f / avgMs).roundToInt().coerceIn(1, safeTargetHz)

        val sorted = valid.sorted()
        val p95Idx = ((sorted.size - 1) * 0.95f).roundToInt().coerceIn(0, sorted.lastIndex)
        val p95Ms = sorted[p95Idx]

        val budgetMs = 1000f / safeTargetHz.toFloat()
        val jankThresholdMs = budgetMs * 1.35f
        val jankCount = valid.count { it > jankThresholdMs }
        val jankPercent = ((jankCount * 100f) / valid.size.toFloat()).roundToInt().coerceIn(0, 100)

        val grade = when {
            jankPercent >= 15 || measuredFps < (safeTargetHz * 0.72f) -> FrameStabilityGrade.STUTTERING
            jankPercent >= 5 || measuredFps < (safeTargetHz * 0.88f) -> FrameStabilityGrade.MINOR_JANK
            else -> FrameStabilityGrade.SMOOTH
        }

        return FramePacingSnapshot(
            fps = measuredFps,
            avgFrameTimeMs = (avgMs * 10f).roundToInt() / 10f,
            p95FrameTimeMs = (p95Ms * 10f).roundToInt() / 10f,
            jankPercent = jankPercent,
            targetRefreshHz = safeTargetHz,
            recentFrameTimesMs = valid.takeLast(barSampleCount.coerceAtLeast(1)),
            grade = grade
        )
    }
}

class FramePacingMonitor(
    private val targetRefreshHzProvider: () -> Int,
    private val onSnapshotUpdated: (FramePacingSnapshot) -> Unit
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var choreographer: Choreographer? = null
    private var isRunning = false
    private var lastFrameTimeNs = 0L
    private var lastEmitTimeMs = 0L
    private val frameDeltasMs = ArrayDeque<Float>(MAX_WINDOW_FRAMES)

    private val frameCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            if (!isRunning) return
            if (lastFrameTimeNs > 0L && frameTimeNanos > lastFrameTimeNs) {
                val deltaMs = (frameTimeNanos - lastFrameTimeNs) / 1_000_000f
                if (deltaMs in 1f..250f) {
                    if (frameDeltasMs.size >= MAX_WINDOW_FRAMES) {
                        frameDeltasMs.removeFirst()
                    }
                    frameDeltasMs.addLast(deltaMs)
                }
            }
            lastFrameTimeNs = frameTimeNanos

            val nowMs = frameTimeNanos / 1_000_000L
            if (nowMs - lastEmitTimeMs >= EMIT_INTERVAL_MS && frameDeltasMs.isNotEmpty()) {
                lastEmitTimeMs = nowMs
                val snapshot = FramePacingAnalyzer.computeSnapshot(
                    frameDeltasMs = frameDeltasMs.toList(),
                    targetRefreshHz = targetRefreshHzProvider()
                )
                onSnapshotUpdated(snapshot)
            }

            if (isRunning) {
                choreographer?.postFrameCallback(this)
            }
        }
    }

    fun start() {
        if (isRunning) return
        isRunning = true
        lastFrameTimeNs = 0L
        lastEmitTimeMs = 0L
        frameDeltasMs.clear()
        mainHandler.post {
            if (!isRunning) return@post
            choreographer = Choreographer.getInstance()
            choreographer?.postFrameCallback(frameCallback)
        }
    }

    fun stop() {
        isRunning = false
        mainHandler.post {
            choreographer?.removeFrameCallback(frameCallback)
        }
    }

    companion object {
        private const val MAX_WINDOW_FRAMES = 60
        private const val EMIT_INTERVAL_MS = 500L
    }
}
