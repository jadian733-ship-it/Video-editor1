package com.example.ui.screens

import android.content.Intent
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.AspectRatio
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ClosedCaption
import androidx.compose.material.icons.outlined.ContentCut
import androidx.compose.material.icons.outlined.FilterTiltShift
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Title
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CallSplit
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FaceRetouchingNatural
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.example.BuildConfig
import com.example.core.model.ExportCodec
import com.example.core.model.ExportResolution
import com.example.core.model.ExportSettings
import com.example.core.model.RenderDoctorReport
import com.example.core.model.RenderDoctorSeverity
import com.example.core.model.StudioWorkspace
import com.example.core.model.TimelineProjectDocument
import com.example.core.model.WorkspaceDensityMode
import com.example.data.local.ExportJobEntity
import com.example.ui.components.KairoMetricBadge
import com.example.ui.theme.LocalKairoColors
import java.io.File

enum class CapCutToolCategory(val label: String) {
    ROOT("Root"),
    EDIT("Edit"),
    AUDIO("Audio"),
    TEXT("Text"),
    EFFECTS("Effects"),
    OVERLAY("Overlay"),
    AMV("AMV Beat"),
}

private data class CapCutRailAction(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val enabled: Boolean = true,
    val highlighted: Boolean = false,
    val onClick: () -> Unit,
)

@Composable
fun CapCutTopEditorBar(
    resolutionLabel: String,
    aiUhdEnabled: Boolean,
    doctorReport: RenderDoctorReport,
    densityMode: WorkspaceDensityMode = WorkspaceDensityMode.STANDARD,
    onSetDensityMode: (WorkspaceDensityMode) -> Unit = {},
    onCloseClick: () -> Unit,
    onSearchClick: () -> Unit,
    onHistoryClick: () -> Unit,
    onDoctorClick: () -> Unit,
    onTutorialsClick: () -> Unit = {},
    onResolutionPillClick: () -> Unit,
    onExportButtonClick: () -> Unit,
) {
    val kairoColors = LocalKairoColors.current
    val issueCount = doctorReport.issues.size
    val hasCritical = doctorReport.issues.any { it.severity == RenderDoctorSeverity.CRITICAL }
    var modeMenuOpen by remember { mutableStateOf(false) }
    var moreMenuOpen by remember { mutableStateOf(false) }

    val modeTint = when (densityMode) {
        WorkspaceDensityMode.BEGINNER -> Color(0xFF34D399)
        WorkspaceDensityMode.STANDARD -> Color.White
        WorkspaceDensityMode.EXPERT -> kairoColors.kairoCyan
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(kairoColors.editorBg)
            .padding(horizontal = 4.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Left: CapCut X Close + Mode Switcher Pill (Easy / Normal / Advanced)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            IconButton(
                onClick = onCloseClick,
                modifier = Modifier.minimumInteractiveComponentSize().testTag("studio_back_button"),
            ) {
                Icon(Icons.Rounded.Close, contentDescription = "Close editor", tint = Color.White, modifier = Modifier.size(22.dp))
            }

            Box {
                Surface(
                    onClick = { modeMenuOpen = true },
                    shape = RoundedCornerShape(8.dp),
                    color = if (densityMode == WorkspaceDensityMode.EXPERT) kairoColors.kairoCyan.copy(alpha = 0.16f) else kairoColors.editorPill,
                    border = if (densityMode != WorkspaceDensityMode.STANDARD) BorderStroke(1.dp, modeTint.copy(alpha = 0.55f)) else null,
                    modifier = Modifier.height(32.dp).testTag("studio_editing_mode_pill"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = densityMode.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = modeTint,
                        )
                        Icon(
                            Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "Switch editing mode",
                            tint = modeTint,
                            modifier = Modifier.size(15.dp),
                        )
                    }
                }
                DropdownMenu(
                    expanded = modeMenuOpen,
                    onDismissRequest = { modeMenuOpen = false },
                ) {
                    WorkspaceDensityMode.entries.forEach { mode ->
                        val selected = mode == densityMode
                        DropdownMenuItem(
                            text = {
                                Column {
                                    Text(
                                        text = "${mode.label} Mode",
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) kairoColors.kairoCyan else MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = mode.description,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            },
                            trailingIcon = if (selected) {
                                { Icon(Icons.Rounded.Check, contentDescription = null, tint = kairoColors.kairoCyan, modifier = Modifier.size(16.dp)) }
                            } else null,
                            onClick = {
                                modeMenuOpen = false
                                onSetDensityMode(mode)
                            },
                            modifier = Modifier.testTag("mode_menu_item_${mode.name}"),
                        )
                    }
                }
            }
        }

        // Right: Overflow (Search / History / Doctor), 1080P ▾, Cyan Export CTA
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(end = 6.dp),
        ) {
            Box {
                IconButton(
                    onClick = { moreMenuOpen = true },
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("studio_top_more_button"),
                ) {
                    Box {
                        Icon(Icons.Rounded.MoreHoriz, contentDescription = "More tools", tint = Color(0xFFD1D5DB), modifier = Modifier.size(20.dp))
                        if (issueCount > 0) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(if (hasCritical) kairoColors.error else kairoColors.warning),
                            )
                        }
                    }
                }
                DropdownMenu(
                    expanded = moreMenuOpen,
                    onDismissRequest = { moreMenuOpen = false },
                ) {
                    DropdownMenuItem(
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        text = { Text("Quick Command Search") },
                        onClick = { moreMenuOpen = false; onSearchClick() },
                        modifier = Modifier.testTag("studio_command_palette_button"),
                    )
                    if (densityMode != WorkspaceDensityMode.BEGINNER) {
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Rounded.History, contentDescription = null) },
                            text = { Text("History & Checkpoints") },
                            onClick = { moreMenuOpen = false; onHistoryClick() },
                            modifier = Modifier.testTag("studio_restore_points_button"),
                        )
                    }
                    DropdownMenuItem(
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.HealthAndSafety,
                                contentDescription = null,
                                tint = when {
                                    hasCritical -> kairoColors.error
                                    issueCount > 0 -> kairoColors.warning
                                    else -> kairoColors.kairoCyan
                                },
                            )
                        },
                        text = { Text("Render Doctor (${doctorReport.scorePercent}%)") },
                        onClick = { moreMenuOpen = false; onDoctorClick() },
                        modifier = Modifier.testTag("studio_diagnostics_button"),
                    )
                    DropdownMenuItem(
                        leadingIcon = { Icon(Icons.Rounded.School, contentDescription = null, tint = kairoColors.kairoCyan) },
                        text = { Text("Video Tutorials & Guide") },
                        onClick = { moreMenuOpen = false; onTutorialsClick() },
                        modifier = Modifier.testTag("studio_video_tutorials_menu_item"),
                    )
                }
            }

            Surface(
                onClick = onResolutionPillClick,
                shape = RoundedCornerShape(8.dp),
                color = kairoColors.editorPill,
                modifier = Modifier.height(34.dp).testTag("studio_resolution_pill"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = if (aiUhdEnabled) "AI UHD" else resolutionLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                    )
                    Icon(
                        Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(15.dp),
                    )
                }
            }

            Surface(
                onClick = onExportButtonClick,
                shape = RoundedCornerShape(8.dp),
                color = kairoColors.kairoCyan,
                modifier = Modifier.height(34.dp).testTag("studio_export_cta_button"),
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 13.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Export",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF07090C),
                    )
                }
            }
        }
    }
}

