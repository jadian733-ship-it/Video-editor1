package com.example.data.local

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import com.example.security.KairoSecurityScanner
import com.google.firebase.auth.FirebaseAuth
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
import java.util.UUID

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
    val bio: String,
    val specialty: String,
    val verified: Boolean = false,
    val followersCount: Int = 1_200,
    val followingCount: Int = 84,
    val totalLikes: Int = 14_500,
    val accentHex: Long = 0xFF00E5FF,
    val badges: List<String> = emptyList(),
    val auraScore: Int = 4_200,
)

@Serializable
data class ShortVideoPost(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val caption: String,
    val creatorHandle: String,
    val creatorName: String,
    val soundTitle: String,
    val bpm: Int = 140,
    val tags: List<String> = emptyList(),
    val durationMs: Long = 14_000L,
    val shaderStyle: String = "PHONK_DRIFT",
    val primaryColorHex: Long = 0xFF00E5FF,
    val secondaryColorHex: Long = 0xFFFF2A6D,
    val videoUriString: String? = null,
    val effectId: String = "fx_r34_phonk_zoom",
    val remixCode: String = "",
    val likesCount: Int = 0,
    val comments: List<ShortsComment> = emptyList(),
    val bookmarksCount: Int = 0,
    val sharesCount: Int = 0,
    val likedByMe: Boolean = false,
    val bookmarkedByMe: Boolean = false,
    val createdAtMs: Long = System.currentTimeMillis(),
)

@Serializable
data class ShortsFeedPersistedState(
    val myHandle: String = "@you_kairo",
    val myDisplayName: String = "You (Kairo Creator)",
    val myBio: String = "Editing phonk, AMVs & random chaos in KAIRO ⚡",
    val followingHandles: List<String> = listOf("@kairo_director", "@r34_velocity"),
    val followerHandles: List<String> = listOf("@kairo_director", "@neon_synth", "@velvet_midnight", "@pixel_ninja14"),
    val auraScore: Int = 950,
    val chaosStreak: Int = 1,
    val unlockedBadges: List<String> = listOf("Day-1 Editor"),
    val creators: List<ShortsCreatorAccount> = emptyList(),
    val posts: List<ShortVideoPost> = emptyList(),
)

