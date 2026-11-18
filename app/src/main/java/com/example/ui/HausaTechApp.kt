package com.example.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.ui.navigation.LibraryRoute
import com.example.ui.navigation.PlayerRoute
import com.example.ui.navigation.SettingsRoute
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.PlayerScreen
import com.example.ui.screens.SettingsScreen
import com.example.viewmodel.MediaPlayerViewModel

private data class NavDestinationItem(
    val route: Any,
    @StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
)

private val NAV_ITEMS = listOf(
    NavDestinationItem(
        route = PlayerRoute,
        labelRes = R.string.nav_player,
        selectedIcon = Icons.Rounded.PlayCircle,
        unselectedIcon = Icons.Outlined.PlayCircle,
        tag = "nav_player"
    ),
    NavDestinationItem(
        route = LibraryRoute,
        labelRes = R.string.nav_queue,
        selectedIcon = Icons.Rounded.LibraryMusic,
        unselectedIcon = Icons.Outlined.LibraryMusic,
        tag = "nav_library"
    ),
    NavDestinationItem(
        route = SettingsRoute,
        labelRes = R.string.nav_settings,
        selectedIcon = Icons.Rounded.Tune,
        unselectedIcon = Icons.Outlined.Tune,
        tag = "nav_settings"
    )
)

@Composable
fun HausaTechApp(
    viewModel: MediaPlayerViewModel
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val colorScheme = MaterialTheme.colorScheme

    // Zero-permission Storage Access Framework launcher for audio + video files
    val openAnyMediaLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.loadMediaUris(uris)
            navController.navigate(PlayerRoute) {
                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    // Zero-permission SAF launcher specifically filtered for local audio files
    val openAudioLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.loadMediaUris(uris)
            navController.navigate(PlayerRoute) {
                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    // Zero-permission Android Photo Picker launcher for video selection
    val pickVideoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.loadMediaUris(listOf(uri))
            navController.navigate(PlayerRoute) {
                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    val launchOpenAnyMedia = {
        openAnyMediaLauncher.launch(arrayOf("audio/*", "video/*"))
    }
    val launchOpenAudio = {
        openAudioLauncher.launch(arrayOf("audio/*"))
    }
    val launchPickVideo = {
        pickVideoLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
        )
    }

    val navigateToRoute: (Any) -> Unit = { destination ->
        navController.navigate(destination) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(colorScheme.background)
    ) {
        val useNavRail = maxWidth >= 600.dp
        val isExpandedWidth = maxWidth >= 840.dp
        val showNavigationChrome = !uiState.isImmersiveVideo

        val navHostContent: @Composable (Modifier) -> Unit = { hostModifier ->
            NavHost(
                navController = navController,
                startDestination = PlayerRoute,
                modifier = hostModifier
            ) {
                composable<PlayerRoute> {
                    PlayerScreen(
                        player = viewModel.player,
                        uiState = uiState,
                        isExpandedWidth = isExpandedWidth,
                        onOpenAnyMedia = launchOpenAnyMedia,
                        onOpenAudioFiles = launchOpenAudio,
                        onPickVideo = launchPickVideo,
                        onTogglePlayPause = viewModel::togglePlayPause,
                        onStop = viewModel::stopPlayback,
                        onSeekTo = viewModel::seekTo,
                        onSeekRelative = viewModel::seekRelative,
                        onPrevious = viewModel::skipToPrevious,
                        onNext = viewModel::skipToNext,
                        onVolumeChange = viewModel::setVolume,
                        onToggleMute = viewModel::toggleMute,
                        onSpeedSelected = viewModel::setPlaybackSpeed,
                        onCycleRepeat = viewModel::cycleRepeatMode,
                        onToggleShuffle = viewModel::toggleShuffle,
                        onCycleVideoScale = viewModel::cycleVideoScaleMode,
                        onToggleImmersive = viewModel::toggleImmersiveVideo,
                        onExitImmersive = viewModel::exitImmersiveVideo,
                        onShowDetails = viewModel::setShowDetailsSheet,
                        onDismissError = viewModel::dismissError,
                        onSelectTrack = viewModel::selectTrack,
                        onRemoveTrack = viewModel::removeTrack,
                        onClearQueue = viewModel::clearQueue,
                        onFilterSelected = viewModel::setQueueFilter
                    )
                }

                composable<LibraryRoute> {
                    LibraryScreen(
                        uiState = uiState,
                        onSelectTrack = { trackId ->
                            viewModel.selectTrack(trackId)
                            navigateToRoute(PlayerRoute)
                        },
                        onRemoveTrack = viewModel::removeTrack,
                        onClearQueue = viewModel::clearQueue,
                        onFilterSelected = viewModel::setQueueFilter,
                        onOpenAnyMedia = launchOpenAnyMedia,
                        onPickVideo = launchPickVideo
                    )
                }

                composable<SettingsRoute> {
                    SettingsScreen(
                        uiState = uiState,
                        onVolumeChange = viewModel::setVolume,
                        onSpeedSelected = viewModel::setPlaybackSpeed,
                        onVideoScaleSelected = viewModel::setVideoScaleMode,
                        onRepeatModeSelected = viewModel::setRepeatMode,
                        onShuffleChanged = viewModel::setShuffleEnabled,
                        onKeepScreenOnChanged = viewModel::setKeepScreenOn
                    )
                }
            }
        }

        if (useNavRail) {
            Row(modifier = Modifier.fillMaxSize()) {
                if (showNavigationChrome) {
                    NavigationRail(
                        containerColor = colorScheme.surface,
                        modifier = Modifier
                            .fillMaxHeight()
                            .statusBarsPadding()
                    ) {
                        NAV_ITEMS.forEach { item ->
                            val selected = currentDestination?.hasRoute(item.route::class) == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToRoute(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = stringResource(item.labelRes)
                                    )
                                },
                                label = { Text(text = stringResource(item.labelRes)) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = colorScheme.onPrimaryContainer,
                                    selectedTextColor = colorScheme.primary,
                                    indicatorColor = colorScheme.primaryContainer
                                ),
                                modifier = Modifier.testTag(item.tag)
                            )
                        }
                    }
                }
                Scaffold(
                    containerColor = colorScheme.background,
                    contentWindowInsets = if (showNavigationChrome) {
                        WindowInsets.safeDrawing
                    } else {
                        WindowInsets(0, 0, 0, 0)
                    },
                    modifier = Modifier.weight(1f)
                ) { innerPadding ->
                    navHostContent(
                        Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    )
                }
            }
        } else {
            Scaffold(
                containerColor = colorScheme.background,
                contentWindowInsets = if (showNavigationChrome) {
                    WindowInsets.safeDrawing
                } else {
                    WindowInsets(0, 0, 0, 0)
                },
                bottomBar = {
                    if (showNavigationChrome) {
                        NavigationBar(
                            containerColor = colorScheme.surface,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            NAV_ITEMS.forEach { item ->
                                val selected = currentDestination?.hasRoute(item.route::class) == true
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateToRoute(item.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = stringResource(item.labelRes)
                                        )
                                    },
                                    label = { Text(text = stringResource(item.labelRes)) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = colorScheme.onPrimaryContainer,
                                        selectedTextColor = colorScheme.primary,
                                        indicatorColor = colorScheme.primaryContainer,
                                        unselectedIconColor = colorScheme.onSurfaceVariant,
                                        unselectedTextColor = colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.testTag(item.tag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                navHostContent(
                    Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                )
            }
        }
    }
}
