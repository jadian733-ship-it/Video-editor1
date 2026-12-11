package com.example.ui

import android.app.Activity
import android.content.Intent
import android.content.pm.ActivityInfo
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ContentCut
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SmartDisplay
import androidx.compose.material.icons.outlined.SmartDisplay
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import com.example.data.local.KAIRO_VELVET_MIDNIGHT_DISCORD_URL
import com.example.ui.components.CommandPaletteDialog
import com.example.ui.components.KairoAuthWelcomeScreen
import com.example.ui.components.KairoUpdateAvailableDialog
import com.example.ui.components.PaletteCommand
import com.example.ui.screens.AiAndVaultScreen
import com.example.ui.screens.AmvStudioScreen
import com.example.ui.screens.CapCutHomeScreen
import com.example.ui.screens.CommunityScreen
import com.example.ui.screens.DiscoverScreen
import com.example.ui.screens.EffectsCatalogScreen
import com.example.ui.screens.KairoAiTokenConfigSheet
import com.example.ui.screens.KairoArtistMusicScreen
import com.example.ui.screens.KairoLabScreen
import com.example.ui.screens.KairoLegalScreen
import com.example.ui.screens.KairoShortsFeedScreen
import com.example.ui.screens.KairoVideoTutorialSheet
import com.example.ui.screens.KairoViralGrowthScreen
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
import com.example.ui.theme.KairoHotPink
import com.example.ui.theme.KairoNeonGreen
import com.example.ui.theme.KairoPureWhite
import com.example.ui.theme.KairoTheme
import com.example.ui.theme.KairoVibrantBlue
import com.example.ui.theme.KairoVibrantPurple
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
    val activeTint: Color,
)

