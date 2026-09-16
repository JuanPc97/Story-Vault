package com.shadow.storyvault.domain.laboratory

enum class OpportunityKind {
    SECRET_UNSUSPECTED,
    SECRET_SUSPECTED_NOT_KNOWN,
    RELATION_UNTESTED,
    RELATION_STRAINED,
    GOAL_WITHOUT_OBSTACLE,
    CHARACTER_KNOWS_MORE,
    OPPOSITION_UNRESOLVED,
    CONSEQUENCE_OPEN
}

/**
 * Vista derivada del Ledger. No se persiste, no se acepta, no modifica estado.
 */
data class NarrativeOpportunity(
    val id: String,
    val kind: OpportunityKind,
    val subjectId: String? = null,
    val objectId: String? = null,
    val relatedIds: List<String> = emptyList(),
    val strength: Int = 0
)
