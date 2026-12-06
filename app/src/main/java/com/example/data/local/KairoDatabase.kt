package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ProjectEntity::class,
        MediaAssetEntity::class,
        RestorePointEntity::class,
        ExportJobEntity::class,
        UserPresetEntity::class,
        InstalledPluginEntity::class,
        AuditLogEntity::class,
    ],
    version = 1,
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

    companion object {
        fun build(context: Context): KairoDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                KairoDatabase::class.java,
                "kairo_workstation.db",
            )
                .fallbackToDestructiveMigration(dropAllTables = true)
                .build()
    }
}
