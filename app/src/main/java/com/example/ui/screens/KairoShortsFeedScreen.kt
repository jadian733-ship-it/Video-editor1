package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.view.ViewGroup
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
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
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
import com.example.data.local.MediaAssetEntity
import com.example.data.local.ShortVideoPost
import com.example.data.local.ShortsCreatorAccount
import com.example.data.local.ShortsFeedSnapshot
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
        effectId: String,
        shaderStyle: String,
        onDone: (ShortVideoPost) -> Unit,
    ) -> Unit,
    onRemixPost: (ShortVideoPost) -> Unit,
    onOpenChaosZone: () -> Unit,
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
    var showEditProfileDialog by remember { mutableStateOf(false) }

    // Double-tap heart burst state
    var heartBurstOffset by remember { mutableStateOf<Offset?>(null) }
    var heartBurstTick by remember { mutableIntStateOf(0) }

    val trendingTags = remember { listOf("All", "phonk", "amv", "r34", "velocity", "memes", "tutorial", "gaming", "discord", "music") }

    val displayedPosts = remember(shortsState.posts, shortsState.followingHandles, activeTab, searchQuery, activeTagFilter) {
        val base = KairoShortsRepository.searchPosts(
            posts = shortsState.posts,
            query = searchQuery,
            tagFilter = activeTagFilter,
            onlyFollowing = if (activeTab == FeedTabMode.FOLLOWING) shortsState.followingHandles else null,
        )
        base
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

    LaunchedEffect(displayedPosts.size) {
        if (pagerState.currentPage >= displayedPosts.size && displayedPosts.isNotEmpty()) {
            pagerState.scrollToPage(0)
        }
    }

    // Shared lightweight ExoPlayer so scrolling through user-posted videos never leaks codecs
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
    LaunchedEffect(exoPlayer, activePost?.id, activePost?.videoUriString, isMuted, isPaused, isSearchOpen) {
        val player = exoPlayer ?: return@LaunchedEffect
        val uriStr = activePost?.videoUriString
        if (uriStr.isNullOrBlank() || isSearchOpen) {
            runCatching { player.pause() }
        } else {
            runCatching {
                player.setMediaItem(MediaItem.fromUri(Uri.parse(uriStr)))
                player.prepare()
                player.volume = if (isMuted) 0f else 1f
                if (isPaused) player.pause() else player.play()
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF06070A)),
    ) {
        if (displayedPosts.isEmpty()) {
            // Friendly empty state for Following or Search
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(
                    Icons.Rounded.Videocam,
                    contentDescription = null,
                    tint = kairoColors.kairoCyan,
                    modifier = Modifier.size(56.dp),
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = if (activeTab == FeedTabMode.FOLLOWING) "No videos from followed creators yet" else "No matching videos found",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (activeTab == FeedTabMode.FOLLOWING) {
                        "Follow creators on For You or search @handles to build your custom feed."
                    } else {
                        "Try another keyword or clear your hashtag filter."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFF9CA3AF),
                )
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            activeTab = FeedTabMode.FOR_YOU
                            searchQuery = ""
                            activeTagFilter = "All"
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = kairoColors.kairoCyan, contentColor = Color(0xFF061018)),
                    ) {
                        Text("Back to For You", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(onClick = { isSearchOpen = true }) {
                        Text("Search Creators", color = Color.White)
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
                ) {
                    // Video surface: real ExoPlayer if local/exported video URI exists, otherwise rich 60fps shader-motion canvas
                    if (!post.videoUriString.isNullOrBlank() && isCurrentPage && exoPlayer != null) {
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
                    } else {
                        TikTokProceduralMotionCanvas(
                            post = post,
                            isPlaying = isCurrentPage && !isPaused && !isSearchOpen,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }

                    // Bottom & top subtle readability scrims
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0.0f to Color(0x9905070B),
                                    0.18f to Color.Transparent,
                                    0.58f to Color.Transparent,
                                    0.85f to Color(0xB305070B),
                                    1.0f to Color(0xEC05070B),
                                ),
                            ),
                    )

                    // Play/Pause center badge when paused
                    AnimatedVisibility(
                        visible = isPaused && isCurrentPage,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier.align(Alignment.Center),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(76.dp)
                                .clip(CircleShape)
                                .background(Color(0x88000000))
                                .border(1.5.dp, Color.White.copy(alpha = 0.4f), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Rounded.PlayArrow,
                                contentDescription = "Paused, tap to play",
                                tint = Color.White,
                                modifier = Modifier.size(44.dp),
                            )
                        }
                    }

                    // Double-tap burst heart
                    if (heartBurstOffset != null && isCurrentPage) {
                        keyBurstEffect(heartBurstTick, heartBurstOffset!!) {
                            heartBurstOffset = null
                        }
                    }

                    // Right TikTok Action Rail
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 10.dp, bottom = 22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp),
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
                                    color = if (isFollowed) Color(0xFF10B981) else Color(0xFFFF2A6D),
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

                        // Like
                        TikTokRailButton(
                            icon = if (post.likedByMe) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            tint = if (post.likedByMe) Color(0xFFFF2A6D) else Color.White,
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
                            tint = if (post.bookmarkedByMe) Color(0xFFFBBF24) else Color.White,
                            countLabel = formatCompactCount(post.bookmarksCount),
                            onClick = { onToggleBookmark(post.id) },
                            tag = "shorts_bookmark_${post.id}",
                        )

                        // Share
                        TikTokRailButton(
                            icon = Icons.Rounded.Share,
                            tint = Color.White,
                            countLabel = formatCompactCount(post.sharesCount),
                            onClick = {
                                onSharePost(post.id)
                                runCatching {
                                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(
                                            Intent.EXTRA_TEXT,
                                            "Watch '${post.title}' by ${post.creatorHandle} on KAIRO Studio! #kairo ${post.tags.joinToString(" ") { "#$it" }}",
                                        )
                                    }
                                    context.startActivity(Intent.createChooser(sendIntent, "Share Short"))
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

                    // Bottom-Left Metadata + Remix Action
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
                                    tint = kairoColors.kairoCyan,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                            if (!isMe) {
                                Surface(
                                    onClick = { onToggleFollow(post.creatorHandle) },
                                    shape = RoundedCornerShape(99.dp),
                                    color = if (isFollowed) Color(0x44FFFFFF) else Color(0xFFE11D48),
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

                        Text(
                            text = post.caption,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFE5EAF2),
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                onClick = { onRemixPost(post) },
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xCC0D2330),
                                border = BorderStroke(1.dp, kairoColors.kairoCyan.copy(alpha = 0.7f)),
                                modifier = Modifier.testTag("shorts_remix_${post.id}"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = kairoColors.kairoCyan, modifier = Modifier.size(14.dp))
                                    Text(
                                        text = "Use Style in Studio",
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
                            Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = kairoColors.kairoCyan, modifier = Modifier.size(15.dp))
                            Text(
                                text = "${post.soundTitle} • ${post.bpm} BPM",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    // Bottom playback progress bar
                    if (isCurrentPage) {
                        var progress by remember(post.id) { mutableFloatStateOf(0f) }
                        LaunchedEffect(post.id, isPaused, isSearchOpen) {
                            val stepMs = 100L
                            val dur = post.durationMs.coerceAtLeast(4_000L).toFloat()
                            while (true) {
                                delay(stepMs)
                                if (!isPaused && !isSearchOpen) {
                                    progress = (progress + stepMs / dur) % 1f
                                }
                            }
                        }
                        LinearProgressIndicator(
                            progress = { progress },
                            color = kairoColors.kairoCyan,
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

        // Top TikTok Bar: Quick Menu | Following / For You | Post + Chaos + Search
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
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Surface(
                        onClick = onOpenQuickMenu,
                        shape = CircleShape,
                        color = Color(0x88141820),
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
                        onClick = onOpenChaosZone,
                        shape = CircleShape,
                        color = Color(0x9924123D),
                        border = BorderStroke(1.dp, Color(0xFFA855F7).copy(alpha = 0.65f)),
                        modifier = Modifier.testTag("shorts_chaos_button"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(Icons.Rounded.Casino, contentDescription = "Random Chaos", tint = Color(0xFFFBBF24), modifier = Modifier.size(15.dp))
                            Text(
                                text = "${shortsState.auraScore}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                            )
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
                                    .background(kairoColors.kairoCyan),
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(
                        onClick = { showCreatePostSheet = true },
                        shape = CircleShape,
                        color = kairoColors.kairoCyan,
                        modifier = Modifier
                            .size(36.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("shorts_post_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Add, contentDescription = "Post Video", tint = Color(0xFF061018), modifier = Modifier.size(20.dp))
                        }
                    }

                    Surface(
                        onClick = { isSearchOpen = !isSearchOpen },
                        shape = CircleShape,
                        color = if (isSearchOpen) kairoColors.kairoCyan else Color(0x88141820),
                        modifier = Modifier
                            .size(36.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("shorts_search_toggle"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                if (isSearchOpen) Icons.Rounded.Close else Icons.Rounded.Search,
                                contentDescription = "Search Videos & Creators",
                                tint = if (isSearchOpen) Color(0xFF061018) else Color.White,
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
                    border = BorderStroke(1.dp, kairoColors.kairoCyan),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text("Filter: #$activeTagFilter", style = MaterialTheme.typography.labelSmall, color = Color.White)
                        Icon(Icons.Rounded.Close, contentDescription = "Clear filter", tint = kairoColors.kairoCyan, modifier = Modifier.size(14.dp))
                    }
                }
            }
        }

        // Full Search Overlay (search videos, hashtags & creators + 1-tap follow)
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
                            placeholder = { Text("Search videos, #tags, @creators, sounds...") },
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
                            Text("Done", color = kairoColors.kairoCyan, fontWeight = FontWeight.Bold)
                        }
                    }

                    // Hashtag Filter Strip
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(trendingTags) { tag ->
                            FilterChip(
                                selected = activeTagFilter.equals(tag, ignoreCase = true),
                                onClick = { activeTagFilter = tag },
                                label = { Text(if (tag == "All") "All" else "#$tag") },
                            )
                        }
                    }

                    // Creators Directory (Follow / Following)
                    Text(
                        text = "Creators (${matchingCreators.size})",
                        style = MaterialTheme.typography.titleSmall,
                        color = kairoColors.kairoCyan,
                        fontWeight = FontWeight.Bold,
                    )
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
                                            Text(creator.displayName.take(1), color = Color(0xFF061018), fontWeight = FontWeight.ExtraBold)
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
                                            containerColor = if (isFollowed) Color(0xFF252D3D) else Color(0xFFFF2A6D),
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

                    // Matching Videos List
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
                                        Text(post.caption, style = MaterialTheme.typography.bodySmall, color = Color(0xFFB6C0D0), maxLines = 2, overflow = TextOverflow.Ellipsis)
                                        Text("${post.creatorHandle} • ${formatCompactCount(post.likesCount)} likes • ${post.bpm} BPM", style = MaterialTheme.typography.labelSmall, color = kairoColors.kairoCyan)
                                    }
                                }
                            }
                        }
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

                // Quick Emoji Reactions
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf("🔥", "💀", "⚡", "💯", "😭", "🚗💨").forEach { emoji ->
                        Surface(
                            onClick = { commentInput += emoji },
                            shape = CircleShape,
                            color = Color(0xFF1C222D),
                        ) {
                            Text(emoji, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp), fontSize = 18.sp)
                        }
                    }
                }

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
                                        tint = if (cm.likedByMe) Color(0xFFFF2A6D) else Color(0xFF9CA3AF),
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                                Text("${cm.likes}", style = MaterialTheme.typography.labelSmall, color = Color(0xFF9CA3AF))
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
                        colors = ButtonDefaults.buttonColors(containerColor = kairoColors.kairoCyan, contentColor = Color(0xFF061018)),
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
                specialty = "KAIRO Creator",
                followersCount = shortsState.myFollowersCount,
                followingCount = shortsState.myFollowingCount,
                totalLikes = shortsState.myTotalLikes,
                badges = shortsState.unlockedBadges,
                auraScore = shortsState.auraScore,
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
                        Text(creator.displayName.take(1).uppercase(), style = MaterialTheme.typography.headlineMedium, color = Color(0xFF061018), fontWeight = FontWeight.ExtraBold)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(creator.displayName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            if (creator.verified) {
                                Icon(Icons.Rounded.Verified, contentDescription = null, tint = kairoColors.kairoCyan, modifier = Modifier.size(18.dp))
                            }
                        }
                        Text(creator.handle, style = MaterialTheme.typography.bodySmall, color = kairoColors.kairoCyan)
                        Text(creator.bio, style = MaterialTheme.typography.bodySmall, color = Color(0xFFD1D5DB))
                    }
                }

                // Followers / Following / Likes / Aura counters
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
                    CreatorStatCol("Aura", formatCompactCount(if (isMe) shortsState.auraScore else creator.auraScore))
                }

                if (creator.badges.isNotEmpty()) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        creator.badges.forEach { badge ->
                            Surface(
                                shape = CircleShape,
                                color = Color(0xFF1E293B),
                                border = BorderStroke(1.dp, kairoColors.kairoCyan.copy(alpha = 0.5f)),
                            ) {
                                Text(badge, style = MaterialTheme.typography.labelSmall, color = kairoColors.kairoCyan, modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp))
                            }
                        }
                    }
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
                            containerColor = if (isFollowed) Color(0xFF232B3A) else Color(0xFFFF2A6D),
                            contentColor = Color.White,
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("profile_sheet_follow_button"),
                    ) {
                        Text(if (isFollowed) "Following ✓" else "+ Follow ${creator.handle}", fontWeight = FontWeight.Bold)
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
                            modifier = Modifier.width(120.dp),
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(vid.title, style = MaterialTheme.typography.labelLarge, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Text("${formatCompactCount(vid.likesCount)} ❤", style = MaterialTheme.typography.labelSmall, color = Color(0xFFFF2A6D))
                            }
                        }
                    }
                }
            }
        }
    }

    // + Post Video Sheet (uses Custom Media Picker, NEVER default file explorer)
    if (showCreatePostSheet) {
        PostShortBottomSheet(
            allAssets = allAssets,
            exportJobs = exportJobs,
            artistTracks = artistTracks,
            onPublish = { title, caption, sound, bpm, tags, uri, effectId ->
                onPublishShort(title, caption, sound, bpm, tags, uri, effectId, "PHONK_DRIFT") {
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
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showEditProfileDialog = false },
            title = { Text("Edit Creator Identity") },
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
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .testTag(tag),
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(Color(0x55000000)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(28.dp))
        }
        Spacer(Modifier.height(2.dp))
        Text(
            text = countLabel,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun SpinningSoundDisc(
    accent: Color,
    isSpinning: Boolean,
    onClick: () -> Unit,
) {
    val inf = rememberInfiniteTransition(label = "vinyl")
    val angle by inf.animateFloat(
        initialValue = 0f,
        targetValue = if (isSpinning) 360f else 0f,
        animationSpec = infiniteRepeatable(tween(3600, easing = LinearEasing), RepeatMode.Restart),
        label = "discAngle",
    )
    Box(
        modifier = Modifier
            .size(44.dp)
            .rotate(angle)
            .clip(CircleShape)
            .background(Color(0xFF141820))
            .border(3.dp, accent, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Rounded.GraphicEq, contentDescription = "Sound", tint = Color.White, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun TikTokProceduralMotionCanvas(
    post: ShortVideoPost,
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
) {
    val inf = rememberInfiniteTransition(label = "motion_${post.id}")
    val phase by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = (60_000 / post.bpm.coerceIn(70, 200)).coerceIn(320, 900) * 4, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "beatPhase",
    )
    val c1 = Color(post.primaryColorHex)
    val c2 = Color(post.secondaryColorHex)

    Box(modifier = modifier) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF07090F), c1.copy(alpha = 0.25f), c2.copy(alpha = 0.22f), Color(0xFF07090F)),
                ),
            )
            val rad = phase * 2f * PI.toFloat()
            val cx = size.width * 0.5f + cos(rad) * (size.width * 0.14f)
            val cy = size.height * 0.43f + sin(rad * 2f) * (size.height * 0.08f)
            val pulse = 0.72f + 0.28f * sin(rad * 4f)

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(c1.copy(alpha = 0.55f), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = (size.width * 0.65f * pulse).coerceAtLeast(10f),
                ),
                center = Offset(cx, cy),
                radius = (size.width * 0.65f * pulse).coerceAtLeast(10f),
            )

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(c2.copy(alpha = 0.45f), Color.Transparent),
                    center = Offset(size.width - cx, size.height * 0.55f),
                    radius = (size.width * 0.5f).coerceAtLeast(10f),
                ),
                center = Offset(size.width - cx, size.height * 0.55f),
                radius = (size.width * 0.5f).coerceAtLeast(10f),
            )

            // Speed lines / cyberpunk kinetic bars reacting to BPM
            val barCount = 14
            val spacing = size.width / (barCount + 2)
            for (i in 0 until barCount) {
                val amp = 0.3f + 0.7f * ((sin(rad * 2f + i * 0.7f) + 1f) * 0.5f)
                val x = spacing * (i + 1.5f)
                val barH = size.height * 0.14f * amp
                drawLine(
                    color = if (i % 2 == 0) c1.copy(alpha = 0.48f) else c2.copy(alpha = 0.42f),
                    start = Offset(x, size.height * 0.54f),
                    end = Offset(x, size.height * 0.54f - barH),
                    strokeWidth = 6f,
                )
            }
        }

        // Center showcase badge showing style & BPM
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = (-64).dp)
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = Color(0x880B0D11),
                border = BorderStroke(1.dp, c1.copy(alpha = 0.7f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(Icons.Rounded.Bolt, contentDescription = null, tint = c1, modifier = Modifier.size(14.dp))
                    Text(
                        text = "${post.shaderStyle.replace('_', ' ')} • ${post.bpm} BPM",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            Text(
                text = post.title,
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White.copy(alpha = 0.92f),
                fontWeight = FontWeight.ExtraBold,
            )
            if (!isPlaying) {
                Icon(Icons.Rounded.Pause, contentDescription = null, tint = Color.White.copy(alpha = 0.6f))
            }
        }
    }
}

