package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.KairoAppContainer
import com.example.core.diagnostics.DeviceCapabilitiesSnapshot
import com.example.core.model.AspectRatioPreset
import com.example.core.model.ExportCodec
import com.example.core.model.ExportResolution
import com.example.core.model.OrientationPolicy
import com.example.core.model.PreviewQualityTier
import com.example.core.model.ThemeMode
import com.example.core.model.TimelineProjectDocument
import com.example.core.model.UpdateChannel
import com.example.core.model.WorkspaceDensityMode
import com.example.data.local.AuditLogEntity
import com.example.data.local.ExportJobEntity
import com.example.data.local.InstalledPluginEntity
import com.example.data.local.MediaAssetEntity
import com.example.data.local.ProjectEntity
import com.example.data.local.UserPresetEntity
import com.example.data.prefs.KairoUserPreferences
import com.example.plugins.PluginCapability
import com.example.plugins.PluginManifest
import com.example.plugins.PluginValidationResult
import com.example.updates.ReleaseItem
import com.example.updates.UpdaterUiState
import com.example.updates.WhatsNewEntry
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainViewModel(
    private val container: KairoAppContainer,
) : ViewModel() {

    val preferences: StateFlow<KairoUserPreferences> = container.preferencesRepository.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), KairoUserPreferences())

    val projects: StateFlow<List<ProjectEntity>> = container.localProjectRepository.observeProjects()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    val allAssets: StateFlow<List<MediaAssetEntity>> = container.localProjectRepository.observeAllAssets()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    val exportJobs: StateFlow<List<ExportJobEntity>> = container.localProjectRepository.observeExportJobs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    val presets: StateFlow<List<UserPresetEntity>> = container.localProjectRepository.observePresets()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    val installedPlugins: StateFlow<List<InstalledPluginEntity>> = container.localProjectRepository.observePlugins()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    val auditLogs: StateFlow<List<AuditLogEntity>> = container.localProjectRepository.observeAuditLogs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    val authUser: StateFlow<FirebaseUser?> = container.authManager.observeUser()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), container.authManager.currentUser())

    val updaterState: StateFlow<UpdaterUiState> = container.releasesUpdater.state

    private val _capabilities = MutableStateFlow(container.diagnosticsEngine.baselineCapabilities())
    val capabilities: StateFlow<DeviceCapabilitiesSnapshot> = _capabilities.asStateFlow()

    private val _bannerMessage = MutableStateFlow<String?>(null)
    val bannerMessage: StateFlow<String?> = _bannerMessage.asStateFlow()

    val whatsNewCatalog: List<WhatsNewEntry> = container.releasesUpdater.whatsNewCatalog()

    val builtInPlugins: List<PluginManifest> = container.pluginSandboxEngine.builtInCatalog()
    val sdkDocs = container.pluginSandboxEngine.sdkDocumentation()

    init {
        viewModelScope.launch(Dispatchers.Default) {
            runCatching { container.diagnosticsEngine.inspectCapabilities() }
                .onSuccess { _capabilities.value = it }
        }
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { container.localProjectRepository.ensureStarterPresetsSeeded() }
        }
    }

    fun clearBanner() {
        _bannerMessage.value = null
    }

    fun postBanner(msg: String) {
        _bannerMessage.value = msg
    }

    fun refreshCapabilities() {
        viewModelScope.launch(Dispatchers.Default) {
            runCatching { container.diagnosticsEngine.inspectCapabilities() }
                .onSuccess { _capabilities.value = it }
        }
    }

    fun createNewProject(
        title: String,
        ratio: AspectRatioPreset = AspectRatioPreset.RATIO_16_9,
        fps: Int = 30,
        isAmv: Boolean = false,
        onCreated: (String) -> Unit,
    ) {
        viewModelScope.launch {
            val doc = container.localProjectRepository.createProject(title, ratio, fps, isAmv)
            onCreated(doc.projectId)
        }
    }

    fun createProjectWithMedia(
        title: String,
        uris: List<Uri>,
        ratio: AspectRatioPreset = AspectRatioPreset.RATIO_9_16,
        fps: Int = 30,
        isAmv: Boolean = false,
        onCreated: (String) -> Unit,
    ) {
        viewModelScope.launch {
            var workingDoc = container.localProjectRepository.createProject(title, ratio, fps, isAmv)
            uris.forEach { uri ->
                val result = container.mediaAnalyzer.importMediaUri(workingDoc.projectId, uri, null)
                val asset = result.asset
                val assetType = com.example.core.model.TrackType.valueOf(asset.mediaType)
                val desiredTrackType = if (assetType == com.example.core.model.TrackType.IMAGE) {
                    com.example.core.model.TrackType.VIDEO
                } else {
                    assetType
                }
                val targetTrack = workingDoc.tracks.firstOrNull { it.type == desiredTrackType && !it.locked }?.id
                    ?: "track_v1"
                workingDoc = com.example.core.timeline.TimelineEngine.addClip(
                    doc = workingDoc,
                    trackId = targetTrack,
                    title = asset.displayName,
                    mediaUri = asset.uriString,
                    mediaType = assetType,
                    durationMs = asset.durationMs,
                )
            }
            if (uris.isNotEmpty()) {
                container.localProjectRepository.saveDocument(workingDoc)
            }
            onCreated(workingDoc.projectId)
        }
    }

    fun createProjectFromCustomPicker(
        title: String,
        uris: List<Uri>,
        existingAssets: List<MediaAssetEntity> = emptyList(),
        sfxPresets: List<com.example.media.SfxPreset> = emptyList(),
        ratio: AspectRatioPreset = AspectRatioPreset.RATIO_9_16,
        fps: Int = 30,
        isAmv: Boolean = false,
        onCreated: (String) -> Unit,
    ) {
        viewModelScope.launch {
            var workingDoc = container.localProjectRepository.createProject(title, ratio, fps, isAmv)
            val assetDao = container.database.mediaAssetDao()

            existingAssets.forEach { srcAsset ->
                val clonedAsset = if (srcAsset.projectId == workingDoc.projectId) {
                    srcAsset
                } else {
                    srcAsset.copy(
                        id = java.util.UUID.randomUUID().toString(),
                        projectId = workingDoc.projectId,
                        importedAt = System.currentTimeMillis(),
                    ).also { assetDao.upsert(it) }
                }
                val assetType = runCatching { com.example.core.model.TrackType.valueOf(clonedAsset.mediaType) }
                    .getOrDefault(com.example.core.model.TrackType.VIDEO)
                val desiredType = if (assetType == com.example.core.model.TrackType.IMAGE) {
                    com.example.core.model.TrackType.VIDEO
                } else {
                    assetType
                }
                val targetTrack = workingDoc.tracks.firstOrNull { it.type == desiredType && !it.locked }?.id
                    ?: "track_v1"
                workingDoc = com.example.core.timeline.TimelineEngine.addClip(
                    doc = workingDoc,
                    trackId = targetTrack,
                    title = clonedAsset.displayName,
                    mediaUri = clonedAsset.uriString,
                    mediaType = assetType,
                    durationMs = clonedAsset.durationMs,
                )
            }

            uris.forEach { uri ->
                val result = container.mediaAnalyzer.importMediaUri(workingDoc.projectId, uri, null)
                val asset = result.asset
                val assetType = com.example.core.model.TrackType.valueOf(asset.mediaType)
                val desiredType = if (assetType == com.example.core.model.TrackType.IMAGE) {
                    com.example.core.model.TrackType.VIDEO
                } else {
                    assetType
                }
                val targetTrack = workingDoc.tracks.firstOrNull { it.type == desiredType && !it.locked }?.id
                    ?: "track_v1"
                workingDoc = com.example.core.timeline.TimelineEngine.addClip(
                    doc = workingDoc,
                    trackId = targetTrack,
                    title = asset.displayName,
                    mediaUri = asset.uriString,
                    mediaType = assetType,
                    durationMs = asset.durationMs,
                )
            }

            sfxPresets.forEach { preset ->
                val wavUri = com.example.media.SfxSynthesizer.generateWav(container.appContext, workingDoc.projectId, preset)
                val result = container.mediaAnalyzer.importMediaUri(
                    workingDoc.projectId,
                    wavUri,
                    com.example.core.model.TrackType.AUDIO,
                    folderName = "SFX",
                )
                val audioTrack = workingDoc.tracks.firstOrNull {
                    it.type == com.example.core.model.TrackType.AUDIO && !it.locked
                }?.id ?: "track_a1"
                workingDoc = com.example.core.timeline.TimelineEngine.addClip(
                    doc = workingDoc,
                    trackId = audioTrack,
                    title = preset.displayName,
                    mediaUri = result.asset.uriString,
                    mediaType = com.example.core.model.TrackType.AUDIO,
                    durationMs = result.asset.durationMs,
                )
            }

            if (uris.isNotEmpty() || existingAssets.isNotEmpty() || sfxPresets.isNotEmpty()) {
                container.localProjectRepository.saveDocument(workingDoc)
            }
            onCreated(workingDoc.projectId)
        }
    }

    fun importTemplateIntoLocalProject(
        title: String,
        payloadJson: String,
        onCreated: (String) -> Unit,
    ) {
        viewModelScope.launch {
            val decoded = container.localProjectRepository.decodeDocument(payloadJson)
            val doc = if (decoded != null) {
                decoded.copy(
                    projectId = java.util.UUID.randomUUID().toString(),
                    title = "$title (Template)",
                    revision = 1L,
                )
            } else {
                TimelineProjectDocument(
                    title = "$title (Template)",
                    isAmvProject = title.contains("AMV", ignoreCase = true),
                )
            }
            container.localProjectRepository.saveDocument(doc)
            container.localProjectRepository.logAction(doc.projectId, "TIMELINE", "Import Template", "Created project from template '$title'")
            onCreated(doc.projectId)
        }
    }

    fun deleteProject(projectId: String) {
        viewModelScope.launch {
            container.localProjectRepository.deleteProject(projectId)
            _bannerMessage.value = "Project deleted"
        }
    }

    fun duplicateProject(projectId: String) {
        viewModelScope.launch {
            val copy = container.localProjectRepository.duplicateProject(projectId)
            _bannerMessage.value = if (copy != null) "Duplicated as '${copy.title}'" else "Could not duplicate project"
        }
    }

    fun renameProjectOnHome(projectId: String, newTitle: String) {
        viewModelScope.launch {
            container.localProjectRepository.renameProjectTitle(projectId, newTitle)
            _bannerMessage.value = "Renamed project"
        }
    }

    fun setProjectFolder(projectId: String, folderName: String) {
        viewModelScope.launch {
            container.localProjectRepository.moveProjectFolder(projectId, folderName)
            _bannerMessage.value = "Moved to folder '$folderName'"
        }
    }

    fun clearCompletedExports() {
        viewModelScope.launch {
            container.localProjectRepository.clearFinishedExports()
            _bannerMessage.value = "Cleared finished export jobs"
        }
    }

    fun togglePresetFavorite(preset: UserPresetEntity) {
        viewModelScope.launch {
            container.localProjectRepository.togglePresetFavorite(preset.id, !preset.favorite)
        }
    }

    fun cancelExportJob(jobId: String) {
        container.exportManager.cancelExport(viewModelScope, jobId)
    }

    // --- Plugin Actions ---

    fun validatePluginManifest(rawJson: String): PluginValidationResult =
        container.pluginSandboxEngine.validateManifestJson(rawJson)

    fun installPlugin(manifest: PluginManifest, granted: Set<PluginCapability> = manifest.capabilities.toSet()) {
        viewModelScope.launch {
            container.pluginSandboxEngine.installManifest(manifest, granted)
                .onSuccess { _bannerMessage.value = "Installed plugin '${manifest.name}'" }
                .onFailure { _bannerMessage.value = it.localizedMessage ?: "Plugin install blocked" }
        }
    }

    fun togglePluginEnabled(id: String, enabled: Boolean) {
        viewModelScope.launch {
            container.pluginSandboxEngine.setPluginEnabled(id, enabled)
        }
    }

    fun uninstallPlugin(id: String) {
        viewModelScope.launch {
            container.pluginSandboxEngine.uninstallPlugin(id)
            _bannerMessage.value = "Plugin removed"
        }
    }

    fun setGlobalPluginKillSwitch(active: Boolean) {
        viewModelScope.launch {
            container.preferencesRepository.updatePluginKillSwitch(active)
            container.pluginSandboxEngine.setEmergencyKillSwitch(active)
            _bannerMessage.value = if (active) "Emergency plugin kill-switch engaged" else "Plugin sandbox restored"
        }
    }

    // --- GitHub Releases & What's New ---

    fun checkUpdates() {
        val prefs = preferences.value
        viewModelScope.launch {
            container.releasesUpdater.checkForUpdates(prefs.githubRepoOwner, prefs.githubRepoName, prefs.updateChannel)
        }
    }

    fun downloadReleaseApk(release: ReleaseItem) {
        viewModelScope.launch {
            container.releasesUpdater.downloadAndVerifyApk(release)
        }
    }

    fun cancelReleaseDownload() {
        container.releasesUpdater.cancelDownload()
    }

    fun launchVerifiedUpdateInstaller() {
        val file = updaterState.value.verifiedApkFile ?: return
        container.releasesUpdater.launchSystemInstaller(file)
            .onFailure { _bannerMessage.value = it.localizedMessage ?: "Could not launch system installer" }
    }

    fun markWhatsNewViewed(tag: String) {
        viewModelScope.launch {
            container.preferencesRepository.markReleaseViewed(tag)
        }
    }

    // --- Settings Actions ---

    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { container.preferencesRepository.updateThemeMode(mode) }
    fun setOrientationPolicy(policy: OrientationPolicy) = viewModelScope.launch { container.preferencesRepository.updateOrientationPolicy(policy) }
    fun setWorkspaceDensity(mode: WorkspaceDensityMode) = viewModelScope.launch { container.preferencesRepository.updateWorkspaceDensity(mode) }
    fun setPreviewQuality(tier: PreviewQualityTier) = viewModelScope.launch { container.preferencesRepository.updatePreviewQuality(tier) }
    fun setBatteryAware(enabled: Boolean) = viewModelScope.launch { container.preferencesRepository.updateBatteryAware(enabled) }
    fun setHaptics(enabled: Boolean) = viewModelScope.launch { container.preferencesRepository.updateHaptics(enabled) }
    fun setAutosaveInterval(sec: Int) = viewModelScope.launch { container.preferencesRepository.updateAutosaveInterval(sec) }
    fun setDefaultResolution(res: ExportResolution) = viewModelScope.launch { container.preferencesRepository.updateDefaultResolution(res) }
    fun setDefaultFps(fps: Int) = viewModelScope.launch { container.preferencesRepository.updateDefaultFps(fps) }
    fun setDefaultBitrate(mbps: Float) = viewModelScope.launch { container.preferencesRepository.updateDefaultBitrate(mbps) }
    fun setDefaultCodec(codec: ExportCodec) = viewModelScope.launch { container.preferencesRepository.updateDefaultCodec(codec) }
    fun setGitHubRepo(owner: String, repo: String) = viewModelScope.launch { container.preferencesRepository.updateGitHubRepo(owner, repo) }
    fun setGitHubRepoFromInput(rawInput: String): Boolean {
        val parsed = com.example.updates.GitHubReleasesUpdater.parseGitHubRepoInput(rawInput) ?: return false
        setGitHubRepo(parsed.first, parsed.second)
        _bannerMessage.value = "GitHub repository set to ${parsed.first}/${parsed.second}"
        return true
    }
    fun setUpdateChannel(channel: UpdateChannel) = viewModelScope.launch { container.preferencesRepository.updateChannel(channel) }
    fun setAutoCheckUpdates(enabled: Boolean) = viewModelScope.launch { container.preferencesRepository.updateAutoCheckUpdates(enabled) }
    fun setTelemetryOptIn(enabled: Boolean) = viewModelScope.launch { container.preferencesRepository.updateTelemetryOptIn(enabled) }
    fun setLocalOnlyLock(enabled: Boolean) = viewModelScope.launch { container.preferencesRepository.updateLocalOnlyLock(enabled) }
    fun setNotifyExport(enabled: Boolean) = viewModelScope.launch { container.preferencesRepository.updateNotifyExport(enabled) }
    fun setNotifyCommunity(enabled: Boolean) = viewModelScope.launch { container.preferencesRepository.updateNotifyCommunity(enabled) }
    fun setNotifyTeam(enabled: Boolean) = viewModelScope.launch { container.preferencesRepository.updateNotifyTeam(enabled) }
    fun resetSettingsDefaults() = viewModelScope.launch {
        container.preferencesRepository.resetDefaults()
        _bannerMessage.value = "Settings reset to KAIRO defaults"
    }

    fun generateSanitizedDiagnosticsReport(includePrivatePaths: Boolean = false): String =
        container.diagnosticsEngine.buildSanitizedDiagnosticsBundle(
            caps = capabilities.value,
            recentLogs = auditLogs.value,
            includeMediaPaths = includePrivatePaths,
        )

    fun attemptAutoSignIn(context: Context) {
        container.authManager.attemptAutoSignIn(context, viewModelScope)
    }

    fun signInWithGoogle(context: Context, onError: (String) -> Unit) {
        container.authManager.signInWithGoogle(
            activityContext = context,
            scope = viewModelScope,
            onSuccess = { user ->
                viewModelScope.launch {
                    container.cloudRepository.ensureProfileInitialized(
                        displayName = user.displayName ?: "KAIRO Creator",
                        email = user.email,
                    )
                    _bannerMessage.value = "Signed in as ${user.displayName ?: user.email}"
                }
            },
            onCancelled = {
                _bannerMessage.value = "Google Sign-In cancelled"
            },
            onError = onError,
        )
    }

    fun signOut(context: Context) {
        container.authManager.signOut(context, viewModelScope) {
            _bannerMessage.value = "Signed out"
        }
    }

    fun deleteAccount(context: Context) {
        viewModelScope.launch {
            container.authManager.deleteAccount(context) { uid ->
                container.cloudRepository.deleteUserCloudRecords(uid)
            }.onSuccess {
                _bannerMessage.value = "Account and cloud records deleted"
            }.onFailure { err ->
                _bannerMessage.value = err.localizedMessage ?: "Re-authenticate via Google Sign-In before deleting account"
            }
        }
    }

    fun relinkMediaAsset(assetId: String, newUri: Uri) {
        viewModelScope.launch {
            container.database.mediaAssetDao().relinkAsset(assetId, newUri.toString())
            _bannerMessage.value = "Media relinked"
        }
    }
}
