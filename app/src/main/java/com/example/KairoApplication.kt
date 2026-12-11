package com.example

import android.app.ActivityManager
import android.app.Application
import android.content.Context
import android.os.Process
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.example.ai.KairoAiDirector
import com.example.auth.KairoAuthManager
import com.example.core.diagnostics.DeviceDiagnosticsEngine
import com.example.data.local.KairoArtistMusicRepository
import com.example.data.local.KairoDatabase
import com.example.data.local.KairoDiscordRepository
import com.example.data.local.KairoShortsRepository
import com.example.data.local.LocalProjectRepository
import com.example.data.prefs.KairoPreferencesRepository
import com.example.data.remote.CloudEcosystemRepository
import com.example.media.KairoCompositionBuilder
import com.example.media.KairoExportManager
import com.example.media.MediaAssetAnalyzer
import com.example.media.VoiceoverRecorder
import com.example.plugins.PluginSandboxEngine
import com.example.security.KairoEncryptedVault
import com.example.updates.GitHubReleasesUpdater
import com.example.updates.KairoWorkspaceBackupManager
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import java.io.File

class KairoAppContainer(application: Application) {
    val appContext: Context = application.applicationContext
    val encryptedVault: KairoEncryptedVault by lazy { KairoEncryptedVault(application) }
    val database: KairoDatabase by lazy { KairoDatabase.build(application) }
    val preferencesRepository: KairoPreferencesRepository by lazy { KairoPreferencesRepository(application) }
    val localProjectRepository: LocalProjectRepository by lazy { LocalProjectRepository(database) }
    val diagnosticsEngine: DeviceDiagnosticsEngine by lazy { DeviceDiagnosticsEngine(application) }
    val mediaAnalyzer: MediaAssetAnalyzer by lazy { MediaAssetAnalyzer(application, database.mediaAssetDao()) }
    val compositionBuilder: KairoCompositionBuilder by lazy { KairoCompositionBuilder(application) }
    val exportManager: KairoExportManager by lazy {
        KairoExportManager(application, database.exportJobDao(), localProjectRepository, compositionBuilder)
    }
    val voiceoverRecorder: VoiceoverRecorder by lazy { VoiceoverRecorder(application) }
    val pluginSandboxEngine: PluginSandboxEngine by lazy { PluginSandboxEngine(database.pluginDao(), database.auditLogDao()) }
    val releasesUpdater: GitHubReleasesUpdater by lazy { GitHubReleasesUpdater(application) }
    val workspaceBackupManager: KairoWorkspaceBackupManager by lazy { KairoWorkspaceBackupManager(application, database) }
    val artistMusicRepository: KairoArtistMusicRepository by lazy {
        KairoArtistMusicRepository(application, mediaAnalyzer, database.artistTrackDao())
    }
    val discordRepository: KairoDiscordRepository by lazy {
        KairoDiscordRepository(application, { firestoreDb }, { firebaseAuthOrNull }, database.communityMessageDao())
    }
    val shortsRepository: KairoShortsRepository by lazy {
        KairoShortsRepository(
            context = application,
            firestoreProvider = { firestoreDb },
            authProvider = { firebaseAuthOrNull },
            userAccountStateDao = database.userAccountStateDao(),
            shortPostDao = database.shortPostDao(),
        )
    }
    val aiDirector: KairoAiDirector by lazy { KairoAiDirector(encryptedVault) }

    fun ensureFirebaseInitialized(): Boolean = runCatching {
        if (FirebaseApp.getApps(appContext).isNotEmpty()) return@runCatching true
        val defaultApp = FirebaseApp.initializeApp(appContext)
        if (defaultApp != null) return@runCatching true

        val apiKey = encryptedVault.getSecret(KairoEncryptedVault.KEY_FIREBASE_API_KEY)
        val appId = encryptedVault.getSecret(KairoEncryptedVault.KEY_FIREBASE_APP_ID)
        val projectId = encryptedVault.getSecret(KairoEncryptedVault.KEY_FIREBASE_PROJECT_ID)
        if (!apiKey.isNullOrBlank() && !appId.isNullOrBlank() && !projectId.isNullOrBlank()) {
            val opts = FirebaseOptions.Builder()
                .setApiKey(apiKey)
                .setApplicationId(appId)
                .setProjectId(projectId)
                .build()
            FirebaseApp.initializeApp(appContext, opts) != null
        } else {
            false
        }
    }.getOrDefault(false)

    private val firebaseAuthOrNull: FirebaseAuth?
        get() = runCatching { if (ensureFirebaseInitialized()) Firebase.auth else null }.getOrNull()

    val firestoreDb: FirebaseFirestore?
        get() = runCatching {
            if (!ensureFirebaseInitialized()) return@runCatching null
            val runtimeDb = encryptedVault.getSecret(KairoEncryptedVault.KEY_FIREBASE_DATABASE_ID)?.takeIf { it.isNotBlank() }
            val resId = appContext.resources.getIdentifier(
                "firestore_database_id",
                "string",
                appContext.packageName,
            )
            val dbId = runtimeDb ?: if (resId != 0) appContext.getString(resId).takeIf { it.isNotBlank() } else null
            if (dbId != null) FirebaseFirestore.getInstance(dbId) else FirebaseFirestore.getInstance()
        }.getOrNull()

    val authManager: KairoAuthManager by lazy {
        KairoAuthManager(
            authProvider = { firebaseAuthOrNull },
            encryptedVault = encryptedVault,
        )
    }
    val cloudRepository: CloudEcosystemRepository by lazy {
        CloudEcosystemRepository(firestoreDb, firebaseAuthOrNull)
    }
}

class KairoApplication : Application(), ImageLoaderFactory {
    lateinit var container: KairoAppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = KairoAppContainer(this)
    }

    override fun newImageLoader(): ImageLoader {
        val am = getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val isConstrainedMem = am?.isLowRamDevice == true || !Process.is64Bit()
        return ImageLoader.Builder(this)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(if (isConstrainedMem) 0.14 else 0.22)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(File(cacheDir, "kairo_image_cache"))
                    .maxSizeBytes(if (isConstrainedMem) 64L * 1024L * 1024L else 128L * 1024L * 1024L)
                    .build()
            }
            .allowRgb565(true)
            .crossfade(false)
            .respectCacheHeaders(false)
            .build()
    }
}
