package com.speakez.core.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.functions.FirebaseFunctions
import com.speakez.core.domain.model.PracticeSession
import com.speakez.core.domain.model.PracticeTopic
import com.speakez.core.domain.model.SessionType
import com.speakez.core.domain.model.SpeechAnalysis
import com.speakez.core.domain.model.FillerWordInstance
import com.speakez.core.domain.repository.SessionRepository
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SessionRepositoryImpl @Inject constructor(
    private val firebaseAuth: FirebaseAuth,
    private val firestore: FirebaseFirestore,
    private val functions: FirebaseFunctions
) : SessionRepository {

    private val currentUid: String
        get() = firebaseAuth.currentUser?.uid ?: throw IllegalStateException("Not authenticated")

    override fun getRecentSessions(limit: Int): Flow<List<PracticeSession>> = callbackFlow {
        val query = firestore
            .collection("users").document(currentUid)
            .collection("sessions")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(limit.toLong())

        val listener = query.addSnapshotListener { snapshot, error ->
            if (error != null) {
                close(error)
                return@addSnapshotListener
            }

            val sessions = snapshot?.documents?.mapNotNull { doc ->
                doc.toSession()
            } ?: emptyList()

            trySend(sessions)
        }

        awaitClose { listener.remove() }
    }

    override suspend fun getSession(sessionId: String): Result<PracticeSession> {
        return try {
            val doc = firestore
                .collection("users").document(currentUid)
                .collection("sessions").document(sessionId)
                .get().await()

            val session = doc.toSession()
                ?: return Result.failure(Exception("Session not found"))

            Result.success(session)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun analyzeSpeech(
        transcription: String,
        durationSeconds: Int,
        sessionType: SessionType,
        topic: String,
        prompt: String
    ): Result<Pair<String, SpeechAnalysis>> {
        return try {
            val data = hashMapOf(
                "transcription" to transcription,
                "durationSeconds" to durationSeconds,
                "sessionType" to sessionType.name,
                "topic" to topic,
                "prompt" to prompt
            )

            val result = functions
                .getHttpsCallable("analyzeSpeech")
                .call(data)
                .await()

            @Suppress("UNCHECKED_CAST")
            val responseData = result.getData() as Map<String, Any>
            val success = responseData["success"] as? Boolean ?: false

            if (!success) {
                @Suppress("UNCHECKED_CAST")
                val error = responseData["error"] as? Map<String, Any>
                val message = error?.get("message") as? String ?: "Analysis failed"
                return Result.failure(Exception(message))
            }

            @Suppress("UNCHECKED_CAST")
            val dataMap = responseData["data"] as Map<String, Any>
            val sessionId = dataMap["sessionId"] as String

            @Suppress("UNCHECKED_CAST")
            val analysisMap = dataMap["analysis"] as Map<String, Any>
            val analysis = analysisMap.toSpeechAnalysis()

            Result.success(Pair(sessionId, analysis))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun generatePracticeTopic(
        sessionType: SessionType,
        skillLevel: String,
        preferredTopics: List<String>
    ): Result<PracticeTopic> {
        return try {
            val data = hashMapOf(
                "sessionType" to sessionType.name,
                "skillLevel" to skillLevel,
                "preferredTopics" to preferredTopics
            )

            val result = functions
                .getHttpsCallable("generatePracticeTopic")
                .call(data)
                .await()

            @Suppress("UNCHECKED_CAST")
            val responseData = result.getData() as Map<String, Any>

            @Suppress("UNCHECKED_CAST")
            val dataMap = responseData["data"] as Map<String, Any>

            val topic = PracticeTopic(
                topic = dataMap["topic"] as? String ?: "",
                prompt = dataMap["prompt"] as? String ?: "",
                tips = (dataMap["tips"] as? List<*>)?.filterIsInstance<String>() ?: emptyList(),
                suggestedDuration = (dataMap["suggestedDuration"] as? Number)?.toInt() ?: 120
            )

            Result.success(topic)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun deleteSession(sessionId: String): Result<Unit> {
        return try {
            firestore
                .collection("users").document(currentUid)
                .collection("sessions").document(sessionId)
                .delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- Mapping helpers ---

    private fun com.google.firebase.firestore.DocumentSnapshot.toSession(): PracticeSession? {
        return try {
            @Suppress("UNCHECKED_CAST")
            val analysisMap = get("analysis") as? Map<String, Any>

            PracticeSession(
                sessionId = id,
                userId = getString("userId") ?: "",
                type = SessionType.valueOf(getString("type") ?: "FREE_PRACTICE"),
                topic = getString("topic") ?: "",
                prompt = getString("prompt") ?: "",
                transcription = getString("transcription") ?: "",
                durationSeconds = getLong("durationSeconds")?.toInt() ?: 0,
                createdAt = getLong("createdAt") ?: 0L,
                analysis = analysisMap?.toSpeechAnalysis()
            )
        } catch (e: Exception) {
            null
        }
    }

    @Suppress("UNCHECKED_CAST")
    private fun Map<String, Any>.toSpeechAnalysis(): SpeechAnalysis {
        val fillerWordsList = (this["fillerWords"] as? List<Map<String, Any>>)?.map {
            FillerWordInstance(
                word = it["word"] as? String ?: "",
                count = (it["count"] as? Number)?.toInt() ?: 0
            )
        } ?: emptyList()

        return SpeechAnalysis(
            overallScore = (this["overallScore"] as? Number)?.toInt() ?: 0,
            clarityScore = (this["clarityScore"] as? Number)?.toInt() ?: 0,
            confidenceScore = (this["confidenceScore"] as? Number)?.toInt() ?: 0,
            fluencyScore = (this["fluencyScore"] as? Number)?.toInt() ?: 0,
            vocabularyScore = (this["vocabularyScore"] as? Number)?.toInt() ?: 0,
            structureScore = (this["structureScore"] as? Number)?.toInt() ?: 0,
            fillerWordCount = (this["fillerWordCount"] as? Number)?.toInt() ?: 0,
            fillerWords = fillerWordsList,
            wordsPerMinute = (this["wordsPerMinute"] as? Number)?.toInt() ?: 0,
            totalWordCount = (this["totalWordCount"] as? Number)?.toInt() ?: 0,
            sentimentTone = this["sentimentTone"] as? String ?: "",
            strengths = (this["strengths"] as? List<*>)?.filterIsInstance<String>() ?: emptyList(),
            improvements = (this["improvements"] as? List<*>)?.filterIsInstance<String>() ?: emptyList(),
            detailedFeedback = this["detailedFeedback"] as? String ?: "",
            suggestedExercises = (this["suggestedExercises"] as? List<*>)?.filterIsInstance<String>() ?: emptyList()
        )
    }
}
