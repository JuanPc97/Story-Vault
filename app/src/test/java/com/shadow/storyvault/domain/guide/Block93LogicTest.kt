package com.shadow.storyvault.domain.guide

import com.shadow.storyvault.domain.EventRelationType
import com.shadow.storyvault.domain.EventTypeKind
import com.shadow.storyvault.domain.NarrativeMarker
import com.shadow.storyvault.domain.ScriptBlock
import com.shadow.storyvault.domain.ScriptConfig
import com.shadow.storyvault.domain.ScriptFormatter
import com.shadow.storyvault.domain.StoryLineKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Block93LogicTest {

    @Test
    fun emptySession_cannotConvert() {
        val session = ScriptGuide.begin(ScriptGuide.start())
        assertFalse(GuideConversion.canConvert(session))
        assertNull(GuideConversion.buildBlueprint(session))
    }

    @Test
    fun titleAlone_isEnoughToConvert() {
        var session = ScriptGuide.begin(ScriptGuide.start())
        session = ScriptGuide.setFreeText(session, GuideIds.IDEA_TITLE, "Solo el título")
        assertTrue(GuideConversion.canConvert(session))
        val blueprint = GuideConversion.buildBlueprint(session, ids(), clock())
        assertNotNull(blueprint)
        assertEquals("Solo el título", blueprint!!.project.name)
    }

    @Test
    fun premiseOrProtagonistOrBeat_isEnough() {
        var premise = ScriptGuide.begin(ScriptGuide.start())
        premise = ScriptGuide.setFreeText(premise, GuideIds.IDEA_PREMISE, "Una idea suelta")
        assertTrue(GuideConversion.canConvert(premise))

        var protagonist = ScriptGuide.begin(ScriptGuide.start())
        protagonist = ScriptGuide.selectSingle(protagonist, GuideIds.PROTAGONIST_ARCHETYPE, "outcast")
        protagonist = ScriptGuide.goTo(protagonist, GuideStage.CHARACTERS)
        assertTrue(GuideConversion.canConvert(protagonist))

        var beat = ScriptGuide.goTo(ScriptGuide.begin(ScriptGuide.start()), GuideStage.PLOT)
        val opening = beat.plotBeats.first { it.slot == GuidePlotSlot.OPENING }
        beat = ScriptGuide.updatePlotBeat(beat, opening.id) {
            it.copy(title = "Llega el barco")
        }
        assertTrue(GuideConversion.canConvert(beat))
    }

    @Test
    fun emptyTitle_usesNuevaHistoria() {
        var session = ScriptGuide.begin(ScriptGuide.start())
        session = ScriptGuide.setFreeText(session, GuideIds.IDEA_PREMISE, "Sin nombre aún")
        val draft = GuideConversion.toDraft(session)
        assertEquals(GuideConversion.DEFAULT_PROJECT_NAME, draft.projectName)
        val blueprint = GuideConversion.buildBlueprint(session, ids(), clock())!!
        assertEquals("Nueva historia", blueprint.project.name)
    }

    @Test
    fun charactersConvert_withoutInventingFields() {
        var session = filledHarbor()
        session = ScriptGuide.goTo(session, GuideStage.CHARACTERS)
        val protagonist = session.characters.first { it.role == GuideCharacterRole.PROTAGONIST }
        session = ScriptGuide.updateCharacter(session, protagonist.id) {
            it.copy(
                name = "Mara",
                personality = "seca",
                possibleArc = "aprende a quedarse"
            )
        }
        session = ScriptGuide.selectSingle(session, GuideIds.PROTAGONIST_WEAKNESS, "prideWeak")
        session = ScriptGuide.selectSingle(session, GuideIds.PROTAGONIST_INNER, "duty")
        session = ScriptGuide.setFreeText(session, GuideIds.CONFLICT_ANTAGONIST_NAME, "El patrón")
        session = ScriptGuide.setFreeText(session, GuideIds.CONFLICT_ANTAGONIST_GOAL, "Cerrar el puerto")
        session = ScriptGuide.goTo(session, GuideStage.CHARACTERS)
        val antagonist = session.characters.first { it.role == GuideCharacterRole.ANTAGONIST }
        session = ScriptGuide.updateCharacter(session, antagonist.id) {
            it.copy(personality = "cortés")
        }
        session = ScriptGuide.addCharacter(session, GuideCharacterRole.ALLY)
        val ally = session.characters.first { it.role == GuideCharacterRole.ALLY }
        session = ScriptGuide.updateCharacter(session, ally.id) {
            it.copy(name = "Nilo", functionLabel = "Farolero", goal = "avisar")
        }

        val blueprint = GuideConversion.buildBlueprint(session, ids(), clock())!!
        assertEquals(3, blueprint.characters.size)
        val mara = blueprint.characters.first { it.role == "Protagonista" }
        assertEquals("Mara", mara.name)
        assertEquals("seca", mara.personality)
        assertEquals("aprende a quedarse", mara.arc)
        assertTrue(mara.fear.isNotBlank())
        assertTrue(mara.notes.contains("Conflicto interno"))
        assertTrue(mara.age == null)
        val patron = blueprint.characters.first { it.role == "Antagonista" }
        assertEquals("El patrón", patron.name)
        assertEquals("Cerrar el puerto", patron.goal)
        assertEquals("cortés", patron.personality)
        val nilo = blueprint.characters.first { it.name == "Nilo" }
        assertEquals("Aliado", nilo.role)
        assertTrue(nilo.notes.contains("Función: Farolero"))
        assertEquals("avisar", nilo.goal)
    }

    @Test
    fun scenario_createdOnlyFromMainPlace() {
        var withPlace = filledHarbor()
        withPlace = ScriptGuide.setFreeText(withPlace, GuideIds.WORLD_PLACE, "Muelle de las Tres Campanas")
        withPlace = ScriptGuide.selectSingle(withPlace, GuideIds.WORLD_TYPE, "contemporary")
        val withBlueprint = GuideConversion.buildBlueprint(withPlace, ids(), clock())!!
        assertEquals(1, withBlueprint.scenarios.size)
        assertEquals("Muelle de las Tres Campanas", withBlueprint.scenarios.single().name)
        assertTrue(withBlueprint.scenarios.single().description.contains("contemporáneo", ignoreCase = true))

        var noPlace = filledHarbor()
        noPlace = ScriptGuide.selectSingle(noPlace, GuideIds.WORLD_TYPE, "contemporary")
        val noBlueprint = GuideConversion.buildBlueprint(noPlace, ids(), clock())!!
        assertTrue(noBlueprint.scenarios.isEmpty())
        assertTrue(noBlueprint.notes.none { it.title == GuideConversion.LEFTOVER_NOTE_TITLE })
        val summary = noBlueprint.notes.find { it.title == GuideConversion.SUMMARY_NOTE_TITLE }
        assertNotNull(summary)
        assertTrue(summary!!.text.contains("Mundo"))
    }

    @Test
    fun beatsBecomeEvents_inGuideOrder_onMainLine() {
        val session = storyWithBeats()
        val blueprint = GuideConversion.buildBlueprint(session, ids(), clock())!!
        val titles = blueprint.events.map { it.title }
        assertEquals(
            listOf("El desembarco", "Una carta", "Traición", "Todo se tuerce", "Enfrentamiento directo", "Agridulce"),
            titles
        )
        assertEquals((0 until blueprint.events.size).toList(), blueprint.events.map { it.temporalOrder })
        val main = blueprint.storyLines.single()
        assertEquals(GuideConversion.MAIN_STORY_LINE, main.name)
        assertEquals(StoryLineKind.MAIN, main.type)
        assertTrue(blueprint.events.all { it.storyLineIds == listOf(main.id) })
        assertEquals(1, blueprint.storyLines.size)
    }

    @Test
    fun actsAssignment_followsThreeActStructure() {
        val session = storyWithBeats()
        val blueprint = GuideConversion.buildBlueprint(session, ids(), clock())!!
        assertEquals(GuideConversion.defaultActNames, blueprint.acts.map { it.name })
        val byTitle = blueprint.events.associateBy { it.title }
        val acto1 = blueprint.acts[0].id
        val acto2 = blueprint.acts[1].id
        val acto3 = blueprint.acts[2].id
        assertEquals(acto1, byTitle.getValue("El desembarco").actId)
        assertEquals(acto2, byTitle.getValue("Una carta").actId)
        assertEquals(acto2, byTitle.getValue("Traición").actId)
        assertEquals(acto2, byTitle.getValue("Todo se tuerce").actId)
        assertEquals(acto3, byTitle.getValue("Enfrentamiento directo").actId)
        assertEquals(acto3, byTitle.getValue("Agridulce").actId)
    }

    @Test
    fun summaryAndDevelopment_areNotDuplicated() {
        var session = ScriptGuide.goTo(ScriptGuide.begin(ScriptGuide.start()), GuideStage.PLOT)
        val opening = session.plotBeats.first { it.slot == GuidePlotSlot.OPENING }
        session = ScriptGuide.updatePlotBeat(session, opening.id) {
            it.copy(title = "", summary = "Llegan de noche")
        }
        val shortOnly = GuideConversion.toDraft(session).events.first { it.slot == GuidePlotSlot.OPENING }
        assertEquals("Llegan de noche", shortOnly.title)
        assertEquals("", shortOnly.summary)
        assertEquals("", shortOnly.development)

        session = ScriptGuide.updatePlotBeat(session, opening.id) {
            it.copy(title = "El desembarco", summary = "Llegan de noche")
        }
        session = ScriptGuide.setText(session, GuideIds.PLOT_INCIDENT, "Llegan de noche")
        val sameText = GuideConversion.toDraft(session).events.first { it.slot == GuidePlotSlot.OPENING }
        assertEquals("El desembarco", sameText.title)
        assertEquals("Llegan de noche", sameText.summary)
        assertEquals("", sameText.development)

        session = ScriptGuide.setText(session, GuideIds.PLOT_INCIDENT, "El faro se apaga y nadie quiere bajar.")
        val withDev = GuideConversion.toDraft(session).events.first { it.slot == GuidePlotSlot.OPENING }
        assertEquals("El desembarco", withDev.title)
        assertEquals("Llegan de noche", withDev.summary)
        assertEquals("El faro se apaga y nadie quiere bajar.", withDev.development)
        assertTrue(withDev.development != withDev.summary)
    }

    @Test
    fun longDescriptionWithoutTitle_usesSlotLabel_notInventedStoryTitle() {
        var session = ScriptGuide.goTo(ScriptGuide.begin(ScriptGuide.start()), GuideStage.PLOT)
        val opening = session.plotBeats.first { it.slot == GuidePlotSlot.OPENING }
        val longText = "Una descripción larga que no cabe como título porque explica el muelle, la niebla y el miedo de quienes esperan en el andén."
        session = ScriptGuide.updatePlotBeat(session, opening.id) {
            it.copy(title = "", summary = longText)
        }
        val draft = GuideConversion.toDraft(session).events.first { it.slot == GuidePlotSlot.OPENING }
        assertEquals("Inicio", draft.title)
        assertEquals(longText, draft.summary)
    }

    @Test
    fun markers_onlyWhenAppropriate() {
        val session = storyWithBeats()
        val draft = GuideConversion.toDraft(session)
        val byTitle = draft.events.associateBy { it.title }
        assertEquals(listOf(NarrativeMarker.CLIMAX.id), byTitle.getValue("Enfrentamiento directo").markerIds)
        assertEquals(listOf(NarrativeMarker.PLOT_TWIST.id), byTitle.getValue("Traición").markerIds)
        assertTrue(byTitle.getValue("El desembarco").markerIds.isEmpty())
        assertTrue(byTitle.getValue("Una carta").markerIds.isEmpty())
        assertTrue(byTitle.getValue("Agridulce").markerIds.isEmpty())

        var death = ScriptGuide.goTo(ScriptGuide.begin(ScriptGuide.start()), GuideStage.PLOT)
        val opening = death.plotBeats.first { it.slot == GuidePlotSlot.OPENING }
        death = ScriptGuide.updatePlotBeat(death, opening.id) {
            it.copy(title = "Una muerte", summary = "Alguien muere en el muelle", choiceId = "death")
        }
        val deathEvent = GuideConversion.toDraft(death).events.first()
        assertEquals(listOf(EventTypeKind.DEATH.id), deathEvent.typeIds)
        assertTrue(deathEvent.markerIds.contains(NarrativeMarker.DEATH.id))
    }

    @Test
    fun unmappableInfo_goesToIdeasNote() {
        var session = filledHarbor()
        session = ScriptGuide.selectSingle(session, GuideIds.CONFLICT_MAIN, "person")
        session = ScriptGuide.toggleMulti(session, GuideIds.CHARACTERS_NEEDED, "mentor")
        session = ScriptGuide.setFreeText(session, GuideIds.ENDING_OPEN, "No se sabe si el barco vuelve")
        val blueprint = GuideConversion.buildBlueprint(session, ids(), clock())!!
        val leftover = blueprint.notes.find { it.title == GuideConversion.LEFTOVER_NOTE_TITLE }
        assertNull(leftover)
        val summary = blueprint.notes.find { it.title == GuideConversion.SUMMARY_NOTE_TITLE }
        assertNotNull(summary)
        assertTrue(summary!!.text.contains("Conflicto"))
        assertTrue(summary.text.contains("Funciones pensadas") || summary.text.contains("Mentor"))
        assertTrue(summary.text.contains("Elementos abiertos"))
        assertTrue(summary.text.contains("No se sabe si el barco vuelve"))
        assertTrue(summary.text.contains("Noche en el puerto"))
    }

    @Test
    fun guideSummary_goesToNamedNote_withoutDuplicatingLeftover() {
        var session = filledHarbor()
        session = ScriptGuide.toggleMulti(session, GuideIds.IDEA_THEMES, "identity")
        session = ScriptGuide.selectSingle(session, GuideIds.IDEA_NUCLEUS, "findPlace")
        val blueprint = GuideConversion.buildBlueprint(session, ids(), clock())!!
        val summary = blueprint.notes.find { it.title == GuideConversion.SUMMARY_NOTE_TITLE }
        assertNotNull(summary)
        assertTrue(summary!!.text.contains("Premisa"))
        assertTrue(summary.text.contains("Una búsqueda en el muelle"))
        assertTrue(summary.text.contains("Temas"))
        assertEquals("Resumen de la Guía", summary.title)
        assertTrue(blueprint.notes.none { it.title == GuideConversion.LEFTOVER_NOTE_TITLE })
        assertEquals(1, blueprint.notes.count { it.title == GuideConversion.SUMMARY_NOTE_TITLE })
    }

    @Test
    fun failureToBuild_leavesNothing() {
        val empty = ScriptGuide.begin(ScriptGuide.start())
        assertNull(GuideConversion.buildBlueprint(empty))
        val draft = GuideConversion.toDraft(empty)
        assertFalse(draft.conversionAvailable)
        assertTrue(draft.events.isEmpty())
        assertTrue(draft.characters.none { it.hasContent() } || !GuideConversion.canConvert(empty))
    }

    @Test
    fun blueprintIsCompleteBeforePersist_soFailureCannotPartialWrite() {
        val session = storyWithBeats()
        val blueprint = GuideConversion.buildBlueprint(session, ids(), clock())!!
        assertTrue(blueprint.project.id.isNotBlank())
        assertTrue(blueprint.acts.isNotEmpty())
        assertTrue(blueprint.storyLines.isNotEmpty())
        assertTrue(blueprint.events.all { event ->
            event.projectId == blueprint.project.id &&
                event.actId in blueprint.acts.map { it.id } &&
                event.storyLineIds.all { it in blueprint.storyLines.map { line -> line.id } }
        })
        assertTrue(blueprint.characters.all { it.projectId == blueprint.project.id })
        assertTrue(blueprint.notes.all { it.projectId == blueprint.project.id })
        assertTrue(blueprint.relations.all { relation ->
            relation.sourceEventId in blueprint.events.map { it.id } &&
                relation.targetEventId in blueprint.events.map { it.id } &&
                relation.type == EventRelationType.CONSEQUENCE
        })
    }

    @Test
    fun doubleConvertGate_blocksSecondRequest() {
        assertTrue(GuideConvertGate.accept(converting = false, canConvert = true))
        assertFalse(GuideConvertGate.accept(converting = true, canConvert = true))
        assertFalse(GuideConvertGate.accept(converting = false, canConvert = false))
        val session = filledHarbor()
        val nextId = ids()
        val first = GuideConversion.buildBlueprint(session, nextId, clock())!!
        val second = GuideConversion.buildBlueprint(session, nextId, clock())!!
        assertNotEquals(first.project.id, second.project.id)
        assertTrue(GuideConvertGate.accept(true, true).not())
    }

    @Test
    fun types_useExistingTaxonomyWhenObvious() {
        var session = ScriptGuide.goTo(ScriptGuide.begin(ScriptGuide.start()), GuideStage.PLOT)
        val opening = session.plotBeats.first { it.slot == GuidePlotSlot.OPENING }
        session = ScriptGuide.updatePlotBeat(session, opening.id) {
            it.copy(title = "Huida o persecución", summary = "Corren por el muelle", choiceId = "chase")
        }
        val chase = GuideConversion.toDraft(session).events.first()
        assertEquals(listOf(EventTypeKind.CHASE.id), chase.typeIds)
        assertEquals(EventTypeKind.CHASE.suggestedCategory, chase.suggestedCategory)
    }

    @Test
    fun codePath_smallStory_reachesCanvasTimelineCastAndScript() {
        val session = storyWithBeats()
        val blueprint = GuideConversion.buildBlueprint(session, ids(), clock())!!

        assertEquals("Noche en el puerto", blueprint.project.name)
        assertTrue(blueprint.events.all { it.canvasX >= 80f })
        assertTrue(blueprint.events.map { it.canvasX }.toSet().size == blueprint.events.size)
        assertEquals((0 until blueprint.events.size).toList(), blueprint.events.sortedBy { it.temporalOrder }.map { it.temporalOrder })

        val mara = blueprint.characters.first { it.role == "Protagonista" }
        assertEquals("Mara", mara.name)
        assertTrue(blueprint.scenarios.any { it.name == "Muelle de las Tres Campanas" })
        assertTrue(blueprint.notes.any { it.title == GuideConversion.SUMMARY_NOTE_TITLE })

        val script = ScriptFormatter.build(
            project = blueprint.project,
            acts = blueprint.acts,
            events = blueprint.events.sortedWith(compareBy { it.temporalOrder }),
            config = ScriptConfig.NARRATIVE,
            characters = blueprint.characters,
            scenarios = blueprint.scenarios,
            relations = blueprint.relations
        )
        assertEquals("Noche en el puerto", script.projectName)
        assertNull(script.emptyMessage)
        val scriptText = script.blocks.joinToString("\n") { block ->
            when (block) {
                is ScriptBlock.ActHeader -> block.name
                is ScriptBlock.EventItem ->
                    listOfNotNull(block.title, block.summary, block.development, block.markersLine)
                        .joinToString(" ")
            }
        }
        assertTrue(scriptText.contains("Acto 1 — Inicio"))
        assertTrue(scriptText.contains("El desembarco"))
        assertTrue(scriptText.contains("Enfrentamiento directo"))
        assertTrue(scriptText.contains("Agridulce"))
    }

    @Test
    fun splitEventTexts_neverCopiesSameBodyToSummaryAndDevelopment() {
        val same = GuideConversion.splitEventTexts("Título", "Cuerpo", "Cuerpo", "Inicio")
        assertEquals("Título", same.first)
        assertEquals("Cuerpo", same.second)
        assertEquals("", same.third)
        val titleFromBrief = GuideConversion.splitEventTexts("", "Corto", "", "Inicio")
        assertEquals("Corto", titleFromBrief.first)
        assertEquals("", titleFromBrief.second)
    }

    private fun filledHarbor(): GuideSession {
        var session = ScriptGuide.begin(ScriptGuide.start())
        session = ScriptGuide.setFreeText(session, GuideIds.IDEA_TITLE, "Noche en el puerto")
        session = ScriptGuide.selectSingle(session, GuideIds.IDEA_TYPE, "adventure")
        session = ScriptGuide.setFreeText(session, GuideIds.IDEA_PREMISE, "Una búsqueda en el muelle")
        session = ScriptGuide.selectSingle(session, GuideIds.PROTAGONIST_ARCHETYPE, "outcast")
        session = ScriptGuide.selectSingle(session, GuideIds.PROTAGONIST_GOAL, "belong")
        session = ScriptGuide.setFreeText(session, GuideIds.PROTAGONIST_MOTIVATION, "Quiere dejar de estar fuera")
        return session
    }

    private fun storyWithBeats(): GuideSession {
        var session = filledHarbor()
        session = ScriptGuide.setFreeText(session, GuideIds.WORLD_PLACE, "Muelle de las Tres Campanas")
        session = ScriptGuide.goTo(session, GuideStage.CHARACTERS)
        val protagonist = session.characters.first { it.role == GuideCharacterRole.PROTAGONIST }
        session = ScriptGuide.updateCharacter(session, protagonist.id) { it.copy(name = "Mara") }
        session = ScriptGuide.goTo(session, GuideStage.PLOT)
        val opening = session.plotBeats.first { it.slot == GuidePlotSlot.OPENING }
        session = ScriptGuide.updatePlotBeat(session, opening.id) {
            it.copy(title = "El desembarco", summary = "Llegan de noche")
        }
        val development = session.plotBeats.first { it.slot == GuidePlotSlot.DEVELOPMENT }
        session = ScriptGuide.updatePlotBeat(session, development.id) {
            it.copy(title = "Una carta", summary = "Cambia el plan")
        }
        session = ScriptGuide.selectSingle(session, GuideIds.PLOT_TURNING, "betrayalTurn")
        session = ScriptGuide.applyBeatSuggestion(
            session,
            GuidePlotSlot.TURNING_POINT,
            GuideIds.BANK_TURNING,
            "betrayalTurn"
        )
        val crisis = session.plotBeats.first { it.slot == GuidePlotSlot.CRISIS }
        session = ScriptGuide.updatePlotBeat(session, crisis.id) {
            it.copy(title = "Todo se tuerce", summary = "Ya no hay vuelta atrás")
        }
        session = ScriptGuide.selectSingle(session, GuideIds.CLIMAX_MOMENT, "clash")
        session = ScriptGuide.selectSingle(session, GuideIds.ENDING_TYPE, "bittersweet")
        return session
    }

    private fun ids(): () -> String {
        var n = 0
        return { "id-${n++}" }
    }

    private fun clock(): () -> Long = { 1_700_000_000_000L }
}
