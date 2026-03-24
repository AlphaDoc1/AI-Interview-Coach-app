package com.example.aiinterviewcoach.navigation

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.aiinterviewcoach.ui.aptitude.AptitudeScreen
import com.example.aiinterviewcoach.ui.auth.LoginScreen
import com.example.aiinterviewcoach.ui.auth.RegisterScreen
import com.example.aiinterviewcoach.ui.coding.CodingScreen
import com.example.aiinterviewcoach.ui.interview.InterviewScreen
import com.example.aiinterviewcoach.ui.results.ResultsScreen
import com.example.aiinterviewcoach.ui.setup.SetupScreen

object Routes {
    const val LOGIN = "login"
    const val REGISTER = "register"
    const val SETUP = "setup"
    const val APTITUDE = "aptitude/{sessionId}"
    const val CODING = "coding/{sessionId}"
    const val INTERVIEW = "interview/{sessionId}"
    const val RESULTS = "results/{sessionId}"

    fun aptitude(sessionId: String) = "aptitude/$sessionId"
    fun coding(sessionId: String) = "coding/$sessionId"
    fun interview(sessionId: String) = "interview/$sessionId"
    fun results(sessionId: String) = "results/$sessionId"
}

@Composable
fun NavGraph() {
    val navController = rememberNavController()
    val sessionViewModel: SessionViewModel = viewModel()

    NavHost(
        navController = navController,
        startDestination = Routes.LOGIN,
        enterTransition = { fadeIn(animationSpec = tween(300)) + slideInHorizontally(initialOffsetX = { 300 }) },
        exitTransition = { fadeOut(animationSpec = tween(300)) + slideOutHorizontally(targetOffsetX = { -300 }) },
        popEnterTransition = { fadeIn(animationSpec = tween(300)) + slideInHorizontally(initialOffsetX = { -300 }) },
        popExitTransition = { fadeOut(animationSpec = tween(300)) + slideOutHorizontally(targetOffsetX = { 300 }) }
    ) {
        composable(Routes.LOGIN) {
            LoginScreen(
                onNavigateToRegister = {
                    navController.navigate(Routes.REGISTER)
                },
                onLoginSuccess = {
                    navController.navigate(Routes.SETUP) {
                        popUpTo(Routes.LOGIN) { inclusive = true }
                    }
                },
                sessionViewModel = sessionViewModel
            )
        }

        composable(Routes.REGISTER) {
            RegisterScreen(
                onNavigateToLogin = {
                    navController.popBackStack()
                },
                onRegisterSuccess = {
                    navController.navigate(Routes.SETUP) {
                        popUpTo(Routes.LOGIN) { inclusive = true }
                    }
                },
                sessionViewModel = sessionViewModel
            )
        }

        composable(Routes.SETUP) {
            SetupScreen(
                sessionViewModel = sessionViewModel,
                onStartSession = { sessionId ->
                    navController.navigate(Routes.aptitude(sessionId)) {
                        popUpTo(Routes.SETUP) { inclusive = true }
                    }
                },
                onResumeSession = { sessionId, lastRound ->
                    val route = when (lastRound) {
                        "aptitude" -> Routes.aptitude(sessionId)
                        "coding" -> Routes.coding(sessionId)
                        "interview" -> Routes.interview(sessionId)
                        "results" -> Routes.results(sessionId)
                        else -> Routes.aptitude(sessionId)
                    }
                    navController.navigate(route)
                }
            )
        }

        composable(
            route = Routes.APTITUDE,
            arguments = listOf(navArgument("sessionId") { type = NavType.StringType })
        ) { backStackEntry ->
            val sessionId = backStackEntry.arguments?.getString("sessionId") ?: ""
            AptitudeScreen(
                sessionId = sessionId,
                sessionViewModel = sessionViewModel,
                onRoundComplete = {
                    navController.navigate(Routes.coding(sessionId)) {
                        popUpTo(Routes.aptitude(sessionId)) { inclusive = true }
                    }
                }
            )
        }

        composable(
            route = Routes.CODING,
            arguments = listOf(navArgument("sessionId") { type = NavType.StringType })
        ) { backStackEntry ->
            val sessionId = backStackEntry.arguments?.getString("sessionId") ?: ""
            CodingScreen(
                sessionId = sessionId,
                sessionViewModel = sessionViewModel,
                onRoundComplete = {
                    navController.navigate(Routes.interview(sessionId)) {
                        popUpTo(Routes.coding(sessionId)) { inclusive = true }
                    }
                }
            )
        }

        composable(
            route = Routes.INTERVIEW,
            arguments = listOf(navArgument("sessionId") { type = NavType.StringType })
        ) { backStackEntry ->
            val sessionId = backStackEntry.arguments?.getString("sessionId") ?: ""
            InterviewScreen(
                sessionId = sessionId,
                sessionViewModel = sessionViewModel,
                onInterviewComplete = {
                    navController.navigate(Routes.results(sessionId)) {
                        popUpTo(Routes.interview(sessionId)) { inclusive = true }
                    }
                }
            )
        }

        composable(
            route = Routes.RESULTS,
            arguments = listOf(navArgument("sessionId") { type = NavType.StringType })
        ) { backStackEntry ->
            val sessionId = backStackEntry.arguments?.getString("sessionId") ?: ""
            ResultsScreen(
                sessionId = sessionId,
                sessionViewModel = sessionViewModel,
                onRestart = {
                    sessionViewModel.clearSession()
                    navController.navigate(Routes.SETUP) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }
    }
}