@Composable
fun KairoAppShell(
    container: KairoAppContainer,
    mainViewModel: MainViewModel,
    initialVideoLinkId: String? = null,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(initialVideoLinkId) {
        val targetId = initialVideoLinkId?.takeIf { it.isNotBlank() } ?: return@LaunchedEffect
        navController.navigate(KairoRoute.ShortsFeed(initialPostId = targetId)) {
            launchSingleTop = true
        }
    }

    val preferences by mainViewModel.preferences.collectAsStateWithLifecycle()
    val prefsLoaded by mainViewModel.prefsLoaded.collectAsStateWithLifecycle()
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
    val vaultSummary by mainViewModel.vaultSummary.collectAsStateWithLifecycle()
    val artistMusicTracks by mainViewModel.artistMusicTracks.collectAsStateWithLifecycle()
    val discordMessages by mainViewModel.discordMessages.collectAsStateWithLifecycle()
    val shortsState by mainViewModel.shortsState.collectAsStateWithLifecycle()
    val backups by mainViewModel.backups.collectAsStateWithLifecycle()
    val appIntegrity by mainViewModel.appIntegrity.collectAsStateWithLifecycle()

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
    var dismissedUpdatePopupTag by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(prefsLoaded, preferences.autoCheckUpdates, preferences.githubRepoOwner, preferences.githubRepoName) {
        if (prefsLoaded &&
            !hasAutoCheckedUpdates &&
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
    val isShortsRoute = currentDestination?.hasRoute<KairoRoute.ShortsFeed>() == true
    val isTopHubRoute = currentDestination?.hasRoute<KairoRoute.Home>() == true ||
        currentDestination?.hasRoute<KairoRoute.ShortsFeed>() == true ||
        currentDestination?.hasRoute<KairoRoute.Templates>() == true ||
        currentDestination?.hasRoute<KairoRoute.KairoLab>() == true ||
        currentDestination?.hasRoute<KairoRoute.Me>() == true
    val hubDarkMode = preferences.themeMode == ThemeMode.DARK_GRAPHITE

    // Keep system status bar & navigation bar icons readable across Obsidian Home/Shorts/Studio & Hub tabs
    if (!view.isInEditMode) {
        val lightStatusBar = !isInEditorRoute && !isHomeRoute && !isShortsRoute && !hubDarkMode
        val lightNavBar = !isInEditorRoute && !isHomeRoute && !isShortsRoute && !hubDarkMode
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
    var showQuickNavSheet by remember { mutableStateOf(false) }
    var showTutorialSheet by remember { mutableStateOf(false) }
    var showSettingsAiTokenSheet by remember { mutableStateOf(false) }
    var studioPaletteCommands by remember { mutableStateOf<List<PaletteCommand>>(emptyList()) }

    val primaryTabs = remember {
        listOf(
            PrimaryNavItem("Edit", Icons.Rounded.ContentCut, Icons.Outlined.ContentCut, KairoRoute.Home, "nav_home", KairoVibrantBlue),
            PrimaryNavItem("For You", Icons.Rounded.SmartDisplay, Icons.Outlined.SmartDisplay, KairoRoute.ShortsFeed(), "nav_shorts_feed", KairoHotPink),
            PrimaryNavItem("Templates", Icons.Rounded.Layers, Icons.Outlined.Layers, KairoRoute.Templates, "nav_templates", KairoVibrantPurple),
            PrimaryNavItem("Kairo Lab", Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome, KairoRoute.KairoLab, "nav_kairo_lab", KairoNeonGreen),
            PrimaryNavItem("Me", Icons.Rounded.Person, Icons.Outlined.PersonOutline, KairoRoute.Me, "nav_me", KairoPureWhite),
        )
    }

    val signInCallback: (onDone: () -> Unit, onErr: (String) -> Unit) -> Unit = remember(mainViewModel, context) {
        { onDone, onErr ->
            mainViewModel.signInWithGoogle(
                context = context,
                onSuccess = { onDone() },
                onCancelled = { onDone() },
                onError = { err ->
                    onDone()
                    onErr(err)
                },
            )
        }
    }

    if (prefsLoaded && !preferences.hasSeenAuthWelcome && authUser == null && initialVideoLinkId == null) {
        KairoAuthWelcomeScreen(
            onSignInClick = signInCallback,
            onSkipClick = { mainViewModel.markAuthWelcomeSeen(true) },
        )
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp
        val isExpandedStudio = maxWidth >= 720.dp
        val kairoColors = LocalKairoColors.current

        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (!useNavRail && isTopHubRoute) {
                    val isObsidianBar = isHomeRoute || isShortsRoute
                    val navBg = if (isObsidianBar) Color(0xFF0A0C12) else MaterialTheme.colorScheme.surface
                    val navDivider = if (isObsidianBar) Color(0xFF1E2430) else MaterialTheme.colorScheme.outlineVariant
                    Surface(
                        color = navBg,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)) {
                            HorizontalDivider(thickness = 1.dp, color = navDivider)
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
                                        KairoRoute.ShortsFeed -> currentDestination?.hasRoute<KairoRoute.ShortsFeed>() == true
                                        KairoRoute.Templates -> currentDestination?.hasRoute<KairoRoute.Templates>() == true
                                        KairoRoute.KairoLab -> currentDestination?.hasRoute<KairoRoute.KairoLab>() == true
                                        KairoRoute.Me -> currentDestination?.hasRoute<KairoRoute.Me>() == true
                                        else -> false
                                    }
                                    val tint = when {
                                        selected -> if (isObsidianBar || hubDarkMode) item.activeTint else item.activeTint.takeUnless { it == KairoPureWhite } ?: MaterialTheme.colorScheme.onBackground
                                        isObsidianBar -> Color(0xFF8B95A7)
                                        else -> kairoColors.navInactive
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
                        if (!isHomeRoute && !isShortsRoute && !isInEditorRoute) {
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
                                KairoRoute.ShortsFeed -> currentDestination?.hasRoute<KairoRoute.ShortsFeed>() == true
                                KairoRoute.Templates -> currentDestination?.hasRoute<KairoRoute.Templates>() == true
                                KairoRoute.KairoLab -> currentDestination?.hasRoute<KairoRoute.KairoLab>() == true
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
                    // Clean Sub-Page Back Header with 1-Tap Quick Menu & Home jump so navigation is effortless
                    val subPageTitle = when {
                        currentDestination?.hasRoute<KairoRoute.Effects>() == true -> "OpenGL ES Shaders"
                        currentDestination?.hasRoute<KairoRoute.Discover>() == true -> "Discover Kairo"
                        currentDestination?.hasRoute<KairoRoute.Community>() == true -> "Discord & Community Hub"
                        currentDestination?.hasRoute<KairoRoute.Teams>() == true -> "Creator Teams"
                        currentDestination?.hasRoute<KairoRoute.Plugins>() == true -> "Plugin Dev Studio & Sandbox"
                        currentDestination?.hasRoute<KairoRoute.ArtistMusic>() == true -> "Artists Music Directory"
                        currentDestination?.hasRoute<KairoRoute.Legal>() == true -> "Legal, Terms & DMCA"
                        currentDestination?.hasRoute<KairoRoute.ViralHub>() == true -> "Go Viral & Remix Codes"
                        currentDestination?.hasRoute<KairoRoute.Notifications>() == true -> "Alerts"
                        currentDestination?.hasRoute<KairoRoute.Profile>() == true -> "Profile & Followers"
                        currentDestination?.hasRoute<KairoRoute.Library>() == true -> "My Drafts & Render Queue"
                        currentDestination?.hasRoute<KairoRoute.AiAndVault>() == true -> "AI Models, .env Vault & Backups"
                        currentDestination?.hasRoute<KairoRoute.Settings>() == true -> "App Settings & Defaults"
                        currentDestination?.hasRoute<KairoRoute.WhatsNew>() == true -> "What's New & Updater"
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
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f),
                                    ) {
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
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = { showQuickNavSheet = true },
                                            modifier = Modifier.minimumInteractiveComponentSize().testTag("top_quick_menu_button"),
                                        ) {
                                            Icon(Icons.Rounded.GridView, contentDescription = "All Pages", tint = KairoVibrantBlue)
                                        }
                                        IconButton(
                                            onClick = {
                                                navController.navigate(KairoRoute.Home) {
                                                    popUpTo(KairoRoute.Home) { inclusive = false }
                                                    launchSingleTop = true
                                                }
                                            },
                                            modifier = Modifier.minimumInteractiveComponentSize().testTag("top_home_jump_button"),
                                        ) {
                                            Icon(Icons.Rounded.Home, contentDescription = "Home", tint = KairoNeonGreen)
                                        }
                                        IconButton(
                                            onClick = { showCommandPalette = true },
                                            modifier = Modifier.minimumInteractiveComponentSize().testTag("top_command_palette_button"),
                                        ) {
                                            Icon(Icons.Rounded.Search, contentDescription = "Search tools")
                                        }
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
                                artistTracks = artistMusicTracks,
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
                                onOpenCommunity = { navController.navigate(KairoRoute.Community) { launchSingleTop = true } },
                                onOpenArtistMusic = { navController.navigate(KairoRoute.ArtistMusic) { launchSingleTop = true } },
                                onOpenViralHub = { navController.navigate(KairoRoute.ViralHub) { launchSingleTop = true } },
                                onOpenWhatsNew = { navController.navigate(KairoRoute.WhatsNew) { launchSingleTop = true } },
                                onOpenLegal = { navController.navigate(KairoRoute.Legal) { launchSingleTop = true } },
                                onOpenTutorials = { showTutorialSheet = true },
                                onOpenForYou = { navController.navigate(KairoRoute.ShortsFeed()) { launchSingleTop = true } },
                                onOpenAiAndVault = { navController.navigate(KairoRoute.AiAndVault) { launchSingleTop = true } },
                                onOpenQuickMenu = { showQuickNavSheet = true },
                                onImportRemixCode = { rawCode ->
                                    mainViewModel.importProjectRemixCode(rawCode) { id ->
                                        navController.navigate(KairoRoute.Studio(projectId = id))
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
                                onOpenAiAndVault = { navController.navigate(KairoRoute.AiAndVault) { launchSingleTop = true } },
                                onOpenForYou = { navController.navigate(KairoRoute.ShortsFeed()) { launchSingleTop = true } },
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
                                displayName = authUser?.displayName ?: shortsState.myDisplayName,
                                email = authUser?.email,
                                projectCount = projects.size,
                                pluginCount = installedPlugins.size,
                                updaterState = updaterState,
                                followersCount = shortsState.myFollowersCount,
                                followingCount = shortsState.myFollowingCount,
                                onOpenProfile = { navController.navigate(KairoRoute.Profile) },
                                onOpenCommunity = { navController.navigate(KairoRoute.Community) },
                                onOpenTeams = { navController.navigate(KairoRoute.Teams) },
                                onOpenPlugins = { navController.navigate(KairoRoute.Plugins) },
                                onOpenNotifications = { navController.navigate(KairoRoute.Notifications) },
                                onOpenWhatsNew = { navController.navigate(KairoRoute.WhatsNew) },
                                onOpenSettings = { navController.navigate(KairoRoute.Settings()) },
                                onOpenAiAndVault = { navController.navigate(KairoRoute.AiAndVault) },
                                onOpenArtistMusic = { navController.navigate(KairoRoute.ArtistMusic) },
                                onOpenViralHub = { navController.navigate(KairoRoute.ViralHub) },
                                onOpenLegal = { navController.navigate(KairoRoute.Legal) },
                                onOpenTutorials = { showTutorialSheet = true },
                                onOpenForYou = { navController.navigate(KairoRoute.ShortsFeed()) },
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
                                    artistTracks = artistMusicTracks,
                                    presets = presets,
                                    exportJobs = exportJobs,
                                    capabilities = capabilities,
                                    vaultSummary = vaultSummary,
                                    hasSeenEditorTutorial = preferences.hasSeenEditorTutorial,
                                    onMarkTutorialSeen = { mainViewModel.markEditorTutorialSeen(true) },
                                    viralOutroEnabled = preferences.viralOutroEnabled,
                                    onToggleViralOutro = mainViewModel::setViralOutroEnabled,
                                    onSavePuterSession = mainViewModel::savePuterSession,
                                    onClearPuterSession = mainViewModel::clearPuterSession,
                                    onSaveCustomAiConfig = mainViewModel::saveCustomAiConfig,
                                    onSwitchAiProviderMode = mainViewModel::setAiProviderMode,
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
                                    artistTracks = artistMusicTracks,
                                    presets = presets,
                                    exportJobs = exportJobs,
                                    capabilities = capabilities,
                                    vaultSummary = vaultSummary,
                                    onSavePuterSession = mainViewModel::savePuterSession,
                                    onClearPuterSession = mainViewModel::clearPuterSession,
                                    onSaveCustomAiConfig = mainViewModel::saveCustomAiConfig,
                                    onSwitchAiProviderMode = mainViewModel::setAiProviderMode,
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
                                discordServers = mainViewModel.discordServers,
                                discordMessages = discordMessages,
                                creatorDirectory = mainViewModel.creatorDirectory,
                                onPostDiscordMessage = { serverId, channelId, body, remixCode ->
                                    mainViewModel.postDiscordMessage(serverId, channelId, body, remixCode)
                                },
                                onReactDiscordMessage = mainViewModel::reactToDiscordMessage,
                                onImportRemixCode = { code ->
                                    mainViewModel.importProjectRemixCode(code) { id ->
                                        navController.navigate(KairoRoute.Studio(projectId = id))
                                    }
                                },
                                onOpenTeams = { navController.navigate(KairoRoute.Teams) },
                                onOpenArtistMusic = { navController.navigate(KairoRoute.ArtistMusic) },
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
                                installedVersion = updaterState.installedVersion,
                                auditLogs = auditLogs,
                                onOpenAiAndVault = { navController.navigate(KairoRoute.AiAndVault) { launchSingleTop = true } },
                                onOpenWhatsNew = { navController.navigate(KairoRoute.WhatsNew) { launchSingleTop = true } },
                                onOpenLegal = { navController.navigate(KairoRoute.Legal) { launchSingleTop = true } },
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
                                onSetTelemetryOptIn = mainViewModel::setTelemetryOptIn,
                                onSetLocalOnlyLock = mainViewModel::setLocalOnlyLock,
                                onSetNotifyExport = mainViewModel::setNotifyExport,
                                onSetNotifyCommunity = mainViewModel::setNotifyCommunity,
                                onSetNotifyTeam = mainViewModel::setNotifyTeam,
                                onResetDefaults = mainViewModel::resetSettingsDefaults,
                                onGenerateDiagnostics = mainViewModel::generateSanitizedDiagnosticsReport,
                            )
                        }

                        composable<KairoRoute.AiAndVault> {
                            KairoTheme(darkTheme = true) {
                                AiAndVaultScreen(
                                    vaultSummary = vaultSummary,
                                    appIntegrity = appIntegrity,
                                    backups = backups,
                                    maskedEnvPreview = mainViewModel::maskedEnvPreview,
                                    onOpenAiProviderConfig = { showSettingsAiTokenSheet = true },
                                    onSaveEnvSecret = mainViewModel::saveEnvSecret,
                                    onImportEnvBlock = mainViewModel::importEnvBlock,
                                    onRemoveEnvSecret = mainViewModel::removeEnvSecret,
                                    onCreateBackup = { mainViewModel.createWorkspaceBackup("manual") },
                                    onRestoreBackup = mainViewModel::restoreWorkspaceBackup,
                                    onRestoreBackupFromText = mainViewModel::restoreWorkspaceBackupFromText,
                                    onShareBackup = { summary ->
                                        runCatching {
                                            val shareIntent = mainViewModel.shareBackupIntent(summary.absolutePath)
                                            context.startActivity(Intent.createChooser(shareIntent, "Share KAIRO Backup"))
                                        }.onFailure {
                                            mainViewModel.postBanner(it.localizedMessage ?: "Unable to share backup")
                                        }
                                    },
                                    onRefreshAppIntegrity = mainViewModel::refreshAppIntegrity,
                                )
                            }
                        }

                        composable<KairoRoute.WhatsNew> {
                            WhatsNewScreen(
                                entries = mainViewModel.whatsNewCatalog,
                                lastViewedTag = preferences.lastViewedReleaseTag,
                                updaterState = updaterState,
                                githubRepoOwner = preferences.githubRepoOwner,
                                githubRepoName = preferences.githubRepoName,
                                updateChannel = preferences.updateChannel,
                                autoCheckUpdates = preferences.autoCheckUpdates,
                                onSetGitHubRepoInput = mainViewModel::setGitHubRepoFromInput,
                                onSetUpdateChannel = mainViewModel::setUpdateChannel,
                                onSetAutoCheckUpdates = mainViewModel::setAutoCheckUpdates,
                                onCheckUpdates = mainViewModel::checkUpdates,
                                onDownloadRelease = mainViewModel::downloadReleaseApk,
                                onCancelReleaseDownload = mainViewModel::cancelReleaseDownload,
                                onInstallVerifiedApk = mainViewModel::launchVerifiedUpdateInstaller,
                                onMarkViewed = mainViewModel::markWhatsNewViewed,
                                onTryFeature = { key ->
                                    when (key) {
                                        "AMV_STUDIO" -> navController.navigate(KairoRoute.AmvStudio)
                                        "PLUGINS" -> navController.navigate(KairoRoute.Plugins)
                                        "ARTIST_MUSIC" -> navController.navigate(KairoRoute.ArtistMusic)
                                        "AI_VAULT" -> navController.navigate(KairoRoute.AiAndVault)
                                        else -> mainViewModel.createNewProject("Quick Cut", AspectRatioPreset.RATIO_9_16, 60, false) { id ->
                                            navController.navigate(KairoRoute.Studio(projectId = id))
                                        }
                                    }
                                },
                            )
                        }

                        composable<KairoRoute.ArtistMusic> {
                            KairoArtistMusicScreen(
                                tracks = artistMusicTracks,
                                onSubmitTrack = mainViewModel::submitArtistTrack,
                                onRemoveTrack = mainViewModel::removeArtistTrack,
                                onUseTrackInProject = { track ->
                                    mainViewModel.createProjectWithMedia(
                                        title = track.title,
                                        uris = listOf(Uri.parse(track.uriString)),
                                        ratio = AspectRatioPreset.RATIO_9_16,
                                        fps = 60,
                                        isAmv = true,
                                    ) { id ->
                                        navController.navigate(
                                            KairoRoute.Studio(
                                                projectId = id,
                                                workspace = StudioWorkspace.AUDIO.name,
                                                amvMode = true,
                                            ),
                                        )
                                    }
                                },
                                onOpenLegal = { navController.navigate(KairoRoute.Legal) },
                                onStatusToast = mainViewModel::postBanner,
                            )
                        }

                        composable<KairoRoute.Legal> {
                            KairoLegalScreen(onStatusToast = mainViewModel::postBanner)
                        }

                        composable<KairoRoute.ViralHub> {
                            KairoViralGrowthScreen(
                                projects = projects,
                                viralOutroEnabled = preferences.viralOutroEnabled,
                                onSetViralOutroEnabled = mainViewModel::setViralOutroEnabled,
                                onExportRemixCode = mainViewModel::exportProjectRemixCode,
                                onImportRemixCode = mainViewModel::importProjectRemixCode,
                                onOpenedProject = { id -> navController.navigate(KairoRoute.Studio(projectId = id)) },
                                onStatusToast = mainViewModel::postBanner,
                            )
                        }

                        composable<KairoRoute.ShortsFeed> { backStack ->
                            val args = backStack.toRoute<KairoRoute.ShortsFeed>()
                            KairoTheme(darkTheme = true) {
                                KairoShortsFeedScreen(
                                    shortsState = shortsState,
                                    allAssets = allAssets,
                                    exportJobs = exportJobs,
                                    artistTracks = artistMusicTracks,
                                    initialPostId = args.initialPostId,
                                    onToggleLike = mainViewModel::toggleShortLike,
                                    onToggleBookmark = mainViewModel::toggleShortBookmark,
                                    onSharePost = mainViewModel::shareShortPost,
                                    onAddComment = mainViewModel::addShortComment,
                                    onToggleCommentLike = mainViewModel::toggleShortCommentLike,
                                    onToggleFollow = mainViewModel::toggleFollowCreator,
                                    onUpdateMyProfile = mainViewModel::updateMyShortsProfile,
                                    onPublishShort = mainViewModel::publishShortPost,
                                    onRemixPost = { post ->
                                        mainViewModel.createNewProject(post.title, AspectRatioPreset.RATIO_9_16, 60, true) { id ->
                                            navController.navigate(
                                                KairoRoute.Studio(
                                                    projectId = id,
                                                    workspace = StudioWorkspace.EFFECTS.name,
                                                    amvMode = true,
                                                    initialViralEffectId = post.effectId,
                                                ),
                                            )
                                        }
                                    },
                                    onOpenQuickMenu = { showQuickNavSheet = true },
                                    onOpenArtistMusic = { navController.navigate(KairoRoute.ArtistMusic) { launchSingleTop = true } },
                                    onStatusToast = mainViewModel::postBanner,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Top-anchored system status banner so messages are never obscured by keyboard or bottom phone exit/nav bar
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(top = 54.dp, start = 12.dp, end = 12.dp),
        ) { data ->
            Snackbar(
                snackbarData = data,
                containerColor = Color(0xFF161B26),
                contentColor = Color.White,
                actionColor = Color(0xFF00E5FF),
                shape = RoundedCornerShape(14.dp),
            )
        }
    }

    if (showTutorialSheet) {
        KairoVideoTutorialSheet(
            onTryWorkflow = { lessonId ->
                showTutorialSheet = false
                mainViewModel.createNewProject("Tutorial Cut", AspectRatioPreset.RATIO_9_16, 60, lessonId == "BEAT_CUTS") { id ->
                    val ws = when (lessonId) {
                        "KEYFRAMES" -> StudioWorkspace.MOTION
                        "BEAT_CUTS" -> StudioWorkspace.AUDIO
                        "REMOVE_BG" -> StudioWorkspace.EFFECTS
                        else -> StudioWorkspace.EDIT
                    }
                    navController.navigate(
                        KairoRoute.Studio(
                            projectId = id,
                            workspace = ws.name,
                            amvMode = lessonId == "BEAT_CUTS",
                            openAiDirector = lessonId == "AI_DIRECTOR",
                        ),
                    )
                }
            },
            onDismiss = { showTutorialSheet = false },
        )
    }

    if (showSettingsAiTokenSheet) {
        KairoTheme(darkTheme = true) {
            KairoAiTokenConfigSheet(
                vaultSummary = vaultSummary,
                onSelectMode = mainViewModel::setAiProviderMode,
                onSavePuterSession = mainViewModel::savePuterSession,
                onClearPuterSession = mainViewModel::clearPuterSession,
                onSaveCustomAi = mainViewModel::saveCustomAiConfig,
                onStatusToast = mainViewModel::postBanner,
                onDismiss = { showSettingsAiTokenSheet = false },
            )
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
                PaletteCommand("effects", "Browse 1,000+ Viral Effects", "Effects", "Alt+E") {
                    navController.navigate(KairoRoute.Effects)
                },
                PaletteCommand("templates", "Open Template Marketplace", "Templates", "Alt+T") {
                    navController.navigate(KairoRoute.Templates)
                },
                PaletteCommand("for_you", "Watch For You Video Feed & Embeds", "Social", "Alt+F") {
                    navController.navigate(KairoRoute.ShortsFeed())
                },
                PaletteCommand("ai_vault", "Open AI Models, .env Vault & Backups", "AI & Vault", "Alt+X") {
                    navController.navigate(KairoRoute.AiAndVault)
                },
                PaletteCommand("library", "Open My Drafts & Render Queue", "Library", "Alt+L") {
                    navController.navigate(KairoRoute.Library)
                },
                PaletteCommand("artist_music", "Open Artists Music Directory", "Music", "Alt+M") {
                    navController.navigate(KairoRoute.ArtistMusic)
                },
                PaletteCommand("community", "Open Discord Communities & Velvet & Midnight", "Community", "Alt+C") {
                    navController.navigate(KairoRoute.Community)
                },
                PaletteCommand("whats_new", "Open What's New, Updates & 1K Plan", "Release", "Alt+W") {
                    navController.navigate(KairoRoute.WhatsNew)
                },
                PaletteCommand("tutorials", "Open In-App Video Tutorials", "Help", "F1") {
                    showTutorialSheet = true
                },
                PaletteCommand("viral_hub", "Open Go Viral & Remix Codes", "Share", "Alt+V") {
                    navController.navigate(KairoRoute.ViralHub)
                },
                PaletteCommand("teams", "Open Creator Teams", "Me", "Alt+G") {
                    navController.navigate(KairoRoute.Teams)
                },
                PaletteCommand("plugins", "Open Plugin Dev Studio & Sandbox", "Dev", "Alt+P") {
                    navController.navigate(KairoRoute.Plugins)
                },
                PaletteCommand("legal", "Open Legal, Terms & DMCA", "Legal", "Alt+K") {
                    navController.navigate(KairoRoute.Legal)
                },
                PaletteCommand("settings", "Open App Settings & Defaults", "System", "Ctrl+,") {
                    navController.navigate(KairoRoute.Settings())
                },
            )
        }
        val combinedCommands = remember(isInEditorRoute, studioPaletteCommands, globalCommands) {
            if (isInEditorRoute) studioPaletteCommands + globalCommands else globalCommands
        }
        KairoTheme(darkTheme = isInEditorRoute || isHomeRoute || isShortsRoute || hubDarkMode) {
            CommandPaletteDialog(commands = combinedCommands, onDismiss = { showCommandPalette = false })
        }
    }

    if (showQuickNavSheet) {
        KairoQuickNavSheet(
            followersCount = shortsState.myFollowersCount,
            onNavigate = { route ->
                showQuickNavSheet = false
                navController.navigate(route) { launchSingleTop = true }
            },
            onOpenTutorials = {
                showQuickNavSheet = false
                showTutorialSheet = true
            },
            onOpenDiscord = {
                showQuickNavSheet = false
                runCatching {
                    context.startActivity(
                        Intent(Intent.ACTION_VIEW, Uri.parse(KAIRO_VELVET_MIDNIGHT_DISCORD_URL)).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        },
                    )
                }.onFailure { navController.navigate(KairoRoute.Community) }
            },
            onDismiss = { showQuickNavSheet = false },
        )
    }

    val pendingUpdate = updaterState.newerAvailableUpdate
    if (pendingUpdate != null &&
        dismissedUpdatePopupTag != pendingUpdate.tag &&
        prefsLoaded &&
        (preferences.hasSeenAuthWelcome || authUser != null || initialVideoLinkId != null)
    ) {
        KairoUpdateAvailableDialog(
            release = pendingUpdate,
            updaterState = updaterState,
            whatsNewCatalog = mainViewModel.whatsNewCatalog,
            onDownloadClick = { mainViewModel.downloadReleaseApk(pendingUpdate) },
            onCancelDownload = mainViewModel::cancelReleaseDownload,
            onInstallClick = mainViewModel::launchVerifiedUpdateInstaller,
            onOpenWhatsNew = {
                dismissedUpdatePopupTag = pendingUpdate.tag
                navController.navigate(KairoRoute.WhatsNew) { launchSingleTop = true }
            },
            onDismiss = { dismissedUpdatePopupTag = pendingUpdate.tag },
        )
    }
}

private data class QuickNavTileItem(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color,
    val onClick: () -> Unit,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun KairoQuickNavSheet(
    followersCount: Int,
    onNavigate: (KairoRoute) -> Unit,
    onOpenTutorials: () -> Unit,
    onOpenDiscord: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color(0xFF0E1118),
        contentColor = KairoPureWhite,
    ) {
        val destinations = remember(followersCount) {
            listOf(
                QuickNavTileItem("Home & New Project", "Obsidian editor & drafts", Icons.Rounded.Home, KairoVibrantBlue) { onNavigate(KairoRoute.Home) },
                QuickNavTileItem("For You & Video Links", "Embeds, deep links & search", Icons.Rounded.SmartDisplay, KairoHotPink) { onNavigate(KairoRoute.ShortsFeed()) },
                QuickNavTileItem("AI, .env Vault & Backups", "Puter.js, Any-AI & Shield", Icons.Rounded.Key, KairoNeonGreen) { onNavigate(KairoRoute.AiAndVault) },
                QuickNavTileItem("1,000+ Viral FX", "CapCut shader library", Icons.Rounded.AutoAwesome, KairoVibrantPurple) { onNavigate(KairoRoute.Effects) },
                QuickNavTileItem("What's New & Updater", "In-place APK + 1,000 plan", Icons.Rounded.NewReleases, KairoPureWhite) { onNavigate(KairoRoute.WhatsNew) },
                QuickNavTileItem("Drafts & Render Queue", "All saved cuts & MP4 exports", Icons.Rounded.Folder, KairoVibrantBlue) { onNavigate(KairoRoute.Library) },
                QuickNavTileItem("AMV Beat Studio", "Beat markers & velocity sync", Icons.Rounded.Bolt, KairoHotPink) { onNavigate(KairoRoute.AmvStudio) },
                QuickNavTileItem("Templates Market", "Starter cuts & remix packs", Icons.Rounded.Layers, KairoVibrantPurple) { onNavigate(KairoRoute.Templates) },
                QuickNavTileItem("Artists Music Dir", "Free artist songs + upload", Icons.Rounded.GraphicEq, KairoNeonGreen) { onNavigate(KairoRoute.ArtistMusic) },
                QuickNavTileItem("Velvet & Midnight", "Join Discord server", Icons.Rounded.Public, KairoVibrantPurple) { onOpenDiscord() },
                QuickNavTileItem("Communities & Chat", "Servers, collabs & showcase", Icons.Rounded.Groups, KairoVibrantBlue) { onNavigate(KairoRoute.Community) },
                QuickNavTileItem("Go Viral & Remix", "KAIRO-RMX QR & share codes", Icons.Rounded.Bolt, KairoHotPink) { onNavigate(KairoRoute.ViralHub) },
                QuickNavTileItem("Profile & Followers", "$followersCount followers • Cloud backup", Icons.Rounded.Person, KairoNeonGreen) { onNavigate(KairoRoute.Profile) },
                QuickNavTileItem("Video Tutorials", "Guided lessons & quick tips", Icons.Outlined.SmartDisplay, KairoPureWhite) { onOpenTutorials() },
                QuickNavTileItem("Plugins Dev Studio", "Zero-DCL shader builder", Icons.Rounded.Extension, KairoVibrantPurple) { onNavigate(KairoRoute.Plugins) },
                QuickNavTileItem("App Settings", "Theme, defaults & export", Icons.Rounded.Settings, KairoVibrantBlue) { onNavigate(KairoRoute.Settings()) },
                QuickNavTileItem("Legal & Free Forever", "Terms, Artist license & DMCA", Icons.Rounded.Gavel, KairoPureWhite) { onNavigate(KairoRoute.Legal) },
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("Jump Anywhere (1-Tap)", style = MaterialTheme.typography.titleLarge, color = KairoPureWhite, fontWeight = FontWeight.ExtraBold)
                    Text("Every page in KAIRO organized cleanly", style = MaterialTheme.typography.bodySmall, color = Color(0xFF9CA3AF))
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = KairoPureWhite)
                }
            }
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 16.dp),
            ) {
                items(destinations.chunked(2)) { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        pair.forEach { item ->
                            Surface(
                                onClick = item.onClick,
                                shape = RoundedCornerShape(14.dp),
                                color = item.accent.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, item.accent.copy(alpha = 0.45f)),
                                modifier = Modifier.weight(1f),
                            ) {
                                Row(
                                    modifier = Modifier.padding(11.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .background(item.accent.copy(alpha = 0.2f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(item.icon, contentDescription = null, tint = item.accent, modifier = Modifier.size(18.dp))
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.title, style = MaterialTheme.typography.labelLarge, color = KairoPureWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(item.subtitle, style = MaterialTheme.typography.labelSmall, color = Color(0xFFD1D5DB), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                        if (pair.size == 1) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // Top-anchored system status banner so messages are never obscured by keyboard or bottom phone exit/nav bar
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(top = 54.dp, start = 12.dp, end = 12.dp),
        ) { data ->
            Snackbar(
                snackbarData = data,
                containerColor = Color(0xFF161B26),
                contentColor = Color.White,
                actionColor = Color(0xFF00E5FF),
                shape = RoundedCornerShape(14.dp),
            )
        }
    }
}
