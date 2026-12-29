package com.shadow.storyvault.ui.workspace

import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import com.shadow.storyvault.ui.timeline.TimeView
import android.net.Uri
import com.shadow.storyvault.data.model.RelationshipStage
import com.shadow.storyvault.data.model.Secret
import com.shadow.storyvault.domain.CanvasLayout
import com.shadow.storyvault.domain.CanvasPlacement
import com.shadow.storyvault.domain.EventOrder
import com.shadow.storyvault.domain.ProjectStatus
import com.shadow.storyvault.domain.ReviewFinding
import com.shadow.storyvault.domain.ReviewInput
import com.shadow.storyvault.domain.StoryProgress
import com.shadow.storyvault.domain.StoryReview
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.shadow.storyvault.StoryVaultApplication
import com.shadow.storyvault.data.model.Act
import com.shadow.storyvault.data.model.Character
import com.shadow.storyvault.data.model.CharacterRelationship
import com.shadow.storyvault.data.model.Connection
import com.shadow.storyvault.data.model.Event
import com.shadow.storyvault.data.model.EventRelation
import com.shadow.storyvault.data.model.Note
import com.shadow.storyvault.data.model.Project
import com.shadow.storyvault.data.model.Scenario
import com.shadow.storyvault.data.model.StoryLine
import com.shadow.storyvault.domain.CanvasPosChange
import com.shadow.storyvault.domain.ConnectionKind
import com.shadow.storyvault.domain.EditDiff
import com.shadow.storyvault.domain.EventRelationType
import com.shadow.storyvault.domain.ProjectFilters
import com.shadow.storyvault.domain.ProjectSearchResults
import com.shadow.storyvault.domain.ScriptConfig
import com.shadow.storyvault.domain.StoryLineKind
import com.shadow.storyvault.domain.UndoCommand
import com.shadow.storyvault.domain.UndoHistory
import com.shadow.storyvault.ui.characters.CastSection
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ReviewState(
    val pending: List<ReviewFinding> = emptyList(),
    val accepted: List<ReviewFinding> = emptyList(),
    /** Falso hasta terminar la primera lectura: no es lo mismo «nada» que «aún no se sabe». */
    val ready: Boolean = false
)

data class NewEvent(
    val title: String,
    val typeIds: List<String> = emptyList(),
    val actId: String? = null,
    val storyLineId: String? = null,
    val position: Pair<Float, Float>? = null
)

