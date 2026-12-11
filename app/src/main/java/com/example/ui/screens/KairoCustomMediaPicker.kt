package com.example.ui.screens

import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.util.Size
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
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
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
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
import com.example.core.model.TrackType
import com.example.data.local.ArtistMusicTrack
import com.example.data.local.MediaAssetEntity
import com.example.media.SfxPreset
import com.example.ui.theme.LocalKairoColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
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

private data class DeviceMediaEntry(
    val key: String,
    val uriString: String,
    val displayName: String,
    val mediaType: TrackType,
    val durationMs: Long,
    val thumbnailPath: String? = null,
    val existingAsset: MediaAssetEntity? = null,
    val sourceLabel: String = "Device",
)

private object KairoPickerMediaScanner {
    private const val MAX_ITEMS_PER_SOURCE = 120

    suspend fun scanAccessibleDeviceMedia(context: Context): List<DeviceMediaEntry> = withContext(Dispatchers.IO) {
        val results = LinkedHashMap<String, DeviceMediaEntry>()

        // 1. Public MediaStore (zero-permission accessible items: app-owned & permitted media)
        queryMediaStore(context, MediaStore.Video.Media.EXTERNAL_CONTENT_URI, TrackType.VIDEO, results)
        queryMediaStore(context, MediaStore.Images.Media.EXTERNAL_CONTENT_URI, TrackType.IMAGE, results)
        queryMediaStore(context, MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, TrackType.AUDIO, results)

        // 2. Persisted SAF Folders linked via OpenDocumentTree (DCIM, Movies, Download, Music, etc.)
        val persistedTrees = runCatching {
            context.contentResolver.persistedUriPermissions.filter {
                it.isReadPermission && DocumentsContract.isTreeUri(it.uri)
            }
        }.getOrDefault(emptyList())

        for (perm in persistedTrees) {
            if (results.size >= MAX_ITEMS_PER_SOURCE * 2) break
            scanSafTree(context, perm.uri, results, maxItems = MAX_ITEMS_PER_SOURCE)
        }

        results.values.toList()
    }

    private fun queryMediaStore(
        context: Context,
        collectionUri: Uri,
        trackType: TrackType,
        out: MutableMap<String, DeviceMediaEntry>,
    ) {
        runCatching {
            val hasDuration = trackType != TrackType.IMAGE
            val projection = if (hasDuration) {
                arrayOf(
                    MediaStore.MediaColumns._ID,
                    MediaStore.MediaColumns.DISPLAY_NAME,
                    MediaStore.MediaColumns.DURATION,
                )
            } else {
                arrayOf(
                    MediaStore.MediaColumns._ID,
                    MediaStore.MediaColumns.DISPLAY_NAME,
                )
            }
            val sortOrder = "${MediaStore.MediaColumns.DATE_ADDED} DESC"
            context.contentResolver.query(collectionUri, projection, null, null, sortOrder)?.use { cursor ->
                val idCol = cursor.getColumnIndex(MediaStore.MediaColumns._ID)
                val nameCol = cursor.getColumnIndex(MediaStore.MediaColumns.DISPLAY_NAME)
                val durCol = if (hasDuration) cursor.getColumnIndex(MediaStore.MediaColumns.DURATION) else -1
                var count = 0
                while (cursor.moveToNext() && count < MAX_ITEMS_PER_SOURCE) {
                    if (idCol < 0) break
                    val id = cursor.getLong(idCol)
                    val contentUri = ContentUris.withAppendedId(collectionUri, id).toString()
                    val name = if (nameCol >= 0) cursor.getString(nameCol) else null
                    val durationMs = if (durCol >= 0) cursor.getLong(durCol).coerceAtLeast(0L) else 4000L
                    out.putIfAbsent(
                        contentUri,
                        DeviceMediaEntry(
                            key = "ms_$contentUri",
                            uriString = contentUri,
                            displayName = name ?: "Clip $id",
                            mediaType = trackType,
                            durationMs = if (trackType == TrackType.IMAGE && durationMs <= 0L) 4000L else durationMs,
                            sourceLabel = "Phone",
                        ),
                    )
                    count++
                }
            }
        }
    }

