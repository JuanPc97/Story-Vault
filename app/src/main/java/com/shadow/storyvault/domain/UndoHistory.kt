package com.shadow.storyvault.domain

import com.shadow.storyvault.data.model.Character
import com.shadow.storyvault.data.model.Connection
import com.shadow.storyvault.data.model.Event
import com.shadow.storyvault.data.model.EventRelation
import com.shadow.storyvault.data.model.RelationshipStage
import com.shadow.storyvault.data.model.Scenario
import com.shadow.storyvault.data.model.SecretLink
import com.shadow.storyvault.data.model.StoryLine

/**
 * Historial de sesión. Vive en memoria; se pierde al cerrar el proyecto o la app.
 * No es persistencia ni sincronización.
 */
class UndoHistory(val limit: Int = 80) {
    private val undoStack = ArrayDeque<UndoCommand>()
    private val redoStack = ArrayDeque<UndoCommand>()

    val canUndo: Boolean get() = undoStack.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()
    val undoSize: Int get() = undoStack.size
    val redoSize: Int get() = redoStack.size

    fun push(command: UndoCommand) {
        if (command.isNoOp) return
        undoStack.addLast(command)
        while (undoStack.size > limit) undoStack.removeFirst()
        redoStack.clear()
    }

    fun undo(): UndoCommand? {
        val command = undoStack.removeLastOrNull() ?: return null
        redoStack.addLast(command)
        return command
    }

    fun redo(): UndoCommand? {
        val command = redoStack.removeLastOrNull() ?: return null
        undoStack.addLast(command)
        return command
    }

    fun clear() {
        undoStack.clear()
        redoStack.clear()
    }

    fun peekUndo(): UndoCommand? = undoStack.lastOrNull()
}

sealed class UndoCommand {
    open val isNoOp: Boolean get() = false

    data class EventEdit(val before: Event, val after: Event) : UndoCommand() {
        override val isNoOp: Boolean get() = EditDiff.sameEvent(before, after)
    }

    data class CanvasMove(val moves: List<CanvasPosChange>) : UndoCommand() {
        override val isNoOp: Boolean get() = moves.all { it.fromX == it.toX && it.fromY == it.toY }
    }

    data class TimelineMove(
        val eventId: String,
        val orderBefore: List<String>,
        val orderAfter: List<String>,
        /** Solo si al moverlo cambió de acto. */
        val actBefore: String? = null,
        val actAfter: String? = null
    ) : UndoCommand() {
        override val isNoOp: Boolean get() = orderBefore == orderAfter
    }

    data class EventsCreated(val snapshot: DeletedEventsSnapshot) : UndoCommand() {
        override val isNoOp: Boolean get() = snapshot.events.isEmpty()
    }

    data class EventsDeleted(val snapshot: DeletedEventsSnapshot) : UndoCommand() {
        override val isNoOp: Boolean get() = snapshot.events.isEmpty()
    }

    data class CharacterEdit(val before: Character, val after: Character) : UndoCommand() {
        override val isNoOp: Boolean get() = before == after
    }

    data class ScenarioEdit(val before: Scenario, val after: Scenario) : UndoCommand() {
        override val isNoOp: Boolean get() = before == after
    }

    data class StoryLineCreated(val line: StoryLine) : UndoCommand()

    data class StoryLineDeleted(
        val line: StoryLine,
        val associatedEventIds: List<String>,
        val linesBefore: List<StoryLine>
    ) : UndoCommand()

    data class RelationAdded(val relation: EventRelation) : UndoCommand()

    data class RelationUpdated(val before: EventRelation, val after: EventRelation) : UndoCommand() {
        override val isNoOp: Boolean get() = before == after
    }

    data class RelationDeleted(val relation: EventRelation) : UndoCommand()

    data class BulkEventFields(val before: List<Event>, val after: List<Event>) : UndoCommand() {
        override val isNoOp: Boolean get() = before == after
    }
}

data class CanvasPosChange(
    val eventId: String,
    val fromX: Float,
    val fromY: Float,
    val toX: Float,
    val toY: Float
)

/**
 * Copia completa de eventos borrados o creados: el evento y lo que debe volver con él.
 */
data class DeletedEventsSnapshot(
    val events: List<Event>,
    val relations: List<EventRelation>,
    val connections: List<Connection>,
    val orderBefore: List<String>,
    val secretLinks: Map<String, List<SecretLink>> = emptyMap(),
    val stages: List<RelationshipStage> = emptyList()
) {
    val eventIds: List<String> get() = events.map { it.id }
}

object EditDiff {
    fun sameEvent(a: Event, b: Event): Boolean =
        a.copy(updatedAt = 0L) == b.copy(updatedAt = 0L)

    fun sameCharacter(a: Character, b: Character): Boolean = a == b

    fun sameScenario(a: Scenario, b: Scenario): Boolean =
        a.copy(updatedAt = 0L) == b.copy(updatedAt = 0L)
}
