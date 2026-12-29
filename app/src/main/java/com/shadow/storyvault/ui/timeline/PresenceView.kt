package com.shadow.storyvault.ui.timeline

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.shadow.storyvault.data.model.Act
import com.shadow.storyvault.data.model.Character
import com.shadow.storyvault.data.model.Event
import com.shadow.storyvault.data.model.Secret
import com.shadow.storyvault.ui.components.PersonAvatar
import com.shadow.storyvault.ui.components.SectionHeader
import com.shadow.storyvault.ui.components.plural
import com.shadow.storyvault.ui.theme.AppDimens
import com.shadow.storyvault.ui.theme.Dyes
import com.shadow.storyvault.ui.theme.LocalDarkTheme

private val NameWidth = 128.dp
private val Cell = 34.dp
private val RowHeight = 48.dp

/** Quién está en cada momento. Los huecos largos y los personajes olvidados saltan a la vista. */
@Composable
fun PresenceView(
    ordered: List<Event>,
    acts: List<Act>,
    characters: List<Character>,
    secrets: List<Secret>,
    onOpenEvent: (String) -> Unit,
    onOpenCharacter: (String) -> Unit,
    state: LazyListState
) {
    val dark = LocalDarkTheme.current
    val scroll = rememberScrollState()
    val rows = remember(ordered, characters) {
        characters.map { c -> c to ordered.indices.filter { c.id in ordered[it].characterIds } }
            .sortedWith(compareByDescending<Pair<Character, List<Int>>> { it.second.size }.thenBy { it.first.name })
    }
    val position = remember(ordered) { ordered.withIndex().associate { it.value.id to it.index } }
    val boundaries = remember(ordered) { (1 until ordered.size).filter { ordered[it].actId != ordered[it - 1].actId } }
    val actNames = remember(acts) { acts.associate { it.id to it.name } }
    val grid = MaterialTheme.colorScheme.outlineVariant
    val clue = MaterialTheme.colorScheme.tertiary

    fun Modifier.actLines() = drawBehind {
        boundaries.forEach { i ->
            val x = i * Cell.toPx()
            drawLine(grid, Offset(x, 0f), Offset(x, size.height), 1.dp.toPx())
        }
    }

    LazyColumn(state = state, modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 32.dp)) {
        stickyHeader {
            Row(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background).padding(top = 4.dp)) {
                Text(
                    "Toca un número para abrirlo",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.width(NameWidth).padding(start = AppDimens.spaceMd, end = 6.dp)
                )
                Column(Modifier.horizontalScroll(scroll)) {
                    Row {
                        var start = 0
                        (boundaries + ordered.size).forEach { end ->
                            Text(
                                actNames[ordered[start].actId] ?: "Sin acto",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1, overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.width(Cell * (end - start)).padding(start = 4.dp)
                            )
                            start = end
                        }
                    }
                    Row(Modifier.actLines()) {
                        ordered.forEachIndexed { i, event ->
                            Box(
                                Modifier
                                    .size(Cell, 40.dp)
                                    .clickable(onClickLabel = "Abrir") { onOpenEvent(event.id) }
                                    .semantics { contentDescription = "${i + 1}. ${event.title}" },
                                contentAlignment = Alignment.Center
                            ) {
                                Text("${i + 1}", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
            HorizontalDivider()
        }
        if (rows.isEmpty()) {
            item {
                Text(
                    "Todavía no hay personajes. Al crearlos y asociarlos a los acontecimientos, aquí verás su recorrido.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(AppDimens.spaceMd)
                )
            }
        }
        items(rows, key = { it.first.id }) { (person, seen) ->
            val color = Dyes.of(person.id).ink(dark)
            Row(Modifier.fillMaxWidth().height(RowHeight), verticalAlignment = Alignment.CenterVertically) {
                Row(
                    Modifier.width(NameWidth).height(RowHeight)
                        .clickable { onOpenCharacter(person.id) }
                        .padding(start = AppDimens.spaceMd, end = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PersonAvatar(person.id, person.name, person.imagePath, size = 28.dp)
                    Column {
                        Text(
                            person.name.ifBlank { "Sin nombre" }, style = MaterialTheme.typography.labelLarge,
                            maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            if (seen.isEmpty()) "sin aparecer" else plural(seen.size, "aparición", "apariciones"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1
                        )
                    }
                }
                Box(
                    Modifier.horizontalScroll(scroll).width(Cell * ordered.size).height(RowHeight).actLines().drawBehind {
                        val c = Cell.toPx()
                        val y = size.height / 2
                        if (seen.isNotEmpty()) {
                            drawLine(
                                color.copy(alpha = 0.35f), Offset(c * seen.first() + c / 2, y),
                                Offset(c * seen.last() + c / 2, y), 2.dp.toPx(), StrokeCap.Round
                            )
                        }
                        ordered.indices.forEach { i ->
                            val center = Offset(c * i + c / 2, y)
                            if (i in seen) drawCircle(color, 7.5.dp.toPx(), center)
                            else drawCircle(grid, 1.5.dp.toPx(), center)
                        }
                    }
                )
            }
        }
        val placed = secrets.filter { it.links.isNotEmpty() }
        if (placed.isNotEmpty()) {
            item {
                SectionHeader(
                    "Pistas y revelaciones",
                    Modifier.padding(horizontal = AppDimens.spaceMd).padding(top = 12.dp)
                )
            }
            items(placed, key = { "s-${it.id}" }) { secret ->
                Row(Modifier.fillMaxWidth().height(RowHeight), verticalAlignment = Alignment.CenterVertically) {
                    Row(
                        Modifier.width(NameWidth).padding(start = AppDimens.spaceMd, end = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Outlined.Key, null, Modifier.size(18.dp), tint = clue)
                        Text(
                            secret.title.ifBlank { "Sin título" }, style = MaterialTheme.typography.labelMedium,
                            maxLines = 2, overflow = TextOverflow.Ellipsis
                        )
                    }
                    Box(
                        Modifier.horizontalScroll(scroll).width(Cell * ordered.size).height(RowHeight).actLines()
                            .semantics {
                                contentDescription = "${plural(secret.clueEventIds.size, "pista", "pistas")}, " +
                                    if (secret.revealEventId == null) "sin revelar" else "revelado"
                            }
                            .drawBehind {
                                val c = Cell.toPx()
                                val y = size.height / 2
                                val at = secret.links.mapNotNull { position[it.eventId] }
                                if (at.isNotEmpty()) {
                                    drawLine(
                                        clue.copy(alpha = 0.35f), Offset(c * at.min() + c / 2, y),
                                        Offset(c * at.max() + c / 2, y), 2.dp.toPx()
                                    )
                                }
                                secret.clueEventIds.mapNotNull { position[it] }.forEach { i ->
                                    drawCircle(clue, 4.5.dp.toPx(), Offset(c * i + c / 2, y))
                                }
                                secret.revealEventId?.let { position[it] }?.let { i ->
                                    val center = Offset(c * i + c / 2, y)
                                    val s = 12.dp.toPx()
                                    rotate(45f, center) {
                                        drawRect(clue, Offset(center.x - s / 2, center.y - s / 2), Size(s, s))
                                    }
                                }
                            }
                    )
                }
            }
            item {
                Text(
                    "Punto: pista. Rombo: revelación.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(AppDimens.spaceMd)
                )
            }
        }
    }
}
