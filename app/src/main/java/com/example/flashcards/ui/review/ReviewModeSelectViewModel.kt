package com.example.flashcards.ui.review

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.flashcards.data.local.dao.CardReviewStateDao
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class ModeCounts(val newCount: Int, val dueCount: Int)

@HiltViewModel
class ReviewModeSelectViewModel @Inject constructor(
    private val cardReviewStateDao: CardReviewStateDao,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    val deckId: Long = checkNotNull(savedStateHandle["deckId"])

    fun countsForMode(mode: ReviewMode): StateFlow<ModeCounts> {
        val now = System.currentTimeMillis()
        return combine(
            cardReviewStateDao.getNewCount(deckId, mode.name),
            cardReviewStateDao.getDueCount(deckId, mode.name, now)
        ) { newCount, dueCount ->
            ModeCounts(newCount, dueCount)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ModeCounts(0, 0))
    }
}
