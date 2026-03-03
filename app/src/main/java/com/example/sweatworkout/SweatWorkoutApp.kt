package com.example.sweatworkout

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.sweatworkout.ui.player.PlayerScreen
import com.example.sweatworkout.ui.selection.SelectionScreen
import com.example.sweatworkout.ui.summary.SummaryScreen

@Composable
fun SweatWorkoutApp(modifier: Modifier = Modifier) {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = Routes.Select,
        modifier = modifier
    ) {
        composable(Routes.Select) {
            SelectionScreen(
                onStart = { type ->
                    navController.navigate(Routes.player(type.name))
                }
            )
        }

        composable(
            route = Routes.PlayerPattern,
            arguments = listOf(navArgument(Routes.ArgType) { type = NavType.StringType })
        ) {
            PlayerScreen(
                onFinished = { plannedMs, actualMs ->
                    navController.navigate(Routes.summary(plannedMs, actualMs)) {
                        popUpTo(Routes.Select) { inclusive = false }
                    }
                },
                onBackToHome = {
                    navController.popBackStack(Routes.Select, inclusive = false)
                }
            )
        }

        composable(
            route = Routes.SummaryPattern,
            arguments = listOf(
                navArgument(Routes.ArgPlannedMs) { type = NavType.LongType },
                navArgument(Routes.ArgActualMs) { type = NavType.LongType },
            )
        ) { backStackEntry ->
            val planned = backStackEntry.arguments?.getLong(Routes.ArgPlannedMs) ?: 0L
            val actual = backStackEntry.arguments?.getLong(Routes.ArgActualMs) ?: 0L
            SummaryScreen(
                plannedMs = planned,
                actualMs = actual,
                onAutoBackHome = {
                    navController.popBackStack(Routes.Select, inclusive = false)
                }
            )
        }
    }
}

object Routes {
    const val Select = "select"

    const val ArgType = "type"
    const val PlayerPattern = "player/{$ArgType}"
    fun player(type: String) = "player/$type"

    const val ArgPlannedMs = "plannedMs"
    const val ArgActualMs = "actualMs"
    const val SummaryPattern = "summary/{$ArgPlannedMs}/{$ArgActualMs}"
    fun summary(plannedMs: Long, actualMs: Long) = "summary/$plannedMs/$actualMs"
}

