package com.speakez.core.domain.model

import kotlinx.serialization.Serializable

/**
 * Wrapper for practice topic generation from AI.
 */
@Serializable
data class PracticeTopic(
    val topic: String = "",
    val prompt: String = "",
    val tips: List<String> = emptyList(),
    val suggestedDuration: Int = 120
)