data class ShortsFeedSnapshot(
    val myHandle: String = "@you_kairo",
    val myDisplayName: String = "You (Kairo Creator)",
    val myBio: String = "Editing phonk, AMVs & random chaos in KAIRO ⚡",
    val followingHandles: Set<String> = emptySet(),
    val followerHandles: Set<String> = emptySet(),
    val auraScore: Int = 950,
    val chaosStreak: Int = 1,
    val unlockedBadges: List<String> = emptyList(),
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
        val persisted = if (stateFile.exists()) {
            runCatching { json.decodeFromString<ShortsFeedPersistedState>(stateFile.readText()) }.getOrNull()
        } else {
            null
        }

        if (persisted != null && persisted.posts.isNotEmpty() && persisted.creators.isNotEmpty()) {
            _state.value = persisted.toSnapshot()
            return@withContext
        }

        val seedCreators = listOf(
            ShortsCreatorAccount(
                handle = "@r34_velocity",
                displayName = "KuroVelocity",
                bio = "Midnight R34 GT-R edits • 142 BPM Phonk • Zero chill",
                specialty = "Car Reels & Velocity",
                verified = true,
                followersCount = 41_200,
                followingCount = 112,
                totalLikes = 684_000,
                accentHex = 0xFF00E5FF,
                badges = listOf("Speed Demon", "Phonk King", "60FPS Native"),
                auraScore = 48_900,
            ),
            ShortsCreatorAccount(
                handle = "@kairo_director",
                displayName = "Kairo Staff",
                bio = "Official KAIRO recipes, 1,000 FX showcases & 30-sec guides",
                specialty = "Tutorials & AI Cuts",
                verified = true,
                followersCount = 82_400,
                followingCount = 45,
                totalLikes = 1_290_000,
                accentHex = 0xFFA855F7,
                badges = listOf("Official", "Shader Architect"),
                auraScore = 99_999,
            ),
            ShortsCreatorAccount(
                handle = "@sakuga_kun14",
                displayName = "Ren (14) ⚡",
                bio = "14yo AMV grinder • frame-by-frame beat syncs & anime clips",
                specialty = "Anime AMVs",
                verified = true,
                followersCount = 23_800,
                followingCount = 310,
                totalLikes = 412_500,
                accentHex = 0xFFFF2A6D,
                badges = listOf("AMV Grinder", "Beat Tapper Pro"),
                auraScore = 31_400,
            ),
            ShortsCreatorAccount(
                handle = "@neon_synth",
                displayName = "Mugen Audio",
                bio = "Making free phonk & synth loops for the KAIRO music dir",
                specialty = "Artists Music",
                verified = true,
                followersCount = 29_500,
                followingCount = 67,
                totalLikes = 510_000,
                accentHex = 0xFF34D399,
                badges = listOf("Verified Artist", "132 BPM Drop"),
                auraScore = 27_100,
            ),
            ShortsCreatorAccount(
                handle = "@meme_lord_99",
                displayName = "bro.edits",
                bio = "unhinged memes, vine booms, & 3am speedruns 💀",
                specialty = "Meme Chaos",
                verified = false,
                followersCount = 15_900,
                followingCount = 420,
                totalLikes = 298_000,
                accentHex = 0xFFFBBF24,
                badges = listOf("Chaos Badge", "Vine Boom Enjoyer"),
                auraScore = 19_420,
            ),
            ShortsCreatorAccount(
                handle = "@velvet_midnight",
                displayName = "Velvet & Midnight",
                bio = "Discord hangout • weekly edit battles • discord.gg/EHTRbjJuYh",
                specialty = "Community & Collabs",
                verified = true,
                followersCount = 18_700,
                followingCount = 205,
                totalLikes = 340_100,
                accentHex = 0xFFEC4899,
                badges = listOf("Discord Server", "Collab Host"),
                auraScore = 35_000,
            ),
        )

        val now = System.currentTimeMillis()
        val seedPosts = listOf(
            ShortVideoPost(
                id = "short_r34_drift",
                title = "R34 Midnight Tokyo Drift Cut",
                caption = "Wait for the 142 BPM mirror flip + halation drop 🔥🔥 #phonk #r34 #velocity #kairo",
                creatorHandle = "@r34_velocity",
                creatorName = "KuroVelocity",
                soundTitle = "R34 Midnight Drift (Loop)",
                bpm = 142,
                tags = listOf("phonk", "r34", "car", "velocity", "trending"),
                durationMs = 15_000L,
                shaderStyle = "PHONK_DRIFT",
                primaryColorHex = 0xFF00E5FF,
                secondaryColorHex = 0xFFFF2A6D,
                effectId = "fx_r34_phonk_zoom",
                likesCount = 18_420,
                bookmarksCount = 3_910,
                sharesCount = 1_420,
                createdAtMs = now - 3_600_000L,
                comments = listOf(
                    ShortsComment(authorHandle = "@sakuga_kun14", authorName = "Ren (14) ⚡", text = "bro that beat switch literally gave me chills 💀🔥", likes = 412),
                    ShortsComment(authorHandle = "@velvet_midnight", authorName = "Velvet & Midnight", text = "Drop this in #edit-showcase on the Discord!!", likes = 189),
                ),
            ),
            ShortVideoPost(
                id = "short_sakuga_flash",
                title = "Locked-In Manga Impact Frames",
                caption = "Made this in 10 mins with Auto Beat Markers + Manga Flash ⚡ no cap #amv #anime #sakuga #edit",
                creatorHandle = "@sakuga_kun14",
                creatorName = "Ren (14) ⚡",
                soundTitle = "Sakura Drop Tension",
                bpm = 150,
                tags = listOf("amv", "anime", "sakuga", "beat", "viral"),
                durationMs = 12_500L,
                shaderStyle = "MANGA_IMPACT",
                primaryColorHex = 0xFFFF2A6D,
                secondaryColorHex = 0xFFFBBF24,
                effectId = "fx_manga_flash",
                likesCount = 12_940,
                bookmarksCount = 2_840,
                sharesCount = 910,
                createdAtMs = now - 7_200_000L,
                comments = listOf(
                    ShortsComment(authorHandle = "@kairo_director", authorName = "Kairo Staff", text = "Cleanest timing on the 3rd snare hit ⚡", likes = 275),
                    ShortsComment(authorHandle = "@meme_lord_99", authorName = "bro.edits", text = "aura +99999", likes = 140),
                ),
            ),
            ShortVideoPost(
                id = "short_meme_vineboom",
                title = "When the render hits 99% and your mom calls",
                caption = "literally me at 2am every night 💀😭 #memes #relatable #random #funny #kairo",
                creatorHandle = "@meme_lord_99",
                creatorName = "bro.edits",
                soundTitle = "Vine Boom + Glitch Zap",
                bpm = 124,
                tags = listOf("memes", "funny", "random", "chaos", "relatable"),
                durationMs = 9_500L,
                shaderStyle = "MEME_CHAOS",
                primaryColorHex = 0xFFFBBF24,
                secondaryColorHex = 0xFF00E5FF,
                effectId = "fx_rgb_split",
                likesCount = 24_610,
                bookmarksCount = 4_105,
                sharesCount = 5_380,
                createdAtMs = now - 10_800_000L,
                comments = listOf(
                    ShortsComment(authorHandle = "@r34_velocity", authorName = "KuroVelocity", text = "REALEST THING EVER POSTED ON HERE 😭💀", likes = 918),
                    ShortsComment(authorHandle = "@sakuga_kun14", authorName = "Ren (14) ⚡", text = "the sub boom at 0:04 broke my speaker lmaooo", likes = 304),
                ),
            ),
            ShortVideoPost(
                id = "short_kairo_tutorial_playhead",
                title = "30s Trick: Smooth Diamond Keyframes",
                caption = "Keep the cyan playhead centered while sliding the timeline + Ease Out curve ✨ #tutorial #capcut #kairo #tips",
                creatorHandle = "@kairo_director",
                creatorName = "Kairo Staff",
                soundTitle = "Cyber Neon Pulse",
                bpm = 128,
                tags = listOf("tutorial", "keyframes", "capcut", "tips"),
                durationMs = 18_000L,
                shaderStyle = "CYBER_GRID",
                primaryColorHex = 0xFFA855F7,
                secondaryColorHex = 0xFF00E5FF,
                effectId = "fx_diamond_zoom",
                likesCount = 9_850,
                bookmarksCount = 6_420,
                sharesCount = 1_190,
                createdAtMs = now - 14_400_000L,
                comments = listOf(
                    ShortsComment(authorHandle = "@neon_synth", authorName = "Mugen Audio", text = "Bookmarked!! so much faster now", likes = 190),
                ),
            ),
            ShortVideoPost(
                id = "short_velvet_chill",
                title = "Velvet & Midnight Late Night Vibes",
                caption = "Come hang out & make friends in our Discord server! 🌙✨ #velvetandmidnight #discord #vibes #chill",
                creatorHandle = "@velvet_midnight",
                creatorName = "Velvet & Midnight",
                soundTitle = "Velvet Bassline Cut",
                bpm = 132,
                tags = listOf("discord", "vibes", "chill", "collab", "velvet"),
                durationMs = 16_000L,
                shaderStyle = "VAPOR_HALATION",
                primaryColorHex = 0xFFEC4899,
                secondaryColorHex = 0xFF8B5CF6,
                effectId = "fx_halation",
                likesCount = 11_320,
                bookmarksCount = 2_190,
                sharesCount = 870,
                createdAtMs = now - 18_000_000L,
                comments = listOf(
                    ShortsComment(authorHandle = "@sakuga_kun14", authorName = "Ren (14) ⚡", text = "just joined the server, chillest people fr", likes = 211),
                ),
            ),
            ShortVideoPost(
                id = "short_music_mugen",
                title = "Free 132 BPM Phonk Track You Can Use!",
                caption = "Uploaded to Artists Music Directory — click 'Use Style' to drop it straight in your timeline 🎧 #music #phonk #artist",
                creatorHandle = "@neon_synth",
                creatorName = "Mugen Audio",
                soundTitle = "Velvet Bassline Cut (132 BPM)",
                bpm = 132,
                tags = listOf("music", "artist", "phonk", "audio", "free"),
                durationMs = 14_000L,
                shaderStyle = "AUDIO_REACT",
                primaryColorHex = 0xFF34D399,
                secondaryColorHex = 0xFF00E5FF,
                effectId = "fx_chromatic_pulse",
                likesCount = 7_640,
                bookmarksCount = 3_410,
                sharesCount = 620,
                createdAtMs = now - 21_600_000L,
                comments = listOf(
                    ShortsComment(authorHandle = "@r34_velocity", authorName = "KuroVelocity", text = "using this on my next supra cut 🚗💨", likes = 134),
                ),
            ),
            ShortVideoPost(
                id = "short_gaming_1tap",
                title = "Valorant / Gaming Synced 3D Shake",
                caption = "Auto Remove BG + 3D zoom shake on every snare 🔥 rate 1-10 #gaming #montage #velocity #fps",
                creatorHandle = "@r34_velocity",
                creatorName = "KuroVelocity",
                soundTitle = "Sub Impact Overdrive",
                bpm = 148,
                tags = listOf("gaming", "montage", "velocity", "shake"),
                durationMs = 11_000L,
                shaderStyle = "CYBER_GRID",
                primaryColorHex = 0xFF38BDF8,
                secondaryColorHex = 0xFFFF2A6D,
                effectId = "fx_diamond_zoom",
                likesCount = 15_280,
                bookmarksCount = 2_730,
                sharesCount = 980,
                createdAtMs = now - 25_200_000L,
                comments = listOf(
                    ShortsComment(authorHandle = "@meme_lord_99", authorName = "bro.edits", text = "solid 10/10 no glaze", likes = 155),
                ),
            ),
        )

        val initial = ShortsFeedPersistedState(
            creators = seedCreators,
            posts = seedPosts,
        )
        savePersisted(initial)
        _state.value = initial.toSnapshot()

        // Pull any optional Firestore short posts if signed in
        runCatching {
            val db = firestoreProvider() ?: return@runCatching
            val snap = db.collection("posts")
                .whereEqualTo("category", "SHORTS_FEED")
                .limit(20)
                .get()
                .await()
            val cloudPosts = snap.documents.mapNotNull { doc ->
                val caption = doc.getString("caption") ?: return@mapNotNull null
                ShortVideoPost(
                    id = "cloud_${doc.id}",
                    title = doc.getString("title") ?: "Community Short",
                    caption = caption,
                    creatorHandle = "@${(doc.getString("authorName") ?: "creator").lowercase().replace(" ", "_")}",
                    creatorName = doc.getString("authorName") ?: "Creator",
                    soundTitle = doc.getString("recipeSummary") ?: "Original Sound",
                    likesCount = (doc.getLong("likeCount") ?: 0L).toInt(),
                    createdAtMs = doc.getLong("createdAt") ?: now,
                )
            }
            if (cloudPosts.isNotEmpty()) {
                val merged = (_state.value.posts + cloudPosts).distinctBy { it.id }.sortedByDescending { it.createdAtMs }
                updateAndSave(_state.value.copy(posts = merged))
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
        val auraGain = if (likeDelta > 0) 5 else 0
        updateAndSave(
            current.copy(
                posts = nextPosts,
                creators = nextCreators,
                auraScore = current.auraScore + auraGain,
            ),
        )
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
        updateAndSave(current.copy(posts = nextPosts, auraScore = current.auraScore + 10))
    }

    suspend fun addComment(postId: String, rawText: String): Result<ShortsComment> = withContext(Dispatchers.IO) {
        runCatching {
            val clean = rawText.trim().take(240)
            require(clean.isNotEmpty()) { "Write a comment first!" }
            val current = _state.value
            val user = authProvider()?.currentUser
            val myName = user?.displayName?.takeIf { it.isNotBlank() } ?: current.myDisplayName
            val myHandle = current.myHandle
            val comment = ShortsComment(
                authorHandle = myHandle,
                authorName = myName,
                text = clean,
            )
            val nextPosts = current.posts.map { post ->
                if (post.id == postId) post.copy(comments = listOf(comment) + post.comments) else post
            }
            updateAndSave(current.copy(posts = nextPosts, auraScore = current.auraScore + 15))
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
        // Mutual vibe bonus: occasionally gain a fan follower back when engaging
        val nextFollowers = if (!currentlyFollowing && current.followerHandles.size < 12) {
            current.followerHandles + normalized
        } else {
            current.followerHandles
        }
        updateAndSave(
            current.copy(
                followingHandles = nextFollowing,
                followerHandles = nextFollowers,
                creators = nextCreators,
                auraScore = current.auraScore + if (!currentlyFollowing) 25 else 0,
            ),
        )
        !currentlyFollowing
    }

    suspend fun updateMyProfile(displayName: String, handle: String, bio: String) = withContext(Dispatchers.IO) {
        val current = _state.value
        val cleanHandle = handle.trim().let { if (it.startsWith("@")) it else "@$it" }.ifBlank { current.myHandle }
        val cleanName = displayName.trim().ifBlank { current.myDisplayName }
        val cleanBio = bio.trim().ifBlank { current.myBio }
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
        effectId: String = "fx_r34_phonk_zoom",
        shaderStyle: String = "PHONK_DRIFT",
    ): Result<ShortVideoPost> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanTitle = title.trim().ifBlank { "My KAIRO Cut" }.take(60)
            val cleanCaption = caption.trim().ifBlank { "Made in KAIRO Obsidian Studio ⚡ #kairo #edit" }.take(240)
            var persistedUriString: String? = null
            var durationMs = 14_000L

            if (sourceUri != null) {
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
                durationMs = extractDurationMs(fileUri).coerceIn(3_000L, 180_000L)
            }

            val parsedTags = tagsRaw.split(",", " ", "#")
                .map { it.trim().lowercase() }
                .filter { it.isNotBlank() }
                .ifEmpty { listOf("kairo", "edit", "viral") }
                .distinct()

            val current = _state.value
            val user = authProvider()?.currentUser
            val creatorName = user?.displayName?.takeIf { it.isNotBlank() } ?: current.myDisplayName
            val post = ShortVideoPost(
                title = cleanTitle,
                caption = cleanCaption,
                creatorHandle = current.myHandle,
                creatorName = creatorName,
                soundTitle = soundTitle.ifBlank { "Original Sound - $creatorName" },
                bpm = bpm.coerceIn(70, 200),
                tags = parsedTags,
                durationMs = durationMs,
                shaderStyle = shaderStyle,
                videoUriString = persistedUriString,
                effectId = effectId,
                likesCount = 1,
                likedByMe = true,
            )

            // Ensure "me" is also discoverable in creators list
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
                        totalLikes = 1,
                        accentHex = 0xFF00E5FF,
                        badges = current.unlockedBadges + "Posted Short",
                        auraScore = current.auraScore + 150,
                    ),
                ) + current.creators
            } else {
                current.creators
            }

            val badges = (current.unlockedBadges + "Creator Uploader").distinct()
            updateAndSave(
                current.copy(
                    posts = listOf(post) + current.posts,
                    creators = updatedCreators,
                    auraScore = current.auraScore + 150,
                    unlockedBadges = badges,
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
                            "likeCount" to 1L,
                            "reportCount" to 0L,
                            "createdAt" to post.createdAtMs,
                        ),
                    )?.await()
                }
            }
            post
        }
    }

    suspend fun addAuraAndBadge(delta: Int, badge: String? = null, streakIncrement: Boolean = false) = withContext(Dispatchers.IO) {
        val current = _state.value
        val nextBadges = if (!badge.isNullOrBlank()) (current.unlockedBadges + badge).distinct() else current.unlockedBadges
        val nextStreak = if (streakIncrement) current.chaosStreak + 1 else current.chaosStreak
        updateAndSave(
            current.copy(
                auraScore = (current.auraScore + delta).coerceAtLeast(0),
                chaosStreak = nextStreak,
                unlockedBadges = nextBadges,
            ),
        )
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

    private fun updateAndSave(next: ShortsFeedSnapshot) {
        _state.value = next
        savePersisted(next.toPersisted())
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
        auraScore = auraScore,
        chaosStreak = chaosStreak,
        unlockedBadges = unlockedBadges,
        creators = creators,
        posts = posts,
    )

    private fun ShortsFeedSnapshot.toPersisted(): ShortsFeedPersistedState = ShortsFeedPersistedState(
        myHandle = myHandle,
        myDisplayName = myDisplayName,
        myBio = myBio,
        followingHandles = followingHandles.toList(),
        followerHandles = followerHandles.toList(),
        auraScore = auraScore,
        chaosStreak = chaosStreak,
        unlockedBadges = unlockedBadges,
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
                    post.tags.any { it.contains(cleanQuery, ignoreCase = true) }
                matchesFollow && matchesTag && matchesQuery
            }
        }
    }
}
