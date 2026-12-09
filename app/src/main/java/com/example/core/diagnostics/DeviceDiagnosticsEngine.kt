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
import com.example.core.model.ExportResolution
import com.example.core.model.ExportSettings
import com.example.core.model.RenderDoctorIssue
import com.example.core.model.RenderDoctorReport
import com.example.core.model.RenderDoctorSeverity
import com.example.core.model.TimelineProjectDocument
import com.example.core.model.TrackType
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

    private data class StaticCodecCapabilities(
        val glEsVersion: String,
        val totalRamMb: Long,
        val h264Hw: Boolean,
        val hevcHw: Boolean,
        val max4k: Boolean,
    )

    private val staticCodecCaps: StaticCodecCapabilities by lazy {
        val activityManager = runCatching {
            context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        }.getOrNull()
        val memInfo = ActivityManager.MemoryInfo()
        runCatching { activityManager?.getMemoryInfo(memInfo) }

        val glEsVersion = runCatching { activityManager?.deviceConfigurationInfo?.glEsVersion }.getOrNull() ?: "2.0"
        val totalRamMb = (memInfo.totalMem / (1024L * 1024L)).coerceAtLeast(0L)

        val codecs = runCatching { MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos }.getOrNull().orEmpty()
        var h264Hw = false
        var hevcHw = false
        var max4k = false
        codecs.forEach { info ->
            runCatching {
                if (!info.isEncoder) return@runCatching
                val isHw = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    info.isHardwareAccelerated
                } else {
                    !info.name.contains("google", ignoreCase = true)
                }
                info.supportedTypes.forEach { mime ->
                    if (mime.equals("video/avc", ignoreCase = true) && isHw) h264Hw = true
                    if (mime.equals("video/hevc", ignoreCase = true) && isHw) hevcHw = true
                    if (!max4k && mime.startsWith("video/", ignoreCase = true)) {
                        runCatching {
                            val caps = info.getCapabilitiesForType(mime).videoCapabilities
                            if (caps != null && caps.isSizeSupported(3840, 2160)) {
                                max4k = true
                            }
                        }
                    }
                }
            }
        }
        StaticCodecCapabilities(
            glEsVersion = glEsVersion,
            totalRamMb = totalRamMb,
            h264Hw = h264Hw,
            hevcHw = hevcHw,
            max4k = max4k,
        )
    }

    fun baselineCapabilities(): DeviceCapabilitiesSnapshot = DeviceCapabilitiesSnapshot(
        deviceModel = "${Build.MANUFACTURER} ${Build.MODEL}",
        androidVersion = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
        glEsVersion = "3.0",
        totalRamMb = 0L,
        availableRamMb = 0L,
        lowMemoryDevice = !android.os.Process.is64Bit(),
        freeStorageMb = 0L,
        supportsH264HardwareEncode = true,
        supportsHevcHardwareEncode = false,
        supports4kEncodeHint = false,
        batteryPercent = 100,
        isCharging = false,
        recommendedPreviewScale = if (android.os.Process.is64Bit()) 1.0f else 0.75f,
    )

    fun inspectCapabilities(): DeviceCapabilitiesSnapshot {
        val staticCaps = staticCodecCaps
        val activityManager = runCatching {
            context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        }.getOrNull()
        val memInfo = ActivityManager.MemoryInfo()
        runCatching { activityManager?.getMemoryInfo(memInfo) }
        val availRamMb = (memInfo.availMem / (1024L * 1024L)).coerceAtLeast(0L)

        val freeStorageMb = runCatching {
            val stat = StatFs(context.filesDir.absolutePath)
            (stat.availableBlocksLong * stat.blockSizeLong) / (1024L * 1024L)
        }.getOrDefault(0L)

        val batteryIntent = runCatching {
            context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull()
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val pct = if (level >= 0 && scale > 0) (level * 100) / scale else 100
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL

        val lowMem = memInfo.lowMemory || staticCaps.totalRamMb in 1..3200 || !android.os.Process.is64Bit()
        val recScale = when {
            lowMem || pct < 15 -> 0.5f
            availRamMb < 1200 -> 0.75f
            else -> 1.0f
        }

        return DeviceCapabilitiesSnapshot(
            deviceModel = "${Build.MANUFACTURER} ${Build.MODEL}",
            androidVersion = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
            glEsVersion = staticCaps.glEsVersion,
            totalRamMb = staticCaps.totalRamMb,
            availableRamMb = availRamMb,
            lowMemoryDevice = lowMem,
            freeStorageMb = freeStorageMb,
            supportsH264HardwareEncode = staticCaps.h264Hw,
            supportsHevcHardwareEncode = staticCaps.hevcHw,
            supports4kEncodeHint = staticCaps.max4k && !lowMem,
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

    fun inspectRenderDoctor(
        doc: TimelineProjectDocument,
        assets: List<MediaAssetEntity>,
        settings: ExportSettings,
        caps: DeviceCapabilitiesSnapshot,
    ): RenderDoctorReport {
        val issues = mutableListOf<RenderDoctorIssue>()
        val durationSec = (doc.totalDurationMs / 1000.0).coerceAtLeast(1.0)
        val estimatedMb = ((durationSec * settings.bitrateMbps) / 8.0).toLong().coerceAtLeast(2L)

        // 1. Empty timeline
        if (doc.clips.isEmpty()) {
            issues.add(
                RenderDoctorIssue(
                    id = "empty_timeline",
                    title = "Timeline has no clips",
                    explanation = "There are no video, photo, title, or audio clips placed on any track.",
                    impact = "Export cannot render an empty composition.",
                    severity = RenderDoctorSeverity.CRITICAL,
                    actionLabel = "Import Media",
                    actionKey = "IMPORT_MEDIA",
                )
            )
        }

        // 2. Missing media files
        val missingAssets = assets.filter { it.isMissing }
        if (missingAssets.isNotEmpty()) {
            issues.add(
                RenderDoctorIssue(
                    id = "missing_media",
                    title = "${missingAssets.size} offline media file(s)",
                    explanation = "Referenced URIs (${missingAssets.joinToString { it.displayName }}) could not be read from disk.",
                    impact = "Affected clips will be skipped during Media3 Transformer export.",
                    severity = RenderDoctorSeverity.CRITICAL,
                    actionLabel = "Relink First Missing",
                    actionKey = "RELINK_MISSING",
                )
            )
        }

        // 3. Storage headroom
        if (caps.freeStorageMb in 1..(estimatedMb + 64L)) {
            issues.add(
                RenderDoctorIssue(
                    id = "low_storage",
                    title = "Low free storage (${caps.freeStorageMb} MB)",
                    explanation = "Estimated output (~${estimatedMb} MB) plus 64 MB buffer exceeds free disk space.",
                    impact = "Export will abort before muxing finishes.",
                    severity = RenderDoctorSeverity.CRITICAL,
                    actionLabel = "Lower Bitrate",
                    actionKey = "OPTIMIZE_BITRATE",
                )
            )
        }

        // 4. Audio clipping risk
        val hotClips = doc.clips.filter {
            !it.audioMix.muted &&
                (it.mediaType == TrackType.AUDIO || it.mediaType == TrackType.VIDEO) &&
                (it.audioMix.volume > 1.28f || (it.audioMix.volume > 1.0f && !it.audioMix.limiterEnabled))
        }
        if (hotClips.isNotEmpty()) {
            issues.add(
                RenderDoctorIssue(
                    id = "audio_clipping",
                    title = "Audio clipping risk on ${hotClips.size} clip(s)",
                    explanation = "High clip gain (>100%) can push PCM peaks above 0 dBFS.",
                    impact = "Harsh digital distortion during dialogue or beat drops.",
                    severity = RenderDoctorSeverity.WARNING,
                    actionLabel = "Normalise Audio",
                    actionKey = "NORMALISE_AUDIO",
                )
            )
        }

        // 5. Unintended gaps on Video 1
        val v1Clips = doc.clips.filter { it.trackId == "track_v1" }.sortedBy { it.startTimeMs }
        var hasGap = v1Clips.firstOrNull()?.let { it.startTimeMs > 120L } == true
        for (i in 0 until v1Clips.size - 1) {
            val endA = v1Clips[i].startTimeMs + v1Clips[i].durationMs
            if (v1Clips[i + 1].startTimeMs - endA > 120L) {
                hasGap = true
                break
            }
        }
        if (hasGap) {
            issues.add(
                RenderDoctorIssue(
                    id = "timeline_gaps",
                    title = "Gaps detected on Video 1",
                    explanation = "Empty black gaps exist between adjacent clips on the primary video lane.",
                    impact = "Black flashes or abrupt silent pauses between cuts.",
                    severity = RenderDoctorSeverity.WARNING,
                    actionLabel = "Close Gaps",
                    actionKey = "CLOSE_GAPS",
                )
            )
        }

        // 6. Heavy FX shader stack vs device memory
        val activeFxCount = doc.clips.sumOf { c -> c.effects.count { it.enabled } }
        if ((caps.lowMemoryDevice && activeFxCount > 6) || activeFxCount > 14) {
            issues.add(
                RenderDoctorIssue(
                    id = "heavy_fx",
                    title = "Heavy OpenGL FX load ($activeFxCount active nodes)",
                    explanation = "Stacking many GLSL passes increases GPU shader compile & frame time.",
                    impact = "Slower scrubbing in live viewport; final export remains bit-accurate.",
                    severity = RenderDoctorSeverity.WARNING,
                    actionLabel = "Enable 540p Proxy",
                    actionKey = "ENABLE_PROXY",
                )
            )
        }

        // 7. 4K or high FPS hardware encode hint
        if (settings.resolution == ExportResolution.UHD_4K && !caps.supports4kEncodeHint) {
            issues.add(
                RenderDoctorIssue(
                    id = "4k_device_hint",
                    title = "4K encode above device hardware hint",
                    explanation = "MediaCodec reported limited 3840x2160 encoder capability or low RAM.",
                    impact = "1080p will render significantly faster with higher stability.",
                    severity = RenderDoctorSeverity.INFO,
                    actionLabel = "Use 1080p",
                    actionKey = "SET_1080P",
                )
            )
        }

        var score = 100
        issues.forEach { issue ->
            score -= when (issue.severity) {
                RenderDoctorSeverity.CRITICAL -> 30
                RenderDoctorSeverity.WARNING -> 10
                RenderDoctorSeverity.INFO -> 4
            }
        }
        val clamped = score.coerceIn(0, 100)
        val statusLabel = when {
            issues.any { it.severity == RenderDoctorSeverity.CRITICAL } -> "Action Required"
            issues.any { it.severity == RenderDoctorSeverity.WARNING } -> "Review Warnings"
            else -> "Ready to Render"
        }

        return RenderDoctorReport(
            scorePercent = clamped,
            statusLabel = statusLabel,
            estimatedSizeMb = estimatedMb,
            issues = issues,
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
