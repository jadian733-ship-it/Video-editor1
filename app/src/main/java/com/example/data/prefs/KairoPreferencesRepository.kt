package com.example.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.model.ExportCodec
import com.example.core.model.ExportResolution
import com.example.core.model.OrientationPolicy
import com.example.core.model.PreviewQualityTier
import com.example.core.model.ThemeMode
import com.example.core.model.UpdateChannel
import com.example.core.model.WorkspaceDensityMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.kairoDataStore: DataStore<Preferences> by preferencesDataStore(name = "kairo_prefs")

data class KairoUserPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val orientationPolicy: OrientationPolicy = OrientationPolicy.AUTO,
    val workspaceDensity: WorkspaceDensityMode = WorkspaceDensityMode.STANDARD,
    val previewQuality: PreviewQualityTier = PreviewQualityTier.AUTO_ADAPTIVE,
    val batteryAwareMode: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val autosaveIntervalSec: Int = 15,
    val defaultResolution: ExportResolution = ExportResolution.FHD_1080,
    val defaultFps: Int = 30,
    val defaultBitrateMbps: Float = 12f,
    val defaultCodec: ExportCodec = ExportCodec.H264,
    val githubRepoOwner: String = "jadian733-ship-it",
    val githubRepoName: String = "Video-editor1",
    val updateChannel: UpdateChannel = UpdateChannel.BETA,
    val autoCheckUpdates: Boolean = true,
    val lastViewedReleaseTag: String = "",
    val telemetryOptIn: Boolean = false,
    val localOnlyPrivacyLock: Boolean = false,
    val notifyExportComplete: Boolean = true,
    val notifyCommunityActivity: Boolean = true,
    val notifyTeamReviews: Boolean = true,
    val pluginKillSwitchActive: Boolean = false,
    val hasSeenEditorTutorial: Boolean = false,
    val hasSeenAuthWelcome: Boolean = false,
    val viralOutroEnabled: Boolean = true,
)

