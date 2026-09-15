package com.shadow.storyvault.domain.guide

import com.shadow.storyvault.data.model.Act
import com.shadow.storyvault.data.model.Character
import com.shadow.storyvault.data.model.Event
import com.shadow.storyvault.data.model.Project
import com.shadow.storyvault.domain.DurationKind
import com.shadow.storyvault.domain.EventCategory
import com.shadow.storyvault.domain.EventTypeKind
import com.shadow.storyvault.domain.Importance
import com.shadow.storyvault.domain.NarrativeMarker
import com.shadow.storyvault.domain.ScriptBlock
import com.shadow.storyvault.domain.ScriptConfig
import com.shadow.storyvault.domain.ScriptFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Block11LogicTest {

    @Test
    fun advancingAndGoingBack_keepsSelections() {
        var session = ScriptGuide.begin(ScriptGuide.start())
        session = ScriptGuide.toggleMulti(session, GuideIds.IDEA_TYPE, "adventure")
        session = ScriptGuide.toggleMulti(session, GuideIds.IDEA_TYPE, "mystery")
        session = ScriptGuide.selectSingle(session, GuideIds.IDEA_NUCLEUS, "findPlace")
        session = ScriptGuide.setFreeText(session, GuideIds.IDEA_PREMISE, "Una búsqueda")
        session = ScriptGuide.goNext(session)
        assertEquals(GuideIds.IDEA_NUCLEUS, session.currentStepId)
        assertEquals(GuideStage.IDEA, session.current)
        assertEquals(setOf("adventure", "mystery"), ScriptGuide.answerOf(session, GuideIds.IDEA_TYPE).selectedIds)
        session = ScriptGuide.selectSingle(session, GuideIds.PROTAGONIST_ARCHETYPE, "outcast")
        session = ScriptGuide.goBack(session)
        assertEquals(GuideIds.IDEA_TYPE, session.currentStepId)
        assertEquals(GuideStage.IDEA, session.current)
        assertEquals(setOf("adventure", "mystery"), ScriptGuide.answerOf(session, GuideIds.IDEA_TYPE).selectedIds)
        assertEquals("Encontrar el propio lugar", ScriptGuide.resolvedChoiceLabel(session, GuideIds.IDEA_NUCLEUS))
        assertEquals("El marginado", ScriptGuide.resolvedChoiceLabel(session, GuideIds.PROTAGONIST_ARCHETYPE))
        session = ScriptGuide.goNext(session)
        assertEquals("El marginado", ScriptGuide.resolvedChoiceLabel(session, GuideIds.PROTAGONIST_ARCHETYPE))
    }

    @Test
    fun singleAndMultiHints_matchFieldTypes_withoutChangingLogic() {
        assertEquals("Elige una opción", GuideContent.field(GuideIds.IDEA_NUCLEUS)?.selectionModeHint)
        assertEquals("Puedes elegir varias", GuideContent.field(GuideIds.IDEA_TYPE)?.selectionModeHint)
        assertEquals("Puedes elegir varias", GuideContent.field(GuideIds.CHARACTERS_NEEDED)?.selectionModeHint)
        assertEquals("Elige una opción", GuideContent.field(GuideIds.PROTAGONIST_GOAL)?.selectionModeHint)
        assertNull(GuideContent.field(GuideIds.IDEA_PREMISE)?.selectionModeHint)

        var session = ScriptGuide.begin(ScriptGuide.start())
        session = ScriptGuide.selectSingle(session, GuideIds.IDEA_NUCLEUS, "findPlace")
        session = ScriptGuide.selectSingle(session, GuideIds.IDEA_NUCLEUS, "hiddenTruth")
        assertEquals(setOf("hiddenTruth"), ScriptGuide.answerOf(session, GuideIds.IDEA_NUCLEUS).selectedIds)
        session = ScriptGuide.toggleMulti(session, GuideIds.IDEA_TYPE, "adventure")
        session = ScriptGuide.toggleMulti(session, GuideIds.IDEA_TYPE, "mystery")
        assertEquals(setOf("adventure", "mystery"), ScriptGuide.answerOf(session, GuideIds.IDEA_TYPE).selectedIds)
    }

    @Test
    fun characterFunctions_coverMissingRoles_withoutDuplicates() {
        val needed = GuideContent.bank(GuideIds.BANK_NEEDED)
        val titles = needed.map { it.title }
        val required = listOf(
            "Protagonista", "Co-protagonista", "Rival", "Antagonista", "Mentor",
            "Mejor amigo", "Aliado", "Interés romántico", "Confidente", "Cómico",
            "Guía", "Protector", "Protegido", "Figura parental", "Hermano/a",
            "Traidor", "Informante", "Misterioso", "Víctima", "Objetivo",
            "Personaje de redención", "Espejo", "Contraste", "Secundario recurrente"
        )
        required.forEach { title ->
            assertTrue("Falta $title en functions", titles.contains(title))
        }
        assertTrue(titles.any { it.contains("cambiar", ignoreCase = true) })
        assertEquals(titles.size, titles.toSet().size)
        assertEquals(needed.map { it.id }.size, needed.map { it.id }.toSet().size)
        assertTrue(needed.any { it.custom.not() })
        val functions = GuideContent.bank(GuideIds.BANK_FUNCTION)
        assertEquals(1, functions.count { it.title == "Protagonista" })
        assertEquals(1, functions.count { it.title == "Aliado" })
        assertTrue(functions.any { it.id == "protagonistFn" })
        assertTrue(functions.any { it.id == "bestFriend" })
    }

    @Test
    fun conversionNames_keepExplicit_useRoleWhenUnnamed_andNumberDuplicates() {
        val named = GuideCharacterDraft(
            id = "n1",
            role = GuideCharacterRole.ALLY,
            name = "Nilo",
            functionLabel = "Mentor"
        )
        val rival = GuideCharacterDraft(
            id = "r1",
            role = GuideCharacterRole.OTHER,
            functionLabel = "Rival"
        )
        val allyA = GuideCharacterDraft(id = "a1", role = GuideCharacterRole.ALLY)
        val allyB = GuideCharacterDraft(id = "a2", role = GuideCharacterRole.ALLY)
        val allyC = GuideCharacterDraft(id = "a3", role = GuideCharacterRole.ALLY)
        val names = GuideConversion.assignConversionNames(listOf(named, rival, allyA, allyB, allyC))
        assertEquals("Nilo", names["n1"])
        assertEquals("Rival", names["r1"])
        assertEquals("Aliado", names["a1"])
        assertEquals("Aliado 2", names["a2"])
        assertEquals("Aliado 3", names["a3"])
        assertFalse(names.values.any { it.equals("Sin nombre", ignoreCase = true) || it.isBlank() })
    }

    @Test
    fun unnamedCharacters_becomeRoleNames_inBlueprint() {
        var session = ScriptGuide.begin(ScriptGuide.start())
        session = ScriptGuide.setFreeText(session, GuideIds.IDEA_TITLE, "Puerto")
        session = ScriptGuide.selectSingle(session, GuideIds.PROTAGONIST_ARCHETYPE, "outcast")
        session = ScriptGuide.goTo(session, GuideStage.CHARACTERS)
        session = ScriptGuide.addCharacter(session, GuideCharacterRole.ALLY)
        session = ScriptGuide.addCharacter(session, GuideCharacterRole.ALLY)
        val allies = session.characters.filter { it.role == GuideCharacterRole.ALLY }
        session = ScriptGuide.updateCharacter(session, allies[0].id) {
            it.copy(functionLabel = "Confidente", description = "Oye lo que no se dice")
        }
        session = ScriptGuide.updateCharacter(session, allies[1].id) {
            it.copy(functionLabel = "Confidente", description = "Otro oído")
        }
        val blueprint = GuideConversion.buildBlueprint(session, ids(), clock())!!
        val names = blueprint.characters.map { it.name }
        assertTrue(names.contains("Protagonista"))
        assertTrue(names.contains("Confidente"))
        assertTrue(names.contains("Confidente 2"))
        assertFalse(names.any { it.equals("Sin nombre", ignoreCase = true) || it.isBlank() })
        val namedKeep = session.characters.first { it.role == GuideCharacterRole.PROTAGONIST }
        session = ScriptGuide.updateCharacter(session, namedKeep.id) { it.copy(name = "Mara") }
        val withName = GuideConversion.buildBlueprint(session, ids(), clock())!!
        assertEquals("Mara", withName.characters.first { it.role == "Protagonista" }.name)
    }

    @Test
    fun scriptCharacters_hiddenWhenOff_visibleAtEndWhenOn() {
        val project = Project("p", "Demo", null, 0, 0)
        val act = Act("a1", "p", "Acto I", 0)
        val event = Event(
            id = "e1",
            projectId = "p",
            title = "La carta",
            summary = "RESUMEN_MARCA",
            developmentText = "DESARROLLO_MARCA",
            eventTypeIds = listOf(EventTypeKind.REVELATION.id),
            category = EventCategory.NARRATIVE,
            importance = Importance.MEDIUM,
            actId = "a1",
            storyLineIds = listOf("s1"),
            characterIds = listOf("c1"),
            canvasX = 0f,
            canvasY = 0f,
            temporalOrder = 0,
            durationType = DurationKind.INSTANT,
            durationStart = null,
            durationEnd = null,
            createdAt = 0,
            updatedAt = 0,
            markerIds = listOf(NarrativeMarker.CLIMAX.id)
        )
        val character = Character(
            id = "c1", projectId = "p", name = "Marcos", imagePath = null,
            age = null, role = null, description = "", personality = "",
            goal = "", motivation = "", fear = "", arc = "", notes = ""
        )
        val hidden = ScriptFormatter.format(
            project, listOf(act), listOf(event), ScriptConfig.NARRATIVE, listOf(character)
        )
        assertFalse(hidden.contains("Personajes:"))

        val shownConfig = ScriptConfig(
            showActs = true,
            showTitles = true,
            showDevelopment = true,
            showSummary = true,
            showCategory = true,
            showEventType = true,
            showCharacters = true,
            showMarkers = true
        )
        val shown = ScriptFormatter.format(
            project, listOf(act), listOf(event), shownConfig, listOf(character)
        )
        assertTrue(shown.contains("Personajes: Marcos"))
        val charactersAt = shown.indexOf("Personajes: Marcos")
        assertTrue(charactersAt > shown.indexOf("RESUMEN_MARCA"))
        assertTrue(charactersAt > shown.indexOf("DESARROLLO_MARCA"))
        assertTrue(charactersAt > shown.indexOf("Marcadores:"))

        val item = ScriptFormatter.build(
            project, listOf(act), listOf(event), shownConfig, listOf(character)
        ).blocks.filterIsInstance<ScriptBlock.EventItem>().single()
        assertEquals("Personajes: Marcos", item.charactersLine)
        assertNotNull(item.summary)
        assertNotNull(item.development)
        assertNotNull(item.markersLine)
    }

    @Test
    fun conversion_createsSingleGuideSummaryNote_fromExistingSelections() {
        var session = ScriptGuide.begin(ScriptGuide.start())
        session = ScriptGuide.setFreeText(session, GuideIds.IDEA_TITLE, "Noche en el puerto")
        session = ScriptGuide.toggleMulti(session, GuideIds.IDEA_TYPE, "adventure")
        session = ScriptGuide.selectSingle(session, GuideIds.IDEA_NUCLEUS, "findPlace")
        session = ScriptGuide.toggleMulti(session, GuideIds.IDEA_THEMES, "identity")
        session = ScriptGuide.setFreeText(session, GuideIds.IDEA_PREMISE, "Una búsqueda en el muelle")
        session = ScriptGuide.selectSingle(session, GuideIds.PROTAGONIST_ARCHETYPE, "outcast")
        session = ScriptGuide.selectSingle(session, GuideIds.WORLD_TYPE, "contemporary")
        session = ScriptGuide.setFreeText(session, GuideIds.WORLD_PLACE, "El muelle")
        val blueprint = GuideConversion.buildBlueprint(session, ids(), clock())!!
        val notes = blueprint.notes
        assertEquals(1, notes.size)
        val note = notes.single()
        assertEquals("Resumen de la Guía", note.title)
        assertEquals(blueprint.project.id, note.projectId)
        assertEquals(ScriptGuide.summaryText(ScriptGuide.prepareStage(session.copy(current = GuideStage.SUMMARY))), note.text)
        assertTrue(note.text.contains("Noche en el puerto"))
        assertTrue(note.text.contains("Aventura"))
        assertTrue(note.text.contains("Una búsqueda en el muelle"))
        assertTrue(note.text.contains("El marginado"))
        assertTrue(note.text.contains("Identidad"))
        assertTrue(note.text.contains("El muelle"))
        assertFalse(note.text.contains("historia generada", ignoreCase = true))
        assertFalse(note.text.contains("texto inventado", ignoreCase = true))
        assertTrue(notes.none { it.title == GuideConversion.LEFTOVER_NOTE_TITLE })
    }

    private fun ids(): () -> String {
        var n = 0
        return { "id-${n++}" }
    }

    private fun clock(): () -> Long = { 1_700_000_000_000L }
}
