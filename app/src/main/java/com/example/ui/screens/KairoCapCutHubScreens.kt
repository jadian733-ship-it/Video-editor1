package com.example.ui.screens

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.ClosedCaption
import androidx.compose.material.icons.outlined.CloudQueue
import androidx.compose.material.icons.outlined.ContentCut
import androidx.compose.material.icons.outlined.DesktopWindows
import androidx.compose.material.icons.outlined.FaceRetouchingNatural
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.MicNone
import androidx.compose.material.icons.outlined.MovieFilter
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.RadioButtonChecked
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.SmartDisplay
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.core.diagnostics.DeviceCapabilitiesSnapshot
import com.example.core.model.AspectRatioPreset
import com.example.core.model.EffectType
import com.example.core.model.StudioWorkspace
import com.example.core.model.WorkspaceDensityMode
import com.example.data.local.ExportJobEntity
import com.example.data.local.MediaAssetEntity
import com.example.data.local.ProjectEntity
import com.example.data.local.UserPresetEntity
import com.example.ui.components.KairoMetricBadge
import com.example.ui.components.KairoSectionCard
import com.example.ui.components.formatTimecode
import com.example.ui.theme.LocalKairoColors
import com.example.updates.UpdaterUiState
import com.example.updates.WhatsNewEntry
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class CapCutHomeTool(
    val id: String,
    val label: String,
    val category: String,
    val icon: ImageVector,
    val onClick: () -> Unit,
)

