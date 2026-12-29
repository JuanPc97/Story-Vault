package com.shadow.storyvault.ui.events

import android.app.Application
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Diamond
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.shadow.storyvault.StoryVaultApplication
import com.shadow.storyvault.data.model.Act
import com.shadow.storyvault.data.model.Character
import com.shadow.storyvault.data.model.Connection
import com.shadow.storyvault.data.model.Event
import com.shadow.storyvault.data.model.EventRelation
import com.shadow.storyvault.data.model.Scenario
import com.shadow.storyvault.data.model.Secret
import com.shadow.storyvault.data.model.StoryLine
import com.shadow.storyvault.domain.DurationKind
import com.shadow.storyvault.domain.EventCategory
import com.shadow.storyvault.domain.EventRelationType
import com.shadow.storyvault.domain.EventRelations
import com.shadow.storyvault.domain.EventTypeKind
import com.shadow.storyvault.domain.Importance
import com.shadow.storyvault.domain.NarrativeDuration
import com.shadow.storyvault.domain.NarrativeMarker
import com.shadow.storyvault.domain.SecretRole
import com.shadow.storyvault.ui.characters.PersonChip
import com.shadow.storyvault.ui.components.ConfirmDialog
import com.shadow.storyvault.ui.components.EventBadge
import com.shadow.storyvault.ui.components.EventPickerSheet
import com.shadow.storyvault.ui.components.PageField
import com.shadow.storyvault.ui.components.PersonAvatar
import com.shadow.storyvault.ui.components.SectionHeader
import com.shadow.storyvault.ui.components.SectionLabel
import com.shadow.storyvault.ui.components.Segmented
import com.shadow.storyvault.ui.components.SelectableChip
import com.shadow.storyvault.ui.components.VaultCard
import com.shadow.storyvault.ui.components.VaultField
import com.shadow.storyvault.ui.components.VaultRow
import com.shadow.storyvault.ui.components.VaultSheet
import com.shadow.storyvault.ui.components.VaultTopBar
import com.shadow.storyvault.ui.components.editorWindowInsets
import com.shadow.storyvault.ui.components.icon
import com.shadow.storyvault.ui.components.keepVisibleOnFocus
import com.shadow.storyvault.ui.components.readable
import com.shadow.storyvault.ui.components.rememberDraft
import com.shadow.storyvault.ui.overview.RowIcon
import com.shadow.storyvault.ui.theme.AppDimens
import com.shadow.storyvault.ui.theme.StoryType
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn

class EventEditorViewModel(
    application: Application,
    private val eventId: String
) : AndroidViewModel(application) {
    private val container = (application as StoryVaultApplication).container
    private val repo = container.repository

    val event = repo.observeEvent(eventId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun save(event: Event) = container.saves.submit { repo.saveEventContent(event) }

    companion object {
        fun factory(application: Application, id: String): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return EventEditorViewModel(application, id) as T
                }
            }
    }
}

private enum class EventTab(val label: String) { Scene("Escena"), Context("Contexto"), Links("Conexiones") }

/**
 * Tres caras de un acontecimiento: lo que se cuenta, dónde y con quién, y con qué se conecta.
 * En pantallas anchas la escena se queda a la vista y lo demás va al lado.
 */
