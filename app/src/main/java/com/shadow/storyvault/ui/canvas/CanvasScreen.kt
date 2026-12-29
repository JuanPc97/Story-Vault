package com.shadow.storyvault.ui.canvas

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Notes
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.shadow.storyvault.data.model.Act
import com.shadow.storyvault.data.model.Character
import com.shadow.storyvault.data.model.Connection
import com.shadow.storyvault.data.model.Event
import com.shadow.storyvault.data.model.EventRelation
import com.shadow.storyvault.data.model.Note
import com.shadow.storyvault.data.model.Scenario
import com.shadow.storyvault.data.model.StoryLine
import com.shadow.storyvault.domain.CanvasLayout
import com.shadow.storyvault.domain.CanvasNavTransform
import com.shadow.storyvault.domain.CanvasPlacement
import com.shadow.storyvault.domain.CanvasProgressiveInfo
import com.shadow.storyvault.domain.ConnectionKind
import com.shadow.storyvault.domain.EventRelationType
import com.shadow.storyvault.domain.EventRelations
import com.shadow.storyvault.domain.ProjectFilters
import com.shadow.storyvault.ui.components.ConfirmDialog
import com.shadow.storyvault.ui.components.EmptyState
import com.shadow.storyvault.ui.theme.AppDimens
import com.shadow.storyvault.ui.workspace.FilterActionButton
import kotlin.math.roundToInt

internal const val MinScale = 0.25f
internal const val MaxScale = 2.6f

private sealed class CanvasHit {
    data class EventHit(val id: String) : CanvasHit()
    data class NoteHit(val id: String) : CanvasHit()
}

/**
 * Tablero libre. El desplazamiento y el zoom se aplican al dibujar, sin recomponer las cartas, y
 * solo se componen las que caben en pantalla: así responde igual con diez que con trescientas.
 */
