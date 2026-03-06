package com.example.flashcards.ui.audioreview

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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AudioReviewScreen(
    navController: NavController,
    viewModel: AudioReviewViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var hasPermission by remember { mutableStateOf(false) }
    var permissionDenied by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted
        permissionDenied = !granted
    }

    val context = LocalContext.current
    LaunchedEffect(Unit) {
        val result = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO)
        if (result == PackageManager.PERMISSION_GRANTED) {
            hasPermission = true
        } else {
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        if (uiState.isFinished) "Audio Review Complete"
                        else "Audio Review ${uiState.progress}"
                    )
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
                permissionDenied && !hasPermission -> {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            "Microphone permission is required",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "Please grant microphone access in Settings",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        OutlinedButton(onClick = { navController.popBackStack() }) {
                            Text("Back to Home")
                        }
                    }
                }

                uiState.isLoading || !hasPermission -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }

                uiState.isFinished -> {
                    FinishedContent(
                        uiState = uiState,
                        onRestart = { viewModel.restart() },
                        onBack = { navController.popBackStack() }
                    )
                }

                else -> {
                    ActiveReviewContent(
                        uiState = uiState,
                        onToggleMode = { viewModel.togglePromptMode() },
                        onMicTap = { viewModel.startListening() },
                        onRetry = { viewModel.retry() },
                        onSkip = { viewModel.skip() }
                    )
                }
            }
        }
    }
}

@Composable
private fun FinishedContent(
    uiState: AudioReviewUiState,
    onRestart: () -> Unit,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = if (uiState.cards.isEmpty()) "No cards to review" else "All done!",
            style = MaterialTheme.typography.headlineMedium
        )
        if (uiState.cards.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                "Correct: ${uiState.correctCount}  |  Wrong: ${uiState.wrongCount}",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(onClick = onRestart) {
                Text("Review Again")
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedButton(onClick = onBack) {
            Text("Back to Home")
        }
    }
}

@Composable
private fun ActiveReviewContent(
    uiState: AudioReviewUiState,
    onToggleMode: () -> Unit,
    onMicTap: () -> Unit,
    onRetry: () -> Unit,
    onSkip: () -> Unit
) {
    val card = uiState.currentCard ?: return

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Mode toggle
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = uiState.promptMode == AudioPromptMode.SHOW_CHARACTER,
                onClick = onToggleMode,
                label = { Text("Show Character") }
            )
            FilterChip(
                selected = uiState.promptMode == AudioPromptMode.SHOW_ENGLISH,
                onClick = onToggleMode,
                label = { Text("Show English") }
            )
        }

        Spacer(modifier = Modifier.height(32.dp))

        // Prompt
        when (uiState.promptMode) {
            AudioPromptMode.SHOW_CHARACTER -> {
                Text(
                    text = card.traditional,
                    fontSize = 72.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "Speak the pronunciation",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            AudioPromptMode.SHOW_ENGLISH -> {
                Text(
                    text = card.english,
                    fontSize = 24.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "Speak the Chinese word",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        // Result feedback
        when (uiState.answerResult) {
            AnswerResult.CORRECT -> {
                Text(
                    text = "Correct!",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${card.traditional}  ${card.pinyin}",
                    style = MaterialTheme.typography.bodyLarge
                )
            }
            AnswerResult.WRONG -> {
                Text(
                    text = "Heard: ${uiState.recognizedText}",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.error
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Expected: ${card.traditional}",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "${card.pinyin}  \u2014  ${card.english}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(onClick = onRetry) {
                        Text("Retry")
                    }
                    Button(onClick = onSkip) {
                        Text("Skip")
                    }
                }
            }
            AnswerResult.NONE -> {
                uiState.errorMessage?.let { error ->
                    Text(
                        text = error,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        // Mic button
        Button(
            onClick = onMicTap,
            modifier = Modifier.size(80.dp),
            shape = CircleShape,
            enabled = !uiState.isListening && uiState.answerResult != AnswerResult.CORRECT,
            colors = if (uiState.isListening)
                ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
            else
                ButtonDefaults.buttonColors()
        ) {
            Text(
                text = if (uiState.isListening) "..." else "\uD83C\uDF99",
                fontSize = 28.sp
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = if (uiState.isListening) "Listening..." else "Tap to speak",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
