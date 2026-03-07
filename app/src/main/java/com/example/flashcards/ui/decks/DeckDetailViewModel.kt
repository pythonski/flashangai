package com.example.flashcards.ui.decks

import android.app.Application
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.flashcards.data.local.entity.Deck
import com.example.flashcards.data.local.entity.Flashcard
import com.example.flashcards.data.repository.DeckRepository
import com.example.flashcards.data.repository.FlashcardRepository
import com.example.flashcards.tts.TextToSpeechManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class DeckDetailViewModel @Inject constructor(
    private val flashcardRepository: FlashcardRepository,
    private val deckRepository: DeckRepository,
    application: Application,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    val deckId: Long = checkNotNull(savedStateHandle["deckId"])

    private val ttsManager = TextToSpeechManager(application)

    val deck: StateFlow<Deck?> = deckRepository.getDeckById(deckId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val cards: StateFlow<List<Flashcard>> = flashcardRepository.getCardsByDeck(deckId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun deleteCard(card: Flashcard) {
        viewModelScope.launch { flashcardRepository.deleteCard(card) }
    }

    fun renameDeck(name: String) {
        val current = deck.value ?: return
        viewModelScope.launch { deckRepository.update(current.copy(name = name)) }
    }

    fun speak(text: String) {
        ttsManager.speak(text)
    }

    override fun onCleared() {
        super.onCleared()
        ttsManager.destroy()
    }
}