@Composable
fun EventEditorScreen(
    viewModel: EventEditorViewModel,
    acts: List<Act>,
    storyLines: List<StoryLine>,
    characters: List<Character>,
    scenarios: List<Scenario>,
    connections: List<Connection>,
    relations: List<EventRelation>,
    events: List<Event>,
    secrets: List<Secret>,
    onBack: () -> Unit,
    onDelete: () -> Unit,
    onDeleteConnection: (String) -> Unit,
    onAddRelation: (String, EventRelationType) -> Unit,
    onUpdateRelation: (EventRelation) -> Unit,
    onDeleteRelation: (String) -> Unit,
    onOpenEvent: (String) -> Unit,
    onOpenCharacter: (String) -> Unit,
    onOpenScenario: (String) -> Unit,
    onOpenSecret: (String) -> Unit,
    onDuplicate: () -> Unit,
    onCommitEdit: (Event, Event) -> Unit = { _, _ -> }
) {
    val stored by viewModel.event.collectAsStateWithLifecycle()
    // La posición y el orden se cambian fuera del editor: mandan los guardados.
    val draft = rememberDraft(stored, viewModel::save, onCommitEdit) { mine, saved ->
        mine.copy(
            canvasX = saved.canvasX, canvasY = saved.canvasY, temporalOrder = saved.temporalOrder, updatedAt = saved.updatedAt
        )
    }
    var tab by rememberSaveable { mutableStateOf(EventTab.Scene) }
    var writing by rememberSaveable { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var prose by remember { mutableStateOf(TextFieldValue("")) }
    val current = draft.value
    LaunchedEffect(current?.developmentText) {
        val text = current?.developmentText ?: return@LaunchedEffect
        if (text != prose.text) prose = TextFieldValue(text)
    }
    val onProse: (TextFieldValue) -> Unit = { next ->
        prose = next
        draft.value?.let { if (it.developmentText != next.text) draft.edit(it.copy(developmentText = next.text)) }
    }

    BackHandler(writing) { writing = false }
    if (writing && current != null) {
        WritingModeScreen(current.title, prose, onProse) { draft.flush(); writing = false }
        return
    }
    val wide = LocalConfiguration.current.screenWidthDp >= 840
    Scaffold(
        topBar = {
            VaultTopBar(
                "Acontecimiento", onBack,
                subtitle = current?.let { e ->
                    val at = events.indexOfFirst { it.id == e.id }
                    listOfNotNull(acts.find { it.id == e.actId }?.name, if (at >= 0) "${at + 1} de ${events.size}" else null).joinToString(" · ")
                }
            ) {
                Box {
                    IconButton(onClick = { menu = true }) { Icon(Icons.Outlined.MoreVert, "Más") }
                    DropdownMenu(menu, { menu = false }) {
                        DropdownMenuItem(
                            { Text("Duplicar") }, { menu = false; draft.flush(); onDuplicate() },
                            leadingIcon = { Icon(Icons.Outlined.ContentCopy, null) }
                        )
                        DropdownMenuItem(
                            { Text("Eliminar") }, { menu = false; confirmDelete = true },
                            leadingIcon = { Icon(Icons.Outlined.Delete, null) }
                        )
                    }
                }
            }
        }
    ) { padding ->
        if (current == null) return@Scaffold
        val scene: @Composable ColumnScope.() -> Unit = {
            VaultField(
                current.summary, { draft.edit(current.copy(summary = it)) }, Modifier.keepVisibleOnFocus(),
                label = "En una frase", placeholder = "Qué ocurre y qué cambia", minLines = 2,
                keyboardOptions = KeyboardOptions(KeyboardCapitalization.Sentences)
            )
            ProseSection(prose, onProse) { writing = true }
        }
        val context: @Composable ColumnScope.() -> Unit = {
            ContextTab(current, draft::edit, acts, storyLines, characters, scenarios, onOpenCharacter, onOpenScenario)
        }
        val links: @Composable ColumnScope.() -> Unit = {
            LinksTab(
                current, events, relations, connections, secrets, onAddRelation, onUpdateRelation, onDeleteRelation,
                onDeleteConnection, onOpenEvent, onOpenSecret
            )
        }
        if (wide) Row(
            Modifier.fillMaxSize().editorWindowInsets(padding).padding(horizontal = AppDimens.spaceLg),
            horizontalArrangement = Arrangement.spacedBy(AppDimens.spaceLg)
        ) {
            Page(Modifier.weight(1.35f)) { Heading(current, draft::edit); scene() }
            Page(Modifier.weight(1f)) {
                val side = if (tab == EventTab.Links) EventTab.Links else EventTab.Context
                Segmented(listOf(EventTab.Context, EventTab.Links).map { it to it.label }, side, { tab = it })
                if (side == EventTab.Context) context() else links()
            }
        } else Box(
            Modifier.fillMaxSize().editorWindowInsets(padding).padding(horizontal = AppDimens.spaceMd),
            contentAlignment = Alignment.TopCenter
        ) {
            Page(Modifier.readable()) {
                Heading(current, draft::edit)
                Segmented(EventTab.entries.map { it to it.label }, tab, { tab = it })
                when (tab) {
                    EventTab.Scene -> scene()
                    EventTab.Context -> context()
                    EventTab.Links -> links()
                }
            }
        }
    }
    if (confirmDelete) ConfirmDialog(
        title = "¿Eliminar este acontecimiento?",
        message = "Saldrá del lienzo, la cronología y el guion, junto con sus conexiones. Puedes deshacerlo mientras la historia siga abierta.",
        // Se guarda antes de borrar: si se deshace, vuelve con lo último que se escribió.
        onConfirm = { confirmDelete = false; draft.flush(); draft.discard(); onDelete() },
        onDismiss = { confirmDelete = false }
    )
}

@Composable
private fun Page(modifier: Modifier, content: @Composable ColumnScope.() -> Unit) = Column(
    modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = AppDimens.spaceXl),
    verticalArrangement = Arrangement.spacedBy(AppDimens.spaceMd), content = content
)

