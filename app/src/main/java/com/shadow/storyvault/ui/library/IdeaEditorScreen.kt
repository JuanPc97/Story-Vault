package com.shadow.storyvault.ui.library

import android.app.Application
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.shadow.storyvault.StoryVaultApplication
import com.shadow.storyvault.data.model.Idea
import com.shadow.storyvault.domain.IdeaCategory
import com.shadow.storyvault.domain.IdeaSections
import com.shadow.storyvault.domain.IdeaStatus
import com.shadow.storyvault.domain.IdeaTags
import com.shadow.storyvault.ui.components.AddChipButton
import com.shadow.storyvault.ui.components.CompactSelectRow
import com.shadow.storyvault.ui.components.ConfirmDialog
import com.shadow.storyvault.ui.components.ProjectPickerDialog
import com.shadow.storyvault.ui.components.SectionLabel
import com.shadow.storyvault.ui.components.SelectableChip
import com.shadow.storyvault.ui.components.editorWindowInsets
import com.shadow.storyvault.ui.components.keepVisibleOnFocus
import com.shadow.storyvault.ui.theme.AppDimens
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class IdeaEditorViewModel(
    application: Application,
    private val ideaId: String
) : AndroidViewModel(application) {
    private val app = application as StoryVaultApplication
    private val ideas = app.container.ideaRepository
    private val vault = app.container.repository

    val idea = ideas.observeIdea(ideaId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val projects = vault.observeProjects()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val allTags = ideas.observeIdeas()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun save(idea: Idea) {
        viewModelScope.launch { ideas.upsertIdea(idea) }
    }

    fun useInProject(projectId: String, onDone: (String?) -> Unit) {
        viewModelScope.launch {
            onDone(ideas.useInProject(ideaId, projectId))
        }
    }

    companion object {
        fun factory(application: Application, id: String): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return IdeaEditorViewModel(application, id) as T
                }
            }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class, FlowPreview::class)
