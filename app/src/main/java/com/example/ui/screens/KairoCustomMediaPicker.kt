package com.example.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.core.model.TrackType
import com.example.data.local.MediaAssetEntity
import com.example.media.SfxPreset
import com.example.ui.theme.LocalKairoColors
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

data class KairoMattePreset(
    val id: String,
    val name: String,
    val primaryColorHex: Long,
    val secondaryColorHex: Long,
    val hasGrid: Boolean = false,
)

object KairoMatteGenerator {
    val builtInMattes = listOf(
        KairoMattePreset("obsidian_void", "Obsidian Void", 0xFF0E1015, 0xFF1A1E28),
        KairoMattePreset("arctic_white", "Arctic Studio", 0xFFF8FAFC, 0xFFE2E8F0),
        KairoMattePreset("cyber_sunset", "Cyber Sunset", 0xFF3B0764, 0xFFFF2A6D),
        KairoMattePreset("neon_grid", "Neon Grid", 0xFF090D16, 0xFF00E5FF, hasGrid = true),
        KairoMattePreset("frosted_cyan", "Frosted Cyan", 0xFF082F49, 0xFF00E5FF),
        KairoMattePreset("deep_violet", "AMV Violet", 0xFF2E1065, 0xFF8B5CF6),
    )

    fun createMatteFile(context: Context, preset: KairoMattePreset): Uri {
        val dir = File(context.cacheDir, "mats").apply { mkdirs() }
        val file = File(dir, "matte_${preset.id}.png")
        if (!file.exists() || file.length() < 128L) {
            val w = 720
            val h = 1280
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            val paint = Paint().apply {
                shader = LinearGradient(
                    0f,
                    0f,
                    w.toFloat(),
                    h.toFloat(),
                    preset.primaryColorHex.toInt(),
                    preset.secondaryColorHex.toInt(),
                    Shader.TileMode.CLAMP,
                )
            }
            canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
            if (preset.hasGrid) {
                val gridPaint = Paint().apply {
                    color = 0x4400E5FF
                    strokeWidth = 2f
                }
                val step = 72f
                var x = 0f
                while (x <= w) {
                    canvas.drawLine(x, 0f, x, h.toFloat(), gridPaint)
                    x += step
                }
                var y = 0f
                while (y <= h) {
                    canvas.drawLine(0f, y, w.toFloat(), y, gridPaint)
                    y += step
                }
            }
            FileOutputStream(file).use { out ->
                bmp.compress(Bitmap.CompressFormat.PNG, 95, out)
            }
            bmp.recycle()
        }
        return Uri.fromFile(file)
    }
}

data class KairoPickerResult(
    val uris: List<Uri> = emptyList(),
    val existingAssets: List<MediaAssetEntity> = emptyList(),
    val sfxPresets: List<SfxPreset> = emptyList(),
)

