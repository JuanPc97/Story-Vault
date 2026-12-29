package com.shadow.storyvault.domain.guide

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Block91LogicTest {

    @Test
    fun stages_areNineAndOrdered() {
        val labels = GuideStage.entries.map { it.label }
        assertEquals(9, labels.size)
        assertEquals(
            listOf(
                "Idea", "Protagonista", "Mundo", "Conflicto", "Personajes",
                "Trama", "Clímax", "Final", "Resumen"
            ),
            labels
        )
        val session = ScriptGuide.begin(ScriptGuide.start())
        assertEquals(GuideStage.IDEA, session.current)
        assertEquals(GuideIds.IDEA_TITLE, session.currentStepId)
        assertEquals(1, session.progressNumber)
        assertEquals(LaboratoryFlow.steps().size, session.progressTotal)
        assertEquals(9, GuideStage.COUNT)
    }

    @Test
    fun navigation_walksForwardAndBack_withoutWipingAnswers() {
        var session = ScriptGuide.begin(ScriptGuide.start())
        session = ScriptGuide.setFreeText(session, GuideIds.IDEA_TITLE, "Noche en el puerto")
        session = ScriptGuide.selectSingle(session, GuideIds.IDEA_TYPE, "adventure")
        session = ScriptGuide.goNext(session)
        assertEquals(GuideIds.IDEA_TYPE, session.currentStepId)
        assertEquals(GuideStage.IDEA, session.current)
        session = ScriptGuide.selectSingle(session, GuideIds.PROTAGONIST_ARCHETYPE, "outcast")
        session = ScriptGuide.goBack(session)
        assertEquals(GuideIds.IDEA_TITLE, session.currentStepId)
        assertEquals(GuideStage.IDEA, session.current)
        assertEquals("Noche en el puerto", ScriptGuide.answerOf(session, GuideIds.IDEA_TITLE).text)
        assertEquals(setOf("adventure"), ScriptGuide.answerOf(session, GuideIds.IDEA_TYPE).selectedIds)
        assertEquals(setOf("outcast"), ScriptGuide.answerOf(session, GuideIds.PROTAGONIST_ARCHETYPE).selectedIds)
        session = ScriptGuide.goBack(session)
        assertFalse(session.started)
        assertEquals("Noche en el puerto", ScriptGuide.answerOf(session, GuideIds.IDEA_TITLE).text)
        session = ScriptGuide.begin(session)
        assertEquals(GuideStage.IDEA, session.current)
        assertEquals(GuideIds.IDEA_TITLE, session.currentStepId)
        assertEquals("Noche en el puerto", ScriptGuide.displayValue(session, GuideIds.IDEA_TITLE))
    }

    @Test
    fun singleSelect_selectsDeselectsAndKeepsCustomText() {
        var session = ScriptGuide.begin(ScriptGuide.start())
        session = ScriptGuide.selectSingle(session, GuideIds.IDEA_TYPE, "mystery")
        assertEquals(setOf("mystery"), ScriptGuide.answerOf(session, GuideIds.IDEA_TYPE).selectedIds)
        assertFalse(ScriptGuide.answerOf(session, GuideIds.IDEA_TYPE).usesCustom)
        session = ScriptGuide.selectSingle(session, GuideIds.IDEA_TYPE, "mystery")
        assertTrue(ScriptGuide.answerOf(session, GuideIds.IDEA_TYPE).selectedIds.isEmpty())
        session = ScriptGuide.selectSingle(session, GuideIds.IDEA_TYPE, GuideIds.CUSTOM)
        session = ScriptGuide.setCustomText(session, GuideIds.IDEA_TYPE, "Relato epistolar")
        assertTrue(ScriptGuide.answerOf(session, GuideIds.IDEA_TYPE).usesCustom)
        assertEquals("Relato epistolar", ScriptGuide.resolvedChoiceLabel(session, GuideIds.IDEA_TYPE))
        session = ScriptGuide.selectSingle(session, GuideIds.IDEA_TYPE, "drama")
        assertEquals("Drama", ScriptGuide.resolvedChoiceLabel(session, GuideIds.IDEA_TYPE))
        assertEquals("Relato epistolar", ScriptGuide.answerOf(session, GuideIds.IDEA_TYPE).customText)
        assertFalse(ScriptGuide.answerOf(session, GuideIds.IDEA_TYPE).usesCustom)
    }

    @Test
    fun multiSelect_togglesAndRespectsMax() {
        var session = ScriptGuide.begin(ScriptGuide.start())
        session = ScriptGuide.goTo(session, GuideStage.WORLD)
        session = ScriptGuide.toggleMulti(session, GuideIds.WORLD_ELEMENTS, "deadline")
        session = ScriptGuide.toggleMulti(session, GuideIds.WORLD_ELEMENTS, "secret")
        assertEquals(setOf("deadline", "secret"), ScriptGuide.answerOf(session, GuideIds.WORLD_ELEMENTS).selectedIds)
        session = ScriptGuide.toggleMulti(session, GuideIds.WORLD_ELEMENTS, "deadline")
        assertEquals(setOf("secret"), ScriptGuide.answerOf(session, GuideIds.WORLD_ELEMENTS).selectedIds)
        session = ScriptGuide.toggleMulti(session, GuideIds.WORLD_ELEMENTS, GuideIds.CUSTOM)
        session = ScriptGuide.setCustomText(session, GuideIds.WORLD_ELEMENTS, "Un tren que no para")
        val label = ScriptGuide.resolvedChoiceLabel(session, GuideIds.WORLD_ELEMENTS)
        assertTrue(label.contains("Un secreto evitado"))
        assertTrue(label.contains("Un tren que no para"))

        var capped = ScriptGuide.start()
        capped = ScriptGuide.toggleMulti(capped, GuideIds.WORLD_ELEMENTS, "deadline", max = 1)
        capped = ScriptGuide.toggleMulti(capped, GuideIds.WORLD_ELEMENTS, "secret", max = 1)
        assertEquals(setOf("deadline"), ScriptGuide.answerOf(capped, GuideIds.WORLD_ELEMENTS).selectedIds)
        capped = ScriptGuide.toggleMulti(capped, GuideIds.WORLD_ELEMENTS, "deadline", max = 1)
        assertTrue(ScriptGuide.answerOf(capped, GuideIds.WORLD_ELEMENTS).selectedIds.isEmpty())
    }

    @Test
    fun customOption_andEditKeepLaterWrittenData() {
        var session = filledBase()
        val premise = ScriptGuide.answerOf(session, GuideIds.IDEA_PREMISE).text
        session = ScriptGuide.goTo(session, GuideStage.IDEA)
        session = ScriptGuide.setFreeText(session, GuideIds.IDEA_TITLE, "El último faro")
        session = ScriptGuide.goTo(session, GuideStage.SUMMARY)
        val summary = ScriptGuide.summary(session)
        assertTrue(summary.any { it.label == "Título" && it.value == "El último faro" })
        assertTrue(summary.any { it.label == "Premisa" && it.value == premise })
        assertTrue(summary.any { it.stage == GuideStage.PROTAGONIST && it.value.contains("El marginado") })
        assertFalse(summary.any { it.value.contains("historia generada", ignoreCase = true) })
    }

    @Test
    fun summary_containsOnlyUserContent_andJumpKeepsState() {
        var session = filledBase()
        session = ScriptGuide.goTo(session, GuideStage.SUMMARY)
        assertEquals(GuideStage.SUMMARY, session.current)
        val before = ScriptGuide.summary(session)
        assertTrue(before.any { it.label == "Título" })
        assertTrue(before.any { it.label == "Tipo" && it.value == "Aventura" })
        session = ScriptGuide.goTo(session, GuideStage.CLIMAX)
        session = ScriptGuide.setFreeText(session, GuideIds.CLIMAX_DECISION, "Decide quedarse")
        session = ScriptGuide.goTo(session, GuideStage.IDEA)
        session = ScriptGuide.setFreeText(session, GuideIds.IDEA_PREMISE, "Premisa editada")
        session = ScriptGuide.goTo(session, GuideStage.SUMMARY)
        val after = ScriptGuide.summary(session)
        assertTrue(after.any { it.value == "Premisa editada" })
        assertTrue(after.any { it.value == "Decide quedarse" })
        assertTrue(after.any { it.value.contains("El marginado") })
        assertEquals("Noche en el puerto", ScriptGuide.displayValue(session, GuideIds.IDEA_TITLE))
    }

    @Test
    fun referenceField_usesPriorObjectiveUntilEdited() {
        var session = ScriptGuide.begin(ScriptGuide.start())
        session = ScriptGuide.selectSingle(session, GuideIds.PROTAGONIST_GOAL, "belong")
        session = ScriptGuide.setText(session, GuideIds.PROTAGONIST_GOAL, "volver a casa")
        assertEquals("Encontrar su lugar. volver a casa", ScriptGuide.displayValue(session, GuideIds.PROTAGONIST_GOAL))
        assertEquals(
            "Encontrar su lugar. volver a casa",
            ScriptGuide.displayValue(session, GuideIds.CONFLICT_WANT)
        )
        session = ScriptGuide.setFreeText(session, GuideIds.CONFLICT_WANT, "salvar el barco")
        session = ScriptGuide.selectSingle(session, GuideIds.PROTAGONIST_GOAL, "escape")
        assertEquals("salvar el barco", ScriptGuide.displayValue(session, GuideIds.CONFLICT_WANT))
        assertEquals("Escapar de una situación", ScriptGuide.resolvedChoiceLabel(session, GuideIds.PROTAGONIST_GOAL))
    }

    @Test
    fun plotEvents_addEditRemove_andSurviveNavigation() {
        var session = ScriptGuide.goTo(ScriptGuide.begin(ScriptGuide.start()), GuideStage.PLOT)
        assertTrue(session.plotBeats.any { it.slot == GuidePlotSlot.OPENING })
        assertTrue(session.plotBeats.any { it.slot == GuidePlotSlot.DEVELOPMENT })
        assertTrue(session.plotBeats.any { it.slot == GuidePlotSlot.TURNING_POINT })
        assertTrue(session.plotBeats.any { it.slot == GuidePlotSlot.CRISIS })
        val opening = session.plotBeats.first { it.slot == GuidePlotSlot.OPENING }
        session = ScriptGuide.updatePlotBeat(session, opening.id) {
            it.copy(title = "Llega el barco", summary = "Nadie lo esperaba")
        }
        val beforeCount = session.plotBeats.count { it.slot == GuidePlotSlot.DEVELOPMENT }
        session = ScriptGuide.addDevelopment(session)
        assertEquals(beforeCount + 1, session.plotBeats.count { it.slot == GuidePlotSlot.DEVELOPMENT })
        val extra = session.plotBeats.last { it.slot == GuidePlotSlot.DEVELOPMENT }
        session = ScriptGuide.updatePlotBeat(session, extra.id) {
            it.copy(title = "Una carta", summary = "Cambia el plan")
        }
        session = ScriptGuide.goTo(session, GuideStage.IDEA)
        session = ScriptGuide.goTo(session, GuideStage.PLOT)
        assertEquals("Llega el barco", session.plotBeats.first { it.slot == GuidePlotSlot.OPENING }.title)
        assertTrue(session.plotBeats.any { it.title == "Una carta" })
        session = ScriptGuide.removePlotBeat(session, extra.id)
        assertFalse(session.plotBeats.any { it.id == extra.id })
        session = ScriptGuide.removePlotBeat(session, opening.id)
        assertTrue(session.plotBeats.any { it.id == opening.id })
    }

    @Test
    fun characters_stayTemporary_andBlankFillDoesNotWipeEdits() {
        var session = filledBase()
        session = ScriptGuide.goTo(session, GuideStage.CHARACTERS)
        val protagonist = session.characters.first { it.role == GuideCharacterRole.PROTAGONIST }
        assertEquals("El marginado", protagonist.description)
        session = ScriptGuide.updateCharacter(session, protagonist.id) {
            it.copy(name = "Mara", description = "Fija, no tocar")
        }
        session = ScriptGuide.goTo(session, GuideStage.PROTAGONIST)
        session = ScriptGuide.selectSingle(session, GuideIds.PROTAGONIST_ARCHETYPE, "rebel")
        session = ScriptGuide.goTo(session, GuideStage.CHARACTERS)
        val after = session.characters.first { it.role == GuideCharacterRole.PROTAGONIST }
        assertEquals("Mara", after.name)
        assertEquals("Fija, no tocar", after.description)
        session = ScriptGuide.addCharacter(session, GuideCharacterRole.ALLY)
        assertEquals(1, session.characters.count { it.role == GuideCharacterRole.ALLY })
        val ally = session.characters.first { it.role == GuideCharacterRole.ALLY }
        session = ScriptGuide.removeCharacter(session, ally.id)
        assertTrue(session.characters.none { it.role == GuideCharacterRole.ALLY })
        session = ScriptGuide.removeCharacter(session, after.id)
        assertTrue(session.characters.any { it.role == GuideCharacterRole.PROTAGONIST })
    }

    @Test
    fun conversionDraft_mapsUserContentOnly_andStaysDisabled() {
        var session = filledBase()
        session = ScriptGuide.goTo(session, GuideStage.PLOT)
        val opening = session.plotBeats.first { it.slot == GuidePlotSlot.OPENING }
        session = ScriptGuide.updatePlotBeat(session, opening.id) {
            it.copy(title = "El desembarco", summary = "Llegan de noche")
        }
        val draft = GuideConversion.toDraft(session)
        assertTrue(draft.conversionAvailable)
        assertEquals("Noche en el puerto", draft.projectName)
        assertEquals("Una búsqueda en el muelle", draft.projectSummary)
        assertTrue(draft.events.any { it.title == "El desembarco" && it.summary == "Llegan de noche" })
        assertEquals(GuideConversion.defaultActNames, draft.actNames)
        assertTrue(draft.characters.any { it.role == GuideCharacterRole.PROTAGONIST })
        assertFalse(draft.projectSummary.contains("generad", ignoreCase = true))
    }

    @Test
    fun noDataLoss_whenWalkingAllStages() {
        var session = filledBase()
        GuideStage.entries.forEach { stage ->
            session = ScriptGuide.goTo(session, stage)
        }
        GuideStage.entries.reversed().forEach { stage ->
            session = ScriptGuide.goTo(session, stage)
        }
        assertEquals("Noche en el puerto", ScriptGuide.displayValue(session, GuideIds.IDEA_TITLE))
        assertEquals("Aventura", ScriptGuide.resolvedChoiceLabel(session, GuideIds.IDEA_TYPE))
        assertEquals("El marginado", ScriptGuide.resolvedChoiceLabel(session, GuideIds.PROTAGONIST_ARCHETYPE))
        assertTrue(ScriptGuide.summary(session).isNotEmpty())
    }

    private fun filledBase(): GuideSession {
        var session = ScriptGuide.begin(ScriptGuide.start())
        session = ScriptGuide.setFreeText(session, GuideIds.IDEA_TITLE, "Noche en el puerto")
        session = ScriptGuide.selectSingle(session, GuideIds.IDEA_TYPE, "adventure")
        session = ScriptGuide.setFreeText(session, GuideIds.IDEA_PREMISE, "Una búsqueda en el muelle")
        session = ScriptGuide.selectSingle(session, GuideIds.PROTAGONIST_ARCHETYPE, "outcast")
        session = ScriptGuide.selectSingle(session, GuideIds.PROTAGONIST_GOAL, "belong")
        session = ScriptGuide.setFreeText(session, GuideIds.PROTAGONIST_MOTIVATION, "Quiere dejar de estar fuera")
        return session
    }
}
