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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Publish
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.model.AspectRatioPreset
import com.example.core.model.EffectNode
import com.example.core.model.EffectType
import com.example.core.model.TextLayerConfig
import com.example.core.model.TimelineClip
import com.example.core.model.TimelineProjectDocument
import com.example.core.model.TrackType
import com.example.data.local.DiscordChatMessage
import com.example.data.local.DiscordServerInfo
import com.example.data.local.InAppCreatorProfile
import com.example.data.local.ProjectEntity
import com.example.data.remote.CloudCommunityPost
import com.example.data.remote.CloudTemplateListing
import com.example.ui.components.GoogleSignInGateCard
import com.example.ui.components.KairoMetricBadge
import com.example.ui.components.KairoSectionCard
import com.example.ui.components.formatTimecode
import com.example.ui.theme.LocalKairoColors
import com.example.ui.viewmodel.CloudEcosystemViewModel
import com.example.ui.viewmodel.CloudUiState
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private data class BuiltInTemplatePack(
    val id: String,
    val title: String,
    val category: String,
    val summary: String,
    val document: TimelineProjectDocument,
)

private fun builtInStarterTemplates(): List<BuiltInTemplatePack> = listOf(
    BuiltInTemplatePack(
        id = "starter_amv_cyber",
        title = "Cyberpunk AMV Beat Cut",
        category = "AMV Template",
        summary = "140 BPM • 60fps • Kinetic Manga Flash & Beat Shake slots",
        document = TimelineProjectDocument(
            title = "Cyberpunk AMV",
            aspectRatio = AspectRatioPreset.RATIO_16_9,
            targetFps = 60,
            isAmvProject = true,
            bpm = 140f,
            clips = listOf(
                TimelineClip(
                    trackId = "track_text",
                    title = "AMV DROP INTRO",
                    mediaType = TrackType.TEXT,
                    startTimeMs = 0L,
                    durationMs = 3000L,
                    textConfig = TextLayerConfig(text = "KAIRO // OVERDRIVE", animationPreset = "Glitch Pop"),
                    effects = listOf(EffectNode(type = EffectType.MANGA_FLASH, intensity = 0.75f)),
                )
            ),
        ),
    ),
    BuiltInTemplatePack(
        id = "starter_reels_kinetic",
        title = "Vertical Kinetic Title 9:16",
        category = "Text Anim",
        summary = "1080×1920 • 30fps • Glow Pulse kinetic typography starter",
        document = TimelineProjectDocument(
            title = "Vertical Reel Edit",
            aspectRatio = AspectRatioPreset.RATIO_9_16,
            targetFps = 30,
            targetWidth = 1080,
            targetHeight = 1920,
            clips = listOf(
                TimelineClip(
                    trackId = "track_text",
                    title = "VERTICAL HOOK",
                    mediaType = TrackType.TEXT,
                    startTimeMs = 0L,
                    durationMs = 3500L,
                    textConfig = TextLayerConfig(text = "WATCH THIS CUT", animationPreset = "Glow Pulse", wordByWordCaptions = true),
                )
            ),
        ),
    ),
)

