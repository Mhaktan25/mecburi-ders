package com.mecburiders.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.mecburiders.AppContainer
import com.mecburiders.ui.focus.FocusScreen
import com.mecburiders.ui.home.HomeScreen
import com.mecburiders.ui.home.HomeViewModel
import com.mecburiders.ui.penalty.PenaltySetupScreen
import com.mecburiders.ui.quiz.QuizScreen
import com.mecburiders.ui.quiz.QuizViewModel
import com.mecburiders.ui.session_edit.SessionEditScreen
import com.mecburiders.ui.session_edit.SessionEditViewModel
import com.mecburiders.ui.settings.SettingsScreen

@Composable
fun MecburiDersNavGraph(
    container: AppContainer,
    openFocusTrigger: Int
) {
    val navController = rememberNavController()

    LaunchedEffect(openFocusTrigger) {
        if (openFocusTrigger > 0) {
            navController.navigate("focus") {
                launchSingleTop = true
            }
        }
    }

    NavHost(navController = navController, startDestination = "home") {
        composable("home") {
            val vm: HomeViewModel = viewModel(
                factory = HomeViewModel.factory(
                    container.sessionRepository,
                    container.quizRepository,
                    container.database.lockedAppDao(),
                    container.database.shameMessageDao(),
                    container.settingsDataStore,
                    container.secureKeyStorage
                )
            )
            HomeScreen(
                viewModel = vm,
                onAddSessionClick = { navController.navigate("session_edit?sessionId=-1") },
                onEditSessionClick = { id -> navController.navigate("session_edit?sessionId=$id") },
                onOpenFocusScreen = {
                    navController.navigate("focus") {
                        launchSingleTop = true
                    }
                },
                onOpenQuizScreen = { sessionId ->
                    navController.navigate("quiz/$sessionId") {
                        launchSingleTop = true
                    }
                },
                onOpenPenaltySetup = {
                    navController.navigate("penalty_setup") {
                        launchSingleTop = true
                    }
                },
                onOpenSettingsClick = {
                    navController.navigate("settings") {
                        launchSingleTop = true
                    }
                }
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
                    container.quizRepository,
                    container.pdfPageExtractor,
                    sessionId
                )
            )
            SessionEditScreen(
                viewModel = vm,
                onBack = { navController.popBackStack() }
            )
        }

        composable("focus") {
            FocusScreen(
                onProceedToQuiz = { sessionId ->
                    navController.navigate("quiz/$sessionId") {
                        popUpTo("home") { inclusive = false }
                        launchSingleTop = true
                    }
                },
                onFinishToHome = {
                    navController.popBackStack("home", inclusive = false)
                }
            )
        }

        composable(
            route = "quiz/{sessionId}",
            arguments = listOf(navArgument("sessionId") { type = NavType.LongType })
        ) { backStackEntry ->
            val sessionId = backStackEntry.arguments?.getLong("sessionId") ?: -1L
            val vm: QuizViewModel = viewModel(
                factory = QuizViewModel.factory(
                    container.quizRepository,
                    sessionId
                )
            )
            QuizScreen(
                viewModel = vm,
                onDone = {
                    navController.popBackStack("home", inclusive = false)
                }
            )
        }

        composable("penalty_setup") {
            PenaltySetupScreen(
                lockedAppDao = container.database.lockedAppDao(),
                shameMessageDao = container.database.shameMessageDao(),
                settingsDataStore = container.settingsDataStore,
                penaltyExecutor = container.penaltyExecutor,
                onBack = { navController.popBackStack() }
            )
        }

        composable("settings") {
            SettingsScreen(
                settingsDataStore = container.settingsDataStore,
                secureKeyStorage = container.secureKeyStorage,
                onBack = { navController.popBackStack() }
            )
        }
    }
}
