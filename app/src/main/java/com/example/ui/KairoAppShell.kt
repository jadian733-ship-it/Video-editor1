package com.example.ui

import android.app.Activity
import android.content.pm.ActivityInfo
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.KairoAppContainer
import com.example.core.model.AspectRatioPreset
import com.example.core.model.EffectNode
import com.example.core.model.KairoRoute
import com.example.core.model.OrientationPolicy
import com.example.core.model.StudioWorkspace
import com.example.ui.components.CommandPaletteDialog
import com.example.ui.components.PaletteCommand
import com.example.ui.screens.AmvStudioScreen
import com.example.ui.screens.CommunityScreen
import com.example.ui.screens.DiscoverScreen
import com.example.ui.screens.EffectsCatalogScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.PluginsScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StudioScreen
import com.example.ui.screens.TeamsScreen
import com.example.ui.screens.TemplatesScreen
import com.example.ui.screens.WhatsNewScreen
import com.example.ui.viewmodel.CloudEcosystemViewModel
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.StudioViewModel

private data class PrimaryNavItem(
    val label: String,
    val icon: ImageVector,
    val route: KairoRoute,
    val tag: String,
)

@Composable
fun KairoAppShell(
    container: KairoAppContainer,
    mainViewModel: MainViewModel,
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val preferences by mainViewModel.preferences.collectAsStateWithLifecycle()
    val projects by mainViewModel.projects.collectAsStateWithLifecycle()
    val exportJobs by mainViewModel.exportJobs.collectAsStateWithLifecycle()
    val presets by mainViewModel.presets.collectAsStateWithLifecycle()
    val installedPlugins by mainViewModel.installedPlugins.collectAsStateWithLifecycle()
    val capabilities by mainViewModel.capabilities.collectAsStateWithLifecycle()
    val updaterState by mainViewModel.updaterState.collectAsStateWithLifecycle()
    val auditLogs by mainViewModel.auditLogs.collectAsStateWithLifecycle()
    val authUser by mainViewModel.authUser.collectAsStateWithLifecycle()
    val bannerMessage by mainViewModel.bannerMessage.collectAsStateWithLifecycle()

    // Enforce user OrientationPolicy preference
    LaunchedEffect(preferences.orientationPolicy) {
        val activity = context as? Activity ?: return@LaunchedEffect
        activity.requestedOrientation = when (preferences.orientationPolicy) {
            OrientationPolicy.AUTO -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            OrientationPolicy.PORTRAIT -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
            OrientationPolicy.LANDSCAPE -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        }
    }

    LaunchedEffect(bannerMessage) {
        val msg = bannerMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        mainViewModel.clearBanner()
    }

    var hasAutoCheckedUpdates by remember { mutableStateOf(false) }
    LaunchedEffect(preferences.autoCheckUpdates, preferences.githubRepoOwner, preferences.githubRepoName) {
        if (!hasAutoCheckedUpdates &&
            preferences.autoCheckUpdates &&
            preferences.githubRepoOwner.isNotBlank() &&
            preferences.githubRepoName.isNotBlank()
        ) {
            hasAutoCheckedUpdates = true
            mainViewModel.checkUpdates()
        }
    }

    // Scope CloudEcosystemViewModel strictly to authenticated user lifecycle
    val cloudVm: CloudEcosystemViewModel? = authUser?.let { user ->
        key(user.uid) {
            viewModel<CloudEcosystemViewModel>(
                key = "cloud_${user.uid}",
                factory = viewModelFactory {
                    initializer { CloudEcosystemViewModel(container, user.uid) }
                },
            )
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val isInEditorRoute = currentDestination?.hasRoute<KairoRoute.Studio>() == true ||
        currentDestination?.hasRoute<KairoRoute.AmvStudio>() == true

    var showCommandPalette by remember { mutableStateOf(false) }
    var studioPaletteCommands by remember { mutableStateOf<List<PaletteCommand>>(emptyList()) }

    val primaryTabs = remember {
        listOf(
            PrimaryNavItem("Home", Icons.Rounded.Home, KairoRoute.Home, "nav_home"),
            PrimaryNavItem("AMV", Icons.Rounded.Bolt, KairoRoute.AmvStudio, "nav_amv"),
            PrimaryNavItem("Templates", Icons.Rounded.Layers, KairoRoute.Templates, "nav_templates"),
            PrimaryNavItem("Community", Icons.Rounded.Public, KairoRoute.Community, "nav_community"),
            PrimaryNavItem("Settings", Icons.Rounded.Settings, KairoRoute.Settings(), "nav_settings"),
        )
    }

    val signInCallback: (onDone: () -> Unit, onErr: (String) -> Unit) -> Unit = remember(mainViewModel, context) {
        { onDone, onErr ->
            mainViewModel.signInWithGoogle(context) { err ->
                onDone()
                onErr(err)
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp
        val isExpandedStudio = maxWidth >= 720.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (!useNavRail && !isInEditorRoute) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surface,
                    ) {
                        primaryTabs.forEach { item ->
                            val selected = when (item.route) {
                                KairoRoute.Home -> currentDestination?.hasRoute<KairoRoute.Home>() == true
                                KairoRoute.AmvStudio -> currentDestination?.hasRoute<KairoRoute.AmvStudio>() == true
                                KairoRoute.Templates -> currentDestination?.hasRoute<KairoRoute.Templates>() == true
                                KairoRoute.Community -> currentDestination?.hasRoute<KairoRoute.Community>() == true
                                is KairoRoute.Settings -> currentDestination?.hasRoute<KairoRoute.Settings>() == true
                                else -> false
                            }
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(item.route) {
                                        launchSingleTop = true
                                    }
                                },
                                icon = { Icon(item.icon, contentDescription = item.label) },
                                label = { Text(item.label) },
                                modifier = Modifier.testTag(item.tag),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .windowInsetsPadding(WindowInsets.statusBars),
            ) {
                if (useNavRail && !isInEditorRoute) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight(),
                    ) {
                        primaryTabs.forEach { item ->
                            val selected = when (item.route) {
                                KairoRoute.Home -> currentDestination?.hasRoute<KairoRoute.Home>() == true
                                KairoRoute.AmvStudio -> currentDestination?.hasRoute<KairoRoute.AmvStudio>() == true
                                KairoRoute.Templates -> currentDestination?.hasRoute<KairoRoute.Templates>() == true
                                KairoRoute.Community -> currentDestination?.hasRoute<KairoRoute.Community>() == true
                                is KairoRoute.Settings -> currentDestination?.hasRoute<KairoRoute.Settings>() == true
                                else -> false
                            }
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navController.navigate(item.route) { launchSingleTop = true } },
                                icon = { Icon(item.icon, contentDescription = item.label) },
                                label = { Text(item.label) },
                                modifier = Modifier.testTag("${item.tag}_rail"),
                            )
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    // Secondary Hub Strip on non-editor screens for 1-tap access to Effects, Discover, Teams, Plugins, Alerts, Profile
                    if (!isInEditorRoute) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surface)
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            HubChip(
                                label = "Effects",
                                icon = Icons.Rounded.Tune,
                                selected = currentDestination?.hasRoute<KairoRoute.Effects>() == true,
                                tag = "hub_effects",
                                onClick = { navController.navigate(KairoRoute.Effects) { launchSingleTop = true } },
                            )
                            HubChip(
                                label = "Discover",
                                icon = Icons.Rounded.Explore,
                                selected = currentDestination?.hasRoute<KairoRoute.Discover>() == true,
                                tag = "hub_discover",
                                onClick = { navController.navigate(KairoRoute.Discover) { launchSingleTop = true } },
                            )
                            HubChip(
                                label = "Teams",
                                icon = Icons.Rounded.Groups,
                                selected = currentDestination?.hasRoute<KairoRoute.Teams>() == true,
                                tag = "hub_teams",
                                onClick = { navController.navigate(KairoRoute.Teams) { launchSingleTop = true } },
                            )
                            HubChip(
                                label = "Plugins",
                                icon = Icons.Rounded.Extension,
                                selected = currentDestination?.hasRoute<KairoRoute.Plugins>() == true,
                                tag = "hub_plugins",
                                onClick = { navController.navigate(KairoRoute.Plugins) { launchSingleTop = true } },
                            )
                            HubChip(
                                label = "Alerts",
                                icon = Icons.Rounded.Notifications,
                                selected = currentDestination?.hasRoute<KairoRoute.Notifications>() == true,
                                tag = "hub_notifications",
                                onClick = { navController.navigate(KairoRoute.Notifications) { launchSingleTop = true } },
                            )
                            HubChip(
                                label = if (authUser != null) "Profile" else "Sign In",
                                icon = Icons.Rounded.Person,
                                selected = currentDestination?.hasRoute<KairoRoute.Profile>() == true,
                                tag = "hub_profile",
                                onClick = { navController.navigate(KairoRoute.Profile) { launchSingleTop = true } },
                            )
                            IconButton(
                                onClick = { showCommandPalette = true },
                                modifier = Modifier.minimumInteractiveComponentSize().testTag("top_command_palette_button"),
                            ) {
                                Icon(Icons.Rounded.Terminal, contentDescription = "Open Command Palette", tint = MaterialTheme.colorScheme.secondary)
                            }
                        }
                    }

                    NavHost(
                        navController = navController,
                        startDestination = KairoRoute.Home,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                    ) {
                        composable<KairoRoute.Home> {
                            HomeScreen(
                                projects = projects,
                                exportJobs = exportJobs,
                                capabilities = capabilities,
                                lastViewedReleaseTag = preferences.lastViewedReleaseTag,
                                whatsNewLatest = mainViewModel.whatsNewCatalog.firstOrNull(),
                                onCreateProject = { title, ratio, fps, isAmv ->
                                    mainViewModel.createNewProject(title, ratio, fps, isAmv) { id ->
                                        navController.navigate(KairoRoute.Studio(projectId = id, amvMode = isAmv))
                                    }
                                },
                                onOpenProject = { projectId, amvMode ->
                                    navController.navigate(KairoRoute.Studio(projectId = projectId, amvMode = amvMode))
                                },
                                onDeleteProject = mainViewModel::deleteProject,
                                onDuplicateProject = mainViewModel::duplicateProject,
                                onRenameProject = mainViewModel::renameProjectOnHome,
                                onMoveProjectFolder = mainViewModel::setProjectFolder,
                                onClearCompletedExports = mainViewModel::clearCompletedExports,
                                onOpenTemplates = { navController.navigate(KairoRoute.Templates) },
                                onOpenWhatsNew = { navController.navigate(KairoRoute.WhatsNew) },
                                onOpenCommandPalette = { showCommandPalette = true },
                                onCancelExport = mainViewModel::cancelExportJob,
                            )
                        }

                        composable<KairoRoute.Studio> { backStack ->
                            val args = backStack.toRoute<KairoRoute.Studio>()
                            val initialWs = runCatching { StudioWorkspace.valueOf(args.workspace) }.getOrDefault(StudioWorkspace.EDIT)
                            val studioVm: StudioViewModel = viewModel(
                                key = "studio_${args.projectId}_${args.amvMode}",
                                factory = viewModelFactory {
                                    initializer { StudioViewModel(container, args.projectId, initialWs, args.amvMode) }
                                },
                            )
                            StudioScreen(
                                viewModel = studioVm,
                                presets = presets,
                                exportJobs = exportJobs,
                                capabilities = capabilities,
                                densityMode = preferences.workspaceDensity,
                                isExpandedWidth = isExpandedStudio,
                                onRelinkAsset = mainViewModel::relinkMediaAsset,
                                onCancelExport = mainViewModel::cancelExportJob,
                                onOpenCommandPalette = { showCommandPalette = true },
                                onRegisterPaletteCommands = { studioPaletteCommands = it },
                                onNavigateBack = { navController.popBackStack() },
                                onStatusToast = mainViewModel::postBanner,
                            )
                        }

                        composable<KairoRoute.AmvStudio> {
                            val latestAmvId = projects.firstOrNull { it.isAmvProject }?.id ?: ""
                            val studioVm: StudioViewModel = viewModel(
                                key = "amv_$latestAmvId",
                                factory = viewModelFactory {
                                    initializer { StudioViewModel(container, latestAmvId, StudioWorkspace.AUDIO, true) }
                                },
                            )
                            AmvStudioScreen(
                                viewModel = studioVm,
                                presets = presets,
                                exportJobs = exportJobs,
                                capabilities = capabilities,
                                densityMode = preferences.workspaceDensity,
                                onRelinkAsset = mainViewModel::relinkMediaAsset,
                                onCancelExport = mainViewModel::cancelExportJob,
                                onOpenCommandPalette = { showCommandPalette = true },
                                onRegisterPaletteCommands = { studioPaletteCommands = it },
                                onNavigateBack = { navController.popBackStack() },
                                onStatusToast = mainViewModel::postBanner,
                            )
                        }

                        composable<KairoRoute.Effects> {
                            EffectsCatalogScreen(
                                presets = presets,
                                onTogglePresetFavorite = mainViewModel::togglePresetFavorite,
                                onCreateProjectWithEffect = { fx ->
                                    mainViewModel.createNewProject("${fx.displayName} Test", AspectRatioPreset.RATIO_16_9, 30, false) { id ->
                                        navController.navigate(
                                            KairoRoute.Studio(projectId = id, workspace = StudioWorkspace.EFFECTS.name, amvMode = false)
                                        )
                                    }
                                },
                            )
                        }

                        composable<KairoRoute.Templates> {
                            TemplatesScreen(
                                localProjects = projects,
                                cloudVm = cloudVm,
                                onSignInClick = signInCallback,
                                onImportLocalTemplate = { title, payload ->
                                    mainViewModel.importTemplateIntoLocalProject(title, payload) { id ->
                                        navController.navigate(KairoRoute.Studio(projectId = id))
                                    }
                                },
                                onOpenedProject = { id -> navController.navigate(KairoRoute.Studio(projectId = id)) },
                                onStatusToast = mainViewModel::postBanner,
                            )
                        }

                        composable<KairoRoute.Discover> {
                            DiscoverScreen(
                                projects = projects,
                                presets = presets,
                                onOpenProject = { id -> navController.navigate(KairoRoute.Studio(projectId = id)) },
                                onOpenTemplates = { navController.navigate(KairoRoute.Templates) },
                                onOpenCommunity = { navController.navigate(KairoRoute.Community) },
                                onOpenPlugins = { navController.navigate(KairoRoute.Plugins) },
                                onOpenEffects = { navController.navigate(KairoRoute.Effects) },
                            )
                        }

                        composable<KairoRoute.Community> {
                            CommunityScreen(
                                cloudVm = cloudVm,
                                onSignInClick = signInCallback,
                                onStatusToast = mainViewModel::postBanner,
                            )
                        }

                        composable<KairoRoute.Teams> {
                            TeamsScreen(
                                currentUid = authUser?.uid,
                                localProjects = projects,
                                cloudVm = cloudVm,
                                onSignInClick = signInCallback,
                                onStatusToast = mainViewModel::postBanner,
                            )
                        }

                        composable<KairoRoute.Plugins> {
                            PluginsScreen(
                                installedPlugins = installedPlugins,
                                builtInPlugins = mainViewModel.builtInPlugins,
                                sdkDocs = mainViewModel.sdkDocs,
                                killSwitchActive = preferences.pluginKillSwitchActive,
                                cloudVm = cloudVm,
                                onValidateManifest = mainViewModel::validatePluginManifest,
                                onInstallPlugin = { mainViewModel.installPlugin(it) },
                                onTogglePlugin = mainViewModel::togglePluginEnabled,
                                onUninstallPlugin = mainViewModel::uninstallPlugin,
                                onToggleKillSwitch = mainViewModel::setGlobalPluginKillSwitch,
                                onSignInClick = signInCallback,
                            )
                        }

                        composable<KairoRoute.Notifications> {
                            NotificationsScreen(cloudVm = cloudVm, onSignInClick = signInCallback)
                        }

                        composable<KairoRoute.Profile> {
                            ProfileScreen(
                                currentUid = authUser?.uid,
                                currentEmail = authUser?.email,
                                localProjects = projects,
                                cloudVm = cloudVm,
                                onSignInClick = signInCallback,
                                onSignOutClick = { mainViewModel.signOut(context) },
                                onDeleteAccountClick = { mainViewModel.deleteAccount(context) },
                                onRestoreCloudBackup = { title, json ->
                                    mainViewModel.importTemplateIntoLocalProject(title, json) { id ->
                                        navController.navigate(KairoRoute.Studio(projectId = id))
                                    }
                                },
                                onStatusToast = mainViewModel::postBanner,
                            )
                        }

                        composable<KairoRoute.Settings> {
                            SettingsScreen(
                                preferences = preferences,
                                capabilities = capabilities,
                                updaterState = updaterState,
                                auditLogs = auditLogs,
                                onSetThemeMode = mainViewModel::setThemeMode,
                                onSetOrientationPolicy = mainViewModel::setOrientationPolicy,
                                onSetWorkspaceDensity = mainViewModel::setWorkspaceDensity,
                                onSetPreviewQuality = mainViewModel::setPreviewQuality,
                                onSetBatteryAware = mainViewModel::setBatteryAware,
                                onSetHaptics = mainViewModel::setHaptics,
                                onSetAutosave = mainViewModel::setAutosaveInterval,
                                onSetDefaultResolution = mainViewModel::setDefaultResolution,
                                onSetDefaultFps = mainViewModel::setDefaultFps,
                                onSetDefaultBitrate = mainViewModel::setDefaultBitrate,
                                onSetDefaultCodec = mainViewModel::setDefaultCodec,
                                onSetGitHubRepo = mainViewModel::setGitHubRepo,
                                onSetGitHubRepoInput = mainViewModel::setGitHubRepoFromInput,
                                onSetUpdateChannel = mainViewModel::setUpdateChannel,
                                onSetAutoCheckUpdates = mainViewModel::setAutoCheckUpdates,
                                onCheckUpdates = mainViewModel::checkUpdates,
                                onDownloadRelease = mainViewModel::downloadReleaseApk,
                                onCancelReleaseDownload = mainViewModel::cancelReleaseDownload,
                                onInstallVerifiedApk = mainViewModel::launchVerifiedUpdateInstaller,
                                onSetTelemetryOptIn = mainViewModel::setTelemetryOptIn,
                                onSetLocalOnlyLock = mainViewModel::setLocalOnlyLock,
                                onSetNotifyExport = mainViewModel::setNotifyExport,
                                onSetNotifyCommunity = mainViewModel::setNotifyCommunity,
                                onSetNotifyTeam = mainViewModel::setNotifyTeam,
                                onResetDefaults = mainViewModel::resetSettingsDefaults,
                                onGenerateDiagnostics = mainViewModel::generateSanitizedDiagnosticsReport,
                            )
                        }

                        composable<KairoRoute.WhatsNew> {
                            WhatsNewScreen(
                                entries = mainViewModel.whatsNewCatalog,
                                lastViewedTag = preferences.lastViewedReleaseTag,
                                onMarkViewed = mainViewModel::markWhatsNewViewed,
                                onTryFeature = { key ->
                                    when (key) {
                                        "AMV_STUDIO" -> navController.navigate(KairoRoute.AmvStudio)
                                        else -> mainViewModel.createNewProject("Quick Cut", AspectRatioPreset.RATIO_16_9, 30, false) { id ->
                                            navController.navigate(KairoRoute.Studio(projectId = id))
                                        }
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCommandPalette) {
        val globalCommands = remember(projects) {
            listOf(
                PaletteCommand("new_cut", "Create New Studio Cut", "Project", "Ctrl+N") {
                    mainViewModel.createNewProject("Palette Cut", AspectRatioPreset.RATIO_16_9, 30, false) { id ->
                        navController.navigate(KairoRoute.Studio(projectId = id))
                    }
                },
                PaletteCommand("new_amv", "Open AMV Beat Workstation", "AMV", "Alt+A") {
                    navController.navigate(KairoRoute.AmvStudio)
                },
                PaletteCommand("effects", "Browse OpenGL ES Shaders", "Effects", "Alt+E") {
                    navController.navigate(KairoRoute.Effects)
                },
                PaletteCommand("templates", "Open Template Marketplace", "Cloud", "Alt+T") {
                    navController.navigate(KairoRoute.Templates)
                },
                PaletteCommand("community", "Open Community Showcase", "Cloud", "Alt+C") {
                    navController.navigate(KairoRoute.Community)
                },
                PaletteCommand("teams", "Open Collaboration Teams", "Teams", "Alt+W") {
                    navController.navigate(KairoRoute.Teams)
                },
                PaletteCommand("plugins", "Open Sandboxed Plugin Hub", "Plugins", "Alt+P") {
                    navController.navigate(KairoRoute.Plugins)
                },
                PaletteCommand("settings", "Open Engine Settings & Updater", "System", "Ctrl+,") {
                    navController.navigate(KairoRoute.Settings())
                },
            )
        }
        val combinedCommands = remember(isInEditorRoute, studioPaletteCommands, globalCommands) {
            if (isInEditorRoute) studioPaletteCommands + globalCommands else globalCommands
        }
        CommandPaletteDialog(commands = combinedCommands, onDismiss = { showCommandPalette = false })
    }
}

@Composable
private fun HubChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        leadingIcon = { Icon(icon, contentDescription = null) },
        modifier = Modifier.testTag(tag),
    )
}
