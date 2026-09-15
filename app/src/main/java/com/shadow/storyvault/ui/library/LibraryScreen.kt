package com.shadow.storyvault.ui.library

import android.app.Application
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.shadow.storyvault.StoryVaultApplication
import com.shadow.storyvault.data.model.Idea
import com.shadow.storyvault.domain.IdeaFilters
import com.shadow.storyvault.domain.IdeaLibraryQuery
import com.shadow.storyvault.domain.IdeaQuickFilter
import com.shadow.storyvault.domain.IdeaTags
import com.shadow.storyvault.domain.LibraryImportResult
import com.shadow.storyvault.ui.components.EmptyState
import com.shadow.storyvault.ui.components.SelectableChip
import com.shadow.storyvault.ui.theme.AppDimens
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.nio.charset.StandardCharsets

class LibraryViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as StoryVaultApplication
    private val repo = app.container.ideaRepository
    private val exporter = app.container.libraryExporter

    private val query = MutableStateFlow("")
    private val filters = MutableStateFlow(IdeaFilters.NONE)
    private val quick = MutableStateFlow(IdeaQuickFilter.ALL)
    val importMessage = MutableStateFlow<String?>(null)

    val ideas = repo.observeIdeas()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val searchQuery = query.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "")
    val ideaFilters = filters.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), IdeaFilters.NONE)
    val quickFilter = quick.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), IdeaQuickFilter.ALL)

    val visibleIdeas = combine(ideas, query, filters, quick) { list, q, f, preset ->
        IdeaLibraryQuery.visible(list, q, f, preset)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun setQuery(value: String) {
        query.value = value
    }

    fun setFilters(value: IdeaFilters) {
        filters.value = value
    }

    fun setQuick(value: IdeaQuickFilter) {
        quick.value = if (quick.value == value && value != IdeaQuickFilter.ALL) {
            IdeaQuickFilter.ALL
        } else {
            value
        }
    }

    fun toggleFavorite(idea: Idea) {
        viewModelScope.launch { repo.setFavorite(idea.id, !idea.favorite) }
    }

    fun exportLibrary() {
        viewModelScope.launch {
            exporter.shareBackup(repo.exportBackup())
        }
    }

    fun importLibrary(raw: String) {
        viewModelScope.launch {
            val result = repo.importBackup(raw)
            importMessage.value = if (result == null) {
                "El archivo no es una copia de StoryVault."
            } else {
                importSummary(result)
            }
        }
    }

    fun clearImportMessage() {
        importMessage.value = null
    }

    companion object {
        fun factory(application: Application): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return LibraryViewModel(application) as T
                }
            }

        fun importSummary(result: LibraryImportResult): String = buildString {
            append("Se añadieron ${result.imported.size} ideas.")
            if (result.skippedDuplicates > 0) {
                append(" Se omitieron ${result.skippedDuplicates} duplicados.")
            }
            if (result.imported.isEmpty() && result.skippedDuplicates == 0) {
                clear()
                append("No había ideas nuevas que importar.")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LibraryScreen(
    viewModel: LibraryViewModel,
    onBack: () -> Unit,
    onCreate: () -> Unit,
    onOpenIdea: (String) -> Unit
) {
    val visible by viewModel.visibleIdeas.collectAsStateWithLifecycle()
    val all by viewModel.ideas.collectAsStateWithLifecycle()
    val query by viewModel.searchQuery.collectAsStateWithLifecycle()
    val filters by viewModel.ideaFilters.collectAsStateWithLifecycle()
    val quick by viewModel.quickFilter.collectAsStateWithLifecycle()
    val importMessage by viewModel.importMessage.collectAsStateWithLifecycle()
    val tags = remember(all) {
        all.flatMap { it.tags }.distinctBy { it.lowercase() }.sortedBy { it.lowercase() }
    }
    var menu by remember { mutableStateOf(false) }
    var showFilters by remember { mutableStateOf(false) }
    var pendingImport by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val importer = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        val text = runCatching {
            context.contentResolver.openInputStream(uri)?.use {
                it.readBytes().toString(StandardCharsets.UTF_8)
            }
        }.getOrNull()
        if (text.isNullOrBlank()) {
            viewModel.importMessage.value = "No se pudo leer el archivo."
        } else {
            pendingImport = text
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Biblioteca")
                        Text(
                            "Ideas narrativas",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Volver")
                    }
                },
                actions = {
                    IconButton(onClick = { menu = true }) {
                        Icon(Icons.Outlined.MoreVert, "Más")
                    }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(
                            text = { Text("Exportar biblioteca") },
                            onClick = {
                                menu = false
                                viewModel.exportLibrary()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Importar biblioteca") },
                            onClick = {
                                menu = false
                                importer.launch(arrayOf("application/json", "application/octet-stream", "*/*"))
                            }
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onCreate) {
                Icon(Icons.Outlined.Add, contentDescription = "Nueva idea")
            }
        }
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = viewModel::setQuery,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = AppDimens.spaceMd),
                label = { Text("Buscar en la biblioteca…") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                singleLine = true
            )
            LibraryFilterActionButton(
                filters = filters,
                onOpen = { showFilters = true },
                onClear = { viewModel.setFilters(IdeaFilters.NONE) },
                modifier = Modifier.padding(horizontal = AppDimens.spaceXs)
            )
            FlowRow(
                modifier = Modifier.padding(horizontal = AppDimens.spaceMd),
                horizontalArrangement = Arrangement.spacedBy(AppDimens.spaceXs),
                verticalArrangement = Arrangement.spacedBy(AppDimens.spaceXs)
            ) {
                IdeaQuickFilter.entries.forEach { preset ->
                    SelectableChip(
                        selected = quick == preset,
                        onClick = { viewModel.setQuick(preset) },
                        label = preset.label
                    )
                }
            }
            Spacer(Modifier.height(AppDimens.spaceSm))
            if (all.isEmpty()) {
                EmptyState(
                    title = "La biblioteca está vacía",
                    body = "Guarda aquí ideas sueltas: un título basta. Las plantillas ayudan a pensar, nunca son obligatorias.",
                    actionLabel = "Nueva idea",
                    onAction = onCreate
                )
            } else if (visible.isEmpty()) {
                EmptyState(
                    title = "Nada coincide",
                    body = "Prueba otra búsqueda o limpia los filtros.",
                    actionLabel = if (filters.isActive) "Limpiar filtros" else null,
                    onAction = if (filters.isActive) {
                        { viewModel.setFilters(IdeaFilters.NONE) }
                    } else {
                        null
                    }
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(
                        start = AppDimens.spaceMd,
                        end = AppDimens.spaceMd,
                        bottom = 88.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(AppDimens.spaceSm),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(visible, key = { it.id }) { idea ->
                        IdeaCard(
                            idea = idea,
                            onOpen = { onOpenIdea(idea.id) },
                            onToggleFavorite = { viewModel.toggleFavorite(idea) }
                        )
                    }
                }
            }
        }
    }

    if (showFilters) {
        LibraryFilterSheet(
            filters = filters,
            availableTags = tags,
            onChange = viewModel::setFilters,
            onDismiss = { showFilters = false }
        )
    }

    pendingImport?.let { raw ->
        AlertDialog(
            onDismissRequest = { pendingImport = null },
            title = { Text("Importar biblioteca") },
            text = {
                Text(
                    "Las ideas del archivo se añadirán a las que ya tienes. " +
                        "No se borra la biblioteca actual. Si algo coincide, se omite."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.importLibrary(raw)
                        pendingImport = null
                    }
                ) { Text("Importar") }
            },
            dismissButton = {
                TextButton(onClick = { pendingImport = null }) { Text("Cancelar") }
            }
        )
    }

    importMessage?.let { message ->
        AlertDialog(
            onDismissRequest = viewModel::clearImportMessage,
            title = { Text("Copia de seguridad") },
            text = { Text(message) },
            confirmButton = {
                TextButton(onClick = viewModel::clearImportMessage) { Text("Cerrar") }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun IdeaCard(
    idea: Idea,
    onOpen: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    Card(
        onClick = onOpen,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(AppDimens.spaceMd)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    idea.title.ifBlank { "Sin título" },
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        Icons.Outlined.Star,
                        contentDescription = if (idea.favorite) "Quitar de favoritas" else "Marcar favorita",
                        tint = if (idea.favorite) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outline
                    )
                }
            }
            Text(
                "${idea.category.emoji} ${idea.category.label} · ${idea.status.label}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (idea.tags.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(AppDimens.spaceXs),
                    modifier = Modifier.padding(top = AppDimens.spaceXs)
                ) {
                    idea.tags.take(4).forEach { tag ->
                        Text(
                            IdeaTags.display(tag),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}
