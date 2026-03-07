package com.example.flashcards.ui.review

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.example.flashcards.data.local.entity.Flashcard
import com.example.flashcards.ui.components.HandwritingCanvas
import com.example.flashcards.util.toDisplayPinyin
import com.google.mlkit.vision.digitalink.Ink

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UnifiedReviewScreen(
    navController: NavController,
    viewModel: UnifiedReviewViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var hasRecordPermission by remember { mutableStateOf(false) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> hasRecordPermission = granted }
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        if (uiState.mode == ReviewMode.SAY_CHINESE) {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO)
                == PackageManager.PERMISSION_GRANTED
            ) {
                hasRecordPermission = true
            } else {
                permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        } else {
            hasRecordPermission = true
        }
    }

    // Auto-play TTS when card changes
    LaunchedEffect(uiState.currentIndex, uiState.isLoading) {
        if (!uiState.isLoading && uiState.currentCard != null) {
            viewModel.onCardShown()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    if (uiState.isFinished) {
                        Text("Review Complete")
                    } else {
                        Column {
                            Text(uiState.progress, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "\u2713${uiState.correctCount}  \u2717${uiState.wrongCount}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Text("\u2190", fontSize = 24.sp)
                    }
                }
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when {
                uiState.isLoading -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }
                uiState.isFinished -> {
                    FinishedContent(uiState = uiState, onBack = { navController.popBackStack() })
                }
                else -> {
                    ActiveReviewContent(
                        uiState = uiState,
                        hasRecordPermission = hasRecordPermission,
                        onStartListening = { viewModel.startListening() },
                        onRetryListening = { viewModel.retryListening() },
                        onStrokeFinished = { viewModel.onStrokeFinished(it) },
                        onClear = { viewModel.onClear() },
                        onTypedTextChanged = { viewModel.onTypedTextChanged(it) },
                        onCheckAnswer = { viewModel.onCheckAnswer() },
                        onSelfGrade = { viewModel.onSelfGrade(it) },
                        onReplayTts = { viewModel.replayTts() },
                        onRetryDownload = { viewModel.retryDownload() }
                    )
                }
            }
        }
    }
}

@Composable
private fun FinishedContent(uiState: UnifiedReviewUiState, onBack: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = if (uiState.cards.isEmpty()) "No cards in this deck" else "All done!",
            style = MaterialTheme.typography.headlineMedium
        )
        if (uiState.cards.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                "\u2713 ${uiState.correctCount}  \u2717 ${uiState.wrongCount}",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        OutlinedButton(onClick = onBack) { Text("Back") }
    }
}

@Composable
private fun ActiveReviewContent(
    uiState: UnifiedReviewUiState,
    hasRecordPermission: Boolean,
    onStartListening: () -> Unit,
    onRetryListening: () -> Unit,
    onStrokeFinished: (Ink) -> Unit,
    onClear: () -> Unit,
    onTypedTextChanged: (String) -> Unit,
    onCheckAnswer: () -> Unit,
    onSelfGrade: (Boolean) -> Unit,
    onReplayTts: () -> Unit,
    onRetryDownload: () -> Unit
) {
    val card = uiState.currentCard ?: return

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        PromptArea(uiState = uiState, onReplayTts = onReplayTts)

        Spacer(modifier = Modifier.weight(1f))

        ResultFeedback(uiState = uiState, card = card, onSelfGrade = onSelfGrade)

        Spacer(modifier = Modifier.weight(1f))

        InputArea(
            uiState = uiState,
            hasRecordPermission = hasRecordPermission,
            onStartListening = onStartListening,
            onRetryListening = onRetryListening,
            onStrokeFinished = onStrokeFinished,
            onClear = onClear,
            onTypedTextChanged = onTypedTextChanged,
            onCheckAnswer = onCheckAnswer,
            onRetryDownload = onRetryDownload
        )
    }
}

@Composable
private fun PromptArea(uiState: UnifiedReviewUiState, onReplayTts: () -> Unit) {
    val card = uiState.currentCard ?: return
    when (uiState.mode) {
        ReviewMode.SAY_CHINESE, ReviewMode.WRITE_CHAR -> {
            Text(
                text = card.english,
                fontSize = 24.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
        ReviewMode.WRITE_ENGLISH -> {
            Text(text = card.traditional, fontSize = 72.sp, textAlign = TextAlign.Center)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = card.toDisplayPinyin(),
                fontSize = 20.sp,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center
            )
        }
        ReviewMode.HEAR_WRITE_ENGLISH, ReviewMode.HEAR_WRITE_CHAR -> {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("\uD83D\uDD0A", fontSize = 48.sp)
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(onClick = onReplayTts, enabled = !uiState.isSpeaking) {
                    Text(if (uiState.isSpeaking) "Playing..." else "Tap to replay")
                }
            }
        }
    }
}