@Composable
private fun Heading(event: Event, edit: (Event) -> Unit) {
    var types by remember { mutableStateOf(false) }
    Row {
        Box(Modifier.clip(MaterialTheme.shapes.medium).clickable(onClickLabel = "Cambiar el tipo") { types = true }) {
            EventBadge(event, size = 48.dp)
        }
        PageField(
            event.title, { edit(event.copy(title = it)) }, "Qué ocurre", Modifier.weight(1f).padding(start = 12.dp, top = 4.dp),
            style = StoryType.headline, keyboardOptions = KeyboardOptions(KeyboardCapitalization.Sentences)
        )
    }
    if (types) VaultSheet("Tipo", { types = false }, subtitle = "Uno o varios. El primero da el icono.") {
        EventTypePickerBody(event.eventTypeIds, { id ->
            val next = if (id in event.eventTypeIds) event.eventTypeIds - id else event.eventTypeIds + id
            edit(event.copy(eventTypeIds = next.ifEmpty { listOf(EventTypeKind.CUSTOM.id) }))
        })
    }
}

@Composable
private fun ContextTab(
    event: Event,
    edit: (Event) -> Unit,
    acts: List<Act>,
    lines: List<StoryLine>,
    characters: List<Character>,
    scenarios: List<Scenario>,
    onOpenCharacter: (String) -> Unit,
    onOpenScenario: (String) -> Unit
) {
    var people by remember { mutableStateOf(false) }
    var places by remember { mutableStateOf(false) }
    Column {
        SectionHeader("Quién está", actionLabel = "Elegir", onAction = { people = true })
        val cast = characters.filter { it.id in event.characterIds }
        if (cast.isEmpty()) Hint("Nadie todavía.")
        else VaultCard(Modifier.fillMaxWidth()) {
            cast.forEach { p ->
                VaultRow(
                    p.name.ifBlank { "Sin nombre" }, subtitle = p.role, authored = true,
                    leading = { PersonAvatar(p.id, p.name, p.imagePath, size = 36.dp) },
                    trailing = {
                        IconButton(onClick = { edit(event.copy(characterIds = event.characterIds - p.id)) }) {
                            Icon(Icons.Outlined.Close, "Quitar a ${p.name}", Modifier.size(20.dp))
                        }
                    },
                    onClick = { onOpenCharacter(p.id) }
                )
            }
        }
    }
    Column {
        val place = scenarios.find { it.id == event.scenarioId }
        SectionHeader("Dónde", actionLabel = if (place == null) "Elegir" else "Cambiar", onAction = { places = true })
        if (place == null) Hint("Sin lugar.")
        else VaultCard(Modifier.fillMaxWidth()) {
            VaultRow(
                place.name.ifBlank { "Sin nombre" }, subtitle = place.description, authored = true,
                leading = { RowIcon(Icons.Outlined.Place) },
                trailing = {
                    IconButton(onClick = { edit(event.copy(scenarioId = null)) }) {
                        Icon(Icons.Outlined.Close, "Quitar el lugar", Modifier.size(20.dp))
                    }
                },
                onClick = { onOpenScenario(place.id) }
            )
        }
    }
    Choice("Acto") { acts.forEach { a -> SelectableChip(event.actId == a.id, { edit(event.copy(actId = a.id)) }, a.name) } }
    Choice("Tramas") {
        lines.forEach { l ->
            SelectableChip(
                l.id in event.storyLineIds,
                { edit(event.copy(storyLineIds = if (l.id in event.storyLineIds) event.storyLineIds - l.id else event.storyLineIds + l.id)) },
                l.name
            )
        }
    }
    if (event.storyLineIds.isEmpty()) Hint("No pertenece a ninguna trama: en el telar aparecerá suelto.")
    Column {
        SectionLabel("Importancia: ${event.importance.label.lowercase()}")
        Slider(
            event.importance.level.toFloat(), { edit(event.copy(importance = Importance.fromLevel(it.toInt()))) },
            valueRange = 1f..5f, steps = 3
        )
    }
    Choice("Tono, que da el color") {
        EventCategory.entries.forEach { c -> SelectableChip(event.category == c, { edit(event.copy(category = c)) }, c.label) }
    }
    Choice("Marcas") {
        NarrativeMarker.entries.forEach { m ->
            SelectableChip(
                m.id in event.markerIds,
                { edit(event.copy(markerIds = if (m.id in event.markerIds) event.markerIds - m.id else event.markerIds + m.id)) },
                if (m == NarrativeMarker.PLOT_TWIST) "Giro" else m.label, leadingIcon = m.icon()
            )
        }
    }
    Duration(event, edit)

    if (people) VaultSheet("¿Quién está?", { people = false }, subtitle = "Toca para poner o quitar.") {
        if (characters.isEmpty()) Hint("Aún no hay personajes. Créalos en Elenco.")
        Wrap {
            characters.forEach { p ->
                PersonChip(p, p.id in event.characterIds) {
                    edit(event.copy(characterIds = if (p.id in event.characterIds) event.characterIds - p.id else event.characterIds + p.id))
                }
            }
        }
    }
    if (places) VaultSheet("¿Dónde ocurre?", { places = false }) {
        if (scenarios.isEmpty()) Hint("Aún no hay lugares. Créalos en Elenco.")
        Column {
            scenarios.forEach { s ->
                VaultRow(
                    s.name.ifBlank { "Sin nombre" }, subtitle = s.description, authored = true,
                    leading = { RowIcon(Icons.Outlined.Place) }, onClick = { edit(event.copy(scenarioId = s.id)); places = false }
                )
            }
        }
    }
}

