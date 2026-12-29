package com.shadow.storyvault.ui.library

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.IosShare
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FilterList
import com.shadow.storyvault.ui.components.CreateButton
import com.shadow.storyvault.ui.components.SearchField
import com.shadow.storyvault.ui.components.ScrollRow
import com.shadow.storyvault.ui.components.VaultTopBar
import com.shadow.storyvault.ui.components.VaultCard
import com.shadow.storyvault.ui.theme.StoryType
import com.shadow.storyvault.ui.components.plural
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import android.app.Application
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.ViewModule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.shadow.storyvault.domain.IdeaCategory
import com.shadow.storyvault.domain.IdeaFilters
import com.shadow.storyvault.domain.IdeaLibraryQuery
import com.shadow.storyvault.domain.IdeaQuickFilter
import com.shadow.storyvault.domain.IdeaStatus
import com.shadow.storyvault.domain.IdeaTags
import com.shadow.storyvault.domain.LibraryCatalog
import com.shadow.storyvault.domain.LibraryImportResult
import com.shadow.storyvault.domain.LibraryLayout
import com.shadow.storyvault.domain.LibraryViewMode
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
    private val prefs = app.container.preferences

    private val query = MutableStateFlow("")
    private val filters = MutableStateFlow(IdeaFilters.NONE)
    private val quick = MutableStateFlow(IdeaQuickFilter.ALL)
    val importMessage = MutableStateFlow<String?>(null)

    val ideas = repo.observeIdeas()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val searchQuery = query.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "")
    val ideaFilters = filters.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), IdeaFilters.NONE)
    val quickFilter = quick.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), IdeaQuickFilter.ALL)
    val viewMode = prefs.libraryViewMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LibraryViewMode.NORMAL)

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

    fun setViewMode(mode: LibraryViewMode) {
        viewModelScope.launch { prefs.setLibraryViewMode(mode) }
    }

    fun toggleTag(tag: String) {
        filters.value = filters.value.toggleTag(tag)
    }

    fun clearBrowse() {
        query.value = ""
        filters.value = IdeaFilters.NONE
        quick.value = IdeaQuickFilter.ALL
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

@Composable
fun LibraryScreen(
    viewModel: LibraryViewModel,
    onCreate: () -> Unit,
    onOpenIdea: (String) -> Unit
) {
    val visible by viewModel.visibleIdeas.collectAsStateWithLifecycle()
    val all by viewModel.ideas.collectAsStateWithLifecycle()
    val query by viewModel.searchQuery.collectAsStateWithLifecycle()
    val filters by viewModel.ideaFilters.collectAsStateWithLifecycle()
    val quick by viewModel.quickFilter.collectAsStateWithLifecycle()
    val viewMode by viewModel.viewMode.collectAsStateWithLifecycle()
    val importMessage by viewModel.importMessage.collectAsStateWithLifecycle()
    val catalogTags = remember(all) { LibraryCatalog.tagsOf(all) }
    var menu by remember { mutableStateOf(false) }
    var modes by remember { mutableStateOf(false) }
    var showFilters by remember { mutableStateOf(false) }
    var showTagPicker by remember { mutableStateOf(false) }
    var pendingImport by remember { mutableStateOf<String?>(null) }
    val gridState = rememberLazyStaggeredGridState()
    val browseActive = query.isNotBlank() || filters.isActive || quick != IdeaQuickFilter.ALL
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

    LaunchedEffect(query, filters, quick, viewMode) {
        gridState.scrollToItem(0)
    }

    Scaffold(
        topBar = {
            VaultTopBar("Biblioteca", null, subtitle = if (all.isEmpty()) null else plural(all.size, "idea", "ideas")) {
                Box {
                    IconButton(onClick = { modes = true }) { Icon(iconFor(viewMode), "Cambiar la vista") }
                    DropdownMenu(modes, { modes = false }) {
                        LibraryViewMode.entries.forEach { mode ->
                            DropdownMenuItem(
                                { Text(mode.label) }, { modes = false; viewModel.setViewMode(mode) },
                                leadingIcon = { Icon(iconFor(mode), null) },
                                trailingIcon = if (mode == viewMode) ({ Icon(Icons.Outlined.Check, "Vista actual") }) else null
                            )
                        }
                    }
                }
                Box {
                    IconButton(onClick = { menu = true }) { Icon(Icons.Outlined.MoreVert, "Más") }
                    DropdownMenu(menu, { menu = false }) {
                        DropdownMenuItem(
                            { Text("Exportar biblioteca") }, { menu = false; viewModel.exportLibrary() },
                            leadingIcon = { Icon(Icons.Outlined.IosShare, null) }
                        )
                        DropdownMenuItem(
                            { Text("Importar biblioteca") },
                            { menu = false; importer.launch(arrayOf("application/json", "application/octet-stream", "*/*")) },
                            leadingIcon = { Icon(Icons.Outlined.FileDownload, null) }
                        )
                    }
                }
            }
        },
        floatingActionButton = { if (all.isNotEmpty()) CreateButton("Idea", onCreate) }
    ) { padding ->
        if (all.isEmpty()) {
            EmptyState(
                title = "Ideas sin dueño",
                body = "Lo que se te ocurre y aún no pertenece a ninguna historia. Con un título basta.",
                actionLabel = "Guardar una idea", onAction = onCreate, modifier = Modifier.fillMaxSize().padding(padding)
            )
            return@Scaffold
        }
        Column(Modifier.fillMaxSize().padding(padding)) {
            SearchField(
                query, viewModel::setQuery, "Buscar en la biblioteca", Modifier.padding(horizontal = AppDimens.spaceMd)
            )
            ScrollRow(Modifier.padding(vertical = 4.dp), padding = AppDimens.spaceMd) {
                SelectableChip(
                    filters.isActive, { showFilters = true }, if (filters.isActive) filters.chipLabel else "Filtrar",
                    leadingIcon = Icons.Outlined.FilterList
                )
                IdeaQuickFilter.entries.forEach { preset ->
                    SelectableChip(quick == preset, { viewModel.setQuick(preset) }, preset.label)
                }
            }
            ActiveFilterChips(filters, viewModel::setFilters) { showTagPicker = true }
            if (visible.isEmpty()) {
                EmptyState(
                    title = "Nada coincide",
                    body = "Prueba con otra palabra o quita algún filtro.",
                    actionLabel = if (browseActive) "Ver todas" else null,
                    onAction = if (browseActive) viewModel::clearBrowse else null,
                    modifier = Modifier.weight(1f)
                )
            } else BoxWithConstraints(Modifier.weight(1f)) {
                LazyVerticalStaggeredGrid(
                    StaggeredGridCells.Fixed(LibraryLayout.columns(viewMode, maxWidth.value.toInt())), Modifier.fillMaxSize(),
                    state = gridState,
                    contentPadding = PaddingValues(start = AppDimens.spaceMd, end = AppDimens.spaceMd, top = 4.dp, bottom = 96.dp),
                    horizontalArrangement = Arrangement.spacedBy(AppDimens.spaceSm), verticalItemSpacing = AppDimens.spaceSm
                ) {
                    items(visible, key = { it.id }) { idea ->
                        IdeaCard(idea, viewMode, { onOpenIdea(idea.id) }, { viewModel.toggleFavorite(idea) }, Modifier.animateItem())
                    }
                }
            }
        }
    }

    if (showFilters) {
        LibraryFilterSheet(
            filters = filters,
            availableTags = catalogTags,
            onChange = viewModel::setFilters,
            onOpenTags = { showTagPicker = true },
            onDismiss = { showFilters = false }
        )
    }

    if (showTagPicker) {
        LibraryTagPickerDialog(
            title = "Filtrar por etiquetas",
            tags = catalogTags,
            selected = filters.tags,
            onToggle = viewModel::toggleTag,
            onDismiss = { showTagPicker = false },
            helper = "Se muestran las ideas que tengan cualquiera de las etiquetas elegidas.",
            onClear = { viewModel.setFilters(filters.copy(tags = emptySet())) }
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

private fun iconFor(mode: LibraryViewMode): ImageVector = when (mode) {
    LibraryViewMode.COMPACT -> Icons.Outlined.Apps
    LibraryViewMode.NORMAL -> Icons.Outlined.GridView
    LibraryViewMode.LARGE -> Icons.Outlined.ViewModule
    LibraryViewMode.LIST -> Icons.AutoMirrored.Outlined.ViewList
}

@Composable
private fun ActiveFilterChips(filters: IdeaFilters, onChange: (IdeaFilters) -> Unit, onOpenTags: () -> Unit) {
    if (!filters.isActive) return
    ScrollRow(Modifier.padding(bottom = 4.dp), padding = AppDimens.spaceMd) {
        filters.categories.forEach { id ->
            SelectableChip(true, { onChange(filters.withoutCategory(id)) }, IdeaCategory.fromId(id).title)
        }
        filters.statuses.forEach { id ->
            SelectableChip(true, { onChange(filters.withoutStatus(id)) }, IdeaStatus.fromId(id).label)
        }
        if (filters.favoriteOnly) SelectableChip(true, { onChange(filters.copy(favoriteOnly = false)) }, "Favoritas")
        if (filters.tags.isNotEmpty()) SelectableChip(true, onOpenTags, filters.tagsChipLabel)
    }
}

@Composable
private fun IdeaCard(
    idea: Idea,
    mode: LibraryViewMode,
    onOpen: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier
) {
    val content = LibraryLayout.card(idea, mode)
    val compact = mode == LibraryViewMode.COMPACT
    VaultCard(modifier.fillMaxWidth(), onClick = onOpen) {
        Column(Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp, top = 4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IdeaGlyph(idea.category, if (compact) 24.dp else 28.dp)
                Text(
                    if (compact) "" else idea.category.title, style = MaterialTheme.typography.labelMedium, maxLines = 1,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(start = 8.dp)
                )
                FavoriteButton(idea.favorite, onToggleFavorite, Modifier.offset(x = 12.dp))
            }
            Text(
                content.title, style = if (compact) StoryType.small else StoryType.subtitle,
                maxLines = if (compact) 3 else 4, overflow = TextOverflow.Ellipsis
            )
            if (!compact) idea.description.trim().ifBlank { null }?.let {
                Text(
                    it, style = StoryType.excerpt, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = if (mode == LibraryViewMode.NORMAL) 4 else 6, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            val line = listOfNotNull(idea.status.label.takeIf { !compact && idea.status != IdeaStatus.IDEA }) +
                content.tags.map { IdeaTags.display(it) }
            if (line.isNotEmpty()) Text(
                line.joinToString("  "), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary,
                maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}
