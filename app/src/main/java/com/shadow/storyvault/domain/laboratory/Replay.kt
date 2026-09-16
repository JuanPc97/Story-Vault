package com.shadow.storyvault.domain.laboratory

import com.shadow.storyvault.domain.guide.GuideIds
import com.shadow.storyvault.domain.guide.GuideSession
import com.shadow.storyvault.domain.guide.HistoryEntry

object PreconditionEvaluator {

    fun holds(
        pre: Precondition,
        ledger: StoryLedger,
        binding: Map<String, String>,
        history: List<HistoryEntry>,
        currentPointId: String,
        catalog: Map<String, PlotPoint>,
        checkUnused: Boolean
    ): Boolean {
        return when (pre) {
            is Precondition.ExistsKind -> ledger.entitiesOf(pre.kind).isNotEmpty()
            is Precondition.ExistsSeat -> ledger.hasSeat(pre.seat)
            is Precondition.Asserted -> assertionOf(pre.subject, pre.predicate, pre.`object`, pre.relatedType, binding)
                ?.let { ledger.hasAssertion(it) } ?: false
            is Precondition.NotAsserted -> assertionOf(pre.subject, pre.predicate, pre.`object`, pre.relatedType, binding)
                ?.let { !ledger.hasAssertion(it) } ?: false
            is Precondition.GoalStatusIs -> ledger.goal?.status == pre.status
            is Precondition.FlagMagic -> ledger.flags.hasMagic == pre.expected
            is Precondition.FlagScale -> ledger.flags.scale == pre.expected
            is Precondition.UnusedId -> !checkUnused || history.none { it.plotPointId == currentPointId }
            is Precondition.UnusedPattern -> {
                if (!checkUnused) true
                else history.none { entry ->
                    catalog[entry.plotPointId]?.patternId == pre.patternId
                }
            }
            is Precondition.Alive -> {
                val id = binding[pre.slotName] ?: return false
                ledger.entity(id)?.alive == true
            }
            is Precondition.Distinct -> binding[pre.slotA] != null &&
                binding[pre.slotB] != null &&
                binding[pre.slotA] != binding[pre.slotB]
        }
    }

    fun allHold(
        point: PlotPoint,
        ledger: StoryLedger,
        binding: Map<String, String>,
        history: List<HistoryEntry>,
        catalog: Map<String, PlotPoint>,
        checkUnused: Boolean
    ): Boolean = point.preconditions.all { pre ->
        holds(pre, ledger, binding, history, point.id, catalog, checkUnused)
    }

    fun resolve(ref: LedgerRef, binding: Map<String, String>): String? = when (ref) {
        is LedgerRef.Entity -> ref.id
        is LedgerRef.Slot -> binding[ref.name]
    }

    private fun assertionOf(
        subject: LedgerRef,
        predicate: Predicate,
        obj: LedgerRef,
        relatedType: RelatedType?,
        binding: Map<String, String>
    ): Assertion? {
        val s = resolve(subject, binding) ?: return null
        val o = resolve(obj, binding) ?: return null
        return Assertion(s, predicate, o, relatedType)
    }
}

object EffectApplier {

    fun apply(
        ledger: StoryLedger,
        effects: List<Effect>,
        binding: Map<String, String>
    ): StoryLedger {
        var next = ledger
        effects.flatMap { expand(it) }.forEach { effect ->
            next = applyOne(next, effect, binding)
        }
        return next
    }

    fun expand(effect: Effect): List<Effect> = when (effect) {
        is Effect.Know -> listOf(Effect.Assert(effect.subject, Predicate.KNOWS, effect.`object`))
        is Effect.Suspect -> listOf(Effect.Assert(effect.subject, Predicate.SUSPECTS, effect.`object`))
        is Effect.Hide -> listOf(Effect.Assert(effect.subject, Predicate.HIDES, effect.`object`))
        is Effect.Oppose -> listOf(Effect.Assert(effect.subject, Predicate.OPPOSES, effect.`object`))
        is Effect.Relate -> listOf(
            Effect.Assert(effect.subject, Predicate.RELATED, effect.`object`, effect.type)
        )
        else -> listOf(effect)
    }

