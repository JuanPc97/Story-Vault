package com.shadow.storyvault.ui.characters

import android.app.Application
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.HideImage
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.shadow.storyvault.StoryVaultApplication
import com.shadow.storyvault.data.model.Act
import com.shadow.storyvault.data.model.Character
import com.shadow.storyvault.data.model.CharacterRelationship
import com.shadow.storyvault.data.model.Event
import com.shadow.storyvault.data.model.RelationshipStage
import com.shadow.storyvault.data.repository.VaultRepository
import com.shadow.storyvault.domain.RelationMap
import com.shadow.storyvault.ui.components.ConfirmDialog
import com.shadow.storyvault.ui.components.EventBadge
import com.shadow.storyvault.ui.components.PageField
import com.shadow.storyvault.ui.components.PersonAvatar
import com.shadow.storyvault.ui.components.SectionHeader
import com.shadow.storyvault.ui.components.Segmented
import com.shadow.storyvault.ui.components.SelectableChip
import com.shadow.storyvault.ui.components.Tag
import com.shadow.storyvault.ui.components.VaultCard
import com.shadow.storyvault.ui.components.VaultField
import com.shadow.storyvault.ui.components.VaultRow
import com.shadow.storyvault.ui.components.VaultTopBar
import com.shadow.storyvault.ui.components.editorWindowInsets
import com.shadow.storyvault.ui.components.keepVisibleOnFocus
import com.shadow.storyvault.ui.components.plural
import com.shadow.storyvault.ui.components.readable
import com.shadow.storyvault.ui.components.rememberDraft
import com.shadow.storyvault.ui.theme.AppDimens
import com.shadow.storyvault.ui.theme.StoryType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class CharacterEditorViewModel(
    application: Application,
    private val characterId: String
) : AndroidViewModel(application) {
    private val container = (application as StoryVaultApplication).container
    private val repo = container.repository

    val character = repo.observeCharacter(characterId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun save(character: Character) = container.saves.submit { repo.saveCharacterContent(character) }

    fun setImage(uri: Uri?) {
        viewModelScope.launch {
            val previous = repo.observeCharacter(characterId).first()?.imagePath
            val path = uri?.let { withContext(Dispatchers.IO) { container.imageStore.copyFromUri(it) } ?: return@launch }
            repo.setCharacterImage(characterId, path)
            container.imageStore.delete(previous)
        }
    }

    companion object {
        fun factory(application: Application, id: String): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return CharacterEditorViewModel(application, id) as T
                }
            }
    }
}

private enum class SheetTab(val label: String) { Profile("Ficha"), Bonds("Vínculos"), Path("Recorrido") }

