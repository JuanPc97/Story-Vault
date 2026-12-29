package com.shadow.storyvault.ui.canvas

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesomeMosaic
import androidx.compose.material.icons.outlined.CenterFocusWeak
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.OpenInFull
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Route
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shadow.storyvault.data.model.Act
import com.shadow.storyvault.data.model.Character
import com.shadow.storyvault.data.model.Event
import com.shadow.storyvault.data.model.Note
import com.shadow.storyvault.data.model.StoryLine
import com.shadow.storyvault.domain.CanvasLayout
import com.shadow.storyvault.domain.CanvasZoomBand
import com.shadow.storyvault.domain.ConnectionKind
import com.shadow.storyvault.domain.EventRelationType
import com.shadow.storyvault.domain.NarrativeMarker
import com.shadow.storyvault.ui.components.AvatarStack
import com.shadow.storyvault.ui.components.EventBadge
import com.shadow.storyvault.ui.components.ImportanceTicks
import com.shadow.storyvault.ui.components.Segmented
import com.shadow.storyvault.ui.components.ThreadDots
import com.shadow.storyvault.ui.components.icon
import com.shadow.storyvault.ui.components.threadColor
import com.shadow.storyvault.ui.theme.AppDimens
import com.shadow.storyvault.ui.theme.LocalDarkTheme
import com.shadow.storyvault.ui.theme.NarrativePalette
import com.shadow.storyvault.ui.theme.StoryType
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/** Hilo entre dos cartas, en coordenadas del tablero. Sale del borde que mira a la otra. */
internal class Curve(val a: Offset, val b: Offset, val c: Offset, val d: Offset) {
    fun at(t: Float): Offset {
        val u = 1 - t
        return a * (u * u * u) + b * (3 * u * u * t) + c * (3 * u * t * t) + d * (t * t * t)
    }

    fun distanceTo(p: Offset): Float = (0..24).minOf { (at(it / 24f) - p).getDistance() }
}

internal fun curveFor(source: Offset, target: Offset, w: Float, h: Float): Curve {
    val from = source + Offset(w / 2, h / 2)
    val to = target + Offset(w / 2, h / 2)
    val dx = to.x - from.x
    val dy = to.y - from.y
    return if (abs(dx) * h > abs(dy) * w) {
        val s = if (dx > 0) 1f else -1f
        val a = from + Offset(s * w / 2, 0f)
        val d = to - Offset(s * w / 2, 0f)
        val pull = (abs(d.x - a.x) * 0.5f).coerceAtLeast(w * 0.18f)
        Curve(a, a + Offset(s * pull, 0f), d - Offset(s * pull, 0f), d)
    } else {
        val s = if (dy > 0) 1f else -1f
        val a = from + Offset(0f, s * h / 2)
        val d = to - Offset(0f, s * h / 2)
        val pull = (abs(d.y - a.y) * 0.5f).coerceAtLeast(h * 0.18f)
        Curve(a, a + Offset(0f, s * pull), d - Offset(0f, s * pull), d)
    }
}

