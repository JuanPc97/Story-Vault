package com.shadow.storyvault.ui.canvas

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Notes
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CenterFocusStrong
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastForEach
import com.shadow.storyvault.data.model.Act
import com.shadow.storyvault.data.model.Character
import com.shadow.storyvault.data.model.Connection
import com.shadow.storyvault.data.model.Event
import com.shadow.storyvault.data.model.EventRelation
import com.shadow.storyvault.data.model.Note
import com.shadow.storyvault.data.model.Scenario
import com.shadow.storyvault.data.model.StoryLine
import com.shadow.storyvault.domain.CanvasNavTransform
import com.shadow.storyvault.domain.CanvasPlacement
import com.shadow.storyvault.domain.CanvasProgressiveInfo
import com.shadow.storyvault.domain.ConnectionKind
import com.shadow.storyvault.domain.EventRelationType
import com.shadow.storyvault.domain.EventRelations
import com.shadow.storyvault.domain.EventTypeKind
import com.shadow.storyvault.domain.Importance
import com.shadow.storyvault.domain.NarrativeMarker
import com.shadow.storyvault.domain.ProjectFilters
import com.shadow.storyvault.ui.components.ConfirmDialog
import com.shadow.storyvault.ui.components.EmptyState
import com.shadow.storyvault.ui.events.icon
import com.shadow.storyvault.ui.theme.AppDimens
import com.shadow.storyvault.ui.theme.LocalDarkTheme
import com.shadow.storyvault.ui.theme.NarrativePalette
import com.shadow.storyvault.ui.workspace.FilterActionButton
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private const val MinScale = 0.35f
private const val MaxScale = 2.6f

private sealed class CanvasHit {
    data class EventHit(val id: String) : CanvasHit()
    data class NoteHit(val id: String) : CanvasHit()
}

