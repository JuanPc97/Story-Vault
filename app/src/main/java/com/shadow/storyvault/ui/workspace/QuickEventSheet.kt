package com.shadow.storyvault.ui.workspace

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.shadow.storyvault.data.model.Act
import com.shadow.storyvault.data.model.StoryLine
import com.shadow.storyvault.domain.EventTypeKind
import com.shadow.storyvault.ui.components.SectionLabel
import com.shadow.storyvault.ui.components.SelectableChip
import com.shadow.storyvault.ui.components.VaultField
import com.shadow.storyvault.ui.components.VaultSheet
import com.shadow.storyvault.ui.events.EventTypePickerBody
import com.shadow.storyvault.ui.events.icon

private val Common = listOf(
    EventTypeKind.INCIDENT, EventTypeKind.OBSTACLE, EventTypeKind.REVELATION, EventTypeKind.CONFRONTATION,
    EventTypeKind.FIRST_MEETING, EventTypeKind.TWIST, EventTypeKind.CLIMAX, EventTypeKind.RESOLUTION
)

/** Crear sin salir de donde se está: un título basta; lo demás se puede decidir después. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuickEventSheet(
    acts: List<Act>,
    storyLines: List<StoryLine>,
    initialActId: String?,
    onCreate: (NewEvent, develop: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var title by rememberSaveable { mutableStateOf("") }
    var types by rememberSaveable { mutableStateOf(emptyList<String>()) }
    var act by rememberSaveable { mutableStateOf(initialActId) }
    var line by rememberSaveable { mutableStateOf<String?>(null) }
    var allTypes by rememberSaveable { mutableStateOf(false) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }

    fun submit(develop: Boolean) {
        if (title.isBlank() && types.isEmpty()) return
        onCreate(NewEvent(title.trim(), types, act, line), develop)
    }
    val toggle: (String) -> Unit = { id -> types = if (id in types) types - id else types + id }
    val ready = title.isNotBlank() || types.isNotEmpty()

    VaultSheet(
        title = "Nuevo acontecimiento",
        onDismiss = onDismiss,
        footer = {
            OutlinedButton(onClick = { submit(false) }, enabled = ready) { Text("Crear") }
            Button(onClick = { submit(true) }, enabled = ready) { Text("Crear y desarrollar") }
        }
    ) {
        VaultField(
            title, { title = it }, Modifier.focusRequester(focus),
            label = "Qué ocurre", placeholder = "Ej.: Marta encuentra la carta", singleLine = true,
            keyboardOptions = KeyboardOptions(KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { submit(false) })
        )
        if (acts.size > 1) Column {
            SectionLabel("Acto")
            FlowRow(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Arrangement.spacedBy(8.dp)) {
                acts.forEach { SelectableChip(act == it.id, { act = if (act == it.id) null else it.id }, it.name) }
            }
        }
        if (storyLines.size > 1) Column {
            SectionLabel("Trama")
            FlowRow(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Arrangement.spacedBy(8.dp)) {
                storyLines.forEach { SelectableChip(line == it.id, { line = if (line == it.id) null else it.id }, it.name) }
            }
        }
        Column {
            SectionLabel("Tipo")
            if (allTypes) {
                EventTypePickerBody(selectedIds = types, onToggle = toggle)
            } else {
                FlowRow(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Arrangement.spacedBy(8.dp)) {
                    Common.forEach { SelectableChip(it.id in types, { toggle(it.id) }, it.label, leadingIcon = it.icon()) }
                    SelectableChip(false, { allTypes = true }, "Todos", leadingIcon = Icons.Outlined.MoreHoriz)
                }
            }
        }
    }
}