@Composable
internal fun CanvasBackdrop(
    nav: CanvasNav,
    events: List<Event>,
    storyLines: List<StoryLine>,
    links: List<BoardLink>,
    selectedLink: String?,
    cardW: Float,
    cardH: Float,
    position: (Event) -> Offset
) {
    val dark = LocalDarkTheme.current
    val dot = MaterialTheme.colorScheme.outline.copy(alpha = 0.38f)
    val active = MaterialTheme.colorScheme.primary
    val generic = NarrativePalette.connectionColor(dark, false)
    val causal = NarrativePalette.connectionColor(dark, true)
    val relation = NarrativePalette.relationColor(dark)
    val conflict = MaterialTheme.colorScheme.tertiary
    val threads = remember(events, storyLines) {
        storyLines.map { line -> line to events.filter { line.id in it.storyLineIds } }.filter { it.second.size > 1 }
    }
    Canvas(Modifier.fillMaxSize()) {
        // Trama del fondo: puntos cuya separación se dobla al alejar para no emborronar.
        var grid = 32.dp.toPx() * nav.scale
        while (grid < 18.dp.toPx()) grid *= 2
        val dots = ArrayList<Offset>()
        var x = nav.pan.x.mod(grid)
        while (x < size.width) {
            var y = nav.pan.y.mod(grid)
            while (y < size.height) { dots += Offset(x, y); y += grid }
            x += grid
        }
        drawPoints(dots, PointMode.Points, dot, 1.6.dp.toPx(), StrokeCap.Round)

        fun screen(p: Offset) = p * nav.scale + nav.pan
        fun draw(curve: Curve, color: Color, width: Float, effect: PathEffect?, arrow: Boolean, arrowBack: Boolean) {
            val path = Path().apply {
                val a = screen(curve.a); val b = screen(curve.b); val c = screen(curve.c); val d = screen(curve.d)
                moveTo(a.x, a.y)
                cubicTo(b.x, b.y, c.x, c.y, d.x, d.y)
            }
            drawPath(path, color, style = Stroke(width, cap = StrokeCap.Round, pathEffect = effect))
            if (arrow) arrowHead(screen(curve.d), screen(curve.at(0.94f)), color, width)
            if (arrowBack) arrowHead(screen(curve.a), screen(curve.at(0.06f)), color, width)
        }

        val zoomed = nav.scale.coerceIn(0.55f, 1.3f)
        threads.forEachIndexed { i, (line, chain) ->
            val shift = Offset((i - threads.size / 2f) * 7.dp.toPx(), (i - threads.size / 2f) * 7.dp.toPx())
            chain.zipWithNext { a, b ->
                val c = curveFor(position(a), position(b), cardW, cardH)
                draw(
                    Curve(c.a + shift, c.b + shift, c.c + shift, c.d + shift),
                    line.threadColor(dark).copy(alpha = 0.6f), 3.dp.toPx() * zoomed, null, false, false
                )
            }
        }
        links.forEach { link ->
            val selected = link.id == selectedLink
            val type = link.relation?.type
            val color = when {
                selected -> active
                type == EventRelationType.CONFLICT -> conflict
                type != null -> relation
                link.connection?.type == ConnectionKind.CAUSAL -> causal
                else -> generic
            }
            val d = density
            val effect = when {
                type == EventRelationType.FLASHBACK -> PathEffect.dashPathEffect(floatArrayOf(7 * d, 6 * d))
                type == EventRelationType.REFERENCE -> PathEffect.dashPathEffect(floatArrayOf(2 * d, 5 * d))
                link.connection?.type == ConnectionKind.GENERIC -> PathEffect.dashPathEffect(floatArrayOf(5 * d, 5 * d))
                else -> null
            }
            draw(
                curveFor(position(link.source), position(link.target), cardW, cardH),
                color, (if (selected) 3.5f else 1.8f) * d * zoomed, effect,
                arrow = link.connection?.type != ConnectionKind.GENERIC,
                arrowBack = type == EventRelationType.PARALLEL
            )
        }
    }
}

private fun DrawScope.arrowHead(tip: Offset, from: Offset, color: Color, width: Float) {
    val angle = atan2(tip.y - from.y, tip.x - from.x)
    val length = 5.dp.toPx() + width * 1.6f
    val path = Path().apply {
        moveTo(tip.x, tip.y)
        lineTo(tip.x - length * cos(angle - 0.45f), tip.y - length * sin(angle - 0.45f))
        lineTo(tip.x - length * cos(angle + 0.45f), tip.y - length * sin(angle + 0.45f))
        close()
    }
    drawPath(path, color)
}