@Composable
fun CanvasScreen(
    events: List<Event>,
    notes: List<Note>,
    connections: List<Connection>,
    relations: List<EventRelation>,
    characters: List<Character>,
    scenarios: List<Scenario>,
    acts: List<Act>,
    storyLines: List<StoryLine> = emptyList(),
    filters: ProjectFilters = ProjectFilters.NONE,
    onOpenFilters: () -> Unit = {},
    onClearFilters: () -> Unit = {},
    selectionMode: Boolean = false,
    selectedEventIds: Set<String> = emptySet(),
    onEnterSelection: (String) -> Unit = {},
    onToggleSelected: (String) -> Unit = {},
    onExitSelection: () -> Unit = {},
    onMoveEvents: (List<Pair<String, Pair<Float, Float>>>) -> Unit,
    onMoveNote: (String, Float, Float) -> Unit,
    onOpenEvent: (String) -> Unit,
    onOpenNote: (String) -> Unit,
    onCreateEvent: (Float, Float) -> Unit,
    onCreateNote: (Float, Float) -> Unit,
    onDeleteEvents: (List<String>) -> Unit,
    onDuplicateEvents: (List<String>) -> Unit = {},
    onSetStoryLine: (String) -> Unit = {},
    onSetAct: (String) -> Unit = {},
    onConnect: (String, String, ConnectionKind) -> Unit,
    onDeleteConnection: (String) -> Unit,
    canvasScale: Float,
    canvasPan: Offset,
    onCanvasNavChange: (Float, Offset) -> Unit
) {
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val cardW = with(density) { AppDimens.eventCardWidth.toPx() }
    val cardH = with(density) { AppDimens.eventCardHeight.toPx() }
    val noteW = with(density) { AppDimens.noteCardWidth.toPx() }
    val noteH = with(density) { AppDimens.noteCardHeight.toPx() }
    val snap = with(density) { AppDimens.canvasSnap.toPx() }
    val dark = LocalDarkTheme.current
    val eventsRef = rememberUpdatedState(events)
    val notesRef = rememberUpdatedState(notes)
    val selectionRef = rememberUpdatedState(selectedEventIds)
    val selectionModeRef = rememberUpdatedState(selectionMode)

    var scale by remember { mutableFloatStateOf(canvasScale) }
    var pan by remember { mutableStateOf(canvasPan) }
    val liveEventPos = remember { mutableStateMapOf<String, Offset>() }
    val liveNotePos = remember { mutableStateMapOf<String, Offset>() }
    var selectedNoteId by remember { mutableStateOf<String?>(null) }
    var selectedConnectionId by remember { mutableStateOf<String?>(null) }
    var connectFromId by remember { mutableStateOf<String?>(null) }
    var connectKind by remember { mutableStateOf(ConnectionKind.CAUSAL) }
    var pendingDeleteIds by remember { mutableStateOf<List<String>>(emptyList()) }
    var viewportCenter by remember { mutableStateOf(Offset.Zero) }
    var showBulkLines by remember { mutableStateOf(false) }
    var showBulkActs by remember { mutableStateOf(false) }

    fun publishNav() {
        onCanvasNavChange(scale, pan)
    }

    fun eventPos(event: Event): Offset =
        liveEventPos[event.id] ?: Offset(event.canvasX, event.canvasY)

    fun notePos(note: Note): Offset? {
        val x = liveNotePos[note.id]?.x ?: note.canvasX
        val y = liveNotePos[note.id]?.y ?: note.canvasY
        return if (x != null && y != null) Offset(x, y) else null
    }

    fun screenToWorld(screen: Offset): Offset = (screen - pan) / scale
    fun worldToScreen(world: Offset): Offset = world * scale + pan

    fun snapTo(value: Float): Float = (value / snap).roundToInt() * snap

    fun occupiedRects(): List<CanvasPlacement.Rect> {
        val rects = ArrayList<CanvasPlacement.Rect>(events.size + notes.size)
        events.forEach { event ->
            val p = eventPos(event)
            rects += CanvasPlacement.Rect(p.x, p.y, cardW, cardH)
        }
        notes.forEach { note ->
            val p = notePos(note) ?: return@forEach
            rects += CanvasPlacement.Rect(p.x, p.y, noteW, noteH)
        }
        return rects
    }

    fun freeEventPosition(preferredX: Float, preferredY: Float): Pair<Float, Float> {
        return CanvasPlacement.findFree(preferredX, preferredY, cardW, cardH, occupiedRects())
    }

    fun createEventAtViewportCenter() {
        val world = screenToWorld(viewportCenter)
        val (x, y) = freeEventPosition(world.x - cardW / 2f, world.y - cardH / 2f)
        onCreateEvent(x, y)
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }
        viewportCenter = Offset(widthPx / 2f, heightPx / 2f)

        if (events.isEmpty() && notes.none { it.isOnCanvas }) {
            if (filters.isActive) {
                Text(
                    "Ningún evento coincide con los filtros.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.Center).padding(AppDimens.spaceLg)
                )
            } else {
                EmptyState(
                    title = "Tu historia empieza aquí.",
                    body = "Crea un evento o una nota y colócalos libremente. El lienzo no es una tabla: es el tablero de la historia.",
                    actionLabel = "Crear evento",
                    onAction = {
                        val world = screenToWorld(viewportCenter)
                        val (x, y) = freeEventPosition(world.x - cardW / 2f, world.y - cardH / 2f)
                        onCreateEvent(x, y)
                    }
                )
            }
        }

        Box(
            Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    awaitEachGesture {
                            val liveEvents = { eventsRef.value }
                            val liveNotes = { notesRef.value }
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val downScreen = down.position
                            val downWorld = screenToWorld(downScreen)
                            val hit = hitTest(
                                downWorld, liveEvents(), liveNotes(), cardW, cardH, noteW, noteH,
                                ::eventPos, ::notePos
                            )
                            var lastPositions = mapOf(down.id to downScreen)
                            var lastCentroid = downScreen
                            var lastSpan = 0f
                            var lastPointerCount = 1
                            var total = Offset.Zero
                            var dragging = false
                            var panning = false
                            var pinching = false
                            var longPressed = false
                            val slop = viewConfiguration.touchSlop
                            val longPressTimeout = viewConfiguration.longPressTimeoutMillis.toLong()
                            var currentHit = hit
                            val startUptime = down.uptimeMillis

                            fun snapFlushMoves() {
                                val eventMoves = ArrayList<Pair<String, Pair<Float, Float>>>()
                                liveEventPos.keys.toList().forEach { id ->
                                    val pos = liveEventPos.remove(id)
                                    if (pos != null) {
                                        eventMoves += id to (snapTo(pos.x) to snapTo(pos.y))
                                    }
                                }
                                if (eventMoves.isNotEmpty()) onMoveEvents(eventMoves)
                                liveNotePos.keys.toList().forEach { id ->
                                    val pos = liveNotePos.remove(id)
                                    if (pos != null) {
                                        onMoveNote(id, snapTo(pos.x), snapTo(pos.y))
                                    }
                                }
                            }

                            fun applyEventDelta(id: String, worldDelta: Offset) {
                                val ids = if (id in selectionRef.value && selectionRef.value.size > 1) {
                                    selectionRef.value
                                } else {
                                    setOf(id)
                                }
                                ids.forEach { eventId ->
                                    val ev = liveEvents().find { it.id == eventId }
                                    if (ev != null) {
                                        val current = liveEventPos[eventId] ?: Offset(ev.canvasX, ev.canvasY)
                                        liveEventPos[eventId] = current + worldDelta
                                    }
                                }
                            }

                            var lastEventUptime = startUptime

                            while (true) {
                                val waitLongPress = !longPressed && !dragging && !panning && !pinching &&
                                    currentHit is CanvasHit.EventHit
                                val remaining = longPressTimeout - (lastEventUptime - startUptime)
                                val event = if (waitLongPress && remaining > 0L) {
                                    withTimeoutOrNull(remaining) {
                                        awaitPointerEvent(PointerEventPass.Main)
                                    }
                                } else {
                                    awaitPointerEvent(PointerEventPass.Main)
                                }

                                if (event == null) {
                                    val held = currentHit
                                    if (held is CanvasHit.EventHit && !dragging && !panning) {
                                        longPressed = true
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onEnterSelection(held.id)
                                        selectedNoteId = null
                                        selectedConnectionId = null
                                        connectFromId = null
                                    }
                                    lastEventUptime = startUptime + longPressTimeout
                                    continue
                                }
                                lastEventUptime = event.changes.maxOfOrNull { it.uptimeMillis } ?: lastEventUptime

                                val pressed = event.changes.filter { it.pressed }
                                if (pressed.isEmpty()) {
                                    if (!dragging && !panning && !pinching) {
                                        when (currentHit) {
                                            is CanvasHit.EventHit -> {
                                                selectedNoteId = null
                                                selectedConnectionId = null
                                                val id = currentHit.id
                                                when {
                                                    connectFromId != null -> {
                                                        if (connectFromId != id) {
                                                            onConnect(connectFromId!!, id, connectKind)
                                                        }
                                                        connectFromId = null
                                                    }
                                                    longPressed -> Unit
                                                    selectionModeRef.value -> onToggleSelected(id)
                                                    else -> onOpenEvent(id)
                                                }
                                            }
                                            is CanvasHit.NoteHit -> {
                                                if (!selectionModeRef.value) {
                                                    selectedConnectionId = null
                                                    onOpenNote(currentHit.id)
                                                }
                                            }
                                            null -> {
                                                selectedNoteId = null
                                                selectedConnectionId = null
                                                connectFromId = null
                                                if (selectionModeRef.value) onExitSelection()
                                            }
                                        }
                                    } else {
                                        snapFlushMoves()
                                        publishNav()
                                    }
                                    break
                                }

                                val count = pressed.size
                                val countChanged = count != lastPointerCount

                                if (count >= 2) {
                                    if (dragging) {
                                        snapFlushMoves()
                                        dragging = false
                                    }
                                    pinching = true
                                    panning = false
                                    val centroid = pressed.map { it.position }.averageOffset()
                                    val span = (pressed[0].position - pressed[1].position).getDistance()
                                    if (!countChanged && lastSpan > 16f) {
                                        val zoom = (span / lastSpan).coerceIn(0.7f, 1.4f)
                                        val newScale = (scale * zoom).coerceIn(MinScale, MaxScale)
                                        val next = CanvasNavTransform.panForZoomAround(
                                            panX = pan.x,
                                            panY = pan.y,
                                            scale = scale,
                                            newScale = newScale,
                                            fromFocalX = lastCentroid.x,
                                            fromFocalY = lastCentroid.y,
                                            toFocalX = centroid.x,
                                            toFocalY = centroid.y
                                        )
                                        pan = Offset(next.x, next.y)
                                        scale = newScale
                                    }
                                    lastCentroid = centroid
                                    lastSpan = span
                                    lastPointerCount = count
                                    lastPositions = pressed.associate { it.id to it.position }
                                    pressed.fastForEach { it.consume() }
                                    continue
                                }

                                val change = pressed.first()
                                if (countChanged) {
                                    lastPositions = mapOf(change.id to change.position)
                                    lastCentroid = change.position
                                    lastSpan = 0f
                                    lastPointerCount = 1
                                    pinching = false
                                    if (!dragging) panning = true
                                    change.consume()
                                    continue
                                }

                                val delta = change.position - (lastPositions[change.id] ?: change.previousPosition)
                                lastPositions = mapOf(change.id to change.position)
                                lastCentroid = change.position
                                lastSpan = 0f
                                lastPointerCount = 1
                                total += delta

                                if (!dragging && !panning && !pinching && total.getDistance() > slop) {
                                    if (currentHit != null) dragging = true else panning = true
                                }
                                if (dragging) {
                                    change.consume()
                                    val worldDelta = delta / scale
                                    when (val h = currentHit) {
                                        is CanvasHit.EventHit -> applyEventDelta(h.id, worldDelta)
                                        is CanvasHit.NoteHit -> {
                                            val note = liveNotes().find { it.id == h.id } ?: continue
                                            val current = liveNotePos[h.id]
                                                ?: Offset(note.canvasX ?: 0f, note.canvasY ?: 0f)
                                            liveNotePos[h.id] = current + worldDelta
                                        }
                                        null -> Unit
                                    }
                                } else if (panning) {
                                    change.consume()
                                    pan += delta
                                }
                            }
                    }
                }
        ) {
            val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)
            val connectionGeneric = NarrativePalette.connectionColor(dark, false)
            val connectionCausal = NarrativePalette.connectionColor(dark, true)
            val relationColor = NarrativePalette.relationColor(dark)

            Canvas(Modifier.fillMaxSize()) {
                val grid = 48f * scale
                if (grid >= 10f) {
                    var x = pan.x % grid
                    while (x < size.width) {
                        drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), 1f)
                        x += grid
                    }
                    var y = pan.y % grid
                    while (y < size.height) {
                        drawLine(gridColor, Offset(0f, y), Offset(size.width, y), 1f)
                        y += grid
                    }
                }
                connections.forEach { conn ->
                    if (EventRelations.coversVisual(conn.sourceEventId, conn.targetEventId, relations)) {
                        return@forEach
                    }
                    val source = events.find { it.id == conn.sourceEventId } ?: return@forEach
                    val target = events.find { it.id == conn.targetEventId } ?: return@forEach
                    val from = worldToScreen(eventPos(source) + Offset(cardW / 2f, cardH / 2f))
                    val to = worldToScreen(eventPos(target) + Offset(cardW / 2f, cardH / 2f))
                    val color = if (conn.type == ConnectionKind.CAUSAL) connectionCausal else connectionGeneric
                    val effect = if (conn.type == ConnectionKind.GENERIC) {
                        PathEffect.dashPathEffect(floatArrayOf(16f, 10f))
                    } else null
                    val stroke = if (selectedConnectionId == conn.id) 5f else 3f
                    drawLine(color, from, to, stroke, StrokeCap.Round, pathEffect = effect)
                    drawArrowHead(to, from, color)
                }
                relations.forEach { rel ->
                    val source = events.find { it.id == rel.sourceEventId } ?: return@forEach
                    val target = events.find { it.id == rel.targetEventId } ?: return@forEach
                    val from = worldToScreen(eventPos(source) + Offset(cardW / 2f, cardH / 2f))
                    val to = worldToScreen(eventPos(target) + Offset(cardW / 2f, cardH / 2f))
                    val effect = when (rel.type) {
                        EventRelationType.FLASHBACK -> PathEffect.dashPathEffect(floatArrayOf(10f, 12f))
                        EventRelationType.REFERENCE -> PathEffect.dashPathEffect(floatArrayOf(4f, 8f))
                        else -> null
                    }
                    drawLine(relationColor, from, to, 4f, StrokeCap.Round, pathEffect = effect)
                    drawArrowHead(to, from, relationColor)
                    if (rel.type == EventRelationType.PARALLEL) {
                        drawArrowHead(from, to, relationColor)
                    }
                }
            }

            notes.filter { it.isOnCanvas }.forEach { note ->
                key(note.id) {
                    val pos = notePos(note)
                    if (pos != null) {
                        val screen = worldToScreen(pos)
                        NoteBoardCard(
                            note = note,
                            selected = selectedNoteId == note.id,
                            scale = scale,
                            modifier = Modifier.offset {
                                IntOffset(screen.x.roundToInt(), screen.y.roundToInt())
                            },
                            onOpen = { onOpenNote(note.id) }
                        )
                    }
                }
            }

            events.forEach { event ->
                key(event.id) {
                    val pos = eventPos(event)
                    val screen = worldToScreen(pos)
                    val eventCharacters = characters.filter { it.id in event.characterIds }
                    val scenarioName = event.scenarioId?.let { id -> scenarios.find { it.id == id }?.name }
                    EventBoardCard(
                        event = event,
                        characters = eventCharacters,
                        scenarioName = scenarioName,
                        actName = acts.find { it.id == event.actId }?.name,
                        selected = event.id in selectedEventIds || connectFromId == event.id,
                        connecting = connectFromId == event.id,
                        scale = scale,
                        modifier = Modifier.offset {
                            IntOffset(screen.x.roundToInt(), screen.y.roundToInt())
                        }
                    )
                }
            }
        }

        ZoomControls(
            scale = scale,
            filters = filters,
            modifier = Modifier.align(Alignment.TopEnd).padding(AppDimens.spaceSm),
            onZoom = { factor ->
                val newScale = (scale * factor).coerceIn(MinScale, MaxScale)
                val centroid = viewportCenter
                val world = (centroid - pan) / scale
                scale = newScale
                pan = centroid - world * newScale
                publishNav()
            },
            onReset = {
                scale = 1f
                pan = Offset(48f, 72f)
                publishNav()
            },
            onOpenFilters = onOpenFilters,
            onClearFilters = onClearFilters
        )

        Column(
            Modifier
                .align(Alignment.BottomEnd)
                .padding(AppDimens.spaceMd),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(AppDimens.spaceXs)
        ) {
            SmallFloatingActionButton(onClick = {
                val world = screenToWorld(viewportCenter)
                onCreateNote(world.x, world.y)
            }) {
                Icon(Icons.AutoMirrored.Outlined.Notes, contentDescription = "Nueva nota")
            }
            FloatingActionButton(onClick = {
                createEventAtViewportCenter()
            }) {
                Icon(Icons.Outlined.Add, contentDescription = "Crear evento")
            }
        }

        val selectedIds = selectedEventIds
        if (selectedIds.size >= 2) {
            BulkBar(
                count = selectedIds.size,
                storyLines = storyLines,
                acts = acts,
                showLines = showBulkLines,
                showActs = showBulkActs,
                onToggleLines = { showBulkLines = !showBulkLines; showBulkActs = false },
                onToggleActs = { showBulkActs = !showBulkActs; showBulkLines = false },
                onDuplicate = { onDuplicateEvents(selectedIds.toList()) },
                onDelete = { pendingDeleteIds = selectedIds.toList() },
                onStoryLine = onSetStoryLine,
                onAct = onSetAct,
                onClose = onExitSelection,
                modifier = Modifier.align(Alignment.BottomStart).padding(AppDimens.spaceMd)
            )
        } else if (selectedIds.size == 1) {
            val id = selectedIds.first()
            val event = events.find { it.id == id }
            if (event != null) {
                SelectionBar(
                    title = event.title.ifBlank { "Evento" },
                    connectArmed = connectFromId == id,
                    connectKind = connectKind,
                    onOpen = { onOpenEvent(id) },
                    onConnect = {
                        connectFromId = if (connectFromId == id) null else id
                    },
                    onKind = { connectKind = it },
                    onDelete = { pendingDeleteIds = listOf(id) },
                    modifier = Modifier.align(Alignment.BottomStart).padding(AppDimens.spaceMd)
                )
            }
        }
        selectedNoteId?.let { id ->
            val note = notes.find { it.id == id }
            if (note != null) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(AppDimens.spaceMd),
                    shape = RoundedCornerShape(AppDimens.radiusMd),
                    tonalElevation = 3.dp
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(8.dp)) {
                        Text(note.title?.ifBlank { "Nota" } ?: "Nota", modifier = Modifier.padding(horizontal = 8.dp))
                        IconButton(onClick = { onOpenNote(id) }) {
                            Icon(Icons.Outlined.Edit, contentDescription = "Abrir nota")
                        }
                    }
                }
            }
        }
    }

    if (pendingDeleteIds.isNotEmpty()) {
        val count = pendingDeleteIds.size
        ConfirmDialog(
            title = if (count == 1) "Eliminar evento" else "Eliminar $count eventos?",
            message = if (count == 1) {
                "Se quitará del lienzo, de la línea temporal y del guion. Las conexiones asociadas también se borran."
            } else {
                "Se quitarán del lienzo, de la línea temporal y del guion. Personajes, escenarios y líneas no se borran."
            },
            onConfirm = {
                onDeleteEvents(pendingDeleteIds)
                pendingDeleteIds = emptyList()
                connectFromId = null
                onExitSelection()
            },
            onDismiss = { pendingDeleteIds = emptyList() }
        )
    }
}

