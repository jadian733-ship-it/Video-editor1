package com.example.data.remote

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class CloudEcosystemRepository(
    private val db: FirebaseFirestore?,
    private val auth: FirebaseAuth?,
) {
    private fun requireDb(): FirebaseFirestore =
        db ?: throw IllegalStateException("Cloud services unavailable without Firebase configuration.")

    private fun requireUid(): String =
        auth?.currentUser?.uid ?: throw IllegalStateException("Google Sign-In required for cloud operations.")

    private fun <T> safeQueryFlow(path: String, queryProvider: (FirebaseFirestore) -> Query, mapper: (List<DocumentSnapshot>) -> List<T>): Flow<List<T>> = flow {
        requireUid()
        val firestore = requireDb()
        emitAll(
            queryProvider(firestore).snapshots()
                .map { snap -> mapper(snap.documents) }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<com.google.firebase.firestore.FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth?.currentUser != null) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    // --- Creator Profile & Private Sync ---

    fun observeProfile(uid: String): Flow<CloudCreatorProfile?> = flow {
        requireUid()
        val firestore = requireDb()
        val path = "creator_profiles/$uid"
        emitAll(
            firestore.collection("creator_profiles").document(uid)
                .snapshots()
                .map { snap -> snap.toObject(CloudCreatorProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<com.google.firebase.firestore.FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth?.currentUser != null) handleFirestoreError(fsErr ?: error, OperationType.GET, path)
                    throw error
                }
        )
    }

    suspend fun ensureProfileInitialized(displayName: String, email: String?): Result<Unit> {
        val uid = auth?.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val firestore = db ?: return Result.failure(IllegalStateException("Cloud services unavailable"))
        val path = "creator_profiles/$uid"
        return try {
            val docRef = firestore.document(path)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val safeHandle = (email?.substringBefore("@") ?: "kairo_creator")
                    .lowercase().replace(Regex("[^a-z0-9_]"), "_").take(24)
                val payload = mapOf(
                    "uid" to uid,
                    "handle" to "@$safeHandle",
                    "displayName" to displayName.ifBlank { "KAIRO Creator" }.take(40),
                    "bio" to "Editing on KAIRO Mobile Workstation",
                    "roleLabel" to "Creator",
                    "profilePublic" to true,
                    "followerCount" to 0L,
                    "followingCount" to 0L,
                    "totalViews" to 0L,
                    "totalLikes" to 0L,
                    "totalDownloads" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfile(displayName: String, handle: String, bio: String, profilePublic: Boolean): Result<Unit> {
        val uid = auth?.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val firestore = db ?: return Result.failure(IllegalStateException("Cloud services unavailable"))
        val path = "creator_profiles/$uid"
        return try {
            val cleanName = displayName.trim().take(40)
            val cleanHandle = handle.trim().take(28)
            require(cleanName.isNotBlank()) { "Display name cannot be empty" }
            firestore.document(path).update(
                mapOf(
                    "displayName" to cleanName,
                    "handle" to if (cleanHandle.startsWith("@")) cleanHandle else "@$cleanHandle",
                    "bio" to bio.trim().take(200),
                    "profilePublic" to profilePublic,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeNotifications(uid: String): Flow<List<CloudNotificationItem>> =
        safeQueryFlow(
            "users/$uid/notifications",
            { firestore ->
                firestore.collection("users").document(uid).collection("notifications")
                    .orderBy("createdAt", Query.Direction.DESCENDING)
                    .limit(40)
            },
        ) { docs ->
            docs.mapNotNull { it.toObject(CloudNotificationItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        }

    suspend fun pushNotification(uid: String, type: String, title: String, body: String, route: String = ""): Result<Unit> {
        val currentUid = auth?.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        if (currentUid != uid) return Result.failure(IllegalStateException("Cross-user notification blocked"))
        val firestore = db ?: return Result.failure(IllegalStateException("Cloud services unavailable"))
        val ref = firestore.collection("users").document(uid).collection("notifications").document()
        return try {
            ref.set(
                mapOf(
                    "userId" to uid,
                    "type" to type,
                    "title" to title.take(80),
                    "body" to body.take(220),
                    "readFlag" to false,
                    "targetRoute" to route,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(uid: String, notifId: String): Result<Unit> {
        val path = "users/$uid/notifications/$notifId"
        return try {
            requireUid()
            requireDb().document(path).update("readFlag", true).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeSyncedProjects(uid: String): Flow<List<CloudSyncedProject>> =
        safeQueryFlow(
            "users/$uid/synced_projects",
            { firestore ->
                firestore.collection("users").document(uid).collection("synced_projects")
                    .orderBy("updatedAt", Query.Direction.DESCENDING)
            },
        ) { docs ->
            docs.mapNotNull { it.toObject(CloudSyncedProject::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        }

    suspend fun syncProjectBackup(
        localProjectId: String,
        title: String,
        aspectRatio: String,
        clipCount: Int,
        durationMs: Long,
        revision: Long,
        timelineJson: String,
    ): Result<Unit> {
        val uid = auth?.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val firestore = db ?: return Result.failure(IllegalStateException("Cloud services unavailable"))
        val ref = firestore.collection("users").document(uid).collection("synced_projects").document(localProjectId)
        return try {
            val existing = ref.get().await()
            if (existing.exists()) {
                ref.update(
                    mapOf(
                        "title" to title.take(80),
                        "aspectRatio" to aspectRatio,
                        "clipCount" to clipCount.toLong(),
                        "durationMs" to durationMs,
                        "revision" to revision,
                        "timelineJson" to timelineJson,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "localProjectId" to localProjectId,
                        "title" to title.take(80),
                        "aspectRatio" to aspectRatio,
                        "clipCount" to clipCount.toLong(),
                        "durationMs" to durationMs,
                        "revision" to revision,
                        "timelineJson" to timelineJson,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun pullSyncedProjectsOnce(): Result<List<CloudSyncedProject>> {
        val uid = auth?.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val firestore = db ?: return Result.failure(IllegalStateException("Cloud services unavailable"))
        val path = "users/$uid/synced_projects"
        return try {
            val snap = firestore.collection("users").document(uid)
                .collection("synced_projects")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .limit(40)
                .get()
                .await()
            val items = snap.documents.mapNotNull {
                it.toObject(CloudSyncedProject::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            Result.success(items)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    // --- Community Showcase, Comments, Bookmarks, Moderation ---

    fun observePosts(): Flow<List<CloudCommunityPost>> =
        safeQueryFlow(
            "posts",
            { firestore -> firestore.collection("posts").orderBy("createdAt", Query.Direction.DESCENDING).limit(50) },
        ) { docs ->
            docs.mapNotNull { it.toObject(CloudCommunityPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        }

    fun observeBookmarks(uid: String): Flow<Set<String>> =
        safeQueryFlow(
            "users/$uid/bookmarks",
            { firestore -> firestore.collection("users").document(uid).collection("bookmarks") },
        ) { docs -> docs.map { it.id } }
            .map { it.toSet() }

    suspend fun publishPost(
        authorName: String,
        authorHandle: String,
        title: String,
        caption: String,
        category: String,
        aspectRatio: String,
        tagsCsv: String,
        recipeSummary: String,
        challengeTag: String,
    ): Result<String> {
        val uid = auth?.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val firestore = db ?: return Result.failure(IllegalStateException("Cloud services unavailable"))
        val ref = firestore.collection("posts").document()
        return try {
            require(title.trim().length in 2..90) { "Post title must be 2–90 characters" }
            ref.set(
                mapOf(
                    "authorUid" to uid,
                    "authorName" to authorName.take(40).ifBlank { "Creator" },
                    "authorHandle" to authorHandle.take(28).ifBlank { "@creator" },
                    "title" to title.trim().take(90),
                    "caption" to caption.trim().take(400),
                    "category" to category,
                    "aspectRatio" to aspectRatio,
                    "tagsCsv" to tagsCsv.trim().take(120),
                    "recipeSummary" to recipeSummary.trim().take(240),
                    "challengeTag" to challengeTag.trim().take(40),
                    "ageAppropriateSafe" to true,
                    "viewCount" to 1L,
                    "likeCount" to 0L,
                    "commentCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun toggleReaction(postId: String, authorUid: String): Result<Boolean> {
        val uid = auth?.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val firestore = db ?: return Result.failure(IllegalStateException("Cloud services unavailable"))
        val reactionRef = firestore.collection("posts").document(postId).collection("reactions").document(uid)
        val postRef = firestore.collection("posts").document(postId)
        return try {
            val snap = reactionRef.get().await()
            val likedNow = if (snap.exists()) {
                reactionRef.delete().await()
                postRef.update(
                    mapOf("likeCount" to FieldValue.increment(-1L), "updatedAt" to FieldValue.serverTimestamp())
                ).await()
                false
            } else {
                reactionRef.set(
                    mapOf("userId" to uid, "kind" to "LIKE", "createdAt" to FieldValue.serverTimestamp())
                ).await()
                postRef.update(
                    mapOf("likeCount" to FieldValue.increment(1L), "updatedAt" to FieldValue.serverTimestamp())
                ).await()
                true
            }
            Result.success(likedNow)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, reactionRef.path)
            Result.failure(e)
        }
    }

    suspend fun toggleBookmark(postId: String, title: String): Result<Boolean> {
        val uid = auth?.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val firestore = db ?: return Result.failure(IllegalStateException("Cloud services unavailable"))
        val ref = firestore.collection("users").document(uid).collection("bookmarks").document(postId)
        return try {
            val snap = ref.get().await()
            if (snap.exists()) {
                ref.delete().await()
                Result.success(false)
            } else {
                ref.set(mapOf("userId" to uid, "postId" to postId, "title" to title.take(80), "createdAt" to FieldValue.serverTimestamp())).await()
                Result.success(true)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ref.path)
            Result.failure(e)
        }
    }

    fun observePostComments(postId: String): Flow<List<CloudPostComment>> =
        safeQueryFlow(
            "posts/$postId/comments",
            { firestore ->
                firestore.collection("posts").document(postId).collection("comments").orderBy("createdAt", Query.Direction.ASCENDING)
            },
        ) { docs ->
            docs.mapNotNull { it.toObject(CloudPostComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        }

    suspend fun addComment(postId: String, authorName: String, body: String): Result<Unit> {
        val uid = auth?.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val firestore = db ?: return Result.failure(IllegalStateException("Cloud services unavailable"))
        val ref = firestore.collection("posts").document(postId).collection("comments").document()
        return try {
            val clean = body.trim()
            require(clean.isNotEmpty()) { "Comment cannot be empty" }
            ref.set(
                mapOf(
                    "authorUid" to uid,
                    "authorName" to authorName.take(40).ifBlank { "Creator" },
                    "body" to clean.take(300),
                    "parentCommentId" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            firestore.collection("posts").document(postId).update(
                mapOf("commentCount" to FieldValue.increment(1L), "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun submitReport(targetType: String, targetId: String, reason: String): Result<Unit> {
        val uid = auth?.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val firestore = db ?: return Result.failure(IllegalStateException("Cloud services unavailable"))
        val ref = firestore.collection("reports").document()
        return try {
            ref.set(
                mapOf(
                    "reporterUid" to uid,
                    "targetType" to targetType,
                    "targetId" to targetId,
                    "reason" to reason.trim().take(240),
                    "status" to "SUBMITTED",
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    // --- Template Marketplace ---

    fun observeTemplates(): Flow<List<CloudTemplateListing>> =
        safeQueryFlow(
            "templates",
            { firestore -> firestore.collection("templates").orderBy("createdAt", Query.Direction.DESCENDING).limit(50) },
        ) { docs ->
            docs.mapNotNull { it.toObject(CloudTemplateListing::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        }

    suspend fun publishTemplate(
        authorName: String,
        title: String,
        description: String,
        category: String,
        version: String,
        payloadJson: String,
        previewSummary: String,
    ): Result<String> {
        val uid = auth?.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val firestore = db ?: return Result.failure(IllegalStateException("Cloud services unavailable"))
        val ref = firestore.collection("templates").document()
        return try {
            require(title.trim().length in 2..80) { "Template title must be 2–80 chars" }
            ref.set(
                mapOf(
                    "authorUid" to uid,
                    "authorName" to authorName.take(40).ifBlank { "Creator" },
                    "title" to title.trim().take(80),
                    "description" to description.trim().take(360),
                    "category" to category,
                    "version" to version.ifBlank { "1.0.0" },
                    "minEngineApi" to 1L,
                    "licenseName" to "KAIRO Free Creator License",
                    "changelog" to "Published from KAIRO Studio",
                    "payloadJson" to payloadJson,
                    "previewSummary" to previewSummary.take(180),
                    "freeListing" to true,
                    "downloadCount" to 0L,
                    "ratingSum" to 0L,
                    "ratingCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun recordTemplateDownload(templateId: String): Result<Unit> {
        val path = "templates/$templateId"
        return try {
            requireUid()
            requireDb().document(path).update(
                mapOf("downloadCount" to FieldValue.increment(1L), "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeTemplateReviews(templateId: String): Flow<List<CloudTemplateReview>> =
        safeQueryFlow(
            "templates/$templateId/reviews",
            { firestore ->
                firestore.collection("templates").document(templateId).collection("reviews")
                    .orderBy("createdAt", Query.Direction.DESCENDING)
                    .limit(30)
            },
        ) { docs ->
            docs.mapNotNull { it.toObject(CloudTemplateReview::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        }

    suspend fun rateTemplate(templateId: String, authorName: String, stars: Int, comment: String): Result<Unit> {
        val uid = auth?.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val firestore = db ?: return Result.failure(IllegalStateException("Cloud services unavailable"))
        val reviewRef = firestore.collection("templates").document(templateId).collection("reviews").document(uid)
        val templateRef = firestore.collection("templates").document(templateId)
        return try {
            val safeStars = stars.coerceIn(1, 5).toLong()
            val prev = reviewRef.get().await()
            if (prev.exists()) {
                val oldStars = prev.getLong("stars") ?: 5L
                reviewRef.update(mapOf("stars" to safeStars, "comment" to comment.take(240))).await()
                templateRef.update(
                    mapOf("ratingSum" to FieldValue.increment(safeStars - oldStars), "updatedAt" to FieldValue.serverTimestamp())
                ).await()
            } else {
                reviewRef.set(
                    mapOf(
                        "authorUid" to uid,
                        "authorName" to authorName.take(40),
                        "stars" to safeStars,
                        "comment" to comment.take(240),
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
                templateRef.update(
                    mapOf(
                        "ratingSum" to FieldValue.increment(safeStars),
                        "ratingCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, reviewRef.path)
            Result.failure(e)
        }
    }

    // --- Teams, Roles, Shared Projects, Timeline Comments & Version Snapshots ---

    fun observeMyTeams(uid: String): Flow<List<CloudTeam>> =
        safeQueryFlow(
            "teams",
            { firestore -> firestore.collection("teams").whereArrayContains("memberUids", uid) },
        ) { docs ->
            docs.mapNotNull { it.toObject(CloudTeam::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        }

    suspend fun createTeam(name: String, description: String): Result<String> {
        val uid = auth?.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val firestore = db ?: return Result.failure(IllegalStateException("Cloud services unavailable"))
        val ref = firestore.collection("teams").document()
        return try {
            require(name.trim().length in 2..60) { "Team name must be 2–60 characters" }
            ref.set(
                mapOf(
                    "name" to name.trim().take(60),
                    "description" to description.trim().take(200),
                    "ownerUid" to uid,
                    "memberUids" to listOf(uid),
                    "memberRoles" to mapOf(uid to "OWNER"),
                    "sharedProjectCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun addTeamMemberByUid(team: CloudTeam, targetUid: String, role: String): Result<Unit> {
        val uid = auth?.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val firestore = db ?: return Result.failure(IllegalStateException("Cloud services unavailable"))
        val myRole = team.memberRoles[uid] ?: "VIEWER"
        if (myRole != "OWNER" && myRole != "ADMIN") {
            return Result.failure(IllegalStateException("Only Owner or Admin can assign roles."))
        }
        val path = "teams/${team.id}"
        return try {
            val cleanUid = targetUid.trim()
            require(cleanUid.isNotBlank()) { "Member UID required" }
            val nextUids = (team.memberUids + cleanUid).distinct()
            val nextRoles = team.memberRoles.toMutableMap().apply { put(cleanUid, role) }
            firestore.document(path).update(
                mapOf(
                    "memberUids" to nextUids,
                    "memberRoles" to nextRoles,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeTeamProjects(teamId: String, uid: String): Flow<List<CloudTeamSharedProject>> =
        safeQueryFlow(
            "teams/$teamId/shared_projects",
            { firestore ->
                firestore.collection("teams").document(teamId).collection("shared_projects")
                    .whereArrayContains("memberUids", uid)
            },
        ) { docs ->
            docs.mapNotNull { it.toObject(CloudTeamSharedProject::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        }

    suspend fun shareProjectToTeam(
        team: CloudTeam,
        localProjectId: String,
        title: String,
        timelineJson: String,
        expectedRevision: Long,
        authorName: String,
    ): Result<Unit> {
        val uid = auth?.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val firestore = db ?: return Result.failure(IllegalStateException("Cloud services unavailable"))
        val ref = firestore.collection("teams").document(team.id).collection("shared_projects").document(localProjectId)
        return try {
            val existing = ref.get().await()
            if (existing.exists()) {
                val remoteRev = existing.getLong("revision") ?: 1L
                if (remoteRev > expectedRevision) {
                    return Result.failure(IllegalStateException("Version conflict: remote revision ($remoteRev) is newer than local ($expectedRevision). Create a snapshot or pull remote first."))
                }
                ref.update(
                    mapOf(
                        "title" to title.take(80),
                        "revision" to (expectedRevision + 1L),
                        "lastEditorUid" to uid,
                        "lastEditorName" to authorName.take(40),
                        "memberUids" to team.memberUids,
                        "timelineJson" to timelineJson,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "teamId" to team.id,
                        "title" to title.take(80),
                        "assignedEditorUid" to uid,
                        "approvalStatus" to "IN_REVIEW",
                        "revision" to expectedRevision,
                        "lastEditorUid" to uid,
                        "lastEditorName" to authorName.take(40),
                        "memberUids" to team.memberUids,
                        "timelineJson" to timelineJson,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
                firestore.collection("teams").document(team.id).update(
                    mapOf("sharedProjectCount" to FieldValue.increment(1L), "updatedAt" to FieldValue.serverTimestamp())
                ).await()
            }
            // Also create a version snapshot automatically
            val snapRef = firestore.collection("teams").document(team.id).collection("snapshots").document()
            snapRef.set(
                mapOf(
                    "projectId" to localProjectId,
                    "authorUid" to uid,
                    "authorName" to authorName.take(40),
                    "label" to "Sync rev $expectedRevision",
                    "revision" to expectedRevision,
                    "timelineJson" to timelineJson,
                    "memberUids" to team.memberUids,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ref.path)
            Result.failure(e)
        }
    }

    fun observeTeamTimelineComments(teamId: String, uid: String): Flow<List<CloudTimelineComment>> =
        safeQueryFlow(
            "teams/$teamId/timeline_comments",
            { firestore ->
                firestore.collection("teams").document(teamId).collection("timeline_comments")
                    .whereArrayContains("memberUids", uid)
            },
        ) { docs ->
            docs.mapNotNull { it.toObject(CloudTimelineComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        }

    suspend fun addTeamTimelineComment(
        team: CloudTeam,
        projectId: String,
        timestampMs: Long,
        body: String,
        authorName: String,
    ): Result<Unit> {
        val uid = auth?.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val firestore = db ?: return Result.failure(IllegalStateException("Cloud services unavailable"))
        val ref = firestore.collection("teams").document(team.id).collection("timeline_comments").document()
        return try {
            ref.set(
                mapOf(
                    "teamId" to team.id,
                    "projectId" to projectId,
                    "authorUid" to uid,
                    "authorName" to authorName.take(40),
                    "timestampMs" to timestampMs.coerceAtLeast(0L),
                    "body" to body.trim().take(280),
                    "resolved" to false,
                    "memberUids" to team.memberUids,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun updateTeamProjectApproval(teamId: String, projectId: String, status: String): Result<Unit> {
        val path = "teams/$teamId/shared_projects/$projectId"
        return try {
            requireUid()
            requireDb().document(path).update(
                mapOf("approvalStatus" to status, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Cloud Plugin Registry ---

    fun observeCloudPlugins(): Flow<List<CloudPluginPackage>> =
        safeQueryFlow(
            "plugins",
            { firestore -> firestore.collection("plugins").orderBy("createdAt", Query.Direction.DESCENDING).limit(40) },
        ) { docs ->
            docs.mapNotNull { it.toObject(CloudPluginPackage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        }

    suspend fun submitCloudPlugin(
        authorName: String,
        name: String,
        description: String,
        category: String,
        version: String,
        sha256: String,
        capabilitiesCsv: String,
        manifestJson: String,
    ): Result<String> {
        val uid = auth?.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val firestore = db ?: return Result.failure(IllegalStateException("Cloud services unavailable"))
        val ref = firestore.collection("plugins").document()
        return try {
            ref.set(
                mapOf(
                    "authorUid" to uid,
                    "authorName" to authorName.take(40),
                    "name" to name.trim().take(60),
                    "description" to description.trim().take(280),
                    "category" to category,
                    "version" to version,
                    "minEngineApi" to 1L,
                    "sha256Digest" to sha256,
                    "capabilitiesCsv" to capabilitiesCsv,
                    "manifestJson" to manifestJson,
                    "installCount" to 0L,
                    "verifiedSource" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    // --- Account Deletion Cleanup ---

    suspend fun deleteUserCloudRecords(uid: String) {
        val firestore = db ?: return
        runCatching {
            val synced = firestore.collection("users").document(uid).collection("synced_projects").get().await()
            synced.documents.forEach { it.reference.delete().await() }
            val notifs = firestore.collection("users").document(uid).collection("notifications").get().await()
            notifs.documents.forEach { it.reference.delete().await() }
            val bookmarks = firestore.collection("users").document(uid).collection("bookmarks").get().await()
            bookmarks.documents.forEach { it.reference.delete().await() }
            firestore.collection("creator_profiles").document(uid).delete().await()
        }
    }
}
