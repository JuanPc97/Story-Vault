package com.shadow.storyvault.domain

import com.shadow.storyvault.data.model.Act
import com.shadow.storyvault.data.model.Character
import com.shadow.storyvault.data.model.Event
import com.shadow.storyvault.data.model.EventRelation
import com.shadow.storyvault.data.model.Project
import com.shadow.storyvault.data.model.Scenario
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.charset.StandardCharsets

class Block3LogicTest {

    @Test
    fun relation_forbidsSelfLinkAndMissingEvents() {
        val known = setOf("A", "B")
        assertFalse(EventRelations.canLink("A", "A", known))
        assertFalse(EventRelations.canLink("A", "C", known))
        assertFalse(EventRelations.canLink("C", "B", known))
        assertTrue(EventRelations.canLink("A", "B", known))
    }

    @Test
    fun relation_deletingEventDropsOrphansNotEvents() {
        val rel = EventRelation("r1", "p", "A", "B", EventRelationType.CAUSE, null, 0)
        val leftover = EventRelations.withoutEvent(listOf(rel), "A")
        assertTrue(leftover.isEmpty())
        assertEquals("A", rel.sourceEventId)
        assertEquals("B", rel.targetEventId)
    }

    @Test
    fun presets_narrativeVsTechnical() {
        val narrative = ScriptConfig.fromPreset(ScriptPreset.NARRATIVE)
        val technical = ScriptConfig.fromPreset(ScriptPreset.TECHNICAL)
        assertTrue(narrative.showActs && narrative.showTitles && narrative.showDevelopment)
        assertFalse(narrative.showSummary)
        assertFalse(narrative.showCharacters)
        assertFalse(narrative.showScenario)
        assertFalse(narrative.showRelations)
        assertEquals(ScriptPreset.NARRATIVE, narrative.preset)

        assertTrue(technical.showSummary)
        assertTrue(technical.showEventType)
        assertTrue(technical.showCategory)
        assertTrue(technical.showCharacters)
        assertTrue(technical.showScenario)
        assertFalse(technical.showRelations)
        assertEquals(ScriptPreset.TECHNICAL, technical.preset)
    }

    @Test
    fun presets_checkboxSwitchesToCustomThenMatchesBack() {
        val custom = ScriptConfig.NARRATIVE.withFlag { copy(showSummary = true) }
        assertEquals(ScriptPreset.CUSTOM, custom.preset)
        val back = custom.withFlag { copy(showSummary = false) }
        assertEquals(ScriptPreset.NARRATIVE, back.preset)
        val technicalLike = ScriptConfig.fromPreset(ScriptPreset.TECHNICAL)
            .withFlag { copy(showRelations = false) }
        assertEquals(ScriptPreset.TECHNICAL, technicalLike.preset)
    }

    @Test
    fun perProject_configsDoNotShareState() {
        val projectA = ScriptConfig.NARRATIVE
        val projectB = ScriptConfig.TECHNICAL
        assertFalse(projectA.sameFlagsAs(projectB))
        assertTrue(projectA.showDevelopment)
        assertTrue(projectB.showCharacters)
        assertFalse(projectA.showCharacters)
    }

    @Test
    fun script_pendingEventsAppearUnderSinLinea() {
        val project = Project("p", "Demo", null, 0, 0)
        val act = Act("a1", "p", "Acto I", 0)
        val pending = sampleEvent(
            id = "e-pending",
            title = "Idea suelta",
            summary = "No debe desaparecer",
            development = "Sigue en el guion.",
            storyLineIds = emptyList()
        )
        val assigned = sampleEvent(
            id = "e-assigned",
            title = "En la línea",
            summary = "",
            development = "Texto asignado."
        )
        val text = ScriptFormatter.format(
            project,
            listOf(act),
            listOf(pending, assigned),
            ScriptConfig.NARRATIVE
        )
        assertTrue(text.contains("SIN LÍNEA — PENDIENTES"))
        assertTrue(text.contains("Idea suelta"))
        assertTrue(text.contains("En la línea"))
        assertTrue(text.indexOf("En la línea") < text.indexOf("Idea suelta"))
    }

