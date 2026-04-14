package com.speakez.core.domain.repository

import com.speakez.core.domain.model.Difficulty
import com.speakez.core.domain.model.InterviewQuestion
import com.speakez.core.domain.model.InterviewSession
import com.speakez.core.domain.model.SpeechAnalysis
import kotlinx.coroutines.flow.Flow

/**
 * Repository for interview simulation operations.
 */
interface InterviewRepository {
    /** Get recent interview sessions for current user. */
    fun getRecentInterviews(limit: Int = 10): Flow<List<InterviewSession>>

    /** Get a specific interview session by ID. */
    suspend fun getInterview(interviewId: String): Result<InterviewSession>

    /** Generate interview questions via Cloud Function. */
    suspend fun generateInterviewQuestions(
        role: String,
        company: String?,
        difficulty: Difficulty,
        questionCount: Int = 5
    ): Result<InterviewSession>

    /** Submit answer to interview question, get feedback + follow-up. */
    suspend fun submitInterviewAnswer(
        interviewId: String,
        questionId: String,
        transcription: String,
        durationSeconds: Int
    ): Result<InterviewAnswerResult>

    /** Mark interview as completed. */
    suspend fun completeInterview(interviewId: String): Result<Unit>

    /** Mark interview as abandoned. */
    suspend fun abandonInterview(interviewId: String): Result<Unit>
}

/**
 * Result from submitting an interview answer.
 */
data class InterviewAnswerResult(
    val analysis: SpeechAnalysis,
    val followUpQuestion: InterviewQuestion?,
    val idealAnswerPoints: List<String>
)
