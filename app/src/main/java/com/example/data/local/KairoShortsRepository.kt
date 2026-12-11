package com.example.data.local

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import com.example.security.KairoSecurityScanner
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream
import java.net.URI
import java.util.UUID

enum class ParsedVideoLinkKind(val label: String) {
    INTERNAL_KAIRO("KAIRO Video"),
    YOUTUBE("YouTube Embed"),
    VIMEO("Vimeo Embed"),
    TIKTOK("TikTok Embed"),
    STREAMABLE("Streamable Embed"),
    DIRECT_VIDEO("Direct Video Stream"),
    WEB_EMBED("Web Video Embed"),
    INVALID("Invalid Link"),
}

data class ParsedVideoLink(
    val kind: ParsedVideoLinkKind,
    val canonicalUrl: String,
    val embedUrl: String? = null,
    val isDirectStream: Boolean = false,
    val internalPostId: String? = null,
    val safe: Boolean = true,
    val errorReason: String? = null,
)

object KairoVideoLinkParser {
    private val directVideoExts = listOf(".mp4", ".webm", ".mov", ".m4v", ".m3u8")

    fun parse(rawInput: String): ParsedVideoLink {
        val trimmed = rawInput.trim()
        if (trimmed.isBlank()) {
            return ParsedVideoLink(ParsedVideoLinkKind.INVALID, "", safe = false, errorReason = "Paste a video link first.")
        }

        // Support internal deep links: kairo://video/<postId> or https://kairo.app/video/<postId>
        if (trimmed.startsWith("kairo://", ignoreCase = true)) {
            val uri = runCatching { URI(trimmed) }.getOrNull()
            val id = uri?.path?.trim('/')?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
                ?: uri?.host?.takeIf { it != "video" && it != "short" }
            return if (!id.isNullOrBlank()) {
                ParsedVideoLink(
                    kind = ParsedVideoLinkKind.INTERNAL_KAIRO,
                    canonicalUrl = "kairo://video/$id",
                    internalPostId = id,
                )
            } else {
                ParsedVideoLink(ParsedVideoLinkKind.INVALID, trimmed, safe = false, errorReason = "Invalid KAIRO video link.")
            }
        }

        val withScheme = if (!trimmed.contains("://")) "https://$trimmed" else trimmed
        val scan = KairoSecurityScanner.scanExternalUrl(withScheme)
        if (!scan.safe) {
            return ParsedVideoLink(
                kind = ParsedVideoLinkKind.INVALID,
                canonicalUrl = withScheme,
                safe = false,
                errorReason = scan.summary,
            )
        }

        val parsed = runCatching { URI(withScheme) }.getOrNull()
            ?: return ParsedVideoLink(ParsedVideoLinkKind.INVALID, withScheme, safe = false, errorReason = "Malformed URL.")
        val host = parsed.host?.lowercase().orEmpty().removePrefix("www.").removePrefix("m.")
        val path = parsed.path.orEmpty()
        val query = parsed.query.orEmpty()

        if (host == "kairo.app" && (path.startsWith("/video/") || path.startsWith("/short/"))) {
            val id = path.trim('/').substringAfterLast('/').takeIf { it.isNotBlank() }
            if (id != null) {
                return ParsedVideoLink(
                    kind = ParsedVideoLinkKind.INTERNAL_KAIRO,
                    canonicalUrl = withScheme,
                    internalPostId = id,
                )
            }
        }

        // YouTube (watch?v=, youtu.be/, shorts/, embed/)
        val ytId: String? = when {
            host == "youtu.be" -> path.trim('/').substringBefore('/').takeIf { it.isNotBlank() }
            host.endsWith("youtube.com") && path.startsWith("/shorts/") ->
                path.removePrefix("/shorts/").substringBefore('/').takeIf { it.isNotBlank() }
            host.endsWith("youtube.com") && path.startsWith("/embed/") ->
                path.removePrefix("/embed/").substringBefore('/').takeIf { it.isNotBlank() }
            host.endsWith("youtube.com") -> extractQueryParam(query, "v")
            else -> null
        }
        if (!ytId.isNullOrBlank()) {
            val cleanId = ytId.replace(Regex("[^A-Za-z0-9_-]"), "")
            return ParsedVideoLink(
                kind = ParsedVideoLinkKind.YOUTUBE,
                canonicalUrl = "https://youtu.be/$cleanId",
                embedUrl = "https://www.youtube.com/embed/$cleanId?playsinline=1&rel=0",
            )
        }

        // Vimeo
        if (host.endsWith("vimeo.com")) {
            val vimeoId = path.trim('/').substringAfterLast('/').filter { it.isDigit() }
            if (vimeoId.isNotBlank()) {
                return ParsedVideoLink(
                    kind = ParsedVideoLinkKind.VIMEO,
                    canonicalUrl = "https://vimeo.com/$vimeoId",
                    embedUrl = "https://player.vimeo.com/video/$vimeoId",
                )
            }
        }

        // TikTok
        if (host.endsWith("tiktok.com")) {
            val videoId = Regex("/video/(\\d+)").find(path)?.groupValues?.getOrNull(1)
            if (!videoId.isNullOrBlank()) {
                return ParsedVideoLink(
                    kind = ParsedVideoLinkKind.TIKTOK,
                    canonicalUrl = withScheme,
                    embedUrl = "https://www.tiktok.com/embed/v2/$videoId",
                )
            }
            return ParsedVideoLink(
                kind = ParsedVideoLinkKind.WEB_EMBED,
                canonicalUrl = withScheme,
                embedUrl = withScheme,
            )
        }

        // Streamable
        if (host.endsWith("streamable.com")) {
            val sid = path.trim('/').substringAfterLast('/').takeIf { it.isNotBlank() }
            if (sid != null) {
                return ParsedVideoLink(
                    kind = ParsedVideoLinkKind.STREAMABLE,
                    canonicalUrl = "https://streamable.com/$sid",
                    embedUrl = "https://streamable.com/e/$sid",
                )
            }
        }

        // Direct MP4 / WebM / HLS streams
        val lowerPath = path.lowercase()
        if (directVideoExts.any { lowerPath.endsWith(it) }) {
            return ParsedVideoLink(
                kind = ParsedVideoLinkKind.DIRECT_VIDEO,
                canonicalUrl = withScheme,
                embedUrl = withScheme,
                isDirectStream = true,
            )
        }

        return ParsedVideoLink(
            kind = ParsedVideoLinkKind.WEB_EMBED,
            canonicalUrl = withScheme,
            embedUrl = withScheme,
        )
    }

