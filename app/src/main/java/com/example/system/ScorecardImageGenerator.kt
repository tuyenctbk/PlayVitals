package com.example.system

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import com.example.R
import com.example.data.model.GameSession
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ScorecardImageGenerator {

    private const val CARD_WIDTH = 1080
    private const val CARD_HEIGHT = 1350

    fun createScorecardPngFile(context: Context, session: GameSession): File? {
        return try {
            val bitmap = renderScorecardBitmap(context, session)
            val safeName = session.gameTitle
                .lowercase(Locale.US)
                .replace(Regex("[^a-z0-9]+"), "_")
                .trim('_')
                .ifBlank { "session" }
            val file = File(context.cacheDir, "playvitals_scorecard_${safeName}_${session.startTime}.png")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 96, out)
            }
            bitmap.recycle()
            file
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun renderScorecardBitmap(context: Context, session: GameSession): Bitmap {
        val bitmap = Bitmap.createBitmap(CARD_WIDTH, CARD_HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val accentGreen = Color.parseColor("#30D158")
        val accentCyan = Color.parseColor("#38BDF8")
        val accentAmber = Color.parseColor("#F59E0B")
        val accentRed = Color.parseColor("#EF4444")
        val accentPurple = Color.parseColor("#A78BFA")
        val textWhite = Color.parseColor("#F8FAFC")
        val textMuted = Color.parseColor("#94A3B8")
        val cardFill = Color.parseColor("#111827")
        val cardBorder = Color.parseColor("#263244")

        val overallColor = when {
            session.overallScore >= 80 -> accentGreen
            session.overallScore >= 60 -> accentAmber
            else -> accentRed
        }

        // Background gradient
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, CARD_WIDTH.toFloat(), CARD_HEIGHT.toFloat(),
                intArrayOf(
                    Color.parseColor("#070B14"),
                    Color.parseColor("#0F172A"),
                    Color.parseColor("#090E1A")
                ),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, CARD_WIDTH.toFloat(), CARD_HEIGHT.toFloat(), bgPaint)

        // Subtle glow halo behind score ring
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = android.graphics.RadialGradient(
                CARD_WIDTH / 2f, 470f, 340f,
                intArrayOf(adjustAlpha(overallColor, 0.24f), Color.TRANSPARENT),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(CARD_WIDTH / 2f, 470f, 340f, glowPaint)

        // Outer border frame
        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = adjustAlpha(overallColor, 0.35f)
        }
        canvas.drawRoundRect(RectF(28f, 28f, CARD_WIDTH - 28f, CARD_HEIGHT - 28f), 42f, 42f, framePaint)

        val boldType = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        val monoBoldType = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        val regularType = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)

        // Top Header Bar
        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = boldType
            textSize = 32f
            color = accentGreen
            letterSpacing = 0.14f
        }
        canvas.drawText(context.getString(R.string.app_name).uppercase(Locale.getDefault()), 72f, 98f, brandPaint)

        val badgeText = context.getString(R.string.scorecard_badge_title)
        val badgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = boldType
            textSize = 20f
            color = accentCyan
            letterSpacing = 0.1f
        }
        val badgeWidth = badgeTextPaint.measureText(badgeText) + 42f
        val badgeRect = RectF(CARD_WIDTH - 72f - badgeWidth, 64f, CARD_WIDTH - 72f, 108f)
        val badgeBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = adjustAlpha(accentCyan, 0.14f)
        }
        val badgeBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            color = adjustAlpha(accentCyan, 0.55f)
        }
        canvas.drawRoundRect(badgeRect, 22f, 22f, badgeBgPaint)
        canvas.drawRoundRect(badgeRect, 22f, 22f, badgeBorderPaint)
        canvas.drawText(badgeText, badgeRect.left + 21f, 93f, badgeTextPaint)

        // Game Title & Date
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = boldType
            textSize = 56f
            color = textWhite
            textAlign = Paint.Align.CENTER
        }
        val gameTitle = ellipsize(session.gameTitle, titlePaint, CARD_WIDTH - 144f)
        canvas.drawText(gameTitle, CARD_WIDTH / 2f, 194f, titlePaint)

        val mins = (session.durationMillis / 60_000L).coerceAtLeast(1L).toInt()
        val dateStr = SimpleDateFormat("MMM d, yyyy • h:mm a", Locale.getDefault()).format(Date(session.startTime))
        val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = monoBoldType
            textSize = 24f
            color = textMuted
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            context.getString(R.string.session_played_header_fmt, mins, dateStr),
            CARD_WIDTH / 2f,
            238f,
            metaPaint
        )

        // Central Score Ring
        val ringCenterX = CARD_WIDTH / 2f
        val ringCenterY = 470f
        val ringRadius = 152f
        val ringBounds = RectF(
            ringCenterX - ringRadius,
            ringCenterY - ringRadius,
            ringCenterX + ringRadius,
            ringCenterY + ringRadius
        )
        val ringTrackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 26f
            color = Color.parseColor("#1E293B")
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawArc(ringBounds, 0f, 360f, false, ringTrackPaint)

        val ringProgressPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 26f
            color = overallColor
            strokeCap = Paint.Cap.ROUND
        }
        val sweep = (session.overallScore.coerceIn(0, 100) / 100f) * 360f
        canvas.drawArc(ringBounds, -90f, sweep, false, ringProgressPaint)

        val scorePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = monoBoldType
            textSize = 112f
            color = textWhite
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("${session.overallScore}", ringCenterX, ringCenterY + 34f, scorePaint)

        val scoreSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = boldType
            textSize = 22f
            color = textMuted
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.12f
        }
        canvas.drawText("/ 100", ringCenterX, ringCenterY + 76f, scoreSubPaint)

        val verdictText = when {
            session.overallScore >= 80 -> context.getString(R.string.optimal_session)
            session.overallScore >= 60 -> context.getString(R.string.mixed_session)
            else -> context.getString(R.string.heavy_load_session)
        }.uppercase(Locale.getDefault())
        val verdictPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = boldType
            textSize = 28f
            color = overallColor
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.08f
        }
        canvas.drawText(verdictText, ringCenterX, 686f, verdictPaint)

        // 3 Score Sub-cards
        val cardTop = 736f
        val cardHeight = 166f
        val gap = 24f
        val totalCardsW = CARD_WIDTH - 144f
        val singleW = (totalCardsW - gap * 2) / 3f

        val unavailable = context.getString(R.string.val_unavailable)
        drawMetricCard(
            canvas = canvas,
            rect = RectF(72f, cardTop, 72f + singleW, cardTop + cardHeight),
            label = context.getString(R.string.ping_stability_title),
            value = if (session.pingScore > 0) "${session.pingScore}" else unavailable,
            score = session.pingScore,
            accent = if (session.pingScore >= 70) accentCyan else accentAmber,
            cardFill = cardFill,
            cardBorder = cardBorder,
            boldType = boldType,
            monoType = monoBoldType,
            textWhite = textWhite,
            textMuted = textMuted
        )
        drawMetricCard(
            canvas = canvas,
            rect = RectF(72f + singleW + gap, cardTop, 72f + singleW * 2 + gap, cardTop + cardHeight),
            label = context.getString(R.string.memory_title),
            value = "${session.memoryScore}",
            score = session.memoryScore,
            accent = if (session.memoryScore >= 70) accentPurple else accentAmber,
            cardFill = cardFill,
            cardBorder = cardBorder,
            boldType = boldType,
            monoType = monoBoldType,
            textWhite = textWhite,
            textMuted = textMuted
        )
        drawMetricCard(
            canvas = canvas,
            rect = RectF(72f + (singleW + gap) * 2, cardTop, CARD_WIDTH - 72f, cardTop + cardHeight),
            label = context.getString(R.string.battery_temp_title),
            value = if (session.tempScore > 0) "${session.tempScore}" else unavailable,
            score = session.tempScore,
            accent = if (session.tempScore >= 70) accentGreen else accentAmber,
            cardFill = cardFill,
            cardBorder = cardBorder,
            boldType = boldType,
            monoType = monoBoldType,
            textWhite = textWhite,
            textMuted = textMuted
        )

        // Raw Telemetry Grid Card
        val gridRect = RectF(72f, 934f, CARD_WIDTH - 72f, 1138f)
        val gridBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cardFill }
        val gridBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            color = cardBorder
        }
        canvas.drawRoundRect(gridRect, 28f, 28f, gridBgPaint)
        canvas.drawRoundRect(gridRect, 28f, 28f, gridBorderPaint)

        val pingVal = if (session.avgLatencyMs > 0) context.getString(R.string.unit_ms_fmt, session.avgLatencyMs) else unavailable
        val jitterVal = if (session.avgLatencyMs > 0) context.getString(R.string.unit_ms_fmt, session.pingJitterMs) else unavailable
        val ramVal = "${session.minFreeRamPercent}%"
        val tempVal = if (session.peakBatteryTempC > 0f) {
            String.format(Locale.getDefault(), "%.1f°C", session.peakBatteryTempC)
        } else unavailable

        val halfW = gridRect.width() / 2f
        drawStatCell(canvas, gridRect.left + 36f, gridRect.top + 60f, context.getString(R.string.session_compare_metric_ping), pingVal, accentCyan, boldType, monoBoldType, textMuted)
        drawStatCell(canvas, gridRect.left + halfW + 24f, gridRect.top + 60f, context.getString(R.string.session_compare_metric_jitter), jitterVal, textWhite, boldType, monoBoldType, textMuted)
        drawStatCell(canvas, gridRect.left + 36f, gridRect.top + 150f, context.getString(R.string.session_compare_metric_ram), ramVal, accentPurple, boldType, monoBoldType, textMuted)
        drawStatCell(canvas, gridRect.left + halfW + 24f, gridRect.top + 150f, context.getString(R.string.session_compare_metric_temp), tempVal, if (session.peakBatteryTempC > 38f) accentAmber else accentGreen, boldType, monoBoldType, textMuted)

        // Optional Match Notes footer strip
        val noteLine = session.notes.trim().takeIf { it.isNotEmpty() }
            ?: session.summaryText.trim()
        if (noteLine.isNotEmpty()) {
            val notePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = regularType
                textSize = 24f
                color = Color.parseColor("#CBD5E1")
                textAlign = Paint.Align.CENTER
            }
            val clipped = ellipsize(noteLine, notePaint, CARD_WIDTH - 160f)
            canvas.drawText(clipped, CARD_WIDTH / 2f, 1212f, notePaint)
        }

        // Bottom Footer
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = adjustAlpha(cardBorder, 0.9f)
            strokeWidth = 2f
        }
        canvas.drawLine(72f, 1252f, CARD_WIDTH - 72f, 1252f, dividerPaint)

        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = boldType
            textSize = 20f
            color = textMuted
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.08f
        }
        canvas.drawText(context.getString(R.string.scorecard_footer_brand), CARD_WIDTH / 2f, 1296f, footerPaint)

        return bitmap
    }

    private fun drawMetricCard(
        canvas: Canvas,
        rect: RectF,
        label: String,
        value: String,
        score: Int,
        accent: Int,
        cardFill: Int,
        cardBorder: Int,
        boldType: Typeface,
        monoType: Typeface,
        textWhite: Int,
        textMuted: Int
    ) {
        canvas.drawRoundRect(rect, 24f, 24f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cardFill })
        canvas.drawRoundRect(rect, 24f, 24f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            color = cardBorder
        })

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = boldType
            textSize = 18f
            color = textMuted
            textAlign = Paint.Align.CENTER
        }
        val clippedLabel = ellipsize(label.uppercase(Locale.getDefault()), labelPaint, rect.width() - 28f)
        canvas.drawText(clippedLabel, rect.centerX(), rect.top + 46f, labelPaint)

        val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = monoType
            textSize = 48f
            color = textWhite
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(value, rect.centerX(), rect.top + 108f, valPaint)

        val barLeft = rect.left + 26f
        val barRight = rect.right - 26f
        val barTop = rect.bottom - 30f
        val barRect = RectF(barLeft, barTop, barRight, barTop + 10f)
        canvas.drawRoundRect(barRect, 5f, 5f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
        })
        if (score > 0) {
            val fillRight = barLeft + (barRight - barLeft) * (score.coerceIn(0, 100) / 100f)
            canvas.drawRoundRect(
                RectF(barLeft, barTop, fillRight, barTop + 10f),
                5f,
                5f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent }
            )
        }
    }

    private fun drawStatCell(
        canvas: Canvas,
        x: Float,
        y: Float,
        label: String,
        value: String,
        valueColor: Int,
        boldType: Typeface,
        monoType: Typeface,
        labelColor: Int
    ) {
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = boldType
            textSize = 18f
            color = labelColor
            letterSpacing = 0.06f
        }
        canvas.drawText(label.uppercase(Locale.getDefault()), x, y - 22f, labelPaint)
        val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = monoType
            textSize = 36f
            color = valueColor
        }
        canvas.drawText(value, x, y + 18f, valPaint)
    }

    private fun ellipsize(text: String, paint: Paint, maxWidth: Float): String {
        if (paint.measureText(text) <= maxWidth) return text
        var end = text.length
        while (end > 1 && paint.measureText(text.substring(0, end) + "…") > maxWidth) {
            end--
        }
        return text.substring(0, end).trimEnd() + "…"
    }

    private fun adjustAlpha(color: Int, factor: Float): Int {
        val alpha = (Color.alpha(color) * factor).toInt().coerceIn(0, 255)
        return Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color))
    }
}
