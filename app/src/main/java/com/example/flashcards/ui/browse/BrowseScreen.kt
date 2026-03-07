package com.example.flashcards.ui.browse

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.BottomAppBar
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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.example.flashcards.util.toDisplayPinyin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrowseScreen(
    navController: NavController,
    viewModel: BrowseViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val card = uiState.cards.getOrNull(uiState.currentIndex)
    val progress = if (uiState.cards.isNotEmpty())
        "${uiState.currentIndex + 1}/${uiState.cards.size}"
    else ""

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(uiState.deckName.ifEmpty { "Deck" }) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Text("\u2190", fontSize = 24.sp)
                    }
                },
                actions = {
                    // Sort toggle
                    OutlinedButton(
                        onClick = {
                            viewModel.setSortOrder(
                                if (uiState.sortOrder == SortOrder.DATE) SortOrder.PINYIN
                                else SortOrder.DATE
                            )
                        },
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Text(if (uiState.sortOrder == SortOrder.DATE) "Date" else "Pinyin")
                    }
                    Text(
                        progress,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(end = 16.dp)
                    )
                }
            )
        },
        bottomBar = {
            BottomAppBar {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { viewModel.prev() },
                        enabled = uiState.currentIndex > 0
                    ) {
                        Text("\u2190", fontSize = 20.sp)
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        FilterChip(
                            selected = uiState.showCharacter,
                            onClick = { viewModel.toggleShowCharacter() },
                            label = { Text("\u5B57") }
                        )
                        FilterChip(
                            selected = uiState.showPinyin,
                            onClick = { viewModel.toggleShowPinyin() },
                            label = { Text("p\u012Bn") }
                        )
                        FilterChip(
                            selected = uiState.showEnglish,
                            onClick = { viewModel.toggleShowEnglish() },
                            label = { Text("EN") }
                        )
                    }

                    IconButton(
                        onClick = { viewModel.next() },
                        enabled = uiState.currentIndex < uiState.cards.size - 1
                    ) {
                        Text("\u2192", fontSize = 20.sp)
                    }
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.Center
        ) {
            when {
                uiState.isLoading -> CircularProgressIndicator()
                uiState.cards.isEmpty() -> {
                    Text(
                        "No cards in this deck",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                card != null -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Spacer(modifier = Modifier.weight(1f))

                        if (uiState.showCharacter) {
                            Text(
                                text = card.traditional,
                                fontSize = 72.sp,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                        }

                        if (uiState.showPinyin) {
                            Text(
                                text = card.toDisplayPinyin(),
                                fontSize = 20.sp,
                                color = MaterialTheme.colorScheme.primary,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                        }

                        if (uiState.showEnglish) {
                            Text(
                                text = card.english,
                                fontSize = 18.sp,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}