@Composable
private fun Duration(event: Event, edit: (Event) -> Unit) {
    Column {
        SectionLabel("Cuánto dura")
        Segmented(
            listOf(DurationKind.INSTANT to "Un momento", DurationKind.SPAN to "Se prolonga"), event.durationType,
            { kind ->
                if (kind == DurationKind.INSTANT) edit(event.copy(durationType = kind, durationStart = null, durationEnd = null))
                else if (!event.isDuration) {
                    val (start, end) = NarrativeDuration.withSpan(event.durationStart ?: 0f, NarrativeDuration.DEFAULT_SPAN)
                    edit(event.copy(durationType = kind, durationStart = start, durationEnd = end))
                }
            }
        )
        if (event.durationType == DurationKind.SPAN) {
            Slider(
                NarrativeDuration.snapSpan(event.narrativeSpan.takeIf { it > 0f } ?: NarrativeDuration.DEFAULT_SPAN),
                { value ->
                    val (start, end) = NarrativeDuration.withSpan(event.durationStart, value)
                    edit(event.copy(durationStart = start, durationEnd = end))
                },
                valueRange = NarrativeDuration.MIN_SPAN..NarrativeDuration.MAX_SPAN, steps = 14
            )
            Hint("De breve a largo. En el telar se ve como un nudo más alargado.")
        }
    }
}

