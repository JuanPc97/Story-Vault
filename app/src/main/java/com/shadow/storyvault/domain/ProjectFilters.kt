package com.shadow.storyvault.domain

import com.shadow.storyvault.data.model.Event

/**
 * Filtros de visibilidad. No modifican datos persistidos.
 * Vacío = se ve todo. Condiciones combinadas con AND.
 */
data class ProjectFilters(
    val storyLineIds: Set<String> = emptySet(),
    val unassigned: Boolean = false,
    val characterId: String? = null,
    val eventTypeId: String? = null,
    val scenarioId: String? = null
) {
    val isActive: Boolean
        get() = activeCount > 0

    val activeCount: Int
        get() {
            var n = storyLineIds.size
            if (unassigned) n++
            if (characterId != null) n++
            if (eventTypeId != null) n++
            if (scenarioId != null) n++
            return n
        }

    val chipLabel: String
        get() = if (!isActive) "Filtros" else "Filtros · $activeCount"

    fun matches(event: Event): Boolean {
        if (!storyOk(event)) return false
        if (characterId != null && characterId !in event.characterIds) return false
        if (eventTypeId != null && eventTypeId !in event.eventTypeIds) return false
        if (scenarioId != null && event.scenarioId != scenarioId) return false
        return true
    }

    fun apply(events: List<Event>): List<Event> =
        if (!isActive) events else events.filter { matches(it) }

    private fun storyOk(event: Event): Boolean {
        if (storyLineIds.isEmpty() && !unassigned) return true
        val inSelectedLine = event.storyLineIds.any { it in storyLineIds }
        val isUnassigned = unassigned && event.storyLineIds.isEmpty()
        return inSelectedLine || isUnassigned
    }

    companion object {
        val NONE = ProjectFilters()
    }
}