private fun List<Offset>.averageOffset(): Offset {
    if (isEmpty()) return Offset.Zero
    var x = 0f
    var y = 0f
    forEach {
        x += it.x
        y += it.y
    }
    return Offset(x / size, y / size)
}

private fun hitTest(
    world: Offset,
    events: List<Event>,
    notes: List<Note>,
    cardW: Float,
    cardH: Float,
    noteW: Float,
    noteH: Float,
    eventPos: (Event) -> Offset,
    notePos: (Note) -> Offset?
): CanvasHit? {
    events.asReversed().forEach { event ->
        val p = eventPos(event)
        if (world.x in p.x..(p.x + cardW) && world.y in p.y..(p.y + cardH)) {
            return CanvasHit.EventHit(event.id)
        }
    }
    notes.asReversed().forEach { note ->
        val p = notePos(note) ?: return@forEach
        if (world.x in p.x..(p.x + noteW) && world.y in p.y..(p.y + noteH)) {
            return CanvasHit.NoteHit(note.id)
        }
    }
    return null
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawArrowHead(
    to: Offset,
    from: Offset,
    color: Color
) {
    val angle = atan2((to.y - from.y).toDouble(), (to.x - from.x).toDouble())
    val len = 22f
    val a1 = angle - Math.PI / 6
    val a2 = angle + Math.PI / 6
    drawLine(
        color,
        to,
        Offset(to.x - len * cos(a1).toFloat(), to.y - len * sin(a1).toFloat()),
        3f,
        StrokeCap.Round
    )
    drawLine(
        color,
        to,
        Offset(to.x - len * cos(a2).toFloat(), to.y - len * sin(a2).toFloat()),
        3f,
        StrokeCap.Round
    )
}

@Composable
private fun ZoomControls(
    scale: Float,
    filters: ProjectFilters,
    modifier: Modifier,
    onZoom: (Float) -> Unit,
    onReset: () -> Unit,
    onOpenFilters: () -> Unit,
    onClearFilters: () -> Unit
) {
    Surface(modifier = modifier, shape = RoundedCornerShape(AppDimens.radiusMd), tonalElevation = 2.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(4.dp)) {
            FilterActionButton(
                filters = filters,
                onOpen = onOpenFilters,
                onClear = onClearFilters
            )
            IconButton(onClick = { onZoom(0.85f) }) {
                Icon(Icons.Outlined.Remove, contentDescription = "Alejar")
            }
            TextButton(onClick = onReset) {
                Text("${(scale * 100).roundToInt()}%")
            }
            IconButton(onClick = { onZoom(1.18f) }) {
                Icon(Icons.Outlined.Add, contentDescription = "Acercar")
            }
            IconButton(onClick = onReset) {
                Icon(Icons.Outlined.CenterFocusStrong, contentDescription = "Restablecer 100%")
            }
        }
    }
}

