package com.example.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.model.EffectNode
import com.example.core.model.EffectType
import com.example.core.model.KairoViralEffectsCatalog
import com.example.core.model.TimelineClip
import com.example.core.model.ViralEffectPreset
import com.example.core.model.ViralEffectTab
import com.example.data.local.UserPresetEntity
import com.example.ui.theme.LocalKairoColors
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

enum class EffectPreviewSubject(val label: String) {
    AUTO("Auto"),
    HUMAN("Person"),
    BUILDING("City"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CapCutEffectsLibrarySheet(
    selectedClip: TimelineClip?,
    activeViralEffectId: String?,
    favoriteEffectIds: Set<String>,
    soloEffectId: String?,
    onApplyViralEffect: (preset: ViralEffectPreset, asAdjustmentLayer: Boolean, stackOnExisting: Boolean) -> Unit,
    onToggleFavoriteEffect: (String) -> Unit,
    onUpdateEffectNode: (EffectNode) -> Unit,
    onRemoveEffectNode: (String) -> Unit,
    onMoveEffectNode: (String, Int) -> Unit,
    onResetEffectNode: (String) -> Unit,
    onToggleSoloEffect: (String) -> Unit,
    onToggleBypass: () -> Unit,
    onClearAllEffects: () -> Unit,
    onDismiss: () -> Unit,
) {
    val kairoColors = LocalKairoColors.current
    var sheetMode by remember { mutableIntStateOf(0) } // 0 = Library, 1 = Stack
    var searchQuery by remember { mutableStateOf("") }
    var selectedTab by remember { mutableStateOf<ViralEffectTab?>(ViralEffectTab.TRENDING) }
    var favoritesOnly by remember { mutableStateOf(false) }
    var previewSubject by remember { mutableStateOf(EffectPreviewSubject.AUTO) }
    var addAsAdjustmentLayer by remember { mutableStateOf(selectedClip == null) }
    var stackMode by remember { mutableStateOf(false) }

    val matchingEffects = remember(searchQuery, selectedTab, favoritesOnly, favoriteEffectIds) {
        KairoViralEffectsCatalog.search(
            query = searchQuery,
            tab = if (searchQuery.isNotBlank() || favoritesOnly) null else selectedTab,
            favoritesOnly = favoritesOnly,
            favoriteIds = favoriteEffectIds,
        )
    }

    val activeClipEffects = selectedClip?.effects.orEmpty()
    val primaryActiveFx = activeClipEffects.firstOrNull()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color(0xFF101116),
        dragHandle = null,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 470.dp, max = 670.dp)
                .windowInsetsPadding(WindowInsets.navigationBars),
        ) {
            // 1. CapCut Top Header: Tabs ("Video effects" | "Stack") + Apply Target + Checkmark
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    CapCutHeaderTab(
                        label = "Video effects",
                        selected = sheetMode == 0,
                        accent = kairoColors.kairoCyan,
                        modifier = Modifier.testTag("capcut_fx_tab_library"),
                        onClick = { sheetMode = 0 },
                    )
                    CapCutHeaderTab(
                        label = "Stack (${activeClipEffects.size})",
                        selected = sheetMode == 1,
                        accent = kairoColors.kairoCyan,
                        modifier = Modifier.testTag("capcut_fx_tab_stack"),
                        onClick = { sheetMode = 1 },
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        onClick = { addAsAdjustmentLayer = !addAsAdjustmentLayer },
                        shape = RoundedCornerShape(8.dp),
                        color = if (addAsAdjustmentLayer) kairoColors.kairoCyan.copy(alpha = 0.18f) else Color(0xFF1D1F27),
                        border = BorderStroke(
                            1.dp,
                            if (addAsAdjustmentLayer) kairoColors.kairoCyan else Color(0xFF2D303A),
                        ),
                        modifier = Modifier.testTag("capcut_fx_target_toggle"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                Icons.Rounded.Layers,
                                contentDescription = null,
                                tint = if (addAsAdjustmentLayer) kairoColors.kairoCyan else Color(0xFFB7BAC4),
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = if (addAsAdjustmentLayer) "FX Layer" else "On Clip",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (addAsAdjustmentLayer) kairoColors.kairoCyan else Color.White,
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("capcut_fx_done_button"),
                    ) {
                        Icon(
                            Icons.Rounded.Check,
                            contentDescription = "Apply effects and close",
                            tint = kairoColors.kairoCyan,
                        )
                    }
                }
            }

