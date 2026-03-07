package com.example.flashcards.ui.navigation

sealed class Screen(val route: String) {
    data object DeckList : Screen("decks")

    data object DeckDetail : Screen("deck/{deckId}") {
        fun route(deckId: Long) = "deck/$deckId"
    }

    data object AddCard : Screen("deck/{deckId}/add") {
        fun route(deckId: Long) = "deck/$deckId/add"
    }

    data object ReviewModeSelect : Screen("deck/{deckId}/review_select") {
        fun route(deckId: Long) = "deck/$deckId/review_select"
    }

    data object UnifiedReview : Screen("deck/{deckId}/review/{mode}") {
        fun route(deckId: Long, mode: String) = "deck/$deckId/review/$mode"
    }

    data object Browse : Screen("deck/{deckId}/browse?startIndex={startIndex}") {
        fun route(deckId: Long, startIndex: Int = 0) = "deck/$deckId/browse?startIndex=$startIndex"
    }
}
