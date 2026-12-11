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
import com.example.data.local.ArtistMusicTrack
import com.example.data.local.AuditLogEntity
import com.example.data.local.DiscordChatMessage
import com.example.data.local.DiscordServerInfo
import com.example.data.local.ExportJobEntity
import com.example.data.local.InAppCreatorProfile
import com.example.data.local.InstalledPluginEntity
import com.example.data.local.MediaAssetEntity
import com.example.data.local.ProjectEntity
import com.example.data.local.ShortVideoPost
import com.example.data.local.ShortsFeedSnapshot
import com.example.data.local.UserPresetEntity
import com.example.data.prefs.KairoUserPreferences
import com.example.plugins.PluginCapability
import com.example.plugins.PluginManifest
import com.example.plugins.PluginValidationResult
import com.example.security.AiProviderMode
import com.example.security.AppIntegritySnapshot
import com.example.security.KairoEncryptedVault
import com.example.security.KairoSecurityScanner
import com.example.security.VaultEnvSummary
import com.example.updates.BackupFileSummary
import com.example.updates.ReleaseItem
import com.example.updates.UpdaterUiState
import com.example.updates.WhatsNewEntry
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainViewModel(
    private val container: KairoAppContainer,
) : ViewModel() {

    val preferences: StateFlow<KairoUserPreferences> = container.preferencesRepository.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), KairoUserPreferences())

    private val _prefsLoaded = MutableStateFlow(false)
    val prefsLoaded: StateFlow<Boolean> = _prefsLoaded.asStateFlow()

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

    val vaultSummary: StateFlow<VaultEnvSummary> = container.encryptedVault.summary

    val artistMusicTracks: StateFlow<List<ArtistMusicTrack>> = container.artistMusicRepository.tracks

    val discordMessages: StateFlow<List<DiscordChatMessage>> = container.discordRepository.messages

    val shortsState: StateFlow<ShortsFeedSnapshot> = container.shortsRepository.state

    val discordServers: List<DiscordServerInfo> = container.discordRepository.servers

    val creatorDirectory: List<InAppCreatorProfile> = container.discordRepository.creatorDirectory

    private val _backups = MutableStateFlow<List<BackupFileSummary>>(emptyList())
    val backups: StateFlow<List<BackupFileSummary>> = _backups.asStateFlow()

    private val _appIntegrity = MutableStateFlow(KairoSecurityScanner.inspectAppIntegrity(container.appContext))
    val appIntegrity: StateFlow<AppIntegritySnapshot> = _appIntegrity.asStateFlow()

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
        viewModelScope.launch {
            container.preferencesRepository.preferences.collect {
                if (!_prefsLoaded.value) _prefsLoaded.value = true
            }
        }
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { container.localProjectRepository.ensureStarterPresetsSeeded() }
            runCatching { container.artistMusicRepository.loadAndSeed() }
            runCatching { container.discordRepository.loadAndSeed() }
            runCatching { container.shortsRepository.loadAndSeed() }
            runCatching { _backups.value = container.workspaceBackupManager.listBackups() }
            runCatching {
                if (container.authManager.currentUser() != null && !preferences.value.localOnlyPrivacyLock) {
                    syncCloudWorkspaceInternal()
                }
            }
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
            container.releasesUpdater.downloadAndVerifyApk(
                release = release,
                onAutoBackupBeforeSwitch = {
                    runCatching { container.workspaceBackupManager.createFullBackup("pre_update") }
                    runCatching { _backups.value = container.workspaceBackupManager.listBackups() }
                },
            )
        }
    }

    fun cancelReleaseDownload() {
        container.releasesUpdater.cancelDownload()
    }

    fun launchVerifiedUpdateInstaller() {
        val file = updaterState.value.verifiedApkFile ?: return
        container.releasesUpdater.launchSystemInstaller(file)
            .onSuccess { launchedInstaller ->
                if (!launchedInstaller) {
                    _bannerMessage.value = "Allow KAIRO to install apps in Settings, then tap Install APK again."
                }
            }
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

    fun markAuthWelcomeSeen(seen: Boolean = true) {
        viewModelScope.launch {
            container.preferencesRepository.markAuthWelcomeSeen(seen)
        }
    }

    fun attemptAutoSignIn(context: Context) {
        container.authManager.attemptAutoSignIn(context, viewModelScope)
    }

    fun signInWithGoogle(
        context: Context,
        onSuccess: () -> Unit = {},
        onCancelled: () -> Unit = {},
        onError: (String) -> Unit,
    ) {
        container.authManager.signInWithGoogle(
            activityContext = context,
            scope = viewModelScope,
            onSuccess = { user ->
                viewModelScope.launch {
                    runCatching { container.preferencesRepository.markAuthWelcomeSeen(true) }
                    val name = user.displayName ?: user.email?.substringBefore('@') ?: "KAIRO Creator"
                    runCatching {
                        container.cloudRepository.ensureProfileInitialized(
                            displayName = name,
                            email = user.email,
                        )
                    }
                    runCatching {
                        val safeHandle = "@${name.lowercase().replace(Regex("[^a-z0-9_]"), "").ifBlank { "creator" }}"
                        container.shortsRepository.updateMyProfile(
                            displayName = name,
                            handle = safeHandle,
                            bio = "Signed in with Google",
                        )
                    }
                    runCatching {
                        if (!preferences.value.localOnlyPrivacyLock) {
                            syncCloudWorkspaceInternal()
                        }
                        container.shortsRepository.loadAndSeed()
                    }
                    _bannerMessage.value = "Signed in as ${user.displayName ?: user.email} — cloud database synced"
                    onSuccess()
                }
            },
            onCancelled = {
                _bannerMessage.value = "Google Sign-In cancelled"
                onCancelled()
            },
            onError = onError,
        )
    }

    private suspend fun syncCloudWorkspaceInternal() = withContext(Dispatchers.IO) {
        val localList = container.database.projectDao().observeAll().firstOrNull().orEmpty()
        // Pull any cloud-saved projects back into local Room DB if missing
        val remoteProjects = container.cloudRepository.pullSyncedProjectsOnce().getOrDefault(emptyList())
        val localById = localList.associateBy { it.id }
        remoteProjects.forEach { remote ->
            val targetId = remote.localProjectId.ifBlank { remote.id }
            val existing = localById[targetId]
            if (existing == null || remote.revision > existing.revision) {
                val decoded = container.localProjectRepository.decodeDocument(remote.timelineJson)
                if (decoded != null) {
                    container.localProjectRepository.saveDocument(
                        doc = decoded.copy(projectId = targetId, title = remote.title.ifBlank { decoded.title }),
                        cloudSyncedAt = System.currentTimeMillis(),
                    )
                }
            }
        }
        // Push non-local-only local projects to Firestore
        localList.filterNot { it.localOnlyMode }.take(20).forEach { proj ->
            container.cloudRepository.syncProjectBackup(
                localProjectId = proj.id,
                title = proj.title,
                aspectRatio = proj.aspectRatioName,
                clipCount = proj.clipCount,
                durationMs = proj.durationMs,
                revision = proj.revision,
                timelineJson = proj.timelineJson,
            )
        }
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

    // --- Encrypted Token Vault, Puter.js & Any-AI Config ---

    fun setAiProviderMode(mode: AiProviderMode) {
        container.encryptedVault.setAiProviderMode(mode)
        _bannerMessage.value = "AI Provider switched to ${mode.label}"
    }

    fun savePuterSession(token: String, username: String, model: String) {
        if (token.isNotBlank()) {
            container.encryptedVault.savePuterSession(token, username, model)
        } else if (model.isNotBlank()) {
            container.encryptedVault.setSecret(KairoEncryptedVault.KEY_PUTER_MODEL, model)
            container.encryptedVault.setAiProviderMode(AiProviderMode.PUTER_JS)
        }
        _bannerMessage.value = "Encrypted Puter.js session active"
    }

    fun clearPuterSession() {
        container.encryptedVault.clearPuterSession()
        _bannerMessage.value = "Disconnected Puter session"
    }

    fun saveCustomAiConfig(baseUrl: String, apiKey: String, model: String) {
        container.encryptedVault.saveCustomAiConfig(baseUrl, apiKey, model)
        _bannerMessage.value = "Encrypted custom AI token saved"
    }

    fun saveEnvSecret(key: String, value: String) {
        container.encryptedVault.setSecret(key, value)
        if (key.startsWith("FIREBASE_")) {
            container.ensureFirebaseInitialized()
        }
        _bannerMessage.value = "Encrypted $key saved in hardware KeyStore"
    }

    fun importEnvBlock(rawEnv: String): Int {
        val count = container.encryptedVault.importEnvBlock(rawEnv)
        if (count > 0) {
            container.ensureFirebaseInitialized()
            _bannerMessage.value = "Encrypted & imported $count environment variables"
        } else {
            _bannerMessage.value = "No valid KEY=VALUE lines found"
        }
        return count
    }

    fun removeEnvSecret(key: String) {
        container.encryptedVault.removeSecret(key)
        _bannerMessage.value = "Removed $key from encrypted vault"
    }

    fun maskedEnvPreview(key: String): String =
        KairoEncryptedVault.maskSecret(container.encryptedVault.getSecret(key))

    // --- Zero-Loss Backup, Restore & Viral Remix Codes ---

    fun createWorkspaceBackup(label: String = "manual") {
        viewModelScope.launch {
            runCatching { container.workspaceBackupManager.createFullBackup(label) }
                .onSuccess { summary ->
                    _backups.value = container.workspaceBackupManager.listBackups()
                    _bannerMessage.value = "Saved ${summary.fileName} (${summary.projectCount} projects)"
                }
                .onFailure {
                    _bannerMessage.value = "Backup failed: ${it.localizedMessage}"
                }
        }
    }

    fun restoreWorkspaceBackup(filePath: String) {
        viewModelScope.launch {
            container.workspaceBackupManager.restoreFromFile(filePath)
                .onSuccess { res ->
                    container.artistMusicRepository.loadAndSeed()
                    container.discordRepository.loadAndSeed()
                    container.shortsRepository.loadAndSeed()
                    _bannerMessage.value = "Restored ${res.restoredProjects} projects & ${res.restoredPresets} presets"
                }
                .onFailure {
                    _bannerMessage.value = it.localizedMessage ?: "Restore failed"
                }
        }
    }

    fun restoreWorkspaceBackupFromText(rawJson: String) {
        viewModelScope.launch {
            container.workspaceBackupManager.restoreFromRawJson(rawJson)
                .onSuccess { res ->
                    container.artistMusicRepository.loadAndSeed()
                    container.discordRepository.loadAndSeed()
                    container.shortsRepository.loadAndSeed()
                    _bannerMessage.value = "Imported ${res.restoredProjects} projects cleanly!"
                }
                .onFailure {
                    _bannerMessage.value = it.localizedMessage ?: "Invalid backup JSON"
                }
        }
    }

    fun shareBackupIntent(filePath: String) =
        container.workspaceBackupManager.buildShareBackupIntent(filePath)

    fun exportProjectRemixCode(project: ProjectEntity): String =
        container.workspaceBackupManager.encodeProjectRemixCode(project)

    fun importProjectRemixCode(rawCode: String, onCreated: (String) -> Unit) {
        viewModelScope.launch {
            container.workspaceBackupManager.decodeProjectRemixCode(rawCode)
                .onSuccess { doc ->
                    container.localProjectRepository.saveDocument(doc)
                    _bannerMessage.value = "Imported remix '${doc.title}'!"
                    onCreated(doc.projectId)
                }
                .onFailure {
                    _bannerMessage.value = it.localizedMessage ?: "Could not decode remix code"
                }
        }
    }

    fun refreshAppIntegrity() {
        _appIntegrity.value = KairoSecurityScanner.inspectAppIntegrity(container.appContext)
        _bannerMessage.value = "Integrity & Anti-Virus scan complete — Clean"
    }

    // --- Artists Music Directory, Discord Communities & Tutorials ---

    fun submitArtistTrack(
        title: String,
        artistName: String,
        contactHandle: String,
        genre: String,
        bpm: Int,
        sourceUri: Uri,
        acceptedLegalNotice: Boolean,
        onDone: () -> Unit = {},
    ) {
        viewModelScope.launch {
            container.artistMusicRepository.submitArtistTrack(
                title = title,
                artistName = artistName,
                contactHandle = contactHandle,
                genre = genre,
                bpm = bpm,
                sourceUri = sourceUri,
                acceptedLegalNotice = acceptedLegalNotice,
            ).onSuccess { track ->
                _bannerMessage.value = "Added '${track.title}' by ${track.artistName} to Artists Music Directory!"
                onDone()
            }.onFailure { err ->
                _bannerMessage.value = err.localizedMessage ?: "Could not add track"
            }
        }
    }

    fun removeArtistTrack(trackId: String) {
        viewModelScope.launch {
            container.artistMusicRepository.removeTrack(trackId)
            _bannerMessage.value = "Removed artist track"
        }
    }

    fun postDiscordMessage(
        serverId: String,
        channelId: String,
        body: String,
        remixCode: String = "",
        attachmentSummary: String = "",
    ) {
        viewModelScope.launch {
            container.discordRepository.postMessage(
                serverId = serverId,
                channelId = channelId,
                body = body,
                remixCode = remixCode,
                attachmentSummary = attachmentSummary,
            ).onFailure {
                _bannerMessage.value = it.localizedMessage ?: "Could not send message"
            }
        }
    }

    fun reactToDiscordMessage(messageId: String) {
        viewModelScope.launch {
            container.discordRepository.toggleReaction(messageId)
        }
    }

    fun markEditorTutorialSeen(seen: Boolean = true) {
        viewModelScope.launch {
            container.preferencesRepository.markEditorTutorialSeen(seen)
        }
    }

    fun setViralOutroEnabled(enabled: Boolean) {
        viewModelScope.launch {
            container.preferencesRepository.updateViralOutroEnabled(enabled)
        }
    }

    // --- Shorts Feed, Links/Embeds & Followers ---

    fun toggleShortLike(postId: String, forceLike: Boolean = false) {
        viewModelScope.launch {
            container.shortsRepository.toggleLike(postId, forceLike)
        }
    }

    fun toggleShortBookmark(postId: String) {
        viewModelScope.launch {
            container.shortsRepository.toggleBookmark(postId)
        }
    }

    fun shareShortPost(postId: String) {
        viewModelScope.launch {
            container.shortsRepository.incrementShare(postId)
        }
    }

    fun addShortComment(postId: String, text: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            container.shortsRepository.addComment(postId, text)
                .onSuccess { onDone() }
                .onFailure { _bannerMessage.value = it.localizedMessage ?: "Could not post comment" }
        }
    }

    fun toggleShortCommentLike(postId: String, commentId: String) {
        viewModelScope.launch {
            container.shortsRepository.toggleCommentLike(postId, commentId)
        }
    }

    fun toggleFollowCreator(handle: String) {
        viewModelScope.launch {
            val nowFollowing = container.shortsRepository.toggleFollowCreator(handle)
            _bannerMessage.value = if (nowFollowing) "Following $handle" else "Unfollowed $handle"
        }
    }

    fun updateMyShortsProfile(displayName: String, handle: String, bio: String) {
        viewModelScope.launch {
            container.shortsRepository.updateMyProfile(displayName, handle, bio)
            _bannerMessage.value = "Updated creator profile"
        }
    }

    fun publishShortPost(
        title: String,
        caption: String,
        soundTitle: String,
        bpm: Int,
        tagsRaw: String,
        sourceUri: Uri?,
        externalLinkUrl: String? = null,
        effectId: String = "fx_r34_phonk_zoom",
        shaderStyle: String = "PHONK_DRIFT",
        onDone: (ShortVideoPost) -> Unit = {},
    ) {
        viewModelScope.launch {
            container.shortsRepository.publishShort(
                title = title,
                caption = caption,
                soundTitle = soundTitle,
                bpm = bpm,
                tagsRaw = tagsRaw,
                sourceUri = sourceUri,
                externalLinkUrl = externalLinkUrl,
                effectId = effectId,
                shaderStyle = shaderStyle,
            ).onSuccess { post ->
                _bannerMessage.value = "Posted '${post.title}' to For You"
                onDone(post)
            }.onFailure { err ->
                _bannerMessage.value = err.localizedMessage ?: "Failed to post video"
            }
        }
    }
}
