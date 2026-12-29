package com.shadow.storyvault.domain.guide

import com.shadow.storyvault.data.model.Event
import com.shadow.storyvault.data.model.Project
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LaboratoryTemplateTest {

    @Test
    fun initialTemplate_hasThreeActsAndNineEvents() {
        val story = LaboratoryTemplate.initial()
        assertEquals(9, story.events.size)
        assertEquals(3, story.eventsInAct(0).size)
        assertEquals(3, story.eventsInAct(1).size)
        assertEquals(3, story.eventsInAct(2).size)
        assertEquals(LaboratoryTemplate.expectedTitles, story.events.map { it.title })
        assertEquals(
            listOf(
                LaboratoryActs.BEGINNING,
                LaboratoryActs.BEGINNING,
                LaboratoryActs.BEGINNING,
                LaboratoryActs.MIDDLE,
                LaboratoryActs.MIDDLE,
                LaboratoryActs.MIDDLE,
                LaboratoryActs.ENDING,
                LaboratoryActs.ENDING,
                LaboratoryActs.ENDING
            ),
            story.events.map { it.actIndex }
        )
    }

    @Test
    fun initialNarrativeContent_isEmpty() {
        val story = LaboratoryTemplate.initial()
        assertTrue(story.events.all { it.content.isEmpty() })
        assertTrue(story.events.all { !it.hasContent })
        assertTrue(story.events.all { it.help.isNotBlank() })
    }

    @Test
    fun editingTitle_keepsTheRestOfTheStructure() {
        val story = LaboratoryTemplate.initial()
        val next = LaboratoryStoryOps.setEventTitle(story, "lab-t1", "Mi presentación")
        assertEquals(9, next.events.size)
        assertEquals("Mi presentación", next.event("lab-t1")?.title)
        assertEquals(story.event("lab-t2")?.title, next.event("lab-t2")?.title)
        assertEquals(story.event("lab-t1")?.content, next.event("lab-t1")?.content)
        assertEquals(story.event("lab-t1")?.actIndex, next.event("lab-t1")?.actIndex)
        assertEquals(story.events.map { it.id }, next.events.map { it.id })
    }

    @Test
    fun editingContent_survivesReopen() {
        val edited = LaboratoryStoryOps.setEventContent(
            LaboratoryTemplate.initial(),
            "lab-t4",
            "Un muro bloquea el camino."
        )
        val reopened = LaboratoryCodec.loadOrTemplate(LaboratoryCodec.encode(edited))
        assertEquals("Un muro bloquea el camino.", reopened.event("lab-t4")?.content)
        assertEquals(edited, reopened)
    }

    @Test
    fun addingEvent_appendsToChosenAct() {
        val story = LaboratoryStoryOps.addEvent(LaboratoryTemplate.initial(), 1, "lab-new")
        assertEquals(10, story.events.size)
        val middle = story.eventsInAct(1)
        assertEquals(4, middle.size)
        assertEquals("lab-new", middle.last().id)
        assertEquals(LaboratoryTemplate.NEW_EVENT_TITLE, middle.last().title)
        assertEquals("", middle.last().content)
        assertEquals("", middle.last().help)
    }

    @Test
    fun removingEvent_reindexesTheAct() {
        val story = LaboratoryStoryOps.removeEvent(LaboratoryTemplate.initial(), "lab-t2")
        val beginning = story.eventsInAct(0)
        assertEquals(2, beginning.size)
        assertEquals(listOf(0, 1), beginning.map { it.order })
        assertEquals(listOf("lab-t1", "lab-t3"), beginning.map { it.id })
        assertEquals(8, story.events.size)
    }

    @Test
    fun reorderingEvents_isPreserved() {
        val moved = LaboratoryStoryOps.moveDown(LaboratoryTemplate.initial(), "lab-t4")
        assertEquals(listOf("lab-t5", "lab-t4", "lab-t6"), moved.eventsInAct(1).map { it.id })
        val reopened = LaboratoryCodec.loadOrTemplate(LaboratoryCodec.encode(moved))
        assertEquals(listOf("lab-t5", "lab-t4", "lab-t6"), reopened.eventsInAct(1).map { it.id })
    }

    @Test
    fun movingEventToAnotherAct_keepsContent() {
        val written = LaboratoryStoryOps.setEventContent(
            LaboratoryTemplate.initial(),
            "lab-t3",
            "Quiere recuperar el mapa."
        )
        val moved = LaboratoryStoryOps.moveToAct(written, "lab-t3", LaboratoryActs.MIDDLE)
        assertEquals(2, moved.eventsInAct(0).size)
        assertEquals(4, moved.eventsInAct(1).size)
        assertEquals(LaboratoryActs.MIDDLE, moved.event("lab-t3")?.actIndex)
        assertEquals("Quiere recuperar el mapa.", moved.event("lab-t3")?.content)
        assertEquals("Primer objetivo", moved.event("lab-t3")?.title)
        assertEquals("lab-t3", moved.eventsInAct(1).last().id)
    }

    @Test
    fun userCanRemoveEveryEvent() {
        var story = LaboratoryTemplate.initial()
        LaboratoryTemplate.initial().events.forEach { event ->
            story = LaboratoryStoryOps.removeEvent(story, event.id)
        }
        assertTrue(story.events.isEmpty())
        assertTrue(story.eventsInAct(0).isEmpty())
        assertTrue(story.eventsInAct(1).isEmpty())
        assertTrue(story.eventsInAct(2).isEmpty())
    }

    @Test
    fun conversion_allowsEmptyEvents() {
        val empty = LaboratoryStory(title = "Borrador", events = emptyList())
        val blueprint = LaboratoryConversion.blueprint(empty, newId = incrementalIds(), now = { 1L })
        assertEquals(3, blueprint.acts.size)
        assertTrue(blueprint.events.isEmpty())
        assertEquals("Borrador", blueprint.project.name)
        assertEquals(LaboratoryActs.names, blueprint.acts.map { it.name })
    }

    @Test
    fun conversion_keepsTitlesContentsOrderAndActs() {
        val story = preparedStory()
        val blueprint = LaboratoryConversion.blueprint(story, newId = incrementalIds(), now = { 10L })
        val events = blueprint.events
        assertEquals(story.events.size, events.size)
        assertEquals(story.events.map { it.title }, events.map { it.title })
        assertEquals(story.events.map { it.content }, events.map { it.summary })
        assertEquals(listOf(0, 1, 2, 3, 4), events.map { it.temporalOrder })
        val actsById = blueprint.acts.associateBy { it.id }
        assertEquals(
            listOf(0, 0, 1, 1, 2),
            events.map { actsById.getValue(it.actId!!).order }
        )
        assertTrue(events.all { it.developmentText.isEmpty() })
    }

    @Test
    fun conversion_doesNotInventNarrativeEvents() {
        val story = LaboratoryStoryOps.setEventContent(
            LaboratoryTemplate.initial(),
            "lab-t1",
            "Solo el primero tiene texto."
        )
        val blueprint = LaboratoryConversion.blueprint(story, newId = incrementalIds(), now = { 1L })
        assertEquals(9, blueprint.events.size)
        assertEquals(1, blueprint.events.count { it.summary.isNotBlank() })
        assertTrue(blueprint.notes.isEmpty())
        assertTrue(blueprint.relations.isEmpty())
        assertTrue(blueprint.characters.isEmpty())
        assertFalse(blueprint.events.any { it.summary.contains("clímax", ignoreCase = true) })
    }

    @Test
    fun conversion_doesNotDuplicateEvents() {
        val story = preparedStory()
        val first = LaboratoryConversion.blueprint(story, newId = incrementalIds(), now = { 1L })
        val second = LaboratoryConversion.blueprint(story, newId = incrementalIds(100), now = { 2L })
        assertEquals(first.events.size, first.events.map { it.id }.toSet().size)
        assertEquals(story.events.size, first.events.size)
        assertEquals(story.events.size, second.events.size)
        assertTrue(first.events.map { it.id }.none { it in second.events.map { event -> event.id } })
    }

    @Test
    fun template_doesNotRegenerateOverEditedStory() {
        val edited = LaboratoryStoryOps.setEventTitle(
            LaboratoryStoryOps.setEventContent(LaboratoryTemplate.initial(), "lab-t8", "Todo queda en paz."),
            "lab-t1",
            "Amanecer en el pueblo"
        )
        val encoded = LaboratoryCodec.encode(edited)
        val reopened = LaboratoryCodec.loadOrTemplate(encoded)
        assertNotEquals(LaboratoryTemplate.initial(), reopened)
        assertEquals("Amanecer en el pueblo", reopened.event("lab-t1")?.title)
        assertEquals("Todo queda en paz.", reopened.event("lab-t8")?.content)
        assertEquals(9, reopened.events.size)
    }

    @Test
    fun existingProjectModel_remainsCompatible() {
        val project = Project("p1", "Historia previa", null, 1L, 2L)
        val empty = LaboratoryConversion.blueprint(
            LaboratoryStory(title = "", events = emptyList()),
            newId = incrementalIds(),
            now = { 3L }
        )
        assertEquals("Historia previa", project.name)
        assertEquals(GuideConversion.DEFAULT_PROJECT_NAME, empty.project.name)
        assertEquals(3, empty.acts.size)
        assertTrue(empty.events.isEmpty())
        assertEquals(emptyList<Event>(), empty.events)
    }

    @Test
    fun helpText_isNotCopiedAsNarrativeContent() {
        val story = LaboratoryTemplate.initial()
        val blueprint = LaboratoryConversion.blueprint(story, newId = incrementalIds(), now = { 1L })
        assertTrue(blueprint.events.all { it.summary.isEmpty() })
        assertTrue(blueprint.events.none { event ->
            story.events.any { it.help.isNotBlank() && it.help == event.summary }
        })
    }

    @Test
    fun codec_roundTripsSpecialCharacters() {
        val story = LaboratoryStoryOps.setEventContent(
            LaboratoryTemplate.initial(),
            "lab-t5",
            "Línea 1\nLínea\t2\\final"
        )
        val decoded = LaboratoryCodec.decode(LaboratoryCodec.encode(story))
        assertEquals("Línea 1\nLínea\t2\\final", decoded?.event("lab-t5")?.content)
    }

    @Test
    fun emptyEncodedStory_isNotReplacedByTemplate() {
        val empty = LaboratoryStory(title = "Vacía", events = emptyList())
        val loaded = LaboratoryCodec.loadOrTemplate(LaboratoryCodec.encode(empty))
        assertEquals(empty, loaded)
        assertTrue(loaded.events.isEmpty())
    }

    private fun preparedStory(): LaboratoryStory {
        var story = LaboratoryStory()
        story = LaboratoryStoryOps.addEvent(story, 0, "a", "El pueblo")
        story = LaboratoryStoryOps.setEventContent(story, "a", "Mara vive junto al río.")
        story = LaboratoryStoryOps.addEvent(story, 0, "b", "La partida")
        story = LaboratoryStoryOps.setEventContent(story, "b", "Decide marcharse.")
        story = LaboratoryStoryOps.addEvent(story, 1, "c", "El puente")
        story = LaboratoryStoryOps.setEventContent(story, "c", "El puente se rompe.")
        story = LaboratoryStoryOps.addEvent(story, 1, "d", "La duda")
        story = LaboratoryStoryOps.addEvent(story, 2, "e", "Epílogo")
        story = LaboratoryStoryOps.setEventContent(story, "e", "Años después.")
        return story
    }

    private fun incrementalIds(start: Int = 1): () -> String {
        var next = start
        return { "id-${next++}" }
    }
}
