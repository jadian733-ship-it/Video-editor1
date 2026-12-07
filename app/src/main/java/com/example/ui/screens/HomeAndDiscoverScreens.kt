package com.example.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Tune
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.diagnostics.DeviceCapabilitiesSnapshot
import com.example.core.model.AspectRatioPreset
import com.example.core.model.EffectCategory
import com.example.core.model.EffectType
import com.example.data.local.ExportJobEntity
import com.example.data.local.ProjectEntity
import com.example.data.local.UserPresetEntity
import com.example.ui.components.KairoMetricBadge
import com.example.ui.components.KairoSectionCard
import com.example.ui.components.formatTimecode
import com.example.ui.theme.LocalKairoColors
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
) {
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<EffectCategory?>(null) }

    val filteredEffects = remember(query, selectedCategory) {
        EffectType.entries.filter { fx ->
            val matchCat = selectedCategory == null || fx.category == selectedCategory
            val matchQ = query.isBlank() || fx.displayName.contains(query, ignoreCase = true) ||
                fx.category.label.contains(query, ignoreCase = true)
            matchCat && matchQ
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text("OpenGL ES Effects & Presets", style = MaterialTheme.typography.headlineMedium)
            Text(
                "Hardware-accelerated GLSL shaders & curated preset stacks",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search Glow, Blur, Glitch, Chroma Key, Manga Flash...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("effects_catalog_search"),
            )
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        label = { Text("All (${EffectType.entries.size})") },
                    )
                }
                items(EffectCategory.entries) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat.label) },
                    )
                }
            }
        }
        if (presets.isNotEmpty()) {
            item {
                KairoSectionCard(title = "Saved & Starter Preset Stacks", subtitle = "${presets.size} reusable configurations") {
                    presets.forEach { preset ->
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
                                Text(preset.name, style = MaterialTheme.typography.titleSmall)
                                Text("${preset.category} • ${preset.tagsCsv}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { onTogglePresetFavorite(preset) }) {
                                Icon(
                                    Icons.Rounded.Star,
                                    contentDescription = "Favorite preset",
                                    tint = if (preset.favorite) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
        items(filteredEffects, key = { it.name }) { fx ->
            KairoSectionCard(
                title = fx.displayName,
                subtitle = "${fx.category.label} • Controls: ${fx.paramALabel}, ${fx.paramBLabel}",
                trailing = {
                    Button(
                        onClick = { onCreateProjectWithEffect(fx) },
                        modifier = Modifier.testTag("try_effect_${fx.name}"),
                    ) {
                        Text("Try in Studio")
                    }
                },
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KairoMetricBadge("OpenGL ES Shader", accent = MaterialTheme.colorScheme.secondary, icon = Icons.Rounded.Tune)
                    KairoMetricBadge("Default ${(fx.defaultIntensity * 100).toInt()}%", accent = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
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
                    title = "Shader Effects (${fxMatches.size})",
                    trailing = { TextButton(onClick = onOpenEffects) { Text("View All") } },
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
    onMarkViewed: (String) -> Unit,
    onTryFeature: (String) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text("What's New in KAIRO", style = MaterialTheme.typography.headlineMedium)
            Text(
                "Release history, verified capabilities, and experimental workstation tools",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        items(entries, key = { it.versionTag }) { entry ->
            val viewed = entry.versionTag == lastViewedTag
            KairoSectionCard(
                title = "${entry.versionTag} • ${entry.releaseDate}",
                subtitle = entry.headline,
                trailing = {
                    if (entry.experimental) {
                        KairoMetricBadge("EXPERIMENTAL", accent = LocalKairoColors.current.warning)
                    } else if (viewed) {
                        KairoMetricBadge("VIEWED", accent = LocalKairoColors.current.success)
                    }
                },
            ) {
                Text("New Features", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                entry.newFeatures.forEach { item ->
                    Text("• $item", style = MaterialTheme.typography.bodySmall)
                }
                Text("Improvements & Fixes", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                (entry.improvements + entry.fixes).forEach { item ->
                    Text("• $item", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            onMarkViewed(entry.versionTag)
                            onTryFeature(entry.tryRouteKey)
                        },
                        modifier = Modifier.testTag("try_whats_new_${entry.versionTag}"),
                    ) {
                        Text(entry.tryRouteLabel)
                    }
                    if (!viewed) {
                        OutlinedButton(onClick = { onMarkViewed(entry.versionTag) }) {
                            Text("Mark Read")
                        }
                    }
                }
            }
        }
    }
}
