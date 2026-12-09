package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.diagnostics.DeviceCapabilitiesSnapshot
import com.example.core.model.ExportCodec
import com.example.core.model.ExportResolution
import com.example.core.model.OrientationPolicy
import com.example.core.model.PreviewQualityTier
import com.example.core.model.ThemeMode
import com.example.core.model.UpdateChannel
import com.example.core.model.WorkspaceDensityMode
import com.example.data.local.AuditLogEntity
import com.example.data.local.InstalledPluginEntity
import com.example.data.prefs.KairoUserPreferences
import com.example.plugins.PluginManifest
import com.example.plugins.PluginSdkDocEntry
import com.example.plugins.PluginValidationResult
import com.example.ui.components.GoogleSignInGateCard
import com.example.ui.components.KairoMetricBadge
import com.example.ui.components.KairoSectionCard
import com.example.ui.theme.LocalKairoColors
import com.example.ui.viewmodel.CloudEcosystemViewModel
import com.example.ui.viewmodel.CloudUiState
import com.example.updates.ReleaseItem
import com.example.updates.UpdaterUiState

@Composable
fun PluginsScreen(
    installedPlugins: List<InstalledPluginEntity>,
    builtInPlugins: List<PluginManifest>,
    sdkDocs: List<PluginSdkDocEntry>,
    killSwitchActive: Boolean,
    cloudVm: CloudEcosystemViewModel?,
    onValidateManifest: (String) -> PluginValidationResult,
    onInstallPlugin: (PluginManifest) -> Unit,
    onTogglePlugin: (id: String, enabled: Boolean) -> Unit,
    onUninstallPlugin: (id: String) -> Unit,
    onToggleKillSwitch: (Boolean) -> Unit,
    onSignInClick: (onDone: () -> Unit, onErr: (String) -> Unit) -> Unit,
) {
    var activeTab by remember { mutableStateOf("Installed") }
    var manifestInput by remember { mutableStateOf(sdkDocs.firstOrNull()?.sampleJson ?: "{}") }
    var validationResult by remember { mutableStateOf<PluginValidationResult?>(null) }
    val cloudPluginsState = cloudVm?.cloudPluginsState?.collectAsStateWithLifecycle()?.value

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text("Sandboxed Plugin Hub", style = MaterialTheme.typography.headlineMedium)
            Text(
                "Declarative OpenGL ES & Audio DSP plugins — external native executables (.dex/.jar/.so) are blocked.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        // Emergency Kill-Switch Card
        item {
            KairoSectionCard(
                title = "Plugin Sandbox Kill-Switch",
                subtitle = if (killSwitchActive) "All plugins quarantined by safety kill-switch" else "Declarative sandbox active (API 1)",
                trailing = {
                    Switch(
                        checked = killSwitchActive,
                        onCheckedChange = onToggleKillSwitch,
                        modifier = Modifier.testTag("plugin_kill_switch_toggle"),
                    )
                },
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KairoMetricBadge("Zero-DCL Sandbox", icon = Icons.Rounded.Security)
                    KairoMetricBadge("${installedPlugins.count { it.enabled && !it.emergencyKilled }} Active")
                }
            }
        }

        item {
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Installed", "Catalog", "Cloud Registry", "Manifest Validator", "SDK Docs").forEach { tab ->
                    FilterChip(
                        selected = activeTab == tab,
                        onClick = { activeTab = tab },
                        label = { Text(tab) },
                        modifier = Modifier.testTag("plugin_tab_${tab.replace(" ", "_")}"),
                    )
                }
            }
        }

        when (activeTab) {
            "Installed" -> {
                if (installedPlugins.isEmpty()) {
                    item {
                        KairoSectionCard(
                            title = "No Plugins Installed",
                            subtitle = "Install curated shader or audio DSP plugins from the Catalog tab.",
                        ) {}
                    }
                } else {
                    items(installedPlugins, key = { it.id }) { plg ->
                        KairoSectionCard(
                            title = "${plg.name} v${plg.version}",
                            subtitle = "${plg.author} • ${plg.category} • ${plg.diagnosticMessage}",
                            trailing = {
                                Switch(
                                    checked = plg.enabled && !plg.emergencyKilled,
                                    onCheckedChange = { onTogglePlugin(plg.id, it) },
                                )
                            },
                        ) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                KairoMetricBadge(plg.capabilitiesCsv)
                                TextButton(onClick = { onUninstallPlugin(plg.id) }) { Text("Uninstall") }
                            }
                        }
                    }
                }
            }

            "Catalog" -> {
                items(builtInPlugins, key = { it.id }) { manifest ->
                    val alreadyInstalled = installedPlugins.any { it.id == manifest.id }
                    KairoSectionCard(
                        title = "${manifest.name} v${manifest.version}",
                        subtitle = "${manifest.author} • ${manifest.category.label}",
                        trailing = {
                            Button(
                                onClick = { onInstallPlugin(manifest) },
                                modifier = Modifier.testTag("install_builtin_plugin_${manifest.id}"),
                            ) {
                                Text(if (alreadyInstalled) "Reinstall" else "Install")
                            }
                        },
                    ) {
                        Text(manifest.description, style = MaterialTheme.typography.bodySmall)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            manifest.capabilities.forEach { cap -> KairoMetricBadge(cap.label) }
                        }
                    }
                }
            }

            "Cloud Registry" -> {
                if (cloudVm == null) {
                    item {
                        GoogleSignInGateCard(
                            featureTitle = "Cloud Plugin Registry",
                            featureDescription = "Sign in with Google to browse community-published declarative plugins or publish your own verified manifest.",
                            onSignInClick = onSignInClick,
                        )
                    }
                } else {
                    when (val cst = cloudPluginsState ?: CloudUiState.Loading) {
                        is CloudUiState.Loading -> item { CircularProgressIndicator() }
                        is CloudUiState.Error -> item { Text(cst.message, color = LocalKairoColors.current.error) }
                        is CloudUiState.Success -> {
                            if (cst.data.isEmpty()) {
                                item {
                                    KairoSectionCard(title = "Registry Ready", subtitle = "Use the Manifest Validator tab to publish a declarative plugin.") {}
                                }
                            } else {
                                items(cst.data, key = { it.id }) { pkg ->
                                    KairoSectionCard(
                                        title = "${pkg.name} v${pkg.version}",
                                        subtitle = "by ${pkg.authorName} • SHA ${pkg.sha256Digest.take(10)}...",
                                    ) {
                                        Text(pkg.description, style = MaterialTheme.typography.bodySmall)
                                        Button(onClick = {
                                            val res = onValidateManifest(pkg.manifestJson)
                                            if (res.valid && res.manifest != null) onInstallPlugin(res.manifest)
                                        }) {
                                            Text("Verify & Install")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            "Manifest Validator" -> {
                item {
                    KairoSectionCard(title = "Interactive Plugin Sandbox Validator", subtitle = "Checks Engine API, capabilities, SHA-256 & blocks unsafe DCL tokens") {
                        OutlinedTextField(
                            value = manifestInput,
                            onValueChange = { manifestInput = it },
                            label = { Text("PluginManifest JSON") },
                            minLines = 8,
                            maxLines = 14,
                            modifier = Modifier.fillMaxWidth().testTag("plugin_manifest_editor"),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { validationResult = onValidateManifest(manifestInput) },
                                modifier = Modifier.weight(1f).testTag("validate_plugin_manifest_button"),
                            ) {
                                Icon(Icons.Rounded.VerifiedUser, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Validate")
                            }
                            if (validationResult?.valid == true && validationResult?.manifest != null) {
                                Button(
                                    onClick = { onInstallPlugin(validationResult!!.manifest!!) },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text("Install Local")
                                }
                            }
                        }
                        validationResult?.let { res ->
                            if (res.valid) {
                                KairoMetricBadge("VALID • SHA ${res.sha256.take(12)}", accent = LocalKairoColors.current.success)
                                if (cloudVm != null && res.manifest != null) {
                                    OutlinedButton(onClick = {
                                        cloudVm.publishPluginToCloud(
                                            res.manifest.name,
                                            res.manifest.description,
                                            res.manifest.category.name,
                                            manifestInput,
                                        )
                                    }) {
                                        Text("Publish to Cloud Registry")
                                    }
                                }
                            } else {
                                res.errors.forEach { err ->
                                    Text(err, style = MaterialTheme.typography.bodySmall, color = LocalKairoColors.current.error)
                                }
                            }
                        }
                    }
                }
            }

            "SDK Docs" -> {
                items(sdkDocs) { doc ->
                    KairoSectionCard(title = doc.title, subtitle = doc.apiVersion) {
                        Text(doc.summary, style = MaterialTheme.typography.bodySmall)
                        Text(
                            doc.sampleJson,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.small)
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .padding(10.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    preferences: KairoUserPreferences,
    capabilities: DeviceCapabilitiesSnapshot,
    updaterState: UpdaterUiState,
    auditLogs: List<AuditLogEntity> = emptyList(),
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetOrientationPolicy: (OrientationPolicy) -> Unit,
    onSetWorkspaceDensity: (WorkspaceDensityMode) -> Unit,
    onSetPreviewQuality: (PreviewQualityTier) -> Unit,
    onSetBatteryAware: (Boolean) -> Unit,
    onSetHaptics: (Boolean) -> Unit,
    onSetAutosave: (Int) -> Unit,
    onSetDefaultResolution: (ExportResolution) -> Unit,
    onSetDefaultFps: (Int) -> Unit,
    onSetDefaultBitrate: (Float) -> Unit,
    onSetDefaultCodec: (ExportCodec) -> Unit,
    onSetGitHubRepo: (String, String) -> Unit,
    onSetGitHubRepoInput: (String) -> Boolean = { false },
    onSetUpdateChannel: (UpdateChannel) -> Unit,
    onSetAutoCheckUpdates: (Boolean) -> Unit,
    onCheckUpdates: () -> Unit,
    onDownloadRelease: (ReleaseItem) -> Unit,
    onCancelReleaseDownload: () -> Unit,
    onInstallVerifiedApk: () -> Unit,
    onSetTelemetryOptIn: (Boolean) -> Unit,
    onSetLocalOnlyLock: (Boolean) -> Unit,
    onSetNotifyExport: (Boolean) -> Unit,
    onSetNotifyCommunity: (Boolean) -> Unit,
    onSetNotifyTeam: (Boolean) -> Unit,
    onResetDefaults: () -> Unit,
    onGenerateDiagnostics: (includePrivatePaths: Boolean) -> String,
) {
    val context = LocalContext.current
    var repoOwner by remember(preferences.githubRepoOwner) { mutableStateOf(preferences.githubRepoOwner) }
    var repoName by remember(preferences.githubRepoName) { mutableStateOf(preferences.githubRepoName) }
    var repoQuickInput by remember(preferences.githubRepoOwner, preferences.githubRepoName) {
        mutableStateOf(
            if (preferences.githubRepoOwner.isNotBlank() && preferences.githubRepoName.isNotBlank()) {
                "${preferences.githubRepoOwner}/${preferences.githubRepoName}"
            } else {
                ""
            },
        )
    }
    var repoInputError by remember { mutableStateOf<String?>(null) }
    var includePaths by remember { mutableStateOf(false) }
    var diagnosticsPreview by remember { mutableStateOf<String?>(null) }
    var showAuditDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text("Settings & Workstation Engine", style = MaterialTheme.typography.headlineMedium)
            Text("Theme, orientation lock, export defaults, GitHub Releases updater & diagnostics", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        // Appearance & Orientation
        item {
            KairoSectionCard(title = "Appearance & Layout Policy", subtitle = "Graphite surfaces • Adaptive orientation & density") {
                Text("Theme", style = MaterialTheme.typography.labelLarge)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = preferences.themeMode == mode,
                            onClick = { onSetThemeMode(mode) },
                            label = { Text(mode.label) },
                            modifier = Modifier.testTag("theme_chip_${mode.name}"),
                        )
                    }
                }
                Text("Orientation Lock", style = MaterialTheme.typography.labelLarge)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OrientationPolicy.entries.forEach { pol ->
                        FilterChip(
                            selected = preferences.orientationPolicy == pol,
                            onClick = { onSetOrientationPolicy(pol) },
                            label = { Text(pol.label) },
                            modifier = Modifier.testTag("orientation_chip_${pol.name}"),
                        )
                    }
                }
                Text("Editing Mode (Easy • Normal • Advanced)", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    WorkspaceDensityMode.entries.forEach { dens ->
                        FilterChip(
                            selected = preferences.workspaceDensity == dens,
                            onClick = { onSetWorkspaceDensity(dens) },
                            label = { Text(dens.label) },
                            modifier = Modifier.testTag("settings_density_${dens.name}"),
                        )
                    }
                }
                Text(
                    preferences.workspaceDensity.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Playback, Battery, Haptics & Autosave
        item {
            KairoSectionCard(title = "Timeline Performance & Autosave") {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PreviewQualityTier.entries.forEach { tier ->
                        FilterChip(
                            selected = preferences.previewQuality == tier,
                            onClick = { onSetPreviewQuality(tier) },
                            label = { Text(tier.label) },
                        )
                    }
                }
                SettingsToggleRow("Battery-Aware Preview Scaling", preferences.batteryAwareMode, onSetBatteryAware)
                SettingsToggleRow("Timeline Haptic Feedback", preferences.hapticsEnabled, onSetHaptics)
                Text("Autosave Interval: ${preferences.autosaveIntervalSec}s", style = MaterialTheme.typography.labelLarge)
                Slider(
                    value = preferences.autosaveIntervalSec.toFloat(),
                    onValueChange = { onSetAutosave(it.toInt()) },
                    valueRange = 5f..60f,
                )
            }
        }

        // Export Defaults
        item {
            KairoSectionCard(title = "Default Export Profile") {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ExportResolution.entries.forEach { res ->
                        FilterChip(selected = preferences.defaultResolution == res, onClick = { onSetDefaultResolution(res) }, label = { Text(res.label) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ExportCodec.entries.forEach { c ->
                        FilterChip(selected = preferences.defaultCodec == c, onClick = { onSetDefaultCodec(c) }, label = { Text(c.label) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(24, 30, 60).forEach { fps ->
                        FilterChip(selected = preferences.defaultFps == fps, onClick = { onSetDefaultFps(fps) }, label = { Text("${fps}fps") })
                    }
                }
                Text("Default Bitrate: ${preferences.defaultBitrateMbps.toInt()} Mbps", style = MaterialTheme.typography.labelLarge)
                Slider(value = preferences.defaultBitrateMbps, onValueChange = onSetDefaultBitrate, valueRange = 4f..35f)
            }
        }

        // GitHub Releases Updater & Auto-Build CI
        item {
            KairoSectionCard(
                title = "GitHub Releases Updater & APK CI",
                subtitle = "Installed v${updaterState.installedVersion} • SHA-256 + Signing Cert Verified",
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.small)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(Icons.Rounded.Build, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                    Text(
                        "Auto-Build APK on Git Push: pushing commits triggers .github/workflows/build-apk.yml, runs unit tests, signs the APK with matching debug.keystore, computes SHA-256, and attaches a downloadable .apk under GitHub Releases & Actions.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = repoQuickInput,
                        onValueChange = {
                            repoQuickInput = it
                            repoInputError = null
                        },
                        label = { Text("Paste GitHub URL or owner/repo") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("github_repo_quick_input"),
                    )
                    OutlinedButton(
                        onClick = {
                            if (!onSetGitHubRepoInput(repoQuickInput)) {
                                repoInputError = "Enter owner/repo or https://github.com/owner/repo"
                            } else {
                                repoInputError = null
                            }
                        },
                        modifier = Modifier.testTag("apply_github_repo_input_button"),
                    ) {
                        Text("Apply")
                    }
                }
                repoInputError?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = LocalKairoColors.current.error)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = repoOwner,
                        onValueChange = { repoOwner = it },
                        label = { Text("Owner") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = repoName,
                        onValueChange = { repoName = it },
                        label = { Text("Repository") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    UpdateChannel.entries.forEach { ch ->
                        FilterChip(selected = preferences.updateChannel == ch, onClick = { onSetUpdateChannel(ch) }, label = { Text(ch.label) })
                    }
                }
                SettingsToggleRow("Auto-Check GitHub Releases on Startup", preferences.autoCheckUpdates, onSetAutoCheckUpdates)

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { onSetGitHubRepo(repoOwner, repoName) }) { Text("Save Repo") }
                    Button(
                        onClick = {
                            onSetGitHubRepo(repoOwner, repoName)
                            onCheckUpdates()
                        },
                        enabled = !updaterState.isChecking,
                        modifier = Modifier.weight(1f).testTag("check_github_updates_button"),
                    ) {
                        Icon(Icons.Rounded.SystemUpdate, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (updaterState.isChecking) "Checking..." else "Check Updates")
                    }
                }
                if (repoOwner.isNotBlank() && repoName.isNotBlank()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                val uri = Uri.parse("https://github.com/${repoOwner.trim()}/${repoName.trim()}/actions")
                                context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                            },
                            modifier = Modifier.weight(1f).testTag("open_github_actions_button"),
                        ) {
                            Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("GitHub Actions")
                        }
                        OutlinedButton(
                            onClick = {
                                val uri = Uri.parse("https://github.com/${repoOwner.trim()}/${repoName.trim()}/releases")
                                context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                            },
                            modifier = Modifier.weight(1f).testTag("open_github_releases_button"),
                        ) {
                            Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Releases Page")
                        }
                    }
                }

                updaterState.errorMessage?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = LocalKairoColors.current.warning)
                }
                updaterState.verificationStatus?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = LocalKairoColors.current.success)
                }
                updaterState.downloadProgress?.let { pct ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        LinearProgressIndicator(progress = { (pct / 100f).coerceIn(0f, 1f) }, modifier = Modifier.weight(1f))
                        TextButton(onClick = onCancelReleaseDownload) {
                            Icon(Icons.Rounded.Cancel, contentDescription = "Cancel download", modifier = Modifier.size(16.dp))
                            Text("Cancel")
                        }
                    }
                }
                if (updaterState.verifiedApkFile != null) {
                    Button(onClick = onInstallVerifiedApk, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Rounded.InstallMobile, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Open Android Package Installer")
                    }
                }

                updaterState.releases.take(3).forEach { rel ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.small)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${rel.tag} (${rel.channel.label})", style = MaterialTheme.typography.titleSmall)
                            Text(rel.title, style = MaterialTheme.typography.bodySmall)
                        }
                        if (rel.apkAssetUrl != null) {
                            OutlinedButton(onClick = { onDownloadRelease(rel) }) {
                                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("APK")
                            }
                        }
                    }
                }
            }
        }

        // Diagnostics & Privacy
        item {
            KairoSectionCard(
                title = "Diagnostics & Privacy Safeguards",
                subtitle = "${capabilities.deviceModel} • ${capabilities.androidVersion}",
            ) {
                SettingsToggleRow("Privacy Local-Only Lock", preferences.localOnlyPrivacyLock, onSetLocalOnlyLock)
                SettingsToggleRow("Opt-In Anonymized Telemetry", preferences.telemetryOptIn, onSetTelemetryOptIn)
                SettingsToggleRow("Include Private Storage Paths in Bundle", includePaths, { includePaths = it })
                SettingsToggleRow("Notify on Export Complete", preferences.notifyExportComplete, onSetNotifyExport)
                SettingsToggleRow("Notify on Community Reactions", preferences.notifyCommunityActivity, onSetNotifyCommunity)
                SettingsToggleRow("Notify on Team Reviews", preferences.notifyTeamReviews, onSetNotifyTeam)

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { diagnosticsPreview = onGenerateDiagnostics(includePaths) },
                        modifier = Modifier.weight(1f).testTag("preview_diagnostics_button"),
                    ) {
                        Icon(Icons.Rounded.BugReport, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Inspect Bundle")
                    }
                    Button(
                        onClick = {
                            val report = onGenerateDiagnostics(includePaths)
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "KAIRO Sanitized Diagnostics")
                                putExtra(Intent.EXTRA_TEXT, report)
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "Export Diagnostics Bundle"))
                        },
                        modifier = Modifier.weight(1f).testTag("export_diagnostics_button"),
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Share JSON")
                    }
                }

                OutlinedButton(
                    onClick = { showAuditDialog = true },
                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("view_audit_trail_button"),
                ) {
                    Text("View Engine Audit Trail (${auditLogs.size} events)")
                }

                OutlinedButton(
                    onClick = onResetDefaults,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = LocalKairoColors.current.warning),
                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("reset_settings_defaults_button"),
                ) {
                    Text("Reset Settings to KAIRO Defaults")
                }
            }
        }
    }

    diagnosticsPreview?.let { report ->
        AlertDialog(
            onDismissRequest = { diagnosticsPreview = null },
            title = { Text("Sanitized Diagnostics Bundle") },
            text = {
                Text(
                    report.take(1500),
                    style = MaterialTheme.typography.bodySmall,
                )
            },
            confirmButton = { TextButton(onClick = { diagnosticsPreview = null }) { Text("Close") } },
        )
    }

    if (showAuditDialog) {
        AlertDialog(
            onDismissRequest = { showAuditDialog = false },
            title = { Text("KAIRO Activity & Audit Trail") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (auditLogs.isEmpty()) {
                        Text("No engine audit events recorded yet.", style = MaterialTheme.typography.bodySmall)
                    } else {
                        auditLogs.take(15).forEach { log ->
                            Text(
                                "[${log.category}] ${log.action}: ${log.detail}",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (log.isWarning) LocalKairoColors.current.warning else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showAuditDialog = false }) { Text("Close") } },
        )
    }
}

@Composable
private fun SettingsToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