private data class HomePickerConfig(
    val title: String,
    val initialTab: Int,
    val allowMultiple: Boolean,
    val projectTitle: String,
    val ratio: AspectRatioPreset,
    val fps: Int,
    val isAmv: Boolean,
    val workspace: StudioWorkspace,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CapCutHomeScreen(
    projects: List<ProjectEntity>,
    assets: List<MediaAssetEntity>,
    exportJobs: List<ExportJobEntity>,
    whatsNewLatest: WhatsNewEntry?,
    lastViewedReleaseTag: String,
    densityMode: WorkspaceDensityMode = WorkspaceDensityMode.STANDARD,
    onSetDensityMode: (WorkspaceDensityMode) -> Unit = {},
    onCreateProject: (title: String, ratio: AspectRatioPreset, fps: Int, isAmv: Boolean, workspace: StudioWorkspace) -> Unit,
    onCreateProjectWithMedia: (title: String, uris: List<Uri>, ratio: AspectRatioPreset, fps: Int, isAmv: Boolean, workspace: StudioWorkspace) -> Unit,
    onCreateProjectFromSelection: (title: String, result: KairoPickerResult, ratio: AspectRatioPreset, fps: Int, isAmv: Boolean, workspace: StudioWorkspace) -> Unit = { title, res, ratio, fps, isAmv, ws ->
        onCreateProjectWithMedia(title, res.uris, ratio, fps, isAmv, ws)
    },
    onOpenProject: (projectId: String, amvMode: Boolean, workspace: StudioWorkspace) -> Unit,
    onDeleteProject: (String) -> Unit,
    onDuplicateProject: (String) -> Unit,
    onRenameProject: (String, String) -> Unit,
    onOpenKairoLab: () -> Unit,
    onOpenTemplates: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenEffects: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenCommandPalette: () -> Unit,
) {
    val kairoColors = LocalKairoColors.current
    val context = LocalContext.current
    var showAllToolsSheet by remember { mutableStateOf(false) }
    var showWorkstationInfoSheet by remember { mutableStateOf(false) }
    var showNewProjectQuickDialog by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<ProjectEntity?>(null) }
    var activePickerConfig by remember { mutableStateOf<HomePickerConfig?>(null) }

    val launchVisualStudioPicker: (String, StudioWorkspace, Boolean) -> Unit = { title, ws, amv ->
        activePickerConfig = HomePickerConfig(
            title = "New video project",
            initialTab = 0,
            allowMultiple = true,
            projectTitle = title,
            ratio = AspectRatioPreset.RATIO_9_16,
            fps = if (amv) 60 else 30,
            isAmv = amv,
            workspace = ws,
        )
    }

    val launchPhotoStudioPicker: (String, StudioWorkspace) -> Unit = { title, ws ->
        activePickerConfig = HomePickerConfig(
            title = "Select photo",
            initialTab = 1,
            allowMultiple = false,
            projectTitle = title,
            ratio = AspectRatioPreset.RATIO_4_5,
            fps = 30,
            isAmv = false,
            workspace = ws,
        )
    }

    val openLatestOrCreate: (String, StudioWorkspace, Boolean) -> Unit = { title, ws, amv ->
        val latest = projects.firstOrNull()
        if (latest != null) {
            onOpenProject(latest.id, amv || latest.isAmvProject, ws)
        } else {
            onCreateProject(title, AspectRatioPreset.RATIO_9_16, if (amv) 60 else 30, amv, ws)
        }
    }

    val homeTools = remember(projects) {
        listOf(
            CapCutHomeTool("autocut", "AutoCut", "Quick Edit", Icons.Outlined.SmartDisplay) {
                launchVisualStudioPicker("AutoCut Beat", StudioWorkspace.EDIT, true)
            },
            CapCutHomeTool("retouch", "Retouch", "Enhance", Icons.Outlined.FaceRetouchingNatural) {
                launchPhotoStudioPicker("Retouch Edit", StudioWorkspace.COLOUR)
            },
            CapCutHomeTool("ai_generator", "AI generator", "Kairo Lab", Icons.Outlined.MovieFilter) {
                onOpenKairoLab()
            },
            CapCutHomeTool("photo_tools", "Photo tools", "Photo", Icons.Outlined.PhotoLibrary) {
                launchPhotoStudioPicker("Photo Cut", StudioWorkspace.COMPOSITION)
            },
            CapCutHomeTool("shoot_record", "Shoot and record", "Capture", Icons.Outlined.RadioButtonChecked) {
                openLatestOrCreate("Voice & Shoot", StudioWorkspace.AUDIO, false)
            },
            CapCutHomeTool("auto_enhance", "Auto enhance", "Enhance", Icons.Outlined.AutoFixHigh) {
                openLatestOrCreate("Enhanced Cut", StudioWorkspace.COLOUR, false)
            },
            CapCutHomeTool("cover_maker", "Cover maker", "Design", Icons.Outlined.Style) {
                openLatestOrCreate("Cover Design", StudioWorkspace.EDIT, false)
            },
            CapCutHomeTool("auto_captions", "Auto captions", "Text", Icons.Outlined.ClosedCaption) {
                openLatestOrCreate("Caption Cut", StudioWorkspace.EDIT, false)
            },
            CapCutHomeTool("ai_clipper", "AI clipper", "AMV", Icons.Outlined.ContentCut) {
                launchVisualStudioPicker("Kairo Clipper", StudioWorkspace.MOTION, true)
            },
            CapCutHomeTool("remove_bg", "Remove\nbackground", "Matte", Icons.Outlined.Wallpaper) {
                openLatestOrCreate("Matte Cutout", StudioWorkspace.EFFECTS, false)
            },
            CapCutHomeTool("ai_photo_editor", "AI photo editor", "Photo", Icons.Outlined.AutoAwesome) {
                launchPhotoStudioPicker("Kairo Photo AI", StudioWorkspace.EFFECTS)
            },
            CapCutHomeTool("space", "Space", "Cloud", Icons.Outlined.CloudQueue) {
                onOpenLibrary()
            },
            CapCutHomeTool("marketing_tools", "Marketing tools", "Templates", Icons.Outlined.ShoppingBag) {
                onOpenTemplates()
            },
            CapCutHomeTool("record", "Record", "Audio", Icons.Outlined.MicNone) {
                openLatestOrCreate("Voiceover Track", StudioWorkspace.AUDIO, false)
            },
            CapCutHomeTool("avatar_tools", "Avatar tools", "Kairo Lab", Icons.Outlined.PersonOutline) {
                onOpenEffects()
            },
            CapCutHomeTool("generate_media", "Generate media", "Kairo Lab", Icons.Outlined.AutoAwesome) {
                activePickerConfig = HomePickerConfig(
                    title = "Stock Canvas & Synth",
                    initialTab = 3,
                    allowMultiple = true,
                    projectTitle = "Canvas & Synth Cut",
                    ratio = AspectRatioPreset.RATIO_9_16,
                    fps = 30,
                    isAmv = false,
                    workspace = StudioWorkspace.EFFECTS,
                )
            },
            CapCutHomeTool("desktop_editor", "Desktop editor", "System", Icons.Outlined.DesktopWindows) {
                onOpenSettings()
            },
            CapCutHomeTool("all_tools", "All tools (31)", "More", Icons.Outlined.GridView) {
                showAllToolsSheet = true
            },
        )
    }

    val all31Tools = remember(projects) {
        homeTools.dropLast(1) + listOf(
            CapCutHomeTool("speed_ramp", "Speed curve", "Motion", Icons.Rounded.Speed) {
                openLatestOrCreate("Velocity Edit", StudioWorkspace.MOTION, true)
            },
            CapCutHomeTool("amv_beat", "Beat grid sync", "AMV", Icons.Rounded.Bolt) {
                onCreateProject("AMV Beat Cut", AspectRatioPreset.RATIO_9_16, 60, true, StudioWorkspace.AUDIO)
            },
            CapCutHomeTool("keyframes", "Keyframe graph", "Motion", Icons.Rounded.Tune) {
                openLatestOrCreate("Keyframe Cut", StudioWorkspace.MOTION, false)
            },
            CapCutHomeTool("masking", "Shape mask", "Composing", Icons.Rounded.Layers) {
                openLatestOrCreate("Mask Cut", StudioWorkspace.COMPOSITION, false)
            },
            CapCutHomeTool("luts", "11 Cinema LUTs", "Colour", Icons.Rounded.Palette) {
                openLatestOrCreate("Colour Grade", StudioWorkspace.COLOUR, false)
            },
            CapCutHomeTool("eq_master", "5-Band EQ & LUFS", "Audio", Icons.Rounded.GraphicEq) {
                openLatestOrCreate("Audio Master", StudioWorkspace.AUDIO, false)
            },
            CapCutHomeTool("sfx_synth", "SFX PCM synth", "Audio", Icons.Rounded.GraphicEq) {
                openLatestOrCreate("SFX Lab", StudioWorkspace.AUDIO, false)
            },
            CapCutHomeTool("adj_layer", "Adjustment layer", "Effects", Icons.Rounded.Layers) {
                openLatestOrCreate("FX Layer", StudioWorkspace.EFFECTS, false)
            },
            CapCutHomeTool("manga_fx", "Manga & Impact", "AMV", Icons.Rounded.Bolt) {
                onCreateProject("Manga AMV", AspectRatioPreset.RATIO_9_16, 60, true, StudioWorkspace.EFFECTS)
            },
            CapCutHomeTool("chroma_key", "Chroma key", "Matte", Icons.Rounded.Image) {
                openLatestOrCreate("Green Screen", StudioWorkspace.EFFECTS, false)
            },
            CapCutHomeTool("plugins", "Shader plugins", "Ecosystem", Icons.Rounded.Extension) {
                onOpenKairoLab()
            },
            CapCutHomeTool("render_doctor", "Render Doctor", "Export", Icons.Rounded.CheckCircle) {
                openLatestOrCreate("Export Check", StudioWorkspace.EXPORT, false)
            },
            CapCutHomeTool("batch_export", "4K60 HEVC export", "Export", Icons.Rounded.SystemUpdate) {
                openLatestOrCreate("4K Master", StudioWorkspace.EXPORT, false)
            },
            CapCutHomeTool("apk_updater", "GitHub APK CI", "System", Icons.Rounded.SystemUpdate) {
                onOpenSettings()
            },
        )
    }

    val assetThumbByProject = remember(assets) {
        assets
            .filter { !it.thumbnailPath.isNullOrBlank() || it.mediaType != "AUDIO" }
            .groupBy { it.projectId }
            .mapValues { (_, list) ->
                list.firstOrNull { !it.thumbnailPath.isNullOrBlank() }?.thumbnailPath
                    ?: list.firstOrNull()?.uriString
            }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 24.dp),
    ) {
        // 1. Edge-to-Edge CapCut Hero Banner fading smoothly into White
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(238.dp)
                    .clickable { onOpenKairoLab() }
                    .testTag("home_hero_banner"),
            ) {
                // Stylized Atmospheric Studio Prism Backdrop + Fade-to-White
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(Color(0xFF0A142E), Color(0xFF1F1147), Color(0xFF0A4056)),
                            start = Offset(0f, 0f),
                            end = Offset(size.width, size.height * 0.75f),
                        ),
                    )
                    val cyanRadius = (size.width * 0.45f).coerceAtLeast(1f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0x8800E5FF), Color.Transparent),
                            center = Offset(size.width * 0.78f, size.height * 0.25f),
                            radius = cyanRadius,
                        ),
                        center = Offset(size.width * 0.78f, size.height * 0.25f),
                        radius = cyanRadius,
                    )
                    val pinkRadius = (size.width * 0.42f).coerceAtLeast(1f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0x77FF2A6D), Color.Transparent),
                            center = Offset(size.width * 0.22f, size.height * 0.35f),
                            radius = pinkRadius,
                        ),
                        center = Offset(size.width * 0.22f, size.height * 0.35f),
                        radius = pinkRadius,
                    )
                    drawRect(
                        brush = Brush.verticalGradient(
                            0.0f to Color.Transparent,
                            0.55f to Color(0x88142E4C),
                            0.84f to Color(0xDDEAF7FF),
                            1.0f to Color.White,
                        ),
                    )
                }

                // Top floating status bar actions: KAIRO ALL FREE pill + Search circle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        onClick = { showWorkstationInfoSheet = true },
                        shape = CircleShape,
                        color = Color(0x55000000),
                        modifier = Modifier.testTag("home_workstation_badge"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = kairoColors.kairoCyan,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "KAIRO • ALL FREE",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }

                    Surface(
                        onClick = onOpenCommandPalette,
                        shape = CircleShape,
                        color = Color(0x55000000),
                        modifier = Modifier
                            .size(40.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("home_command_palette_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Rounded.Search,
                                contentDescription = "Search tools & actions",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }

                // Hero Headline
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 16.dp, vertical = 22.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "Try AI trends in Kairo Lab",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White.copy(alpha = 0.94f),
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "Create the next viral hit",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                        )
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.25f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }
        }

        // 2. Dual Soft-Cyan Action Cards ("New project" + "Edit photo [Kairo Gen]")
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(top = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                Surface(
                    onClick = { launchVisualStudioPicker("Kairo Video", StudioWorkspace.EDIT, false) },
                    shape = RoundedCornerShape(16.dp),
                    color = kairoColors.homeCyanTile,
                    modifier = Modifier
                        .weight(1.38f)
                        .height(92.dp)
                        .testTag("new_studio_project_button"),
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Rounded.Add,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Spacer(Modifier.height(7.dp))
                        Text(
                            text = "New project",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    Surface(
                        onClick = { launchPhotoStudioPicker("Kairo Photo", StudioWorkspace.COLOUR) },
                        shape = RoundedCornerShape(16.dp),
                        color = kairoColors.homeCyanTile,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(92.dp)
                            .testTag("edit_photo_project_button"),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.primary),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    Icons.Rounded.Image,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            Spacer(Modifier.height(7.dp))
                            Text(
                                text = "Edit photo",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                        }
                    }

                    // Signature top-right floating badge rebranded from Seedream 5.5 -> Kairo Gen
                    Surface(
                        shape = CircleShape,
                        color = Color.White,
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = (-6).dp, y = (-8).dp),
                    ) {
                        Text(
                            text = "Kairo Gen",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
            }
        }

        // 2b. Compact Segmented Editing Mode Switcher (Easy | Normal | Advanced)
        item {
            Spacer(Modifier.height(10.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Editing Mode",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = densityMode.description,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    WorkspaceDensityMode.entries.forEach { mode ->
                        val selected = mode == densityMode
                        Surface(
                            onClick = { onSetDensityMode(mode) },
                            shape = RoundedCornerShape(9.dp),
                            color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                            modifier = Modifier
                                .weight(1f)
                                .height(34.dp)
                                .testTag("home_mode_chip_${mode.name}"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. Horizontal Recent Projects Strip (1-1 CapCut Square Thumbnails + Quick Blank Cut)
        item {
            Spacer(Modifier.height(12.dp))
            val recentList = remember(projects) { projects.sortedByDescending { it.updatedAt }.take(10) }
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(recentList, key = { it.id }) { proj ->
                    val thumb = proj.thumbnailPath ?: assetThumbByProject[proj.id]
                    val dateStamp = remember(proj.updatedAt) {
                        SimpleDateFormat("MMdd", Locale.US).format(Date(proj.updatedAt))
                    }
                    var menuOpen by remember(proj.id) { mutableStateOf(false) }

                    Box(
                        modifier = Modifier
                            .size(78.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF1F2430))
                            .clickable { onOpenProject(proj.id, proj.isAmvProject, StudioWorkspace.EDIT) }
                            .testTag("home_recent_project_${proj.id}"),
                    ) {
                        if (!thumb.isNullOrBlank()) {
                            val dataModel: Any = if (thumb.startsWith("content://") || thumb.startsWith("file://")) {
                                Uri.parse(thumb)
                            } else {
                                File(thumb)
                            }
                            AsyncImage(
                                model = ImageRequest.Builder(context)
                                    .data(dataModel)
                                    .size(180, 180)
                                    .crossfade(false)
                                    .build(),
                                contentDescription = proj.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.linearGradient(
                                            listOf(Color(0xFF182235), Color(0xFF0E4A5C)),
                                        ),
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    if (proj.isAmvProject) Icons.Rounded.Bolt else Icons.Rounded.Layers,
                                    contentDescription = null,
                                    tint = kairoColors.kairoCyan.copy(alpha = 0.85f),
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        0.3f to Color.Transparent,
                                        1.0f to Color(0xCC000000),
                                    ),
                                ),
                        )

                        Text(
                            text = proj.title.ifBlank { dateStamp },
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = Color.White,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(horizontal = 6.dp, vertical = 5.dp),
                        )

                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(3.dp)
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(Color(0x66000000))
                                .clickable { menuOpen = true },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("⋯", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                DropdownMenuItem(
                                    text = { Text("Open in Studio") },
                                    onClick = {
                                        menuOpen = false
                                        onOpenProject(proj.id, proj.isAmvProject, StudioWorkspace.EDIT)
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Rename") },
                                    onClick = {
                                        menuOpen = false
                                        renameTarget = proj
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Duplicate") },
                                    onClick = {
                                        menuOpen = false
                                        onDuplicateProject(proj.id)
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Delete") },
                                    onClick = {
                                        menuOpen = false
                                        onDeleteProject(proj.id)
                                    },
                                )
                            }
                        }
                    }
                }

                // Quick Blank / Custom Ratio Tile
                item {
                    Box(
                        modifier = Modifier
                            .size(78.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
                            .clickable { showNewProjectQuickDialog = true }
                            .testTag("empty_create_project_button"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Icon(
                                Icons.Rounded.Add,
                                contentDescription = "Blank project",
                                tint = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = "Blank cut",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                // Fill subtle CapCut placeholder tiles when few local projects exist
                val ghostSlots = (3 - recentList.size).coerceAtLeast(0)
                items(ghostSlots) { idx ->
                    Box(
                        modifier = Modifier
                            .size(78.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)),
                    )
                }
            }
        }

        // Optional Live Export Progress Pill on Home if currently rendering
        val runningJobs = exportJobs.filter { it.status == "RUNNING" || it.status == "QUEUED" }
        if (runningJobs.isNotEmpty()) {
            item {
                Spacer(Modifier.height(12.dp))
                val active = runningJobs.first()
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = kairoColors.homeCyanTile.copy(alpha = 0.5f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            "Exporting ${active.projectTitle} (${active.progressPercent}%)",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        LinearProgressIndicator(
                            progress = { (active.progressPercent / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)),
                            color = kairoColors.kairoCyanDeep,
                        )
                    }
                }
            }
        }

        // 4. Exact 3-Column CapCut 18-Tool Grid (Clean icons + centered labels, zero noisy cards)
        item {
            Spacer(Modifier.height(18.dp))
            val rows = remember(homeTools) { homeTools.chunked(3) }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                rows.forEach { rowTools ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.Top,
                    ) {
                        rowTools.forEach { tool ->
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { tool.onClick() }
                                    .padding(vertical = 4.dp, horizontal = 4.dp)
                                    .testTag("home_tool_${tool.id}"),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = tool.icon,
                                    contentDescription = tool.label,
                                    tint = MaterialTheme.colorScheme.onBackground,
                                    modifier = Modifier.size(25.dp),
                                )
                                Text(
                                    text = tool.label,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontSize = 11.5.sp,
                                        lineHeight = 14.sp,
                                    ),
                                    color = MaterialTheme.colorScheme.onBackground,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAllToolsSheet) {
        var toolQuery by remember { mutableStateOf("") }
        val filtered = remember(toolQuery, all31Tools) {
            if (toolQuery.isBlank()) all31Tools
            else all31Tools.filter {
                it.label.contains(toolQuery, ignoreCase = true) ||
                    it.category.contains(toolQuery, ignoreCase = true)
            }
        }
        ModalBottomSheet(
            onDismissRequest = { showAllToolsSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("All Kairo Tools (${all31Tools.size})", style = MaterialTheme.typography.titleLarge)
                    IconButton(onClick = { showAllToolsSheet = false }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close all tools")
                    }
                }
                OutlinedTextField(
                    value = toolQuery,
                    onValueChange = { toolQuery = it },
                    placeholder = { Text("Search 31 tools (AutoCut, Chroma Key, EQ, Speed...)") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(filtered.chunked(3)) { row ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            row.forEach { t ->
                                Surface(
                                    onClick = {
                                        showAllToolsSheet = false
                                        t.onClick()
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(t.icon, contentDescription = null, modifier = Modifier.size(22.dp))
                                        Text(
                                            t.label.replace("\n", " "),
                                            style = MaterialTheme.typography.labelSmall,
                                            textAlign = TextAlign.Center,
                                            maxLines = 2,
                                        )
                                    }
                                }
                            }
                            repeat(3 - row.size) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNewProjectQuickDialog) {
        CreateProjectQuickDialog(
            onDismiss = { showNewProjectQuickDialog = false },
            onConfirm = { title, ratio, fps, isAmv ->
                showNewProjectQuickDialog = false
                onCreateProject(title, ratio, fps, isAmv, StudioWorkspace.EDIT)
            },
        )
    }

    activePickerConfig?.let { cfg ->
        KairoCustomMediaPickerSheet(
            title = cfg.title,
            initialTab = cfg.initialTab,
            allowMultiple = cfg.allowMultiple,
            libraryAssets = assets,
            onConfirmSelection = { result ->
                onCreateProjectFromSelection(
                    cfg.projectTitle,
                    result,
                    cfg.ratio,
                    cfg.fps,
                    cfg.isAmv,
                    cfg.workspace,
                )
                activePickerConfig = null
            },
            onDismiss = { activePickerConfig = null },
        )
    }

    if (showWorkstationInfoSheet) {
        AlertDialog(
            onDismissRequest = { showWorkstationInfoSheet = false },
            title = { Text("KAIRO Studio Workstation") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("All 50 OpenGL ES shaders, Beat Highlight & Auto-Match, Voice Isolation & FX, Auto Captions + TTS, Retouch & Chroma Key, 11 cinema LUTs, and 4K60 HEVC exports are completely free and unlocked.")
                    Text("Editing Mode: ${densityMode.label} — ${densityMode.description}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        WorkspaceDensityMode.entries.forEach { mode ->
                            FilterChip(
                                selected = mode == densityMode,
                                onClick = { onSetDensityMode(mode) },
                                label = { Text(mode.label) },
                            )
                        }
                    }
                    if (whatsNewLatest != null && whatsNewLatest.versionTag != lastViewedReleaseTag) {
                        Text("Latest build: ${whatsNewLatest.versionTag} — ${whatsNewLatest.headline}", color = MaterialTheme.colorScheme.secondary)
                    }
                }
            },
            confirmButton = {
                Button(onClick = { showWorkstationInfoSheet = false }) { Text("Got It") }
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
private fun CreateProjectQuickDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, AspectRatioPreset, Int, Boolean) -> Unit,
) {
    var title by remember { mutableStateOf("Kairo Studio Cut") }
    var ratio by remember { mutableStateOf(AspectRatioPreset.RATIO_9_16) }
    var fps by remember { mutableStateOf(30) }
    var isAmv by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Blank Timeline") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Project Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("create_project_title_input"),
                )
                Text("Aspect Ratio", style = MaterialTheme.typography.labelLarge)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AspectRatioPreset.entries.forEach { preset ->
                        FilterChip(selected = ratio == preset, onClick = { ratio = preset }, label = { Text(preset.label) })
                    }
                }
                Text("Frame Rate", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(24, 30, 60).forEach { target ->
                        FilterChip(selected = fps == target, onClick = { fps = target }, label = { Text("${target}fps") })
                    }
                }
                FilterChip(
                    selected = isAmv,
                    onClick = { isAmv = !isAmv },
                    label = { Text("AMV Beat Grid Mode") },
                )
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(title, ratio, fps, isAmv) }, modifier = Modifier.testTag("confirm_create_project_button")) {
                Text("Create")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
fun KairoLabScreen(
    presets: List<UserPresetEntity>,
    onOpenAiDirector: () -> Unit = {},
    onOpenAmvStudio: () -> Unit,
    onOpenEffectsCatalog: () -> Unit,
    onOpenStudioWithEffect: (EffectType) -> Unit,
    onOpenStudioWorkspace: (StudioWorkspace) -> Unit,
) {
    val kairoColors = LocalKairoColors.current
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Kairo Lab", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text(
                    "AI Auto-Director, AMV beat engines, 50 OpenGL ES shaders, SFX synthesizer & preset stacks",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        item {
            Surface(
                onClick = onOpenAiDirector,
                shape = RoundedCornerShape(18.dp),
                color = kairoColors.kairoCyan.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, kairoColors.kairoCyan.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth().testTag("lab_open_ai_director_button"),
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        KairoMetricBadge("1-TAP AI DIRECTOR", accent = kairoColors.kairoCyanDeep, icon = Icons.Rounded.AutoAwesome)
                        Text("AI Auto-Director & Viral Recipes", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(
                            "Describe any vibe or tap presets like R34 Phonk Velocity for instant beat cuts, zoom blur, RGB split, ghost overlays & speed ramps.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = kairoColors.kairoCyanDeep)
                }
            }
        }

        item {
            Surface(
                onClick = onOpenAmvStudio,
                shape = RoundedCornerShape(18.dp),
                color = Color(0xFF10131A),
                modifier = Modifier.fillMaxWidth().testTag("lab_open_amv_button"),
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        KairoMetricBadge("60 FPS BEAT SYNC", accent = kairoColors.kairoCyan, icon = Icons.Rounded.Bolt)
                        Text("AMV Beat Workstation", style = MaterialTheme.typography.titleLarge, color = Color.White)
                        Text(
                            "Auto-pin BPM drop markers, velocity speed curves, Manga Flash & Impact Frame combos.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFB4B9C4),
                        )
                    }
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = kairoColors.kairoCyan)
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    onClick = onOpenEffectsCatalog,
                    shape = RoundedCornerShape(16.dp),
                    color = kairoColors.homeCyanTile,
                    modifier = Modifier.weight(1f).testTag("lab_effects_catalog_button"),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                        Text("1,000+ Viral Effects", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("CapCut FX library backed by 50 GLSL shaders", style = MaterialTheme.typography.bodySmall)
                    }
                }
                Surface(
                    onClick = { onOpenStudioWorkspace(StudioWorkspace.AUDIO) },
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.weight(1f).testTag("lab_audio_synth_button"),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.GraphicEq, contentDescription = null)
                        Text("Audio & SFX Synth", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("PCM risers, 5-band EQ & mic voiceover", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        item {
            Text("Quick Shader Starters", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        }

        val featuredFx = listOf(
            EffectType.MANGA_FLASH,
            EffectType.VAPORWAVE,
            EffectType.VHS_TAPE,
            EffectType.HALATION,
            EffectType.PRISM_KALEIDO,
            EffectType.CHROMA_KEY,
        )
        items(featuredFx, key = { it.name }) { fx ->
            KairoSectionCard(
                title = fx.displayName,
                subtitle = "${fx.category.label} • ${fx.paramALabel} & ${fx.paramBLabel}",
                trailing = {
                    Button(onClick = { onOpenStudioWithEffect(fx) }) { Text("Try") }
                },
            ) {}
        }

        if (presets.isNotEmpty()) {
            item {
                Text("Saved & Curated Stacks (${presets.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            }
            items(presets.take(5), key = { it.id }) { preset ->
                KairoSectionCard(
                    title = preset.name,
                    subtitle = "${preset.category} • ${preset.tagsCsv}",
                    trailing = {
                        OutlinedButton(onClick = { onOpenStudioWorkspace(StudioWorkspace.EFFECTS) }) { Text("Open FX") }
                    },
                ) {}
            }
        }
    }
}

@Composable
fun LibraryScreen(
    projects: List<ProjectEntity>,
    exportJobs: List<ExportJobEntity>,
    capabilities: DeviceCapabilitiesSnapshot,
    onCreateProject: (title: String, ratio: AspectRatioPreset, fps: Int, isAmv: Boolean) -> Unit,
    onOpenProject: (projectId: String, amvMode: Boolean) -> Unit,
    onDeleteProject: (String) -> Unit,
    onDuplicateProject: (String) -> Unit,
    onRenameProject: (String, String) -> Unit,
    onMoveProjectFolder: (String, String) -> Unit,
    onCancelExport: (String) -> Unit,
    onClearCompletedExports: () -> Unit,
    onOpenTeams: () -> Unit,
) {
    val kairoColors = LocalKairoColors.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedFolder by remember { mutableStateOf("All") }
    var showCreateDialog by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<ProjectEntity?>(null) }

    val folders = remember(projects) {
        (listOf("All", "AMV", "Default", "Client", "Drafts") + projects.map { it.folderName }).distinct()
    }
    val filtered = remember(projects, searchQuery, selectedFolder) {
        projects.filter { p ->
            (searchQuery.isBlank() || p.title.contains(searchQuery, ignoreCase = true)) &&
                when (selectedFolder) {
                    "All" -> true
                    "AMV" -> p.isAmvProject
                    else -> p.folderName == selectedFolder
                }
        }.sortedByDescending { it.updatedAt }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Library & Space", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "${projects.size} projects • ${capabilities.freeStorageMb} MB free on device",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = onOpenTeams, modifier = Modifier.testTag("library_teams_button")) {
                        Text("Teams")
                    }
                    Button(onClick = { showCreateDialog = true }) {
                        Text("+ New")
                    }
                }
            }
        }

        if (exportJobs.isNotEmpty()) {
            item {
                KairoSectionCard(
                    title = "Render & Export Queue",
                    subtitle = "${exportJobs.size} export job(s)",
                    trailing = {
                        if (exportJobs.any { it.status == "COMPLETED" || it.status == "FAILED" || it.status == "CANCELLED" }) {
                            TextButton(onClick = onClearCompletedExports) { Text("Clear") }
                        }
                    },
                ) {
                    exportJobs.take(4).forEach { job ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(job.projectTitle, style = MaterialTheme.typography.titleSmall)
                                    Text("${job.resolutionLabel} • ${job.fps}fps • ${job.status}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (job.status == "RUNNING" || job.status == "QUEUED") {
                                    TextButton(onClick = { onCancelExport(job.id) }) { Text("Cancel") }
                                } else if (job.status == "COMPLETED") {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = "Completed", tint = kairoColors.success)
                                }
                            }
                            if (job.status == "RUNNING") {
                                LinearProgressIndicator(progress = { (job.progressPercent / 100f).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
                            }
                        }
                    }
                }
            }
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search projects in Library...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("home_project_search_input"),
            )
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(folders) { folder ->
                    FilterChip(selected = selectedFolder == folder, onClick = { selectedFolder = folder }, label = { Text(folder) })
                }
            }
        }

        items(filtered, key = { it.id }) { proj ->
            KairoSectionCard(
                modifier = Modifier.clickable { onOpenProject(proj.id, proj.isAmvProject) },
                title = proj.title,
                subtitle = "${formatTimecode(proj.durationMs, proj.targetFps)} • ${proj.clipCount} clips • ${proj.folderName}",
                trailing = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { renameTarget = proj }) { Icon(Icons.Rounded.Edit, contentDescription = "Rename") }
                        IconButton(onClick = { onDuplicateProject(proj.id) }) { Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplicate") }
                        IconButton(onClick = { onDeleteProject(proj.id) }) { Icon(Icons.Rounded.Delete, contentDescription = "Delete") }
                    }
                },
            ) {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Default", "AMV", "Client", "Drafts").forEach { fTag ->
                        FilterChip(selected = proj.folderName == fTag, onClick = { onMoveProjectFolder(proj.id, fTag) }, label = { Text(fTag) })
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateProjectQuickDialog(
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
            text = { OutlinedTextField(value = nextTitle, onValueChange = { nextTitle = it }, singleLine = true, modifier = Modifier.fillMaxWidth()) },
            confirmButton = {
                Button(onClick = {
                    if (nextTitle.isNotBlank()) onRenameProject(target.id, nextTitle)
                    renameTarget = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { renameTarget = null }) { Text("Cancel") } },
        )
    }
}

@Composable
fun MeHubScreen(
    displayName: String?,
    email: String?,
    projectCount: Int,
    pluginCount: Int,
    updaterState: UpdaterUiState,
    onOpenProfile: () -> Unit,
    onOpenCommunity: () -> Unit,
    onOpenTeams: () -> Unit,
    onOpenPlugins: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenWhatsNew: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val kairoColors = LocalKairoColors.current
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Surface(
                onClick = onOpenProfile,
                shape = RoundedCornerShape(18.dp),
                color = kairoColors.homeCyanTile,
                modifier = Modifier.fillMaxWidth().testTag("me_profile_card"),
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Person, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = displayName ?: "Kairo Creator",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = email ?: "Tap to sign in with Google for Cloud Sync & Community",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null)
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KairoMetricBadge("$projectCount Projects", accent = MaterialTheme.colorScheme.secondary, icon = Icons.Rounded.FolderOpen)
                KairoMetricBadge("50 Shaders", accent = kairoColors.purpleGlow, icon = Icons.Rounded.AutoAwesome)
                KairoMetricBadge("$pluginCount Plugins", accent = kairoColors.kairoCyanDeep, icon = Icons.Rounded.Extension)
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Column {
                    MeHubRow("Community Showcase", "Edits, AMVs, shader recipes & weekly challenges", Icons.Rounded.Public, onOpenCommunity)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    MeHubRow("Creator Teams", "Shared project sync & team reviews", Icons.Rounded.Groups, onOpenTeams)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    MeHubRow("Sandboxed Plugin Hub", "Install & verify OpenGL ES / DSP manifests", Icons.Rounded.Extension, onOpenPlugins)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    MeHubRow("Notifications & Alerts", "Export alerts, comments & team updates", Icons.Rounded.Notifications, onOpenNotifications)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    MeHubRow("What's New", "Release history & workstation changelog", Icons.Rounded.AutoAwesome, onOpenWhatsNew)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    MeHubRow(
                        "Settings & GitHub APK Updater",
                        "v${updaterState.installedVersion} • ${if (updaterState.releases.isNotEmpty()) "${updaterState.releases.size} release(s)" else "CI Auto-Build"}",
                        Icons.Rounded.Settings,
                        onOpenSettings,
                    )
                }
            }
        }
    }
}

@Composable
private fun MeHubRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onBackground, modifier = Modifier.size(22.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