@Composable
internal fun EventBoardCard(
    event: Event,
    people: List<Character>,
    place: String?,
    lines: List<StoryLine>,
    band: CanvasZoomBand,
    selected: Boolean,
    source: Boolean,
    lifted: Boolean,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val color = NarrativePalette.importanceColor(event.category, event.importance, LocalDarkTheme.current)
    val title = event.title.ifBlank { "Sin título" }
    val far = band == CanvasZoomBand.VERY_FAR
    Surface(
        modifier = modifier.size(AppDimens.eventCardWidth, AppDimens.eventCardHeight).semantics(mergeDescendants = true) {
            contentDescription = title
            onClick("Abrir") { onOpen(); true }
        },
        shape = RoundedCornerShape(10.dp),
        color = if (far) color else colors.surface,
        border = BorderStroke(if (selected || source) 2.5.dp else 1.dp, if (selected || source) colors.primary else colors.outlineVariant),
        shadowElevation = if (lifted) 10.dp else 0.dp
    ) {
        if (far) {
            // De lejos la carta es un bloque de color con un título que aún se puede leer.
            Text(
                title, color = NarrativePalette.onImportance(color),
                style = StoryType.title.copy(fontSize = 25.sp, lineHeight = 29.sp),
                maxLines = 3, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(12.dp)
            )
            return@Surface
        }
        Row {
            Box(Modifier.width(5.dp).fillMaxHeight().background(color))
            Column(Modifier.weight(1f).padding(start = 9.dp, end = 9.dp, top = 9.dp, bottom = 8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        title,
                        style = if (band == CanvasZoomBand.FAR) StoryType.title else StoryType.small.copy(lineHeight = 18.sp),
                        maxLines = if (band == CanvasZoomBand.FAR) 3 else 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    EventBadge(event, size = 24.dp)
                }
                if (band != CanvasZoomBand.FAR && event.summary.isNotBlank()) {
                    Text(
                        event.summary, style = StoryType.excerpt.copy(fontSize = 11.sp, lineHeight = 14.sp),
                        color = colors.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 3.dp)
                    )
                }
                Spacer(Modifier.weight(1f))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (people.isNotEmpty()) AvatarStack(people, size = 20.dp, max = 3)
                    else if (!place.isNullOrBlank() && band != CanvasZoomBand.FAR) {
                        Text(
                            place, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant,
                            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false)
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    NarrativeMarker.fromIds(event.markerIds).take(2).forEach {
                        Icon(it.icon(), it.label, Modifier.size(13.dp), tint = color)
                    }
                    if (event.developmentText.isNotBlank()) {
                        Icon(Icons.Outlined.EditNote, "Con texto escrito", Modifier.size(15.dp), tint = colors.secondary)
                    }
                    ThreadDots(lines, size = 7.dp)
                    ImportanceTicks(event.importance, event.category, height = 9.dp)
                }
            }
        }
    }
}

