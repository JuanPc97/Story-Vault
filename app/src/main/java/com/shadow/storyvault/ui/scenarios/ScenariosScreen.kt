package com.shadow.storyvault.ui.scenarios

import android.app.Application
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.HideImage
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.shadow.storyvault.StoryVaultApplication
import com.shadow.storyvault.data.model.Character
import com.shadow.storyvault.data.model.Event
import com.shadow.storyvault.data.model.Scenario
import com.shadow.storyvault.ui.components.AvatarStack
import com.shadow.storyvault.ui.components.ConfirmDialog
import com.shadow.storyvault.ui.components.CreateButton
import com.shadow.storyvault.ui.components.EmptyState
import com.shadow.storyvault.ui.components.EventBadge
import com.shadow.storyvault.ui.components.PageField
import com.shadow.storyvault.ui.components.PersonAvatar
import com.shadow.storyvault.ui.components.SectionHeader
import com.shadow.storyvault.ui.components.StoredImage
import com.shadow.storyvault.ui.components.VaultCard
import com.shadow.storyvault.ui.components.VaultField
import com.shadow.storyvault.ui.components.VaultRow
import com.shadow.storyvault.ui.components.VaultTopBar
import com.shadow.storyvault.ui.components.editorWindowInsets
import com.shadow.storyvault.ui.components.keepVisibleOnFocus
import com.shadow.storyvault.ui.components.plural
import com.shadow.storyvault.ui.components.readable
import com.shadow.storyvault.ui.components.rememberDraft
import com.shadow.storyvault.ui.theme.AppDimens
import com.shadow.storyvault.ui.theme.Dyes
import com.shadow.storyvault.ui.theme.LocalDarkTheme
import com.shadow.storyvault.ui.theme.StoryType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ScenariosScreen(
    scenarios: List<Scenario>,
    characters: List<Character>,
    events: List<Event>,
    onOpen: (String) -> Unit,
    onCreate: () -> Unit,
    gridState: LazyGridState = rememberLazyGridState()
) {
    if (scenarios.isEmpty()) {
        EmptyState(
            title = "¿Dónde ocurre?",
            body = "Una casa, un andén, un planeta. Cada lugar reúne lo que pasa en él y quién lo pisa.",
            actionLabel = "Crear lugar", onAction = onCreate, modifier = Modifier.fillMaxSize()
        )
        return
    }
    val byPlace = remember(events) { events.groupBy { it.scenarioId } }
    val people = remember(characters) { characters.associateBy { it.id } }
    Box(Modifier.fillMaxSize()) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(300.dp), state = gridState,
            contentPadding = PaddingValues(start = AppDimens.spaceMd, end = AppDimens.spaceMd, top = 4.dp, bottom = 96.dp),
            horizontalArrangement = Arrangement.spacedBy(AppDimens.spaceSm),
            verticalArrangement = Arrangement.spacedBy(AppDimens.spaceSm)
        ) {
            items(scenarios, key = { it.id }) { place ->
                val here = byPlace[place.id].orEmpty()
                VaultCard(Modifier.fillMaxWidth().animateItem(), onClick = { onOpen(place.id) }) {
                    PlaceImage(place, Modifier.fillMaxWidth().height(if (place.imagePath != null) 132.dp else 56.dp))
                    Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                place.name.ifBlank { "Sin nombre" }, style = StoryType.title, maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (place.description.isNotBlank()) Text(
                                place.description, style = StoryType.excerpt, maxLines = 2, overflow = TextOverflow.Ellipsis,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                if (here.isEmpty()) "Sin acontecimientos" else plural(here.size, "acontecimiento", "acontecimientos"),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                        AvatarStack(
                            here.flatMap { it.characterIds }.distinct().mapNotNull(people::get),
                            Modifier.padding(start = 10.dp), size = 28.dp, max = 3
                        )
                    }
                }
            }
        }
        CreateButton("Lugar", onCreate, Modifier.align(Alignment.BottomEnd).padding(AppDimens.spaceMd))
    }
}

@Composable
private fun PlaceImage(place: Scenario, modifier: Modifier) {
    if (place.imagePath != null) {
        StoredImage(place.imagePath, "Imagen de ${place.name}", modifier, placeholder = Icons.Outlined.Place, corner = 0.dp)
        return
    }
    val dark = LocalDarkTheme.current
    val dye = remember(place.id) { Dyes.of(place.id) }
    Box(modifier.background(dye.wash(dark)), contentAlignment = Alignment.Center) {
        Icon(Icons.Outlined.Place, null, tint = dye.onWash(dark))
    }
}

