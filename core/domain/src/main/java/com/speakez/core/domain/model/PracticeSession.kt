package com.speakez.core.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class PracticeSession(
    val sessionId: String = "",
    val userId: String = "",
    val type: SessionType = SessionType.FREE_PRACTICE,
    val topic: String = "",
    val prompt: String = "",
    val transcription: String = "",
    val durationSeconds: Int = 0,
    val createdAt: Long = 0L,
    val analysis: SpeechAnalysis? = null
)

@Serializable
enum class SessionType {
    FREE_PRACTICE,
    INTERVIEW_SIMULATION,
    PRESENTATION_PRACTICE,
    IMPROMPTU_SPEECH
}
