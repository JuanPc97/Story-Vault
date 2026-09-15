package com.shadow.storyvault.ui.events

import android.app.Application
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.FormatBold
import androidx.compose.material.icons.outlined.FormatItalic
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Title
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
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
import com.shadow.storyvault.data.model.StoryLine
import com.shadow.storyvault.domain.DurationKind
import com.shadow.storyvault.domain.EventCategory
import com.shadow.storyvault.domain.EventRelationType
import com.shadow.storyvault.domain.EventTypeKind
import com.shadow.storyvault.domain.Importance
import com.shadow.storyvault.domain.Markup
import com.shadow.storyvault.domain.NarrativeDuration
import com.shadow.storyvault.domain.NarrativeMarker
import com.shadow.storyvault.ui.components.CompactSelectRow
import com.shadow.storyvault.ui.components.ConfirmDialog
import com.shadow.storyvault.ui.components.SectionLabel
import com.shadow.storyvault.ui.components.SelectableChip
import com.shadow.storyvault.ui.components.editorWindowInsets
import com.shadow.storyvault.ui.components.keepVisibleOnFocus
import com.shadow.storyvault.ui.theme.AppDimens
import com.shadow.storyvault.ui.theme.LocalDarkTheme
import com.shadow.storyvault.ui.theme.NarrativePalette
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class EventEditorViewModel(
    application: Application,
    private val eventId: String
) : AndroidViewModel(application) {
    private val repo = (application as StoryVaultApplication).container.repository

    val event = repo.observeEvent(eventId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun save(event: Event) {
        viewModelScope.launch { repo.upsertEvent(event) }
    }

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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class, FlowPreview::class)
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
    onBack: () -> Unit,
    onDelete: () -> Unit,
    onDeleteConnection: (String) -> Unit,
    onAddRelation: (String, EventRelationType) -> Unit,
    onUpdateRelation: (EventRelation) -> Unit,
    onDeleteRelation: (String) -> Unit,
    onOpenCharacter: (String) -> Unit = {},
    onOpenScenario: (String) -> Unit = {},
    onDuplicate: () -> Unit = {},
    onCommitEdit: (Event, Event) -> Unit = { _, _ -> }
) {
    val loaded by viewModel.event.collectAsStateWithLifecycle()
    var draft by remember { mutableStateOf<Event?>(null) }
    var original by remember { mutableStateOf<Event?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }
    val deletingRef = remember { booleanArrayOf(false) }
    var development by remember { mutableStateOf(TextFieldValue("")) }
    var showTypePicker by remember { mutableStateOf(false) }
    var showScenarioPicker by remember { mutableStateOf(false) }
    var relatePickEvent by remember { mutableStateOf(false) }
    var pendingTargetId by remember { mutableStateOf<String?>(null) }
    var editingRelation by remember { mutableStateOf<EventRelation?>(null) }
    var writingMode by remember { mutableStateOf(false) }
    var eventMenu by remember { mutableStateOf(false) }

    LaunchedEffect(loaded?.id) {
        loaded?.let {
            if (draft == null) {
                draft = it
                original = it
                development = TextFieldValue(it.developmentText)
            }
        }
    }
    LaunchedEffect(Unit) {
        snapshotFlow { draft }.filterNotNull().drop(1).debounce(500).collect { viewModel.save(it) }
    }
    val draftToSave = rememberUpdatedState(draft)
    val developmentToSave = rememberUpdatedState(development)
    val originalToSave = rememberUpdatedState(original)
    val commitEdit = rememberUpdatedState(onCommitEdit)
    DisposableEffect(Unit) {
        onDispose {
            if (deletingRef[0]) return@onDispose
            val currentDraft = draftToSave.value ?: return@onDispose
            val saved = currentDraft.copy(developmentText = developmentToSave.value.text)
            viewModel.save(saved)
            originalToSave.value?.let { commitEdit.value(it, saved) }
        }
    }

    val current = draft ?: loaded
    val dark = LocalDarkTheme.current
    val scroll = rememberScrollState()
    BackHandler(enabled = writingMode) { writingMode = false }

    if (writingMode && current != null) {
        WritingModeScreen(
            value = development,
            onValueChange = {
                development = it
                draft = current.copy(developmentText = it.text)
            },
            onBack = {
                viewModel.save(current.copy(developmentText = development.text))
                writingMode = false
            }
        )
        return
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(current?.title?.ifBlank { "Evento" } ?: "Evento") },
                navigationIcon = {
                    IconButton(onClick = {
                        current?.let { editing ->
                            viewModel.save(editing.copy(developmentText = development.text))
                        }
                        onBack()
                    }) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Volver") }
                },
                actions = {
                    IconButton(onClick = { eventMenu = true }) {
                        Icon(Icons.Outlined.MoreVert, "Más")
                    }
                    DropdownMenu(expanded = eventMenu, onDismissRequest = { eventMenu = false }) {
                        DropdownMenuItem(
                            text = { Text("Duplicar evento") },
                            onClick = {
                                eventMenu = false
                                current?.let { editing ->
                                    viewModel.save(editing.copy(developmentText = development.text))
                                }
                                onDuplicate()
                            },
                            leadingIcon = { Icon(Icons.Outlined.ContentCopy, null) }
                        )
                    }
                    IconButton(onClick = { confirmDelete = true }) {
                        Icon(Icons.Outlined.Delete, "Eliminar")
                    }
                }
            )
        }
    ) { padding ->
        if (current == null) {
            Text("Cargando…", modifier = Modifier.padding(padding).padding(AppDimens.spaceMd))
            return@Scaffold
        }
        val color = NarrativePalette.importanceColor(current.category, current.importance, dark)
        Column(
            Modifier
                .fillMaxSize()
                .editorWindowInsets(padding)
                .verticalScroll(scroll)
                .padding(AppDimens.spaceMd),
            verticalArrangement = Arrangement.spacedBy(AppDimens.spaceMd)
        ) {
            Surface(color = color, shape = MaterialTheme.shapes.medium) {
                Text(
                    "${current.category.label}  ·  ${current.importance.label}",
                    color = NarrativePalette.onImportance(color),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
            OutlinedTextField(
                value = current.title,
                onValueChange = { draft = current.copy(title = it) },
                label = { Text("Título") },
                modifier = Modifier
                    .fillMaxWidth()
                    .keepVisibleOnFocus()
            )

            CompactEventTypeControl(
                selectedIds = current.eventTypeIds,
                onOpen = { showTypePicker = true }
            )

            SectionLabel("Categoría (color)")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                EventCategory.entries.forEach { cat ->
                    SelectableChip(
                        selected = current.category == cat,
                        onClick = { draft = current.copy(category = cat) },
                        label = cat.label
                    )
                }
            }

            SectionLabel("Importancia")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Importance.entries.forEach { level ->
                    SelectableChip(
                        selected = current.importance == level,
                        onClick = { draft = current.copy(importance = level) },
                        label = level.label
                    )
                }
            }

            SectionLabel("Marcadores")
            Text(
                "Función narrativa. El tipo de evento es otra cosa.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NarrativeMarker.entries.forEach { marker ->
                    SelectableChip(
                        selected = marker.id in current.markerIds,
                        onClick = {
                            val next = current.markerIds.toMutableList()
                            if (marker.id in next) next.remove(marker.id) else next.add(marker.id)
                            draft = current.copy(markerIds = next)
                        },
                        label = marker.chipLabel
                    )
                }
            }

            OutlinedTextField(
                value = current.summary,
                onValueChange = { draft = current.copy(summary = it) },
                label = { Text("Resumen") },
                supportingText = {
                    Text("Qué ocurre, en una o dos frases. Ejemplo: «Marcos descubre que el villano asesinó a su hermano.»")
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .keepVisibleOnFocus(),
                minLines = 2
            )

            SectionLabel("Acto")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                acts.forEach { act ->
                    SelectableChip(
                        selected = current.actId == act.id,
                        onClick = { draft = current.copy(actId = act.id) },
                        label = act.name
                    )
                }
            }

            SectionLabel("Líneas argumentales")
            Text(
                "Si no eliges ninguna, el evento queda pendiente en «Sin línea».",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                storyLines.forEach { line ->
                    SelectableChip(
                        selected = line.id in current.storyLineIds,
                        onClick = {
                            val next = current.storyLineIds.toMutableList()
                            if (line.id in next) next.remove(line.id) else next.add(line.id)
                            draft = current.copy(storyLineIds = next)
                        },
                        label = line.name
                    )
                }
            }
            if (current.storyLineIds.isEmpty()) {
                Text(
                    "Sin línea — este evento queda pendiente de organización. Aparecerá aparte en la línea temporal.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.tertiary
                )
            }

            SectionLabel("Personajes")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                characters.forEach { character ->
                    SelectableChip(
                        selected = character.id in current.characterIds,
                        onClick = {
                            val next = current.characterIds.toMutableList()
                            if (character.id in next) next.remove(character.id) else next.add(character.id)
                            draft = current.copy(characterIds = next)
                        },
                        label = character.name.ifBlank { "Sin nombre" }
                    )
                }
            }
            val linkedCharacters = characters.filter { it.id in current.characterIds }
            if (linkedCharacters.isNotEmpty()) {
                Text(
                    "Abrir ficha",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    linkedCharacters.forEach { character ->
                        TextButton(onClick = {
                            viewModel.save(current.copy(developmentText = development.text))
                            onOpenCharacter(character.id)
                        }) {
                            Text(character.name.ifBlank { "Sin nombre" })
                        }
                    }
                }
            }

            val selectedScenario = scenarios.find { it.id == current.scenarioId }
            CompactSelectRow(
                label = "Escenario",
                value = selectedScenario?.name?.ifBlank { "Sin nombre" } ?: "Sin escenario",
                onClick = { showScenarioPicker = true }
            )
            if (selectedScenario != null) {
                TextButton(onClick = {
                    viewModel.save(current.copy(developmentText = development.text))
                    onOpenScenario(selectedScenario.id)
                }) { Text("Abrir escenario") }
            }

            DurationSection(
                event = current,
                onChange = { draft = it }
            )

            DevelopmentEditor(
                value = development,
                onValueChange = {
                    development = it
                    draft = current.copy(developmentText = it.text)
                },
                onExpand = { writingMode = true }
            )

            SectionLabel("Relaciones narrativas")
            val narrative = relations.filter { it.sourceEventId == current.id || it.targetEventId == current.id }
            if (narrative.isEmpty()) {
                Text("Ninguna todavía. Relaciona este evento con otro para explicar por qué se conectan.", style = MaterialTheme.typography.bodyMedium)
            } else {
                narrative.forEach { rel ->
                    val otherId = if (rel.sourceEventId == current.id) rel.targetEventId else rel.sourceEventId
                    val other = events.find { it.id == otherId }
                    val direction = if (rel.sourceEventId == current.id) "hacia" else "de"
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f).padding(top = 8.dp)) {
                            Text("${rel.type.label} $direction «${other?.title?.ifBlank { "Sin título" } ?: "Evento"}»")
                            rel.label?.takeIf { it.isNotBlank() }?.let {
                                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        TextButton(onClick = { editingRelation = rel }) { Text("Tipo") }
                        IconButton(onClick = { onDeleteRelation(rel.id) }) {
                            Icon(Icons.Outlined.Delete, "Quitar relación")
                        }
                    }
                }
            }
            TextButton(onClick = { relatePickEvent = true }) { Text("Relacionar") }

            SectionLabel("Conexiones del lienzo")
            val related = connections.filter { it.sourceEventId == current.id || it.targetEventId == current.id }
            if (related.isEmpty()) {
                Text("Ninguna todavía. Créalas desde el lienzo.", style = MaterialTheme.typography.bodyMedium)
            } else {
                related.forEach { conn ->
                    val otherId = if (conn.sourceEventId == current.id) conn.targetEventId else conn.sourceEventId
                    val other = events.find { it.id == otherId }
                    Row {
                        Text(
                            "${conn.type.label}: ${other?.title ?: otherId}",
                            modifier = Modifier.weight(1f).padding(top = 12.dp)
                        )
                        IconButton(onClick = { onDeleteConnection(conn.id) }) {
                            Icon(Icons.Outlined.Delete, "Quitar conexión")
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showTypePicker && current != null) {
        ModalBottomSheet(
            onDismissRequest = { showTypePicker = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = AppDimens.spaceMd)
                    .padding(bottom = AppDimens.spaceLg)
            ) {
                Text("Tipo de evento", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Organizado por categoría. Puedes elegir más de uno.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp, bottom = AppDimens.spaceSm)
                )
                EventTypePickerBody(
                    selectedIds = current.eventTypeIds,
                    onToggle = { id ->
                        val next = current.eventTypeIds.toMutableList()
                        if (id in next) next.remove(id) else next.add(id)
                        draft = current.copy(eventTypeIds = next.ifEmpty { listOf(EventTypeKind.CUSTOM.id) })
                    }
                )
            }
        }
    }

    if (showScenarioPicker && current != null) {
        ModalBottomSheet(
            onDismissRequest = { showScenarioPicker = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = AppDimens.spaceMd)
                    .padding(bottom = AppDimens.spaceLg),
                verticalArrangement = Arrangement.spacedBy(AppDimens.spaceXs)
            ) {
                Text("Escenario", style = MaterialTheme.typography.titleLarge)
                SelectableChip(
                    selected = current.scenarioId == null,
                    onClick = {
                        draft = current.copy(scenarioId = null)
                        showScenarioPicker = false
                    },
                    label = "Sin escenario"
                )
                scenarios.forEach { scenario ->
                    SelectableChip(
                        selected = current.scenarioId == scenario.id,
                        onClick = {
                            draft = current.copy(scenarioId = scenario.id)
                            showScenarioPicker = false
                        },
                        label = scenario.name.ifBlank { "Sin nombre" }
                    )
                }
            }
        }
    }

    if (relatePickEvent && current != null) {
        val others = events.filter { it.id != current.id }
        ModalBottomSheet(
            onDismissRequest = { relatePickEvent = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = AppDimens.spaceMd)
                    .padding(bottom = AppDimens.spaceLg),
                verticalArrangement = Arrangement.spacedBy(AppDimens.spaceXs)
            ) {
                Text("Relacionar con", style = MaterialTheme.typography.titleLarge)
                if (others.isEmpty()) {
                    Text("No hay otros eventos en este proyecto.", style = MaterialTheme.typography.bodyMedium)
                } else {
                    others.forEach { event ->
                        SelectableChip(
                            selected = pendingTargetId == event.id,
                            onClick = {
                                pendingTargetId = event.id
                                relatePickEvent = false
                            },
                            label = event.title.ifBlank { "Sin título" }
                        )
                    }
                }
            }
        }
    }

    val typeSheetRelation = editingRelation
    val typeSheetTarget = pendingTargetId
    if (typeSheetRelation != null || typeSheetTarget != null) {
        ModalBottomSheet(
            onDismissRequest = {
                editingRelation = null
                pendingTargetId = null
            },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = AppDimens.spaceMd)
                    .padding(bottom = AppDimens.spaceLg),
                verticalArrangement = Arrangement.spacedBy(AppDimens.spaceXs)
            ) {
                Text("Tipo de relación", style = MaterialTheme.typography.titleLarge)
                EventRelationType.entries.forEach { type ->
                    SelectableChip(
                        selected = typeSheetRelation?.type == type,
                        onClick = {
                            if (typeSheetRelation != null) {
                                onUpdateRelation(typeSheetRelation.copy(type = type))
                            } else if (typeSheetTarget != null) {
                                onAddRelation(typeSheetTarget, type)
                            }
                            editingRelation = null
                            pendingTargetId = null
                        },
                        label = type.label
                    )
                }
            }
        }
    }

    if (confirmDelete) {
        ConfirmDialog(
            title = "Eliminar evento",
            message = "Desaparecerá del lienzo, la línea temporal y el guion.",
            onConfirm = {
                confirmDelete = false
                deletingRef[0] = true
                onDelete()
            },
            onDismiss = { confirmDelete = false }
        )
    }
}

