package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.UploadScreen
import com.example.ui.screens.ViewGateScreen
import com.example.ui.theme.PyClimaTheme
import com.example.viewmodel.PyClimaViewModel
import kotlinx.serialization.Serializable

@Serializable
data object SplashRoute

@Serializable
data object GateRoute

@Serializable
data object UploadRoute

@Serializable
data object DashboardRoute

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            PyClimaTheme {
                PyClimaAppRoot()
            }
        }
    }
}

@Composable
private fun PyClimaAppRoot(viewModel: PyClimaViewModel = viewModel()) {
    val navController = rememberNavController()
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.uploadUris(uris)
        }
    }

    val openFilePicker: () -> Unit = {
        filePickerLauncher.launch(arrayOf("*/*"))
    }

    // Automatically route between Upload and Dashboard when dataset session state changes
    LaunchedEffect(state.hasDatasets, state.viewGatePassed) {
        if (!state.viewGatePassed) return@LaunchedEffect
        if (state.hasDatasets) {
            navController.navigate(DashboardRoute) {
                popUpTo(UploadRoute) { inclusive = true }
                launchSingleTop = true
            }
        } else {
            val currentRoute = navController.currentDestination?.route
            if (currentRoute?.contains("DashboardRoute") == true) {
                navController.navigate(UploadRoute) {
                    popUpTo(DashboardRoute) { inclusive = true }
                    launchSingleTop = true
                }
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = SplashRoute
    ) {
        composable<SplashRoute> {
            SplashScreen(
                onLaunch = {
                    val target: Any = when {
                        !state.viewGatePassed -> GateRoute
                        state.hasDatasets -> DashboardRoute
                        else -> UploadRoute
                    }
                    navController.navigate(target) {
                        popUpTo(SplashRoute) { inclusive = true }
                    }
                }
            )
        }

        composable<GateRoute> {
            ViewGateScreen(
                selectedMode = state.viewMode,
                onSelectMode = { viewModel.setViewMode(it) },
                onProceed = {
                    viewModel.proceedPastGate()
                    val dest: Any = if (state.hasDatasets) DashboardRoute else UploadRoute
                    navController.navigate(dest) {
                        popUpTo(GateRoute) { inclusive = true }
                    }
                }
            )
        }

        composable<UploadRoute> {
            UploadScreen(
                state = state,
                onPickFiles = openFilePicker,
                onUpdateApiUrl = { viewModel.setApiBaseUrl(it) },
                onRefreshHealth = { viewModel.checkHealth() },
                onSwitchView = {
                    viewModel.switchView()
                    navController.navigate(GateRoute) {
                        popUpTo(UploadRoute) { inclusive = true }
                    }
                }
            )
        }

        composable<DashboardRoute> {
            DashboardScreen(
                viewModel = viewModel,
                onPickFiles = openFilePicker,
                onSwitchView = {
                    viewModel.switchView()
                    navController.navigate(GateRoute) {
                        popUpTo(DashboardRoute) { inclusive = true }
                    }
                }
            )
        }
    }
}