    private fun scanSafTree(
        context: Context,
        treeUri: Uri,
        out: MutableMap<String, DeviceMediaEntry>,
        maxItems: Int,
    ) {
        val rootDocId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull() ?: return
        val queue = ArrayDeque<Pair<String, Int>>()
        queue.add(rootDocId to 0)
        var added = 0
        val resolver = context.contentResolver

        while (queue.isNotEmpty() && added < maxItems) {
            val (docId, depth) = queue.removeFirst()
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, docId)
            val projection = arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE,
            )
            runCatching {
                resolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                    val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                    val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                    val mimeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                    while (cursor.moveToNext() && added < maxItems) {
                        if (idIdx < 0 || mimeIdx < 0) continue
                        val childId = cursor.getString(idIdx) ?: continue
                        val mime = cursor.getString(mimeIdx) ?: ""
                        val name = (if (nameIdx >= 0) cursor.getString(nameIdx) else null) ?: childId

                        if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                            if (depth < 2 && !name.startsWith(".")) {
                                queue.add(childId to (depth + 1))
                            }
                            continue
                        }

                        val trackType = when {
                            mime.startsWith("video/") -> TrackType.VIDEO
                            mime.startsWith("image/") -> TrackType.IMAGE
                            mime.startsWith("audio/") -> TrackType.AUDIO
                            else -> null
                        } ?: continue

                        val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, childId).toString()
                        out.putIfAbsent(
                            docUri,
                            DeviceMediaEntry(
                                key = "saf_$docUri",
                                uriString = docUri,
                                displayName = name,
                                mediaType = trackType,
                                durationMs = if (trackType == TrackType.IMAGE) 4000L else 0L,
                                sourceLabel = "Folder",
                            ),
                        )
                        added++
                    }
                }
            }
        }
    }

    suspend fun loadOrExtractVideoThumb(context: Context, uriString: String): File? = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "picker_thumbs").apply { mkdirs() }
        val cacheFile = File(dir, "th_${uriString.hashCode().toUInt()}.jpg")
        if (cacheFile.exists() && cacheFile.length() > 512L) {
            return@withContext cacheFile
        }
        val uri = Uri.parse(uriString)
        val bitmap: Bitmap? = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && uri.scheme == "content") {
                context.contentResolver.loadThumbnail(uri, Size(240, 240), null)
            } else {
                null
            }
        }.getOrNull() ?: runCatching {
            val mmr = MediaMetadataRetriever()
            try {
                if (uri.scheme == "file" && !uri.path.isNullOrBlank()) {
                    mmr.setDataSource(uri.path)
                } else {
                    mmr.setDataSource(context, uri)
                }
                mmr.getFrameAtTime(200_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            } finally {
                mmr.release()
            }
        }.getOrNull()

        if (bitmap != null) {
            val saved = runCatching {
                FileOutputStream(cacheFile).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 80, out)
                }
                true
            }.getOrDefault(false)
            bitmap.recycle()
            if (saved && cacheFile.exists()) return@withContext cacheFile
        }
        null
    }
}

data class KairoPickerResult(
    val uris: List<Uri> = emptyList(),
    val existingAssets: List<MediaAssetEntity> = emptyList(),
    val sfxPresets: List<SfxPreset> = emptyList(),
)

