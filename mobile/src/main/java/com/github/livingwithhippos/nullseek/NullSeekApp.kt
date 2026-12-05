package com.github.livingwithhippos.nullseek

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.LocalActivity
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteType
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.github.livingwithhippos.nullseek.core.R
import com.github.livingwithhippos.nullseek.core.data.NetProvider
import com.github.livingwithhippos.nullseek.intent.IncomingDownload
import com.github.livingwithhippos.nullseek.ui.externalservices.ExternalServicesScreen
import com.github.livingwithhippos.nullseek.ui.home.HomeScreen
import com.github.livingwithhippos.nullseek.ui.lists.ListsScreen
import com.github.livingwithhippos.nullseek.ui.navigation.NEW_DOWNLOAD_DESTINATION
import com.github.livingwithhippos.nullseek.ui.navigation.NavigationActions
import com.github.livingwithhippos.nullseek.ui.navigation.NullNavigationWrapper
import com.github.livingwithhippos.nullseek.ui.navigation.Route
import com.github.livingwithhippos.nullseek.ui.navigation.SETTINGS_DESTINATION
import com.github.livingwithhippos.nullseek.ui.navigation.TOP_LEVEL_DESTINATIONS
import com.github.livingwithhippos.nullseek.ui.newdownload.NewDownloadScreen
import com.github.livingwithhippos.nullseek.ui.providers.ProvidersScreen
import com.github.livingwithhippos.nullseek.ui.search.SearchScreen
import com.github.livingwithhippos.nullseek.ui.settings.SettingsScreen
import com.github.livingwithhippos.nullseek.ui.utils.NullContentType
import com.github.livingwithhippos.nullseek.ui.utils.NullNavigationType
import com.github.livingwithhippos.nullseek.widget.WIDGET_DEST_LISTS
import com.github.livingwithhippos.nullseek.widget.WIDGET_DEST_NEW_DOWNLOAD
import com.github.livingwithhippos.nullseek.widget.WIDGET_DEST_SEARCH
import com.github.livingwithhippos.nullseek.widget.WIDGET_DEST_SETTINGS
import com.github.livingwithhippos.nullseek.core.domain.DebridTorrent
import com.github.livingwithhippos.nullseek.core.domain.DebridDownload
import org.koin.compose.viewmodel.koinViewModel
import com.github.livingwithhippos.nullseek.ui.theme.LocalReduceMotion
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.core.tween
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.EnterTransition

private fun NavigationSuiteType.toNullNavType() = when (this) {
    NavigationSuiteType.NavigationBar -> NullNavigationType.BOTTOM_NAVIGATION
    NavigationSuiteType.NavigationRail -> NullNavigationType.NAVIGATION_RAIL
    NavigationSuiteType.NavigationDrawer -> NullNavigationType.PERMANENT_NAVIGATION_DRAWER
    else -> NullNavigationType.BOTTOM_NAVIGATION
}

