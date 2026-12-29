package com.shadow.storyvault.ui.overview

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Diamond
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.shadow.storyvault.data.model.Event
import com.shadow.storyvault.data.model.Secret
import com.shadow.storyvault.data.model.SecretLink
import com.shadow.storyvault.domain.SecretKind
import com.shadow.storyvault.domain.SecretRole
import com.shadow.storyvault.ui.components.ConfirmDialog
import com.shadow.storyvault.ui.components.CreateButton
import com.shadow.storyvault.ui.components.EmptyState
import com.shadow.storyvault.ui.components.EventPickerSheet
import com.shadow.storyvault.ui.components.SectionLabel
import com.shadow.storyvault.ui.components.SelectableChip
import com.shadow.storyvault.ui.components.Tag
import com.shadow.storyvault.ui.components.VaultCard
import com.shadow.storyvault.ui.components.VaultField
import com.shadow.storyvault.ui.components.VaultSheet
import com.shadow.storyvault.ui.components.VaultTopBar
import com.shadow.storyvault.ui.components.plural
import com.shadow.storyvault.ui.theme.AppDimens
import com.shadow.storyvault.ui.theme.StoryType

/** Lo que el lector todavía no sabe: qué se le ha insinuado y cuándo se le cuenta. */
@Composable
fun SecretsScreen(
    secrets: List<Secret>,
    events: List<Event>,
    openId: String?,
    newSecret: () -> Secret,
    onSave: (Secret) -> Unit,
    onDelete: (String) -> Unit,
    onBack: () -> Unit
) {
    var editing by remember { mutableStateOf<Secret?>(null) }
    var requested by remember { mutableStateOf(openId) }
    LaunchedEffect(secrets, requested) {
        val id = requested ?: return@LaunchedEffect
        secrets.find { it.id == id }?.let { editing = it; requested = null }
    }
    val order = remember(events) { events.sortedWith(Event.NarrativeOrder) }
    Scaffold(
        topBar = { VaultTopBar("Misterios y promesas", onBack) },
        floatingActionButton = { if (secrets.isNotEmpty()) CreateButton("Misterio", { editing = newSecret() }) }
    ) { padding ->
        if (secrets.isEmpty()) {
            EmptyState(
                title = "¿Qué no sabe aún el lector?",
                body = "Apunta un misterio, una anticipación o una promesa. Luego marca en qué acontecimientos das pistas y dónde se revela.",
                actionLabel = "Añadir el primero",
                onAction = { editing = newSecret() },
                modifier = Modifier.fillMaxSize().padding(padding)
            )
        } else LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = AppDimens.spaceMd, end = AppDimens.spaceMd, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(secrets, key = { it.id }) { secret -> SecretCard(secret, order, { editing = secret }, Modifier.animateItem()) }
        }
    }
    editing?.let { current ->
        SecretSheet(
            secret = current,
            existing = secrets.any { it.id == current.id },
            events = order,
            onSave = { onSave(it); editing = null },
            onDelete = { onDelete(current.id); editing = null },
            onDismiss = { editing = null }
        )
    }
}

