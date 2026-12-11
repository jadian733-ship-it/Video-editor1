package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey val id: String,
    val title: String,
    val folderName: String = "Default",
    val aspectRatioName: String = "RATIO_16_9",
    val targetFps: Int = 30,
    val isAmvProject: Boolean = false,
    val durationMs: Long = 5_000L,
    val clipCount: Int = 0,
    val thumbnailPath: String? = null,
    val timelineJson: String,
    val revision: Long = 1L,
    val localOnlyMode: Boolean = false,
    val cloudSyncedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "media_assets")
data class MediaAssetEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val folderName: String = "All Media",
    val displayName: String,
    val uriString: String,
    val mediaType: String, // VIDEO, IMAGE, AUDIO
    val durationMs: Long = 0L,
    val width: Int = 0,
    val height: Int = 0,
    val codecMime: String = "",
    val sizeBytes: Long = 0L,
    val sha256Digest: String = "",
    val proxyUriString: String? = null,
    val thumbnailPath: String? = null,
    val waveformJson: String = "[]",
    val beatMarkersJson: String = "[]",
    val isMissing: Boolean = false,
    val importedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "restore_points")
data class RestorePointEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val label: String,
    val reason: String,
    val timelineJson: String,
    val revision: Long,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "export_jobs")
data class ExportJobEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val projectTitle: String,
    val resolutionLabel: String,
    val codecLabel: String,
    val fps: Int,
    val bitrateMbps: Float,
    val status: String, // QUEUED, RUNNING, PAUSED, COMPLETED, FAILED, CANCELLED
    val progressPercent: Int = 0,
    val outputUriString: String? = null,
    val outputSizeBytes: Long = 0L,
    val validatedPlayable: Boolean = false,
    val errorMessage: String? = null,
    val priority: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val completedAt: Long? = null,
)

@Entity(tableName = "user_presets")
data class UserPresetEntity(
    @PrimaryKey val id: String,
    val name: String,
    val category: String, // EFFECT_STACK, COLOUR_LUT, AMV_COMBO, TEXT_ANIM, MACRO_RULE
    val tagsCsv: String = "",
    val rating: Float = 5.0f,
    val favorite: Boolean = false,
    val payloadJson: String,
    val compatibilityMinEngine: Int = 1,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "installed_plugins")
data class InstalledPluginEntity(
    @PrimaryKey val id: String,
    val name: String,
    val author: String,
    val version: String,
    val category: String,
    val minEngineApi: Int,
    val sha256Digest: String,
    val capabilitiesCsv: String,
    val grantedCapabilitiesCsv: String,
    val enabled: Boolean = true,
    val emergencyKilled: Boolean = false,
    val manifestJson: String,
    val diagnosticMessage: String = "Verified declarative manifest",
    val installedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "audit_logs")
data class AuditLogEntity(
    @PrimaryKey val id: String,
    val projectId: String?,
    val category: String, // TIMELINE, EXPORT, PLUGIN, UPDATE, AUTH, DIAGNOSTICS
    val action: String,
    val detail: String,
    val isWarning: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "user_account_state")
data class UserAccountStateEntity(
    @PrimaryKey val id: String = "active_user",
    val uid: String? = null,
    val email: String? = null,
    val displayName: String = "Kairo Creator",
    val handle: String = "@you_kairo",
    val bio: String = "",
    val followingHandlesJson: String = "[]",
    val followerHandlesJson: String = "[]",
    val likedPostIdsJson: String = "[]",
    val bookmarkedPostIdsJson: String = "[]",
    val updatedAt: Long = System.currentTimeMillis(),
    val cloudSyncedAt: Long? = null,
)

@Entity(tableName = "short_posts")
data class ShortPostEntity(
    @PrimaryKey val id: String,
    val creatorHandle: String,
    val title: String,
    val likesCount: Int = 0,
    val bookmarksCount: Int = 0,
    val createdAtMs: Long = System.currentTimeMillis(),
    val syncedToCloud: Boolean = false,
    val postJson: String,
)

@Entity(tableName = "artist_tracks")
data class ArtistTrackEntity(
    @PrimaryKey val id: String,
    val title: String,
    val artistName: String,
    val bpm: Int = 136,
    val uriString: String,
    val isBuiltInStarter: Boolean = false,
    val acceptedLegalAtMs: Long = System.currentTimeMillis(),
    val trackJson: String,
)

@Entity(tableName = "community_messages")
data class CommunityMessageEntity(
    @PrimaryKey val id: String,
    val serverId: String,
    val channelId: String,
    val authorName: String,
    val createdAtMs: Long = System.currentTimeMillis(),
    val messageJson: String,
)

