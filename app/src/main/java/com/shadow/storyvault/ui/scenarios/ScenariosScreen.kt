package com.shadow.storyvault.ui.scenarios

import android.app.Application
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.shadow.storyvault.StoryVaultApplication
import com.shadow.storyvault.data.model.Event
import com.shadow.storyvault.data.model.Scenario
import com.shadow.storyvault.ui.components.ConfirmDialog
import com.shadow.storyvault.ui.components.EmptyState
import com.shadow.storyvault.ui.components.SectionLabel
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

@Composable
fun ScenariosScreen(
    scenarios: List<Scenario>,
    eventCountById: Map<String, Int>,
    onOpen: (String) -> Unit,
    onCreate: () -> Unit,
    gridState: LazyGridState = rememberLazyGridState()
) {
    Box(Modifier.fillMaxSize()) {
        if (scenarios.isEmpty()) {
            EmptyState(
                title = "Todavía no hay escenarios.",
                body = "Un escenario es el lugar de la historia. Asócialo después a los eventos.",
                actionLabel = "Crear escenario",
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
                items(scenarios, key = { it.id }) { scenario ->
                    val count = eventCountById[scenario.id] ?: 0
                    Card(onClick = { onOpen(scenario.id) }) {
                        Column {
                            StoredImage(
                                relativePath = scenario.imagePath,
                                contentDescription = scenario.name,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(120.dp),
                                placeholder = Icons.Outlined.Place,
                                corner = 0.dp
                            )
                            Column(Modifier.padding(AppDimens.spaceSm)) {
                                Text(
                                    scenario.name.ifBlank { "Sin nombre" },
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    if (count == 1) "1 evento" else "$count eventos",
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
            Icon(Icons.Outlined.Add, contentDescription = "Crear escenario")
        }
    }
}

class ScenarioEditorViewModel(
    application: Application,
    private val scenarioId: String
) : AndroidViewModel(application) {
    private val app = application as StoryVaultApplication
    private val repo = app.container.repository
    private val images = app.container.imageStore

    val scenario = repo.observeScenario(scenarioId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun save(scenario: Scenario) {
        viewModelScope.launch { repo.upsertScenario(scenario) }
    }

    fun importImage(uri: Uri) {
        viewModelScope.launch {
            val current = scenario.value ?: repo.observeScenario(scenarioId).first() ?: return@launch
            val path = images.copyFromUri(uri) ?: return@launch
            current.imagePath?.let { images.delete(it) }
            repo.upsertScenario(current.copy(imagePath = path))
        }
    }

    fun removeImage() {
        viewModelScope.launch {
            val current = scenario.value ?: repo.observeScenario(scenarioId).first() ?: return@launch
            current.imagePath?.let { images.delete(it) }
            repo.upsertScenario(current.copy(imagePath = null))
        }
    }

    companion object {
        fun factory(application: Application, id: String): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return ScenarioEditorViewModel(application, id) as T
                }
            }
    }
}

@OptIn(ExperimentalMaterial3Api::class, FlowPreview::class)
@Composable
fun ScenarioEditorScreen(
    viewModel: ScenarioEditorViewModel,
    events: List<Event>,
    onBack: () -> Unit,
    onDelete: () -> Unit,
    onOpenEvent: (String) -> Unit = {},
    onCommitEdit: (Scenario, Scenario) -> Unit = { _, _ -> }
) {
    val scenario by viewModel.scenario.collectAsStateWithLifecycle()
    var draft by remember { mutableStateOf<Scenario?>(null) }
    var original by remember { mutableStateOf<Scenario?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }
    val deletingRef = remember { booleanArrayOf(false) }

    LaunchedEffect(scenario?.id) {
        if (draft == null) {
            draft = scenario
            original = scenario
        }
    }
    LaunchedEffect(scenario) {
        val current = scenario ?: return@LaunchedEffect
        if (draft == null) {
            draft = current
            original = current
        }
    }
    LaunchedEffect(scenario?.imagePath) {
        val img = scenario?.imagePath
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

    val current = draft ?: scenario
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(current?.name?.ifBlank { "Escenario" } ?: "Escenario") },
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
        val related = events.filter { it.scenarioId == current.id }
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
                    .height(180.dp),
                placeholder = Icons.Outlined.Place
            )
            Row(horizontalArrangement = Arrangement.spacedBy(AppDimens.spaceSm)) {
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
            }
            OutlinedTextField(
                current.name,
                { draft = current.copy(name = it) },
                label = { Text("Nombre") },
                modifier = Modifier.fillMaxWidth().keepVisibleOnFocus()
            )
            OutlinedTextField(
                current.description,
                { draft = current.copy(description = it) },
                label = { Text("Descripción") },
                modifier = Modifier.fillMaxWidth().keepVisibleOnFocus(),
                minLines = 4
            )
            SectionLabel("Eventos asociados")
            if (related.isEmpty()) {
                Text(
                    "Ningún evento usa este escenario todavía.",
                    style = MaterialTheme.typography.bodyMedium
                )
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
            title = "Eliminar escenario",
            message = "Los eventos no se borran: solo dejarán de tener este escenario.",
            onConfirm = {
                confirmDelete = false
                deletingRef[0] = true
                onDelete()
            },
            onDismiss = { confirmDelete = false }
        )
    }
}
