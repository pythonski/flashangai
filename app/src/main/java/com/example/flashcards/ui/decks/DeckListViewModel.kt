package com.example.flashcards.ui.decks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.flashcards.data.local.entity.Deck
import com.example.flashcards.data.repository.DeckRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class DeckListViewModel @Inject constructor(
    private val deckRepository: DeckRepository
) : ViewModel() {

    val decks: StateFlow<List<Deck>> = deckRepository.getAllDecks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun createDeck(name: String) {
        viewModelScope.launch { deckRepository.createDeck(name) }
    }

    fun renameDeck(deck: Deck, name: String) {
        viewModelScope.launch { deckRepository.update(deck.copy(name = name)) }
    }

    fun deleteDeck(deck: Deck) {
        viewModelScope.launch { deckRepository.delete(deck) }
    }
}
