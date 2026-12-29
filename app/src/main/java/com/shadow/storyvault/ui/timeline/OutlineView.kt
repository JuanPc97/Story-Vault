package com.shadow.storyvault.ui.timeline

import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.shadow.storyvault.data.model.Act
import com.shadow.storyvault.data.model.Character
import com.shadow.storyvault.data.model.Event
import com.shadow.storyvault.data.model.Scenario
import com.shadow.storyvault.data.model.StoryLine
import com.shadow.storyvault.ui.components.AvatarStack
import com.shadow.storyvault.ui.components.EventBadge
import com.shadow.storyvault.ui.components.Tag
import com.shadow.storyvault.ui.components.ThreadDots
import com.shadow.storyvault.ui.components.VaultCard
import com.shadow.storyvault.ui.components.plural
import com.shadow.storyvault.ui.theme.AppDimens
import com.shadow.storyvault.ui.theme.LocalDarkTheme
import com.shadow.storyvault.ui.theme.NarrativePalette
import com.shadow.storyvault.ui.theme.StoryType

/** Lectura vertical: qué pasa, en orden, acto por acto. */
@Composable
fun OutlineView(
    ordered: List<Event>,
    storyLines: List<StoryLine>,
    acts: List<Act>,
    characters: List<Character>,
    scenarios: List<Scenario>,
    onOpenEvent: (String) -> Unit,
    onMoveOrder: (String, Int) -> Unit,
    onMoveToAct: (String, String) -> Unit,
    onCreateEvent: (String?) -> Unit,
    state: LazyListState
) {
    val people = remember(characters) { characters.associateBy { it.id } }
    val places = remember(scenarios) { scenarios.associate { it.id to it.name } }
    // Se respeta el orden real: si los actos están mezclados, se ve la mezcla en vez de taparla.
    val runs = remember(ordered, acts) { outlineRuns(ordered, acts) }
    LazyColumn(
        state = state,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = AppDimens.spaceMd, end = AppDimens.spaceMd, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        runs.forEachIndexed { runIndex, run ->
            item(key = "acto-$runIndex-${run.act?.id}") {
                Row(
                    Modifier.fillMaxWidth().padding(top = if (runIndex == 0) 4.dp else 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FlowRow(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp), itemVerticalAlignment = Alignment.CenterVertically) {
                        Text(
                            run.act?.name ?: "Sin acto",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.semantics { heading() }
                        )
                        Text(
                            if (run.events.isEmpty()) "vacío" else plural(run.events.size, "acontecimiento", "acontecimientos"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (run.act != null) {
                        IconButton(onClick = { onCreateEvent(run.act.id) }) {
                            Icon(Icons.Outlined.Add, "Añadir en ${run.act.name}", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
            itemsIndexed(run.events, key = { _, e -> e.id }) { offset, event ->
                val index = run.start + offset
                OutlineRow(
                    event = event,
                    number = index + 1,
                    lines = storyLines.filter { it.id in event.storyLineIds },
                    people = event.characterIds.mapNotNull(people::get),
                    place = event.scenarioId?.let(places::get),
                    otherActs = acts.filter { it.id != event.actId },
                    onOpen = { onOpenEvent(event.id) },
                    onUp = if (index > 0) ({ onMoveOrder(event.id, index - 1) }) else null,
                    onDown = if (index < ordered.lastIndex) ({ onMoveOrder(event.id, index + 1) }) else null,
                    onMoveToAct = { onMoveToAct(event.id, it) },
                    modifier = Modifier.animateItem()
                )
            }
        }
    }
}

internal data class OutlineRun(val act: Act?, val start: Int, val events: List<Event>)

/** Tramos consecutivos del mismo acto, más los actos que todavía no tienen nada. */
internal fun outlineRuns(ordered: List<Event>, acts: List<Act>): List<OutlineRun> {
    val byId = acts.associateBy { it.id }
    val runs = mutableListOf<OutlineRun>()
    var start = 0
    for (i in 1..ordered.size) {
        if (i == ordered.size || ordered[i].actId != ordered[start].actId) {
            runs += OutlineRun(byId[ordered[start].actId], start, ordered.subList(start, i).toList())
            start = i
        }
    }
    val used = runs.mapNotNull { it.act?.id }.toSet()
    acts.sortedBy { it.order }.filter { it.id !in used }.forEach { act ->
        val at = runs.indexOfFirst { (it.act?.order ?: Int.MAX_VALUE) > act.order }.let { if (it < 0) runs.size else it }
        runs.add(at, OutlineRun(act, runs.getOrNull(at)?.start ?: ordered.size, emptyList()))
    }
    return runs
}

@Composable
private fun OutlineRow(
    event: Event,
    number: Int,
    lines: List<StoryLine>,
    people: List<Character>,
    place: String?,
    otherActs: List<Act>,
    onOpen: () -> Unit,
    onUp: (() -> Unit)?,
    onDown: (() -> Unit)?,
    onMoveToAct: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var menu by remember { mutableStateOf(false) }
    val spine = NarrativePalette.importanceColor(event.category, event.importance, LocalDarkTheme.current)
    VaultCard(modifier.fillMaxWidth(), onClick = onOpen) {
        Row(Modifier.height(IntrinsicSize.Min)) {
            Box(Modifier.width(4.dp).fillMaxHeight().background(spine))
            Row(Modifier.weight(1f).padding(start = 12.dp, top = 12.dp, bottom = 12.dp)) {
                EventBadge(event, size = 34.dp)
                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                    Text(
                        event.title.ifBlank { "Sin título" }, style = StoryType.subtitle,
                        maxLines = 2, overflow = TextOverflow.Ellipsis
                    )
                    if (event.summary.isNotBlank()) {
                        Text(
                            event.summary, style = StoryType.excerpt,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2, overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                    if (lines.isNotEmpty() || people.isNotEmpty() || !place.isNullOrBlank() || event.developmentText.isNotBlank()) {
                        Row(
                            Modifier.padding(top = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            ThreadDots(lines)
                            AvatarStack(people, size = 22.dp)
                            if (!place.isNullOrBlank()) Tag(place, Modifier.weight(1f, fill = false), icon = Icons.Outlined.Place)
                            if (event.developmentText.isNotBlank()) {
                                Icon(
                                    Icons.Outlined.EditNote, "Con texto escrito", Modifier.height(18.dp),
                                    tint = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                    }
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box {
                    IconButton(onClick = { menu = true }) {
                        Icon(
                            Icons.Outlined.MoreVert, "Mover «${event.title}»",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(
                            text = { Text("Mover antes") }, enabled = onUp != null,
                            leadingIcon = { Icon(Icons.Outlined.KeyboardArrowUp, null) },
                            onClick = { menu = false; onUp?.invoke() }
                        )
                        DropdownMenuItem(
                            text = { Text("Mover después") }, enabled = onDown != null,
                            leadingIcon = { Icon(Icons.Outlined.KeyboardArrowDown, null) },
                            onClick = { menu = false; onDown?.invoke() }
                        )
                        if (otherActs.isNotEmpty()) HorizontalDivider()
                        otherActs.forEach { act ->
                            DropdownMenuItem(
                                text = { Text("Llevar a ${act.name}") },
                                onClick = { menu = false; onMoveToAct(act.id) }
                            )
                        }
                    }
                }
                Spacer(Modifier.weight(1f))
                Text(
                    number.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 10.dp)
                )
            }
        }
    }
}
