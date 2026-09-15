package com.shadow.storyvault.domain

import com.shadow.storyvault.data.model.Act
import com.shadow.storyvault.data.model.Character
import com.shadow.storyvault.data.model.Event
import com.shadow.storyvault.data.model.Project
import com.shadow.storyvault.data.model.Scenario
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Block4LogicTest {

    @Test
    fun markers_noneRequiredAndSeveralAllowed() {
        assertTrue(NarrativeMarker.fromIds(emptyList()).isEmpty())
        assertNull(NarrativeMarker.formatLine(emptyList()))
        assertNull(NarrativeMarker.formatIcons(emptyList()))
        val two = listOf(NarrativeMarker.KEY_EVENT.id, NarrativeMarker.DEATH.id)
        val line = NarrativeMarker.formatLine(two)
        assertTrue(line!!.contains("⭐"))
        assertTrue(line.contains("💀"))
        assertTrue(line.contains("Evento clave"))
        assertEquals("⭐ 💀", NarrativeMarker.formatIcons(two))
        assertEquals(6, NarrativeMarker.entries.size)
    }

    @Test
    fun markers_unknownIdsAreIgnored() {
        assertTrue(NarrativeMarker.fromIds(listOf("nope", NarrativeMarker.MYSTERY.id)).size == 1)
    }

    @Test
    fun script_markersOffByDefaultAndForceCustom() {
        assertFalse(ScriptConfig.NARRATIVE.showMarkers)
        assertFalse(ScriptConfig.TECHNICAL.showMarkers)
        val on = ScriptConfig.NARRATIVE.withFlag { copy(showMarkers = true) }
        assertEquals(ScriptPreset.CUSTOM, on.preset)
        val back = on.withFlag { copy(showMarkers = false) }
        assertEquals(ScriptPreset.NARRATIVE, back.preset)
    }

    @Test
    fun script_showsMarkersOnlyWhenEnabledAndPresent() {
        val project = Project("p", "Demo", null, 0, 0)
        val act = Act("a1", "p", "Acto I", 0)
        val event = sampleEvent(
            title = "La caída",
            summary = "",
            development = "Texto",
            markerIds = listOf(NarrativeMarker.CLIMAX.id, NarrativeMarker.DEATH.id)
        )
        val hidden = ScriptFormatter.format(project, listOf(act), listOf(event), ScriptConfig.NARRATIVE)
        assertFalse(hidden.contains("Marcadores:"))
        assertFalse(hidden.contains("Clímax"))
        val shown = ScriptFormatter.format(
            project,
            listOf(act),
            listOf(event),
            ScriptConfig.NARRATIVE.copy(showMarkers = true).matchedPreset()
        )
        assertTrue(shown.contains("Marcadores:"))
        assertTrue(shown.contains("Clímax"))
        assertTrue(shown.contains("Muerte"))
        val emptyMarkers = ScriptFormatter.format(
            project,
            listOf(act),
            listOf(sampleEvent("Solo", "", "x")),
            ScriptConfig.NARRATIVE.copy(showMarkers = true).matchedPreset()
        )
        assertFalse(emptyMarkers.contains("Marcadores:"))
    }

    @Test
    fun search_titleSummaryDevelopmentCharacterScenario_withTildes() {
        val events = listOf(
            sampleEvent("El niño", "En la estación", "Marina oye el tañido"),
            sampleEvent("Otro", "Nada", "Sin pista")
        )
        val characters = listOf(sampleCharacter("c1", "Marcos"))
        val scenarios = listOf(sampleScenario("s1", "Casa de Marcos"))
        assertEquals(1, ProjectSearch.query("niño", events, characters, scenarios).events.size)
        assertEquals(1, ProjectSearch.query("nino", events, characters, scenarios).events.size)
        assertEquals(1, ProjectSearch.query("estación", events, characters, scenarios).events.size)
        assertEquals(1, ProjectSearch.query("tañido", events, characters, scenarios).events.size)
        assertEquals("Marcos", ProjectSearch.query("marcos", events, characters, scenarios).characters.single().name)
        assertEquals("Casa de Marcos", ProjectSearch.query("casa", events, characters, scenarios).scenarios.single().name)
        assertTrue(ProjectSearch.query("   ", events, characters, scenarios).isEmpty)
        assertTrue(ProjectSearch.query("xyz", events, characters, scenarios).isEmpty)
    }

    @Test
    fun filters_andLogicAndClearRestoresAll() {
        val romance = sampleEvent(
            id = "r",
            title = "Romance",
            storyLineIds = listOf("sl-romance"),
            characterIds = listOf("ana"),
            scenarioId = "casa",
            typeId = EventTypeKind.ROMANCE.id
        )
        val other = sampleEvent(
            id = "o",
            title = "Otro",
            storyLineIds = listOf("sl-main"),
            characterIds = listOf("pedro"),
            scenarioId = "bosque",
            typeId = EventTypeKind.FIGHT.id
        )
        val pending = sampleEvent(id = "p", title = "Suelto", storyLineIds = emptyList())
        val all = listOf(romance, other, pending)
        val andFilter = ProjectFilters(
            storyLineIds = setOf("sl-romance"),
            characterId = "ana",
            scenarioId = "casa"
        )
        assertEquals(listOf(romance), andFilter.apply(all))
        assertEquals(listOf(pending), ProjectFilters(unassigned = true).apply(all))
        assertEquals(listOf(romance), ProjectFilters(eventTypeId = EventTypeKind.ROMANCE.id).apply(all))
        assertEquals(all, ProjectFilters.NONE.apply(all))
        assertFalse(ProjectFilters.NONE.isActive)
        assertTrue(andFilter.isActive)
    }

    @Test
    fun canvas_progressiveBandsRevealThenHideSecondary() {
        assertEquals(CanvasZoomBand.VERY_FAR, CanvasProgressiveInfo.band(0.40f))
        assertEquals(CanvasZoomBand.FAR, CanvasProgressiveInfo.band(0.70f))
        assertEquals(CanvasZoomBand.MEDIUM, CanvasProgressiveInfo.band(1.0f))
        assertEquals(CanvasZoomBand.VERY_CLOSE, CanvasProgressiveInfo.band(1.8f))
        val far = CanvasProgressiveInfo.content(0.40f, 3, true)
        assertFalse(far.showTitle)
        assertTrue(far.showCategory)
        assertFalse(far.showMarkers)
        val close = CanvasProgressiveInfo.content(2.0f, 3, true)
        assertTrue(close.showTitle && close.showType && close.showSummary && close.showMarkers)
        val mediumCrowded = CanvasProgressiveInfo.content(1.0f, 5, true)
        assertTrue(mediumCrowded.showCharacters)
        assertFalse(mediumCrowded.showScenario)
        val mediumLight = CanvasProgressiveInfo.content(1.0f, 2, true)
        assertTrue(mediumLight.showScenario)
    }

    @Test
    fun canvas_charactersEllipsisAndEmptySummaryScenario() {
        assertNull(CanvasProgressiveInfo.charactersLine(emptyList()))
        assertEquals("👤 Marcos · Ana · Pedro +2", CanvasProgressiveInfo.charactersLine(listOf("Marcos", "Ana", "Pedro", "Luis", "Nila")))
        assertEquals("👤 Marcos · Ana", CanvasProgressiveInfo.charactersLine(listOf("Marcos", "Ana")))
        assertNull(CanvasProgressiveInfo.scenarioLine(null))
        assertNull(CanvasProgressiveInfo.scenarioLine("  "))
        assertEquals("📍 Casa de Marcos", CanvasProgressiveInfo.scenarioLine("Casa de Marcos"))
    }

    @Test
    fun duplicate_insertsImmediatelyAfterWithoutMovingOthersUnexpectedly() {
        val ids = listOf("A", "B", "C", "D")
        assertEquals(listOf("A", "B", "C", "C-copy", "D"), TemporalOrder.insertAfter(ids, "C", "C-copy"))
        assertEquals(listOf("A", "B", "C", "D", "E"), TemporalOrder.insertAfter(ids, "D", "E"))
        assertEquals(listOf("A", "B", "C", "D", "X"), TemporalOrder.insertAfter(ids, "missing", "X"))
        val original = sampleEvent(id = "orig", title = "Origen", canvasX = 40f, canvasY = 80f, temporalOrder = 2)
        val copy = original.copy(id = "dup", canvasX = 120f, canvasY = 80f, temporalOrder = 3)
        assertEquals(original.title, copy.title)
        assertNotEquals(original.id, copy.id)
        assertNotEquals(original.canvasX, copy.canvasX)
        assertEquals(original.markerIds, copy.markerIds)
    }

    @Test
    fun duplicate_canvasPlacementDoesNotStackOnOriginal() {
        val w = 176f
        val h = 118f
        val occupied = listOf(CanvasPlacement.Rect(80f, 90f, w, h))
        val free = CanvasPlacement.findFree(80f + w * 0.45f, 90f, w, h, occupied)
        assertFalse(CanvasPlacement.isStacked(free.first, free.second, w, h, occupied))
        assertFalse(free.first == 80f && free.second == 90f)
    }

    @Test
    fun textMatch_foldsTildesAndN() {
        assertTrue(TextMatch.contains("La estación", "estacion"))
        assertTrue(TextMatch.contains("niño", "nino"))
        assertTrue(TextMatch.contains("NIÑO", "Niño"))
        assertFalse(TextMatch.contains("Marina", "Marcos"))
    }

    private fun sampleEvent(
        title: String,
        summary: String = "",
        development: String = "",
        id: String = "e1",
        storyLineIds: List<String> = listOf("s1"),
        characterIds: List<String> = emptyList(),
        scenarioId: String? = null,
        typeId: String = EventTypeKind.INTRODUCTION.id,
        markerIds: List<String> = emptyList(),
        canvasX: Float = 0f,
        canvasY: Float = 0f,
        temporalOrder: Int = 0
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
        canvasX = canvasX,
        canvasY = canvasY,
        temporalOrder = temporalOrder,
        durationType = DurationKind.INSTANT,
        durationStart = null,
        durationEnd = null,
        createdAt = 0,
        updatedAt = 0,
        scenarioId = scenarioId,
        markerIds = markerIds
    )

    private fun sampleCharacter(id: String, name: String) = Character(
        id = id, projectId = "p", name = name, imagePath = null,
        age = null, role = null, description = "", personality = "",
        goal = "", motivation = "", fear = "", arc = "", notes = ""
    )

    private fun sampleScenario(id: String, name: String) = Scenario(
        id = id, projectId = "p", name = name, description = "", imagePath = null, createdAt = 0, updatedAt = 0
    )
}
