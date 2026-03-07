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
import androidx.compose.material3.TextButton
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
    LaunchedEffect(uiState.currentCard?.id, uiState.isLoading) {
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
                        Text(uiState.progress, style = MaterialTheme.typography.titleMedium)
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
                        onStrokeFinished = { viewModel.onStrokeFinished(it) },
                        onClear = { viewModel.onClear() },
                        onTypedTextChanged = { viewModel.onTypedTextChanged(it) },
                        onCheckAnswer = { viewModel.onCheckAnswer() },
                        onSelfGrade = { viewModel.onSelfGrade(it) },
                        onGiveUp = { viewModel.onGiveUp() },
                        onNext = { viewModel.onNext() },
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
        val total = uiState.againCount + uiState.hardCount + uiState.goodCount + uiState.easyCount
        Text(
            text = if (total == 0) "No cards to review" else "All done!",
            style = MaterialTheme.typography.headlineMedium
        )
        if (total > 0) {
            Spacer(modifier = Modifier.height(16.dp))
            Column(horizontalAlignment = Alignment.Start) {
                GradeStat("Again", uiState.againCount, MaterialTheme.colorScheme.error)
                GradeStat("Hard", uiState.hardCount, MaterialTheme.colorScheme.tertiary)
                GradeStat("Good", uiState.goodCount, MaterialTheme.colorScheme.primary)
                GradeStat("Easy", uiState.easyCount, MaterialTheme.colorScheme.secondary)
            }
        }
        Spacer(modifier = Modifier.height(24.dp))
        OutlinedButton(onClick = onBack) { Text("Back") }
    }
}

@Composable
private fun GradeStat(label: String, count: Int, color: androidx.compose.ui.graphics.Color) {
    Row(modifier = Modifier.padding(vertical = 2.dp)) {
        Text("$label: ", style = MaterialTheme.typography.bodyLarge, color = color)
        Text("$count", style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun ActiveReviewContent(
    uiState: UnifiedReviewUiState,
    hasRecordPermission: Boolean,
    onStartListening: () -> Unit,
    onStrokeFinished: (Ink) -> Unit,
    onClear: () -> Unit,
    onTypedTextChanged: (String) -> Unit,
    onCheckAnswer: () -> Unit,
    onSelfGrade: (Boolean) -> Unit,
    onGiveUp: () -> Unit,
    onNext: () -> Unit,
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

        when (uiState.inputState) {
            InputState.REVEALED -> {
                RevealedContent(
                    uiState = uiState,
                    card = card,
                    onSelfGrade = onSelfGrade,
                    onNext = onNext
                )
            }
            else -> {
                // Show wrong-attempt feedback above input
                if (uiState.answerResult == AnswerResult.WRONG && uiState.isAutoGraded) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            "Recognized: ${uiState.recognizedText}",
                            color = MaterialTheme.colorScheme.error
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "Try again",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }
                uiState.errorMessage?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        // Input area (hidden when answer is revealed)
        if (uiState.inputState != InputState.REVEALED) {
            InputArea(
                uiState = uiState,
                hasRecordPermission = hasRecordPermission,
                onStartListening = onStartListening,
                onStrokeFinished = onStrokeFinished,
                onClear = onClear,
                onTypedTextChanged = onTypedTextChanged,
                onCheckAnswer = onCheckAnswer,
                onRetryDownload = onRetryDownload
            )
            // "I don't know" button for auto-graded modes
            if (uiState.isAutoGraded) {
                Spacer(modifier = Modifier.height(8.dp))
                TextButton(onClick = onGiveUp) {
                    Text("Show Answer", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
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
private fun RevealedContent(
    uiState: UnifiedReviewUiState,
    card: Flashcard,
    onSelfGrade: (Boolean) -> Unit,
    onNext: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        // Auto-grade label for auto-graded modes
        if (uiState.isAutoGraded && uiState.autoGradeLabel != null) {
            val labelColor = when (uiState.autoGradeLabel) {
                "Easy!" -> MaterialTheme.colorScheme.secondary
                "Good" -> MaterialTheme.colorScheme.primary
                "Hard" -> MaterialTheme.colorScheme.tertiary
                else -> MaterialTheme.colorScheme.error
            }
            Text(
                text = uiState.autoGradeLabel,
                style = MaterialTheme.typography.headlineSmall,
                color = labelColor
            )
            Spacer(modifier = Modifier.height(8.dp))
        }

        // Recognition feedback for auto-graded modes
        if (uiState.isAutoGraded && uiState.recognizedText.isNotEmpty()) {
            Text(
                text = "Recognized: ${uiState.recognizedText}",
                style = MaterialTheme.typography.bodySmall,
                color = if (uiState.answerResult == AnswerResult.CORRECT)
                    MaterialTheme.colorScheme.primary
                else
                    MaterialTheme.colorScheme.error
            )
            Spacer(modifier = Modifier.height(8.dp))
        }

        // Full answer
        Text(text = card.traditional, fontSize = 48.sp, textAlign = TextAlign.Center)
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = card.toDisplayPinyin(),
            fontSize = 18.sp,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = card.english,
            fontSize = 16.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(16.dp))

        when {
            // Auto-graded: AGAIN → show "Next" button; otherwise auto-advancing (tap to skip)
            uiState.isAutoGraded -> {
                if (uiState.answerResult == AnswerResult.WRONG) {
                    Button(onClick = onNext) { Text("Next") }
                } else {
                    // Tappable area to skip auto-advance delay
                    TextButton(onClick = onNext) {
                        Text("Tap to continue", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            // Self-graded: correct/wrong buttons
            else -> {
                if (uiState.autoGradeLabel == null) {
                    // User hasn't graded yet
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
                } else {
                    // Already graded, showing feedback before advance
                    val labelColor = when (uiState.autoGradeLabel) {
                        "Easy!" -> MaterialTheme.colorScheme.secondary
                        "Good" -> MaterialTheme.colorScheme.primary
                        "Hard" -> MaterialTheme.colorScheme.tertiary
                        else -> MaterialTheme.colorScheme.error
                    }
                    Text(
                        text = uiState.autoGradeLabel,
                        style = MaterialTheme.typography.headlineSmall,
                        color = labelColor
                    )
                    if (uiState.answerResult == AnswerResult.WRONG) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(onClick = onNext) { Text("Next") }
                    } else {
                        TextButton(onClick = onNext) {
                            Text("Tap to continue", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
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
            onStartListening = onStartListening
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
    onStartListening: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Button(
            onClick = onStartListening,
            modifier = Modifier.size(80.dp),
            shape = CircleShape,
            enabled = hasPermission && !uiState.isListening,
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
            Text("Show Answer")
        }
    }
}
