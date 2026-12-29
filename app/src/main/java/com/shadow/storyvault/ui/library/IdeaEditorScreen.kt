package com.shadow.storyvault.ui.library

import java.util.UUID
import com.shadow.storyvault.data.model.IdeaSection
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.runtime.saveable.rememberSaveable
import com.shadow.storyvault.ui.components.rememberDraft
import com.shadow.storyvault.ui.components.VaultTopBar
import com.shadow.storyvault.ui.components.VaultCard
import com.shadow.storyvault.ui.components.VaultRow
import com.shadow.storyvault.ui.components.VaultField
import com.shadow.storyvault.ui.components.VaultSheet
import com.shadow.storyvault.ui.components.PageField
import com.shadow.storyvault.ui.components.SectionHeader
import com.shadow.storyvault.ui.components.readable
import com.shadow.storyvault.ui.theme.StoryType
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import com.shadow.storyvault.domain.TextMatch
import androidx.compose.ui.unit.dp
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
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.shadow.storyvault.domain.LibraryCatalog
import com.shadow.storyvault.ui.components.AddChipButton
import com.shadow.storyvault.ui.components.ConfirmDialog
import com.shadow.storyvault.ui.components.ProjectPickerDialog
import com.shadow.storyvault.ui.components.SectionLabel
import com.shadow.storyvault.ui.components.SelectableChip
import com.shadow.storyvault.ui.components.editorWindowInsets
import com.shadow.storyvault.ui.components.keepVisibleOnFocus
import com.shadow.storyvault.ui.theme.AppDimens
import kotlinx.coroutines.flow.SharingStarted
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

    fun save(idea: Idea) = app.container.saves.submit { ideas.upsertIdea(idea) }

    fun useInProject(projectId: String, onDone: (String?) -> Unit) {
        viewModelScope.launch {
            app.container.saves.drain()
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

private val Sentences = KeyboardOptions(KeyboardCapitalization.Sentences)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IdeaEditorScreen(
    viewModel: IdeaEditorViewModel,
    onBack: () -> Unit,
    onDelete: () -> Unit
) {
    val stored by viewModel.idea.collectAsStateWithLifecycle()
    val projects by viewModel.projects.collectAsStateWithLifecycle()
    val allIdeas by viewModel.allTags.collectAsStateWithLifecycle()
    val draft = rememberDraft(stored, viewModel::save)
    var open by rememberSaveable { mutableStateOf<String?>(null) }
    var menu by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var pickProject by remember { mutableStateOf(false) }
    var pickCategory by remember { mutableStateOf(false) }
    var usedIn by remember { mutableStateOf<String?>(null) }
    var editTags by remember { mutableStateOf(false) }

    val current = draft.value
    val knownTags = remember(allIdeas, current?.tags) { LibraryCatalog.tagsOf(allIdeas + listOfNotNull(current)) }

    Scaffold(
        topBar = {
            VaultTopBar("Idea", onBack) {
                if (current == null) return@VaultTopBar
                FavoriteButton(current.favorite, { draft.edit(current.copy(favorite = !current.favorite)) })
                Box {
                    IconButton(onClick = { menu = true }) { Icon(Icons.Outlined.MoreVert, "Más") }
                    DropdownMenu(menu, { menu = false }) {
                        DropdownMenuItem(
                            { Text("Llevar a una historia") }, { menu = false; draft.flush(); pickProject = true },
                            leadingIcon = { Icon(Icons.AutoMirrored.Outlined.MenuBook, null) }
                        )
                        DropdownMenuItem(
                            { Text("Eliminar idea") }, { menu = false; confirmDelete = true },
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
            Column(
                Modifier.readable().fillMaxWidth().padding(bottom = AppDimens.spaceXl),
                verticalArrangement = Arrangement.spacedBy(AppDimens.spaceMd)
            ) {
                PageField(
                    current.title, { draft.edit(current.copy(title = it)) }, "¿Qué se te ha ocurrido?", Modifier.fillMaxWidth(),
                    keyboardOptions = Sentences
                )
                PageField(
                    current.description, { draft.edit(current.copy(description = it)) }, "Cuéntalo como te salga",
                    Modifier.fillMaxWidth(), style = StoryType.body, minLines = 4, keyboardOptions = Sentences
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SelectableChip(false, { pickCategory = true }, current.category.title, leadingIcon = current.category.icon)
                    current.tags.forEach { SelectableChip(false, { editTags = true }, IdeaTags.display(it)) }
                    SelectableChip(
                        false, { editTags = true }, if (current.tags.isEmpty()) "Etiquetas" else "Más", leadingIcon = Icons.Outlined.Add
                    )
                }
                Column {
                    SectionLabel("Estado")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        IdeaStatus.entries.forEach { status ->
                            SelectableChip(current.status == status, { draft.edit(current.copy(status = status)) }, status.label)
                        }
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeader("Apartados")
                    Text(
                        "Para seguir tirando del hilo. Usa los que te sirvan.", style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    current.sections.forEachIndexed { i, section ->
                        SectionCard(
                            section, open == section.id, i > 0, i < current.sections.lastIndex,
                            onToggle = { open = if (open == section.id) null else section.id },
                            onName = { draft.edit(current.copy(sections = IdeaSections.rename(current.sections, section.id, it))) },
                            onContent = { draft.edit(current.copy(sections = IdeaSections.updateContent(current.sections, section.id, it))) },
                            onMove = { draft.edit(current.copy(sections = IdeaSections.move(current.sections, section.id, i + it))) },
                            onRemove = { draft.edit(current.copy(sections = IdeaSections.remove(current.sections, section.id))) }
                        )
                    }
                    AddChipButton("Añadir apartado", {
                        val next = IdeaSections.addCustom(current.sections, current.id, "Apartado", "", { UUID.randomUUID().toString() })
                        draft.edit(current.copy(sections = next))
                        open = next.lastOrNull()?.id
                    })
                }
            }
        }
    }

    if (current != null && pickCategory) VaultSheet(
        "Categoría", { pickCategory = false }, subtitle = "Cambia los apartados sugeridos. Lo que ya has escrito se conserva."
    ) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            IdeaCategory.entries.forEach { category ->
                SelectableChip(current.category == category, {
                    draft.edit(IdeaSections.changeCategory(current, category) { UUID.randomUUID().toString() })
                    pickCategory = false
                }, category.title, leadingIcon = category.icon)
            }
        }
    }
    if (current != null && editTags) TagsSheet(current.tags, knownTags, { draft.edit(current.copy(tags = it)) }) { editTags = false }
    if (pickProject) ProjectPickerDialog(
        title = "¿A qué historia?",
        projects = projects,
        onPick = { project ->
            pickProject = false
            viewModel.useInProject(project.id) { noteId -> if (noteId != null) usedIn = project.name }
        },
        onDismiss = { pickProject = false },
        emptyMessage = "Crea antes una historia para poder llevarle esta idea."
    )
    usedIn?.let { name ->
        AlertDialog(
            onDismissRequest = { usedIn = null },
            text = { Text("Ya está entre las notas de «$name». La idea sigue también aquí.") },
            confirmButton = { TextButton(onClick = { usedIn = null }) { Text("Entendido") } }
        )
    }
    if (confirmDelete) ConfirmDialog(
        title = "¿Eliminar esta idea?",
        message = "Se quitará de la biblioteca. Las notas que hayas creado con ella no cambian. No se puede deshacer.",
        onConfirm = { confirmDelete = false; draft.discard(); onDelete() },
        onDismiss = { confirmDelete = false }
    )
}

@Composable
private fun SectionCard(
    section: IdeaSection, open: Boolean, canUp: Boolean, canDown: Boolean,
    onToggle: () -> Unit, onName: (String) -> Unit, onContent: (String) -> Unit, onMove: (Int) -> Unit, onRemove: () -> Unit
) {
    VaultCard(Modifier.fillMaxWidth()) {
        VaultRow(
            section.name.ifBlank { "Apartado" }, subtitle = if (open) null else section.content.trim().ifBlank { null },
            trailing = { Icon(if (open) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, if (open) "Cerrar" else "Abrir") },
            onClick = onToggle
        )
        if (open) Column(Modifier.padding(start = 12.dp, end = 12.dp, bottom = 4.dp)) {
            VaultField(
                section.content, onContent, Modifier.keepVisibleOnFocus(), placeholder = "Escribe…", minLines = 3, keyboardOptions = Sentences
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                PageField(
                    section.name, onName, "Nombre del apartado", Modifier.weight(1f).padding(vertical = 12.dp),
                    style = MaterialTheme.typography.bodyMedium, singleLine = true, keyboardOptions = Sentences
                )
                IconButton(onClick = { onMove(-1) }, enabled = canUp) { Icon(Icons.Outlined.KeyboardArrowUp, "Subir") }
                IconButton(onClick = { onMove(1) }, enabled = canDown) { Icon(Icons.Outlined.KeyboardArrowDown, "Bajar") }
                IconButton(onClick = onRemove) { Icon(Icons.Outlined.Delete, "Eliminar apartado") }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TagsSheet(tags: List<String>, known: List<String>, onChange: (List<String>) -> Unit, onDismiss: () -> Unit) {
    var text by remember { mutableStateOf("") }
    fun add() {
        if (text.isNotBlank()) onChange(IdeaTags.add(tags, text))
        text = ""
    }
    VaultSheet("Etiquetas", { add(); onDismiss() }) {
        VaultField(
            text, { text = it }, placeholder = "Escribe una y pulsa Hecho", singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done), keyboardActions = KeyboardActions(onDone = { add() })
        )
        val shown = (tags + known).distinctBy { TextMatch.fold(it) }
            .filter { text.isBlank() || TextMatch.contains(it, text.removePrefix("#").trim()) }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            shown.forEach { tag ->
                val on = tags.any { it.equals(tag, ignoreCase = true) }
                SelectableChip(on, {
                    onChange(if (on) IdeaTags.remove(tags, tag) else IdeaTags.add(tags, tag)); text = ""
                }, IdeaTags.display(tag))
            }
        }
    }
}
