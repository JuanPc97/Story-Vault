package com.shadow.storyvault.domain

import com.shadow.storyvault.data.model.EventRelation

object EventRelations {
    const val PENDING_SCRIPT_HEADER = "SIN LÍNEA — PENDIENTES"

    fun canLink(
        sourceEventId: String,
        targetEventId: String,
        knownEventIds: Set<String>
    ): Boolean {
        if (sourceEventId.isBlank() || targetEventId.isBlank()) return false
        if (sourceEventId == targetEventId) return false
        return sourceEventId in knownEventIds && targetEventId in knownEventIds
    }

    fun withoutEvent(relations: List<EventRelation>, eventId: String): List<EventRelation> =
        relations.filter { it.sourceEventId != eventId && it.targetEventId != eventId }

    fun coversVisual(
        sourceEventId: String,
        targetEventId: String,
        relations: List<EventRelation>
    ): Boolean = relations.any {
        (it.sourceEventId == sourceEventId && it.targetEventId == targetEventId) ||
            (it.type == EventRelationType.PARALLEL &&
                it.sourceEventId == targetEventId &&
                it.targetEventId == sourceEventId)
    }
}
