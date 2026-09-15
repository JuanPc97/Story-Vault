package com.shadow.storyvault.ui.tools

import android.app.Application
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.shadow.storyvault.domain.IdeaMixer
import com.shadow.storyvault.domain.IdeaTags
import com.shadow.storyvault.domain.MixerCombo
import com.shadow.storyvault.domain.MixerMode
import com.shadow.storyvault.ui.components.EmptyState
import com.shadow.storyvault.ui.components.SectionLabel
import com.shadow.storyvault.ui.components.SelectableChip
import com.shadow.storyvault.ui.theme.AppDimens
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MixerUiState(
    val mode: MixerMode = MixerMode.MANUAL,
    val selectedIds: Set<String> = emptySet(),
    val randomCount: Int = IdeaMixer.DEFAULT_COUNT,
    val preferredCategories: Set<IdeaCategory> = emptySet(),
    val result: MixerCombo? = null
)

class IdeaMixerViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = (application as StoryVaultApplication).container.ideaRepository
    private val ui = MutableStateFlow(MixerUiState())

    val ideas = repo.observeIdeas()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val state = combine(ideas, ui) { list, current -> current to list }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MixerUiState() to emptyList())

    fun setMode(mode: MixerMode) {
        ui.update { it.copy(mode = mode) }
    }

    fun toggleIdea(id: String) {
        ui.update { current ->
            val next = if (id in current.selectedIds) current.selectedIds - id else current.selectedIds + id
            current.copy(selectedIds = next)
        }
    }

    fun setCount(count: Int) {
        ui.update { it.copy(randomCount = count) }
    }

    fun toggleCategory(category: IdeaCategory) {
        ui.update { current ->
            val next = if (category in current.preferredCategories) {
                current.preferredCategories - category
            } else {
                current.preferredCategories + category
            }
            current.copy(preferredCategories = next)
        }
    }

    fun mix() {
        val list = ideas.value
        val current = ui.value
        val picked = when (current.mode) {
            MixerMode.MANUAL -> IdeaMixer.pickManual(list, current.selectedIds)
            MixerMode.RANDOM -> IdeaMixer.pickRandom(
                ideas = list,
                count = current.randomCount,
                preferredCategories = current.preferredCategories
            )
        }
        if (picked.size < IdeaMixer.MIN_COUNT) return
        ui.update { it.copy(result = MixerCombo(picked)) }
    }

    fun another() {
        val list = ideas.value
        val current = ui.value
        val previous = current.result?.ids
        val picked = when (current.mode) {
            MixerMode.MANUAL -> IdeaMixer.pickManual(list, current.selectedIds)
            MixerMode.RANDOM -> IdeaMixer.pickRandom(
                ideas = list,
                count = current.randomCount,
                preferredCategories = current.preferredCategories,
                previousIds = previous
            )
        }
        if (picked.size < IdeaMixer.MIN_COUNT) return
        ui.update { it.copy(result = MixerCombo(picked)) }
    }

    fun discard() {
        ui.update { it.copy(result = null) }
    }

    fun saveAsIdea(onDone: (String) -> Unit) {
        val combo = ui.value.result ?: return
        viewModelScope.launch {
            val id = repo.createPreparedIdea(IdeaMixer.toSeed(combo.ideas))
            onDone(id)
        }
    }

    companion object {
        fun factory(application: Application): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return IdeaMixerViewModel(application) as T
                }
            }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun IdeaMixerScreen(
    viewModel: IdeaMixerViewModel,
    onBack: () -> Unit,
    onCreateIdea: () -> Unit,
    onSavedIdea: (String) -> Unit
) {
    val snapshot by viewModel.state.collectAsStateWithLifecycle()
    val ui = snapshot.first
    val ideas = snapshot.second
    val result = ui.result

    BackHandler(enabled = result != null) { viewModel.discard() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Mezclador") },
                navigationIcon = {
                    IconButton(onClick = {
                        if (result != null) viewModel.discard() else onBack()
                    }) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Volver")
                    }
                }
            )
        }
    ) { padding ->
        when {
            ideas.isEmpty() -> EmptyState(
                title = "Todavía no tienes Ideas",
                body = "Crea una en la biblioteca para poder combinarla aquí.",
                actionLabel = "Crear Idea",
                onAction = onCreateIdea,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            )
            result != null -> MixerResultPane(
                combo = result,
                padding = padding,
                onAnother = viewModel::another,
                onDiscard = viewModel::discard,
                onSave = { viewModel.saveAsIdea(onSavedIdea) }
            )
            else -> MixerSetupPane(
                ui = ui,
                ideas = ideas,
                padding = padding,
                onMode = viewModel::setMode,
                onToggleIdea = viewModel::toggleIdea,
                onCount = viewModel::setCount,
                onToggleCategory = viewModel::toggleCategory,
                onMix = viewModel::mix
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MixerSetupPane(
    ui: MixerUiState,
    ideas: List<Idea>,
    padding: PaddingValues,
    onMode: (MixerMode) -> Unit,
    onToggleIdea: (String) -> Unit,
    onCount: (Int) -> Unit,
    onToggleCategory: (IdeaCategory) -> Unit,
    onMix: () -> Unit
) {
    val canMix = when (ui.mode) {
        MixerMode.MANUAL -> IdeaMixer.canMixManual(ui.selectedIds)
        MixerMode.RANDOM -> IdeaMixer.canMixRandom(ideas, ui.preferredCategories)
    }
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding),
        contentPadding = PaddingValues(
            start = AppDimens.spaceMd,
            end = AppDimens.spaceMd,
            bottom = AppDimens.spaceXl
        ),
        verticalArrangement = Arrangement.spacedBy(AppDimens.spaceSm)
    ) {
        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(AppDimens.spaceXs)) {
                SelectableChip(
                    selected = ui.mode == MixerMode.MANUAL,
                    onClick = { onMode(MixerMode.MANUAL) },
                    label = "Manual"
                )
                SelectableChip(
                    selected = ui.mode == MixerMode.RANDOM,
                    onClick = { onMode(MixerMode.RANDOM) },
                    label = "Aleatorio"
                )
            }
        }
        if (ui.mode == MixerMode.RANDOM) {
            item {
                SectionLabel("Cuántas")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(AppDimens.spaceXs)) {
                    IdeaMixer.COUNT_OPTIONS.forEach { count ->
                        SelectableChip(
                            selected = ui.randomCount == count,
                            onClick = { onCount(count) },
                            label = count.toString()
                        )
                    }
                }
            }
            item {
                SectionLabel("Categorías")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(AppDimens.spaceXs),
                    verticalArrangement = Arrangement.spacedBy(AppDimens.spaceXs)
                ) {
                    IdeaCategory.entries.forEach { category ->
                        SelectableChip(
                            selected = category in ui.preferredCategories,
                            onClick = { onToggleCategory(category) },
                            label = "${category.emoji} ${category.label}"
                        )
                    }
                }
            }
        }
        if (ui.mode == MixerMode.MANUAL) {
            items(ideas, key = { it.id }) { idea ->
                MixerIdeaRow(
                    idea = idea,
                    selected = idea.id in ui.selectedIds,
                    onToggle = { onToggleIdea(idea.id) }
                )
            }
        }
        item {
            Spacer(Modifier.height(AppDimens.spaceSm))
            Button(
                onClick = onMix,
                enabled = canMix,
                modifier = Modifier.fillMaxWidth()
            ) { Text("Mezclar") }
        }
    }
}