@Composable
private fun keyBurstEffect(
    tick: Int,
    offset: Offset,
    onDone: () -> Unit,
) {
    val scale = remember(tick) { Animatable(0.4f) }
    val alpha = remember(tick) { Animatable(1f) }
    LaunchedEffect(tick) {
        launch { scale.animateTo(1.5f, tween(340)) }
        alpha.animateTo(0f, tween(520))
        onDone()
    }
    Icon(
        Icons.Rounded.Favorite,
        contentDescription = null,
        tint = Color(0xFFFF2A6D).copy(alpha = alpha.value),
        modifier = Modifier
            .offset {
                IntOffset(
                    (offset.x - 42f).roundToInt(),
                    (offset.y - 42f).roundToInt(),
                )
            }
            .size((72 * scale.value).dp),
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PostShortBottomSheet(
    allAssets: List<MediaAssetEntity>,
    exportJobs: List<ExportJobEntity>,
    artistTracks: List<ArtistMusicTrack>,
    onPublish: (title: String, caption: String, sound: String, bpm: Int, tags: String, uri: Uri?, effectId: String) -> Unit,
    onDismiss: () -> Unit,
    onStatusToast: (String) -> Unit,
) {
    val kairoColors = LocalKairoColors.current
    var title by remember { mutableStateOf("") }
    var caption by remember { mutableStateOf("") }
    var tags by remember { mutableStateOf("phonk, kairo, velocity") }
    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var selectedVideoLabel by remember { mutableStateOf("No video attached (uses live FX stage)") }
    var selectedSound by remember { mutableStateOf(artistTracks.firstOrNull()?.title ?: "R34 Midnight Drift (Loop)") }
    var selectedBpm by remember { mutableIntStateOf(artistTracks.firstOrNull()?.bpm ?: 142) }
    var showMediaPicker by remember { mutableStateOf(false) }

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
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Post Short to For You Feed", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(
                text = "Pick an exported MP4 or device clip (always screened by Anti-Virus Shield) or post a live FX card.",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF9CA3AF),
            )

            OutlinedButton(
                onClick = { showMediaPicker = true },
                modifier = Modifier.fillMaxWidth().testTag("post_short_pick_video"),
            ) {
                Icon(Icons.Rounded.Videocam, contentDescription = null, tint = kairoColors.kairoCyan)
                Spacer(Modifier.width(8.dp))
                Text(selectedVideoLabel, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }

            // Quick-select recent completed exports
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

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Video Title") },
                placeholder = { Text("e.g. R34 Drift Velocity") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = caption,
                onValueChange = { caption = it },
                label = { Text("Caption") },
                placeholder = { Text("Rate this transition 1-10 🔥") },
                maxLines = 2,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = tags,
                onValueChange = { tags = it },
                label = { Text("Hashtags (comma separated)") },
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
                            label = { Text("🎵 ${tr.title} (${tr.bpm})") },
                        )
                    }
                }
            }

            Button(
                onClick = {
                    onPublish(title, caption, selectedSound, selectedBpm, tags, selectedUri, "fx_r34_phonk_zoom")
                },
                colors = ButtonDefaults.buttonColors(containerColor = kairoColors.kairoCyan, contentColor = Color(0xFF061018)),
                modifier = Modifier.fillMaxWidth().testTag("post_short_publish_button"),
            ) {
                Text("Publish Now (+150 Aura)", fontWeight = FontWeight.Bold)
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

private fun formatCompactCount(count: Int): String = when {
    count >= 1_000_000 -> String.format("%.1fM", count / 1_000_000f)
    count >= 1_000 -> String.format("%.1fK", count / 1_000f)
    else -> count.toString()
}