private sealed interface CustomPickerSelection {
    data class AssetItem(val asset: MediaAssetEntity) : CustomPickerSelection
    data class MatteItem(val matte: KairoMattePreset) : CustomPickerSelection
    data class SfxItem(val preset: SfxPreset) : CustomPickerSelection
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KairoCustomMediaPickerSheet(
    title: String = "Select media",
    initialTab: Int = 0, // 0=Videos, 1=Photos, 2=Audio & Beats, 3=Stock Canvas
    allowMultiple: Boolean = true,
    libraryAssets: List<MediaAssetEntity>,
    onConfirmSelection: (KairoPickerResult) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val kairoColors = LocalKairoColors.current
    var activeTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 3)) }
    var searchQuery by remember { mutableStateOf("") }
    val selectedQueue = remember { mutableStateListOf<CustomPickerSelection>() }

    // Zero-permission Android Photo Picker & OpenDocument bridge inside custom CapCut dark picker
    val deviceMultiVisualLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(maxItems = 10),
    ) { uris ->
        if (uris.isNotEmpty()) {
            onConfirmSelection(KairoPickerResult(uris = uris))
            onDismiss()
        }
    }

    val deviceSingleVisualLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            onConfirmSelection(KairoPickerResult(uris = listOf(uri)))
            onDismiss()
        }
    }

    val deviceAudioLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            onConfirmSelection(KairoPickerResult(uris = listOf(uri)))
            onDismiss()
        }
    }

    val launchDeviceGallery: () -> Unit = {
        when (activeTab) {
            2 -> deviceAudioLauncher.launch(arrayOf("audio/*"))
            1 -> {
                if (allowMultiple) {
                    deviceMultiVisualLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                } else {
                    deviceSingleVisualLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }
            }
            else -> {
                if (allowMultiple) {
                    deviceMultiVisualLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                } else {
                    deviceSingleVisualLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                }
            }
        }
    }

    fun toggleSelection(item: CustomPickerSelection) {
        val existingIdx = selectedQueue.indexOf(item)
        if (existingIdx >= 0) {
            selectedQueue.removeAt(existingIdx)
        } else {
            if (!allowMultiple) selectedQueue.clear()
            selectedQueue.add(item)
        }
    }

    val uniqueLibraryAssets = remember(libraryAssets) {
        libraryAssets.distinctBy { it.uriString }
    }

    val videoItems = remember(uniqueLibraryAssets, searchQuery) {
        uniqueLibraryAssets.filter {
            it.mediaType == TrackType.VIDEO.name &&
                (searchQuery.isBlank() || it.displayName.contains(searchQuery, ignoreCase = true))
        }
    }
    val photoItems = remember(uniqueLibraryAssets, searchQuery) {
        uniqueLibraryAssets.filter {
            it.mediaType == TrackType.IMAGE.name &&
                (searchQuery.isBlank() || it.displayName.contains(searchQuery, ignoreCase = true))
        }
    }
    val audioItems = remember(uniqueLibraryAssets, searchQuery) {
        uniqueLibraryAssets.filter {
            it.mediaType == TrackType.AUDIO.name &&
                (searchQuery.isBlank() || it.displayName.contains(searchQuery, ignoreCase = true))
        }
    }
    val sfxItems = remember(searchQuery) {
        SfxPreset.entries.filter {
            searchQuery.isBlank() || it.displayName.contains(searchQuery, ignoreCase = true)
        }
    }
    val matteItems = remember(searchQuery) {
        KairoMatteGenerator.builtInMattes.filter {
            searchQuery.isBlank() || it.name.contains(searchQuery, ignoreCase = true)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = kairoColors.editorBg,
        dragHandle = null,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 480.dp, max = 720.dp)
                .windowInsetsPadding(WindowInsets.navigationBars),
        ) {
            // Top Header: Close | Title | + Device Gallery pill
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("custom_picker_close_button"),
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close media picker", tint = Color.White)
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                }

                Surface(
                    onClick = launchDeviceGallery,
                    shape = CircleShape,
                    color = kairoColors.editorPill,
                    border = BorderStroke(1.dp, kairoColors.kairoCyan.copy(alpha = 0.55f)),
                    modifier = Modifier.height(36.dp).testTag("custom_picker_device_gallery_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            Icons.Rounded.PhotoLibrary,
                            contentDescription = null,
                            tint = kairoColors.kairoCyan,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = if (activeTab == 2) "Device Audio" else "Device Gallery",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                        )
                    }
                }
            }

            // Search Input
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search imported clips, SFX, or stock canvas...", color = Color(0xFF7D808A)) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = Color(0xFF9CA3AF)) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = kairoColors.kairoCyan,
                    unfocusedBorderColor = kairoColors.editorBorder,
                    focusedContainerColor = kairoColors.editorSurface,
                    unfocusedContainerColor = kairoColors.editorSurface,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            )

            Spacer(Modifier.height(10.dp))

            // 4 CapCut Underline Category Tabs
            val tabs = listOf("Videos", "Photos", "Audio & Beats", "Stock Canvas")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(22.dp),
            ) {
                tabs.forEachIndexed { idx, label ->
                    val selected = activeTab == idx
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clickable { activeTab = idx }
                            .padding(vertical = 4.dp)
                            .testTag("custom_picker_tab_$idx"),
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) Color.White else Color(0xFF7D808A),
                        )
                        Spacer(Modifier.height(5.dp))
                        Box(
                            modifier = Modifier
                                .width(if (selected) 28.dp else 0.dp)
                                .height(2.5.dp)
                                .background(kairoColors.kairoCyan, RoundedCornerShape(2.dp)),
                        )
                    }
                }
            }

            HorizontalDivider(thickness = 1.dp, color = kairoColors.editorBorder)

            // Main Grid / List Content Area
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                when (activeTab) {
                    0, 1 -> {
                        val gridAssets = if (activeTab == 0) videoItems else photoItems
                        if (gridAssets.isEmpty()) {
                            PickerEmptyGalleryCallout(
                                headline = if (activeTab == 0) "No cached videos in Kairo Library yet" else "No cached photos in Kairo Library yet",
                                buttonText = if (activeTab == 0) "Pick Videos from Device" else "Pick Photos from Device",
                                onLaunchDevicePicker = launchDeviceGallery,
                                onTryStockCanvas = { activeTab = 3 },
                            )
                        } else {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(3),
                                contentPadding = PaddingValues(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                items(gridAssets, key = { it.id }) { asset ->
                                    val sel = CustomPickerSelection.AssetItem(asset)
                                    val orderNum = selectedQueue.indexOf(sel).let { if (it >= 0) it + 1 else null }
                                    CustomMediaGridTile(
                                        title = asset.displayName,
                                        thumbModel = asset.thumbnailPath ?: asset.uriString,
                                        durationMs = asset.durationMs,
                                        isVideo = asset.mediaType == TrackType.VIDEO.name,
                                        selectionOrder = orderNum,
                                        onClick = { toggleSelection(sel) },
                                    )
                                }
                            }
                        }
                    }

                    2 -> {
                        LazyColumn(
                            contentPadding = PaddingValues(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            if (audioItems.isNotEmpty()) {
                                item {
                                    Text(
                                        "Imported Music & Recordings (${audioItems.size})",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color(0xFF9CA3AF),
                                    )
                                }
                                items(audioItems, key = { it.id }) { asset ->
                                    val sel = CustomPickerSelection.AssetItem(asset)
                                    val orderNum = selectedQueue.indexOf(sel).let { if (it >= 0) it + 1 else null }
                                    CustomAudioListRow(
                                        title = asset.displayName,
                                        subtitle = String.format(Locale.US, "%.1fs • Library Audio", asset.durationMs / 1000f),
                                        isSfx = false,
                                        selectionOrder = orderNum,
                                        onClick = { toggleSelection(sel) },
                                    )
                                }
                            }

                            item {
                                Text(
                                    "Built-in Synth SFX & Beat Drops (${sfxItems.size})",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = kairoColors.kairoCyan,
                                    modifier = Modifier.padding(top = if (audioItems.isNotEmpty()) 6.dp else 0.dp),
                                )
                            }
                            items(sfxItems, key = { it.name }) { sfx ->
                                val sel = CustomPickerSelection.SfxItem(sfx)
                                val orderNum = selectedQueue.indexOf(sel).let { if (it >= 0) it + 1 else null }
                                CustomAudioListRow(
                                    title = sfx.displayName,
                                    subtitle = "Synthesized 44.1kHz PCM WAV • Zero Latency",
                                    isSfx = true,
                                    selectionOrder = orderNum,
                                    onClick = { toggleSelection(sel) },
                                )
                            }
                        }
                    }

                    3 -> {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(3),
                            contentPadding = PaddingValues(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            items(matteItems, key = { it.id }) { matte ->
                                val sel = CustomPickerSelection.MatteItem(matte)
                                val orderNum = selectedQueue.indexOf(sel).let { if (it >= 0) it + 1 else null }
                                Box(
                                    modifier = Modifier
                                        .aspectRatio(0.78f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            Brush.linearGradient(
                                                listOf(Color(matte.primaryColorHex), Color(matte.secondaryColorHex)),
                                            ),
                                        )
                                        .border(
                                            width = if (orderNum != null) 2.5.dp else 1.dp,
                                            color = if (orderNum != null) kairoColors.kairoCyan else kairoColors.editorBorder,
                                            shape = RoundedCornerShape(10.dp),
                                        )
                                        .clickable { toggleSelection(sel) }
                                        .testTag("picker_matte_${matte.id}"),
                                ) {
                                    SelectionNumberBadge(
                                        order = orderNum,
                                        modifier = Modifier.align(Alignment.TopEnd).padding(6.dp),
                                    )
                                    Text(
                                        text = matte.name,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (matte.id == "arctic_white") Color(0xFF0F172A) else Color.White,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(8.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Selected Strip + Cyan Add (N) Bar
            Surface(
                color = kairoColors.editorSurface,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column {
                    HorizontalDivider(thickness = 1.dp, color = kairoColors.editorBorder)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (selectedQueue.isEmpty()) {
                            Text(
                                text = "Tap items to queue or use Device Gallery",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF8E929B),
                                modifier = Modifier.weight(1f),
                            )
                        } else {
                            LazyRow(
                                modifier = Modifier.weight(1f).padding(end = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                items(selectedQueue.toList()) { item ->
                                    val label = when (item) {
                                        is CustomPickerSelection.AssetItem -> item.asset.displayName
                                        is CustomPickerSelection.MatteItem -> item.matte.name
                                        is CustomPickerSelection.SfxItem -> item.preset.displayName
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = kairoColors.editorPill,
                                        border = BorderStroke(1.dp, kairoColors.editorBorder),
                                        modifier = Modifier.clickable { selectedQueue.remove(item) },
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Text(
                                                text = label.take(12),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White,
                                                maxLines = 1,
                                            )
                                            Icon(Icons.Rounded.Close, contentDescription = "Remove", tint = Color(0xFF9CA3AF), modifier = Modifier.size(12.dp))
                                        }
                                    }
                                }
                            }
                        }

                        Button(
                            onClick = {
                                if (selectedQueue.isEmpty()) {
                                    launchDeviceGallery()
                                } else {
                                    val assetsOut = mutableListOf<MediaAssetEntity>()
                                    val urisOut = mutableListOf<Uri>()
                                    val sfxOut = mutableListOf<SfxPreset>()
                                    selectedQueue.forEach { sel ->
                                        when (sel) {
                                            is CustomPickerSelection.AssetItem -> assetsOut.add(sel.asset)
                                            is CustomPickerSelection.MatteItem -> urisOut.add(KairoMatteGenerator.createMatteFile(context, sel.matte))
                                            is CustomPickerSelection.SfxItem -> sfxOut.add(sel.preset)
                                        }
                                    }
                                    onConfirmSelection(
                                        KairoPickerResult(
                                            uris = urisOut,
                                            existingAssets = assetsOut,
                                            sfxPresets = sfxOut,
                                        ),
                                    )
                                    onDismiss()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = kairoColors.kairoCyan,
                                contentColor = Color(0xFF07090C),
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.height(42.dp).testTag("custom_picker_confirm_button"),
                        ) {
                            Text(
                                text = if (selectedQueue.isEmpty()) "Browse Files" else "Add (${selectedQueue.size})",
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PickerEmptyGalleryCallout(
    headline: String,
    buttonText: String,
    onLaunchDevicePicker: () -> Unit,
    onTryStockCanvas: () -> Unit,
) {
    val kairoColors = LocalKairoColors.current
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(58.dp)
                .clip(CircleShape)
                .background(kairoColors.editorSurface),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = kairoColors.kairoCyan, modifier = Modifier.size(28.dp))
        }
        Spacer(Modifier.height(12.dp))
        Text(headline, style = MaterialTheme.typography.titleSmall, color = Color.White)
        Spacer(Modifier.height(4.dp))
        Text(
            "Choose videos or photos directly from your phone or start with a built-in Stock Canvas backdrop.",
            style = MaterialTheme.typography.bodySmall,
            color = Color(0xFF9CA3AF),
        )
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = onLaunchDevicePicker,
                colors = ButtonDefaults.buttonColors(containerColor = kairoColors.kairoCyan, contentColor = Color(0xFF07090C)),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(buttonText, fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
                onClick = onTryStockCanvas,
                border = BorderStroke(1.dp, kairoColors.editorBorder),
            ) {
                Icon(Icons.Rounded.Layers, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Stock Canvas", color = Color.White)
            }
        }
    }
}

@Composable
private fun CustomMediaGridTile(
    title: String,
    thumbModel: String,
    durationMs: Long,
    isVideo: Boolean,
    selectionOrder: Int?,
    onClick: () -> Unit,
) {
    val context = LocalContext.current
    val kairoColors = LocalKairoColors.current
    val dataModel: Any = if (thumbModel.startsWith("content://") || thumbModel.startsWith("file://")) {
        Uri.parse(thumbModel)
    } else {
        File(thumbModel)
    }

    Box(
        modifier = Modifier
            .aspectRatio(0.85f)
            .clip(RoundedCornerShape(8.dp))
            .background(kairoColors.editorSurface)
            .border(
                width = if (selectionOrder != null) 2.5.dp else 1.dp,
                color = if (selectionOrder != null) kairoColors.kairoCyan else kairoColors.editorBorder,
                shape = RoundedCornerShape(8.dp),
            )
            .clickable(onClick = onClick),
    ) {
        AsyncImage(
            model = ImageRequest.Builder(context).data(dataModel).crossfade(true).build(),
            contentDescription = title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(0.45f to Color.Transparent, 1.0f to Color(0xBB000000))),
        )
        SelectionNumberBadge(
            order = selectionOrder,
            modifier = Modifier.align(Alignment.TopEnd).padding(6.dp),
        )
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (isVideo) {
                Text(
                    text = String.format(Locale.US, "%.0fs", durationMs / 1000f),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                    color = kairoColors.kairoCyan,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun CustomAudioListRow(
    title: String,
    subtitle: String,
    isSfx: Boolean,
    selectionOrder: Int?,
    onClick: () -> Unit,
) {
    val kairoColors = LocalKairoColors.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = kairoColors.editorSurface,
        border = BorderStroke(
            width = if (selectionOrder != null) 1.5.dp else 1.dp,
            color = if (selectionOrder != null) kairoColors.kairoCyan else kairoColors.editorBorder,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (isSfx) kairoColors.kairoCyan.copy(alpha = 0.16f) else kairoColors.audioTeal.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    if (isSfx) Icons.Rounded.Bolt else Icons.Rounded.MusicNote,
                    contentDescription = null,
                    tint = if (isSfx) kairoColors.kairoCyan else Color.White,
                    modifier = Modifier.size(20.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Color(0xFF8E929B), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            SelectionNumberBadge(order = selectionOrder)
        }
    }
}

@Composable
private fun SelectionNumberBadge(
    order: Int?,
    modifier: Modifier = Modifier,
) {
    val kairoColors = LocalKairoColors.current
    Box(
        modifier = modifier
            .size(22.dp)
            .clip(CircleShape)
            .background(if (order != null) kairoColors.kairoCyan else Color(0x77000000))
            .border(1.5.dp, if (order != null) kairoColors.kairoCyan else Color.White.copy(alpha = 0.7f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (order != null) {
            Text(
                text = order.toString(),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                fontWeight = FontWeight.Bold,
                color = Color(0xFF07090C),
            )
        }
    }
}
