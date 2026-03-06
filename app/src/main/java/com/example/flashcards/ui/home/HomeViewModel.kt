package com.example.flashcards.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.flashcards.data.local.entity.Flashcard
import com.example.flashcards.data.repository.FlashcardRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val flashcardRepository: FlashcardRepository
) : ViewModel() {

    val flashcards: StateFlow<List<Flashcard>> = flashcardRepository.getAllCards()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val cardCount: StateFlow<Int> = flashcardRepository.getCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    fun deleteCard(card: Flashcard) {
        viewModelScope.launch {
            flashcardRepository.deleteCard(card)
        }
    }
}
