package com.shadow.storyvault.ui.projects

import com.shadow.storyvault.ui.components.capped
import androidx.compose.ui.platform.LocalDensity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.CircularProgressIndicator
import com.shadow.storyvault.data.backup.ProjectBackup
import java.time.LocalDate
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Tune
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shadow.storyvault.data.prefs.ThemeMode
import com.shadow.storyvault.domain.ProjectStatus
import com.shadow.storyvault.domain.TextMatch
import com.shadow.storyvault.ui.components.ConfirmDialog
import com.shadow.storyvault.ui.components.CreateButton
import com.shadow.storyvault.ui.components.EmptyState
import com.shadow.storyvault.ui.components.SearchField
import com.shadow.storyvault.ui.components.SectionHeader
import com.shadow.storyvault.ui.components.SectionLabel
import com.shadow.storyvault.ui.components.Segmented
import com.shadow.storyvault.ui.components.StoryCover
import com.shadow.storyvault.ui.components.Tag
import com.shadow.storyvault.ui.components.ThreadProgress
import com.shadow.storyvault.ui.components.VaultCard
import com.shadow.storyvault.ui.components.VaultField
import com.shadow.storyvault.ui.components.VaultRow
import com.shadow.storyvault.ui.components.VaultSheet
import com.shadow.storyvault.ui.components.VaultTopBar
import com.shadow.storyvault.ui.components.plural
import com.shadow.storyvault.ui.components.relativeDate
import com.shadow.storyvault.ui.overview.RowIcon
import com.shadow.storyvault.ui.theme.AppDimens
import com.shadow.storyvault.ui.theme.StoryType

private const val SearchFrom = 9

