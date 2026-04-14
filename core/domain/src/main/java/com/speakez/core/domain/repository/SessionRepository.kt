package com.speakez.core.domain.repository

import com.speakez.core.domain.model.PracticeSession
import com.speakez.core.domain.model.PracticeTopic
import com.speakez.core.domain.model.SessionType
import com.speakez.core.domain.model.SpeechAnalysis
import kotlinx.coroutines.flow.Flow

/**
 * Repository for practice session operations.
 */
interface SessionRepository {
    /** Get recent practice sessions for current user. */
    fun getRecentSessions(limit: Int = 10): Flow<List<PracticeSession>>

    /** Get a specific session by ID. */
    suspend fun getSession(sessionId: String): Result<PracticeSession>

    /** Submit speech for AI analysis via Cloud Function. */
    suspend fun analyzeSpeech(
        transcription: String,
        durationSeconds: Int,
        sessionType: SessionType,
        topic: String,
        prompt: String
    ): Result<Pair<String, SpeechAnalysis>>

    /** Generate a random practice topic from AI. */
    suspend fun generatePracticeTopic(
        sessionType: SessionType,
        skillLevel: String,
        preferredTopics: List<String>
    ): Result<PracticeTopic>

    /** Delete a practice session. */
    suspend fun deleteSession(sessionId: String): Result<Unit>
}
