package com.shadow.storyvault.domain.guide

import com.shadow.storyvault.domain.laboratory.Laboratory
import com.shadow.storyvault.domain.laboratory.LaboratoryFixtures
import com.shadow.storyvault.domain.laboratory.LaboratorySpine
import com.shadow.storyvault.domain.laboratory.OpportunityKind
import com.shadow.storyvault.domain.laboratory.PlotPointCatalog
import com.shadow.storyvault.domain.laboratory.Replay
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Block33NarrativeConstructionTest {

    @Test
    fun acceptingAnOption_addsExactlyOneHistoryEntry() {
        val session = construction()
        val option = LaboratoryExperience.constructionDecision(session).primary.first()
        val accepted = Laboratory.accept(session, option.id, option.offer.bind.assignment)
        assertEquals(session.history.size + 1, accepted.history.size)
        assertEquals(option.id, accepted.history.last().plotPointId)
        assertEquals(1, accepted.history.size)
    }

    @Test
    fun replay_matchesLedgerAfterAccept() {
        val start = construction()
        val session = LaboratoryFixtures.accept(start, PlotPointCatalog.CLUE_WRONG_BELIEF)
        val entry = session.history.single()
        val replayed = Laboratory.accept(start, entry.plotPointId, entry.boundSlots)
        assertEquals(Laboratory.currentLedger(session), Laboratory.currentLedger(replayed))
        assertEquals(Laboratory.currentLedger(session), Replay.reconstruct(session).ledger)
        assertEquals(session.history.single().plotPointId, replayed.history.single().plotPointId)
    }

    @Test
    fun acceptingClue_opensSuspectedNeed_andThatNeedLeads() {
        val before = construction()
        val beforeIds = Laboratory.opportunities(before).map { it.id }.toSet()
        val beforeNeed = ConstructionProgression.need(before)
        val after = LaboratoryFixtures.accept(before, PlotPointCatalog.CLUE_WRONG_BELIEF)
        val newborn = Laboratory.opportunities(after).filter { it.id !in beforeIds }
        assertTrue(newborn.any { it.kind == OpportunityKind.SECRET_SUSPECTED_NOT_KNOWN })
        val need = ConstructionProgression.need(after)
        assertEquals(OpportunityKind.SECRET_SUSPECTED_NOT_KNOWN, need.kind)
        assertTrue(need.causedByLast)
        assertFalse(need.openPaths)
        assertNotEquals(beforeNeed.kind, need.kind)
        assertEquals("¿Qué hace el protagonista con esa información?", need.prompt.question)
        assertEquals(LaboratorySpine.historyPrompt(after.history.last()), need.lastAdded)
        val decision = LaboratoryExperience.constructionDecision(after)
        assertEquals(need.prompt, decision.prompt)
        assertTrue(decision.causedByLast)
        assertEquals(need.lastAdded, decision.lastAdded)
    }

    @Test
    fun newbornNeed_outranksOlderOpportunities() {
        val before = construction()
        val older = Laboratory.opportunities(before)
        assertTrue(older.isNotEmpty())
        val after = LaboratoryFixtures.accept(before, PlotPointCatalog.CLUE_WRONG_BELIEF)
        val need = ConstructionProgression.need(after)
        val previousIds = older.map { it.id }.toSet()
        assertNotNull(need.opportunity)
        assertTrue(need.opportunity!!.id !in previousIds)
        assertTrue(need.causedByLast)
    }

    @Test
    fun nextOptions_areValidForTheNewState_andExcludeTheAcceptedPoint() {
        val after = LaboratoryFixtures.accept(construction(), PlotPointCatalog.CLUE_WRONG_BELIEF)
        val need = ConstructionProgression.need(after)
        val decision = LaboratoryExperience.constructionDecision(after)
        val offers = Laboratory.offeredPlotPoints(after)
        assertTrue(offers.none { it.point.id == PlotPointCatalog.CLUE_WRONG_BELIEF })
        assertTrue(decision.allOptions.none { it.id == PlotPointCatalog.CLUE_WRONG_BELIEF })
        assertTrue(offers.isNotEmpty())
        assertTrue(decision.primary.isNotEmpty())
        val matching = decision.primary.filter {
            need.kind == null || need.kind in it.offer.point.opportunityKinds
        }
        assertTrue(matching.isNotEmpty())
        offers.forEach { offer ->
            assertTrue(Laboratory.assignmentHolds(after, offer.point, offer.bind.assignment))
        }
    }

    @Test
    fun custom_entersHistory_withoutInventingEffects() {
        val before = construction()
        val ledger = Laboratory.currentLedger(before)
        val custom = Laboratory.accept(
            before,
            GuideIds.CUSTOM,
            emptyMap(),
            "El protagonista decide ocultar la prueba."
        )
        assertEquals(GuideIds.CUSTOM, custom.history.single().plotPointId)
        assertEquals("El protagonista decide ocultar la prueba.", custom.history.single().customPrompt)
        assertEquals(ledger, Laboratory.currentLedger(custom))
        val need = ConstructionProgression.need(custom)
        assertEquals("El protagonista decide ocultar la prueba.", need.lastAdded)
        assertFalse(need.causedByLast)
        assertTrue(need.openPaths)
        assertEquals(ledger.assertions, Laboratory.currentLedger(custom).assertions)
        assertEquals(ledger.entities, Laboratory.currentLedger(custom).entities)
    }

    @Test
    fun addingACharacter_doesNotAddANarrativeEvent_andKeepsTheNeed() {
        val session = LaboratoryFixtures.accept(construction(), PlotPointCatalog.CLUE_WRONG_BELIEF)
        val need = ConstructionProgression.need(session)
        val withCharacter = LaboratoryExperience.applySeatCharacter(
            session,
            "confidant",
            relation = "Admiración",
            want = "Protegerlo"
        )
        assertEquals(session.history, withCharacter.history)
        assertEquals(LaboratoryFlow.STEP_CONSTRUCTION, withCharacter.currentStepId)
        assertEquals(need.kind, ConstructionProgression.need(withCharacter).kind)
        assertTrue(withCharacter.characters.any { it.functionId == "confidant" })
        val decision = LaboratoryExperience.constructionDecision(withCharacter)
        assertTrue(decision.allOptions.any { it.id in Laboratory.offeredPlotPoints(session).map { offer -> offer.point.id } })
    }

    @Test
    fun undo_returnsExactlyToStateAfterA() {
        val a = LaboratoryFixtures.accept(construction(), PlotPointCatalog.CLUE_WRONG_BELIEF)
        val ledgerA = Laboratory.currentLedger(a)
        val needA = ConstructionProgression.need(a)
        val optionsA = LaboratoryExperience.constructionDecision(a).allOptions.map { it.id }
        val b = LaboratoryFixtures.accept(a, PlotPointCatalog.RIVAL_KNOWS_MORE)
        assertEquals(2, b.history.size)
        val undone = Laboratory.dropLast(b)
        assertEquals(1, undone.history.size)
        assertEquals(PlotPointCatalog.CLUE_WRONG_BELIEF, undone.history.single().plotPointId)
        assertEquals(ledgerA, Laboratory.currentLedger(undone))
        assertEquals(needA.kind, ConstructionProgression.need(undone).kind)
        assertEquals(needA.opportunity?.id, ConstructionProgression.need(undone).opportunity?.id)
        assertEquals(optionsA, LaboratoryExperience.constructionDecision(undone).allOptions.map { it.id })
    }

    @Test
    fun chainABC_growsHistory_andReconstructsEachState() {
        val start = construction()
        var session = start
        val kinds = mutableListOf<OpportunityKind?>()
        val acceptedIds = mutableListOf<String>()
        repeat(3) { step ->
            val need = ConstructionProgression.need(session)
            kinds += need.kind
            val offer = Laboratory.offeredPlotPoints(session).firstOrNull()
                ?: error("Sin ofertas en el paso $step")
            assertFalse(offer.point.id in acceptedIds)
            session = Laboratory.accept(session, offer.point.id, offer.bind.assignment)
            acceptedIds += offer.point.id
            assertEquals(step + 1, session.history.size)
            assertEquals(Laboratory.currentLedger(session), Replay.reconstruct(session).ledger)
            assertFalse(
                Laboratory.offeredPlotPoints(session).any { it.point.id == offer.point.id }
            )
            val replayed = replay(start, session.history)
            assertEquals(Laboratory.currentLedger(session), Laboratory.currentLedger(replayed))
            assertEquals(session.history.map { it.plotPointId }, replayed.history.map { it.plotPointId })
        }
        assertEquals(3, session.history.size)
        assertEquals(3, session.history.map { it.plotPointId }.distinct().size)
        assertEquals(LaboratorySpine.historyPrompt(session.history.last()), ConstructionProgression.need(session).lastAdded)
        assertTrue(kinds.any { it != null })
        val afterB = Laboratory.dropLast(session)
        val afterA = Laboratory.dropLast(afterB)
        assertEquals(acceptedIds[0], afterA.history.single().plotPointId)
        assertEquals(listOf(acceptedIds[0], acceptedIds[1]), afterB.history.map { it.plotPointId })
        assertEquals(Laboratory.currentLedger(replay(start, afterA.history)), Laboratory.currentLedger(afterA))
        assertEquals(Laboratory.currentLedger(replay(start, afterB.history)), Laboratory.currentLedger(afterB))
    }

    @Test
    fun need_isDerived_notStored() {
        val start = construction()
        val session = LaboratoryFixtures.accept(start, PlotPointCatalog.CLUE_WRONG_BELIEF)
        assertEquals(ConstructionProgression.need(session), ConstructionProgression.need(session.copy()))
        val undone = Laboratory.dropLast(session)
        assertEquals(ConstructionProgression.need(start), ConstructionProgression.need(undone))
        assertTrue(undone.history.isEmpty())
    }

    private fun construction(): GuideSession =
        ScriptGuide.goToStep(LaboratoryFixtures.paperSession(), LaboratoryFlow.STEP_CONSTRUCTION)

    private fun replay(start: GuideSession, history: List<HistoryEntry>): GuideSession {
        var next = start
        history.forEach { entry ->
            next = Laboratory.accept(next, entry.plotPointId, entry.boundSlots, entry.customPrompt)
        }
        return next
    }
}
