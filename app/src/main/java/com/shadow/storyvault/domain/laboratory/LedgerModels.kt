package com.shadow.storyvault.domain.laboratory

import com.shadow.storyvault.domain.narrative.NarrativeSeat

enum class EntityKind {
    CHARACTER,
    FACTION,
    PLACE,
    SECRET
}

enum class Predicate {
    KNOWS,
    SUSPECTS,
    HIDES,
    OPPOSES,
    RELATED
}

enum class RelatedType {
    TRUST,
    RIVALRY,
    CARE,
    FEAR,
    RESPECT,
    STRAIN
}

enum class GoalStatus {
    ACTIVE,
    FULFILLED,
    FAILED
}

sealed class LedgerEntity {
    abstract val id: String
    abstract val label: String
    abstract val seats: Set<NarrativeSeat>
    abstract val alive: Boolean
    abstract val kind: EntityKind

    data class Character(
        override val id: String,
        override val label: String,
        override val seats: Set<NarrativeSeat>,
        override val alive: Boolean = true
    ) : LedgerEntity() {
        override val kind: EntityKind get() = EntityKind.CHARACTER
    }

    data class Faction(
        override val id: String,
        override val label: String,
        override val seats: Set<NarrativeSeat> = emptySet()
    ) : LedgerEntity() {
        override val alive: Boolean get() = true
        override val kind: EntityKind get() = EntityKind.FACTION
    }

    data class Place(
        override val id: String,
        override val label: String,
        override val seats: Set<NarrativeSeat> = emptySet()
    ) : LedgerEntity() {
        override val alive: Boolean get() = true
        override val kind: EntityKind get() = EntityKind.PLACE
    }

    data class Secret(
        override val id: String,
        override val label: String,
        override val seats: Set<NarrativeSeat> = emptySet()
    ) : LedgerEntity() {
        override val alive: Boolean get() = true
        override val kind: EntityKind get() = EntityKind.SECRET
    }
}

data class Assertion(
    val subjectId: String,
    val predicate: Predicate,
    val objectId: String,
    val relatedType: RelatedType? = null
) {
    init {
        require((predicate == Predicate.RELATED) == (relatedType != null)) {
            "RELATED exige relatedType; el resto debe ir sin él"
        }
    }
}

data class Goal(
    val id: String,
    val ownerId: String,
    val label: String,
    val status: GoalStatus
)

data class WorldFlags(
    val hasMagic: Boolean = false,
    val scale: String? = null
)

data class StoryLedger(
    val entities: List<LedgerEntity> = emptyList(),
    val assertions: Set<Assertion> = emptySet(),
    val goal: Goal? = null,
    val flags: WorldFlags = WorldFlags()
) {
    fun entity(id: String): LedgerEntity? = entities.find { it.id == id }

    fun entitiesOf(kind: EntityKind): List<LedgerEntity> =
        entities.filter { it.kind == kind }

    fun hasSeat(seat: NarrativeSeat): Boolean =
        entities.any { seat in it.seats }

    fun hasAssertion(assertion: Assertion): Boolean = assertion in assertions

    fun knows(subjectId: String, objectId: String): Boolean =
        hasAssertion(Assertion(subjectId, Predicate.KNOWS, objectId))

    fun withEntity(entity: LedgerEntity): StoryLedger {
        val without = entities.filter { it.id != entity.id }
        return copy(entities = without + entity)
    }

    fun withAssertion(assertion: Assertion): StoryLedger =
        copy(assertions = assertions + assertion)

    fun withoutAssertion(assertion: Assertion): StoryLedger =
        copy(assertions = assertions - assertion)

    fun withGoal(goal: Goal?): StoryLedger = copy(goal = goal)

    fun withFlags(flags: WorldFlags): StoryLedger = copy(flags = flags)
}

object LedgerIds {
    const val PROTAGONIST = "char.protagonist"
    const val SECRET_HIDDEN_TRUTH = "secret.hiddenTruth"
    const val FACTION_ORGANIZATION = "faction.organization"
    const val GOAL_TRUTH = "goal.truth"
    const val GOAL_PROTECT = "goal.protect"
    const val GOAL_REVENGE = "goal.revenge"
    const val GOAL_SURVIVE = "goal.survive"
    const val GOAL_WIN = "goal.win"
    const val GOAL_ESCAPE = "goal.escape"
    const val GOAL_BE_WITH_PERSON = "goal.beWithPerson"

    fun character(choiceId: String): String = "char.$choiceId"
}
