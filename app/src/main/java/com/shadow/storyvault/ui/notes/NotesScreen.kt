package com.shadow.storyvault.ui.notes

import android.app.Application
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Transform
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.shadow.storyvault.StoryVaultApplication
import com.shadow.storyvault.data.model.Note
import com.shadow.storyvault.data.model.Project
import com.shadow.storyvault.domain.NoteCopyGuard
import com.shadow.storyvault.ui.components.ConfirmDialog
import com.shadow.storyvault.ui.components.EmptyState
import com.shadow.storyvault.ui.components.ProjectPickerDialog
import com.shadow.storyvault.ui.components.editorWindowInsets
import com.shadow.storyvault.ui.components.keepVisibleOnFocus
import com.shadow.storyvault.ui.theme.AppDimens
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Composable
fun NotesScreen(
    notes: List<Note>,
    onOpen: (String) -> Unit,
    onCreate: () -> Unit,
    listState: LazyListState = rememberLazyListState()
) {
    Box(Modifier.fillMaxSize()) {
        if (notes.isEmpty()) {
            EmptyState(
                title = "Guarda aquí las ideas que todavía no sabes dónde colocar.",
                body = "Las notas pueden vivir solo en esta lista o también en el lienzo. Cuando una idea madure, conviértela en evento.",
                actionLabel = "Crear nota",
                onAction = onCreate
            )
        } else {
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(AppDimens.spaceMd),
                verticalArrangement = Arrangement.spacedBy(AppDimens.spaceSm)
            ) {
                items(notes, key = { it.id }) { note ->
                    Card(onClick = { onOpen(note.id) }, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(AppDimens.spaceMd)) {
                            Text(
                                note.title?.ifBlank { "Sin título" } ?: "Sin título",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                note.text.ifBlank { "Vacía" },
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (note.isOnCanvas) {
                                Text(
                                    "En el lienzo",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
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
            Icon(Icons.Outlined.Add, contentDescription = "Crear nota")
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

    fun save(note: Note) {
        viewModelScope.launch { repo.upsertNote(note) }
    }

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
            repo.upsertNote(current)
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

@OptIn(ExperimentalMaterial3Api::class, FlowPreview::class)
@Composable
fun NoteEditorScreen(
    viewModel: NoteEditorViewModel,
    onBack: () -> Unit,
    onDelete: () -> Unit,
    onConvert: () -> Unit
) {
    val note by viewModel.note.collectAsStateWithLifecycle()
    val projects by viewModel.projects.collectAsStateWithLifecycle()
    val copyMessage by viewModel.copyMessage.collectAsStateWithLifecycle()
    var draft by remember { mutableStateOf<Note?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }
    var pickProject by remember { mutableStateOf(false) }

    LaunchedEffect(note) {
        if (draft == null && note != null) draft = note
    }
    LaunchedEffect(Unit) {
        snapshotFlow { draft }.filterNotNull().debounce(450).collect { viewModel.save(it) }
    }

    val current = draft ?: note
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Nota") },
                navigationIcon = {
                    IconButton(onClick = {
                        current?.let { viewModel.save(it) }
                        onBack()
                    }) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Volver") }
                },
                actions = {
                    IconButton(onClick = onConvert) {
                        Icon(Icons.Outlined.Transform, "Convertir en evento")
                    }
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
                .padding(horizontal = AppDimens.spaceMd, vertical = AppDimens.spaceSm),
            verticalArrangement = Arrangement.spacedBy(AppDimens.spaceSm)
        ) {
            OutlinedTextField(
                value = current.title.orEmpty(),
                onValueChange = { draft = current.copy(title = it.ifBlank { null }) },
                label = { Text("Título (opcional)") },
                modifier = Modifier
                    .fillMaxWidth()
                    .keepVisibleOnFocus()
            )
            OutlinedTextField(
                value = current.text,
                onValueChange = { draft = current.copy(text = it) },
                label = { Text("Texto") },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .keepVisibleOnFocus(),
                minLines = 8
            )
            TextButton(onClick = onConvert) { Text("Convertir en evento") }
            TextButton(
                onClick = {
                    current.let { viewModel.save(it) }
                    pickProject = true
                }
            ) { Text("Copiar a proyecto") }
        }
    }
    if (pickProject) {
        ProjectPickerDialog(
            title = "Copiar a proyecto",
            projects = projects,
            onPick = { project ->
                pickProject = false
                current?.let { viewModel.copyToProject(project, it) { } }
            },
            onDismiss = { pickProject = false }
        )
    }
    copyMessage?.let { message ->
        AlertDialog(
            onDismissRequest = viewModel::clearCopyMessage,
            title = { Text("Nota copiada") },
            text = { Text(message) },
            confirmButton = {
                TextButton(onClick = viewModel::clearCopyMessage) { Text("Cerrar") }
            }
        )
    }
    if (confirmDelete) {
        ConfirmDialog(
            title = "Eliminar nota",
            message = "Se quitará de la lista y del lienzo si estaba colocada.",
            onConfirm = {
                confirmDelete = false
                onDelete()
            },
            onDismiss = { confirmDelete = false }
        )
    }
}
