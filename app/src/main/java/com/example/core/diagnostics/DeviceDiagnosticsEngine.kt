package com.example.core.diagnostics

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.MediaCodecList
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import com.example.BuildConfig
import com.example.core.model.TimelineProjectDocument
import com.example.data.local.AuditLogEntity
import com.example.data.local.MediaAssetEntity
import org.json.JSONArray
import org.json.JSONObject

data class DeviceCapabilitiesSnapshot(
    val deviceModel: String,
    val androidVersion: String,
    val glEsVersion: String,
    val totalRamMb: Long,
    val availableRamMb: Long,
    val lowMemoryDevice: Boolean,
    val freeStorageMb: Long,
    val supportsH264HardwareEncode: Boolean,
    val supportsHevcHardwareEncode: Boolean,
    val supports4kEncodeHint: Boolean,
    val batteryPercent: Int,
    val isCharging: Boolean,
    val recommendedPreviewScale: Float,
)

data class ProjectPortabilityReport(
    val scorePercent: Int,
    val missingMediaCount: Int,
    val duplicateMediaCount: Int,
    val nestedSequenceCount: Int,
    val heavyEffectCount: Int,
    val estimatedExportSizeMb: Long,
    val warnings: List<String>,
)

class DeviceDiagnosticsEngine(private val context: Context) {

    fun inspectCapabilities(): DeviceCapabilitiesSnapshot {
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        activityManager?.getMemoryInfo(memInfo)

        val glEsVersion = activityManager?.deviceConfigurationInfo?.glEsVersion ?: "2.0"
        val totalRamMb = memInfo.totalMem / (1024L * 1024L)
        val availRamMb = memInfo.availMem / (1024L * 1024L)

        val stat = StatFs(context.filesDir.absolutePath)
        val freeStorageMb = (stat.availableBlocksLong * stat.blockSizeLong) / (1024L * 1024L)

        val codecs = runCatching { MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos }.getOrNull().orEmpty()
        var h264Hw = false
        var hevcHw = false
        var max4k = false
        codecs.filter { it.isEncoder }.forEach { info ->
            val isHw = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) info.isHardwareAccelerated else !info.name.contains("google", ignoreCase = true)
            info.supportedTypes.forEach { mime ->
                if (mime.equals("video/avc", ignoreCase = true) && isHw) h264Hw = true
                if (mime.equals("video/hevc", ignoreCase = true) && isHw) hevcHw = true
                runCatching {
                    val caps = info.getCapabilitiesForType(mime).videoCapabilities
                    if (caps != null && caps.isSizeSupported(3840, 2160)) {
                        max4k = true
                    }
                }
            }
        }

        val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val pct = if (level >= 0 && scale > 0) (level * 100) / scale else 100
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL

        val lowMem = memInfo.lowMemory || totalRamMb in 1..3200
        val recScale = when {
            lowMem || pct < 15 -> 0.5f
            availRamMb < 1200 -> 0.75f
            else -> 1.0f
        }

        return DeviceCapabilitiesSnapshot(
            deviceModel = "${Build.MANUFACTURER} ${Build.MODEL}",
            androidVersion = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
            glEsVersion = glEsVersion,
            totalRamMb = totalRamMb,
            availableRamMb = availRamMb,
            lowMemoryDevice = lowMem,
            freeStorageMb = freeStorageMb,
            supportsH264HardwareEncode = h264Hw,
            supportsHevcHardwareEncode = hevcHw,
            supports4kEncodeHint = max4k && !lowMem,
            batteryPercent = pct,
            isCharging = charging,
            recommendedPreviewScale = recScale,
        )
    }

    fun inspectPortability(
        doc: TimelineProjectDocument,
        assets: List<MediaAssetEntity>,
        bitrateMbps: Float = 12f,
    ): ProjectPortabilityReport {
        val missing = assets.count { it.isMissing }
        val dupes = assets.filter { it.sha256Digest.isNotBlank() }
            .groupBy { it.sha256Digest }
            .values
            .sumOf { (it.size - 1).coerceAtLeast(0) }
        val heavyEffects = doc.clips.sumOf { clip -> clip.effects.count { it.enabled } }
        val durationSec = (doc.totalDurationMs / 1000.0).coerceAtLeast(1.0)
        val estimatedMb = ((durationSec * bitrateMbps) / 8.0).toLong().coerceAtLeast(1L)

        val warnings = buildList {
            if (missing > 0) add("$missing referenced media file(s) need relinking before export.")
            if (dupes > 0) add("$dupes duplicate media asset(s) detected by SHA-256 fingerprint.")
            if (heavyEffects > 12) add("High active shader stack ($heavyEffects nodes); consider proxy preview on low-RAM devices.")
            if (doc.clips.isEmpty()) add("Timeline has no clips yet.")
        }

        var score = 100
        score -= missing * 25
        score -= dupes * 5
        if (heavyEffects > 12) score -= 10
        if (doc.clips.isEmpty()) score -= 15

        return ProjectPortabilityReport(
            scorePercent = score.coerceIn(0, 100),
            missingMediaCount = missing,
            duplicateMediaCount = dupes,
            nestedSequenceCount = doc.nestedSequences.size,
            heavyEffectCount = heavyEffects,
            estimatedExportSizeMb = estimatedMb,
            warnings = warnings,
        )
    }

    fun buildSanitizedDiagnosticsBundle(
        caps: DeviceCapabilitiesSnapshot,
        recentLogs: List<AuditLogEntity>,
        includeMediaPaths: Boolean = false,
    ): String {
        val root = JSONObject().apply {
            put("appVersion", BuildConfig.VERSION_NAME)
            put("appId", BuildConfig.APPLICATION_ID)
            put("deviceModel", caps.deviceModel)
            put("androidVersion", caps.androidVersion)
            put("glEsVersion", caps.glEsVersion)
            put("totalRamMb", caps.totalRamMb)
            put("availableRamMb", caps.availableRamMb)
            put("freeStorageMb", caps.freeStorageMb)
            put("h264HwEncode", caps.supportsH264HardwareEncode)
            put("hevcHwEncode", caps.supportsHevcHardwareEncode)
            put("privateMediaPathsIncluded", includeMediaPaths)
            put("storageRootHint", if (includeMediaPaths) Environment.getExternalStorageDirectory().path else "REDACTED")
            val logsJson = JSONArray()
            recentLogs.take(40).forEach { log ->
                logsJson.put(
                    JSONObject().apply {
                        put("category", log.category)
                        put("action", log.action)
                        put("detail", if (includeMediaPaths) log.detail else sanitizeUris(log.detail))
                        put("warning", log.isWarning)
                        put("ts", log.createdAt)
                    }
                )
            }
            put("auditLogs", logsJson)
        }
        return root.toString(2)
    }

    private fun sanitizeUris(raw: String): String =
        raw.replace(Regex("""content://\S+|file://\S+"""), "[REDACTED_MEDIA_URI]")
}
