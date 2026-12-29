package com.shadow.storyvault.domain.guide

import com.shadow.storyvault.domain.laboratory.Laboratory
import com.shadow.storyvault.domain.laboratory.LaboratorySpine
import com.shadow.storyvault.domain.laboratory.NarrativeOpportunity
import com.shadow.storyvault.domain.laboratory.OpportunityKind

data class ConstructionNeed(
    val opportunity: NarrativeOpportunity?,
    val kind: OpportunityKind?,
    val causedByLast: Boolean,
    val openPaths: Boolean,
    val lastAdded: String?,
    val prompt: ConstructionPrompt
)

/**
 * Elige la necesidad narrativa actual a partir de History + Ledger + oportunidades.
 * No persiste estado, no duplica el motor causal.
 */
object ConstructionProgression {

    fun need(session: GuideSession): ConstructionNeed {
        val current = Laboratory.opportunities(session)
        val last = session.history.lastOrNull()
        val lastAdded = last?.let { LaboratorySpine.historyPrompt(it) }
        if (last == null) {
            val picked = pick(current, emptySet(), emptySet(), session)
            return ConstructionNeed(
                opportunity = picked,
                kind = picked?.kind,
                causedByLast = false,
                openPaths = picked == null,
                lastAdded = null,
                prompt = promptFor(session, picked?.kind, causedByLast = false, openPaths = picked == null, lastAdded = null)
            )
        }
        val before = Laboratory.opportunities(session.copy(history = session.history.dropLast(1)))
        val previousIds = before.map { it.id }.toSet()
        val newborn = current.filter { it.id !in previousIds }
        val relatedIds = last.boundSlots.values.toSet()
        val picked = pick(current, newborn.map { it.id }.toSet(), relatedIds, session)
        val causedByLast = picked != null && picked.id in newborn.map { it.id }.toSet()
        val openPaths = newborn.isEmpty()
        return ConstructionNeed(
            opportunity = picked,
            kind = picked?.kind,
            causedByLast = causedByLast,
            openPaths = openPaths,
            lastAdded = lastAdded,
            prompt = promptFor(session, picked?.kind, causedByLast, openPaths, lastAdded)
        )
    }

    private fun pick(
        current: List<NarrativeOpportunity>,
        newbornIds: Set<String>,
        relatedIds: Set<String>,
        session: GuideSession
    ): NarrativeOpportunity? {
        if (current.isEmpty()) return null
        val offerKinds = Laboratory.offeredPlotPoints(session)
            .flatMap { it.point.opportunityKinds }
            .toSet()
        return current.maxWithOrNull(
            compareBy<NarrativeOpportunity> { score(it, newbornIds, relatedIds, offerKinds) }
                .thenBy { it.strength }
                .thenBy { it.id }
        )
    }

    private fun score(
        opportunity: NarrativeOpportunity,
        newbornIds: Set<String>,
        relatedIds: Set<String>,
        offerKinds: Set<OpportunityKind>
    ): Int {
        var score = opportunity.strength
        if (opportunity.id in newbornIds) score += 50
        val involved = listOfNotNull(opportunity.subjectId, opportunity.objectId) + opportunity.relatedIds
        if (relatedIds.isNotEmpty() && involved.any { it in relatedIds }) score += 40
        if (offerKinds.isEmpty() || opportunity.kind in offerKinds) score += 5
        return score
    }

    private fun promptFor(
        session: GuideSession,
        kind: OpportunityKind?,
        causedByLast: Boolean,
        openPaths: Boolean,
        lastAdded: String?
    ): ConstructionPrompt {
        val goal = ScriptGuide.displayValue(session, GuideIds.PROTAGONIST_GOAL)
            .ifBlank { "eso que persigue" }
        if (openPaths && kind == null) {
            return ConstructionPrompt(
                question = "¿Qué ocurre ahora?",
                why = "La historia puede seguir por varios caminos."
            )
        }
        if (openPaths) {
            val base = LaboratoryExperience.constructionPrompt(session, kind)
            return ConstructionPrompt(
                question = base.question,
                why = "La historia puede seguir por varios caminos."
            )
        }
        if (!causedByLast) {
            return LaboratoryExperience.constructionPrompt(session, kind)
        }
        return when (kind) {
            OpportunityKind.SECRET_UNSUSPECTED -> ConstructionPrompt(
                question = "¿Qué sale a la luz?",
                why = "Hay algo en juego que el protagonista todavía no ve."
            )
            OpportunityKind.SECRET_SUSPECTED_NOT_KNOWN -> ConstructionPrompt(
                question = "¿Qué hace el protagonista con esa información?",
                why = "Sabe que existe una pista, pero todavía no sabe qué significa."
            )
            OpportunityKind.CHARACTER_KNOWS_MORE -> ConstructionPrompt(
                question = "¿Qué hace alguien con lo que sabe?",
                why = "La última decisión dejó una ventaja de información abierta."
            )
            OpportunityKind.RELATION_UNTESTED -> ConstructionPrompt(
                question = "¿Qué pone a prueba esa relación?",
                why = "Un vínculo importante todavía no ha costado nada."
            )
            OpportunityKind.RELATION_STRAINED -> ConstructionPrompt(
                question = "¿Qué ocurre ahora entre ellos?",
                why = "Lo que acaba de ocurrir ha tensado una relación."
            )
            OpportunityKind.OPPOSITION_UNRESOLVED -> ConstructionPrompt(
                question = "¿Cómo se enfrenta ahora?",
                why = "La oposición sigue abierta después de lo que acaba de ocurrir."
            )
            OpportunityKind.CONSEQUENCE_OPEN -> ConstructionPrompt(
                question = "¿Qué consecuencia deja esta decisión?",
                why = "Lo que acaba de ocurrir todavía no ha cobrado su precio."
            )
            OpportunityKind.GOAL_WITHOUT_OBSTACLE -> ConstructionPrompt(
                question = "¿Qué lo obliga a actuar?",
                why = "El protagonista quiere $goal, y la situación sigue pidiendo un obstáculo."
            )
            null -> ConstructionPrompt(
                question = "¿Qué ocurre ahora?",
                why = lastAdded?.let { "Viene de lo que acaba de ocurrir." }
                    ?: "Sigue a partir de lo que ya has construido."
            )
        }
    }
}
