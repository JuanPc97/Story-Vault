package com.shadow.storyvault.ui.workspace

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Notes
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Redo
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Undo
import androidx.compose.material.icons.outlined.ViewTimeline
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shadow.storyvault.data.model.Act
import com.shadow.storyvault.data.model.StoryLine
import com.shadow.storyvault.domain.StoryLineKind
import com.shadow.storyvault.ui.canvas.CanvasScreen
import com.shadow.storyvault.ui.characters.CastScreen
import com.shadow.storyvault.ui.characters.CastSection
import com.shadow.storyvault.ui.notes.NotesScreen
import com.shadow.storyvault.ui.projects.NameDialog
import com.shadow.storyvault.ui.script.ScriptScreen
import com.shadow.storyvault.ui.components.SelectableChip
import com.shadow.storyvault.ui.theme.AppDimens
import com.shadow.storyvault.ui.timeline.TimelineScreen

enum class WorkspaceTab { Canvas, Timeline, Characters, Notes, Script }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkspaceScreen(
    viewModel: WorkspaceViewModel,
    welcomeMessage: String? = null,
    onBack: () -> Unit,
    onCreateEvent: (Float, Float) -> Unit,
    onOpenEvent: (String) -> Unit,
    onOpenCharacter: (String) -> Unit,
    onCreateCharacter: () -> Unit,
    onOpenScenario: (String) -> Unit,
    onCreateScenario: () -> Unit,
    onOpenNote: (String) -> Unit,
    onCreateNote: () -> Unit,
    onCreateNoteAt: (Float, Float) -> Unit,
    onSearch: () -> Unit
) {
    val project by viewModel.project.collectAsStateWithLifecycle()
    val events by viewModel.events.collectAsStateWithLifecycle()
    val notes by viewModel.notes.collectAsStateWithLifecycle()
    val connections by viewModel.connections.collectAsStateWithLifecycle()
    val characters by viewModel.characters.collectAsStateWithLifecycle()
    val scenarios by viewModel.scenarios.collectAsStateWithLifecycle()
    val acts by viewModel.acts.collectAsStateWithLifecycle()
    val storyLines by viewModel.storyLines.collectAsStateWithLifecycle()
    val tab by viewModel.tab.collectAsStateWithLifecycle()
    val castSection by viewModel.castSection.collectAsStateWithLifecycle()
    val scriptConfig by viewModel.scriptConfig.collectAsStateWithLifecycle()
    val eventRelations by viewModel.eventRelations.collectAsStateWithLifecycle()
    val filters by viewModel.filters.collectAsStateWithLifecycle()
    val canUndo by viewModel.canUndo.collectAsStateWithLifecycle()
    val canRedo by viewModel.canRedo.collectAsStateWithLifecycle()
    val selectionMode by viewModel.selectionMode.collectAsStateWithLifecycle()
    val selectedEventIds by viewModel.selectedEventIds.collectAsStateWithLifecycle()

    var menu by remember { mutableStateOf(false) }
    var showActs by remember { mutableStateOf(false) }
    var showLines by remember { mutableStateOf(false) }
    var showFilters by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf(false) }
    var canvasScale by remember { mutableFloatStateOf(1f) }
    var canvasPan by remember { mutableStateOf(Offset(48f, 72f)) }
    val timelineHScroll = rememberScrollState()
    val timelineVScroll = rememberScrollState()
    val notesListState = rememberLazyListState()
    val charactersGridState = rememberLazyGridState()
    val scenariosGridState = rememberLazyGridState()

    BackHandler(enabled = selectionMode) { viewModel.exitSelection() }

    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(welcomeMessage) {
        if (!welcomeMessage.isNullOrBlank()) {
            snackbar.showSnackbar(welcomeMessage)
        }
    }

    val visibleEvents = remember(events, filters) { filters.apply(events) }
    val visibleIds = remember(visibleEvents) { visibleEvents.map { it.id }.toSet() }
    val visibleConnections = remember(connections, visibleIds) {
        connections.filter { it.sourceEventId in visibleIds && it.targetEventId in visibleIds }
    }
    val visibleRelations = remember(eventRelations, visibleIds) {
        eventRelations.filter { it.sourceEventId in visibleIds && it.targetEventId in visibleIds }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = { Text(project?.name ?: "Proyecto") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Proyectos")
                    }
                },
                actions = {
                    IconButton(onClick = onSearch) {
                        Icon(Icons.Outlined.Search, "Buscar en proyecto")
                    }
                    IconButton(onClick = { menu = true }) {
                        Icon(Icons.Outlined.MoreVert, "Más")
                    }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(
                            text = { Text("Deshacer") },
                            onClick = { menu = false; viewModel.undo() },
                            enabled = canUndo,
                            leadingIcon = { Icon(Icons.Outlined.Undo, null) }
                        )
                        DropdownMenuItem(
                            text = { Text("Rehacer") },
                            onClick = { menu = false; viewModel.redo() },
                            enabled = canRedo,
                            leadingIcon = { Icon(Icons.Outlined.Redo, null) }
                        )
                        DropdownMenuItem(
                            text = { Text("Renombrar proyecto") },
                            onClick = { menu = false; renaming = true },
                            leadingIcon = { Icon(Icons.Outlined.Edit, null) }
                        )
                        DropdownMenuItem(
                            text = { Text("Actos") },
                            onClick = { menu = false; showActs = true },
                            leadingIcon = { Icon(Icons.Outlined.AutoStories, null) }
                        )
                        DropdownMenuItem(
                            text = { Text("Líneas argumentales") },
                            onClick = { menu = false; showLines = true },
                            leadingIcon = { Icon(Icons.Outlined.AccountTree, null) }
                        )
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = tab == WorkspaceTab.Canvas,
                    onClick = { viewModel.setTab(WorkspaceTab.Canvas) },
                    icon = { Icon(Icons.Outlined.GridView, null) },
                    label = { Text("Lienzo") }
                )
                NavigationBarItem(
                    selected = tab == WorkspaceTab.Timeline,
                    onClick = { viewModel.setTab(WorkspaceTab.Timeline) },
                    icon = { Icon(Icons.Outlined.ViewTimeline, null) },
                    label = { Text("Tiempo") }
                )
                NavigationBarItem(
                    selected = tab == WorkspaceTab.Characters,
                    onClick = { viewModel.setTab(WorkspaceTab.Characters) },
                    icon = { Icon(Icons.Outlined.People, null) },
                    label = { Text("Elenco") }
                )
                NavigationBarItem(
                    selected = tab == WorkspaceTab.Notes,
                    onClick = { viewModel.setTab(WorkspaceTab.Notes) },
                    icon = { Icon(Icons.AutoMirrored.Outlined.Notes, null) },
                    label = { Text("Notas") }
                )
                NavigationBarItem(
                    selected = tab == WorkspaceTab.Script,
                    onClick = { viewModel.setTab(WorkspaceTab.Script) },
                    icon = { Icon(Icons.Outlined.AutoStories, null) },
                    label = { Text("Guion") }
                )
            }
        }
    ) { padding ->
        androidx.compose.foundation.layout.Box(Modifier.padding(padding)) {
            when (tab) {
                WorkspaceTab.Canvas -> CanvasScreen(
                    events = visibleEvents,
                    notes = notes,
                    connections = visibleConnections,
                    relations = visibleRelations,
                    characters = characters,
                    scenarios = scenarios,
                    acts = acts,
                    storyLines = storyLines,
                    filters = filters,
                    onOpenFilters = { showFilters = true },
                    onClearFilters = viewModel::clearFilters,
                    selectionMode = selectionMode,
                    selectedEventIds = selectedEventIds,
                    onEnterSelection = viewModel::enterSelection,
                    onToggleSelected = viewModel::toggleSelected,
                    onExitSelection = viewModel::exitSelection,
                    onMoveEvents = viewModel::moveEvents,
                    onMoveNote = viewModel::updateNotePosition,
                    onOpenEvent = onOpenEvent,
                    onOpenNote = onOpenNote,
                    onCreateEvent = onCreateEvent,
                    onCreateNote = onCreateNoteAt,
                    onDeleteEvents = viewModel::deleteEvents,
                    onDuplicateEvents = { viewModel.duplicateEvents(it) },
                    onSetStoryLine = viewModel::setSelectedStoryLine,
                    onSetAct = viewModel::setSelectedAct,
                    onConnect = viewModel::addConnection,
                    onDeleteConnection = viewModel::deleteConnection,
                    canvasScale = canvasScale,
                    canvasPan = canvasPan,
                    onCanvasNavChange = { scale, pan ->
                        canvasScale = scale
                        canvasPan = pan
                    }
                )
                WorkspaceTab.Timeline -> TimelineScreen(
                    events = visibleEvents,
                    storyLines = storyLines,
                    acts = acts,
                    onOpenEvent = onOpenEvent,
                    onMoveOrder = { id, to ->
                        viewModel.moveEventOrder(id, to, visibleEvents.map { it.id })
                    },
                    onToggleVisible = viewModel::setStoryLineVisible,
                    filters = filters,
                    onOpenFilters = { showFilters = true },
                    onClearFilters = viewModel::clearFilters,
                    hScrollState = timelineHScroll,
                    vScrollState = timelineVScroll
                )
                WorkspaceTab.Characters -> CastScreen(
                    section = castSection,
                    onSectionChange = viewModel::setCastSection,
                    characters = characters,
                    scenarios = scenarios,
                    eventCountByScenario = events.groupingBy { it.scenarioId }.eachCount().mapNotNull { (id, count) ->
                        id?.let { it to count }
                    }.toMap(),
                    onOpenCharacter = {
                        viewModel.setCastSection(CastSection.Characters)
                        onOpenCharacter(it)
                    },
                    onCreateCharacter = {
                        viewModel.setCastSection(CastSection.Characters)
                        onCreateCharacter()
                    },
                    onOpenScenario = {
                        viewModel.setCastSection(CastSection.Scenarios)
                        onOpenScenario(it)
                    },
                    onCreateScenario = {
                        viewModel.setCastSection(CastSection.Scenarios)
                        onCreateScenario()
                    },
                    charactersGridState = charactersGridState,
                    scenariosGridState = scenariosGridState
                )
                WorkspaceTab.Notes -> NotesScreen(
                    notes = notes,
                    onOpen = onOpenNote,
                    onCreate = onCreateNote,
                    listState = notesListState
                )
                WorkspaceTab.Script -> ScriptScreen(
                    projectName = project?.name.orEmpty(),
                    acts = acts,
                    events = events,
                    characters = characters,
                    scenarios = scenarios,
                    relations = eventRelations,
                    config = scriptConfig,
                    onConfigChange = viewModel::updateScriptConfig
                )
            }
        }
    }

    if (renaming && project != null) {
        NameDialog(
            title = "Renombrar proyecto",
            initial = project!!.name,
            confirmLabel = "Guardar",
            onConfirm = { viewModel.renameProject(it); renaming = false },
            onDismiss = { renaming = false }
        )
    }
    if (showActs) {
        ActsSheet(
            acts = acts,
            onDismiss = { showActs = false },
            onAdd = { viewModel.addAct(it) },
            onRename = { act, name -> viewModel.renameAct(act, name) },
            onMove = { id, up -> viewModel.moveAct(id, up) },
            onDelete = { viewModel.deleteAct(it) }
        )
    }
    if (showLines) {
        StoryLinesSheet(
            lines = storyLines,
            onDismiss = { showLines = false },
            onAdd = { name, type -> viewModel.addStoryLine(name, type) },
            onRename = { viewModel.updateStoryLine(it) },
            onMove = { id, up -> viewModel.moveStoryLine(id, up) },
            onDelete = { viewModel.deleteStoryLine(it) },
            onToggle = { id, visible -> viewModel.setStoryLineVisible(id, visible) }
        )
    }
    if (showFilters) {
        FilterSheet(
            filters = filters,
            storyLines = storyLines,
            characters = characters,
            scenarios = scenarios,
            onChange = viewModel::setFilters,
            onDismiss = { showFilters = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ActsSheet(
    acts: List<Act>,
    onDismiss: () -> Unit,
    onAdd: (String) -> Unit,
    onRename: (Act, String) -> Unit,
    onMove: (String, Boolean) -> Unit,
    onDelete: (String) -> Unit
) {
    var newName by remember { mutableStateOf("") }
    var renaming by remember { mutableStateOf<Act?>(null) }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(AppDimens.spaceMd)
        ) {
            Text("Actos", style = androidx.compose.material3.MaterialTheme.typography.titleLarge)
            acts.forEach { act ->
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text(act.name, modifier = Modifier.weight(1f))
                    IconButton(onClick = { renaming = act }) { Icon(Icons.Outlined.Edit, "Renombrar") }
                    IconButton(onClick = { onMove(act.id, true) }) { Icon(Icons.Outlined.KeyboardArrowUp, "Subir") }
                    IconButton(onClick = { onMove(act.id, false) }) { Icon(Icons.Outlined.KeyboardArrowDown, "Bajar") }
                    IconButton(
                        onClick = { onDelete(act.id) },
                        enabled = acts.size > 1
                    ) { Icon(Icons.Outlined.Delete, "Eliminar") }
                }
            }
            OutlinedTextField(newName, { newName = it }, label = { Text("Nuevo acto") }, modifier = Modifier.fillMaxWidth())
            TextButton(onClick = {
                onAdd(newName.ifBlank { "Nuevo acto" })
                newName = ""
            }) { Text("Añadir acto") }
        }
    }
    renaming?.let { act ->
        NameDialog(
            title = "Renombrar acto",
            initial = act.name,
            confirmLabel = "Guardar",
            onConfirm = { onRename(act, it); renaming = null },
            onDismiss = { renaming = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StoryLinesSheet(
    lines: List<StoryLine>,
    onDismiss: () -> Unit,
    onAdd: (String, StoryLineKind) -> Unit,
    onRename: (StoryLine) -> Unit,
    onMove: (String, Boolean) -> Unit,
    onDelete: (String) -> Unit,
    onToggle: (String, Boolean) -> Unit
) {
    var newName by remember { mutableStateOf("") }
    var newType by remember { mutableStateOf(StoryLineKind.CUSTOM) }
    var renaming by remember { mutableStateOf<StoryLine?>(null) }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(AppDimens.spaceMd),
            verticalArrangement = Arrangement.spacedBy(AppDimens.spaceXs)
        ) {
            Text("Líneas argumentales", style = androidx.compose.material3.MaterialTheme.typography.titleLarge)
            lines.forEach { line ->
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "${line.name}${if (!line.visible) " (oculta)" else ""}",
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { onToggle(line.id, !line.visible) }) {
                        Text(if (line.visible) "Ocultar" else "Mostrar")
                    }
                    IconButton(onClick = { renaming = line }) { Icon(Icons.Outlined.Edit, null) }
                    IconButton(onClick = { onMove(line.id, true) }) { Icon(Icons.Outlined.KeyboardArrowUp, null) }
                    IconButton(onClick = { onMove(line.id, false) }) { Icon(Icons.Outlined.KeyboardArrowDown, null) }
                    IconButton(onClick = { onDelete(line.id) }, enabled = lines.size > 1) {
                        Icon(Icons.Outlined.Delete, null)
                    }
                }
            }
            OutlinedTextField(newName, { newName = it }, label = { Text("Nueva línea") }, modifier = Modifier.fillMaxWidth())
            Row(
                horizontalArrangement = Arrangement.spacedBy(AppDimens.spaceXs),
                modifier = Modifier.padding(vertical = AppDimens.spaceXs)
            ) {
                StoryLineKind.entries.take(4).forEach { kind ->
                    SelectableChip(
                        selected = newType == kind,
                        onClick = { newType = kind },
                        label = kind.label
                    )
                }
            }
            TextButton(onClick = {
                onAdd(newName.ifBlank { "Nueva línea" }, newType)
                newName = ""
            }) { Text("Añadir línea") }
        }
    }
    renaming?.let { line ->
        NameDialog(
            title = "Renombrar línea",
            initial = line.name,
            confirmLabel = "Guardar",
            onConfirm = { onRename(line.copy(name = it)); renaming = null },
            onDismiss = { renaming = null }
        )
    }
}
