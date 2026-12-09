package com.example.data.local

import com.example.core.model.AspectRatioPreset
import com.example.core.model.ColourGradeConfig
import com.example.core.model.EffectNode
import com.example.core.model.EffectType
import com.example.core.model.TimelineProjectDocument
import com.example.core.model.TrackType
import com.example.core.timeline.TimelineEngine
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

class LocalProjectRepository(
    private val db: KairoDatabase,
) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun observeProjects(): Flow<List<ProjectEntity>> = db.projectDao().observeAll()

    fun observeProject(id: String): Flow<ProjectEntity?> = db.projectDao().observeById(id)

    fun observeAssets(projectId: String): Flow<List<MediaAssetEntity>> = db.mediaAssetDao().observeForProject(projectId)

    fun observeAllAssets(): Flow<List<MediaAssetEntity>> = db.mediaAssetDao().observeAll()

    fun observeRestorePoints(projectId: String): Flow<List<RestorePointEntity>> = db.restorePointDao().observeForProject(projectId)

    fun observeExportJobs(): Flow<List<ExportJobEntity>> = db.exportJobDao().observeAll()

    fun observePresets(): Flow<List<UserPresetEntity>> = db.presetDao().observeAll()

    fun observePlugins(): Flow<List<InstalledPluginEntity>> = db.pluginDao().observeAll()

    fun observeAuditLogs(): Flow<List<AuditLogEntity>> = db.auditLogDao().observeRecent()

    suspend fun ensureStarterPresetsSeeded() {
        val starters = listOf(
            UserPresetEntity(
                id = "preset_amv_impact",
                name = "AMV Impact + RGB",
                category = "AMV_COMBO",
                tagsCsv = "amv,beat,impact,shake",
                rating = 4.9f,
                favorite = true,
                payloadJson = json.encodeToString(
                    listOf(
                        EffectNode(type = EffectType.IMPACT_FRAME, intensity = 0.8f),
                        EffectNode(type = EffectType.ANIME_SHAKE, intensity = 0.65f),
                        EffectNode(type = EffectType.RGB_SPLIT, intensity = 0.55f),
                    )
                ),
            ),
            UserPresetEntity(
                id = "preset_lut_icy_noir",
                name = "Icy Graphite LUT",
                category = "COLOUR_LUT",
                tagsCsv = "lut,cool,teal,cinema",
                rating = 4.8f,
                favorite = true,
                payloadJson = json.encodeToString(
                    ColourGradeConfig(
                        contrast = 1.18f,
                        saturation = 0.92f,
                        temperature = -0.22f,
                        shadows = -0.08f,
                        lutName = "Icy Graphite",
                    )
                ),
            ),
            UserPresetEntity(
                id = "preset_manga_flash",
                name = "Manga Flash & Lines",
                category = "AMV_COMBO",
                tagsCsv = "anime,manga,flash,lines",
                rating = 4.7f,
                favorite = false,
                payloadJson = json.encodeToString(
                    listOf(
                        EffectNode(type = EffectType.MANGA_FLASH, intensity = 0.85f),
                        EffectNode(type = EffectType.SPEED_LINES, intensity = 0.7f),
                    )
                ),
            ),
            UserPresetEntity(
                id = "preset_cyber_neon",
                name = "Cyber Neon Streak",
                category = "AMV_COMBO",
                tagsCsv = "cyberpunk,neon,streak,glow",
                rating = 4.9f,
                favorite = true,
                payloadJson = json.encodeToString(
                    listOf(
                        EffectNode(type = EffectType.ANAMORPHIC_STREAK, intensity = 0.6f),
                        EffectNode(type = EffectType.CYBER_GRID, intensity = 0.45f),
                        EffectNode(type = EffectType.GLOW, intensity = 0.55f),
                    )
                ),
            ),
            UserPresetEntity(
                id = "preset_retro_ova",
                name = "90s OVA Tape Stack",
                category = "AMV_COMBO",
                tagsCsv = "retro,vhs,ova,halation",
                rating = 4.8f,
                favorite = false,
                payloadJson = json.encodeToString(
                    listOf(
                        EffectNode(type = EffectType.VHS_TAPE, intensity = 0.65f),
                        EffectNode(type = EffectType.HALATION, intensity = 0.5f),
                        EffectNode(type = EffectType.GRAIN, intensity = 0.4f),
                    )
                ),
            ),
        )
        starters.forEach { db.presetDao().upsert(it) }
    }

    suspend fun createProject(
        title: String,
        aspectRatio: AspectRatioPreset = AspectRatioPreset.RATIO_16_9,
        fps: Int = 30,
        isAmv: Boolean = false,
        folderName: String = "Default",
    ): TimelineProjectDocument {
        val (width, height) = dimensionsFor(aspectRatio)
        var doc = TimelineProjectDocument(
            projectId = UUID.randomUUID().toString(),
            title = title.ifBlank { if (isAmv) "AMV Beat Cut" else "New KAIRO Cut" },
            aspectRatio = aspectRatio,
            targetFps = fps,
            targetWidth = width,
            targetHeight = height,
            isAmvProject = isAmv,
            bpm = if (isAmv) 136f else 120f,
        )
        if (isAmv) {
            doc = TimelineEngine.addClip(
                doc = doc,
                trackId = "track_text",
                title = "AMV Title Card",
                mediaUri = null,
                mediaType = TrackType.TEXT,
                durationMs = 2_400L,
                atTimeMs = 0L,
            )
            // Seed initial 4-beat bar markers at 136 BPM
            val beatStepMs = (60_000.0 / 136.0).toLong()
            for (i in 0..7) {
                doc = TimelineEngine.addMarker(doc, i * beatStepMs, "B${i + 1}", isBeat = true)
            }
        }
        saveDocument(doc, folderName = folderName)
        logAction(doc.projectId, "TIMELINE", "Create Project", "Created '${doc.title}' (${aspectRatio.label}, ${fps}fps)")
        return doc
    }

    suspend fun loadOrCreateDocument(projectId: String?, amvDefault: Boolean = false): TimelineProjectDocument {
        if (!projectId.isNullOrBlank()) {
            val entity = db.projectDao().getById(projectId)
            if (entity != null) {
                return decodeDocument(entity.timelineJson)
                    ?: createProject(entity.title, isAmv = entity.isAmvProject)
            }
        }
        return createProject(
            title = if (amvDefault) "AMV Rhythm Project" else "Studio Cut",
            isAmv = amvDefault,
        )
    }

    suspend fun saveDocument(
        doc: TimelineProjectDocument,
        folderName: String = "Default",
        localOnly: Boolean = false,
        cloudSyncedAt: Long? = null,
    ) {
        val existing = db.projectDao().getById(doc.projectId)
        val encoded = json.encodeToString(doc)
        val entity = ProjectEntity(
            id = doc.projectId,
            title = doc.title,
            folderName = existing?.folderName ?: folderName,
            aspectRatioName = doc.aspectRatio.name,
            targetFps = doc.targetFps,
            isAmvProject = doc.isAmvProject,
            durationMs = doc.totalDurationMs,
            clipCount = doc.clips.size,
            thumbnailPath = existing?.thumbnailPath,
            timelineJson = encoded,
            revision = doc.revision,
            localOnlyMode = existing?.localOnlyMode ?: localOnly,
            cloudSyncedAt = cloudSyncedAt ?: existing?.cloudSyncedAt,
            createdAt = existing?.createdAt ?: System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis(),
        )
        db.projectDao().upsert(entity)
    }

    suspend fun createRestorePoint(doc: TimelineProjectDocument, label: String, reason: String) {
        db.restorePointDao().insert(
            RestorePointEntity(
                id = UUID.randomUUID().toString(),
                projectId = doc.projectId,
                label = label.ifBlank { "Checkpoint r${doc.revision}" },
                reason = reason,
                timelineJson = json.encodeToString(doc),
                revision = doc.revision,
            )
        )
        logAction(doc.projectId, "TIMELINE", "Restore Point", "Saved checkpoint '$label' at rev ${doc.revision}")
    }

    fun decodeDocument(rawJson: String): TimelineProjectDocument? =
        runCatching { json.decodeFromString<TimelineProjectDocument>(rawJson) }.getOrNull()

    fun encodeDocument(doc: TimelineProjectDocument): String = json.encodeToString(doc)

    suspend fun deleteProject(projectId: String) {
        db.restorePointDao().deleteForProject(projectId)
        db.projectDao().deleteById(projectId)
        logAction(projectId, "TIMELINE", "Delete Project", "Deleted local project $projectId", isWarning = true)
    }

    suspend fun duplicateProject(projectId: String): ProjectEntity? {
        val original = db.projectDao().getById(projectId) ?: return null
        val decoded = decodeDocument(original.timelineJson) ?: return null
        val newId = UUID.randomUUID().toString()
        val copyDoc = decoded.copy(
            projectId = newId,
            title = "${original.title} (Copy)",
            revision = 1L,
        )
        val copyEntity = original.copy(
            id = newId,
            title = copyDoc.title,
            timelineJson = json.encodeToString(copyDoc),
            revision = 1L,
            cloudSyncedAt = null,
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis(),
        )
        db.projectDao().upsert(copyEntity)
        db.mediaAssetDao().getForProject(projectId).forEach { asset ->
            db.mediaAssetDao().upsert(
                asset.copy(
                    id = UUID.randomUUID().toString(),
                    projectId = newId,
                    importedAt = System.currentTimeMillis(),
                )
            )
        }
        logAction(newId, "TIMELINE", "Duplicate Project", "Duplicated '${original.title}' as '${copyDoc.title}'")
        return copyEntity
    }

    suspend fun renameProjectTitle(projectId: String, newTitle: String) {
        val clean = newTitle.trim().take(48)
        if (clean.isEmpty()) return
        val existing = db.projectDao().getById(projectId) ?: return
        val doc = decodeDocument(existing.timelineJson)?.copy(title = clean, revision = existing.revision + 1)
        val nextJson = doc?.let { json.encodeToString(it) } ?: existing.timelineJson
        db.projectDao().upsert(
            existing.copy(
                title = clean,
                timelineJson = nextJson,
                revision = doc?.revision ?: existing.revision,
                updatedAt = System.currentTimeMillis(),
            )
        )
        logAction(projectId, "TIMELINE", "Rename Project", "Renamed project to '$clean'")
    }

    suspend fun updateProjectThumbnail(projectId: String, thumbnailPath: String, titleOverride: String? = null) {
        val existing = db.projectDao().getById(projectId) ?: return
        val nextTitle = titleOverride?.trim()?.take(48)?.takeIf { it.isNotEmpty() } ?: existing.title
        val doc = decodeDocument(existing.timelineJson)?.let {
            if (nextTitle != existing.title) it.copy(title = nextTitle, revision = existing.revision + 1) else it
        }
        val nextJson = doc?.let { json.encodeToString(it) } ?: existing.timelineJson
        db.projectDao().upsert(
            existing.copy(
                title = nextTitle,
                thumbnailPath = thumbnailPath,
                timelineJson = nextJson,
                revision = doc?.revision ?: existing.revision,
                updatedAt = System.currentTimeMillis(),
            ),
        )
        logAction(projectId, "TIMELINE", "Cover Updated", "Saved custom cover thumbnail")
    }

    suspend fun moveProjectFolder(projectId: String, folderName: String) {
        val clean = folderName.trim().ifBlank { "Default" }.take(24)
        db.projectDao().updateFolder(projectId, clean, System.currentTimeMillis())
        logAction(projectId, "TIMELINE", "Move Folder", "Moved project to '$clean'")
    }

    suspend fun clearFinishedExports() {
        db.exportJobDao().deleteFinished()
        logAction(null, "EXPORT", "Clear Queue", "Cleared finished export history")
    }

    suspend fun saveUserPreset(preset: UserPresetEntity) {
        db.presetDao().upsert(preset)
        logAction(null, "TIMELINE", "Save Preset", "Saved preset '${preset.name}'")
    }

    suspend fun togglePresetFavorite(id: String, favorite: Boolean) {
        db.presetDao().setFavorite(id, favorite)
    }

    suspend fun logAction(projectId: String?, category: String, action: String, detail: String, isWarning: Boolean = false) {
        db.auditLogDao().insert(
            AuditLogEntity(
                id = UUID.randomUUID().toString(),
                projectId = projectId,
                category = category,
                action = action,
                detail = detail,
                isWarning = isWarning,
            )
        )
    }

    private fun dimensionsFor(ratio: AspectRatioPreset): Pair<Int, Int> = when (ratio) {
        AspectRatioPreset.RATIO_16_9 -> 1920 to 1080
        AspectRatioPreset.RATIO_9_16 -> 1080 to 1920
        AspectRatioPreset.RATIO_1_1 -> 1080 to 1080
        AspectRatioPreset.RATIO_4_5 -> 1080 to 1350
        AspectRatioPreset.RATIO_21_9 -> 2520 to 1080
    }
}
