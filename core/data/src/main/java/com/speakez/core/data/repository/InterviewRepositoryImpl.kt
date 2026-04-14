package com.speakez.core.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.functions.FirebaseFunctions
import com.speakez.core.domain.model.*
import com.speakez.core.domain.repository.InterviewAnswerResult
import com.speakez.core.domain.repository.InterviewRepository
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class InterviewRepositoryImpl @Inject constructor(
    private val firebaseAuth: FirebaseAuth,
    private val firestore: FirebaseFirestore,
    private val functions: FirebaseFunctions
) : InterviewRepository {

    private val currentUid: String
        get() = firebaseAuth.currentUser?.uid ?: throw IllegalStateException("Not authenticated")

    override fun getRecentInterviews(limit: Int): Flow<List<InterviewSession>> = callbackFlow {
        val query = firestore
            .collection("users").document(currentUid)
            .collection("interviews")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(limit.toLong())

        val listener = query.addSnapshotListener { snapshot, error ->
            if (error != null) {
                close(error)
                return@addSnapshotListener
            }

            val interviews = snapshot?.documents?.mapNotNull { doc ->
                try {
                    InterviewSession(
                        interviewId = doc.id,
                        userId = doc.getString("userId") ?: "",
                        role = doc.getString("role") ?: "",
                        company = doc.getString("company"),
                        difficulty = Difficulty.valueOf(doc.getString("difficulty") ?: "MEDIUM"),
                        status = InterviewStatus.valueOf(doc.getString("status") ?: "IN_PROGRESS"),
                        createdAt = doc.getLong("createdAt") ?: 0L,
                        overallFeedback = doc.getString("overallFeedback")
                    )
                } catch (e: Exception) {
                    null
                }
            } ?: emptyList()

            trySend(interviews)
        }

        awaitClose { listener.remove() }
    }

    override suspend fun getInterview(interviewId: String): Result<InterviewSession> {
        return try {
            val doc = firestore
                .collection("users").document(currentUid)
                .collection("interviews").document(interviewId)
                .get().await()

            if (!doc.exists()) return Result.failure(Exception("Interview not found"))

            @Suppress("UNCHECKED_CAST")
            val questionsList = (doc.get("questions") as? List<Map<String, Any>>)?.map { q ->
                InterviewQuestion(
                    questionId = q["questionId"] as? String ?: "",
                    questionText = q["questionText"] as? String ?: "",
                    questionType = QuestionType.valueOf(q["questionType"] as? String ?: "BEHAVIORAL"),
                    order = (q["order"] as? Number)?.toInt() ?: 0,
                    userAnswer = q["userAnswer"] as? String,
                    followUpQuestion = q["followUpQuestion"] as? String
                )
            } ?: emptyList()

            val session = InterviewSession(
                interviewId = doc.id,
                userId = doc.getString("userId") ?: "",
                role = doc.getString("role") ?: "",
                company = doc.getString("company"),
                difficulty = Difficulty.valueOf(doc.getString("difficulty") ?: "MEDIUM"),
                questions = questionsList,
                status = InterviewStatus.valueOf(doc.getString("status") ?: "IN_PROGRESS"),
                createdAt = doc.getLong("createdAt") ?: 0L,
                overallFeedback = doc.getString("overallFeedback")
            )

            Result.success(session)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun generateInterviewQuestions(
        role: String,
        company: String?,
        difficulty: Difficulty,
        questionCount: Int
    ): Result<InterviewSession> {
        return try {
            val data = hashMapOf(
                "role" to role,
                "company" to (company ?: ""),
                "difficulty" to difficulty.name,
                "questionCount" to questionCount
            )

            val result = functions
                .getHttpsCallable("generateInterviewQuestions")
                .call(data)
                .await()

            @Suppress("UNCHECKED_CAST")
            val responseData = result.getData() as Map<String, Any>

            @Suppress("UNCHECKED_CAST")
            val dataMap = responseData["data"] as Map<String, Any>

            @Suppress("UNCHECKED_CAST")
            val questionMaps = dataMap["questions"] as List<Map<String, Any>>
            val questions = questionMaps.map { q ->
                InterviewQuestion(
                    questionId = q["questionId"] as? String ?: "",
                    questionText = q["questionText"] as? String ?: "",
                    questionType = QuestionType.valueOf(q["questionType"] as? String ?: "BEHAVIORAL"),
                    order = (q["order"] as? Number)?.toInt() ?: 0
                )
            }

            val session = InterviewSession(
                interviewId = dataMap["interviewId"] as? String ?: "",
                userId = currentUid,
                role = role,
                company = company,
                difficulty = difficulty,
                questions = questions,
                createdAt = System.currentTimeMillis(),
                status = InterviewStatus.IN_PROGRESS
            )

            Result.success(session)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun submitInterviewAnswer(
        interviewId: String,
        questionId: String,
        transcription: String,
        durationSeconds: Int
    ): Result<InterviewAnswerResult> {
        return try {
            val data = hashMapOf(
                "interviewId" to interviewId,
                "questionId" to questionId,
                "transcription" to transcription,
                "durationSeconds" to durationSeconds
            )

            val result = functions
                .getHttpsCallable("submitInterviewAnswer")
                .call(data)
                .await()

            @Suppress("UNCHECKED_CAST")
            val responseData = result.getData() as Map<String, Any>

            @Suppress("UNCHECKED_CAST")
            val dataMap = responseData["data"] as Map<String, Any>

            @Suppress("UNCHECKED_CAST")
            val analysisMap = dataMap["analysis"] as Map<String, Any>
            val fillerWordsList = (analysisMap["fillerWords"] as? List<Map<String, Any>>)?.map {
                FillerWordInstance(
                    word = it["word"] as? String ?: "",
                    count = (it["count"] as? Number)?.toInt() ?: 0
                )
            } ?: emptyList()

            val analysis = SpeechAnalysis(
                overallScore = (analysisMap["overallScore"] as? Number)?.toInt() ?: 0,
                clarityScore = (analysisMap["clarityScore"] as? Number)?.toInt() ?: 0,
                confidenceScore = (analysisMap["confidenceScore"] as? Number)?.toInt() ?: 0,
                fluencyScore = (analysisMap["fluencyScore"] as? Number)?.toInt() ?: 0,
                vocabularyScore = (analysisMap["vocabularyScore"] as? Number)?.toInt() ?: 0,
                structureScore = (analysisMap["structureScore"] as? Number)?.toInt() ?: 0,
                fillerWordCount = (analysisMap["fillerWordCount"] as? Number)?.toInt() ?: 0,
                fillerWords = fillerWordsList,
                wordsPerMinute = (analysisMap["wordsPerMinute"] as? Number)?.toInt() ?: 0,
                totalWordCount = (analysisMap["totalWordCount"] as? Number)?.toInt() ?: 0,
                sentimentTone = analysisMap["sentimentTone"] as? String ?: "",
                strengths = (analysisMap["strengths"] as? List<*>)?.filterIsInstance<String>() ?: emptyList(),
                improvements = (analysisMap["improvements"] as? List<*>)?.filterIsInstance<String>() ?: emptyList(),
                detailedFeedback = analysisMap["detailedFeedback"] as? String ?: "",
                suggestedExercises = (analysisMap["suggestedExercises"] as? List<*>)?.filterIsInstance<String>() ?: emptyList()
            )

            @Suppress("UNCHECKED_CAST")
            val followUpMap = dataMap["followUpQuestion"] as? Map<String, Any>
            val followUp = followUpMap?.let {
                InterviewQuestion(
                    questionId = it["questionId"] as? String ?: "",
                    questionText = it["questionText"] as? String ?: "",
                    questionType = QuestionType.valueOf(it["questionType"] as? String ?: "BEHAVIORAL")
                )
            }

            val idealPoints = (dataMap["idealAnswerPoints"] as? List<*>)
                ?.filterIsInstance<String>() ?: emptyList()

            Result.success(InterviewAnswerResult(analysis, followUp, idealPoints))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun completeInterview(interviewId: String): Result<Unit> {
        return updateInterviewStatus(interviewId, InterviewStatus.COMPLETED)
    }

    override suspend fun abandonInterview(interviewId: String): Result<Unit> {
        return updateInterviewStatus(interviewId, InterviewStatus.ABANDONED)
    }

    private suspend fun updateInterviewStatus(
        interviewId: String,
        status: InterviewStatus
    ): Result<Unit> {
        return try {
            firestore
                .collection("users").document(currentUid)
                .collection("interviews").document(interviewId)
                .update("status", status.name)
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
