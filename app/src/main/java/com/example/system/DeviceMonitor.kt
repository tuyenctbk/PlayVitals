package com.example.system

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.display.DisplayManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.view.Display
import android.view.WindowManager
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.InetSocketAddress
import java.net.Socket
import kotlin.math.roundToInt

data class LiveDeviceStats(
    val freeRamBytes: Long = 0L,
    val totalRamBytes: Long = 0L,
    val freeRamPercent: Int = 0,
    val batteryLevel: Int = 0,
    val batteryTempC: Float = 0f,
    val isCharging: Boolean = false,
    val networkLatencyMs: Int = 0,
    val pingHistory: List<Int> = emptyList(),
    val packetLossPercent: Float = 0f,
    val screenRefreshRateHz: Int = 0,
    val storageUsedBytes: Long = 0L,
    val storageTotalBytes: Long = 0L,
    val storageUsedPercent: Int = 0,
    val cpuCores: Int = 0,
    val screenResolution: String = "",
    val gpuRenderer: String = "",
    val thermalSamples: List<ThermalSample> = emptyList()
)

class DeviceMonitor(private val context: Context) {

    private val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
    private val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val displayManager = context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager

    private var cachedBatteryLevel = 0
    private var cachedBatteryTemp = 0.0f
    private var cachedIsCharging = false

    private val pingHistoryBuffer = mutableListOf<Int>()
    private val pingOutcomesBuffer = mutableListOf<Boolean>()
    private val thermalSamplesBuffer = mutableListOf<ThermalSample>()
    private val maxPingBufferSize = 60
    private val maxThermalSampleSize = 90
    private var lastThermalSampleTimeMs = 0L

    init {
        refreshBatteryStatus()
    }

