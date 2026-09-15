package com.shadow.storyvault.ui.characters.builder

import android.app.Application
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.shadow.storyvault.StoryVaultApplication
import com.shadow.storyvault.data.repository.VaultRepository
import com.shadow.storyvault.domain.characters.CharacterBuilder
import com.shadow.storyvault.domain.characters.CharacterBuilderDraft
import com.shadow.storyvault.domain.characters.CharacterBuilderIds
import com.shadow.storyvault.domain.characters.CharacterBuilderPick
import com.shadow.storyvault.domain.characters.CharacterBuilderStep
import com.shadow.storyvault.domain.characters.CharacterBuilderSurprise
import com.shadow.storyvault.domain.characters.CharacterCreateGate
import com.shadow.storyvault.domain.guide.GuideChoice
import com.shadow.storyvault.domain.guide.GuideIds
import com.shadow.storyvault.domain.narrative.NarrativeBank
import com.shadow.storyvault.ui.components.ConfirmDialog
import com.shadow.storyvault.ui.components.SectionLabel
import com.shadow.storyvault.ui.components.SelectableChip
import com.shadow.storyvault.ui.components.editorWindowInsets
import com.shadow.storyvault.ui.theme.AppDimens
import com.shadow.storyvault.ui.tools.guide.GuideChoiceCard
import com.shadow.storyvault.ui.tools.guide.GuideCustomField
import com.shadow.storyvault.ui.tools.guide.GuideSearchField
import com.shadow.storyvault.ui.tools.guide.GuideTextField
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class CharacterBuilderViewModel(
    application: Application,
    private val projectId: String
) : AndroidViewModel(application) {
    private val repo = (application as StoryVaultApplication).container.repository
    private val ui = MutableStateFlow(CharacterBuilder.start())
    val state = ui.asStateFlow()

    private val _creating = MutableStateFlow(false)
    val creating = _creating.asStateFlow()

    @Volatile
    private var createLock = false

    fun setName(value: String) = ui.update { CharacterBuilder.setName(it, value) }
    fun goNext() = ui.update { CharacterBuilder.goNext(it) }
    fun goBack() = ui.update { CharacterBuilder.goBack(it) }
    fun skip() = ui.update { CharacterBuilder.skip(it) }
    fun continueEditing() = ui.update { CharacterBuilder.continueEditing(it) }

    fun toggleFunction(id: String) = ui.update { CharacterBuilder.toggleFunction(it, id) }
    fun setCustomFunction(text: String) = ui.update { CharacterBuilder.setCustomFunction(it, text) }
    fun selectArchetype(id: String) = ui.update { CharacterBuilder.selectArchetype(it, id) }
    fun setCustomArchetype(text: String) = ui.update { CharacterBuilder.setCustomArchetype(it, text) }
    fun setCustomArchetypeDescription(text: String) =
        ui.update { CharacterBuilder.setCustomArchetypeDescription(it, text) }
    fun selectGoal(id: String) = ui.update { CharacterBuilder.selectGoal(it, id) }
    fun setCustomGoal(text: String) = ui.update { CharacterBuilder.setCustomGoal(it, text) }
    fun selectMotivation(id: String) = ui.update { CharacterBuilder.selectMotivation(it, id) }
    fun setCustomMotivation(text: String) = ui.update { CharacterBuilder.setCustomMotivation(it, text) }
    fun togglePersonality(id: String) = ui.update { CharacterBuilder.togglePersonality(it, id) }
    fun setCustomPersonality(text: String) = ui.update { CharacterBuilder.setCustomPersonality(it, text) }
    fun selectWeakness(id: String) = ui.update { CharacterBuilder.selectWeakness(it, id) }
    fun setCustomWeakness(text: String) = ui.update { CharacterBuilder.setCustomWeakness(it, text) }
    fun selectInner(id: String) = ui.update { CharacterBuilder.selectInner(it, id) }
    fun setCustomInner(text: String) = ui.update { CharacterBuilder.setCustomInner(it, text) }
    fun selectArc(id: String) = ui.update { CharacterBuilder.selectArc(it, id) }
    fun setCustomArc(text: String) = ui.update { CharacterBuilder.setCustomArc(it, text) }

    fun rollSurprise() = ui.update { CharacterBuilder.previewSurprise(it, CharacterBuilder.rollSurprise()) }
    fun dismissSurprise() = ui.update { CharacterBuilder.dismissSurprise(it) }
    fun applySurprise() = ui.update { CharacterBuilder.applySurprise(it) }

    fun create(onCreated: (String) -> Unit) {
        val draft = ui.value
        if (!CharacterCreateGate.accept(createLock || _creating.value)) return
        createLock = true
        _creating.value = true
        viewModelScope.launch {
            try {
                val id = VaultRepository.newId()
                repo.upsertCharacter(CharacterBuilder.toCharacter(draft, projectId, id))
                onCreated(id)
            } finally {
                createLock = false
                _creating.value = false
            }
        }
    }

    companion object {
        fun factory(application: Application, projectId: String): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return CharacterBuilderViewModel(application, projectId) as T
                }
            }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CharacterBuilderScreen(
    viewModel: CharacterBuilderViewModel,
    onBack: () -> Unit,
    onCreated: (String) -> Unit
) {
    val draft by viewModel.state.collectAsStateWithLifecycle()
    val creating by viewModel.creating.collectAsStateWithLifecycle()
    var confirmLeave by rememberSaveable { mutableStateOf(false) }

    fun requestLeave() {
        if (draft.hasDecisions()) confirmLeave = true else onBack()
    }

    BackHandler {
        if (draft.showingResult || draft.step != CharacterBuilderStep.FUNCTION) {
            viewModel.goBack()
        } else {
            requestLeave()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        if (draft.showingResult) "Personaje listo"
                        else "Crear con ayuda"
                    )
                },
                navigationIcon = {
                    IconButton(onClick = {
                        if (draft.showingResult || draft.step != CharacterBuilderStep.FUNCTION) {
                            viewModel.goBack()
                        } else {
                            requestLeave()
                        }
                    }) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Volver") }
                },
                actions = {
                    if (!draft.showingResult) {
                        TextButton(onClick = viewModel::rollSurprise) {
                            Text("🎲")
                        }
                    }
                }
            )
        },
        bottomBar = {
            if (!draft.showingResult) {
                BuilderNavBar(
                    canGoBack = draft.step != CharacterBuilderStep.FUNCTION,
                    onBack = viewModel::goBack,
                    onSkip = viewModel::skip,
                    onContinue = viewModel::goNext
                )
            }
        }
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .editorWindowInsets(padding)
                .verticalScroll(rememberScrollState())
                .padding(AppDimens.spaceMd),
            verticalArrangement = Arrangement.spacedBy(AppDimens.spaceSm)
        ) {
            if (!draft.showingResult) {
                BuilderProgress(draft)
                LiveSummaryCard(draft)
                GuideTextField(
                    value = draft.name,
                    onValueChange = viewModel::setName,
                    label = "Nombre",
                    hint = "Puedes dejarlo y usar «Personaje sin nombre»"
                )
                Text(
                    "${draft.step.emoji}  ${draft.step.prompt}",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    "Nada es obligatorio. Elige solo lo que te inspire.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                when (draft.step) {
                    CharacterBuilderStep.FUNCTION -> FunctionStep(draft, viewModel)
                    CharacterBuilderStep.ARCHETYPE -> ArchetypeStep(draft, viewModel)
                    CharacterBuilderStep.GOAL -> GoalStep(draft, viewModel)
                    CharacterBuilderStep.MOTIVATION -> MotivationStep(draft, viewModel)
                    CharacterBuilderStep.PERSONALITY -> PersonalityStep(draft, viewModel)
                    CharacterBuilderStep.LIMITS -> LimitsStep(draft, viewModel)
                    CharacterBuilderStep.ARC -> ArcStep(draft, viewModel)
                }
            } else {
                ResultStage(
                    draft = draft,
                    creating = creating,
                    onCreate = { viewModel.create(onCreated) },
                    onEdit = viewModel::continueEditing
                )
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    draft.surprise?.let { surprise ->
        SurpriseDialog(
            surprise = surprise,
            onReroll = viewModel::rollSurprise,
            onUse = viewModel::applySurprise,
            onDismiss = viewModel::dismissSurprise
        )
    }
    if (confirmLeave) {
        ConfirmDialog(
            title = "¿Salir de la creación?",
            message = "Perderás las decisiones realizadas en este personaje.",
            confirmLabel = "Salir",
            onConfirm = {
                confirmLeave = false
                onBack()
            },
            onDismiss = { confirmLeave = false }
        )
    }
}

@Composable
private fun BuilderProgress(draft: CharacterBuilderDraft) {
    Column(verticalArrangement = Arrangement.spacedBy(AppDimens.spaceXxs)) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Paso ${draft.progressNumber} de ${draft.progressTotal}",
                style = MaterialTheme.typography.titleSmall
            )
            Text(
                "${draft.progressNumber} / ${draft.progressTotal}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        LinearProgressIndicator(
            progress = { draft.progressFraction },
            modifier = Modifier.fillMaxWidth()
        )
        Text(
            draft.step.label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun LiveSummaryCard(draft: CharacterBuilderDraft) {
    val snap = CharacterBuilder.snapshot(draft)
    val chips = listOfNotNull(
        snap.name.takeIf { it.isNotBlank() }?.let { "👤 $it" },
        snap.role.takeIf { it.isNotBlank() }?.let { "🎭 $it" },
        snap.archetype.takeIf { it.isNotBlank() }?.let { "🧭 $it" },
        snap.goal.takeIf { it.isNotBlank() }?.let { "🎯 $it" },
        snap.motivation.takeIf { it.isNotBlank() }?.let { "💗 $it" },
        snap.weakness.takeIf { it.isNotBlank() }?.let { "🪨 $it" },
        snap.traits.takeIf { it.isNotBlank() }?.let { "✨ $it" }
    )
    if (chips.size <= 1 && draft.name.isBlank()) return
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(Modifier.padding(horizontal = AppDimens.spaceSm, vertical = AppDimens.spaceXs)) {
            Text("Tu personaje", style = MaterialTheme.typography.titleSmall)
            Text(
                chips.joinToString("   "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2
            )
        }
    }
}

@Composable
private fun FunctionStep(draft: CharacterBuilderDraft, viewModel: CharacterBuilderViewModel) {
    BankBlock(
        bankId = GuideIds.BANK_FUNCTION,
        pick = draft.function,
        multi = true,
        searchHint = "Buscar función…",
        customTitle = "Otro",
        customHint = "Un papel que no está en la lista",
        suggestions = CharacterBuilder.suggestions(draft, GuideIds.BANK_FUNCTION),
        onSelect = viewModel::toggleFunction,
        onCustomText = viewModel::setCustomFunction
    )
}

@Composable
private fun ArchetypeStep(draft: CharacterBuilderDraft, viewModel: CharacterBuilderViewModel) {
    Text(
        "Un arquetipo sugiere tensión, no una clase narrativa.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    BankBlock(
        bankId = GuideIds.BANK_ARCHETYPE,
        pick = draft.archetype,
        multi = false,
        searchHint = "Buscar arquetipo…",
        customTitle = "Otro",
        customHint = "Nombre de tu arquetipo",
        customDescriptionHint = "Una nota breve, si quieres",
        showCustomDescription = true,
        suggestions = CharacterBuilder.suggestions(draft, GuideIds.BANK_ARCHETYPE),
        onSelect = viewModel::selectArchetype,
        onCustomText = viewModel::setCustomArchetype,
        onCustomDescription = viewModel::setCustomArchetypeDescription
    )
}

@Composable
private fun GoalStep(draft: CharacterBuilderDraft, viewModel: CharacterBuilderViewModel) {
    BankBlock(
        bankId = GuideIds.BANK_GOAL,
        pick = draft.goal,
        multi = false,
        searchHint = "Buscar objetivo…",
        customTitle = "Escribir mi propio objetivo",
        customHint = "Qué quiere conseguir",
        keepCustomWithBank = true,
        suggestions = CharacterBuilder.suggestions(draft, GuideIds.BANK_GOAL),
        onSelect = viewModel::selectGoal,
        onCustomText = viewModel::setCustomGoal
    )
}

@Composable
private fun MotivationStep(draft: CharacterBuilderDraft, viewModel: CharacterBuilderViewModel) {
    BankBlock(
        bankId = GuideIds.BANK_MOTIVATION,
        pick = draft.motivation,
        multi = false,
        searchHint = "Buscar motivación…",
        customTitle = "Escribir mi propia motivación",
        customHint = "Por qué le importa",
        keepCustomWithBank = true,
        suggestions = CharacterBuilder.suggestions(draft, GuideIds.BANK_MOTIVATION),
        onSelect = viewModel::selectMotivation,
        onCustomText = viewModel::setCustomMotivation
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PersonalityStep(draft: CharacterBuilderDraft, viewModel: CharacterBuilderViewModel) {
    val suggestions = CharacterBuilder.suggestions(draft, GuideIds.BANK_PERSONALITY)
    SuggestionRow(suggestions, draft.personality.ids, viewModel::togglePersonality)
    TraitBank(
        pick = draft.personality,
        onToggle = viewModel::togglePersonality,
        onCustom = viewModel::setCustomPersonality
    )
}

@Composable
private fun LimitsStep(draft: CharacterBuilderDraft, viewModel: CharacterBuilderViewModel) {
    Text("¿Qué lo limita?", style = MaterialTheme.typography.titleSmall)
    BankBlock(
        bankId = GuideIds.BANK_WEAKNESS,
        pick = draft.weakness,
        multi = false,
        searchHint = "Buscar debilidad…",
        customTitle = "Escribir mi propia debilidad",
        customHint = "Qué le complica la vida",
        keepCustomWithBank = true,
        suggestions = CharacterBuilder.suggestions(draft, GuideIds.BANK_WEAKNESS),
        onSelect = viewModel::selectWeakness,
        onCustomText = viewModel::setCustomWeakness
    )
    Spacer(Modifier.height(AppDimens.spaceSm))
    Text("¿Qué conflicto lleva dentro?", style = MaterialTheme.typography.titleSmall)
    BankBlock(
        bankId = GuideIds.BANK_INNER,
        pick = draft.innerConflict,
        multi = false,
        searchHint = "Buscar conflicto interno…",
        customTitle = "Escribir mi propio conflicto",
        customHint = "La tirantez que no se ve",
        keepCustomWithBank = true,
        suggestions = CharacterBuilder.suggestions(draft, GuideIds.BANK_INNER),
        onSelect = viewModel::selectInner,
        onCustomText = viewModel::setCustomInner
    )
}

@Composable
private fun ArcStep(draft: CharacterBuilderDraft, viewModel: CharacterBuilderViewModel) {
    GuideChoiceCard(
        choice = GuideChoice(
            id = CharacterBuilderIds.NO_ARC,
            icon = "⬜",
            title = "Sin arco definido todavía",
            description = "No todos los personajes necesitan cambiar. Puedes dejarlo abierto."
        ),
        selected = draft.noArc,
        onClick = { viewModel.selectArc(CharacterBuilderIds.NO_ARC) }
    )
    if (!draft.noArc) {
        BankBlock(
            bankId = GuideIds.BANK_ARC,
            pick = draft.arc,
            multi = false,
            searchHint = "Buscar arco…",
            customTitle = "Crear mi propio arco",
            customHint = "Nombre o trazo de tu arco",
            suggestions = CharacterBuilder.suggestions(draft, GuideIds.BANK_ARC),
            onSelect = viewModel::selectArc,
            onCustomText = viewModel::setCustomArc
        )
    }
}

@Composable
private fun ResultStage(
    draft: CharacterBuilderDraft,
    creating: Boolean,
    onCreate: () -> Unit,
    onEdit: () -> Unit
) {
    val card = CharacterBuilder.resultCard(draft)
    Text(
        "Personaje listo",
        style = MaterialTheme.typography.headlineSmall
    )
    Text(
        "Revisa lo descubierto. Luego puedes seguir editando la ficha con normalidad.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            Modifier.padding(AppDimens.spaceMd),
            verticalArrangement = Arrangement.spacedBy(AppDimens.spaceXs)
        ) {
            Text(card.name, style = MaterialTheme.typography.titleLarge)
            ResultLine("Función", card.role)
            ResultLine("Arquetipo", card.archetype)
            ResultLine("Objetivo", card.goal)
            ResultLine("Motivación", card.motivation)
            ResultLine("Personalidad", card.personality)
            ResultLine("Debilidad", card.weakness)
            ResultLine("Conflicto interno", card.innerConflict)
            ResultLine("Arco", card.arc)
        }
    }
    Button(
        onClick = onCreate,
        enabled = !creating,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(if (creating) "Creando…" else "✓  Crear personaje")
    }
    OutlinedButton(onClick = onEdit, modifier = Modifier.fillMaxWidth()) {
        Text("←  Seguir editando")
    }
}

@Composable
private fun ResultLine(label: String, value: String) {
    if (value.isBlank()) return
    Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Text(value, style = MaterialTheme.typography.bodyMedium)
}

@Composable
private fun BuilderNavBar(
    canGoBack: Boolean,
    onBack: () -> Unit,
    onSkip: () -> Unit,
    onContinue: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = AppDimens.spaceMd, vertical = AppDimens.spaceSm),
        horizontalArrangement = Arrangement.spacedBy(AppDimens.spaceSm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TextButton(onClick = onBack, enabled = canGoBack, modifier = Modifier.weight(1f)) {
            Text("Atrás")
        }
        TextButton(onClick = onSkip, modifier = Modifier.weight(1f)) {
            Text("Saltar")
        }
        Button(onClick = onContinue, modifier = Modifier.weight(1f)) {
            Text("Continuar")
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BankBlock(
    bankId: String,
    pick: CharacterBuilderPick,
    multi: Boolean,
    searchHint: String,
    customTitle: String,
    customHint: String,
    suggestions: List<GuideChoice>,
    onSelect: (String) -> Unit,
    onCustomText: (String) -> Unit,
    customDescriptionHint: String = "",
    showCustomDescription: Boolean = false,
    onCustomDescription: (String) -> Unit = {},
    keepCustomWithBank: Boolean = false
) {
    val choices = NarrativeBank.bank(bankId)
    var query by rememberSaveable(bankId) { mutableStateOf("") }
    val visible = if (query.isBlank()) choices else choices.filter { NarrativeBank.matches(it, query) }
    val groups = NarrativeBank.grouped(visible)
    val showSearch = choices.size >= CharacterBuilder.SEARCH_FROM
    SuggestionRow(suggestions, pick.ids, onSelect)
    if (showSearch) {
        GuideSearchField(value = query, onValueChange = { query = it }, hint = searchHint)
    }
    if (query.isNotBlank() && visible.isEmpty()) {
        Text(
            "Ninguna opción coincide. Puedes escribir la tuya.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
    groups.forEach { (category, items) ->
        if (category.isNotBlank() && (groups.size > 1 || showSearch)) {
            SectionLabel(category)
        }
        items.forEach { choice ->
            GuideChoiceCard(
                choice = choice,
                selected = if (multi) choice.id in pick.ids else choice.id in pick.ids,
                onClick = { onSelect(choice.id) }
            )
        }
    }
    GuideChoiceCard(
        choice = GuideChoice(
            id = CharacterBuilderIds.CUSTOM,
            icon = "✏️",
            title = customTitle,
            description = "Se guarda en el resumen de este personaje, no en el banco."
        ),
        selected = pick.usesCustom,
        onClick = { onSelect(CharacterBuilderIds.CUSTOM) }
    )
    AnimatedVisibility(visible = pick.usesCustom || (keepCustomWithBank && pick.customText.isNotBlank())) {
        Column(verticalArrangement = Arrangement.spacedBy(AppDimens.spaceSm)) {
            if (pick.usesCustom || keepCustomWithBank) {
                GuideCustomField(
                    value = pick.customText,
                    onValueChange = onCustomText,
                    label = customTitle,
                    hint = customHint
                )
                if (showCustomDescription && pick.usesCustom) {
                    GuideCustomField(
                        value = pick.customDescription,
                        onValueChange = onCustomDescription,
                        label = "Nota (opcional)",
                        hint = customDescriptionHint.ifBlank { "Si quieres, añade una nota" },
                        minLines = 2
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TraitBank(
    pick: CharacterBuilderPick,
    onToggle: (String) -> Unit,
    onCustom: (String) -> Unit
) {
    val choices = NarrativeBank.bank(GuideIds.BANK_PERSONALITY)
    var query by rememberSaveable { mutableStateOf("") }
    val visible = if (query.isBlank()) choices else choices.filter { NarrativeBank.matches(it, query) }
    val groups = NarrativeBank.grouped(visible)
    GuideSearchField(value = query, onValueChange = { query = it }, hint = "Buscar rasgo…")
    groups.forEach { (category, items) ->
        if (category.isNotBlank()) SectionLabel(category)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(AppDimens.spaceXs),
            verticalArrangement = Arrangement.spacedBy(AppDimens.spaceXs)
        ) {
            items.forEach { choice ->
                SelectableChip(
                    selected = choice.id in pick.ids,
                    onClick = { onToggle(choice.id) },
                    label = "${choice.icon} ${choice.title}"
                )
            }
        }
    }
    GuideChoiceCard(
        choice = GuideChoice(
            id = CharacterBuilderIds.CUSTOM,
            icon = "✏️",
            title = "Describir personalidad",
            description = "Texto libre. Puedes usarlo solo o junto a los rasgos."
        ),
        selected = pick.usesCustom,
        onClick = { onToggle(CharacterBuilderIds.CUSTOM) }
    )
    if (pick.usesCustom) {
        GuideCustomField(
            value = pick.customText,
            onValueChange = onCustom,
            label = "Personalidad",
            hint = "Cómo se mueve, habla o se esconde"
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SuggestionRow(
    suggestions: List<GuideChoice>,
    selectedIds: Set<String>,
    onSelect: (String) -> Unit
) {
    if (suggestions.isEmpty()) return
    SectionLabel("Sugerencias")
    Text(
        "A partir de lo que ya elegiste. Puedes ignorarlas.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(AppDimens.spaceXs),
        verticalArrangement = Arrangement.spacedBy(AppDimens.spaceXs)
    ) {
        suggestions.forEach { choice ->
            SelectableChip(
                selected = choice.id in selectedIds,
                onClick = { onSelect(choice.id) },
                label = "${choice.icon} ${choice.title}"
            )
        }
    }
}

@Composable
private fun SurpriseDialog(
    surprise: CharacterBuilderSurprise,
    onReroll: () -> Unit,
    onUse: () -> Unit,
    onDismiss: () -> Unit
) {
    val preview = CharacterBuilder.resultCard(CharacterBuilder.applySurprise(CharacterBuilder.start(), surprise))
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("🎲  Sorpréndeme") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(AppDimens.spaceXs)) {
                Text(
                    "Una combinación al azar del banco. No crea el personaje ni toca a los demás.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                ResultLine("Función", preview.role)
                ResultLine("Arquetipo", preview.archetype)
                ResultLine("Objetivo", preview.goal)
                ResultLine("Motivación", preview.motivation)
                ResultLine("Personalidad", preview.personality)
                ResultLine("Debilidad", preview.weakness)
                ResultLine("Conflicto interno", preview.innerConflict)
                ResultLine("Arco", preview.arc)
            }
        },
        confirmButton = {
            TextButton(onClick = onUse) { Text("✓  Usar estas opciones") }
        },
        dismissButton = {
            TextButton(onClick = onReroll) { Text("🎲  Otra combinación") }
        }
    )
}
