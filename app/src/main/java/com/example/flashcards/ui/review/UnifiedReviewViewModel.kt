package com.example.flashcards.ui.review

import android.app.Application
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.flashcards.data.local.dao.CardReviewStateDao
import com.example.flashcards.data.local.dao.FlashcardDao
import com.example.flashcards.data.local.entity.CardReviewState
import com.example.flashcards.data.local.entity.Flashcard
import com.example.flashcards.data.srs.AutoGrader
import com.example.flashcards.data.srs.SrsAlgorithm
import com.example.flashcards.data.srs.SrsCardState
import com.example.flashcards.data.srs.SrsGrade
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
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class ReviewMode {
    SAY_CHINESE, WRITE_CHAR, WRITE_ENGLISH, HEAR_WRITE_ENGLISH, HEAR_WRITE_CHAR
}

enum class InputState { WAITING, ACTIVE, REVEALED }

enum class AnswerResult { NONE, CORRECT, WRONG }

data class ReviewQueueItem(
    val flashcard: Flashcard,
    val reviewState: CardReviewState
)

data class UnifiedReviewUiState(
    val mode: ReviewMode,
    val currentCard: Flashcard? = null,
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
    val autoGradeLabel: String? = null,
    val completedCount: Int = 0,
    val remainingCount: Int = 0,
    val againCount: Int = 0,
    val hardCount: Int = 0,
    val goodCount: Int = 0,
    val easyCount: Int = 0
) {
    val isFinished: Boolean get() = !isLoading && currentCard == null
    val progress: String
        get() = if (remainingCount > 0) "${completedCount + 1} (${remainingCount} left)" else ""
    val isAutoGraded: Boolean
        get() = mode in listOf(ReviewMode.SAY_CHINESE, ReviewMode.WRITE_CHAR, ReviewMode.HEAR_WRITE_CHAR)
}

