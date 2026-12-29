package com.shadow.storyvault.ui.tools.guide

import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.foundation.text.KeyboardOptions
import com.shadow.storyvault.ui.components.VaultTopBar
import com.shadow.storyvault.ui.components.VaultCard
import com.shadow.storyvault.ui.components.PageField
import com.shadow.storyvault.ui.components.ConfirmDialog
import com.shadow.storyvault.ui.components.readable
import com.shadow.storyvault.ui.theme.StoryType
import com.shadow.storyvault.ui.theme.Dyes
import com.shadow.storyvault.ui.theme.LocalDarkTheme
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.heading
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.DriveFileMove
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Add
import android.app.Application
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.AndroidViewModel
import com.shadow.storyvault.StoryVaultApplication
import com.shadow.storyvault.domain.guide.GuideConvertGate
import com.shadow.storyvault.domain.guide.LaboratoryActs
import com.shadow.storyvault.domain.guide.LaboratoryCodec
import com.shadow.storyvault.domain.guide.LaboratoryEvent
import com.shadow.storyvault.domain.guide.LaboratoryStory
import com.shadow.storyvault.domain.guide.LaboratoryStoryOps
import com.shadow.storyvault.domain.guide.LaboratoryTemplate
import com.shadow.storyvault.ui.components.editorWindowInsets
import com.shadow.storyvault.ui.theme.AppDimens
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.UUID

class LaboratoryViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = (application as StoryVaultApplication).container.repository
    private val prefs = (application as StoryVaultApplication).container.preferences
    private val saves = (application as StoryVaultApplication).container.saves

    private val _story = MutableStateFlow(LaboratoryTemplate.initial())
    val story = _story.asStateFlow()

    private val _ready = MutableStateFlow(false)
    val ready = _ready.asStateFlow()

    private val _converting = MutableStateFlow(false)
    val converting = _converting.asStateFlow()

    private val _convertError = MutableStateFlow<String?>(null)
    val convertError = _convertError.asStateFlow()

    @Volatile
    private var convertLock = false

    init {
        viewModelScope.launch {
            val raw = prefs.laboratoryDraft.first()
            val loaded = LaboratoryCodec.loadOrTemplate(raw)
            _story.value = loaded
            _ready.value = true
            if (raw.isNullOrBlank()) {
                prefs.setLaboratoryDraft(LaboratoryCodec.encode(loaded))
            }
        }
    }

    fun setTitle(title: String) = commit { LaboratoryStoryOps.setTitle(it, title) }

    fun setEventTitle(id: String, title: String) =
        commit { LaboratoryStoryOps.setEventTitle(it, id, title) }

    fun setEventContent(id: String, content: String) =
        commit { LaboratoryStoryOps.setEventContent(it, id, content) }

    fun addEvent(actIndex: Int) =
        commit { LaboratoryStoryOps.addEvent(it, actIndex, UUID.randomUUID().toString()) }

    fun removeEvent(id: String) = commit { LaboratoryStoryOps.removeEvent(it, id) }

    fun moveUp(id: String) = commit { LaboratoryStoryOps.moveUp(it, id) }

    fun moveDown(id: String) = commit { LaboratoryStoryOps.moveDown(it, id) }

    fun moveToAct(id: String, actIndex: Int) =
        commit { LaboratoryStoryOps.moveToAct(it, id, actIndex) }

    fun convertToProject(onCreated: (String) -> Unit) {
        if (!GuideConvertGate.accept(convertLock || _converting.value, true)) return
        convertLock = true
        _converting.value = true
        _convertError.value = null
        val snapshot = _story.value
        viewModelScope.launch {
            try {
                saves.drain()
                val id = repo.createProjectFromLaboratory(snapshot)
                prefs.setLastProjectId(id)
                prefs.setLaboratoryDraft(null)
                _story.value = LaboratoryTemplate.initial()
                prefs.setLaboratoryDraft(LaboratoryCodec.encode(_story.value))
                onCreated(id)
            } catch (_: Exception) {
                _convertError.value = "No se pudo crear la historia. Lo que tienes en el Laboratorio sigue intacto."
            } finally {
                convertLock = false
                _converting.value = false
            }
        }
    }

    fun dismissConvertError() {
        _convertError.value = null
    }

    private fun commit(transform: (LaboratoryStory) -> LaboratoryStory) {
        if (!_ready.value) return
        val next = transform(_story.value)
        _story.value = next
        // En la cola, y no en el ViewModel: lo último que se escribe no se pierde al salir.
        saves.submit { prefs.setLaboratoryDraft(LaboratoryCodec.encode(next)) }
    }

    companion object {
        fun factory(application: Application): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return LaboratoryViewModel(application) as T
                }
            }
    }
}

