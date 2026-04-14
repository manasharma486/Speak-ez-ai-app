package com.speakez.feature.progress

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import com.speakez.core.ui.components.ScoreBar
import com.speakez.core.ui.components.StatCard
import com.speakez.core.ui.theme.ScoreExcellent
import com.speakez.core.ui.theme.ScoreNeedsWork

@Composable
fun ProgressScreen(
    viewModel: ProgressViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header
        item {
            Text(
                text = "Your Progress",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Bold
                )
            )
        }

        // Period selector
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("WEEK", "MONTH", "ALL").forEach { period ->
                    FilterChip(
                        selected = uiState.selectedPeriod == period,
                        onClick = { viewModel.loadProgress(period) },
                        label = {
                            Text(
                                when (period) {
                                    "WEEK" -> "This Week"
                                    "MONTH" -> "This Month"
                                    else -> "All Time"
                                }
                            )
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        if (uiState.isLoading) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
        }

        uiState.summary?.let { summary ->
            // Summary stats
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StatCard(
                        value = "${summary.totalSessions}",
                        label = "Sessions",
                        modifier = Modifier.weight(1f)
                    )
                    StatCard(
                        value = "${summary.averageScore}",
                        label = "Avg. Score",
                        modifier = Modifier.weight(1f)
                    )
                    StatCard(
                        value = "${summary.totalPracticeMinutes}m",
                        label = "Total Time",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Score chart placeholder
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp)
                    ) {
                        Text(
                            text = "Score Trend",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                        Spacer(modifier = Modifier.height(16.dp))

                        // Chart visualization — using Vico in production
                        // Placeholder with score bars per day
                        if (summary.snapshots.isNotEmpty()) {
                            summary.snapshots.takeLast(7).forEach { snapshot ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = snapshot.date.takeLast(5),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.width(48.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    ScoreBar(
                                        label = "",
                                        score = snapshot.averageOverallScore,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(100.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Complete more sessions to see your trends",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Skill breakdown
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Skill Breakdown",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.SemiBold
                            )
                        )

                        val latestSnapshot = summary.snapshots.lastOrNull()
                        if (latestSnapshot != null) {
                            ScoreBar(label = "Clarity", score = latestSnapshot.averageClarityScore)
                            ScoreBar(
                                label = "Confidence",
                                score = latestSnapshot.averageConfidenceScore
                            )
                            ScoreBar(label = "Fluency", score = latestSnapshot.averageFluencyScore)
                        } else {
                            Text(
                                text = "No data yet",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Insights
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.Insights,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Insights",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))

                        if (summary.topStrength.isNotBlank()) {
                            InsightRow(
                                icon = Icons.Default.TrendingUp,
                                label = "Strongest skill",
                                value = summary.topStrength,
                                valueColor = ScoreExcellent
                            )
                        }
                        if (summary.topWeakness.isNotBlank()) {
                            InsightRow(
                                icon = Icons.Default.FitnessCenter,
                                label = "Focus area",
                                value = summary.topWeakness,
                                valueColor = ScoreNeedsWork
                            )
                        }
                        InsightRow(
                            icon = Icons.Default.LocalFireDepartment,
                            label = "Current streak",
                            value = "${summary.currentStreak} days"
                        )
                        if (summary.scoreImprovement != 0f) {
                            InsightRow(
                                icon = Icons.Default.ShowChart,
                                label = "Score change",
                                value = "${if (summary.scoreImprovement > 0) "+" else ""}${summary.scoreImprovement.toInt()}%",
                                valueColor = if (summary.scoreImprovement > 0)
                                    ScoreExcellent else ScoreNeedsWork
                            )
                        }
                    }
                }
            }
        }

        // Error state
        uiState.error?.let { error ->
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(text = error, color = MaterialTheme.colorScheme.onErrorContainer)
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(onClick = { viewModel.loadProgress(uiState.selectedPeriod) }) {
                            Text("Retry")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InsightRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.primary
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            icon,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = valueColor
        )
    }
}
