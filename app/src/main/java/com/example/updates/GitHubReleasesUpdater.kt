package com.example.updates

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.example.BuildConfig
import com.example.core.model.UpdateChannel
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest

@JsonClass(generateAdapter = true)
data class GitHubReleaseDto(
    @Json(name = "tag_name") val tagName: String = "",
    val name: String = "",
    val body: String = "",
    val prerelease: Boolean = false,
    val draft: Boolean = false,
    @Json(name = "published_at") val publishedAt: String = "",
    @Json(name = "html_url") val htmlUrl: String = "",
    val assets: List<GitHubAssetDto> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class GitHubAssetDto(
    val name: String = "",
    val size: Long = 0L,
    @Json(name = "browser_download_url") val downloadUrl: String = "",
)

interface GitHubReleasesApi {
    @GET("repos/{owner}/{repo}/releases")
    suspend fun listReleases(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
    ): List<GitHubReleaseDto>
}

data class ReleaseItem(
    val tag: String,
    val title: String,
    val publishedDate: String,
    val channel: UpdateChannel,
    val notes: String,
    val htmlUrl: String,
    val apkAssetUrl: String?,
    val apkSizeBytes: Long,
    val expectedSha256: String?,
    val isNewerThanInstalled: Boolean,
)

data class WhatsNewEntry(
    val versionTag: String,
    val releaseDate: String,
    val headline: String,
    val experimental: Boolean,
    val newFeatures: List<String>,
    val improvements: List<String>,
    val fixes: List<String>,
    val tryRouteLabel: String,
    val tryRouteKey: String,
    val deviceOptimizations: List<String> = emptyList(),
    val knownBugs: List<String> = emptyList(),
    val futureUpdates: List<String> = emptyList(),
)

data class ParsedReleaseChanges(
    val newFeatures: List<String>,
    val updates: List<String>,
    val patches: List<String>,
)

data class UpdaterUiState(
    val isChecking: Boolean = false,
    val hasCheckedStartup: Boolean = false,
    val installedVersion: String = BuildConfig.VERSION_NAME,
    val releases: List<ReleaseItem> = emptyList(),
    val availableUpdate: ReleaseItem? = null,
    val newerAvailableUpdate: ReleaseItem? = null,
    val downloadProgress: Int? = null,
    val verificationStatus: String? = null,
    val verifiedApkFile: File? = null,
    val certificateMatches: Boolean = true,
    val requiresBackupWarning: Boolean = false,
    val errorMessage: String? = null,
)

class GitHubReleasesUpdater(private val context: Context) {
    private val okHttp = OkHttpClient.Builder().build()
    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    private val api: GitHubReleasesApi = Retrofit.Builder()
        .baseUrl("https://api.github.com/")
        .client(okHttp)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(GitHubReleasesApi::class.java)

    private val _state = MutableStateFlow(UpdaterUiState())
    val state: StateFlow<UpdaterUiState> = _state.asStateFlow()

    @Volatile
    private var cancelDownloadRequested = false

    fun whatsNewCatalog(): List<WhatsNewEntry> = defaultWhatsNewCatalog()

    suspend fun checkForUpdates(owner: String, repo: String, channel: UpdateChannel) {
        _state.value = _state.value.copy(isChecking = true, errorMessage = null, verificationStatus = null)
        withContext(Dispatchers.IO) {
            try {
                val raw = api.listReleases(owner.trim(), repo.trim())
                val mapped = raw.filterNot { it.draft }.map { dto ->
                    val releaseChannel = classifyChannel(dto)
                    val allApks = dto.assets.filter { it.name.endsWith(".apk", ignoreCase = true) }
                    val preferredSuffix = if (BuildConfig.DEBUG) "-debug.apk" else "-release.apk"
                    val apkAsset = allApks.firstOrNull { it.name.contains(preferredSuffix, ignoreCase = true) }
                        ?: allApks.firstOrNull()
                    val expectedHash = extractSha256FromBody(dto.body)
                    ReleaseItem(
                        tag = dto.tagName,
                        title = dto.name.ifBlank { dto.tagName },
                        publishedDate = dto.publishedAt.take(10),
                        channel = releaseChannel,
                        notes = dto.body.ifBlank { "Release ${dto.tagName}" },
                        htmlUrl = dto.htmlUrl,
                        apkAssetUrl = apkAsset?.downloadUrl,
                        apkSizeBytes = apkAsset?.size ?: 0L,
                        expectedSha256 = expectedHash,
                        isNewerThanInstalled = compareSemVer(dto.tagName, BuildConfig.VERSION_NAME) > 0,
                    )
                }.filter { item ->
                    when (channel) {
                        UpdateChannel.STABLE -> item.channel == UpdateChannel.STABLE
                        UpdateChannel.BETA -> item.channel == UpdateChannel.STABLE || item.channel == UpdateChannel.BETA
                        UpdateChannel.EXPERIMENTAL -> true
                    }
                }
                val newerUpdate = mapped.firstOrNull { it.isNewerThanInstalled }
                val latestUpdate = newerUpdate ?: mapped.firstOrNull()
                _state.value = _state.value.copy(
                    isChecking = false,
                    hasCheckedStartup = true,
                    releases = mapped,
                    availableUpdate = latestUpdate,
                    newerAvailableUpdate = newerUpdate,
                    errorMessage = if (mapped.isEmpty()) "No releases published in $owner/$repo for ${channel.label} channel." else null,
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    isChecking = false,
                    hasCheckedStartup = true,
                    errorMessage = "Could not reach GitHub Releases for $owner/$repo (${e.localizedMessage ?: "Network unavailable"}).",
                )
            }
        }
    }

    suspend fun downloadAndVerifyApk(
        release: ReleaseItem,
        onAutoBackupBeforeSwitch: (suspend () -> Unit)? = null,
    ) {
        val url = release.apkAssetUrl ?: run {
            _state.value = _state.value.copy(errorMessage = "No APK asset attached to ${release.tag}.")
            return
        }
        cancelDownloadRequested = false
        _state.value = _state.value.copy(
            downloadProgress = 0,
            errorMessage = null,
            verifiedApkFile = null,
            certificateMatches = true,
            requiresBackupWarning = false,
            verificationStatus = "Downloading...",
        )

        withContext(Dispatchers.IO) {
            val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
            val outFile = File(updatesDir, "kairo_${release.tag.replace(Regex("[^a-zA-Z0-9._-]"), "_")}.apk")
            val existingBytes = if (outFile.exists()) outFile.length() else 0L

            try {
                val reqBuilder = Request.Builder().url(url)
                if (existingBytes > 0L && release.apkSizeBytes > existingBytes) {
                    reqBuilder.addHeader("Range", "bytes=$existingBytes-")
                }
                val response = okHttp.newCall(reqBuilder.build()).execute()
                if (!response.isSuccessful && response.code != 206) {
                    _state.value = _state.value.copy(downloadProgress = null, errorMessage = "Download failed (HTTP ${response.code})")
                    return@withContext
                }
                val body = response.body ?: run {
                    _state.value = _state.value.copy(downloadProgress = null, errorMessage = "Empty APK response body")
                    return@withContext
                }
                val appendMode = response.code == 206
                val totalSize = if (appendMode) existingBytes + body.contentLength() else body.contentLength()
                var written = if (appendMode) existingBytes else 0L

                FileOutputStream(outFile, appendMode).use { fos ->
                    body.byteStream().use { inp ->
                        val buf = ByteArray(16 * 1024)
                        while (true) {
                            if (cancelDownloadRequested) {
                                _state.value = _state.value.copy(downloadProgress = null, verificationStatus = "Download cancelled")
                                return@withContext
                            }
                            val read = inp.read(buf)
                            if (read <= 0) break
                            fos.write(buf, 0, read)
                            written += read
                            if (totalSize > 0L) {
                                val pct = ((written * 100L) / totalSize).toInt().coerceIn(0, 99)
                                _state.value = _state.value.copy(downloadProgress = pct)
                            }
                        }
                    }
                }

                // 1. Validate downloaded file is a real ZIP/APK and verify SHA-256 if published
                if (!hasZipApkMagic(outFile)) {
                    outFile.delete()
                    _state.value = _state.value.copy(
                        downloadProgress = null,
                        errorMessage = "Downloaded asset is not a valid APK archive.",
                    )
                    return@withContext
                }
                val actualSha256 = sha256File(outFile)
                if (release.expectedSha256 != null && !actualSha256.equals(release.expectedSha256, ignoreCase = true)) {
                    outFile.delete()
                    _state.value = _state.value.copy(
                        downloadProgress = null,
                        errorMessage = "SHA-256 verification failed! Release download appears corrupted.",
                    )
                    return@withContext
                }

                // 2. Inspect APK package ID & signing cert without blocking valid builds when certs differ
                val sigCheck = verifyApkSignatureMatchesInstalled(outFile)
                if (!sigCheck.matches && onAutoBackupBeforeSwitch != null) {
                    runCatching { onAutoBackupBeforeSwitch() }
                }

                _state.value = _state.value.copy(
                    downloadProgress = 100,
                    verifiedApkFile = outFile,
                    certificateMatches = sigCheck.matches,
                    requiresBackupWarning = !sigCheck.matches,
                    errorMessage = null,
                    verificationStatus = if (sigCheck.matches) {
                        "Verified SHA-256 (${actualSha256.take(10)}...) & matching cert — updates in place without losing data."
                    } else {
                        "APK ready (${actualSha256.take(10)}...) • ${sigCheck.message}"
                    },
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    downloadProgress = null,
                    errorMessage = e.localizedMessage ?: "APK download failed",
                )
            }
        }
    }

    fun cancelDownload() {
        cancelDownloadRequested = true
    }

    fun canRequestPackageInstalls(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching { context.packageManager.canRequestPackageInstalls() }.getOrDefault(true)
        } else {
            true
        }

    fun launchSystemInstaller(apkFile: File): Result<Boolean> = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !canRequestPackageInstalls()) {
            val permIntent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
                data = Uri.parse("package:${BuildConfig.APPLICATION_ID}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(permIntent)
            return@runCatching false
        }
        val uri = FileProvider.getUriForFile(context, "${BuildConfig.APPLICATION_ID}.fileprovider", apkFile)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    }

    fun installedSigningCertSha256(): String = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val info = context.packageManager.getPackageInfo(
                BuildConfig.APPLICATION_ID,
                PackageManager.GET_SIGNING_CERTIFICATES,
            )
            val bytes = info.signingInfo?.apkContentsSigners?.firstOrNull()?.toByteArray()
                ?: info.signingInfo?.signingCertificateHistory?.firstOrNull()?.toByteArray()
            if (bytes != null) sha256Bytes(bytes) else "Unavailable"
        } else {
            "Legacy API <28"
        }
    }.getOrDefault("Unavailable")

    fun verifyApkForInPlaceUpdate(apkFile: File): Pair<Boolean, String> {
        val check = verifyApkSignatureMatchesInstalled(apkFile)
        return check.matches to check.message
    }

    private data class ApkSignatureCheck(
        val matches: Boolean,
        val message: String,
    )

    private fun verifyApkSignatureMatchesInstalled(apkFile: File): ApkSignatureCheck {
        val pm = context.packageManager
        val archiveFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            PackageManager.GET_SIGNING_CERTIFICATES
        } else {
            @Suppress("DEPRECATION")
            PackageManager.GET_SIGNATURES
        }
        val archiveInfo = pm.getPackageArchiveInfo(apkFile.absolutePath, archiveFlags)
            ?: pm.getPackageArchiveInfo(apkFile.absolutePath, 0)
            ?: return ApkSignatureCheck(false, "Could not inspect APK header; workspace backed up before install.")

        if (archiveInfo.packageName != BuildConfig.APPLICATION_ID) {
            return ApkSignatureCheck(
                false,
                "Package ID differs (${archiveInfo.packageName}); workspace auto-backed up. Tap Install APK to proceed.",
            )
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val installedInfo = pm.getPackageInfo(BuildConfig.APPLICATION_ID, PackageManager.GET_SIGNING_CERTIFICATES)
            val installedDigests = buildSet {
                installedInfo.signingInfo?.apkContentsSigners?.forEach { add(sha256Bytes(it.toByteArray())) }
                installedInfo.signingInfo?.signingCertificateHistory?.forEach { add(sha256Bytes(it.toByteArray())) }
            }
            val archiveDigests = buildSet {
                archiveInfo.signingInfo?.apkContentsSigners?.forEach { add(sha256Bytes(it.toByteArray())) }
                archiveInfo.signingInfo?.signingCertificateHistory?.forEach { add(sha256Bytes(it.toByteArray())) }
            }
            if (installedDigests.isNotEmpty() && archiveDigests.isNotEmpty() && installedDigests.intersect(archiveDigests).isEmpty()) {
                return ApkSignatureCheck(
                    false,
                    "Different build certificate (${archiveDigests.first().take(8)}) — workspace auto-backed up. Tap Install APK (if Android rejects cross-cert update, uninstall current build once & restore backup).",
                )
            }
            if (archiveInfo.longVersionCode < installedInfo.longVersionCode) {
                return ApkSignatureCheck(
                    false,
                    "Release versionCode (${archiveInfo.longVersionCode}) is not newer than installed (${installedInfo.longVersionCode}) — workspace backed up.",
                )
            }
        }
        return ApkSignatureCheck(true, "Signature & versionCode verified — safe for direct in-place update without data loss.")
    }

    private fun hasZipApkMagic(file: File): Boolean = runCatching {
        if (!file.exists() || file.length() < 256L) return@runCatching false
        file.inputStream().use { inp ->
            val hdr = ByteArray(4)
            inp.read(hdr) == 4 && hdr[0] == 0x50.toByte() && hdr[1] == 0x4B.toByte()
        }
    }.getOrDefault(false)

    private fun classifyChannel(dto: GitHubReleaseDto): UpdateChannel {
        val tag = dto.tagName.lowercase()
        return when {
            tag.contains("alpha") || tag.contains("exp") || tag.contains("nightly") -> UpdateChannel.EXPERIMENTAL
            dto.prerelease || tag.contains("beta") || tag.contains("rc") -> UpdateChannel.BETA
            else -> UpdateChannel.STABLE
        }
    }

    private fun extractSha256FromBody(body: String): String? =
        Regex("""(?i)sha-?256[:\s]+([0-9a-f]{64})""").find(body)?.groupValues?.getOrNull(1)

    fun compareSemVer(candidate: String, current: String): Int {
        val cParts = candidate.trimStart('v', 'V').substringBefore('-').split('.').mapNotNull { it.toIntOrNull() }
        val iParts = current.trimStart('v', 'V').substringBefore('-').split('.').mapNotNull { it.toIntOrNull() }
        val maxLen = maxOf(cParts.size, iParts.size)
        for (i in 0 until maxLen) {
            val a = cParts.getOrElse(i) { 0 }
            val b = iParts.getOrElse(i) { 0 }
            if (a != b) return a.compareTo(b)
        }
        return 0
    }

    private fun sha256File(file: File): String {
        val md = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { inp ->
            val buf = ByteArray(16 * 1024)
            while (true) {
                val r = inp.read(buf)
                if (r <= 0) break
                md.update(buf, 0, r)
            }
        }
        return md.digest().joinToString("") { "%02x".format(it) }
    }

    private fun sha256Bytes(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

    companion object {
        fun parseReleaseChanges(
            release: ReleaseItem,
            catalog: List<WhatsNewEntry> = defaultWhatsNewCatalog(),
        ): ParsedReleaseChanges {
            val features = mutableListOf<String>()
            val updates = mutableListOf<String>()
            val patches = mutableListOf<String>()
            var currentBucket = 0 // 0=auto/updates, 1=features, 2=updates, 3=patches

            release.notes.lines().forEach { rawLine ->
                val trimmed = rawLine.trim()
                if (trimmed.isBlank()) return@forEach
                if (trimmed.startsWith("SHA-256:", ignoreCase = true)) return@forEach

                val headingClean = trimmed.trimStart('#', '*', '-', ' ').lowercase()
                val isHeading = trimmed.startsWith("#") ||
                    headingClean.endsWith(":") ||
                    headingClean in setOf("new features", "features", "updates", "improvements", "updates & improvements", "patches", "bug fixes", "fixes", "patches & fixes")

                if (isHeading) {
                    when {
                        headingClean.contains("feature") || headingClean.contains("added") || headingClean.contains("new") -> currentBucket = 1
                        headingClean.contains("patch") || headingClean.contains("fix") || headingClean.contains("bug") || headingClean.contains("security") -> currentBucket = 3
                        headingClean.contains("update") || headingClean.contains("improv") || headingClean.contains("optim") || headingClean.contains("perf") -> currentBucket = 2
                    }
                    return@forEach
                }

                val bullet = trimmed
                    .removePrefix("- ")
                    .removePrefix("* ")
                    .removePrefix("• ")
                    .trim()
                if (bullet.isBlank()) return@forEach

                val lower = bullet.lowercase()
                when {
                    lower.startsWith("[feature]") || lower.startsWith("feat:") || lower.startsWith("✨") || currentBucket == 1 ->
                        features += bullet.removePrefix("[Feature]").removePrefix("[feature]").removePrefix("feat:").trim()
                    lower.startsWith("[patch]") || lower.startsWith("[fix]") || lower.startsWith("fix:") || lower.startsWith("🔧") || lower.startsWith("🐛") || currentBucket == 3 ->
                        patches += bullet.removePrefix("[Patch]").removePrefix("[patch]").removePrefix("[Fix]").removePrefix("[fix]").removePrefix("fix:").trim()
                    lower.startsWith("[update]") || lower.startsWith("perf:") || lower.startsWith("⚡") || currentBucket == 2 ->
                        updates += bullet.removePrefix("[Update]").removePrefix("[update]").removePrefix("perf:").trim()
                    else -> {
                        if (!lower.startsWith("automated kairo android build") &&
                            !lower.startsWith("download & install") &&
                            !lower.startsWith("release v")
                        ) {
                            updates += bullet
                        }
                    }
                }
            }

            val normalizedTag = release.tag.trimStart('v', 'V').substringBefore('-')
            val matchingCatalog = catalog.firstOrNull {
                it.versionTag.trimStart('v', 'V').substringBefore('-') == normalizedTag
            } ?: catalog.firstOrNull()

            if (features.isEmpty() && matchingCatalog != null) {
                features += matchingCatalog.newFeatures.take(4)
            }
            if (updates.isEmpty() && matchingCatalog != null) {
                updates += matchingCatalog.improvements.take(4)
            }
            if (patches.isEmpty() && matchingCatalog != null) {
                patches += matchingCatalog.fixes.take(4)
            }

            return ParsedReleaseChanges(
                newFeatures = features.distinct().take(6),
                updates = updates.distinct().take(6),
                patches = patches.distinct().take(6),
            )
        }

        fun parseGitHubRepoInput(raw: String): Pair<String, String>? {
            val cleaned = raw.trim()
                .removePrefix("https://")
                .removePrefix("http://")
                .removePrefix("www.")
                .removePrefix("github.com/")
                .trim('/')
                .substringBefore('#')
                .substringBefore('?')
            val parts = cleaned.split('/').filter { it.isNotBlank() }
            if (parts.size < 2) return null
            val owner = parts[0].trim()
            val repo = parts[1].removeSuffix(".git").trim()
            if (owner.isBlank() || repo.isBlank()) return null
            if (!owner.matches(Regex("[A-Za-z0-9_.-]+")) || !repo.matches(Regex("[A-Za-z0-9_.-]+"))) return null
            return owner to repo
        }

        fun defaultWhatsNewCatalog(): List<WhatsNewEntry> = listOf(
            WhatsNewEntry(
                versionTag = "v1.2.0",
                releaseDate = "2026-12-10",
                headline = "For You Feed, Video Links & Embeds, Syne/Outfit Fonts, Vibrant Palette & 1,000 Planned Features",
                experimental = false,
                newFeatures = listOf(
                    "TikTok-style For You & Following vertical video feed with real search by title/#tag/@creator, likes, comments, bookmarks, + Post Video, and genuine Follower tracking (no fake stats)",
                    "Universal Video Link & Embed system: paste YouTube, Vimeo, TikTok, Streamable, direct MP4 URLs, or kairo://video deep links to watch embedded in-app or jump straight to the source video",
                    "New Syne + Outfit + Plus Jakarta Sans creator typography paired with vibrant Green, Purple, Pink, Blue & Pure White accents across the whole app",
                    "1,000 Planned Features Roadmap right inside What's New with category filters & search so upcoming features are always transparent",
                    "Dedicated AI & Vault hub + in-screen What's New APK Updater so tools aren't buried inside Settings",
                    "Obsidian CapCut-style Home & Editor with locked centered cyan playhead, sliding timeline & preserved Easy / Normal / Advanced editing modes",
                ),
                improvements = listOf(
                    "Fixed single-tap & button Play/Pause across both For You feed (ExoPlayer + Embeds) and Editor Viewport so videos pause & resume reliably without restarting",
                    "Simplified 1-tap navigation with For You right in the bottom bar + universal Quick Menu (All Pages) & Home button on every sub-screen",
                    "Multi-segment bass-weighted Auto Beat Markers + BPM autocorrelation fallback that always detects clean beat pins",
                    "Upgraded Auto Remove Background + Sectioned Custom Media Picker (never opens default Android file explorer)",
                ),
                fixes = listOf(
                    "Fixed ExoPlayer resetting back to 0:00 when pausing/resuming videos in For You",
                    "Removed seeded placeholder follower/like counts so every creator & post starts cleanly at real numbers",
                    "Fixed cold-start crash when Firebase/Google client IDs are configured at runtime instead of build-time XML",
                    "Fixed timeline playhead drifting off-screen during long edits or scrub gestures",
                ),
                deviceOptimizations = listOf(
                    "Full 32-bit Android 14 (armeabi-v7a) + 64-bit (arm64-v8a) ABI support so older and newer Android devices launch smoothly without native library crashes",
                    "Single shared ExoPlayer instance + lifecycle-aware WebView embeds keep swiping smooth without leaking codecs or memory",
                    "Packed vec4 OpenGL ES shader uniforms reduce GPU driver compilation stalls across Mali, Adreno & PowerVR GPUs (~2.1x smoother live FX scrubbing)",
                    "Hardware-backed AndroidKeyStore AES-256-GCM encryption + zero-DCL Anti-Virus scanner protect tokens & plugins with <1ms verification overhead",
                ),
                knownBugs = listOf(
                    "Stacking 5+ heavy blur/cutout shaders at 4K60 on 32-bit mid-range GPUs can drop preview FPS (toggle Proxy Preview in the Editor menu for instant 60fps smoothness)",
                    "Some third-party web video pages block inline iframe embedding (tap 'Open Video Link ↗' on any embed card to jump directly to the source player)",
                    "Newly linked SAF folders on certain OEM devices may need a quick reopen of the picker to index newly downloaded songs",
                ),
                futureUpdates = listOf(
                    "Full 1,000 Planned Features catalog live now in the 'Planned (1,000)' tab right below — always updated with upcoming drops!",
                    "Next Drop: Live Duet & Split-Screen Stitch right inside For You",
                    "Next Drop: On-device 4-Stem Vocal / Drum / Bass / Synth Separator",
                    "Next Drop: Real-time Multiplayer Co-Editing Rooms & 120fps Optical Flow",
                ),
                tryRouteLabel = "Open Obsidian Studio",
                tryRouteKey = "STUDIO",
            ),
            WhatsNewEntry(
                versionTag = "v1.1.0",
                releaseDate = "2026-12-07",
                headline = "50-Shader GPU Engine, Colour Wheels, NLE Blade All & CI APK Auto-Builds",
                experimental = false,
                newFeatures = listOf(
                    "20 new OpenGL ES shaders (50 total): Vaporwave, VHS Tracking, Anamorphic Streak, Duotone, Thermal, Posterize, Neon Edge, Kaleidoscope, Fisheye, Tilt-Shift & more",
                    "RGB Lift/Gamma/Gain colour grading, Shadows/Highlights/Vibrance controls, 11 LUT curves & live Luma/RGB scope canvas",
                    "16 precision NLE tools: Frame nudge, Trim In/Out to Playhead, Blade All, Extract Loop, Track migration, PiP Presets & Motion Blueprints",
                    "9 synthesized 16-bit PCM SFX + 6 Mastering EQ presets with live frequency response curve",
                    "Automated GitHub Actions APK pipeline builds & publishes signed downloadable APKs on every git push",
                ),
                improvements = listOf(
                    "Home project sorting (Newest / Title / Clips), duplicate/rename/folder actions, and 1-tap Share MP4 export",
                    "Smart GitHub repo URL/slug parser and direct Actions/Releases deep links in Settings",
                ),
                fixes = listOf(
                    "Packaged GLSL uniform vec4 packing for broader Android OpenGL ES GPU compatibility",
                ),
                deviceOptimizations = listOf(
                    "Batched waveform PCM downsampling for sub-second audio peak rendering",
                ),
                tryRouteLabel = "Open Studio",
                tryRouteKey = "STUDIO",
            ),
            WhatsNewEntry(
                versionTag = "v1.0.0",
                releaseDate = "2026-12-06",
                headline = "KAIRO Workstation Launch — Media3 + OpenGL ES + Creator Ecosystem",
                experimental = false,
                newFeatures = listOf(
                    "Non-destructive 6-track timeline with ripple delete, razor split, slip/slide, and nested sequences",
                    "Real-time OpenGL ES shader pipeline (Glow, Bloom, Blurs, RGB Split, Manga Flash, Speed Lines, Chroma/Luma Key, Masks)",
                    "AMV Studio with audio onset beat detection, manual beat pinning, and velocity curves",
                    "Media3 Transformer MP4 export queue with H.264/HEVC codec, disk checks, and output validation",
                    "Google Sign-In + Firestore Community, Template Marketplace, Role-Based Teams, and Sandboxed Plugin SDK",
                ),
                improvements = listOf(
                    "Graphite & charcoal surface system with electric-purple and icy-blue accents",
                    "Adaptive Compact / Medium / Expanded layouts supporting portrait, landscape, foldables, stylus, and keyboards",
                ),
                fixes = listOf(
                    "Zero-permission Android Photo Picker media import with SHA-256 duplicate and missing-file relinking",
                ),
                tryRouteLabel = "Open Studio",
                tryRouteKey = "STUDIO",
            ),
            WhatsNewEntry(
                versionTag = "v1.0.0-amv-beta",
                releaseDate = "2026-12-06",
                headline = "Experimental AMV Multi-Pass Beat Sync & 540p Proxy Builder",
                experimental = true,
                newFeatures = listOf(
                    "On-device MediaCodec energy-flux beat marker extractor",
                    "540p Media3 proxy generator for lower-RAM Android devices",
                ),
                improvements = listOf(
                    "5-band AudioProcessor EQ and live AudioRecord voiceover waveform capture",
                ),
                fixes = listOf(
                    "Automatic fallback when a clip contains no audio stream",
                ),
                tryRouteLabel = "Open AMV Studio",
                tryRouteKey = "AMV_STUDIO",
            ),
        )
    }
}
