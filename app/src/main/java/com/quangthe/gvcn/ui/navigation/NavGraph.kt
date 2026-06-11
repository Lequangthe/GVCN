package com.quangthe.gvcn.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.quangthe.gvcn.ui.screen.MainScreen
import com.quangthe.gvcn.ui.screen.PreviewScreen
import com.quangthe.gvcn.ui.viewmodel.ExcelViewModel

sealed class Screen(val route: String) {
    object Main : Screen("main")
    object Preview : Screen("preview")
}

@Composable
fun AppNavGraph(
    navController: NavHostController,
    viewModel: ExcelViewModel
) {
    NavHost(
        navController = navController,
        startDestination = Screen.Main.route
    ) {
        composable(Screen.Main.route) {
            MainScreen(
                viewModel = viewModel,
                onNavigateToPreview = {
                    navController.navigate(Screen.Preview.route)
                }
            )
        }
        composable(Screen.Preview.route) {
            val tableRows by viewModel.tableRows.collectAsState()

            LaunchedEffect(Unit) {
                if (tableRows.isEmpty()) {
                    viewModel.loadSession()
                }
            }

            if (tableRows.isEmpty()) return@composable

            PreviewScreen(
                viewModel = viewModel,
                onBack = {
                    navController.popBackStack()
                    viewModel.clearPreviewData()
                }
            )
        }
    }
}
