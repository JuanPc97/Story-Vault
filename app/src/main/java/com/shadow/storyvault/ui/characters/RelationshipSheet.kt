package com.shadow.storyvault.ui.characters

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.SyncAlt
import androidx.compose.material3.Button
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.shadow.storyvault.data.model.Character
import com.shadow.storyvault.data.model.CharacterRelationship
import com.shadow.storyvault.data.model.Event
import com.shadow.storyvault.data.model.RelationshipStage
import com.shadow.storyvault.data.repository.VaultRepository
import com.shadow.storyvault.domain.RelationMap
import com.shadow.storyvault.ui.components.ConfirmDialog
import com.shadow.storyvault.ui.components.EventPickerSheet
import com.shadow.storyvault.ui.components.PersonAvatar
import com.shadow.storyvault.ui.components.SectionLabel
import com.shadow.storyvault.ui.components.SelectableChip
import com.shadow.storyvault.ui.components.VaultCard
import com.shadow.storyvault.ui.components.VaultField
import com.shadow.storyvault.ui.components.VaultSheet
import com.shadow.storyvault.ui.theme.StoryType

/** Qué los une, cómo empezó y en qué acontecimientos cambió. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RelationshipSheet(
    relationship: CharacterRelationship,
    stages: List<RelationshipStage>,
    isNew: Boolean,
    characters: List<Character>,
    events: List<Event>,
    onSave: (CharacterRelationship, List<RelationshipStage>) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    var rel by remember(relationship.id) { mutableStateOf(relationship) }
    var steps by remember(relationship.id) { mutableStateOf(stages.sortedBy { it.order }) }
    var pickingFor by remember { mutableStateOf<String?>(null) }
    var confirm by remember { mutableStateOf(false) }
    val a = characters.find { it.id == rel.characterAId }
    val b = characters.find { it.id == rel.characterBId }
    val order = remember(events) { events.sortedWith(Event.NarrativeOrder).withIndex().associate { it.value.id to it.index } }

    fun update(id: String, change: (RelationshipStage) -> RelationshipStage) {
        steps = steps.map { if (it.id == id) change(it) else it }
            // Las etapas fechadas siguen el orden de la historia; las que no, se quedan donde estaban.
            .let { list ->
                val dated = list.filter { it.eventId in order }.sortedBy { order[it.eventId] }.iterator()
                list.map { if (it.eventId in order) dated.next() else it }
            }
    }

    VaultSheet(
        title = if (isNew) "Nuevo vínculo" else "Vínculo",
        onDismiss = onDismiss,
        footer = {
            if (!isNew) {
                TextButton(onClick = { confirm = true }) { Text("Eliminar", color = MaterialTheme.colorScheme.error) }
                Spacer(Modifier.weight(1f))
            }
            Button(
                onClick = {
                    onSave(
                        rel.copy(type = rel.type.trim(), description = rel.description?.trim()?.ifBlank { null }),
                        steps.filter { it.label.isNotBlank() || it.note.isNotBlank() || it.eventId != null }
                    )
                },
                enabled = b != null && rel.type.isNotBlank()
            ) { Text("Guardar") }
        }
    ) {
        if (b == null) {
            Column {
                SectionLabel("¿Con quién?")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    characters.filter { it.id != rel.characterAId }.forEach { other ->
                        PersonChip(other, false) { rel = rel.copy(characterBId = other.id) }
                    }
                }
            }
        } else Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Person(a, Modifier.weight(1f))
            Icon(Icons.Outlined.SyncAlt, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Person(b, Modifier.weight(1f))
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            VaultField(
                rel.type, { rel = rel.copy(type = it) }, label = "Qué los une", placeholder = "Ej.: Hermanos", singleLine = true,
                keyboardOptions = KeyboardOptions(KeyboardCapitalization.Sentences)
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                RelationMap.suggestions.forEach { SelectableChip(rel.type == it, { rel = rel.copy(type = it) }, it) }
            }
        }
        VaultField(
            rel.description.orEmpty(), { rel = rel.copy(description = it) }, label = "En pocas palabras", minLines = 2,
            placeholder = "Lo que sienten, lo que se deben, lo que callan",
            keyboardOptions = KeyboardOptions(KeyboardCapitalization.Sentences)
        )
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionLabel("Cómo cambia")
            if (steps.isEmpty()) Text(
                "Añade los momentos en que algo se rompe, se gana o se descubre entre ellos.",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            steps.forEach { step ->
                val event = events.find { it.id == step.eventId }
                VaultCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.weight(1f)) { TextButton(onClick = { pickingFor = step.id }) {
                                Text(
                                    event?.title?.ifBlank { "Sin título" }?.let { "En «$it»" } ?: "Elegir acontecimiento",
                                    maxLines = 1, overflow = TextOverflow.Ellipsis
                                )
                            } }
                            IconButton(onClick = { steps = steps.filter { it.id != step.id } }) {
                                Icon(Icons.Outlined.Close, "Quitar etapa")
                            }
                        }
                        VaultField(
                            step.label, { v -> update(step.id) { it.copy(label = v) } }, Modifier.padding(end = 8.dp),
                            label = "Pasan a ser", placeholder = "Ej.: Cómplices", singleLine = true,
                            keyboardOptions = KeyboardOptions(KeyboardCapitalization.Sentences)
                        )
                        VaultField(
                            step.note, { v -> update(step.id) { it.copy(note = v) } }, Modifier.padding(end = 8.dp, top = 8.dp),
                            label = "Por qué", placeholder = "Opcional",
                            keyboardOptions = KeyboardOptions(KeyboardCapitalization.Sentences)
                        )
                    }
                }
            }
            TextButton(onClick = {
                steps = steps + RelationshipStage(VaultRepository.newId(), rel.id, null, "", "", steps.size)
            }) {
                Icon(Icons.Outlined.Add, null, Modifier.size(18.dp))
                Text("Añadir cambio", Modifier.padding(start = 6.dp))
            }
        }
    }
    pickingFor?.let { id ->
        // Primero los acontecimientos donde coinciden los dos: son los candidatos naturales.
        val (both, rest) = events.sortedWith(Event.NarrativeOrder)
            .partition { rel.characterAId in it.characterIds && rel.characterBId in it.characterIds }
        EventPickerSheet(
            "¿En qué acontecimiento cambia?", both + rest,
            onPick = { e -> update(id) { it.copy(eventId = e.id) }; pickingFor = null },
            onDismiss = { pickingFor = null }
        )
    }
    if (confirm) ConfirmDialog(
        title = "¿Eliminar este vínculo?",
        message = "Se borran también sus etapas. Los personajes y los acontecimientos no cambian.",
        onConfirm = { confirm = false; onDelete() },
        onDismiss = { confirm = false }
    )
}

@Composable
private fun Person(person: Character?, modifier: Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        if (person != null) PersonAvatar(person.id, person.name, person.imagePath, size = 56.dp)
        Text(
            person?.name?.ifBlank { "Sin nombre" } ?: "—", style = StoryType.small, maxLines = 1,
            overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 6.dp)
        )
    }
}
