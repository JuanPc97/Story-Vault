package com.shadow.storyvault.domain.guide

import com.shadow.storyvault.domain.laboratory.Laboratory
import com.shadow.storyvault.domain.laboratory.LaboratoryFixtures
import com.shadow.storyvault.domain.laboratory.LaboratorySpine
import com.shadow.storyvault.domain.laboratory.PlotPointCatalog
import com.shadow.storyvault.domain.narrative.GuideChoicePresentation
import com.shadow.storyvault.domain.narrative.NarrativeCompatibility
import com.shadow.storyvault.domain.narrative.NarrativeContext
import com.shadow.storyvault.domain.narrative.NarrativeSeat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Block31LaboratoryExperienceTest {

    @Test
    fun visibleFlow_isFoundationThenConstructionThenReview() {
        val ids = LaboratoryFlow.steps().map { it.id }
        assertEquals(GuideIds.IDEA_TITLE, ids.first())
        assertEquals(
            listOf(
                GuideIds.IDEA_TITLE,
                GuideIds.IDEA_TYPE,
                GuideIds.IDEA_THEMES,
                GuideIds.IDEA_NUCLEUS,
                GuideIds.PROTAGONIST_ARCHETYPE,
                GuideIds.PROTAGONIST_GOAL,
                GuideIds.WORLD_TYPE,
                LaboratoryFlow.STEP_READY,
                LaboratoryFlow.STEP_CONSTRUCTION,
                LaboratoryFlow.STEP_REVIEW
            ),
            ids
        )
        assertEquals(LaboratoryFlow.STEP_PLOT, LaboratoryFlow.STEP_CONSTRUCTION)
        assertEquals(LaboratoryFlow.STEP_SUMMARY, LaboratoryFlow.STEP_REVIEW)
        assertFalse(ids.contains(GuideIds.IDEA_PREMISE))
        assertFalse(ids.contains(GuideIds.CONFLICT_MAIN))
        assertFalse(ids.contains(GuideIds.CLIMAX_MOMENT))
        assertFalse(ids.contains(GuideIds.ENDING_TYPE))
        assertFalse(ids.contains(LaboratoryFlow.STEP_CHARACTERS))
        assertEquals(LaboratoryFlow.STEP_CHARACTERS, LaboratoryFlow.stepOf(LaboratoryFlow.STEP_CHARACTERS)?.id)
    }

    @Test
    fun begin_opensTitle_andModesFollowStep() {
        val session = ScriptGuide.begin(ScriptGuide.start())
        assertEquals(GuideIds.IDEA_TITLE, session.currentStepId)
        assertEquals(LaboratoryMode.FOUNDATION, LaboratoryExperience.modeOf(session))
        assertEquals("¿Cómo se llama esta historia?", LaboratoryFlow.current(session).question)
        assertTrue(LaboratoryExperience.isOptionalField(GuideIds.IDEA_THEMES))
        assertTrue(LaboratoryExperience.isOptionalField(GuideIds.WORLD_TYPE))
        assertFalse(LaboratoryExperience.isOptionalField(GuideIds.IDEA_NUCLEUS))
    }

    @Test
    fun optionalFoundationFields_canBeSkipped() {
        var session = ScriptGuide.begin(ScriptGuide.start())
        session = ScriptGuide.setFreeText(session, GuideIds.IDEA_TITLE, "Noche en el puerto")
        session = ScriptGuide.goNext(session)
        assertEquals(GuideIds.IDEA_TYPE, session.currentStepId)
        session = ScriptGuide.toggleMulti(session, GuideIds.IDEA_TYPE, "mystery")
        session = ScriptGuide.goNext(session)
        assertEquals(GuideIds.IDEA_THEMES, session.currentStepId)
        session = ScriptGuide.goNext(session)
        assertEquals(GuideIds.IDEA_NUCLEUS, session.currentStepId)
        session = ScriptGuide.selectSingle(session, GuideIds.IDEA_NUCLEUS, "hiddenTruth")
        session = ScriptGuide.goNext(session)
        assertEquals(GuideIds.PROTAGONIST_ARCHETYPE, session.currentStepId)
        session = ScriptGuide.selectSingle(session, GuideIds.PROTAGONIST_ARCHETYPE, "investigator")
        session = ScriptGuide.goNext(session)
        assertEquals(GuideIds.PROTAGONIST_GOAL, session.currentStepId)
        session = ScriptGuide.selectSingle(session, GuideIds.PROTAGONIST_GOAL, "truth")
        session = ScriptGuide.goNext(session)
        assertEquals(GuideIds.WORLD_TYPE, session.currentStepId)
        session = ScriptGuide.goNext(session)
        assertEquals(LaboratoryFlow.STEP_READY, session.currentStepId)
        assertEquals(LaboratoryMode.FOUNDATION, LaboratoryExperience.modeOf(session))
        val summary = LaboratoryExperience.foundationSummary(session)
        assertTrue(summary.any { it.label == "Título" && it.value == "Noche en el puerto" })
        assertTrue(summary.any { it.label == "Núcleo" })
        assertTrue(summary.none { it.label == "Mundo" })
        session = ScriptGuide.goNext(session)
        assertEquals(LaboratoryFlow.STEP_CONSTRUCTION, session.currentStepId)
        assertEquals(LaboratoryMode.CONSTRUCTION, LaboratoryExperience.modeOf(session))
    }

    @Test
    fun collapsedChoices_showAtMostFiveUntilExpanded() {
        val session = ScriptGuide.begin(ScriptGuide.start())
        val field = GuideContent.field(GuideIds.IDEA_TYPE)!!
        val choices = GuideContent.bank(GuideIds.BANK_STORY_TYPE)
        val context = NarrativeContext.from(session)
        val ranked = NarrativeCompatibility.rank(context, choices, GuideIds.BANK_STORY_TYPE, field)
        val sections = GuideChoicePresentation.sections(ranked, context)
        val collapsed = LaboratoryExperience.visibleChoiceIds(
            choices, ranked, sections, emptySet(), expanded = false
        )
        assertTrue(collapsed.size <= LaboratoryExperience.PRIMARY_LIMIT)
        assertTrue(collapsed.size < choices.size)
        val expanded = LaboratoryExperience.visibleChoiceIds(
            choices, ranked, sections, emptySet(), expanded = true
        )
        assertEquals(choices.size, expanded.size)
        assertEquals(choices.size, GuideChoicePresentation.visibleCatalogIds(ranked, sections, emptySet()).size)
    }

    @Test
    fun construction_acceptsIntoHistory_andUndoRestoresOffers() {
        val before = LaboratoryFixtures.paperSession()
        val construction = ScriptGuide.goToStep(before, LaboratoryFlow.STEP_CONSTRUCTION)
        assertEquals(LaboratoryMode.CONSTRUCTION, LaboratoryExperience.modeOf(construction))
        val offers = Laboratory.offeredPlotPoints(construction)
        assertTrue(offers.isNotEmpty())
        assertTrue(LaboratoryExperience.visibleOffers(offers, expanded = false).size <= 5)
        val accepted = Laboratory.accept(construction, PlotPointCatalog.CLUE_WRONG_BELIEF)
        assertEquals(1, accepted.history.size)
        assertEquals(LaboratoryFlow.STEP_CONSTRUCTION, accepted.currentStepId)
        val prompt = LaboratoryExperience.constructionPrompt(accepted)
        assertTrue(prompt.question.isNotBlank())
        assertTrue(prompt.why.isNotBlank())
        val undone = Laboratory.dropLast(accepted)
        assertTrue(undone.history.isEmpty())
        assertEquals(
            offers.map { it.point.id },
            Laboratory.offeredPlotPoints(undone).map { it.point.id }
        )
    }

    @Test
    fun customPossibility_usesExistingCustomId() {
        val session = ScriptGuide.goToStep(
            LaboratoryFixtures.paperSession(),
            LaboratoryFlow.STEP_CONSTRUCTION
        )
        val custom = Laboratory.accept(session, GuideIds.CUSTOM, emptyMap(), "El protagonista abre una carta")
        assertEquals(GuideIds.CUSTOM, custom.history.single().plotPointId)
        assertEquals("El protagonista abre una carta", custom.history.single().customPrompt)
        assertEquals(LaboratoryMode.CONSTRUCTION, LaboratoryExperience.modeOf(custom))
    }

    @Test
    fun review_isStructural_andWarnsWhenLandingIsMissing() {
        var session = ScriptGuide.goToStep(
            LaboratoryFixtures.paperSession(),
            LaboratoryFlow.STEP_CONSTRUCTION
        )
        session = LaboratoryFixtures.accept(session, PlotPointCatalog.CLUE_WRONG_BELIEF)
        session = ScriptGuide.goToStep(session, LaboratoryFlow.STEP_REVIEW)
        assertEquals(LaboratoryMode.REVIEW, LaboratoryExperience.modeOf(session))
        val outline = LaboratoryExperience.reviewOutline(session)
        val story = LaboratoryExperience.storyOutline(session)
        assertTrue(outline.foundation.any { it.label == "Protagonista" })
        assertEquals(listOf("Acto I", "Acto II", "Acto III"), outline.acts.map { it.title })
        assertTrue(outline.warnings.any { it.contains("desenlace") })
        assertTrue(outline.acts.last().beats.isEmpty())
        assertTrue(outline.acts.first().beats.any { it.historyIndex == 0 })
        assertFalse(story.isStructurallyComplete)
        assertTrue(story.acts.last().entries.isEmpty())
        assertTrue(story.structuralNotes.any { it.text.contains("clímax") })
    }

    @Test
    fun rewindFromReview_usesDropLast_andStaysOnConstruction() {
        var session = LaboratoryFixtures.accept(
            LaboratoryFixtures.paperSession(),
            PlotPointCatalog.CLUE_WRONG_BELIEF
        )
        session = LaboratoryFixtures.accept(session, PlotPointCatalog.RIVAL_KNOWS_MORE)
        assertEquals(2, session.history.size)
        val rewound = LaboratoryExperience.rewindTo(session, 1)
        assertEquals(1, rewound.history.size)
        assertEquals(PlotPointCatalog.CLUE_WRONG_BELIEF, rewound.history.single().plotPointId)
        assertEquals(LaboratoryFlow.STEP_CONSTRUCTION, rewound.currentStepId)
        assertEquals(Laboratory.currentLedger(Laboratory.dropLast(session)), Laboratory.currentLedger(rewound))
    }

    @Test
    fun missingSeat_staysInConstruction_andCanAddExistingNeed() {
        val session = LaboratoryFixtures.accept(
            ScriptGuide.toggleMulti(
                LaboratoryFixtures.paperSession(),
                GuideIds.CHARACTERS_NEEDED,
                "rivalNeed"
            ),
            PlotPointCatalog.CLUE_WRONG_BELIEF
        )
        assertEquals(LaboratoryFlow.STEP_CONSTRUCTION, LaboratorySpine.stepIdFor(NarrativeSeat.RIVAL))
        val routed = ScriptGuide.goToStep(session, LaboratorySpine.stepIdFor(NarrativeSeat.RIVAL))
        assertEquals(LaboratoryFlow.STEP_CONSTRUCTION, routed.currentStepId)
        val choices = LaboratoryExperience.neededChoicesFor(NarrativeSeat.RIVAL)
        assertTrue(choices.any { it.id == "rivalNeed" })
        val withCharacter = LaboratoryExperience.applySeatCharacter(
            session,
            "bestFriend",
            relation = "Protección",
            want = "Protegerlo"
        )
        assertTrue(withCharacter.characters.any { it.functionId == "bestFriend" })
        assertEquals("Protección", withCharacter.characters.first { it.functionId == "bestFriend" }.relationToProtagonist)
        assertEquals(LaboratoryFlow.STEP_CONSTRUCTION, withCharacter.currentStepId)
    }

    @Test
    fun backFromConstruction_doesNotDropHistory() {
        var session = ScriptGuide.goToStep(
            LaboratoryFixtures.paperSession(),
            LaboratoryFlow.STEP_CONSTRUCTION
        )
        session = Laboratory.accept(session, PlotPointCatalog.CLUE_WRONG_BELIEF)
        session = ScriptGuide.goBack(session)
        assertEquals(LaboratoryFlow.STEP_READY, session.currentStepId)
        assertEquals(1, session.history.size)
        session = ScriptGuide.goNext(session)
        assertEquals(LaboratoryFlow.STEP_CONSTRUCTION, session.currentStepId)
        assertEquals(PlotPointCatalog.CLUE_WRONG_BELIEF, session.history.single().plotPointId)
    }
}