private val Sentences = KeyboardOptions(KeyboardCapitalization.Sentences)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CharacterEditorScreen(
    viewModel: CharacterEditorViewModel,
    characters: List<Character>,
    relationships: List<CharacterRelationship>,
    stages: List<RelationshipStage>,
    events: List<Event>,
    acts: List<Act>,
    onBack: () -> Unit,
    onDelete: () -> Unit,
    onOpenEvent: (String) -> Unit,
    onOpenCharacter: (String) -> Unit,
    onSaveRelationship: (CharacterRelationship, List<RelationshipStage>) -> Unit,
    onDeleteRelationship: (String) -> Unit,
    onCommitEdit: (Character, Character) -> Unit = { _, _ -> }
) {
    val stored by viewModel.character.collectAsStateWithLifecycle()
    val draft = rememberDraft(stored, viewModel::save, onCommitEdit) { mine, saved -> mine.copy(imagePath = saved.imagePath) }
    var tab by rememberSaveable { mutableStateOf(SheetTab.Profile) }
    var menu by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { if (it != null) viewModel.setImage(it) }
    val pick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }

    val current = draft.value
    Scaffold(
        topBar = {
            VaultTopBar("Personaje", onBack) {
                Box {
                    IconButton(onClick = { menu = true }) { Icon(Icons.Outlined.MoreVert, "Más") }
                    DropdownMenu(menu, { menu = false }) {
                        DropdownMenuItem(
                            { Text(if (current?.imagePath == null) "Poner retrato" else "Cambiar retrato") },
                            { menu = false; pick() }, leadingIcon = { Icon(Icons.Outlined.Image, null) }
                        )
                        if (current?.imagePath != null) DropdownMenuItem(
                            { Text("Quitar retrato") }, { menu = false; viewModel.setImage(null) },
                            leadingIcon = { Icon(Icons.Outlined.HideImage, null) }
                        )
                        DropdownMenuItem(
                            { Text("Eliminar personaje") }, { menu = false; confirmDelete = true },
                            leadingIcon = { Icon(Icons.Outlined.Delete, null) }
                        )
                    }
                }
            }
        }
    ) { padding ->
        if (current == null) return@Scaffold
        Column(
            Modifier.fillMaxSize().editorWindowInsets(padding).verticalScroll(rememberScrollState())
                .padding(horizontal = AppDimens.spaceMd),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(Modifier.readable().fillMaxWidth().padding(bottom = AppDimens.spaceXl), verticalArrangement = Arrangement.spacedBy(AppDimens.spaceMd)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Portrait(
                        current,
                        Modifier.size(92.dp).clip(RoundedCornerShape(16.dp)).clickable(onClickLabel = "Elegir retrato", onClick = pick)
                    )
                    PageField(
                        current.name, { draft.edit(current.copy(name = it)) }, "Nombre",
                        Modifier.weight(1f).padding(start = AppDimens.spaceMd), style = StoryType.headline,
                        keyboardOptions = KeyboardOptions(KeyboardCapitalization.Words)
                    )
                }
                Segmented(SheetTab.entries.map { it to it.label }, tab, { tab = it })
                when (tab) {
                    SheetTab.Profile -> Profile(current, draft::edit)
                    SheetTab.Bonds -> Bonds(
                        current, characters, relationships, stages, events, onSaveRelationship, onDeleteRelationship
                    )
                    SheetTab.Path -> Path(current, characters, relationships, stages, events, acts, onOpenEvent)
                }
            }
        }
    }
    if (confirmDelete) ConfirmDialog(
        title = "¿Eliminar a ${current?.name?.ifBlank { null } ?: "este personaje"}?",
        message = "Saldrá de todos los acontecimientos y se borrarán sus vínculos. Esta acción no se puede deshacer.",
        onConfirm = { confirmDelete = false; draft.discard(); onDelete() },
        onDismiss = { confirmDelete = false }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Profile(c: Character, edit: (Character) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Field(c.role.orEmpty(), { edit(c.copy(role = it.ifBlank { null })) }, "Papel", "Protagonista, mentor…", Modifier.weight(1.6f), true)
        Field(c.age.orEmpty(), { edit(c.copy(age = it.ifBlank { null })) }, "Edad", "—", Modifier.weight(1f), true)
    }
    if (c.role.isNullOrBlank()) FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        listOf("Protagonista", "Antagonista", "Aliado", "Mentor", "Secundario").forEach {
            SelectableChip(false, { edit(c.copy(role = it)) }, it)
        }
    }
    Group("Quién es")
    Field(c.description, { edit(c.copy(description = it)) }, "Descripción", "Cómo lo reconocerías al verlo entrar", lines = 3)
    Field(c.personality, { edit(c.copy(personality = it)) }, "Personalidad", "Cómo trata a los demás cuando va perdiendo")
    Group("Qué le mueve")
    Field(c.goal, { edit(c.copy(goal = it)) }, "Objetivo", "Lo que quiere conseguir")
    Field(c.motivation, { edit(c.copy(motivation = it)) }, "Motivación", "Por qué no puede renunciar")
    Field(c.fear, { edit(c.copy(fear = it)) }, "Miedo", "Lo que haría cualquier cosa por evitar")
    Group("Su historia")
    Field(c.backstory, { edit(c.copy(backstory = it)) }, "Antes de empezar", "Lo que le pasó antes de la primera página", lines = 3)
    Field(c.arc, { edit(c.copy(arc = it)) }, "Arco", "De qué manera acaba siendo distinto")
    Group("Apuntes")
    Field(c.notes, { edit(c.copy(notes = it)) }, "Notas", "Manías, voz, detalles sueltos", lines = 3)
}

@Composable
private fun Group(title: String) = SectionHeader(title, Modifier.padding(top = AppDimens.spaceXs))

@Composable
private fun Field(
    value: String, onChange: (String) -> Unit, label: String, hint: String,
    modifier: Modifier = Modifier, single: Boolean = false, lines: Int = 1
) = VaultField(
    value, onChange, modifier.keepVisibleOnFocus(), label = label, placeholder = hint,
    singleLine = single, minLines = lines, keyboardOptions = Sentences
)