class ScenarioEditorViewModel(
    application: Application,
    private val scenarioId: String
) : AndroidViewModel(application) {
    private val container = (application as StoryVaultApplication).container
    private val repo = container.repository

    val scenario = repo.observeScenario(scenarioId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun save(scenario: Scenario) = container.saves.submit { repo.saveScenarioContent(scenario) }

    fun setImage(uri: Uri?) {
        viewModelScope.launch {
            val previous = repo.observeScenario(scenarioId).first()?.imagePath
            val path = uri?.let { withContext(Dispatchers.IO) { container.imageStore.copyFromUri(it) } ?: return@launch }
            repo.setScenarioImage(scenarioId, path)
            container.imageStore.delete(previous)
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

@Composable
fun ScenarioEditorScreen(
    viewModel: ScenarioEditorViewModel,
    events: List<Event>,
    characters: List<Character>,
    onBack: () -> Unit,
    onDelete: () -> Unit,
    onOpenEvent: (String) -> Unit,
    onOpenCharacter: (String) -> Unit,
    onCommitEdit: (Scenario, Scenario) -> Unit = { _, _ -> }
) {
    val stored by viewModel.scenario.collectAsStateWithLifecycle()
    val draft = rememberDraft(stored, viewModel::save, onCommitEdit) { mine, saved ->
        mine.copy(imagePath = saved.imagePath, updatedAt = saved.updatedAt)
    }
    var menu by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { if (it != null) viewModel.setImage(it) }
    val pick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
    val current = draft.value
    Scaffold(
        topBar = {
            VaultTopBar("Lugar", onBack) {
                Box {
                    IconButton(onClick = { menu = true }) { Icon(Icons.Outlined.MoreVert, "Más") }
                    DropdownMenu(menu, { menu = false }) {
                        DropdownMenuItem(
                            { Text(if (current?.imagePath == null) "Poner imagen" else "Cambiar imagen") },
                            { menu = false; pick() }, leadingIcon = { Icon(Icons.Outlined.Image, null) }
                        )
                        if (current?.imagePath != null) DropdownMenuItem(
                            { Text("Quitar imagen") }, { menu = false; viewModel.setImage(null) },
                            leadingIcon = { Icon(Icons.Outlined.HideImage, null) }
                        )
                        DropdownMenuItem(
                            { Text("Eliminar lugar") }, { menu = false; confirmDelete = true },
                            leadingIcon = { Icon(Icons.Outlined.Delete, null) }
                        )
                    }
                }
            }
        }
    ) { padding ->
        if (current == null) return@Scaffold
        val here = remember(events, current.id) { events.sortedWith(Event.NarrativeOrder).filter { it.scenarioId == current.id } }
        val visits = here.flatMap { it.characterIds.distinct() }.groupingBy { it }.eachCount()
        Column(
            Modifier.fillMaxSize().editorWindowInsets(padding).verticalScroll(rememberScrollState())
                .padding(horizontal = AppDimens.spaceMd),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(Modifier.readable().fillMaxWidth().padding(bottom = AppDimens.spaceXl), verticalArrangement = Arrangement.spacedBy(AppDimens.spaceMd)) {
                PlaceImage(
                    current,
                    Modifier.fillMaxWidth().aspectRatio(if (current.imagePath != null) 1.7f else 4.2f)
                        .clip(MaterialTheme.shapes.medium).clickable(onClickLabel = "Elegir imagen", onClick = pick)
                )
                PageField(
                    current.name, { draft.edit(current.copy(name = it)) }, "Nombre del lugar", Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(KeyboardCapitalization.Sentences)
                )
                VaultField(
                    current.description, { draft.edit(current.copy(description = it)) }, Modifier.keepVisibleOnFocus(),
                    label = "Cómo es", placeholder = "Lo que se ve, se oye y se huele al llegar", minLines = 4,
                    keyboardOptions = KeyboardOptions(KeyboardCapitalization.Sentences)
                )
                Column {
                    SectionHeader("Qué ocurre aquí", count = here.size.takeIf { it > 0 })
                    if (here.isEmpty()) Text(
                        "Nada todavía. Elige este lugar desde cualquier acontecimiento.",
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant
                    ) else VaultCard(Modifier.fillMaxWidth()) {
                        here.forEach { event ->
                            VaultRow(
                                event.title.ifBlank { "Sin título" }, subtitle = event.summary, authored = true,
                                leading = { EventBadge(event, size = 32.dp) }, onClick = { onOpenEvent(event.id) }
                            )
                        }
                    }
                }
                val visitors = characters.filter { it.id in visits }.sortedByDescending { visits[it.id] }
                if (visitors.isNotEmpty()) Column {
                    SectionHeader("Quién pasa por aquí")
                    VaultCard(Modifier.fillMaxWidth()) {
                        visitors.forEach { p ->
                            VaultRow(
                                p.name.ifBlank { "Sin nombre" }, authored = true,
                                subtitle = plural(visits.getValue(p.id), "vez", "veces"),
                                leading = { PersonAvatar(p.id, p.name, p.imagePath, size = 36.dp) },
                                onClick = { onOpenCharacter(p.id) }
                            )
                        }
                    }
                }
            }
        }
    }
    if (confirmDelete) ConfirmDialog(
        title = "¿Eliminar este lugar?",
        message = "Los acontecimientos no se borran: solo se quedan sin lugar. Esta acción no se puede deshacer.",
        onConfirm = { confirmDelete = false; draft.discard(); onDelete() },
        onDismiss = { confirmDelete = false }
    )
}
