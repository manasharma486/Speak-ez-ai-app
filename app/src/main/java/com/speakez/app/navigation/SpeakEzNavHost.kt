package com.speakez.app.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.ShowChart
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.speakez.feature.analysis.AnalysisScreen
import com.speakez.feature.auth.AuthScreen
import com.speakez.feature.home.HomeScreen
import com.speakez.feature.interview.InterviewLobbyScreen
import com.speakez.feature.interview.InterviewSessionScreen
import com.speakez.feature.progress.ProgressScreen
import com.speakez.feature.recording.RecordingScreen
import com.speakez.feature.settings.SettingsScreen

/**
 * Navigation routes for the app.
 */
object Routes {
    const val AUTH = "auth"
    const val HOME = "home"
    const val RECORDING = "recording/{sessionType}/{topic}/{prompt}"
    const val ANALYSIS = "analysis/{sessionId}"
    const val INTERVIEW_LOBBY = "interview_lobby"
    const val INTERVIEW_SESSION = "interview_session/{interviewId}"
    const val PROGRESS = "progress"
    const val SETTINGS = "settings"

    fun recording(sessionType: String, topic: String, prompt: String): String =
        "recording/$sessionType/$topic/$prompt"

    fun analysis(sessionId: String): String =
        "analysis/$sessionId"

    fun interviewSession(interviewId: String): String =
        "interview_session/$interviewId"
}

/**
 * Bottom navigation destinations.
 */
data class BottomNavItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

val bottomNavItems = listOf(
    BottomNavItem(Routes.HOME, "Home", Icons.Filled.Home, Icons.Outlined.Home),
    BottomNavItem(Routes.INTERVIEW_LOBBY, "Practice", Icons.Filled.Mic, Icons.Outlined.Mic),
    BottomNavItem(Routes.PROGRESS, "Progress", Icons.Filled.ShowChart, Icons.Outlined.ShowChart),
    BottomNavItem(Routes.SETTINGS, "Settings", Icons.Filled.Settings, Icons.Outlined.Settings),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpeakEzNavHost() {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    // Show bottom bar only on top-level destinations
    val showBottomBar = currentDestination?.hierarchy?.any { dest ->
        bottomNavItems.any { it.route == dest.route }
    } == true

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    bottomNavItems.forEach { item ->
                        val selected = currentDestination?.hierarchy?.any {
                            it.route == item.route
                        } == true

                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(item.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                    contentDescription = item.label
                                )
                            },
                            label = { Text(item.label) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.AUTH,
            modifier = Modifier.padding(innerPadding),
            enterTransition = {
                fadeIn(animationSpec = tween(300)) + slideIntoContainer(
                    AnimatedContentTransitionScope.SlideDirection.Start,
                    tween(300)
                )
            },
            exitTransition = {
                fadeOut(animationSpec = tween(300)) + slideOutOfContainer(
                    AnimatedContentTransitionScope.SlideDirection.Start,
                    tween(300)
                )
            },
            popEnterTransition = {
                fadeIn(animationSpec = tween(300)) + slideIntoContainer(
                    AnimatedContentTransitionScope.SlideDirection.End,
                    tween(300)
                )
            },
            popExitTransition = {
                fadeOut(animationSpec = tween(300)) + slideOutOfContainer(
                    AnimatedContentTransitionScope.SlideDirection.End,
                    tween(300)
                )
            }
        ) {
            composable(Routes.AUTH) {
                AuthScreen(
                    onAuthSuccess = {
                        navController.navigate(Routes.HOME) {
                            popUpTo(Routes.AUTH) { inclusive = true }
                        }
                    }
                )
            }

            composable(Routes.HOME) {
                HomeScreen(
                    onStartPractice = { sessionType, topic, prompt ->
                        navController.navigate(Routes.recording(sessionType, topic, prompt))
                    },
                    onStartInterview = {
                        navController.navigate(Routes.INTERVIEW_LOBBY)
                    },
                    onSessionClick = { sessionId ->
                        navController.navigate(Routes.analysis(sessionId))
                    }
                )
            }

            composable(Routes.RECORDING) { backStackEntry ->
                val sessionType = backStackEntry.arguments?.getString("sessionType") ?: "FREE_PRACTICE"
                val topic = backStackEntry.arguments?.getString("topic") ?: ""
                val prompt = backStackEntry.arguments?.getString("prompt") ?: ""

                RecordingScreen(
                    sessionType = sessionType,
                    topic = topic,
                    prompt = prompt,
                    onAnalysisComplete = { sessionId ->
                        navController.navigate(Routes.analysis(sessionId)) {
                            popUpTo(Routes.HOME)
                        }
                    },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(Routes.ANALYSIS) { backStackEntry ->
                val sessionId = backStackEntry.arguments?.getString("sessionId") ?: ""

                AnalysisScreen(
                    sessionId = sessionId,
                    onBack = { navController.popBackStack() },
                    onPracticeAgain = { navController.popBackStack(Routes.HOME, false) }
                )
            }

            composable(Routes.INTERVIEW_LOBBY) {
                InterviewLobbyScreen(
                    onStartInterview = { interviewId ->
                        navController.navigate(Routes.interviewSession(interviewId))
                    }
                )
            }

            composable(Routes.INTERVIEW_SESSION) { backStackEntry ->
                val interviewId = backStackEntry.arguments?.getString("interviewId") ?: ""

                InterviewSessionScreen(
                    interviewId = interviewId,
                    onComplete = { navController.popBackStack(Routes.INTERVIEW_LOBBY, false) },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(Routes.PROGRESS) {
                ProgressScreen()
            }

            composable(Routes.SETTINGS) {
                SettingsScreen(
                    onSignOut = {
                        navController.navigate(Routes.AUTH) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                )
            }
        }
    }
}
