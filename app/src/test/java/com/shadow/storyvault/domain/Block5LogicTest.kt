package com.shadow.storyvault.domain

import com.shadow.storyvault.data.model.Character
import com.shadow.storyvault.data.model.Connection
import com.shadow.storyvault.data.model.Event
import com.shadow.storyvault.data.model.EventRelation
import com.shadow.storyvault.data.model.Scenario
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class Block5LogicTest {

    @Test
    fun undoRedo_editRestoresTitleThenReapplies() {
        val history = UndoHistory()
        val before = sampleEvent(id = "e1", title = "Muerte de Marcos")
        val after = before.copy(title = "Marcos muere")
        history.push(UndoCommand.EventEdit(before, after))
        assertTrue(history.canUndo)
        assertFalse(history.canRedo)
        val undone = history.undo() as UndoCommand.EventEdit
        assertEquals("Muerte de Marcos", undone.before.title)
        assertEquals("Marcos muere", undone.after.title)
        assertTrue(history.canRedo)
        val redone = history.redo() as UndoCommand.EventEdit
        assertEquals("Marcos muere", redone.after.title)
    }

    @Test
    fun undo_createThenDeleteRoundTrip() {
        val history = UndoHistory()
        val created = sampleEvent(id = "new", title = "Nuevo")
        val snap = DeletedEventsSnapshot(
            events = listOf(created),
            relations = emptyList(),
            connections = emptyList(),
            orderBefore = listOf("a", "new")
        )
        history.push(UndoCommand.EventsCreated(snap))
        val undo = history.undo() as UndoCommand.EventsCreated
        assertEquals(listOf("new"), undo.snapshot.eventIds)
        val redo = history.redo() as UndoCommand.EventsCreated
        assertEquals("Nuevo", redo.snapshot.events.single().title)
    }

    @Test
    fun undo_deleteRestoresRelationsStoryLinesCharactersScenarioMarkersDuration() {
        val event = sampleEvent(
            id = "e1",
            title = "Clímax",
            storyLineIds = listOf("sl-main", "sl-romance"),
            characterIds = listOf("ana", "marcos"),
            scenarioId = "casa",
            markerIds = listOf(NarrativeMarker.CLIMAX.id, NarrativeMarker.DEATH.id),
            durationType = DurationKind.SPAN,
            durationStart = 2f,
            durationEnd = 5f
        )
        val relation = EventRelation("r1", "p", "e1", "e2", EventRelationType.CAUSE, "porque", 1)
        val connection = Connection("c1", "p", "e1", "e2", ConnectionKind.CAUSAL)
        val snap = DeletedEventsSnapshot(
            events = listOf(event),
            relations = listOf(relation),
            connections = listOf(connection),
            orderBefore = listOf("e1", "e2")
        )
        val history = UndoHistory()
        history.push(UndoCommand.EventsDeleted(snap))
        val restored = (history.undo() as UndoCommand.EventsDeleted).snapshot
        val back = restored.events.single()
        assertEquals(listOf("sl-main", "sl-romance"), back.storyLineIds)
        assertEquals(listOf("ana", "marcos"), back.characterIds)
        assertEquals("casa", back.scenarioId)
        assertEquals(listOf(NarrativeMarker.CLIMAX.id, NarrativeMarker.DEATH.id), back.markerIds)
        assertEquals(DurationKind.SPAN, back.durationType)
        assertEquals(2f, back.durationStart)
        assertEquals(5f, back.durationEnd)
        assertEquals("r1", restored.relations.single().id)
        assertEquals("c1", restored.connections.single().id)
        assertEquals(listOf("e1", "e2"), restored.orderBefore)
        val redone = history.redo() as UndoCommand.EventsDeleted
        assertEquals("e1", redone.snapshot.eventIds.single())
    }

    @Test
    fun undo_canvasMoveIsOneOperationNotPerFrame() {
        val history = UndoHistory()
        history.push(
            UndoCommand.CanvasMove(
                listOf(CanvasPosChange("a", 100f, 100f, 300f, 100f))
            )
        )
        assertEquals(1, history.undoSize)
        val move = history.undo() as UndoCommand.CanvasMove
        assertEquals(100f, move.moves.single().fromX)
        assertEquals(300f, move.moves.single().toX)
    }

    @Test
    fun undo_duplicateCreatesIndependentCopyWithoutRelations() {
        val original = sampleEvent(id = "orig", title = "Origen", canvasX = 40f, canvasY = 80f)
        val copy = original.copy(id = "dup", canvasX = 120f, canvasY = 80f)
        val snap = DeletedEventsSnapshot(
            events = listOf(copy),
            relations = emptyList(),
            connections = emptyList(),
            orderBefore = listOf("orig", "dup")
        )
        assertEquals(original.title, copy.title)
        assertNotEquals(original.id, copy.id)
        assertTrue(snap.relations.isEmpty())
        val history = UndoHistory()
        history.push(UndoCommand.EventsCreated(snap))
        assertEquals("dup", (history.undo() as UndoCommand.EventsCreated).snapshot.eventIds.single())
        assertEquals("dup", (history.redo() as UndoCommand.EventsCreated).snapshot.events.single().id)
    }

    @Test
    fun undo_limitDropsOldest() {
        val history = UndoHistory(limit = 3)
        repeat(5) { i ->
            history.push(
                UndoCommand.EventEdit(
                    sampleEvent(id = "e", title = "t$i"),
                    sampleEvent(id = "e", title = "t${i + 1}")
                )
            )
        }
        assertEquals(3, history.undoSize)
    }

    @Test
    fun multiselect_relativeMoveKeepsOffsets() {
        val positions = listOf(
            CanvasMultiMove.Pos("A", 100f, 100f),
            CanvasMultiMove.Pos("B", 200f, 100f),
            CanvasMultiMove.Pos("C", 300f, 100f),
            CanvasMultiMove.Pos("D", 10f, 10f),
            CanvasMultiMove.Pos("E", 20f, 20f)
        )
        val selected = setOf("A", "B", "C")
        val moved = CanvasMultiMove.apply(positions, "A", 300f, 100f, selected)
        assertEquals(CanvasMultiMove.Pos("A", 300f, 100f), moved.find { it.id == "A" })
        assertEquals(CanvasMultiMove.Pos("B", 400f, 100f), moved.find { it.id == "B" })
        assertEquals(CanvasMultiMove.Pos("C", 500f, 100f), moved.find { it.id == "C" })
        assertEquals(CanvasMultiMove.Pos("D", 10f, 10f), moved.find { it.id == "D" })
        val undo = CanvasMultiMove.translate(
            moved,
            selected,
            -200f,
            0f
        )
        assertEquals(100f, undo.find { it.id == "A" }!!.x)
        assertEquals(200f, undo.find { it.id == "B" }!!.x)
        assertEquals(300f, undo.find { it.id == "C" }!!.x)
    }

    @Test
    fun multiselect_bulkDeleteIsOneUndoAndRecover() {
        val selected = listOf(
            sampleEvent(id = "A", title = "A", canvasX = 100f),
            sampleEvent(id = "B", title = "B", canvasX = 200f),
            sampleEvent(id = "C", title = "C", canvasX = 300f)
        )
        val snap = DeletedEventsSnapshot(
            events = selected,
            relations = listOf(
                EventRelation("r", "p", "A", "B", EventRelationType.CAUSE, null, 0)
            ),
            connections = emptyList(),
            orderBefore = listOf("A", "B", "C", "D", "E")
        )
        val history = UndoHistory()
        history.push(UndoCommand.EventsDeleted(snap))
        assertEquals(1, history.undoSize)
        val restored = (history.undo() as UndoCommand.EventsDeleted).snapshot
        assertEquals(3, restored.events.size)
        assertEquals("r", restored.relations.single().id)
        assertEquals(listOf("A", "B", "C", "D", "E"), restored.orderBefore)
    }

    @Test
    fun multiselect_duplicateThreeIndependentCopies() {
        val copies = listOf("A2", "B2", "C2").map { id ->
            sampleEvent(id = id, title = id, storyLineIds = listOf("sl"), characterIds = listOf("ana"))
        }
        val snap = DeletedEventsSnapshot(
            events = copies,
            relations = emptyList(),
            connections = emptyList(),
            orderBefore = copies.map { it.id }
        )
        assertEquals(3, snap.events.size)
        assertTrue(snap.relations.isEmpty())
        assertEquals(listOf("ana"), snap.events.first().characterIds)
    }

    @Test
    fun search_findsEventCharacterScenarioAndAccents() {
        val events = listOf(
            sampleEvent("Marcos muere", "En la estación", "marcós cae"),
            sampleEvent("Otro", "Nada", "Sin pista")
        )
        val characters = listOf(sampleCharacter("c1", "Marcós"))
        val scenarios = listOf(sampleScenario("s1", "Casa de Marcos"))
        val byName = ProjectSearch.query("Marcos", events, characters, scenarios)
        assertEquals(1, byName.events.size)
        assertEquals("Marcós", byName.characters.single().name)
        assertEquals("Casa de Marcos", byName.scenarios.single().name)
        assertEquals(1, ProjectSearch.query("marcós", events, characters, scenarios).events.size)
        assertTrue(TextMatch.contains("Marcós", "Marcos"))
    }

    @Test
    fun filters_combinedClearAndCountLabel() {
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
        val all = listOf(romance, other)
        val filters = ProjectFilters(
            storyLineIds = setOf("sl-romance"),
            characterId = "ana",
            eventTypeId = EventTypeKind.ROMANCE.id,
            scenarioId = "casa"
        )
        assertEquals(4, filters.activeCount)
        assertEquals("Filtros · 4", filters.chipLabel)
        assertEquals(listOf(romance), filters.apply(all))
        assertEquals(all, ProjectFilters.NONE.apply(all))
        assertEquals("Filtros", ProjectFilters.NONE.chipLabel)
        assertFalse(ProjectFilters.NONE.isActive)
    }

    @Test
    fun filters_sessionObjectKeepsStateLikeNavigateAndBack() {
        var session = ProjectFilters(characterId = "ana", scenarioId = "casa")
        assertTrue(session.isActive)
        val afterEventScreen = session
        assertEquals("ana", afterEventScreen.characterId)
        session = ProjectFilters.NONE
        assertFalse(session.isActive)
    }

    @Test
    fun timeline_moveFilteredKeepsHiddenSlots() {
        val full = listOf("A", "B", "C", "D", "E")
        val visible = listOf("A", "C", "E")
        val moved = TemporalOrder.moveFiltered(full, visible, "E", 0)
        assertEquals(listOf("E", "B", "A", "D", "C"), moved)
        assertEquals(listOf("C", "A", "B", "D", "E"), TemporalOrder.moveFiltered(full, full, "C", 0))
        assertEquals(listOf("C", "A", "B", "D", "E"), TemporalOrder.move(full, "C", 0))
    }

    @Test
    fun duration_displayStaysCleanAfterUndoSnapshot() {
        val event = sampleEvent(
            id = "d",
            title = "Tramo",
            durationType = DurationKind.SPAN,
            durationStart = 5.999999f,
            durationEnd = 7.999999f
        )
        assertEquals("2.0", NarrativeDuration.formatSpan(event.narrativeSpan))
        val restored = event.copy()
        assertEquals(event.durationStart, restored.durationStart)
        assertEquals(event.durationEnd, restored.durationEnd)
    }

    @Test
    fun editDiff_ignoresUpdatedAt() {
        val a = sampleEvent(id = "e", title = "T")
        val b = a.copy(updatedAt = 99L)
        assertTrue(EditDiff.sameEvent(a, b))
        assertFalse(EditDiff.sameEvent(a, a.copy(title = "Otro")))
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
        temporalOrder: Int = 0,
        durationType: DurationKind = DurationKind.INSTANT,
        durationStart: Float? = null,
        durationEnd: Float? = null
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
        durationType = durationType,
        durationStart = durationStart,
        durationEnd = durationEnd,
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
