package com.shadow.storyvault.ui.workspace

import com.shadow.storyvault.ui.components.BarLabel
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRail
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Box
import com.shadow.storyvault.ui.projects.ProjectDetailsSheet
import com.shadow.storyvault.ui.theme.StoryType
import com.shadow.storyvault.ui.overview.OverviewScreen
import com.shadow.storyvault.ui.components.VaultSheet
import com.shadow.storyvault.ui.components.VaultField
import com.shadow.storyvault.ui.components.Segmented
import com.shadow.storyvault.domain.StoryProgress
import com.shadow.storyvault.domain.ProjectStatus
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Button
import androidx.compose.material.icons.outlined.Dashboard
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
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
import androidx.compose.material3.TopAppBarDefaults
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

enum class WorkspaceTab { Overview, Canvas, Timeline, Characters, Notes }

enum class TextSection(val label: String) { Notes("Notas"), Script("Guion") }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkspaceScreen(
    viewModel: WorkspaceViewModel,
    welcomeMessage: String? = null,
    onBack: () -> Unit,
    onOpenEvent: (String) -> Unit,
    onOpenCharacter: (String) -> Unit,
    onCreateCharacter: () -> Unit,
    onOpenScenario: (String) -> Unit,
    onCreateScenario: () -> Unit,
    onOpenNote: (String) -> Unit,
    onCreateNote: () -> Unit,
    onCreateNoteAt: (Float, Float) -> Unit,
    onSearch: () -> Unit,
    onOpenReview: () -> Unit,
    onOpenSecrets: () -> Unit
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

    val relationships by viewModel.relationships.collectAsStateWithLifecycle()
    val stages by viewModel.stages.collectAsStateWithLifecycle()
    val textSection by viewModel.textSection.collectAsStateWithLifecycle()
    val timeView by viewModel.timeView.collectAsStateWithLifecycle()
    val secrets by viewModel.secrets.collectAsStateWithLifecycle()
    val review by viewModel.review.collectAsStateWithLifecycle()
    val progress by viewModel.progress.collectAsStateWithLifecycle()
    var quickEvent by remember { mutableStateOf<QuickRequest?>(null) }
    var editDetails by remember { mutableStateOf(false) }

    var menu by remember { mutableStateOf(false) }
    var showActs by remember { mutableStateOf(false) }
    var showLines by remember { mutableStateOf(false) }
    var showFilters by remember { mutableStateOf(false) }
    val notesGridState = rememberLazyStaggeredGridState()
    val charactersGridState = rememberLazyGridState()
    val scenariosGridState = rememberLazyGridState()

    BackHandler(enabled = selectionMode) { viewModel.exitSelection() }

    val rail = LocalConfiguration.current.screenWidthDp >= 600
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
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                title = { Text(project?.name ?: "Historia", style = StoryType.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Volver a tus historias")
                    }
                },
                actions = {
                    if (canUndo) IconButton(onClick = { viewModel.undo() }) { Icon(Icons.Outlined.Undo, "Deshacer") }
                    if (canRedo) IconButton(onClick = { viewModel.redo() }) { Icon(Icons.Outlined.Redo, "Rehacer") }
                    IconButton(onClick = onSearch) {
                        Icon(Icons.Outlined.Search, "Buscar en la historia")
                    }
                    IconButton(onClick = { menu = true }) {
                        Icon(Icons.Outlined.MoreVert, "Más")
                    }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(
                            text = { Text("Portada y datos") },
                            onClick = { menu = false; editDetails = true },
                            leadingIcon = { Icon(Icons.Outlined.Edit, null) }
                        )
                        DropdownMenuItem(
                            text = { Text("Actos") },
                            onClick = { menu = false; showActs = true },
                            leadingIcon = { Icon(Icons.Outlined.AutoStories, null) }
                        )
                        DropdownMenuItem(
                            text = { Text("Tramas") },
                            onClick = { menu = false; showLines = true },
                            leadingIcon = { Icon(Icons.Outlined.AccountTree, null) }
                        )
                    }
                }
            )
        },
        bottomBar = {
            if (!rail) NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                Destinations.forEach { (to, label, icon) ->
                    NavigationBarItem(tab == to, { viewModel.setTab(to) }, { Icon(icon, null) }, label = { BarLabel(label) })
                }
            }
        }
    ) { padding ->
        Row(Modifier.padding(padding)) {
            if (rail) NavigationRail(
                containerColor = MaterialTheme.colorScheme.background, windowInsets = WindowInsets(0, 0, 0, 0)
            ) {
                Destinations.forEach { (to, label, icon) ->
                    NavigationRailItem(tab == to, { viewModel.setTab(to) }, { Icon(icon, null) }, label = { BarLabel(label) })
                }
            }
            Box(Modifier.weight(1f)) { when (tab) {
                WorkspaceTab.Overview -> project?.let { current ->
                    OverviewScreen(
                        project = current,
                        progress = progress ?: StoryProgress.of(acts, events),
                        events = events,
                        storyLines = storyLines,
                        characters = characters,
                        secrets = secrets,
                        review = review,
                        wide = LocalConfiguration.current.screenWidthDp >= 840,
                        onEditDetails = { editDetails = true },
                        onOpenEvent = onOpenEvent,
                        onOpenCharacter = onOpenCharacter,
                        onOpenReview = onOpenReview,
                        onOpenSecrets = onOpenSecrets,
                        onManageThreads = { showLines = true },
                        onCreateEvent = { quickEvent = QuickRequest() },
                        onCreateCharacter = onCreateCharacter,
                        onCreateNote = onCreateNote,
                        onShowCast = { viewModel.setTab(WorkspaceTab.Characters) }
                    )
                }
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
                    onCreateEvent = { x, y -> quickEvent = QuickRequest(position = x to y) },
                    onCreateNote = onCreateNoteAt,
                    onDeleteEvents = viewModel::deleteEvents,
                    onDuplicateEvents = { viewModel.duplicateEvents(it) },
                    onSetStoryLine = viewModel::setSelectedStoryLine,
                    onSetAct = viewModel::setSelectedAct,
                    onConnect = viewModel::addConnection,
                    onDeleteConnection = viewModel::deleteConnection,
                    onUpdateRelation = viewModel::updateEventRelation,
                    onDeleteRelation = viewModel::deleteEventRelation,
                    onArrange = viewModel::arrangeCanvas,
                    initialView = viewModel.canvasView,
                    onViewChange = { viewModel.canvasView = it }
                )
                WorkspaceTab.Timeline -> TimelineScreen(
                    view = timeView,
                    onViewChange = viewModel::setTimeView,
                    events = visibleEvents,
                    storyLines = storyLines,
                    acts = acts,
                    characters = characters,
                    scenarios = scenarios,
                    secrets = secrets,
                    onOpenEvent = onOpenEvent,
                    onOpenCharacter = onOpenCharacter,
                    onMoveOrder = { id, to -> viewModel.moveEventOrder(id, to, visibleEvents.map { it.id }) },
                    onMoveToAct = viewModel::moveEventToAct,
                    onCreateEvent = { quickEvent = QuickRequest(actId = it) },
                    onManageThreads = { showLines = true },
                    filters = filters,
                    onOpenFilters = { showFilters = true },
                    onClearFilters = viewModel::clearFilters
                )
                WorkspaceTab.Characters -> CastScreen(
                    projectId = viewModel.projectId,
                    section = castSection,
                    onSectionChange = viewModel::setCastSection,
                    characters = characters,
                    scenarios = scenarios,
                    relationships = relationships,
                    stages = stages,
                    events = events,
                    onOpenCharacter = onOpenCharacter,
                    onCreateCharacter = onCreateCharacter,
                    onOpenScenario = onOpenScenario,
                    onCreateScenario = onCreateScenario,
                    onSaveRelationship = { rel, steps -> viewModel.saveRelationship(rel, steps) },
                    onDeleteRelationship = { viewModel.deleteRelationship(it) },
                    charactersGridState = charactersGridState,
                    scenariosGridState = scenariosGridState
                )
                WorkspaceTab.Notes -> Column {
                    Segmented(
                        TextSection.entries.map { it to it.label }, textSection, viewModel::setTextSection,
                        Modifier.padding(horizontal = AppDimens.spaceMd, vertical = 4.dp)
                    )
                    when (textSection) {
                        TextSection.Notes -> NotesScreen(notes, onOpenNote, onCreateNote, notesGridState)
                        TextSection.Script -> ScriptScreen(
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
            } }
        }
    }

    if (showActs) {
        ActsSheet(
            acts = acts,
            events = events,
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
            events = events,
            onDismiss = { showLines = false },
            onAdd = { name, type -> viewModel.addStoryLine(name, type) },
            onUpdate = { viewModel.updateStoryLine(it) },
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
    quickEvent?.let { request ->
        QuickEventSheet(
            acts = acts,
            storyLines = storyLines,
            initialActId = request.actId,
            onCreate = { draft, develop ->
                quickEvent = null
                viewModel.createEvent(draft.copy(position = request.position)) { if (develop) onOpenEvent(it) }
            },
            onDismiss = { quickEvent = null }
        )
    }
    val editable = project
    if (editDetails && editable != null) {
        ProjectDetailsSheet(
            editable,
            onSave = { name, synopsis, status ->
                viewModel.renameProject(name)
                viewModel.updateDetails(synopsis, status)
                editDetails = false
            },
            onCover = viewModel::setCover,
            onDismiss = { editDetails = false }
        )
    }
}

private data class QuickRequest(val actId: String? = null, val position: Pair<Float, Float>? = null)

private val Destinations = listOf(
    Triple(WorkspaceTab.Overview, "Panel", Icons.Outlined.Dashboard),
    Triple(WorkspaceTab.Canvas, "Lienzo", Icons.Outlined.GridView),
    Triple(WorkspaceTab.Timeline, "Tiempo", Icons.Outlined.ViewTimeline),
    Triple(WorkspaceTab.Characters, "Elenco", Icons.Outlined.People),
    Triple(WorkspaceTab.Notes, "Textos", Icons.AutoMirrored.Outlined.Notes)
)
