package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.KairoAppContainer
import com.example.data.local.ProjectEntity
import com.example.data.remote.CloudCommunityPost
import com.example.data.remote.CloudCreatorProfile
import com.example.data.remote.CloudNotificationItem
import com.example.data.remote.CloudPluginPackage
import com.example.data.remote.CloudPostComment
import com.example.data.remote.CloudSyncedProject
import com.example.data.remote.CloudTeam
import com.example.data.remote.CloudTeamSharedProject
import com.example.data.remote.CloudTemplateListing
import com.example.data.remote.CloudTemplateReview
import com.example.data.remote.CloudTimelineComment
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface CloudUiState<out T> {
    data object Loading : CloudUiState<Nothing>
    data class Success<T>(val data: T) : CloudUiState<T>
    data class Error(val message: String) : CloudUiState<Nothing>
}

class CloudEcosystemViewModel(
    private val container: KairoAppContainer,
    private val currentUserId: String,
) : ViewModel() {

    private val repo = container.cloudRepository

    val profileState: StateFlow<CloudUiState<CloudCreatorProfile?>> =
        repo.observeProfile(currentUserId).asUiState("profile")

    val postsState: StateFlow<CloudUiState<List<CloudCommunityPost>>> =
        repo.observePosts().asUiState("posts")

    val templatesState: StateFlow<CloudUiState<List<CloudTemplateListing>>> =
        repo.observeTemplates().asUiState("templates")

    val teamsState: StateFlow<CloudUiState<List<CloudTeam>>> =
        repo.observeMyTeams(currentUserId).asUiState("teams")

    val cloudPluginsState: StateFlow<CloudUiState<List<CloudPluginPackage>>> =
        repo.observeCloudPlugins().asUiState("plugins")

    val notificationsState: StateFlow<CloudUiState<List<CloudNotificationItem>>> =
        repo.observeNotifications(currentUserId).asUiState("notifications")

    val syncedProjectsState: StateFlow<CloudUiState<List<CloudSyncedProject>>> =
        repo.observeSyncedProjects(currentUserId).asUiState("synced_projects")

    val bookmarksState: StateFlow<Set<String>> =
        repo.observeBookmarks(currentUserId)
            .catch { err ->
                val fsErr = generateSequence(err) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fsErr == null && err is CancellationException) throw err
                emit(emptySet())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptySet())

    private val _selectedTeamId = MutableStateFlow<String?>(null)
    val selectedTeamId: StateFlow<String?> = _selectedTeamId.asStateFlow()

    @kotlin.OptIn(ExperimentalCoroutinesApi::class)
    val selectedTeamProjects: StateFlow<CloudUiState<List<CloudTeamSharedProject>>> =
        _selectedTeamId.flatMapLatest { teamId ->
            if (teamId.isNullOrBlank()) flowOf(CloudUiState.Success(emptyList()))
            else repo.observeTeamProjects(teamId, currentUserId).map<List<CloudTeamSharedProject>, CloudUiState<List<CloudTeamSharedProject>>> {
                CloudUiState.Success(it)
            }.catch { err -> emit(unwrapFirestoreError(err, "team_projects")) }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), CloudUiState.Success(emptyList()))

    @kotlin.OptIn(ExperimentalCoroutinesApi::class)
    val selectedTeamComments: StateFlow<CloudUiState<List<CloudTimelineComment>>> =
        _selectedTeamId.flatMapLatest { teamId ->
            if (teamId.isNullOrBlank()) flowOf(CloudUiState.Success(emptyList()))
            else repo.observeTeamTimelineComments(teamId, currentUserId).map<List<CloudTimelineComment>, CloudUiState<List<CloudTimelineComment>>> {
                CloudUiState.Success(it)
            }.catch { err -> emit(unwrapFirestoreError(err, "team_comments")) }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), CloudUiState.Success(emptyList()))

    private val _selectedPostId = MutableStateFlow<String?>(null)
    @kotlin.OptIn(ExperimentalCoroutinesApi::class)
    val selectedPostComments: StateFlow<CloudUiState<List<CloudPostComment>>> =
        _selectedPostId.flatMapLatest { postId ->
            if (postId.isNullOrBlank()) flowOf(CloudUiState.Success(emptyList()))
            else repo.observePostComments(postId).map<List<CloudPostComment>, CloudUiState<List<CloudPostComment>>> {
                CloudUiState.Success(it)
            }.catch { err -> emit(unwrapFirestoreError(err, "post_comments")) }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), CloudUiState.Success(emptyList()))

    private val _selectedTemplateId = MutableStateFlow<String?>(null)
    @kotlin.OptIn(ExperimentalCoroutinesApi::class)
    val selectedTemplateReviews: StateFlow<CloudUiState<List<CloudTemplateReview>>> =
        _selectedTemplateId.flatMapLatest { templateId ->
            if (templateId.isNullOrBlank()) flowOf(CloudUiState.Success(emptyList()))
            else repo.observeTemplateReviews(templateId).map<List<CloudTemplateReview>, CloudUiState<List<CloudTemplateReview>>> {
                CloudUiState.Success(it)
            }.catch { err -> emit(unwrapFirestoreError(err, "template_reviews")) }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), CloudUiState.Success(emptyList()))

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    init {
        val user = container.authManager.currentUser()
        viewModelScope.launch {
            repo.ensureProfileInitialized(
                displayName = user?.displayName ?: "KAIRO Creator",
                email = user?.email,
            )
        }
    }

    fun clearMessage() {
        _actionMessage.value = null
    }

    fun selectTeam(teamId: String?) {
        _selectedTeamId.value = teamId
    }

    fun selectPostForComments(postId: String?) {
        _selectedPostId.value = postId
    }

    fun selectTemplateForDetails(templateId: String?) {
        _selectedTemplateId.value = templateId
    }

    fun updateProfile(displayName: String, handle: String, bio: String, profilePublic: Boolean) {
        viewModelScope.launch {
            repo.updateProfile(displayName, handle, bio, profilePublic)
                .onSuccess { _actionMessage.value = "Creator profile updated" }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Profile update failed" }
        }
    }

    fun publishShowcasePost(
        title: String,
        caption: String,
        category: String,
        aspectRatio: String,
        tagsCsv: String,
        recipeSummary: String,
        challengeTag: String,
    ) {
        val profile = (profileState.value as? CloudUiState.Success)?.data
        viewModelScope.launch {
            repo.publishPost(
                authorName = profile?.displayName ?: "KAIRO Creator",
                authorHandle = profile?.handle ?: "@creator",
                title = title,
                caption = caption,
                category = category,
                aspectRatio = aspectRatio,
                tagsCsv = tagsCsv,
                recipeSummary = recipeSummary,
                challengeTag = challengeTag,
            ).onSuccess {
                _actionMessage.value = "Published to KAIRO Community"
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "Could not publish post"
            }
        }
    }

    fun toggleLike(post: CloudCommunityPost) {
        viewModelScope.launch {
            repo.toggleReaction(post.id, post.authorUid)
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Reaction failed" }
        }
    }

    fun toggleBookmark(post: CloudCommunityPost) {
        viewModelScope.launch {
            repo.toggleBookmark(post.id, post.title)
                .onSuccess { saved -> _actionMessage.value = if (saved) "Bookmarked '${post.title}'" else "Removed bookmark" }
        }
    }

    fun addComment(postId: String, body: String) {
        val profile = (profileState.value as? CloudUiState.Success)?.data
        viewModelScope.launch {
            repo.addComment(postId, profile?.displayName ?: "Creator", body)
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Comment failed" }
        }
    }

    fun submitModerationReport(targetType: String, targetId: String, reason: String) {
        viewModelScope.launch {
            repo.submitReport(targetType, targetId, reason)
                .onSuccess { _actionMessage.value = "Report submitted to moderation queue" }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Report failed" }
        }
    }

    fun publishProjectAsTemplate(project: ProjectEntity, description: String, category: String) {
        val profile = (profileState.value as? CloudUiState.Success)?.data
        viewModelScope.launch {
            repo.publishTemplate(
                authorName = profile?.displayName ?: "KAIRO Creator",
                title = project.title,
                description = description,
                category = category,
                version = "1.0.0",
                payloadJson = project.timelineJson,
                previewSummary = "${project.clipCount} clips • ${project.aspectRatioName} • ${project.targetFps}fps",
            ).onSuccess {
                _actionMessage.value = "Published '${project.title}' to Template Marketplace"
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "Template publish failed"
            }
        }
    }

    fun downloadTemplateToLocal(template: CloudTemplateListing, onImported: (String) -> Unit) {
        viewModelScope.launch {
            repo.recordTemplateDownload(template.id)
            val decoded = container.localProjectRepository.decodeDocument(template.payloadJson)
            val doc = decoded?.copy(
                projectId = java.util.UUID.randomUUID().toString(),
                title = template.title,
                revision = 1L,
            ) ?: com.example.core.model.TimelineProjectDocument(title = template.title)
            container.localProjectRepository.saveDocument(doc)
            _actionMessage.value = "Downloaded '${template.title}' into local Projects"
            onImported(doc.projectId)
        }
    }

    fun rateTemplate(templateId: String, stars: Int, comment: String) {
        val profile = (profileState.value as? CloudUiState.Success)?.data
        viewModelScope.launch {
            repo.rateTemplate(templateId, profile?.displayName ?: "Creator", stars, comment)
                .onSuccess { _actionMessage.value = "Submitted $stars★ review" }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Review failed" }
        }
    }

    fun createTeam(name: String, description: String) {
        viewModelScope.launch {
            repo.createTeam(name, description)
                .onSuccess {
                    _selectedTeamId.value = it
                    _actionMessage.value = "Team '$name' created"
                }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Create team failed" }
        }
    }

    fun addMemberToTeam(team: CloudTeam, memberUid: String, role: String) {
        viewModelScope.launch {
            repo.addTeamMemberByUid(team, memberUid, role)
                .onSuccess { _actionMessage.value = "Member assigned role $role" }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Role update failed" }
        }
    }

    fun shareLocalProjectWithTeam(team: CloudTeam, project: ProjectEntity) {
        val profile = (profileState.value as? CloudUiState.Success)?.data
        viewModelScope.launch {
            repo.shareProjectToTeam(
                team = team,
                localProjectId = project.id,
                title = project.title,
                timelineJson = project.timelineJson,
                expectedRevision = project.revision,
                authorName = profile?.displayName ?: "Editor",
            ).onSuccess {
                _actionMessage.value = "Shared '${project.title}' with ${team.name} (snapshot created)"
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "Team sync failed"
            }
        }
    }

    fun addTeamTimelineComment(team: CloudTeam, projectId: String, timestampMs: Long, body: String) {
        val profile = (profileState.value as? CloudUiState.Success)?.data
        viewModelScope.launch {
            repo.addTeamTimelineComment(team, projectId, timestampMs, body, profile?.displayName ?: "Reviewer")
                .onSuccess { _actionMessage.value = "Added timeline review comment" }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Comment failed" }
        }
    }

    fun approveTeamProject(teamId: String, projectId: String, status: String) {
        viewModelScope.launch {
            repo.updateTeamProjectApproval(teamId, projectId, status)
                .onSuccess { _actionMessage.value = "Project marked $status" }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Approval failed" }
        }
    }

    fun syncLocalProjectBackup(project: ProjectEntity) {
        viewModelScope.launch {
            if (project.localOnlyMode) {
                _actionMessage.value = "Project is locked to Local-Only mode"
                return@launch
            }
            repo.syncProjectBackup(
                localProjectId = project.id,
                title = project.title,
                aspectRatio = project.aspectRatioName,
                clipCount = project.clipCount,
                durationMs = project.durationMs,
                revision = project.revision,
                timelineJson = project.timelineJson,
            ).onSuccess {
                _actionMessage.value = "Backed up '${project.title}' to Firestore"
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "Cloud backup failed"
            }
        }
    }

    fun markNotificationRead(notifId: String) {
        viewModelScope.launch {
            repo.markNotificationRead(currentUserId, notifId)
        }
    }

    fun publishPluginToCloud(name: String, desc: String, category: String, manifestJson: String) {
        val validation = container.pluginSandboxEngine.validateManifestJson(manifestJson)
        if (!validation.valid) {
            _actionMessage.value = validation.errors.joinToString(" ")
            return
        }
        val profile = (profileState.value as? CloudUiState.Success)?.data
        val manifest = validation.manifest!!
        viewModelScope.launch {
            repo.submitCloudPlugin(
                authorName = profile?.displayName ?: manifest.author,
                name = name.ifBlank { manifest.name },
                description = desc.ifBlank { manifest.description },
                category = category,
                version = manifest.version,
                sha256 = validation.sha256,
                capabilitiesCsv = manifest.capabilities.joinToString(",") { it.name },
                manifestJson = manifestJson,
            ).onSuccess {
                _actionMessage.value = "Published sandboxed plugin '${manifest.name}'"
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "Plugin publish failed"
            }
        }
    }

    private fun <T> Flow<T>.asUiState(label: String): StateFlow<CloudUiState<T>> =
        map<T, CloudUiState<T>> { CloudUiState.Success(it) }
            .catch { error -> emit(unwrapFirestoreError(error, label)) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), CloudUiState.Loading)

    private fun <T> unwrapFirestoreError(error: Throwable, label: String): CloudUiState<T> {
        val fsErr = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsErr == null && error is CancellationException) throw error
        val root = fsErr ?: error
        Log.w("CloudVM", "Firestore stream error ($label)", root)
        return CloudUiState.Error(root.localizedMessage ?: "Cloud error loading $label")
    }
}
