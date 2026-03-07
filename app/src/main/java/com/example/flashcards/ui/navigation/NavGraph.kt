package com.example.flashcards.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.flashcards.ui.addcard.AddCardScreen
import com.example.flashcards.ui.browse.BrowseScreen
import com.example.flashcards.ui.decks.DeckDetailScreen
import com.example.flashcards.ui.decks.DeckListScreen
import com.example.flashcards.ui.review.ReviewModeSelectScreen
import com.example.flashcards.ui.review.UnifiedReviewScreen

@Composable
fun NavGraph(navController: NavHostController) {
    NavHost(navController = navController, startDestination = Screen.DeckList.route) {

        composable(Screen.DeckList.route) {
            DeckListScreen(navController = navController)
        }

        composable(
            route = Screen.DeckDetail.route,
            arguments = listOf(navArgument("deckId") { type = NavType.LongType })
        ) {
            DeckDetailScreen(navController = navController)
        }

        composable(
            route = Screen.AddCard.route,
            arguments = listOf(navArgument("deckId") { type = NavType.LongType })
        ) {
            AddCardScreen(navController = navController)
        }

        composable(
            route = Screen.ReviewModeSelect.route,
            arguments = listOf(navArgument("deckId") { type = NavType.LongType })
        ) { backStackEntry ->
            val deckId = backStackEntry.arguments?.getLong("deckId") ?: 1L
            ReviewModeSelectScreen(deckId = deckId, navController = navController)
        }

        composable(
            route = Screen.UnifiedReview.route,
            arguments = listOf(
                navArgument("deckId") { type = NavType.LongType },
                navArgument("mode") { type = NavType.StringType }
            )
        ) {
            UnifiedReviewScreen(navController = navController)
        }

        composable(
            route = Screen.Browse.route,
            arguments = listOf(
                navArgument("deckId") { type = NavType.LongType },
                navArgument("startIndex") { type = NavType.IntType; defaultValue = 0 }
            )
        ) {
            BrowseScreen(navController = navController)
        }
    }
}