@HiltViewModel
class UnifiedReviewViewModel @Inject constructor(
    private val flashcardDao: FlashcardDao,
    private val cardReviewStateDao: CardReviewStateDao,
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
    private var autoAdvanceJob: Job? = null

    private val queue = mutableListOf<ReviewQueueItem>()
    private var cardShownAt: Long = 0L
    private var attemptCount: Int = 0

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
            val now = System.currentTimeMillis()

            val dueLearning = cardReviewStateDao.getDueLearningStates(deckId, mode.name, now)
            val dueReview = cardReviewStateDao.getDueReviewStates(deckId, mode.name, now)
            val newCardIds = cardReviewStateDao.getNewCardIds(deckId, mode.name)

            val allIds = (dueLearning + dueReview).map { it.flashcardId } + newCardIds
            val flashcardsById = allIds.distinct().mapNotNull { flashcardDao.getById(it) }.associateBy { it.id }

            for (state in dueLearning) {
                flashcardsById[state.flashcardId]?.let { queue.add(ReviewQueueItem(it, state)) }
            }
            for (state in dueReview) {
                flashcardsById[state.flashcardId]?.let { queue.add(ReviewQueueItem(it, state)) }
            }
            for (cardId in newCardIds) {
                flashcardsById[cardId]?.let { card ->
                    queue.add(ReviewQueueItem(card, CardReviewState(flashcardId = card.id, reviewMode = mode.name)))
                }
            }

            showCurrentCard()
            _uiState.update { it.copy(isLoading = false) }
        }
    }

    private fun showCurrentCard() {
        autoAdvanceJob?.cancel()
        cardShownAt = System.currentTimeMillis()
        attemptCount = 0
        val item = queue.firstOrNull()
        _uiState.update {
            it.copy(
                currentCard = item?.flashcard,
                remainingCount = queue.size,
                inputState = InputState.WAITING,
                answerResult = AnswerResult.NONE,
                recognizedText = "",
                typedText = "",
                errorMessage = null,
                autoGradeLabel = null
            )
        }
    }

    // --- Grading & advancing ---

    private fun gradeAndReveal(grade: SrsGrade, label: String, answerResult: AnswerResult, recognizedText: String = "") {
        val item = queue.removeFirstOrNull() ?: return

        val nextState = SrsAlgorithm.computeNextState(item.reviewState, grade)
        viewModelScope.launch {
            if (item.reviewState.id == 0L) {
                cardReviewStateDao.insert(nextState)
            } else {
                cardReviewStateDao.update(nextState)
            }
        }

        // Re-queue on AGAIN for learning/relearning cards
        val srsState = SrsCardState.valueOf(nextState.srsState)
        if (grade == SrsGrade.AGAIN && (srsState == SrsCardState.LEARNING || srsState == SrsCardState.RELEARNING)) {
            val insertPos = minOf(5, queue.size)
            viewModelScope.launch {
                val savedState = cardReviewStateDao.getState(item.flashcard.id, mode.name)
                if (savedState != null) {
                    queue.add(insertPos, ReviewQueueItem(item.flashcard, savedState))
                    _uiState.update { it.copy(remainingCount = queue.size) }
                }
            }
        }

        _uiState.update {
            it.copy(
                inputState = InputState.REVEALED,
                answerResult = answerResult,
                autoGradeLabel = label,
                recognizedText = recognizedText,
                completedCount = it.completedCount + 1,
                againCount = if (grade == SrsGrade.AGAIN) it.againCount + 1 else it.againCount,
                hardCount = if (grade == SrsGrade.HARD) it.hardCount + 1 else it.hardCount,
                goodCount = if (grade == SrsGrade.GOOD) it.goodCount + 1 else it.goodCount,
                easyCount = if (grade == SrsGrade.EASY) it.easyCount + 1 else it.easyCount
            )
        }

        speechManager.reset()

        // Auto-advance for non-AGAIN grades; AGAIN shows answer until user taps Next
        if (grade != SrsGrade.AGAIN) {
            autoAdvanceJob = viewModelScope.launch {
                delay(1500)
                showCurrentCard()
            }
        }
    }

    fun onNext() {
        showCurrentCard()
    }

    // --- Give up (auto-graded modes) ---

    fun onGiveUp() {
        gradeAndReveal(SrsGrade.AGAIN, "Again", AnswerResult.WRONG)
    }

    // --- Self-grade (self-graded modes) ---

    fun onSelfGrade(correct: Boolean) {
        if (!correct) {
            gradeAndReveal(SrsGrade.AGAIN, "Again", AnswerResult.WRONG)
        } else {
            val elapsed = System.currentTimeMillis() - cardShownAt
            val result = AutoGrader.computeGrade(mode, true, 1, elapsed)
            gradeAndReveal(result.grade, result.label, AnswerResult.CORRECT)
        }
    }

    // --- Model download ---

    private fun ensureModelDownloaded() {
        _uiState.update { it.copy(isModelDownloading = true) }
        inkModelManager.ensureModelDownloaded()
            .addOnSuccessListener {
                _uiState.update { it.copy(isModelReady = true, isModelDownloading = false) }
            }
            .addOnFailureListener { e ->
                _uiState.update {
                    it.copy(isModelDownloading = false, errorMessage = "Failed to download model: ${e.message}")
                }
            }
    }

    fun retryDownload() = ensureModelDownloaded()

    // --- Speech recognition (SAY_CHINESE) ---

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

    private fun handleSpeechResult(candidates: List<String>) {
        val card = _uiState.value.currentCard ?: return
        val isCorrect = matchAnswer(candidates, card.traditional)
        val recognized = candidates.firstOrNull() ?: ""
        handleRecognitionResult(isCorrect, recognized)
    }

    fun startListening() {
        _uiState.update { it.copy(answerResult = AnswerResult.NONE, recognizedText = "", errorMessage = null) }
        speechManager.startListening()
    }

    // --- Handwriting recognition (WRITE_CHAR, HEAR_WRITE_CHAR) ---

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
                val recognized = candidates.firstOrNull() ?: ""
                handleRecognitionResult(isCorrect, recognized)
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

    // --- Common recognition result handler ---

    private fun handleRecognitionResult(isCorrect: Boolean, recognizedText: String) {
        attemptCount++
        if (isCorrect) {
            val elapsed = System.currentTimeMillis() - cardShownAt
            val result = AutoGrader.computeGrade(mode, true, attemptCount, elapsed)
            gradeAndReveal(result.grade, result.label, AnswerResult.CORRECT, recognizedText)
        } else {
            _uiState.update {
                it.copy(
                    inputState = InputState.WAITING,
                    answerResult = AnswerResult.WRONG,
                    recognizedText = recognizedText
                )
            }
        }
    }

    // --- TTS (HEAR modes) ---

    private fun observeTts() {
        viewModelScope.launch {
            ttsManager.state.collect { state ->
                _uiState.update { it.copy(isSpeaking = state is com.example.flashcards.tts.TtsState.Speaking) }
            }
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

    // --- Typed input (WRITE_ENGLISH, HEAR_WRITE_ENGLISH) ---

    fun onTypedTextChanged(text: String) {
        _uiState.update { it.copy(typedText = text) }
    }

    fun onCheckAnswer() {
        _uiState.update { it.copy(inputState = InputState.REVEALED) }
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