@Composable
private fun ResultFeedback(
    uiState: UnifiedReviewUiState,
    card: Flashcard,
    onSelfGrade: (Boolean) -> Unit
) {
    when (uiState.mode) {
        ReviewMode.SAY_CHINESE, ReviewMode.WRITE_CHAR, ReviewMode.HEAR_WRITE_CHAR -> {
            when (uiState.answerResult) {
                AnswerResult.CORRECT -> {
                    Text(
                        "Correct!",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                AnswerResult.WRONG -> {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            "Recognized: ${uiState.recognizedText}",
                            color = MaterialTheme.colorScheme.error
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Expected: ${card.traditional}  ${card.toDisplayPinyin()}")
                    }
                }
                AnswerResult.NONE -> {
                    uiState.errorMessage?.let {
                        Text(it, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
                    }
                }
            }
        }
        ReviewMode.WRITE_ENGLISH, ReviewMode.HEAR_WRITE_ENGLISH -> {
            if (uiState.inputState == InputState.SUBMITTED) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "Answer: ${card.english}",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "${card.traditional}  ${card.toDisplayPinyin()}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        OutlinedButton(
                            onClick = { onSelfGrade(false) },
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            )
                        ) {
                            Text("\u2717 Wrong")
                        }
                        Button(onClick = { onSelfGrade(true) }) {
                            Text("\u2713 Correct")
                        }
                    }
                }
            } else {
                uiState.errorMessage?.let {
                    Text(it, color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@Composable
private fun InputArea(
    uiState: UnifiedReviewUiState,
    hasRecordPermission: Boolean,
    onStartListening: () -> Unit,
    onRetryListening: () -> Unit,
    onStrokeFinished: (Ink) -> Unit,
    onClear: () -> Unit,
    onTypedTextChanged: (String) -> Unit,
    onCheckAnswer: () -> Unit,
    onRetryDownload: () -> Unit
) {
    when (uiState.mode) {
        ReviewMode.SAY_CHINESE -> MicInput(
            uiState = uiState,
            hasPermission = hasRecordPermission,
            onStartListening = onStartListening,
            onRetryListening = onRetryListening
        )
        ReviewMode.WRITE_CHAR, ReviewMode.HEAR_WRITE_CHAR -> HandwritingInput(
            uiState = uiState,
            onStrokeFinished = onStrokeFinished,
            onClear = onClear,
            onRetryDownload = onRetryDownload
        )
        ReviewMode.WRITE_ENGLISH, ReviewMode.HEAR_WRITE_ENGLISH -> TextInput(
            uiState = uiState,
            onTypedTextChanged = onTypedTextChanged,
            onCheckAnswer = onCheckAnswer
        )
    }
}

@Composable
private fun MicInput(
    uiState: UnifiedReviewUiState,
    hasPermission: Boolean,
    onStartListening: () -> Unit,
    onRetryListening: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Button(
            onClick = if (uiState.answerResult == AnswerResult.WRONG) onRetryListening else onStartListening,
            modifier = Modifier.size(80.dp),
            shape = CircleShape,
            enabled = hasPermission && !uiState.isListening && uiState.answerResult != AnswerResult.CORRECT,
            colors = if (uiState.isListening)
                ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
            else
                ButtonDefaults.buttonColors()
        ) {
            Text(if (uiState.isListening) "..." else "\uD83C\uDF99", fontSize = 28.sp)
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = when {
                !hasPermission -> "Microphone permission required"
                uiState.isListening -> "Listening..."
                else -> "Tap to speak"
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun HandwritingInput(
    uiState: UnifiedReviewUiState,
    onStrokeFinished: (Ink) -> Unit,
    onClear: () -> Unit,
    onRetryDownload: () -> Unit
) {
    when {
        uiState.isModelDownloading -> {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator()
                Spacer(modifier = Modifier.height(8.dp))
                Text("Downloading handwriting model...")
            }
        }
        !uiState.isModelReady -> {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Model download failed", color = MaterialTheme.colorScheme.error)
                Spacer(modifier = Modifier.height(8.dp))
                Button(onClick = onRetryDownload) { Text("Retry") }
            }
        }
        else -> {
            Column(modifier = Modifier.fillMaxWidth()) {
                if (uiState.inputState == InputState.ACTIVE) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(4.dp))
                }
                HandwritingCanvas(
                    onStrokeFinished = onStrokeFinished,
                    onClear = onClear,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun TextInput(
    uiState: UnifiedReviewUiState,
    onTypedTextChanged: (String) -> Unit,
    onCheckAnswer: () -> Unit
) {
    if (uiState.inputState != InputState.SUBMITTED) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            OutlinedTextField(
                value = uiState.typedText,
                onValueChange = onTypedTextChanged,
                label = { Text("Type the meaning") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = onCheckAnswer,
                enabled = uiState.typedText.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Check")
            }
        }
    }
}