class WorkspaceViewModel(
    application: Application,
    val projectId: String
) : AndroidViewModel(application) {

    private val repo = (application as StoryVaultApplication).container.repository
    private val prefs = (application as StoryVaultApplication).container.preferences
    private val saves = (application as StoryVaultApplication).container.saves
    private val history = UndoHistory(limit = 80)
    private var applyingHistory = false

    private val _tab = MutableStateFlow(WorkspaceTab.Overview)
    val tab: StateFlow<WorkspaceTab> = _tab.asStateFlow()

    private val _castSection = MutableStateFlow(CastSection.Characters)
    val castSection: StateFlow<CastSection> = _castSection.asStateFlow()

    private val _textSection = MutableStateFlow(TextSection.Notes)
    val textSection: StateFlow<TextSection> = _textSection.asStateFlow()

    private val _timeView = MutableStateFlow(TimeView.Loom)
    val timeView: StateFlow<TimeView> = _timeView.asStateFlow()

    /** Encuadre del lienzo: aquí sobrevive al cambio de pestaña y al giro del dispositivo. */
    var canvasView: CanvasLayout.View? = null

    private val _filters = MutableStateFlow(ProjectFilters.NONE)
    val filters: StateFlow<ProjectFilters> = _filters.asStateFlow()

    private val _selectedEventIds = MutableStateFlow<Set<String>>(emptySet())
    val selectedEventIds: StateFlow<Set<String>> = _selectedEventIds.asStateFlow()

    private val _selectionMode = MutableStateFlow(false)
    val selectionMode: StateFlow<Boolean> = _selectionMode.asStateFlow()

    private val _canUndo = MutableStateFlow(false)
    val canUndo: StateFlow<Boolean> = _canUndo.asStateFlow()

    private val _canRedo = MutableStateFlow(false)
    val canRedo: StateFlow<Boolean> = _canRedo.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _searchResults = MutableStateFlow(ProjectSearchResults.NONE)
    val searchResults: StateFlow<ProjectSearchResults> = _searchResults.asStateFlow()

    fun setTab(tab: WorkspaceTab) {
        _tab.value = tab
    }

    fun setTextSection(section: TextSection) {
        _textSection.value = section
    }

    fun setTimeView(view: TimeView) {
        _timeView.value = view
    }

    fun setCastSection(section: CastSection) {
        _castSection.value = section
    }

    fun setFilters(filters: ProjectFilters) {
        _filters.value = filters
    }

    fun clearFilters() {
        _filters.value = ProjectFilters.NONE
    }

    fun enterSelection(eventId: String) {
        _selectionMode.value = true
        _selectedEventIds.value = setOf(eventId)
    }

    fun toggleSelected(eventId: String) {
        if (!_selectionMode.value) {
            enterSelection(eventId)
            return
        }
        val next = _selectedEventIds.value.toMutableSet()
        if (!next.add(eventId)) next.remove(eventId)
        _selectedEventIds.value = next
        if (next.isEmpty()) exitSelection()
    }

    fun exitSelection() {
        _selectionMode.value = false
        _selectedEventIds.value = emptySet()
    }

    val project: StateFlow<Project?> = repo.observeProject(projectId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val acts: StateFlow<List<Act>> = repo.observeActs(projectId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val storyLines: StateFlow<List<StoryLine>> = repo.observeStoryLines(projectId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val events: StateFlow<List<Event>> = repo.observeEvents(projectId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val characters: StateFlow<List<Character>> = repo.observeCharacters(projectId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val scenarios: StateFlow<List<Scenario>> = repo.observeScenarios(projectId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val notes: StateFlow<List<Note>> = repo.observeNotes(projectId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val connections: StateFlow<List<Connection>> = repo.observeConnections(projectId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val eventRelations: StateFlow<List<EventRelation>> = repo.observeEventRelations(projectId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val relationships: StateFlow<List<CharacterRelationship>> = repo.observeRelationships(projectId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val stages: StateFlow<List<RelationshipStage>> = repo.observeRelationshipStages(projectId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val secrets: StateFlow<List<Secret>> = repo.observeSecrets(projectId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val accepted: StateFlow<Set<String>> = prefs.acceptedFindings(projectId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    /** Revisión de continuidad: pendientes y ya aceptadas. Se recalcula al cambiar la historia. */
    @OptIn(FlowPreview::class)
    val review: StateFlow<ReviewState> = combine(
        combine(acts, events, storyLines, ::Triple),
        combine(characters, scenarios, eventRelations, ::Triple),
        combine(connections, secrets, ::Pair),
        accepted
    ) { (a, e, l), (c, s, r), (links, sec), ok ->
        val all = StoryReview.analyze(ReviewInput(a, e, l, c, s, r, links, sec))
        ReviewState(all.filter { it.key !in ok }, all.filter { it.key in ok }, ready = true)
    }.debounce(120).flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ReviewState())

    val progress: StateFlow<StoryProgress?> = combine(acts, events) { a, e -> StoryProgress.of(a, e) }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun setFindingAccepted(key: String, value: Boolean) = launch {
        val current = accepted.value
        // Se descartan de paso las claves que ya no corresponden a nada.
        val live = review.value.accepted.map { it.key }.toSet()
        prefs.setAcceptedFindings(projectId, if (value) (current intersect live) + key else current - key)
    }

    val scriptConfig: StateFlow<ScriptConfig> = repo.observeScriptConfig(projectId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ScriptConfig.NARRATIVE)

    fun updateScriptConfig(config: ScriptConfig) = launch { repo.setScriptConfig(projectId, config) }

    init {
        viewModelScope.launch {
            repo.ensureTimelineIntegrity(projectId)
            repo.ensureScriptConfig(projectId, prefs.scriptConfig.first())
        }
    }

    fun renameProject(name: String) = launch { repo.renameProject(projectId, name) }

    fun updateDetails(synopsis: String, status: ProjectStatus) =
        launch { repo.updateProjectDetails(projectId, synopsis, status) }

    fun setCover(uri: Uri?) = launch {
        val images = getApplication<StoryVaultApplication>().container.imageStore
        val previous = project.value?.imagePath
        val path = uri?.let { withContext(Dispatchers.IO) { images.copyFromUri(it) } ?: return@launch }
        repo.updateProjectImage(projectId, path)
        images.delete(previous)
    }

    fun saveRelationship(relationship: CharacterRelationship, stages: List<RelationshipStage>) =
        launch { repo.saveRelationship(relationship, stages) }

    fun deleteRelationship(id: String) = launch { repo.deleteRelationship(projectId, id) }

    fun saveSecret(secret: Secret) = launch { repo.saveSecret(secret) }

    fun deleteSecret(id: String) = launch { repo.deleteSecret(projectId, id) }

    fun addAct(name: String) = launch { repo.addAct(projectId, name) }
    fun renameAct(act: Act, name: String) = launch { repo.upsertAct(act.copy(name = name)) }
    fun moveAct(actId: String, up: Boolean) = launch {
        val list = acts.value.toMutableList()
        val index = list.indexOfFirst { it.id == actId }
        if (index < 0) return@launch
        val target = if (up) index - 1 else index + 1
        if (target !in list.indices) return@launch
        val a = list[index]
        list[index] = list[target]
        list[target] = a
        list.forEachIndexed { i, act -> repo.upsertAct(act.copy(order = i)) }
    }
    fun deleteAct(actId: String) = launch { repo.deleteAct(projectId, actId) }

    fun addStoryLine(name: String, type: StoryLineKind) = launch {
        val id = repo.addStoryLine(projectId, name, type)
        val line = repo.getStoryLines(projectId).find { it.id == id } ?: return@launch
        push(UndoCommand.StoryLineCreated(line))
    }

    fun updateStoryLine(line: StoryLine) = launch { repo.upsertStoryLine(line) }
    fun setStoryLineVisible(id: String, visible: Boolean) =
        launch { repo.setStoryLineVisible(id, visible, projectId) }
    fun moveStoryLine(id: String, up: Boolean) = launch {
        val list = storyLines.value.toMutableList()
        val index = list.indexOfFirst { it.id == id }
        if (index < 0) return@launch
        val target = if (up) index - 1 else index + 1
        if (target !in list.indices) return@launch
        val a = list[index]
        list[index] = list[target]
        list[target] = a
        list.forEachIndexed { i, line -> repo.upsertStoryLine(line.copy(order = i)) }
    }

    fun deleteStoryLine(id: String) = launch {
        val linesBefore = repo.getStoryLines(projectId)
        val line = linesBefore.find { it.id == id } ?: return@launch
        val associated = repo.getEventIdsForStoryLine(id)
        repo.deleteStoryLine(projectId, id)
        push(UndoCommand.StoryLineDeleted(line, associated, linesBefore))
    }

    fun updateEventPosition(id: String, x: Float, y: Float) {
        moveEvents(listOf(id to (x to y)))
    }

    fun moveEvents(positions: List<Pair<String, Pair<Float, Float>>>) = launch {
        if (positions.isEmpty()) return@launch
        val current = eventsById()
        val moves = positions.mapNotNull { (id, pos) ->
            val event = current[id] ?: return@mapNotNull null
            if (event.canvasX == pos.first && event.canvasY == pos.second) return@mapNotNull null
            CanvasPosChange(id, event.canvasX, event.canvasY, pos.first, pos.second)
        }
        if (moves.isEmpty()) return@launch
        repo.updateEventCanvasPositions(
            projectId,
            moves.map { Triple(it.eventId, it.toX, it.toY) }
        )
        push(UndoCommand.CanvasMove(moves))
    }

    fun updateNotePosition(id: String, x: Float, y: Float) =
        launch { repo.updateNoteCanvasPosition(id, x, y, projectId) }

    fun moveEventOrder(eventId: String, toIndex: Int, visibleIds: List<String> = emptyList()) = launch {
        val eventsBefore = repo.getEvents(projectId)
        val before = eventsBefore.map { it.id }
        repo.moveEventOrder(projectId, eventId, toIndex, visibleIds.ifEmpty { before })
        val moved = repo.getEvents(projectId)
        val at = moved.indexOfFirst { it.id == eventId }
        if (at < 0) return@launch
        // Soltarlo dentro de otro acto lo lleva a ese acto: así los actos no quedan mezclados.
        val own = moved[at].actId
        val act = EventOrder.actAt(own, moved.getOrNull(at - 1)?.actId, moved.getOrNull(at + 1)?.actId)
        val changed = act != null && own != null && act != own
        if (changed) repo.setEventsAct(projectId, listOf(eventId), act!!)
        push(
            UndoCommand.TimelineMove(
                eventId, before, moved.map { it.id },
                actBefore = own.takeIf { changed }, actAfter = act.takeIf { changed }
            )
        )
    }

    fun moveEventToAct(eventId: String, actId: String) = launch {
        val eventsBefore = repo.getEvents(projectId)
        val own = eventsBefore.find { it.id == eventId }?.actId
        if (own == actId) return@launch
        repo.moveEventToAct(projectId, eventId, actId)
        push(
            UndoCommand.TimelineMove(
                eventId, eventsBefore.map { it.id }, repo.getEvents(projectId).map { it.id },
                actBefore = own, actAfter = actId
            )
        )
    }

    fun deleteEvent(id: String) = deleteEvents(listOf(id))

    fun deleteEvents(ids: List<String>) = launch {
        val wanted = ids.distinct()
        if (wanted.isEmpty()) return@launch
        val snapshot = repo.captureEvents(projectId, wanted)
        repo.deleteEvents(projectId, wanted)
        push(UndoCommand.EventsDeleted(snapshot))
        val remaining = _selectedEventIds.value - wanted.toSet()
        _selectedEventIds.value = remaining
        if (remaining.isEmpty()) exitSelection()
    }

    fun duplicateEvent(eventId: String, onCreated: (String) -> Unit) {
        duplicateEvents(listOf(eventId)) { ids -> ids.firstOrNull()?.let(onCreated) }
    }

    fun duplicateEvents(eventIds: List<String>, onCreated: (List<String>) -> Unit = {}) = launch {
        val density = getApplication<Application>().resources.displayMetrics.density
        val created = repo.duplicateEvents(
            projectId = projectId,
            eventIds = eventIds,
            cardWidth = 176f * density,
            cardHeight = 118f * density
        )
        if (created.isEmpty()) return@launch
        val snapshot = repo.captureEvents(projectId, created)
        push(UndoCommand.EventsCreated(snapshot))
        onCreated(created)
    }

    fun createEvent(
        typeIds: List<String>,
        canvasX: Float,
        canvasY: Float,
        onCreated: (String) -> Unit
    ) = launch {
        val id = repo.createEvent(projectId, typeIds, canvasX, canvasY)
        val snapshot = repo.captureEvents(projectId, listOf(id))
        push(UndoCommand.EventsCreated(snapshot))
        onCreated(id)
    }

    /** Creación rápida: basta un título. Si no se da sitio en el lienzo, busca uno libre a la derecha. */
    fun createEvent(draft: NewEvent, onCreated: (String) -> Unit = {}) = launch {
        val density = getApplication<Application>().resources.displayMetrics.density
        val w = 176f * density
        val h = 118f * density
        val current = repo.getEvents(projectId)
        val anchor = current.lastOrNull { it.actId == draft.actId } ?: current.lastOrNull()
        val (x, y) = draft.position ?: CanvasPlacement.findFree(
            preferredX = anchor?.let { it.canvasX + w * 1.25f } ?: (40f * density),
            preferredY = anchor?.canvasY ?: (40f * density),
            cardWidth = w,
            cardHeight = h,
            occupied = current.map { CanvasPlacement.Rect(it.canvasX, it.canvasY, w, h) }
        )
        val id = repo.createEvent(
            projectId = projectId,
            typeIds = draft.typeIds,
            canvasX = x,
            canvasY = y,
            actId = draft.actId,
            storyLineId = draft.storyLineId,
            title = draft.title
        )
        push(UndoCommand.EventsCreated(repo.captureEvents(projectId, listOf(id))))
        onCreated(id)
    }

    fun arrangeCanvas(cardW: Float, cardH: Float, gapX: Float, gapY: Float) =
        moveEvents(CanvasLayout.arrangeByAct(events.value, acts.value, cardW, cardH, gapX, gapY))

    fun recordEventEdit(before: Event, after: Event) {
        if (EditDiff.sameEvent(before, after)) return
        push(UndoCommand.EventEdit(before, after))
    }

    fun recordCharacterEdit(before: Character, after: Character) {
        if (EditDiff.sameCharacter(before, after)) return
        push(UndoCommand.CharacterEdit(before, after))
    }

    fun recordScenarioEdit(before: Scenario, after: Scenario) {
        if (EditDiff.sameScenario(before, after)) return
        push(UndoCommand.ScenarioEdit(before, after))
    }

    fun setSelectedStoryLine(storyLineId: String) = launch {
        val ids = _selectedEventIds.value.toList()
        if (ids.size < 2) return@launch
        val current = eventsById()
        val before = ids.mapNotNull { current[it] }
        repo.setEventsStoryLine(projectId, ids, storyLineId)
        val after = repo.getEvents(projectId).filter { it.id in ids.toSet() }
        push(UndoCommand.BulkEventFields(before, after))
    }

    fun setSelectedAct(actId: String) = launch {
        val ids = _selectedEventIds.value.toList()
        if (ids.size < 2) return@launch
        val current = eventsById()
        val before = ids.mapNotNull { current[it] }
        repo.setEventsAct(projectId, ids, actId)
        val after = repo.getEvents(projectId).filter { it.id in ids.toSet() }
        push(UndoCommand.BulkEventFields(before, after))
    }

    fun addConnection(sourceId: String, targetId: String, type: ConnectionKind) =
        launch { repo.addConnection(projectId, sourceId, targetId, type) }

    fun deleteConnection(id: String) = launch { repo.deleteConnection(projectId, id) }

    fun addEventRelation(sourceId: String, targetId: String, type: EventRelationType) = launch {
        val relation = repo.addEventRelation(projectId, sourceId, targetId, type) ?: return@launch
        push(UndoCommand.RelationAdded(relation))
    }

    fun updateEventRelation(relation: EventRelation) = launch {
        val before = eventRelations.value.find { it.id == relation.id } ?: relation
        repo.updateEventRelation(relation)
        push(UndoCommand.RelationUpdated(before, relation))
    }

    fun deleteEventRelation(id: String) = launch {
        val before = eventRelations.value.find { it.id == id } ?: return@launch
        repo.deleteEventRelation(projectId, id)
        push(UndoCommand.RelationDeleted(before))
    }

    fun createNoteOnCanvas(x: Float, y: Float, onCreated: (String) -> Unit) = launch {
        val id = repo.createNote(projectId, canvasX = x, canvasY = y)
        onCreated(id)
    }

    fun createBlankNote(onCreated: (String) -> Unit) = launch {
        val id = repo.createNote(projectId)
        onCreated(id)
    }

    fun deleteNote(id: String) = launch { repo.deleteNote(projectId, id) }

    fun convertNote(id: String, onCreated: (String) -> Unit) = launch {
        repo.convertNoteToEvent(projectId, id)?.let(onCreated)
    }

    fun createCharacter(onCreated: (String) -> Unit) = launch {
        val id = repo.createCharacter(projectId)
        onCreated(id)
    }

    fun deleteCharacter(id: String) = launch { repo.deleteCharacter(projectId, id) }

    fun createScenario(onCreated: (String) -> Unit) = launch {
        val id = repo.createScenario(projectId)
        onCreated(id)
    }

    fun deleteScenario(id: String) = launch { repo.deleteScenario(projectId, id) }

    private var searching: Job? = null

    /** El texto se refleja al instante; la búsqueda espera a que se deje de teclear. */
    fun setSearchQuery(query: String) {
        _searchQuery.value = query
        searching?.cancel()
        searching = viewModelScope.launch {
            if (query.isNotBlank()) delay(120)
            saves.drain()
            _searchResults.value = if (query.isBlank()) ProjectSearchResults.NONE else repo.search(projectId, query)
        }
    }

    fun undo() = launch {
        val command = history.undo() ?: return@launch
        applyingHistory = true
        try {
            applyUndo(command)
        } finally {
            applyingHistory = false
            publishHistory()
        }
    }

    fun redo() = launch {
        val command = history.redo() ?: return@launch
        applyingHistory = true
        try {
            applyRedo(command)
        } finally {
            applyingHistory = false
            publishHistory()
        }
    }

    private suspend fun applyUndo(command: UndoCommand) {
        when (command) {
            is UndoCommand.EventEdit -> repo.saveEventContent(command.before)
            is UndoCommand.CanvasMove -> repo.updateEventCanvasPositions(
                projectId,
                command.moves.map { Triple(it.eventId, it.fromX, it.fromY) }
            )
            is UndoCommand.TimelineMove -> {
                command.actBefore?.let { repo.setEventsAct(projectId, listOf(command.eventId), it) }
                repo.writeTemporalOrder(projectId, command.orderBefore)
            }
            is UndoCommand.EventsCreated -> repo.deleteEvents(projectId, command.snapshot.eventIds)
            is UndoCommand.EventsDeleted -> repo.restoreDeletedEvents(projectId, command.snapshot)
            is UndoCommand.CharacterEdit -> repo.saveCharacterContent(command.before)
            is UndoCommand.ScenarioEdit -> repo.saveScenarioContent(command.before)
            is UndoCommand.StoryLineCreated -> repo.deleteStoryLine(projectId, command.line.id)
            is UndoCommand.StoryLineDeleted -> repo.restoreStoryLine(
                command.line,
                command.associatedEventIds,
                command.linesBefore
            )
            is UndoCommand.RelationAdded -> repo.deleteEventRelation(projectId, command.relation.id)
            is UndoCommand.RelationUpdated -> repo.updateEventRelation(command.before)
            is UndoCommand.RelationDeleted -> repo.updateEventRelation(command.relation)
            is UndoCommand.BulkEventFields -> command.before.forEach { repo.upsertEvent(it) }
        }
    }

    private suspend fun applyRedo(command: UndoCommand) {
        when (command) {
            is UndoCommand.EventEdit -> repo.saveEventContent(command.after)
            is UndoCommand.CanvasMove -> repo.updateEventCanvasPositions(
                projectId,
                command.moves.map { Triple(it.eventId, it.toX, it.toY) }
            )
            is UndoCommand.TimelineMove -> {
                command.actAfter?.let { repo.setEventsAct(projectId, listOf(command.eventId), it) }
                repo.writeTemporalOrder(projectId, command.orderAfter)
            }
            is UndoCommand.EventsCreated -> repo.restoreDeletedEvents(projectId, command.snapshot)
            is UndoCommand.EventsDeleted -> repo.deleteEvents(projectId, command.snapshot.eventIds)
            is UndoCommand.CharacterEdit -> repo.saveCharacterContent(command.after)
            is UndoCommand.ScenarioEdit -> repo.saveScenarioContent(command.after)
            is UndoCommand.StoryLineCreated -> repo.upsertStoryLine(command.line)
            is UndoCommand.StoryLineDeleted -> repo.deleteStoryLine(projectId, command.line.id)
            is UndoCommand.RelationAdded -> repo.updateEventRelation(command.relation)
            is UndoCommand.RelationUpdated -> repo.updateEventRelation(command.after)
            is UndoCommand.RelationDeleted -> repo.deleteEventRelation(projectId, command.relation.id)
            is UndoCommand.BulkEventFields -> command.after.forEach { repo.upsertEvent(it) }
        }
    }

    private fun push(command: UndoCommand) {
        if (applyingHistory || command.isNoOp) return
        history.push(command)
        publishHistory()
    }

    private fun publishHistory() {
        _canUndo.value = history.canUndo
        _canRedo.value = history.canRedo
    }

    private fun eventsById(): Map<String, Event> = events.value.associateBy { it.id }

    /** Antes de tocar nada, termina de escribirse lo que venga de un editor. */
    private fun launch(block: suspend () -> Unit) {
        viewModelScope.launch {
            saves.drain()
            block()
        }
    }

    companion object {
        fun factory(application: Application, projectId: String): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return WorkspaceViewModel(application, projectId) as T
                }
            }
    }
}
