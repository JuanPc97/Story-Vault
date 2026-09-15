package com.shadow.storyvault.domain

import com.shadow.storyvault.data.model.Character
import com.shadow.storyvault.data.model.Event
import com.shadow.storyvault.data.model.Scenario

data class ProjectSearchResults(
    val query: String,
    val events: List<Event>,
    val characters: List<Character>,
    val scenarios: List<Scenario>
) {
    val isEmpty: Boolean get() = events.isEmpty() && characters.isEmpty() && scenarios.isEmpty()

    companion object {
        val NONE = ProjectSearchResults("", emptyList(), emptyList(), emptyList())
    }
}

/**
 * Búsqueda en el proyecto ya cargado. No relanza Room ni interpreta el texto.
 */
object ProjectSearch {
    fun query(
        raw: String,
        events: List<Event>,
        characters: List<Character>,
        scenarios: List<Scenario>
    ): ProjectSearchResults {
        val needle = raw.trim()
        if (needle.isEmpty()) {
            return ProjectSearchResults(needle, emptyList(), emptyList(), emptyList())
        }
        return ProjectSearchResults(
            query = needle,
            events = events.filter { eventMatches(it, needle) },
            characters = characters.filter { TextMatch.contains(it.name, needle) },
            scenarios = scenarios.filter { TextMatch.contains(it.name, needle) }
        )
    }

    private fun eventMatches(event: Event, needle: String): Boolean =
        TextMatch.contains(event.title, needle) ||
            TextMatch.contains(event.summary, needle) ||
            TextMatch.contains(event.developmentText, needle)
}
