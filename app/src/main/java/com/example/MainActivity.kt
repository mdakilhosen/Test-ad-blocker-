package com.example

import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.ui.browser.BrowserViewModel
import com.example.ui.screens.BrowserMenuSheet
import com.example.ui.screens.BrowserViewScreen
import com.example.ui.screens.DownloadManagerScreen
import com.example.ui.screens.DownloadOptionsSheet
import com.example.ui.screens.HomeScreen
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: BrowserViewModel = viewModel()
            val isNightMode by viewModel.isNightModeEnabled.collectAsState()
            MyApplicationTheme(darkTheme = isNightMode) {
                val context = LocalContext.current
                val navController = rememberNavController()

                var showMenuSheet by remember { mutableStateOf(false) }
                var showDownloadOptionsSheet by remember { mutableStateOf(false) }

                // Permissions request flow
                val permissionsToRequest = when {
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> {
                        arrayOf(
                            "android.permission.POST_NOTIFICATIONS",
                            "android.permission.READ_MEDIA_VIDEO"
                        )
                    }
                    Build.VERSION.SDK_INT < Build.VERSION_CODES.Q -> {
                        arrayOf(
                            "android.permission.WRITE_EXTERNAL_STORAGE",
                            "android.permission.READ_EXTERNAL_STORAGE"
                        )
                    }
                    else -> {
                        arrayOf(
                            "android.permission.READ_EXTERNAL_STORAGE"
                        )
                    }
                }

                val permissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestMultiplePermissions()
                ) { permissionsMap ->
                    val allGranted = permissionsMap.all { it.value }
                    if (allGranted) {
                        Toast.makeText(context, "Permissions verified successfully!", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(context, "Warning: Missing permissions. Gallery downloads may fail.", Toast.LENGTH_LONG).show()
                    }
                }

                LaunchedEffect(Unit) {
                    permissionLauncher.launch(permissionsToRequest)
                }

                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    NavHost(
                        navController = navController,
                        startDestination = "home",
                        modifier = Modifier.fillMaxSize()
                    ) {
                        composable(
                            route = "home",
                            enterTransition = {
                                slideIntoContainer(
                                    AnimatedContentTransitionScope.SlideDirection.Right,
                                    animationSpec = tween(300)
                                )
                            },
                            exitTransition = {
                                slideOutOfContainer(
                                    AnimatedContentTransitionScope.SlideDirection.Left,
                                    animationSpec = tween(300)
                                )
                            }
                        ) {
                            HomeScreen(
                                viewModel = viewModel,
                                onNavigateToBrowser = {
                                    navController.navigate("browser") {
                                        launchSingleTop = true
                                    }
                                },
                                onNavigateToDownloads = {
                                    navController.navigate("downloads") {
                                        launchSingleTop = true
                                    }
                                },
                                onShowSettingsSheet = { showMenuSheet = true }
                            )
                        }

                        composable(
                            route = "browser",
                            enterTransition = {
                                slideIntoContainer(
                                    AnimatedContentTransitionScope.SlideDirection.Left,
                                    animationSpec = tween(300)
                                )
                            },
                            exitTransition = {
                                slideOutOfContainer(
                                    AnimatedContentTransitionScope.SlideDirection.Right,
                                    animationSpec = tween(300)
                                )
                            }
                        ) {
                            BrowserViewScreen(
                                viewModel = viewModel,
                                onNavigateHome = {
                                    navController.popBackStack("home", false)
                                },
                                onShowDownloadOptions = { showDownloadOptionsSheet = true },
                                onShowMenuSheet = { showMenuSheet = true }
                            )
                        }

                        composable(
                            route = "downloads",
                            enterTransition = {
                                slideIntoContainer(
                                    AnimatedContentTransitionScope.SlideDirection.Up,
                                    animationSpec = tween(350)
                                )
                            },
                            exitTransition = {
                                slideOutOfContainer(
                                    AnimatedContentTransitionScope.SlideDirection.Down,
                                    animationSpec = tween(350)
                                )
                            }
                        ) {
                            DownloadManagerScreen(
                                viewModel = viewModel,
                                onNavigateHome = {
                                    navController.popBackStack("home", false)
                                },
                                onNavigateBack = {
                                    navController.popBackStack()
                                }
                            )
                        }
                    }

                    // Sheets overlays
                    if (showMenuSheet) {
                        ModalBottomSheet(
                            onDismissRequest = { showMenuSheet = false },
                            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            BrowserMenuSheet(
                                viewModel = viewModel,
                                onNavigateToUrl = { url ->
                                    viewModel.navigateTo(url)
                                    navController.navigate("browser") {
                                        popUpTo("home") { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                onDismiss = { showMenuSheet = false }
                            )
                        }
                    }

                    if (showDownloadOptionsSheet) {
                        ModalBottomSheet(
                            onDismissRequest = { showDownloadOptionsSheet = false },
                            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            DownloadOptionsSheet(
                                viewModel = viewModel,
                                onDownloadTriggered = {
                                    showDownloadOptionsSheet = false
                                    navController.navigate("downloads") {
                                        launchSingleTop = true
                                    }
                                },
                                onDismiss = { showDownloadOptionsSheet = false }
                            )
                        }
                    }
                }
            }
        }
    }
}
