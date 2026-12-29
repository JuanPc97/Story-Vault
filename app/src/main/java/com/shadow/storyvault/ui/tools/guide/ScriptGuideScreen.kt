package com.shadow.storyvault.ui.tools.guide

import android.app.Application
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.shadow.storyvault.StoryVaultApplication
import com.shadow.storyvault.domain.guide.GuideAnswer
import com.shadow.storyvault.domain.guide.GuideCharacterDraft
import com.shadow.storyvault.domain.guide.GuideCharacterRole
import com.shadow.storyvault.domain.guide.GuideChoice
import com.shadow.storyvault.domain.guide.GuideContent
import com.shadow.storyvault.domain.guide.GuideConversion
import com.shadow.storyvault.domain.guide.GuideConvertGate
import com.shadow.storyvault.domain.guide.GuideFieldDef
import com.shadow.storyvault.domain.guide.GuideFieldType
import com.shadow.storyvault.domain.guide.GuideIds
import com.shadow.storyvault.domain.guide.GuidePlotBeat
import com.shadow.storyvault.domain.guide.GuidePlotSlot
import com.shadow.storyvault.domain.guide.GuideSession
import com.shadow.storyvault.domain.guide.GuideStage
import com.shadow.storyvault.domain.guide.LaboratoryExperience
import com.shadow.storyvault.domain.guide.LaboratoryFlow
import com.shadow.storyvault.domain.guide.LaboratoryMode
import com.shadow.storyvault.domain.guide.LaboratoryStep
import com.shadow.storyvault.domain.guide.LaboratoryStepKind
import com.shadow.storyvault.domain.guide.ScriptGuide
import com.shadow.storyvault.domain.guide.SummaryRow
import com.shadow.storyvault.domain.laboratory.Laboratory
import com.shadow.storyvault.domain.laboratory.LaboratorySpine
import com.shadow.storyvault.domain.narrative.GuideChoicePresentation
import com.shadow.storyvault.domain.narrative.NarrativeCompatibility
import com.shadow.storyvault.domain.narrative.NarrativeContext
import com.shadow.storyvault.domain.narrative.RankedChoice
import com.shadow.storyvault.domain.narrative.RankedSections
import com.shadow.storyvault.domain.narrative.NarrativeSeat
import com.shadow.storyvault.ui.components.SectionLabel
import com.shadow.storyvault.ui.components.SelectableChip
import com.shadow.storyvault.ui.components.editorWindowInsets
import com.shadow.storyvault.ui.theme.AppDimens
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ScriptGuideViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = (application as StoryVaultApplication).container.repository
    private val prefs = (application as StoryVaultApplication).container.preferences
    private val ui = MutableStateFlow(ScriptGuide.start())
    val state = ui.asStateFlow()

    private val _converting = MutableStateFlow(false)
    val converting = _converting.asStateFlow()

    private val _convertError = MutableStateFlow<String?>(null)
    val convertError = _convertError.asStateFlow()

    @Volatile
    private var convertLock = false

    fun convertToProject(onCreated: (String) -> Unit) {
        val session = ui.value
        if (!GuideConvertGate.accept(convertLock || _converting.value, GuideConversion.canConvert(session))) {
            return
        }
        convertLock = true
        _converting.value = true
        _convertError.value = null
        viewModelScope.launch {
            try {
                val id = repo.createProjectFromGuide(session)
                prefs.setLastProjectId(id)
                ui.value = ScriptGuide.start()
                onCreated(id)
            } catch (_: Exception) {
                _convertError.value = "No se pudo crear el proyecto. La guía sigue intacta."
            } finally {
                convertLock = false
                _converting.value = false
            }
        }
    }

    fun begin() = commit { ScriptGuide.begin(it) }
    fun goNext() = commit { ScriptGuide.goNext(it) }
    fun goBack() = commit { ScriptGuide.goBack(it) }
    fun goTo(stage: GuideStage) = commit { ScriptGuide.goTo(it, stage) }
    fun leaveToIntro() = commit { ScriptGuide.backToIntro(it) }

    fun select(fieldId: String, choiceId: String) = commit { session ->
        val field = GuideContent.field(fieldId)
        val next = if (field?.type == GuideFieldType.MULTI_SELECT) {
            ScriptGuide.toggleMulti(session, fieldId, choiceId)
        } else {
            ScriptGuide.selectSingle(session, fieldId, choiceId)
        }
        when (fieldId) {
            GuideIds.PLOT_TRIGGER ->
                ScriptGuide.applyBeatSuggestion(next, GuidePlotSlot.OPENING, GuideIds.BANK_TRIGGER, choiceId)
            GuideIds.PLOT_INCIDENT ->
                ScriptGuide.applyBeatSuggestion(next, GuidePlotSlot.OPENING, GuideIds.BANK_INCIDENT, choiceId)
            GuideIds.PLOT_TURNING ->
                ScriptGuide.applyBeatSuggestion(next, GuidePlotSlot.TURNING_POINT, GuideIds.BANK_TURNING, choiceId)
            GuideIds.PLOT_CRISIS ->
                ScriptGuide.applyBeatSuggestion(next, GuidePlotSlot.CRISIS, GuideIds.BANK_CRISIS, choiceId)
            else -> next
        }
    }

    fun setCustomText(fieldId: String, text: String) =
        commit { ScriptGuide.setCustomText(it, fieldId, text) }

    fun setCustomDescription(fieldId: String, text: String) =
        commit { ScriptGuide.setCustomDescription(it, fieldId, text) }

    fun setText(fieldId: String, text: String) =
        commit { ScriptGuide.setFreeText(it, fieldId, text) }

    fun updateCharacter(id: String, transform: (GuideCharacterDraft) -> GuideCharacterDraft) =
        commit { ScriptGuide.updateCharacter(it, id, transform) }

    fun addCharacter(role: GuideCharacterRole) =
        commit { ScriptGuide.addCharacter(it, role) }

    fun addCharacterFromNeed(choiceId: String) =
        commit { ScriptGuide.addCharacterFromNeed(it, choiceId) }

    fun removeCharacter(id: String) =
        commit { ScriptGuide.removeCharacter(it, id) }

    fun updateBeat(id: String, transform: (GuidePlotBeat) -> GuidePlotBeat) =
        commit { ScriptGuide.updatePlotBeat(it, id, transform) }

    fun addDevelopment() = commit { ScriptGuide.addDevelopment(it) }

    fun addDevelopmentFromChoice(choiceId: String) =
        commit { ScriptGuide.addDevelopmentFromChoice(it, choiceId) }

    fun applyBeatSuggestion(slot: GuidePlotSlot, bankId: String, choiceId: String) =
        commit { ScriptGuide.applyBeatSuggestion(it, slot, bankId, choiceId) }

    fun removeBeat(id: String) =
        commit { ScriptGuide.removePlotBeat(it, id) }

    fun toggleSnapshot() = commit {
        ScriptGuide.setSnapshotExpanded(it, !it.snapshotExpanded)
    }

    fun acceptPlotPoint(plotPointId: String, boundSlots: Map<String, String>) =
        commit { Laboratory.accept(it, plotPointId, boundSlots) }

    fun acceptCustom(prompt: String) =
        commit { Laboratory.accept(it, GuideIds.CUSTOM, emptyMap(), prompt) }

    fun undoNarrative() = commit { Laboratory.dropLast(it) }

    fun closeSpine() = commit { Laboratory.closeSpine(it) }

    fun reopenSpine() = commit { Laboratory.reopenSpine(it) }

    fun replaceHistoryBinding(index: Int, boundSlots: Map<String, String>) =
        commit { Laboratory.replaceHistoryBinding(it, index, boundSlots) }

    fun followMissingSeat(seat: NarrativeSeat) =
        commit { ScriptGuide.goToStep(it, LaboratorySpine.stepIdFor(seat)) }

    fun goToCharacters() =
        commit { ScriptGuide.goToStep(it, LaboratoryFlow.STEP_CHARACTERS) }

    fun goToConstruction() =
        commit { ScriptGuide.goToStep(it, LaboratoryFlow.STEP_CONSTRUCTION) }

    fun goToReview() =
        commit { ScriptGuide.goToStep(it, LaboratoryFlow.STEP_REVIEW) }

    fun goToFoundation() =
        commit { ScriptGuide.goToStep(it, GuideIds.IDEA_TITLE) }

    fun editHistoryFrom(index: Int) =
        commit { LaboratoryExperience.rewindTo(it, index) }

    fun addSeatCharacter(choiceId: String, relation: String, want: String) =
        commit { LaboratoryExperience.applySeatCharacter(it, choiceId, relation, want) }

    private fun commit(transform: (GuideSession) -> GuideSession) {
        ui.update { Laboratory.revalidate(transform(it)) }
    }

    companion object {
        fun factory(application: Application): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return ScriptGuideViewModel(application) as T
                }
            }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ScriptGuideScreen(
    viewModel: ScriptGuideViewModel,
    onBack: () -> Unit,
    onProjectCreated: (String) -> Unit
) {
    val session by viewModel.state.collectAsStateWithLifecycle()
    val converting by viewModel.converting.collectAsStateWithLifecycle()
    val convertError by viewModel.convertError.collectAsStateWithLifecycle()
    var confirmCreate by rememberSaveable { mutableStateOf(false) }
    val canCreate = GuideConversion.canConvert(session) && !converting
    val scrollState = rememberScrollState()
    val step = LaboratoryFlow.current(session)
    LaunchedEffect(session.currentStepId) {
        scrollState.scrollTo(0)
    }

    BackHandler {
        when {
            !session.started -> onBack()
            LaboratoryFlow.previous(session) == null -> viewModel.leaveToIntro()
            else -> viewModel.goBack()
        }
    }

    if (!session.started) {
        GuideIntroScreen(
            onStart = viewModel::begin,
            onBack = onBack
        )
        return
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Laboratorio") },
                navigationIcon = {
                    IconButton(onClick = {
                        if (LaboratoryFlow.previous(session) == null) viewModel.leaveToIntro()
                        else viewModel.goBack()
                    }) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Atrás")
                    }
                }
            )
        },
        bottomBar = {
            LaboratoryNavigation(
                session = session,
                converting = converting,
                canCreate = canCreate,
                onBack = {
                    if (LaboratoryFlow.previous(session) == null) viewModel.leaveToIntro()
                    else viewModel.goBack()
                },
                onContinue = viewModel::goNext,
                onCreate = { confirmCreate = true },
                onUndo = viewModel::undoNarrative,
                onReview = viewModel::goToReview,
                onBuild = viewModel::goToConstruction
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .editorWindowInsets(padding)
                .verticalScroll(scrollState)
                .padding(horizontal = AppDimens.spaceMd, vertical = AppDimens.spaceSm),
            verticalArrangement = Arrangement.spacedBy(AppDimens.spaceMd)
        ) {
            when (LaboratoryExperience.modeOf(session)) {
                LaboratoryMode.FOUNDATION -> {
                    GuideThemeReminder(session)
                    if (step.id == LaboratoryFlow.STEP_READY) {
                        LaboratoryModeProgress(session)
                        FoundationReady(session, viewModel)
                    } else {
                        LaboratoryStepHeader(session, step)
                        LaboratoryFieldStep(session, step, viewModel)
                    }
                }
                LaboratoryMode.CONSTRUCTION -> {
                    LaboratoryModeProgress(session)
                    LaboratoryConstructionSection(session, viewModel)
                }
                LaboratoryMode.REVIEW -> {
                    LaboratoryModeProgress(session)
                    LaboratoryReviewSection(
                        session = session,
                        viewModel = viewModel,
                        converting = converting,
                        convertError = convertError,
                        canCreate = canCreate,
                        onCreate = { confirmCreate = true }
                    )
                }
            }
            Spacer(Modifier.height(AppDimens.spaceSm))
        }
    }

    if (confirmCreate) {
        CreateProjectConfirmDialog(
            converting = converting,
            incomplete = !LaboratoryExperience.storyOutline(session).isStructurallyComplete,
            onConfirm = {
                confirmCreate = false
                viewModel.convertToProject(onProjectCreated)
            },
            onDismiss = { if (!converting) confirmCreate = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GuideIntroScreen(
    onStart: () -> Unit,
    onBack: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Laboratorio") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Volver")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(AppDimens.spaceLg),
            verticalArrangement = Arrangement.spacedBy(AppDimens.spaceMd)
        ) {
            Text("Laboratorio", style = MaterialTheme.typography.headlineMedium)
            Text(
                "Construye una historia decisión a decisión. Primero una base breve; después, posibilidades que cambian lo que puede ocurrir.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(AppDimens.spaceSm))
            Button(onClick = onStart, modifier = Modifier.fillMaxWidth()) {
                Text("Comenzar")
            }
            OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
                Text("Volver")
            }
        }
    }
}

