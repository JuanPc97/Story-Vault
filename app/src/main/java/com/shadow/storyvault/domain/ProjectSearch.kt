package com.shadow.storyvault.domain

import com.shadow.storyvault.data.model.Character
import com.shadow.storyvault.data.model.Event
import com.shadow.storyvault.data.model.Note
import com.shadow.storyvault.data.model.Scenario

data class ProjectSearchResults(
    val query: String,
    val events: List<Event>,
    val characters: List<Character>,
    val scenarios: List<Scenario>,
    val notes: List<Note> = emptyList()
) {
    val isEmpty: Boolean
        get() = events.isEmpty() && characters.isEmpty() && scenarios.isEmpty() && notes.isEmpty()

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
        scenarios: List<Scenario>,
        notes: List<Note> = emptyList()
    ): ProjectSearchResults {
        val needle = raw.trim()
        if (needle.isEmpty()) {
            return ProjectSearchResults(needle, emptyList(), emptyList(), emptyList())
        }
        return ProjectSearchResults(
            query = needle,
            events = events.filter { eventMatches(it, needle) },
            characters = characters.filter { c ->
                listOf(
                    c.name, c.role.orEmpty(), c.description, c.personality, c.goal, c.motivation, c.fear, c.arc, c.backstory, c.notes
                ).any { TextMatch.contains(it, needle) }
            },
            scenarios = scenarios.filter { TextMatch.contains(it.name, needle) || TextMatch.contains(it.description, needle) },
            notes = notes.filter {
                TextMatch.contains(it.title.orEmpty(), needle) || TextMatch.contains(it.text, needle)
            }
        )
    }

    private fun eventMatches(event: Event, needle: String): Boolean =
        TextMatch.contains(event.title, needle) ||
            TextMatch.contains(event.summary, needle) ||
            TextMatch.contains(event.developmentText, needle)
}
