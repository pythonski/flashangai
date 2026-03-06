package com.example.flashcards.ui.navigation

sealed class Screen(val route: String) {
    data object Home : Screen("home")
    data object AddCard : Screen("add_card")
    data object Review : Screen("review")
    data object AudioReview : Screen("audio_review")
}
