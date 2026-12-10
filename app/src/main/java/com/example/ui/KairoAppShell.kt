package com.example.ui

import android.app.Activity
import android.content.pm.ActivityInfo
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ContentCut
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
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
import com.example.core.model.KairoRoute
import com.example.core.model.OrientationPolicy
import com.example.core.model.StudioWorkspace
import com.example.core.model.ThemeMode
import com.example.ui.components.CommandPaletteDialog
import com.example.ui.components.PaletteCommand
import com.example.ui.screens.AmvStudioScreen
import com.example.ui.screens.CapCutHomeScreen
import com.example.ui.screens.CommunityScreen
import com.example.ui.screens.DiscoverScreen
import com.example.ui.screens.EffectsCatalogScreen
import com.example.ui.screens.KairoLabScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.MeHubScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.PluginsScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StudioScreen
import com.example.ui.screens.TeamsScreen
import com.example.ui.screens.TemplatesScreen
import com.example.ui.screens.WhatsNewScreen
import com.example.ui.theme.KairoTheme
import com.example.ui.theme.LocalKairoColors
import com.example.ui.viewmodel.CloudEcosystemViewModel
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.StudioViewModel

private data class PrimaryNavItem(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val route: KairoRoute,
    val tag: String,
)

@Composable
fun KairoAppShell(
    container: KairoAppContainer,
    mainViewModel: MainViewModel,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val preferences by mainViewModel.preferences.collectAsStateWithLifecycle()
    val projects by mainViewModel.projects.collectAsStateWithLifecycle()
    val allAssets by mainViewModel.allAssets.collectAsStateWithLifecycle()
    val exportJobs by mainViewModel.exportJobs.collectAsStateWithLifecycle()
    val presets by mainViewModel.presets.collectAsStateWithLifecycle()
    val installedPlugins by mainViewModel.installedPlugins.collectAsStateWithLifecycle()
    val capabilities by mainViewModel.capabilities.collectAsStateWithLifecycle()
    val updaterState by mainViewModel.updaterState.collectAsStateWithLifecycle()
    val auditLogs by mainViewModel.auditLogs.collectAsStateWithLifecycle()
    val authUser by mainViewModel.authUser.collectAsStateWithLifecycle()
    val bannerMessage by mainViewModel.bannerMessage.collectAsStateWithLifecycle()

    LaunchedEffect(preferences.orientationPolicy) {
        val activity = context as? Activity ?: return@LaunchedEffect
        runCatching {
            activity.requestedOrientation = when (preferences.orientationPolicy) {
                OrientationPolicy.AUTO -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                OrientationPolicy.PORTRAIT -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
                OrientationPolicy.LANDSCAPE -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            }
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
    val isHomeRoute = currentDestination?.hasRoute<KairoRoute.Home>() == true
    val isTopHubRoute = currentDestination?.hasRoute<KairoRoute.Home>() == true ||
        currentDestination?.hasRoute<KairoRoute.Templates>() == true ||
        currentDestination?.hasRoute<KairoRoute.KairoLab>() == true ||
        currentDestination?.hasRoute<KairoRoute.Library>() == true ||
        currentDestination?.hasRoute<KairoRoute.Me>() == true
    val hubDarkMode = preferences.themeMode == ThemeMode.DARK_GRAPHITE

    // Keep system status bar & navigation bar icons readable across CapCut Light Home & Dark Studio
    if (!view.isInEditMode) {
        val lightStatusBar = !isInEditorRoute && !isHomeRoute && !hubDarkMode
        val lightNavBar = !isInEditorRoute && !hubDarkMode
        SideEffect {
            runCatching {
                val window = (context as? Activity)?.window ?: return@SideEffect
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = lightStatusBar
                controller.isAppearanceLightNavigationBars = lightNavBar
            }
        }
    }

    var showCommandPalette by remember { mutableStateOf(false) }
    var studioPaletteCommands by remember { mutableStateOf<List<PaletteCommand>>(emptyList()) }

    val primaryTabs = remember {
        listOf(
            PrimaryNavItem("Edit", Icons.Rounded.ContentCut, Icons.Outlined.ContentCut, KairoRoute.Home, "nav_home"),
            PrimaryNavItem("Templates", Icons.Rounded.Layers, Icons.Outlined.Layers, KairoRoute.Templates, "nav_templates"),
            PrimaryNavItem("Kairo Lab", Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome, KairoRoute.KairoLab, "nav_kairo_lab"),
            PrimaryNavItem("Library", Icons.Rounded.Folder, Icons.Outlined.Folder, KairoRoute.Library, "nav_library"),
            PrimaryNavItem("Me", Icons.Rounded.Person, Icons.Outlined.PersonOutline, KairoRoute.Me, "nav_me"),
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
        val kairoColors = LocalKairoColors.current

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (!useNavRail && isTopHubRoute) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)) {
                            HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(58.dp),
                                horizontalArrangement = Arrangement.SpaceAround,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                primaryTabs.forEach { item ->
                                    val selected = when (item.route) {
                                        KairoRoute.Home -> currentDestination?.hasRoute<KairoRoute.Home>() == true
                                        KairoRoute.Templates -> currentDestination?.hasRoute<KairoRoute.Templates>() == true
                                        KairoRoute.KairoLab -> currentDestination?.hasRoute<KairoRoute.KairoLab>() == true
                                        KairoRoute.Library -> currentDestination?.hasRoute<KairoRoute.Library>() == true
                                        KairoRoute.Me -> currentDestination?.hasRoute<KairoRoute.Me>() == true
                                        else -> false
                                    }
                                    val tint = if (selected) {
                                        MaterialTheme.colorScheme.onBackground
                                    } else {
                                        kairoColors.navInactive
                                    }
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .clickable(
                                                interactionSource = remember { MutableInteractionSource() },
                                                indication = null,
                                            ) {
                                                navController.navigate(item.route) {
                                                    popUpTo(KairoRoute.Home) { saveState = true }
                                                    launchSingleTop = true
                                                    restoreState = true
                                                }
                                            }
                                            .testTag(item.tag),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center,
                                    ) {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = item.label,
                                            tint = tint,
                                            modifier = Modifier.size(22.dp),
                                        )
                                        Text(
                                            text = item.label,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 10.sp,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            ),
                                            color = tint,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .then(
                        if (!isHomeRoute && !isInEditorRoute) {
                            Modifier.windowInsetsPadding(WindowInsets.statusBars)
                        } else {
                            Modifier
                        },
                    ),
            ) {
                if (useNavRail && isTopHubRoute) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight(),
                    ) {
                        primaryTabs.forEach { item ->
                            val selected = when (item.route) {
                                KairoRoute.Home -> currentDestination?.hasRoute<KairoRoute.Home>() == true
                                KairoRoute.Templates -> currentDestination?.hasRoute<KairoRoute.Templates>() == true
                                KairoRoute.KairoLab -> currentDestination?.hasRoute<KairoRoute.KairoLab>() == true
                                KairoRoute.Library -> currentDestination?.hasRoute<KairoRoute.Library>() == true
                                KairoRoute.Me -> currentDestination?.hasRoute<KairoRoute.Me>() == true
                                else -> false
                            }
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(item.route) {
                                        popUpTo(KairoRoute.Home) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = { Icon(if (selected) item.selectedIcon else item.unselectedIcon, contentDescription = item.label) },
                                label = { Text(item.label) },
                                modifier = Modifier.testTag("${item.tag}_rail"),
                            )
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    // Clean Sub-Page Back Header when pushed from Kairo Lab / Library / Me
                    val subPageTitle = when {
                        currentDestination?.hasRoute<KairoRoute.Effects>() == true -> "OpenGL ES Shaders"
                        currentDestination?.hasRoute<KairoRoute.Discover>() == true -> "Discover Kairo"
                        currentDestination?.hasRoute<KairoRoute.Community>() == true -> "Community Showcase"
                        currentDestination?.hasRoute<KairoRoute.Teams>() == true -> "Creator Teams"
                        currentDestination?.hasRoute<KairoRoute.Plugins>() == true -> "Plugin Hub"
                        currentDestination?.hasRoute<KairoRoute.Notifications>() == true -> "Alerts"
                        currentDestination?.hasRoute<KairoRoute.Profile>() == true -> "Profile & Cloud Space"
                        currentDestination?.hasRoute<KairoRoute.Settings>() == true -> "Settings & Updater"
                        currentDestination?.hasRoute<KairoRoute.WhatsNew>() == true -> "What's New"
                        else -> null
                    }
                    if (subPageTitle != null) {
                        Surface(color = MaterialTheme.colorScheme.surface) {
                            Column {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 4.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = { navController.popBackStack() },
                                            modifier = Modifier.minimumInteractiveComponentSize(),
                                        ) {
                                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                                        }
                                        Text(
                                            text = subPageTitle,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    }
                                    IconButton(
                                        onClick = { showCommandPalette = true },
                                        modifier = Modifier.minimumInteractiveComponentSize().testTag("top_command_palette_button"),
                                    ) {
                                        Icon(Icons.Rounded.Search, contentDescription = "Search tools")
                                    }
                                }
                                HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
                            }
                        }
                    }

                    NavHost(
                        navController = navController,
                        startDestination = KairoRoute.Home,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                    ) {
                        composable<KairoRoute.Home> {
                            CapCutHomeScreen(
                                projects = projects,
                                assets = allAssets,
                                exportJobs = exportJobs,
                                whatsNewLatest = mainViewModel.whatsNewCatalog.firstOrNull(),
                                lastViewedReleaseTag = preferences.lastViewedReleaseTag,
                                densityMode = preferences.workspaceDensity,
                                onSetDensityMode = mainViewModel::setWorkspaceDensity,
                                onCreateProject = { title, ratio, fps, isAmv, ws ->
                                    mainViewModel.createNewProject(title, ratio, fps, isAmv) { id ->
                                        navController.navigate(
                                            KairoRoute.Studio(projectId = id, workspace = ws.name, amvMode = isAmv),
                                        )
                                    }
                                },
                                onCreateProjectWithMedia = { title, uris, ratio, fps, isAmv, ws ->
                                    mainViewModel.createProjectWithMedia(title, uris, ratio, fps, isAmv) { id ->
                                        navController.navigate(
                                            KairoRoute.Studio(projectId = id, workspace = ws.name, amvMode = isAmv),
                                        )
                                    }
                                },
                                onCreateProjectFromSelection = { title, res, ratio, fps, isAmv, ws ->
                                    mainViewModel.createProjectFromCustomPicker(
                                        title = title,
                                        uris = res.uris,
                                        existingAssets = res.existingAssets,
                                        sfxPresets = res.sfxPresets,
                                        ratio = ratio,
                                        fps = fps,
                                        isAmv = isAmv,
                                    ) { id ->
                                        navController.navigate(
                                            KairoRoute.Studio(projectId = id, workspace = ws.name, amvMode = isAmv),
                                        )
                                    }
                                },
                                onOpenProject = { projectId, amvMode, ws ->
                                    navController.navigate(
                                        KairoRoute.Studio(projectId = projectId, workspace = ws.name, amvMode = amvMode),
                                    )
                                },
                                onDeleteProject = mainViewModel::deleteProject,
                                onDuplicateProject = mainViewModel::duplicateProject,
                                onRenameProject = mainViewModel::renameProjectOnHome,
                                onOpenKairoLab = { navController.navigate(KairoRoute.KairoLab) { launchSingleTop = true } },
                                onOpenTemplates = { navController.navigate(KairoRoute.Templates) { launchSingleTop = true } },
                                onOpenLibrary = { navController.navigate(KairoRoute.Library) { launchSingleTop = true } },
                                onOpenEffects = { navController.navigate(KairoRoute.Effects) { launchSingleTop = true } },
                                onOpenSettings = { navController.navigate(KairoRoute.Settings()) { launchSingleTop = true } },
                                onOpenCommandPalette = { showCommandPalette = true },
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

                        composable<KairoRoute.KairoLab> {
                            KairoLabScreen(
                                presets = presets,
                                onOpenAiDirector = {
                                    val targetId = projects.firstOrNull()?.id
                                    if (targetId != null) {
                                        navController.navigate(
                                            KairoRoute.Studio(
                                                projectId = targetId,
                                                workspace = StudioWorkspace.EDIT.name,
                                                amvMode = true,
                                                openAiDirector = true,
                                            ),
                                        )
                                    } else {
                                        mainViewModel.createNewProject("AI Viral Cut", AspectRatioPreset.RATIO_9_16, 60, true) { id ->
                                            navController.navigate(
                                                KairoRoute.Studio(
                                                    projectId = id,
                                                    workspace = StudioWorkspace.EDIT.name,
                                                    amvMode = true,
                                                    openAiDirector = true,
                                                ),
                                            )
                                        }
                                    }
                                },
                                onOpenAmvStudio = { navController.navigate(KairoRoute.AmvStudio) },
                                onOpenEffectsCatalog = { navController.navigate(KairoRoute.Effects) },
                                onOpenStudioWithEffect = { fx ->
                                    mainViewModel.createNewProject("${fx.displayName} Lab", AspectRatioPreset.RATIO_9_16, 30, false) { id ->
                                        navController.navigate(
                                            KairoRoute.Studio(projectId = id, workspace = StudioWorkspace.EFFECTS.name, amvMode = false),
                                        )
                                    }
                                },
                                onOpenStudioWorkspace = { ws ->
                                    val targetId = projects.firstOrNull()?.id
                                    if (targetId != null) {
                                        navController.navigate(KairoRoute.Studio(projectId = targetId, workspace = ws.name))
                                    } else {
                                        mainViewModel.createNewProject("Kairo Lab Cut", AspectRatioPreset.RATIO_9_16, 30, false) { id ->
                                            navController.navigate(KairoRoute.Studio(projectId = id, workspace = ws.name))
                                        }
                                    }
                                },
                            )
                        }

                        composable<KairoRoute.Library> {
                            LibraryScreen(
                                projects = projects,
                                exportJobs = exportJobs,
                                capabilities = capabilities,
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
                                onCancelExport = mainViewModel::cancelExportJob,
                                onClearCompletedExports = mainViewModel::clearCompletedExports,
                                onOpenTeams = { navController.navigate(KairoRoute.Teams) },
                            )
                        }

                        composable<KairoRoute.Me> {
                            MeHubScreen(
                                displayName = authUser?.displayName,
                                email = authUser?.email,
                                projectCount = projects.size,
                                pluginCount = installedPlugins.size,
                                updaterState = updaterState,
                                onOpenProfile = { navController.navigate(KairoRoute.Profile) },
                                onOpenCommunity = { navController.navigate(KairoRoute.Community) },
                                onOpenTeams = { navController.navigate(KairoRoute.Teams) },
                                onOpenPlugins = { navController.navigate(KairoRoute.Plugins) },
                                onOpenNotifications = { navController.navigate(KairoRoute.Notifications) },
                                onOpenWhatsNew = { navController.navigate(KairoRoute.WhatsNew) },
                                onOpenSettings = { navController.navigate(KairoRoute.Settings()) },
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
                            // Editor always uses CapCut Obsidian Dark theme
                            KairoTheme(darkTheme = true) {
                                StudioScreen(
                                    viewModel = studioVm,
                                    allAssets = allAssets,
                                    presets = presets,
                                    exportJobs = exportJobs,
                                    capabilities = capabilities,
                                    densityMode = preferences.workspaceDensity,
                                    onSetDensityMode = mainViewModel::setWorkspaceDensity,
                                    isExpandedWidth = isExpandedStudio,
                                    onRelinkAsset = mainViewModel::relinkMediaAsset,
                                    onCancelExport = mainViewModel::cancelExportJob,
                                    onOpenCommandPalette = { showCommandPalette = true },
                                    onRegisterPaletteCommands = { studioPaletteCommands = it },
                                    initialOpenAiDirector = args.openAiDirector,
                                    initialViralEffectId = args.initialViralEffectId,
                                    onNavigateBack = { navController.popBackStack() },
                                    onStatusToast = mainViewModel::postBanner,
                                )
                            }
                        }

                        composable<KairoRoute.AmvStudio> {
                            val latestAmvId = projects.firstOrNull { it.isAmvProject }?.id ?: ""
                            val studioVm: StudioViewModel = viewModel(
                                key = "amv_$latestAmvId",
                                factory = viewModelFactory {
                                    initializer { StudioViewModel(container, latestAmvId, StudioWorkspace.AUDIO, true) }
                                },
                            )
                            KairoTheme(darkTheme = true) {
                                AmvStudioScreen(
                                    viewModel = studioVm,
                                    allAssets = allAssets,
                                    presets = presets,
                                    exportJobs = exportJobs,
                                    capabilities = capabilities,
                                    densityMode = preferences.workspaceDensity,
                                    onSetDensityMode = mainViewModel::setWorkspaceDensity,
                                    onRelinkAsset = mainViewModel::relinkMediaAsset,
                                    onCancelExport = mainViewModel::cancelExportJob,
                                    onOpenCommandPalette = { showCommandPalette = true },
                                    onRegisterPaletteCommands = { studioPaletteCommands = it },
                                    onNavigateBack = { navController.popBackStack() },
                                    onStatusToast = mainViewModel::postBanner,
                                )
                            }
                        }

                        composable<KairoRoute.Effects> {
                            KairoTheme(darkTheme = true) {
                                EffectsCatalogScreen(
                                    presets = presets,
                                    onTogglePresetFavorite = mainViewModel::togglePresetFavorite,
                                    onCreateProjectWithEffect = { fx ->
                                        mainViewModel.createNewProject("${fx.displayName} Test", AspectRatioPreset.RATIO_9_16, 30, false) { id ->
                                            navController.navigate(
                                                KairoRoute.Studio(projectId = id, workspace = StudioWorkspace.EFFECTS.name, amvMode = false),
                                            )
                                        }
                                    },
                                    onCreateProjectWithViralEffect = { viralFx ->
                                        mainViewModel.createNewProject(viralFx.name, AspectRatioPreset.RATIO_9_16, 60, false) { id ->
                                            navController.navigate(
                                                KairoRoute.Studio(
                                                    projectId = id,
                                                    workspace = StudioWorkspace.EFFECTS.name,
                                                    amvMode = false,
                                                    initialViralEffectId = viralFx.id,
                                                ),
                                            )
                                        }
                                    },
                                )
                            }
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
                                        else -> mainViewModel.createNewProject("Quick Cut", AspectRatioPreset.RATIO_9_16, 30, false) { id ->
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
                    mainViewModel.createNewProject("Kairo Cut", AspectRatioPreset.RATIO_9_16, 30, false) { id ->
                        navController.navigate(KairoRoute.Studio(projectId = id))
                    }
                },
                PaletteCommand("new_amv", "Open AMV Beat Workstation", "Kairo Lab", "Alt+A") {
                    navController.navigate(KairoRoute.AmvStudio)
                },
                PaletteCommand("effects", "Browse 50 OpenGL ES Shaders", "Effects", "Alt+E") {
                    navController.navigate(KairoRoute.Effects)
                },
                PaletteCommand("templates", "Open Template Marketplace", "Templates", "Alt+T") {
                    navController.navigate(KairoRoute.Templates)
                },
                PaletteCommand("library", "Open Library & Render Queue", "Library", "Alt+L") {
                    navController.navigate(KairoRoute.Library)
                },
                PaletteCommand("community", "Open Community Showcase", "Me", "Alt+C") {
                    navController.navigate(KairoRoute.Community)
                },
                PaletteCommand("teams", "Open Creator Teams", "Me", "Alt+W") {
                    navController.navigate(KairoRoute.Teams)
                },
                PaletteCommand("plugins", "Open Sandboxed Plugin Hub", "Me", "Alt+P") {
                    navController.navigate(KairoRoute.Plugins)
                },
                PaletteCommand("settings", "Open Settings & GitHub APK Updater", "System", "Ctrl+,") {
                    navController.navigate(KairoRoute.Settings())
                },
            )
        }
        val combinedCommands = remember(isInEditorRoute, studioPaletteCommands, globalCommands) {
            if (isInEditorRoute) studioPaletteCommands + globalCommands else globalCommands
        }
        KairoTheme(darkTheme = isInEditorRoute || hubDarkMode) {
            CommandPaletteDialog(commands = combinedCommands, onDismiss = { showCommandPalette = false })
        }
    }
}
