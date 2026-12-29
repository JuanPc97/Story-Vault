package com.shadow.storyvault.ui.library

import com.shadow.storyvault.ui.components.VaultSheet
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import com.shadow.storyvault.domain.IdeaCategory
import com.shadow.storyvault.domain.IdeaFilters
import com.shadow.storyvault.domain.IdeaStatus
import com.shadow.storyvault.ui.components.SectionLabel
import com.shadow.storyvault.ui.components.SelectableChip

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LibraryFilterSheet(
    filters: IdeaFilters,
    availableTags: List<String>,
    onChange: (IdeaFilters) -> Unit,
    onOpenTags: () -> Unit,
    onDismiss: () -> Unit
) {
    VaultSheet(
        "Filtrar ideas", onDismiss,
        actions = if (filters.isActive) ({ TextButton(onClick = { onChange(IdeaFilters.NONE) }) { Text("Quitar todo") } }) else null
    ) {
        Column {
            SectionLabel("Categoría")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IdeaCategory.entries.forEach { category ->
                    val on = category.id in filters.categories
                    SelectableChip(
                        on,
                        { onChange(filters.copy(categories = if (on) filters.categories - category.id else filters.categories + category.id)) },
                        category.title, leadingIcon = category.icon
                    )
                }
            }
        }
        Column {
            SectionLabel("Estado")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IdeaStatus.entries.forEach { status ->
                    val on = status.id in filters.statuses
                    SelectableChip(
                        on, { onChange(filters.copy(statuses = if (on) filters.statuses - status.id else filters.statuses + status.id)) },
                        status.label
                    )
                }
                SelectableChip(
                    filters.favoriteOnly, { onChange(filters.copy(favoriteOnly = !filters.favoriteOnly)) }, "Solo favoritas"
                )
            }
        }
        if (availableTags.isNotEmpty()) Column {
            SectionLabel("Etiquetas")
            SelectableChip(filters.tags.isNotEmpty(), onOpenTags, if (filters.tags.isEmpty()) "Elegir etiquetas" else filters.tagsChipLabel)
        }
    }
}