@Composable
private fun SelectionBar(
    title: String,
    connectArmed: Boolean,
    connectKind: ConnectionKind,
    onOpen: () -> Unit,
    onConnect: () -> Unit,
    onKind: (ConnectionKind) -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(modifier = modifier, shape = RoundedCornerShape(AppDimens.radiusMd), tonalElevation = 4.dp) {
        Column(Modifier.padding(horizontal = 8.dp, vertical = 6.dp).width(220.dp)) {
            Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleSmall)
            Row {
                IconButton(onClick = onOpen) { Icon(Icons.Outlined.Edit, "Abrir") }
                IconButton(onClick = onConnect) {
                    Icon(
                        Icons.Outlined.Link,
                        "Conectar",
                        tint = if (connectArmed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                    )
                }
                IconButton(onClick = onDelete) { Icon(Icons.Outlined.Delete, "Eliminar") }
            }
            if (connectArmed) {
                Text("Toca otro evento para unirlos", style = MaterialTheme.typography.bodySmall)
                Row {
                    TextButton(onClick = { onKind(ConnectionKind.CAUSAL) }) {
                        Text(if (connectKind == ConnectionKind.CAUSAL) "Causal ✓" else "Causal")
                    }
                    TextButton(onClick = { onKind(ConnectionKind.GENERIC) }) {
                        Text(if (connectKind == ConnectionKind.GENERIC) "Genérica ✓" else "Genérica")
                    }
                }
            }
        }
    }
}

