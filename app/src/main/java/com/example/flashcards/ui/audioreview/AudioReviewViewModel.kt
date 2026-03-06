package com.example.flashcards.ui.audioreview

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.flashcards.data.local.entity.Flashcard
import com.example.flashcards.data.repository.FlashcardRepository
import com.example.flashcards.speech.SpeechRecognizerManager
import com.example.flashcards.speech.SpeechResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class AudioPromptMode {
    SHOW_CHARACTER,
    SHOW_ENGLISH
}

enum class AnswerResult {
    NONE,
    CORRECT,
    WRONG
}

data class AudioReviewUiState(
    val cards: List<Flashcard> = emptyList(),
    val currentIndex: Int = 0,
    val isLoading: Boolean = true,
    val promptMode: AudioPromptMode = AudioPromptMode.SHOW_CHARACTER,
    val isListening: Boolean = false,
    val recognizedText: String = "",
    val answerResult: AnswerResult = AnswerResult.NONE,
    val errorMessage: String? = null,
    val correctCount: Int = 0,
    val wrongCount: Int = 0
) {
    val currentCard: Flashcard? get() = cards.getOrNull(currentIndex)
    val isFinished: Boolean get() = !isLoading && (cards.isEmpty() || currentIndex >= cards.size)
    val progress: String get() = if (cards.isNotEmpty()) "${currentIndex + 1}/${cards.size}" else ""
}

@HiltViewModel
class AudioReviewViewModel @Inject constructor(
    private val flashcardRepository: FlashcardRepository,
    application: Application
) : ViewModel() {

    private val _uiState = MutableStateFlow(AudioReviewUiState())
    val uiState: StateFlow<AudioReviewUiState> = _uiState.asStateFlow()

    private val speechManager = SpeechRecognizerManager(application)

    init {
        loadCards()
        observeSpeechResults()
    }

    private fun loadCards() {
        viewModelScope.launch {
            val cards = flashcardRepository.getAllCards().first().shuffled()
            _uiState.update { it.copy(cards = cards, isLoading = false) }
        }
    }

    private fun observeSpeechResults() {
        viewModelScope.launch {
            speechManager.result.collect { result ->
                when (result) {
                    is SpeechResult.Idle -> {
                        _uiState.update { it.copy(isListening = false) }
                    }
                    is SpeechResult.Listening -> {
                        _uiState.update {
                            it.copy(
                                isListening = true,
                                answerResult = AnswerResult.NONE,
                                recognizedText = "",
                                errorMessage = null
                            )
                        }
                    }
                    is SpeechResult.Success -> {
                        handleRecognitionSuccess(result.candidates)
                    }
                    is SpeechResult.Error -> {
                        _uiState.update {
                            it.copy(
                                isListening = false,
                                errorMessage = result.message
                            )
                        }
                    }
                }
            }
        }
    }

    private fun handleRecognitionSuccess(candidates: List<String>) {
        val card = _uiState.value.currentCard ?: return
        val isCorrect = matchAnswer(candidates, card.traditional)

        _uiState.update {
            it.copy(
                isListening = false,
                recognizedText = candidates.firstOrNull() ?: "",
                answerResult = if (isCorrect) AnswerResult.CORRECT else AnswerResult.WRONG,
                correctCount = if (isCorrect) it.correctCount + 1 else it.correctCount,
                wrongCount = if (!isCorrect) it.wrongCount + 1 else it.wrongCount
            )
        }

        if (isCorrect) {
            viewModelScope.launch {
                delay(1000)
                advanceToNext()
            }
        }
    }

    fun startListening() {
        _uiState.update {
            it.copy(answerResult = AnswerResult.NONE, recognizedText = "", errorMessage = null)
        }
        speechManager.startListening()
    }

    fun skip() {
        _uiState.update { it.copy(wrongCount = it.wrongCount + 1) }
        advanceToNext()
    }

    fun retry() {
        _uiState.update {
            it.copy(answerResult = AnswerResult.NONE, recognizedText = "", errorMessage = null)
        }
        speechManager.reset()
    }

    fun togglePromptMode() {
        _uiState.update {
            it.copy(
                promptMode = if (it.promptMode == AudioPromptMode.SHOW_CHARACTER)
                    AudioPromptMode.SHOW_ENGLISH
                else
                    AudioPromptMode.SHOW_CHARACTER
            )
        }
    }

    fun restart() {
        _uiState.update {
            it.copy(
                cards = it.cards.shuffled(),
                currentIndex = 0,
                answerResult = AnswerResult.NONE,
                recognizedText = "",
                errorMessage = null,
                correctCount = 0,
                wrongCount = 0
            )
        }
        speechManager.reset()
    }

    private fun advanceToNext() {
        _uiState.update {
            it.copy(
                currentIndex = it.currentIndex + 1,
                answerResult = AnswerResult.NONE,
                recognizedText = "",
                errorMessage = null
            )
        }
        speechManager.reset()
    }

    override fun onCleared() {
        super.onCleared()
        speechManager.destroy()
    }

    companion object {
        fun matchAnswer(candidates: List<String>, expected: String): Boolean {
            val normalizedExpected = expected.normalize()
            return candidates.any { candidate ->
                val normalizedCandidate = candidate.normalize()
                normalizedCandidate == normalizedExpected ||
                    normalizedCandidate.contains(normalizedExpected) ||
                    normalizedExpected.contains(normalizedCandidate)
            }
        }

        private fun String.normalize(): String {
            return this.replace(Regex("[\\s\\p{Punct}\u3000-\u303F\uFF00-\uFFEF]"), "")
        }
    }
}
