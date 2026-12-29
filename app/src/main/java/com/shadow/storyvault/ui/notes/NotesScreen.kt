package com.shadow.storyvault.ui.notes

import android.app.Application
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddTask
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.shadow.storyvault.StoryVaultApplication
import com.shadow.storyvault.data.model.Note
import com.shadow.storyvault.data.model.Project
import com.shadow.storyvault.domain.NoteCopyGuard
import com.shadow.storyvault.domain.TextMatch
import com.shadow.storyvault.ui.components.ConfirmDialog
import com.shadow.storyvault.ui.components.CreateButton
import com.shadow.storyvault.ui.components.EmptyState
import com.shadow.storyvault.ui.components.PageField
import com.shadow.storyvault.ui.components.ProjectPickerDialog
import com.shadow.storyvault.ui.components.SearchField
import com.shadow.storyvault.ui.components.Tag
import com.shadow.storyvault.ui.components.VaultTopBar
import com.shadow.storyvault.ui.components.editorWindowInsets
import com.shadow.storyvault.ui.components.readable
import com.shadow.storyvault.ui.components.relativeDate
import com.shadow.storyvault.ui.components.rememberDraft
import com.shadow.storyvault.ui.theme.AppDimens
import com.shadow.storyvault.ui.theme.StoryType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Composable
fun NotesScreen(
    notes: List<Note>,
    onOpen: (String) -> Unit,
    onCreate: () -> Unit,
    gridState: LazyStaggeredGridState = rememberLazyStaggeredGridState()
) {
    if (notes.isEmpty()) {
        EmptyState(
            title = "Lo que aún no tiene sitio",
            body = "Una frase, una duda, un detalle. Cuando madure podrás convertirlo en acontecimiento.",
            actionLabel = "Escribir una nota", onAction = onCreate, modifier = Modifier.fillMaxSize()
        )
        return
    }
    var query by rememberSaveable { mutableStateOf("") }
    val shown = remember(notes, query) {
        if (query.isBlank()) notes
        else notes.filter { TextMatch.contains(it.title.orEmpty(), query.trim()) || TextMatch.contains(it.text, query.trim()) }
    }
    Box(Modifier.fillMaxSize()) {
        LazyVerticalStaggeredGrid(
            columns = StaggeredGridCells.Adaptive(160.dp), state = gridState,
            contentPadding = PaddingValues(start = AppDimens.spaceMd, end = AppDimens.spaceMd, top = 8.dp, bottom = 96.dp),
            horizontalArrangement = Arrangement.spacedBy(AppDimens.spaceSm), verticalItemSpacing = AppDimens.spaceSm
        ) {
            if (notes.size > 8) item(span = StaggeredGridItemSpan.FullLine) {
                SearchField(query, { query = it }, "Buscar en las notas")
            }
            items(shown, key = { it.id }) { note -> NoteCard(note, { onOpen(note.id) }, Modifier.animateItem()) }
        }
        CreateButton("Nota", onCreate, Modifier.align(Alignment.BottomEnd).padding(AppDimens.spaceMd))
    }
}

@Composable
private fun NoteCard(note: Note, onOpen: () -> Unit, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    // Papel de apunte: la esquina suelta lo distingue de las fichas.
    Surface(
        onOpen, modifier.fillMaxWidth(), shape = RoundedCornerShape(4.dp, 4.dp, 22.dp, 4.dp),
        color = colors.secondaryContainer, contentColor = colors.onSecondaryContainer
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            note.title?.ifBlank { null }?.let { Text(it, style = StoryType.subtitle, maxLines = 2, overflow = TextOverflow.Ellipsis) }
            Text(note.text.ifBlank { "Nota vacía" }, style = StoryType.excerpt, maxLines = 8, overflow = TextOverflow.Ellipsis)
            Text(relativeDate(note.updatedAt), style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(top = 2.dp))
            if (note.isOnCanvas) Tag("En el lienzo", color = colors.surface, icon = Icons.Outlined.GridView)
        }
    }
}