@Composable
fun CanvasScreen(
    events: List<Event>,
    notes: List<Note>,
    connections: List<Connection>,
    relations: List<EventRelation>,
    characters: List<Character>,
    scenarios: List<Scenario>,
    acts: List<Act>,
    storyLines: List<StoryLine>,
    filters: ProjectFilters,
    onOpenFilters: () -> Unit,
    onClearFilters: () -> Unit,
    selectionMode: Boolean,
    selectedEventIds: Set<String>,
    onEnterSelection: (String) -> Unit,
    onToggleSelected: (String) -> Unit,
    onExitSelection: () -> Unit,
    onMoveEvents: (List<Pair<String, Pair<Float, Float>>>) -> Unit,
    onMoveNote: (String, Float, Float) -> Unit,
    onOpenEvent: (String) -> Unit,
    onOpenNote: (String) -> Unit,
    onCreateEvent: (Float, Float) -> Unit,
    onCreateNote: (Float, Float) -> Unit,
    onDeleteEvents: (List<String>) -> Unit,
    onDuplicateEvents: (List<String>) -> Unit,
    onSetStoryLine: (String) -> Unit,
    onSetAct: (String) -> Unit,
    onConnect: (String, String, ConnectionKind) -> Unit,
    onDeleteConnection: (String) -> Unit,
    onUpdateRelation: (EventRelation) -> Unit,
    onDeleteRelation: (String) -> Unit,
    onArrange: (Float, Float, Float, Float) -> Unit,
    initialView: CanvasLayout.View?,
    onViewChange: (CanvasLayout.View) -> Unit
) {
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val cardW = with(density) { AppDimens.eventCardWidth.toPx() }
    val cardH = with(density) { AppDimens.eventCardHeight.toPx() }
    val noteW = with(density) { AppDimens.noteCardWidth.toPx() }
    val noteH = with(density) { AppDimens.noteCardHeight.toPx() }
    val snap = with(density) { AppDimens.canvasSnap.toPx() }
    val touch = with(density) { 22.dp.toPx() }

    val nav = remember { CanvasNav(initialView) }
    val liveEvents = remember { mutableStateMapOf<String, Offset>() }
    val liveNotes = remember { mutableStateMapOf<String, Offset>() }
    var held by remember { mutableStateOf(emptySet<String>()) }
    var selectedLink by remember { mutableStateOf<String?>(null) }
    var connectFrom by remember { mutableStateOf<String?>(null) }
    var connectKind by remember { mutableStateOf(ConnectionKind.CAUSAL) }
    var pendingDelete by remember { mutableStateOf<List<String>>(emptyList()) }
    var pendingArrange by remember { mutableStateOf(false) }
    var createAt by remember { mutableStateOf<Offset?>(null) }
    var showThreads by rememberSaveable { mutableStateOf(false) }

    val boardNotes = remember(notes) { notes.filter { it.isOnCanvas } }
    val eventsById = remember(events) { events.associateBy { it.id } }
    val people = remember(characters) { characters.associateBy { it.id } }
    val places = remember(scenarios) { scenarios.associate { it.id to it.name } }
    val lineById = remember(storyLines) { storyLines.associateBy { it.id } }
    val links = remember(connections, relations, eventsById) { boardLinks(connections, relations, eventsById) }

    fun eventPos(e: Event) = liveEvents[e.id] ?: Offset(e.canvasX, e.canvasY)
    fun notePos(n: Note) = liveNotes[n.id] ?: Offset(n.canvasX ?: 0f, n.canvasY ?: 0f)
    fun snapTo(v: Float) = (v / snap).roundToInt() * snap

    // La posición provisional se retira cuando la base confirma la nueva: la carta no da un salto.
    LaunchedEffect(events, held) {
        events.forEach { e ->
            if (e.id !in held && liveEvents[e.id] == Offset(e.canvasX, e.canvasY)) liveEvents.remove(e.id)
        }
    }
    LaunchedEffect(notes, held) {
        notes.forEach { n ->
            if (n.id !in held && liveNotes[n.id] == Offset(n.canvasX ?: 0f, n.canvasY ?: 0f)) liveNotes.remove(n.id)
        }
    }

    val eventsRef = rememberUpdatedState(events)
    val notesRef = rememberUpdatedState(boardNotes)
    val linksRef = rememberUpdatedState(links)
    val selectionRef = rememberUpdatedState(selectedEventIds)
    val selectionModeRef = rememberUpdatedState(selectionMode)
    val openEvent by rememberUpdatedState(onOpenEvent)
    val openNote by rememberUpdatedState(onOpenNote)
    val moveEvents by rememberUpdatedState(onMoveEvents)
    val connect by rememberUpdatedState(onConnect)

    fun contentBoxes() = events.map { CanvasLayout.box(it.canvasX, it.canvasY, cardW, cardH) } +
        boardNotes.map { CanvasLayout.box(it.canvasX ?: 0f, it.canvasY ?: 0f, noteW, noteH) }

    BoxWithConstraints(Modifier.fillMaxSize().clipToBounds()) {
        val w = with(density) { maxWidth.toPx() }
        val h = with(density) { maxHeight.toPx() }
        val center = Offset(w / 2f, h / 2f)
        val compact = maxWidth < 420.dp

        fun publish() = onViewChange(CanvasLayout.View(nav.scale, nav.pan.x, nav.pan.y))
        fun fit() {
            val bounds = CanvasLayout.bounds(contentBoxes()) ?: return
            val bottom = with(density) { 76.dp.toPx() }
            val top = with(density) { 44.dp.toPx() }
            val view = CanvasLayout.fit(bounds, w, h - bottom - top, with(density) { 20.dp.toPx() }, MinScale)
            nav.scale = view.scale
            nav.pan = Offset(view.panX, view.panY + top)
            publish()
        }

        val empty = events.isEmpty() && boardNotes.isEmpty()
        // Primer encuadre, y también después de ordenar, ya con las posiciones guardadas.
        LaunchedEffect(empty, events) { if (!empty && !nav.placed) { nav.placed = true; fit() } }

        fun createEventAt(world: Offset) {
            val occupied = events.map { eventPos(it).let { p -> CanvasPlacement.Rect(p.x, p.y, cardW, cardH) } } +
                boardNotes.map { notePos(it).let { p -> CanvasPlacement.Rect(p.x, p.y, noteW, noteH) } }
            val (x, y) = CanvasPlacement.findFree(world.x - cardW / 2, world.y - cardH / 2, cardW, cardH, occupied)
            onCreateEvent(snapTo(x), snapTo(y))
        }

        Box(
            Modifier.fillMaxSize().pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val world = nav.toWorld(down.position)
                    val hit = eventsRef.value.asReversed().firstOrNull {
                        val p = eventPos(it); world.x in p.x..(p.x + cardW) && world.y in p.y..(p.y + cardH)
                    }?.let { CanvasHit.EventHit(it.id) } ?: notesRef.value.asReversed().firstOrNull {
                        val p = notePos(it); world.x in p.x..(p.x + noteW) && world.y in p.y..(p.y + noteH)
                    }?.let { CanvasHit.NoteHit(it.id) }

                    var lastPosition = down.position
                    var lastCentroid = down.position
                    var lastSpan = 0f
                    var lastCount = 1
                    var total = Offset.Zero
                    var dragging = false
                    var panning = false
                    var longPressed = false
                    val timeout = viewConfiguration.longPressTimeoutMillis
                    var lastTime = down.uptimeMillis

                    fun drop() {
                        val moved = held
                        val changes = moved.mapNotNull { id ->
                            liveEvents[id]?.let { p ->
                                val target = Offset(snapTo(p.x), snapTo(p.y))
                                liveEvents[id] = target
                                id to (target.x to target.y)
                            }
                        }
                        if (changes.isNotEmpty()) moveEvents(changes)
                        moved.forEach { id ->
                            liveNotes[id]?.let { p ->
                                val target = Offset(snapTo(p.x), snapTo(p.y))
                                liveNotes[id] = target
                                onMoveNote(id, target.x, target.y)
                            }
                        }
                        held = emptySet()
                    }

                    while (true) {
                        val waiting = !longPressed && !dragging && !panning && hit !is CanvasHit.NoteHit
                        val remaining = timeout - (lastTime - down.uptimeMillis)
                        val event = if (waiting && remaining > 0L) {
                            withTimeoutOrNull(remaining) { awaitPointerEvent(PointerEventPass.Main) }
                        } else {
                            awaitPointerEvent(PointerEventPass.Main)
                        }
                        if (event == null) {
                            longPressed = true
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            selectedLink = null
                            if (hit is CanvasHit.EventHit) {
                                connectFrom = null
                                if (selectionModeRef.value) onToggleSelected(hit.id) else onEnterSelection(hit.id)
                            } else {
                                createAt = down.position
                            }
                            lastTime = down.uptimeMillis + timeout
                            continue
                        }
                        lastTime = event.changes.maxOfOrNull { it.uptimeMillis } ?: lastTime
                        val pressed = event.changes.filter { it.pressed }

                        if (pressed.isEmpty()) {
                            if (dragging || panning) {
                                drop()
                                publish()
                            } else if (!longPressed) when (hit) {
                                is CanvasHit.EventHit -> {
                                    selectedLink = null
                                    val from = connectFrom
                                    when {
                                        from != null -> {
                                            if (from != hit.id) connect(from, hit.id, connectKind)
                                            connectFrom = null
                                            onExitSelection()
                                        }
                                        selectionModeRef.value -> onToggleSelected(hit.id)
                                        else -> openEvent(hit.id)
                                    }
                                }
                                is CanvasHit.NoteHit -> if (!selectionModeRef.value) openNote(hit.id)
                                null -> {
                                    val link = linksRef.value.firstOrNull { l ->
                                        curveFor(eventPos(l.source), eventPos(l.target), cardW, cardH)
                                            .distanceTo(world) * nav.scale < touch
                                    }
                                    connectFrom = null
                                    selectedLink = link?.id?.takeIf { it != selectedLink }
                                    if (selectionModeRef.value) onExitSelection()
                                }
                            }
                            break
                        }

                        if (pressed.size >= 2) {
                            if (dragging) { drop(); dragging = false }
                            panning = true
                            val centroid = (pressed[0].position + pressed[1].position) / 2f
                            val span = (pressed[0].position - pressed[1].position).getDistance()
                            if (lastCount >= 2 && lastSpan > 16f) {
                                nav.zoom((span / lastSpan).coerceIn(0.7f, 1.4f), lastCentroid, centroid)
                            }
                            lastCentroid = centroid
                            lastSpan = span
                            lastCount = pressed.size
                            pressed.forEach { it.consume() }
                            continue
                        }

                        val change = pressed.first()
                        if (lastCount != 1) {
                            lastCount = 1
                            lastPosition = change.position
                            change.consume()
                            continue
                        }
                        val delta = change.position - lastPosition
                        lastPosition = change.position
                        total += delta
                        if (!dragging && !panning && total.getDistance() > viewConfiguration.touchSlop) {
                            if (hit == null) {
                                panning = true
                            } else {
                                dragging = true
                                held = when (hit) {
                                    is CanvasHit.EventHit ->
                                        if (hit.id in selectionRef.value) selectionRef.value else setOf(hit.id)
                                    is CanvasHit.NoteHit -> setOf(hit.id)
                                }
                            }
                        }
                        if (dragging) {
                            change.consume()
                            val step = delta / nav.scale
                            if (hit is CanvasHit.NoteHit) {
                                notesRef.value.find { it.id == hit.id }?.let { liveNotes[it.id] = notePos(it) + step }
                            } else {
                                eventsRef.value.forEach { if (it.id in held) liveEvents[it.id] = eventPos(it) + step }
                            }
                        } else if (panning) {
                            change.consume()
                            nav.pan += delta
                        }
                    }
                }
            }
        ) {
            CanvasBackdrop(
                nav = nav,
                events = events,
                storyLines = if (showThreads) storyLines.filter { it.visible } else emptyList(),
                links = links,
                selectedLink = selectedLink,
                cardW = cardW,
                cardH = cardH,
                position = ::eventPos
            )

            val band by remember { derivedStateOf { CanvasProgressiveInfo.band(nav.scale) } }
            val shown by remember(events, boardNotes, w, h) {
                derivedStateOf {
                    // Un margen de media pantalla evita que las cartas aparezcan de golpe al desplazar.
                    val a = nav.toWorld(Offset(-w / 2, -h / 2))
                    val b = nav.toWorld(Offset(w * 1.5f, h * 1.5f))
                    val view = CanvasLayout.Box(a.x, a.y, b.x, b.y)
                    val ids = HashSet<String>()
                    events.forEach { e -> val p = eventPos(e); if (CanvasLayout.box(p.x, p.y, cardW, cardH).intersects(view)) ids += e.id }
                    boardNotes.forEach { n -> val p = notePos(n); if (CanvasLayout.box(p.x, p.y, noteW, noteH).intersects(view)) ids += n.id }
                    ids
                }
            }
            fun Modifier.placed(position: () -> Offset) = graphicsLayer {
                val p = position() * nav.scale + nav.pan
                translationX = p.x
                translationY = p.y
                scaleX = nav.scale
                scaleY = nav.scale
                transformOrigin = TransformOrigin(0f, 0f)
            }
            boardNotes.forEach { note ->
                if (note.id in shown) key(note.id) {
                    NoteBoardCard(note, note.id in held, { onOpenNote(note.id) }, Modifier.placed { notePos(note) })
                }
            }
            events.forEach { event ->
                if (event.id in shown) key(event.id) {
                    EventBoardCard(
                        event = event,
                        people = remember(event.characterIds, people) { event.characterIds.mapNotNull(people::get) },
                        place = event.scenarioId?.let(places::get),
                        lines = remember(event.storyLineIds, lineById) { event.storyLineIds.mapNotNull(lineById::get) },
                        band = band,
                        selected = event.id in selectedEventIds,
                        source = connectFrom == event.id,
                        lifted = event.id in held,
                        onOpen = { onOpenEvent(event.id) },
                        modifier = Modifier.placed { eventPos(event) }
                    )
                }
            }
        }

        if (empty) {
            if (filters.isActive) {
                EmptyState(
                    title = "Ningún acontecimiento coincide",
                    body = "Quita los filtros para volver a ver el tablero completo.",
                    actionLabel = "Quitar filtros",
                    onAction = onClearFilters,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                EmptyState(
                    title = "Un tablero para pensar",
                    body = "Coloca acontecimientos y notas donde quieras y únelos con hilos. Mantén pulsado cualquier punto para crear ahí.",
                    actionLabel = "Crear acontecimiento",
                    onAction = { createEventAt(nav.toWorld(center)) },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        createAt?.let { at ->
            Box(Modifier.offset { IntOffset(at.x.roundToInt(), at.y.roundToInt()) }.size(1.dp)) {
                DropdownMenu(expanded = true, onDismissRequest = { createAt = null }) {
                    DropdownMenuItem(
                        text = { Text("Acontecimiento aquí") },
                        leadingIcon = { Icon(Icons.Outlined.Add, null) },
                        onClick = { createAt = null; createEventAt(nav.toWorld(at)) }
                    )
                    DropdownMenuItem(
                        text = { Text("Nota aquí") },
                        leadingIcon = { Icon(Icons.AutoMirrored.Outlined.Notes, null) },
                        onClick = {
                            createAt = null
                            val p = nav.toWorld(at)
                            onCreateNote(snapTo(p.x - noteW / 2), snapTo(p.y - noteH / 2))
                        }
                    )
                }
            }
        }

        Column(
            Modifier.align(Alignment.TopEnd).padding(horizontal = AppDimens.spaceXs, vertical = 4.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FloatingPanel { FilterActionButton(filters, onOpenFilters, onClearFilters) }
            if (!empty && events.size + boardNotes.size >= 6 && !selectionMode) {
                Minimap(
                    nav = nav, events = events, notes = boardNotes,
                    cardW = cardW, cardH = cardH, noteW = noteW, noteH = noteH,
                    viewW = w, viewH = h, position = ::eventPos, notePosition = ::notePos,
                    onMoved = ::publish
                )
            }
        }

        val single = selectedEventIds.singleOrNull()?.let(eventsById::get)
        val link = links.find { it.id == selectedLink }
        Column(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(AppDimens.spaceSm),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            when {
                connectFrom != null -> ConnectBar(
                    kind = connectKind,
                    title = eventsById[connectFrom]?.title.orEmpty(),
                    onKind = { connectKind = it },
                    onCancel = { connectFrom = null }
                )
                selectedEventIds.isNotEmpty() -> SelectionBar(
                    title = single?.title?.ifBlank { "Sin título" },
                    count = selectedEventIds.size,
                    storyLines = storyLines,
                    acts = acts,
                    onOpen = { single?.let { onOpenEvent(it.id) } },
                    onConnect = { connectFrom = single?.id },
                    onDuplicate = { onDuplicateEvents(selectedEventIds.toList()) },
                    onDelete = { pendingDelete = selectedEventIds.toList() },
                    onStoryLine = onSetStoryLine,
                    onAct = onSetAct,
                    onClose = onExitSelection
                )
                link != null -> LinkBar(
                    link = link,
                    onType = { type: EventRelationType -> link.relation?.let { onUpdateRelation(it.copy(type = type)) } },
                    onDelete = {
                        link.relation?.let { onDeleteRelation(it.id) }
                        link.connection?.let { onDeleteConnection(it.id) }
                        selectedLink = null
                    },
                    onClose = { selectedLink = null }
                )
                else -> Box(Modifier.fillMaxWidth()) {
                    if (!empty) {
                        ViewControls(
                            nav = nav,
                            compact = compact,
                            showThreads = showThreads,
                            onToggleThreads = { showThreads = !showThreads },
                            onZoom = { nav.zoom(it, center, center); publish() },
                            onFit = ::fit,
                            onArrange = { pendingArrange = true },
                            modifier = Modifier.align(Alignment.BottomStart).widthIn(max = 420.dp)
                        )
                    }
                    Column(
                        Modifier.align(Alignment.BottomEnd),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(AppDimens.spaceXs)
                    ) {
                        SmallFloatingActionButton(
                            onClick = {
                                val p = nav.toWorld(center)
                                onCreateNote(snapTo(p.x - noteW / 2), snapTo(p.y - noteH / 2))
                            },
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        ) { Icon(Icons.AutoMirrored.Outlined.Notes, contentDescription = "Nueva nota") }
                        FloatingActionButton(
                            onClick = { createEventAt(nav.toWorld(center)) },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ) { Icon(Icons.Outlined.Add, contentDescription = "Crear acontecimiento") }
                    }
                }
            }
        }
    }

    if (pendingDelete.isNotEmpty()) {
        val n = pendingDelete.size
        ConfirmDialog(
            title = if (n == 1) "¿Eliminar este acontecimiento?" else "¿Eliminar $n acontecimientos?",
            message = "Saldrá del lienzo, la cronología y el guion, junto con sus conexiones. Puedes deshacerlo mientras la historia siga abierta.",
            onConfirm = {
                onDeleteEvents(pendingDelete)
                pendingDelete = emptyList()
                connectFrom = null
                onExitSelection()
            },
            onDismiss = { pendingDelete = emptyList() }
        )
    }
    if (pendingArrange) {
        ConfirmDialog(
            title = "¿Ordenar el tablero por actos?",
            message = "Las cartas se colocarán en filas, acto por acto y en orden cronológico. Las notas no se mueven. Puedes deshacerlo.",
            confirmLabel = "Ordenar",
            destructive = false,
            onConfirm = {
                pendingArrange = false
                nav.placed = false
                onArrange(cardW, cardH, cardW * 0.28f, cardH * 0.42f)
            },
            onDismiss = { pendingArrange = false }
        )
    }
}

internal fun boardLinks(
    connections: List<Connection>,
    relations: List<EventRelation>,
    events: Map<String, Event>
): List<BoardLink> {
    val fromRelations = relations.mapNotNull { r ->
        BoardLink(r.id, events[r.sourceEventId] ?: return@mapNotNull null, events[r.targetEventId] ?: return@mapNotNull null, relation = r)
    }
    val fromConnections = connections.mapNotNull { c ->
        // Si la pareja ya tiene una relación con nombre, dibujar además el hilo simple la taparía.
        if (EventRelations.coversVisual(c.sourceEventId, c.targetEventId, relations)) return@mapNotNull null
        BoardLink(c.id, events[c.sourceEventId] ?: return@mapNotNull null, events[c.targetEventId] ?: return@mapNotNull null, connection = c)
    }
    return fromConnections + fromRelations
}

internal data class BoardLink(
    val id: String,
    val source: Event,
    val target: Event,
    val connection: Connection? = null,
    val relation: EventRelation? = null
) {
    val label: String get() = relation?.type?.label ?: if (connection?.type == ConnectionKind.CAUSAL) "Causa" else "Unión"
}

/** Encuadre: se lee solo al dibujar, así que mover el tablero no recompone nada. */
internal class CanvasNav(initial: CanvasLayout.View?) {
    var scale by mutableStateOf(initial?.scale ?: 1f)
    var pan by mutableStateOf(initial?.let { Offset(it.panX, it.panY) } ?: Offset(48f, 72f))
    var placed = initial != null

    fun toWorld(screen: Offset): Offset = (screen - pan) / scale

    fun zoom(factor: Float, from: Offset, to: Offset) {
        val next = (scale * factor).coerceIn(MinScale, MaxScale)
        val p = CanvasNavTransform.panForZoomAround(pan.x, pan.y, scale, next, from.x, from.y, to.x, to.y)
        pan = Offset(p.x, p.y)
        scale = next
    }
}