    private fun refreshBatteryStatus() {
        try {
            val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
            val batteryStatus = context.registerReceiver(null, filter)
            batteryStatus?.let { intent ->
                val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
                if (level >= 0 && scale > 0) {
                    cachedBatteryLevel = ((level / scale.toFloat()) * 100).roundToInt()
                }
                val temp = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0)
                if (temp > 0) {
                    cachedBatteryTemp = temp / 10.0f
                }
                val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                cachedIsCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                    status == BatteryManager.BATTERY_STATUS_FULL
                recordThermalSample(cachedBatteryTemp, cachedBatteryLevel, cachedIsCharging)
            }
        } catch (_: Exception) {
        }
    }

    @Synchronized
    private fun recordThermalSample(tempC: Float, batteryLevel: Int, isCharging: Boolean) {
        if (tempC <= 0f && batteryLevel <= 0) return
        val now = System.currentTimeMillis()
        val last = thermalSamplesBuffer.lastOrNull()
        val changed = last == null ||
            kotlin.math.abs(last.tempC - tempC) >= 0.1f ||
            last.batteryLevel != batteryLevel ||
            last.isCharging != isCharging
        if (changed || now - lastThermalSampleTimeMs >= 5_000L) {
            thermalSamplesBuffer.add(
                ThermalSample(
                    timestampMs = now,
                    tempC = tempC,
                    batteryLevel = batteryLevel,
                    isCharging = isCharging
                )
            )
            lastThermalSampleTimeMs = now
            if (thermalSamplesBuffer.size > maxThermalSampleSize) {
                thermalSamplesBuffer.removeAt(0)
            }
        }
    }

    @Synchronized
    fun getThermalSamples(): List<ThermalSample> = thermalSamplesBuffer.toList()

    fun getMemoryInfo(): Pair<Long, Long> {
        val memoryInfo = ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(memoryInfo)
        return Pair(memoryInfo.availMem, memoryInfo.totalMem)
    }

    fun getStorageInfo(): Pair<Long, Long> {
        return try {
            val path = Environment.getDataDirectory()
            val stat = StatFs(path.path)
            val blockSize = stat.blockSizeLong
            val totalBlocks = stat.blockCountLong
            val availableBlocks = stat.availableBlocksLong
            val totalBytes = totalBlocks * blockSize
            val freeBytes = availableBlocks * blockSize
            val usedBytes = (totalBytes - freeBytes).coerceAtLeast(0L)
            Pair(usedBytes, totalBytes)
        } catch (_: Exception) {
            Pair(0L, 0L)
        }
    }

    fun getScreenRefreshRate(): Int {
        return try {
            val display = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)
                ?: if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    context.display
                } else {
                    @Suppress("DEPRECATION")
                    windowManager.defaultDisplay
                }
            display?.mode?.refreshRate?.roundToInt()?.takeIf { it > 0 } ?: 0
        } catch (_: Exception) {
            0
        }
    }

    fun getScreenResolution(): String {
        return try {
            val metrics = context.resources.displayMetrics
            "${metrics.widthPixels} x ${metrics.heightPixels}"
        } catch (_: Exception) {
            ""
        }
    }

    fun getCpuCores(): Int {
        return Runtime.getRuntime().availableProcessors().coerceAtLeast(1)
    }

    fun getGpuInfo(): String {
        val manufacturer = Build.MANUFACTURER.replaceFirstChar { it.uppercase() }
        val model = Build.MODEL
        val hardware = Build.HARDWARE
        return if (model.startsWith(manufacturer, ignoreCase = true)) {
            "$model ($hardware)"
        } else {
            "$manufacturer $model ($hardware)"
        }
    }

    fun isNetworkAvailable(): Boolean {
        return try {
            val network = connectivityManager.activeNetwork ?: return false
            val caps = connectivityManager.getNetworkCapabilities(network) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } catch (_: Exception) {
            false
        }
    }

    suspend fun measureNetworkLatency(): Int = withContext(Dispatchers.IO) {
        if (!isNetworkAvailable()) {
            recordPingOutcome(success = false, latency = null)
            return@withContext 0
        }
        val hosts = listOf("1.1.1.1", "8.8.8.8", "208.67.222.222")
        for (host in hosts) {
            val startTime = System.nanoTime()
            try {
                Socket().use { socket ->
                    socket.connect(InetSocketAddress(host, 53), 1000)
                    val elapsedMs = ((System.nanoTime() - startTime) / 1_000_000L).toInt()
                    val latency = elapsedMs.coerceIn(1, 999)
                    recordPingOutcome(success = true, latency = latency)
                    return@withContext latency
                }
            } catch (_: Exception) {
                // Try next host
            }
        }
        recordPingOutcome(success = false, latency = null)
        0
    }

    @Synchronized
    private fun recordPingOutcome(success: Boolean, latency: Int?) {
        pingOutcomesBuffer.add(success)
        if (pingOutcomesBuffer.size > maxPingBufferSize) {
            pingOutcomesBuffer.removeAt(0)
        }
        if (success && latency != null) {
            pingHistoryBuffer.add(latency)
            if (pingHistoryBuffer.size > maxPingBufferSize) {
                pingHistoryBuffer.removeAt(0)
            }
        }
    }

    @Synchronized
    fun getPingHistory(): List<Int> = pingHistoryBuffer.toList()

    @Synchronized
    fun getPacketLossPercent(): Float {
        if (pingOutcomesBuffer.isEmpty()) return 0f
        val failures = pingOutcomesBuffer.count { !it }
        return (failures.toFloat() / pingOutcomesBuffer.size) * 100f
    }

    fun readCurrentStats(lastLatency: Int = 0): LiveDeviceStats {
        refreshBatteryStatus()
        val (freeMem, totalMem) = getMemoryInfo()
        val freeMemPercent = if (totalMem > 0) ((freeMem.toDouble() / totalMem) * 100).roundToInt() else 0
        val (usedStorage, totalStorage) = getStorageInfo()
        val storagePercent = if (totalStorage > 0) ((usedStorage.toDouble() / totalStorage) * 100).roundToInt() else 0

        return LiveDeviceStats(
            freeRamBytes = freeMem,
            totalRamBytes = totalMem,
            freeRamPercent = freeMemPercent,
            batteryLevel = cachedBatteryLevel,
            batteryTempC = cachedBatteryTemp,
            isCharging = cachedIsCharging,
            networkLatencyMs = lastLatency,
            pingHistory = getPingHistory(),
            packetLossPercent = getPacketLossPercent(),
            screenRefreshRateHz = getScreenRefreshRate(),
            storageUsedBytes = usedStorage,
            storageTotalBytes = totalStorage,
            storageUsedPercent = storagePercent,
            cpuCores = getCpuCores(),
            screenResolution = getScreenResolution(),
            gpuRenderer = getGpuInfo(),
            thermalSamples = getThermalSamples()
        )
    }

    fun optimizeBackgroundProcesses(): OptimizationResult {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            OptimizationResult(
                isManagedByAndroid = true,
                freedMemoryMb = 0,
                message = context.getString(R.string.opt_android_14_managed)
            )
        } else {
            val (beforeFree, _) = getMemoryInfo()
            try {
                val runningApps = activityManager.runningAppProcesses ?: emptyList()
                val myPkg = context.packageName
                for (app in runningApps) {
                    if (app.processName != myPkg) {
                        activityManager.killBackgroundProcesses(app.processName)
                    }
                }
            } catch (_: Exception) {
            }
            val (afterFree, _) = getMemoryInfo()
            val freedBytes = (afterFree - beforeFree).coerceAtLeast(0L)
            val freedMb = (freedBytes / (1024 * 1024)).toInt()
            OptimizationResult(
                isManagedByAndroid = false,
                freedMemoryMb = freedMb,
                message = if (freedMb > 0) {
                    context.getString(R.string.opt_freed_mb_fmt, freedMb)
                } else {
                    context.getString(R.string.opt_cache_trimmed)
                }
            )
        }
    }
}

data class OptimizationResult(
    val isManagedByAndroid: Boolean,
    val freedMemoryMb: Int,
    val message: String
)