@Composable
private fun LinksTab(
    event: Event,
    events: List<Event>,
    relations: List<EventRelation>,
    connections: List<Connection>,
    secrets: List<Secret>,
    onAdd: (String, EventRelationType) -> Unit,
    onUpdate: (EventRelation) -> Unit,
    onDelete: (String) -> Unit,
    onDeleteConnection: (String) -> Unit,
    onOpenEvent: (String) -> Unit,
    onOpenSecret: (String) -> Unit
) {
    var picking by remember { mutableStateOf(false) }
    var target by remember { mutableStateOf<Event?>(null) }
    var editing by remember { mutableStateOf<EventRelation?>(null) }
    val byId = remember(events) { events.associateBy { it.id } }
    val mine = relations.filter { it.sourceEventId == event.id || it.targetEventId == event.id }
    // Una unión simple del lienzo solo se lista si no la explica ya una relación.
    val simple = connections.filter {
        (it.sourceEventId == event.id || it.targetEventId == event.id) &&
            !EventRelations.coversVisual(it.sourceEventId, it.targetEventId, relations)
    }
    Column {
        SectionHeader("Con otros acontecimientos")
        if (mine.isEmpty() && simple.isEmpty()) Hint("Está suelto. Únelo con lo que lo provoca o con lo que desencadena.")
        else VaultCard(Modifier.fillMaxWidth()) {
            mine.forEach { rel ->
                val out = rel.sourceEventId == event.id
                val other = byId[if (out) rel.targetEventId else rel.sourceEventId]
                VaultRow(
                    other?.title?.ifBlank { null } ?: "Sin título", authored = true,
                    subtitle = listOfNotNull(
                        "${rel.type.label} · ${if (out) "de aquí hacia allí" else "de allí hacia aquí"}", rel.label?.ifBlank { null }
                    ).joinToString("\n"),
                    leading = { other?.let { EventBadge(it, size = 32.dp) } },
                    trailing = {
                        TextButton(onClick = { editing = rel }) { Text("Tipo") }
                        IconButton(onClick = { onDelete(rel.id) }) { Icon(Icons.Outlined.Close, "Quitar conexión", Modifier.size(20.dp)) }
                    },
                    onClick = other?.let { { onOpenEvent(it.id) } }
                )
            }
            simple.forEach { link ->
                val other = byId[if (link.sourceEventId == event.id) link.targetEventId else link.sourceEventId]
                VaultRow(
                    other?.title?.ifBlank { null } ?: "Sin título", authored = true, subtitle = "${link.type.label} · hecha en el lienzo",
                    leading = { RowIcon(Icons.Outlined.Link) },
                    trailing = {
                        IconButton(onClick = { onDeleteConnection(link.id) }) { Icon(Icons.Outlined.Close, "Quitar conexión", Modifier.size(20.dp)) }
                    },
                    onClick = other?.let { { onOpenEvent(it.id) } }
                )
            }
        }
        TextButton(onClick = { picking = true }, enabled = events.size > 1) {
            Icon(Icons.Outlined.Add, null, Modifier.size(18.dp)); Text("Conectar", Modifier.padding(start = 6.dp))
        }
    }
    val here = secrets.mapNotNull { s -> s.links.find { it.eventId == event.id }?.let { s to it } }
    if (here.isNotEmpty()) Column {
        SectionHeader("Lo que el lector descubre")
        VaultCard(Modifier.fillMaxWidth()) {
            here.forEach { (secret, link) ->
                val reveal = link.role == SecretRole.REVEAL
                VaultRow(
                    secret.title.ifBlank { "Sin título" }, authored = true, subtitle = if (reveal) "Aquí se revela" else "Aquí hay una pista",
                    leading = { RowIcon(if (reveal) Icons.Outlined.Diamond else Icons.Outlined.Key, MaterialTheme.colorScheme.tertiary) },
                    chevron = true, onClick = { onOpenSecret(secret.id) }
                )
            }
        }
    }
    if (picking) EventPickerSheet(
        "¿Con cuál se conecta?", events.filter { it.id != event.id }, { target = it; picking = false }, { picking = false }
    )
    val other = target
    val rel = editing
    if (other != null || rel != null) VaultSheet(
        "¿Qué relación tienen?", { target = null; editing = null },
        subtitle = other?.let { "Desde este acontecimiento hacia «${it.title.ifBlank { "Sin título" }}»" }
    ) {
        Wrap {
            EventRelationType.entries.forEach { type ->
                SelectableChip(rel?.type == type, {
                    if (rel != null) onUpdate(rel.copy(type = type)) else other?.let { onAdd(it.id, type) }
                    target = null
                    editing = null
                }, type.label)
            }
        }
    }
}

@Composable
private fun Hint(text: String) = Text(
    text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant
)

@Composable
private fun Choice(label: String, content: @Composable () -> Unit) = Column {
    SectionLabel(label)
    Wrap(content)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Wrap(content: @Composable () -> Unit) = FlowRow(
    Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)
) { content() }