            if (sheetMode == 0) {
                // 2. CapCut Search Bar + Favorites + Stack Mode Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF1B1D24))
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            Icons.Rounded.Search,
                            contentDescription = "Search effects",
                            tint = Color(0xFF838794),
                            modifier = Modifier.size(17.dp),
                        )
                        Box(modifier = Modifier.weight(1f)) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = "Search ${KairoViralEffectsCatalog.totalCount} viral effects...",
                                    color = Color(0xFF777B88),
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                singleLine = true,
                                textStyle = TextStyle(color = Color.White, fontSize = 13.sp),
                                cursorBrush = SolidColor(kairoColors.kairoCyan),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("capcut_fx_search_input"),
                            )
                        }
                        if (searchQuery.isNotEmpty()) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = "Clear search",
                                tint = Color(0xFF9EA2AF),
                                modifier = Modifier
                                    .size(16.dp)
                                    .clickable { searchQuery = "" },
                            )
                        }
                    }

                    // Bookmark / Saved filter
                    Surface(
                        onClick = { favoritesOnly = !favoritesOnly },
                        shape = RoundedCornerShape(10.dp),
                        color = if (favoritesOnly) kairoColors.kairoCyan.copy(alpha = 0.18f) else Color(0xFF1B1D24),
                        border = BorderStroke(1.dp, if (favoritesOnly) kairoColors.kairoCyan else Color(0xFF282B34)),
                        modifier = Modifier.height(38.dp).testTag("capcut_fx_favorites_toggle"),
                    ) {
                        Box(modifier = Modifier.padding(horizontal = 10.dp), contentAlignment = Alignment.Center) {
                            Icon(
                                if (favoritesOnly) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                contentDescription = "Saved effects",
                                tint = if (favoritesOnly) kairoColors.kairoCyan else Color(0xFFD1D5DF),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }

                    // Stack / Replace toggle
                    Surface(
                        onClick = { stackMode = !stackMode },
                        shape = RoundedCornerShape(10.dp),
                        color = if (stackMode) Color(0xFF262A36) else Color(0xFF1B1D24),
                        border = BorderStroke(1.dp, if (stackMode) kairoColors.purpleGlow else Color(0xFF282B34)),
                        modifier = Modifier.height(38.dp).testTag("capcut_fx_stack_toggle"),
                    ) {
                        Box(modifier = Modifier.padding(horizontal = 10.dp), contentAlignment = Alignment.Center) {
                            Text(
                                text = if (stackMode) "+ Stack" else "Replace",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (stackMode) kairoColors.purpleGlow else Color(0xFFB7BAC4),
                            )
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                // 3. Horizontal Scrollable CapCut Category Strip
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    item {
                        CapCutCategoryTabItem(
                            label = "All (${KairoViralEffectsCatalog.totalCount})",
                            selected = selectedTab == null && !favoritesOnly,
                            accent = kairoColors.kairoCyan,
                            onClick = {
                                favoritesOnly = false
                                selectedTab = null
                            },
                        )
                    }
                    items(ViralEffectTab.entries) { tab ->
                        CapCutCategoryTabItem(
                            label = tab.label,
                            selected = selectedTab == tab && !favoritesOnly && searchQuery.isBlank(),
                            accent = kairoColors.kairoCyan,
                            modifier = Modifier.testTag("capcut_fx_cat_${tab.name}"),
                            onClick = {
                                favoritesOnly = false
                                searchQuery = ""
                                selectedTab = tab
                            },
                        )
                    }
                }

                HorizontalDivider(color = Color(0xFF20222A), thickness = 1.dp)

                // Sub-bar: showing count + Subject Switcher (Auto / Person / City) + None/Clear
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (favoritesOnly) {
                            "${matchingEffects.size} saved"
                        } else if (searchQuery.isNotBlank()) {
                            "${matchingEffects.size} matches"
                        } else {
                            "${selectedTab?.label ?: "All"} • ${matchingEffects.size} FX"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF8C909C),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        EffectSubjectPillSwitcher(
                            subject = previewSubject,
                            accent = kairoColors.kairoCyan,
                            onSelect = { previewSubject = it },
                        )
                        if (activeClipEffects.isNotEmpty()) {
                            Text(
                                text = "Clear",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFFEF4444),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable { onClearAllEffects() }
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                    .testTag("capcut_fx_clear_all"),
                            )
                        }
                    }
                }

                // 4. CapCut 4-Column Effects Grid (1,000+ viral effects rendered lazily on real human/building previews)
                if (matchingEffects.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color(0xFF555965), modifier = Modifier.size(34.dp))
                            Text(
                                text = if (favoritesOnly) "No bookmarked effects yet" else "No matching effects for \"$searchQuery\"",
                                color = Color(0xFF8C909C),
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 84.dp),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .testTag("capcut_fx_grid"),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(matchingEffects, key = { it.id }) { fx ->
                            val isSelected = activeViralEffectId == fx.id ||
                                (activeClipEffects.any { it.type == fx.primaryType } && activeViralEffectId == null && fx.id.startsWith("fx_"))
                            CapCutViralEffectGridTile(
                                effect = fx,
                                previewSubject = previewSubject,
                                isSelected = isSelected,
                                isFavorite = fx.id in favoriteEffectIds,
                                accentCyan = kairoColors.kairoCyan,
                                onClick = {
                                    onApplyViralEffect(fx, addAsAdjustmentLayer, stackMode)
                                },
                                onToggleFavorite = { onToggleFavoriteEffect(fx.id) },
                            )
                        }
                    }
                }

                // 5. Floating CapCut Adjust Dock when an effect is active on the clip
                if (primaryActiveFx != null) {
                    HorizontalDivider(color = Color(0xFF23252E), thickness = 1.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF15171F))
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Column(modifier = Modifier.width(86.dp)) {
                            Text(
                                text = primaryActiveFx.type.displayName,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${(primaryActiveFx.intensity * 100).toInt()}% • ${activeClipEffects.size} shader(s)",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = kairoColors.kairoCyan,
                                maxLines = 1,
                            )
                        }
                        Slider(
                            value = primaryActiveFx.intensity,
                            onValueChange = { nextVal ->
                                onUpdateEffectNode(primaryActiveFx.copy(intensity = nextVal))
                            },
                            valueRange = 0.05f..1f,
                            colors = SliderDefaults.colors(
                                thumbColor = Color.White,
                                activeTrackColor = kairoColors.kairoCyan,
                                inactiveTrackColor = Color(0xFF2E313D),
                            ),
                            modifier = Modifier.weight(1f),
                        )
                        Surface(
                            onClick = { sheetMode = 1 },
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFF232631),
                            modifier = Modifier.testTag("capcut_fx_open_adjust_btn"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(Icons.Rounded.Tune, contentDescription = "Adjust", tint = Color.White, modifier = Modifier.size(14.dp))
                                Text("Adjust", style = MaterialTheme.typography.labelSmall, color = Color.White)
                            }
                        }
                    }
                }
            } else {
                // Active Shader Stack Editor inside CapCut Sheet
                CapCutActiveShaderStackView(
                    selectedClip = selectedClip,
                    effects = activeClipEffects,
                    soloEffectId = soloEffectId,
                    accentCyan = kairoColors.kairoCyan,
                    onUpdateEffectNode = onUpdateEffectNode,
                    onRemoveEffectNode = onRemoveEffectNode,
                    onMoveEffectNode = onMoveEffectNode,
                    onResetEffectNode = onResetEffectNode,
                    onToggleSoloEffect = onToggleSoloEffect,
                    onToggleBypass = onToggleBypass,
                    onClearAll = onClearAllEffects,
                    onBrowseEffects = { sheetMode = 0 },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
fun CapCutStandaloneEffectsLibrary(
    presets: List<UserPresetEntity>,
    onTogglePresetFavorite: (UserPresetEntity) -> Unit,
    onCreateProjectWithViralEffect: (ViralEffectPreset) -> Unit,
    onCreateProjectWithEffect: (EffectType) -> Unit,
) {
    val kairoColors = LocalKairoColors.current
    var query by remember { mutableStateOf("") }
    var selectedTab by remember { mutableStateOf<ViralEffectTab?>(ViralEffectTab.TRENDING) }
    var favoritesOnly by remember { mutableStateOf(false) }
    var previewSubject by remember { mutableStateOf(EffectPreviewSubject.AUTO) }
    var localFavorites by remember {
        mutableStateOf(setOf("fx_diamond_zoom", "fx_r34_phonk_zoom", "fx_chrom_edge_split", "fx_manga_impact_cut"))
    }
    var selectedPreviewFx by remember { mutableStateOf<ViralEffectPreset?>(null) }

    val matchingEffects = remember(query, selectedTab, favoritesOnly, localFavorites) {
        KairoViralEffectsCatalog.search(
            query = query,
            tab = if (query.isNotBlank() || favoritesOnly) null else selectedTab,
            favoritesOnly = favoritesOnly,
            favoriteIds = localFavorites,
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0D0E12))
            .windowInsetsPadding(WindowInsets.statusBars),
    ) {
        // Header Banner
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Effects Library",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                    Text(
                        text = "${KairoViralEffectsCatalog.totalCount} Viral FX & ${EffectType.entries.size} GLSL Shaders • 100% Free",
                        style = MaterialTheme.typography.labelSmall,
                        color = kairoColors.kairoCyan,
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    EffectSubjectPillSwitcher(
                        subject = previewSubject,
                        accent = kairoColors.kairoCyan,
                        onSelect = { previewSubject = it },
                    )
                    Surface(
                        onClick = { favoritesOnly = !favoritesOnly },
                        shape = RoundedCornerShape(10.dp),
                        color = if (favoritesOnly) kairoColors.kairoCyan.copy(alpha = 0.18f) else Color(0xFF1A1C24),
                        border = BorderStroke(1.dp, if (favoritesOnly) kairoColors.kairoCyan else Color(0xFF2B2E39)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                if (favoritesOnly) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                contentDescription = null,
                                tint = if (favoritesOnly) kairoColors.kairoCyan else Color.White,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = "${localFavorites.size}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                            )
                        }
                    }
                }
            }

            // CapCut Search Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF1A1C24))
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Rounded.Search, contentDescription = null, tint = Color(0xFF838794), modifier = Modifier.size(18.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (query.isEmpty()) {
                        Text(
                            text = "Search ${KairoViralEffectsCatalog.totalCount} effects (Diamond Zoom, R34, Halation, VHS...)",
                            color = Color(0xFF7B7F8D),
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = TextStyle(color = Color.White, fontSize = 13.sp),
                        cursorBrush = SolidColor(kairoColors.kairoCyan),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("effects_catalog_search"),
                    )
                }
                if (query.isNotEmpty()) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = "Clear",
                        tint = Color(0xFF9EA2AF),
                        modifier = Modifier
                            .size(18.dp)
                            .clickable { query = "" },
                    )
                }
            }
        }

        // Category Strip
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                CapCutCategoryTabItem(
                    label = "All (${KairoViralEffectsCatalog.totalCount})",
                    selected = selectedTab == null && !favoritesOnly,
                    accent = kairoColors.kairoCyan,
                    onClick = {
                        favoritesOnly = false
                        selectedTab = null
                    },
                )
            }
            items(ViralEffectTab.entries) { tab ->
                CapCutCategoryTabItem(
                    label = tab.label,
                    selected = selectedTab == tab && !favoritesOnly && query.isBlank(),
                    accent = kairoColors.kairoCyan,
                    onClick = {
                        favoritesOnly = false
                        query = ""
                        selectedTab = tab
                    },
                )
            }
        }
        HorizontalDivider(color = Color(0xFF20222A), thickness = 1.dp)

        // Optional Saved Preset Stacks row when user has saved custom stacks
        if (presets.isNotEmpty() && query.isBlank()) {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(presets, key = { it.id }) { preset ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFF1A1C24),
                        border = BorderStroke(1.dp, Color(0xFF2B2E39)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(preset.name, style = MaterialTheme.typography.labelMedium, color = Color.White)
                            Icon(
                                Icons.Rounded.Star,
                                contentDescription = "Favorite preset",
                                tint = if (preset.favorite) kairoColors.kairoCyan else Color(0xFF6B7080),
                                modifier = Modifier
                                    .size(16.dp)
                                    .clickable { onTogglePresetFavorite(preset) },
                            )
                        }
                    }
                }
            }
        }

        // Grid of 1,090+ Viral Effects
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 86.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            items(matchingEffects, key = { it.id }) { fx ->
                CapCutViralEffectGridTile(
                    effect = fx,
                    previewSubject = previewSubject,
                    isSelected = selectedPreviewFx?.id == fx.id,
                    isFavorite = fx.id in localFavorites,
                    accentCyan = kairoColors.kairoCyan,
                    onClick = { selectedPreviewFx = fx },
                    onToggleFavorite = {
                        localFavorites = if (fx.id in localFavorites) {
                            localFavorites - fx.id
                        } else {
                            localFavorites + fx.id
                        }
                    },
                )
            }
        }

        // Bottom Try-In-Studio Bar when any effect is tapped
        selectedPreviewFx?.let { chosen ->
            Surface(
                color = Color(0xFF161820),
                border = BorderStroke(1.dp, Color(0xFF2B2E3A)),
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                        Text(chosen.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Color.White)
                        Text(
                            text = "${chosen.tab.label} • ${chosen.toEffectNodes().joinToString(" + ") { it.type.displayName }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF9EA2AF),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Button(
                        onClick = { onCreateProjectWithViralEffect(chosen) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = kairoColors.kairoCyan,
                            contentColor = Color(0xFF07090C),
                        ),
                        modifier = Modifier.testTag("try_effect_${chosen.primaryType.name}"),
                    ) {
                        Text("Use in Studio", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun CapCutHeaderTab(
    label: String,
    selected: Boolean,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 2.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) Color.White else Color(0xFF7D818D),
        )
        Spacer(Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .width(if (selected) 30.dp else 0.dp)
                .height(2.5.dp)
                .background(if (selected) accent else Color.Transparent, RoundedCornerShape(2.dp)),
        )
    }
}

@Composable
private fun CapCutCategoryTabItem(
    label: String,
    selected: Boolean,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) Color.White else Color(0xFF838794),
        )
        Spacer(Modifier.height(5.dp))
        Box(
            modifier = Modifier
                .width(if (selected) 20.dp else 0.dp)
                .height(2.dp)
                .background(if (selected) accent else Color.Transparent, RoundedCornerShape(2.dp)),
        )
    }
}