@Composable
private fun CompactEventTypeControl(
    selectedIds: List<String>,
    onOpen: () -> Unit
) {
    val types = EventTypeKind.fromIds(selectedIds)
    val primary = types.firstOrNull() ?: EventTypeKind.CUSTOM
    val extra = (types.size - 1).coerceAtLeast(0)
    Column {
        SectionLabel("Tipo de evento")
        Surface(
            onClick = onOpen,
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(primary.icon(), contentDescription = null, modifier = Modifier.size(22.dp))
                Text(
                    buildString {
                        append(primary.label)
                        if (extra > 0) append("  +$extra")
                    },
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )
                Icon(Icons.Outlined.ExpandMore, contentDescription = "Elegir tipo")
            }
        }
    }
}

@Composable
private fun DurationSection(
    event: Event,
    onChange: (Event) -> Unit
) {
    val span = NarrativeDuration.snapSpan(
        event.narrativeSpan.takeIf { it > 0f } ?: NarrativeDuration.DEFAULT_SPAN
    )
    Column(verticalArrangement = Arrangement.spacedBy(AppDimens.spaceXs)) {
        SectionLabel("Duración en la historia")
        Text(
            "Un instante es un punto (●). Con duración se ve una barra (●────●). No son minutos ni fechas: es cuánto ocupa este evento en el relato.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SelectableChip(
                selected = !event.isDuration,
                onClick = {
                    onChange(
                        event.copy(
                            durationType = DurationKind.INSTANT,
                            durationStart = null,
                            durationEnd = null
                        )
                    )
                },
                label = "Instantáneo"
            )
            SelectableChip(
                selected = event.isDuration,
                onClick = {
                    val (start, end) = NarrativeDuration.withSpan(
                        event.durationStart ?: 0f,
                        if (event.narrativeSpan > 0f) event.narrativeSpan else NarrativeDuration.DEFAULT_SPAN
                    )
                    onChange(
                        event.copy(
                            durationType = DurationKind.SPAN,
                            durationStart = start,
                            durationEnd = end
                        )
                    )
                },
                label = "Con duración"
            )
        }
        if (event.durationType == DurationKind.SPAN) {
            Text(
                "Extensión: ${NarrativeDuration.formatSpan(span)} unidades narrativas",
                style = MaterialTheme.typography.titleSmall
            )
            Slider(
                value = NarrativeDuration.snapSpan(span.coerceIn(NarrativeDuration.MIN_SPAN, NarrativeDuration.MAX_SPAN)),
                onValueChange = { value ->
                    val (start, end) = NarrativeDuration.withSpan(event.durationStart, value)
                    onChange(
                        event.copy(
                            durationType = DurationKind.SPAN,
                            durationStart = start,
                            durationEnd = end
                        )
                    )
                },
                valueRange = NarrativeDuration.MIN_SPAN..NarrativeDuration.MAX_SPAN,
                steps = 14,
                modifier = Modifier.keepVisibleOnFocus()
            )
            Text(
                "Más unidades = barra más larga en la línea temporal.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun DevelopmentEditor(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    onExpand: (() -> Unit)? = null
) {
    Column(
        Modifier.keepVisibleOnFocus(),
        verticalArrangement = Arrangement.spacedBy(AppDimens.spaceXs)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Desarrollo",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            if (onExpand != null) {
                TextButton(onClick = onExpand) { Text("Modo escritura") }
            }
        }
        Text(
            "Expansión narrativa en prosa. No copies el resumen: aquí se cuenta la escena.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row {
            IconButton(onClick = {
                val edit = Markup.wrapSelection(value.text, value.selection.start, value.selection.end, "**")
                onValueChange(TextFieldValue(edit.text, edit.selection))
            }) { Icon(Icons.Outlined.FormatBold, "Negrita: envuelve con **") }
            IconButton(onClick = {
                val edit = Markup.wrapSelection(value.text, value.selection.start, value.selection.end, "*")
                onValueChange(TextFieldValue(edit.text, edit.selection))
            }) { Icon(Icons.Outlined.FormatItalic, "Cursiva: envuelve con *") }
            IconButton(onClick = {
                val edit = Markup.toggleLinePrefix(value.text, value.selection.start, "# ")
                onValueChange(TextFieldValue(edit.text, edit.selection))
            }) { Icon(Icons.Outlined.Title, "Título de párrafo: añade # al inicio de la línea") }
            IconButton(onClick = {
                val edit = Markup.toggleLinePrefix(value.text, value.selection.start, "- ")
                onValueChange(TextFieldValue(edit.text, edit.selection))
            }) { Icon(Icons.AutoMirrored.Outlined.FormatListBulleted, "Lista: añade - al inicio de la línea") }
        }
        Text(
            "Negrita · Cursiva · Título de párrafo · Lista. Selecciona texto y pulsa el botón; verás el resultado debajo.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 220.dp),
            minLines = 10,
            textStyle = MaterialTheme.typography.bodyLarge,
            placeholder = { Text("Escribe aquí la escena…") }
        )
        if (value.text.isNotBlank()) {
            Text(
                "Así se leerá",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Surface(
                tonalElevation = 1.dp,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    Markup.toAnnotatedString(value.text),
                    modifier = Modifier.padding(AppDimens.spaceMd),
                    style = MaterialTheme.typography.bodyLarge
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WritingModeScreen(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    onBack: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Evento") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Volver")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .editorWindowInsets(padding)
                .padding(horizontal = AppDimens.spaceMd)
                .padding(bottom = AppDimens.spaceMd)
        ) {
            Text(
                "DESARROLLO",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = AppDimens.spaceSm)
            )
            Row {
                IconButton(onClick = {
                    val edit = Markup.wrapSelection(value.text, value.selection.start, value.selection.end, "**")
                    onValueChange(TextFieldValue(edit.text, edit.selection))
                }) { Icon(Icons.Outlined.FormatBold, "Negrita") }
                IconButton(onClick = {
                    val edit = Markup.wrapSelection(value.text, value.selection.start, value.selection.end, "*")
                    onValueChange(TextFieldValue(edit.text, edit.selection))
                }) { Icon(Icons.Outlined.FormatItalic, "Cursiva") }
                IconButton(onClick = {
                    val edit = Markup.toggleLinePrefix(value.text, value.selection.start, "# ")
                    onValueChange(TextFieldValue(edit.text, edit.selection))
                }) { Icon(Icons.Outlined.Title, "Título de párrafo") }
                IconButton(onClick = {
                    val edit = Markup.toggleLinePrefix(value.text, value.selection.start, "- ")
                    onValueChange(TextFieldValue(edit.text, edit.selection))
                }) { Icon(Icons.AutoMirrored.Outlined.FormatListBulleted, "Lista") }
            }
            HorizontalDivider()
            OutlinedTextField(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .keepVisibleOnFocus(),
                textStyle = MaterialTheme.typography.bodyLarge,
                placeholder = { Text("Escribe aquí la escena…") }
            )
        }
    }
}
