package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import android.provider.DocumentsContract
import androidx.compose.ui.unit.dp
import com.example.data.local.ArtistMusicTrack
import com.example.ui.components.KairoMetricBadge
import com.example.ui.components.KairoSectionCard
import com.example.ui.theme.LocalKairoColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class LocalScannedAudioItem(
    val uri: Uri,
    val title: String,
    val subtitle: String,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KairoArtistMusicScreen(
    tracks: List<ArtistMusicTrack>,
    onSubmitTrack: (
        title: String,
        artistName: String,
        contactHandle: String,
        genre: String,
        bpm: Int,
        sourceUri: Uri,
        acceptedLegal: Boolean,
        onDone: () -> Unit,
    ) -> Unit,
    onRemoveTrack: (String) -> Unit,
    onUseTrackInProject: (ArtistMusicTrack) -> Unit,
    onOpenLegal: () -> Unit,
    onStatusToast: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var query by remember { mutableStateOf("") }
    var selectedGenre by remember { mutableStateOf("All") }
    var showSubmitSheet by remember { mutableStateOf(false) }

    // Submission sheet states
    var title by remember { mutableStateOf("") }
    var artistName by remember { mutableStateOf("") }
    var contactHandle by remember { mutableStateOf("@") }
    var genre by remember { mutableStateOf("Phonk") }
    var bpmText by remember { mutableStateOf("138") }
    var selectedAudio by remember { mutableStateOf<LocalScannedAudioItem?>(null) }
    var acceptedLegal by remember { mutableStateOf(false) }
    var showLegalNoticeDialog by remember { mutableStateOf(false) }

    var scannedDeviceAudio by remember { mutableStateOf<List<LocalScannedAudioItem>>(emptyList()) }
    var linkedFoldersCount by remember { mutableIntStateOf(0) }
    var folderReloadTrigger by remember { mutableIntStateOf(0) }

    // Folder picker (SAF OpenDocumentTree) — NEVER single-file explorer OpenDocument()
    val linkMusicFolderLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree(),
    ) { treeUri ->
        if (treeUri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    treeUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            }
            folderReloadTrigger++
            onStatusToast("Linked music folder into KAIRO Audio Directory")
        }
    }

    LaunchedEffect(showSubmitSheet, folderReloadTrigger) {
        if (showSubmitSheet) {
            val loaded = withContext(Dispatchers.IO) {
                val results = mutableListOf<LocalScannedAudioItem>()
                // 1. Persisted SAF folders
                val persisted = context.contentResolver.persistedUriPermissions.filter { it.isReadPermission }
                linkedFoldersCount = persisted.size
                persisted.forEach { perm ->
                    runCatching {
                        val rootId = DocumentsContract.getTreeDocumentId(perm.uri) ?: return@runCatching
                        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(perm.uri, rootId)
                        val docProj = arrayOf(
                            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                            DocumentsContract.Document.COLUMN_MIME_TYPE,
                        )
                        context.contentResolver.query(childrenUri, docProj, null, null, null)?.use { cursor ->
                            val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                            val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                            val mimeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                            var taken = 0
                            while (cursor.moveToNext() && taken < 60) {
                                if (idIdx < 0) continue
                                val childId = cursor.getString(idIdx) ?: continue
                                val mime = if (mimeIdx >= 0) cursor.getString(mimeIdx).orEmpty() else ""
                                val n = if (nameIdx >= 0) cursor.getString(nameIdx).orEmpty() else childId
                                if (mime != DocumentsContract.Document.MIME_TYPE_DIR &&
                                    (mime.startsWith("audio/") || n.endsWith(".mp3", true) || n.endsWith(".wav", true) || n.endsWith(".m4a", true) || n.endsWith(".ogg", true))
                                ) {
                                    val docUri = DocumentsContract.buildDocumentUriUsingTree(perm.uri, childId)
                                    results.add(
                                        LocalScannedAudioItem(
                                            uri = docUri,
                                            title = n,
                                            subtitle = "Linked Folder",
                                        ),
                                    )
                                    taken++
                                }
                            }
                        }
                    }
                }
                // 2. MediaStore accessible audio entries
                runCatching {
                    val proj = arrayOf(
                        MediaStore.Audio.Media._ID,
                        MediaStore.Audio.Media.DISPLAY_NAME,
                        MediaStore.Audio.Media.ARTIST,
                    )
                    context.contentResolver.query(
                        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                        proj,
                        null,
                        null,
                        "${MediaStore.Audio.Media.DATE_ADDED} DESC",
                    )?.use { cursor ->
                        val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                        val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME)
                        val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                        var count = 0
                        while (cursor.moveToNext() && count < 60) {
                            val id = cursor.getLong(idCol)
                            val name = cursor.getString(nameCol) ?: "Track_$id.mp3"
                            val artist = cursor.getString(artistCol)?.takeIf { it != "<unknown>" } ?: "Device Audio"
                            val uri = Uri.withAppendedPath(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id.toString())
                            results.add(LocalScannedAudioItem(uri = uri, title = name, subtitle = artist))
                            count++
                        }
                    }
                }
                results.distinctBy { it.uri.toString() }
            }
            scannedDeviceAudio = loaded
        }
    }

    val genres = remember(tracks) {
        listOf("All", "Phonk", "Electronic", "Anime / J-Pop", "Hip-Hop", "Cinematic", "Lo-Fi")
    }
    val filtered = remember(tracks, query, selectedGenre) {
        tracks.filter { tr ->
            val matchesGenre = selectedGenre == "All" ||
                tr.genre.contains(selectedGenre.substringBefore(" /"), ignoreCase = true)
            val matchesQuery = query.isBlank() ||
                tr.title.contains(query, ignoreCase = true) ||
                tr.artistName.contains(query, ignoreCase = true) ||
                tr.genre.contains(query, ignoreCase = true)
            matchesGenre && matchesQuery
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0B0D11)),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            KairoSectionCard(
                title = "Artists Music Directory",
                subtitle = "Licensed creator-ready tracks with auto BPM & beat markers. Zero copyright strikes inside KAIRO.",
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KairoMetricBadge("${tracks.size} Tracks Live", icon = Icons.Rounded.MusicNote)
                    KairoMetricBadge("Permanent Royalty-Free Sync", icon = Icons.Rounded.Verified)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { showSubmitSheet = true },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("open_submit_artist_music_button"),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Submit Your Music")
                    }
                    OutlinedButton(
                        onClick = onOpenLegal,
                        modifier = Modifier.testTag("artist_music_legal_button"),
                    ) {
                        Icon(Icons.Rounded.Gavel, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Legal Notice")
                    }
                }
            }
        }

        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                placeholder = { Text("Search tracks, artists, BPM or genre...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("artist_music_search_input"),
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                genres.forEach { g ->
                    FilterChip(
                        selected = selectedGenre == g,
                        onClick = { selectedGenre = g },
                        label = { Text(g) },
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                KairoSectionCard(
                    title = "No matching tracks",
                    subtitle = "Clear your filter or submit your own original track above.",
                ) {}
            }
        } else {
            items(filtered, key = { it.id }) { track ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFF141820),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF232A38)),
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
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0xFF00E5FF).copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        Icons.Rounded.GraphicEq,
                                        contentDescription = null,
                                        tint = Color(0xFF00E5FF),
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        track.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        "${track.artistName} (${track.contactHandle}) • ${track.genre}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFF9AA3B5),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            if (!track.isBuiltInStarter) {
                                IconButton(onClick = { onRemoveTrack(track.id) }) {
                                    Icon(
                                        Icons.Rounded.Delete,
                                        contentDescription = "Delete track",
                                        tint = Color(0xFF9AA3B5),
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                KairoMetricBadge("${track.bpm} BPM")
                                KairoMetricBadge("${track.beatOffsetsMs.size} Beats")
                                if (track.isBuiltInStarter) {
                                    KairoMetricBadge("Starter")
                                }
                            }
                            Button(
                                onClick = { onUseTrackInProject(track) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF00E5FF),
                                    contentColor = Color(0xFF061018),
                                ),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("use_artist_track_${track.id}"),
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Use in Edit", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSubmitSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showSubmitSheet = false },
            sheetState = sheetState,
            containerColor = Color(0xFF141820),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    "Publish to KAIRO Artists Music Directory",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                )
                Text(
                    "Your track is scanned by KAIRO Anti-Virus Shield, auto-indexed with BPM beat markers, and stored inside the app's music directory.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF9AA3B5),
                )

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Track Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("artist_track_title_input"),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = artistName,
                        onValueChange = { artistName = it },
                        label = { Text("Artist / Producer Name") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("artist_name_input"),
                    )
                    OutlinedTextField(
                        value = contactHandle,
                        onValueChange = { contactHandle = it },
                        label = { Text("Social Handle") },
                        singleLine = true,
                        modifier = Modifier.weight(0.8f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = bpmText,
                        onValueChange = { bpmText = it.filter { ch -> ch.isDigit() }.take(3) },
                        label = { Text("BPM (or Auto)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.width(120.dp),
                    )
                    Row(
                        modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf("Phonk", "Electronic", "Anime / J-Pop", "Hip-Hop", "Cinematic", "Lo-Fi").forEach { g ->
                            FilterChip(
                                selected = genre == g,
                                onClick = { genre = g },
                                label = { Text(g) },
                            )
                        }
                    }
                }

                // In-app Audio Selector (linked folders + device MediaStore audio — zero OpenDocument explorer)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "Select Audio File (${scannedDeviceAudio.size} found)",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                    )
                    OutlinedButton(
                        onClick = { linkMusicFolderLauncher.launch(null) },
                        modifier = Modifier.testTag("artist_link_music_folder_button"),
                    ) {
                        Icon(Icons.Rounded.CreateNewFolder, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Link Folder ($linkedFoldersCount)")
                    }
                }

                if (scannedDeviceAudio.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF1B202C),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            "No audio files detected yet. Tap 'Link Folder' above to grant access to your Music or Downloads folder—we will never open the raw file explorer for picking tracks.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF9AA3B5),
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                } else {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        scannedDeviceAudio.take(6).forEach { item ->
                            val isSelected = selectedAudio?.uri == item.uri
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isSelected) Color(0xFF00E5FF).copy(alpha = 0.16f) else Color(0xFF1B202C))
                                    .border(
                                        1.dp,
                                        if (isSelected) Color(0xFF00E5FF) else Color(0xFF283042),
                                        RoundedCornerShape(10.dp),
                                    )
                                    .clickable {
                                        selectedAudio = item
                                        if (title.isBlank()) {
                                            title = item.title.substringBeforeLast('.')
                                        }
                                    }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.AudioFile,
                                    contentDescription = null,
                                    tint = if (isSelected) Color(0xFF00E5FF) else Color(0xFF9AA3B5),
                                    modifier = Modifier.size(20.dp),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.title, style = MaterialTheme.typography.bodyMedium, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(item.subtitle, style = MaterialTheme.typography.bodySmall, color = Color(0xFF9AA3B5))
                                }
                            }
                        }
                    }
                }

                // Mandatory Artist Legal Distribution Notice
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF19202D),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF2B3548)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                "Mandatory Artist Legal Notice",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color(0xFF00E5FF),
                            )
                            TextButton(onClick = { showLegalNoticeDialog = true }) {
                                Text("Read Full License")
                            }
                        }
                        Text(
                            "I confirm I own 100% of the master & composition rights to this audio (no uncleared samples) and grant KAIRO creators a permanent, royalty-free synchronization license to use this track inside KAIRO edits with attribution. DMCA/takedowns: kaydankotze17@gmail.com.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFD0D6E2),
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { acceptedLegal = !acceptedLegal },
                        ) {
                            Checkbox(
                                checked = acceptedLegal,
                                onCheckedChange = { acceptedLegal = it },
                                modifier = Modifier.testTag("artist_legal_checkbox"),
                            )
                            Text(
                                "I agree to the KAIRO Artist Music Distribution License",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                            )
                        }
                    }
                }

                Button(
                    onClick = {
                        val audio = selectedAudio
                        if (audio == null) {
                            onStatusToast("Select an audio file first (link a folder above if empty)")
                            return@Button
                        }
                        val parsedBpm = bpmText.toIntOrNull() ?: 136
                        scope.launch {
                            onSubmitTrack(
                                title,
                                artistName,
                                contactHandle,
                                genre,
                                parsedBpm,
                                audio.uri,
                                acceptedLegal,
                            ) {
                                showSubmitSheet = false
                                title = ""
                                artistName = ""
                                selectedAudio = null
                                acceptedLegal = false
                            }
                        }
                    },
                    enabled = acceptedLegal && title.isNotBlank() && artistName.isNotBlank() && selectedAudio != null,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF00E5FF),
                        contentColor = Color(0xFF061018),
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("submit_artist_music_button"),
                ) {
                    Text("Scan & Publish to Music Directory", fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }

    if (showLegalNoticeDialog) {
        AlertDialog(
            onDismissRequest = { showLegalNoticeDialog = false },
            title = { Text("KAIRO Artist Music Distribution License") },
            text = {
                Text(
                    "1. Permanent Free Studio: KAIRO imposes zero subscriptions or trials.\n" +
                        "2. Original Ownership Warranty: You represent that this recording and composition are original or 100% cleared.\n" +
                        "3. Creator Sync Grant: You grant KAIRO users a non-exclusive, worldwide, royalty-free right to pair your track with video edits and export/share them with artist attribution.\n" +
                        "4. Revocation / Copyright Claims: Email kaydankotze17@gmail.com to update attribution or request takedown.",
                    style = MaterialTheme.typography.bodySmall,
                )
            },
            confirmButton = {
                TextButton(onClick = { showLegalNoticeDialog = false }) { Text("Close") }
            },
        )
    }
}
