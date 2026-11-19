package com.example.system

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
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

    fun exportAndShareJson(context: Context, session: GameSession): File? {
        return try {
            val jsonContent = generateJsonReport(session)
            val safeName = session.gameTitle.lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), "_").trim('_')
            val fileName = "playvitals_report_${safeName}_${session.startTime}.json"
            val file = File(context.cacheDir, fileName)
            FileOutputStream(file).use { out ->
                out.write(jsonContent.toByteArray())
            }
            shareFile(context, file, "application/json", "Export Session Report (JSON)")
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
            shareFile(context, file, "application/json", "Export PlayVitals Backup")
            file
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun exportAndSharePdf(context: Context, session: GameSession): File? {
        return try {
            val pdfDocument = PdfDocument()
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
            canvas.drawText("PLAYVITALS PERFORMANCE REPORT", 40f, y, titlePaint)
            y += 26f
            canvas.drawText("Game: ${session.gameTitle} (${session.packageName})", 40f, y, subtitlePaint)
            y += 20f

            val mins = (session.durationMillis / 60000L).coerceAtLeast(1)
            val dateText = SimpleDateFormat("MMM d, yyyy • h:mm a", Locale.getDefault()).format(Date(session.startTime))
            canvas.drawText("Date: $dateText   |   Duration: $mins min", 40f, y, bodyPaint)
            y += 18f
            canvas.drawLine(40f, y, 555f, y, dividerPaint)
            y += 28f

            canvas.drawText("OVERALL SCORE: ${session.overallScore} / 100", 40f, y, accentPaint)
            y += 30f

            canvas.drawText("PERFORMANCE BREAKDOWN", 40f, y, subtitlePaint)
            y += 22f
            canvas.drawText("• Ping Stability: ${session.pingScore} / 100", 56f, y, bodyPaint)
            y += 18f
            canvas.drawText("• Free Memory Headroom: ${session.memoryScore} / 100", 56f, y, bodyPaint)
            y += 18f
            canvas.drawText("• Thermal Control: ${session.tempScore} / 100", 56f, y, bodyPaint)
            y += 30f

            canvas.drawText("TELEMETRY READINGS", 40f, y, subtitlePaint)
            y += 22f
            canvas.drawText("• Average Network Latency: ${session.avgLatencyMs} ms (Jitter: ${session.pingJitterMs} ms)", 56f, y, bodyPaint)
            y += 18f
            canvas.drawText("• Minimum Free RAM: ${session.minFreeRamPercent}%", 56f, y, bodyPaint)
            y += 18f
            canvas.drawText("• Peak Battery Temperature: ${String.format("%.1f°C", session.peakBatteryTempC)}", 56f, y, bodyPaint)
            y += 30f

            canvas.drawText("SESSION SUMMARY", 40f, y, subtitlePaint)
            y += 20f
            drawWrappedText(canvas, session.summaryText, 56f, y, 495f, 18f, bodyPaint)

            pdfDocument.finishPage(page)

            val safeName = session.gameTitle.lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), "_").trim('_')
            val fileName = "playvitals_report_${safeName}_${session.startTime}.pdf"
            val file = File(context.cacheDir, fileName)
            FileOutputStream(file).use { out ->
                pdfDocument.writeTo(out)
            }
            pdfDocument.close()

            shareFile(context, file, "application/pdf", "Export Session Report (PDF)")
            file
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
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

    private fun shareFile(context: Context, file: File, mimeType: String, title: String) {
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