    private fun extractQueryParam(query: String, key: String): String? {
        if (query.isBlank()) return null
        return query.split("&")
            .mapNotNull { pair ->
                val idx = pair.indexOf('=')
                if (idx <= 0) null else pair.substring(0, idx) to pair.substring(idx + 1)
            }
            .firstOrNull { it.first == key }
            ?.second
            ?.takeIf { it.isNotBlank() }
    }
}

@Serializable
data class ShortsComment(
    val id: String = UUID.randomUUID().toString(),
    val authorHandle: String,
    val authorName: String,
    val text: String,
    val likes: Int = 0,
    val likedByMe: Boolean = false,
    val createdAtMs: Long = System.currentTimeMillis(),
)

@Serializable
data class ShortsCreatorAccount(
    val handle: String,
    val displayName: String,
    val bio: String = "",
    val specialty: String = "Creator",
    val verified: Boolean = false,
    val followersCount: Int = 0,
    val followingCount: Int = 0,
    val totalLikes: Int = 0,
    val accentHex: Long = 0xFF3B82F6,
)

@Serializable
data class ShortVideoPost(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val caption: String,
    val creatorHandle: String,
    val creatorName: String,
    val soundTitle: String,
    val bpm: Int = 120,
    val tags: List<String> = emptyList(),
    val durationMs: Long = 14_000L,
    val shaderStyle: String = "PHONK_DRIFT",
    val primaryColorHex: Long = 0xFF3B82F6,
    val secondaryColorHex: Long = 0xFFFF2A6D,
    val videoUriString: String? = null,
    val externalLinkUrl: String? = null,
    val embedUrl: String? = null,
    val linkProvider: String? = null,
    val effectId: String = "fx_r34_phonk_zoom",
    val remixCode: String = "",
    val likesCount: Int = 0,
    val comments: List<ShortsComment> = emptyList(),
    val bookmarksCount: Int = 0,
    val sharesCount: Int = 0,
    val likedByMe: Boolean = false,
    val bookmarkedByMe: Boolean = false,
    val createdAtMs: Long = System.currentTimeMillis(),
) {
    val shareLink: String get() = externalLinkUrl ?: "kairo://video/$id"
}