/** La estantería: primero la historia que tienes entre manos y después las demás. */
@Composable
fun ProjectListScreen(viewModel: ProjectListViewModel, onOpenProject: (String) -> Unit) {
    val shelf by viewModel.shelf.collectAsStateWithLifecycle()
    val theme by viewModel.themeMode.collectAsStateWithLifecycle()
    val notice by viewModel.notice.collectAsStateWithLifecycle()
    val working by viewModel.working.collectAsStateWithLifecycle()
    // Qué se va a guardar mientras el sistema pregunta dónde: una historia, o todo.
    var exporting by rememberSaveable { mutableStateOf<String?>(null) }
    val saver = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(ProjectBackup.MIME)) { uri ->
        if (uri != null) viewModel.saveBackup(uri, exporting)
    }
    val loader = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { if (it != null) viewModel.restoreBackup(it) }
    val save = { id: String?, name: String? ->
        exporting = id
        saver.launch(ProjectBackup.fileName(name, LocalDate.now().toString()))
    }
    val restore = { loader.launch(arrayOf(ProjectBackup.MIME, "application/json", "application/octet-stream", "*/*")) }
    var creating by rememberSaveable { mutableStateOf(false) }
    var settings by rememberSaveable { mutableStateOf(false) }
    var editing by rememberSaveable { mutableStateOf<String?>(null) }
    var deleting by rememberSaveable { mutableStateOf<String?>(null) }
    var query by rememberSaveable { mutableStateOf("") }
    val open: (String) -> Unit = { viewModel.rememberProject(it); onOpenProject(it) }

    Scaffold(
        topBar = {
            VaultTopBar("StoryVault", null) {
                IconButton(onClick = { settings = true }) { Icon(Icons.Outlined.Tune, "Ajustes") }
            }
        },
        floatingActionButton = { if (shelf?.isEmpty == false) CreateButton("Nueva historia", { creating = true }) }
    ) { padding ->
        val current = shelf ?: return@Scaffold
        if (current.isEmpty) {
            Column(Modifier.fillMaxSize().padding(padding), horizontalAlignment = Alignment.CenterHorizontally) {
                EmptyState(
                    title = "Empieza una historia",
                    body = "Basta un título provisional. Después podrás urdir acontecimientos, personajes y lugares.",
                    actionLabel = "Nueva historia",
                    onAction = { creating = true },
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = { viewModel.seedDemo(onOpenProject) }) { Text("Explorar una historia de ejemplo") }
                TextButton(onClick = restore, modifier = Modifier.padding(bottom = 24.dp)) { Text("Recuperar una copia") }
            }
            return@Scaffold
        }
        val total = current.others.size + 1
        val found = remember(current, query) {
            if (query.isBlank()) current.others
            else (listOfNotNull(current.current) + current.others).filter { TextMatch.contains(it.project.name, query.trim()) }
        }
        LazyVerticalGrid(
            columns = GridCells.Adaptive(148.dp),
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = AppDimens.spaceMd, end = AppDimens.spaceMd, bottom = 104.dp),
            horizontalArrangement = Arrangement.spacedBy(AppDimens.spaceMd),
            verticalArrangement = Arrangement.spacedBy(AppDimens.spaceLg)
        ) {
            if (total >= SearchFrom) item(key = "buscar", span = { GridItemSpan(maxLineSpan) }) {
                SearchField(query, { query = it }, "Buscar historia")
            }
            if (query.isBlank()) current.current?.let { item ->
                item(key = item.project.id, span = { GridItemSpan(maxLineSpan) }) {
                    CurrentStory(
                        item, { open(item.project.id) }, { editing = item.project.id }, { save(item.project.id, item.project.name) }, { deleting = item.project.id }
                    )
                }
            }
            if (found.isNotEmpty()) item(key = "resto", span = { GridItemSpan(maxLineSpan) }) {
                SectionHeader(if (query.isBlank()) "Tus otras historias" else "Resultados", count = found.size)
            }
            items(found, key = { "s-" + it.project.id }) { item ->
                ShelfBook(
                    item, { open(item.project.id) }, { editing = item.project.id }, { save(item.project.id, item.project.name) }, { deleting = item.project.id },
                    Modifier.animateItem()
                )
            }
            if (found.isEmpty() && query.isNotBlank()) item(span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    "Ninguna historia se llama así.", style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    val all = shelf?.let { listOfNotNull(it.current) + it.others }.orEmpty().map { it.project }
    if (creating) NameDialog(
        title = "Nueva historia", initial = "", confirmLabel = "Crear",
        onConfirm = { creating = false; viewModel.createProject(it, onOpenProject) },
        onDismiss = { creating = false }
    )
    all.find { it.id == editing }?.let { project ->
        ProjectDetailsSheet(
            project,
            onSave = { name, synopsis, status -> viewModel.saveDetails(project.id, name, synopsis, status); editing = null },
            onCover = { viewModel.setCover(project, it) },
            onDismiss = { editing = null }
        )
    }
    all.find { it.id == deleting }?.let { project ->
        ConfirmDialog(
            title = "¿Eliminar «${project.name}»?",
            message = "Se borrarán la historia y todo su contenido: acontecimientos, personajes, lugares y notas. No se puede deshacer.",
            onConfirm = { viewModel.deleteProject(project.id); deleting = null },
            onDismiss = { deleting = null }
        )
    }
    if (settings) SettingsSheet(
        theme, viewModel::setTheme,
        onDemo = { settings = false; viewModel.seedDemo(onOpenProject) },
        onSave = { settings = false; save(null, null) },
        onRestore = { settings = false; restore() },
        onDismiss = { settings = false }
    )
    working?.let { label ->
        AlertDialog(
            onDismissRequest = {}, confirmButton = {},
            text = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(28.dp), strokeWidth = 3.dp)
                    Text(label, Modifier.padding(start = 16.dp))
                }
            }
        )
    }
    notice?.let { text ->
        AlertDialog(
            onDismissRequest = { viewModel.notice.value = null }, title = { Text("Copia de seguridad") }, text = { Text(text) },
            confirmButton = { TextButton(onClick = { viewModel.notice.value = null }) { Text("Entendido") } }
        )
    }
}