private sealed interface CustomPickerSelection {
    data class AssetItem(val asset: MediaAssetEntity) : CustomPickerSelection
    data class DeviceUriItem(val entry: DeviceMediaEntry) : CustomPickerSelection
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
    artistTracks: List<ArtistMusicTrack> = emptyList(),
    onConfirmSelection: (KairoPickerResult) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val kairoColors = LocalKairoColors.current
    var activeTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 3)) }
    var searchQuery by remember { mutableStateOf("") }
    val selectedQueue = remember { mutableStateListOf<CustomPickerSelection>() }
    var deviceEntries by remember { mutableStateOf<List<DeviceMediaEntry>>(emptyList()) }
    var isScanningDevice by remember { mutableStateOf(true) }
    var folderRefreshKey by remember { mutableIntStateOf(0) }
    var linkedFolderCount by remember { mutableIntStateOf(0) }

    LaunchedEffect(folderRefreshKey) {
        isScanningDevice = true
        linkedFolderCount = runCatching {
            context.contentResolver.persistedUriPermissions.count {
                it.isReadPermission && DocumentsContract.isTreeUri(it.uri)
            }
        }.getOrDefault(0)
        deviceEntries = KairoPickerMediaScanner.scanAccessibleDeviceMedia(context)
        isScanningDevice = false
    }

    // Zero-permission Android Photo Picker, OpenDocument, and SAF Folder Picker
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

    val linkDeviceFolderLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree(),
    ) { treeUri ->
        if (treeUri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    treeUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            }
            folderRefreshKey++
        }
    }

    val launchDeviceGallery: () -> Unit = {
        when (activeTab) {
            2 -> linkDeviceFolderLauncher.launch(null)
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

    val mergedMedia = remember(libraryAssets, deviceEntries) {
        val map = LinkedHashMap<String, DeviceMediaEntry>()
        deviceEntries.forEach { entry ->
            map[entry.uriString] = entry
        }
        libraryAssets.distinctBy { it.uriString }.forEach { asset ->
            val type = TrackType.entries.firstOrNull { it.name == asset.mediaType } ?: TrackType.VIDEO
            map.putIfAbsent(
                asset.uriString,
                DeviceMediaEntry(
                    key = "lib_${asset.id}",
                    uriString = asset.uriString,
                    displayName = asset.displayName,
                    mediaType = type,
                    durationMs = asset.durationMs,
                    thumbnailPath = asset.thumbnailPath,
                    existingAsset = asset,
                    sourceLabel = "Library",
                ),
            )
        }
        map.values.toList()
    }

    val videoItems = remember(mergedMedia, searchQuery) {
        mergedMedia.filter {
            it.mediaType == TrackType.VIDEO &&
                (searchQuery.isBlank() || it.displayName.contains(searchQuery, ignoreCase = true))
        }
    }
    val photoItems = remember(mergedMedia, searchQuery) {
        mergedMedia.filter {
            it.mediaType == TrackType.IMAGE &&
                (searchQuery.isBlank() || it.displayName.contains(searchQuery, ignoreCase = true))
        }
    }
    val audioItems = remember(mergedMedia, searchQuery) {
        mergedMedia.filter {
            it.mediaType == TrackType.AUDIO &&
                (searchQuery.isBlank() || it.displayName.contains(searchQuery, ignoreCase = true))
        }
    }
    val sfxItems = remember(searchQuery) {
        SfxPreset.entries.filter {
            searchQuery.isBlank() || it.displayName.contains(searchQuery, ignoreCase = true)
        }
    }
    val filteredArtistTracks = remember(artistTracks, searchQuery) {
        artistTracks.filter {
            searchQuery.isBlank() ||
                it.title.contains(searchQuery, ignoreCase = true) ||
                it.artistName.contains(searchQuery, ignoreCase = true) ||
                it.genre.contains(searchQuery, ignoreCase = true)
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
                .heightIn(min = 490.dp, max = 730.dp)
                .windowInsetsPadding(WindowInsets.navigationBars),
        ) {
            // Top Header: Close | Title | Link Folder + Device Gallery
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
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
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        onClick = { linkDeviceFolderLauncher.launch(null) },
                        shape = CircleShape,
                        color = kairoColors.editorPill,
                        border = BorderStroke(
                            1.dp,
                            if (linkedFolderCount > 0) kairoColors.kairoCyan.copy(alpha = 0.55f) else kairoColors.editorBorder,
                        ),
                        modifier = Modifier.height(34.dp).testTag("custom_picker_link_folder_button"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                if (linkedFolderCount > 0) Icons.Rounded.FolderOpen else Icons.Rounded.CreateNewFolder,
                                contentDescription = "Link device media folder",
                                tint = if (linkedFolderCount > 0) kairoColors.kairoCyan else Color.White,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = if (linkedFolderCount > 0) "Folders ($linkedFolderCount)" else "Link Folder",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                            )
                        }
                    }

                    Surface(
                        onClick = launchDeviceGallery,
                        shape = CircleShape,
                        color = kairoColors.editorPill,
                        border = BorderStroke(1.dp, kairoColors.kairoCyan.copy(alpha = 0.55f)),
                        modifier = Modifier.height(34.dp).testTag("custom_picker_device_gallery_button"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                Icons.Rounded.PhotoLibrary,
                                contentDescription = null,
                                tint = kairoColors.kairoCyan,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = if (activeTab == 2) "Music Folder" else "Gallery",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                            )
                        }
                    }
                }
            }

            // Search Input
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search phone clips, folders, SFX, or canvas...", color = Color(0xFF7D808A)) },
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
                    .padding(horizontal = 14.dp),
            )

            Spacer(Modifier.height(10.dp))

            // 4 CapCut Underline Category Tabs
            val tabs = listOf(
                "Videos (${videoItems.size})",
                "Photos (${photoItems.size})",
                "Audio (${audioItems.size + filteredArtistTracks.size + sfxItems.size})",
                "Stock Canvas",
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(20.dp),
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
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(3),
                            contentPadding = PaddingValues(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxSize().testTag("custom_picker_media_grid"),
                        ) {
                            // Slot #1: Always-accessible native CapCut "Phone Gallery" tile
                            item(key = "phone_gallery_slot") {
                                Box(
                                    modifier = Modifier
                                        .aspectRatio(0.85f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(kairoColors.editorSurface)
                                        .border(1.dp, kairoColors.kairoCyan.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                                        .clickable(onClick = launchDeviceGallery)
                                        .testTag("picker_phone_gallery_tile"),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.padding(8.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(kairoColors.kairoCyan.copy(alpha = 0.16f)),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                Icons.Rounded.Add,
                                                contentDescription = "Browse phone media",
                                                tint = kairoColors.kairoCyan,
                                            )
                                        }
                                        Text(
                                            text = if (activeTab == 0) "Phone\nVideos" else "Phone\nPhotos",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color.White,
                                            textAlign = TextAlign.Center,
                                        )
                                    }
                                }
                            }

                            // Slot #2 when no device folder linked yet: 1-tap Link Folder tile so full device folders populate directly in-grid
                            if (linkedFolderCount == 0) {
                                item(key = "link_folder_slot") {
                                    Box(
                                        modifier = Modifier
                                            .aspectRatio(0.85f)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(kairoColors.editorSurface)
                                            .border(1.dp, kairoColors.editorBorder, RoundedCornerShape(8.dp))
                                            .clickable { linkDeviceFolderLauncher.launch(null) }
                                            .testTag("picker_link_folder_tile"),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.padding(8.dp),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .clip(CircleShape)
                                                    .background(kairoColors.editorPill),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Icon(
                                                    Icons.Rounded.CreateNewFolder,
                                                    contentDescription = "Link DCIM or Movies folder",
                                                    tint = Color(0xFFE2E8F0),
                                                )
                                            }
                                            Text(
                                                text = "Show Device\nFolder",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Medium,
                                                color = Color(0xFFD1D5DF),
                                                textAlign = TextAlign.Center,
                                            )
                                        }
                                    }
                                }
                            }

                            item(span = { GridItemSpan(3) }) {
                                Text(
                                    text = if (activeTab == 0) {
                                        "Videos Section (${videoItems.size})"
                                    } else {
                                        "Pictures Section (${photoItems.size})"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = kairoColors.kairoCyan,
                                    modifier = Modifier.padding(top = 4.dp, bottom = 2.dp),
                                )
                            }

                            items(gridAssets, key = { it.key }) { item ->
                                val sel = if (item.existingAsset != null) {
                                    CustomPickerSelection.AssetItem(item.existingAsset)
                                } else {
                                    CustomPickerSelection.DeviceUriItem(item)
                                }
                                val orderNum = selectedQueue.indexOf(sel).let { if (it >= 0) it + 1 else null }
                                CustomMediaGridTile(
                                    entry = item,
                                    selectionOrder = orderNum,
                                    onClick = { toggleSelection(sel) },
                                )
                            }
                        }

                        if (isScanningDevice && gridAssets.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 18.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(kairoColors.editorSurface)
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(14.dp),
                                        strokeWidth = 2.dp,
                                        color = kairoColors.kairoCyan,
                                    )
                                    Text(
                                        "Scanning device media...",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFFD1D5DF),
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
                            if (filteredArtistTracks.isNotEmpty()) {
                                item {
                                    Text(
                                        "Artists Music Directory (${filteredArtistTracks.size})",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = kairoColors.kairoCyan,
                                    )
                                }
                                items(filteredArtistTracks, key = { "artist_${it.id}" }) { tr ->
                                    val entry = DeviceMediaEntry(
                                        key = "artist_${tr.id}",
                                        uriString = tr.uriString,
                                        displayName = "${tr.title} — ${tr.artistName}",
                                        mediaType = TrackType.AUDIO,
                                        durationMs = tr.durationMs,
                                        sourceLabel = "Artist • ${tr.bpm} BPM",
                                    )
                                    val sel = CustomPickerSelection.DeviceUriItem(entry)
                                    val orderNum = selectedQueue.indexOf(sel).let { if (it >= 0) it + 1 else null }
                                    CustomAudioListRow(
                                        title = "${tr.title} — ${tr.artistName}",
                                        subtitle = "${tr.genre} • ${tr.bpm} BPM • Royalty-Free Artist Track",
                                        isSfx = false,
                                        selectionOrder = orderNum,
                                        onClick = { toggleSelection(sel) },
                                    )
                                }
                            }

                            item {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = if (filteredArtistTracks.isNotEmpty()) 6.dp else 0.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        "Device & Linked Folder Audio (${audioItems.size})",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color(0xFF9CA3AF),
                                    )
                                    Text(
                                        text = if (linkedFolderCount > 0) "Add Folder" else "Link Music Folder",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = kairoColors.kairoCyan,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .clickable { linkDeviceFolderLauncher.launch(null) }
                                            .padding(horizontal = 6.dp, vertical = 4.dp),
                                    )
                                }
                            }

                            if (audioItems.isEmpty()) {
                                item {
                                    Surface(
                                        onClick = { linkDeviceFolderLauncher.launch(null) },
                                        shape = RoundedCornerShape(10.dp),
                                        color = kairoColors.editorSurface,
                                        border = BorderStroke(1.dp, kairoColors.editorBorder),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = kairoColors.kairoCyan)
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text("Grant Access to Your Music Folder", style = MaterialTheme.typography.titleSmall, color = Color.White)
                                                Text("Tap to pick Music/ or Downloads/ once — songs appear right inside KAIRO without Android's file explorer.", style = MaterialTheme.typography.bodySmall, color = Color(0xFF8E929B))
                                            }
                                        }
                                    }
                                }
                            } else {
                                items(audioItems, key = { it.key }) { item ->
                                    val sel = if (item.existingAsset != null) {
                                        CustomPickerSelection.AssetItem(item.existingAsset)
                                    } else {
                                        CustomPickerSelection.DeviceUriItem(item)
                                    }
                                    val orderNum = selectedQueue.indexOf(sel).let { if (it >= 0) it + 1 else null }
                                    val durLabel = if (item.durationMs > 0L) {
                                        String.format(Locale.US, "%.1fs • %s Audio", item.durationMs / 1000f, item.sourceLabel)
                                    } else {
                                        "${item.sourceLabel} Audio"
                                    }
                                    CustomAudioListRow(
                                        title = item.displayName,
                                        subtitle = durLabel,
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
                                    modifier = Modifier.padding(top = 6.dp),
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
                                text = "Tap device clips to queue or open Phone Gallery",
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
                                        is CustomPickerSelection.DeviceUriItem -> item.entry.displayName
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
                                            is CustomPickerSelection.DeviceUriItem -> urisOut.add(Uri.parse(sel.entry.uriString))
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
                                text = if (selectedQueue.isEmpty()) "Browse Phone" else "Add (${selectedQueue.size})",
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
private fun CustomMediaGridTile(
    entry: DeviceMediaEntry,
    selectionOrder: Int?,
    onClick: () -> Unit,
) {
    val context = LocalContext.current
    val kairoColors = LocalKairoColors.current
    val isVideo = entry.mediaType == TrackType.VIDEO

    // Fast cached video thumbnail loader on Dispatchers.IO (no coil-video dependency needed)
    val thumbFile by produceState<File?>(
        initialValue = entry.thumbnailPath?.let(::File)?.takeIf { it.exists() },
        key1 = entry.uriString,
        key2 = isVideo,
    ) {
        if (value == null && isVideo) {
            value = KairoPickerMediaScanner.loadOrExtractVideoThumb(context, entry.uriString)
        }
    }

    val dataModel: Any? = when {
        thumbFile != null -> thumbFile
        !entry.thumbnailPath.isNullOrBlank() -> File(entry.thumbnailPath)
        !isVideo && (entry.uriString.startsWith("content://") || entry.uriString.startsWith("file://")) -> Uri.parse(entry.uriString)
        !isVideo -> File(entry.uriString)
        else -> null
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
        if (dataModel != null) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(dataModel)
                    .size(240, 240)
                    .crossfade(false)
                    .build(),
                contentDescription = entry.displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF1A1D26)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Rounded.Videocam,
                    contentDescription = entry.displayName,
                    tint = Color(0xFF6B7280),
                    modifier = Modifier.size(28.dp),
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(0.45f to Color.Transparent, 1.0f to Color(0xCC000000))),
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
                text = entry.displayName,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (isVideo && entry.durationMs > 0L) {
                val totalSec = (entry.durationMs / 1000L).coerceAtLeast(1L)
                val durText = if (totalSec >= 60L) {
                    String.format(Locale.US, "%d:%02d", totalSec / 60L, totalSec % 60L)
                } else {
                    String.format(Locale.US, "0:%02d", totalSec)
                }
                Text(
                    text = durText,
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
