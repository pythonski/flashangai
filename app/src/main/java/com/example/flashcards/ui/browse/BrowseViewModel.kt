package com.example.flashcards.ui.browse

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.flashcards.data.local.entity.Flashcard
import com.example.flashcards.data.repository.DeckRepository
import com.example.flashcards.data.repository.FlashcardRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import javax.inject.Inject

enum class SortOrder { DATE, PINYIN }

data class BrowseUiState(
    val cards: List<Flashcard> = emptyList(),
    val deckName: String = "",
    val currentIndex: Int = 0,
    val isLoading: Boolean = true,
    val sortOrder: SortOrder = SortOrder.DATE,
    val showCharacter: Boolean = true,
    val showPinyin: Boolean = true,
    val showEnglish: Boolean = true
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class BrowseViewModel @Inject constructor(
    private val flashcardRepository: FlashcardRepository,
    private val deckRepository: DeckRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val deckId: Long = checkNotNull(savedStateHandle["deckId"])

    private val _sortOrder = MutableStateFlow(SortOrder.DATE)
    private val _extras = MutableStateFlow(
        Triple(true, true, true) // showCharacter, showPinyin, showEnglish
    )

    private val deckName: StateFlow<String> = deckRepository.getDeckById(deckId)
        .flatMapLatest { deck ->
            kotlinx.coroutines.flow.flowOf(deck?.name ?: "")
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    private val cards: StateFlow<List<Flashcard>> = _sortOrder
        .flatMapLatest { order ->
            when (order) {
                SortOrder.DATE -> flashcardRepository.getCardsByDeck(deckId)
                SortOrder.PINYIN -> flashcardRepository.getCardsByDeckAlpha(deckId)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val startIndex: Int = savedStateHandle["startIndex"] ?: 0
    private val _currentIndex = MutableStateFlow(startIndex)

    val uiState: StateFlow<BrowseUiState> = combine(
        cards, deckName, _currentIndex, _sortOrder, _extras
    ) { cardList, name, idx, sort, extras ->
        BrowseUiState(
            cards = cardList,
            deckName = name,
            currentIndex = idx.coerceIn(0, (cardList.size - 1).coerceAtLeast(0)),
            isLoading = false,
            sortOrder = sort,
            showCharacter = extras.first,
            showPinyin = extras.second,
            showEnglish = extras.third
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), BrowseUiState())

    fun prev() {
        _currentIndex.update { (it - 1).coerceAtLeast(0) }
    }

    fun next() {
        _currentIndex.update { i ->
            (i + 1).coerceAtMost((cards.value.size - 1).coerceAtLeast(0))
        }
    }

    fun setSortOrder(order: SortOrder) {
        _sortOrder.value = order
        _currentIndex.value = 0
    }

    fun toggleShowCharacter() = _extras.update { it.copy(first = !it.first) }
    fun toggleShowPinyin() = _extras.update { it.copy(second = !it.second) }
    fun toggleShowEnglish() = _extras.update { it.copy(third = !it.third) }
}
