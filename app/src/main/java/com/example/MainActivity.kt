package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.screens.AlertsScreen
import com.example.ui.screens.DeviceDetailsScreen
import com.example.ui.screens.DevicesScreen
import com.example.ui.screens.HistoryDetailsScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.NetworkScreen
import com.example.ui.screens.ScanningScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.ToolsScreen
import com.example.ui.screens.TopologyScreen
import com.example.ui.theme.DarkOutline
import com.example.ui.theme.ElegantBluePrimary
import com.example.ui.theme.NetworkScannerTheme
import com.example.ui.viewmodel.ScannerViewModel

sealed class BottomNavItem(
    val route: String,
    val title: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    object Home : BottomNavItem("home", "Home", Icons.Filled.Home, Icons.Outlined.Home)
    object Devices : BottomNavItem("devices", "Devices", Icons.Filled.Devices, Icons.Outlined.Devices)
    object Network : BottomNavItem("network", "Network", Icons.Filled.Wifi, Icons.Outlined.Wifi)
    object Tools : BottomNavItem("tools", "Tools", Icons.Filled.Build, Icons.Outlined.Build)
    object Settings : BottomNavItem("settings", "Settings", Icons.Filled.Settings, Icons.Outlined.Settings)
}

class MainActivity : ComponentActivity() {

    private val viewModel: ScannerViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val themeMode by viewModel.themeMode.collectAsState()
            val isDark = when (themeMode) {
                "DARK" -> true
                "LIGHT" -> false
                else -> isSystemInDarkTheme()
            }

            NetworkScannerTheme(darkTheme = isDark) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    NetworkToolkitApp(viewModel = viewModel)
                }
            }
        }
    }
}

@Composable
fun NetworkToolkitApp(viewModel: ScannerViewModel) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val bottomNavItems = listOf(
        BottomNavItem.Home,
        BottomNavItem.Devices,
        BottomNavItem.Network,
        BottomNavItem.Tools,
        BottomNavItem.Settings
    )

    val showBottomBar = currentRoute in listOf("home", "devices", "network", "tools", "settings")

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 0.dp,
                    modifier = Modifier.testTag("main_bottom_navigation")
                ) {
                    bottomNavItems.forEach { item ->
                        val isSelected = currentRoute == item.route
                        NavigationBarItem(
                            icon = {
                                Icon(
                                    imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
                                    contentDescription = item.title
                                )
                            },
                            label = {
                                Text(
                                    text = item.title,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            selected = isSelected,
                            onClick = {
                                if (currentRoute != item.route) {
                                    navController.navigate(item.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = ElegantBluePrimary,
                                selectedTextColor = ElegantBluePrimary,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                indicatorColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            ),
                            modifier = Modifier.testTag("nav_item_${item.route}")
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = "home",
            modifier = Modifier.padding(innerPadding)
        ) {
            composable("home") {
                HomeScreen(
                    viewModel = viewModel,
                    onNavigateToScan = {
                        viewModel.startScan()
                        navController.navigate("scanning")
                    },
                    onNavigateToDevices = {
                        navController.navigate("devices")
                    },
                    onNavigateToNetwork = {
                        navController.navigate("network")
                    },
                    onNavigateToTools = {
                        navController.navigate("tools")
                    },
                    onNavigateToAlerts = {
                        navController.navigate("alerts")
                    },
                    onNavigateToTopology = {
                        navController.navigate("topology")
                    }
                )
            }

            composable("devices") {
                DevicesScreen(
                    viewModel = viewModel,
                    onNavigateBack = {
                        navController.popBackStack()
                    },
                    onDeviceSelected = { device ->
                        viewModel.selectDevice(device)
                        navController.navigate("device_details/${device.id}")
                    },
                    onScanAgain = {
                        viewModel.startScan()
                        navController.navigate("scanning")
                    }
                )
            }

            composable("network") {
                NetworkScreen(
                    viewModel = viewModel
                )
            }

            composable("tools") {
                ToolsScreen(
                    viewModel = viewModel,
                    onNavigateToDeviceDetails = { device ->
                        viewModel.selectDevice(device)
                        navController.navigate("device_details/${device.id}")
                    }
                )
            }

            composable("settings") {
                SettingsScreen(
                    viewModel = viewModel
                )
            }

            composable("scanning") {
                ScanningScreen(
                    viewModel = viewModel,
                    onNavigateBack = {
                        navController.popBackStack()
                    },
                    onNavigateToDevices = {
                        navController.navigate("devices") {
                            popUpTo("home")
                        }
                    }
                )
            }

            composable(
                route = "device_details/{deviceId}",
                arguments = listOf(navArgument("deviceId") { type = NavType.LongType })
            ) { backStackEntry ->
                val deviceId = backStackEntry.arguments?.getLong("deviceId") ?: 0L
                DeviceDetailsScreen(
                    viewModel = viewModel,
                    onNavigateBack = {
                        navController.popBackStack()
                    }
                )
            }

            composable("alerts") {
                AlertsScreen(
                    viewModel = viewModel,
                    onNavigateBack = {
                        navController.popBackStack()
                    }
                )
            }

            composable("topology") {
                TopologyScreen(
                    viewModel = viewModel,
                    onNavigateBack = {
                        navController.popBackStack()
                    },
                    onDeviceSelected = { device ->
                        viewModel.selectDevice(device)
                        navController.navigate("device_details/${device.id}")
                    }
                )
            }

            composable("history") {
                HistoryScreen(
                    viewModel = viewModel,
                    onNavigateBack = {
                        navController.popBackStack()
                    },
                    onHistoryItemSelected = { scanId ->
                        navController.navigate("history_details/$scanId")
                    },
                    onStartScan = {
                        viewModel.startScan()
                        navController.navigate("scanning")
                    }
                )
            }

            composable(
                route = "history_details/{scanId}",
                arguments = listOf(navArgument("scanId") { type = NavType.LongType })
            ) { backStackEntry ->
                val scanId = backStackEntry.arguments?.getLong("scanId") ?: 0L
                HistoryDetailsScreen(
                    scanId = scanId,
                    viewModel = viewModel,
                    onNavigateBack = {
                        navController.popBackStack()
                    },
                    onDeviceSelected = { device ->
                        viewModel.selectDevice(device)
                        navController.navigate("device_details/${device.id}")
                    }
                )
            }
        }
    }
}
