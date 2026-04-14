package com.speakez.core.data.di

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.functions.FirebaseFunctions
import com.speakez.core.data.repository.AuthRepositoryImpl
import com.speakez.core.data.repository.InterviewRepositoryImpl
import com.speakez.core.data.repository.ProgressRepositoryImpl
import com.speakez.core.data.repository.SessionRepositoryImpl
import com.speakez.core.domain.repository.AuthRepository
import com.speakez.core.domain.repository.InterviewRepository
import com.speakez.core.domain.repository.ProgressRepository
import com.speakez.core.domain.repository.SessionRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Hilt module in the data layer that binds repository interfaces to implementations.
 * This provides an alternative to the AppModule in the app layer — you can use either.
 * Having it in :core:data ensures the data layer is self-contained.
 */
@Module
@InstallIn(SingletonComponent::class)
object DataModule {

    @Provides
    @Singleton
    fun provideFirebaseAuth(): FirebaseAuth = FirebaseAuth.getInstance()

    @Provides
    @Singleton
    fun provideFirestore(): FirebaseFirestore = FirebaseFirestore.getInstance()

    @Provides
    @Singleton
    fun provideFirebaseFunctions(): FirebaseFunctions = FirebaseFunctions.getInstance()

    @Provides
    @Singleton
    fun provideAuthRepository(): AuthRepository = com.speakez.core.data.repository.MockAuthRepository()

    @Provides
    @Singleton
    fun provideSessionRepository(): SessionRepository = com.speakez.core.data.repository.MockSessionRepository()

    @Provides
    @Singleton
    fun provideInterviewRepository(): InterviewRepository = com.speakez.core.data.repository.MockInterviewRepository()

    @Provides
    @Singleton
    fun provideProgressRepository(): ProgressRepository = com.speakez.core.data.repository.MockProgressRepository()
}
