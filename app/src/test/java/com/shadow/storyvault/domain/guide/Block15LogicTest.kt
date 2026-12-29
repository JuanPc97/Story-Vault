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
    fun firstStep_isTitle_notANineStageDump() {
        val session = ScriptGuide.begin(ScriptGuide.start())
        val step = LaboratoryFlow.current(session)
        assertEquals(GuideIds.IDEA_TITLE, step.id)
        assertEquals(GuideIds.IDEA_TITLE, step.fieldId)
        assertEquals(LaboratoryStepKind.FIELD, step.kind)
        assertEquals("¿Cómo se llama esta historia?", step.question)
        assertEquals(GuideStage.IDEA, session.current)
        assertEquals(1, session.progressNumber)
        assertTrue(session.progressTotal > GuideStage.COUNT)
        assertEquals(1, LaboratoryFlow.steps().count { it.fieldId == GuideIds.IDEA_TYPE })
        assertTrue(LaboratoryFlow.steps().none { it.kind == LaboratoryStepKind.FIELD && it.stage == GuideStage.CHARACTERS })
    }

    @Test
    fun afterTitle_nextIsType() {
        var session = ScriptGuide.begin(ScriptGuide.start())
        session = ScriptGuide.setFreeText(session, GuideIds.IDEA_TITLE, "Noche en el puerto")
        session = ScriptGuide.goNext(session)
        val step = LaboratoryFlow.current(session)
        assertEquals(GuideIds.IDEA_TYPE, step.id)
        assertEquals("¿Qué tono o género la define?", step.question)
        assertEquals(GuideStage.IDEA, session.current)
        assertEquals("Noche en el puerto", ScriptGuide.answerOf(session, GuideIds.IDEA_TITLE).text)
    }

    @Test
    fun goingBack_returnsToPreviousStep_andKeepsLaterAnswers() {
        var session = ScriptGuide.begin(ScriptGuide.start())
        session = ScriptGuide.setFreeText(session, GuideIds.IDEA_TITLE, "Noche en el puerto")
        session = ScriptGuide.goNext(session)
        session = ScriptGuide.toggleMulti(session, GuideIds.IDEA_TYPE, "adventure")
        session = ScriptGuide.goNext(session)
        assertEquals(GuideIds.IDEA_THEMES, session.currentStepId)

        session = ScriptGuide.goBack(session)
        assertEquals(GuideIds.IDEA_TYPE, session.currentStepId)
        assertEquals(setOf("adventure"), ScriptGuide.answerOf(session, GuideIds.IDEA_TYPE).selectedIds)
        assertEquals("Noche en el puerto", ScriptGuide.answerOf(session, GuideIds.IDEA_TITLE).text)

        session = ScriptGuide.goBack(session)
        assertEquals(GuideIds.IDEA_TITLE, session.currentStepId)
        assertEquals(setOf("adventure"), ScriptGuide.answerOf(session, GuideIds.IDEA_TYPE).selectedIds)
        assertEquals("Aventura", ScriptGuide.resolvedChoiceLabel(session, GuideIds.IDEA_TYPE))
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
    fun flow_walksFoundationConstructionAndReview() {
        val covered = LaboratoryFlow.coveredFieldIds()
        assertTrue(covered.contains(GuideIds.IDEA_TITLE))
        assertTrue(covered.contains(GuideIds.PROTAGONIST_ARCHETYPE))
        assertTrue(covered.contains(GuideIds.WORLD_TYPE))
        assertFalse(covered.contains(GuideIds.IDEA_PREMISE))
        assertFalse(covered.contains(GuideIds.CONFLICT_MAIN))
        assertFalse(covered.contains(GuideIds.CLIMAX_MOMENT))
        assertTrue(LaboratoryFlow.steps().any { it.id == LaboratoryFlow.STEP_CONSTRUCTION })
        assertTrue(LaboratoryFlow.steps().any { it.id == LaboratoryFlow.STEP_REVIEW })
        assertTrue(LaboratoryFlow.stepOf(LaboratoryFlow.STEP_CHARACTERS) != null)

        var session = ScriptGuide.begin(ScriptGuide.start())
        val seenFields = linkedSetOf<String>()
        val seenModes = linkedSetOf<LaboratoryMode>()
        while (true) {
            val step = LaboratoryFlow.current(session)
            assertEquals(LaboratoryFlow.stageOf(step), session.current)
            seenModes += LaboratoryExperience.modeOf(session)
            if (step.kind == LaboratoryStepKind.FIELD) {
                seenFields += checkNotNull(step.fieldId)
            }
            val next = LaboratoryFlow.next(session) ?: break
            session = ScriptGuide.goNext(session)
            assertEquals(next.id, session.currentStepId)
        }
        assertEquals(GuideStage.SUMMARY, session.current)
        assertEquals(LaboratoryMode.REVIEW, LaboratoryExperience.modeOf(session))
        assertFalse(session.canContinue)
        assertTrue(seenFields.contains(GuideIds.IDEA_TITLE))
        assertTrue(seenFields.contains(GuideIds.PROTAGONIST_ARCHETYPE))
        assertEquals(
            setOf(LaboratoryMode.FOUNDATION, LaboratoryMode.CONSTRUCTION, LaboratoryMode.REVIEW),
            seenModes
        )
        assertNull(LaboratoryFlow.next(session))
    }

    @Test
    fun goToStage_landsOnFirstStepOfThatStage() {
        val session = ScriptGuide.goTo(ScriptGuide.begin(ScriptGuide.start()), GuideStage.PROTAGONIST)
        assertEquals(GuideIds.PROTAGONIST_ARCHETYPE, session.currentStepId)
        assertEquals(GuideStage.PROTAGONIST, session.current)
        assertEquals("¿Quién protagoniza esto?", LaboratoryFlow.current(session).question)
        assertNotEquals(GuideIds.IDEA_TITLE, session.currentStepId)
    }
}
