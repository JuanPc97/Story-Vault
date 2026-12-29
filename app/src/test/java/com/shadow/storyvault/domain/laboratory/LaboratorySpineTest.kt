package com.shadow.storyvault.domain.laboratory

import com.shadow.storyvault.domain.guide.GuideIds
import com.shadow.storyvault.domain.guide.LaboratoryFlow
import com.shadow.storyvault.domain.guide.ScriptGuide
import com.shadow.storyvault.domain.narrative.NarrativeSeat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LaboratorySpineTest {

    @Test
    fun paperSession_offersPlotPoints_withoutShowingIdsAsSource() {
        val session = LaboratoryFixtures.paperSession()
        assertTrue(LaboratorySpine.visible(session))
        val offers = Laboratory.offeredPlotPoints(session)
        assertTrue(offers.any { it.point.id == PlotPointCatalog.CLUE_WRONG_BELIEF })
        assertEquals(
            "El protagonista encuentra una pista que apunta hacia aquello que está intentando descubrir.",
            offers.first { it.point.id == PlotPointCatalog.CLUE_WRONG_BELIEF }.point.prompt
        )
        assertFalse(offers.first { it.point.id == PlotPointCatalog.CLUE_WRONG_BELIEF }.point.prompt.contains("clue_wrong_belief"))
    }

    @Test
    fun acceptingPlotPoint_writesHistory_andLedgerComesFromReplay() {
        val before = LaboratoryFixtures.paperSession()
        val base = Deriver.derive(before)
        val accepted = LaboratoryFixtures.accept(before, PlotPointCatalog.CLUE_WRONG_BELIEF)
        assertEquals(1, accepted.history.size)
        assertEquals(PlotPointCatalog.CLUE_WRONG_BELIEF, accepted.history.single().plotPointId)
        assertFalse(accepted.history.single().needsReview)
        assertEquals(Laboratory.currentLedger(accepted), Replay.currentLedger(accepted))
        assertTrue(
            Laboratory.currentLedger(accepted).hasAssertion(
                Assertion(LedgerIds.PROTAGONIST, Predicate.SUSPECTS, LedgerIds.SECRET_HIDDEN_TRUTH)
            )
        )
        assertFalse(base.hasAssertion(Assertion(LedgerIds.PROTAGONIST, Predicate.SUSPECTS, LedgerIds.SECRET_HIDDEN_TRUTH)))
    }

    @Test
    fun undo_dropsOnlyLastEntry_andRestoresLedger() {
        var session = LaboratoryFixtures.accept(
            LaboratoryFixtures.paperSession(),
            PlotPointCatalog.CLUE_WRONG_BELIEF
        )
        val afterFirst = Laboratory.currentLedger(session)
        session = LaboratoryFixtures.accept(session, PlotPointCatalog.RIVAL_KNOWS_MORE)
        assertEquals(2, session.history.size)
        val undone = Laboratory.dropLast(session)
        assertEquals(1, undone.history.size)
        assertEquals(PlotPointCatalog.CLUE_WRONG_BELIEF, undone.history.single().plotPointId)
        assertEquals(afterFirst, Laboratory.currentLedger(undone))
    }

    @Test
    fun spineClosed_hidesOffers_reopenRestoresThem() {
        val session = LaboratoryFixtures.paperSession()
        assertTrue(Laboratory.offeredPlotPoints(session).isNotEmpty())
        val closed = Laboratory.closeSpine(session)
        assertTrue(closed.spineClosed)
        assertTrue(Laboratory.offeredPlotPoints(closed).isEmpty())
        val opened = Laboratory.reopenSpine(closed)
        assertFalse(opened.spineClosed)
        assertEquals(
            Laboratory.offeredPlotPoints(session).map { it.point.id },
            Laboratory.offeredPlotPoints(opened).map { it.point.id }
        )
    }

    @Test
    fun needsReview_isKept_andSkipsEffects() {
        var session = LaboratoryFixtures.accept(
            LaboratoryFixtures.paperSession(),
            PlotPointCatalog.CLUE_WRONG_BELIEF
        )
        session = LaboratoryFixtures.accept(session, PlotPointCatalog.RIVAL_KNOWS_MORE)
        val rivalId = LedgerIds.character("rivalNeed")
        val strain = Assertion(LedgerIds.PROTAGONIST, Predicate.RELATED, rivalId, RelatedType.STRAIN)
        assertTrue(Laboratory.currentLedger(session).hasAssertion(strain))
        session = ScriptGuide.toggleMulti(session, GuideIds.CHARACTERS_NEEDED, "rivalNeed")
        session = Laboratory.revalidate(session)
        assertEquals(2, session.history.size)
        assertTrue(session.history[1].needsReview)
        assertFalse(session.history[0].needsReview)
        assertFalse(Laboratory.currentLedger(session).hasAssertion(strain))
    }

    @Test
    fun plotPointWithoutCandidate_doesNotSpawnEntity() {
        val session = ScriptGuide.toggleMulti(
            LaboratoryFixtures.paperSession(),
            GuideIds.CHARACTERS_NEEDED,
            "rivalNeed"
        )
        val before = Laboratory.currentLedger(session)
        assertFalse(before.hasSeat(NarrativeSeat.RIVAL))
        assertFalse(LaboratoryFixtures.offeredIds(session).contains(PlotPointCatalog.RIVAL_KNOWS_MORE))
        val bind = Bind.bind(
            PlotPointCatalog.find(PlotPointCatalog.RIVAL_KNOWS_MORE)!!,
            before,
            com.shadow.storyvault.domain.narrative.NarrativeContext.from(session)
        )
        assertFalse(bind.complete)
        assertEquals(before.entities.size, Laboratory.currentLedger(session).entities.size)
        assertEquals(before, Laboratory.currentLedger(session))
    }

    @Test
    fun missingSeat_suggestsWithoutChangingLedger() {
        val session = LaboratoryFixtures.accept(
            ScriptGuide.toggleMulti(
                LaboratoryFixtures.paperSession(),
                GuideIds.CHARACTERS_NEEDED,
                "rivalNeed"
            ),
            PlotPointCatalog.CLUE_WRONG_BELIEF
        )
        val before = Laboratory.currentLedger(session)
        val suggestions = Laboratory.suggest(session)
        assertTrue(suggestions.any { it.seat == NarrativeSeat.RIVAL })
        assertEquals(before, Laboratory.currentLedger(session))
        val routed = ScriptGuide.goToStep(session, LaboratorySpine.stepIdFor(NarrativeSeat.RIVAL))
        assertEquals(LaboratoryFlow.STEP_CONSTRUCTION, routed.currentStepId)
        assertEquals(session.answers, routed.answers)
        assertEquals(before, Laboratory.currentLedger(routed))
        assertFalse(LaboratorySpine.suggestionText(suggestions.first { it.seat == NarrativeSeat.RIVAL }).contains("MISSING"))
    }

    @Test
    fun custom_keepsPrompt_andDoesNotChangeLedger() {
        val session = LaboratoryFixtures.paperSession()
        val base = Laboratory.currentLedger(session)
        val custom = Laboratory.accept(session, GuideIds.CUSTOM, emptyMap(), "El protagonista abre una carta anónima")
        assertEquals(GuideIds.CUSTOM, custom.history.single().plotPointId)
        assertEquals("El protagonista abre una carta anónima", custom.history.single().customPrompt)
        assertEquals(base, Laboratory.currentLedger(custom))
        assertEquals(
            "El protagonista abre una carta anónima",
            LaboratorySpine.historyPrompt(custom.history.single())
        )
    }

    @Test
    fun emptyGuide_doesNotForceSpine() {
        val session = ScriptGuide.begin(ScriptGuide.start())
        assertFalse(LaboratorySpine.visible(session))
        assertTrue(Laboratory.offeredPlotPoints(session).isEmpty())
    }
}
