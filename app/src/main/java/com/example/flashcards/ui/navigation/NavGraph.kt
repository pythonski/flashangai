package com.example.flashcards.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.example.flashcards.ui.addcard.AddCardScreen
import com.example.flashcards.ui.home.HomeScreen
import com.example.flashcards.ui.audioreview.AudioReviewScreen
import com.example.flashcards.ui.review.ReviewScreen

@Composable
fun NavGraph(navController: NavHostController) {
    NavHost(navController = navController, startDestination = Screen.Home.route) {
        composable(Screen.Home.route) {
            HomeScreen(navController = navController)
        }
        composable(Screen.AddCard.route) {
            AddCardScreen(navController = navController)
        }
        composable(Screen.Review.route) {
            ReviewScreen(navController = navController)
        }
        composable(Screen.AudioReview.route) {
            AudioReviewScreen(navController = navController)
        }
    }
}
