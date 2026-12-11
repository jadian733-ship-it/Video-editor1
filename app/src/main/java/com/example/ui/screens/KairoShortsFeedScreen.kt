package com.example.ui.screens

import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.data.local.ArtistMusicTrack
import com.example.data.local.ExportJobEntity
import com.example.data.local.KairoShortsRepository
import com.example.data.local.KairoVideoLinkParser
import com.example.data.local.MediaAssetEntity
import com.example.data.local.ParsedVideoLink
import com.example.data.local.ParsedVideoLinkKind
import com.example.data.local.ShortVideoPost
import com.example.data.local.ShortsCreatorAccount
import com.example.data.local.ShortsFeedSnapshot
import com.example.ui.theme.KairoHotPink
import com.example.ui.theme.KairoNeonGreen
import com.example.ui.theme.KairoPureWhite
import com.example.ui.theme.KairoVibrantBlue
import com.example.ui.theme.KairoVibrantPurple
import com.example.ui.theme.LocalKairoColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private enum class FeedTabMode(val label: String) {
    FOLLOWING("Following"),
    FOR_YOU("For You"),
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun KairoShortsFeedScreen(
    shortsState: ShortsFeedSnapshot,
    allAssets: List<MediaAssetEntity>,
    exportJobs: List<ExportJobEntity>,
    artistTracks: List<ArtistMusicTrack>,
    initialPostId: String? = null,
    onToggleLike: (postId: String, forceLike: Boolean) -> Unit,
    onToggleBookmark: (postId: String) -> Unit,
    onSharePost: (postId: String) -> Unit,
    onAddComment: (postId: String, text: String, onDone: () -> Unit) -> Unit,
    onToggleCommentLike: (postId: String, commentId: String) -> Unit,
    onToggleFollow: (handle: String) -> Unit,
    onUpdateMyProfile: (displayName: String, handle: String, bio: String) -> Unit,
    onPublishShort: (
        title: String,
        caption: String,
        soundTitle: String,
        bpm: Int,
        tagsRaw: String,
        sourceUri: Uri?,
        externalLinkUrl: String?,
        effectId: String,
        shaderStyle: String,
        onDone: (ShortVideoPost) -> Unit,
    ) -> Unit,
    onRemixPost: (ShortVideoPost) -> Unit,
    onOpenQuickMenu: () -> Unit,
    onOpenArtistMusic: () -> Unit,
    onStatusToast: (String) -> Unit,
) {
    val context = LocalContext.current
    val kairoColors = LocalKairoColors.current
    val scope = rememberCoroutineScope()

    var activeTab by remember { mutableStateOf(FeedTabMode.FOR_YOU) }
    var isSearchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var activeTagFilter by remember { mutableStateOf("All") }
    var isMuted by remember { mutableStateOf(false) }
    var isPaused by remember { mutableStateOf(false) }

    var commentTargetPostId by remember { mutableStateOf<String?>(null) }
    var creatorProfileHandle by remember { mutableStateOf<String?>(null) }
    var showCreatePostSheet by remember { mutableStateOf(false) }
    var initialPostAsLink by remember { mutableStateOf(false) }
    var showOpenLinkDialog by remember { mutableStateOf(false) }
    var showEditProfileDialog by remember { mutableStateOf(false) }
    var standaloneEmbedPreview by remember { mutableStateOf<ParsedVideoLink?>(null) }

    // Double-tap heart burst state
    var heartBurstOffset by remember { mutableStateOf<Offset?>(null) }
    var heartBurstTick by remember { mutableIntStateOf(0) }

    val availableTags = remember(shortsState.posts) {
        val dynamic = shortsState.posts.flatMap { it.tags }.distinct().take(8)
        listOf("All") + dynamic
    }

    val displayedPosts = remember(shortsState.posts, shortsState.followingHandles, activeTab, searchQuery, activeTagFilter) {
        KairoShortsRepository.searchPosts(
            posts = shortsState.posts,
            query = searchQuery,
            tagFilter = activeTagFilter,
            onlyFollowing = if (activeTab == FeedTabMode.FOLLOWING) shortsState.followingHandles else null,
        )
    }

    val matchingCreators = remember(shortsState.creators, searchQuery) {
        if (searchQuery.isBlank()) shortsState.creators
        else shortsState.creators.filter {
            it.handle.contains(searchQuery, ignoreCase = true) ||
                it.displayName.contains(searchQuery, ignoreCase = true) ||
                it.specialty.contains(searchQuery, ignoreCase = true)
        }
    }

    val pagerState = rememberPagerState(
        initialPage = 0,
        pageCount = { displayedPosts.size.coerceAtLeast(1) },
    )

    // Deep-link jump to a specific video ID when opened via kairo://video/<id>
    LaunchedEffect(initialPostId, displayedPosts) {
        if (!initialPostId.isNullOrBlank() && displayedPosts.isNotEmpty()) {
            val idx = displayedPosts.indexOfFirst { it.id == initialPostId }
            if (idx >= 0) {
                activeTab = FeedTabMode.FOR_YOU
                pagerState.scrollToPage(idx)
                isPaused = false
            }
        }
    }

    LaunchedEffect(displayedPosts.size) {
        if (pagerState.currentPage >= displayedPosts.size && displayedPosts.isNotEmpty()) {
            pagerState.scrollToPage(0)
        }
    }

    // Reset pause state cleanly when swiping between videos
    LaunchedEffect(pagerState.currentPage) {
        isPaused = false
    }

    // Shared lightweight ExoPlayer so scrolling through videos never leaks codecs
    val exoPlayer = remember(context) {
        runCatching {
            ExoPlayer.Builder(context).build().apply {
                repeatMode = Player.REPEAT_MODE_ONE
            }
        }.getOrNull()
    }
    DisposableEffect(exoPlayer) {
        onDispose {
            runCatching { exoPlayer?.release() }
        }
    }

    val activePost = displayedPosts.getOrNull(pagerState.currentPage)
    var loadedMediaKey by remember { mutableStateOf<String?>(null) }

    // 1. Load & prepare media ONLY when the active post's media URI actually changes
    LaunchedEffect(exoPlayer, activePost?.id, activePost?.videoUriString) {
        val player = exoPlayer ?: return@LaunchedEffect
        val uriStr = activePost?.videoUriString
        val key = "${activePost?.id}:$uriStr"
        if (uriStr.isNullOrBlank()) {
            if (loadedMediaKey != null) {
                runCatching {
                    player.pause()
                    player.clearMediaItems()
                }
                loadedMediaKey = null
            }
        } else if (loadedMediaKey != key) {
            loadedMediaKey = key
            runCatching {
                player.setMediaItem(MediaItem.fromUri(Uri.parse(uriStr)))
                player.prepare()
                player.volume = if (isMuted) 0f else 1f
                if (!isPaused && !isSearchOpen && !showOpenLinkDialog && !showCreatePostSheet) {
                    player.play()
                } else {
                    player.pause()
                }
            }
        }
    }

    // 2. Toggle Play / Pause & Volume cleanly WITHOUT calling setMediaItem/prepare again (never resets video to 0:00!)
    LaunchedEffect(exoPlayer, isPaused, isSearchOpen, showOpenLinkDialog, showCreatePostSheet, standaloneEmbedPreview, loadedMediaKey) {
        val player = exoPlayer ?: return@LaunchedEffect
        if (loadedMediaKey == null) return@LaunchedEffect
        val shouldPlay = !isPaused && !isSearchOpen && !showOpenLinkDialog && !showCreatePostSheet && standaloneEmbedPreview == null
        runCatching {
            if (shouldPlay) player.play() else player.pause()
        }
    }

    LaunchedEffect(exoPlayer, isMuted) {
        runCatching { exoPlayer?.volume = if (isMuted) 0f else 1f }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF06070A)),
    ) {
        if (displayedPosts.isEmpty()) {
            // Honest empty state (no fake/seeded 11K likes or placeholder videos)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(70.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(listOf(KairoHotPink.copy(alpha = 0.25f), KairoVibrantPurple.copy(alpha = 0.25f))),
                        )
                        .border(1.5.dp, KairoHotPink.copy(alpha = 0.6f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Rounded.Videocam,
                        contentDescription = null,
                        tint = KairoPureWhite,
                        modifier = Modifier.size(34.dp),
                    )
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    text = when {
                        searchQuery.isNotBlank() || activeTagFilter != "All" -> "No matching videos"
                        activeTab == FeedTabMode.FOLLOWING -> "No videos from followed creators yet"
                        else -> "No videos posted yet"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    color = KairoPureWhite,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = when {
                        activeTab == FeedTabMode.FOLLOWING ->
                            "Follow creators when videos are posted, or check For You."
                        else ->
                            "Post a video from your edits/device or paste a YouTube, TikTok, Vimeo, or MP4 link to watch embedded here."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFF9CA3AF),
                )
                Spacer(Modifier.height(18.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            initialPostAsLink = false
                            showCreatePostSheet = true
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = KairoHotPink, contentColor = KairoPureWhite),
                        modifier = Modifier.testTag("empty_post_video_button"),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Post Video", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = {
                            initialPostAsLink = true
                            showCreatePostSheet = true
                        },
                        border = BorderStroke(1.dp, KairoVibrantBlue),
                        modifier = Modifier.testTag("empty_embed_link_button"),
                    ) {
                        Icon(Icons.Rounded.Link, contentDescription = null, tint = KairoVibrantBlue, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Embed Link", color = KairoPureWhite)
                    }
                }
                if (activeTab == FeedTabMode.FOLLOWING || searchQuery.isNotBlank() || activeTagFilter != "All") {
                    Spacer(Modifier.height(10.dp))
                    TextButton(
                        onClick = {
                            activeTab = FeedTabMode.FOR_YOU
                            searchQuery = ""
                            activeTagFilter = "All"
                        },
                    ) {
                        Text("Reset Filters", color = KairoNeonGreen)
                    }
                }
            }
        } else {
            VerticalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("shorts_vertical_pager"),
            ) { pageIdx ->
                val post = displayedPosts[pageIdx]
                val isCurrentPage = pageIdx == pagerState.currentPage
                val isFollowed = shortsState.followingHandles.any { it.equals(post.creatorHandle, ignoreCase = true) }
                val isMe = post.creatorHandle.equals(shortsState.myHandle, ignoreCase = true)
                val isWebEmbed = !post.embedUrl.isNullOrBlank() && post.videoUriString.isNullOrBlank()

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF06070A)),
                ) {
                    // 1. Video playback surface: Direct ExoPlayer OR In-App Link Embed WebView OR Ambient Fallback
                    when {
                        !post.videoUriString.isNullOrBlank() && isCurrentPage && exoPlayer != null -> {
                            AndroidView(
                                factory = { ctx ->
                                    PlayerView(ctx).apply {
                                        useController = false
                                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                                        layoutParams = ViewGroup.LayoutParams(
                                            ViewGroup.LayoutParams.MATCH_PARENT,
                                            ViewGroup.LayoutParams.MATCH_PARENT,
                                        )
                                        player = exoPlayer
                                    }
                                },
                                update = { view ->
                                    if (view.player !== exoPlayer) view.player = exoPlayer
                                },
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        isWebEmbed && isCurrentPage -> {
                            // Centered interactive embed WebView frame with space for overlay controls
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(top = 74.dp, bottom = 152.dp, start = 14.dp, end = 74.dp),
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = Color(0xFF0E121B),
                                    border = BorderStroke(1.5.dp, KairoVibrantBlue.copy(alpha = 0.65f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f),
                                ) {
                                    Box(modifier = Modifier.fillMaxSize()) {
                                        KairoVideoEmbedWebView(
                                            embedUrl = post.embedUrl!!,
                                            isPaused = isPaused || isSearchOpen || showOpenLinkDialog,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                        if (isPaused) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(Color(0x8806080E))
                                                    .clickable { isPaused = false },
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Surface(
                                                    shape = CircleShape,
                                                    color = Color(0xCC0B0E16),
                                                    border = BorderStroke(1.5.dp, KairoPureWhite.copy(alpha = 0.6f)),
                                                ) {
                                                    Icon(
                                                        Icons.Rounded.PlayArrow,
                                                        contentDescription = "Resume embed",
                                                        tint = KairoPureWhite,
                                                        modifier = Modifier.padding(14.dp).size(36.dp),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        else -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.linearGradient(
                                            listOf(Color(0xFF0A0F1A), Color(0xFF151226), Color(0xFF0A0D12)),
                                        ),
                                    ),
                            )
                        }
                    }

                    // 2. Transparent tap/double-tap gesture layer ABOVE ExoPlayer PlayerView (for non-embed surfaces)
                    if (!isWebEmbed) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(post.id) {
                                    detectTapGestures(
                                        onTap = { isPaused = !isPaused },
                                        onDoubleTap = { offset ->
                                            heartBurstOffset = offset
                                            heartBurstTick++
                                            onToggleLike(post.id, true)
                                        },
                                    )
                                },
                        )
                    }

                    // Bottom & top subtle readability scrims
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0.0f to Color(0x9905070B),
                                    0.15f to Color.Transparent,
                                    0.65f to Color.Transparent,
                                    0.87f to Color(0xB305070B),
                                    1.0f to Color(0xEC05070B),
                                ),
                            ),
                    )

                    // Play/Pause center indicator when paused (tappable to resume)
                    AnimatedVisibility(
                        visible = isPaused && isCurrentPage && !isWebEmbed,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier.align(Alignment.Center),
                    ) {
                        Surface(
                            onClick = { isPaused = false },
                            shape = CircleShape,
                            color = Color(0x99000000),
                            border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .size(76.dp)
                                .testTag("shorts_center_resume_button"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Rounded.PlayArrow,
                                    contentDescription = "Paused, tap to play",
                                    tint = Color.White,
                                    modifier = Modifier.size(44.dp),
                                )
                            }
                        }
                    }

                    // Double-tap burst heart
                    if (heartBurstOffset != null && isCurrentPage) {
                        keyBurstEffect(heartBurstTick, heartBurstOffset!!) {
                            heartBurstOffset = null
                        }
                    }

                    // Right Action Rail
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 10.dp, bottom = 22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        // Creator Avatar + Follow badge
                        Box(
                            modifier = Modifier.padding(bottom = 6.dp),
                            contentAlignment = Alignment.BottomCenter,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(50.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(
                                            listOf(Color(post.primaryColorHex), Color(post.secondaryColorHex)),
                                        ),
                                    )
                                    .border(2.dp, Color.White, CircleShape)
                                    .clickable { creatorProfileHandle = post.creatorHandle }
                                    .testTag("shorts_avatar_${post.id}"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = post.creatorName.take(1).uppercase(),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                            }
                            if (!isMe) {
                                Surface(
                                    onClick = { onToggleFollow(post.creatorHandle) },
                                    shape = CircleShape,
                                    color = if (isFollowed) KairoNeonGreen else KairoHotPink,
                                    modifier = Modifier
                                        .offset(y = 8.dp)
                                        .size(22.dp)
                                        .testTag("shorts_quick_follow_${post.id}"),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            if (isFollowed) Icons.Rounded.Check else Icons.Rounded.Add,
                                            contentDescription = if (isFollowed) "Following" else "Follow",
                                            tint = Color.White,
                                            modifier = Modifier.size(14.dp),
                                        )
                                    }
                                }
                            }
                        }

                        // Explicit Pause / Play Rail Button (always works for ExoPlayer & WebView Embeds!)
                        TikTokRailButton(
                            icon = if (isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                            tint = if (isPaused) KairoNeonGreen else KairoPureWhite,
                            countLabel = if (isPaused) "Play" else "Pause",
                            onClick = { isPaused = !isPaused },
                            tag = "shorts_pause_toggle_${post.id}",
                        )

                        // Like
                        TikTokRailButton(
                            icon = if (post.likedByMe) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            tint = if (post.likedByMe) KairoHotPink else Color.White,
                            countLabel = formatCompactCount(post.likesCount),
                            onClick = { onToggleLike(post.id, false) },
                            tag = "shorts_like_${post.id}",
                        )

                        // Comments
                        TikTokRailButton(
                            icon = Icons.Rounded.ChatBubble,
                            tint = Color.White,
                            countLabel = formatCompactCount(post.comments.size),
                            onClick = { commentTargetPostId = post.id },
                            tag = "shorts_comments_${post.id}",
                        )

                        // Bookmark
                        TikTokRailButton(
                            icon = if (post.bookmarkedByMe) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                            tint = if (post.bookmarkedByMe) KairoVibrantPurple else Color.White,
                            countLabel = formatCompactCount(post.bookmarksCount),
                            onClick = { onToggleBookmark(post.id) },
                            tag = "shorts_bookmark_${post.id}",
                        )

                        // Share & Copy Video Link
                        TikTokRailButton(
                            icon = Icons.Rounded.Share,
                            tint = Color.White,
                            countLabel = formatCompactCount(post.sharesCount),
                            onClick = {
                                onSharePost(post.id)
                                copyToClipboard(context, "KAIRO Video Link", post.shareLink)
                                onStatusToast("Copied video link: ${post.shareLink}")
                                runCatching {
                                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, "${post.title} — ${post.shareLink}")
                                    }
                                    context.startActivity(Intent.createChooser(sendIntent, "Share Video Link"))
                                }
                            },
                            tag = "shorts_share_${post.id}",
                        )

                        // Spinning Sound Disc
                        SpinningSoundDisc(
                            accent = Color(post.primaryColorHex),
                            isSpinning = isCurrentPage && !isPaused && !isSearchOpen,
                            onClick = onOpenArtistMusic,
                        )
                    }

                    // Bottom-Left Metadata + Embed Link Launcher + Remix Action
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth(0.79f)
                            .padding(start = 14.dp, bottom = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                        ) {
                            Text(
                                text = post.creatorHandle,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.clickable { creatorProfileHandle = post.creatorHandle },
                            )
                            val creatorMeta = shortsState.creators.firstOrNull { it.handle.equals(post.creatorHandle, ignoreCase = true) }
                            if (creatorMeta?.verified == true) {
                                Icon(
                                    Icons.Rounded.Verified,
                                    contentDescription = "Verified",
                                    tint = KairoVibrantBlue,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                            if (!isMe) {
                                Surface(
                                    onClick = { onToggleFollow(post.creatorHandle) },
                                    shape = RoundedCornerShape(99.dp),
                                    color = if (isFollowed) Color(0x44FFFFFF) else KairoHotPink,
                                    border = if (isFollowed) BorderStroke(1.dp, Color.White.copy(alpha = 0.45f)) else null,
                                ) {
                                    Text(
                                        text = if (isFollowed) "Following" else "Follow",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    )
                                }
                            }
                        }

                        Text(
                            text = post.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )

                        if (post.caption.isNotBlank()) {
                            Text(
                                text = post.caption,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFFE5EAF2),
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (!post.externalLinkUrl.isNullOrBlank()) {
                                Surface(
                                    onClick = {
                                        runCatching {
                                            context.startActivity(
                                                Intent(Intent.ACTION_VIEW, Uri.parse(post.externalLinkUrl)).apply {
                                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                },
                                            )
                                        }.onFailure {
                                            onStatusToast("Could not open link")
                                        }
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    color = KairoVibrantBlue.copy(alpha = 0.22f),
                                    border = BorderStroke(1.dp, KairoVibrantBlue),
                                    modifier = Modifier.testTag("shorts_open_external_link_${post.id}"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        Icon(Icons.Rounded.OpenInNew, contentDescription = null, tint = KairoVibrantBlue, modifier = Modifier.size(14.dp))
                                        Text(
                                            text = post.linkProvider ?: "Open Video Link",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = KairoPureWhite,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }
                            }

                            Surface(
                                onClick = { onRemixPost(post) },
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xCC0D2330),
                                border = BorderStroke(1.dp, KairoVibrantPurple.copy(alpha = 0.75f)),
                                modifier = Modifier.testTag("shorts_remix_${post.id}"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = KairoVibrantPurple, modifier = Modifier.size(14.dp))
                                    Text(
                                        text = "Open in Studio",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }

                            Surface(
                                onClick = { isMuted = !isMuted },
                                shape = CircleShape,
                                color = Color(0x88141820),
                            ) {
                                Icon(
                                    if (isMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                                    contentDescription = if (isMuted) "Unmute" else "Mute",
                                    tint = Color.White,
                                    modifier = Modifier
                                        .padding(6.dp)
                                        .size(15.dp),
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.clickable { onOpenArtistMusic() },
                        ) {
                            Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = KairoNeonGreen, modifier = Modifier.size(15.dp))
                            Text(
                                text = "${post.soundTitle} • ${post.bpm} BPM",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    // Bottom playback progress bar (live ExoPlayer position when available)
                    if (isCurrentPage) {
                        var progress by remember(post.id) { mutableFloatStateOf(0f) }
                        LaunchedEffect(post.id, exoPlayer, isPaused, isSearchOpen) {
                            val stepMs = 120L
                            val dur = post.durationMs.coerceAtLeast(4_000L).toFloat()
                            while (true) {
                                delay(stepMs)
                                val realDur = exoPlayer?.duration?.takeIf { it > 0L }
                                val realPos = exoPlayer?.currentPosition?.takeIf { it >= 0L }
                                if (!post.videoUriString.isNullOrBlank() && realDur != null && realPos != null) {
                                    progress = (realPos.toFloat() / realDur.toFloat()).coerceIn(0f, 1f)
                                } else if (!isPaused && !isSearchOpen) {
                                    progress = (progress + stepMs / dur) % 1f
                                }
                            }
                        }
                        LinearProgressIndicator(
                            progress = { progress },
                            color = KairoHotPink,
                            trackColor = Color.White.copy(alpha = 0.2f),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .height(2.5.dp),
                        )
                    }
                }
            }
        }

        // Top Bar: All Pages | Following / For You | Open Video Link | + Post | Search
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(
                        onClick = onOpenQuickMenu,
                        shape = CircleShape,
                        color = Color(0x99141820),
                        modifier = Modifier
                            .size(38.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("shorts_quick_menu_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.GridView, contentDescription = "All Pages", tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                    }

                    Surface(
                        onClick = { showOpenLinkDialog = true },
                        shape = CircleShape,
                        color = Color(0x9912233B),
                        border = BorderStroke(1.dp, KairoVibrantBlue.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .size(38.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("shorts_open_link_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Link, contentDescription = "Open or Embed Video Link", tint = KairoVibrantBlue, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                // Following | For You switcher
                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FeedTabMode.entries.forEach { tab ->
                        val selected = activeTab == tab
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clickable { activeTab = tab }
                                .padding(horizontal = 4.dp, vertical = 4.dp)
                                .testTag("shorts_tab_${tab.name}"),
                        ) {
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                                color = if (selected) Color.White else Color.White.copy(alpha = 0.6f),
                            )
                            Spacer(Modifier.height(2.dp))
                            Box(
                                modifier = Modifier
                                    .width(if (selected) 24.dp else 0.dp)
                                    .height(3.dp)
                                    .clip(CircleShape)
                                    .background(KairoHotPink),
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(
                        onClick = {
                            initialPostAsLink = false
                            showCreatePostSheet = true
                        },
                        shape = CircleShape,
                        color = KairoHotPink,
                        modifier = Modifier
                            .size(38.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("shorts_post_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Add, contentDescription = "Post Video or Embed Link", tint = Color.White, modifier = Modifier.size(20.dp))
                        }
                    }

                    Surface(
                        onClick = { isSearchOpen = !isSearchOpen },
                        shape = CircleShape,
                        color = if (isSearchOpen) KairoVibrantBlue else Color(0x99141820),
                        modifier = Modifier
                            .size(38.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("shorts_search_toggle"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                if (isSearchOpen) Icons.Rounded.Close else Icons.Rounded.Search,
                                contentDescription = "Search Videos & Creators",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }

            if (activeTagFilter != "All" && !isSearchOpen) {
                Spacer(Modifier.height(6.dp))
                Surface(
                    onClick = { activeTagFilter = "All" },
                    shape = CircleShape,
                    color = Color(0xBB0B1220),
                    border = BorderStroke(1.dp, KairoVibrantBlue),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text("Filter: #$activeTagFilter", style = MaterialTheme.typography.labelSmall, color = Color.White)
                        Icon(Icons.Rounded.Close, contentDescription = "Clear filter", tint = KairoVibrantBlue, modifier = Modifier.size(14.dp))
                    }
                }
            }
        }

        // Full Search Overlay (search posted videos, tags, links & creators)
        AnimatedVisibility(
            visible = isSearchOpen,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            Surface(
                color = Color(0xF50B0D11),
                modifier = Modifier.fillMaxSize(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Search videos, links, #tags, @creators...") },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Clear")
                                    }
                                }
                            },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("shorts_search_input"),
                        )
                        TextButton(onClick = { isSearchOpen = false }) {
                            Text("Done", color = KairoVibrantBlue, fontWeight = FontWeight.Bold)
                        }
                    }

                    if (availableTags.size > 1) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(availableTags) { tag ->
                                FilterChip(
                                    selected = activeTagFilter.equals(tag, ignoreCase = true),
                                    onClick = { activeTagFilter = tag },
                                    label = { Text(if (tag == "All") "All" else "#$tag") },
                                )
                            }
                        }
                    }

                    Text(
                        text = "Creators (${matchingCreators.size})",
                        style = MaterialTheme.typography.titleSmall,
                        color = KairoVibrantPurple,
                        fontWeight = FontWeight.Bold,
                    )
                    if (matchingCreators.isEmpty()) {
                        Text(
                            text = "No creators in feed yet. Post a video or follow real synced accounts.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF9CA3AF),
                        )
                    } else {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(matchingCreators, key = { it.handle }) { creator ->
                                val isFollowed = shortsState.followingHandles.any { it.equals(creator.handle, ignoreCase = true) }
                                Surface(
                                    onClick = { creatorProfileHandle = creator.handle },
                                    shape = RoundedCornerShape(14.dp),
                                    color = Color(0xFF141820),
                                    border = BorderStroke(1.dp, Color(0xFF252D3D)),
                                    modifier = Modifier.width(172.dp),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(creator.accentHex)),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Text(creator.displayName.take(1), color = Color.White, fontWeight = FontWeight.ExtraBold)
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(creator.displayName, style = MaterialTheme.typography.labelLarge, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text(creator.handle, style = MaterialTheme.typography.labelSmall, color = Color(0xFF9CA3AF), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                        }
                                        Text(
                                            text = "${formatCompactCount(creator.followersCount)} followers",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFFD1D5DB),
                                        )
                                        Button(
                                            onClick = { onToggleFollow(creator.handle) },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = if (isFollowed) Color(0xFF252D3D) else KairoHotPink,
                                                contentColor = Color.White,
                                            ),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            modifier = Modifier.fillMaxWidth().height(32.dp),
                                        ) {
                                            Text(if (isFollowed) "Following" else "Follow", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Text(
                        text = "Videos (${displayedPosts.size})",
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                    )
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        items(displayedPosts, key = { it.id }) { post ->
                            val idx = displayedPosts.indexOf(post)
                            Surface(
                                onClick = {
                                    isSearchOpen = false
                                    scope.launch {
                                        if (idx >= 0) pagerState.scrollToPage(idx)
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = Color(0xFF141820),
                                border = BorderStroke(1.dp, Color(0xFF232B3A)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(56.dp, 72.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(
                                                Brush.linearGradient(
                                                    listOf(Color(post.primaryColorHex), Color(post.secondaryColorHex)),
                                                ),
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
                                    }
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(post.title, style = MaterialTheme.typography.titleSmall, color = Color.White, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        if (!post.linkProvider.isNullOrBlank()) {
                                            Text(post.linkProvider, style = MaterialTheme.typography.labelSmall, color = KairoVibrantBlue)
                                        }
                                        Text("${post.creatorHandle} • ${formatCompactCount(post.likesCount)} likes", style = MaterialTheme.typography.labelSmall, color = KairoNeonGreen)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Open or Embed Video Link Dialog (kairo://video/<id> OR YouTube/TikTok/Vimeo/MP4 link)
    if (showOpenLinkDialog) {
        var linkInput by remember { mutableStateOf("") }
        val parsed = remember(linkInput) {
            if (linkInput.isBlank()) null else KairoVideoLinkParser.parse(linkInput)
        }
        AlertDialog(
            onDismissRequest = { showOpenLinkDialog = false },
            title = { Text("Open or Embed Video Link") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Paste a kairo://video/... link to jump straight to that video, or paste any YouTube, TikTok, Vimeo, Streamable, or direct .mp4 HTTPS URL.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    OutlinedTextField(
                        value = linkInput,
                        onValueChange = { linkInput = it },
                        label = { Text("Video URL or kairo://video/...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("open_video_link_input"),
                    )
                    parsed?.let { p ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (p.safe) Color(0xFF141820) else Color(0xFF2D1218),
                            border = BorderStroke(1.dp, if (p.safe) KairoVibrantBlue else KairoHotPink),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(p.kind.label, style = MaterialTheme.typography.labelMedium, color = if (p.safe) KairoVibrantBlue else KairoHotPink, fontWeight = FontWeight.Bold)
                                Text(
                                    text = if (p.safe) (p.embedUrl ?: p.canonicalUrl) else (p.errorReason ?: "Blocked URL"),
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = parsed?.safe == true,
                    onClick = {
                        val p = parsed ?: return@Button
                        if (p.kind == ParsedVideoLinkKind.INTERNAL_KAIRO && !p.internalPostId.isNullOrBlank()) {
                            val idx = shortsState.posts.indexOfFirst { it.id == p.internalPostId }
                            if (idx >= 0) {
                                activeTab = FeedTabMode.FOR_YOU
                                searchQuery = ""
                                activeTagFilter = "All"
                                showOpenLinkDialog = false
                                scope.launch { pagerState.scrollToPage(idx) }
                            } else {
                                onStatusToast("Video ID '${p.internalPostId}' is not on this device yet")
                            }
                        } else {
                            showOpenLinkDialog = false
                            standaloneEmbedPreview = p
                        }
                    },
                    modifier = Modifier.testTag("open_video_link_confirm"),
                ) {
                    Text(if (parsed?.kind == ParsedVideoLinkKind.INTERNAL_KAIRO) "Go to Video" else "Open Embed")
                }
            },
            dismissButton = {
                TextButton(onClick = { showOpenLinkDialog = false }) { Text("Cancel") }
            },
        )
    }

    // Standalone Instant Link Embed Preview Sheet
    standaloneEmbedPreview?.let { linkInfo ->
        ModalBottomSheet(
            onDismissRequest = { standaloneEmbedPreview = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = Color(0xFF0E121B),
            contentColor = KairoPureWhite,
        ) {
            var embedPaused by remember(linkInfo.canonicalUrl) { mutableStateOf(false) }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(linkInfo.kind.label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(linkInfo.canonicalUrl, style = MaterialTheme.typography.bodySmall, color = KairoVibrantBlue, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        IconButton(onClick = { embedPaused = !embedPaused }) {
                            Icon(if (embedPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause, contentDescription = "Pause/Play", tint = KairoNeonGreen)
                        }
                        IconButton(onClick = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(linkInfo.canonicalUrl)))
                            }
                        }) {
                            Icon(Icons.Rounded.OpenInNew, contentDescription = "Open external video", tint = KairoVibrantBlue)
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.Black),
                ) {
                    if (linkInfo.isDirectStream) {
                        val streamPlayer = remember(linkInfo.canonicalUrl) {
                            ExoPlayer.Builder(context).build().apply {
                                setMediaItem(MediaItem.fromUri(Uri.parse(linkInfo.canonicalUrl)))
                                prepare()
                                play()
                            }
                        }
                        LaunchedEffect(embedPaused) {
                            if (embedPaused) streamPlayer.pause() else streamPlayer.play()
                        }
                        DisposableEffect(streamPlayer) {
                            onDispose { runCatching { streamPlayer.release() } }
                        }
                        AndroidView(
                            factory = { ctx ->
                                PlayerView(ctx).apply {
                                    useController = true
                                    player = streamPlayer
                                }
                            },
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else if (!linkInfo.embedUrl.isNullOrBlank()) {
                        KairoVideoEmbedWebView(
                            embedUrl = linkInfo.embedUrl,
                            isPaused = embedPaused,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            onPublishShort(
                                "Shared ${linkInfo.kind.label}",
                                linkInfo.canonicalUrl,
                                linkInfo.kind.label,
                                120,
                                "video,embed",
                                null,
                                linkInfo.canonicalUrl,
                                "fx_r34_phonk_zoom",
                                "PHONK_DRIFT",
                            ) {
                                standaloneEmbedPreview = null
                            }
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Save to Feed", color = KairoPureWhite)
                    }
                    Button(
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(linkInfo.canonicalUrl)))
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = KairoVibrantBlue, contentColor = KairoPureWhite),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Open Video ↗")
                    }
                }
            }
        }
    }

    // Comments Bottom Sheet
    val commentTarget = displayedPosts.firstOrNull { it.id == commentTargetPostId }
        ?: shortsState.posts.firstOrNull { it.id == commentTargetPostId }
    if (commentTarget != null) {
        var commentInput by remember(commentTarget.id) { mutableStateOf("") }
        ModalBottomSheet(
            onDismissRequest = { commentTargetPostId = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = Color(0xFF12151C),
            contentColor = Color.White,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .heightIn(max = 520.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "${commentTarget.comments.size} Comments",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )

                if (commentTarget.comments.isEmpty()) {
                    Text(
                        text = "No comments yet — leave the first comment below.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF9CA3AF),
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f, fill = false),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(commentTarget.comments, key = { it.id }) { cm ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top,
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "${cm.authorName} (${cm.authorHandle})",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color(0xFF9CA3AF),
                                    )
                                    Text(
                                        text = cm.text,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color.White,
                                    )
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    IconButton(
                                        onClick = { onToggleCommentLike(commentTarget.id, cm.id) },
                                        modifier = Modifier.size(32.dp),
                                    ) {
                                        Icon(
                                            if (cm.likedByMe) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                            contentDescription = "Like comment",
                                            tint = if (cm.likedByMe) KairoHotPink else Color(0xFF9CA3AF),
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                    Text("${cm.likes}", style = MaterialTheme.typography.labelSmall, color = Color(0xFF9CA3AF))
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = Color(0xFF232A38))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = commentInput,
                        onValueChange = { commentInput = it },
                        placeholder = { Text("Add comment...") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("shorts_comment_input"),
                    )
                    Button(
                        onClick = {
                            onAddComment(commentTarget.id, commentInput) {
                                commentInput = ""
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = KairoVibrantBlue, contentColor = KairoPureWhite),
                        modifier = Modifier.testTag("shorts_comment_send"),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send")
                    }
                }
            }
        }
    }

    // Creator Profile & Follower System Bottom Sheet
    val profileHandle = creatorProfileHandle
    if (profileHandle != null) {
        val creator = shortsState.creators.firstOrNull { it.handle.equals(profileHandle, ignoreCase = true) }
            ?: ShortsCreatorAccount(
                handle = profileHandle,
                displayName = if (profileHandle.equals(shortsState.myHandle, ignoreCase = true)) shortsState.myDisplayName else profileHandle,
                bio = shortsState.myBio,
                followersCount = shortsState.myFollowersCount,
                followingCount = shortsState.myFollowingCount,
                totalLikes = shortsState.myTotalLikes,
            )
        val isMe = creator.handle.equals(shortsState.myHandle, ignoreCase = true)
        val isFollowed = shortsState.followingHandles.any { it.equals(creator.handle, ignoreCase = true) }
        val creatorVideos = shortsState.posts.filter { it.creatorHandle.equals(creator.handle, ignoreCase = true) }

        ModalBottomSheet(
            onDismissRequest = { creatorProfileHandle = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = Color(0xFF12151C),
            contentColor = Color.White,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(60.dp)
                            .clip(CircleShape)
                            .background(Color(creator.accentHex)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(creator.displayName.take(1).uppercase(), style = MaterialTheme.typography.headlineMedium, color = Color.White, fontWeight = FontWeight.ExtraBold)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(creator.displayName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            if (creator.verified) {
                                Icon(Icons.Rounded.Verified, contentDescription = null, tint = KairoVibrantBlue, modifier = Modifier.size(18.dp))
                            }
                        }
                        Text(creator.handle, style = MaterialTheme.typography.bodySmall, color = KairoVibrantBlue)
                        if (creator.bio.isNotBlank()) {
                            Text(creator.bio, style = MaterialTheme.typography.bodySmall, color = Color(0xFFD1D5DB))
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF181D27))
                        .padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    CreatorStatCol("Followers", formatCompactCount(if (isMe) shortsState.myFollowersCount else creator.followersCount))
                    CreatorStatCol("Following", formatCompactCount(if (isMe) shortsState.myFollowingCount else creator.followingCount))
                    CreatorStatCol("Likes", formatCompactCount(if (isMe) shortsState.myTotalLikes else creator.totalLikes))
                }

                if (isMe) {
                    OutlinedButton(
                        onClick = { showEditProfileDialog = true },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Edit My Handle & Bio", color = Color.White)
                    }
                } else {
                    Button(
                        onClick = { onToggleFollow(creator.handle) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isFollowed) Color(0xFF232B3A) else KairoHotPink,
                            contentColor = Color.White,
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("profile_sheet_follow_button"),
                    ) {
                        Text(if (isFollowed) "Following" else "+ Follow ${creator.handle}", fontWeight = FontWeight.Bold)
                    }
                }

                Text("Videos (${creatorVideos.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(creatorVideos, key = { it.id }) { vid ->
                        Surface(
                            onClick = {
                                creatorProfileHandle = null
                                val idx = displayedPosts.indexOfFirst { it.id == vid.id }
                                if (idx >= 0) {
                                    scope.launch { pagerState.scrollToPage(idx) }
                                } else {
                                    activeTab = FeedTabMode.FOR_YOU
                                    searchQuery = ""
                                    activeTagFilter = "All"
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFF181D27),
                            border = BorderStroke(1.dp, Color(vid.primaryColorHex).copy(alpha = 0.55f)),
                            modifier = Modifier.width(130.dp),
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(vid.title, style = MaterialTheme.typography.labelLarge, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Text("${formatCompactCount(vid.likesCount)} likes", style = MaterialTheme.typography.labelSmall, color = KairoHotPink)
                            }
                        }
                    }
                }
            }
        }
    }

    // + Post Video OR Video Link/Embed Sheet
    if (showCreatePostSheet) {
        PostShortBottomSheet(
            initialLinkMode = initialPostAsLink,
            allAssets = allAssets,
            exportJobs = exportJobs,
            artistTracks = artistTracks,
            onPublish = { title, caption, sound, bpm, tags, uri, externalLink, effectId ->
                onPublishShort(title, caption, sound, bpm, tags, uri, externalLink, effectId, "PHONK_DRIFT") {
                    showCreatePostSheet = false
                    activeTab = FeedTabMode.FOR_YOU
                    searchQuery = ""
                    activeTagFilter = "All"
                    scope.launch { pagerState.scrollToPage(0) }
                }
            },
            onDismiss = { showCreatePostSheet = false },
            onStatusToast = onStatusToast,
        )
    }

    if (showEditProfileDialog) {
        var name by remember { mutableStateOf(shortsState.myDisplayName) }
        var handle by remember { mutableStateOf(shortsState.myHandle) }
        var bio by remember { mutableStateOf(shortsState.myBio) }
        AlertDialog(
            onDismissRequest = { showEditProfileDialog = false },
            title = { Text("Edit Creator Profile") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Display Name") }, singleLine = true)
                    OutlinedTextField(value = handle, onValueChange = { handle = it }, label = { Text("Handle (@...)") }, singleLine = true)
                    OutlinedTextField(value = bio, onValueChange = { bio = it }, label = { Text("Bio") }, maxLines = 3)
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateMyProfile(name, handle, bio)
                    showEditProfileDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showEditProfileDialog = false }) { Text("Cancel") }
            },
        )
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun KairoVideoEmbedWebView(
    embedUrl: String,
    isPaused: Boolean,
    modifier: Modifier = Modifier,
) {
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    LaunchedEffect(webViewRef, isPaused) {
        val wv = webViewRef ?: return@LaunchedEffect
        runCatching {
            if (isPaused) {
                wv.evaluateJavascript("document.querySelectorAll('video,audio').forEach(e=>e.pause());", null)
                wv.onPause()
            } else {
                wv.onResume()
            }
        }
    }

    DisposableEffect(embedUrl) {
        onDispose {
            runCatching {
                webViewRef?.stopLoading()
                webViewRef?.onPause()
                webViewRef?.destroy()
            }
            webViewRef = null
        }
    }

    AndroidView(
        factory = { ctx ->
            WebView(ctx).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                )
                settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = true
                    mediaPlaybackRequiresUserGesture = false
                    allowFileAccess = false
                    allowContentAccess = false
                    mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                    loadWithOverviewMode = true
                    useWideViewPort = true
                }
                webChromeClient = WebChromeClient()
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                        val uri = request?.url ?: return false
                        val safe = uri.scheme.equals("https", ignoreCase = true)
                        return !safe
                    }
                }
                loadUrl(embedUrl)
                webViewRef = this
            }
        },
        update = { wv ->
            if (wv.url != embedUrl) {
                wv.loadUrl(embedUrl)
            }
        },
        modifier = modifier,
    )
}

@Composable
private fun CreatorStatCol(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.ExtraBold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color(0xFF9CA3AF))
    }
}

@Composable
private fun TikTokRailButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    countLabel: String,
    onClick: () -> Unit,
    tag: String,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.testTag(tag),
    ) {
        IconButton(
            onClick = onClick,
            modifier = Modifier
                .size(44.dp)
                .minimumInteractiveComponentSize(),
        ) {
            Icon(
                icon,
                contentDescription = countLabel,
                tint = tint,
                modifier = Modifier.size(30.dp),
            )
        }
        Text(
            text = countLabel,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun SpinningSoundDisc(
    accent: Color,
    isSpinning: Boolean,
    onClick: () -> Unit,
) {
    val inf = rememberInfiniteTransition(label = "disc")
    val deg by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart),
        label = "deg",
    )
    Box(
        modifier = Modifier
            .size(44.dp)
            .rotate(if (isSpinning) deg else 0f)
            .clip(CircleShape)
            .background(Color(0xFF141820))
            .border(5.dp, Color(0xFF282D38), CircleShape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(16.dp)
                .clip(CircleShape)
                .background(accent),
        )
    }
}

@Composable
private fun keyBurstEffect(
    tick: Int,
    offset: Offset,
    onFinish: () -> Unit,
) {
    val progress = remember(tick) { Animatable(0f) }
    LaunchedEffect(tick) {
        progress.snapTo(0f)
        progress.animateTo(1f, tween(650))
        onFinish()
    }
    val scale = 0.6f + progress.value * 1.15f
    val alpha = (1f - progress.value).coerceIn(0f, 1f)
    Box(
        modifier = Modifier
            .offset {
                IntOffset((offset.x - 44.dp.toPx()).roundToInt(), (offset.y - 44.dp.toPx()).roundToInt())
            }
            .size(88.dp),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            Icons.Rounded.Favorite,
            contentDescription = null,
            tint = KairoHotPink.copy(alpha = alpha),
            modifier = Modifier.size((48f * scale).dp),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PostShortBottomSheet(
    initialLinkMode: Boolean = false,
    allAssets: List<MediaAssetEntity>,
    exportJobs: List<ExportJobEntity>,
    artistTracks: List<ArtistMusicTrack>,
    onPublish: (
        title: String,
        caption: String,
        sound: String,
        bpm: Int,
        tags: String,
        uri: Uri?,
        externalLink: String?,
        effectId: String,
    ) -> Unit,
    onDismiss: () -> Unit,
    onStatusToast: (String) -> Unit,
) {
    val kairoColors = LocalKairoColors.current
    var postModeIsLink by remember(initialLinkMode) { mutableStateOf(initialLinkMode) }
    var title by remember { mutableStateOf("") }
    var caption by remember { mutableStateOf("") }
    var tags by remember { mutableStateOf("") }
    var selectedSound by remember { mutableStateOf(artistTracks.firstOrNull()?.title ?: "Original Sound") }
    var selectedBpm by remember { mutableIntStateOf(artistTracks.firstOrNull()?.bpm ?: 140) }
    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var selectedVideoLabel by remember { mutableStateOf("Pick Video from Device / Exports") }
    var linkUrl by remember { mutableStateOf("") }
    var showMediaPicker by remember { mutableStateOf(false) }

    val parsedLink = remember(linkUrl) {
        if (linkUrl.isBlank()) null else KairoVideoLinkParser.parse(linkUrl)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color(0xFF12151C),
        contentColor = Color.White,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Post Video or Link Embed", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !postModeIsLink,
                    onClick = { postModeIsLink = false },
                    label = { Text("Device Video / Export") },
                )
                FilterChip(
                    selected = postModeIsLink,
                    onClick = { postModeIsLink = true },
                    label = { Text("Video Link / Embed") },
                )
            }

            if (postModeIsLink) {
                OutlinedTextField(
                    value = linkUrl,
                    onValueChange = { linkUrl = it },
                    label = { Text("YouTube, TikTok, Vimeo, Streamable or .mp4 URL") },
                    placeholder = { Text("https://youtu.be/... or https://.../video.mp4") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("post_short_link_input"),
                )
                parsedLink?.let { p ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (p.safe) Color(0xFF151C2B) else Color(0xFF2B1318),
                        border = BorderStroke(1.dp, if (p.safe) KairoVibrantBlue else KairoHotPink),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(p.kind.label, style = MaterialTheme.typography.labelMedium, color = if (p.safe) KairoVibrantBlue else KairoHotPink, fontWeight = FontWeight.Bold)
                            Text(
                                text = if (p.safe) (p.embedUrl ?: p.canonicalUrl) else (p.errorReason ?: "Invalid URL"),
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFD1D5DB),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            } else {
                OutlinedButton(
                    onClick = { showMediaPicker = true },
                    modifier = Modifier.fillMaxWidth().testTag("post_short_pick_video"),
                ) {
                    Icon(Icons.Rounded.Videocam, contentDescription = null, tint = KairoHotPink)
                    Spacer(Modifier.width(8.dp))
                    Text(selectedVideoLabel, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }

                val completedExports = remember(exportJobs) {
                    exportJobs.filter { it.status == "COMPLETED" && !it.outputUriString.isNullOrBlank() }.take(3)
                }
                if (completedExports.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(completedExports, key = { it.id }) { job ->
                            FilterChip(
                                selected = selectedUri?.toString() == job.outputUriString,
                                onClick = {
                                    selectedUri = job.outputUriString?.let { Uri.parse(it) }
                                    val exportLabel = job.projectTitle.ifBlank {
                                        job.outputUriString.orEmpty().substringAfterLast('/')
                                    }
                                    selectedVideoLabel = "Export: $exportLabel"
                                },
                                label = { Text("Export ${job.resolutionLabel}") },
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Title") },
                placeholder = { Text("Give this video or embed a title") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = caption,
                onValueChange = { caption = it },
                label = { Text("Caption (optional)") },
                maxLines = 2,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = tags,
                onValueChange = { tags = it },
                label = { Text("Hashtags (optional, comma separated)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            if (artistTracks.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(artistTracks, key = { it.id }) { tr ->
                        FilterChip(
                            selected = selectedSound == tr.title,
                            onClick = {
                                selectedSound = tr.title
                                selectedBpm = tr.bpm
                            },
                            label = { Text("${tr.title} (${tr.bpm})") },
                        )
                    }
                }
            }

            val canSubmit = if (postModeIsLink) parsedLink?.safe == true && parsedLink.kind != ParsedVideoLinkKind.INTERNAL_KAIRO else selectedUri != null
            Button(
                onClick = {
                    onPublish(
                        title,
                        caption,
                        selectedSound,
                        selectedBpm,
                        tags,
                        if (postModeIsLink) null else selectedUri,
                        if (postModeIsLink) parsedLink?.canonicalUrl else null,
                        "fx_r34_phonk_zoom",
                    )
                },
                enabled = canSubmit,
                colors = ButtonDefaults.buttonColors(containerColor = KairoHotPink, contentColor = KairoPureWhite),
                modifier = Modifier.fillMaxWidth().testTag("post_short_publish_button"),
            ) {
                Text(if (postModeIsLink) "Post Embedded Link" else "Post Video", fontWeight = FontWeight.Bold)
            }
        }
    }

    if (showMediaPicker) {
        KairoCustomMediaPickerSheet(
            title = "Select Video to Post",
            initialTab = 0,
            allowMultiple = false,
            libraryAssets = allAssets,
            artistTracks = artistTracks,
            onDismiss = { showMediaPicker = false },
            onConfirmSelection = { result ->
                showMediaPicker = false
                val picked = result.uris.firstOrNull()
                    ?: result.existingAssets.firstOrNull()?.uriString?.let { Uri.parse(it) }
                if (picked != null) {
                    selectedUri = picked
                    selectedVideoLabel = picked.lastPathSegment ?: "Selected Clip"
                } else {
                    onStatusToast("Select a video clip first")
                }
            },
        )
    }
}

private fun copyToClipboard(context: Context, label: String, text: String) {
    runCatching {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText(label, text))
    }
}

private fun formatCompactCount(count: Int): String = when {
    count >= 1_000_000 -> String.format("%.1fM", count / 1_000_000f)
    count >= 1_000 -> String.format("%.1fK", count / 1_000f)
    else -> count.toString()
}