@Composable
private fun BulkBar(
    count: Int,
    storyLines: List<StoryLine>,
    acts: List<Act>,
    showLines: Boolean,
    showActs: Boolean,
    onToggleLines: () -> Unit,
    onToggleActs: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    onStoryLine: (String) -> Unit,
    onAct: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(modifier = modifier, shape = RoundedCornerShape(AppDimens.radiusMd), tonalElevation = 4.dp) {
        Column(Modifier.padding(horizontal = 8.dp, vertical = 6.dp).width(260.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "$count seleccionados",
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onClose) { Icon(Icons.Outlined.Close, "Salir de selección") }
            }
            Row {
                IconButton(onClick = onDuplicate) { Icon(Icons.Outlined.ContentCopy, "Duplicar") }
                IconButton(onClick = onDelete) { Icon(Icons.Outlined.Delete, "Eliminar") }
                TextButton(onClick = onToggleLines) { Text("Línea") }
                TextButton(onClick = onToggleActs) { Text("Acto") }
            }
            if (showLines) {
                storyLines.forEach { line ->
                    TextButton(onClick = { onStoryLine(line.id) }) { Text(line.name) }
                }
            }
            if (showActs) {
                acts.forEach { act ->
                    TextButton(onClick = { onAct(act.id) }) { Text(act.name) }
                }
            }
        }
    }
}