class NoteEditorViewModel(
    application: Application,
    private val noteId: String
) : AndroidViewModel(application) {
    private val app = application as StoryVaultApplication
    private val repo = app.container.repository
    private val ideas = app.container.ideaRepository
    private var lastCopyNoteId: String? = null
    private var lastCopyProjectId: String? = null
    private var lastCopyAt: Long = 0L

    val note = repo.observeNote(noteId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val projects = repo.observeProjects()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val copyMessage = MutableStateFlow<String?>(null)

    fun save(note: Note) = app.container.saves.submit { repo.saveNoteContent(note) }

    fun copyToProject(project: Project, current: Note, onDone: (Boolean) -> Unit) {
        val now = System.currentTimeMillis()
        if (!NoteCopyGuard.allow(lastCopyNoteId, lastCopyProjectId, lastCopyAt, noteId, project.id, now)) {
            onDone(false)
            return
        }
        lastCopyNoteId = noteId
        lastCopyProjectId = project.id
        lastCopyAt = now
        viewModelScope.launch {
            repo.saveNoteContent(current)
            val id = ideas.copyNoteToProject(noteId, project.id)
            copyMessage.value = if (id != null) {
                "Nota copiada a «${project.name}»."
            } else {
                "No se pudo copiar la nota."
            }
            onDone(id != null)
        }
    }

    fun clearCopyMessage() {
        copyMessage.value = null
    }

    companion object {
        fun factory(application: Application, id: String): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return NoteEditorViewModel(application, id) as T
                }
            }
    }
}

@Composable
fun NoteEditorScreen(
    viewModel: NoteEditorViewModel,
    onBack: () -> Unit,
    onDelete: () -> Unit,
    onConvert: () -> Unit
) {
    val stored by viewModel.note.collectAsStateWithLifecycle()
    val projects by viewModel.projects.collectAsStateWithLifecycle()
    val copyMessage by viewModel.copyMessage.collectAsStateWithLifecycle()
    val draft = rememberDraft(stored, viewModel::save)
    var menu by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var pickProject by remember { mutableStateOf(false) }
    val current = draft.value
    Scaffold(
        topBar = {
            VaultTopBar("Nota", onBack) {
                Box {
                    IconButton(onClick = { menu = true }) { Icon(Icons.Outlined.MoreVert, "Más") }
                    DropdownMenu(menu, { menu = false }) {
                        DropdownMenuItem(
                            { Text("Convertir en acontecimiento") }, { menu = false; draft.flush(); onConvert() },
                            leadingIcon = { Icon(Icons.Outlined.AddTask, null) }
                        )
                        DropdownMenuItem(
                            { Text("Copiar a otra historia") }, { menu = false; draft.flush(); pickProject = true },
                            leadingIcon = { Icon(Icons.Outlined.ContentCopy, null) }
                        )
                        DropdownMenuItem(
                            { Text("Eliminar nota") }, { menu = false; confirmDelete = true },
                            leadingIcon = { Icon(Icons.Outlined.Delete, null) }
                        )
                    }
                }
            }
        }
    ) { padding ->
        if (current == null) return@Scaffold
        Box(Modifier.fillMaxSize().editorWindowInsets(padding), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier.readable().fillMaxSize().verticalScroll(rememberScrollState())
                    .padding(horizontal = AppDimens.spaceLg).padding(bottom = AppDimens.spaceXl)
            ) {
                PageField(
                    current.title.orEmpty(), { draft.edit(current.copy(title = it.ifBlank { null })) }, "Título",
                    Modifier.fillMaxWidth(), style = StoryType.headline,
                    keyboardOptions = KeyboardOptions(KeyboardCapitalization.Sentences)
                )
                PageField(
                    current.text, { draft.edit(current.copy(text = it)) }, "Escribe sin preocuparte del orden",
                    Modifier.fillMaxWidth().padding(top = AppDimens.spaceXs), style = StoryType.body, minLines = 14,
                    keyboardOptions = KeyboardOptions(KeyboardCapitalization.Sentences)
                )
            }
        }
    }
    if (pickProject) ProjectPickerDialog(
        title = "Copiar a otra historia",
        projects = projects.filter { it.id != current?.projectId },
        onPick = { project ->
            pickProject = false
            current?.let { viewModel.copyToProject(project, it) { } }
        },
        onDismiss = { pickProject = false }
    )
    copyMessage?.let { message ->
        AlertDialog(
            onDismissRequest = viewModel::clearCopyMessage,
            text = { Text(message) },
            confirmButton = { TextButton(onClick = viewModel::clearCopyMessage) { Text("Entendido") } }
        )
    }
    if (confirmDelete) ConfirmDialog(
        title = "¿Eliminar esta nota?",
        message = "Se quitará de la lista y del lienzo. No se puede deshacer.",
        onConfirm = { confirmDelete = false; draft.discard(); onDelete() },
        onDismiss = { confirmDelete = false }
    )
}
