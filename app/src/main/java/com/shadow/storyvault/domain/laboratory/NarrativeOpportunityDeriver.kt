package com.shadow.storyvault.domain.laboratory

import com.shadow.storyvault.domain.narrative.NarrativeSeat

/**
 * Deriva oportunidades del Ledger actual. Pura, determinista, sin memoria propia.
 */
object NarrativeOpportunityDeriver {

    fun derive(ledger: StoryLedger): List<NarrativeOpportunity> {
        val found = mutableListOf<NarrativeOpportunity>()
        found += secretUnsuspected(ledger)
        found += secretSuspectedNotKnown(ledger)
        found += relationUntested(ledger)
        found += relationStrained(ledger)
        found += goalWithoutObstacle(ledger)
        found += characterKnowsMore(ledger)
        found += oppositionUnresolved(ledger)
        found += consequenceOpen(ledger)
        return found.sortedWith(
            compareBy<NarrativeOpportunity> { it.kind.ordinal }
                .thenBy { it.id }
        )
    }

    fun affinity(point: PlotPoint, opportunities: List<NarrativeOpportunity>): Int {
        if (point.opportunityKinds.isEmpty() || opportunities.isEmpty()) return 0
        val open = opportunities.map { it.kind }.toSet()
        val matches = point.opportunityKinds.count { it in open }
        if (matches == 0) return 0
        val strongest = opportunities
            .filter { it.kind in point.opportunityKinds }
            .maxOf { it.strength }
        return matches * 4 + strongest.coerceAtMost(2)
    }

    fun matchingPlotPoints(
        opportunities: List<NarrativeOpportunity>,
        points: List<PlotPoint> = PlotPointCatalog.all
    ): List<PlotPoint> {
        val open = opportunities.map { it.kind }.toSet()
        if (open.isEmpty()) return emptyList()
        return points.filter { point ->
            point.opportunityKinds.any { it in open }
        }
    }

    private fun protagonist(ledger: StoryLedger): LedgerEntity? =
        ledger.entities.find { NarrativeSeat.PROTAGONIST in it.seats }
            ?: ledger.entity(LedgerIds.PROTAGONIST)

    private fun secretUnsuspected(ledger: StoryLedger): List<NarrativeOpportunity> {
        val hero = protagonist(ledger) ?: return emptyList()
        return ledger.entitiesOf(EntityKind.SECRET).mapNotNull { secret ->
            if (ledger.hasAssertion(Assertion(hero.id, Predicate.SUSPECTS, secret.id))) return@mapNotNull null
            if (ledger.knows(hero.id, secret.id)) return@mapNotNull null
            NarrativeOpportunity(
                id = "secret_unsuspected:${secret.id}",
                kind = OpportunityKind.SECRET_UNSUSPECTED,
                subjectId = hero.id,
                objectId = secret.id,
                strength = 2
            )
        }
    }

    private fun secretSuspectedNotKnown(ledger: StoryLedger): List<NarrativeOpportunity> {
        val hero = protagonist(ledger) ?: return emptyList()
        return ledger.entitiesOf(EntityKind.SECRET).mapNotNull { secret ->
            if (!ledger.hasAssertion(Assertion(hero.id, Predicate.SUSPECTS, secret.id))) return@mapNotNull null
            if (ledger.knows(hero.id, secret.id)) return@mapNotNull null
            NarrativeOpportunity(
                id = "secret_suspected_not_known:${secret.id}",
                kind = OpportunityKind.SECRET_SUSPECTED_NOT_KNOWN,
                subjectId = hero.id,
                objectId = secret.id,
                strength = 3
            )
        }
    }

    private fun relationUntested(ledger: StoryLedger): List<NarrativeOpportunity> {
        val close = setOf(RelatedType.TRUST, RelatedType.CARE, RelatedType.RESPECT)
        if (!hasContextualPressure(ledger)) return emptyList()
        val seen = linkedSetOf<String>()
        val result = mutableListOf<NarrativeOpportunity>()
        ledger.assertions.forEach { assertion ->
            if (assertion.predicate != Predicate.RELATED) return@forEach
            val type = assertion.relatedType ?: return@forEach
            if (type !in close) return@forEach
            val a = assertion.subjectId
            val b = assertion.objectId
            val key = pairKey(a, b)
            if (!seen.add(key)) return@forEach
            if (hasRelated(ledger, a, b, RelatedType.STRAIN)) return@forEach
            if (!bothAliveCharacters(ledger, a, b)) return@forEach
            result += NarrativeOpportunity(
                id = "relation_untested:$key",
                kind = OpportunityKind.RELATION_UNTESTED,
                subjectId = a,
                objectId = b,
                relatedIds = listOf(a, b),
                strength = 1
            )
        }
        return result
    }

    private fun relationStrained(ledger: StoryLedger): List<NarrativeOpportunity> {
        val seen = linkedSetOf<String>()
        val result = mutableListOf<NarrativeOpportunity>()
        ledger.assertions.forEach { assertion ->
            if (assertion.predicate != Predicate.RELATED) return@forEach
            if (assertion.relatedType != RelatedType.STRAIN) return@forEach
            val a = assertion.subjectId
            val b = assertion.objectId
            val key = pairKey(a, b)
            if (!seen.add(key)) return@forEach
            if (ledger.entity(a) == null || ledger.entity(b) == null) return@forEach
            result += NarrativeOpportunity(
                id = "relation_strained:$key",
                kind = OpportunityKind.RELATION_STRAINED,
                subjectId = a,
                objectId = b,
                relatedIds = listOf(a, b),
                strength = 2
            )
        }
        return result
    }

