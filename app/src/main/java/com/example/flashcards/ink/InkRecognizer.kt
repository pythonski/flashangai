package com.example.flashcards.ink

import com.google.android.gms.tasks.Task
import com.google.mlkit.vision.digitalink.DigitalInkRecognition
import com.google.mlkit.vision.digitalink.DigitalInkRecognizer
import com.google.mlkit.vision.digitalink.DigitalInkRecognizerOptions
import com.google.mlkit.vision.digitalink.Ink
import com.google.mlkit.vision.digitalink.RecognitionResult
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class InkRecognizer @Inject constructor(
    modelManager: InkModelManager
) {
    private val recognizer: DigitalInkRecognizer =
        DigitalInkRecognition.getClient(
            DigitalInkRecognizerOptions.builder(modelManager.model).build()
        )

    fun recognize(ink: Ink): Task<RecognitionResult> = recognizer.recognize(ink)
}