@Composable
private fun SecretCard(secret: Secret, order: List<Event>, onOpen: () -> Unit, modifier: Modifier) {
    val clues = order.filter { it.id in secret.clueEventIds }
    val reveal = order.find { it.id == secret.revealEventId }
    VaultCard(modifier.fillMaxWidth(), onClick = onOpen) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Tag(secret.kind.label)
                Spacer(Modifier.weight(1f))
                if (reveal == null) Tag(
                    "Sin resolver", color = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                ) else Tag(
                    "Se resuelve", color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
            Text(secret.title.ifBlank { "Sin título" }, style = StoryType.title)
            if (secret.truth.isNotBlank()) Text(
                secret.truth, style = StoryType.excerpt, color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2, overflow = TextOverflow.Ellipsis
            )
            val line = buildList {
                add(if (clues.isEmpty()) "Sin pistas" else plural(clues.size, "pista", "pistas"))
                reveal?.let { add("se revela en «${it.title}»") }
            }.joinToString(" · ")
            Text(line, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SecretSheet(
    secret: Secret,
    existing: Boolean,
    events: List<Event>,
    onSave: (Secret) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    var draft by remember(secret.id) { mutableStateOf(secret) }
    var picking by remember { mutableStateOf<SecretRole?>(null) }
    var confirm by remember { mutableStateOf(false) }
    VaultSheet(
        title = if (existing) "Editar" else "Nuevo misterio",
        onDismiss = onDismiss,
        footer = {
            if (existing) {
                TextButton(onClick = { confirm = true }) { Text("Eliminar", color = MaterialTheme.colorScheme.error) }
                Spacer(Modifier.weight(1f))
            }
            Button(onClick = { onSave(draft.copy(title = draft.title.trim())) }, enabled = draft.title.isNotBlank()) { Text("Guardar") }
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SecretKind.entries.forEach { SelectableChip(draft.kind == it, { draft = draft.copy(kind = it) }, it.label) }
            }
            Text(draft.kind.hint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        VaultField(
            draft.title, { draft = draft.copy(title = it) }, label = "La pregunta",
            placeholder = "Ej.: ¿Quién apagó el faro?",
            keyboardOptions = KeyboardOptions(KeyboardCapitalization.Sentences)
        )
        VaultField(
            draft.truth, { draft = draft.copy(truth = it) }, label = "La verdad", minLines = 2,
            placeholder = "Lo que tú sabes y el lector no",
            keyboardOptions = KeyboardOptions(KeyboardCapitalization.Sentences)
        )
        Column {
            SectionLabel("Dónde hay pistas")
            events.filter { it.id in draft.clueEventIds }.forEach { event ->
                LinkRow(event) { draft = draft.copy(links = draft.links.filter { it.eventId != event.id }) }
            }
            TextButton(onClick = { picking = SecretRole.CLUE }, enabled = events.isNotEmpty()) {
                Icon(Icons.Outlined.Add, null, Modifier.size(18.dp)); Text("Añadir pista", Modifier.padding(start = 6.dp))
            }
        }
        Column {
            SectionLabel("Dónde se revela")
            events.find { it.id == draft.revealEventId }?.let { event ->
                LinkRow(event, reveal = true) { draft = draft.copy(links = draft.links.filter { it.eventId != event.id }) }
            }
            TextButton(onClick = { picking = SecretRole.REVEAL }, enabled = events.isNotEmpty()) {
                Text(if (draft.revealEventId == null) "Elegir acontecimiento" else "Cambiar")
            }
        }
    }
    picking?.let { role ->
        EventPickerSheet(
            title = if (role == SecretRole.CLUE) "¿Dónde das la pista?" else "¿Dónde se revela?",
            events = events.filter { e -> draft.links.none { it.eventId == e.id } },
            onPick = { event ->
                val kept = if (role == SecretRole.REVEAL) draft.links.filter { it.role != SecretRole.REVEAL } else draft.links
                draft = draft.copy(links = kept + SecretLink(event.id, role))
                picking = null
            },
            onDismiss = { picking = null }
        )
    }
    if (confirm) ConfirmDialog(
        title = "¿Eliminar «${secret.title}»?",
        message = "Se borra el misterio y sus marcas de pista y revelación. Los acontecimientos no cambian.",
        onConfirm = { confirm = false; onDelete() },
        onDismiss = { confirm = false }
    )
}

@Composable
private fun LinkRow(event: Event, reveal: Boolean = false, onRemove: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            if (reveal) Icons.Outlined.Diamond else Icons.Outlined.Key, null, Modifier.size(18.dp),
            tint = MaterialTheme.colorScheme.tertiary
        )
        Text(
            event.title.ifBlank { "Sin título" }, style = StoryType.subtitle, maxLines = 1,
            overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(start = 10.dp)
        )
        IconButton(onClick = onRemove) { Icon(Icons.Outlined.Close, "Quitar «${event.title}»") }
    }
}