@Composable
fun IdeaEditorScreen(
    viewModel: IdeaEditorViewModel,
    onBack: () -> Unit,
    onDelete: () -> Unit
) {
    val loaded by viewModel.idea.collectAsStateWithLifecycle()
    val projects by viewModel.projects.collectAsStateWithLifecycle()
    val allIdeas by viewModel.allTags.collectAsStateWithLifecycle()
    var draft by remember { mutableStateOf<Idea?>(null) }
    var expanded by remember { mutableStateOf(setOf<String>()) }
    var confirmDelete by remember { mutableStateOf(false) }
    var addSection by remember { mutableStateOf(false) }
    var pickProject by remember { mutableStateOf(false) }
    var usedIn by remember { mutableStateOf<String?>(null) }
    var pickCategory by remember { mutableStateOf(false) }
    var tagDraft by remember { mutableStateOf("") }
    val deleting = remember { booleanArrayOf(false) }

    LaunchedEffect(loaded?.id) {
        loaded?.let { if (draft == null) draft = it }
    }
    LaunchedEffect(loaded?.favorite, loaded?.status, loaded?.category) {
        val current = draft
        val remote = loaded
        if (current != null && remote != null) {
            draft = current.copy(
                favorite = remote.favorite,
                status = remote.status,
                category = remote.category
            )
        }
    }
    LaunchedEffect(Unit) {
        snapshotFlow { draft }.filterNotNull().drop(1).debounce(450).collect { viewModel.save(it) }
    }
    val draftToSave = rememberUpdatedState(draft)
    DisposableEffect(Unit) {
        onDispose {
            if (!deleting[0]) draftToSave.value?.let { viewModel.save(it) }
        }
    }

    val current = draft ?: loaded
    val knownTags = remember(allIdeas, current) {
        allIdeas.flatMap { it.tags }
            .plus(current?.tags.orEmpty())
            .distinctBy { it.lowercase() }
            .sortedBy { it.lowercase() }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(current?.category?.label ?: "Idea") },
                navigationIcon = {
                    IconButton(onClick = {
                        current?.let { viewModel.save(it) }
                        onBack()
                    }) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Volver") }
                },
                actions = {
                    if (current != null) {
                        IconButton(onClick = { draft = current.copy(favorite = !current.favorite) }) {
                            Icon(
                                Icons.Outlined.Star,
                                contentDescription = if (current.favorite) "Quitar de favoritas" else "Favorita",
                                tint = if (current.favorite) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { pickProject = true }) {
                            Icon(Icons.AutoMirrored.Outlined.MenuBook, "Usar en proyecto")
                        }
                        IconButton(onClick = { confirmDelete = true }) {
                            Icon(Icons.Outlined.Delete, "Eliminar")
                        }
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
                .padding(horizontal = AppDimens.spaceMd, vertical = AppDimens.spaceSm),
            verticalArrangement = Arrangement.spacedBy(AppDimens.spaceSm)
        ) {
            OutlinedTextField(
                value = current.title,
                onValueChange = { draft = current.copy(title = it) },
                label = { Text("Título") },
                modifier = Modifier
                    .fillMaxWidth()
                    .keepVisibleOnFocus()
            )
            OutlinedTextField(
                value = current.description,
                onValueChange = { draft = current.copy(description = it) },
                label = { Text("Descripción / Idea") },
                modifier = Modifier
                    .fillMaxWidth()
                    .keepVisibleOnFocus(),
                minLines = 2
            )

            CompactSelectRow(
                label = "Categoría",
                value = "${current.category.emoji}  ${current.category.label}",
                onClick = { pickCategory = !pickCategory }
            )
            if (pickCategory) {
                Text(
                    current.category.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(AppDimens.spaceXs),
                    verticalArrangement = Arrangement.spacedBy(AppDimens.spaceXs)
                ) {
                    IdeaCategory.entries.forEach { category ->
                        SelectableChip(
                            selected = current.category == category,
                            onClick = {
                                draft = IdeaSections.changeCategory(current, category) {
                                    java.util.UUID.randomUUID().toString()
                                }
                                pickCategory = false
                            },
                            label = "${category.emoji} ${category.label}"
                        )
                    }
                }
            }

            SectionLabel("Estado")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(AppDimens.spaceXs),
                verticalArrangement = Arrangement.spacedBy(AppDimens.spaceXs)
            ) {
                IdeaStatus.entries.forEach { status ->
                    SelectableChip(
                        selected = current.status == status,
                        onClick = { draft = current.copy(status = status) },
                        label = status.label
                    )
                }
            }

            SectionLabel("Etiquetas")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(AppDimens.spaceXs),
                verticalArrangement = Arrangement.spacedBy(AppDimens.spaceXs)
            ) {
                current.tags.forEach { tag ->
                    SelectableChip(
                        selected = true,
                        onClick = { draft = current.copy(tags = IdeaTags.remove(current.tags, tag)) },
                        label = IdeaTags.display(tag)
                    )
                }
            }
            OutlinedTextField(
                value = tagDraft,
                onValueChange = { tagDraft = it },
                label = { Text("Añadir etiqueta") },
                modifier = Modifier
                    .fillMaxWidth()
                    .keepVisibleOnFocus(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(
                    onDone = {
                        draft = current.copy(tags = IdeaTags.add(current.tags, tagDraft))
                        tagDraft = ""
                    }
                )
            )
            val suggestions = knownTags.filter { known ->
                current.tags.none { it.equals(known, ignoreCase = true) } &&
                    (tagDraft.isBlank() || IdeaTags.display(known).contains(tagDraft, ignoreCase = true) ||
                        known.contains(tagDraft.removePrefix("#"), ignoreCase = true))
            }.take(8)
            if (suggestions.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(AppDimens.spaceXs),
                    verticalArrangement = Arrangement.spacedBy(AppDimens.spaceXs)
                ) {
                    suggestions.forEach { tag ->
                        SelectableChip(
                            selected = false,
                            onClick = {
                                draft = current.copy(tags = IdeaTags.add(current.tags, tag))
                                tagDraft = ""
                            },
                            label = IdeaTags.display(tag)
                        )
                    }
                }
            }
            TextButton(
                onClick = {
                    draft = current.copy(tags = IdeaTags.add(current.tags, tagDraft))
                    tagDraft = ""
                }
            ) { Text("Añadir etiqueta") }

            SectionLabel("Secciones")
            Text(
                "Ninguna es obligatoria. Ábrela solo si te sirve.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            current.sections.forEachIndexed { index, section ->
                val open = section.id in expanded
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(AppDimens.spaceSm)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(
                                onClick = {
                                    expanded = if (open) expanded - section.id else expanded + section.id
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    section.name.ifBlank { "Sección" },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            IconButton(
                                onClick = {
                                    draft = current.copy(
                                        sections = IdeaSections.move(current.sections, section.id, index - 1)
                                    )
                                },
                                enabled = index > 0
                            ) { Icon(Icons.Outlined.KeyboardArrowUp, "Subir") }
                            IconButton(
                                onClick = {
                                    draft = current.copy(
                                        sections = IdeaSections.move(current.sections, section.id, index + 1)
                                    )
                                },
                                enabled = index < current.sections.lastIndex
                            ) { Icon(Icons.Outlined.KeyboardArrowDown, "Bajar") }
                            IconButton(
                                onClick = {
                                    draft = current.copy(sections = IdeaSections.remove(current.sections, section.id))
                                    expanded = expanded - section.id
                                }
                            ) { Icon(Icons.Outlined.Delete, "Eliminar sección") }
                        }
                        if (open) {
                            OutlinedTextField(
                                value = section.name,
                                onValueChange = {
                                    draft = current.copy(
                                        sections = IdeaSections.rename(current.sections, section.id, it)
                                    )
                                },
                                label = { Text("Nombre") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .keepVisibleOnFocus()
                            )
                            OutlinedTextField(
                                value = section.content,
                                onValueChange = {
                                    draft = current.copy(
                                        sections = IdeaSections.updateContent(current.sections, section.id, it)
                                    )
                                },
                                label = { Text("Contenido") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = AppDimens.spaceXs)
                                    .keepVisibleOnFocus(),
                                minLines = 3
                            )
                        }
                    }
                }
            }
            AddChipButton(label = "Añadir sección", onClick = { addSection = true })
            TextButton(onClick = { pickProject = true }) {
                Text("Usar en proyecto")
            }
        }
    }

    if (addSection && current != null) {
        AddSectionDialog(
            onConfirm = { name ->
                val updated = current.copy(
                    sections = IdeaSections.addCustom(
                        current.sections,
                        current.id,
                        name,
                        "",
                        { java.util.UUID.randomUUID().toString() }
                    )
                )
                val added = updated.sections.lastOrNull()
                draft = updated
                if (added != null) expanded = expanded + added.id
                addSection = false
            },
            onDismiss = { addSection = false }
        )
    }

    if (pickProject) {
        ProjectPickerDialog(
            title = "Usar en proyecto",
            projects = projects,
            onPick = { project ->
                pickProject = false
                current?.let { viewModel.save(it) }
                viewModel.useInProject(project.id) { noteId ->
                    if (noteId != null) usedIn = project.name
                }
            },
            onDismiss = { pickProject = false },
            emptyMessage = "Crea un proyecto primero para copiar esta idea como nota."
        )
    }

    usedIn?.let { name ->
        AlertDialog(
            onDismissRequest = { usedIn = null },
            title = { Text("Idea copiada") },
            text = { Text("Se creó una nota en «$name». La idea original sigue en la biblioteca.") },
            confirmButton = {
                TextButton(onClick = { usedIn = null }) { Text("Cerrar") }
            }
        )
    }

    if (confirmDelete) {
        ConfirmDialog(
            title = "Eliminar idea",
            message = "Se quitará de la biblioteca. Esta acción no se puede deshacer.",
            onConfirm = {
                confirmDelete = false
                deleting[0] = true
                onDelete()
            },
            onDismiss = { confirmDelete = false }
        )
    }
}

@Composable
private fun AddSectionDialog(
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nueva sección") },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Nombre") },
                modifier = Modifier
                    .fillMaxWidth()
                    .keepVisibleOnFocus(),
                singleLine = true
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(name.ifBlank { "Sección" }) }) { Text("Añadir") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