private val Sentences = KeyboardOptions(KeyboardCapitalization.Sentences)

@Composable
fun LaboratoryScreen(
    viewModel: LaboratoryViewModel,
    onBack: () -> Unit,
    onProjectCreated: (String) -> Unit
) {
    val story by viewModel.story.collectAsStateWithLifecycle()
    val ready by viewModel.ready.collectAsStateWithLifecycle()
    val converting by viewModel.converting.collectAsStateWithLifecycle()
    val convertError by viewModel.convertError.collectAsStateWithLifecycle()
    var editingId by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingDeleteId by rememberSaveable { mutableStateOf<String?>(null) }
    var confirmCreate by rememberSaveable { mutableStateOf(false) }

    val editing = editingId?.let { story.event(it) }
    if (editing != null) {
        LaboratoryEventEditor(
            editing, { viewModel.setEventTitle(editing.id, it) }, { viewModel.setEventContent(editing.id, it) }
        ) { editingId = null }
        return
    }

    Scaffold(
        topBar = {
            VaultTopBar("Laboratorio", onBack) {
                if (converting) CircularProgressIndicator(Modifier.padding(end = 12.dp).size(20.dp), strokeWidth = 2.dp)
                TextButton(onClick = { confirmCreate = true }, enabled = ready && !converting) { Text("Crear historia") }
            }
        }
    ) { padding ->
        if (!ready) return@Scaffold
        Column(
            Modifier.fillMaxSize().editorWindowInsets(padding).verticalScroll(rememberScrollState())
                .padding(horizontal = AppDimens.spaceMd),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(Modifier.readable().fillMaxWidth().padding(bottom = AppDimens.spaceXl)) {
                PageField(
                    story.title, viewModel::setTitle, "Título de la historia",
                    Modifier.fillMaxWidth().padding(top = 4.dp, bottom = AppDimens.spaceMd), style = StoryType.display, keyboardOptions = Sentences
                )
                LaboratoryActs.indices.forEach { act ->
                    ActSection(
                        act, story.eventsInAct(act), { editingId = it }, { viewModel.addEvent(act) },
                        viewModel::moveUp, viewModel::moveDown, viewModel::moveToAct
                    ) { id -> if (story.event(id)?.hasContent == true) pendingDeleteId = id else viewModel.removeEvent(id) }
                }
            }
        }
    }

    pendingDeleteId?.let { story.event(it) }?.let { event ->
        ConfirmDialog(
            title = "¿Eliminar «${event.title.ifBlank { "Sin título" }}»?",
            message = "Se perderá lo que has escrito en él.",
            onConfirm = { viewModel.removeEvent(event.id); pendingDeleteId = null },
            onDismiss = { pendingDeleteId = null }
        )
    }
    if (confirmCreate) ConfirmDialog(
        title = "¿Crear la historia?",
        message = "Los tres actos pasarán a una historia nueva, con su lienzo y su cronología. El Laboratorio volverá a la plantilla para la siguiente.",
        confirmLabel = "Crear", destructive = false,
        onConfirm = { confirmCreate = false; viewModel.convertToProject(onProjectCreated) },
        onDismiss = { confirmCreate = false }
    )
    convertError?.let { error ->
        AlertDialog(
            onDismissRequest = viewModel::dismissConvertError, text = { Text(error) },
            confirmButton = { TextButton(onClick = viewModel::dismissConvertError) { Text("Entendido") } }
        )
    }
}

/** Añil para empezar, grana para el nudo, verdín para salir de él. */
private val actDyes = listOf(Dyes.all[0], Dyes.all[1], Dyes.all[2])

