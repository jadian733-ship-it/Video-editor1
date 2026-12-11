package com.example.data.local

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import com.example.media.MediaAssetAnalyzer
import com.example.media.SfxPreset
import com.example.media.SfxSynthesizer
import com.example.security.KairoSecurityScanner
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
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

const val KAIRO_VELVET_MIDNIGHT_DISCORD_URL = "https://discord.gg/EHTRbjJuYh"

@Serializable
data class ArtistMusicTrack(
    val id: String,
    val title: String,
    val artistName: String,
    val contactHandle: String = "",
    val genre: String = "Phonk / AMV",
    val bpm: Int = 136,
    val durationMs: Long = 16_000L,
    val uriString: String,
    val licenseNoticeVersion: String = "KAIRO Permanent Creator Distribution License v1 (No Trial)",
    val acceptedLegalAtMs: Long = System.currentTimeMillis(),
    val beatOffsetsMs: List<Long> = emptyList(),
    val waveform: List<Float> = emptyList(),
    val isBuiltInStarter: Boolean = false,
)

class KairoArtistMusicRepository(
    private val context: Context,
    private val mediaAnalyzer: MediaAssetAnalyzer,
    private val artistTrackDao: ArtistTrackDao? = null,
) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
    }

    private val dir: File
        get() = File(context.filesDir, "artist_music").apply { mkdirs() }
    private val catalogFile: File
        get() = File(dir, "catalog.json")

    private val _tracks = MutableStateFlow<List<ArtistMusicTrack>>(emptyList())
    val tracks: StateFlow<List<ArtistMusicTrack>> = _tracks.asStateFlow()

    suspend fun loadAndSeed() = withContext(Dispatchers.IO) {
        val fromDb = runCatching {
            artistTrackDao?.getAll().orEmpty().mapNotNull { row ->
                runCatching { json.decodeFromString<ArtistMusicTrack>(row.trackJson) }.getOrNull()
            }
        }.getOrDefault(emptyList())

        val existing = if (fromDb.isNotEmpty()) {
            fromDb
        } else if (catalogFile.exists()) {
            runCatching { json.decodeFromString<List<ArtistMusicTrack>>(catalogFile.readText()) }.getOrDefault(emptyList())
        } else {
            emptyList()
        }

        if (existing.isNotEmpty()) {
            val sorted = existing.sortedByDescending { it.acceptedLegalAtMs }
            _tracks.value = sorted
            if (fromDb.isEmpty()) persistTracksToRoom(sorted)
            return@withContext
        }

        // Seed 4 immediately playable starter tracks generated with local 16-bit PCM synthesis
        val starters = listOf(
            Triple("artist_r34_phonk", "R34 Midnight Drift (Loop)", SfxPreset.SUB_BOOM) to ("KAIRO Soundworks" to 142),
            Triple("artist_cyber_pulse", "Cyber Neon Pulse", SfxPreset.GLITCH_ZAP) to ("Nova Synth" to 128),
            Triple("artist_anime_riser", "Sakura Drop Tension", SfxPreset.WHOOSH_RISER) to ("Kurogane Beats" to 150),
            Triple("artist_bass_impact", "Velvet Bassline Cut", SfxPreset.SUB_IMPACT) to ("Mugen Audio" to 132),
        ).map { (info, meta) ->
            val (id, title, preset) = info
            val (artist, bpm) = meta
            val wavUri = SfxSynthesizer.generateWav(context, "artist_music", preset)
            val (waveform, beats) = mediaAnalyzer.analyzeAudioWaveformAndBeats(wavUri, 2_800L)
            ArtistMusicTrack(
                id = id,
                title = title,
                artistName = artist,
                contactHandle = "@kairo_music",
                genre = if (bpm >= 140) "AMV / Phonk" else "Electronic / Cut",
                bpm = bpm,
                durationMs = 2_800L,
                uriString = wavUri.toString(),
                acceptedLegalAtMs = System.currentTimeMillis(),
                beatOffsetsMs = beats,
                waveform = waveform,
                isBuiltInStarter = true,
            )
        }

        saveCatalog(starters)
        persistTracksToRoom(starters)
        _tracks.value = starters
    }

    suspend fun submitArtistTrack(
        title: String,
        artistName: String,
        contactHandle: String,
        genre: String,
        bpm: Int,
        sourceUri: Uri,
        acceptedLegalNotice: Boolean,
    ): Result<ArtistMusicTrack> = withContext(Dispatchers.IO) {
        runCatching {
            require(acceptedLegalNotice) {
                "Artists must review and accept the KAIRO Music Distribution License before publishing."
            }
            val cleanTitle = title.trim().take(60)
            val cleanArtist = artistName.trim().take(48)
            require(cleanTitle.isNotEmpty()) { "Track title is required." }
            require(cleanArtist.isNotEmpty()) { "Artist name is required." }

            val mime = context.contentResolver.getType(sourceUri) ?: "audio/mpeg"
            val displayName = resolveDisplayName(sourceUri) ?: "$cleanTitle.mp3"
            val scan = KairoSecurityScanner.scanMediaUri(context, sourceUri, displayName, mime)
            require(scan.safe) { "Anti-Virus Shield blocked audio upload: ${scan.summary}" }

            val id = "art_${UUID.randomUUID().toString().take(8)}"
            val ext = displayName.substringAfterLast('.', "mp3").lowercase().take(6)
            val localCopy = File(dir, "${id}.$ext")
            if (sourceUri.scheme == "file" && sourceUri.path != null) {
                File(sourceUri.path!!).copyTo(localCopy, overwrite = true)
            } else {
                context.contentResolver.openInputStream(sourceUri)?.use { inp ->
                    FileOutputStream(localCopy).use { out -> inp.copyTo(out) }
                } ?: error("Could not read selected audio file.")
            }

            val persistedUri = Uri.fromFile(localCopy)
            val durationMs = extractDurationMs(persistedUri).coerceAtLeast(1_500L)
            val (waveform, beats) = mediaAnalyzer.analyzeAudioWaveformAndBeats(persistedUri, durationMs)
            val inferredBpm = mediaAnalyzer.inferBpmFromWaveform(waveform, durationMs).toInt()

            val entry = ArtistMusicTrack(
                id = id,
                title = cleanTitle,
                artistName = cleanArtist,
                contactHandle = contactHandle.trim().ifBlank { "@independent" },
                genre = genre.ifBlank { "Original" },
                bpm = if (bpm in 55..220) bpm else inferredBpm,
                durationMs = durationMs,
                uriString = persistedUri.toString(),
                acceptedLegalAtMs = System.currentTimeMillis(),
                beatOffsetsMs = beats,
                waveform = waveform,
                isBuiltInStarter = false,
            )
            val next = (listOf(entry) + _tracks.value).distinctBy { it.id }
            saveCatalog(next)
            persistTracksToRoom(next)
            _tracks.value = next
            entry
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
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 15_000L
        }.getOrDefault(15_000L).also {
            runCatching { retriever.release() }
        }
    }

    suspend fun removeTrack(trackId: String) = withContext(Dispatchers.IO) {
        val target = _tracks.value.firstOrNull { it.id == trackId }
        if (target != null && !target.isBuiltInStarter) {
            runCatching {
                val uri = Uri.parse(target.uriString)
                if (uri.scheme == "file" && uri.path != null) File(uri.path!!).delete()
            }
        }
        val next = _tracks.value.filterNot { it.id == trackId }
        saveCatalog(next)
        runCatching { artistTrackDao?.deleteById(trackId) }
        _tracks.value = next
    }

    private fun saveCatalog(list: List<ArtistMusicTrack>) {
        catalogFile.writeText(json.encodeToString(list))
    }

    private suspend fun persistTracksToRoom(tracks: List<ArtistMusicTrack>) {
        artistTrackDao?.upsertAll(
            tracks.map { t ->
                ArtistTrackEntity(
                    id = t.id,
                    title = t.title,
                    artistName = t.artistName,
                    bpm = t.bpm,
                    uriString = t.uriString,
                    isBuiltInStarter = t.isBuiltInStarter,
                    acceptedLegalAtMs = t.acceptedLegalAtMs,
                    trackJson = json.encodeToString(t),
                )
            },
        )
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
}