    private fun goalWithoutObstacle(ledger: StoryLedger): List<NarrativeOpportunity> {
        val goal = ledger.goal ?: return emptyList()
        if (goal.status != GoalStatus.ACTIVE) return emptyList()
        val owner = ledger.entity(goal.ownerId) ?: return emptyList()
        val opposed = ledger.assertions.any { assertion ->
            assertion.predicate == Predicate.OPPOSES &&
                (assertion.objectId == owner.id || assertion.subjectId == owner.id)
        }
        if (opposed) return emptyList()
        return listOf(
            NarrativeOpportunity(
                id = "goal_without_obstacle:${goal.id}",
                kind = OpportunityKind.GOAL_WITHOUT_OBSTACLE,
                subjectId = owner.id,
                objectId = goal.id,
                strength = 2
            )
        )
    }

    private fun characterKnowsMore(ledger: StoryLedger): List<NarrativeOpportunity> {
        val hero = protagonist(ledger) ?: return emptyList()
        val result = mutableListOf<NarrativeOpportunity>()
        ledger.entitiesOf(EntityKind.SECRET).forEach { secret ->
            if (ledger.knows(hero.id, secret.id)) return@forEach
            ledger.entities.forEach { entity ->
                if (entity.kind != EntityKind.CHARACTER) return@forEach
                if (entity.id == hero.id) return@forEach
                if (!entity.alive) return@forEach
                if (!ledger.knows(entity.id, secret.id)) return@forEach
                result += NarrativeOpportunity(
                    id = "character_knows_more:${entity.id}:${secret.id}",
                    kind = OpportunityKind.CHARACTER_KNOWS_MORE,
                    subjectId = entity.id,
                    objectId = secret.id,
                    relatedIds = listOf(hero.id),
                    strength = 3
                )
            }
        }
        return result
    }

    private fun oppositionUnresolved(ledger: StoryLedger): List<NarrativeOpportunity> {
        val seen = linkedSetOf<String>()
        val result = mutableListOf<NarrativeOpportunity>()
        ledger.assertions.forEach { assertion ->
            if (assertion.predicate != Predicate.OPPOSES) return@forEach
            val a = assertion.subjectId
            val b = assertion.objectId
            val key = pairKey(a, b)
            if (!seen.add(key)) return@forEach
            if (!bothPresentAndAlive(ledger, a, b)) return@forEach
            result += NarrativeOpportunity(
                id = "opposition_unresolved:$key",
                kind = OpportunityKind.OPPOSITION_UNRESOLVED,
                subjectId = a,
                objectId = b,
                relatedIds = listOf(a, b),
                strength = 1
            )
        }
        return result
    }

    private fun consequenceOpen(ledger: StoryLedger): List<NarrativeOpportunity> {
        val hero = protagonist(ledger) ?: return emptyList()
        val goal = ledger.goal ?: return emptyList()
        if (goal.status != GoalStatus.FULFILLED && goal.status != GoalStatus.FAILED) return emptyList()
        val strain = ledger.assertions.firstOrNull { assertion ->
            assertion.predicate == Predicate.RELATED &&
                assertion.relatedType == RelatedType.STRAIN &&
                (assertion.subjectId == hero.id || assertion.objectId == hero.id) &&
                ledger.entity(assertion.subjectId) != null &&
                ledger.entity(assertion.objectId) != null
        } ?: return emptyList()
        return listOf(
            NarrativeOpportunity(
                id = "consequence_open:${hero.id}:${goal.id}",
                kind = OpportunityKind.CONSEQUENCE_OPEN,
                subjectId = hero.id,
                objectId = goal.id,
                relatedIds = listOf(strain.subjectId, strain.objectId),
                strength = 2
            )
        )
    }

    private fun hasContextualPressure(ledger: StoryLedger): Boolean {
        if (ledger.goal?.status != GoalStatus.ACTIVE) return false
        val opposed = ledger.assertions.any { it.predicate == Predicate.OPPOSES }
        val strained = ledger.assertions.any {
            it.predicate == Predicate.RELATED && it.relatedType == RelatedType.STRAIN
        }
        val rivalry = ledger.assertions.any {
            it.predicate == Predicate.RELATED && it.relatedType == RelatedType.RIVALRY
        }
        return opposed || strained || rivalry
    }

    private fun hasRelated(
        ledger: StoryLedger,
        a: String,
        b: String,
        type: RelatedType
    ): Boolean =
        ledger.hasAssertion(Assertion(a, Predicate.RELATED, b, type)) ||
            ledger.hasAssertion(Assertion(b, Predicate.RELATED, a, type))

    private fun bothAliveCharacters(ledger: StoryLedger, a: String, b: String): Boolean {
        val left = ledger.entity(a) ?: return false
        val right = ledger.entity(b) ?: return false
        return left.kind == EntityKind.CHARACTER &&
            right.kind == EntityKind.CHARACTER &&
            left.alive &&
            right.alive
    }

    private fun bothPresentAndAlive(ledger: StoryLedger, a: String, b: String): Boolean {
        val left = ledger.entity(a) ?: return false
        val right = ledger.entity(b) ?: return false
        return left.alive && right.alive
    }

    private fun pairKey(a: String, b: String): String =
        if (a <= b) "$a|$b" else "$b|$a"
}