class KairoPreferencesRepository(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ORIENTATION_POLICY = stringPreferencesKey("orientation_policy")
        val WORKSPACE_DENSITY = stringPreferencesKey("workspace_density")
        val PREVIEW_QUALITY = stringPreferencesKey("preview_quality")
        val BATTERY_AWARE = booleanPreferencesKey("battery_aware")
        val HAPTICS = booleanPreferencesKey("haptics")
        val AUTOSAVE_SEC = intPreferencesKey("autosave_sec")
        val DEFAULT_RES = stringPreferencesKey("default_res")
        val DEFAULT_FPS = intPreferencesKey("default_fps")
        val DEFAULT_BITRATE = floatPreferencesKey("default_bitrate")
        val DEFAULT_CODEC = stringPreferencesKey("default_codec")
        val GH_OWNER = stringPreferencesKey("gh_owner")
        val GH_REPO = stringPreferencesKey("gh_repo")
        val UPDATE_CHANNEL = stringPreferencesKey("update_channel")
        val AUTO_CHECK_UPDATES = booleanPreferencesKey("auto_check_updates")
        val LAST_WHATS_NEW = stringPreferencesKey("last_whats_new")
        val TELEMETRY_OPT_IN = booleanPreferencesKey("telemetry_opt_in")
        val LOCAL_ONLY_LOCK = booleanPreferencesKey("local_only_lock")
        val NOTIFY_EXPORT = booleanPreferencesKey("notify_export")
        val NOTIFY_COMMUNITY = booleanPreferencesKey("notify_community")
        val NOTIFY_TEAM = booleanPreferencesKey("notify_team")
        val PLUGIN_KILL_SWITCH = booleanPreferencesKey("plugin_kill_switch")
        val SEEN_EDITOR_TUTORIAL = booleanPreferencesKey("seen_editor_tutorial")
        val SEEN_AUTH_WELCOME = booleanPreferencesKey("seen_auth_welcome")
        val VIRAL_OUTRO_ENABLED = booleanPreferencesKey("viral_outro_enabled")
    }

    val preferences: Flow<KairoUserPreferences> = context.kairoDataStore.data.map { prefs ->
        val rawOwner = prefs[Keys.GH_OWNER]
        val rawRepo = prefs[Keys.GH_REPO]
        val isLegacyPlaceholderRepo = rawOwner == "kairo-studio" && rawRepo == "kairo-android"
        KairoUserPreferences(
            themeMode = safeEnum(prefs[Keys.THEME_MODE], ThemeMode.SYSTEM),
            orientationPolicy = safeEnum(prefs[Keys.ORIENTATION_POLICY], OrientationPolicy.AUTO),
            workspaceDensity = safeEnum(prefs[Keys.WORKSPACE_DENSITY], WorkspaceDensityMode.STANDARD),
            previewQuality = safeEnum(prefs[Keys.PREVIEW_QUALITY], PreviewQualityTier.AUTO_ADAPTIVE),
            batteryAwareMode = prefs[Keys.BATTERY_AWARE] ?: true,
            hapticsEnabled = prefs[Keys.HAPTICS] ?: true,
            autosaveIntervalSec = prefs[Keys.AUTOSAVE_SEC] ?: 15,
            defaultResolution = safeEnum(prefs[Keys.DEFAULT_RES], ExportResolution.FHD_1080),
            defaultFps = prefs[Keys.DEFAULT_FPS] ?: 30,
            defaultBitrateMbps = prefs[Keys.DEFAULT_BITRATE] ?: 12f,
            defaultCodec = safeEnum(prefs[Keys.DEFAULT_CODEC], ExportCodec.H264),
            githubRepoOwner = if (isLegacyPlaceholderRepo || rawOwner.isNullOrBlank()) "jadian733-ship-it" else rawOwner,
            githubRepoName = if (isLegacyPlaceholderRepo || rawRepo.isNullOrBlank()) "Video-editor1" else rawRepo,
            updateChannel = safeEnum(prefs[Keys.UPDATE_CHANNEL], UpdateChannel.BETA),
            autoCheckUpdates = prefs[Keys.AUTO_CHECK_UPDATES] ?: true,
            lastViewedReleaseTag = prefs[Keys.LAST_WHATS_NEW] ?: "",
            telemetryOptIn = prefs[Keys.TELEMETRY_OPT_IN] ?: false,
            localOnlyPrivacyLock = prefs[Keys.LOCAL_ONLY_LOCK] ?: false,
            notifyExportComplete = prefs[Keys.NOTIFY_EXPORT] ?: true,
            notifyCommunityActivity = prefs[Keys.NOTIFY_COMMUNITY] ?: true,
            notifyTeamReviews = prefs[Keys.NOTIFY_TEAM] ?: true,
            pluginKillSwitchActive = prefs[Keys.PLUGIN_KILL_SWITCH] ?: false,
            hasSeenEditorTutorial = prefs[Keys.SEEN_EDITOR_TUTORIAL] ?: false,
            hasSeenAuthWelcome = prefs[Keys.SEEN_AUTH_WELCOME] ?: false,
            viralOutroEnabled = prefs[Keys.VIRAL_OUTRO_ENABLED] ?: true,
        )
    }

    suspend fun updateThemeMode(mode: ThemeMode) = editKey(Keys.THEME_MODE, mode.name)
    suspend fun updateOrientationPolicy(policy: OrientationPolicy) = editKey(Keys.ORIENTATION_POLICY, policy.name)
    suspend fun updateWorkspaceDensity(mode: WorkspaceDensityMode) = editKey(Keys.WORKSPACE_DENSITY, mode.name)
    suspend fun updatePreviewQuality(tier: PreviewQualityTier) = editKey(Keys.PREVIEW_QUALITY, tier.name)
    suspend fun updateBatteryAware(enabled: Boolean) = editKey(Keys.BATTERY_AWARE, enabled)
    suspend fun updateHaptics(enabled: Boolean) = editKey(Keys.HAPTICS, enabled)
    suspend fun updateAutosaveInterval(sec: Int) = editKey(Keys.AUTOSAVE_SEC, sec.coerceIn(5, 120))
    suspend fun updateDefaultResolution(res: ExportResolution) = editKey(Keys.DEFAULT_RES, res.name)
    suspend fun updateDefaultFps(fps: Int) = editKey(Keys.DEFAULT_FPS, fps)
    suspend fun updateDefaultBitrate(mbps: Float) = editKey(Keys.DEFAULT_BITRATE, mbps)
    suspend fun updateDefaultCodec(codec: ExportCodec) = editKey(Keys.DEFAULT_CODEC, codec.name)
    suspend fun updateGitHubRepo(owner: String, repo: String) {
        context.kairoDataStore.edit {
            it[Keys.GH_OWNER] = owner.trim().ifBlank { "jadian733-ship-it" }
            it[Keys.GH_REPO] = repo.trim().ifBlank { "Video-editor1" }
        }
    }
    suspend fun updateChannel(channel: UpdateChannel) = editKey(Keys.UPDATE_CHANNEL, channel.name)
    suspend fun updateAutoCheckUpdates(enabled: Boolean) = editKey(Keys.AUTO_CHECK_UPDATES, enabled)
    suspend fun markReleaseViewed(tag: String) = editKey(Keys.LAST_WHATS_NEW, tag)
    suspend fun updateTelemetryOptIn(enabled: Boolean) = editKey(Keys.TELEMETRY_OPT_IN, enabled)
    suspend fun updateLocalOnlyLock(enabled: Boolean) = editKey(Keys.LOCAL_ONLY_LOCK, enabled)
    suspend fun updateNotifyExport(enabled: Boolean) = editKey(Keys.NOTIFY_EXPORT, enabled)
    suspend fun updateNotifyCommunity(enabled: Boolean) = editKey(Keys.NOTIFY_COMMUNITY, enabled)
    suspend fun updateNotifyTeam(enabled: Boolean) = editKey(Keys.NOTIFY_TEAM, enabled)
    suspend fun updatePluginKillSwitch(active: Boolean) = editKey(Keys.PLUGIN_KILL_SWITCH, active)
    suspend fun markEditorTutorialSeen(seen: Boolean = true) = editKey(Keys.SEEN_EDITOR_TUTORIAL, seen)
    suspend fun markAuthWelcomeSeen(seen: Boolean = true) = editKey(Keys.SEEN_AUTH_WELCOME, seen)
    suspend fun updateViralOutroEnabled(enabled: Boolean) = editKey(Keys.VIRAL_OUTRO_ENABLED, enabled)

    suspend fun resetDefaults() {
        context.kairoDataStore.edit { it.clear() }
    }

    private suspend fun <T> editKey(key: Preferences.Key<T>, value: T) {
        context.kairoDataStore.edit { it[key] = value }
    }

    private inline fun <reified T : Enum<T>> safeEnum(raw: String?, default: T): T =
        enumValues<T>().firstOrNull { it.name == raw } ?: default
}
