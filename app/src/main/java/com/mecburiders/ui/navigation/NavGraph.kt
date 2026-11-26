package com.mecburiders.ui.navigation

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.mecburiders.AppContainer
import com.mecburiders.ui.home.HomeScreen
import com.mecburiders.ui.home.HomeViewModel
import com.mecburiders.ui.session_edit.SessionEditScreen
import com.mecburiders.ui.session_edit.SessionEditViewModel

@Composable
fun MecburiDersNavGraph(container: AppContainer) {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = "home") {
        composable("home") {
            val vm: HomeViewModel = viewModel(
                factory = HomeViewModel.factory(
                    container.sessionRepository,
                    container.settingsDataStore
                )
            )
            HomeScreen(
                viewModel = vm,
                onAddSessionClick = { navController.navigate("session_edit?sessionId=-1") },
                onEditSessionClick = { id -> navController.navigate("session_edit?sessionId=$id") }
            )
        }

        composable(
            route = "session_edit?sessionId={sessionId}",
            arguments = listOf(navArgument("sessionId") {
                type = NavType.LongType
                defaultValue = -1L
            })
        ) { backStackEntry ->
            val rawId = backStackEntry.arguments?.getLong("sessionId") ?: -1L
            val sessionId = rawId.takeIf { it > 0L }
            val vm: SessionEditViewModel = viewModel(
                factory = SessionEditViewModel.factory(
                    container.sessionRepository,
                    sessionId
                )
            )
            SessionEditScreen(
                viewModel = vm,
                onBack = { navController.popBackStack() }
            )
        }
    }
}
