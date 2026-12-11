package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        ProjectEntity::class,
        MediaAssetEntity::class,
        RestorePointEntity::class,
        ExportJobEntity::class,
        UserPresetEntity::class,
        InstalledPluginEntity::class,
        AuditLogEntity::class,
        UserAccountStateEntity::class,
        ShortPostEntity::class,
        ArtistTrackEntity::class,
        CommunityMessageEntity::class,
    ],
    version = 2,
    exportSchema = false,
)
abstract class KairoDatabase : RoomDatabase() {
    abstract fun projectDao(): ProjectDao
    abstract fun mediaAssetDao(): MediaAssetDao
    abstract fun restorePointDao(): RestorePointDao
    abstract fun exportJobDao(): ExportJobDao
    abstract fun presetDao(): PresetDao
    abstract fun pluginDao(): PluginDao
    abstract fun auditLogDao(): AuditLogDao
    abstract fun userAccountStateDao(): UserAccountStateDao
    abstract fun shortPostDao(): ShortPostDao
    abstract fun artistTrackDao(): ArtistTrackDao
    abstract fun communityMessageDao(): CommunityMessageDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `user_account_state` (
                        `id` TEXT NOT NULL,
                        `uid` TEXT,
                        `email` TEXT,
                        `displayName` TEXT NOT NULL,
                        `handle` TEXT NOT NULL,
                        `bio` TEXT NOT NULL,
                        `followingHandlesJson` TEXT NOT NULL,
                        `followerHandlesJson` TEXT NOT NULL,
                        `likedPostIdsJson` TEXT NOT NULL,
                        `bookmarkedPostIdsJson` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        `cloudSyncedAt` INTEGER,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `short_posts` (
                        `id` TEXT NOT NULL,
                        `creatorHandle` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `likesCount` INTEGER NOT NULL,
                        `bookmarksCount` INTEGER NOT NULL,
                        `createdAtMs` INTEGER NOT NULL,
                        `syncedToCloud` INTEGER NOT NULL,
                        `postJson` TEXT NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `artist_tracks` (
                        `id` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `artistName` TEXT NOT NULL,
                        `bpm` INTEGER NOT NULL,
                        `uriString` TEXT NOT NULL,
                        `isBuiltInStarter` INTEGER NOT NULL,
                        `acceptedLegalAtMs` INTEGER NOT NULL,
                        `trackJson` TEXT NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `community_messages` (
                        `id` TEXT NOT NULL,
                        `serverId` TEXT NOT NULL,
                        `channelId` TEXT NOT NULL,
                        `authorName` TEXT NOT NULL,
                        `createdAtMs` INTEGER NOT NULL,
                        `messageJson` TEXT NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent(),
                )
            }
        }

        fun build(context: Context): KairoDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                KairoDatabase::class.java,
                "kairo_workstation.db",
            )
                .addMigrations(MIGRATION_1_2)
                .build()
    }
}

