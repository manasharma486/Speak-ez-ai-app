package com.speakez.core.data.service

import kotlin.math.roundToInt

/**
 * On-device speech preprocessing utilities.
 * Runs locally for real-time UI feedback during recording.
 * Definitive analysis is done server-side by Gemini.
 */
object SpeechPreprocessor {

    /** Common filler words for on-device detection */
    private val FILLER_WORDS = setOf(
        "um", "uh", "er", "ah", "hmm",
        "like", "you know", "basically",
        "actually", "literally", "so",
        "right", "i mean"
    )

    /**
     * Detect filler words in transcription text.
     * Returns a map of filler word → count.
     * Note: This is a simple word-match algorithm for real-time display.
     * Gemini provides context-aware detection server-side.
     */
    fun detectFillerWords(text: String): Map<String, Int> {
        val lowerText = text.lowercase()
        val words = lowerText.split("\\s+".toRegex())

        return FILLER_WORDS.associateWith { filler ->
            if (filler.contains(" ")) {
                // Multi-word filler: count occurrences in full text
                Regex("\\b${Regex.escape(filler)}\\b")
                    .findAll(lowerText).count()
            } else {
                words.count { it.trim(',', '.', '!', '?') == filler }
            }
        }.filter { it.value > 0 }
    }

    /**
     * Calculate words per minute from word count and duration.
     */
    fun calculateWPM(wordCount: Int, durationSeconds: Int): Int {
        if (durationSeconds == 0) return 0
        return (wordCount * 60.0 / durationSeconds).roundToInt()
    }

    /**
     * Count the total number of words in a transcription.
     */
    fun countWords(text: String): Int {
        return text.trim().split("\\s+".toRegex()).filter { it.isNotBlank() }.size
    }

    /**
     * Get a human-readable WPM assessment.
     */
    fun getWPMAssessment(wpm: Int): String {
        return when {
            wpm < 100 -> "Too slow — try to speak a bit faster"
            wpm < 120 -> "Slightly slow — good for emphasis, but pick up the pace slightly"
            wpm in 120..150 -> "Excellent pace — ideal for clear communication"
            wpm in 151..170 -> "Slightly fast — still understandable"
            else -> "Too fast — slow down for better clarity"
        }
    }

    /**
     * Format seconds to MM:SS display.
     */
    fun formatDuration(seconds: Int): String {
        val minutes = seconds / 60
        val remainingSeconds = seconds % 60
        return "%02d:%02d".format(minutes, remainingSeconds)
    }
}
