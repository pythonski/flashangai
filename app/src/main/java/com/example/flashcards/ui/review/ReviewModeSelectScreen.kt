package com.example.flashcards.ui.review

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.example.flashcards.ui.navigation.Screen

private data class ModeInfo(
    val mode: ReviewMode,
    val icon: String,
    val title: String,
    val description: String
)

private val modes = listOf(
    ModeInfo(ReviewMode.SAY_CHINESE, "\uD83C\uDFA4", "Show English \u2192 Say Chinese", "Speak the Chinese word aloud"),
    ModeInfo(ReviewMode.WRITE_CHAR, "\u270D\uFE0F", "Show English \u2192 Write Character", "Draw the character from memory"),
    ModeInfo(ReviewMode.WRITE_ENGLISH, "\u2328\uFE0F", "Show Character \u2192 Write English", "Type the meaning"),
    ModeInfo(ReviewMode.HEAR_WRITE_ENGLISH, "\uD83D\uDD0A\u2328\uFE0F", "Hear Chinese \u2192 Write English", "Listen, then type the meaning"),
    ModeInfo(ReviewMode.HEAR_WRITE_CHAR, "\uD83D\uDD0A\u270D\uFE0F", "Hear Chinese \u2192 Write Character", "Listen, then draw the character")
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReviewModeSelectScreen(
    deckId: Long,
    navController: NavController,
    viewModel: ReviewModeSelectViewModel = hiltViewModel()
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Choose Review Mode") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Text("\u2190", fontSize = 24.sp)
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(modes) { info ->
                val counts by remember(info.mode) { viewModel.countsForMode(info.mode) }
                    .collectAsStateWithLifecycle()

                Card(
                    onClick = {
                        navController.navigate(Screen.UnifiedReview.route(deckId, info.mode.name))
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(info.icon, fontSize = 28.sp, modifier = Modifier.size(40.dp))
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = info.title,
                                style = MaterialTheme.typography.titleSmall
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = info.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(horizontalAlignment = Alignment.End) {
                            if (counts.newCount > 0) {
                                Text(
                                    text = "${counts.newCount} new",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            if (counts.dueCount > 0) {
                                Text(
                                    text = "${counts.dueCount} due",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                            }
                            if (counts.newCount == 0 && counts.dueCount == 0) {
                                Text(
                                    text = "caught up",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
