package com.shadow.storyvault.domain

import com.shadow.storyvault.data.model.Act
import com.shadow.storyvault.data.model.Event

data class ActProgress(val act: Act, val total: Int, val written: Int, val words: Int)

data class StoryProgress(
    val acts: List<ActProgress>,
    val events: Int,
    val summarized: Int,
    val written: Int,
    val words: Int
) {
    val fraction: Float get() = if (events == 0) 0f else written / events.toFloat()

    companion object {
        fun of(acts: List<Act>, events: List<Event>): StoryProgress {
            val words = events.associate { it.id to countWords(it.developmentText) }
            return StoryProgress(
                acts = acts.sortedBy { it.order }.map { act ->
                    val own = events.filter { it.actId == act.id }
                    ActProgress(act, own.size, own.count { it.developmentText.isNotBlank() }, own.sumOf { words[it.id] ?: 0 })
                },
                events = events.size,
                summarized = events.count { it.summary.isNotBlank() },
                written = events.count { it.developmentText.isNotBlank() },
                words = words.values.sum()
            )
        }

        /** Palabras de prosa: los signos de formato (`#`, `-`, `**`) no cuentan. */
        fun countWords(text: String): Int =
            text.split(Regex("\\s+")).count { word -> word.any { it.isLetterOrDigit() } }
    }
}
