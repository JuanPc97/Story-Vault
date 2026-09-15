package com.shadow.storyvault.ui.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.shadow.storyvault.domain.IdeaCategory
import com.shadow.storyvault.domain.IdeaFilters
import com.shadow.storyvault.domain.IdeaStatus
import com.shadow.storyvault.domain.IdeaTags
import com.shadow.storyvault.ui.components.SectionLabel
import com.shadow.storyvault.ui.components.SelectableChip
import com.shadow.storyvault.ui.theme.AppDimens

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LibraryFilterSheet(
    filters: IdeaFilters,
    availableTags: List<String>,
    onChange: (IdeaFilters) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = AppDimens.spaceMd)
                .padding(bottom = AppDimens.spaceLg),
            verticalArrangement = Arrangement.spacedBy(AppDimens.spaceSm)
        ) {
            Text("Filtros", style = MaterialTheme.typography.titleLarge)
            Text(
                "Ocultan ideas en la lista. No borran nada.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (filters.isActive) {
                TextButton(onClick = { onChange(IdeaFilters.NONE) }) {
                    Text("Limpiar filtros")
                }
            }

            SectionLabel("Categoría")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(AppDimens.spaceXs),
                verticalArrangement = Arrangement.spacedBy(AppDimens.spaceXs)
            ) {
                SelectableChip(
                    selected = filters.categories.isEmpty(),
                    onClick = { onChange(filters.copy(categories = emptySet())) },
                    label = "Todas"
                )
                IdeaCategory.entries.forEach { category ->
                    val selected = category.id in filters.categories
                    SelectableChip(
                        selected = selected,
                        onClick = {
                            val next = filters.categories.toMutableSet()
                            if (selected) next.remove(category.id) else next.add(category.id)
                            onChange(filters.copy(categories = next))
                        },
                        label = "${category.emoji} ${category.label}"
                    )
                }
            }

            SectionLabel("Estado")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(AppDimens.spaceXs),
                verticalArrangement = Arrangement.spacedBy(AppDimens.spaceXs)
            ) {
                SelectableChip(
                    selected = filters.statuses.isEmpty(),
                    onClick = { onChange(filters.copy(statuses = emptySet())) },
                    label = "Todos"
                )
                IdeaStatus.entries.forEach { status ->
                    val selected = status.id in filters.statuses
                    SelectableChip(
                        selected = selected,
                        onClick = {
                            val next = filters.statuses.toMutableSet()
                            if (selected) next.remove(status.id) else next.add(status.id)
                            onChange(filters.copy(statuses = next))
                        },
                        label = status.label
                    )
                }
            }

            SectionLabel("Favoritas")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(AppDimens.spaceXs)) {
                SelectableChip(
                    selected = !filters.favoriteOnly,
                    onClick = { onChange(filters.copy(favoriteOnly = false)) },
                    label = "Todas"
                )
                SelectableChip(
                    selected = filters.favoriteOnly,
                    onClick = { onChange(filters.copy(favoriteOnly = !filters.favoriteOnly)) },
                    label = "Favoritas"
                )
            }

            if (availableTags.isNotEmpty()) {
                SectionLabel("Etiquetas")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(AppDimens.spaceXs),
                    verticalArrangement = Arrangement.spacedBy(AppDimens.spaceXs)
                ) {
                    availableTags.forEach { tag ->
                        val selected = filters.tags.any { it.equals(tag, ignoreCase = true) }
                        SelectableChip(
                            selected = selected,
                            onClick = {
                                val next = filters.tags.toMutableSet()
                                if (selected) {
                                    next.removeAll { it.equals(tag, ignoreCase = true) }
                                } else {
                                    next.add(tag)
                                }
                                onChange(filters.copy(tags = next))
                            },
                            label = IdeaTags.display(tag)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LibraryFilterActionButton(
    filters: IdeaFilters,
    onOpen: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        TextButton(onClick = onOpen) {
            Text(
                filters.chipLabel,
                color = if (filters.isActive) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurface
            )
        }
        if (filters.isActive) {
            TextButton(onClick = onClear) {
                Text("Limpiar filtros")
            }
        }
    }
}
