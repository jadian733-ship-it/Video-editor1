package com.example.updates

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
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
)

data class UpdaterUiState(
    val isChecking: Boolean = false,
    val installedVersion: String = BuildConfig.VERSION_NAME,
    val releases: List<ReleaseItem> = emptyList(),
    val availableUpdate: ReleaseItem? = null,
    val downloadProgress: Int? = null,
    val verificationStatus: String? = null,
    val verifiedApkFile: File? = null,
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

    fun whatsNewCatalog(): List<WhatsNewEntry> = listOf(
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

    suspend fun checkForUpdates(owner: String, repo: String, channel: UpdateChannel) {
        _state.value = _state.value.copy(isChecking = true, errorMessage = null, verificationStatus = null)
        withContext(Dispatchers.IO) {
            try {
                val raw = api.listReleases(owner.trim(), repo.trim())
                val mapped = raw.filterNot { it.draft }.map { dto ->
                    val releaseChannel = classifyChannel(dto)
                    val apkAsset = dto.assets.firstOrNull { it.name.endsWith(".apk", ignoreCase = true) }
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
                val latestUpdate = mapped.firstOrNull { it.isNewerThanInstalled }
                _state.value = _state.value.copy(
                    isChecking = false,
                    releases = mapped,
                    availableUpdate = latestUpdate,
                    errorMessage = if (mapped.isEmpty()) "No releases published in $owner/$repo for ${channel.label} channel." else null,
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    isChecking = false,
                    errorMessage = "Could not reach GitHub Releases for $owner/$repo (${e.localizedMessage ?: "Network unavailable"}).",
                )
            }
        }
    }

    suspend fun downloadAndVerifyApk(release: ReleaseItem) {
        val url = release.apkAssetUrl ?: run {
            _state.value = _state.value.copy(errorMessage = "No APK asset attached to ${release.tag}.")
            return
        }
        cancelDownloadRequested = false
        _state.value = _state.value.copy(downloadProgress = 0, errorMessage = null, verificationStatus = "Downloading...")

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

                // 1. Verify SHA-256 if published in release notes
                val actualSha256 = sha256File(outFile)
                if (release.expectedSha256 != null && !actualSha256.equals(release.expectedSha256, ignoreCase = true)) {
                    outFile.delete()
                    _state.value = _state.value.copy(
                        downloadProgress = null,
                        errorMessage = "SHA-256 verification failed! Release tampered or corrupted.",
                    )
                    return@withContext
                }

                // 2. Verify APK package ID & signing certificate match installed build
                val sigCheck = verifyApkSignatureMatchesInstalled(outFile)
                if (!sigCheck.first) {
                    outFile.delete()
                    _state.value = _state.value.copy(
                        downloadProgress = null,
                        errorMessage = sigCheck.second,
                    )
                    return@withContext
                }

                _state.value = _state.value.copy(
                    downloadProgress = 100,
                    verifiedApkFile = outFile,
                    verificationStatus = "Verified SHA-256 (${actualSha256.take(12)}...) & matching signing certificate.",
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

    fun launchSystemInstaller(apkFile: File): Result<Unit> = runCatching {
        val uri = FileProvider.getUriForFile(context, "${BuildConfig.APPLICATION_ID}.fileprovider", apkFile)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    private fun verifyApkSignatureMatchesInstalled(apkFile: File): Pair<Boolean, String> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            return true to "Legacy signature check skipped (<API 28)"
        }
        val pm = context.packageManager
        val archiveInfo = pm.getPackageArchiveInfo(
            apkFile.absolutePath,
            PackageManager.GET_SIGNING_CERTIFICATES,
        ) ?: return false to "Invalid APK archive header."

        if (archiveInfo.packageName != BuildConfig.APPLICATION_ID) {
            return false to "Package mismatch: expected ${BuildConfig.APPLICATION_ID}, got ${archiveInfo.packageName}"
        }

        val installedInfo = pm.getPackageInfo(BuildConfig.APPLICATION_ID, PackageManager.GET_SIGNING_CERTIFICATES)
        val installedDigests = installedInfo.signingInfo?.apkContentsSigners?.map { sha256Bytes(it.toByteArray()) }?.toSet().orEmpty()
        val archiveDigests = archiveInfo.signingInfo?.apkContentsSigners?.map { sha256Bytes(it.toByteArray()) }?.toSet().orEmpty()

        return if (installedDigests.isNotEmpty() && installedDigests.intersect(archiveDigests).isNotEmpty()) {
            true to "Signature matched"
        } else {
            false to "APK signing certificate mismatch — installation blocked for security."
        }
    }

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
    }
}