data class DiscordServerInfo(
    val id: String,
    val name: String,
    val badge: String,
    val memberCountLabel: String,
    val channels: List<DiscordChannelInfo>,
)

data class DiscordChannelInfo(
    val id: String,
    val serverId: String,
    val name: String,
    val topic: String,
)

@Serializable
data class DiscordChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val serverId: String,
    val channelId: String,
    val authorName: String,
    val authorBadge: String = "Creator",
    val body: String,
    val remixCode: String = "",
    val attachmentSummary: String = "",
    val reactionsCount: Int = 0,
    val createdAtMs: Long = System.currentTimeMillis(),
)

data class InAppCreatorProfile(
    val handle: String,
    val displayName: String,
    val specialty: String,
    val followersLabel: String,
    val featuredRecipe: String,
    val verifiedArtist: Boolean = false,
)

class KairoDiscordRepository(
    private val context: Context,
    private val firestoreProvider: () -> FirebaseFirestore?,
    private val authProvider: () -> FirebaseAuth?,
    private val communityMessageDao: CommunityMessageDao? = null,
) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
    }

    private val dir: File
        get() = File(context.filesDir, "discord_community").apply { mkdirs() }
    private val messagesFile: File
        get() = File(dir, "messages.json")

    val servers: List<DiscordServerInfo> = listOf(
        DiscordServerInfo(
            id = "srv_velvet_midnight",
            name = "Velvet & Midnight",
            badge = "VM",
            memberCountLabel = "Official Discord",
            channels = listOf(
                DiscordChannelInfo("ch_vm_hangout", "srv_velvet_midnight", "lounge-hangout", "Meet friends, chill, share clips & join Velvet & Midnight (${KAIRO_VELVET_MIDNIGHT_DISCORD_URL})"),
                DiscordChannelInfo("ch_vm_tutorials", "srv_velvet_midnight", "tutorials-help", "Live editing help, velocity recipes & workflows"),
                DiscordChannelInfo("ch_vm_showcase", "srv_velvet_midnight", "edit-showcase", "Share edits, video links & KAIRO-RMX codes"),
            ),
        ),
        DiscordServerInfo(
            id = "srv_official",
            name = "KAIRO Official",
            badge = "KO",
            memberCountLabel = "Local + Cloud",
            channels = listOf(
                DiscordChannelInfo("ch_welcome", "srv_official", "welcome-rules", "Studio guidelines, bug reports & legal contact"),
                DiscordChannelInfo("ch_tutorials", "srv_official", "tutorials", "Editor tips, speed curves, keyframe tricks & walkthroughs"),
                DiscordChannelInfo("ch_fx", "srv_official", "fx-recipes", "Share shader stacks & KAIRO-RMX codes"),
            ),
        ),
        DiscordServerInfo(
            id = "srv_amv",
            name = "AMV & Phonk",
            badge = "AM",
            memberCountLabel = "Collab Room",
            channels = listOf(
                DiscordChannelInfo("ch_amv_drops", "srv_amv", "amv-drops", "Post velocity edits, car cuts & beat markers"),
                DiscordChannelInfo("ch_collab", "srv_amv", "collab-lounge", "Find MEP partners & shared timelines"),
            ),
        ),
        DiscordServerInfo(
            id = "srv_artists",
            name = "Artists & Sound",
            badge = "AR",
            memberCountLabel = "Music Room",
            channels = listOf(
                DiscordChannelInfo("ch_music_shares", "srv_artists", "music-shares", "Independent artists sharing tracks for KAIRO edits"),
                DiscordChannelInfo("ch_plugin_devs", "srv_artists", "plugin-devs", "Zero-DCL .kairoplugin.json OpenGL shader builders"),
            ),
        ),
    )

    val creatorDirectory: List<InAppCreatorProfile> = listOf(
        InAppCreatorProfile("@velvet_midnight", "Velvet & Midnight", "Discord Community & Guides", "Official Server", "Join via Discord Invite", verifiedArtist = true),
    )

    private val _messages = MutableStateFlow<List<DiscordChatMessage>>(emptyList())
    val messages: StateFlow<List<DiscordChatMessage>> = _messages.asStateFlow()

    suspend fun loadAndSeed() = withContext(Dispatchers.IO) {
        val fromDb = runCatching {
            communityMessageDao?.getAll().orEmpty().mapNotNull { row ->
                runCatching { json.decodeFromString<DiscordChatMessage>(row.messageJson) }.getOrNull()
            }
        }.getOrDefault(emptyList())

        val existing = if (fromDb.isNotEmpty()) {
            fromDb
        } else if (messagesFile.exists()) {
            runCatching { json.decodeFromString<List<DiscordChatMessage>>(messagesFile.readText()) }.getOrDefault(emptyList())
        } else {
            emptyList()
        }

        if (existing.isNotEmpty()) {
            val sorted = existing.sortedBy { it.createdAtMs }
            _messages.value = sorted
            if (fromDb.isEmpty()) persistMessagesToRoom(sorted)
        } else {
            val starters = listOf(
                DiscordChatMessage(
                    id = "msg_vm_1",
                    serverId = "srv_velvet_midnight",
                    channelId = "ch_vm_hangout",
                    authorName = "Kaydan (Velvet & Midnight)",
                    authorBadge = "Founder",
                    body = "Welcome to Velvet & Midnight! Tap 'Join Velvet & Midnight' above to hop into our real Discord server (${KAIRO_VELVET_MIDNIGHT_DISCORD_URL}) for video tutorials, hangouts & edit collabs.",
                    reactionsCount = 0,
                ),
                DiscordChatMessage(
                    id = "msg_1",
                    serverId = "srv_official",
                    channelId = "ch_welcome",
                    authorName = "Kairo Team",
                    authorBadge = "Admin",
                    body = "Welcome to KAIRO Communities! Everything in the studio is permanently free. Legal/DMCA inquiries: kaydankotze17@gmail.com.",
                    reactionsCount = 0,
                ),
            )
            saveMessages(starters)
            persistMessagesToRoom(starters)
            _messages.value = starters
        }

        // Also pull recent synced community threads from Firestore if signed in
        runCatching {
            val db = firestoreProvider() ?: return@runCatching
            val snap = db.collection("posts")
                .whereEqualTo("category", "DISCORD_CHAT")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(25)
                .get()
                .await()
            val cloudItems = snap.documents.mapNotNull { doc ->
                val ch = doc.getString("challengeTag") ?: "ch_amv_drops"
                val body = doc.getString("caption") ?: return@mapNotNull null
                DiscordChatMessage(
                    id = "cloud_${doc.id}",
                    serverId = servers.firstOrNull { s -> s.channels.any { it.id == ch } }?.id ?: "srv_official",
                    channelId = ch,
                    authorName = doc.getString("authorName") ?: "Creator",
                    authorBadge = "Cloud",
                    body = body,
                    attachmentSummary = doc.getString("recipeSummary") ?: "",
                    reactionsCount = (doc.getLong("likeCount") ?: 0L).toInt(),
                    createdAtMs = doc.getLong("createdAt") ?: System.currentTimeMillis(),
                )
            }
            if (cloudItems.isNotEmpty()) {
                val merged = (_messages.value + cloudItems).distinctBy { it.id }.sortedBy { it.createdAtMs }
                _messages.value = merged
            }
        }
    }

    suspend fun postMessage(
        serverId: String,
        channelId: String,
        body: String,
        authorNameOverride: String? = null,
        remixCode: String = "",
        attachmentSummary: String = "",
    ): Result<DiscordChatMessage> = withContext(Dispatchers.IO) {
        runCatching {
            val clean = body.trim()
            require(clean.isNotEmpty() || remixCode.isNotBlank()) { "Write a message or attach a remix code." }
            val user = authProvider()?.currentUser
            val msg = DiscordChatMessage(
                serverId = serverId,
                channelId = channelId,
                authorName = authorNameOverride?.takeIf { it.isNotBlank() } ?: user?.displayName ?: "Local Creator",
                authorBadge = if (user != null) "Verified" else "Local",
                body = clean.ifBlank { "Shared a KAIRO Remix Cut!" },
                remixCode = remixCode.trim(),
                attachmentSummary = attachmentSummary.trim(),
            )
            val next = _messages.value + msg
            saveMessages(next)
            _messages.value = next

            // Sync to Firestore if signed in
            if (user != null) {
                runCatching {
                    val db = firestoreProvider()
                    db?.collection("posts")?.add(
                        mapOf(
                            "authorUid" to user.uid,
                            "authorName" to msg.authorName,
                            "title" to msg.attachmentSummary.ifBlank { "#$channelId" },
                            "caption" to msg.body,
                            "category" to "DISCORD_CHAT",
                            "challengeTag" to channelId,
                            "recipeSummary" to msg.remixCode.take(120),
                            "likeCount" to 0L,
                            "reportCount" to 0L,
                            "createdAt" to msg.createdAtMs,
                        ),
                    )?.await()
                }
            }
            msg
        }
    }

    suspend fun toggleReaction(messageId: String) = withContext(Dispatchers.IO) {
        val next = _messages.value.map {
            if (it.id == messageId) it.copy(reactionsCount = it.reactionsCount + 1) else it
        }
        saveMessages(next)
        _messages.value = next
    }

    private fun saveMessages(list: List<DiscordChatMessage>) {
        messagesFile.writeText(json.encodeToString(list))
        runCatching {
            kotlinx.coroutines.runBlocking {
                persistMessagesToRoom(list)
            }
        }
    }

    private suspend fun persistMessagesToRoom(list: List<DiscordChatMessage>) {
        communityMessageDao?.upsertAll(
            list.map { m ->
                CommunityMessageEntity(
                    id = m.id,
                    serverId = m.serverId,
                    channelId = m.channelId,
                    authorName = m.authorName,
                    createdAtMs = m.createdAtMs,
                    messageJson = json.encodeToString(m),
                )
            },
        )
    }
}
