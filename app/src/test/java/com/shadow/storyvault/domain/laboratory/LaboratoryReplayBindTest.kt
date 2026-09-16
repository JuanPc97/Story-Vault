package com.shadow.storyvault.domain.laboratory

import com.shadow.storyvault.domain.guide.GuideIds
import com.shadow.storyvault.domain.guide.HistoryEntry
import com.shadow.storyvault.domain.narrative.NarrativeContext
import com.shadow.storyvault.domain.narrative.NarrativeSeat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LaboratoryReplayBindTest {

    @Test
    fun preconditions_coverImplementedTypes() {
        val session = LaboratoryFixtures.paperSession()
        val ledger = Deriver.derive(session)
        val binding = mapOf(
            "investigator" to LedgerIds.PROTAGONIST,
            "secret" to LedgerIds.SECRET_HIDDEN_TRUTH,
            "rival" to LedgerIds.character("rivalNeed")
        )
        val catalog = PlotPointCatalog.byId()
        fun hold(pre: Precondition, unused: Boolean = false) = PreconditionEvaluator.holds(
            pre, ledger, binding, emptyList(), "x", catalog, unused
        )
        assertTrue(hold(Precondition.ExistsKind(EntityKind.SECRET)))
        assertTrue(hold(Precondition.ExistsSeat(NarrativeSeat.RIVAL)))
        assertTrue(hold(Precondition.GoalStatusIs(GoalStatus.ACTIVE)))
        assertTrue(hold(Precondition.NotAsserted(LedgerRef.Slot("investigator"), Predicate.KNOWS, LedgerRef.Slot("secret"))))
        assertFalse(hold(Precondition.Asserted(LedgerRef.Slot("investigator"), Predicate.SUSPECTS, LedgerRef.Slot("secret"))))
        assertTrue(hold(Precondition.Alive("investigator")))
        assertTrue(hold(Precondition.Distinct("investigator", "rival")))
        assertFalse(hold(Precondition.Distinct("investigator", "investigator")))
        assertTrue(hold(Precondition.FlagMagic(false)))
        assertFalse(hold(Precondition.FlagScale("town")))
        assertTrue(hold(Precondition.UnusedId, unused = true))
        assertTrue(hold(Precondition.UnusedPattern("never"), unused = true))
        val used = listOf(HistoryEntry(PlotPointCatalog.CLUE_WRONG_BELIEF))
        assertFalse(
            PreconditionEvaluator.holds(
                Precondition.UnusedId,
                ledger,
                binding,
                used,
                PlotPointCatalog.CLUE_WRONG_BELIEF,
                catalog,
                checkUnused = true
            )
        )
        assertFalse(
            PreconditionEvaluator.holds(
                Precondition.UnusedPattern("clue_changes_understanding"),
                ledger,
                binding,
                used,
                "other",
                catalog,
                checkUnused = true
            )
        )
        assertFalse(hold(Precondition.ExistsKind(EntityKind.PLACE)))
        val magicLedger = ledger.withFlags(ledger.flags.copy(hasMagic = true, scale = "town"))
        assertTrue(
            PreconditionEvaluator.holds(
                Precondition.FlagMagic(true),
                magicLedger,
                binding,
                emptyList(),
                "x",
                catalog,
                false
            )
        )
        assertTrue(
            PreconditionEvaluator.holds(
                Precondition.FlagScale("town"),
                magicLedger,
                binding,
                emptyList(),
                "x",
                catalog,
                false
            )
        )
        val dead = ledger.withEntity(
            (ledger.entity(LedgerIds.PROTAGONIST) as LedgerEntity.Character).copy(alive = false)
        )
        assertFalse(
            PreconditionEvaluator.holds(
                Precondition.Alive("investigator"),
                dead,
                binding,
                emptyList(),
                "x",
                catalog,
                false
            )
        )
    }

    @Test
    fun replay_customDoesNotChangeLedger() {
        val session = LaboratoryFixtures.paperSession()
        val base = Deriver.derive(session)
        val withCustom = Laboratory.accept(session, GuideIds.CUSTOM, emptyMap(), "Escribo yo")
        assertEquals(base, Laboratory.currentLedger(withCustom))
        assertEquals(GuideIds.CUSTOM, withCustom.history.single().plotPointId)
        assertFalse(withCustom.history.single().needsReview)
    }

    @Test
    fun replay_invalidEntry_setsNeedsReview_andSkipsEffects() {
        var session = LaboratoryFixtures.accept(
            LaboratoryFixtures.paperSession(),
            PlotPointCatalog.CLUE_WRONG_BELIEF
        )
        session = LaboratoryFixtures.accept(session, PlotPointCatalog.RIVAL_KNOWS_MORE)
        val rivalId = LedgerIds.character("rivalNeed")
        assertTrue(
            Laboratory.currentLedger(session).hasAssertion(
                Assertion(LedgerIds.PROTAGONIST, Predicate.RELATED, rivalId, RelatedType.STRAIN)
            )
        )
        session = ScriptGuideToggle.removeNeeded(session, "rivalNeed")
        session = Laboratory.revalidate(session)
        assertTrue(session.history[1].needsReview)
        assertFalse(session.history[0].needsReview)
        assertFalse(
            Laboratory.currentLedger(session).hasAssertion(
                Assertion(LedgerIds.PROTAGONIST, Predicate.RELATED, rivalId, RelatedType.STRAIN)
            )
        )
        session = ScriptGuideToggle.addNeeded(session, "rivalNeed")
        session = Laboratory.revalidate(session)
        assertFalse(session.history[1].needsReview)
        assertTrue(
            Laboratory.currentLedger(session).hasAssertion(
                Assertion(LedgerIds.PROTAGONIST, Predicate.RELATED, rivalId, RelatedType.STRAIN)
            )
        )
    }

    @Test
    fun dropLast_equalsReplayWithoutLastEntry() {
        var session = LaboratoryFixtures.accept(
            LaboratoryFixtures.paperSession(),
            PlotPointCatalog.CLUE_WRONG_BELIEF
        )
        session = LaboratoryFixtures.accept(session, PlotPointCatalog.RIVAL_KNOWS_MORE)
        val dropped = Laboratory.dropLast(session)
        val rebuilt = session.copy(history = session.history.dropLast(1))
        assertEquals(Laboratory.currentLedger(rebuilt), Laboratory.currentLedger(dropped))
        assertFalse(
            Laboratory.currentLedger(dropped).assertions.any {
                it.predicate == Predicate.RELATED && it.relatedType == RelatedType.STRAIN
            }
        )
    }

    @Test
    fun bind_respectsKindSeatAliveDistinct() {
        val session = LaboratoryFixtures.accept(
            LaboratoryFixtures.paperSession(),
            PlotPointCatalog.CLUE_WRONG_BELIEF
        )
        val ledger = Laboratory.currentLedger(session)
        val context = NarrativeContext.from(session)
        val pp2 = PlotPointCatalog.find(PlotPointCatalog.RIVAL_KNOWS_MORE)!!
        val bind = Bind.bind(pp2, ledger, context)
        assertTrue(bind.complete)
        assertEquals(LedgerIds.PROTAGONIST, bind.assignment["investigator"])
        assertEquals(LedgerIds.character("rivalNeed"), bind.assignment["rival"])
        assertEquals(EntityKind.SECRET, ledger.entity(bind.assignment.getValue("secret"))!!.kind)

        val dead = ledger.withEntity(
            (ledger.entity(LedgerIds.character("rivalNeed")) as LedgerEntity.Character).copy(alive = false)
        )
        assertFalse(Bind.bind(pp2, dead, context).complete)

        val wrongKind = PlotPoint(
            id = "x",
            prompt = "x",
            stage = PlotStage.EARLY,
            slots = listOf(PlotSlot("place", EntityKind.PLACE)),
            preconditions = emptyList(),
            effects = emptyList()
        )
        assertFalse(Bind.bind(wrongKind, ledger, context).complete)
    }

    @Test
    fun suggester_detectsMissingSeat_withoutCreating() {
        var session = LaboratoryFixtures.paperSession()
        session = ScriptGuideToggle.removeNeeded(session, "rivalNeed")
        session = LaboratoryFixtures.accept(session, PlotPointCatalog.CLUE_WRONG_BELIEF)
        val ledger = Laboratory.currentLedger(session)
        val suggestions = Suggester.suggest(session)
        assertTrue(suggestions.any { it.seat == NarrativeSeat.RIVAL })
        assertFalse(ledger.hasSeat(NarrativeSeat.RIVAL))
        assertEquals(Laboratory.currentLedger(session), ledger)
    }

    @Test
    fun emptyHistory_doesNotOfferLanding() {
        val session = LaboratoryFixtures.paperSession()
        assertTrue(LaboratoryFixtures.offeredIds(session).contains(PlotPointCatalog.CLUE_WRONG_BELIEF))
        assertFalse(LaboratoryFixtures.offeredIds(session).any { id ->
            PlotPointCatalog.find(id)!!.stage == PlotStage.LANDING
        })
    }

    @Test
    fun replay_isDeterministic_andOutOfOrderEntryStaysNeedsReview() {
        val session = LaboratoryFixtures.paperSession()
        val pp1Bind = Laboratory.offeredPlotPoints(session)
            .first { it.point.id == PlotPointCatalog.CLUE_WRONG_BELIEF }
            .bind.assignment
        val rivalBind = mapOf(
            "investigator" to LedgerIds.PROTAGONIST,
            "rival" to LedgerIds.character("rivalNeed"),
            "secret" to LedgerIds.SECRET_HIDDEN_TRUTH
        )
        val invalidFirst = Laboratory.revalidate(
            session.copy(
                history = listOf(
                    HistoryEntry(PlotPointCatalog.RIVAL_KNOWS_MORE, rivalBind),
                    HistoryEntry(PlotPointCatalog.CLUE_WRONG_BELIEF, pp1Bind)
                )
            )
        )
        assertTrue(invalidFirst.history[0].needsReview)
        assertFalse(invalidFirst.history[1].needsReview)
        val ledger = Laboratory.currentLedger(invalidFirst)
        assertTrue(ledger.hasAssertion(Assertion(LedgerIds.PROTAGONIST, Predicate.SUSPECTS, LedgerIds.SECRET_HIDDEN_TRUTH)))
        assertFalse(
            ledger.hasAssertion(
                Assertion(LedgerIds.PROTAGONIST, Predicate.RELATED, LedgerIds.character("rivalNeed"), RelatedType.STRAIN)
            )
        )
        assertEquals(Replay.reconstruct(invalidFirst), Replay.reconstruct(invalidFirst))
    }

    @Test
    fun bind_seatFilterIsHard() {
        var session = LaboratoryFixtures.accept(
            LaboratoryFixtures.paperSession(),
            PlotPointCatalog.CLUE_WRONG_BELIEF
        )
        session = ScriptGuideToggle.removeNeeded(session, "rivalNeed")
        val ledger = Laboratory.currentLedger(session)
        val context = NarrativeContext.from(session)
        val pp2 = PlotPointCatalog.find(PlotPointCatalog.RIVAL_KNOWS_MORE)!!
        assertFalse(Bind.bind(pp2, ledger, context).complete)
        assertTrue(ledger.hasSeat(NarrativeSeat.FRIEND))
        assertFalse(ledger.hasSeat(NarrativeSeat.RIVAL))
    }
}

private object ScriptGuideToggle {
    fun removeNeeded(session: com.shadow.storyvault.domain.guide.GuideSession, choiceId: String) =
        com.shadow.storyvault.domain.guide.ScriptGuide.toggleMulti(
            session,
            com.shadow.storyvault.domain.guide.GuideIds.CHARACTERS_NEEDED,
            choiceId
        )

    fun addNeeded(session: com.shadow.storyvault.domain.guide.GuideSession, choiceId: String) =
        removeNeeded(session, choiceId)
}
