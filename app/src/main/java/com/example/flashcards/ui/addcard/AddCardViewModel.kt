package com.example.flashcards.ui.addcard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.flashcards.data.local.entity.DictionaryEntry
import com.example.flashcards.data.local.entity.Flashcard
import com.example.flashcards.data.repository.DictionaryRepository
import com.example.flashcards.data.repository.FlashcardRepository
import com.example.flashcards.ink.InkModelManager
import com.example.flashcards.ink.InkRecognizer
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

data class AddCardUiState(
    val isModelReady: Boolean = false,
    val isModelDownloading: Boolean = true,
    val isRecognizing: Boolean = false,
    val candidates: List<String> = emptyList(),
    val selectedCandidate: String? = null,
    val dictionaryResults: List<DictionaryEntry> = emptyList(),
    val savedMessage: String? = null,
    val errorMessage: String? = null
)

@HiltViewModel
class AddCardViewModel @Inject constructor(
    private val inkModelManager: InkModelManager,
    private val inkRecognizer: InkRecognizer,
    private val dictionaryRepository: DictionaryRepository,
    private val flashcardRepository: FlashcardRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AddCardUiState())
    val uiState: StateFlow<AddCardUiState> = _uiState.asStateFlow()

    private var recognitionJob: Job? = null

    init {
        downloadModel()
    }

    private fun downloadModel() {
        _uiState.update { it.copy(isModelDownloading = true, errorMessage = null) }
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

    fun retryDownload() {
        downloadModel()
    }

    fun onStrokeFinished(ink: Ink) {
        // Debounce: wait 1 second after last stroke before recognizing
        recognitionJob?.cancel()
        recognitionJob = viewModelScope.launch {
            delay(1000)
            recognize(ink)
        }
    }

    private fun recognize(ink: Ink) {
        if (ink.strokes.isEmpty()) return

        _uiState.update { it.copy(isRecognizing = true) }

        inkRecognizer.recognize(ink)
            .addOnSuccessListener { result ->
                val candidates = result.candidates.map { it.text }
                _uiState.update {
                    it.copy(
                        isRecognizing = false,
                        candidates = candidates,
                        selectedCandidate = null,
                        dictionaryResults = emptyList()
                    )
                }
            }
            .addOnFailureListener { e ->
                _uiState.update {
                    it.copy(
                        isRecognizing = false,
                        errorMessage = "Recognition failed: ${e.message}"
                    )
                }
            }
    }

    fun onCandidateSelected(candidate: String) {
        _uiState.update { it.copy(selectedCandidate = candidate, dictionaryResults = emptyList()) }
        viewModelScope.launch {
            val results = dictionaryRepository.lookup(candidate)
            _uiState.update { it.copy(dictionaryResults = results) }
        }
    }

    fun onSaveCard(entry: DictionaryEntry) {
        viewModelScope.launch {
            val card = Flashcard(
                traditional = entry.traditional,
                simplified = entry.simplified,
                pinyin = entry.pinyin,
                english = entry.english
            )
            flashcardRepository.addCard(card)
            _uiState.update { it.copy(savedMessage = "Card saved: ${entry.traditional}") }
            // Clear the message after a delay
            delay(2000)
            _uiState.update { it.copy(savedMessage = null) }
        }
    }

    fun onClear() {
        recognitionJob?.cancel()
        _uiState.update {
            it.copy(
                candidates = emptyList(),
                selectedCandidate = null,
                dictionaryResults = emptyList(),
                isRecognizing = false
            )
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }
}
