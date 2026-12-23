package com.lgremoteplus.navigation

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.SettingsRemote
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.lgremoteplus.ui.screens.AboutDiagnosticsScreen
import com.lgremoteplus.ui.screens.AppsScreen
import com.lgremoteplus.ui.screens.DiscoveryScreen
import com.lgremoteplus.ui.screens.KeyboardScreen
import com.lgremoteplus.ui.screens.PairingScreen
import com.lgremoteplus.ui.screens.RemoteScreen
import com.lgremoteplus.ui.screens.TvSettingsScreen
import com.lgremoteplus.ui.screens.WelcomeScreen
import com.lgremoteplus.ui.theme.AccentCrimson
import com.lgremoteplus.ui.theme.AccentCrimsonSoft
import com.lgremoteplus.ui.theme.AmoledBlack
import com.lgremoteplus.ui.theme.SurfaceObsidian
import com.lgremoteplus.ui.theme.TextMuted
import com.lgremoteplus.ui.theme.TextPrimary
import com.lgremoteplus.ui.viewmodel.MainViewModel

private data class BottomNavTab(
    val route: String,
    val label: String,
    val icon: ImageVector
)

@Composable
fun AppNavGraph(viewModel: MainViewModel) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val discoveredDevices by viewModel.discoveredDevices.collectAsStateWithLifecycle()
    val isScanning by viewModel.isScanning.collectAsStateWithLifecycle()
    val pairedTvs by viewModel.pairedTvs.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val connectionState by viewModel.connectionState.collectAsStateWithLifecycle()
    val pairingState by viewModel.pairingState.collectAsStateWithLifecycle()
    val volumeState by viewModel.volumeState.collectAsStateWithLifecycle()
    val isKeyboardFocused by viewModel.isKeyboardFocused.collectAsStateWithLifecycle()
    val tvInputs by viewModel.tvInputs.collectAsStateWithLifecycle()
    val apps by viewModel.apps.collectAsStateWithLifecycle()
    val appsLoading by viewModel.appsLoading.collectAsStateWithLifecycle()
    val appsError by viewModel.appsError.collectAsStateWithLifecycle()
    val diagnostics by viewModel.diagnostics.collectAsStateWithLifecycle()
    val selectedDevice by viewModel.selectedDeviceForPairing.collectAsStateWithLifecycle()
    val bannerMessage by viewModel.statusBanner.collectAsStateWithLifecycle()
    val isErrorBanner by viewModel.isErrorBanner.collectAsStateWithLifecycle()
    val probeResults by viewModel.probeResults.collectAsStateWithLifecycle()
    val isProbing by viewModel.isProbing.collectAsStateWithLifecycle()

    val startDestination = when {
        !settings.hasCompletedOnboarding && pairedTvs.isEmpty() -> Route.Welcome.route
        pairedTvs.isNotEmpty() -> Route.Remote.route
        else -> Route.Discovery.route
    }

    val bottomTabs = listOf(
        BottomNavTab(Route.Remote.route, "Remote", Icons.Rounded.SettingsRemote),
        BottomNavTab(Route.Keyboard.route, "Keyboard", Icons.Rounded.Keyboard),
        BottomNavTab(Route.Apps.route, "Apps", Icons.Rounded.Apps),
        BottomNavTab(Route.Discovery.route, "TVs", Icons.Rounded.Tv)
    )
    val showBottomBar = currentRoute in bottomTabs.map { it.route }

    Scaffold(
        containerColor = AmoledBlack,
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(containerColor = SurfaceObsidian) {
                    bottomTabs.forEach { tab ->
                        val selected = currentRoute == tab.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                viewModel.clearBanner()
                                navController.navigate(tab.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = AccentCrimson,
                                selectedTextColor = TextPrimary,
                                indicatorColor = AccentCrimsonSoft,
                                unselectedIconColor = TextMuted,
                                unselectedTextColor = TextMuted
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            NavHost(
                navController = navController,
                startDestination = startDestination,
                enterTransition = { fadeIn() },
                exitTransition = { fadeOut() }
            ) {
                composable(Route.Welcome.route) {
                    WelcomeScreen(
                        hasPairedTvs = pairedTvs.isNotEmpty(),
                        onGetStarted = {
                            viewModel.completeOnboarding()
                            navController.navigate(Route.Discovery.route) {
                                popUpTo(Route.Welcome.route) { inclusive = true }
                            }
                        },
                        onGoToRemote = {
                            viewModel.completeOnboarding()
                            navController.navigate(Route.Remote.route) {
                                popUpTo(Route.Welcome.route) { inclusive = true }
                            }
                        },
                        onOpenAbout = { navController.navigate(Route.AboutDiagnostics.route) }
                    )
                }

                composable(Route.Discovery.route) {
                    DiscoveryScreen(
                        discoveredDevices = discoveredDevices,
                        pairedTvs = pairedTvs,
                        isScanning = isScanning,
                        isWifiConnected = viewModel.isWifiConnected,
                        localIp = viewModel.localIpAddress,
                        connectionState = connectionState,
                        bannerMessage = bannerMessage,
                        isErrorBanner = isErrorBanner,
                        onDismissBanner = viewModel::clearBanner,
                        onScan = viewModel::startDiscovery,
                        onAddManualTv = { host, name ->
                            viewModel.addManualTv(host, name) { device ->
                                viewModel.selectDeviceForPairing(device)
                                navController.navigate(Route.Pairing.route)
                            }
                        },
                        onSelectDiscoveredTv = { device ->
                            viewModel.selectDeviceForPairing(device)
                            navController.navigate(Route.Pairing.route)
                        },
                        onConnectSavedTv = { tv ->
                            viewModel.selectActiveTv(tv)
                            viewModel.connectToSavedTv(tv)
                            navController.navigate(Route.Remote.route) {
                                launchSingleTop = true
                            }
                        },
                        onOpenAbout = { navController.navigate(Route.AboutDiagnostics.route) }
                    )
                }

                composable(Route.Pairing.route) {
                    PairingScreen(
                        device = selectedDevice,
                        defaultProtocol = settings.defaultProtocol,
                        pairingState = pairingState,
                        onStartPairing = viewModel::beginPairing,
                        onCancel = {
                            viewModel.disconnectTv()
                            navController.popBackStack()
                        },
                        onPairedSuccess = {
                            navController.navigate(Route.Remote.route) {
                                popUpTo(Route.Discovery.route) { inclusive = false }
                                launchSingleTop = true
                            }
                        }
                    )
                }

                composable(Route.Remote.route) {
                    val activeTv = viewModel.activePairedTv()
                    RemoteScreen(
                        activeTv = activeTv,
                        connectionState = connectionState,
                        volumeState = volumeState,
                        tvInputs = tvInputs,
                        hapticsEnabled = settings.hapticsEnabled,
                        bannerMessage = bannerMessage,
                        isErrorBanner = isErrorBanner,
                        onDismissBanner = viewModel::clearBanner,
                        onPowerOff = viewModel::powerOff,
                        onWakeTv = viewModel::wakeTv,
                        onVolumeUp = viewModel::volumeUp,
                        onVolumeDown = viewModel::volumeDown,
                        onToggleMute = viewModel::toggleMute,
                        onNavButton = viewModel::navButton,
                        onPlay = viewModel::mediaPlay,
                        onPause = viewModel::mediaPause,
                        onRewind = viewModel::mediaRewind,
                        onFastForward = viewModel::mediaFastForward,
                        onRefreshInputs = viewModel::refreshInputs,
                        onSwitchInput = viewModel::switchInput,
                        onReconnect = { activeTv?.let { viewModel.connectToSavedTv(it) } },
                        onOpenKeyboard = { navController.navigate(Route.Keyboard.route) },
                        onOpenSettings = { navController.navigate(Route.TvSettings.route) },
                        onOpenDiscovery = { navController.navigate(Route.Discovery.route) }
                    )
                }

                composable(Route.Keyboard.route) {
                    KeyboardScreen(
                        connectionState = connectionState,
                        isKeyboardFocused = isKeyboardFocused,
                        hapticsEnabled = settings.hapticsEnabled,
                        bannerMessage = bannerMessage,
                        isErrorBanner = isErrorBanner,
                        onDismissBanner = viewModel::clearBanner,
                        onSendText = viewModel::sendText,
                        onBackspace = viewModel::sendBackspace,
                        onEnter = viewModel::sendEnterKey,
                        onNavButton = viewModel::navButton,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(Route.Apps.route) {
                    AppsScreen(
                        connectionState = connectionState,
                        apps = apps,
                        isLoading = appsLoading,
                        errorMessage = appsError,
                        bannerMessage = bannerMessage,
                        isErrorBanner = isErrorBanner,
                        onDismissBanner = viewModel::clearBanner,
                        onRefresh = viewModel::refreshApps,
                        onLaunchApp = viewModel::launchApp
                    )
                }

                composable(Route.TvSettings.route) {
                    val activeTv = viewModel.activePairedTv()
                    TvSettingsScreen(
                        activeTv = activeTv,
                        connectionState = connectionState,
                        settings = settings,
                        bannerMessage = bannerMessage,
                        isErrorBanner = isErrorBanner,
                        onDismissBanner = viewModel::clearBanner,
                        onUpdateName = viewModel::updateTvName,
                        onUpdateMac = viewModel::updateTvMacAddress,
                        onUpdateProtocol = viewModel::updateTvProtocol,
                        onUpdateSettings = viewModel::updateSettings,
                        onDisconnect = viewModel::disconnectTv,
                        onReconnect = { activeTv?.let { viewModel.connectToSavedTv(it) } },
                        onRemoveTv = { id ->
                            viewModel.removePairedTv(id)
                            navController.navigate(Route.Discovery.route) {
                                popUpTo(Route.Remote.route) { inclusive = true }
                            }
                        },
                        onOpenAbout = { navController.navigate(Route.AboutDiagnostics.route) },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(Route.AboutDiagnostics.route) {
                    AboutDiagnosticsScreen(
                        activeHost = viewModel.activePairedTv()?.host,
                        localIp = viewModel.localIpAddress,
                        isWifiConnected = viewModel.isWifiConnected,
                        probeResults = probeResults,
                        isProbing = isProbing,
                        diagnostics = diagnostics,
                        onProbeHost = viewModel::runPortProbe,
                        onClearDiagnostics = viewModel::clearDiagnostics,
                        onBack = { navController.popBackStack() }
                    )
                }
            }
        }
    }
}
