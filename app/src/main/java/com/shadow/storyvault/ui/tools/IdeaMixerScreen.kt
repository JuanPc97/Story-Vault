package com.shadow.storyvault.ui.tools

import com.shadow.storyvault.ui.library.icon
import com.shadow.storyvault.ui.library.title
import com.shadow.storyvault.ui.library.IdeaGlyph
import com.shadow.storyvault.ui.components.Segmented
import com.shadow.storyvault.ui.components.VaultCard
import com.shadow.storyvault.ui.components.VaultRow
import com.shadow.storyvault.ui.components.VaultTopBar
import com.shadow.storyvault.ui.theme.StoryType
import com.shadow.storyvault.ui.components.readable
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Add
import androidx.compose.foundation.layout.size
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import android.app.Application
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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

@Composable
fun IdeaMixerScreen(
    viewModel: IdeaMixerViewModel,
    onBack: () -> Unit,
    onCreateIdea: () -> Unit,
    onSavedIdea: (String) -> Unit
) {
    val snapshot by viewModel.state.collectAsStateWithLifecycle()
    val (ui, ideas) = snapshot
    val result = ui.result
    BackHandler(enabled = result != null) { viewModel.discard() }
    val canMix = when (ui.mode) {
        MixerMode.MANUAL -> IdeaMixer.canMixManual(ui.selectedIds)
        MixerMode.RANDOM -> IdeaMixer.canMixRandom(ideas, ui.preferredCategories)
    }
    Scaffold(
        topBar = { VaultTopBar("Mezclador de ideas", { if (result != null) viewModel.discard() else onBack() }) },
        bottomBar = {
            // La acción siempre a mano, aunque la lista de ideas sea larga.
            if (ideas.isNotEmpty()) Row(
                Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = AppDimens.spaceMd, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)
            ) {
                if (result == null) Button(onClick = viewModel::mix, enabled = canMix, modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth()) {
                    Text(if (ui.mode == MixerMode.MANUAL && !canMix) "Elige al menos ${IdeaMixer.MIN_COUNT}" else "Mezclar")
                } else {
                    if (ui.mode == MixerMode.RANDOM) OutlinedButton(onClick = viewModel::another) {
                        Icon(Icons.Outlined.Shuffle, null, Modifier.size(18.dp)); Text("Otra mezcla", Modifier.padding(start = 8.dp))
                    }
                    Button(onClick = { viewModel.saveAsIdea(onSavedIdea) }) { Text("Guardar como idea") }
                }
            }
        }
    ) { padding ->
        when {
            ideas.isEmpty() -> EmptyState(
                title = "Faltan ingredientes", body = "El Mezclador junta ideas de tu Biblioteca. Guarda un par y vuelve.",
                actionLabel = "Guardar una idea", onAction = onCreateIdea, modifier = Modifier.fillMaxSize().padding(padding)
            )
            result != null -> MixerResult(result, padding)
            else -> MixerSetup(ui, ideas, padding, viewModel)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MixerSetup(ui: MixerUiState, ideas: List<Idea>, padding: PaddingValues, viewModel: IdeaMixerViewModel) {
    LazyColumn(
        Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(horizontal = AppDimens.spaceMd, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(AppDimens.spaceSm), horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Segmented(
                listOf(MixerMode.MANUAL to "Las elijo yo", MixerMode.RANDOM to "Al azar"), ui.mode, viewModel::setMode, Modifier.readable()
            )
        }
        if (ui.mode == MixerMode.RANDOM) item {
            Column(Modifier.readable().fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(AppDimens.spaceSm)) {
                Column {
                    SectionLabel("Cuántas")
                    Segmented(IdeaMixer.COUNT_OPTIONS.map { it to it.toString() }, ui.randomCount, viewModel::setCount)
                }
                Column {
                    SectionLabel("Solo de estas categorías, o de todas")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ideas.map { it.category }.distinct().sorted().forEach { category ->
                            SelectableChip(
                                category in ui.preferredCategories, { viewModel.toggleCategory(category) }, category.title,
                                leadingIcon = category.icon
                            )
                        }
                    }
                }
            }
        } else items(ideas, key = { it.id }) { idea ->
            val on = idea.id in ui.selectedIds
            val colors = MaterialTheme.colorScheme
            VaultCard(
                Modifier.readable().fillMaxWidth().semantics { selected = on }, onClick = { viewModel.toggleIdea(idea.id) },
                color = if (on) colors.primaryContainer else colors.surface, border = if (on) colors.primary else colors.outlineVariant
            ) {
                VaultRow(
                    IdeaMixer.displayTitle(idea), subtitle = idea.description.ifBlank { idea.category.title }, authored = true,
                    leading = { IdeaGlyph(idea.category) },
                    trailing = if (on) ({ Icon(Icons.Outlined.Check, "Elegida", tint = colors.primary) }) else null
                )
            }
        }
    }
}

@Composable
private fun MixerResult(combo: MixerCombo, padding: PaddingValues) {
    LazyColumn(
        Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(AppDimens.spaceMd),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Text(
                "¿Y si fueran la misma historia?", style = StoryType.headline,
                modifier = Modifier.readable().fillMaxWidth().padding(bottom = AppDimens.spaceMd)
            )
        }
        itemsIndexed(combo.ideas, key = { _, it -> it.id }) { i, idea ->
            Column(Modifier.readable().fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                if (i > 0) Icon(
                    Icons.Outlined.Add, "y", Modifier.padding(vertical = 8.dp).size(22.dp), tint = MaterialTheme.colorScheme.primary
                )
                VaultCard(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(14.dp)) {
                        IdeaGlyph(idea.category)
                        Column(Modifier.padding(start = 12.dp)) {
                            Text(IdeaMixer.displayTitle(idea), style = StoryType.title)
                            IdeaMixer.relevantBody(idea).ifBlank { null }?.let {
                                Text(it, style = StoryType.excerpt, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}