@Composable
fun CapCutContextBottomToolbar(
    activeCategory: CapCutToolCategory,
    hasSelection: Boolean,
    effectsBypassed: Boolean,
    densityMode: WorkspaceDensityMode = WorkspaceDensityMode.STANDARD,
    onCategoryChange: (CapCutToolCategory) -> Unit,
    onOpenWorkspace: (StudioWorkspace) -> Unit,
    onSplit: () -> Unit,
    onBladeAll: () -> Unit = {},
    onCloseGaps: () -> Unit = {},
    onDelete: () -> Unit,
    onDuplicate: () -> Unit,
    onFreezeFrame: () -> Unit,
    onToggleReverse: () -> Unit,
    onDetachAudio: () -> Unit,
    onReplaceMedia: () -> Unit,
    onImportVisual: () -> Unit,
    onImportAudio: () -> Unit,
    onAddTextClick: () -> Unit,
    onAddCaptionsClick: () -> Unit,
    onAddAdjustmentLayer: () -> Unit,
    onToggleEffectsBypass: () -> Unit,
    onOpenSfxSynth: () -> Unit,
    onOpenVoiceover: () -> Unit,
    onAutoBeatSync: () -> Unit,
    onPinBeat: () -> Unit,
    onOpenBeatHighlight: () -> Unit = {},
    onOpenVoiceFx: () -> Unit = {},
    onOpenRetouchEnhance: () -> Unit = {},
    onOpenCanvasRatio: () -> Unit = {},
    onOpenCoverMaker: () -> Unit = {},
    onOpenTeleprompter: () -> Unit = {},
    onOpenMaskCutout: () -> Unit = {},
    onOpenAiDirector: () -> Unit = {},
    onOpenEffectsLibrary: () -> Unit = {},
) {
    val kairoColors = LocalKairoColors.current

    val rootActions = remember(hasSelection, densityMode) {
        when (densityMode) {
            WorkspaceDensityMode.BEGINNER -> listOf(
                CapCutRailAction("edit", "Edit", Icons.Outlined.ContentCut) { onCategoryChange(CapCutToolCategory.EDIT) },
                CapCutRailAction("ai_magic", "AI Magic", Icons.Outlined.AutoAwesome, highlighted = true) { onOpenAiDirector() },
                CapCutRailAction("audio", "Audio", Icons.Outlined.MusicNote) { onCategoryChange(CapCutToolCategory.AUDIO) },
                CapCutRailAction("text", "Text", Icons.Outlined.Title) { onCategoryChange(CapCutToolCategory.TEXT) },
                CapCutRailAction("effects", "Effects", Icons.Outlined.AutoAwesome) { onOpenEffectsLibrary() },
                CapCutRailAction("captions", "Captions", Icons.Outlined.ClosedCaption) { onAddCaptionsClick() },
                CapCutRailAction("filters", "Filters", Icons.Outlined.FilterTiltShift) { onOpenWorkspace(StudioWorkspace.COLOUR) },
                CapCutRailAction("canvas", "Ratio", Icons.Outlined.AspectRatio) { onOpenCanvasRatio() },
            )
            WorkspaceDensityMode.STANDARD -> listOf(
                CapCutRailAction("edit", "Edit", Icons.Outlined.ContentCut) { onCategoryChange(CapCutToolCategory.EDIT) },
                CapCutRailAction("audio", "Audio", Icons.Outlined.MusicNote) { onCategoryChange(CapCutToolCategory.AUDIO) },
                CapCutRailAction("text", "Text", Icons.Outlined.Title) { onCategoryChange(CapCutToolCategory.TEXT) },
                CapCutRailAction("effects", "Effects", Icons.Outlined.AutoAwesome) { onCategoryChange(CapCutToolCategory.EFFECTS) },
                CapCutRailAction("overlay", "Overlay", Icons.Outlined.Layers) { onImportVisual() },
                CapCutRailAction("captions", "Captions", Icons.Outlined.ClosedCaption) { onAddCaptionsClick() },
                CapCutRailAction("filters", "Filters", Icons.Outlined.FilterTiltShift) { onOpenWorkspace(StudioWorkspace.COLOUR) },
                CapCutRailAction("adjust", "Adjust", Icons.Outlined.Tune) { onOpenWorkspace(StudioWorkspace.COLOUR) },
                CapCutRailAction("canvas", "Ratio", Icons.Outlined.AspectRatio) { onOpenCanvasRatio() },
                CapCutRailAction("ai_magic", "AI", Icons.Outlined.AutoAwesome, highlighted = true) { onOpenAiDirector() },
            )
            WorkspaceDensityMode.EXPERT -> listOf(
                CapCutRailAction("edit", "Edit", Icons.Outlined.ContentCut) { onCategoryChange(CapCutToolCategory.EDIT) },
                CapCutRailAction("audio", "Audio", Icons.Outlined.MusicNote) { onCategoryChange(CapCutToolCategory.AUDIO) },
                CapCutRailAction("text", "Text", Icons.Outlined.Title) { onCategoryChange(CapCutToolCategory.TEXT) },
                CapCutRailAction("effects", "Effects", Icons.Outlined.AutoAwesome) { onCategoryChange(CapCutToolCategory.EFFECTS) },
                CapCutRailAction("overlay", "Overlay", Icons.Outlined.Layers) { onOpenWorkspace(StudioWorkspace.COMPOSITION) },
                CapCutRailAction("motion", "Curves", Icons.Rounded.Timeline, highlighted = true) { onOpenWorkspace(StudioWorkspace.MOTION) },
                CapCutRailAction("adjust", "Adjust", Icons.Outlined.Tune) { onOpenWorkspace(StudioWorkspace.COLOUR) },
                CapCutRailAction("canvas", "Ratio", Icons.Outlined.AspectRatio) { onOpenCanvasRatio() },
                CapCutRailAction("amv", "AMV Beat", Icons.Rounded.Bolt) { onCategoryChange(CapCutToolCategory.AMV) },
                CapCutRailAction("ai_magic", "AI", Icons.Outlined.AutoAwesome, highlighted = true) { onOpenAiDirector() },
            )
        }
    }

    val subActions = remember(activeCategory, hasSelection, effectsBypassed, densityMode) {
        when (activeCategory) {
            CapCutToolCategory.EDIT -> when (densityMode) {
                WorkspaceDensityMode.BEGINNER -> listOf(
                    CapCutRailAction("split", "Split", Icons.Rounded.CallSplit, enabled = hasSelection) { onSplit() },
                    CapCutRailAction("speed", "Speed", Icons.Rounded.Speed, enabled = hasSelection) { onOpenWorkspace(StudioWorkspace.MOTION) },
                    CapCutRailAction("volume", "Volume", Icons.AutoMirrored.Rounded.VolumeUp, enabled = hasSelection) { onOpenVoiceFx() },
                    CapCutRailAction("retouch", "Retouch", Icons.Rounded.FaceRetouchingNatural, enabled = hasSelection) { onOpenRetouchEnhance() },
                    CapCutRailAction("replace", "Replace", Icons.Rounded.SwapHoriz, enabled = hasSelection) { onReplaceMedia() },
                    CapCutRailAction("dup", "Duplicate", Icons.Rounded.ContentCopy, enabled = hasSelection) { onDuplicate() },
                    CapCutRailAction("delete", "Delete", Icons.Rounded.DeleteOutline, enabled = hasSelection) { onDelete() },
                )
                WorkspaceDensityMode.STANDARD -> listOf(
                    CapCutRailAction("split", "Split", Icons.Rounded.CallSplit, enabled = hasSelection) { onSplit() },
                    CapCutRailAction("speed", "Speed", Icons.Rounded.Speed, enabled = hasSelection) { onOpenWorkspace(StudioWorkspace.MOTION) },
                    CapCutRailAction("anim", "Animation", Icons.Rounded.Animation, enabled = hasSelection) { onOpenWorkspace(StudioWorkspace.MOTION) },
                    CapCutRailAction("style", "Effects", Icons.Outlined.AutoAwesome, enabled = hasSelection) { onOpenEffectsLibrary() },
                    CapCutRailAction("volume", "Volume", Icons.AutoMirrored.Rounded.VolumeUp, enabled = hasSelection) { onOpenVoiceFx() },
                    CapCutRailAction("retouch", "Retouch", Icons.Rounded.FaceRetouchingNatural, enabled = hasSelection) { onOpenRetouchEnhance() },
                    CapCutRailAction("mask", "Mask", Icons.Rounded.Layers, enabled = hasSelection) { onOpenMaskCutout() },
                    CapCutRailAction("extract", "Extract", Icons.Rounded.LinkOff, enabled = hasSelection) { onDetachAudio() },
                    CapCutRailAction("reverse", "Reverse", Icons.Rounded.Replay, enabled = hasSelection) { onToggleReverse() },
                    CapCutRailAction("freeze", "Freeze", Icons.Rounded.AcUnit, enabled = hasSelection) { onFreezeFrame() },
                    CapCutRailAction("replace", "Replace", Icons.Rounded.SwapHoriz, enabled = hasSelection) { onReplaceMedia() },
                    CapCutRailAction("dup", "Duplicate", Icons.Rounded.ContentCopy, enabled = hasSelection) { onDuplicate() },
                    CapCutRailAction("delete", "Delete", Icons.Rounded.DeleteOutline, enabled = hasSelection) { onDelete() },
                    CapCutRailAction("all_edit", "More", Icons.Rounded.Tune) { onOpenWorkspace(StudioWorkspace.EDIT) },
                )
                WorkspaceDensityMode.EXPERT -> listOf(
                    CapCutRailAction("split", "Split", Icons.Rounded.CallSplit, enabled = hasSelection) { onSplit() },
                    CapCutRailAction("blade_all", "Blade All", Icons.Rounded.ContentCut, highlighted = true) { onBladeAll() },
                    CapCutRailAction("speed", "Velocity", Icons.Rounded.Speed, enabled = hasSelection) { onOpenWorkspace(StudioWorkspace.MOTION) },
                    CapCutRailAction("keyframes", "Keyframes", Icons.Rounded.Timeline, enabled = hasSelection) { onOpenWorkspace(StudioWorkspace.MOTION) },
                    CapCutRailAction("style", "Effects", Icons.Outlined.AutoAwesome, enabled = hasSelection) { onOpenEffectsLibrary() },
                    CapCutRailAction("mask", "Mask", Icons.Rounded.Layers, enabled = hasSelection) { onOpenMaskCutout() },
                    CapCutRailAction("volume", "Volume", Icons.AutoMirrored.Rounded.VolumeUp, enabled = hasSelection) { onOpenVoiceFx() },
                    CapCutRailAction("extract", "Extract", Icons.Rounded.LinkOff, enabled = hasSelection) { onDetachAudio() },
                    CapCutRailAction("reverse", "Reverse", Icons.Rounded.Replay, enabled = hasSelection) { onToggleReverse() },
                    CapCutRailAction("freeze", "Freeze", Icons.Rounded.AcUnit, enabled = hasSelection) { onFreezeFrame() },
                    CapCutRailAction("close_gaps", "Close Gaps", Icons.Rounded.CompareArrows) { onCloseGaps() },
                    CapCutRailAction("dup", "Duplicate", Icons.Rounded.ContentCopy, enabled = hasSelection) { onDuplicate() },
                    CapCutRailAction("delete", "Delete", Icons.Rounded.DeleteOutline, enabled = hasSelection) { onDelete() },
                    CapCutRailAction("all_edit", "Inspector", Icons.Rounded.Tune, highlighted = true) { onOpenWorkspace(StudioWorkspace.EDIT) },
                )
            }

            CapCutToolCategory.AUDIO -> listOfNotNull(
                CapCutRailAction("sounds", "Sounds", Icons.Rounded.MusicNote) { onImportAudio() },
                CapCutRailAction("beats_highlight", "Beats", Icons.Rounded.Bolt, highlighted = true) { onOpenBeatHighlight() },
                CapCutRailAction("voice_fx", "Voice FX", Icons.Rounded.RecordVoiceOver) { onOpenVoiceFx() },
                if (densityMode != WorkspaceDensityMode.BEGINNER) CapCutRailAction("record", "Record", Icons.Rounded.Mic) { onOpenTeleprompter() } else null,
                if (densityMode != WorkspaceDensityMode.BEGINNER) CapCutRailAction("sfx", "Sound FX", Icons.Rounded.GraphicEq) { onOpenSfxSynth() } else null,
                if (densityMode == WorkspaceDensityMode.EXPERT) CapCutRailAction("eq", "5-Band EQ", Icons.Rounded.Tune, highlighted = true) { onOpenWorkspace(StudioWorkspace.AUDIO) } else CapCutRailAction("eq", "Volume", Icons.Rounded.Tune) { onOpenWorkspace(StudioWorkspace.AUDIO) },
                if (hasSelection) CapCutRailAction("delete", "Delete", Icons.Rounded.DeleteOutline) { onDelete() } else null,
            )

            CapCutToolCategory.TEXT -> listOfNotNull(
                CapCutRailAction("add_text", "Add text", Icons.Outlined.Title) { onAddTextClick() },
                CapCutRailAction("captions", "Captions", Icons.Outlined.ClosedCaption) { onAddCaptionsClick() },
                if (densityMode != WorkspaceDensityMode.BEGINNER) CapCutRailAction("teleprompter", "Prompt", Icons.Rounded.Mic) { onOpenTeleprompter() } else null,
                CapCutRailAction("text_fx", "Style", Icons.Rounded.Palette) { onOpenWorkspace(StudioWorkspace.EDIT) },
                if (hasSelection) CapCutRailAction("delete", "Delete", Icons.Rounded.DeleteOutline) { onDelete() } else null,
            )

            CapCutToolCategory.EFFECTS -> listOfNotNull(
                CapCutRailAction("video_fx", "Effects", Icons.Outlined.AutoAwesome, highlighted = true) { onOpenEffectsLibrary() },
                CapCutRailAction("retouch_fx", "Retouch", Icons.Rounded.AutoFixHigh) { onOpenRetouchEnhance() },
                if (densityMode != WorkspaceDensityMode.BEGINNER) CapCutRailAction("adj_layer", "Adj layer", Icons.Rounded.Layers) { onAddAdjustmentLayer() } else null,
                CapCutRailAction("trans", "Transition", Icons.Rounded.CompareArrows, enabled = hasSelection) { onOpenWorkspace(StudioWorkspace.EFFECTS) },
                CapCutRailAction("fx_inspector", "FX Stack", Icons.Rounded.Tune) { onOpenWorkspace(StudioWorkspace.EFFECTS) },
                if (densityMode == WorkspaceDensityMode.EXPERT) CapCutRailAction("bypass", if (effectsBypassed) "Enable FX" else "Bypass FX", Icons.Rounded.Tune, highlighted = effectsBypassed) { onToggleEffectsBypass() } else null,
            )

            CapCutToolCategory.AMV -> listOf(
                CapCutRailAction("ai_viral", "AI Viral", Icons.Outlined.AutoAwesome, highlighted = true) { onOpenAiDirector() },
                CapCutRailAction("beats_deck", "Beats", Icons.Rounded.Bolt, highlighted = true) { onOpenBeatHighlight() },
                CapCutRailAction("pin_beat", "Pin beat", Icons.Rounded.Bolt) { onPinBeat() },
                CapCutRailAction("beat_sync", "Auto-Cut", Icons.Rounded.GraphicEq) { onAutoBeatSync() },
                CapCutRailAction("velocity", "Velocity", Icons.Rounded.Speed) { onOpenWorkspace(StudioWorkspace.MOTION) },
                CapCutRailAction("anime_fx", "Effects", Icons.Outlined.AutoAwesome) { onOpenEffectsLibrary() },
            )

            else -> rootActions
        }
    }

    Surface(
        color = kairoColors.editorBg,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)) {
            HorizontalDivider(thickness = 1.dp, color = kairoColors.editorBorder.copy(alpha = 0.55f))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (activeCategory != CapCutToolCategory.ROOT) {
                    Box(
                        modifier = Modifier
                            .width(44.dp)
                            .height(52.dp)
                            .clickable { onCategoryChange(CapCutToolCategory.ROOT) }
                            .testTag("toolbar_back_button"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = "Back to root tools",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(26.dp)
                            .background(kairoColors.editorBorder),
                    )
                }

                val list = if (activeCategory == CapCutToolCategory.ROOT) rootActions else subActions
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    list.forEach { action ->
                        val tint = when {
                            !action.enabled -> Color(0xFF52545C)
                            action.highlighted -> kairoColors.kairoCyan
                            else -> Color(0xFFF3F4F6)
                        }
                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(enabled = action.enabled) { action.onClick() }
                                .padding(horizontal = 11.dp, vertical = 6.dp)
                                .testTag("capcut_tool_${action.id}"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = action.icon,
                                contentDescription = action.label,
                                tint = tint,
                                modifier = Modifier.size(21.dp),
                            )
                            Text(
                                text = action.label,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = tint,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CapCutExportBottomSheet(
    document: TimelineProjectDocument,
    settings: ExportSettings,
    exportJobs: List<ExportJobEntity>,
    renderDoctorReport: RenderDoctorReport?,
    aiUhdEnabled: Boolean,
    viralOutroEnabled: Boolean = false,
    onToggleViralOutro: (Boolean) -> Unit = {},
    onToggleAiUhd: (Boolean) -> Unit,
    onUpdateSettings: (ExportSettings) -> Unit,
    onStartExport: () -> Unit,
    onCancelExport: (String) -> Unit,
    onRunRenderDoctorFix: (String) -> Unit,
    onShowRenderDoctorDetails: () -> Unit,
    onToggleExampleCompare: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val kairoColors = LocalKairoColors.current
    var watermarkEnabled by remember { mutableStateOf(false) }

    val estMb = renderDoctorReport?.estimatedSizeMb
        ?: (((document.totalDurationMs / 1000.0) * settings.bitrateMbps) / 8.0).toLong().coerceAtLeast(2L)

    val activeOrLatestJob = exportJobs.firstOrNull { it.status == "RUNNING" || it.status == "QUEUED" }
        ?: exportJobs.firstOrNull()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = kairoColors.editorSurface,
        dragHandle = null,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            // Top Row: video | GIF tabs on left, AI UHD ▾ + Cyan Export button on right
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.Top) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clickable { onUpdateSettings(settings.copy(outputFormat = "MP4")) }
                            .testTag("export_tab_video"),
                    ) {
                        Text(
                            text = "video",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (settings.outputFormat != "GIF") Color.White else Color(0xFF7D808A),
                        )
                        if (settings.outputFormat != "GIF") {
                            Spacer(Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .width(28.dp)
                                    .height(2.5.dp)
                                    .background(kairoColors.kairoCyan, RoundedCornerShape(2.dp)),
                            )
                        }
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clickable { onUpdateSettings(settings.copy(outputFormat = "GIF", resolution = ExportResolution.SD_480, fps = 24)) }
                            .testTag("export_tab_gif"),
                    ) {
                        Text(
                            text = "GIF",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (settings.outputFormat == "GIF") Color.White else Color(0xFF7D808A),
                        )
                        if (settings.outputFormat == "GIF") {
                            Spacer(Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .width(22.dp)
                                    .height(2.5.dp)
                                    .background(kairoColors.kairoCyan, RoundedCornerShape(2.dp)),
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(8.dp),
                        color = kairoColors.editorPill,
                        modifier = Modifier.height(34.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = if (aiUhdEnabled) "AI UHD" else settings.resolution.label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                            )
                            Text("▴", color = Color.White, fontSize = 11.sp)
                        }
                    }

                    Surface(
                        onClick = onStartExport,
                        shape = RoundedCornerShape(8.dp),
                        color = kairoColors.kairoCyan,
                        modifier = Modifier.height(34.dp).testTag("start_export_button"),
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "Export",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF07090C),
                            )
                        }
                    }
                }
            }

            // Row 1: AI ultra HD + Switch (Free unlocked workstation)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "AI ultra HD",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Make your video clearer and smoother with AI enhancement and frame interpolation.",
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, lineHeight = 14.sp),
                            color = Color(0xFF8E929B),
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier.clickable { onToggleExampleCompare() },
                        ) {
                            Text(" | ", color = Color(0xFF4B4E57), fontSize = 11.sp)
                            Icon(Icons.Rounded.PlayCircleOutline, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
                            Text("Example", style = MaterialTheme.typography.labelSmall, color = Color.White)
                        }
                    }
                }

                Switch(
                    checked = aiUhdEnabled,
                    onCheckedChange = { enabled ->
                        onToggleAiUhd(enabled)
                        if (enabled) {
                            onUpdateSettings(
                                settings.copy(
                                    resolution = ExportResolution.UHD_4K,
                                    fps = 60,
                                    codec = ExportCodec.HEVC,
                                    bitrateMbps = 32f,
                                ),
                            )
                        }
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = kairoColors.kairoCyan,
                        uncheckedThumbColor = Color.White,
                        uncheckedTrackColor = Color(0xFF34363F),
                    ),
                )
            }

            // Row 2: Resolution Stepped Slider (480p, 720p, 1080p, 4K)
            val resOptions = ExportResolution.entries
            val resIndex = resOptions.indexOf(settings.resolution).coerceAtLeast(0)
            val resHint = when (settings.resolution) {
                ExportResolution.SD_480 -> "Standard definition - uses less space"
                ExportResolution.HD_720 -> "High definition - balanced for sharing"
                ExportResolution.FHD_1080 -> "Full HD - crisp mobile & web standard"
                ExportResolution.UHD_4K -> "Ultra HD 4K - studio HEVC master"
            }
            CapCutDiscreteSliderSection(
                title = "Resolution",
                showHelpIcon = true,
                rightHint = resHint,
                labels = resOptions.map { it.label },
                selectedIndex = resIndex,
                onSelectIndex = { idx ->
                    val nextRes = resOptions[idx]
                    onUpdateSettings(
                        settings.copy(
                            resolution = nextRes,
                            codec = if (nextRes == ExportResolution.UHD_4K) ExportCodec.HEVC else ExportCodec.H264,
                        ),
                    )
                },
            )

            // Row 3: Frame rate Stepped Slider (24, 25, 30, 50, 60)
            val fpsSteps = listOf(24, 25, 30, 50, 60)
            val fpsIndex = fpsSteps.indexOfFirst { it >= settings.fps }.let { if (it == -1) fpsSteps.lastIndex else it }
            CapCutDiscreteSliderSection(
                title = "Frame rate",
                showHelpIcon = false,
                rightHint = if (settings.fps >= 50) "Smoother playback" else "Standard motion cadence",
                labels = fpsSteps.map { it.toString() },
                selectedIndex = fpsIndex,
                onSelectIndex = { idx ->
                    onUpdateSettings(settings.copy(fps = fpsSteps[idx]))
                },
            )

            // Row 4: Bitrate (Mbps) Stepped Slider (5, 10, 20, 50, 100)
            val bitrateSteps = listOf(5f, 10f, 20f, 50f, 100f)
            val bitrateIndex = bitrateSteps.indices.minByOrNull { kotlin.math.abs(bitrateSteps[it] - settings.bitrateMbps) } ?: 1
            CapCutDiscreteSliderSection(
                title = "Bitrate (Mbps)",
                showHelpIcon = false,
                rightHint = "Recommended for this video (10)",
                labels = bitrateSteps.map { it.toInt().toString() },
                selectedIndex = bitrateIndex,
                onSelectIndex = { idx ->
                    onUpdateSettings(settings.copy(bitrateMbps = bitrateSteps[idx]))
                },
            )

            // Row 5: Watermark & Viral End-Card
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { watermarkEnabled = !watermarkEnabled }
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Watermark", style = MaterialTheme.typography.titleSmall, color = Color.White)
                Text(
                    text = if (watermarkEnabled) "Kairo Badge >" else "None >",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (watermarkEnabled) kairoColors.kairoCyan else Color(0xFF7D808A),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                    Text("'Edited with KAIRO' Viral Card", style = MaterialTheme.typography.titleSmall, color = Color.White)
                    Text(
                        "Optional organic end-slate to help your remix code spread",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                        color = Color(0xFF8E929B),
                    )
                }
                Switch(
                    checked = viralOutroEnabled,
                    onCheckedChange = onToggleViralOutro,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = kairoColors.kairoCyan,
                        uncheckedThumbColor = Color.White,
                        uncheckedTrackColor = Color(0xFF34363F),
                    ),
                    modifier = Modifier.testTag("export_viral_outro_switch"),
                )
            }

            // Render Doctor warning banner if issues exist
            if (renderDoctorReport != null && renderDoctorReport.issues.isNotEmpty()) {
                val hasCrit = renderDoctorReport.issues.any { it.severity == RenderDoctorSeverity.CRITICAL }
                val accent = if (hasCrit) kairoColors.error else kairoColors.warning
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(accent.copy(alpha = 0.14f))
                        .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                        .clickable { onShowRenderDoctorDetails() }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Render Doctor (${renderDoctorReport.scorePercent}%): ${renderDoctorReport.issues.first().title}",
                        style = MaterialTheme.typography.labelMedium,
                        color = accent,
                        modifier = Modifier.weight(1f),
                    )
                    renderDoctorReport.issues.first().actionKey?.let { key ->
                        TextButton(onClick = { onRunRenderDoctorFix(key) }) {
                            Text("Fix", color = kairoColors.kairoCyan)
                        }
                    }
                }
            }

            // Live Export Progress or Share Completed MP4
            if (activeOrLatestJob != null && (activeOrLatestJob.status == "RUNNING" || activeOrLatestJob.status == "QUEUED" || activeOrLatestJob.status == "COMPLETED")) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(kairoColors.editorPill)
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (activeOrLatestJob.status == "COMPLETED") {
                                "Saved ${activeOrLatestJob.resolutionLabel} MP4"
                            } else {
                                "Rendering ${activeOrLatestJob.progressPercent}%..."
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                        )
                        if (activeOrLatestJob.status == "RUNNING" || activeOrLatestJob.status == "QUEUED") {
                            TextButton(onClick = { onCancelExport(activeOrLatestJob.id) }) {
                                Text("Cancel", color = kairoColors.error)
                            }
                        } else if (!activeOrLatestJob.outputUriString.isNullOrBlank()) {
                            OutlinedButton(
                                onClick = {
                                    runCatching {
                                        val uriStr = activeOrLatestJob.outputUriString!!
                                        val shareUri = if (uriStr.startsWith("content://")) {
                                            Uri.parse(uriStr)
                                        } else {
                                            val file = File(uriStr.removePrefix("file://"))
                                            FileProvider.getUriForFile(context, "${BuildConfig.APPLICATION_ID}.fileprovider", file)
                                        }
                                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "video/mp4"
                                            putExtra(Intent.EXTRA_STREAM, shareUri)
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        context.startActivity(Intent.createChooser(shareIntent, "Share ${activeOrLatestJob.projectTitle}"))
                                    }
                                },
                                border = BorderStroke(1.dp, kairoColors.kairoCyan),
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = "Share MP4", tint = kairoColors.kairoCyan, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Share", color = kairoColors.kairoCyan)
                            }
                        }
                    }
                    if (activeOrLatestJob.status == "RUNNING") {
                        LinearProgressIndicator(
                            progress = { (activeOrLatestJob.progressPercent / 100f).coerceIn(0f, 1f) },
                            color = kairoColors.kairoCyan,
                            trackColor = kairoColors.editorBorder,
                            modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)),
                        )
                    }
                }
            }

            HorizontalDivider(thickness = 1.dp, color = kairoColors.editorBorder)

            Text(
                text = "Estimated file size: $estMb MB",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF7D808A),
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
        }
    }
}

