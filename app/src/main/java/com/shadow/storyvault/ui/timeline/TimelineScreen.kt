package com.shadow.storyvault.ui.timeline

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.shadow.storyvault.data.model.Act
import com.shadow.storyvault.data.model.Event
import com.shadow.storyvault.data.model.StoryLine
import com.shadow.storyvault.domain.EventTypeKind
import com.shadow.storyvault.domain.ProjectFilters
import com.shadow.storyvault.domain.TimelineAutoScroll
import com.shadow.storyvault.ui.components.EmptyState
import com.shadow.storyvault.ui.components.SelectableChip
import com.shadow.storyvault.ui.events.icon
import com.shadow.storyvault.ui.theme.AppDimens
import com.shadow.storyvault.ui.theme.LocalDarkTheme
import com.shadow.storyvault.ui.theme.NarrativePalette
import com.shadow.storyvault.ui.workspace.FilterActionButton
import kotlin.math.roundToInt

private val SlotWidth = 156.dp
private val LaneHeight = 148.dp
private val ActHeaderHeight = 40.dp
private val MarkerY = 18.dp

private data class ActSpan(val name: String, val count: Int)

@Composable
fun TimelineScreen(
    events: List<Event>,
    storyLines: List<StoryLine>,
    acts: List<Act>,
    onOpenEvent: (String) -> Unit,
    onMoveOrder: (String, Int) -> Unit,
    onToggleVisible: (String, Boolean) -> Unit,
    filters: ProjectFilters = ProjectFilters.NONE,
    onOpenFilters: () -> Unit = {},
    onClearFilters: () -> Unit = {},
    hScrollState: androidx.compose.foundation.ScrollState? = null,
    vScrollState: androidx.compose.foundation.ScrollState? = null
) {
    val ordered = remember(events) { events.sortedWith(Event.NarrativeOrder) }
    val indexById = remember(ordered) { ordered.withIndex().associate { it.value.id to it.index } }
    val visibleLines = remember(storyLines) { storyLines.filter { it.visible } }
    val unassigned = remember(ordered) { ordered.filter { it.storyLineIds.isEmpty() } }
    val spans = remember(ordered, acts) { actSpans(ordered, acts) }
    val dark = LocalDarkTheme.current
    val filtersActive = filters.isActive

    var draggingId by remember { mutableStateOf<String?>(null) }
    var dropIndex by remember { mutableIntStateOf(0) }

    if (events.isEmpty()) {
        if (filtersActive) {
            Column(Modifier.fillMaxSize().padding(AppDimens.spaceMd)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FilterActionButton(
                        filters = filters,
                        onOpen = onOpenFilters,
                        onClear = onClearFilters
                    )
                    Text(
                        "Ningún evento coincide con los filtros.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            EmptyState(
                title = "La línea temporal está en silencio",
                body = "Los eventos del lienzo aparecen aquí en orden narrativo. Moverlos aquí no cambia su lugar en el tablero."
            )
        }
        return
    }

    val contentWidth = SlotWidth * ordered.size + 24.dp

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = AppDimens.spaceMd, vertical = AppDimens.spaceXs),
            horizontalArrangement = Arrangement.spacedBy(AppDimens.spaceXs),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterActionButton(
                filters = filters,
                onOpen = onOpenFilters,
                onClear = onClearFilters
            )
            storyLines.forEach { line ->
                SelectableChip(
                    selected = line.visible,
                    onClick = { onToggleVisible(line.id, !line.visible) },
                    label = line.name,
                    leadingIcon = if (line.visible) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff
                )
            }
        }

        if (visibleLines.isEmpty() && unassigned.isEmpty()) {
            Text(
                "Todas las líneas están ocultas. Los eventos siguen en el proyecto.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(AppDimens.spaceMd)
            )
        }

        val hScroll = hScrollState ?: rememberScrollState()
        val vScroll = vScrollState ?: rememberScrollState()
        val density = LocalDensity.current
        val edgePx = with(density) { 80.dp.toPx() }
        val minSpeed = with(density) { 72.dp.toPx() }
        val maxSpeed = with(density) { 560.dp.toPx() }
        var pointerViewportX by remember { mutableFloatStateOf(0f) }
        var viewportWidthPx by remember { mutableFloatStateOf(0f) }
        var viewportWindowLeft by remember { mutableFloatStateOf(0f) }

        LaunchedEffect(draggingId) {
            if (draggingId == null) return@LaunchedEffect
            var lastNanos = 0L
            while (true) {
                withFrameNanos { now ->
                    val dt = if (lastNanos == 0L) {
                        0f
                    } else {
                        ((now - lastNanos) / 1_000_000_000f).coerceAtMost(0.048f)
                    }
                    lastNanos = now
                    val speed = TimelineAutoScroll.speedPxPerSec(
                        pointerX = pointerViewportX,
                        viewportWidth = viewportWidthPx,
                        edgePx = edgePx,
                        minSpeed = minSpeed,
                        maxSpeed = maxSpeed
                    )
                    if (dt > 0f && speed != 0f) {
                        hScroll.dispatchRawDelta(speed * dt)
                    }
                }
            }
        }

        Column(
            Modifier
                .weight(1f)
                .verticalScroll(vScroll)
                .padding(bottom = AppDimens.spaceMd)
        ) {
            Box(
                Modifier
                    .horizontalScroll(hScroll)
                    .padding(horizontal = AppDimens.spaceMd)
            ) {
                ActHeaderRow(spans = spans, contentWidth = contentWidth)
            }

            visibleLines.forEach { line ->
                StoryLaneBlock(
                    title = line.name.uppercase(),
                    subtitle = null,
                    lineColor = Color(line.color),
                    ordered = ordered,
                    indexById = indexById,
                    contentWidth = contentWidth,
                    belongs = { line.id in it.storyLineIds },
                    dark = dark,
                    hScroll = hScroll,
                    draggingId = draggingId,
                    dropIndex = dropIndex,
                    pointerViewportX = pointerViewportX,
                    viewportWindowLeft = viewportWindowLeft,
                    onViewportInWindow = { left, width ->
                        viewportWindowLeft = left
                        viewportWidthPx = width
                    },
                    onPointerViewportX = { pointerViewportX = it },
                    onDraggingId = { draggingId = it },
                    onDropIndex = { dropIndex = it },
                    onOpenEvent = onOpenEvent,
                    onMoveOrder = onMoveOrder
                )
            }
            if (unassigned.isNotEmpty()) {
                StoryLaneBlock(
                    title = "SIN LÍNEA — EVENTOS PENDIENTES",
                    subtitle = "Todavía necesitan una línea argumental. No se asignan solos.",
                    lineColor = MaterialTheme.colorScheme.tertiary,
                    ordered = ordered,
                    indexById = indexById,
                    contentWidth = contentWidth,
                    belongs = { it.storyLineIds.isEmpty() },
                    dark = dark,
                    hScroll = hScroll,
                    draggingId = draggingId,
                    dropIndex = dropIndex,
                    pointerViewportX = pointerViewportX,
                    viewportWindowLeft = viewportWindowLeft,
                    onViewportInWindow = { left, width ->
                        viewportWindowLeft = left
                        viewportWidthPx = width
                    },
                    onPointerViewportX = { pointerViewportX = it },
                    onDraggingId = { draggingId = it },
                    onDropIndex = { dropIndex = it },
                    onOpenEvent = onOpenEvent,
                    onMoveOrder = onMoveOrder,
                    pending = true
                )
            }
        }

        Text(
            "Orden temporal del relato. El lienzo no se mueve. Mantén pulsado para arrastrar; las flechas mueven de uno en uno.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = AppDimens.spaceMd, vertical = AppDimens.spaceXs)
        )
    }
}