    @Test
    fun script_technicalShowsCharactersScenarioTypeNotRelations() {
        val project = Project("p", "La estación", null, 0, 0)
        val act = Act("a1", "p", "Acto I", 0)
        val event = sampleEvent(
            title = "Marcos descubre la carta",
            summary = "Resumen original.",
            development = "Desarrollo original con ñ y tildes: estación.",
            characterIds = listOf("c1"),
            scenarioId = "s1",
            typeId = EventTypeKind.REVELATION.id
        )
        val character = Character(
            id = "c1", projectId = "p", name = "Marcos", imagePath = null,
            age = null, role = null, description = "", personality = "",
            goal = "", motivation = "", fear = "", arc = "", notes = ""
        )
        val scenario = Scenario(
            id = "s1", projectId = "p", name = "Casa de Marcos",
            description = "El salón.", imagePath = null, createdAt = 0, updatedAt = 0
        )
        val relation = EventRelation(
            id = "r1", projectId = "p", sourceEventId = "other",
            targetEventId = event.id, type = EventRelationType.CONSEQUENCE,
            label = null, createdAt = 0
        )
        val other = sampleEvent(id = "other", title = "La pista", summary = "", development = "x")
        val technical = ScriptFormatter.format(
            project,
            listOf(act),
            listOf(event, other),
            ScriptConfig.TECHNICAL,
            listOf(character),
            listOf(scenario),
            listOf(relation)
        )
        assertTrue(technical.contains("Marcos descubre la carta"))
        assertTrue(technical.contains("Personajes: Marcos"))
        assertTrue(technical.contains("Escenario: Casa de Marcos"))
        assertTrue(technical.contains("Resumen original."))
        assertTrue(technical.contains("Revelación"))
        assertFalse(technical.contains("Relación:"))
        assertFalse(technical.contains("texto inventado"))

        val narrative = ScriptFormatter.format(
            project,
            listOf(act),
            listOf(event, other),
            ScriptConfig.NARRATIVE,
            listOf(character),
            listOf(scenario),
            listOf(relation)
        )
        assertTrue(narrative.contains("Desarrollo original"))
        assertFalse(narrative.contains("Resumen original."))
        assertFalse(narrative.contains("Personajes:"))
        assertFalse(narrative.contains("Escenario:"))
        assertFalse(narrative.contains("Revelación"))
    }

    @Test
    fun script_customRelationsUseExistingTitlesOnly() {
        val project = Project("p", "Demo", null, 0, 0)
        val act = Act("a1", "p", "Acto I", 0)
        val cause = sampleEvent(id = "a", title = "Marcos descubre la carta", summary = "", development = "A")
        val effect = sampleEvent(id = "b", title = "La huida", summary = "", development = "B")
        val relation = EventRelation(
            id = "r", projectId = "p", sourceEventId = "a", targetEventId = "b",
            type = EventRelationType.CONSEQUENCE, label = null, createdAt = 0
        )
        val config = ScriptConfig.NARRATIVE.copy(showRelations = true).matchedPreset()
        val text = ScriptFormatter.format(
            project, listOf(act), listOf(cause, effect), config,
            relations = listOf(relation)
        )
        assertTrue(text.contains("""Relación: Consecuencia de "Marcos descubre la carta""""))
        assertTrue(text.contains("""Relación: Consecuencia hacia "La huida""""))
    }

    @Test
    fun txt_utf8PreservesTildesAndN() {
        val project = Project("p", "La estación de las tres campanas", null, 0, 0)
        val act = Act("a1", "p", "Acto I", 0)
        val event = sampleEvent(
            title = "El niño y el año",
            summary = "Ñandú en la estación.",
            development = "Marina oye el tañido."
        )
        val text = ScriptFormatter.format(
            project, listOf(act), listOf(event), ScriptConfig.TECHNICAL
        )
        val restored = String(text.toByteArray(StandardCharsets.UTF_8), StandardCharsets.UTF_8)
        assertTrue(restored.contains("estación"))
        assertTrue(restored.contains("ñ"))
        assertTrue(restored.contains("tañido"))
        assertTrue(restored.contains("Ñandú"))
        assertEquals(text, restored)
        assertFalse(restored.contains("Inventado por la app"))
    }

    @Test
    fun export_fileNameSanitizesAndKeepsSpanish() {
        assertEquals(
            "La_estación_de_las_tres_campanas.txt",
            ScriptFileNames.txt("La estación de las tres campanas")
        )
        assertEquals(
            "Año_nuevo.txt",
            ScriptFileNames.txt("Año nuevo")
        )
        assertEquals("guion.txt", ScriptFileNames.txt("   "))
        assertFalse(ScriptFileNames.txt("A:B/C").contains(":"))
        assertFalse(ScriptFileNames.txt("A:B/C").contains("/"))
    }

    @Test
    fun script_doesNotInventWhenFieldsEmpty() {
        val project = Project("p", "Demo", null, 0, 0)
        val act = Act("a1", "p", "Acto I", 0)
        val event = sampleEvent(title = "Solo título", summary = "", development = "")
        val text = ScriptFormatter.format(project, listOf(act), listOf(event), ScriptConfig.TECHNICAL)
        assertTrue(text.contains("Solo título"))
        assertFalse(text.contains("Personajes:"))
        assertFalse(text.contains("Escenario:"))
        assertFalse(text.contains("Relación:"))
    }

    private fun sampleEvent(
        title: String,
        summary: String,
        development: String,
        id: String = "e1",
        storyLineIds: List<String> = listOf("s1"),
        characterIds: List<String> = emptyList(),
        scenarioId: String? = null,
        typeId: String = EventTypeKind.INTRODUCTION.id
    ) = Event(
        id = id,
        projectId = "p",
        title = title,
        summary = summary,
        developmentText = development,
        eventTypeIds = listOf(typeId),
        category = EventCategory.NARRATIVE,
        importance = Importance.MEDIUM,
        actId = "a1",
        storyLineIds = storyLineIds,
        characterIds = characterIds,
        canvasX = 0f,
        canvasY = 0f,
        temporalOrder = if (id == "e-pending") 1 else 0,
        durationType = DurationKind.INSTANT,
        durationStart = null,
        durationEnd = null,
        createdAt = 0,
        updatedAt = 0,
        scenarioId = scenarioId
    )
}
