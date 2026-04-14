package com.speakez.core.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class InterviewSession(
    val interviewId: String = "",
    val userId: String = "",
    val role: String = "",
    val company: String? = null,
    val difficulty: Difficulty = Difficulty.MEDIUM,
    val questions: List<InterviewQuestion> = emptyList(),
    val overallFeedback: String? = null,
    val createdAt: Long = 0L,
    val status: InterviewStatus = InterviewStatus.IN_PROGRESS
)

@Serializable
data class InterviewQuestion(
    val questionId: String = "",
    val questionText: String = "",
    val questionType: QuestionType = QuestionType.BEHAVIORAL,
    val order: Int = 0,
    val userAnswer: String? = null,
    val aiAnalysis: SpeechAnalysis? = null,
    val followUpQuestion: String? = null,
    val idealAnswerPoints: List<String>? = null
)

@Serializable
enum class Difficulty { EASY, MEDIUM, HARD }

@Serializable
enum class InterviewStatus { IN_PROGRESS, COMPLETED, ABANDONED }

@Serializable
enum class QuestionType { BEHAVIORAL, TECHNICAL, SITUATIONAL, INTRODUCTION }
