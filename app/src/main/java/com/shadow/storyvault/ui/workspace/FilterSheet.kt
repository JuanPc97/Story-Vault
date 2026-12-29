package com.shadow.storyvault.ui.workspace

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.Row
import com.shadow.storyvault.data.model.Character
import com.shadow.storyvault.data.model.Scenario
import com.shadow.storyvault.data.model.StoryLine
import com.shadow.storyvault.domain.EventTypeKind
import com.shadow.storyvault.domain.ProjectFilters
import com.shadow.storyvault.ui.components.CompactSelectRow
import com.shadow.storyvault.ui.components.SectionLabel
import com.shadow.storyvault.ui.components.SelectableChip
import com.shadow.storyvault.ui.components.VaultSheet
import com.shadow.storyvault.ui.theme.AppDimens

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FilterSheet(
    filters: ProjectFilters,
    storyLines: List<StoryLine>,
    characters: List<Character>,
    scenarios: List<Scenario>,
    onChange: (ProjectFilters) -> Unit,
    onDismiss: () -> Unit
) {
    var pickingType by remember { mutableStateOf(false) }
    VaultSheet(
        title = "Filtrar",
        subtitle = "Afecta al lienzo y a la cronología. No borra nada.",
        onDismiss = onDismiss,
        actions = {
            if (filters.isActive) TextButton(onClick = { onChange(ProjectFilters.NONE) }) { Text("Limpiar") }
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(AppDimens.spaceSm)) {
            SectionLabel("Trama")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(AppDimens.spaceXs),
                verticalArrangement = Arrangement.spacedBy(AppDimens.spaceXs)
            ) {
                SelectableChip(
                    selected = filters.storyLineIds.isEmpty() && !filters.unassigned,
                    onClick = { onChange(filters.copy(storyLineIds = emptySet(), unassigned = false)) },
                    label = "Todas"
                )
                storyLines.forEach { line ->
                    val selected = line.id in filters.storyLineIds
                    SelectableChip(
                        selected = selected,
                        onClick = {
                            val next = filters.storyLineIds.toMutableSet()
                            if (selected) next.remove(line.id) else next.add(line.id)
                            onChange(filters.copy(storyLineIds = next))
                        },
                        label = line.name
                    )
                }
                SelectableChip(
                    selected = filters.unassigned,
                    onClick = { onChange(filters.copy(unassigned = !filters.unassigned)) },
                    label = "Sin trama"
                )
            }

            SectionLabel("Personaje")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(AppDimens.spaceXs),
                verticalArrangement = Arrangement.spacedBy(AppDimens.spaceXs)
            ) {
                SelectableChip(
                    selected = filters.characterId == null,
                    onClick = { onChange(filters.copy(characterId = null)) },
                    label = "Todos"
                )
                characters.forEach { character ->
                    SelectableChip(
                        selected = filters.characterId == character.id,
                        onClick = {
                            onChange(
                                filters.copy(
                                    characterId = if (filters.characterId == character.id) null else character.id
                                )
                            )
                        },
                        label = character.name.ifBlank { "Sin nombre" }
                    )
                }
            }

            val typeLabel = filters.eventTypeId
                ?.let { EventTypeKind.fromId(it)?.label }
                ?: "Todos"
            CompactSelectRow(
                label = "Tipo de acontecimiento",
                value = typeLabel,
                onClick = { pickingType = !pickingType }
            )
            if (pickingType) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(AppDimens.spaceXs),
                    verticalArrangement = Arrangement.spacedBy(AppDimens.spaceXs)
                ) {
                    SelectableChip(
                        selected = filters.eventTypeId == null,
                        onClick = {
                            onChange(filters.copy(eventTypeId = null))
                            pickingType = false
                        },
                        label = "Todos"
                    )
                    EventTypeKind.entries.forEach { type ->
                        SelectableChip(
                            selected = filters.eventTypeId == type.id,
                            onClick = {
                                onChange(filters.copy(eventTypeId = type.id))
                                pickingType = false
                            },
                            label = type.label
                        )
                    }
                }
            }

            SectionLabel("Lugar")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(AppDimens.spaceXs),
                verticalArrangement = Arrangement.spacedBy(AppDimens.spaceXs)
            ) {
                SelectableChip(
                    selected = filters.scenarioId == null,
                    onClick = { onChange(filters.copy(scenarioId = null)) },
                    label = "Todos"
                )
                scenarios.forEach { scenario ->
                    SelectableChip(
                        selected = filters.scenarioId == scenario.id,
                        onClick = {
                            onChange(
                                filters.copy(
                                    scenarioId = if (filters.scenarioId == scenario.id) null else scenario.id
                                )
                            )
                        },
                        label = scenario.name.ifBlank { "Sin nombre" }
                    )
                }
            }
        }
    }
}

/** Embudo con el número de filtros activos. Mantiene a mano el modo de quitarlos. */
@Composable
fun FilterActionButton(
    filters: ProjectFilters,
    onOpen: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onOpen) {
            BadgedBox(badge = { if (filters.isActive) Badge { Text("${filters.activeCount}") } }) {
                Icon(
                    Icons.Outlined.FilterList,
                    contentDescription = if (filters.isActive) "Filtros: ${filters.activeCount} activos" else "Filtrar",
                    tint = if (filters.isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (filters.isActive) {
            IconButton(onClick = onClear) { Icon(Icons.Outlined.Close, contentDescription = "Limpiar filtros") }
        }
    }
}
