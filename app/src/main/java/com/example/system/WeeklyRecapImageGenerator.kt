package com.example.system

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import com.example.R
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import kotlin.math.roundToInt

object WeeklyRecapImageGenerator {

    private const val CARD_WIDTH = 1080
    private const val CARD_HEIGHT = 1350

    fun createWeeklyRecapPngFile(
        context: Context,
        summary: WeeklyGoalsSummary
    ): File? {
        return try {
            val bitmap = renderWeeklyRecapBitmap(context, summary)
            val file = File(context.cacheDir, "playvitals_weekly_recap_${System.currentTimeMillis()}.png")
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

    fun renderWeeklyRecapBitmap(
        context: Context,
        summary: WeeklyGoalsSummary
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(CARD_WIDTH, CARD_HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val accentGreen = Color.parseColor("#30D158")
        val accentCyan = Color.parseColor("#38BDF8")
        val accentPurple = Color.parseColor("#A78BFA")
        val textWhite = Color.parseColor("#F8FAFC")
        val textMuted = Color.parseColor("#94A3B8")
        val cardFill = Color.parseColor("#111827")
        val cardBorder = Color.parseColor("#263244")

        val primaryAccent = if (summary.isGoalMet) accentGreen else accentCyan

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

        // Halo behind central progress ring
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                CARD_WIDTH / 2f, 430f, 340f,
                intArrayOf(adjustAlpha(primaryAccent, 0.24f), Color.TRANSPARENT),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(CARD_WIDTH / 2f, 430f, 340f, glowPaint)

        // Outer frame
        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = adjustAlpha(primaryAccent, 0.35f)
        }
        canvas.drawRoundRect(RectF(28f, 28f, CARD_WIDTH - 28f, CARD_HEIGHT - 28f), 42f, 42f, framePaint)

        val boldType = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        val monoBoldType = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)

        // Brand Header
        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = boldType
            textSize = 32f
            color = accentGreen
            letterSpacing = 0.14f
        }
        canvas.drawText(context.getString(R.string.app_name).uppercase(Locale.getDefault()), 72f, 98f, brandPaint)

        // Badge Pill
        val badgeText = context.getString(R.string.recap_card_badge_title)
        val badgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = boldType
            textSize = 20f
            color = primaryAccent
            letterSpacing = 0.1f
        }
        val badgeWidth = badgeTextPaint.measureText(badgeText) + 42f
        val badgeRect = RectF(CARD_WIDTH - 72f - badgeWidth, 64f, CARD_WIDTH - 72f, 108f)
        canvas.drawRoundRect(badgeRect, 22f, 22f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = adjustAlpha(primaryAccent, 0.14f)
        })
        canvas.drawRoundRect(badgeRect, 22f, 22f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            color = adjustAlpha(primaryAccent, 0.55f)
        })
        canvas.drawText(badgeText, badgeRect.left + 21f, 93f, badgeTextPaint)

        // Subtitle
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = boldType
            textSize = 40f
            color = textWhite
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(context.getString(R.string.goals_section_title), CARD_WIDTH / 2f, 184f, subtitlePaint)

        val playedText = formatDuration(context, summary.weeklyPlaytimeMinutes)
        val goalText = formatDuration(context, summary.weeklyGoalMinutes)
        val goalSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = monoBoldType
            textSize = 24f
            color = textMuted
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            context.getString(R.string.goals_progress_fmt, playedText, goalText),
            CARD_WIDTH / 2f,
            228f,
            goalSubPaint
        )

        // Central Playtime Progress Ring
        val ringCenterX = CARD_WIDTH / 2f
        val ringCenterY = 430f
        val ringRadius = 148f
        val ringBounds = RectF(
            ringCenterX - ringRadius,
            ringCenterY - ringRadius,
            ringCenterX + ringRadius,
            ringCenterY + ringRadius
        )
        canvas.drawArc(
            ringBounds,
            0f,
            360f,
            false,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 26f
                color = Color.parseColor("#1E293B")
                strokeCap = Paint.Cap.ROUND
            }
        )
        val sweep = summary.progressFraction.coerceIn(0f, 1f) * 360f
        if (sweep > 0f) {
            canvas.drawArc(
                ringBounds,
                -90f,
                sweep,
                false,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 26f
                    color = primaryAccent
                    strokeCap = Paint.Cap.ROUND
                }
            )
        }

        val pct = (summary.progressFraction * 100f).roundToInt().coerceIn(0, 100)
        val pctPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = monoBoldType
            textSize = 96f
            color = textWhite
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("$pct%", ringCenterX, ringCenterY + 26f, pctPaint)

        val statusText = if (summary.isGoalMet) {
            context.getString(R.string.goals_goal_met)
        } else {
            context.getString(R.string.goals_target_label)
        }
        val statusPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = boldType
            textSize = 22f
            color = primaryAccent
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.08f
        }
        canvas.drawText(statusText, ringCenterX, ringCenterY + 72f, statusPaint)

        // 3 Recap Metric Cards
        val cardTop = 640f
        val cardHeight = 160f
        val gap = 24f
        val totalCardsW = CARD_WIDTH - 144f
        val singleW = (totalCardsW - gap * 2) / 3f
        val dash = context.getString(R.string.goals_no_game_yet)

        drawMetricCard(
            canvas = canvas,
            rect = RectF(72f, cardTop, 72f + singleW, cardTop + cardHeight),
            label = context.getString(R.string.goals_stat_sessions),
            value = "${summary.weeklySessionCount}",
            accent = accentCyan,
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
            label = context.getString(R.string.goals_stat_avg_score),
            value = if (summary.weeklySessionCount > 0) "${summary.weeklyAvgScore}" else dash,
            accent = accentPurple,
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
            label = context.getString(R.string.goals_stat_best_score),
            value = if (summary.weeklySessionCount > 0) "${summary.weeklyBestScore}" else dash,
            accent = accentGreen,
            cardFill = cardFill,
            cardBorder = cardBorder,
            boldType = boldType,
            monoType = monoBoldType,
            textWhite = textWhite,
            textMuted = textMuted
        )

        // Top Game & Milestone Badges Container
        val badgesCardRect = RectF(72f, 832f, CARD_WIDTH - 72f, 1212f)
        canvas.drawRoundRect(badgesCardRect, 28f, 28f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cardFill })
        canvas.drawRoundRect(badgesCardRect, 28f, 28f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            color = cardBorder
        })

        // Top Game Row
        val topLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = boldType
            textSize = 20f
            color = textMuted
            letterSpacing = 0.08f
        }
        canvas.drawText(context.getString(R.string.goals_stat_top_game), 108f, 886f, topLabelPaint)

        val topGameName = summary.topGameTitle?.takeIf { it.isNotBlank() } ?: dash
        val topGamePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = boldType
            textSize = 30f
            color = textWhite
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText(
            ellipsize(topGameName, topGamePaint, 560f),
            CARD_WIDTH - 108f,
            890f,
            topGamePaint
        )

        canvas.drawLine(
            108f, 922f, CARD_WIDTH - 108f, 922f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cardBorder; strokeWidth = 2f }
        )

        // Badges Header
        canvas.drawText(context.getString(R.string.goals_badges_title), 108f, 968f, topLabelPaint)
        val badgeCountPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = monoBoldType
            textSize = 22f
            color = accentCyan
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText(
            context.getString(R.string.goals_badges_unlocked_fmt, summary.unlockedBadgeCount, summary.badges.size),
            CARD_WIDTH - 108f,
            968f,
            badgeCountPaint
        )

        // Draw 2x4 badge grid inside container
        val cellGapX = 18f
        val cellGapY = 14f
        val innerW = (CARD_WIDTH - 216f - cellGapX) / 2f
        val cellH = 46f
        val startY = 994f
        summary.badges.forEachIndexed { idx, badge ->
            val col = idx % 2
            val row = idx / 2
            val left = 108f + col * (innerW + cellGapX)
            val top = startY + row * (cellH + cellGapY)
            val r = RectF(left, top, left + innerW, top + cellH)
            val fill = if (badge.unlocked) adjustAlpha(accentCyan, 0.16f) else Color.parseColor("#182032")
            val stroke = if (badge.unlocked) adjustAlpha(accentCyan, 0.6f) else cardBorder
            canvas.drawRoundRect(r, 14f, 14f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fill })
            canvas.drawRoundRect(r, 14f, 14f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 1.8f
                color = stroke
            })
            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = boldType
                textSize = 20f
                color = if (badge.unlocked) textWhite else textMuted
            }
            val prefix = if (badge.unlocked) "★ " else "• "
            val label = ellipsize(prefix + context.getString(badge.id.titleRes), titlePaint, innerW - 28f)
            canvas.drawText(label, left + 16f, top + 30f, titlePaint)
        }

        // Bottom Footer
        canvas.drawLine(
            72f, 1252f, CARD_WIDTH - 72f, 1252f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = adjustAlpha(cardBorder, 0.9f); strokeWidth = 2f }
        )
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

    private fun formatDuration(context: Context, minutes: Int): String {
        val safe = minutes.coerceAtLeast(0)
        return if (safe >= 60) {
            context.getString(R.string.unit_hours_minutes_fmt, safe / 60, safe % 60)
        } else {
            context.getString(R.string.unit_minutes_fmt, safe)
        }
    }

    private fun drawMetricCard(
        canvas: Canvas,
        rect: RectF,
        label: String,
        value: String,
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
        val clipped = ellipsize(label.uppercase(Locale.getDefault()), labelPaint, rect.width() - 28f)
        canvas.drawText(clipped, rect.centerX(), rect.top + 48f, labelPaint)

        val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = monoType
            textSize = 50f
            color = textWhite
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(value, rect.centerX(), rect.top + 114f, valPaint)

        val barRect = RectF(rect.left + 28f, rect.bottom - 22f, rect.right - 28f, rect.bottom - 14f)
        canvas.drawRoundRect(barRect, 4f, 4f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent })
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
