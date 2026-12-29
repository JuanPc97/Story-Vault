package com.shadow.storyvault.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import com.shadow.storyvault.data.model.Event
import com.shadow.storyvault.domain.TextMatch

/** Elegir un acontecimiento por título o resumen, en orden cronológico. */
@Composable
fun EventPickerSheet(title: String, events: List<Event>, onPick: (Event) -> Unit, onDismiss: () -> Unit) {
    var query by remember { mutableStateOf("") }
    val found = remember(events, query) {
        val needle = TextMatch.fold(query.trim())
        if (needle.isEmpty()) events
        else events.filter { needle in TextMatch.fold(it.title) || needle in TextMatch.fold(it.summary) }
    }
    VaultSheet(title, onDismiss) {
        if (events.size > 7) SearchField(query, { query = it }, "Buscar acontecimiento")
        if (found.isEmpty()) Text(
            if (events.isEmpty()) "No queda ninguno por elegir." else "Nada coincide con «$query».",
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Column {
            found.forEach { event ->
                VaultRow(
                    event.title.ifBlank { "Sin título" }, subtitle = event.summary, authored = true,
                    leading = { EventBadge(event, size = 32.dp) }, onClick = { onPick(event) }
                )
            }
        }
    }
}
