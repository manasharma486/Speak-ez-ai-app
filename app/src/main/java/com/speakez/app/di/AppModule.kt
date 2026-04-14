package com.speakez.app.di

import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/**
 * App-level Hilt module.
 *
 * All Firebase and Repository bindings are provided by [com.speakez.core.data.di.DataModule]
 * in the :core:data module, keeping the data layer self-contained.
 *
 * Add app-specific dependencies here (e.g., analytics, feature flags, etc.)
 */
@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    // App-level dependencies go here.
    // Repository bindings are in DataModule (core:data).
}