@Composable
fun EventBoardCard(
    event: Event,
    characters: List<Character>,
    scenarioName: String?,
    actName: String?,
    selected: Boolean,
    connecting: Boolean,
    scale: Float,
    modifier: Modifier = Modifier
) {
    val dark = LocalDarkTheme.current
    val color = NarrativePalette.importanceColor(event.category, event.importance, dark)
    val types = EventTypeKind.fromIds(event.eventTypeIds)
    val type = types.firstOrNull()
    val characterNames = characters.map { it.name }
    val content = CanvasProgressiveInfo.content(scale, characterNames.size, !scenarioName.isNullOrBlank())
    val border = when {
        connecting -> MaterialTheme.colorScheme.primary
        selected -> color
        else -> Color.Transparent
    }
    val summary = event.summary.trim().takeIf { it.isNotEmpty() }
    val charactersLine = if (content.showCharacters) {
        CanvasProgressiveInfo.charactersLine(characterNames)
    } else {
        null
    }
    val scenarioLine = if (content.showScenario) {
        CanvasProgressiveInfo.scenarioLine(scenarioName)
    } else {
        null
    }
    val typeCategory = buildList {
        if (content.showType && types.isNotEmpty()) add(types.joinToString(" · ") { it.label })
        if (content.showCategory) add(event.category.label)
    }.distinct().joinToString(" · ")
    val markers = if (content.showMarkers) NarrativeMarker.formatIcons(event.markerIds) else null
    Surface(
        modifier = modifier
            .width(AppDimens.eventCardWidth * scale)
            .height(AppDimens.eventCardHeight * scale),
        shape = RoundedCornerShape(AppDimens.radiusMd),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = if (selected) 6.dp else 2.dp
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .border(2.dp, border, RoundedCornerShape(AppDimens.radiusMd))
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .background(color)
            )
            Column(
                Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                if (content.showTitle) {
                    Text(
                        event.title.ifBlank { "Sin título" },
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (typeCategory.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (type != null && (content.showType || content.showCategory)) {
                            Icon(
                                type.icon(),
                                contentDescription = type.label,
                                modifier = Modifier.size(16.dp),
                                tint = color
                            )
                            Spacer(Modifier.width(6.dp))
                        }
                        Text(
                            typeCategory,
                            style = MaterialTheme.typography.labelSmall,
                            color = color,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (content.showImportanceDots) {
                            Spacer(Modifier.weight(1f))
                            ImportanceDots(event.importance, color)
                        }
                    }
                }
                if (content.showSummary && summary != null) {
                    Text(
                        summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                charactersLine?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                scenarioLine?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (content.showAct && !actName.isNullOrBlank()) {
                    Text(
                        actName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                markers?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun ImportanceDots(importance: Importance, color: Color) {
    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        repeat(5) { index ->
            Box(
                Modifier
                    .size(6.dp)
                    .background(
                        if (index < importance.level) color else color.copy(alpha = 0.22f),
                        RoundedCornerShape(50)
                    )
            )
        }
    }
}

@Composable
fun NoteBoardCard(
    note: Note,
    selected: Boolean,
    scale: Float,
    modifier: Modifier = Modifier,
    onOpen: () -> Unit
) {
    Surface(
        modifier = modifier
            .width(AppDimens.noteCardWidth * scale)
            .height(AppDimens.noteCardHeight * scale),
        shape = RoundedCornerShape(AppDimens.radiusSm),
        color = MaterialTheme.colorScheme.secondaryContainer,
        shadowElevation = if (selected) 5.dp else 1.dp,
        onClick = onOpen
    ) {
        Column(Modifier.padding(10.dp).border(
            width = if (selected) 2.dp else 0.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
            shape = RoundedCornerShape(AppDimens.radiusSm)
        )) {
            Text(
                note.title?.ifBlank { "Nota" } ?: "Nota",
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))
            Text(
                note.text.ifBlank { "Sin texto" },
                style = MaterialTheme.typography.bodySmall,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
