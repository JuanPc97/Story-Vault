package com.shadow.storyvault.ui.timeline

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.shadow.storyvault.data.model.Act
import com.shadow.storyvault.data.model.Character
import com.shadow.storyvault.data.model.Event
import com.shadow.storyvault.data.model.Scenario
import com.shadow.storyvault.data.model.Secret
import com.shadow.storyvault.data.model.StoryLine
import com.shadow.storyvault.domain.ProjectFilters
import com.shadow.storyvault.ui.components.CreateButton
import com.shadow.storyvault.ui.components.EmptyState
import com.shadow.storyvault.ui.components.Segmented
import com.shadow.storyvault.ui.theme.AppDimens
import com.shadow.storyvault.ui.workspace.FilterActionButton

enum class TimeView(val label: String) { Loom("Telar"), Outline("Escaleta"), Presence("Presencia") }

/**
 * La misma cronología con tres preguntas distintas: cómo se cruzan las tramas (telar), qué pasa
 * después de qué (escaleta) y quién está en cada momento (presencia).
 */
@Composable
fun TimelineScreen(
    view: TimeView,
    onViewChange: (TimeView) -> Unit,
    events: List<Event>,
    storyLines: List<StoryLine>,
    acts: List<Act>,
    characters: List<Character>,
    scenarios: List<Scenario>,
    secrets: List<Secret>,
    onOpenEvent: (String) -> Unit,
    onOpenCharacter: (String) -> Unit,
    onMoveOrder: (String, Int) -> Unit,
    onMoveToAct: (String, String) -> Unit,
    onCreateEvent: (String?) -> Unit,
    onManageThreads: () -> Unit,
    filters: ProjectFilters,
    onOpenFilters: () -> Unit,
    onClearFilters: () -> Unit,
    loomState: LazyListState = rememberLazyListState(),
    outlineState: LazyListState = rememberLazyListState(),
    presenceState: LazyListState = rememberLazyListState()
) {
    val ordered = remember(events) { events.sortedWith(Event.NarrativeOrder) }
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().padding(start = AppDimens.spaceMd, end = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Segmented(
                    TimeView.entries.map { it to it.label }, view, onViewChange, Modifier.weight(1f)
                )
                FilterActionButton(filters, onOpenFilters, onClearFilters)
            }
            when {
                ordered.isEmpty() && filters.isActive -> EmptyState(
                    title = "Ningún acontecimiento coincide",
                    body = "Quita los filtros para volver a ver la cronología completa.",
                    actionLabel = "Quitar filtros",
                    onAction = onClearFilters,
                    modifier = Modifier.fillMaxSize()
                )
                ordered.isEmpty() -> EmptyState(
                    title = "La cronología está por tejer",
                    body = "Añade lo primero que sepas que ocurre, aunque sea el final. Luego podrás ordenarlo.",
                    actionLabel = "Añadir acontecimiento",
                    onAction = { onCreateEvent(null) },
                    modifier = Modifier.fillMaxSize()
                )
                else -> when (view) {
                    TimeView.Loom -> LoomView(
                        ordered, storyLines, acts, characters, onOpenEvent, onMoveOrder, onManageThreads, loomState
                    )
                    TimeView.Outline -> OutlineView(
                        ordered, storyLines, acts, characters, scenarios,
                        onOpenEvent, onMoveOrder, onMoveToAct, onCreateEvent, outlineState
                    )
                    TimeView.Presence -> PresenceView(
                        ordered, acts, characters, secrets, onOpenEvent, onOpenCharacter, presenceState
                    )
                }
            }
        }
        if (ordered.isNotEmpty() && view != TimeView.Presence) {
            CreateButton(
                "Acontecimiento", { onCreateEvent(null) },
                Modifier.align(Alignment.BottomEnd).padding(AppDimens.spaceMd)
            )
        }
    }
}
