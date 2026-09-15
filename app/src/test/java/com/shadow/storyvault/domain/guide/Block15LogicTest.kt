package com.shadow.storyvault.domain.guide

import com.shadow.storyvault.domain.narrative.ChoiceRef
import com.shadow.storyvault.domain.narrative.NarrativeContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Block15LogicTest {

    @Test
    fun firstStep_isStoryType_notANineStageDump() {
        val session = ScriptGuide.begin(ScriptGuide.start())
        val step = LaboratoryFlow.current(session)
        assertEquals(GuideIds.IDEA_TYPE, step.id)
        assertEquals(GuideIds.IDEA_TYPE, step.fieldId)
        assertEquals(LaboratoryStepKind.FIELD, step.kind)
        assertEquals("¿Qué quieres crear?", step.question)
        assertEquals(GuideStage.IDEA, session.current)
        assertEquals(1, session.progressNumber)
        assertTrue(session.progressTotal > GuideStage.COUNT)
        assertEquals(1, LaboratoryFlow.steps().count { it.fieldId == GuideIds.IDEA_TYPE })
        assertTrue(LaboratoryFlow.steps().none { it.kind == LaboratoryStepKind.FIELD && it.stage == GuideStage.CHARACTERS })
    }

    @Test
    fun afterSelectingType_nextIsNucleus() {
        var session = ScriptGuide.begin(ScriptGuide.start())
        session = ScriptGuide.toggleMulti(session, GuideIds.IDEA_TYPE, "mystery")
        session = ScriptGuide.goNext(session)
        val step = LaboratoryFlow.current(session)
        assertEquals(GuideIds.IDEA_NUCLEUS, step.id)
        assertEquals("¿Qué hay en el centro de esta historia?", step.question)
        assertEquals(GuideStage.IDEA, session.current)
        assertEquals(setOf("mystery"), ScriptGuide.answerOf(session, GuideIds.IDEA_TYPE).selectedIds)
    }

    @Test
    fun goingBack_returnsToPreviousStep_andKeepsLaterAnswers() {
        var session = ScriptGuide.begin(ScriptGuide.start())
        session = ScriptGuide.toggleMulti(session, GuideIds.IDEA_TYPE, "adventure")
        session = ScriptGuide.goNext(session)
        session = ScriptGuide.selectSingle(session, GuideIds.IDEA_NUCLEUS, "findPlace")
        session = ScriptGuide.goNext(session)
        assertEquals(GuideIds.IDEA_THEMES, session.currentStepId)

        session = ScriptGuide.goBack(session)
        assertEquals(GuideIds.IDEA_NUCLEUS, session.currentStepId)
        assertEquals(setOf("findPlace"), ScriptGuide.answerOf(session, GuideIds.IDEA_NUCLEUS).selectedIds)
        assertEquals(setOf("adventure"), ScriptGuide.answerOf(session, GuideIds.IDEA_TYPE).selectedIds)

        session = ScriptGuide.goBack(session)
        assertEquals(GuideIds.IDEA_TYPE, session.currentStepId)
        assertEquals(setOf("findPlace"), ScriptGuide.answerOf(session, GuideIds.IDEA_NUCLEUS).selectedIds)
        assertEquals("Encontrar el propio lugar", ScriptGuide.resolvedChoiceLabel(session, GuideIds.IDEA_NUCLEUS))
    }

    @Test
    fun narrativeContext_seesTypeAndNucleusAfterThoseSteps() {
        var session = ScriptGuide.begin(ScriptGuide.start())
        session = ScriptGuide.toggleMulti(session, GuideIds.IDEA_TYPE, "mystery")
        session = ScriptGuide.goNext(session)
        session = ScriptGuide.selectSingle(session, GuideIds.IDEA_NUCLEUS, "hiddenTruth")
        val context = NarrativeContext.from(session)
        assertTrue(context.usedRefs.contains(ChoiceRef(GuideIds.BANK_STORY_TYPE, "mystery")))
        assertTrue(context.usedRefs.contains(ChoiceRef(GuideIds.BANK_NUCLEUS, "hiddenTruth")))
        assertEquals(2, context.pickCount)
        assertEquals(GuideStage.IDEA, session.current)
    }

    @Test
    fun flow_reachesEveryExistingField_andKeepsGuideStageInSync() {
        val covered = LaboratoryFlow.coveredFieldIds()
        val defined = GuideContent.fields.map { it.id }.toSet()
        assertEquals(defined, covered)
        assertTrue(LaboratoryFlow.steps().any { it.id == LaboratoryFlow.STEP_CHARACTERS })
        assertTrue(LaboratoryFlow.steps().any { it.id == LaboratoryFlow.STEP_PLOT })
        assertTrue(LaboratoryFlow.steps().any { it.id == LaboratoryFlow.STEP_SUMMARY })

        var session = ScriptGuide.begin(ScriptGuide.start())
        val seenFields = linkedSetOf<String>()
        val seenStages = linkedSetOf<GuideStage>()
        while (true) {
            val step = LaboratoryFlow.current(session)
            assertEquals(LaboratoryFlow.stageOf(step), session.current)
            seenStages += session.current
            if (step.kind == LaboratoryStepKind.FIELD) {
                seenFields += checkNotNull(step.fieldId)
            }
            val next = LaboratoryFlow.next(session) ?: break
            session = ScriptGuide.goNext(session)
            assertEquals(next.id, session.currentStepId)
        }
        assertEquals(GuideStage.SUMMARY, session.current)
        assertFalse(session.canContinue)
        assertTrue(seenFields.contains(GuideIds.IDEA_TITLE))
        assertTrue(seenFields.contains(GuideIds.IDEA_PREMISE))
        assertTrue(seenFields.contains(GuideIds.PROTAGONIST_ARCHETYPE))
        assertEquals(GuideStage.entries.toSet(), seenStages)
        assertNull(LaboratoryFlow.next(session))
    }

    @Test
    fun goToStage_landsOnFirstStepOfThatStage() {
        val session = ScriptGuide.goTo(ScriptGuide.begin(ScriptGuide.start()), GuideStage.PROTAGONIST)
        assertEquals(GuideIds.PROTAGONIST_ARCHETYPE, session.currentStepId)
        assertEquals(GuideStage.PROTAGONIST, session.current)
        assertEquals("¿Quién protagoniza esto?", LaboratoryFlow.current(session).question)
        assertNotEquals(GuideIds.IDEA_TYPE, session.currentStepId)
    }
}
