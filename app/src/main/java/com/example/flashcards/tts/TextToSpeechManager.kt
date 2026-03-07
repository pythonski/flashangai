package com.example.flashcards.tts

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

sealed class TtsState {
    data object Idle : TtsState()
    data object Speaking : TtsState()
    data object Done : TtsState()
    data class Error(val message: String) : TtsState()
}

class TextToSpeechManager(context: Context) {

    private var tts: TextToSpeech? = null

    private val _state = MutableStateFlow<TtsState>(TtsState.Idle)
    val state: StateFlow<TtsState> = _state.asStateFlow()

    init {
        tts = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale("zh", "TW")
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        _state.value = TtsState.Speaking
                    }
                    override fun onDone(utteranceId: String?) {
                        _state.value = TtsState.Done
                    }
                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        _state.value = TtsState.Error("TTS error")
                    }
                })
            } else {
                _state.value = TtsState.Error("TTS initialization failed")
            }
        }
    }

    fun speak(text: String) {
        _state.value = TtsState.Speaking
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "tts_utterance")
    }

    fun stop() {
        tts?.stop()
        _state.value = TtsState.Idle
    }

    fun destroy() {
        tts?.stop()
        tts?.shutdown()
        tts = null
    }
}