@Composable
internal fun NoteBoardCard(note: Note, lifted: Boolean, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val title = note.title?.ifBlank { null }
    Surface(
        modifier = modifier.size(AppDimens.noteCardWidth, AppDimens.noteCardHeight).semantics(mergeDescendants = true) {
            contentDescription = "Nota: ${title ?: note.text.take(40)}"
            onClick("Abrir") { onOpen(); true }
        },
        shape = RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp, bottomStart = 3.dp, bottomEnd = 18.dp),
        color = colors.secondaryContainer,
        contentColor = colors.onSecondaryContainer,
        shadowElevation = if (lifted) 10.dp else 0.dp
    ) {
        Column(Modifier.padding(10.dp)) {
            if (title != null) Text(title, style = StoryType.small, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                note.text.ifBlank { "Nota vacía" },
                style = StoryType.excerpt.copy(fontSize = 12.sp, lineHeight = 16.sp),
                maxLines = if (title != null) 4 else 5, overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun FloatingPanel(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 3.dp,
        content = content
    )
}

@Composable
internal fun ViewControls(
    nav: CanvasNav,
    compact: Boolean,
    showThreads: Boolean,
    onToggleThreads: () -> Unit,
    onZoom: (Float) -> Unit,
    onFit: () -> Unit,
    onArrange: () -> Unit,
    modifier: Modifier = Modifier
) {
    FloatingPanel(modifier) {
        Row(Modifier.padding(2.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { onZoom(0.8f) }) { Icon(Icons.Outlined.Remove, "Alejar") }
            if (!compact) Text("${(nav.scale * 100).roundToInt()} %", style = MaterialTheme.typography.labelMedium)
            IconButton(onClick = { onZoom(1.25f) }) { Icon(Icons.Outlined.Add, "Acercar") }
            IconButton(onClick = onFit) { Icon(Icons.Outlined.CenterFocusWeak, "Ver todo el tablero") }
            IconButton(onClick = onToggleThreads) {
                Icon(
                    Icons.Outlined.Route, if (showThreads) "Ocultar hilos de las tramas" else "Mostrar hilos de las tramas",
                    tint = if (showThreads) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                )
            }
            IconButton(onClick = onArrange) { Icon(Icons.Outlined.AutoAwesomeMosaic, "Ordenar por actos") }
        }
    }
}

@Composable
internal fun SelectionBar(
    title: String?,
    count: Int,
    storyLines: List<StoryLine>,
    acts: List<Act>,
    onOpen: () -> Unit,
    onConnect: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    onStoryLine: (String) -> Unit,
    onAct: (String) -> Unit,
    onClose: () -> Unit
) {
    FloatingPanel(Modifier.widthIn(max = 480.dp)) {
        Column(Modifier.padding(start = 14.dp, end = 6.dp, top = 4.dp, bottom = 6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (count == 1) title.orEmpty() else "$count seleccionados",
                    style = if (count == 1) StoryType.subtitle else MaterialTheme.typography.titleSmall,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onClose) { Icon(Icons.Outlined.Close, "Salir de la selección") }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                if (count == 1) {
                    BarAction(Icons.Outlined.OpenInFull, "Abrir", onOpen, Modifier.weight(1f))
                    BarAction(Icons.Outlined.Link, "Unir", onConnect, Modifier.weight(1f))
                } else {
                    MenuAction("Trama", storyLines.map { it.id to it.name }, onStoryLine, Modifier.weight(1f))
                    MenuAction("Acto", acts.map { it.id to it.name }, onAct, Modifier.weight(1f))
                }
                BarAction(Icons.Outlined.ContentCopy, "Duplicar", onDuplicate, Modifier.weight(1f))
                BarAction(Icons.Outlined.Delete, "Eliminar", onDelete, Modifier.weight(1f), danger = true)
            }
            if (count == 1) {
                Text(
                    "Toca otras cartas para seleccionar varias.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun BarAction(icon: ImageVector, label: String, onClick: () -> Unit, modifier: Modifier, danger: Boolean = false) {
    val color = if (danger) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
    Surface(onClick, modifier, shape = RoundedCornerShape(10.dp), color = Color.Transparent) {
        Column(Modifier.padding(vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, null, Modifier.size(22.dp), tint = color)
            Text(label, style = MaterialTheme.typography.labelSmall, color = color, maxLines = 1)
        }
    }
}

@Composable
private fun MenuAction(label: String, options: List<Pair<String, String>>, onPick: (String) -> Unit, modifier: Modifier) {
    var open by remember { mutableStateOf(false) }
    Box(modifier) {
        BarAction(if (label == "Acto") Icons.Outlined.AutoAwesomeMosaic else Icons.Outlined.Route, label, { open = true }, Modifier)
        DropdownMenu(open, { open = false }) {
            options.forEach { (id, name) -> DropdownMenuItem({ Text(name) }, { open = false; onPick(id) }) }
        }
    }
}

@Composable
internal fun ConnectBar(kind: ConnectionKind, title: String, onKind: (ConnectionKind) -> Unit, onCancel: () -> Unit) {
    FloatingPanel(Modifier.widthIn(max = 480.dp)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Toca la carta que quieres unir con «$title»", style = MaterialTheme.typography.titleSmall)
            Segmented(
                listOf(ConnectionKind.CAUSAL to "Una causa la otra", ConnectionKind.GENERIC to "Solo unir"),
                kind, onKind
            )
            TextButton(onClick = onCancel, modifier = Modifier.align(Alignment.End)) { Text("Cancelar") }
        }
    }
}

@Composable
internal fun LinkBar(link: BoardLink, onType: (EventRelationType) -> Unit, onDelete: () -> Unit, onClose: () -> Unit) {
    var open by remember { mutableStateOf(false) }
    FloatingPanel(Modifier.widthIn(max = 480.dp)) {
        Row(Modifier.padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(link.label, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                Text(
                    "${link.source.title} → ${link.target.title}", style = StoryType.excerpt,
                    maxLines = 2, overflow = TextOverflow.Ellipsis
                )
            }
            if (link.relation != null) Box {
                TextButton(onClick = { open = true }) { Text("Tipo") }
                DropdownMenu(open, { open = false }) {
                    EventRelationType.entries.forEach { type ->
                        DropdownMenuItem({ Text(type.label) }, { open = false; onType(type) })
                    }
                }
            }
            IconButton(onClick = onDelete) { Icon(Icons.Outlined.Delete, "Quitar esta unión", tint = MaterialTheme.colorScheme.error) }
            IconButton(onClick = onClose) { Icon(Icons.Outlined.Close, "Cerrar") }
        }
    }
}

@Composable
internal fun Minimap(
    nav: CanvasNav,
    events: List<Event>,
    notes: List<Note>,
    cardW: Float,
    cardH: Float,
    noteW: Float,
    noteH: Float,
    viewW: Float,
    viewH: Float,
    position: (Event) -> Offset,
    notePosition: (Note) -> Offset,
    onMoved: () -> Unit
) {
    val dark = LocalDarkTheme.current
    val noteColor = MaterialTheme.colorScheme.secondary
    val frame = MaterialTheme.colorScheme.primary
    val eventList by rememberUpdatedState(events)
    val noteList by rememberUpdatedState(notes)

    fun world(): CanvasLayout.Box {
        val boxes = eventList.map { val p = position(it); CanvasLayout.box(p.x, p.y, cardW, cardH) } +
            noteList.map { val p = notePosition(it); CanvasLayout.box(p.x, p.y, noteW, noteH) }
        return CanvasLayout.bounds(boxes) ?: CanvasLayout.Box(0f, 0f, 1f, 1f)
    }
    fun scaleFor(b: CanvasLayout.Box, w: Float, h: Float) = min(w / b.width.coerceAtLeast(1f), h / b.height.coerceAtLeast(1f)) * 0.88f

    FloatingPanel {
        Canvas(
            Modifier
                .width(104.dp).height(76.dp)
                .clip(RoundedCornerShape(14.dp))
                .semantics { contentDescription = "Mapa del tablero" }
                .pointerInput(viewW, viewH) {
                    awaitEachGesture {
                        var change = awaitFirstDown()
                        do {
                            val b = world()
                            val s = scaleFor(b, size.width.toFloat(), size.height.toFloat())
                            val x = b.left + b.width / 2 + (change.position.x - size.width / 2f) / s
                            val y = b.top + b.height / 2 + (change.position.y - size.height / 2f) / s
                            nav.pan = Offset(viewW / 2 - x * nav.scale, viewH / 2 - y * nav.scale)
                            change.consume()
                            change = awaitPointerEvent().changes.firstOrNull() ?: break
                        } while (change.pressed)
                        onMoved()
                    }
                }
        ) {
            val b = world()
            val s = scaleFor(b, size.width, size.height)
            fun map(p: Offset) = Offset(
                size.width / 2 + (p.x - b.left - b.width / 2) * s,
                size.height / 2 + (p.y - b.top - b.height / 2) * s
            )
            notes.forEach { drawRect(noteColor.copy(alpha = 0.5f), map(notePosition(it)), Size(noteW * s, noteH * s)) }
            events.forEach {
                drawRect(NarrativePalette.importanceColor(it.category, it.importance, dark), map(position(it)), Size(cardW * s, cardH * s))
            }
            val a = map(nav.toWorld(Offset.Zero))
            val c = map(nav.toWorld(Offset(viewW, viewH)))
            drawRect(frame, a, Size(c.x - a.x, c.y - a.y), style = Stroke(1.5.dp.toPx()))
        }
    }
}
