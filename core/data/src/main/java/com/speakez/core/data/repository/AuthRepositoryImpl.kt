package com.speakez.core.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FirebaseFirestore
import com.speakez.core.domain.model.SkillLevel
import com.speakez.core.domain.model.User
import com.speakez.core.domain.repository.AuthRepository
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepositoryImpl @Inject constructor(
    private val firebaseAuth: FirebaseAuth,
    private val firestore: FirebaseFirestore
) : AuthRepository {

    override val currentUser: Flow<User?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            val firebaseUser = auth.currentUser
            if (firebaseUser != null) {
                trySend(
                    User(
                        uid = firebaseUser.uid,
                        displayName = firebaseUser.displayName ?: "",
                        email = firebaseUser.email ?: "",
                        photoUrl = firebaseUser.photoUrl?.toString(),
                        createdAt = firebaseUser.metadata?.creationTimestamp ?: 0L
                    )
                )
            } else {
                trySend(null)
            }
        }
        firebaseAuth.addAuthStateListener(listener)
        awaitClose { firebaseAuth.removeAuthStateListener(listener) }
    }

    override fun isAuthenticated(): Boolean {
        return firebaseAuth.currentUser != null
    }

    override suspend fun signInWithGoogle(idToken: String): Result<User> {
        return try {
            val credential = GoogleAuthProvider.getCredential(idToken, null)
            val authResult = firebaseAuth.signInWithCredential(credential).await()
            val firebaseUser = authResult.user
                ?: return Result.failure(Exception("Authentication failed"))

            val user = User(
                uid = firebaseUser.uid,
                displayName = firebaseUser.displayName ?: "",
                email = firebaseUser.email ?: "",
                photoUrl = firebaseUser.photoUrl?.toString(),
                createdAt = System.currentTimeMillis()
            )

            // Create/update user document in Firestore
            val userDoc = firestore.collection("users").document(user.uid).get().await()
            if (!userDoc.exists()) {
                firestore.collection("users").document(user.uid).set(
                    hashMapOf(
                        "uid" to user.uid,
                        "displayName" to user.displayName,
                        "email" to user.email,
                        "photoUrl" to user.photoUrl,
                        "createdAt" to user.createdAt,
                        "totalSessions" to 0,
                        "currentStreak" to 0,
                        "longestStreak" to 0,
                        "lastSessionDate" to null,
                        "preferredTopics" to emptyList<String>(),
                        "skillLevel" to SkillLevel.BEGINNER.name
                    )
                ).await()
            }

            Result.success(user)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun signOut() {
        firebaseAuth.signOut()
    }

    override suspend fun updateUserProfile(user: User): Result<Unit> {
        return try {
            val uid = firebaseAuth.currentUser?.uid
                ?: return Result.failure(Exception("Not authenticated"))
            firestore.collection("users").document(uid).update(
                mapOf(
                    "displayName" to user.displayName,
                    "preferredTopics" to user.preferredTopics,
                    "skillLevel" to user.skillLevel.name
                )
            ).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun deleteAccount(): Result<Unit> {
        return try {
            val uid = firebaseAuth.currentUser?.uid
                ?: return Result.failure(Exception("Not authenticated"))
            // Delete Firestore data
            firestore.collection("users").document(uid).delete().await()
            // Delete Firebase Auth account
            firebaseAuth.currentUser?.delete()?.await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
