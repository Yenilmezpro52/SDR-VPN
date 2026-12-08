package com.example

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.SdrVpnViewModel
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ServersScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.ToolsScreen
import com.example.ui.theme.SdrVpnTheme

object SdrRoutes {
    const val ROUTE_CONNECT = "connect"
    const val ROUTE_SERVERS = "servers"
    const val ROUTE_TOOLS = "tools"
    const val ROUTE_SETTINGS = "settings"
}

private data class NavDestinationItem(
    val route: String,
    val labelTr: String,
    val labelEn: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val navDestinations = listOf(
    NavDestinationItem(
        route = SdrRoutes.ROUTE_CONNECT,
        labelTr = "Bağlan",
        labelEn = "Connect",
        selectedIcon = Icons.Rounded.Shield,
        unselectedIcon = Icons.Outlined.Shield
    ),
    NavDestinationItem(
        route = SdrRoutes.ROUTE_SERVERS,
        labelTr = "Ülkeler",
        labelEn = "Countries",
        selectedIcon = Icons.Rounded.Public,
        unselectedIcon = Icons.Outlined.Public
    ),
    NavDestinationItem(
        route = SdrRoutes.ROUTE_TOOLS,
        labelTr = "Hız & Gizlilik",
        labelEn = "Speed",
        selectedIcon = Icons.Rounded.Speed,
        unselectedIcon = Icons.Outlined.Speed
    ),
    NavDestinationItem(
        route = SdrRoutes.ROUTE_SETTINGS,
        labelTr = "Ayarlar",
        labelEn = "Settings",
        selectedIcon = Icons.Rounded.Settings,
        unselectedIcon = Icons.Outlined.Settings
    )
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SdrVpnApp()
        }
    }
}

@Composable
fun SdrVpnApp(viewModel: SdrVpnViewModel = viewModel()) {
    val context = LocalContext.current
    val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val serversUiState by viewModel.serversUiState.collectAsStateWithLifecycle()
    val selectedServer by viewModel.selectedServer.collectAsStateWithLifecycle()
    val speedTestState by viewModel.speedTestState.collectAsStateWithLifecycle()
    val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()

    val isTr = preferences.languageCode == "tr"

    var pendingVpnIntent by remember { mutableStateOf<Intent?>(null) }

    val vpnPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        viewModel.onVpnPermissionResult(result.resultCode == Activity.RESULT_OK)
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        // Proceed with VPN permission dialog regardless of notification decision
        pendingVpnIntent?.let { intent ->
            pendingVpnIntent = null
            vpnPermissionLauncher.launch(intent)
        }
    }

    val requestVpnPermissionWithNotificationCheck: (Intent) -> Unit = { vpnIntent ->
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            pendingVpnIntent = vpnIntent
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            vpnPermissionLauncher.launch(vpnIntent)
        }
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: SdrRoutes.ROUTE_CONNECT

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    SdrVpnTheme(themeMode = preferences.themeMode) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavRail = maxWidth >= 840.dp

            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = {
                    if (!useNavRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            navDestinations.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateToTab(dest.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = if (isTr) dest.labelTr else dest.labelEn
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = if (isTr) dest.labelTr else dest.labelEn,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    modifier = Modifier.testTag("nav_tab_${dest.route}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useNavRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            navDestinations.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateToTab(dest.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = if (isTr) dest.labelTr else dest.labelEn
                                        )
                                    },
                                    label = {
                                        Text(if (isTr) dest.labelTr else dest.labelEn)
                                    },
                                    modifier = Modifier.testTag("nav_rail_${dest.route}")
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f)) {
                        NavHost(
                            navController = navController,
                            startDestination = SdrRoutes.ROUTE_CONNECT
                        ) {
                            composable(SdrRoutes.ROUTE_CONNECT) {
                                HomeScreen(
                                    telemetry = telemetry,
                                    selectedServer = selectedServer,
                                    preferences = preferences,
                                    onToggleConnect = {
                                        viewModel.toggleVpnConnection(requestVpnPermissionWithNotificationCheck)
                                    },
                                    onConnectFastest = {
                                        viewModel.connectFastestServer(requestVpnPermissionWithNotificationCheck)
                                    },
                                    onOpenServers = { navigateToTab(SdrRoutes.ROUTE_SERVERS) },
                                    onRefreshIp = { viewModel.refreshPublicIp() }
                                )
                            }

                            composable(SdrRoutes.ROUTE_SERVERS) {
                                ServersScreen(
                                    uiState = serversUiState,
                                    activeServerId = telemetry.activeServer?.id ?: selectedServer.id,
                                    isTr = isTr,
                                    onSearchChange = { viewModel.updateSearchQuery(it) },
                                    onSelectRegion = { viewModel.selectRegionFilter(it) },
                                    onRefreshServers = { viewModel.refreshServers(measurePings = true) },
                                    onSelectAndConnect = { server ->
                                        viewModel.selectServerAndPrepareConnect(
                                            server = server,
                                            onNeedPermission = requestVpnPermissionWithNotificationCheck
                                        )
                                        navigateToTab(SdrRoutes.ROUTE_CONNECT)
                                    },
                                    onConnectFastest = {
                                        viewModel.connectFastestServer(requestVpnPermissionWithNotificationCheck)
                                        navigateToTab(SdrRoutes.ROUTE_CONNECT)
                                    },
                                    onToggleFavorite = { code -> viewModel.toggleFavorite(code) }
                                )
                            }

                            composable(SdrRoutes.ROUTE_TOOLS) {
                                ToolsScreen(
                                    speedTestState = speedTestState,
                                    telemetry = telemetry,
                                    installedApps = installedApps,
                                    isTr = isTr,
                                    onStartSpeedTest = { viewModel.startSpeedTest() },
                                    onToggleExcludedApp = { pkg -> viewModel.toggleExcludedApp(pkg) }
                                )
                            }

                            composable(SdrRoutes.ROUTE_SETTINGS) {
                                SettingsScreen(
                                    preferences = preferences,
                                    onSelectProtocol = { viewModel.setProtocol(it) },
                                    onSelectDns = { viewModel.setDnsProvider(it) },
                                    onSelectTheme = { viewModel.setThemeMode(it) },
                                    onSelectLanguage = { viewModel.setLanguageCode(it) },
                                    onWipePreferences = { viewModel.wipeAllPreferences() }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
