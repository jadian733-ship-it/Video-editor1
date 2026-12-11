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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.diagnostics.DeviceCapabilitiesSnapshot
import com.example.core.model.EffectNode
import com.example.core.model.EffectType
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
import com.example.plugins.DeclarativePluginPayload
import com.example.plugins.PluginCapability
import com.example.plugins.PluginCategory
import com.example.plugins.PluginManifest
import com.example.plugins.PluginSdkDocEntry
import com.example.plugins.PluginValidationResult
import com.example.security.AppIntegritySnapshot
import com.example.security.KairoEncryptedVault
import com.example.security.VaultEnvSummary
import com.example.ui.components.GoogleSignInGateCard
import com.example.ui.components.KairoMetricBadge
import com.example.ui.components.KairoSectionCard
import com.example.ui.theme.LocalKairoColors
import com.example.ui.viewmodel.CloudEcosystemViewModel
import com.example.ui.viewmodel.CloudUiState
import com.example.updates.BackupFileSummary
import com.example.updates.ReleaseItem
import com.example.updates.UpdaterUiState
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.math.roundToInt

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
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var activeTab by remember { mutableStateOf("Installed") }
    var manifestInput by remember { mutableStateOf(sdkDocs.firstOrNull()?.sampleJson ?: "{}") }
    var validationResult by remember { mutableStateOf<PluginValidationResult?>(null) }
    val cloudPluginsState = cloudVm?.cloudPluginsState?.collectAsStateWithLifecycle()?.value

    // Dev IDE interactive builder states
    var ideId by remember { mutableStateOf("dev_custom_neon_pulse") }
    var ideName by remember { mutableStateOf("Neon Pulse Shader") }
    var ideAuthor by remember { mutableStateOf("KairoDev") }
    var ideVersion by remember { mutableStateOf("1.0.0") }
    var ideDesc by remember { mutableStateOf("Zero-DCL declarative bloom + speed lines shader preset.") }
    var ideCategory by remember { mutableStateOf(PluginCategory.EFFECT) }
    var idePrimaryFx by remember { mutableStateOf(EffectType.BLOOM) }
    var ideSecondaryFx by remember { mutableStateOf<EffectType?>(EffectType.SPEED_LINES) }
    var ideIntensity by remember { mutableFloatStateOf(0.70f) }
    var ideContrast by remember { mutableFloatStateOf(0.10f) }
    var ideSaturation by remember { mutableFloatStateOf(0.08f) }
    var ideEqLow by remember { mutableFloatStateOf(2.0f) }
    var ideEqHigh by remember { mutableFloatStateOf(1.5f) }
    var ideResult by remember { mutableStateOf<PluginValidationResult?>(null) }
    var ideStatusNote by remember { mutableStateOf<String?>(null) }

    val ideJsonEngine = remember {
        Json {
            encodeDefaults = true
            prettyPrint = true
        }
    }
    val ideManifest = remember(
        ideId,
        ideName,
        ideAuthor,
        ideVersion,
        ideDesc,
        ideCategory,
        idePrimaryFx,
        ideSecondaryFx,
        ideIntensity,
        ideContrast,
        ideSaturation,
        ideEqLow,
        ideEqHigh,
    ) {
        val effects = buildList {
            add(EffectNode(id = "fx_primary", type = idePrimaryFx, intensity = ideIntensity))
            ideSecondaryFx?.let {
                add(EffectNode(id = "fx_secondary", type = it, intensity = (ideIntensity * 0.72f).coerceIn(0.15f, 1f)))
            }
        }
        val caps = buildList {
            add(PluginCapability.SHADER_UNIFORM)
            if (ideCategory == PluginCategory.COLOUR || ideContrast != 0f || ideSaturation != 0f) {
                add(PluginCapability.COLOUR_LUT)
            }
            if (ideCategory == PluginCategory.AUDIO || ideEqLow != 0f || ideEqHigh != 0f) {
                add(PluginCapability.AUDIO_DSP)
            }
        }.distinct()
        PluginManifest(
            id = ideId.trim().ifBlank { "dev_custom_plugin" },
            name = ideName.trim().ifBlank { "Custom Shader" },
            author = ideAuthor.trim().ifBlank { "Community Dev" },
            version = ideVersion.trim().ifBlank { "1.0.0" },
            category = ideCategory,
            description = ideDesc.trim().ifBlank { "Declarative KAIRO plugin manifest." },
            capabilities = caps,
            payload = DeclarativePluginPayload(
                effectStack = effects,
                colourLutName = if (ideContrast != 0f || ideSaturation != 0f) "Dev Custom Grade" else null,
                contrastBoost = ((ideContrast * 100f).roundToInt() / 100f),
                saturationBoost = ((ideSaturation * 100f).roundToInt() / 100f),
                eqLowDb = ((ideEqLow * 10f).roundToInt() / 10f),
                eqHighDb = ((ideEqHigh * 10f).roundToInt() / 10f),
            ),
        )
    }
    val ideGeneratedJson = remember(ideManifest) { ideJsonEngine.encodeToString(ideManifest) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text("Sandboxed Plugin Hub & Dev IDE", style = MaterialTheme.typography.headlineMedium)
            Text(
                "Build, validate, and run declarative OpenGL ES & Audio DSP plugins — external .dex/.jar/.so binaries are blocked.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        // Emergency Kill-Switch Card
        item {
            KairoSectionCard(
                title = "Plugin Sandbox Kill-Switch",
                subtitle = if (killSwitchActive) "All plugins quarantined by safety kill-switch" else "Zero-DCL declarative sandbox active (API 1)",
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
                listOf("Installed", "Catalog", "Dev IDE", "Cloud Registry", "Manifest Validator", "SDK Docs").forEach { tab ->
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
                            subtitle = "Install curated shader plugins from Catalog or craft your own in Dev IDE.",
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

            "Dev IDE" -> {
                item {
                    KairoSectionCard(
                        title = "Plugin Developer Studio IDE",
                        subtitle = "Visually build zero-DCL .kairoplugin.json shaders, colour grades & audio DSP packs",
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = ideId,
                                onValueChange = { ideId = it.lowercase().replace(" ", "_") },
                                label = { Text("Plugin ID") },
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("ide_plugin_id_input"),
                            )
                            OutlinedTextField(
                                value = ideVersion,
                                onValueChange = { ideVersion = it },
                                label = { Text("Version") },
                                singleLine = true,
                                modifier = Modifier.width(105.dp),
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = ideName,
                                onValueChange = { ideName = it },
                                label = { Text("Plugin Name") },
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("ide_plugin_name_input"),
                            )
                            OutlinedTextField(
                                value = ideAuthor,
                                onValueChange = { ideAuthor = it },
                                label = { Text("Author") },
                                singleLine = true,
                                modifier = Modifier.weight(0.9f),
                            )
                        }
                        OutlinedTextField(
                            value = ideDesc,
                            onValueChange = { ideDesc = it },
                            label = { Text("Description") },
                            maxLines = 2,
                            modifier = Modifier.fillMaxWidth(),
                        )

                        Text("Category", style = MaterialTheme.typography.labelLarge)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(
                                PluginCategory.EFFECT,
                                PluginCategory.ANIMATION,
                                PluginCategory.COLOUR,
                                PluginCategory.AUDIO,
                                PluginCategory.WORKFLOW,
                            ).forEach { cat ->
                                FilterChip(
                                    selected = ideCategory == cat,
                                    onClick = { ideCategory = cat },
                                    label = { Text(cat.label) },
                                )
                            }
                        }

                        Text("Primary Shader Node (${idePrimaryFx.displayName})", style = MaterialTheme.typography.labelLarge)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(
                                EffectType.BLOOM,
                                EffectType.GLOW,
                                EffectType.CHROMATIC_ABERRATION,
                                EffectType.GLITCH,
                                EffectType.SPEED_LINES,
                                EffectType.IMPACT_FRAME,
                                EffectType.ZOOM_BLUR,
                                EffectType.VAPORWAVE,
                                EffectType.HALATION,
                            ).forEach { fx ->
                                FilterChip(
                                    selected = idePrimaryFx == fx,
                                    onClick = { idePrimaryFx = fx },
                                    label = { Text(fx.displayName) },
                                )
                            }
                        }

                        Text("Secondary Node (${ideSecondaryFx?.displayName ?: "None"})", style = MaterialTheme.typography.labelLarge)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(
                                selected = ideSecondaryFx == null,
                                onClick = { ideSecondaryFx = null },
                                label = { Text("None") },
                            )
                            listOf(
                                EffectType.SPEED_LINES,
                                EffectType.RGB_SPLIT,
                                EffectType.FLASH,
                                EffectType.GRAIN,
                                EffectType.VIGNETTE,
                                EffectType.SCANLINES,
                            ).forEach { fx ->
                                FilterChip(
                                    selected = ideSecondaryFx == fx,
                                    onClick = { ideSecondaryFx = fx },
                                    label = { Text(fx.displayName) },
                                )
                            }
                        }

                        Text("Shader Intensity: ${(ideIntensity * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium)
                        Slider(value = ideIntensity, onValueChange = { ideIntensity = it }, valueRange = 0.1f..1.0f)

                        Text(
                            "Colour Grade • Contrast ${(ideContrast * 100).roundToInt()}% • Saturation ${(ideSaturation * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Slider(value = ideContrast, onValueChange = { ideContrast = it }, valueRange = -0.3f..0.4f, modifier = Modifier.weight(1f))
                            Slider(value = ideSaturation, onValueChange = { ideSaturation = it }, valueRange = -0.3f..0.4f, modifier = Modifier.weight(1f))
                        }

                        Text(
                            "Audio DSP Shelf • Sub Low ${ideEqLow.roundToInt()}dB • Air High ${ideEqHigh.roundToInt()}dB",
                            style = MaterialTheme.typography.labelMedium,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Slider(value = ideEqLow, onValueChange = { ideEqLow = it }, valueRange = -6f..6f, modifier = Modifier.weight(1f))
                            Slider(value = ideEqHigh, onValueChange = { ideEqHigh = it }, valueRange = -6f..6f, modifier = Modifier.weight(1f))
                        }

                        Text("Live .kairoplugin.json Output", style = MaterialTheme.typography.labelLarge)
                        Text(
                            ideGeneratedJson,
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.small)
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .padding(10.dp),
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    ideResult = onValidateManifest(ideGeneratedJson)
                                    manifestInput = ideGeneratedJson
                                    ideStatusNote = if (ideResult?.valid == true) {
                                        "Zero-DCL & SHA-256 verified!"
                                    } else {
                                        ideResult?.errors?.firstOrNull()
                                    }
                                },
                                modifier = Modifier.weight(1f).testTag("ide_validate_button"),
                            ) {
                                Icon(Icons.Rounded.VerifiedUser, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Validate")
                            }
                            Button(
                                onClick = {
                                    val res = onValidateManifest(ideGeneratedJson)
                                    ideResult = res
                                    if (res.valid && res.manifest != null) {
                                        onInstallPlugin(res.manifest)
                                        ideStatusNote = "Installed '${res.manifest.name}' into Editor Effects!"
                                    }
                                },
                                modifier = Modifier.weight(1f).testTag("ide_install_button"),
                            ) {
                                Icon(Icons.Rounded.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Install Local")
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(ideGeneratedJson))
                                    ideStatusNote = "Copied .kairoplugin.json to clipboard"
                                },
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Copy JSON")
                            }
                            OutlinedButton(
                                onClick = {
                                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, "${ideManifest.id}.kairoplugin.json")
                                        putExtra(Intent.EXTRA_TEXT, ideGeneratedJson)
                                    }
                                    context.startActivity(Intent.createChooser(sendIntent, "Share KAIRO Plugin Manifest"))
                                },
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Share Plugin")
                            }
                        }

                        if (cloudVm != null) {
                            OutlinedButton(
                                onClick = {
                                    val res = onValidateManifest(ideGeneratedJson)
                                    ideResult = res
                                    if (res.valid && res.manifest != null) {
                                        cloudVm.publishPluginToCloud(
                                            res.manifest.name,
                                            res.manifest.description,
                                            res.manifest.category.name,
                                            ideGeneratedJson,
                                        )
                                        ideStatusNote = "Published '${res.manifest.name}' to Cloud Registry!"
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text("Publish to Cloud Registry")
                            }
                        }

                        ideStatusNote?.let { note ->
                            Text(
                                note,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (ideResult?.valid == false) LocalKairoColors.current.error else LocalKairoColors.current.success,
                            )
                        }
                        ideResult?.takeIf { it.valid }?.let { res ->
                            KairoMetricBadge("VERIFIED • SHA ${res.sha256.take(14)}", accent = LocalKairoColors.current.success)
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
                                    KairoSectionCard(title = "Registry Ready", subtitle = "Use the Dev IDE or Manifest Validator tab to publish a declarative plugin.") {}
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
    vaultSummary: VaultEnvSummary = VaultEnvSummary(),
    appIntegrity: AppIntegritySnapshot = AppIntegritySnapshot(
        packageName = "com.aistudio.kairo",
        versionName = updaterState.installedVersion,
        versionCode = 1L,
        signingCertSha256 = "Verified",
        supportedAbis = "armeabi-v7a, arm64-v8a",
        hardwareKeystoreReady = true,
        zeroDclSandboxActive = true,
        lastScanStatus = "Active • Clean",
    ),
    backups: List<BackupFileSummary> = emptyList(),
    maskedEnvPreview: (String) -> String = { "Not set" },
    onOpenAiProviderConfig: () -> Unit = {},
    onSaveEnvSecret: (String, String) -> Unit = { _, _ -> },
    onImportEnvBlock: (String) -> Int = { 0 },
    onRemoveEnvSecret: (String) -> Unit = {},
    onCreateBackup: () -> Unit = {},
    onRestoreBackup: (String) -> Unit = {},
    onRestoreBackupFromText: (String) -> Unit = {},
    onShareBackup: (BackupFileSummary) -> Unit = {},
    onRefreshAppIntegrity: () -> Unit = {},
    onOpenLegal: () -> Unit = {},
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

    // Env Vault & Backup dialog states
    var envKeyInput by remember { mutableStateOf(KairoEncryptedVault.KEY_GOOGLE_WEB_CLIENT_ID) }
    var envValInput by remember { mutableStateOf("") }
    var showBulkEnvDialog by remember { mutableStateOf(false) }
    var bulkEnvText by remember { mutableStateOf("") }
    var showPasteBackupDialog by remember { mutableStateOf(false) }
    var pasteBackupJson by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text("Settings, Security & Vault", style = MaterialTheme.typography.headlineMedium)
            Text("Encrypted tokens, runtime .env sign-in vars, zero-loss backups, updater & legal", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        // 1. Encrypted AI Providers & Puter.js Login
        item {
            KairoSectionCard(
                title = "Encrypted AI Providers & Puter.js Login",
                subtitle = "${vaultSummary.aiProviderMode.label} • AndroidKeyStore AES-256-GCM",
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KairoMetricBadge(
                        if (vaultSummary.hasPuterToken) "Puter Connected (${vaultSummary.puterUsername.ifBlank { "Token" }})" else "Puter Ready",
                        icon = Icons.Rounded.AutoAwesome,
                    )
                    KairoMetricBadge(
                        if (vaultSummary.hasCustomAiKey) "Custom AI Token Set" else "No Custom Token",
                        icon = Icons.Rounded.Key,
                    )
                }
                Text(
                    "Connect Puter.js (GPT / Claude / DeepSeek / Gemini) or ANY OpenAI / OpenRouter / Groq / Anthropic / Ollama endpoint using your encrypted auth token.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(
                    onClick = onOpenAiProviderConfig,
                    modifier = Modifier.fillMaxWidth().testTag("settings_open_ai_vault_button"),
                ) {
                    Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Configure Puter.js / Any AI Token")
                }
            }
        }

        // 2. Runtime Environment Variables Vault (.env)
        item {
            KairoSectionCard(
                title = "Runtime Environment Variables Vault (.env)",
                subtitle = "Hardware-encrypted runtime config so Google Sign-In & Firebase work without editing app files",
            ) {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        KairoEncryptedVault.KEY_GOOGLE_WEB_CLIENT_ID,
                        KairoEncryptedVault.KEY_FIREBASE_API_KEY,
                        KairoEncryptedVault.KEY_FIREBASE_APP_ID,
                        KairoEncryptedVault.KEY_FIREBASE_PROJECT_ID,
                    ).forEach { presetKey ->
                        FilterChip(
                            selected = envKeyInput == presetKey,
                            onClick = { envKeyInput = presetKey },
                            label = { Text(presetKey) },
                        )
                    }
                }
                OutlinedTextField(
                    value = envKeyInput,
                    onValueChange = { envKeyInput = it },
                    label = { Text("Variable Name (e.g. GOOGLE_WEB_CLIENT_ID)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("env_key_input"),
                )
                OutlinedTextField(
                    value = envValInput,
                    onValueChange = { envValInput = it },
                    label = { Text("Secret Value (Encrypted immediately)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("env_value_input"),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            if (envKeyInput.isNotBlank() && envValInput.isNotBlank()) {
                                onSaveEnvSecret(envKeyInput.trim(), envValInput.trim())
                                envValInput = ""
                            }
                        },
                        enabled = envKeyInput.isNotBlank() && envValInput.isNotBlank(),
                        modifier = Modifier.weight(1f).testTag("save_env_secret_button"),
                    ) {
                        Text("Encrypt & Save")
                    }
                    OutlinedButton(
                        onClick = { showBulkEnvDialog = true },
                        modifier = Modifier.weight(1f).testTag("bulk_import_env_button"),
                    ) {
                        Text("Paste .env Block")
                    }
                }

                if (vaultSummary.customEnvKeys.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    Text("Stored Encrypted Variables (${vaultSummary.customEnvKeys.size})", style = MaterialTheme.typography.labelLarge)
                    vaultSummary.customEnvKeys.forEach { key ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.small)
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(key, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                Text(maskedEnvPreview(key), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                            }
                            IconButton(onClick = { onRemoveEnvSecret(key) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete $key")
                            }
                        }
                    }
                }
            }
        }

        // 3. Anti-Virus & App Integrity Shield
        item {
            KairoSectionCard(
                title = "Anti-Virus & App Integrity Shield",
                subtitle = appIntegrity.lastScanStatus,
            ) {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    KairoMetricBadge("Zero-DCL Active", icon = Icons.Rounded.Shield, accent = LocalKairoColors.current.success)
                    KairoMetricBadge(if (appIntegrity.hardwareKeystoreReady) "KeyStore AES-256" else "KeyStore Ready")
                    KairoMetricBadge("ABIs: ${appIntegrity.supportedAbis}")
                }
                Text(
                    "Pkg: ${appIntegrity.packageName} • v${appIntegrity.versionName} (${appIntegrity.versionCode})\nSigning Cert SHA-256: ${appIntegrity.signingCertSha256.take(24)}...",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedButton(
                    onClick = onRefreshAppIntegrity,
                    modifier = Modifier.fillMaxWidth().testTag("run_integrity_scan_button"),
                ) {
                    Icon(Icons.Rounded.Security, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Run Anti-Virus & Certificate Integrity Scan")
                }
            }
        }

        // 4. Zero-Loss Updates & .kairobackup Vault
        item {
            KairoSectionCard(
                title = "Update Without Uninstalling & Backups",
                subtitle = "Matches signing cert + versionCode for in-place updates + portable .kairobackup files",
            ) {
                Text(
                    "Installing newer APKs built with the same signing key & higher versionCode keeps all timelines, presets, artist tracks, and encrypted keys intact—no uninstall required. Back up anytime to Documents/KAIRO_Backups.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onCreateBackup,
                        modifier = Modifier.weight(1f).testTag("create_kairo_backup_button"),
                    ) {
                        Icon(Icons.Rounded.Backup, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Create .kairobackup")
                    }
                    OutlinedButton(
                        onClick = { showPasteBackupDialog = true },
                        modifier = Modifier.weight(1f).testTag("import_backup_json_button"),
                    ) {
                        Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Paste JSON")
                    }
                }
                backups.take(4).forEach { b ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.small)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(b.fileName, style = MaterialTheme.typography.labelLarge)
                            Text("${b.projectCount} projects • ${b.sizeKb} KB", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        TextButton(onClick = { onRestoreBackup(b.absolutePath) }) { Text("Restore") }
                        IconButton(onClick = { onShareBackup(b) }) {
                            Icon(Icons.Rounded.Share, contentDescription = "Share ${b.fileName}")
                        }
                    }
                }
            }
        }

        // 5. Legal, Privacy & Copyright Center
        item {
            KairoSectionCard(
                title = "Legal, Privacy & Copyright",
                subtitle = "Permanent Free Studio • Contact: kaydankotze17@gmail.com",
            ) {
                OutlinedButton(
                    onClick = onOpenLegal,
                    modifier = Modifier.fillMaxWidth().testTag("open_legal_center_button"),
                ) {
                    Icon(Icons.Rounded.Gavel, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Open Full Legal Center (ToS, Privacy, Artist License & DMCA)")
                }
            }
        }

        // Appearance & Orientation
        item {
            KairoSectionCard(title = "Appearance & Layout Policy", subtitle = "Obsidian surfaces • Adaptive orientation & density") {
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
                        "Same-Keystore In-Place APK Updates: pushing commits builds a signed APK with matching keystore and higher versionCode so you can update directly without uninstalling.",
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
                        Text("Open Android Package Installer (In-Place Update)")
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

    if (showBulkEnvDialog) {
        AlertDialog(
            onDismissRequest = { showBulkEnvDialog = false },
            title = { Text("Import .env Block (Encrypted)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Paste KEY=VALUE lines (e.g. GOOGLE_WEB_CLIENT_ID=..., FIREBASE_API_KEY=..., PUTER_AUTH_TOKEN=...). Values are immediately encrypted via AndroidKeyStore.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    OutlinedTextField(
                        value = bulkEnvText,
                        onValueChange = { bulkEnvText = it },
                        label = { Text(".env contents") },
                        minLines = 5,
                        maxLines = 9,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onImportEnvBlock(bulkEnvText)
                    bulkEnvText = ""
                    showBulkEnvDialog = false
                }) {
                    Text("Encrypt & Import")
                }
            },
            dismissButton = {
                TextButton(onClick = { showBulkEnvDialog = false }) { Text("Cancel") }
            },
        )
    }

    if (showPasteBackupDialog) {
        AlertDialog(
            onDismissRequest = { showPasteBackupDialog = false },
            title = { Text("Restore .kairobackup JSON") },
            text = {
                OutlinedTextField(
                    value = pasteBackupJson,
                    onValueChange = { pasteBackupJson = it },
                    label = { Text("Paste .kairobackup JSON payload") },
                    minLines = 6,
                    maxLines = 10,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (pasteBackupJson.isNotBlank()) {
                        onRestoreBackupFromText(pasteBackupJson)
                        pasteBackupJson = ""
                        showPasteBackupDialog = false
                    }
                }) {
                    Text("Scan & Restore")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPasteBackupDialog = false }) { Text("Cancel") }
            },
        )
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

