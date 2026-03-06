package com.example.flashcards.ui.review

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.flashcards.data.local.entity.Flashcard
import com.example.flashcards.data.repository.FlashcardRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ReviewUiState(
    val cards: List<Flashcard> = emptyList(),
    val currentIndex: Int = 0,
    val isLoading: Boolean = true
) {
    val currentCard: Flashcard? get() = cards.getOrNull(currentIndex)
    val isFinished: Boolean get() = !isLoading && (cards.isEmpty() || currentIndex >= cards.size)
    val progress: String get() = if (cards.isNotEmpty()) "${currentIndex + 1}/${cards.size}" else ""
}

@HiltViewModel
class ReviewViewModel @Inject constructor(
    private val flashcardRepository: FlashcardRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ReviewUiState())
    val uiState: StateFlow<ReviewUiState> = _uiState.asStateFlow()

    init {
        loadCards()
    }

    private fun loadCards() {
        viewModelScope.launch {
            val cards = flashcardRepository.getAllCards().first().shuffled()
            _uiState.update { it.copy(cards = cards, isLoading = false) }
        }
    }

    fun nextCard() {
        _uiState.update { it.copy(currentIndex = it.currentIndex + 1) }
    }

    fun restart() {
        _uiState.update {
            it.copy(
                cards = it.cards.shuffled(),
                currentIndex = 0
            )
        }
    }
}
