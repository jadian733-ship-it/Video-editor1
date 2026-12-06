package com.example.data.remote

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class CloudCreatorProfile(
    @DocumentId val id: String = "",
    val uid: String = "",
    val handle: String = "",
    val displayName: String = "",
    val bio: String = "",
    val roleLabel: String = "Creator",
    val profilePublic: Boolean = true,
    val followerCount: Long = 0L,
    val followingCount: Long = 0L,
    val totalViews: Long = 0L,
    val totalLikes: Long = 0L,
    val totalDownloads: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CloudCommunityPost(
    @DocumentId val id: String = "",
    val authorUid: String = "",
    val authorName: String = "",
    val authorHandle: String = "",
    val title: String = "",
    val caption: String = "",
    val category: String = "Edit Showcase", // Edit Showcase, AMV, Tutorial, Challenge, Discussion
    val aspectRatio: String = "16:9",
    val tagsCsv: String = "",
    val recipeSummary: String = "",
    val challengeTag: String = "",
    val ageAppropriateSafe: Boolean = true,
    val viewCount: Long = 0L,
    val likeCount: Long = 0L,
    val commentCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CloudPostComment(
    @DocumentId val id: String = "",
    val authorUid: String = "",
    val authorName: String = "",
    val body: String = "",
    val parentCommentId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CloudTemplateListing(
    @DocumentId val id: String = "",
    val authorUid: String = "",
    val authorName: String = "",
    val title: String = "",
    val description: String = "",
    val category: String = "AMV Template", // AMV Template, Project Template, Effect Pack, Transition Pack, Colour LUT, Text Anim, Audio Visualiser
    val version: String = "1.0.0",
    val minEngineApi: Long = 1L,
    val licenseName: String = "KAIRO Free Creator License",
    val changelog: String = "Initial release",
    val payloadJson: String = "{}",
    val previewSummary: String = "",
    val freeListing: Boolean = true,
    val downloadCount: Long = 0L,
    val ratingSum: Long = 0L,
    val ratingCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CloudTemplateReview(
    @DocumentId val id: String = "",
    val authorUid: String = "",
    val authorName: String = "",
    val stars: Long = 5L,
    val comment: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CloudTeam(
    @DocumentId val id: String = "",
    val name: String = "",
    val description: String = "",
    val ownerUid: String = "",
    val memberUids: List<String> = emptyList(),
    val memberRoles: Map<String, String> = emptyMap(), // OWNER, ADMIN, EDITOR, REVIEWER, VIEWER
    val sharedProjectCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CloudTeamSharedProject(
    @DocumentId val id: String = "",
    val teamId: String = "",
    val title: String = "",
    val assignedEditorUid: String = "",
    val approvalStatus: String = "IN_REVIEW", // DRAFT, IN_REVIEW, APPROVED, CHANGES_REQUESTED
    val revision: Long = 1L,
    val lastEditorUid: String = "",
    val lastEditorName: String = "",
    val memberUids: List<String> = emptyList(),
    val timelineJson: String = "{}",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CloudTimelineComment(
    @DocumentId val id: String = "",
    val teamId: String = "",
    val projectId: String = "",
    val authorUid: String = "",
    val authorName: String = "",
    val timestampMs: Long = 0L,
    val body: String = "",
    val resolved: Boolean = false,
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CloudTeamSnapshot(
    @DocumentId val id: String = "",
    val projectId: String = "",
    val authorUid: String = "",
    val authorName: String = "",
    val label: String = "",
    val revision: Long = 1L,
    val timelineJson: String = "{}",
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CloudPluginPackage(
    @DocumentId val id: String = "",
    val authorUid: String = "",
    val authorName: String = "",
    val name: String = "",
    val description: String = "",
    val category: String = "EFFECT", // EFFECT, TRANSITION, ANIMATION, AUDIO, COLOUR, WORKFLOW, IMPORT_EXPORT, UI_EXT, OPTIONAL_AI_SLOT, DEV_UTILITY
    val version: String = "1.0.0",
    val minEngineApi: Long = 1L,
    val sha256Digest: String = "",
    val capabilitiesCsv: String = "SHADER_UNIFORM",
    val manifestJson: String = "{}",
    val installCount: Long = 0L,
    val verifiedSource: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CloudNotificationItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val type: String = "SYSTEM", // TEAM_REVIEW, COMMUNITY_LIKE, TEMPLATE_UPDATE, EXPORT, SYSTEM
    val title: String = "",
    val body: String = "",
    val readFlag: Boolean = false,
    val targetRoute: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CloudSyncedProject(
    @DocumentId val id: String = "",
    val userId: String = "",
    val localProjectId: String = "",
    val title: String = "",
    val aspectRatio: String = "RATIO_16_9",
    val clipCount: Long = 0L,
    val durationMs: Long = 0L,
    val revision: Long = 1L,
    val timelineJson: String = "{}",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)
