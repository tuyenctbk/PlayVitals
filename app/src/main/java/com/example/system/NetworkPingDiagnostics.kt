package com.example.system

import androidx.annotation.StringRes
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.InetSocketAddress
import java.net.Socket
import kotlin.math.abs
import kotlin.math.roundToInt

data class PingRegionServer(
    val id: String,
    @param:StringRes val labelRes: Int,
    val regionCode: String,
    val host: String,
    val port: Int = 443
)

data class RegionPingResult(
    val id: String,
    @param:StringRes val labelRes: Int? = null,
    val customLabel: String? = null,
    val regionCode: String,
    val host: String,
    val port: Int = 443,
    val avgMs: Int = 0,
    val minMs: Int = 0,
    val maxMs: Int = 0,
    val jitterMs: Int = 0,
    val packetLossPercent: Int = 0,
    val samples: List<Int> = emptyList(),
    val isTesting: Boolean = false,
    val isReachable: Boolean = false
)

object NetworkPingDiagnostics {

    val defaultRegions: List<PingRegionServer> = listOf(
        PingRegionServer("edge", R.string.ping_region_edge, "EDGE", "1.1.1.1", 443),
        PingRegionServer("us_east", R.string.ping_region_us_east, "NA-E", "dynamodb.us-east-1.amazonaws.com", 443),
        PingRegionServer("us_west", R.string.ping_region_us_west, "NA-W", "dynamodb.us-west-2.amazonaws.com", 443),
        PingRegionServer("eu_central", R.string.ping_region_eu_central, "EU-C", "dynamodb.eu-central-1.amazonaws.com", 443),
        PingRegionServer("asia_tokyo", R.string.ping_region_asia_tokyo, "AP-NE", "dynamodb.ap-northeast-1.amazonaws.com", 443),
        PingRegionServer("asia_sg", R.string.ping_region_asia_sg, "AP-SE", "dynamodb.ap-southeast-1.amazonaws.com", 443)
    )

    fun parseCustomEndpoint(rawInput: String): Pair<String, Int>? {
        val cleaned = rawInput.trim()
            .removePrefix("https://")
            .removePrefix("http://")
            .substringBefore("/")
            .trim()
        if (cleaned.isEmpty()) return null

        val parts = cleaned.split(":")
        if (parts.size > 2) return null

        val host = parts[0].trim()
        if (host.isEmpty() || host.length > 253) return null
        if (!Regex("^[a-zA-Z0-9.-]+$").matches(host)) return null
        if (host.startsWith(".") || host.endsWith(".") || host.contains("..")) return null

        val port = if (parts.size == 2) {
            parts[1].toIntOrNull()?.takeIf { it in 1..65535 } ?: return null
        } else {
            443
        }
        return host to port
    }

    suspend fun probeServer(
        id: String,
        @StringRes labelRes: Int?,
        customLabel: String?,
        regionCode: String,
        host: String,
        port: Int = 443,
        samplesCount: Int = 3,
        timeoutMs: Int = 1800
    ): RegionPingResult = withContext(Dispatchers.IO) {
        val samples = mutableListOf<Int>()
        var failures = 0

        repeat(samplesCount) {
            val rtt = measureSingleTcpRtt(host, port, timeoutMs)
            if (rtt > 0) {
                samples.add(rtt)
            } else {
                failures++
            }
        }

        val packetLoss = ((failures * 100f) / samplesCount.coerceAtLeast(1)).roundToInt().coerceIn(0, 100)
        if (samples.isEmpty()) {
            return@withContext RegionPingResult(
                id = id,
                labelRes = labelRes,
                customLabel = customLabel,
                regionCode = regionCode,
                host = host,
                port = port,
                avgMs = 0,
                minMs = 0,
                maxMs = 0,
                jitterMs = 0,
                packetLossPercent = 100,
                samples = emptyList(),
                isTesting = false,
                isReachable = false
            )
        }

        val avgMs = samples.average().roundToInt()
        val jitterMs = if (samples.size >= 2) {
            samples.zipWithNext { a, b -> abs(b - a) }.average().roundToInt()
        } else {
            0
        }

        RegionPingResult(
            id = id,
            labelRes = labelRes,
            customLabel = customLabel,
            regionCode = regionCode,
            host = host,
            port = port,
            avgMs = avgMs,
            minMs = samples.min(),
            maxMs = samples.max(),
            jitterMs = jitterMs,
            packetLossPercent = packetLoss,
            samples = samples,
            isTesting = false,
            isReachable = true
        )
    }

    private fun measureSingleTcpRtt(host: String, port: Int, timeoutMs: Int): Int {
        return try {
            val start = System.nanoTime()
            Socket().use { socket ->
                socket.connect(InetSocketAddress(host, port), timeoutMs)
            }
            val elapsedMs = ((System.nanoTime() - start) / 1_000_000L).toInt()
            elapsedMs.coerceAtLeast(1)
        } catch (_: Exception) {
            0
        }
    }
}
