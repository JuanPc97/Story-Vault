package com.shadow.storyvault.ui.events

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.shadow.storyvault.domain.EventTypeGroup
import com.shadow.storyvault.domain.EventTypeKind
import com.shadow.storyvault.ui.components.SelectableChip
import com.shadow.storyvault.ui.theme.AppDimens

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EventTypePickerBody(
    selectedIds: List<String>,
    onToggle: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier.fillMaxWidth()) {
        EventTypeGroup.entries.forEach { group ->
            val types = EventTypeKind.entries.filter { it.group == group }
            if (types.isEmpty()) return@forEach
            Text(
                group.label,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(bottom = AppDimens.spaceXs, top = AppDimens.spaceSm)
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(AppDimens.spaceXs),
                verticalArrangement = Arrangement.spacedBy(AppDimens.spaceXs),
                modifier = Modifier.fillMaxWidth()
            ) {
                types.forEach { type ->
                    SelectableChip(
                        selected = type.id in selectedIds,
                        onClick = { onToggle(type.id) },
                        label = type.label,
                        leadingIcon = type.icon()
                    )
                }
            }
        }
    }
}
