package com.speakez.core.data.repository

import com.speakez.core.domain.model.*
import com.speakez.core.domain.repository.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

class MockAuthRepository : AuthRepository {
    override val currentUser: Flow<User?> = flowOf(User(uid = "user123", email = "test@example.com", displayName = "Showcase User"))
    override fun isAuthenticated(): Boolean = true
    override suspend fun signInWithGoogle(idToken: String): Result<User> {
        delay(1000)
        return Result.success(User(uid = "user123", email = "test@example.com", displayName = "Showcase User"))
    }
    override suspend fun signOut() {}
    override suspend fun updateUserProfile(user: User): Result<Unit> = Result.success(Unit)
    override suspend fun deleteAccount(): Result<Unit> = Result.success(Unit)
}

class MockInterviewRepository : InterviewRepository {
    override fun getRecentInterviews(limit: Int): Flow<List<InterviewSession>> = flowOf(emptyList())
    override suspend fun getInterview(interviewId: String): Result<InterviewSession> {
        return Result.success(InterviewSession(interviewId = interviewId, userId = "user123", role = "Mock Role"))
    }
    override suspend fun generateInterviewQuestions(role: String, company: String?, difficulty: Difficulty, questionCount: Int): Result<InterviewSession> {
        delay(1500)
        return Result.success(InterviewSession(interviewId = "session1", role = role, company = company, difficulty = difficulty, questions = listOf(InterviewQuestion(questionId = "q1", questionText = "Tell me about yourself.", questionType = QuestionType.INTRODUCTION))))
    }
    override suspend fun submitInterviewAnswer(interviewId: String, questionId: String, transcription: String, durationSeconds: Int): Result<InterviewAnswerResult> {
        delay(1500)
        return Result.success(InterviewAnswerResult(SpeechAnalysis(85, 80, 80, 80, 80, 80, 2, listOf(), 120, 50, "Clear", listOf(), listOf(), "Great job", listOf()), null, listOf("Key point 1")))
    }
    override suspend fun completeInterview(interviewId: String): Result<Unit> = Result.success(Unit)
    override suspend fun abandonInterview(interviewId: String): Result<Unit> = Result.success(Unit)
}

class MockProgressRepository : ProgressRepository {
    override suspend fun getProgressSummary(period: String, startDate: String, endDate: String): Result<ProgressSummary> {
        delay(500)
        return Result.success(ProgressSummary(totalSessions = 5, totalPracticeMinutes = 30, averageScore = 82, bestScore = 95, currentStreak = 3, scoreImprovement = 5.0f, topStrength = "Fluency", topWeakness = "Vocabulary"))
    }
    override fun observeProgress(): Flow<ProgressSummary> {
        return flowOf(ProgressSummary(totalSessions = 5, totalPracticeMinutes = 30, averageScore = 82, bestScore = 95, currentStreak = 3, scoreImprovement = 5.0f, topStrength = "Fluency", topWeakness = "Vocabulary"))
    }
}

class MockSessionRepository : SessionRepository {
    override fun getRecentSessions(limit: Int): Flow<List<PracticeSession>> = flowOf(emptyList())
    override suspend fun getSession(sessionId: String): Result<PracticeSession> {
        return Result.success(PracticeSession(sessionId = sessionId, userId = "user123", type = SessionType.FREE_PRACTICE, topic = "Mock", transcription = "Mock", durationSeconds = 1, createdAt = 0L, analysis = null))
    }
    override suspend fun analyzeSpeech(transcription: String, durationSeconds: Int, sessionType: SessionType, topic: String, prompt: String): Result<Pair<String, SpeechAnalysis>> {
        delay(2000)
        val mockAnalysis = SpeechAnalysis(overallScore = 85, clarityScore = 88, confidenceScore = 82, fluencyScore = 90, vocabularyScore = 80, structureScore = 85, fillerWordCount = 2, fillerWords = listOf(), wordsPerMinute = 120, totalWordCount = 50, sentimentTone = "Confident and clear", strengths = listOf("Good pacing"), improvements = listOf("More transitions"), detailedFeedback = "Great job overall.", suggestedExercises = listOf("Read aloud"))
        return Result.success(Pair("session123", mockAnalysis))
    }
    override suspend fun generatePracticeTopic(sessionType: SessionType, skillLevel: String, preferredTopics: List<String>): Result<PracticeTopic> {
        delay(500)
        return Result.success(PracticeTopic(topic = "AI Future", prompt = "Discuss AI ethics", tips = listOf("Speak slowly"), suggestedDuration = 60))
    }
    override suspend fun deleteSession(sessionId: String): Result<Unit> = Result.success(Unit)
}