@Composable
private fun EffectSubjectPillSwitcher(
    subject: EffectPreviewSubject,
    accent: Color,
    onSelect: (EffectPreviewSubject) -> Unit,
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF1B1D24))
            .border(1.dp, Color(0xFF282B36), RoundedCornerShape(8.dp))
            .padding(2.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        EffectPreviewSubject.entries.forEach { option ->
            val selected = subject == option
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (selected) accent.copy(alpha = 0.2f) else Color.Transparent)
                    .clickable { onSelect(option) }
                    .padding(horizontal = 6.dp, vertical = 3.dp)
                    .testTag("fx_subject_${option.name}"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                if (option == EffectPreviewSubject.HUMAN) {
                    Icon(Icons.Rounded.Person, contentDescription = null, tint = if (selected) accent else Color(0xFF9EA2AF), modifier = Modifier.size(11.dp))
                } else if (option == EffectPreviewSubject.BUILDING) {
                    Icon(Icons.Rounded.Apartment, contentDescription = null, tint = if (selected) accent else Color(0xFF9EA2AF), modifier = Modifier.size(11.dp))
                }
                Text(
                    text = option.label,
                    fontSize = 10.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) accent else Color(0xFF9EA2AF),
                )
            }
        }
    }
}

@Composable
private fun CapCutViralEffectGridTile(
    effect: ViralEffectPreset,
    previewSubject: EffectPreviewSubject,
    isSelected: Boolean,
    isFavorite: Boolean,
    accentCyan: Color,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("viral_fx_tile_${effect.id}"),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF191B23))
                .border(
                    width = if (isSelected) 2.dp else 1.dp,
                    color = if (isSelected) accentCyan else Color(0xFF282B36),
                    shape = RoundedCornerShape(12.dp),
                ),
        ) {
            CapCutEffectTileArt(
                effect = effect,
                previewSubject = previewSubject,
                isSelected = isSelected,
                modifier = Modifier.fillMaxSize(),
            )

            // Tiny HOT / NEW badge (top-left)
            effect.badge?.let { badgeLabel ->
                val badgeBg = if (badgeLabel == "HOT") Color(0xFFFF4D67) else accentCyan
                val badgeFg = if (badgeLabel == "HOT") Color.White else Color(0xFF07090C)
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(4.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(badgeBg)
                        .padding(horizontal = 4.dp, vertical = 1.dp),
                ) {
                    Text(
                        text = badgeLabel,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = badgeFg,
                    )
                }
            }

            // Favorite bookmark button (top-right)
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(3.dp)
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(Color(0x66000000))
                    .clickable(onClick = onToggleFavorite),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                    contentDescription = "Save ${effect.name}",
                    tint = if (isFavorite) accentCyan else Color(0xFFD0D4DF),
                    modifier = Modifier.size(12.dp),
                )
            }

            // Sub-tag pill at bottom inside tile
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(Color(0x9907080B))
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = effect.subTag,
                    fontSize = 9.sp,
                    color = Color(0xFFE5E7EB),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Text(
            text = effect.name,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, lineHeight = 13.sp),
            color = if (isSelected) accentCyan else Color(0xFFE0E3EC),
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun chooseSampleDrawable(effect: ViralEffectPreset, subject: EffectPreviewSubject): Int {
    val useHuman = when (subject) {
        EffectPreviewSubject.HUMAN -> true
        EffectPreviewSubject.BUILDING -> false
        EffectPreviewSubject.AUTO -> when (effect.tab) {
            ViralEffectTab.BODY_BEAT, ViralEffectTab.NIGHTCLUB -> true
            ViralEffectTab.LENS, ViralEffectTab.GLITCH, ViralEffectTab.DISTORTION ->
                abs(effect.id.hashCode()) % 3 == 0
            ViralEffectTab.ANIME_AMV ->
                effect.name.contains("Hero", ignoreCase = true) ||
                    effect.name.contains("Portrait", ignoreCase = true) ||
                    abs(effect.id.hashCode()) % 2 == 0
            else -> abs(effect.id.hashCode()) % 2 == 0
        }
    }
    return if (useHuman) {
        R.drawable.img_fx_sample_human_1796931741741
    } else {
        R.drawable.img_fx_sample_building_1796931741925
    }
}

