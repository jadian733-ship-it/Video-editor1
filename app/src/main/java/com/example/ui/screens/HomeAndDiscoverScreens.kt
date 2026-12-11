package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Surface
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.diagnostics.DeviceCapabilitiesSnapshot
import com.example.core.model.AspectRatioPreset
import com.example.core.model.EffectCategory
import com.example.core.model.EffectType
import com.example.core.model.KairoViralEffectsCatalog
import com.example.core.model.ViralEffectPreset
import com.example.data.local.ExportJobEntity
import com.example.data.local.ProjectEntity
import com.example.data.local.UserPresetEntity
import com.example.ui.components.KairoMetricBadge
import com.example.ui.components.KairoSectionCard
import com.example.ui.components.formatTimecode
import com.example.ui.theme.KairoHotPink
import com.example.ui.theme.KairoNeonGreen
import com.example.ui.theme.KairoPureWhite
import com.example.ui.theme.KairoVibrantBlue
import com.example.ui.theme.KairoVibrantPurple
import com.example.ui.theme.LocalKairoColors
import com.example.updates.KairoPlannedFeaturesCatalog
import com.example.updates.PlannedFeatureCategory
import com.example.updates.PlannedFeatureStage
import com.example.updates.UpdaterUiState
import com.example.updates.WhatsNewEntry

