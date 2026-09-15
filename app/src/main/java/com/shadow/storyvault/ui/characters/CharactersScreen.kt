package com.shadow.storyvault.ui.characters

import android.app.Application
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.shadow.storyvault.StoryVaultApplication
import com.shadow.storyvault.data.model.Character
import com.shadow.storyvault.data.model.CharacterRelationship
import com.shadow.storyvault.data.model.Event
import com.shadow.storyvault.data.model.Scenario
import com.shadow.storyvault.data.repository.VaultRepository
import com.shadow.storyvault.ui.scenarios.ScenariosScreen
import com.shadow.storyvault.ui.components.ConfirmDialog
import com.shadow.storyvault.ui.components.EmptyState
import com.shadow.storyvault.ui.components.SectionLabel
import com.shadow.storyvault.ui.components.SelectableChip
import com.shadow.storyvault.ui.components.StoredImage
import com.shadow.storyvault.ui.components.editorWindowInsets
import com.shadow.storyvault.ui.components.keepVisibleOnFocus
import com.shadow.storyvault.ui.theme.AppDimens
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class CastSection { Characters, Scenarios }

@Composable
fun CastScreen(
    section: CastSection,
    onSectionChange: (CastSection) -> Unit,
    characters: List<Character>,
    scenarios: List<Scenario>,
    eventCountByScenario: Map<String, Int>,
    onOpenCharacter: (String) -> Unit,
    onCreateCharacter: () -> Unit,
    onOpenScenario: (String) -> Unit,
    onCreateScenario: () -> Unit,
    charactersGridState: LazyGridState = rememberLazyGridState(),
    scenariosGridState: LazyGridState = rememberLazyGridState()
) {
    Column(Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = if (section == CastSection.Characters) 0 else 1) {
            Tab(
                selected = section == CastSection.Characters,
                onClick = { onSectionChange(CastSection.Characters) },
                text = { Text("Personajes") }
            )
            Tab(
                selected = section == CastSection.Scenarios,
                onClick = { onSectionChange(CastSection.Scenarios) },
                text = { Text("Escenarios") }
            )
        }
        when (section) {
            CastSection.Characters -> CharactersScreen(
                characters = characters,
                onOpen = onOpenCharacter,
                onCreate = onCreateCharacter,
                gridState = charactersGridState
            )
            CastSection.Scenarios -> ScenariosScreen(
                scenarios = scenarios,
                eventCountById = eventCountByScenario,
                onOpen = onOpenScenario,
                onCreate = onCreateScenario,
                gridState = scenariosGridState
            )
        }
    }
}

