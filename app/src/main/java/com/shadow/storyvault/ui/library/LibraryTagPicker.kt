package com.shadow.storyvault.ui.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.shadow.storyvault.domain.IdeaTags
import com.shadow.storyvault.ui.components.SelectableChip
import com.shadow.storyvault.ui.theme.AppDimens

@Composable
fun LibraryTagPickerDialog(
    title: String,
    tags: List<String>,
    selected: Collection<String>,
    onToggle: (String) -> Unit,
    onDismiss: () -> Unit,
    helper: String? = null,
    onClear: (() -> Unit)? = null
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(AppDimens.spaceSm)) {
                if (!helper.isNullOrBlank()) {
                    Text(
                        helper,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (tags.isEmpty()) {
                    Text(
                        "Todavía no hay etiquetas en la biblioteca.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 120.dp, max = 360.dp),
                        contentPadding = PaddingValues(vertical = AppDimens.spaceXs),
                        verticalArrangement = Arrangement.spacedBy(AppDimens.spaceXs)
                    ) {
                        items(tags, key = { it.lowercase() }) { tag ->
                            val isSelected = selected.any { it.equals(tag, ignoreCase = true) }
                            SelectableChip(
                                selected = isSelected,
                                onClick = { onToggle(tag) },
                                label = IdeaTags.display(tag),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Listo") }
        },
        dismissButton = if (onClear != null && selected.isNotEmpty()) {
            {
                TextButton(onClick = onClear) { Text("Quitar selección") }
            }
        } else {
            null
        }
    )
}