private fun buildEffectPreviewColorFilter(effect: ViralEffectPreset): ColorFilter {
    val c1 = Color(effect.accentColorHex)
    val c2 = Color(effect.secondaryColorHex)
    val m = ColorMatrix()

    when (effect.primaryType) {
        EffectType.HALFTONE_MANGA, EffectType.CROSS_HATCH, EffectType.OLD_CINEMA -> {
            m.setToSaturation(0.08f)
            val contrast = 1.32f
            val t = (1f - contrast) * 128f
            m.timesAssign(
                ColorMatrix(
                    floatArrayOf(
                        contrast, 0f, 0f, 0f, t,
                        0f, contrast, 0f, 0f, t,
                        0f, 0f, contrast, 0f, t,
                        0f, 0f, 0f, 1f, 0f,
                    ),
                ),
            )
        }
        EffectType.NEGATIVE -> {
            m.set(
                ColorMatrix(
                    floatArrayOf(
                        -1f, 0f, 0f, 0f, 255f,
                        0f, -1f, 0f, 0f, 255f,
                        0f, 0f, -1f, 0f, 255f,
                        0f, 0f, 0f, 1f, 0f,
                    ),
                ),
            )
        }
        EffectType.SUNSET_WARM -> {
            m.setToScale(1.22f, 1.03f, 0.80f, 1f)
        }
        EffectType.VHS_TAPE, EffectType.SCANLINES -> {
            m.setToSaturation(1.18f)
            m.timesAssign(ColorMatrix().apply { setToScale(1.06f, 0.96f, 1.12f, 1f) })
        }
        EffectType.THERMAL -> {
            m.set(
                ColorMatrix(
                    floatArrayOf(
                        1.45f, 0.35f, -0.35f, 0f, 22f,
                        0.15f, 0.85f, 0.15f, 0f, -12f,
                        -0.25f, 0.10f, 1.40f, 0f, 34f,
                        0f, 0f, 0f, 1f, 0f,
                    ),
                ),
            )
        }
        EffectType.CYBER_GRID, EffectType.VAPORWAVE, EffectType.RGB_SPLIT -> {
            m.setToSaturation(1.26f)
            m.timesAssign(
                ColorMatrix().apply {
                    setToScale(
                        0.88f + c1.red * 0.34f,
                        0.88f + c2.green * 0.25f,
                        0.92f + c2.blue * 0.35f,
                        1f,
                    )
                },
            )
        }
        else -> {
            val boost = if (effect.tab == ViralEffectTab.ANIME_AMV) 1.24f else 1.12f
            m.setToSaturation(boost)
            m.timesAssign(
                ColorMatrix().apply {
                    setToScale(
                        0.92f + c1.red * 0.24f,
                        0.92f + c1.green * 0.22f,
                        0.92f + c2.blue * 0.24f,
                        1f,
                    )
                },
            )
        }
    }
    return ColorFilter.colorMatrix(m)
}

