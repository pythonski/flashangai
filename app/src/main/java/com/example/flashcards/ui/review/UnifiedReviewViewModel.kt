package com.example.flashcards.ui.review

import android.app.Application
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.flashcards.data.local.entity.Flashcard
import com.example.flashcards.data.repository.FlashcardRepository
import com.example.flashcards.ink.InkModelManager
import com.example.flashcards.ink.InkRecognizer
import com.example.flashcards.speech.SpeechRecognizerManager
import com.example.flashcards.speech.SpeechResult
import com.example.flashcards.tts.TextToSpeechManager
import com.google.mlkit.vision.digitalink.Ink
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class ReviewMode {
    SAY_CHINESE, WRITE_CHAR, WRITE_ENGLISH, HEAR_WRITE_ENGLISH, HEAR_WRITE_CHAR
}

enum class InputState { WAITING, ACTIVE, SUBMITTED, ADVANCING }

enum class AnswerResult { NONE, CORRECT, WRONG }

data class UnifiedReviewUiState(
    val mode: ReviewMode,
    val cards: List<Flashcard> = emptyList(),
    val currentIndex: Int = 0,
    val isLoading: Boolean = true,
    val isModelReady: Boolean = false,
    val isModelDownloading: Boolean = false,
    val isSpeaking: Boolean = false,
    val inputState: InputState = InputState.WAITING,
    val isListening: Boolean = false,
    val recognizedText: String = "",
    val typedText: String = "",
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
class UnifiedReviewViewModel @Inject constructor(
    private val flashcardRepository: FlashcardRepository,
    private val inkModelManager: InkModelManager,
    private val inkRecognizer: InkRecognizer,
    application: Application,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val deckId: Long = checkNotNull(savedStateHandle["deckId"])
    val mode: ReviewMode = ReviewMode.valueOf(checkNotNull(savedStateHandle["mode"]))

    private val _uiState = MutableStateFlow(UnifiedReviewUiState(mode = mode))
    val uiState: StateFlow<UnifiedReviewUiState> = _uiState.asStateFlow()

    private val speechManager = SpeechRecognizerManager(application)
    private val ttsManager = TextToSpeechManager(application)
    private var recognitionJob: Job? = null

    init {
        loadCards()
        if (mode == ReviewMode.WRITE_CHAR || mode == ReviewMode.HEAR_WRITE_CHAR) {
            ensureModelDownloaded()
        }
        if (mode == ReviewMode.SAY_CHINESE) {
            observeSpeech()
        }
        if (mode == ReviewMode.HEAR_WRITE_ENGLISH || mode == ReviewMode.HEAR_WRITE_CHAR) {
            observeTts()
        }
    }

    private fun loadCards() {
        viewModelScope.launch {
            val cards = flashcardRepository.getCardsByDeck(deckId).first().shuffled()
            _uiState.update { it.copy(cards = cards, isLoading = false) }
        }
    }

    private fun ensureModelDownloaded() {
        _uiState.update { it.copy(isModelDownloading = true) }
        inkModelManager.ensureModelDownloaded()
            .addOnSuccessListener {
                _uiState.update { it.copy(isModelReady = true, isModelDownloading = false) }
            }
            .addOnFailureListener { e ->
                _uiState.update {
                    it.copy(
                        isModelDownloading = false,
                        errorMessage = "Failed to download model: ${e.message}"
                    )
                }
            }
    }

    fun retryDownload() = ensureModelDownloaded()

    private fun observeSpeech() {
        viewModelScope.launch {
            speechManager.result.collect { result ->
                when (result) {
                    is SpeechResult.Idle -> _uiState.update { it.copy(isListening = false) }
                    is SpeechResult.Listening -> _uiState.update {
                        it.copy(isListening = true, answerResult = AnswerResult.NONE, recognizedText = "", errorMessage = null)
                    }
                    is SpeechResult.Success -> handleSpeechResult(result.candidates)
                    is SpeechResult.Error -> _uiState.update {
                        it.copy(isListening = false, errorMessage = result.message)
                    }
                }
            }
        }
    }

    private fun observeTts() {
        viewModelScope.launch {
            ttsManager.state.collect { state ->
                _uiState.update { it.copy(isSpeaking = state is com.example.flashcards.tts.TtsState.Speaking) }
            }
        }
    }

    private fun handleSpeechResult(candidates: List<String>) {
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
                advanceCard()
            }
        }
    }

    fun startListening() {
        _uiState.update { it.copy(answerResult = AnswerResult.NONE, recognizedText = "", errorMessage = null) }
        speechManager.startListening()
    }

    fun retryListening() {
        _uiState.update { it.copy(answerResult = AnswerResult.NONE, recognizedText = "", errorMessage = null) }
        speechManager.reset()
    }

    fun onStrokeFinished(ink: Ink) {
        recognitionJob?.cancel()
        recognitionJob = viewModelScope.launch {
            delay(800)
            recognizeHandwriting(ink)
        }
    }

    private fun recognizeHandwriting(ink: Ink) {
        if (ink.strokes.isEmpty()) return
        _uiState.update { it.copy(inputState = InputState.ACTIVE) }
        inkRecognizer.recognize(ink)
            .addOnSuccessListener { result ->
                val card = _uiState.value.currentCard ?: return@addOnSuccessListener
                val candidates = result.candidates.map { it.text }
                val isCorrect = candidates.any { it == card.traditional || it == card.simplified }
                _uiState.update {
                    it.copy(
                        inputState = InputState.WAITING,
                        recognizedText = candidates.firstOrNull() ?: "",
                        answerResult = if (isCorrect) AnswerResult.CORRECT else AnswerResult.WRONG,
                        correctCount = if (isCorrect) it.correctCount + 1 else it.correctCount,
                        wrongCount = if (!isCorrect) it.wrongCount + 1 else it.wrongCount
                    )
                }
                if (isCorrect) {
                    viewModelScope.launch {
                        delay(1000)
                        advanceCard()
                    }
                }
            }
            .addOnFailureListener { e ->
                _uiState.update {
                    it.copy(inputState = InputState.WAITING, errorMessage = "Recognition failed: ${e.message}")
                }
            }
    }

    fun onClear() {
        recognitionJob?.cancel()
        _uiState.update {
            it.copy(inputState = InputState.WAITING, recognizedText = "", answerResult = AnswerResult.NONE, errorMessage = null)
        }
    }

    fun onCardShown() {
        if (mode == ReviewMode.HEAR_WRITE_ENGLISH || mode == ReviewMode.HEAR_WRITE_CHAR) {
            _uiState.value.currentCard?.let { ttsManager.speak(it.traditional) }
        }
    }

    fun replayTts() {
        _uiState.value.currentCard?.let { ttsManager.speak(it.traditional) }
    }

    fun onTypedTextChanged(text: String) {
        _uiState.update { it.copy(typedText = text) }
    }

    fun onCheckAnswer() {
        _uiState.update { it.copy(inputState = InputState.SUBMITTED) }
    }

    fun onSelfGrade(correct: Boolean) {
        _uiState.update {
            it.copy(
                correctCount = if (correct) it.correctCount + 1 else it.correctCount,
                wrongCount = if (!correct) it.wrongCount + 1 else it.wrongCount
            )
        }
        advanceCard()
    }

    private fun advanceCard() {
        _uiState.update {
            it.copy(
                currentIndex = it.currentIndex + 1,
                inputState = InputState.WAITING,
                answerResult = AnswerResult.NONE,
                recognizedText = "",
                typedText = "",
                errorMessage = null
            )
        }
        speechManager.reset()
    }

    override fun onCleared() {
        super.onCleared()
        speechManager.destroy()
        ttsManager.destroy()
    }

    private fun matchAnswer(candidates: List<String>, expected: String): Boolean {
        val norm = expected.normalize()
        return candidates.any { it.normalize().let { c -> c == norm || c.contains(norm) || norm.contains(c) } }
    }

    private fun String.normalize(): String =
        replace(Regex("[\\s\\p{Punct}\u3000-\u303F\uFF00-\uFFEF]"), "")
}