@Composable
private fun MixerIdeaRow(
    idea: Idea,
    selected: Boolean,
    onToggle: () -> Unit
) {
    Card(
        onClick = onToggle,
        colors = CardDefaults.cardColors(
            containerColor = if (selected) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(AppDimens.spaceMd)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    IdeaMixer.displayTitle(idea),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (idea.favorite) {
                    Icon(
                        Icons.Outlined.Star,
                        contentDescription = "Favorita",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Text(
                "${idea.category.emoji} ${idea.category.label}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (idea.tags.isNotEmpty()) {
                Text(
                    idea.tags.take(4).joinToString(" ") { IdeaTags.display(it) },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = AppDimens.spaceXs)
                )
            }
        }
    }
}

@Composable
private fun MixerResultPane(
    combo: MixerCombo,
    padding: PaddingValues,
    onAnother: () -> Unit,
    onDiscard: () -> Unit,
    onSave: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding),
        contentPadding = PaddingValues(
            start = AppDimens.spaceMd,
            end = AppDimens.spaceMd,
            bottom = AppDimens.spaceXl
        ),
        verticalArrangement = Arrangement.spacedBy(AppDimens.spaceSm)
    ) {
        items(combo.ideas, key = { it.id }) { idea ->
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(Modifier.padding(AppDimens.spaceMd)) {
                    Text(IdeaMixer.displayTitle(idea), style = MaterialTheme.typography.titleMedium)
                    Text(
                        "${idea.category.emoji} ${idea.category.label}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val body = IdeaMixer.relevantBody(idea)
                    if (body.isNotEmpty()) {
                        Text(
                            body,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(top = AppDimens.spaceXs)
                        )
                    }
                }
            }
        }
        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(Modifier.padding(AppDimens.spaceMd)) {
                    Text("Combinación", style = MaterialTheme.typography.titleMedium)
                    IdeaMixer.combinationLines(combo.ideas).forEach { line ->
                        Text(
                            line,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.padding(top = AppDimens.spaceXs)
                        )
                    }
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(AppDimens.spaceXs)) {
                Button(onClick = onSave, modifier = Modifier.fillMaxWidth()) {
                    Text("💾  Guardar como Idea")
                }
                OutlinedButton(onClick = onAnother, modifier = Modifier.fillMaxWidth()) {
                    Text("🔄  Otra combinación")
                }
                OutlinedButton(onClick = onDiscard, modifier = Modifier.fillMaxWidth()) {
                    Text("🗑️  Descartar")
                }
            }
        }
    }
}
