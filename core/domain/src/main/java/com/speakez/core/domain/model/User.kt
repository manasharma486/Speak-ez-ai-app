package com.speakez.core.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class User(
    val uid: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String? = null,
    val createdAt: Long = 0L,
    val totalSessions: Int = 0,
    val currentStreak: Int = 0,
    val longestStreak: Int = 0,
    val lastSessionDate: String? = null,
    val preferredTopics: List<String> = emptyList(),
    val skillLevel: SkillLevel = SkillLevel.BEGINNER
)

@Serializable
enum class SkillLevel {
    BEGINNER, INTERMEDIATE, ADVANCED
}
