package com.speakez.core.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class ProgressSnapshot(
    val snapshotId: String = "",
    val userId: String = "",
    val date: String = "",
    val averageOverallScore: Int = 0,
    val averageClarityScore: Int = 0,
    val averageConfidenceScore: Int = 0,
    val averageFluencyScore: Int = 0,
    val sessionsCompleted: Int = 0,
    val totalPracticeMinutes: Int = 0,
    val fillerWordsReduction: Float = 0f
)

@Serializable
data class ProgressSummary(
    val period: String = "WEEK",
    val snapshots: List<ProgressSnapshot> = emptyList(),
    val totalSessions: Int = 0,
    val totalPracticeMinutes: Int = 0,
    val averageScore: Int = 0,
    val bestScore: Int = 0,
    val currentStreak: Int = 0,
    val scoreImprovement: Float = 0f,
    val topStrength: String = "",
    val topWeakness: String = ""
)
