package com.shadow.storyvault.domain.laboratory

import com.shadow.storyvault.domain.narrative.NarrativeSeat
import com.shadow.storyvault.domain.narrative.NarrativeSignal

enum class PlotStage {
    EARLY,
    RISE,
    TURN,
    LANDING
}

sealed class LedgerRef {
    data class Entity(val id: String) : LedgerRef()
    data class Slot(val name: String) : LedgerRef()
}

data class PlotSlot(
    val name: String,
    val kind: EntityKind,
    val allowedSeats: Set<NarrativeSeat> = emptySet()
)

sealed class Precondition {
    data class ExistsKind(val kind: EntityKind) : Precondition()
    data class ExistsSeat(val seat: NarrativeSeat) : Precondition()
    data class Asserted(
        val subject: LedgerRef,
        val predicate: Predicate,
        val `object`: LedgerRef,
        val relatedType: RelatedType? = null
    ) : Precondition()
    data class NotAsserted(
        val subject: LedgerRef,
        val predicate: Predicate,
        val `object`: LedgerRef,
        val relatedType: RelatedType? = null
    ) : Precondition()
    data class GoalStatusIs(val status: GoalStatus) : Precondition()
    data class FlagMagic(val expected: Boolean) : Precondition()
    data class FlagScale(val expected: String) : Precondition()
    data object UnusedId : Precondition()
    data class UnusedPattern(val patternId: String) : Precondition()
    data class Alive(val slotName: String) : Precondition()
    data class Distinct(val slotA: String, val slotB: String) : Precondition()
}

sealed class Effect {
    data class Assert(
        val subject: LedgerRef,
        val predicate: Predicate,
        val `object`: LedgerRef,
        val relatedType: RelatedType? = null
    ) : Effect()
    data class Retract(
        val subject: LedgerRef,
        val predicate: Predicate,
        val `object`: LedgerRef,
        val relatedType: RelatedType? = null
    ) : Effect()
    data class SetGoal(val label: String) : Effect()
    data object FulfillGoal : Effect()
    data object FailGoal : Effect()
    data class Kill(val slotName: String) : Effect()
    data class Know(val subject: LedgerRef, val `object`: LedgerRef) : Effect()
    data class Suspect(val subject: LedgerRef, val `object`: LedgerRef) : Effect()
    data class Hide(val subject: LedgerRef, val `object`: LedgerRef) : Effect()
    data class Oppose(val subject: LedgerRef, val `object`: LedgerRef) : Effect()
    data class Relate(
        val subject: LedgerRef,
        val `object`: LedgerRef,
        val type: RelatedType
    ) : Effect()
}

data class PlotPoint(
    val id: String,
    val prompt: String,
    val stage: PlotStage,
    val slots: List<PlotSlot>,
    val preconditions: List<Precondition>,
    val effects: List<Effect>,
    val signals: List<NarrativeSignal> = emptyList(),
    val patternId: String? = null,
    val beatLabel: String? = null,
    val opportunityKinds: Set<OpportunityKind> = emptySet()
)