@Composable
private fun LaboratoryFieldStep(
    session: GuideSession,
    step: LaboratoryStep,
    viewModel: ScriptGuideViewModel
) {
    val field = step.fieldId?.let { GuideContent.field(it) } ?: return
    GuideFieldBlock(
        session = session,
        field = field,
        viewModel = viewModel,
        question = "",
        helper = "",
        compactChoices = true,
        hideExtraText = true
    )
}

@Composable
private fun FoundationReady(
    session: GuideSession,
    viewModel: ScriptGuideViewModel
) {
    val summary = LaboratoryExperience.foundationSummary(session)
    Column(verticalArrangement = Arrangement.spacedBy(AppDimens.spaceMd)) {
        Text("Tu historia ya tiene una base.", style = MaterialTheme.typography.headlineSmall)
        Text(
            "A partir de aquí construirás acontecimiento a acontecimiento.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (summary.isEmpty()) {
            Text(
                "Puedes empezar a construir con lo que hay. Nada de esto está cerrado.",
                style = MaterialTheme.typography.bodyMedium
            )
        } else {
            summary.forEach { line ->
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        line.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(line.value, style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
        Button(
            onClick = viewModel::goToConstruction,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Comenzar a construir")
        }
    }
}

@Composable
private fun GuideFieldBlock(
    session: GuideSession,
    field: GuideFieldDef,
    viewModel: ScriptGuideViewModel,
    question: String = field.label,
    helper: String = field.helper,
    compactChoices: Boolean = false,
    hideExtraText: Boolean = false
) {
    val answer = ScriptGuide.answerOf(session, field.id)
    Column(verticalArrangement = Arrangement.spacedBy(AppDimens.spaceSm)) {
        if (question.isNotBlank()) {
            Text(question, style = MaterialTheme.typography.titleMedium)
        }
        GuideFieldHelper(helper)
        if (!compactChoices) {
            GuideHelperQuestions(field.helperQuestions)
        }
        when (field.type) {
            GuideFieldType.FREE_TEXT -> {
                val shown = answer.text
                val hint = field.hint.ifBlank {
                    field.referenceFieldId?.let { ScriptGuide.displayValue(session, it) }.orEmpty()
                }
                GuideTextField(
                    value = shown,
                    onValueChange = { viewModel.setText(field.id, it) },
                    label = field.label,
                    hint = hint,
                    minLines = if (compactChoices) 1 else field.minLines
                )
            }
            GuideFieldType.SINGLE_SELECT,
            GuideFieldType.MULTI_SELECT,
            GuideFieldType.SELECT_PLUS_TEXT -> {
                ChoiceBank(
                    session = session,
                    field = field,
                    answer = answer,
                    compact = compactChoices,
                    onSelect = { viewModel.select(field.id, it) },
                    onCustomText = { viewModel.setCustomText(field.id, it) },
                    onCustomDescription = { viewModel.setCustomDescription(field.id, it) }
                )
                if (!hideExtraText &&
                    field.type == GuideFieldType.SELECT_PLUS_TEXT &&
                    (answer.selectedIds.isNotEmpty() || answer.usesCustom)
                ) {
                    GuideTextField(
                        value = answer.text,
                        onValueChange = { viewModel.setText(field.id, it) },
                        label = "Desarrolla esta idea",
                        hint = field.hint,
                        minLines = field.minLines
                    )
                }
            }
        }
    }
}

@Composable
private fun ChoiceBank(
    session: GuideSession,
    field: GuideFieldDef,
    answer: GuideAnswer,
    compact: Boolean = false,
    onSelect: (String) -> Unit,
    onCustomText: (String) -> Unit,
    onCustomDescription: (String) -> Unit = {}
) {
    val bankId = field.bankId
    val choices = bankId?.let { GuideContent.bank(it) }.orEmpty()
    var query by rememberSaveable(field.id) { mutableStateOf("") }
    var expanded by rememberSaveable(field.id) { mutableStateOf(false) }
    val context = remember(session) { NarrativeContext.from(session) }
    val ranked = remember(context, bankId, field.id, choices) {
        if (bankId == null) emptyList()
        else NarrativeCompatibility.rank(context, choices, bankId, field)
    }
    val sections = remember(ranked, context) {
        GuideChoicePresentation.sections(ranked, context)
    }
    val catalogSelected = if (field.type == GuideFieldType.MULTI_SELECT) {
        answer.selectedIds
    } else {
        answer.selectedIds.filter { !answer.usesCustom }
    }
    val searching = query.isNotBlank()
    val visibleIds = LaboratoryExperience.visibleChoiceIds(
        choices = choices,
        ranked = ranked,
        sections = sections,
        selectedIds = catalogSelected,
        expanded = expanded || searching
    )
    val visibleChoices = if (searching) {
        choices.filter { GuideContent.matches(it, query) }
    } else {
        visibleIds.mapNotNull { id -> choices.find { it.id == id } }
    }
    val hidden = LaboratoryExperience.hiddenChoiceCount(choices, visibleIds)
    val showSearch = (expanded || searching) && choices.size >= field.searchFrom
    Column(verticalArrangement = Arrangement.spacedBy(AppDimens.spaceMd)) {
        if (showSearch) {
            LaboratorySearchField(
                value = query,
                onValueChange = { query = it },
                hint = field.searchHint.ifBlank { "Buscar…" }
            )
        }
        if (searching && visibleChoices.isEmpty()) {
            Text(
                "Ninguna opción coincide. Puedes escribir la tuya.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (compact) {
            visibleChoices.forEach { choice ->
                GuideChoiceCard(
                    choice = choice,
                    selected = choice.id in catalogSelected,
                    onClick = { onSelect(choice.id) },
                    reason = ranked.find { it.choice.id == choice.id }
                        ?.let { GuideChoicePresentation.reasonLine(it.reasons) }
                )
            }
        } else if (searching || !sections.showRecommendations) {
            CatalogMosaic(
                choices = visibleChoices,
                selectedIds = catalogSelected,
                customSelected = answer.usesCustom,
                customItem = null,
                onSelect = onSelect
            )
        } else {
            RankedChoiceSections(
                ranked = ranked.filter { it.choice.id in visibleIds },
                sections = sections,
                selectedIds = catalogSelected,
                customSelected = answer.usesCustom,
                customItem = null,
                onSelect = onSelect
            )
        }
        if (!searching && hidden > 0) {
            OutlinedButton(
                onClick = { expanded = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Ver más opciones")
            }
        }
        if (field.customAllowed && !answer.usesCustom) {
            OutlinedButton(
                onClick = { onSelect(GuideIds.CUSTOM) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Crear la mía")
            }
        }
        if (field.customAllowed && answer.usesCustom) {
            GuideCustomField(
                value = answer.customText,
                onValueChange = onCustomText,
                label = "Escribe tu propia posibilidad",
                hint = field.customHint
            )
            if (!compact) {
                GuideCustomField(
                    value = answer.customDescription,
                    onValueChange = onCustomDescription,
                    label = "Nota (opcional)",
                    hint = field.customDescriptionHint,
                    minLines = 2
                )
            }
        }
    }
}

@Composable
private fun CatalogMosaic(
    choices: List<GuideChoice>,
    selectedIds: Collection<String>,
    customSelected: Boolean,
    customItem: LaboratoryMosaicItem.Custom?,
    onSelect: (String) -> Unit
) {
    val items = choices.map { LaboratoryMosaicItem.Choice(it) } + listOfNotNull(customItem)
    LaboratoryMosaic(
        items = items,
        selectedChoiceIds = selectedIds,
        customSelected = customSelected,
        onChoiceClick = onSelect,
        onCustomClick = { onSelect(GuideIds.CUSTOM) }
    )
}

@Composable
private fun RankedChoiceSections(
    ranked: List<RankedChoice>,
    sections: RankedSections,
    selectedIds: Collection<String>,
    customSelected: Boolean,
    customItem: LaboratoryMosaicItem.Custom?,
    onSelect: (String) -> Unit
) {
    val selectedSet = selectedIds.toSet()
    val blocks = buildList {
        val pinned = GuideChoicePresentation.selectedRows(ranked, selectedIds)
            .map { LaboratoryMosaicItem.Choice(it.choice) }
        if (pinned.isNotEmpty()) {
            add(MosaicSection("Ya elegidas", null, pinned))
        }
        val priority = GuideChoicePresentation.minusSelected(sections.priority, selectedSet)
            .map { LaboratoryMosaicItem.Choice(it.choice, LaboratoryChoiceMark.Recommended) }
        if (priority.isNotEmpty()) {
            add(
                MosaicSection(
                    "✨ Encajan especialmente bien",
                    "Según lo que ya construyes. El resto sigue disponible debajo.",
                    priority
                )
            )
        }
        val secondary = GuideChoicePresentation.minusSelected(sections.secondary, selectedSet)
            .map { LaboratoryMosaicItem.Choice(it.choice, LaboratoryChoiceMark.Related) }
        if (secondary.isNotEmpty()) {
            add(MosaicSection("Relacionadas", null, secondary))
        }
        val rest = GuideChoicePresentation.minusSelected(sections.rest, selectedSet)
            .map { LaboratoryMosaicItem.Choice(it.choice) }
        if (rest.isNotEmpty()) {
            add(MosaicSection("Todas las opciones", null, rest))
        }
    }.let { existing ->
        when {
            customItem == null -> existing
            existing.isEmpty() -> listOf(MosaicSection("", null, listOf(customItem)))
            else -> existing.mapIndexed { index, block ->
                if (index == existing.lastIndex) block.copy(items = block.items + customItem) else block
            }
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(AppDimens.spaceMd)) {
        blocks.forEach { block ->
            if (block.title.isNotBlank()) {
                Column(verticalArrangement = Arrangement.spacedBy(AppDimens.spaceXxs)) {
                    Text(
                        block.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (!block.subtitle.isNullOrBlank()) {
                        Text(
                            block.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            LaboratoryMosaic(
                items = block.items,
                selectedChoiceIds = selectedIds,
                customSelected = customSelected,
                onChoiceClick = onSelect,
                onCustomClick = { onSelect(GuideIds.CUSTOM) }
            )
        }
    }
}

private data class MosaicSection(
    val title: String,
    val subtitle: String?,
    val items: List<LaboratoryMosaicItem>
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CharactersStage(
    session: GuideSession,
    viewModel: ScriptGuideViewModel
) {
    val protagonist = session.characters.filter { it.role == GuideCharacterRole.PROTAGONIST }
    val antagonists = session.characters.filter { it.role == GuideCharacterRole.ANTAGONIST }
    val allies = session.characters.filter { it.role == GuideCharacterRole.ALLY }
    val others = session.characters.filter { it.role == GuideCharacterRole.OTHER }

    GuideOptionalNote()
    Text(
        "Todo lo que escribas aquí es temporal: no se guarda en un proyecto hasta que conviertas el guion.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    GuideContent.fieldsFor(GuideStage.CHARACTERS).forEach { field ->
        GuideFieldBlock(session, field, viewModel)
    }
    val needed = ScriptGuide.answerOf(session, GuideIds.CHARACTERS_NEEDED)
    if (needed.selectedIds.isNotEmpty()) {
        SectionLabel("Añadir desde una función")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(AppDimens.spaceXs)) {
            needed.selectedIds.forEach { choiceId ->
                val choice = GuideContent.choice(GuideIds.BANK_NEEDED, choiceId) ?: return@forEach
                val already = session.characters.any { it.functionId == choiceId }
                SelectableChip(
                    selected = already,
                    onClick = { if (!already) viewModel.addCharacterFromNeed(choiceId) },
                    label = "Añadir ${choice.title}"
                )
            }
        }
    }
    protagonist.forEach { character ->
        CharacterSheet(
            character = character,
            subtitle = listOf(
                ScriptGuide.resolvedChoiceLabel(session, GuideIds.PROTAGONIST_ARCHETYPE),
                ScriptGuide.displayValue(session, GuideIds.PROTAGONIST_GOAL)
            ).filter { it.isNotBlank() }.joinToString(" · "),
            canRemove = false,
            onChange = { viewModel.updateCharacter(character.id) { _ -> it } },
            onRemove = {}
        )
    }
    antagonists.forEach { character ->
        CharacterSheet(
            character = character,
            subtitle = "Oposición de la historia",
            canRemove = false,
            onChange = { viewModel.updateCharacter(character.id) { _ -> it } },
            onRemove = {}
        )
    }
    allies.forEach { character ->
        CharacterSheet(
            character = character,
            subtitle = null,
            canRemove = true,
            onChange = { viewModel.updateCharacter(character.id) { _ -> it } },
            onRemove = { viewModel.removeCharacter(character.id) }
        )
    }
    others.forEach { character ->
        CharacterSheet(
            character = character,
            subtitle = null,
            canRemove = true,
            onChange = { viewModel.updateCharacter(character.id) { _ -> it } },
            onRemove = { viewModel.removeCharacter(character.id) }
        )
    }
    OutlinedButton(
        onClick = { viewModel.addCharacter(GuideCharacterRole.ALLY) },
        modifier = Modifier.fillMaxWidth()
    ) { Text("Añadir aliado o compañero") }
    OutlinedButton(
        onClick = { viewModel.addCharacter(GuideCharacterRole.OTHER) },
        modifier = Modifier.fillMaxWidth()
    ) { Text("Añadir otro personaje") }
}

@Composable
private fun CharacterSheet(
    character: GuideCharacterDraft,
    subtitle: String?,
    canRemove: Boolean,
    onChange: (GuideCharacterDraft) -> Unit,
    onRemove: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            Modifier.padding(AppDimens.spaceMd),
            verticalArrangement = Arrangement.spacedBy(AppDimens.spaceSm)
        ) {
            Text(character.role.label, style = MaterialTheme.typography.titleMedium)
            if (!subtitle.isNullOrBlank()) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            GuideTextField(
                value = character.name,
                onValueChange = { onChange(character.copy(name = it)) },
                label = "Nombre"
            )
            GuideTextField(
                value = character.functionLabel,
                onValueChange = { onChange(character.copy(functionLabel = it)) },
                label = "Función narrativa",
                hint = "Mentor, rival, quien obliga a cambiar…"
            )
            GuideTextField(
                value = character.description,
                onValueChange = { onChange(character.copy(description = it)) },
                label = "Notas",
                minLines = 2
            )
            GuideTextField(
                value = character.goal,
                onValueChange = { onChange(character.copy(goal = it)) },
                label = "Objetivo"
            )
            GuideTextField(
                value = character.personality,
                onValueChange = { onChange(character.copy(personality = it)) },
                label = "Personalidad"
            )
            GuideTextField(
                value = character.motivation,
                onValueChange = { onChange(character.copy(motivation = it)) },
                label = "Motivación"
            )
            GuideTextField(
                value = character.possibleArc,
                onValueChange = { onChange(character.copy(possibleArc = it)) },
                label = "Arco posible"
            )
            if (character.role != GuideCharacterRole.PROTAGONIST) {
                GuideTextField(
                    value = character.relationToProtagonist,
                    onValueChange = { onChange(character.copy(relationToProtagonist = it)) },
                    label = "Relación con el protagonista"
                )
            }
            if (canRemove) {
                TextButton(onClick = onRemove) { Text("Quitar") }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlotStage(
    session: GuideSession,
    viewModel: ScriptGuideViewModel
) {
    GuideOptionalNote()
    Text(
        "Anota los acontecimientos, no el guion completo. Más adelante podrán convertirse en eventos de StoryVault.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    GuideContent.fieldsFor(GuideStage.PLOT).forEach { field ->
        GuideFieldBlock(session, field, viewModel)
    }
    session.plotBeats.filter { it.slot == GuidePlotSlot.OPENING }.forEach { beat ->
        PlotBeatCard(beat, viewModel)
    }
    SectionLabel("Obstáculos y acontecimientos")
    session.plotBeats.filter { it.slot == GuidePlotSlot.DEVELOPMENT }.forEach { beat ->
        PlotBeatCard(beat, viewModel, canRemove = true)
    }
    Text(
        "Sugerencias para añadir un acontecimiento. El resto de opciones de trama está en los campos de arriba.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    FlowRow(horizontalArrangement = Arrangement.spacedBy(AppDimens.spaceXs)) {
        val blocks = GuideContent.bank(GuideIds.BANK_BLOCK)
        val context = remember(session) { NarrativeContext.from(session) }
        val chips = remember(context, blocks) {
            val ranked = NarrativeCompatibility.rank(context, blocks, GuideIds.BANK_BLOCK)
            val sections = GuideChoicePresentation.sections(ranked, context)
            if (sections.showRecommendations) {
                (sections.priority + sections.secondary).map { it.choice }.distinctBy { it.id }.take(6)
            } else {
                blocks.take(6)
            }
        }
        chips.forEach { choice ->
            SelectableChip(
                selected = false,
                onClick = { viewModel.addDevelopmentFromChoice(choice.id) },
                label = choice.title
            )
        }
    }
    OutlinedButton(
        onClick = viewModel::addDevelopment,
        modifier = Modifier.fillMaxWidth()
    ) { Text("Añadir acontecimiento") }
    session.plotBeats.filter { it.slot == GuidePlotSlot.TURNING_POINT }.forEach { beat ->
        PlotBeatCard(beat, viewModel)
    }
    session.plotBeats.filter { it.slot == GuidePlotSlot.CRISIS }.forEach { beat ->
        PlotBeatCard(beat, viewModel)
    }
}

@Composable
private fun PlotBeatCard(
    beat: GuidePlotBeat,
    viewModel: ScriptGuideViewModel,
    canRemove: Boolean = false
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            Modifier.padding(AppDimens.spaceMd),
            verticalArrangement = Arrangement.spacedBy(AppDimens.spaceSm)
        ) {
            Text(beat.slot.label, style = MaterialTheme.typography.titleMedium)
            GuideTextField(
                value = beat.title,
                onValueChange = { viewModel.updateBeat(beat.id) { current -> current.copy(title = it) } },
                label = "Título"
            )
            GuideTextField(
                value = beat.summary,
                onValueChange = { viewModel.updateBeat(beat.id) { current -> current.copy(summary = it) } },
                label = "Qué ocurre",
                minLines = 2
            )
            if (canRemove) {
                TextButton(onClick = { viewModel.removeBeat(beat.id) }) { Text("Quitar") }
            }
        }
    }
}

@Composable
private fun SummaryStage(
    session: GuideSession,
    viewModel: ScriptGuideViewModel,
    converting: Boolean,
    convertError: String?,
    canCreate: Boolean,
    onCreate: () -> Unit
) {
    val rows = ScriptGuide.summary(session)
    val draft = GuideConversion.toDraft(session)
    Text(
        "Solo aparece lo que has elegido o escrito. Puedes volver a cualquier paso y seguir editando.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    if (rows.isEmpty()) {
        Text(
            "Todavía no hay decisiones. Vuelve a un paso anterior y construye la base.",
            style = MaterialTheme.typography.bodyMedium
        )
    }
    rows.forEach { row ->
        SummaryCard(row, onOpen = { viewModel.goTo(row.stage) })
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            Modifier.padding(AppDimens.spaceMd),
            verticalArrangement = Arrangement.spacedBy(AppDimens.spaceSm)
        ) {
            Text("Tu historia está lista para comenzar", style = MaterialTheme.typography.titleMedium)
            Text(
                buildString {
                    append("📖 ${draft.projectName}")
                    append("  ·  👤 ${draft.characterCount}")
                    append("  ·  🗺️ ${draft.scenarioCount}")
                    append("  ·  📌 ${draft.actCount}")
                    append("  ·  ◆ ${draft.eventCount}")
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
                onClick = onCreate,
                enabled = canCreate,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (converting) "Creando…" else "🚀  Crear proyecto")
            }
            if (!draft.conversionAvailable) {
                Text(
                    "Añade un título, una premisa, un protagonista o algún acontecimiento para crear el proyecto.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (!convertError.isNullOrBlank()) {
                Text(
                    convertError,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
private fun CreateProjectConfirmDialog(
    converting: Boolean,
    incomplete: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Crear proyecto") },
        text = {
            Text(
                buildString {
                    append("Se creará un nuevo proyecto de StoryVault con la historia que has construido.")
                    append("\n\nPodrás modificarlo todo después.")
                    if (incomplete) {
                        append("\n\nTu historia todavía tiene partes estructurales sin desarrollar. Eso no impide crear el proyecto.")
                    }
                }
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = !converting) {
                Text("Crear proyecto")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !converting) {
                Text("Cancelar")
            }
        }
    )
}

@Composable
private fun SummaryCard(
    row: SummaryRow,
    onOpen: () -> Unit
) {
    Card(
        onClick = onOpen,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(Modifier.padding(AppDimens.spaceMd)) {
            Text(
                row.label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(row.value, style = MaterialTheme.typography.bodyLarge)
            Text(
                "Editar ${row.stage.label}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = AppDimens.spaceXs)
            )
        }
    }
}