    private fun applyOne(
        ledger: StoryLedger,
        effect: Effect,
        binding: Map<String, String>
    ): StoryLedger {
        return when (effect) {
            is Effect.Assert -> {
                val assertion = toAssertion(effect.subject, effect.predicate, effect.`object`, effect.relatedType, binding)
                    ?: return ledger
                if (ledger.entity(assertion.subjectId) == null || ledger.entity(assertion.objectId) == null) {
                    return ledger
                }
                ledger.withAssertion(assertion)
            }
            is Effect.Retract -> {
                val assertion = toAssertion(effect.subject, effect.predicate, effect.`object`, effect.relatedType, binding)
                    ?: return ledger
                ledger.withoutAssertion(assertion)
            }
            is Effect.SetGoal -> {
                val owner = ledger.entity(LedgerIds.PROTAGONIST) ?: return ledger
                val existing = ledger.goal
                ledger.withGoal(
                    Goal(
                        id = existing?.id ?: LedgerIds.GOAL_TRUTH,
                        ownerId = existing?.ownerId ?: owner.id,
                        label = effect.label,
                        status = GoalStatus.ACTIVE
                    )
                )
            }
            is Effect.FulfillGoal -> ledger.goal?.let { ledger.withGoal(it.copy(status = GoalStatus.FULFILLED)) } ?: ledger
            is Effect.FailGoal -> ledger.goal?.let { ledger.withGoal(it.copy(status = GoalStatus.FAILED)) } ?: ledger
            is Effect.Kill -> {
                val id = binding[effect.slotName] ?: return ledger
                val entity = ledger.entity(id) as? LedgerEntity.Character ?: return ledger
                ledger.withEntity(entity.copy(alive = false))
            }
            is Effect.Know, is Effect.Suspect, is Effect.Hide, is Effect.Oppose, is Effect.Relate -> ledger
        }
    }

    private fun toAssertion(
        subject: LedgerRef,
        predicate: Predicate,
        obj: LedgerRef,
        relatedType: RelatedType?,
        binding: Map<String, String>
    ): Assertion? {
        val s = PreconditionEvaluator.resolve(subject, binding) ?: return null
        val o = PreconditionEvaluator.resolve(obj, binding) ?: return null
        return Assertion(s, predicate, o, relatedType)
    }
}

data class ReconstructResult(
    val ledger: StoryLedger,
    val history: List<HistoryEntry>
)

object Replay {

    fun currentLedger(session: GuideSession): StoryLedger =
        reconstruct(session).ledger

    fun reconstruct(session: GuideSession): ReconstructResult {
        val catalog = PlotPointCatalog.byId()
        var ledger = Deriver.derive(session)
        val nextHistory = session.history.map { entry ->
            if (entry.plotPointId == GuideIds.CUSTOM) {
                entry.copy(needsReview = false)
            } else {
                val point = catalog[entry.plotPointId]
                val valid = point != null &&
                    Bind.bindingValid(point, ledger, entry.boundSlots) &&
                    PreconditionEvaluator.allHold(
                        point = point,
                        ledger = ledger,
                        binding = entry.boundSlots,
                        history = session.history,
                        catalog = catalog,
                        checkUnused = false
                    )
                if (valid) {
                    ledger = EffectApplier.apply(ledger, point!!.effects, entry.boundSlots)
                    entry.copy(needsReview = false)
                } else {
                    entry.copy(needsReview = true)
                }
            }
        }
        return ReconstructResult(ledger, nextHistory)
    }

    fun revalidate(session: GuideSession): GuideSession =
        session.copy(history = reconstruct(session).history)

    fun dropLast(session: GuideSession): GuideSession =
        if (session.history.isEmpty()) session
        else session.copy(history = session.history.dropLast(1))
}
