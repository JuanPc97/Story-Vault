package com.shadow.storyvault.ui.timeline

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.shadow.storyvault.data.model.Act
import com.shadow.storyvault.data.model.Character
import com.shadow.storyvault.data.model.Event
import com.shadow.storyvault.data.model.StoryLine
import com.shadow.storyvault.domain.TimelineAutoScroll
import com.shadow.storyvault.ui.components.AvatarStack
import com.shadow.storyvault.ui.components.EventBadge
import com.shadow.storyvault.ui.components.ImportanceTicks
import com.shadow.storyvault.ui.components.threadColor
import com.shadow.storyvault.ui.theme.AppDimens
import com.shadow.storyvault.ui.theme.LocalDarkTheme
import com.shadow.storyvault.ui.theme.StoryType
import kotlin.math.roundToInt

private val Slot = 148.dp
private val ActBand = 30.dp
private val CardHeight = 136.dp
private val ThreadRow = 58.dp
private val KnotY = 40.dp

/** Un hilo del telar. [id] nulo = acontecimientos sin trama asignada. */
private data class Thread(val id: String?, val name: String, val color: Color, val first: Int, val last: Int)

@Composable
fun LoomView(
    ordered: List<Event>,
    storyLines: List<StoryLine>,
    acts: List<Act>,
    characters: List<Character>,
    onOpenEvent: (String) -> Unit,
    onMoveOrder: (String, Int) -> Unit,
    onManageThreads: () -> Unit,
    state: LazyListState
) {
    val dark = LocalDarkTheme.current
    val loose = MaterialTheme.colorScheme.outline
    val threads = remember(ordered, storyLines, dark) {
        val lines = storyLines.filter { it.visible }.map { line ->
            val at = ordered.indices.filter { line.id in ordered[it].storyLineIds }
            Thread(line.id, line.name, line.threadColor(dark), at.firstOrNull() ?: -1, at.lastOrNull() ?: -1)
        }
        val orphans = ordered.indices.filter { ordered[it].storyLineIds.isEmpty() }
        if (orphans.isEmpty()) lines
        else lines + Thread(null, "Sin trama", loose, orphans.first(), orphans.last())
    }
    val people = remember(characters) { characters.associateBy { it.id } }
    val actNames = remember(acts) { acts.associate { it.id to it.name } }
    val hidden = storyLines.count { !it.visible }

    var draggingId by remember { mutableStateOf<String?>(null) }
    var pointerX by remember { mutableFloatStateOf(0f) }
    var viewport by remember { mutableIntStateOf(0) }
    val items by rememberUpdatedState(ordered)
    val move by rememberUpdatedState(onMoveOrder)
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val slotPx = with(density) { Slot.toPx() }

    fun indexAt(x: Float): Int? {
        val visible = state.layoutInfo.visibleItemsInfo
        val start = state.layoutInfo.viewportStartOffset
        return visible.firstOrNull { x + start >= it.offset && x + start < it.offset + it.size }?.index
            ?: if (visible.isNotEmpty() && x + start >= visible.last().offset) visible.last().index else visible.firstOrNull()?.index
    }
    val dropIndex by remember { derivedStateOf { if (draggingId == null) null else indexAt(pointerX) } }

    LaunchedEffect(draggingId) {
        if (draggingId == null) return@LaunchedEffect
        var last = 0L
        while (true) withFrameNanos { now ->
            val dt = if (last == 0L) 0f else ((now - last) / 1e9f).coerceAtMost(0.048f)
            last = now
            val speed = TimelineAutoScroll.speedPxPerSec(
                pointerX, viewport.toFloat(), with(density) { 72.dp.toPx() },
                with(density) { 72.dp.toPx() }, with(density) { 620.dp.toPx() }
            )
            if (dt > 0f && speed != 0f) state.dispatchRawDelta(speed * dt)
        }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 88.dp)) {
        Box(Modifier.fillMaxWidth()) {
            LazyRow(
                state = state,
                contentPadding = PaddingValues(horizontal = AppDimens.spaceMd),
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        viewport = size.width
                        detectDragGesturesAfterLongPress(
                            onDragStart = { start ->
                                if (start.y <= (ActBand + CardHeight).toPx()) {
                                    indexAt(start.x)?.let { i ->
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        pointerX = start.x
                                        draggingId = items.getOrNull(i)?.id
                                    }
                                }
                            },
                            onDrag = { change, _ -> if (draggingId != null) { change.consume(); pointerX = change.position.x } },
                            onDragEnd = {
                                val id = draggingId
                                val target = indexAt(pointerX)
                                draggingId = null
                                if (id != null && target != null && items.getOrNull(target)?.id != id) move(id, target)
                            },
                            onDragCancel = { draggingId = null }
                        )
                    }
            ) {
                itemsIndexed(ordered, key = { _, e -> e.id }) { index, event ->
                    val startsAct = index == 0 || ordered[index - 1].actId != event.actId
                    val from = ordered.indexOfFirst { it.id == draggingId }
                    Column(Modifier.width(Slot).animateItem()) {
                        ActSlice(actNames[event.actId] ?: "Sin acto", startsAct)
                        LoomCard(
                            event = event,
                            number = index + 1,
                            people = event.characterIds.mapNotNull(people::get),
                            dimmed = draggingId == event.id,
                            dropSide = when {
                                draggingId == null || dropIndex != index || from == index -> 0
                                index < from -> -1
                                else -> 1
                            },
                            onOpen = { onOpenEvent(event.id) },
                            onEarlier = if (index > 0) ({ onMoveOrder(event.id, index - 1) }) else null,
                            onLater = if (index < ordered.lastIndex) ({ onMoveOrder(event.id, index + 1) }) else null
                        )
                        ThreadSlice(event, index, threads)
                    }
                }
            }
            // Nombres fijos: siguen a la vista aunque la cronología se desplace.
            Column(Modifier.padding(top = ActBand + CardHeight)) {
                threads.forEach { thread ->
                    Box(Modifier.height(ThreadRow).padding(start = AppDimens.spaceMd, top = 4.dp)) {
                        Text(
                            thread.name,
                            style = MaterialTheme.typography.labelMedium,
                            color = thread.color,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .background(MaterialTheme.colorScheme.background.copy(alpha = 0.88f), RoundedCornerShape(4.dp))
                                .padding(horizontal = 4.dp)
                        )
                    }
                }
            }
            draggingId?.let { id ->
                ordered.find { it.id == id }?.let { event ->
                    Box(
                        Modifier
                            .offset { IntOffset((pointerX - slotPx / 2).roundToInt(), (ActBand.toPx() - 6.dp.toPx()).roundToInt()) }
                            .width(Slot)
                    ) {
                        LoomCard(event, null, event.characterIds.mapNotNull(people::get), lifted = true)
                    }
                }
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = AppDimens.spaceMd),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Mantén pulsada una carta para cambiarla de sitio.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onManageThreads) {
                Text(if (hidden == 0) "Tramas" else "Tramas · $hidden ocultas")
            }
        }
    }
}

