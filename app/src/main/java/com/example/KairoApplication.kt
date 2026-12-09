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
import com.example.data.local.KairoDatabase
import com.example.data.local.LocalProjectRepository
import com.example.data.prefs.KairoPreferencesRepository
import com.example.data.remote.CloudEcosystemRepository
import com.example.media.KairoCompositionBuilder
import com.example.media.KairoExportManager
import com.example.media.MediaAssetAnalyzer
import com.example.media.VoiceoverRecorder
import com.example.plugins.PluginSandboxEngine
import com.example.updates.GitHubReleasesUpdater
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import java.io.File

class KairoAppContainer(application: Application) {
    val appContext: Context = application.applicationContext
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
    val aiDirector: KairoAiDirector by lazy { KairoAiDirector() }

    private fun isFirebaseReady(): Boolean = runCatching {
        FirebaseApp.getApps(appContext).isNotEmpty() || FirebaseApp.initializeApp(appContext) != null
    }.getOrDefault(false)

    private val firebaseAuthOrNull: FirebaseAuth? by lazy {
        runCatching { if (isFirebaseReady()) Firebase.auth else null }.getOrNull()
    }

    val firestoreDb: FirebaseFirestore? by lazy {
        runCatching {
            if (!isFirebaseReady()) return@runCatching null
            val resId = appContext.resources.getIdentifier(
                "firestore_database_id",
                "string",
                appContext.packageName,
            )
            val dbId = if (resId != 0) appContext.getString(resId).takeIf { it.isNotBlank() } else null
            if (dbId != null) FirebaseFirestore.getInstance(dbId) else FirebaseFirestore.getInstance()
        }.getOrNull()
    }
    val authManager: KairoAuthManager by lazy { KairoAuthManager(firebaseAuthOrNull) }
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
