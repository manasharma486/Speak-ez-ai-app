package com.speakez.feature.analysis

import androidx.compose.animation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.speakez.core.data.service.SpeechPreprocessor
import com.speakez.core.domain.model.SpeechAnalysis
import com.speakez.core.ui.components.ScoreBar
import com.speakez.core.ui.components.ScoreCircle
import com.speakez.core.ui.components.StatCard
import com.speakez.core.ui.components.getScoreColor
import com.speakez.core.ui.theme.ScoreExcellent
import com.speakez.core.ui.theme.ScoreNeedsWork

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnalysisScreen(
    sessionId: String,
    onBack: () -> Unit,
    onPracticeAgain: () -> Unit,
    viewModel: AnalysisViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(sessionId) {
        viewModel.loadSession(sessionId)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Analysis Results") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        when (val state = uiState) {
            is AnalysisUiState.Loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator()
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Loading analysis...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            is AnalysisUiState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Default.ErrorOutline,
                            contentDescription = null,
                            modifier = Modifier.size(48.dp),
                            tint = MaterialTheme.colorScheme.error
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(text = state.message)
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(onClick = { viewModel.loadSession(sessionId) }) {
                            Text("Retry")
                        }
                    }
                }
            }

            is AnalysisUiState.Success -> {
                val analysis = state.session.analysis ?: return@Scaffold

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentPadding = PaddingValues(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Overall score circle
                    item {
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            ScoreCircle(
                                score = analysis.overallScore,
                                label = "Overall",
                                size = 140.dp,
                                strokeWidth = 12.dp
                            )
                        }
                    }

                    // Sub-score circles
                    item {
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            item {
                                ScoreCircle(
                                    score = analysis.clarityScore,
                                    label = "Clarity",
                                    size = 72.dp,
                                    strokeWidth = 6.dp
                                )
                            }
                            item {
                                ScoreCircle(
                                    score = analysis.confidenceScore,
                                    label = "Confidence",
                                    size = 72.dp,
                                    strokeWidth = 6.dp
                                )
                            }
                            item {
                                ScoreCircle(
                                    score = analysis.fluencyScore,
                                    label = "Fluency",
                                    size = 72.dp,
                                    strokeWidth = 6.dp
                                )
                            }
                            item {
                                ScoreCircle(
                                    score = analysis.vocabularyScore,
                                    label = "Vocab",
                                    size = 72.dp,
                                    strokeWidth = 6.dp
                                )
                            }
                        }
                    }

                    // Stats row
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            StatCard(
                                value = "${analysis.wordsPerMinute}",
                                label = "WPM",
                                modifier = Modifier.weight(1f)
                            )
                            StatCard(
                                value = "${analysis.fillerWordCount}",
                                label = "Fillers",
                                modifier = Modifier.weight(1f),
                                valueColor = if (analysis.fillerWordCount > 5)
                                    ScoreNeedsWork else ScoreExcellent
                            )
                            StatCard(
                                value = SpeechPreprocessor.formatDuration(
                                    state.session.durationSeconds
                                ),
                                label = "Duration",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // Filler words breakdown
                    if (analysis.fillerWords.isNotEmpty()) {
                        item {
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(
                                        alpha = 0.4f
                                    )
                                )
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text(
                                        text = "Filler Words",
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    analysis.fillerWords.forEach { filler ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = "\"${filler.word}\"",
                                                style = MaterialTheme.typography.bodyMedium
                                            )
                                            Text(
                                                text = "${filler.count}x",
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = ScoreNeedsWork
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Strengths
                    item {
                        AnalysisSection(
                            title = "Strengths",
                            icon = Icons.Default.CheckCircle,
                            items = analysis.strengths,
                            iconTint = ScoreExcellent
                        )
                    }

                    // Improvements
                    item {
                        AnalysisSection(
                            title = "Areas for Improvement",
                            icon = Icons.Default.TrendingUp,
                            items = analysis.improvements,
                            iconTint = MaterialTheme.colorScheme.primary
                        )
                    }

                    // Detailed feedback
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(
                                    alpha = 0.4f
                                )
                            )
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "AI Coach Feedback",
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = analysis.detailedFeedback,
                                    style = MaterialTheme.typography.bodyMedium,
                                    lineHeight = MaterialTheme.typography.bodyMedium.lineHeight
                                )
                            }
                        }
                    }

                    // Suggested exercises
                    if (analysis.suggestedExercises.isNotEmpty()) {
                        item {
                            AnalysisSection(
                                title = "Suggested Exercises",
                                icon = Icons.Default.FitnessCenter,
                                items = analysis.suggestedExercises,
                                iconTint = MaterialTheme.colorScheme.tertiary
                            )
                        }
                    }

                    // Action buttons
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedButton(
                                onClick = onBack,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp),
                                shape = RoundedCornerShape(26.dp)
                            ) {
                                Icon(Icons.Default.Save, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Save")
                            }
                            Button(
                                onClick = onPracticeAgain,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp),
                                shape = RoundedCornerShape(26.dp)
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Practice Again")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AnalysisSection(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    items: List<String>,
    iconTint: androidx.compose.ui.graphics.Color
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.SemiBold
                    )
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            items.forEach { item ->
                Row(
                    modifier = Modifier.padding(vertical = 4.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = "•",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(end = 8.dp),
                        color = iconTint
                    )
                    Text(
                        text = item,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }
    }
}