@Composable
private fun CurrentStory(item: ShelfItem, onOpen: () -> Unit, onEdit: () -> Unit, onSave: () -> Unit, onDelete: () -> Unit) {
    val (project, summary) = item
    val soft = MaterialTheme.colorScheme.onSurfaceVariant
    VaultCard(Modifier.fillMaxWidth().widthIn(max = 720.dp).padding(top = 4.dp), onClick = onOpen) {
        Row(Modifier.padding(14.dp)) {
            StoryCover(
                project.id, project.name, project.imagePath,
                Modifier.width(if (LocalDensity.current.fontScale > 1.3f) 84.dp else 128.dp).aspectRatio(0.7f), showTitle = false
            )
            Column(Modifier.weight(1f).padding(start = AppDimens.spaceMd)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Continuar", style = MaterialTheme.typography.labelLarge.capped(), maxLines = 1,
                        color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f)
                    )
                    StoryMenu(project.name, onEdit, onSave, onDelete)
                }
                Text(project.name, style = StoryType.headline, maxLines = 4, overflow = TextOverflow.Ellipsis)
                Text(
                    summary.lastEvent?.let { "Lo último: $it" } ?: "Aún sin acontecimientos",
                    style = MaterialTheme.typography.bodyMedium, color = soft,
                    maxLines = 3, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 6.dp)
                )
                if (summary.events > 0) {
                    ThreadProgress(
                        summary.written / summary.events.toFloat(),
                        Modifier.fillMaxWidth().padding(top = 16.dp).height(7.dp),
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        "${summary.written} de ${summary.events} con texto",
                        style = MaterialTheme.typography.labelMedium, color = soft, modifier = Modifier.padding(top = 6.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ShelfBook(
    item: ShelfItem,
    onOpen: () -> Unit,
    onEdit: () -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier
) {
    val (project, summary) = item
    var menu by remember { mutableStateOf(false) }
    // Se toca el libro entero, portada y título, y así también tiene nombre para el lector de pantalla.
    Column(
        modifier.clip(MaterialTheme.shapes.small)
            .combinedClickable(onLongClick = { menu = true }, onLongClickLabel = "Opciones", onClickLabel = "Abrir", onClick = onOpen)
    ) {
        StoryCover(
            project.id, project.name, project.imagePath,
            Modifier.fillMaxWidth().aspectRatio(0.72f)
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(top = 8.dp)) {
                Text(
                    project.name, style = StoryType.subtitle, maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                Text(
                    listOf(
                        if (summary.events == 0) "Vacía" else plural(summary.events, "acontecimiento", "acontecimientos"),
                        relativeDate(project.updatedAt)
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
            }
            StoryMenu(project.name, onEdit, onSave, onDelete, menu) { menu = it }
        }
        if (project.status != ProjectStatus.ACTIVE) Tag(project.status.label, Modifier.padding(top = 4.dp))
    }
}

@Composable
private fun StoryMenu(
    name: String,
    onEdit: () -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
    forced: Boolean = false,
    onForced: (Boolean) -> Unit = {}
) {
    var own by remember { mutableStateOf(false) }
    val close = { own = false; onForced(false) }
    Box {
        IconButton(onClick = { own = true }) { Icon(Icons.Outlined.MoreVert, "Opciones de $name") }
        DropdownMenu(own || forced, close) {
            DropdownMenuItem(
                { Text("Portada y datos") }, { close(); onEdit() }, leadingIcon = { Icon(Icons.Outlined.Edit, null) }
            )
            DropdownMenuItem(
                { Text("Guardar una copia") }, { close(); onSave() }, leadingIcon = { Icon(Icons.Outlined.Save, null) }
            )
            DropdownMenuItem(
                { Text("Eliminar") }, { close(); onDelete() }, leadingIcon = { Icon(Icons.Outlined.Delete, null) }
            )
        }
    }
}

@Composable
private fun SettingsSheet(
    theme: ThemeMode, onTheme: (ThemeMode) -> Unit, onDemo: () -> Unit, onSave: () -> Unit, onRestore: () -> Unit, onDismiss: () -> Unit
) {
    VaultSheet("Ajustes", onDismiss) {
        Column {
            SectionLabel("Aspecto")
            Segmented(ThemeMode.entries.map { it to it.label }, theme, onTheme)
        }
        Column {
            SectionLabel("Copia de seguridad")
            VaultCard(Modifier.fillMaxWidth()) {
                VaultRow(
                    "Guardar una copia de todo", subtitle = "Historias, imágenes y Biblioteca en un solo archivo",
                    leading = { RowIcon(Icons.Outlined.Save) }, onClick = onSave
                )
                VaultRow(
                    "Recuperar una copia", subtitle = "Se añade a lo que ya tienes. Nunca sustituye nada.",
                    leading = { RowIcon(Icons.Outlined.Restore) }, onClick = onRestore
                )
            }
        }
        VaultCard(Modifier.fillMaxWidth()) {
            VaultRow(
                "Añadir la historia de ejemplo", subtitle = "Una historia aparte para curiosear. No toca las tuyas.",
                leading = { RowIcon(Icons.Outlined.AutoStories) }, onClick = onDemo
            )
        }
        Text(
            "Sin cuentas y sin conexión. StoryVault no envía tus historias a ningún sitio; si tienes activada la copia de seguridad de Android, el sistema puede incluirlas en ella.", style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun NameDialog(
    title: String,
    initial: String,
    confirmLabel: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var value by rememberSaveable { mutableStateOf(initial) }
    val submit = { onConfirm(value.trim()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            VaultField(
                value, { value = it }, Modifier.semantics { contentDescription = "Nombre" },
                placeholder = "Nombre", singleLine = true,
                keyboardOptions = KeyboardOptions(KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { submit() })
            )
        },
        confirmButton = { TextButton(onClick = submit) { Text(confirmLabel) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}