/** Un acto es un tramo del mismo hilo; cada acontecimiento, un nudo en él. */
@Composable
private fun ActSection(
    act: Int,
    events: List<LaboratoryEvent>,
    onOpen: (String) -> Unit,
    onAdd: () -> Unit,
    onMoveUp: (String) -> Unit,
    onMoveDown: (String) -> Unit,
    onMoveToAct: (String, Int) -> Unit,
    onDelete: (String) -> Unit
) {
    val ink = actDyes[act].ink(LocalDarkTheme.current)
    val ground = MaterialTheme.colorScheme.background
    Row(
        Modifier.fillMaxWidth().thread(ink).padding(start = 34.dp, top = 14.dp, bottom = 8.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        Text(
            LaboratoryActs.shortName(act), style = StoryType.headline, color = ink,
            modifier = Modifier.weight(1f).semantics { heading() }
        )
        Text(
            listOf("Acto I", "Acto II", "Acto III")[act], style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
    events.forEachIndexed { i, event ->
        Box(Modifier.fillMaxWidth().thread(ink, if (event.content.isNotBlank()) ink else ground).padding(start = 34.dp, bottom = 10.dp)) {
            EventCard(
                event, i > 0, i < events.lastIndex, { onOpen(event.id) }, { onMoveUp(event.id) }, { onMoveDown(event.id) },
                { onMoveToAct(event.id, it) }, { onDelete(event.id) }
            )
        }
    }
    Box(Modifier.fillMaxWidth().thread(ink).padding(start = 26.dp, bottom = 10.dp)) {
        TextButton(onClick = onAdd) {
            Icon(Icons.Outlined.Add, null, Modifier.size(18.dp))
            Text("Añadir acontecimiento", Modifier.padding(start = 6.dp))
        }
    }
}

/** El hilo vertical. El nudo se rellena de su color cuando el acontecimiento ya tiene texto. */
private fun Modifier.thread(color: Color, knot: Color? = null) = drawBehind {
    val x = 11.dp.toPx()
    drawLine(color.copy(alpha = 0.45f), Offset(x, 0f), Offset(x, size.height), 2.dp.toPx())
    if (knot == null) return@drawBehind
    val center = Offset(x, 28.dp.toPx())
    drawCircle(color, 7.dp.toPx(), center)
    drawCircle(knot, 4.dp.toPx(), center)
}

@Composable
private fun EventCard(
    event: LaboratoryEvent,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onOpen: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onMoveToAct: (Int) -> Unit,
    onDelete: () -> Unit
) {
    var menu by remember { mutableStateOf(false) }
    val written = event.content.isNotBlank()
    fun pick(action: () -> Unit) { menu = false; action() }
    VaultCard(Modifier.fillMaxWidth(), onClick = onOpen) {
        Row(Modifier.padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 2.dp)) {
            Column(Modifier.weight(1f)) {
                Text(event.title.ifBlank { "Sin título" }, style = StoryType.subtitle)
                // Sin texto, la pista de la plantilla; con texto, lo escrito.
                val body = if (written) event.content.trim() else event.help.ifBlank { "Todavía en blanco" }
                Text(
                    body, style = if (written) StoryType.excerpt else MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 3, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
            Box {
                IconButton(onClick = { menu = true }) { Icon(Icons.Outlined.MoreVert, "Opciones de ${event.title}") }
                DropdownMenu(menu, { menu = false }) {
                    DropdownMenuItem(
                        { Text("Subir") }, { pick(onMoveUp) }, enabled = canMoveUp, leadingIcon = { Icon(Icons.Outlined.ArrowUpward, null) }
                    )
                    DropdownMenuItem(
                        { Text("Bajar") }, { pick(onMoveDown) }, enabled = canMoveDown, leadingIcon = { Icon(Icons.Outlined.ArrowDownward, null) }
                    )
                    LaboratoryActs.indices.filter { it != event.actIndex }.forEach { act ->
                        DropdownMenuItem(
                            { Text("Llevar a ${LaboratoryActs.shortName(act)}") }, { pick { onMoveToAct(act) } },
                            leadingIcon = { Icon(Icons.Outlined.DriveFileMove, null) }
                        )
                    }
                    DropdownMenuItem({ Text("Eliminar") }, { pick(onDelete) }, leadingIcon = { Icon(Icons.Outlined.Delete, null) })
                }
            }
        }
    }
}

/** Se guarda mientras se escribe, como el resto de la aplicación. */
@Composable
private fun LaboratoryEventEditor(
    event: LaboratoryEvent, onTitle: (String) -> Unit, onContent: (String) -> Unit, onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    Scaffold(topBar = { VaultTopBar(LaboratoryActs.shortName(event.actIndex), onBack) }) { padding ->
        Column(
            Modifier.fillMaxSize().editorWindowInsets(padding).verticalScroll(rememberScrollState()).padding(horizontal = AppDimens.spaceLg),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(Modifier.readable().fillMaxWidth().padding(bottom = AppDimens.spaceXl)) {
                PageField(event.title, onTitle, "Qué ocurre", Modifier.fillMaxWidth(), keyboardOptions = Sentences)
                if (event.help.isNotBlank()) Text(
                    event.help, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp)
                )
                PageField(
                    event.content, onContent, "Cuéntalo aquí", Modifier.fillMaxWidth().padding(top = AppDimens.spaceLg),
                    style = StoryType.body, minLines = 12, keyboardOptions = Sentences
                )
            }
        }
    }
}
