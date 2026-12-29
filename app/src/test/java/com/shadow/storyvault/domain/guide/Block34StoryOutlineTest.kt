package com.shadow.storyvault.domain.guide

import com.shadow.storyvault.domain.laboratory.GoalStatus
import com.shadow.storyvault.domain.laboratory.Laboratory
import com.shadow.storyvault.domain.laboratory.LaboratoryFixtures
import com.shadow.storyvault.domain.laboratory.PlotPointCatalog
import com.shadow.storyvault.domain.laboratory.PlotStage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Block34StoryOutlineTest {

    @Test
    fun emptyHistory_producesValidEmptyOutline() {
        val session = construction()
        val outline = StoryOutlineBuilder.build(session)
        assertEquals(3, outline.acts.size)
        assertTrue(outline.acts.all { it.entries.isEmpty() })
        assertFalse(outline.isStructurallyComplete)
        assertTrue(outline.structuralNotes.any { it.kind == StructuralNoteKind.MISSING })
        assertEquals(emptyList<Int>(), historyIndices(outline))
    }

    @Test
    fun singleDecision_producesMinimalStructure() {
        val session = LaboratoryFixtures.accept(construction(), PlotPointCatalog.CLUE_WRONG_BELIEF)
        val outline = StoryOutlineBuilder.build(session)
        assertEquals(listOf(0), historyIndices(outline))
        assertEquals(1, outline.acts[0].entries.size)
        assertEquals(OutlineRole.INCITING_CHANGE, outline.acts[0].entries.single().role)
        assertTrue(outline.acts[1].entries.isEmpty())
        assertTrue(outline.acts[2].entries.isEmpty())
        assertFalse(outline.isStructurallyComplete)
        assertTrue(outline.structuralNotes.any { it.text.contains("clímax") })
        assertFalse(outline.acts.flatMap { it.entries }.any { it.role == OutlineRole.CLIMAX })
    }

    @Test
    fun severalDecisions_appearExactlyOnce_inHistoryOrder() {
        val session = walk(
            construction(),
            listOf(PlotPointCatalog.CLUE_WRONG_BELIEF, PlotPointCatalog.RIVAL_KNOWS_MORE)
        )
        val outline = StoryOutlineBuilder.build(session)
        assertEquals(session.history.indices.toList(), historyIndices(outline))
        assertEquals(session.history.size, historyIndices(outline).distinct().size)
        assertEquals(
            historyIndices(outline),
            historyIndices(outline).sorted()
        )
    }

    @Test
    fun replay_sameHistory_sameOutline() {
        val session = LaboratoryFixtures.accept(construction(), PlotPointCatalog.CLUE_WRONG_BELIEF)
        val rebuilt = Laboratory.accept(
            construction(),
            session.history.single().plotPointId,
            session.history.single().boundSlots
        )
        assertEquals(StoryOutlineBuilder.build(session), StoryOutlineBuilder.build(rebuilt))
        assertEquals(
            StoryOutlineBuilder.build(session),
            StoryOutlineBuilder.build(session.copy())
        )
    }

    @Test
    fun undo_returnsOutlineAfterA() {
        val a = LaboratoryFixtures.accept(construction(), PlotPointCatalog.CLUE_WRONG_BELIEF)
        val outlineA = StoryOutlineBuilder.build(a)
        val b = LaboratoryFixtures.accept(a, PlotPointCatalog.RIVAL_KNOWS_MORE)
        val undone = Laboratory.dropLast(b)
        assertEquals(outlineA, StoryOutlineBuilder.build(undone))
        assertEquals(1, undone.history.size)
    }

    @Test
    fun custom_appearsInOutline_withoutInventedClimax() {
        val session = Laboratory.accept(
            construction(),
            GuideIds.CUSTOM,
            emptyMap(),
            "El protagonista decide ocultar la prueba."
        )
        val outline = StoryOutlineBuilder.build(session)
        assertEquals(listOf(0), historyIndices(outline))
        assertTrue(outline.acts.flatMap { it.entries }.any { it.title.contains("ocultar la prueba") })
        assertFalse(outline.acts.flatMap { it.entries }.any { it.role == OutlineRole.CLIMAX })
        assertEquals(Laboratory.currentLedger(construction()), Laboratory.currentLedger(session))
    }

    @Test
    fun addingACharacter_doesNotAddAnOutlineEntry() {
        val session = LaboratoryFixtures.accept(construction(), PlotPointCatalog.CLUE_WRONG_BELIEF)
        val before = StoryOutlineBuilder.build(session)
        val withCharacter = LaboratoryExperience.applySeatCharacter(
            session,
            "confidant",
            relation = "Admiración",
            want = "Protegerlo"
        )
        val after = StoryOutlineBuilder.build(withCharacter)
        assertEquals(session.history.size, withCharacter.history.size)
        assertEquals(historyIndices(before), historyIndices(after))
        assertEquals(before.acts.map { it.entries.map { entry -> entry.historyIndex to entry.role } },
            after.acts.map { it.entries.map { entry -> entry.historyIndex to entry.role } })
    }

    @Test
    fun climax_requiresGoalResolutionEvidence() {
        val crisis = walk(
            construction(),
            listOf(
                PlotPointCatalog.CLUE_WRONG_BELIEF,
                PlotPointCatalog.MENTOR_ALREADY_KNEW,
                PlotPointCatalog.ORG_USES_THE_BOND
            )
        )
        assertFalse(StoryOutlineBuilder.build(crisis).acts.flatMap { it.entries }.any { it.role == OutlineRole.CLIMAX })
        val withClimax = LaboratoryFixtures.accept(crisis, PlotPointCatalog.DILEMMA_TRUTH_VS_FRIEND)
        assertEquals(GoalStatus.FULFILLED, Laboratory.currentLedger(withClimax).goal?.status)
        val outline = StoryOutlineBuilder.build(withClimax)
        val climax = outline.acts.flatMap { it.entries }.filter { it.role == OutlineRole.CLIMAX }
        assertEquals(1, climax.size)
        assertEquals(withClimax.history.lastIndex, climax.single().historyIndex)
        assertTrue(outline.acts[2].entries.any { it.role == OutlineRole.CLIMAX })
    }

    @Test
    fun withoutEvidence_doesNotInventClimax() {
        val session = walk(
            construction(),
            listOf(PlotPointCatalog.CLUE_WRONG_BELIEF, PlotPointCatalog.FACE_THE_TRUTH)
        )
        val outline = StoryOutlineBuilder.build(session)
        assertTrue(outline.acts.flatMap { it.entries }.none { it.role == OutlineRole.CLIMAX })
        assertTrue(outline.structuralNotes.any { it.text.contains("clímax claro") })
        assertFalse(outline.isStructurallyComplete)
        assertEquals(GoalStatus.ACTIVE, Laboratory.currentLedger(session).goal?.status)
    }

    @Test
    fun resolution_followsSettledGoal() {
        val withClimax = walk(
            construction(),
            listOf(
                PlotPointCatalog.CLUE_WRONG_BELIEF,
                PlotPointCatalog.MENTOR_ALREADY_KNEW,
                PlotPointCatalog.ORG_USES_THE_BOND,
                PlotPointCatalog.DILEMMA_TRUTH_VS_FRIEND
            )
        )
        val withResolution = LaboratoryFixtures.accept(withClimax, PlotPointCatalog.AFTERMATH_OWN_CHOICE)
        val outline = StoryOutlineBuilder.build(withResolution)
        assertTrue(outline.acts.flatMap { it.entries }.any { it.role == OutlineRole.CLIMAX })
        assertTrue(outline.acts.flatMap { it.entries }.any { it.role == OutlineRole.RESOLUTION })
        assertEquals(
            withResolution.history.lastIndex,
            outline.acts.flatMap { it.entries }.single { it.role == OutlineRole.RESOLUTION }.historyIndex
        )
        assertTrue(outline.isStructurallyComplete)
    }

    @Test
    fun incompleteStory_hasNotesNotErrors() {
        val session = LaboratoryFixtures.accept(construction(), PlotPointCatalog.CLUE_WRONG_BELIEF)
        val outline = StoryOutlineBuilder.build(session)
        assertFalse(outline.isStructurallyComplete)
        assertTrue(outline.structuralNotes.any { it.kind == StructuralNoteKind.MISSING })
        assertTrue(outline.structuralNotes.any { it.kind == StructuralNoteKind.PRESENT })
        assertEquals(session.history.size, historyIndices(outline).size)
    }

    @Test
    fun developedStory_spreadsAcrossThreeActs() {
        val session = walk(
            construction(),
            listOf(
                PlotPointCatalog.CLUE_WRONG_BELIEF,
                PlotPointCatalog.MENTOR_ALREADY_KNEW,
                PlotPointCatalog.ORG_USES_THE_BOND,
                PlotPointCatalog.DILEMMA_TRUTH_VS_FRIEND,
                PlotPointCatalog.AFTERMATH_OWN_CHOICE
            )
        )
        val outline = StoryOutlineBuilder.build(session)
        assertTrue(outline.acts[0].entries.isNotEmpty())
        assertTrue(outline.acts[1].entries.isNotEmpty())
        assertTrue(outline.acts[2].entries.isNotEmpty())
        assertEquals(session.history.indices.toList(), historyIndices(outline))
        assertTrue(outline.acts[2].entries.any { it.role == OutlineRole.CLIMAX })
        assertTrue(outline.acts[2].entries.any { it.role == OutlineRole.RESOLUTION })
        assertEquals(StoryActKind.ACT_I, outline.acts[0].kind)
        assertEquals(StoryActKind.ACT_II, outline.acts[1].kind)
        assertEquals(StoryActKind.ACT_III, outline.acts[2].kind)
    }

    @Test
    fun plotStage_isNotUsedAsAct() {
        val session = walk(
            construction(),
            listOf(
                PlotPointCatalog.CLUE_WRONG_BELIEF,
                PlotPointCatalog.FACE_THE_TRUTH,
                PlotPointCatalog.AFTERMATH_OWN_CHOICE
            )
        )
        val outline = StoryOutlineBuilder.build(session)
        val landingIndex = session.history.indexOfFirst {
            PlotPointCatalog.find(it.plotPointId)?.stage == PlotStage.LANDING
        }
        assertTrue(landingIndex >= 0)
        val landingAct = outline.acts.first { act ->
            act.entries.any { it.historyIndex == landingIndex }
        }
        assertEquals(StoryActKind.ACT_II, landingAct.kind)
        assertTrue(outline.acts[2].entries.isEmpty())
        assertTrue(outline.acts.flatMap { it.entries }.none { it.role == OutlineRole.CLIMAX })
        val earlyInActII = session.history.mapIndexedNotNull { index, entry ->
            val stage = PlotPointCatalog.find(entry.plotPointId)?.stage
            if (stage == PlotStage.EARLY && outline.acts[1].entries.any { it.historyIndex == index }) index else null
        }
        assertTrue(earlyInActII.isEmpty() || landingAct.kind != StoryActKind.ACT_III)
        val naiveLandingAsActIII = PlotPointCatalog.find(session.history[landingIndex].plotPointId)?.stage == PlotStage.LANDING
        assertTrue(naiveLandingAsActIII)
        assertFalse(outline.acts[2].entries.any { it.historyIndex == landingIndex })
    }

    @Test
    fun outline_isDerived_notStored() {
        val session = LaboratoryFixtures.accept(construction(), PlotPointCatalog.CLUE_WRONG_BELIEF)
        val first = StoryOutlineBuilder.build(session)
        val second = StoryOutlineBuilder.build(session.copy(history = session.history.toList()))
        assertEquals(first, second)
        val undone = Laboratory.dropLast(session)
        assertEquals(StoryOutlineBuilder.build(construction()), StoryOutlineBuilder.build(undone))
    }

    private fun construction(): GuideSession =
        ScriptGuide.goToStep(LaboratoryFixtures.paperSession(), LaboratoryFlow.STEP_CONSTRUCTION)

    private fun walk(start: GuideSession, ids: List<String>): GuideSession {
        var session = start
        ids.forEach { id ->
            session = LaboratoryFixtures.accept(session, id)
        }
        return session
    }

    private fun historyIndices(outline: StoryOutline): List<Int> =
        outline.acts.flatMap { it.entries }.map { it.historyIndex }
}