@Composable
private fun CapCutDiscreteSliderSection(
    title: String,
    showHelpIcon: Boolean,
    rightHint: String,
    labels: List<String>,
    selectedIndex: Int,
    onSelectIndex: (Int) -> Unit,
) {
    val kairoColors = LocalKairoColors.current
    val safeIndex = selectedIndex.coerceIn(0, (labels.size - 1).coerceAtLeast(0))

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = Color.White)
                if (showHelpIcon) {
                    Icon(Icons.Rounded.HelpOutline, contentDescription = null, tint = Color(0xFF7D808A), modifier = Modifier.size(14.dp))
                }
            }
            Text(
                text = rightHint,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                color = Color(0xFF7D808A),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        // Custom Stepped Cyan Track + White Circle Thumb matching CapCut Screenshot 2
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(26.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxWidth().height(20.dp).padding(horizontal = 10.dp)) {
                val stepCount = (labels.size - 1).coerceAtLeast(1)
                val stepPx = size.width / stepCount
                val centerY = size.height / 2f
                val activeEndX = safeIndex * stepPx

                // Base inactive track
                drawLine(
                    color = Color(0xFF34363F),
                    start = Offset(0f, centerY),
                    end = Offset(size.width, centerY),
                    strokeWidth = 6f,
                )
                // Active cyan track
                drawLine(
                    color = kairoColors.kairoCyan,
                    start = Offset(0f, centerY),
                    end = Offset(activeEndX, centerY),
                    strokeWidth = 6f,
                )
                // Tick notches
                for (i in 0 until labels.size) {
                    val tx = i * stepPx
                    drawLine(
                        color = if (i <= safeIndex) kairoColors.kairoCyan else Color(0xFF52545C),
                        start = Offset(tx, centerY - 7f),
                        end = Offset(tx, centerY + 7f),
                        strokeWidth = 3f,
                    )
                }
                // Crisp White Circle Thumb
                drawCircle(
                    color = Color.White,
                    radius = 15f,
                    center = Offset(activeEndX, centerY),
                )
            }

            // Invisible 48dp accessible click targets aligned over each notch
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                labels.forEachIndexed { idx, lbl ->
                    Box(
                        modifier = Modifier
                            .size(width = 48.dp, height = 36.dp)
                            .clickable { onSelectIndex(idx) }
                            .testTag("export_step_${title.lowercase().replace(" ", "_")}_$lbl"),
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            labels.forEachIndexed { idx, lbl ->
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { onSelectIndex(idx) }
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = lbl,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (idx == safeIndex) FontWeight.Bold else FontWeight.Normal,
                        color = if (idx == safeIndex) Color.White else Color(0xFF7D808A),
                    )
                }
            }
        }
    }
}
