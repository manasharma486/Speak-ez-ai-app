package com.speakez.core.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class SpeechAnalysis(
    val overallScore: Int = 0,
    val clarityScore: Int = 0,
    val confidenceScore: Int = 0,
    val fluencyScore: Int = 0,
    val vocabularyScore: Int = 0,
    val structureScore: Int = 0,
    val fillerWordCount: Int = 0,
    val fillerWords: List<FillerWordInstance> = emptyList(),
    val wordsPerMinute: Int = 0,
    val totalWordCount: Int = 0,
    val sentimentTone: String = "",
    val strengths: List<String> = emptyList(),
    val improvements: List<String> = emptyList(),
    val detailedFeedback: String = "",
    val suggestedExercises: List<String> = emptyList()
)

@Serializable
data class FillerWordInstance(
    val word: String = "",
    val count: Int = 0
)
