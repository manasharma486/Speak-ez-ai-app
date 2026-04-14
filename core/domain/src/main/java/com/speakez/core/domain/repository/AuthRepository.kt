package com.speakez.core.domain.repository

import com.speakez.core.domain.model.User
import kotlinx.coroutines.flow.Flow

/**
 * Repository for user authentication and profile management.
 */
interface AuthRepository {
    /** Observable stream of the current user. Null when signed out. */
    val currentUser: Flow<User?>

    /** Check if user is currently authenticated. */
    fun isAuthenticated(): Boolean

    /** Sign in with Google credential token. */
    suspend fun signInWithGoogle(idToken: String): Result<User>

    /** Sign out the current user. */
    suspend fun signOut()

    /** Update user profile fields. */
    suspend fun updateUserProfile(user: User): Result<Unit>

    /** Delete user account and all associated data. */
    suspend fun deleteAccount(): Result<Unit>
}
