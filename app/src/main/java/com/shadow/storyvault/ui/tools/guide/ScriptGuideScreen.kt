package com.shadow.storyvault.ui.tools.guide

import android.app.Application
import androidx.activity.compose.BackHandler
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
import com.shadow.storyvault.domain.guide.LaboratoryFlow
import com.shadow.storyvault.domain.guide.LaboratoryStep
import com.shadow.storyvault.domain.guide.LaboratoryStepKind
import com.shadow.storyvault.domain.guide.ScriptGuide
import com.shadow.storyvault.domain.guide.SummaryRow
import com.shadow.storyvault.domain.narrative.GuideChoicePresentation
import com.shadow.storyvault.domain.narrative.NarrativeCompatibility
import com.shadow.storyvault.domain.narrative.NarrativeContext
import com.shadow.storyvault.domain.narrative.RankedChoice
import com.shadow.storyvault.domain.narrative.RankedSections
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

    fun begin() = ui.update { ScriptGuide.begin(it) }
    fun goNext() = ui.update { ScriptGuide.goNext(it) }
    fun goBack() = ui.update { ScriptGuide.goBack(it) }
    fun goTo(stage: GuideStage) = ui.update { ScriptGuide.goTo(it, stage) }
    fun leaveToIntro() = ui.update { ScriptGuide.backToIntro(it) }

    fun select(fieldId: String, choiceId: String) = ui.update { session ->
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
        ui.update { ScriptGuide.setCustomText(it, fieldId, text) }

    fun setCustomDescription(fieldId: String, text: String) =
        ui.update { ScriptGuide.setCustomDescription(it, fieldId, text) }

    fun setText(fieldId: String, text: String) =
        ui.update { ScriptGuide.setFreeText(it, fieldId, text) }

    fun updateCharacter(id: String, transform: (GuideCharacterDraft) -> GuideCharacterDraft) =
        ui.update { ScriptGuide.updateCharacter(it, id, transform) }

    fun addCharacter(role: GuideCharacterRole) =
        ui.update { ScriptGuide.addCharacter(it, role) }

    fun addCharacterFromNeed(choiceId: String) =
        ui.update { ScriptGuide.addCharacterFromNeed(it, choiceId) }

    fun removeCharacter(id: String) =
        ui.update { ScriptGuide.removeCharacter(it, id) }

    fun updateBeat(id: String, transform: (GuidePlotBeat) -> GuidePlotBeat) =
        ui.update { ScriptGuide.updatePlotBeat(it, id, transform) }

    fun addDevelopment() = ui.update { ScriptGuide.addDevelopment(it) }

    fun addDevelopmentFromChoice(choiceId: String) =
        ui.update { ScriptGuide.addDevelopmentFromChoice(it, choiceId) }

    fun applyBeatSuggestion(slot: GuidePlotSlot, bankId: String, choiceId: String) =
        ui.update { ScriptGuide.applyBeatSuggestion(it, slot, bankId, choiceId) }

    fun removeBeat(id: String) = ui.update { ScriptGuide.removePlotBeat(it, id) }

    fun toggleSnapshot() = ui.update {
        ScriptGuide.setSnapshotExpanded(it, !it.snapshotExpanded)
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
            GuideNavBar(
                session = session,
                converting = converting,
                canCreate = canCreate,
                onBack = {
                    if (LaboratoryFlow.previous(session) == null) viewModel.leaveToIntro()
                    else viewModel.goBack()
                },
                onContinue = viewModel::goNext,
                onCreate = { confirmCreate = true }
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
            GuideProgressHeader(session)
            StorySnapshotCard(
                session = session,
                onToggle = viewModel::toggleSnapshot
            )
            GuideThemeReminder(session)
            when {
                step.kind == LaboratoryStepKind.STAGE && step.stage == GuideStage.CHARACTERS -> {
                    SectionLabel(step.question)
                    GuideFieldHelper(step.helper)
                    CharactersStage(session, viewModel)
                }
                step.kind == LaboratoryStepKind.STAGE && step.stage == GuideStage.PLOT -> {
                    SectionLabel(step.question)
                    GuideFieldHelper(step.helper)
                    PlotStage(session, viewModel)
                }
                step.kind == LaboratoryStepKind.STAGE && step.stage == GuideStage.SUMMARY ->
                    SummaryStage(
                        session = session,
                        viewModel = viewModel,
                        converting = converting,
                        convertError = convertError,
                        canCreate = canCreate,
                        onCreate = { confirmCreate = true }
                    )
                else -> LaboratoryFieldStep(session, step, viewModel)
            }
            Spacer(Modifier.height(AppDimens.spaceSm))
        }
    }

    if (confirmCreate) {
        CreateProjectConfirmDialog(
            converting = converting,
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
            Text("🎮", style = MaterialTheme.typography.displaySmall)
            Text("Laboratorio", style = MaterialTheme.typography.headlineMedium)
            Text(
                "Una decisión cada vez. Elige, combina y construye hasta tener una estructura narrativa que puedas convertir en un proyecto.",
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
private fun GuideNavBar(
    session: GuideSession,
    converting: Boolean,
    canCreate: Boolean,
    onBack: () -> Unit,
    onContinue: () -> Unit,
    onCreate: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = AppDimens.spaceMd, vertical = AppDimens.spaceSm),
        horizontalArrangement = Arrangement.spacedBy(AppDimens.spaceSm)
    ) {
        OutlinedButton(
            onClick = onBack,
            enabled = !converting,
            modifier = Modifier.weight(1f)
        ) {
            Text("Atrás")
        }
        if (session.canContinue) {
            Button(onClick = onContinue, modifier = Modifier.weight(1f)) {
                Text("Continuar")
            }
        } else if (session.current.isSummary) {
            Button(
                onClick = onCreate,
                enabled = canCreate,
                modifier = Modifier.weight(1f)
            ) {
                Text(if (converting) "Creando…" else "🚀 Crear")
            }
        } else {
            Spacer(Modifier.weight(1f))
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
    GuideOptionalNote()
    GuideFieldBlock(
        session = session,
        field = field,
        viewModel = viewModel,
        question = step.question,
        helper = step.helper
    )
}

@Composable
private fun GuideFieldBlock(
    session: GuideSession,
    field: GuideFieldDef,
    viewModel: ScriptGuideViewModel,
    question: String = field.label,
    helper: String = field.helper
) {
    val answer = ScriptGuide.answerOf(session, field.id)
    Column(verticalArrangement = Arrangement.spacedBy(AppDimens.spaceSm)) {
        SectionLabel(question)
        field.selectionModeHint?.let { hint ->
            Text(
                hint,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        GuideFieldHelper(helper)
        GuideHelperQuestions(field.helperQuestions)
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
                    minLines = field.minLines
                )
            }
            GuideFieldType.SINGLE_SELECT,
            GuideFieldType.MULTI_SELECT,
            GuideFieldType.SELECT_PLUS_TEXT -> {
                ChoiceBank(
                    session = session,
                    field = field,
                    answer = answer,
                    onSelect = { viewModel.select(field.id, it) },
                    onCustomText = { viewModel.setCustomText(field.id, it) },
                    onCustomDescription = { viewModel.setCustomDescription(field.id, it) }
                )
                if (field.type == GuideFieldType.SELECT_PLUS_TEXT &&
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
    onSelect: (String) -> Unit,
    onCustomText: (String) -> Unit,
    onCustomDescription: (String) -> Unit = {}
) {
    val bankId = field.bankId
    val choices = bankId?.let { GuideContent.bank(it) }.orEmpty()
    var query by rememberSaveable(field.id) { mutableStateOf("") }
    var showSecondary by rememberSaveable(field.id) { mutableStateOf(false) }
    var showRest by rememberSaveable(field.id) { mutableStateOf(false) }
    val context = remember(session) { NarrativeContext.from(session) }
    val ranked = remember(context, bankId, field.id, choices) {
        if (bankId == null) emptyList()
        else NarrativeCompatibility.rank(context, choices, bankId, field)
    }
    val sections = remember(ranked, context) {
        GuideChoicePresentation.sections(ranked, context)
    }
    val searching = query.isNotBlank()
    val visible = if (searching) choices.filter { GuideContent.matches(it, query) } else choices
    val showSearch = choices.size >= field.searchFrom
    val catalogSelected = if (field.type == GuideFieldType.MULTI_SELECT) {
        answer.selectedIds
    } else {
        answer.selectedIds.filter { !answer.usesCustom }
    }
    Column(verticalArrangement = Arrangement.spacedBy(AppDimens.spaceSm)) {
        if (showSearch) {
            GuideSearchField(
                value = query,
                onValueChange = { query = it },
                hint = field.searchHint.ifBlank { "Buscar…" }
            )
        }
        if (searching && visible.isEmpty()) {
            Text(
                "Ninguna opción coincide. Puedes escribir la tuya.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (searching) {
            CatalogGroups(
                choices = visible,
                field = field,
                answer = answer,
                onSelect = onSelect,
                showSearch = showSearch
            )
        } else if (sections.showRecommendations) {
            RankedChoiceSections(
                ranked = ranked,
                sections = sections,
                selectedIds = catalogSelected,
                field = field,
                answer = answer,
                showSecondary = showSecondary,
                showRest = showRest,
                onToggleSecondary = { showSecondary = !showSecondary },
                onToggleRest = { showRest = !showRest },
                onSelect = onSelect
            )
        } else {
            CatalogGroups(
                choices = visible,
                field = field,
                answer = answer,
                onSelect = onSelect,
                showSearch = showSearch
            )
        }
        if (field.customAllowed) {
            GuideChoiceCard(
                choice = GuideChoice(
                    id = GuideIds.CUSTOM,
                    icon = "✏️",
                    title = field.customTitle,
                    description = "Mi propia opción. Se guarda en el resumen."
                ),
                selected = answer.usesCustom,
                onClick = { onSelect(GuideIds.CUSTOM) }
            )
            if (answer.usesCustom) {
                GuideCustomField(
                    value = answer.customText,
                    onValueChange = onCustomText,
                    label = "Mi propia opción",
                    hint = field.customHint
                )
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
private fun CatalogGroups(
    choices: List<GuideChoice>,
    field: GuideFieldDef,
    answer: GuideAnswer,
    onSelect: (String) -> Unit,
    showSearch: Boolean
) {
    val groups = GuideContent.grouped(choices)
    groups.forEach { (category, items) ->
        if (category.isNotBlank() && (groups.size > 1 || showSearch)) {
            SectionLabel(category)
        }
        items.forEach { choice ->
            GuideChoiceCard(
                choice = choice,
                selected = isChoiceSelected(field, answer, choice.id),
                onClick = { onSelect(choice.id) }
            )
        }
    }
}

@Composable
private fun RankedChoiceSections(
    ranked: List<RankedChoice>,
    sections: RankedSections,
    selectedIds: Collection<String>,
    field: GuideFieldDef,
    answer: GuideAnswer,
    showSecondary: Boolean,
    showRest: Boolean,
    onToggleSecondary: () -> Unit,
    onToggleRest: () -> Unit,
    onSelect: (String) -> Unit
) {
    val selectedSet = selectedIds.toSet()
    val pinned = GuideChoicePresentation.selectedRows(ranked, selectedIds)
    if (pinned.isNotEmpty()) {
        SectionLabel("Ya elegidas")
        pinned.forEach { row ->
            RankedGuideCard(row, field, answer, onSelect)
        }
    }
    val priority = GuideChoicePresentation.minusSelected(sections.priority, selectedSet)
    if (priority.isNotEmpty()) {
        SectionLabel("✨ Encajan especialmente bien")
        Text(
            "Según lo que ya construyes. El resto sigue disponible.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        priority.forEach { row ->
            RankedGuideCard(row, field, answer, onSelect)
        }
    }
    if (sections.secondary.isNotEmpty()) {
        TextButton(onClick = onToggleSecondary) {
            Text(
                if (showSecondary) "Ocultar opciones relacionadas"
                else "🔎 Ver más opciones relacionadas"
            )
        }
        if (showSecondary) {
            GuideChoicePresentation.minusSelected(sections.secondary, selectedSet).forEach { row ->
                RankedGuideCard(row, field, answer, onSelect)
            }
        }
    }
    if (sections.rest.isNotEmpty()) {
        TextButton(onClick = onToggleRest) {
            Text(
                if (showRest) "Ocultar el resto"
                else "📚 Mostrar todas"
            )
        }
        if (showRest) {
            GuideChoicePresentation.minusSelected(sections.rest, selectedSet).forEach { row ->
                RankedGuideCard(row, field, answer, onSelect)
            }
        }
    }
}

@Composable
private fun RankedGuideCard(
    row: RankedChoice,
    field: GuideFieldDef,
    answer: GuideAnswer,
    onSelect: (String) -> Unit
) {
    GuideChoiceCard(
        choice = row.choice,
        selected = isChoiceSelected(field, answer, row.choice.id),
        onClick = { onSelect(row.choice.id) },
        reason = GuideChoicePresentation.reasonLine(row.reasons)
    )
}

private fun isChoiceSelected(
    field: GuideFieldDef,
    answer: GuideAnswer,
    choiceId: String
): Boolean = if (field.type == GuideFieldType.MULTI_SELECT) {
    choiceId in answer.selectedIds
} else {
    choiceId in answer.selectedIds && !answer.usesCustom
}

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
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Crear proyecto") },
        text = {
            Text("Se creará un nuevo proyecto de StoryVault con la información que has construido.\n\nPodrás modificarlo todo después.")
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
