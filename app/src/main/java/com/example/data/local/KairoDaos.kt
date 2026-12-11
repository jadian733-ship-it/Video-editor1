package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ProjectDao {
    @Query("SELECT * FROM projects ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<ProjectEntity>>

    @Query("SELECT * FROM projects WHERE isAmvProject = 1 ORDER BY updatedAt DESC")
    fun observeAmvProjects(): Flow<List<ProjectEntity>>

    @Query("SELECT * FROM projects WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ProjectEntity?

    @Query("SELECT * FROM projects WHERE id = :id LIMIT 1")
    fun observeById(id: String): Flow<ProjectEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(project: ProjectEntity)

    @Query("DELETE FROM projects WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("UPDATE projects SET folderName = :folderName, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateFolder(id: String, folderName: String, updatedAt: Long = System.currentTimeMillis())
}

@Dao
interface MediaAssetDao {
    @Query("SELECT * FROM media_assets WHERE projectId = :projectId ORDER BY importedAt DESC")
    fun observeForProject(projectId: String): Flow<List<MediaAssetEntity>>

    @Query("SELECT * FROM media_assets ORDER BY importedAt DESC")
    fun observeAll(): Flow<List<MediaAssetEntity>>

    @Query("SELECT * FROM media_assets WHERE projectId = :projectId")
    suspend fun getForProject(projectId: String): List<MediaAssetEntity>

    @Query("SELECT * FROM media_assets WHERE sha256Digest = :digest AND sha256Digest != ''")
    suspend fun findDuplicates(digest: String): List<MediaAssetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(asset: MediaAssetEntity)

    @Query("UPDATE media_assets SET uriString = :newUri, isMissing = 0 WHERE id = :id")
    suspend fun relinkAsset(id: String, newUri: String)

    @Query("DELETE FROM media_assets WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface RestorePointDao {
    @Query("SELECT * FROM restore_points WHERE projectId = :projectId ORDER BY createdAt DESC")
    fun observeForProject(projectId: String): Flow<List<RestorePointEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(restorePoint: RestorePointEntity)

    @Query("DELETE FROM restore_points WHERE projectId = :projectId")
    suspend fun deleteForProject(projectId: String)
}

@Dao
interface ExportJobDao {
    @Query("SELECT * FROM export_jobs ORDER BY priority DESC, createdAt DESC")
    fun observeAll(): Flow<List<ExportJobEntity>>

    @Query("SELECT * FROM export_jobs WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ExportJobEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(job: ExportJobEntity)

    @Query("UPDATE export_jobs SET status = :status, progressPercent = :progress, errorMessage = :error WHERE id = :id")
    suspend fun updateStatus(id: String, status: String, progress: Int, error: String? = null)

    @Query("DELETE FROM export_jobs WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM export_jobs WHERE status IN ('COMPLETED', 'FAILED', 'CANCELLED')")
    suspend fun deleteFinished()
}

@Dao
interface PresetDao {
    @Query("SELECT * FROM user_presets ORDER BY favorite DESC, createdAt DESC")
    fun observeAll(): Flow<List<UserPresetEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(preset: UserPresetEntity)

    @Query("UPDATE user_presets SET favorite = :favorite WHERE id = :id")
    suspend fun setFavorite(id: String, favorite: Boolean)

    @Query("DELETE FROM user_presets WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface PluginDao {
    @Query("SELECT * FROM installed_plugins ORDER BY installedAt DESC")
    fun observeAll(): Flow<List<InstalledPluginEntity>>

    @Query("SELECT * FROM installed_plugins")
    suspend fun getAll(): List<InstalledPluginEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(plugin: InstalledPluginEntity)

    @Query("UPDATE installed_plugins SET enabled = :enabled WHERE id = :id")
    suspend fun setEnabled(id: String, enabled: Boolean)

    @Query("UPDATE installed_plugins SET emergencyKilled = :killed, enabled = CASE WHEN :killed = 1 THEN 0 ELSE enabled END")
    suspend fun setGlobalKillSwitch(killed: Boolean)

    @Query("DELETE FROM installed_plugins WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface AuditLogDao {
    @Query("SELECT * FROM audit_logs ORDER BY createdAt DESC LIMIT 120")
    fun observeRecent(): Flow<List<AuditLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: AuditLogEntity)

    @Query("DELETE FROM audit_logs")
    suspend fun clearAll()
}

@Dao
interface UserAccountStateDao {
    @Query("SELECT * FROM user_account_state WHERE id = 'active_user' LIMIT 1")
    fun observeActive(): Flow<UserAccountStateEntity?>

    @Query("SELECT * FROM user_account_state WHERE id = 'active_user' LIMIT 1")
    suspend fun getActive(): UserAccountStateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(state: UserAccountStateEntity)

    @Query("DELETE FROM user_account_state")
    suspend fun clear()
}

@Dao
interface ShortPostDao {
    @Query("SELECT * FROM short_posts ORDER BY createdAtMs DESC")
    fun observeAll(): Flow<List<ShortPostEntity>>

    @Query("SELECT * FROM short_posts ORDER BY createdAtMs DESC")
    suspend fun getAll(): List<ShortPostEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(post: ShortPostEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(posts: List<ShortPostEntity>)

    @Query("DELETE FROM short_posts WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM short_posts")
    suspend fun clearAll()
}

@Dao
interface ArtistTrackDao {
    @Query("SELECT * FROM artist_tracks ORDER BY acceptedLegalAtMs DESC")
    fun observeAll(): Flow<List<ArtistTrackEntity>>

    @Query("SELECT * FROM artist_tracks ORDER BY acceptedLegalAtMs DESC")
    suspend fun getAll(): List<ArtistTrackEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(track: ArtistTrackEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(tracks: List<ArtistTrackEntity>)

    @Query("DELETE FROM artist_tracks WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface CommunityMessageDao {
    @Query("SELECT * FROM community_messages ORDER BY createdAtMs ASC")
    fun observeAll(): Flow<List<CommunityMessageEntity>>

    @Query("SELECT * FROM community_messages ORDER BY createdAtMs ASC")
    suspend fun getAll(): List<CommunityMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(message: CommunityMessageEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(messages: List<CommunityMessageEntity>)

    @Query("DELETE FROM community_messages WHERE id = :id")
    suspend fun deleteById(id: String)
}