@Composable
fun NullSeekApp(
    windowSize: WindowSizeClass,
    rootUiState: NullRootUiState,
    checkValidToken: (provider: NetProvider, token: String) -> Unit,
    loadTorrentDetails: (torrent: DebridTorrent) -> Unit,
    loadWebDetails: (webDownload: DebridDownload) -> Unit,
    loadUsenetDetails: (usenetDownload: DebridDownload) -> Unit,
    closeDetails: () -> Unit,
    reloadProviders: () -> Unit = {},
    pendingWidgetDestination: String? = null,
    onWidgetDestinationConsumed: () -> Unit = {},
    pendingIncomingDownload: IncomingDownload? = null,
    onIncomingDownloadConsumed: () -> Unit = {},
    viewmodel: NullViewModel = koinViewModel<NullViewModel>(),
) {
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewmodel.events.collect { event ->
            when (event) {
                is UiEvent.ShowSnackbar -> snackbarHostState.showSnackbar(
                    message = event.message,
                    actionLabel = event.actionLabel,
                    withDismissAction = event.withDismissAction,
                    duration = event.duration
                )
            }
        }
    }

    val contentType = when (windowSize.widthSizeClass) {
        WindowWidthSizeClass.Compact -> NullContentType.SINGLE_PANE

        WindowWidthSizeClass.Medium -> NullContentType.SINGLE_PANE

        WindowWidthSizeClass.Expanded -> NullContentType.DUAL_PANE

        else -> NullContentType.SINGLE_PANE
    }

    val navController = rememberNavController()
    val navigationActions = remember(navController) {
        NavigationActions(navController)
    }
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    // when no provider is left, go back to the setup screen
    LaunchedEffect(rootUiState.setup) {
        if (rootUiState.setup && currentDestination?.hasRoute<Route.ManageProviders>() == true) {
            navController.navigate(Route.Home) {
                popUpTo(navController.graph.findStartDestination().id) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    LaunchedEffect(pendingWidgetDestination, rootUiState.loading, rootUiState.user) {
        val destination = pendingWidgetDestination ?: return@LaunchedEffect
        when (destination) {
            WIDGET_DEST_SETTINGS -> {
                navigationActions.navigateTo(SETTINGS_DESTINATION)
                onWidgetDestinationConsumed()
            }

            WIDGET_DEST_SEARCH -> {
                TOP_LEVEL_DESTINATIONS.firstOrNull { it.route == Route.Search }?.let {
                    navigationActions.navigateTo(it)
                }
                onWidgetDestinationConsumed()
            }

            WIDGET_DEST_NEW_DOWNLOAD -> {
                if (!rootUiState.loading) {
                    if (rootUiState.user != null) {
                        navigationActions.navigateTo(NEW_DOWNLOAD_DESTINATION)
                    }
                    onWidgetDestinationConsumed()
                }
            }

            WIDGET_DEST_LISTS -> {
                if (!rootUiState.loading) {
                    if (rootUiState.user != null) {
                        TOP_LEVEL_DESTINATIONS.firstOrNull { it.route == Route.Lists }?.let {
                            navigationActions.navigateTo(it)
                        }
                    }
                    onWidgetDestinationConsumed()
                }
            }

            else -> {
                onWidgetDestinationConsumed()
            }
        }
    }

    val context = LocalContext.current
    // links and files opened or shared from other apps go straight to New Download
    LaunchedEffect(pendingIncomingDownload, rootUiState.loading, rootUiState.user) {
        val incoming = pendingIncomingDownload ?: return@LaunchedEffect
        if (rootUiState.loading) return@LaunchedEffect
        if (rootUiState.user != null) {
            navController.navigate(
                Route.NewDownload(
                    links = incoming.links.ifBlank { null },
                    files = incoming.files.map(Uri::toString),
                    fromShare = true,
                )
            ) {
                launchSingleTop = true
            }
        } else {
            Toast.makeText(context, R.string.incoming_setup_provider_first, Toast.LENGTH_LONG).show()
        }
        onIncomingDownloadConsumed()
    }

    Surface {
        NullNavigationWrapper(
            currentDestination = currentDestination,
            isUserLoaded = rootUiState.user != null,
            navigateToTopLevelDestination = { destination ->
                if (destination.route == Route.Lists && rootUiState.user == null) {
                    return@NullNavigationWrapper
                }
                navigationActions.navigateTo(destination)
            },
        ) {
            NullNavHost(
                navController = navController,
                contentType = contentType,
                uiState = rootUiState,
                navigationType = navSuiteType.toNullNavType(),
                checkValidToken = checkValidToken,
                loadTorrentDetails = loadTorrentDetails,
                loadWebDetails = loadWebDetails,
                loadUsenetDetails = loadUsenetDetails,
                showSettings = {
                    navigationActions.navigateTo(SETTINGS_DESTINATION)
                },
                showNewDownload = {
                    navigationActions.navigateTo(NEW_DOWNLOAD_DESTINATION)
                },
                closeDetails = closeDetails,
                reloadProviders = reloadProviders,
            )
        }
    }
}

@Composable
private fun NullNavHost(
    navController: NavHostController,
    contentType: NullContentType,
    uiState: NullRootUiState,
    navigationType: NullNavigationType,
    checkValidToken: (provider: NetProvider, token: String) -> Unit,
    loadTorrentDetails: (torrent: DebridTorrent) -> Unit,
    loadWebDetails: (webDownload: DebridDownload) -> Unit,
    loadUsenetDetails: (usenetDownload: DebridDownload) -> Unit,
    showSettings: () -> Unit,
    showNewDownload: () -> Unit,
    closeDetails: () -> Unit,
    reloadProviders: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val reduceMotion = LocalReduceMotion.current
    NavHost(
        modifier = modifier,
        navController = navController,
        startDestination = Route.Home,
        // same fades as NavHost's defaults, skipped when motion is reduced
        enterTransition = { if (reduceMotion) EnterTransition.None else fadeIn(animationSpec = tween(700)) },
        exitTransition = { if (reduceMotion) ExitTransition.None else fadeOut(animationSpec = tween(700)) },
    ) {
        composable<Route.Home> {
            HomeScreen(
                contentType = contentType,
                navigationType = navigationType,
                uiState = uiState,
                checkValidToken = checkValidToken,
                showSettings = showSettings,
                onNewDownload = showNewDownload,
                onBackupRestored = reloadProviders,
                onRetry = reloadProviders,
            )
        }
        composable<Route.Lists> {
            ListsScreen(
                contentType = contentType,
                navigationType = navigationType,
                uiState = uiState,
                loadTorrentDetails = loadTorrentDetails,
                loadWebDetails = loadWebDetails,
                loadUsenetDetails = loadUsenetDetails,
                closeDetails = closeDetails,
                onNewDownload = showNewDownload,
                showSettings = showSettings,
            )
        }
        composable<Route.Search> {
            SearchScreen(
                contentType = contentType,
                navigationType = navigationType,
                uiState = uiState,
                onNewDownload = showNewDownload,
                onDownload = { link -> navController.navigate(Route.NewDownload(links = link)) },
                showSettings = showSettings,
                onNavigateToExternalServices = {
                    navController.navigate(Route.ExternalServices)
                },
            )
        }
        composable<Route.Settings> {
            SettingsScreen(
                contentType = contentType,
                navigationType = navigationType,
                onNavigateToProviders = {
                    navController.navigate(Route.ManageProviders)
                },
                onNavigateToExternalServices = {
                    navController.navigate(Route.ExternalServices)
                },
                onProvidersChanged = reloadProviders,
            )
        }
        composable<Route.ExternalServices> {
            ExternalServicesScreen(
                onNavigateBack = { navController.popBackStack() },
            )
        }
        composable<Route.ManageProviders> {
            ProvidersScreen(
                onNavigateBack = { navController.popBackStack() },
                onProvidersChanged = reloadProviders,
            )
        }
        composable<Route.NewDownload> { backStackEntry ->
            val route = backStackEntry.toRoute<Route.NewDownload>()
            val context = LocalContext.current
            val activity = LocalActivity.current
            NewDownloadScreen(
                initialLinks = route.links.orEmpty(),
                initialFiles = route.files.map(Uri::parse),
                contentType = contentType,
                onNavigateBack = { navController.popBackStack() },
                onQueued = { count ->
                    // a toast, since it must stay visible after leaving the screen or the app
                    Toast.makeText(context, context.getString(R.string.queued_success, count), Toast.LENGTH_SHORT).show()
                    navController.popBackStack()
                    // back to the app that shared the links, keeping our back stack
                    if (route.fromShare) activity?.moveTaskToBack(true)
                },
            )
        }
    }
}