@Composable
fun HomeScreen(
    projects: List<ProjectEntity>,
    exportJobs: List<ExportJobEntity>,
    capabilities: DeviceCapabilitiesSnapshot,
    lastViewedReleaseTag: String,
    whatsNewLatest: WhatsNewEntry?,
    onCreateProject: (title: String, ratio: AspectRatioPreset, fps: Int, isAmv: Boolean) -> Unit,
    onOpenProject: (projectId: String, amvMode: Boolean) -> Unit,
    onDeleteProject: (String) -> Unit,
    onDuplicateProject: (String) -> Unit = {},
    onRenameProject: (String, String) -> Unit = { _, _ -> },
    onMoveProjectFolder: (String, String) -> Unit = { _, _ -> },
    onClearCompletedExports: () -> Unit = {},
    onOpenTemplates: () -> Unit,
    onOpenWhatsNew: () -> Unit,
    onOpenCommandPalette: () -> Unit,
    onCancelExport: (String) -> Unit,
) {
    val kairoColors = LocalKairoColors.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedFolder by remember { mutableStateOf("All") }
    var projectSort by remember { mutableStateOf("Newest") }
    var showCreateDialog by remember { mutableStateOf(false) }
    var createAsAmv by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<ProjectEntity?>(null) }

    val folders = remember(projects) {
        (listOf("All", "AMV", "Default", "Client", "Drafts") + projects.map { it.folderName }).distinct()
    }
    val totalClips = remember(projects) { projects.sumOf { it.clipCount } }
    val filteredProjects = remember(projects, searchQuery, selectedFolder, projectSort) {
        val base = projects.filter { p ->
            val matchesQuery = searchQuery.isBlank() || p.title.contains(searchQuery, ignoreCase = true)
            val matchesFolder = when (selectedFolder) {
                "All" -> true
                "AMV" -> p.isAmvProject
                else -> p.folderName == selectedFolder
            }
            matchesQuery && matchesFolder
        }
        when (projectSort) {
            "Title" -> base.sortedBy { it.title.lowercase() }
            "Clips" -> base.sortedByDescending { it.clipCount }
            else -> base.sortedByDescending { it.updatedAt }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Hero Workstation Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.large)
                    .background(kairoColors.heroGradient)
                    .border(1.dp, kairoColors.borderSubtle, MaterialTheme.shapes.large)
                    .padding(18.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "KAIRO STUDIO",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                "Native Media3 & OpenGL ES Multi-Track Workstation",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(
                            onClick = onOpenCommandPalette,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("home_command_palette_button"),
                        ) {
                            Icon(Icons.Rounded.Terminal, contentDescription = "Open Command Palette", tint = MaterialTheme.colorScheme.secondary)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = {
                                createAsAmv = false
                                showCreateDialog = true
                            },
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("new_studio_project_button"),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("New Project")
                        }
                        Button(
                            onClick = {
                                createAsAmv = true
                                showCreateDialog = true
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("new_amv_project_button"),
                        ) {
                            Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("AMV Cut")
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onOpenTemplates,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("home_browse_templates_button"),
                        ) {
                            Icon(Icons.Rounded.Layers, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Templates")
                        }
                        OutlinedButton(
                            onClick = onOpenWhatsNew,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("home_whats_new_button"),
                        ) {
                            Icon(Icons.Rounded.NewReleases, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            val unread = whatsNewLatest != null && whatsNewLatest.versionTag != lastViewedReleaseTag
                            Text(if (unread) "What's New •" else "Release Notes")
                        }
                    }
                }
            }
        }

        // Hardware & Engine Health Summary
        item {
            KairoSectionCard(
                title = "Engine Capability Snapshot",
                subtitle = "${capabilities.deviceModel} • OpenGL ES ${capabilities.glEsVersion}",
                trailing = {
                    KairoMetricBadge(
                        label = "${capabilities.freeStorageMb} MB Free",
                        accent = MaterialTheme.colorScheme.secondary,
                        icon = Icons.Rounded.Memory,
                    )
                },
            ) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    KairoMetricBadge(
                        if (capabilities.supportsH264HardwareEncode) "H.264 HW" else "H.264 CPU",
                        accent = kairoColors.success,
                    )
                    KairoMetricBadge(
                        if (capabilities.supportsHevcHardwareEncode) "HEVC HW" else "HEVC Fallback",
                        accent = if (capabilities.supportsHevcHardwareEncode) kairoColors.success else kairoColors.warning,
                    )
                    KairoMetricBadge(
                        "${capabilities.availableRamMb} MB Avail RAM",
                        accent = MaterialTheme.colorScheme.primary,
                    )
                    KairoMetricBadge(
                        "${projects.size} Projects • $totalClips Clips",
                        accent = MaterialTheme.colorScheme.secondary,
                    )
                }
            }
        }

        // Active Export Queue Banner if any jobs exist
        if (exportJobs.isNotEmpty()) {
            item {
                KairoSectionCard(
                    title = "Render & Export Queue",
                    subtitle = "${exportJobs.size} export task(s)",
                    trailing = {
                        if (exportJobs.any { it.status == "COMPLETED" || it.status == "FAILED" || it.status == "CANCELLED" }) {
                            TextButton(onClick = onClearCompletedExports) { Text("Clear Finished") }
                        }
                    },
                ) {
                    exportJobs.take(3).forEach { job ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.small)
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(job.projectTitle, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "${job.resolutionLabel} • ${job.codecLabel} • ${job.fps}fps • ${job.status}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                if (job.status == "RUNNING" || job.status == "QUEUED") {
                                    TextButton(
                                        onClick = { onCancelExport(job.id) },
                                        modifier = Modifier.testTag("cancel_export_${job.id}"),
                                    ) {
                                        Text("Cancel")
                                    }
                                } else if (job.status == "COMPLETED") {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = "Completed", tint = kairoColors.success)
                                }
                            }
                            if (job.status == "RUNNING") {
                                LinearProgressIndicator(
                                    progress = { (job.progressPercent / 100f).coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Project Search & Folder Filter
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search local projects...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_project_search_input"),
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(folders) { folder ->
                        FilterChip(
                            selected = selectedFolder == folder,
                            onClick = { selectedFolder = folder },
                            label = { Text(folder) },
                            modifier = Modifier.testTag("folder_chip_$folder"),
                        )
                    }
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Sort:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    listOf("Newest", "Title", "Clips").forEach { sortMode ->
                        FilterChip(
                            selected = projectSort == sortMode,
                            onClick = { projectSort = sortMode },
                            label = { Text(sortMode) },
                            modifier = Modifier.testTag("project_sort_$sortMode"),
                        )
                    }
                }
            }
        }

        // Projects List or Friendly Empty State
        if (filteredProjects.isEmpty()) {
            item {
                KairoSectionCard(
                    title = "No Projects Yet",
                    subtitle = "Start a timeline cut or AMV beat project — everything works offline.",
                ) {
                    Button(
                        onClick = {
                            createAsAmv = false
                            showCreateDialog = true
                        },
                        modifier = Modifier.testTag("empty_create_project_button"),
                    ) {
                        Icon(Icons.Rounded.MovieCreation, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Create Your First Edit")
                    }
                }
            }
        } else {
            items(filteredProjects, key = { it.id }) { proj ->
                KairoSectionCard(
                    modifier = Modifier.clickable { onOpenProject(proj.id, proj.isAmvProject) },
                    title = proj.title,
                    subtitle = "${formatTimecode(proj.durationMs, proj.targetFps)} • ${proj.clipCount} clips • ${proj.targetFps}fps",
                    trailing = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (proj.isAmvProject) {
                                KairoMetricBadge("AMV", accent = MaterialTheme.colorScheme.primary)
                            }
                            IconButton(
                                onClick = { renameTarget = proj },
                                modifier = Modifier.testTag("rename_project_${proj.id}"),
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Rename project", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(
                                onClick = { onDuplicateProject(proj.id) },
                                modifier = Modifier.testTag("duplicate_project_${proj.id}"),
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplicate project", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(
                                onClick = { onDeleteProject(proj.id) },
                                modifier = Modifier.testTag("delete_project_${proj.id}"),
                            ) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete project", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    },
                ) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        listOf("Default", "AMV", "Client", "Drafts").forEach { fTag ->
                            FilterChip(
                                selected = proj.folderName == fTag,
                                onClick = { onMoveProjectFolder(proj.id, fTag) },
                                label = { Text(fTag) },
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            KairoMetricBadge(proj.folderName, icon = Icons.Rounded.FolderOpen)
                            KairoMetricBadge("rev ${proj.revision}", accent = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Button(
                            onClick = { onOpenProject(proj.id, proj.isAmvProject) },
                            modifier = Modifier.testTag("open_project_${proj.id}"),
                        ) {
                            Text("Open Studio")
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateProjectDialog(
            initialAmv = createAsAmv,
            onDismiss = { showCreateDialog = false },
            onConfirm = { title, ratio, fps, isAmv ->
                showCreateDialog = false
                onCreateProject(title, ratio, fps, isAmv)
            },
        )
    }

    renameTarget?.let { target ->
        var nextTitle by remember(target.id) { mutableStateOf(target.title) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Rename Project") },
            text = {
                OutlinedTextField(
                    value = nextTitle,
                    onValueChange = { nextTitle = it },
                    label = { Text("Project Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (nextTitle.isNotBlank()) onRenameProject(target.id, nextTitle)
                    renameTarget = null
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun CreateProjectDialog(
    initialAmv: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String, AspectRatioPreset, Int, Boolean) -> Unit,
) {
    var title by remember { mutableStateOf(if (initialAmv) "AMV Beat Sync" else "KAIRO Studio Cut") }
    var ratio by remember { mutableStateOf(AspectRatioPreset.RATIO_16_9) }
    var fps by remember { mutableStateOf(if (initialAmv) 60 else 30) }
    var isAmv by remember { mutableStateOf(initialAmv) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isAmv) "New AMV Rhythm Project" else "New KAIRO Project") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Project Title") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_project_title_input"),
                )
                Text("Aspect Ratio", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    AspectRatioPreset.entries.forEach { preset ->
                        FilterChip(
                            selected = ratio == preset,
                            onClick = { ratio = preset },
                            label = { Text(preset.label) },
                        )
                    }
                }
                Text("Frame Rate", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(24, 30, 60).forEach { target ->
                        FilterChip(
                            selected = fps == target,
                            onClick = { fps = target },
                            label = { Text("${target} fps") },
                        )
                    }
                }
                FilterChip(
                    selected = isAmv,
                    onClick = { isAmv = !isAmv },
                    label = { Text("Enable AMV Beat Grid & Anime FX") },
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(title, ratio, fps, isAmv) },
                modifier = Modifier.testTag("confirm_create_project_button"),
            ) {
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
fun EffectsCatalogScreen(
    presets: List<UserPresetEntity>,
    onTogglePresetFavorite: (UserPresetEntity) -> Unit,
    onCreateProjectWithEffect: (EffectType) -> Unit,
    onCreateProjectWithViralEffect: (ViralEffectPreset) -> Unit = { onCreateProjectWithEffect(it.primaryType) },
) {
    CapCutStandaloneEffectsLibrary(
        presets = presets,
        onTogglePresetFavorite = onTogglePresetFavorite,
        onCreateProjectWithViralEffect = onCreateProjectWithViralEffect,
        onCreateProjectWithEffect = onCreateProjectWithEffect,
    )
}

@Composable
fun DiscoverScreen(
    projects: List<ProjectEntity>,
    presets: List<UserPresetEntity>,
    onOpenProject: (String) -> Unit,
    onOpenTemplates: () -> Unit,
    onOpenCommunity: () -> Unit,
    onOpenPlugins: () -> Unit,
    onOpenEffects: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var scopeFilter by remember { mutableStateOf("All") }
    val filters = listOf("All", "Effects", "Presets", "Projects", "Ecosystem")

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text("Discover KAIRO", style = MaterialTheme.typography.headlineMedium)
            Text(
                "Unified search across shaders, presets, local cuts, templates, community, and plugins",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search effects, LUTs, AMV tools, projects...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("discover_search_input"),
            )
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(filters) { f ->
                    FilterChip(selected = scopeFilter == f, onClick = { scopeFilter = f }, label = { Text(f) })
                }
            }
        }

        if (scopeFilter == "All" || scopeFilter == "Ecosystem") {
            item {
                KairoSectionCard(title = "Creator Hubs") {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onOpenTemplates, modifier = Modifier.weight(1f).testTag("discover_templates_btn")) {
                            Text("Marketplace")
                        }
                        OutlinedButton(onClick = onOpenCommunity, modifier = Modifier.weight(1f).testTag("discover_community_btn")) {
                            Text("Community")
                        }
                        OutlinedButton(onClick = onOpenPlugins, modifier = Modifier.weight(1f).testTag("discover_plugins_btn")) {
                            Text("Plugins")
                        }
                    }
                }
            }
        }

        if (scopeFilter == "All" || scopeFilter == "Effects") {
            val fxMatches = EffectType.entries.filter {
                query.isBlank() || it.displayName.contains(query, ignoreCase = true)
            }.take(6)
            item {
                KairoSectionCard(
                    title = "Viral Effects Library (${KairoViralEffectsCatalog.totalCount}+ FX)",
                    trailing = { TextButton(onClick = onOpenEffects) { Text("Browse All") } },
                ) {
                    fxMatches.forEach { fx ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(fx.displayName, style = MaterialTheme.typography.bodyMedium)
                            KairoMetricBadge(fx.category.label)
                        }
                    }
                }
            }
        }

        if (scopeFilter == "All" || scopeFilter == "Projects") {
            val projMatches = projects.filter {
                query.isBlank() || it.title.contains(query, ignoreCase = true)
            }
            if (projMatches.isNotEmpty()) {
                item {
                    KairoSectionCard(title = "Local Projects (${projMatches.size})") {
                        projMatches.forEach { p ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenProject(p.id) }
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(p.title, style = MaterialTheme.typography.bodyMedium)
                                TextButton(onClick = { onOpenProject(p.id) }) { Text("Edit") }
                            }
                        }
                    }
                }
            }
        }

        if (scopeFilter == "All" || scopeFilter == "Presets") {
            val presetMatches = presets.filter {
                query.isBlank() || it.name.contains(query, ignoreCase = true) || it.tagsCsv.contains(query, ignoreCase = true)
            }
            if (presetMatches.isNotEmpty()) {
                item {
                    KairoSectionCard(title = "Presets & LUTs (${presetMatches.size})") {
                        presetMatches.forEach { pr ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(pr.name, style = MaterialTheme.typography.bodyMedium)
                                KairoMetricBadge(pr.category, accent = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun WhatsNewScreen(
    entries: List<WhatsNewEntry>,
    lastViewedTag: String,
    updaterState: UpdaterUiState = UpdaterUiState(),
    githubRepoOwner: String = "",
    githubRepoName: String = "",
    updateChannel: com.example.core.model.UpdateChannel = com.example.core.model.UpdateChannel.STABLE,
    autoCheckUpdates: Boolean = false,
    onSetGitHubRepoInput: (String) -> Boolean = { false },
    onSetUpdateChannel: (com.example.core.model.UpdateChannel) -> Unit = {},
    onSetAutoCheckUpdates: (Boolean) -> Unit = {},
    onCheckUpdates: () -> Unit = {},
    onDownloadRelease: (com.example.updates.ReleaseItem) -> Unit = {},
    onCancelReleaseDownload: () -> Unit = {},
    onInstallVerifiedApk: () -> Unit = {},
    onMarkViewed: (String) -> Unit,
    onTryFeature: (String) -> Unit,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var selectedVersionTag by remember(entries) {
        mutableStateOf(entries.firstOrNull()?.versionTag ?: "v1.2.0")
    }
    var activeSection by remember { mutableStateOf("All") }
    var plannedQuery by remember { mutableStateOf("") }
    var selectedPlannedCat by remember { mutableStateOf<PlannedFeatureCategory?>(null) }
    var plannedVisibleCount by remember { mutableIntStateOf(40) }
    var hypedFeatureIds by remember { mutableStateOf(setOf<String>()) }
    var showUpdaterPanel by remember { mutableStateOf(false) }
    var repoQuickInput by remember(githubRepoOwner, githubRepoName) {
        val owner = githubRepoOwner.ifBlank { "jadian733-ship-it" }
        val repo = githubRepoName.ifBlank { "Video-editor1" }
        mutableStateOf("$owner/$repo")
    }

    val activeEntry = entries.firstOrNull { it.versionTag == selectedVersionTag } ?: entries.firstOrNull()
    val sections = listOf("All", "Planned (1,000)", "New Features", "Patches", "Optimization", "Known Bugs", "Future")
    val filteredPlanned = remember(plannedQuery, selectedPlannedCat) {
        KairoPlannedFeaturesCatalog.search(plannedQuery, selectedPlannedCat)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A0B10)),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(
                                Color(0xFF1A0F36),
                                Color(0xFF3E0F30),
                                Color(0xFF0B2F4A),
                                Color(0xFF0D2E20),
                            ),
                        ),
                    )
                    .border(1.5.dp, KairoHotPink.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
                    .padding(18.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        KairoMetricBadge(
                            "WHAT'S NEW • v${updaterState.installedVersion}",
                            accent = KairoNeonGreen,
                            icon = Icons.Rounded.NewReleases,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Surface(
                                onClick = { showUpdaterPanel = !showUpdaterPanel },
                                shape = androidx.compose.foundation.shape.CircleShape,
                                color = KairoVibrantBlue.copy(alpha = 0.2f),
                                border = BorderStroke(1.dp, KairoVibrantBlue),
                                modifier = Modifier.testTag("whats_new_toggle_updater"),
                            ) {
                                Text(
                                    text = if (showUpdaterPanel) "Hide Updater" else "Check App Updates",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = KairoPureWhite,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                )
                            }
                            activeEntry?.let { entry ->
                                if (entry.versionTag == lastViewedTag) {
                                    KairoMetricBadge("VIEWED", accent = KairoVibrantBlue)
                                }
                            }
                        }
                    }
                    Text(
                        text = activeEntry?.headline ?: "KAIRO Workstation Updates & Roadmap",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = KairoPureWhite,
                    )
                    Text(
                        text = "In-place APK updates (no uninstall needed), native Android optimization & ${KairoPlannedFeaturesCatalog.totalCount} planned features always updated here.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFE5EAF2),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        activeEntry?.let { entry ->
                            Button(
                                onClick = {
                                    onMarkViewed(entry.versionTag)
                                    onTryFeature(entry.tryRouteKey)
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = KairoNeonGreen,
                                    contentColor = Color(0xFF061018),
                                ),
                                modifier = Modifier.testTag("try_whats_new_${entry.versionTag}"),
                            ) {
                                Text(entry.tryRouteLabel, fontWeight = FontWeight.Bold)
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse(com.example.data.local.KAIRO_VELVET_MIDNIGHT_DISCORD_URL)),
                                    )
                                }
                            },
                            border = BorderStroke(1.dp, KairoVibrantPurple),
                            modifier = Modifier.testTag("whats_new_join_discord_button"),
                        ) {
                            Icon(
                                Icons.Rounded.Forum,
                                contentDescription = null,
                                tint = KairoVibrantPurple,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(5.dp))
                            Text("Velvet & Midnight", color = KairoPureWhite)
                        }
                    }
                }
            }
        }

        if (showUpdaterPanel) {
            item {
                KairoSectionCard(
                    title = "In-Place APK Updater & GitHub Releases",
                    subtitle = "Update over your existing install without losing any projects or keys",
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = repoQuickInput,
                            onValueChange = { repoQuickInput = it },
                            label = { Text("GitHub owner/repo or URL") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        Button(
                            onClick = {
                                onSetGitHubRepoInput(repoQuickInput)
                                onCheckUpdates()
                            },
                            enabled = !updaterState.isChecking,
                        ) {
                            Text(if (updaterState.isChecking) "..." else "Check")
                        }
                    }
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        com.example.core.model.UpdateChannel.entries.forEach { ch ->
                            FilterChip(selected = updateChannel == ch, onClick = { onSetUpdateChannel(ch) }, label = { Text(ch.label) })
                        }
                        FilterChip(selected = autoCheckUpdates, onClick = { onSetAutoCheckUpdates(!autoCheckUpdates) }, label = { Text("Auto-Check") })
                    }
                    updaterState.errorMessage?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = KairoHotPink) }
                    updaterState.verificationStatus?.let {
                        Text(
                            it,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (updaterState.certificateMatches) KairoNeonGreen else Color(0xFFFACC15),
                        )
                    }
                    updaterState.downloadProgress?.let { pct ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            androidx.compose.material3.LinearProgressIndicator(progress = { (pct / 100f).coerceIn(0f, 1f) }, modifier = Modifier.weight(1f))
                            TextButton(onClick = onCancelReleaseDownload) { Text("Cancel") }
                        }
                    }
                    if (updaterState.verifiedApkFile != null) {
                        Button(onClick = onInstallVerifiedApk, modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = if (updaterState.certificateMatches) {
                                    "Install Update APK (Keep All Data)"
                                } else {
                                    "Install Downloaded APK (Backup Saved)"
                                },
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                    updaterState.releases.take(3).forEach { rel ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF191F2C))
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${rel.tag} (${rel.channel.label})", style = MaterialTheme.typography.titleSmall, color = KairoPureWhite)
                                Text(rel.title, style = MaterialTheme.typography.bodySmall, color = Color(0xFFD1D5DB))
                            }
                            if (rel.apkAssetUrl != null) {
                                OutlinedButton(onClick = { onDownloadRelease(rel) }) { Text("Get APK") }
                            }
                        }
                    }
                }
            }
        }

        // Release Tag Switcher
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(entries, key = { it.versionTag }) { entry ->
                    FilterChip(
                        selected = entry.versionTag == activeEntry?.versionTag,
                        onClick = { selectedVersionTag = entry.versionTag },
                        label = {
                            Text("${entry.versionTag} (${entry.releaseDate})")
                        },
                        modifier = Modifier.testTag("whats_new_version_${entry.versionTag}"),
                    )
                }
            }
        }

        // Color-coded Category Tabs
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(sections) { sec ->
                    FilterChip(
                        selected = activeSection == sec,
                        onClick = { activeSection = sec },
                        label = { Text(sec) },
                        modifier = Modifier.testTag("whats_new_section_$sec"),
                    )
                }
            }
        }

        if (activeSection == "Planned (1,000)") {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFF141820),
                    border = BorderStroke(1.5.dp, KairoVibrantPurple.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Planned Features Roadmap (${KairoPlannedFeaturesCatalog.totalCount})",
                                style = MaterialTheme.typography.titleMedium,
                                color = KairoPureWhite,
                                fontWeight = FontWeight.ExtraBold,
                            )
                            KairoMetricBadge("ALWAYS UPDATED", accent = KairoHotPink)
                        }
                        Text(
                            text = "Every upcoming feature we plan to drop is tracked here. Search, filter by category, or Hype features to push them up the queue!",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFD1D5DB),
                        )
                        OutlinedTextField(
                            value = plannedQuery,
                            onValueChange = {
                                plannedQuery = it
                                plannedVisibleCount = 40
                            },
                            placeholder = { Text("Search 1,000 planned features (e.g. Duet, 3D, Vulkan, #0042)...") },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = KairoVibrantBlue) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("planned_features_search_input"),
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            item {
                                FilterChip(
                                    selected = selectedPlannedCat == null,
                                    onClick = {
                                        selectedPlannedCat = null
                                        plannedVisibleCount = 40
                                    },
                                    label = { Text("All (${KairoPlannedFeaturesCatalog.totalCount})") },
                                )
                            }
                            items(PlannedFeatureCategory.entries) { cat ->
                                FilterChip(
                                    selected = selectedPlannedCat == cat,
                                    onClick = {
                                        selectedPlannedCat = cat
                                        plannedVisibleCount = 40
                                    },
                                    label = { Text("${cat.label} (100)") },
                                )
                            }
                        }
                    }
                }
            }

            items(filteredPlanned.take(plannedVisibleCount), key = { it.id }) { feat ->
                val accent = Color(feat.category.accentHex)
                val hyped = feat.id in hypedFeatureIds
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF131621),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = accent.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
                        ) {
                            Text(
                                text = "#${feat.number.toString().padStart(4, '0')}",
                                style = MaterialTheme.typography.labelMedium,
                                color = accent,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = feat.category.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accent,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text("•", color = Color(0xFF6B7280))
                                Text(
                                    text = feat.stage.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (feat.stage == PlannedFeatureStage.NEXT_DROP) KairoNeonGreen else Color(0xFF9CA3AF),
                                )
                            }
                            Text(
                                text = feat.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = KairoPureWhite,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = feat.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFD1D5DB),
                            )
                        }
                        Surface(
                            onClick = {
                                hypedFeatureIds = if (hyped) hypedFeatureIds - feat.id else hypedFeatureIds + feat.id
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = if (hyped) KairoHotPink else Color(0xFF1E2430),
                            modifier = Modifier.testTag("hype_${feat.id}"),
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text("🔥", style = MaterialTheme.typography.labelSmall)
                                Text(
                                    text = "${feat.baseHypeVotes + if (hyped) 1 else 0}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = KairoPureWhite,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }

            if (filteredPlanned.size > plannedVisibleCount) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = { plannedVisibleCount += 80 },
                            colors = ButtonDefaults.buttonColors(containerColor = KairoVibrantPurple, contentColor = KairoPureWhite),
                            modifier = Modifier.weight(1f).testTag("planned_load_more_button"),
                        ) {
                            Text("Load +80 More (${filteredPlanned.size - plannedVisibleCount} left)", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { plannedVisibleCount = filteredPlanned.size },
                            border = BorderStroke(1.dp, KairoVibrantBlue),
                            modifier = Modifier.testTag("planned_show_all_button"),
                        ) {
                            Text("Show All ${filteredPlanned.size}", color = KairoPureWhite)
                        }
                    }
                }
            }
        } else if (activeEntry != null) {
            if (activeSection == "All") {
                item {
                    Surface(
                        onClick = { activeSection = "Planned (1,000)" },
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFF151226),
                        border = BorderStroke(1.5.dp, KairoVibrantPurple.copy(alpha = 0.7f)),
                        modifier = Modifier.fillMaxWidth().testTag("whats_new_open_planned_1000"),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                KairoMetricBadge("1,000 PLANNED FEATURES", accent = KairoVibrantPurple, icon = Icons.Rounded.RocketLaunch)
                                KairoMetricBadge("OPEN ROADMAP →", accent = KairoNeonGreen)
                            }
                            Text(
                                text = "See all ${KairoPlannedFeaturesCatalog.totalCount} upcoming drops we're building next!",
                                style = MaterialTheme.typography.titleSmall,
                                color = KairoPureWhite,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = KairoPlannedFeaturesCatalog.allFeatures.take(3).joinToString(" • ") { "#${it.number} ${it.title}" },
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFD1D5DB),
                            )
                        }
                    }
                }
            }

            if ((activeSection == "All" || activeSection == "New Features") && activeEntry.newFeatures.isNotEmpty()) {
                item {
                    WhatsNewColorBlock(
                        title = "New Features & Added (${activeEntry.newFeatures.size})",
                        badge = "NEW",
                        accent = KairoVibrantBlue,
                        surfaceTint = Color(0xFF0E1D33),
                        icon = Icons.Rounded.AutoAwesome,
                        items = activeEntry.newFeatures,
                    )
                }
            }

            if ((activeSection == "All" || activeSection == "Patches") &&
                (activeEntry.improvements.isNotEmpty() || activeEntry.fixes.isNotEmpty())
            ) {
                item {
                    WhatsNewColorBlock(
                        title = "Patches & Fixes (${activeEntry.improvements.size + activeEntry.fixes.size})",
                        badge = "PATCHED",
                        accent = KairoNeonGreen,
                        surfaceTint = Color(0xFF0E291D),
                        icon = Icons.Rounded.Build,
                        items = activeEntry.fixes + activeEntry.improvements,
                    )
                }
            }

            if ((activeSection == "All" || activeSection == "Optimization") && activeEntry.deviceOptimizations.isNotEmpty()) {
                item {
                    WhatsNewColorBlock(
                        title = "Device & Native Android Optimization (${activeEntry.deviceOptimizations.size})",
                        badge = "2.1x SMOOTHER",
                        accent = KairoPureWhite,
                        surfaceTint = Color(0xFF1F2430),
                        icon = Icons.Rounded.Speed,
                        items = activeEntry.deviceOptimizations,
                    )
                }
            }

            if ((activeSection == "All" || activeSection == "Known Bugs") && activeEntry.knownBugs.isNotEmpty()) {
                item {
                    WhatsNewColorBlock(
                        title = "Known Bugs We Are Working On (${activeEntry.knownBugs.size})",
                        badge = "IN PROGRESS",
                        accent = KairoHotPink,
                        surfaceTint = Color(0xFF2D1220),
                        icon = Icons.Rounded.BugReport,
                        items = activeEntry.knownBugs,
                    )
                }
            }

            if ((activeSection == "All" || activeSection == "Future") && activeEntry.futureUpdates.isNotEmpty()) {
                item {
                    WhatsNewColorBlock(
                        title = "Upcoming Drop Highlights (${activeEntry.futureUpdates.size})",
                        badge = "NEXT UP",
                        accent = KairoVibrantPurple,
                        surfaceTint = Color(0xFF211338),
                        icon = Icons.Rounded.RocketLaunch,
                        items = activeEntry.futureUpdates,
                    )
                }
            }

            if (activeEntry.versionTag != lastViewedTag) {
                item {
                    OutlinedButton(
                        onClick = { onMarkViewed(activeEntry.versionTag) },
                        border = BorderStroke(1.dp, KairoNeonGreen),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = KairoNeonGreen, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Mark ${activeEntry.versionTag} as Read", color = KairoPureWhite)
                    }
                }
            }
        }
    }
}

@Composable
private fun WhatsNewColorBlock(
    title: String,
    badge: String,
    accent: androidx.compose.ui.graphics.Color,
    surfaceTint: androidx.compose.ui.graphics.Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    items: List<String>,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = androidx.compose.ui.graphics.Color(0xFF141820),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(surfaceTint),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(17.dp))
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = androidx.compose.ui.graphics.Color.White,
                    )
                }
                KairoMetricBadge(badge, accent = accent)
            }

            items.forEach { bullet ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(surfaceTint.copy(alpha = 0.55f))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Box(
                        modifier = Modifier
                            .padding(top = 6.dp)
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(accent),
                    )
                    Text(
                        text = bullet,
                        style = MaterialTheme.typography.bodySmall,
                        color = androidx.compose.ui.graphics.Color(0xFFE5EAF2),
                    )
                }
            }
        }
    }
}

