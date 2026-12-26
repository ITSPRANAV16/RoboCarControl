package com.mythical.robocarcontrol.ui.navigation

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.mythical.robocarcontrol.domain.model.BluetoothConnectionState
import com.mythical.robocarcontrol.ui.screens.BluetoothDeviceScreen
import com.mythical.robocarcontrol.ui.screens.DashboardScreen
import com.mythical.robocarcontrol.ui.screens.FirmwareCodeScreen
import com.mythical.robocarcontrol.ui.screens.FullScreenControlScreen
import com.mythical.robocarcontrol.ui.screens.SettingsScreen
import com.mythical.robocarcontrol.ui.viewmodel.CarControlViewModel
import com.mythical.robocarcontrol.utils.BluetoothPermissions
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope

private const val FULL_SCREEN_ROUTE = "fullscreen_control"
private const val FIRMWARE_CODE_ROUTE = "firmware_code"

enum class RoboNavDestination(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    DASHBOARD("dashboard", "Control", Icons.Rounded.Dashboard),
    DEVICES("devices", "Devices", Icons.Rounded.Bluetooth),
    SETTINGS("settings", "Settings", Icons.Rounded.Settings)
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun RoboCarApp(viewModel: CarControlViewModel) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    var lastSnackbarMessage by remember { mutableStateOf<String?>(null) }
    var lastSnackbarTimeMs by remember { mutableLongStateOf(0L) }

    val showSingleSnackbar: suspend (String) -> Unit = { message ->
        val now = System.currentTimeMillis()
        val isDuplicateBurst = message == lastSnackbarMessage && (now - lastSnackbarTimeMs) < 2_500L
        if (!isDuplicateBurst) {
            lastSnackbarMessage = message
            lastSnackbarTimeMs = now
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(
                message = message,
                duration = SnackbarDuration.Short
            )
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        val granted = BluetoothPermissions.hasConnectPermission(context)
        viewModel.onPermissionStatusChanged(granted)
    }

    LaunchedEffect(Unit) {
        viewModel.onPermissionStatusChanged(BluetoothPermissions.hasConnectPermission(context))
    }

    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.let { msg ->
            viewModel.dismissError()
            showSingleSnackbar(msg)
        }
    }

    LaunchedEffect(uiState.statusNotice) {
        uiState.statusNotice?.let { msg ->
            viewModel.dismissNotice()
            showSingleSnackbar(msg)
        }
    }

    val navigateTo: (RoboNavDestination) -> Unit = { dest ->
        navController.navigate(dest.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val isFullScreen = currentDestination?.route == FULL_SCREEN_ROUTE
    val spatialSpec = MaterialTheme.motionScheme.defaultSpatialSpec<androidx.compose.ui.unit.IntOffset>()
    val effectsSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()

    val content: @Composable () -> Unit = {
        Scaffold(
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = RoboNavDestination.DASHBOARD.route,
                enterTransition = {
                    fadeIn(effectsSpec) + slideInHorizontally(spatialSpec) { it / 8 }
                },
                exitTransition = {
                    fadeOut(effectsSpec) + slideOutHorizontally(spatialSpec) { -it / 10 }
                },
                popEnterTransition = {
                    fadeIn(effectsSpec) + slideInHorizontally(spatialSpec) { -it / 8 }
                },
                popExitTransition = {
                    fadeOut(effectsSpec) + slideOutHorizontally(spatialSpec) { it / 8 }
                }
            ) {
                composable(RoboNavDestination.DASHBOARD.route) {
                    DashboardScreen(
                        uiState = uiState,
                        contentPadding = innerPadding,
                        onConnectClick = { viewModel.connectToSelectedOrTarget() },
                        onDisconnectClick = { viewModel.disconnect() },
                        onOpenDevicesTab = { navigateTo(RoboNavDestination.DEVICES) },
                        onSpeedChanged = { viewModel.onSpeedChanged(it) },
                        onControlModeSelected = { viewModel.selectControlMode(it) },
                        onMovementPressed = { viewModel.onMovementPressed(it) },
                        onMovementReleased = { viewModel.onMovementReleased() },
                        onStopClick = { viewModel.stopCar() },
                        onEmergencyStop = { viewModel.emergencyStop() },
                        onOpenFullScreen = { navController.navigate(FULL_SCREEN_ROUTE) }
                    )
                }

                composable(
                    route = FULL_SCREEN_ROUTE,
                    enterTransition = {
                        fadeIn(effectsSpec) + scaleIn(
                            animationSpec = effectsSpec,
                            initialScale = 0.94f
                        )
                    },
                    exitTransition = {
                        fadeOut(effectsSpec) + scaleOut(
                            animationSpec = effectsSpec,
                            targetScale = 0.94f
                        )
                    },
                    popEnterTransition = { fadeIn(effectsSpec) },
                    popExitTransition = {
                        fadeOut(effectsSpec) + scaleOut(
                            animationSpec = effectsSpec,
                            targetScale = 0.94f
                        )
                    }
                ) {
                    FullScreenControlScreen(
                        uiState = uiState,
                        onExit = { navController.popBackStack() },
                        onSpeedChanged = { viewModel.onSpeedChanged(it) },
                        onMovementPressed = { viewModel.onMovementPressed(it) },
                        onMovementReleased = { viewModel.onMovementReleased() },
                        onStopClick = { viewModel.stopCar() },
                        onEmergencyStop = { viewModel.emergencyStop() }
                    )
                }

                composable(RoboNavDestination.DEVICES.route) {
                    BluetoothDeviceScreen(
                        uiState = uiState,
                        contentPadding = innerPadding,
                        onRequestPermissions = {
                            val required = BluetoothPermissions.requiredRuntimePermissions()
                            if (required.isNotEmpty()) {
                                permissionLauncher.launch(required)
                            } else {
                                viewModel.onPermissionStatusChanged(true)
                            }
                        },
                        onRefreshDevices = { viewModel.refreshPairedDevices() },
                        onSelectDevice = { viewModel.selectDevice(it) },
                        onConnectDevice = { viewModel.connectToDevice(it) },
                        onDisconnect = { viewModel.disconnect() },
                        onRetryLast = {
                            val lastAddr = (uiState.connectionState as? BluetoothConnectionState.Error)
                                ?.lastDeviceAddress
                            if (lastAddr != null) {
                                viewModel.connectToDevice(lastAddr)
                            } else {
                                viewModel.connectToSelectedOrTarget()
                            }
                        }
                    )
                }

                composable(RoboNavDestination.SETTINGS.route) {
                    SettingsScreen(
                        settings = uiState.settings,
                        contentPadding = innerPadding,
                        onSaveSettings = { viewModel.updateSettings(it) },
                        onResetProtocol = { viewModel.resetProtocolToDefaults() },
                        onOpenFirmwareCode = { navController.navigate(FIRMWARE_CODE_ROUTE) }
                    )
                }

                composable(FIRMWARE_CODE_ROUTE) {
                    FirmwareCodeScreen(
                        contentPadding = innerPadding,
                        onBack = { navController.popBackStack() },
                        onCopiedNotice = { message ->
                            coroutineScope.launch {
                                showSingleSnackbar(message)
                            }
                        }
                    )
                }
            }
        }
    }

    if (isFullScreen) {
        content()
    } else {
        NavigationSuiteScaffold(
            navigationSuiteItems = {
                RoboNavDestination.entries.forEach { dest ->
                    val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
                    item(
                        icon = { Icon(dest.icon, contentDescription = dest.label) },
                        label = { Text(dest.label) },
                        selected = selected,
                        onClick = { navigateTo(dest) }
                    )
                }
            }
        ) {
            content()
        }
    }
}