@Composable
private fun Bonds(
    c: Character,
    characters: List<Character>,
    relationships: List<CharacterRelationship>,
    stages: List<RelationshipStage>,
    events: List<Event>,
    onSave: (CharacterRelationship, List<RelationshipStage>) -> Unit,
    onDelete: (String) -> Unit
) {
    var editing by remember { mutableStateOf<CharacterRelationship?>(null) }
    val mine = RelationMap.forCharacter(relationships, c.id)
    val shared = remember(events) { RelationMap.sharedScenes(events) }
    val byId = remember(characters) { characters.associateBy { it.id } }
    val linked = mine.map { RelationMap.other(it, c.id) }.toSet()
    val pending = characters.filter { it.id != c.id && it.id !in linked }
        .mapNotNull { p -> shared[RelationMap.pair(p.id, c.id)]?.let { p to it } }.sortedByDescending { it.second }
    fun new(other: String) = CharacterRelationship(VaultRepository.newId(), c.projectId, c.id, other, "", null)

    if (characters.size < 2) {
        Text(
            "Crea otro personaje para poder unirlos.", style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        return
    }
    if (mine.isEmpty()) Text(
        "Aún no tiene vínculos. ¿A quién quiere, a quién teme, a quién le debe algo?",
        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    mine.forEach { rel ->
        RelationshipCard(
            rel, byId[rel.characterAId], byId[rel.characterBId], stages.filter { it.relationshipId == rel.id },
            shared[RelationMap.pair(rel.characterAId, rel.characterBId)] ?: 0, { editing = rel }, from = c.id
        )
    }
    OutlinedButton(onClick = { editing = new("") }) {
        Icon(Icons.Outlined.Add, null, Modifier.size(18.dp)); Text("Nuevo vínculo", Modifier.padding(start = 8.dp))
    }
    if (pending.isNotEmpty()) {
        Column {
            SectionHeader("Coinciden, pero no dices qué los une")
            VaultCard(Modifier.fillMaxWidth()) {
                pending.take(6).forEach { (p, n) ->
                    VaultRow(
                        p.name.ifBlank { "Sin nombre" }, authored = true,
                        subtitle = plural(n, "acontecimiento en común", "acontecimientos en común"),
                        leading = { PersonAvatar(p.id, p.name, p.imagePath) }, chevron = true, onClick = { editing = new(p.id) }
                    )
                }
            }
        }
    }
    editing?.let { rel ->
        RelationshipSheet(
            rel, stages.filter { it.relationshipId == rel.id }, mine.none { it.id == rel.id }, characters, events,
            onSave = { r, s -> onSave(r, s); editing = null },
            onDelete = { onDelete(rel.id); editing = null },
            onDismiss = { editing = null }
        )
    }
}

/** Por dónde pasa: sus apariciones en orden, con lo que cambia en cada una. */
@Composable
private fun Path(
    c: Character,
    characters: List<Character>,
    relationships: List<CharacterRelationship>,
    stages: List<RelationshipStage>,
    events: List<Event>,
    acts: List<Act>,
    onOpenEvent: (String) -> Unit
) {
    val mine = remember(events, c.id) { events.sortedWith(Event.NarrativeOrder).filter { c.id in it.characterIds } }
    if (c.arc.isNotBlank()) Text(c.arc, style = StoryType.excerpt, color = MaterialTheme.colorScheme.onSurfaceVariant)
    if (mine.isEmpty()) {
        Text(
            "Todavía no aparece en ningún acontecimiento. Añádelo desde la ficha de cualquiera de ellos.",
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        return
    }
    val names = characters.associate { it.id to it.name }
    val bonds = RelationMap.forCharacter(relationships, c.id).associateBy { it.id }
    val changes = stages.filter { it.relationshipId in bonds && it.eventId != null && it.label.isNotBlank() }.groupBy { it.eventId }
    val sections: List<Pair<String, List<Event>>> =
        acts.sortedBy { it.order }.map { a -> a.name to mine.filter { it.actId == a.id } } +
            ("Sin acto" to mine.filter { e -> acts.none { it.id == e.actId } })
    sections.forEach { (name, list) ->
        if (list.isEmpty() && name == "Sin acto") return@forEach
        Column {
            SectionHeader(name, count = list.size)
            if (list.isEmpty()) Text(
                "No aparece.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant
            ) else VaultCard(Modifier.fillMaxWidth()) {
                list.forEach { event ->
                    VaultRow(
                        event.title.ifBlank { "Sin título" }, subtitle = event.summary, authored = true,
                        leading = { EventBadge(event, size = 32.dp) }, onClick = { onOpenEvent(event.id) }
                    )
                    changes[event.id]?.forEach { stage ->
                        val rel = bonds.getValue(stage.relationshipId)
                        Tag(
                            "Con ${names[RelationMap.other(rel, c.id)]?.ifBlank { null } ?: "—"}: ${stage.label}",
                            Modifier.padding(start = 56.dp, bottom = 10.dp, end = 12.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                }
            }
        }
    }
}