@Composable
private fun CapCutEffectTileArt(
    effect: ViralEffectPreset,
    previewSubject: EffectPreviewSubject,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
) {
    val sampleRes = remember(effect.id, effect.tab, previewSubject) {
        chooseSampleDrawable(effect, previewSubject)
    }
    val colorFilter = remember(effect.id, effect.primaryType, effect.accentColorHex, effect.secondaryColorHex) {
        buildEffectPreviewColorFilter(effect)
    }
    val c1 = Color(effect.accentColorHex)
    val c2 = Color(effect.secondaryColorHex)

    // Only animate the selected tile so scrolling 1,090 effects stays locked at 60fps
    val selectedPulse = if (isSelected) {
        val transition = rememberInfiniteTransition(label = "fx_selected_pulse")
        val pulse by transition.animateFloat(
            initialValue = 1.0f,
            targetValue = 1.07f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 720),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "fx_scale",
        )
        pulse
    } else {
        1.0f
    }

    val staticZoom = remember(effect.id, effect.primaryType) {
        when (effect.primaryType) {
            EffectType.ZOOM_BLUR -> 1.14f
            EffectType.FISHEYE_WIDE -> 1.10f
            EffectType.CHROMATIC_ABERRATION, EffectType.RGB_SPLIT -> 1.05f
            else -> 1.02f
        }
    }

    Box(modifier = modifier) {
        // Real photo of Human or Building with effect color grade applied
        Image(
            painter = painterResource(id = sampleRes),
            contentDescription = effect.name,
            contentScale = ContentScale.Crop,
            colorFilter = colorFilter,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val s = staticZoom * selectedPulse
                    scaleX = s
                    scaleY = s
                },
        )

        // Ghost RGB offset layer for Chromatic / Glitch / Vaporwave effects
        if (effect.primaryType == EffectType.RGB_SPLIT ||
            effect.primaryType == EffectType.CHROMATIC_ABERRATION ||
            effect.primaryType == EffectType.VAPORWAVE ||
            effect.tab == ViralEffectTab.GLITCH
        ) {
            Image(
                painter = painterResource(id = sampleRes),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                colorFilter = ColorFilter.tint(c1.copy(alpha = 0.28f), BlendMode.Screen),
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        translationX = 7f
                        translationY = -3f
                        scaleX = staticZoom
                        scaleY = staticZoom
                    },
            )
            Image(
                painter = painterResource(id = sampleRes),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                colorFilter = ColorFilter.tint(c2.copy(alpha = 0.24f), BlendMode.Screen),
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        translationX = -7f
                        translationY = 3f
                        scaleX = staticZoom
                        scaleY = staticZoom
                    },
            )
        }

        // Crisp lightweight shader overlay demonstrating the effect optically in action
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val minDim = minOf(size.width, size.height)

            when {
                effect.primaryType == EffectType.VHS_TAPE ||
                    effect.primaryType == EffectType.SCANLINES ||
                    effect.primaryType == EffectType.OLD_CINEMA ||
                    effect.tab == ViralEffectTab.RETRO -> {
                    for (row in 1..9) {
                        val y = size.height * (row / 10f)
                        drawLine(
                            color = Color.Black.copy(alpha = 0.26f),
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1.6f,
                        )
                    }
                    // Vintage 4:3 letterbox vignette
                    drawRect(
                        color = c1.copy(alpha = 0.22f),
                        style = Stroke(width = 3f),
                    )
                }

                effect.primaryType == EffectType.RGB_SPLIT ||
                    effect.primaryType == EffectType.CHROMATIC_ABERRATION ||
                    effect.tab == ViralEffectTab.GLITCH -> {
                    // Horizontal digital tear bars
                    drawRect(
                        color = Color(0xFF00E5FF).copy(alpha = 0.45f),
                        topLeft = Offset(0f, cy - minDim * 0.16f),
                        size = Size(size.width * 0.55f, 3.5f),
                    )
                    drawRect(
                        color = Color(0xFFFF2E63).copy(alpha = 0.45f),
                        topLeft = Offset(size.width * 0.35f, cy + minDim * 0.14f),
                        size = Size(size.width * 0.65f, 3.5f),
                    )
                }

                effect.primaryType == EffectType.HALATION ||
                    effect.primaryType == EffectType.LENS_FLARE ||
                    effect.primaryType == EffectType.ANAMORPHIC_STREAK ||
                    effect.primaryType == EffectType.DREAMY_SOFT ||
                    effect.tab == ViralEffectTab.LIGHT -> {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.White.copy(alpha = 0.62f), c1.copy(alpha = 0.36f), Color.Transparent),
                            center = Offset(cx * 0.72f, cy * 0.65f),
                            radius = minDim * 0.42f,
                        ),
                        radius = minDim * 0.42f,
                        center = Offset(cx * 0.72f, cy * 0.65f),
                    )
                    drawLine(
                        brush = Brush.horizontalGradient(
                            listOf(Color.Transparent, c1.copy(alpha = 0.85f), Color.White, c1.copy(alpha = 0.85f), Color.Transparent),
                        ),
                        start = Offset(0f, cy * 0.65f),
                        end = Offset(size.width, cy * 0.65f),
                        strokeWidth = 3f,
                    )
                }

                effect.primaryType == EffectType.SPEED_LINES ||
                    effect.primaryType == EffectType.HALFTONE_MANGA ||
                    effect.tab == ViralEffectTab.ANIME_AMV -> {
                    for (i in 0 until 12) {
                        val angle = (i * 30.0) * Math.PI / 180.0
                        drawLine(
                            color = if (i % 2 == 0) Color.White.copy(alpha = 0.62f) else c1.copy(alpha = 0.55f),
                            start = Offset(cx + (cos(angle) * minDim * 0.24f).toFloat(), cy + (sin(angle) * minDim * 0.24f).toFloat()),
                            end = Offset(cx + (cos(angle) * minDim * 0.64f).toFloat(), cy + (sin(angle) * minDim * 0.64f).toFloat()),
                            strokeWidth = if (i % 3 == 0) 2.5f else 1.4f,
                        )
                    }
                }

                effect.primaryType == EffectType.ZOOM_BLUR ||
                    effect.primaryType == EffectType.FISHEYE_WIDE ||
                    effect.primaryType == EffectType.PRISM_KALEIDO ||
                    effect.tab == ViralEffectTab.LENS -> {
                    drawCircle(
                        color = Color.White.copy(alpha = 0.38f),
                        radius = minDim * 0.36f,
                        center = Offset(cx, cy),
                        style = Stroke(width = 1.8f),
                    )
                    drawCircle(
                        color = c1.copy(alpha = 0.48f),
                        radius = minDim * 0.22f,
                        center = Offset(cx, cy),
                        style = Stroke(width = 1.6f),
                    )
                }

                effect.primaryType == EffectType.BLOOM ||
                    effect.primaryType == EffectType.PARTICLES ||
                    effect.primaryType == EffectType.GOLD_GLINT -> {
                    drawCircle(color = c1.copy(alpha = 0.42f), radius = minDim * 0.10f, center = Offset(size.width * 0.24f, size.height * 0.28f))
                    drawCircle(color = c2.copy(alpha = 0.42f), radius = minDim * 0.08f, center = Offset(size.width * 0.78f, size.height * 0.36f))
                    drawCircle(color = Color.White.copy(alpha = 0.45f), radius = minDim * 0.06f, center = Offset(size.width * 0.68f, size.height * 0.68f))
                }

                else -> {
                    // Subtle tint rim & beat energy frame
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.Transparent, c1.copy(alpha = 0.28f)),
                            center = Offset(cx, cy),
                            radius = minDim * 0.65f,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun CapCutActiveShaderStackView(
    selectedClip: TimelineClip?,
    effects: List<EffectNode>,
    soloEffectId: String?,
    accentCyan: Color,
    onUpdateEffectNode: (EffectNode) -> Unit,
    onRemoveEffectNode: (String) -> Unit,
    onMoveEffectNode: (String, Int) -> Unit,
    onResetEffectNode: (String) -> Unit,
    onToggleSoloEffect: (String) -> Unit,
    onToggleBypass: () -> Unit,
    onClearAll: () -> Unit,
    onBrowseEffects: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = selectedClip?.title ?: "No Clip Selected",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                    Text(
                        text = if (selectedClip?.effectsBypassed == true) "Bypassed (Raw)" else "${effects.size} active GLSL shader(s)",
                        style = MaterialTheme.typography.labelSmall,
                        color = accentCyan,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (selectedClip != null) {
                        Switch(
                            checked = !(selectedClip.effectsBypassed),
                            onCheckedChange = { onToggleBypass() },
                        )
                    }
                    if (effects.isNotEmpty()) {
                        TextButton(onClick = onClearAll) {
                            Text("Clear", color = Color(0xFFEF4444))
                        }
                    }
                }
            }
        }

        if (effects.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("No shaders on this clip yet", color = Color(0xFF9EA2AF), style = MaterialTheme.typography.bodyMedium)
                    Button(
                        onClick = onBrowseEffects,
                        colors = ButtonDefaults.buttonColors(containerColor = accentCyan, contentColor = Color(0xFF07090C)),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Browse ${KairoViralEffectsCatalog.totalCount} Effects", fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else {
            items(effects, key = { it.id }) { fx ->
                val idx = effects.indexOfFirst { it.id == fx.id }
                val isSolo = soloEffectId == fx.id
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF191B23),
                    border = BorderStroke(1.dp, Color(0xFF282B36)),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "${fx.type.displayName} (${(fx.intensity * 100).toInt()}%)",
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White,
                                modifier = Modifier.weight(1f),
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                FilterChip(
                                    selected = isSolo,
                                    onClick = { onToggleSoloEffect(fx.id) },
                                    label = { Text("Solo") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = accentCyan.copy(alpha = 0.22f),
                                        selectedLabelColor = accentCyan,
                                    ),
                                )
                                IconButton(onClick = { onMoveEffectNode(fx.id, -1) }, enabled = idx > 0) {
                                    Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", tint = Color.White, modifier = Modifier.size(17.dp))
                                }
                                IconButton(onClick = { onMoveEffectNode(fx.id, 1) }, enabled = idx < effects.lastIndex) {
                                    Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", tint = Color.White, modifier = Modifier.size(17.dp))
                                }
                                IconButton(onClick = { onResetEffectNode(fx.id) }) {
                                    Icon(Icons.Rounded.RestartAlt, contentDescription = "Reset", tint = Color(0xFFB7BAC4), modifier = Modifier.size(17.dp))
                                }
                                IconButton(onClick = { onRemoveEffectNode(fx.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = Color(0xFFEF4444), modifier = Modifier.size(18.dp))
                                }
                            }
                        }

                        Slider(
                            value = fx.intensity,
                            onValueChange = { onUpdateEffectNode(fx.copy(intensity = it)) },
                            valueRange = 0f..1f,
                            colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = accentCyan),
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${fx.type.paramALabel}: ${(fx.paramA * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = Color(0xFF9EA2AF))
                                Slider(
                                    value = fx.paramA,
                                    onValueChange = { onUpdateEffectNode(fx.copy(paramA = it)) },
                                    valueRange = 0f..1f,
                                    colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = accentCyan),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${fx.type.paramBLabel}: ${(fx.paramB * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = Color(0xFF9EA2AF))
                                Slider(
                                    value = fx.paramB,
                                    onValueChange = { onUpdateEffectNode(fx.copy(paramB = it)) },
                                    valueRange = 0f..1f,
                                    colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = accentCyan),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
