package com.example.flashcards.ink

import com.google.android.gms.tasks.Task
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.vision.digitalink.DigitalInkRecognitionModel
import com.google.mlkit.vision.digitalink.DigitalInkRecognitionModelIdentifier
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class InkModelManager @Inject constructor() {

    private val modelIdentifier = DigitalInkRecognitionModelIdentifier.fromLanguageTag("zh-Hani-t-i0-handwrit")
        ?: throw IllegalStateException("No ML Kit model for Chinese handwriting")

    val model: DigitalInkRecognitionModel =
        DigitalInkRecognitionModel.builder(modelIdentifier).build()

    private val remoteModelManager = RemoteModelManager.getInstance()

    fun isModelDownloaded(): Task<Boolean> = remoteModelManager.isModelDownloaded(model)

    fun downloadModel(): Task<Void> =
        remoteModelManager.download(model, DownloadConditions.Builder().build())

    fun ensureModelDownloaded(): Task<Boolean> {
        return isModelDownloaded().continueWithTask { task ->
            if (task.result == true) {
                Tasks.forResult(true)
            } else {
                downloadModel().continueWith { true }
            }
        }
    }
}