@Composable
fun CharactersScreen(
    characters: List<Character>,
    onOpen: (String) -> Unit,
    onCreate: () -> Unit,
    gridState: LazyGridState = rememberLazyGridState()
) {
    Box(Modifier.fillMaxSize()) {
        if (characters.isEmpty()) {
            EmptyState(
                title = "Todavía no tienes personajes.",
                body = "Crea fichas con imagen, rol y relaciones. Luego asócialos a los eventos.",
                actionLabel = "Crear personaje",
                onAction = onCreate
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(150.dp),
                state = gridState,
                contentPadding = PaddingValues(AppDimens.spaceMd),
                horizontalArrangement = Arrangement.spacedBy(AppDimens.spaceSm),
                verticalArrangement = Arrangement.spacedBy(AppDimens.spaceSm)
            ) {
                items(characters, key = { it.id }) { character ->
                    Card(onClick = { onOpen(character.id) }) {
                        Column {
                            StoredImage(
                                relativePath = character.imagePath,
                                contentDescription = character.name,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(120.dp),
                                corner = 0.dp
                            )
                            Column(Modifier.padding(AppDimens.spaceSm)) {
                                Text(
                                    character.name.ifBlank { "Sin nombre" },
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    listOfNotNull(character.role, character.age).joinToString(" · ")
                                        .ifBlank { "Sin rol" },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
        FloatingActionButton(
            onClick = onCreate,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(AppDimens.spaceMd)
        ) {
            Icon(Icons.Outlined.Add, contentDescription = "Crear personaje")
        }
    }
}

class CharacterEditorViewModel(
    application: Application,
    private val characterId: String
) : AndroidViewModel(application) {
    private val app = application as StoryVaultApplication
    private val repo = app.container.repository
    private val images = app.container.imageStore

    val character = repo.observeCharacter(characterId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val relationships = repo.observeRelationshipsForCharacter(characterId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val relatedEventIds = repo.observeEventIdsForCharacter(characterId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun save(character: Character) {
        viewModelScope.launch { repo.upsertCharacter(character) }
    }

    fun importImage(uri: Uri) {
        viewModelScope.launch {
            val current = character.value ?: repo.observeCharacter(characterId).first() ?: return@launch
            val path = images.copyFromUri(uri) ?: return@launch
            current.imagePath?.let { images.delete(it) }
            repo.upsertCharacter(current.copy(imagePath = path))
        }
    }

    fun removeImage() {
        viewModelScope.launch {
            val current = character.value ?: repo.observeCharacter(characterId).first() ?: return@launch
            current.imagePath?.let { images.delete(it) }
            repo.upsertCharacter(current.copy(imagePath = null))
        }
    }

    fun addRelationship(otherId: String, type: String, description: String, projectId: String) {
        viewModelScope.launch {
            repo.upsertRelationship(
                CharacterRelationship(
                    id = VaultRepository.newId(),
                    projectId = projectId,
                    characterAId = characterId,
                    characterBId = otherId,
                    type = type,
                    description = description.ifBlank { null }
                )
            )
        }
    }

    fun deleteRelationship(projectId: String, id: String) {
        viewModelScope.launch { repo.deleteRelationship(projectId, id) }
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

@OptIn(ExperimentalMaterial3Api::class, FlowPreview::class, ExperimentalLayoutApi::class)
@Composable
fun CharacterEditorScreen(
    viewModel: CharacterEditorViewModel,
    allCharacters: List<Character>,
    allEvents: List<Event>,
    onBack: () -> Unit,
    onDelete: () -> Unit,
    onOpenEvent: (String) -> Unit = {},
    onCommitEdit: (Character, Character) -> Unit = { _, _ -> }
) {
    val character by viewModel.character.collectAsStateWithLifecycle()
    val rels by viewModel.relationships.collectAsStateWithLifecycle()
    val eventIds by viewModel.relatedEventIds.collectAsStateWithLifecycle()
    var draft by remember { mutableStateOf<Character?>(null) }
    var original by remember { mutableStateOf<Character?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }
    val deletingRef = remember { booleanArrayOf(false) }
    var relType by remember { mutableStateOf("Aliados") }
    var relDesc by remember { mutableStateOf("") }
    var relOther by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(character?.id) {
        if (draft == null) {
            draft = character
            original = character
        }
    }
    LaunchedEffect(character) {
        val c = character ?: return@LaunchedEffect
        if (draft == null) {
            draft = c
            original = c
        }
    }
    LaunchedEffect(character?.imagePath) {
        val img = character?.imagePath
        val d = draft
        if (d != null && d.imagePath != img) draft = d.copy(imagePath = img)
    }
    LaunchedEffect(draft) {
        snapshotFlow { draft }
            .filterNotNull()
            .debounce(500)
            .collect { viewModel.save(it) }
    }
    val draftToSave = rememberUpdatedState(draft)
    val originalToSave = rememberUpdatedState(original)
    val commitEdit = rememberUpdatedState(onCommitEdit)
    DisposableEffect(Unit) {
        onDispose {
            if (deletingRef[0]) return@onDispose
            val currentDraft = draftToSave.value ?: return@onDispose
            viewModel.save(currentDraft)
            originalToSave.value?.let { commitEdit.value(it, currentDraft) }
        }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let { viewModel.importImage(it) }
    }

    val current = draft ?: character
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(current?.name?.ifBlank { "Personaje" } ?: "Personaje") },
                navigationIcon = {
                    IconButton(onClick = {
                        current?.let { viewModel.save(it) }
                        onBack()
                    }) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Volver") }
                },
                actions = {
                    IconButton(onClick = { confirmDelete = true }) {
                        Icon(Icons.Outlined.Delete, "Eliminar")
                    }
                }
            )
        }
    ) { padding ->
        if (current == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("Cargando…")
            }
            return@Scaffold
        }
        Column(
            Modifier
                .fillMaxSize()
                .editorWindowInsets(padding)
                .verticalScroll(rememberScrollState())
                .padding(AppDimens.spaceMd),
            verticalArrangement = Arrangement.spacedBy(AppDimens.spaceSm)
        ) {
            StoredImage(
                relativePath = current.imagePath,
                contentDescription = current.name,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
            )
            OutlinedButton(onClick = {
                picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }) {
                Icon(Icons.Outlined.Image, null)
                Text("  Elegir imagen")
            }
            if (current.imagePath != null) {
                TextButton(onClick = { viewModel.removeImage() }) {
                    Text("Quitar imagen")
                }
            }
            OutlinedTextField(
                current.name,
                { draft = current.copy(name = it) },
                label = { Text("Nombre") },
                modifier = Modifier.fillMaxWidth().keepVisibleOnFocus()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(AppDimens.spaceSm)) {
                OutlinedTextField(
                    current.age.orEmpty(),
                    { draft = current.copy(age = it.ifBlank { null }) },
                    label = { Text("Edad") },
                    modifier = Modifier.weight(1f).keepVisibleOnFocus()
                )
                OutlinedTextField(
                    current.role.orEmpty(),
                    { draft = current.copy(role = it.ifBlank { null }) },
                    label = { Text("Rol") },
                    modifier = Modifier.weight(1f).keepVisibleOnFocus()
                )
            }
            OutlinedTextField(
                current.description,
                { draft = current.copy(description = it) },
                label = { Text("Descripción") },
                modifier = Modifier.fillMaxWidth().keepVisibleOnFocus(),
                minLines = 3
            )
            OutlinedTextField(
                current.personality,
                { draft = current.copy(personality = it) },
                label = { Text("Personalidad") },
                modifier = Modifier.fillMaxWidth().keepVisibleOnFocus()
            )
            OutlinedTextField(
                current.goal,
                { draft = current.copy(goal = it) },
                label = { Text("Objetivo") },
                modifier = Modifier.fillMaxWidth().keepVisibleOnFocus()
            )
            OutlinedTextField(
                current.motivation,
                { draft = current.copy(motivation = it) },
                label = { Text("Motivación") },
                modifier = Modifier.fillMaxWidth().keepVisibleOnFocus()
            )
            OutlinedTextField(
                current.fear,
                { draft = current.copy(fear = it) },
                label = { Text("Miedo") },
                modifier = Modifier.fillMaxWidth().keepVisibleOnFocus()
            )
            OutlinedTextField(
                current.arc,
                { draft = current.copy(arc = it) },
                label = { Text("Arco") },
                modifier = Modifier.fillMaxWidth().keepVisibleOnFocus()
            )
            OutlinedTextField(
                current.notes,
                { draft = current.copy(notes = it) },
                label = { Text("Notas") },
                modifier = Modifier.fillMaxWidth().keepVisibleOnFocus(),
                minLines = 3
            )

            SectionLabel("Relaciones")
            rels.forEach { rel ->
                val otherId = if (rel.characterAId == current.id) rel.characterBId else rel.characterAId
                val other = allCharacters.find { it.id == otherId }
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "${rel.type}: ${other?.name ?: "—"}",
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { viewModel.deleteRelationship(current.projectId, rel.id) }) {
                        Icon(Icons.Outlined.Delete, "Quitar relación")
                    }
                }
                if (!rel.description.isNullOrBlank()) {
                    Text(rel.description, style = MaterialTheme.typography.bodySmall)
                }
            }
            val others = allCharacters.filter { it.id != current.id }
            if (others.isNotEmpty()) {
                Text("Nueva relación", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(AppDimens.spaceXs),
                    verticalArrangement = Arrangement.spacedBy(AppDimens.spaceXs)
                ) {
                    others.forEach { other ->
                        SelectableChip(
                            selected = relOther == other.id,
                            onClick = { relOther = other.id },
                            label = other.name.ifBlank { "Sin nombre" }
                        )
                    }
                }
                OutlinedTextField(
                    relType,
                    { relType = it },
                    label = { Text("Tipo / etiqueta") },
                    modifier = Modifier.fillMaxWidth().keepVisibleOnFocus()
                )
                OutlinedTextField(
                    relDesc,
                    { relDesc = it },
                    label = { Text("Descripción (opcional)") },
                    modifier = Modifier.fillMaxWidth().keepVisibleOnFocus()
                )
                TextButton(
                    enabled = relOther != null,
                    onClick = {
                        relOther?.let {
                            viewModel.addRelationship(it, relType, relDesc, current.projectId)
                            relDesc = ""
                            relOther = null
                        }
                    }
                ) { Text("Añadir relación") }
            }

            SectionLabel("Eventos relacionados")
            val related = allEvents.filter { it.id in eventIds }
            if (related.isEmpty()) {
                Text("Aún no aparece en ningún evento.", style = MaterialTheme.typography.bodyMedium)
            } else {
                related.forEach { event ->
                    TextButton(onClick = {
                        viewModel.save(current)
                        onOpenEvent(event.id)
                    }) {
                        Text(event.title.ifBlank { "Sin título" })
                    }
                }
            }
            Spacer(Modifier.height(32.dp))
        }
    }
    if (confirmDelete) {
        ConfirmDialog(
            title = "Eliminar personaje",
            message = "Se quitará de todos los eventos y se borrarán sus relaciones.",
            onConfirm = {
                confirmDelete = false
                deletingRef[0] = true
                onDelete()
            },
            onDismiss = { confirmDelete = false }
        )
    }
}