@Serializable
data class ShortsFeedPersistedState(
    val schemaVersion: Int = 2,
    val myHandle: String = "@you_kairo",
    val myDisplayName: String = "Kairo Creator",
    val myBio: String = "",
    val followingHandles: List<String> = emptyList(),
    val followerHandles: List<String> = emptyList(),
    val creators: List<ShortsCreatorAccount> = emptyList(),
    val posts: List<ShortVideoPost> = emptyList(),
)

data class ShortsFeedSnapshot(
    val myHandle: String = "@you_kairo",
    val myDisplayName: String = "Kairo Creator",
    val myBio: String = "",
    val followingHandles: Set<String> = emptySet(),
    val followerHandles: Set<String> = emptySet(),
    val creators: List<ShortsCreatorAccount> = emptyList(),
    val posts: List<ShortVideoPost> = emptyList(),
) {
    val myFollowersCount: Int get() = followerHandles.size
    val myFollowingCount: Int get() = followingHandles.size
    val myTotalLikes: Int
        get() = posts.filter { it.creatorHandle.equals(myHandle, ignoreCase = true) }.sumOf { it.likesCount }
}

class KairoShortsRepository(
    private val context: Context,
    private val firestoreProvider: () -> FirebaseFirestore?,
    private val authProvider: () -> FirebaseAuth?,
    private val userAccountStateDao: UserAccountStateDao? = null,
    private val shortPostDao: ShortPostDao? = null,
) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
    }

    private val dir: File
        get() = File(context.filesDir, "shorts_feed").apply { mkdirs() }
    private val stateFile: File
        get() = File(dir, "shorts_state.json")

    private val _state = MutableStateFlow(ShortsFeedSnapshot())
    val state: StateFlow<ShortsFeedSnapshot> = _state.asStateFlow()

    suspend fun loadAndSeed() = withContext(Dispatchers.IO) {
        val dbProfile = runCatching { userAccountStateDao?.getActive() }.getOrNull()
        val dbPosts = runCatching {
            shortPostDao?.getAll().orEmpty().mapNotNull { entity ->
                runCatching { json.decodeFromString<ShortVideoPost>(entity.postJson) }.getOrNull()
            }
        }.getOrDefault(emptyList())

        val persisted = if (stateFile.exists()) {
            runCatching { json.decodeFromString<ShortsFeedPersistedState>(stateFile.readText()) }.getOrNull()
        } else {
            null
        }

        if (dbProfile != null || dbPosts.isNotEmpty()) {
            val following = dbProfile?.followingHandlesJson
                ?.let { runCatching { json.decodeFromString<List<String>>(it) }.getOrNull() }
                .orEmpty()
                .toSet()
            val followers = dbProfile?.followerHandlesJson
                ?.let { runCatching { json.decodeFromString<List<String>>(it) }.getOrNull() }
                .orEmpty()
                .toSet()
            val creators = dbPosts.map { p ->
                ShortsCreatorAccount(
                    handle = p.creatorHandle,
                    displayName = p.creatorName,
                )
            }.distinctBy { it.handle.lowercase() }
            _state.value = ShortsFeedSnapshot(
                myHandle = dbProfile?.handle ?: persisted?.myHandle ?: "@you_kairo",
                myDisplayName = dbProfile?.displayName ?: persisted?.myDisplayName ?: "Kairo Creator",
                myBio = dbProfile?.bio ?: persisted?.myBio ?: "",
                followingHandles = following.ifEmpty { persisted?.followingHandles.orEmpty().toSet() },
                followerHandles = followers.ifEmpty { persisted?.followerHandles.orEmpty().toSet() },
                creators = creators,
                posts = dbPosts.sortedByDescending { it.createdAtMs },
            )
        } else if (persisted != null && persisted.schemaVersion >= 2) {
            val snap = persisted.toSnapshot()
            _state.value = snap
            persistSnapshotToRoom(snap)
        } else {
            val clean = ShortsFeedPersistedState(
                schemaVersion = 2,
                myHandle = persisted?.myHandle ?: "@you_kairo",
                myDisplayName = persisted?.myDisplayName ?: "Kairo Creator",
                myBio = persisted?.myBio ?: "",
            )
            savePersisted(clean)
            val snap = clean.toSnapshot()
            _state.value = snap
            persistSnapshotToRoom(snap)
        }

        // Pull user's saved cloud follow/like/bookmark state when signed in
        runCatching {
            val uid = authProvider()?.currentUser?.uid ?: return@runCatching
            val db = firestoreProvider() ?: return@runCatching
            val userDoc = db.collection("users").document(uid)
                .collection("bookmarks").document("__kairo_user_state__")
                .get()
                .await()
            if (userDoc.exists()) {
                val cloudFollowing = (userDoc.get("followingHandles") as? List<*>)
                    ?.mapNotNull { it as? String }
                    ?.toSet()
                    .orEmpty()
                val cloudLikedIds = (userDoc.get("likedPostIds") as? List<*>)
                    ?.mapNotNull { it as? String }
                    ?.toSet()
                    .orEmpty()
                val cloudBookmarkedIds = (userDoc.get("bookmarkedPostIds") as? List<*>)
                    ?.mapNotNull { it as? String }
                    ?.toSet()
                    .orEmpty()
                val cloudHandle = userDoc.getString("myHandle")?.takeIf { it.isNotBlank() } ?: _state.value.myHandle
                val cloudName = userDoc.getString("myDisplayName")?.takeIf { it.isNotBlank() } ?: _state.value.myDisplayName
                val cloudBio = userDoc.getString("myBio") ?: _state.value.myBio
                val updatedPosts = _state.value.posts.map { p ->
                    p.copy(
                        likedByMe = p.likedByMe || p.id in cloudLikedIds,
                        bookmarkedByMe = p.bookmarkedByMe || p.id in cloudBookmarkedIds,
                    )
                }
                updateAndSave(
                    _state.value.copy(
                        myHandle = cloudHandle,
                        myDisplayName = cloudName,
                        myBio = cloudBio,
                        followingHandles = _state.value.followingHandles + cloudFollowing,
                        posts = updatedPosts,
                    ),
                    syncToCloud = false,
                )
            }
        }

        // Sync ONLY real Firebase Firestore posts & creator profiles when signed in / configured
        runCatching {
            val db = firestoreProvider() ?: return@runCatching
            val snap = db.collection("posts")
                .whereEqualTo("category", "SHORTS_FEED")
                .limit(30)
                .get()
                .await()
            val cloudPosts = snap.documents.mapNotNull { doc ->
                val caption = doc.getString("caption") ?: return@mapNotNull null
                val rawLink = doc.getString("externalLinkUrl")
                val parsed = rawLink?.let { KairoVideoLinkParser.parse(it) }?.takeIf { it.safe }
                ShortVideoPost(
                    id = "cloud_${doc.id}",
                    title = doc.getString("title") ?: "Video Post",
                    caption = caption,
                    creatorHandle = "@${(doc.getString("authorName") ?: "creator").lowercase().replace(" ", "_")}",
                    creatorName = doc.getString("authorName") ?: "Creator",
                    soundTitle = doc.getString("recipeSummary") ?: "Original Sound",
                    externalLinkUrl = parsed?.canonicalUrl,
                    embedUrl = parsed?.embedUrl,
                    linkProvider = parsed?.kind?.label,
                    videoUriString = if (parsed?.isDirectStream == true) parsed.canonicalUrl else doc.getString("videoUriString"),
                    likesCount = (doc.getLong("likeCount") ?: 0L).toInt().coerceAtLeast(0),
                    createdAtMs = doc.getLong("createdAt") ?: System.currentTimeMillis(),
                )
            }
            if (cloudPosts.isNotEmpty()) {
                val merged = (_state.value.posts + cloudPosts).distinctBy { it.id }.sortedByDescending { it.createdAtMs }
                val cloudCreators = cloudPosts.map { p ->
                    ShortsCreatorAccount(
                        handle = p.creatorHandle,
                        displayName = p.creatorName,
                    )
                }
                val mergedCreators = (_state.value.creators + cloudCreators).distinctBy { it.handle.lowercase() }
                updateAndSave(_state.value.copy(posts = merged, creators = mergedCreators))
            }
        }
    }

    suspend fun toggleLike(postId: String, forceLike: Boolean = false) = withContext(Dispatchers.IO) {
        val current = _state.value
        var creatorToBump: String? = null
        var likeDelta = 0
        val nextPosts = current.posts.map { post ->
            if (post.id != postId) {
                post
            } else {
                val nextLiked = if (forceLike) true else !post.likedByMe
                if (nextLiked == post.likedByMe) {
                    post
                } else {
                    likeDelta = if (nextLiked) 1 else -1
                    creatorToBump = post.creatorHandle
                    post.copy(
                        likedByMe = nextLiked,
                        likesCount = (post.likesCount + likeDelta).coerceAtLeast(0),
                    )
                }
            }
        }
        val nextCreators = if (creatorToBump != null && likeDelta != 0) {
            current.creators.map { c ->
                if (c.handle.equals(creatorToBump, ignoreCase = true)) {
                    c.copy(totalLikes = (c.totalLikes + likeDelta).coerceAtLeast(0))
                } else {
                    c
                }
            }
        } else {
            current.creators
        }
        updateAndSave(current.copy(posts = nextPosts, creators = nextCreators))
    }

    suspend fun toggleBookmark(postId: String) = withContext(Dispatchers.IO) {
        val current = _state.value
        val nextPosts = current.posts.map { post ->
            if (post.id != postId) {
                post
            } else {
                val nextSaved = !post.bookmarkedByMe
                val delta = if (nextSaved) 1 else -1
                post.copy(
                    bookmarkedByMe = nextSaved,
                    bookmarksCount = (post.bookmarksCount + delta).coerceAtLeast(0),
                )
            }
        }
        updateAndSave(current.copy(posts = nextPosts))
    }

    suspend fun incrementShare(postId: String) = withContext(Dispatchers.IO) {
        val current = _state.value
        val nextPosts = current.posts.map { post ->
            if (post.id == postId) post.copy(sharesCount = post.sharesCount + 1) else post
        }
        updateAndSave(current.copy(posts = nextPosts))
    }

    suspend fun addComment(postId: String, rawText: String): Result<ShortsComment> = withContext(Dispatchers.IO) {
        runCatching {
            val clean = rawText.trim().take(240)
            require(clean.isNotEmpty()) { "Write a comment first!" }
            val current = _state.value
            val user = authProvider()?.currentUser
            val myName = user?.displayName?.takeIf { it.isNotBlank() } ?: current.myDisplayName
            val comment = ShortsComment(
                authorHandle = current.myHandle,
                authorName = myName,
                text = clean,
            )
            val nextPosts = current.posts.map { post ->
                if (post.id == postId) post.copy(comments = listOf(comment) + post.comments) else post
            }
            updateAndSave(current.copy(posts = nextPosts))
            comment
        }
    }

    suspend fun toggleCommentLike(postId: String, commentId: String) = withContext(Dispatchers.IO) {
        val current = _state.value
        val nextPosts = current.posts.map { post ->
            if (post.id != postId) {
                post
            } else {
                post.copy(
                    comments = post.comments.map { cm ->
                        if (cm.id != commentId) cm
                        else {
                            val liked = !cm.likedByMe
                            cm.copy(likedByMe = liked, likes = (cm.likes + if (liked) 1 else -1).coerceAtLeast(0))
                        }
                    },
                )
            }
        }
        updateAndSave(current.copy(posts = nextPosts))
    }

    suspend fun toggleFollowCreator(handle: String): Boolean = withContext(Dispatchers.IO) {
        val current = _state.value
        val normalized = if (handle.startsWith("@")) handle else "@$handle"
        val currentlyFollowing = current.followingHandles.any { it.equals(normalized, ignoreCase = true) }
        val nextFollowing = if (currentlyFollowing) {
            current.followingHandles.filterNot { it.equals(normalized, ignoreCase = true) }.toSet()
        } else {
            current.followingHandles + normalized
        }
        val delta = if (currentlyFollowing) -1 else 1
        val nextCreators = current.creators.map { c ->
            if (c.handle.equals(normalized, ignoreCase = true)) {
                c.copy(followersCount = (c.followersCount + delta).coerceAtLeast(0))
            } else {
                c
            }
        }
        updateAndSave(
            current.copy(
                followingHandles = nextFollowing,
                creators = nextCreators,
            ),
        )
        !currentlyFollowing
    }

    suspend fun updateMyProfile(displayName: String, handle: String, bio: String) = withContext(Dispatchers.IO) {
        val current = _state.value
        val cleanHandle = handle.trim().let { if (it.startsWith("@")) it else "@$it" }.ifBlank { current.myHandle }
        val cleanName = displayName.trim().ifBlank { current.myDisplayName }
        val cleanBio = bio.trim()
        updateAndSave(
            current.copy(
                myHandle = cleanHandle,
                myDisplayName = cleanName,
                myBio = cleanBio,
            ),
        )
    }

    suspend fun publishShort(
        title: String,
        caption: String,
        soundTitle: String,
        bpm: Int,
        tagsRaw: String,
        sourceUri: Uri?,
        externalLinkUrl: String? = null,
        effectId: String = "fx_r34_phonk_zoom",
        shaderStyle: String = "PHONK_DRIFT",
    ): Result<ShortVideoPost> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanTitle = title.trim().ifBlank { "My KAIRO Video" }.take(60)
            val cleanCaption = caption.trim().take(240)
            var persistedUriString: String? = null
            var durationMs = 14_000L
            var parsedLink: ParsedVideoLink? = null

            if (!externalLinkUrl.isNullOrBlank()) {
                val parsed = KairoVideoLinkParser.parse(externalLinkUrl)
                require(parsed.safe) { parsed.errorReason ?: "Blocked or invalid video URL" }
                require(parsed.kind != ParsedVideoLinkKind.INTERNAL_KAIRO) {
                    "This is already a KAIRO video link (${parsed.canonicalUrl})"
                }
                parsedLink = parsed
                if (parsed.isDirectStream) {
                    persistedUriString = parsed.canonicalUrl
                }
            } else if (sourceUri != null) {
                val mime = context.contentResolver.getType(sourceUri) ?: "video/mp4"
                val displayName = resolveDisplayName(sourceUri) ?: "short_${System.currentTimeMillis()}.mp4"
                val scan = KairoSecurityScanner.scanMediaUri(context, sourceUri, displayName, mime)
                require(scan.safe) { "Anti-Virus Shield blocked video upload: ${scan.summary}" }

                val id = "vid_${UUID.randomUUID().toString().take(8)}"
                val ext = displayName.substringAfterLast('.', "mp4").lowercase().take(6)
                val localFile = File(dir, "$id.$ext")
                if (sourceUri.scheme == "file" && sourceUri.path != null) {
                    File(sourceUri.path!!).copyTo(localFile, overwrite = true)
                } else {
                    context.contentResolver.openInputStream(sourceUri)?.use { inp ->
                        FileOutputStream(localFile).use { out -> inp.copyTo(out) }
                    } ?: error("Could not read selected video file.")
                }
                val fileUri = Uri.fromFile(localFile)
                persistedUriString = fileUri.toString()
                durationMs = extractDurationMs(fileUri).coerceIn(3_000L, 300_000L)
            } else {
                error("Pick a video file or paste a video link to post.")
            }

            val parsedTags = tagsRaw.split(",", " ", "#")
                .map { it.trim().lowercase() }
                .filter { it.isNotBlank() }
                .distinct()

            val current = _state.value
            val user = authProvider()?.currentUser
            val creatorName = user?.displayName?.takeIf { it.isNotBlank() } ?: current.myDisplayName
            val post = ShortVideoPost(
                title = cleanTitle,
                caption = cleanCaption,
                creatorHandle = current.myHandle,
                creatorName = creatorName,
                soundTitle = soundTitle.ifBlank { parsedLink?.kind?.label ?: "Original Audio" },
                bpm = bpm.coerceIn(70, 200),
                tags = parsedTags,
                durationMs = durationMs,
                shaderStyle = shaderStyle,
                videoUriString = persistedUriString,
                externalLinkUrl = parsedLink?.canonicalUrl,
                embedUrl = parsedLink?.embedUrl,
                linkProvider = parsedLink?.kind?.label,
                effectId = effectId,
                likesCount = 0,
                comments = emptyList(),
                bookmarksCount = 0,
                sharesCount = 0,
                likedByMe = false,
                bookmarkedByMe = false,
            )

            val existingMe = current.creators.firstOrNull { it.handle.equals(current.myHandle, ignoreCase = true) }
            val updatedCreators = if (existingMe == null) {
                listOf(
                    ShortsCreatorAccount(
                        handle = current.myHandle,
                        displayName = creatorName,
                        bio = current.myBio,
                        specialty = "KAIRO Creator",
                        verified = user != null,
                        followersCount = current.followerHandles.size,
                        followingCount = current.followingHandles.size,
                        totalLikes = 0,
                        accentHex = 0xFF3B82F6,
                    ),
                ) + current.creators
            } else {
                current.creators
            }

            updateAndSave(
                current.copy(
                    posts = listOf(post) + current.posts,
                    creators = updatedCreators,
                ),
            )

            if (user != null) {
                runCatching {
                    firestoreProvider()?.collection("posts")?.add(
                        mapOf(
                            "authorUid" to user.uid,
                            "authorName" to creatorName,
                            "title" to post.title,
                            "caption" to post.caption,
                            "category" to "SHORTS_FEED",
                            "recipeSummary" to post.soundTitle,
                            "externalLinkUrl" to (post.externalLinkUrl ?: ""),
                            "likeCount" to 0L,
                            "reportCount" to 0L,
                            "createdAt" to post.createdAtMs,
                        ),
                    )?.await()
                }
            }
            post
        }
    }

    private fun extractDurationMs(uri: Uri): Long {
        val retriever = MediaMetadataRetriever()
        return runCatching {
            if (uri.scheme == "file" && !uri.path.isNullOrBlank()) {
                retriever.setDataSource(uri.path)
            } else {
                retriever.setDataSource(context, uri)
            }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 14_000L
        }.getOrDefault(14_000L).also {
            runCatching { retriever.release() }
        }
    }

    private fun resolveDisplayName(uri: Uri): String? {
        if (uri.scheme == "file") return uri.lastPathSegment
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (c.moveToFirst() && idx >= 0) c.getString(idx) else null
            }
        }.getOrNull()
    }

    private fun updateAndSave(next: ShortsFeedSnapshot, syncToCloud: Boolean = true) {
        _state.value = next
        savePersisted(next.toPersisted())
        runCatching {
            kotlinx.coroutines.runBlocking {
                persistSnapshotToRoom(next)
                if (syncToCloud) syncUserStateToFirestore(next)
            }
        }
    }

    private suspend fun persistSnapshotToRoom(snap: ShortsFeedSnapshot) {
        val currentUser = authProvider()?.currentUser
        userAccountStateDao?.upsert(
            UserAccountStateEntity(
                id = "active_user",
                uid = currentUser?.uid,
                email = currentUser?.email,
                displayName = snap.myDisplayName,
                handle = snap.myHandle,
                bio = snap.myBio,
                followingHandlesJson = json.encodeToString(snap.followingHandles.toList()),
                followerHandlesJson = json.encodeToString(snap.followerHandles.toList()),
                likedPostIdsJson = json.encodeToString(snap.posts.filter { it.likedByMe }.map { it.id }),
                bookmarkedPostIdsJson = json.encodeToString(snap.posts.filter { it.bookmarkedByMe }.map { it.id }),
                updatedAt = System.currentTimeMillis(),
            ),
        )
        shortPostDao?.upsertAll(
            snap.posts.map { post ->
                ShortPostEntity(
                    id = post.id,
                    creatorHandle = post.creatorHandle,
                    title = post.title,
                    likesCount = post.likesCount,
                    bookmarksCount = post.bookmarksCount,
                    createdAtMs = post.createdAtMs,
                    syncedToCloud = post.id.startsWith("cloud_"),
                    postJson = json.encodeToString(post),
                )
            },
        )
    }

    private suspend fun syncUserStateToFirestore(snap: ShortsFeedSnapshot) {
        val user = authProvider()?.currentUser ?: return
        val db = firestoreProvider() ?: return
        runCatching {
            db.collection("users").document(user.uid)
                .collection("bookmarks").document("__kairo_user_state__")
                .set(
                    mapOf(
                        "userId" to user.uid,
                        "myHandle" to snap.myHandle,
                        "myDisplayName" to snap.myDisplayName,
                        "myBio" to snap.myBio,
                        "followingHandles" to snap.followingHandles.toList(),
                        "likedPostIds" to snap.posts.filter { it.likedByMe }.map { it.id },
                        "bookmarkedPostIds" to snap.posts.filter { it.bookmarkedByMe }.map { it.id },
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                .await()
        }
    }

    private fun savePersisted(persisted: ShortsFeedPersistedState) {
        runCatching {
            stateFile.writeText(json.encodeToString(persisted))
        }
    }

    private fun ShortsFeedPersistedState.toSnapshot(): ShortsFeedSnapshot = ShortsFeedSnapshot(
        myHandle = myHandle,
        myDisplayName = myDisplayName,
        myBio = myBio,
        followingHandles = followingHandles.toSet(),
        followerHandles = followerHandles.toSet(),
        creators = creators,
        posts = posts,
    )

    private fun ShortsFeedSnapshot.toPersisted(): ShortsFeedPersistedState = ShortsFeedPersistedState(
        schemaVersion = 2,
        myHandle = myHandle,
        myDisplayName = myDisplayName,
        myBio = myBio,
        followingHandles = followingHandles.toList(),
        followerHandles = followerHandles.toList(),
        creators = creators,
        posts = posts,
    )

    companion object {
        fun searchPosts(
            posts: List<ShortVideoPost>,
            query: String,
            tagFilter: String? = null,
            onlyFollowing: Set<String>? = null,
        ): List<ShortVideoPost> {
            val cleanQuery = query.trim().removePrefix("#").lowercase()
            val cleanTag = tagFilter?.trim()?.removePrefix("#")?.lowercase()?.takeIf { it.isNotBlank() && it != "all" }
            return posts.filter { post ->
                val matchesFollow = onlyFollowing == null || onlyFollowing.any { it.equals(post.creatorHandle, ignoreCase = true) }
                val matchesTag = cleanTag == null || post.tags.any { it.equals(cleanTag, ignoreCase = true) } ||
                    post.caption.contains("#$cleanTag", ignoreCase = true)
                val matchesQuery = cleanQuery.isBlank() ||
                    post.title.contains(cleanQuery, ignoreCase = true) ||
                    post.caption.contains(cleanQuery, ignoreCase = true) ||
                    post.creatorHandle.contains(cleanQuery, ignoreCase = true) ||
                    post.creatorName.contains(cleanQuery, ignoreCase = true) ||
                    post.soundTitle.contains(cleanQuery, ignoreCase = true) ||
                    (post.linkProvider?.contains(cleanQuery, ignoreCase = true) == true) ||
                    (post.externalLinkUrl?.contains(cleanQuery, ignoreCase = true) == true) ||
                    post.tags.any { it.contains(cleanQuery, ignoreCase = true) }
                matchesFollow && matchesTag && matchesQuery
            }
        }
    }
}