@Composable
fun TemplatesScreen(
    localProjects: List<ProjectEntity>,
    cloudVm: CloudEcosystemViewModel?,
    onSignInClick: (onDone: () -> Unit, onErr: (String) -> Unit) -> Unit,
    onImportLocalTemplate: (title: String, payloadJson: String) -> Unit,
    onOpenedProject: (String) -> Unit,
    onStatusToast: (String) -> Unit,
) {
    val json = remember { Json { encodeDefaults = true } }
    val starterPacks = remember { builtInStarterTemplates() }
    var categoryFilter by remember { mutableStateOf("All") }
    var search by remember { mutableStateOf("") }
    var showPublishDialog by remember { mutableStateOf(false) }
    var rateTarget by remember { mutableStateOf<CloudTemplateListing?>(null) }
    var detailTarget by remember { mutableStateOf<CloudTemplateListing?>(null) }

    val templatesState = cloudVm?.templatesState?.collectAsStateWithLifecycle()?.value
    val templateReviewsState = cloudVm?.selectedTemplateReviews?.collectAsStateWithLifecycle()?.value
    if (cloudVm != null) {
        val msg by cloudVm.actionMessage.collectAsStateWithLifecycle()
        LaunchedEffect(msg) {
            msg?.let {
                onStatusToast(it)
                cloudVm.clearMessage()
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Template Marketplace", style = MaterialTheme.typography.headlineMedium)
                    Text("Starter cuts, AMV packs & creator-published Firestore templates", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (cloudVm != null && localProjects.isNotEmpty()) {
                    Button(
                        onClick = { showPublishDialog = true },
                        modifier = Modifier.testTag("publish_template_button"),
                    ) {
                        Icon(Icons.Rounded.Publish, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Publish")
                    }
                }
            }
        }

        // Offline Starter Packs (always available)
        item {
            KairoSectionCard(title = "Bundled Offline Starter Packs", subtitle = "Available anytime without network") {
                starterPacks.forEach { pack ->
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
                            Text(pack.title, style = MaterialTheme.typography.titleSmall)
                            Text(pack.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Button(
                            onClick = { onImportLocalTemplate(pack.title, json.encodeToString(pack.document)) },
                            modifier = Modifier.testTag("use_starter_${pack.id}"),
                        ) {
                            Text("Use Cut")
                        }
                    }
                }
            }
        }

        if (cloudVm == null) {
            item {
                GoogleSignInGateCard(
                    featureTitle = "Community Template Marketplace",
                    featureDescription = "Sign in with Google to browse creator templates, rate downloads, and publish your own timeline presets.",
                    onSignInClick = onSignInClick,
                )
            }
        } else {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        placeholder = { Text("Filter community templates...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("templates_search_input"),
                    )
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("All", "AMV Template", "Project Template", "Effect Pack", "Colour LUT", "Text Anim").forEach { cat ->
                            FilterChip(selected = categoryFilter == cat, onClick = { categoryFilter = cat }, label = { Text(cat) })
                        }
                    }
                }
            }

            when (val st = templatesState ?: CloudUiState.Loading) {
                is CloudUiState.Loading -> item { CircularProgressIndicator() }
                is CloudUiState.Error -> item {
                    KairoSectionCard(title = "Marketplace Unavailable") {
                        Text(st.message, style = MaterialTheme.typography.bodySmall, color = LocalKairoColors.current.error)
                    }
                }
                is CloudUiState.Success -> {
                    val itemsFiltered = st.data.filter { tpl ->
                        (categoryFilter == "All" || tpl.category == categoryFilter) &&
                            (search.isBlank() || tpl.title.contains(search, ignoreCase = true) || tpl.description.contains(search, ignoreCase = true))
                    }
                    if (itemsFiltered.isEmpty()) {
                        item {
                            KairoSectionCard(title = "No Cloud Templates Found", subtitle = "Publish one of your KAIRO Studio projects to kick off the catalog.") {}
                        }
                    } else {
                        items(itemsFiltered, key = { it.id }) { tpl ->
                            val avgRating = if (tpl.ratingCount > 0) String.format("%.1f", tpl.ratingSum.toFloat() / tpl.ratingCount) else "New"
                            KairoSectionCard(
                                title = tpl.title,
                                subtitle = "by ${tpl.authorName} • ${tpl.category} • v${tpl.version}",
                                trailing = { KairoMetricBadge("$avgRating ★", accent = MaterialTheme.colorScheme.secondary) },
                            ) {
                                Text(tpl.description, style = MaterialTheme.typography.bodySmall)
                                Text(tpl.previewSummary, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { cloudVm.downloadTemplateToLocal(tpl, onOpenedProject) },
                                        modifier = Modifier.weight(1f).testTag("download_template_${tpl.id}"),
                                    ) {
                                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Use (${tpl.downloadCount})")
                                    }
                                    OutlinedButton(onClick = {
                                        detailTarget = tpl
                                        cloudVm.selectTemplateForDetails(tpl.id)
                                    }) {
                                        Text("Details")
                                    }
                                    OutlinedButton(onClick = { rateTarget = tpl }) {
                                        Icon(Icons.Rounded.Star, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Rate")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPublishDialog && cloudVm != null && localProjects.isNotEmpty()) {
        var selectedProject by remember { mutableStateOf(localProjects.first()) }
        var desc by remember { mutableStateOf("Reusable KAIRO timeline cut and shader configuration.") }
        var cat by remember { mutableStateOf("AMV Template") }
        AlertDialog(
            onDismissRequest = { showPublishDialog = false },
            title = { Text("Publish Project as Template") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        localProjects.take(6).forEach { p ->
                            FilterChip(selected = selectedProject.id == p.id, onClick = { selectedProject = p }, label = { Text(p.title) })
                        }
                    }
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("AMV Template", "Project Template", "Effect Pack", "Colour LUT").forEach { c ->
                            FilterChip(selected = cat == c, onClick = { cat = c }, label = { Text(c) })
                        }
                    }
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    cloudVm.publishProjectAsTemplate(selectedProject, desc, cat)
                    showPublishDialog = false
                }) { Text("Publish") }
            },
            dismissButton = { TextButton(onClick = { showPublishDialog = false }) { Text("Cancel") } },
        )
    }

    rateTarget?.let { tpl ->
        if (cloudVm != null) {
            var stars by remember { mutableStateOf(5) }
            var comment by remember { mutableStateOf("Clean pacing and shaders!") }
            AlertDialog(
                onDismissRequest = { rateTarget = null },
                title = { Text("Review ${tpl.title}") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            (1..5).forEach { s ->
                                FilterChip(selected = stars == s, onClick = { stars = s }, label = { Text("${s}★") })
                            }
                        }
                        OutlinedTextField(value = comment, onValueChange = { comment = it }, label = { Text("Review comment") }, modifier = Modifier.fillMaxWidth())
                    }
                },
                confirmButton = {
                    Button(onClick = {
                        cloudVm.rateTemplate(tpl.id, stars, comment)
                        rateTarget = null
                    }) { Text("Submit") }
                },
                dismissButton = { TextButton(onClick = { rateTarget = null }) { Text("Cancel") } },
            )
        }
    }

    detailTarget?.let { tpl ->
        if (cloudVm != null) {
            AlertDialog(
                onDismissRequest = {
                    detailTarget = null
                    cloudVm.selectTemplateForDetails(null)
                },
                title = { Text("${tpl.title} • v${tpl.version}") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Author: ${tpl.authorName} • Category: ${tpl.category}", style = MaterialTheme.typography.labelLarge)
                        Text("License: ${tpl.licenseName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                        Text("Min Engine API: ${tpl.minEngineApi}", style = MaterialTheme.typography.bodySmall)
                        Text("Changelog: ${tpl.changelog}", style = MaterialTheme.typography.bodySmall)
                        Text("Reviews:", style = MaterialTheme.typography.labelLarge)
                        when (val rst = templateReviewsState) {
                            is CloudUiState.Loading -> CircularProgressIndicator()
                            is CloudUiState.Error -> Text(rst.message, color = LocalKairoColors.current.error, style = MaterialTheme.typography.bodySmall)
                            is CloudUiState.Success -> {
                                if (rst.data.isEmpty()) {
                                    Text("No user reviews yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                } else {
                                    rst.data.take(6).forEach { rev ->
                                        Text("${rev.stars}★ ${rev.authorName}: ${rev.comment}", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                            null -> Unit
                        }
                    }
                },
                confirmButton = {
                    Button(onClick = {
                        cloudVm.downloadTemplateToLocal(tpl, onOpenedProject)
                        detailTarget = null
                        cloudVm.selectTemplateForDetails(null)
                    }) { Text("Use Template") }
                },
                dismissButton = {
                    TextButton(onClick = {
                        detailTarget = null
                        cloudVm.selectTemplateForDetails(null)
                    }) { Text("Close") }
                },
            )
        }
    }
}

@Composable
fun CommunityScreen(
    cloudVm: CloudEcosystemViewModel?,
    onSignInClick: (onDone: () -> Unit, onErr: (String) -> Unit) -> Unit,
    onStatusToast: (String) -> Unit,
    discordServers: List<DiscordServerInfo> = emptyList(),
    discordMessages: List<DiscordChatMessage> = emptyList(),
    creatorDirectory: List<InAppCreatorProfile> = emptyList(),
    onPostDiscordMessage: (serverId: String, channelId: String, body: String, remixCode: String) -> Unit = { _, _, _, _ -> },
    onReactDiscordMessage: (String) -> Unit = {},
    onImportRemixCode: (String) -> Unit = {},
    onOpenTeams: () -> Unit = {},
    onOpenArtistMusic: () -> Unit = {},
) {
    var hubMode by remember { mutableStateOf("Discord") }

    // Discord Server & Channel states
    var selectedServerId by remember(discordServers) {
        mutableStateOf(discordServers.firstOrNull()?.id ?: "srv_official")
    }
    val activeServer = discordServers.firstOrNull { it.id == selectedServerId } ?: discordServers.firstOrNull()
    var selectedChannelId by remember(activeServer?.id) {
        mutableStateOf(activeServer?.channels?.firstOrNull()?.id ?: "ch_welcome")
    }
    val activeChannel = activeServer?.channels?.firstOrNull { it.id == selectedChannelId }
        ?: activeServer?.channels?.firstOrNull()
    var composerText by remember { mutableStateOf("") }
    var composerRemixCode by remember { mutableStateOf("") }
    var showRemixInput by remember { mutableStateOf(false) }

    val density = LocalDensity.current
    val isImeVisible = WindowInsets.ime.getBottom(density) > 0
    var composerFocused by remember { mutableStateOf(false) }
    val compactTopChrome = isImeVisible || composerFocused

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0B0D11))
            .imePadding(),
    ) {
        // Top Segmented Switcher: Discord Channels | Creators & Collab | Cloud Feed
        if (!compactTopChrome) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(
                    Triple("Discord", "Discord", Icons.Rounded.Forum),
                    Triple("Creators", "Creators", Icons.Rounded.Groups),
                    Triple("Cloud", "Cloud Feed", Icons.Rounded.CloudUpload),
                ).forEach { (id, label, icon) ->
                    FilterChip(
                        selected = hubMode == id,
                        onClick = { hubMode = id },
                        leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text(label) },
                        modifier = Modifier.testTag("community_mode_$id"),
                    )
                }
            }
        }

        when (hubMode) {
            "Discord" -> {
                val channelMessages = remember(discordMessages, activeServer?.id, activeChannel?.id) {
                    discordMessages.filter {
                        it.channelId == (activeChannel?.id ?: selectedChannelId)
                    }
                }
                val listState = rememberLazyListState()
                val scope = rememberCoroutineScope()

                LaunchedEffect(channelMessages.size, activeChannel?.id, compactTopChrome) {
                    if (channelMessages.isNotEmpty()) {
                        listState.animateScrollToItem(channelMessages.lastIndex)
                    }
                }

                val context = LocalContext.current
                Column(modifier = Modifier.fillMaxSize()) {
                    if (!compactTopChrome) {
                        // Compact Velvet & Midnight Discord invite bar so messages remain front and center
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 3.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(Color(0xFF1D113A), Color(0xFF0E1A2F), Color(0xFF083A4E)),
                                    ),
                                )
                                .border(1.dp, Color(0xFFA78BFA).copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    text = "Velvet & Midnight Discord",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "Tutorials, hangouts & editing friends",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFD1D5DF),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Button(
                                onClick = {
                                    runCatching {
                                        context.startActivity(
                                            Intent(Intent.ACTION_VIEW, Uri.parse(com.example.data.local.KAIRO_VELVET_MIDNIGHT_DISCORD_URL)),
                                        )
                                    }.onFailure {
                                        onStatusToast("Discord link: ${com.example.data.local.KAIRO_VELVET_MIDNIGHT_DISCORD_URL}")
                                    }
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF00E5FF),
                                    contentColor = Color(0xFF061018),
                                ),
                                modifier = Modifier.height(32.dp).testTag("join_velvet_midnight_discord_button"),
                            ) {
                                Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(13.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Join", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        // Compact Server + Channel Strip
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 14.dp, vertical = 3.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            discordServers.forEach { srv ->
                                val selected = srv.id == activeServer?.id
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) Color(0xFF00E5FF).copy(alpha = 0.16f) else Color(0xFF141820),
                                    border = BorderStroke(1.dp, if (selected) Color(0xFF00E5FF) else Color(0xFF232A38)),
                                    modifier = Modifier
                                        .clickable {
                                            selectedServerId = srv.id
                                            selectedChannelId = srv.channels.firstOrNull()?.id ?: selectedChannelId
                                        }
                                        .testTag("discord_server_${srv.id}"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        Text(
                                            srv.badge,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (selected) Color(0xFF00E5FF) else Color(0xFF9AA3B5),
                                        )
                                        Text(srv.name, style = MaterialTheme.typography.labelMedium, color = Color.White, maxLines = 1)
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 14.dp, vertical = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            activeServer?.channels.orEmpty().forEach { ch ->
                                FilterChip(
                                    selected = ch.id == activeChannel?.id,
                                    onClick = { selectedChannelId = ch.id },
                                    label = { Text("#${ch.name}", fontSize = 12.sp) },
                                    modifier = Modifier.height(30.dp).testTag("discord_channel_${ch.id}"),
                                )
                            }
                        }
                    } else {
                        // Ultra-compact single line channel context when keyboard is open
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFF12151C))
                                .padding(horizontal = 14.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "${activeServer?.name ?: "Discord"} • #${activeChannel?.name ?: "chat"}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF00E5FF),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${channelMessages.size} msg(s)",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF9AA3B5),
                            )
                        }
                    }

                    // Messages Feed (auto-scrolls to newest so replies & system messages stay visible above keyboard)
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (channelMessages.isEmpty()) {
                            item {
                                KairoSectionCard(
                                    title = "Quiet in #${activeChannel?.name ?: "channel"}",
                                    subtitle = "Drop a message, editing tip, or paste a KAIRO-RMX remix code below!",
                                ) {}
                            }
                        } else {
                            items(channelMessages, key = { it.id }) { msg ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = Color(0xFF141820),
                                    border = BorderStroke(1.dp, Color(0xFF232A38)),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(11.dp),
                                        verticalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                Text(msg.authorName, style = MaterialTheme.typography.labelLarge, color = Color.White, fontWeight = FontWeight.SemiBold)
                                                KairoMetricBadge(msg.authorBadge)
                                            }
                                            TextButton(
                                                onClick = { onReactDiscordMessage(msg.id) },
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                            ) {
                                                Icon(Icons.Rounded.ThumbUp, contentDescription = "React", modifier = Modifier.size(14.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("${msg.reactionsCount}")
                                            }
                                        }
                                        Text(msg.body, style = MaterialTheme.typography.bodyMedium, color = Color(0xFFE2E8F0))
                                        if (msg.attachmentSummary.isNotBlank()) {
                                            Text(
                                                msg.attachmentSummary,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color(0xFF9AA3B5),
                                            )
                                        }
                                        if (msg.remixCode.startsWith("KAIRO-RMX:")) {
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = Color(0xFF00E5FF).copy(alpha = 0.12f),
                                                border = BorderStroke(1.dp, Color(0xFF00E5FF).copy(alpha = 0.45f)),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable { onImportRemixCode(msg.remixCode) },
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    Text(
                                                        "Interactive Remix Timeline • ${msg.remixCode.take(24)}...",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = Color(0xFF00E5FF),
                                                    )
                                                    Text("Import Edit", style = MaterialTheme.typography.labelMedium, color = Color.White, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Bottom Chat Composer pinned cleanly above keyboard & bottom navigation bar
                    Surface(
                        color = Color(0xFF141820),
                        border = BorderStroke(1.dp, Color(0xFF232A38)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding(),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            if (showRemixInput) {
                                OutlinedTextField(
                                    value = composerRemixCode,
                                    onValueChange = { composerRemixCode = it },
                                    label = { Text("Attach KAIRO-RMX:... remix code (optional)") },
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = Color.White,
                                        unfocusedTextColor = Color.White,
                                        focusedBorderColor = Color(0xFF00E5FF),
                                        unfocusedBorderColor = Color(0xFF2B3445),
                                        cursorColor = Color(0xFF00E5FF),
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .onFocusChanged { composerFocused = it.isFocused },
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                TextButton(onClick = { showRemixInput = !showRemixInput }) {
                                    Text(if (showRemixInput) "-RMX" else "+RMX", color = Color(0xFF00E5FF))
                                }
                                OutlinedTextField(
                                    value = composerText,
                                    onValueChange = { composerText = it },
                                    placeholder = { Text("Message #${activeChannel?.name ?: "channel"}", color = Color(0xFF8C95A8)) },
                                    singleLine = false,
                                    maxLines = 3,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = Color.White,
                                        unfocusedTextColor = Color.White,
                                        focusedBorderColor = Color(0xFF00E5FF),
                                        unfocusedBorderColor = Color(0xFF2B3445),
                                        cursorColor = Color(0xFF00E5FF),
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .onFocusChanged { focusState ->
                                            composerFocused = focusState.isFocused
                                            if (focusState.isFocused && channelMessages.isNotEmpty()) {
                                                scope.launch { listState.animateScrollToItem(channelMessages.lastIndex) }
                                            }
                                        }
                                        .testTag("discord_composer_input"),
                                )
                                IconButton(
                                    onClick = {
                                        val srv = activeServer?.id ?: selectedServerId
                                        val ch = activeChannel?.id ?: selectedChannelId
                                        if (composerText.isNotBlank() || composerRemixCode.isNotBlank()) {
                                            onPostDiscordMessage(srv, ch, composerText, composerRemixCode)
                                            composerText = ""
                                            composerRemixCode = ""
                                            showRemixInput = false
                                        }
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(CircleShape)
                                        .background(Color(0xFF00E5FF))
                                        .testTag("discord_send_button"),
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send", tint = Color(0xFF061018))
                                }
                            }
                        }
                    }
                }
            }

            "Creators" -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item {
                        KairoSectionCard(
                            title = "In-App Creators & Collaboration",
                            subtitle = "Team up for MEPs, co-edit timelines, and pull original soundtracks from independent artists.",
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = onOpenTeams,
                                    modifier = Modifier.weight(1f).testTag("creators_open_teams_button"),
                                ) {
                                    Icon(Icons.Rounded.Groups, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Collab Teams")
                                }
                                OutlinedButton(
                                    onClick = onOpenArtistMusic,
                                    modifier = Modifier.weight(1f).testTag("creators_open_music_button"),
                                ) {
                                    Icon(Icons.Rounded.MusicNote, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Artists Music")
                                }
                            }
                        }
                    }

                    items(creatorDirectory, key = { it.handle }) { creator ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color(0xFF141820),
                            border = BorderStroke(1.dp, Color(0xFF232A38)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(creator.displayName, style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
                                        if (creator.verifiedArtist) {
                                            Icon(Icons.Rounded.Verified, contentDescription = "Verified Creator", tint = Color(0xFF00E5FF), modifier = Modifier.size(16.dp))
                                        }
                                    }
                                    KairoMetricBadge(creator.followersLabel)
                                }
                                Text("${creator.handle} • ${creator.specialty}", style = MaterialTheme.typography.bodySmall, color = Color(0xFF9AA3B5))
                                Text("Signature Recipe: ${creator.featuredRecipe}", style = MaterialTheme.typography.labelMedium, color = Color(0xFF00E5FF))
                            }
                        }
                    }
                }
            }

            else -> {
                if (cloudVm == null) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        GoogleSignInGateCard(
                            featureTitle = "Cloud Community Showcase",
                            featureDescription = "Sign in with Google to publish showcase posts, likes, comments, and bookmarks synced via Firestore.",
                            onSignInClick = onSignInClick,
                        )
                    }
                    return
                }

                val msg by cloudVm.actionMessage.collectAsStateWithLifecycle()
                LaunchedEffect(msg) {
                    msg?.let {
                        onStatusToast(it)
                        cloudVm.clearMessage()
                    }
                }

                val postsState by cloudVm.postsState.collectAsStateWithLifecycle()
                val bookmarks by cloudVm.bookmarksState.collectAsStateWithLifecycle()
                val commentsState by cloudVm.selectedPostComments.collectAsStateWithLifecycle()

                var category by remember { mutableStateOf("All") }
                var searchQuery by remember { mutableStateOf("") }
                var challengeFilter by remember { mutableStateOf("All") }
                var showCreatePost by remember { mutableStateOf(false) }
                var activeCommentPost by remember { mutableStateOf<CloudCommunityPost?>(null) }
                var reportPost by remember { mutableStateOf<CloudCommunityPost?>(null) }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Community Showcase", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                                Text("Edits, AMVs, tutorials & weekly shader challenges", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Button(onClick = { showCreatePost = true }, modifier = Modifier.testTag("community_new_post_button")) {
                                Text("Post Edit")
                            }
                        }
                    }

                    item {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Search posts, tags, FX recipes...") },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("community_search_input"),
                        )
                    }

                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("All", "Edit Showcase", "AMV", "Tutorial", "Challenge", "Discussion").forEach { c ->
                                    FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c) })
                                }
                            }
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("All", "#AMVWeekly", "#VelocityEdit", "#ShaderLab", "#KineticType").forEach { tag ->
                                    FilterChip(
                                        selected = challengeFilter == tag,
                                        onClick = { challengeFilter = tag },
                                        label = { Text(if (tag == "All") "All Challenges" else tag) },
                                    )
                                }
                            }
                        }
                    }

                    when (val st = postsState) {
                        is CloudUiState.Loading -> item { CircularProgressIndicator() }
                        is CloudUiState.Error -> item {
                            KairoSectionCard(title = "Community Error") { Text(st.message, color = LocalKairoColors.current.error) }
                        }
                        is CloudUiState.Success -> {
                            val filtered = st.data.filter { post ->
                                (category == "All" || post.category == category) &&
                                    (challengeFilter == "All" || post.challengeTag.equals(challengeFilter, ignoreCase = true)) &&
                                    (searchQuery.isBlank() ||
                                        post.title.contains(searchQuery, ignoreCase = true) ||
                                        post.caption.contains(searchQuery, ignoreCase = true) ||
                                        post.recipeSummary.contains(searchQuery, ignoreCase = true) ||
                                        post.tagsCsv.contains(searchQuery, ignoreCase = true))
                            }
                            if (filtered.isEmpty()) {
                                item {
                                    KairoSectionCard(title = "Be the First to Post", subtitle = "Share your timeline recipe or AMV drop with the community.") {}
                                }
                            } else {
                                items(filtered, key = { it.id }) { post ->
                                    val bookmarked = post.id in bookmarks
                                    KairoSectionCard(
                                        title = post.title,
                                        subtitle = "${post.authorName} (${post.authorHandle}) • ${post.category} • ${post.aspectRatio}",
                                        trailing = { KairoMetricBadge(post.challengeTag.ifBlank { post.aspectRatio }) },
                                    ) {
                                        Text(post.caption, style = MaterialTheme.typography.bodyMedium)
                                        if (post.recipeSummary.isNotBlank()) {
                                            Text("FX Recipe: ${post.recipeSummary}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Row {
                                                TextButton(onClick = { cloudVm.toggleLike(post) }, modifier = Modifier.testTag("like_post_${post.id}")) {
                                                    Icon(Icons.Rounded.Favorite, contentDescription = "Like", modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("${post.likeCount}")
                                                }
                                                TextButton(onClick = {
                                                    activeCommentPost = post
                                                    cloudVm.selectPostForComments(post.id)
                                                }) {
                                                    Icon(Icons.Rounded.ChatBubbleOutline, contentDescription = "Comments", modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("${post.commentCount}")
                                                }
                                            }
                                            Row {
                                                IconButton(onClick = { cloudVm.toggleBookmark(post) }) {
                                                    Icon(
                                                        if (bookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                                        contentDescription = "Bookmark",
                                                        tint = if (bookmarked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    )
                                                }
                                                IconButton(onClick = { reportPost = post }) {
                                                    Icon(Icons.Rounded.Flag, contentDescription = "Report post")
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (showCreatePost) {
                    var title by remember { mutableStateOf("") }
                    var caption by remember { mutableStateOf("") }
                    var cat by remember { mutableStateOf("AMV") }
                    var recipe by remember { mutableStateOf("Manga Flash + Beat Shake + Arctic Chrome LUT") }
                    var challengeTag by remember { mutableStateOf("#AMVWeekly") }
                    AlertDialog(
                        onDismissRequest = { showCreatePost = false },
                        title = { Text("Publish Community Post") },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("post_title_input"))
                                OutlinedTextField(value = caption, onValueChange = { caption = it }, label = { Text("Caption / Notes") }, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = recipe, onValueChange = { recipe = it }, label = { Text("FX Recipe Summary") }, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = challengeTag, onValueChange = { challengeTag = it }, label = { Text("Challenge Tag (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf("Edit Showcase", "AMV", "Tutorial", "Challenge", "Discussion").forEach { c ->
                                        FilterChip(selected = cat == c, onClick = { cat = c }, label = { Text(c) })
                                    }
                                }
                            }
                        },
                        confirmButton = {
                            Button(onClick = {
                                cloudVm.publishShowcasePost(title, caption, cat, "16:9", "kairo,amv", recipe, challengeTag)
                                showCreatePost = false
                            }, modifier = Modifier.testTag("confirm_publish_post_button")) { Text("Publish") }
                        },
                        dismissButton = { TextButton(onClick = { showCreatePost = false }) { Text("Cancel") } },
                    )
                }

                activeCommentPost?.let { post ->
                    var commentInput by remember { mutableStateOf("") }
                    AlertDialog(
                        onDismissRequest = {
                            activeCommentPost = null
                            cloudVm.selectPostForComments(null)
                        },
                        title = { Text("Comments: ${post.title}") },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                when (val cst = commentsState) {
                                    is CloudUiState.Loading -> CircularProgressIndicator()
                                    is CloudUiState.Error -> Text(cst.message, color = LocalKairoColors.current.error)
                                    is CloudUiState.Success -> {
                                        if (cst.data.isEmpty()) Text("No comments yet.", style = MaterialTheme.typography.bodySmall)
                                        cst.data.take(8).forEach { c ->
                                            Text("${c.authorName}: ${c.body}", style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                }
                                OutlinedTextField(value = commentInput, onValueChange = { commentInput = it }, label = { Text("Add a comment") }, modifier = Modifier.fillMaxWidth())
                            }
                        },
                        confirmButton = {
                            Button(onClick = {
                                if (commentInput.isNotBlank()) {
                                    cloudVm.addComment(post.id, commentInput)
                                    commentInput = ""
                                }
                            }) { Text("Send") }
                        },
                        dismissButton = {
                            TextButton(onClick = {
                                activeCommentPost = null
                                cloudVm.selectPostForComments(null)
                            }) { Text("Close") }
                        },
                    )
                }

                reportPost?.let { post ->
                    var reason by remember { mutableStateOf("Spam or off-topic content") }
                    AlertDialog(
                        onDismissRequest = { reportPost = null },
                        title = { Text("Report '${post.title}'") },
                        text = {
                            OutlinedTextField(value = reason, onValueChange = { reason = it }, label = { Text("Reason") }, modifier = Modifier.fillMaxWidth())
                        },
                        confirmButton = {
                            Button(onClick = {
                                cloudVm.submitModerationReport("POST", post.id, reason)
                                reportPost = null
                            }) { Text("Submit Report") }
                        },
                        dismissButton = { TextButton(onClick = { reportPost = null }) { Text("Cancel") } },
                    )
                }
            }
        }
    }
}

@Composable
fun TeamsScreen(
    currentUid: String?,
    localProjects: List<ProjectEntity>,
    cloudVm: CloudEcosystemViewModel?,
    onSignInClick: (onDone: () -> Unit, onErr: (String) -> Unit) -> Unit,
    onStatusToast: (String) -> Unit,
) {
    if (cloudVm == null || currentUid == null) {
        GoogleSignInGateCard(
            featureTitle = "Teams & Studio Collaboration",
            featureDescription = "Sign in with Google to create editing workspaces, assign Owner/Admin/Editor/Reviewer/Viewer roles, sync timeline snapshots, and post timecode review notes.",
            onSignInClick = onSignInClick,
        )
        return
    }

    val msg by cloudVm.actionMessage.collectAsStateWithLifecycle()
    LaunchedEffect(msg) {
        msg?.let {
            onStatusToast(it)
            cloudVm.clearMessage()
        }
    }

    val teamsState by cloudVm.teamsState.collectAsStateWithLifecycle()
    val selectedTeamId by cloudVm.selectedTeamId.collectAsStateWithLifecycle()
    val teamProjectsState by cloudVm.selectedTeamProjects.collectAsStateWithLifecycle()
    val teamCommentsState by cloudVm.selectedTeamComments.collectAsStateWithLifecycle()

    val teamsList = (teamsState as? CloudUiState.Success)?.data.orEmpty()
    val activeTeam = teamsList.firstOrNull { it.id == selectedTeamId } ?: teamsList.firstOrNull()
    LaunchedEffect(activeTeam?.id) {
        if (activeTeam != null && selectedTeamId != activeTeam.id) {
            cloudVm.selectTeam(activeTeam.id)
        }
    }

    var showCreateTeam by remember { mutableStateOf(false) }
    var inviteUid by remember { mutableStateOf("") }
    var inviteRole by remember { mutableStateOf("EDITOR") }
    var reviewNote by remember { mutableStateOf("") }
    var reviewTimestampSec by remember { mutableStateOf("4") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Collaboration Teams", style = MaterialTheme.typography.headlineMedium)
                    Text("Your UID: ${currentUid.take(12)}...", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                }
                Button(onClick = { showCreateTeam = true }, modifier = Modifier.testTag("create_team_button")) {
                    Text("New Team")
                }
            }
        }

        when (val st = teamsState) {
            is CloudUiState.Loading -> item { CircularProgressIndicator() }
            is CloudUiState.Error -> item { KairoSectionCard(title = "Teams Error") { Text(st.message, color = LocalKairoColors.current.error) } }
            is CloudUiState.Success -> {
                val teams = st.data

                if (teams.isEmpty()) {
                    item {
                        KairoSectionCard(title = "No Teams Yet", subtitle = "Create a workspace to invite editors and reviewers.") {}
                    }
                } else {
                    item {
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            teams.forEach { tm ->
                                FilterChip(
                                    selected = activeTeam?.id == tm.id,
                                    onClick = { cloudVm.selectTeam(tm.id) },
                                    label = { Text("${tm.name} (${tm.memberRoles[currentUid] ?: "MEMBER"})") },
                                )
                            }
                        }
                    }

                    if (activeTeam != null) {
                        val myRole = activeTeam.memberRoles[currentUid] ?: "VIEWER"
                        item {
                            KairoSectionCard(
                                title = activeTeam.name,
                                subtitle = "${activeTeam.memberUids.size} members • Your Role: $myRole",
                            ) {
                                if (myRole == "OWNER" || myRole == "ADMIN") {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        OutlinedTextField(
                                            value = inviteUid,
                                            onValueChange = { inviteUid = it },
                                            label = { Text("Collaborator UID") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Button(onClick = {
                                            if (inviteUid.isNotBlank()) {
                                                cloudVm.addMemberToTeam(activeTeam, inviteUid, inviteRole)
                                                inviteUid = ""
                                            }
                                        }) {
                                            Icon(Icons.Rounded.GroupAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Add")
                                        }
                                    }
                                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        listOf("ADMIN", "EDITOR", "REVIEWER", "VIEWER").forEach { role ->
                                            FilterChip(selected = inviteRole == role, onClick = { inviteRole = role }, label = { Text(role) })
                                        }
                                    }
                                }

                                if (localProjects.isNotEmpty() && myRole in listOf("OWNER", "ADMIN", "EDITOR")) {
                                    Text("Share Local Project Snapshot", style = MaterialTheme.typography.labelLarge)
                                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        localProjects.take(4).forEach { proj ->
                                            OutlinedButton(onClick = { cloudVm.shareLocalProjectWithTeam(activeTeam, proj) }) {
                                                Text("Push '${proj.title}'")
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            when (val pst = teamProjectsState) {
                                is CloudUiState.Loading -> CircularProgressIndicator()
                                is CloudUiState.Error -> Text(pst.message, color = LocalKairoColors.current.error)
                                is CloudUiState.Success -> {
                                    KairoSectionCard(title = "Shared Team Cuts (${pst.data.size})") {
                                        if (pst.data.isEmpty()) {
                                            Text("No projects shared to ${activeTeam.name} yet.", style = MaterialTheme.typography.bodySmall)
                                        } else {
                                            pst.data.forEach { sp ->
                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(MaterialTheme.shapes.small)
                                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                                        .padding(10.dp),
                                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                                ) {
                                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                        Text("${sp.title} (rev ${sp.revision})", style = MaterialTheme.typography.titleSmall)
                                                        KairoMetricBadge(sp.approvalStatus)
                                                    }
                                                    Text("Last edit by ${sp.lastEditorName}", style = MaterialTheme.typography.bodySmall)
                                                    if (myRole in listOf("OWNER", "ADMIN", "REVIEWER")) {
                                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                            OutlinedButton(onClick = { cloudVm.approveTeamProject(activeTeam.id, sp.id, "APPROVED") }) {
                                                                Text("Approve")
                                                            }
                                                            OutlinedButton(onClick = { cloudVm.approveTeamProject(activeTeam.id, sp.id, "CHANGES_REQUESTED") }) {
                                                                Text("Request Changes")
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            KairoSectionCard(title = "Timeline Review Notes") {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = reviewTimestampSec,
                                        onValueChange = { reviewTimestampSec = it.filter { ch -> ch.isDigit() } },
                                        label = { Text("Sec") },
                                        singleLine = true,
                                        modifier = Modifier.width(74.dp),
                                    )
                                    OutlinedTextField(
                                        value = reviewNote,
                                        onValueChange = { reviewNote = it },
                                        label = { Text("Timestamped review note") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Button(onClick = {
                                        val projId = (teamProjectsState as? CloudUiState.Success)?.data?.firstOrNull()?.id ?: activeTeam.id
                                        val ms = (reviewTimestampSec.toLongOrNull() ?: 0L) * 1000L
                                        if (reviewNote.isNotBlank()) {
                                            cloudVm.addTeamTimelineComment(activeTeam, projId, ms, reviewNote)
                                            reviewNote = ""
                                        }
                                    }) { Text("Post") }
                                }
                                val comments = (teamCommentsState as? CloudUiState.Success)?.data.orEmpty()
                                comments.forEach { c ->
                                    Text("[${formatTimecode(c.timestampMs)}] ${c.authorName}: ${c.body}", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateTeam) {
        var name by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("AMV Collaboration Crew") }
        AlertDialog(
            onDismissRequest = { showCreateTeam = false },
            title = { Text("Create Team Workspace") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Team Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    cloudVm.createTeam(name, desc)
                    showCreateTeam = false
                }) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showCreateTeam = false }) { Text("Cancel") } },
        )
    }
}

@Composable
fun NotificationsScreen(
    cloudVm: CloudEcosystemViewModel?,
    onSignInClick: (onDone: () -> Unit, onErr: (String) -> Unit) -> Unit,
) {
    if (cloudVm == null) {
        GoogleSignInGateCard(
            featureTitle = "Creator Notifications",
            featureDescription = "Sign in with Google to receive team review alerts, template updates, and community reactions.",
            onSignInClick = onSignInClick,
        )
        return
    }
    val state by cloudVm.notificationsState.collectAsStateWithLifecycle()
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item { Text("Activity & Notifications", style = MaterialTheme.typography.headlineMedium) }
        when (val st = state) {
            is CloudUiState.Loading -> item { CircularProgressIndicator() }
            is CloudUiState.Error -> item { KairoSectionCard(title = "Error") { Text(st.message, color = LocalKairoColors.current.error) } }
            is CloudUiState.Success -> {
                if (st.data.isEmpty()) {
                    item {
                        KairoSectionCard(title = "All Caught Up", subtitle = "No unread team reviews or community activity yet.") {
                            Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        }
                    }
                } else {
                    items(st.data, key = { it.id }) { notif ->
                        KairoSectionCard(
                            title = notif.title,
                            subtitle = notif.type,
                            trailing = {
                                if (!notif.readFlag) {
                                    TextButton(onClick = { cloudVm.markNotificationRead(notif.id) }) { Text("Mark Read") }
                                } else {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = "Read", tint = LocalKairoColors.current.success)
                                }
                            },
                        ) {
                            Text(notif.body, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ProfileScreen(
    currentUid: String?,
    currentEmail: String?,
    localProjects: List<ProjectEntity>,
    cloudVm: CloudEcosystemViewModel?,
    onSignInClick: (onDone: () -> Unit, onErr: (String) -> Unit) -> Unit,
    onSignOutClick: () -> Unit,
    onDeleteAccountClick: () -> Unit,
    onRestoreCloudBackup: (title: String, json: String) -> Unit,
    onStatusToast: (String) -> Unit,
) {
    if (cloudVm == null || currentUid == null) {
        GoogleSignInGateCard(
            featureTitle = "Creator Profile & Cloud Backups",
            featureDescription = "Sign in with Google to customize your creator bio, track post analytics, and sync timeline project backups across devices.",
            onSignInClick = onSignInClick,
        )
        return
    }

    val msg by cloudVm.actionMessage.collectAsStateWithLifecycle()
    LaunchedEffect(msg) {
        msg?.let {
            onStatusToast(it)
            cloudVm.clearMessage()
        }
    }

    val profileState by cloudVm.profileState.collectAsStateWithLifecycle()
    val syncedState by cloudVm.syncedProjectsState.collectAsStateWithLifecycle()
    var showEditProfile by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            when (val pst = profileState) {
                is CloudUiState.Loading -> CircularProgressIndicator()
                is CloudUiState.Error -> KairoSectionCard(title = "Profile Error") { Text(pst.message) }
                is CloudUiState.Success -> {
                    val p = pst.data
                    KairoSectionCard(
                        title = p?.displayName ?: "KAIRO Creator",
                        subtitle = "${p?.handle ?: "@creator"} • ${currentEmail ?: currentUid}",
                        trailing = {
                            OutlinedButton(onClick = { showEditProfile = true }) { Text("Edit") }
                        },
                    ) {
                        Text(p?.bio ?: "Editing on KAIRO Mobile Workstation", style = MaterialTheme.typography.bodyMedium)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            KairoMetricBadge("${p?.followerCount ?: 0} Followers")
                            KairoMetricBadge("${p?.totalViews ?: 0} Views")
                            KairoMetricBadge("${p?.totalLikes ?: 0} Likes")
                            KairoMetricBadge("${p?.totalDownloads ?: 0} Downloads")
                        }
                    }

                    if (showEditProfile) {
                        var name by remember { mutableStateOf(p?.displayName ?: "KAIRO Creator") }
                        var handle by remember { mutableStateOf(p?.handle ?: "@kairo_creator") }
                        var bio by remember { mutableStateOf(p?.bio ?: "") }
                        var publicProfile by remember { mutableStateOf(p?.profilePublic ?: true) }
                        AlertDialog(
                            onDismissRequest = { showEditProfile = false },
                            title = { Text("Edit Creator Profile") },
                            text = {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Display Name") }, singleLine = true)
                                    OutlinedTextField(value = handle, onValueChange = { handle = it }, label = { Text("Handle") }, singleLine = true)
                                    OutlinedTextField(value = bio, onValueChange = { bio = it }, label = { Text("Bio") })
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                        Text("Public Creator Profile")
                                        Switch(checked = publicProfile, onCheckedChange = { publicProfile = it })
                                    }
                                }
                            },
                            confirmButton = {
                                Button(onClick = {
                                    cloudVm.updateProfile(name, handle, bio, publicProfile)
                                    showEditProfile = false
                                }) { Text("Save") }
                            },
                            dismissButton = { TextButton(onClick = { showEditProfile = false }) { Text("Cancel") } },
                        )
                    }
                }
            }
        }

        item {
            KairoSectionCard(title = "Sync Local Projects to Cloud", subtitle = "Backs up non-destructive timeline JSON & settings") {
                if (localProjects.isEmpty()) {
                    Text("No local projects to back up.", style = MaterialTheme.typography.bodySmall)
                } else {
                    localProjects.take(6).forEach { lp ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("${lp.title} (rev ${lp.revision})", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            OutlinedButton(onClick = { cloudVm.syncLocalProjectBackup(lp) }) {
                                Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Backup")
                            }
                        }
                    }
                }
            }
        }

        item {
            when (val sst = syncedState) {
                is CloudUiState.Loading -> CircularProgressIndicator()
                is CloudUiState.Error -> KairoSectionCard(title = "Sync Error") { Text(sst.message) }
                is CloudUiState.Success -> {
                    KairoSectionCard(title = "Cloud Project Backups (${sst.data.size})") {
                        if (sst.data.isEmpty()) {
                            Text("No cloud backups stored yet.", style = MaterialTheme.typography.bodySmall)
                        } else {
                            sst.data.forEach { sp ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(sp.title, style = MaterialTheme.typography.titleSmall)
                                        Text("rev ${sp.revision} • ${sp.clipCount} clips • ${sp.aspectRatio}", style = MaterialTheme.typography.bodySmall)
                                    }
                                    TextButton(onClick = { onRestoreCloudBackup(sp.title, sp.timelineJson) }) {
                                        Text("Restore Local")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            KairoSectionCard(title = "Account Controls") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onSignOutClick,
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("profile_sign_out_button"),
                    ) {
                        Text("Sign Out")
                    }
                    Button(
                        onClick = { showDeleteConfirm = true },
                        colors = ButtonDefaults.buttonColors(containerColor = LocalKairoColors.current.error),
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("profile_delete_account_button"),
                    ) {
                        Text("Delete Account")
                    }
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Cloud Account?") },
            text = { Text("This deletes your Firestore profile, notifications, bookmarks, and synced cloud backups. Local projects remain on your device.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteAccountClick()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = LocalKairoColors.current.error),
                ) { Text("Delete Permanently") }
            },
            dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") } },
        )
    }
}