@Composable
internal fun ActSlice(name: String, starts: Boolean) {
    val line = MaterialTheme.colorScheme.outline
    Box(
        Modifier
            .fillMaxWidth()
            .height(ActBand)
            .drawBehind {
                drawLine(line, Offset(0f, size.height - 4.dp.toPx()), Offset(size.width, size.height - 4.dp.toPx()), 1.dp.toPx())
                if (starts) drawLine(line, Offset(0f, 6.dp.toPx()), Offset(0f, size.height - 4.dp.toPx()), 2.dp.toPx())
            }
    ) {
        if (starts) {
            Text(
                name,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 8.dp, top = 3.dp)
            )
        }
    }
}

@Composable
private fun LoomCard(
    event: Event,
    number: Int?,
    people: List<Character>,
    dimmed: Boolean = false,
    lifted: Boolean = false,
    dropSide: Int = 0,
    onOpen: () -> Unit = {},
    onEarlier: (() -> Unit)? = null,
    onLater: (() -> Unit)? = null
) {
    val marker = MaterialTheme.colorScheme.primary
    val shape = RoundedCornerShape(AppDimens.radiusMd)
    Box(
        Modifier
            .fillMaxWidth()
            .height(CardHeight)
            .drawBehind {
                if (dropSide != 0) {
                    val x = if (dropSide < 0) 0f else size.width
                    drawLine(marker, Offset(x, 0f), Offset(x, size.height), 4.dp.toPx(), StrokeCap.Round)
                }
            }
            .padding(horizontal = 5.dp, vertical = 4.dp)
            .alpha(if (dimmed) 0.35f else 1f)
    ) {
        Surface(
            shape = shape,
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = if (lifted) 8.dp else 0.dp,
            modifier = Modifier
                .fillMaxSize()
                .clip(shape)
                .border(1.dp, if (lifted) marker else MaterialTheme.colorScheme.outlineVariant, shape)
                .clickable(onClick = onOpen)
                .semantics {
                    customActions = listOfNotNull(
                        onEarlier?.let { CustomAccessibilityAction("Mover antes") { it(); true } },
                        onLater?.let { CustomAccessibilityAction("Mover después") { it(); true } }
                    )
                }
        ) {
            Column(Modifier.padding(9.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    EventBadge(event, size = 26.dp)
                    Spacer(Modifier.weight(1f))
                    if (number != null) {
                        Text(
                            number.toString(),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Text(
                    event.title.ifBlank { "Sin título" },
                    style = StoryType.small,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 6.dp).weight(1f)
                )
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.height(20.dp)) {
                    AvatarStack(people, size = 20.dp, max = 3)
                    Spacer(Modifier.weight(1f))
                    ImportanceTicks(event.importance, event.category)
                }
            }
        }
    }
}

/** El tramo de todos los hilos que pasa bajo un acontecimiento, con un nudo en los suyos. */
@Composable
private fun ThreadSlice(event: Event, index: Int, threads: List<Thread>) {
    val paper = MaterialTheme.colorScheme.background
    val tie = MaterialTheme.colorScheme.outline
    Box(
        Modifier.fillMaxWidth().height(ThreadRow * threads.size).drawBehind {
            val row = ThreadRow.toPx()
            val knot = KnotY.toPx()
            val mine = threads.indices.filter { i ->
                val id = threads[i].id
                if (id == null) event.storyLineIds.isEmpty() else id in event.storyLineIds
            }
            val x = size.width / 2
            // Primero la caída desde la carta, para que los hilos la crucen por encima.
            mine.maxOrNull()?.let {
                drawLine(tie, Offset(x, 0f), Offset(x, row * it + knot), 1.5.dp.toPx())
            }
            threads.forEachIndexed { i, thread ->
                val y = row * i + knot
                drawThread(thread, index, y)
                if (i in mine) {
                    drawCircle(paper, 9.dp.toPx(), Offset(x, y))
                    drawCircle(thread.color, 6.5.dp.toPx(), Offset(x, y))
                    if (event.isDuration) {
                        // Con duración, el nudo se alarga: cuanto más ocupa en el relato, más largo.
                        val reach = (event.narrativeSpan * 7.dp.toPx()).coerceAtMost(size.width * 0.44f)
                        drawLine(thread.color, Offset(x - reach, y), Offset(x + reach, y), 9.dp.toPx(), StrokeCap.Round)
                    }
                }
            }
        }
    )
}

/** Hilo tenso entre el primer y el último nudo; fuera de ese tramo, apenas insinuado. */
private fun DrawScope.drawThread(thread: Thread, index: Int, y: Float) {
    val half = size.width / 2
    fun segment(from: Float, to: Float, live: Boolean) = drawLine(
        color = if (live) thread.color else thread.color.copy(alpha = 0.35f),
        start = Offset(from, y),
        end = Offset(to, y),
        strokeWidth = if (live) 3.dp.toPx() else 1.dp.toPx(),
        pathEffect = if (live) null else PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 6.dp.toPx()))
    )
    if (thread.first < 0) return segment(0f, size.width, false)
    segment(0f, half, index > thread.first && index <= thread.last)
    segment(half, size.width, index >= thread.first && index < thread.last)
}
