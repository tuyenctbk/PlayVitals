package com.example.system

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.R
import com.example.data.model.GameItem
import com.example.data.model.GameSession
import com.example.data.model.HudSettings
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ExportReportHelper {

    fun generateJsonReport(session: GameSession): String {
        val json = JSONObject().apply {
            put("reportId", "PV-${if (session.id != 0L) session.id else session.startTime}")
            put("gameTitle", session.gameTitle)
            put("packageName", session.packageName)
            put("timestampMillis", session.startTime)
            put("durationSeconds", (session.durationMillis / 1000L).coerceAtLeast(1))
            put("overallScore", session.overallScore)

            val scores = JSONObject().apply {
                put("pingScore", session.pingScore)
                put("memoryScore", session.memoryScore)
                put("tempScore", session.tempScore)
            }
            put("scores", scores)

            val metrics = JSONObject().apply {
                put("avgLatencyMs", session.avgLatencyMs)
                put("pingJitterMs", session.pingJitterMs)
                put("minFreeRamPercent", session.minFreeRamPercent)
                put("peakBatteryTempC", session.peakBatteryTempC)
            }
            put("metrics", metrics)

            put("summaryText", session.summaryText)
            put("exportedBy", "PlayVitals Android")
        }
        return json.toString(2)
    }

    fun createJsonReportFile(context: Context, session: GameSession): File? {
        return try {
            val jsonContent = generateJsonReport(session)
            val safeName = session.gameTitle.lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "session" }
            val fileName = "playvitals_report_${safeName}_${session.startTime}.json"
            val file = File(context.cacheDir, fileName)
            FileOutputStream(file).use { out ->
                out.write(jsonContent.toByteArray())
            }
            file
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun exportAndShareJson(context: Context, session: GameSession): File? {
        val file = createJsonReportFile(context, session) ?: return null
        shareFile(context, file, "application/json", context.getString(R.string.export_json_title))
        return file
    }

    fun createFullBackupJsonFile(
        context: Context,
        sessions: List<GameSession>,
        games: List<GameItem>,
        hudSettings: HudSettings
    ): File? {
        return try {
            val root = JSONObject().apply {
                put("exportedBy", "PlayVitals Android")
                put("exportedAtMillis", System.currentTimeMillis())
                put("hudSettings", JSONObject().apply {
                    put("isHudMasterEnabled", hudSettings.isHudMasterEnabled)
                    put("visualStyle", hudSettings.visualStyle.name)
                    put("themeMode", hudSettings.themeMode.name)
                    put("backgroundOpacity", hudSettings.backgroundOpacity.toDouble())
                    put("showFreeRam", hudSettings.showFreeRam)
                    put("showBatteryTemp", hudSettings.showBatteryTemp)
                    put("showBatteryLevel", hudSettings.showBatteryLevel)
                    put("showNetworkLatency", hudSettings.showNetworkLatency)
                    put("showScreenRefreshRate", hudSettings.showScreenRefreshRate)
                    put("warnLowRamThreshold", hudSettings.warnLowRamThreshold)
                    put("warnHighTempThreshold", hudSettings.warnHighTempThreshold.toDouble())
                    put("isAutoRefreshRateLimiterEnabled", hudSettings.isAutoRefreshRateLimiterEnabled)
                    put("lowBatteryRefreshRateThreshold", hudSettings.lowBatteryRefreshRateThreshold)
                })
                put("games", JSONArray().apply {
                    games.forEach { g ->
                        put(JSONObject().apply {
                            put("packageName", g.packageName)
                            put("title", g.displayName)
                            put("isInLauncher", g.isInLauncher)
                            put("isHudEnabled", g.isHudEnabled)
                            put("tagsCsv", g.tagsCsv)
                            put("totalPlaytimeMillis", g.totalPlaytimeMillis)
                            put("sessionCount", g.sessionCount)
                        })
                    }
                })
                put("sessions", JSONArray().apply {
                    sessions.forEach { s ->
                        put(JSONObject(generateJsonReport(s)))
                    }
                })
            }

            val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
            val file = File(context.cacheDir, "playvitals_backup_$stamp.json")
            FileOutputStream(file).use { out ->
                out.write(root.toString(2).toByteArray())
            }
            file
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun exportFullBackupJson(
        context: Context,
        sessions: List<GameSession>,
        games: List<GameItem>,
        hudSettings: HudSettings
    ): File? {
        val file = createFullBackupJsonFile(context, sessions, games, hudSettings) ?: return null
        shareFile(context, file, "application/json", context.getString(R.string.export_backup_title))
        return file
    }

    fun createPdfReportFile(context: Context, session: GameSession): File? {
        val pdfDocument = PdfDocument()
        return try {
            val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
            val page = pdfDocument.startPage(pageInfo)
            val canvas: Canvas = page.canvas

            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0F172A")
                textSize = 20f
                isFakeBoldText = true
            }

            val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#475569")
                textSize = 13f
                isFakeBoldText = true
            }

            val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#1E293B")
                textSize = 12f
            }

            val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#15803D")
                textSize = 15f
                isFakeBoldText = true
            }

            val dividerPaint = Paint().apply {
                color = Color.parseColor("#CBD5E1")
                strokeWidth = 1f
            }

            var y = 56f
            canvas.drawText(context.getString(R.string.pdf_report_header), 40f, y, titlePaint)
            y += 26f
            canvas.drawText(context.getString(R.string.pdf_game_fmt, session.gameTitle, session.packageName), 40f, y, subtitlePaint)
            y += 20f

            val mins = (session.durationMillis / 60000L).coerceAtLeast(1)
            val dateText = SimpleDateFormat("MMM d, yyyy • h:mm a", Locale.getDefault()).format(Date(session.startTime))
            canvas.drawText(context.getString(R.string.pdf_date_duration_fmt, dateText, mins), 40f, y, bodyPaint)
            y += 18f
            canvas.drawLine(40f, y, 555f, y, dividerPaint)
            y += 28f

            canvas.drawText(context.getString(R.string.pdf_overall_score_fmt, session.overallScore), 40f, y, accentPaint)
            y += 30f

            canvas.drawText(context.getString(R.string.pdf_perf_breakdown), 40f, y, subtitlePaint)
            y += 22f
            canvas.drawText(context.getString(R.string.pdf_ping_stability_fmt, session.pingScore), 56f, y, bodyPaint)
            y += 18f
            canvas.drawText(context.getString(R.string.pdf_memory_headroom_fmt, session.memoryScore), 56f, y, bodyPaint)
            y += 18f
            canvas.drawText(context.getString(R.string.pdf_thermal_control_fmt, session.tempScore), 56f, y, bodyPaint)
            y += 30f

            canvas.drawText(context.getString(R.string.pdf_telemetry_readings), 40f, y, subtitlePaint)
            y += 22f
            val latencyLine = if (session.avgLatencyMs > 0) {
                context.getString(R.string.pdf_avg_latency_fmt, session.avgLatencyMs, session.pingJitterMs)
            } else {
                context.getString(R.string.pdf_latency_unavailable)
            }
            canvas.drawText(latencyLine, 56f, y, bodyPaint)
            y += 18f
            canvas.drawText(context.getString(R.string.pdf_min_ram_fmt, session.minFreeRamPercent), 56f, y, bodyPaint)
            y += 18f
            val tempLine = if (session.peakBatteryTempC > 0f) {
                context.getString(R.string.pdf_peak_temp_fmt, String.format(Locale.getDefault(), "%.1f", session.peakBatteryTempC))
            } else {
                context.getString(R.string.pdf_peak_temp_unavailable)
            }
            canvas.drawText(tempLine, 56f, y, bodyPaint)
            y += 30f

            canvas.drawText(context.getString(R.string.pdf_session_summary), 40f, y, subtitlePaint)
            y += 20f
            drawWrappedText(canvas, session.summaryText, 56f, y, 495f, 18f, bodyPaint)

            pdfDocument.finishPage(page)

            val safeName = session.gameTitle.lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "session" }
            val fileName = "playvitals_report_${safeName}_${session.startTime}.pdf"
            val file = File(context.cacheDir, fileName)
            FileOutputStream(file).use { out ->
                pdfDocument.writeTo(out)
            }
            file
        } catch (e: Exception) {
            e.printStackTrace()
            null
        } finally {
            pdfDocument.close()
        }
    }

    fun exportAndSharePdf(context: Context, session: GameSession): File? {
        val file = createPdfReportFile(context, session) ?: return null
        shareFile(context, file, "application/pdf", context.getString(R.string.export_pdf_title))
        return file
    }

    private fun drawWrappedText(
        canvas: Canvas,
        text: String,
        startX: Float,
        startY: Float,
        maxWidth: Float,
        lineHeight: Float,
        paint: Paint
    ) {
        val words = text.split(" ")
        var line = ""
        var y = startY
        for (word in words) {
            val candidate = if (line.isEmpty()) word else "$line $word"
            if (paint.measureText(candidate) > maxWidth && line.isNotEmpty()) {
                canvas.drawText(line, startX, y, paint)
                y += lineHeight
                line = word
            } else {
                line = candidate
            }
        }
        if (line.isNotEmpty()) {
            canvas.drawText(line, startX, y, paint)
        }
    }

    fun shareFile(context: Context, file: File, mimeType: String, title: String) {
        try {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val chooser = Intent.createChooser(intent, title).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        } catch (_: Exception) {
        }
    }
}