@Composable
private fun StoryLaneBlock(
    title: String,
    subtitle: String?,
    lineColor: Color,
    ordered: List<Event>,
    indexById: Map<String, Int>,
    contentWidth: Dp,
    belongs: (Event) -> Boolean,
    dark: Boolean,
    hScroll: androidx.compose.foundation.ScrollState,
    draggingId: String?,
    dropIndex: Int,
    pointerViewportX: Float,
    viewportWindowLeft: Float,
    onViewportInWindow: (Float, Float) -> Unit,
    onPointerViewportX: (Float) -> Unit,
    onDraggingId: (String?) -> Unit,
    onDropIndex: (Int) -> Unit,
    onOpenEvent: (String) -> Unit,
    onMoveOrder: (String, Int) -> Unit,
    pending: Boolean = false
) {
    val pendingBg = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.35f)
    Column(
        Modifier
            .fillMaxWidth()
            .then(if (pending) Modifier.background(pendingBg) else Modifier)
            .padding(horizontal = AppDimens.spaceMd, vertical = AppDimens.spaceXs)
    ) {
        Text(
            title,
            style = MaterialTheme.typography.titleSmall,
            color = lineColor,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        if (subtitle != null) {
            Text(
                subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 4.dp)
            )
        }
        Box(
            Modifier
                .fillMaxWidth()
                .height(LaneHeight)
                .onGloballyPositioned { coords ->
                    onViewportInWindow(coords.positionInWindow().x, coords.size.width.toFloat())
                }
                .horizontalScroll(hScroll)
        ) {
            Box(
                Modifier
                    .width(contentWidth)
                    .fillMaxHeight()
            ) {
                LaneTrack(
                    ordered = ordered,
                    lineColor = lineColor,
                    belongs = belongs,
                    dark = dark,
                    dropIndex = if (draggingId != null) dropIndex else null,
                    modifier = Modifier.fillMaxSize()
                )
                val liveScroll = if (draggingId != null) hScroll.value.toFloat() else 0f
                val lastIndex = ordered.lastIndex
                ordered.forEach { event ->
                    if (!belongs(event)) return@forEach
                    val index = indexById[event.id] ?: return@forEach
                    key(event.id) {
                        Box(
                            Modifier
                                .offset(x = SlotWidth * index)
                                .width(SlotWidth),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            TimelineEventMark(
                                event = event,
                                index = index,
                                lastIndex = lastIndex,
                                dark = dark,
                                dragging = draggingId == event.id,
                                scrollValue = if (draggingId == event.id) liveScroll else 0f,
                                scrollNow = { hScroll.value.toFloat() },
                                pointerViewportX = pointerViewportX,
                                viewportWindowLeft = viewportWindowLeft,
                                onPointerViewportX = onPointerViewportX,
                                onOpen = { onOpenEvent(event.id) },
                                onMove = { onMoveOrder(event.id, it) },
                                onDragStart = {
                                    onDraggingId(event.id)
                                    onDropIndex(index)
                                },
                                onDragTo = onDropIndex,
                                onDragEnd = { target ->
                                    onDraggingId(null)
                                    if (target != index) onMoveOrder(event.id, target)
                                },
                                onDragCancel = { onDraggingId(null) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActHeaderRow(spans: List<ActSpan>, contentWidth: Dp) {
    Row(
        Modifier
            .width(contentWidth)
            .height(ActHeaderHeight),
        verticalAlignment = Alignment.CenterVertically
    ) {
        spans.forEach { span ->
            Row(
                Modifier.width(SlotWidth * span.count),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier
                        .width(3.dp)
                        .fillMaxHeight()
                        .padding(vertical = 6.dp)
                        .background(
                            MaterialTheme.colorScheme.outline.copy(alpha = 0.7f),
                            RoundedCornerShape(2.dp)
                        )
                )
                Text(
                    span.name.uppercase(),
                    modifier = Modifier.padding(start = 8.dp, end = 12.dp),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun LaneTrack(
    ordered: List<Event>,
    lineColor: Color,
    belongs: (Event) -> Boolean,
    dark: Boolean,
    dropIndex: Int?,
    modifier: Modifier
) {
    val slotPx = SlotWidth
    val insertColor = MaterialTheme.colorScheme.primary
    Canvas(modifier) {
        val y = MarkerY.toPx()
        val slot = slotPx.toPx()
        drawLine(
            color = lineColor.copy(alpha = 0.55f),
            start = Offset(0f, y),
            end = Offset(size.width, y),
            strokeWidth = 3.dp.toPx(),
            cap = StrokeCap.Round
        )
        ordered.forEachIndexed { index, event ->
            if (!belongs(event) || !event.isDuration) return@forEachIndexed
            val color = NarrativePalette.importanceColor(event.category, event.importance, dark)
            val span = event.narrativeSpan
            val startX = slot * index + slot / 2f
            val width = slot * span
            val barH = 8.dp.toPx()
            drawRoundRect(
                color = color.copy(alpha = 0.55f),
                topLeft = Offset(startX, y - barH / 2f),
                size = Size(width, barH),
                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
            )
            drawCircle(color = color, radius = 6.dp.toPx(), center = Offset(startX + width, y))
        }
        if (dropIndex != null) {
            val x = slot * dropIndex + slot / 2f
            drawLine(
                color = insertColor,
                start = Offset(x, 4.dp.toPx()),
                end = Offset(x, size.height - 4.dp.toPx()),
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
private fun TimelineEventMark(
    event: Event,
    index: Int,
    lastIndex: Int,
    dark: Boolean,
    dragging: Boolean,
    scrollValue: Float,
    scrollNow: () -> Float,
    pointerViewportX: Float,
    viewportWindowLeft: Float,
    onPointerViewportX: (Float) -> Unit,
    onOpen: () -> Unit,
    onMove: (Int) -> Unit,
    onDragStart: () -> Unit,
    onDragTo: (Int) -> Unit,
    onDragEnd: (Int) -> Unit,
    onDragCancel: () -> Unit
) {
    val color = NarrativePalette.importanceColor(event.category, event.importance, dark)
    val type = EventTypeKind.fromIds(event.eventTypeIds).firstOrNull()
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val slotPx = with(density) { SlotWidth.toPx() }
    var grabContentX by remember(event.id) { mutableFloatStateOf(0f) }
    var currentDrop by remember(event.id) { mutableIntStateOf(index) }
    val layoutRef = remember { arrayOfNulls<LayoutCoordinates>(1) }
    val viewportLeftRef = remember { floatArrayOf(0f) }
    viewportLeftRef[0] = viewportWindowLeft
    val dragX = if (dragging) scrollValue + pointerViewportX - grabContentX else 0f
    val nextDrop = if (dragging) {
        val visual = index * slotPx + slotPx / 2f + dragX
        (visual / slotPx).roundToInt().coerceIn(0, lastIndex)
    } else currentDrop
    SideEffect {
        if (dragging && nextDrop != currentDrop) {
            currentDrop = nextDrop
            onDragTo(nextDrop)
        }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .alpha(if (dragging) 0.55f else 1f)
            .offset { IntOffset(if (dragging) dragX.roundToInt() else 0, if (dragging) -8 else 0) }
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .onGloballyPositioned { layoutRef[0] = it }
                .pointerInput(event.id, index, lastIndex, slotPx) {
                    var lastViewportX = 0f
                    var grab = 0f
                    detectDragGesturesAfterLongPress(
                        onDragStart = { start ->
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            val windowX = layoutRef[0]?.localToWindow(start)?.x ?: start.x
                            lastViewportX = windowX - viewportLeftRef[0]
                            grab = scrollNow() + lastViewportX
                            grabContentX = grab
                            currentDrop = index
                            onPointerViewportX(lastViewportX)
                            onDragStart()
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            val windowX = layoutRef[0]?.localToWindow(change.position)?.x
                                ?: change.position.x
                            lastViewportX = windowX - viewportLeftRef[0]
                            onPointerViewportX(lastViewportX)
                        },
                        onDragEnd = {
                            val visual = index * slotPx + slotPx / 2f +
                                (scrollNow() + lastViewportX - grab)
                            val target = (visual / slotPx).roundToInt().coerceIn(0, lastIndex)
                            onDragEnd(target)
                        },
                        onDragCancel = {
                            onDragCancel()
                        }
                    )
                }
                .clickable(onClick = onOpen)
        ) {
            Box(
                Modifier.size(AppDimens.minTouch),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    Modifier
                        .size(if (event.isDuration) 16.dp else 12.dp)
                        .background(color, CircleShape)
                )
            }
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (type != null) {
                    Icon(
                        type.icon(),
                        contentDescription = type.label,
                        tint = color,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    event.title.ifBlank { "Sin título" },
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    event.category.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = color,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = { onMove(index - 1) },
                enabled = index > 0,
                modifier = Modifier.size(AppDimens.minTouch)
            ) {
                Icon(Icons.Outlined.ChevronLeft, contentDescription = "Mover antes")
            }
            IconButton(
                onClick = { onMove(index + 1) },
                enabled = index < lastIndex,
                modifier = Modifier.size(AppDimens.minTouch)
            ) {
                Icon(Icons.Outlined.ChevronRight, contentDescription = "Mover después")
            }
        }
    }
}

private fun actSpans(events: List<Event>, acts: List<Act>): List<ActSpan> {
    if (events.isEmpty()) return emptyList()
    val names = events.map { event -> acts.find { it.id == event.actId }?.name ?: "Sin acto" }
    val spans = mutableListOf<ActSpan>()
    var start = 0
    for (i in 1..names.size) {
        if (i == names.size || names[i] != names[start]) {
            spans += ActSpan(names[start], i - start)
            start = i
        }
    }
    return spans
}
