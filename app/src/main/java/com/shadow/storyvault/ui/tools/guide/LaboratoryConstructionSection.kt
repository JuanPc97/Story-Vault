package com.shadow.storyvault.ui.tools.guide

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.shadow.storyvault.domain.guide.ConstructionOption
import com.shadow.storyvault.domain.guide.ConstructionReveal
import com.shadow.storyvault.domain.guide.GuideChoice
import com.shadow.storyvault.domain.guide.GuideIds
import com.shadow.storyvault.domain.guide.GuideSession
import com.shadow.storyvault.domain.guide.HistoryEntry
import com.shadow.storyvault.domain.guide.LaboratoryExperience
import com.shadow.storyvault.domain.guide.SeatSupport
import com.shadow.storyvault.domain.laboratory.Bind
import com.shadow.storyvault.domain.laboratory.Laboratory
import com.shadow.storyvault.domain.laboratory.LaboratorySpine
import com.shadow.storyvault.domain.laboratory.PlotPointCatalog
import com.shadow.storyvault.domain.laboratory.StoryLedger
import com.shadow.storyvault.domain.narrative.NarrativeContext
import com.shadow.storyvault.domain.narrative.NarrativeSeat
import com.shadow.storyvault.ui.components.SelectableChip
import com.shadow.storyvault.ui.theme.AppDimens

@Composable
fun LaboratoryConstructionSection(
    session: GuideSession,
    viewModel: ScriptGuideViewModel,
    modifier: Modifier = Modifier
) {
    val ledger = remember(session) { Laboratory.currentLedger(session) }
    val decision = remember(session) {
        LaboratoryExperience.constructionDecision(session)
    }
    var reveal by rememberSaveable(session.history.size) { mutableStateOf(ConstructionReveal.PRIMARY) }
    var selectedId by rememberSaveable(session.history.size) { mutableStateOf<String?>(null) }
    var customOpen by rememberSaveable(session.history.size) { mutableStateOf(false) }
    var customDraft by rememberSaveable(session.history.size) { mutableStateOf("") }
    var historyOpen by rememberSaveable { mutableStateOf(false) }
    var changingId by rememberSaveable { mutableStateOf<String?>(null) }
    var reviewingIndex by rememberSaveable { mutableStateOf<Int?>(null) }
    var dismissedSeats by rememberSaveable { mutableStateOf(setOf<String>()) }
    var seatDraft by rememberSaveable { mutableStateOf<String?>(null) }
    var relationPick by rememberSaveable { mutableStateOf("") }
    var wantPick by rememberSaveable { mutableStateOf("") }
    var drafts by remember(session.history.size, session.spineClosed) {
        mutableStateOf<Map<String, Map<String, String>>>(emptyMap())
    }
    var lastHistorySize by remember { mutableIntStateOf(session.history.size) }
    var confirmation by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(session.history.size) {
        if (session.history.size > lastHistorySize) {
            confirmation = session.history.lastOrNull()?.let { LaboratorySpine.historyPrompt(it) }
            selectedId = null
            reveal = ConstructionReveal.PRIMARY
            customOpen = false
            customDraft = ""
        } else if (session.history.size < lastHistorySize) {
            confirmation = null
            selectedId = null
            reveal = ConstructionReveal.PRIMARY
        }
        lastHistorySize = session.history.size
    }

    val visible = LaboratoryExperience.visibleConstructionOptions(decision, reveal)
    val hidden = decision.hiddenCount(reveal)
    val selected = visible.find { it.id == selectedId } ?: decision.allOptions.find { it.id == selectedId }
    val pendingSeats = decision.seats.filter {
        val key = it.suggestion.seat?.name ?: it.suggestion.prompt
        key !in dismissedSeats
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(AppDimens.spaceMd)
    ) {
        Text(
            LaboratoryExperience.storyTitle(session),
            style = MaterialTheme.typography.headlineSmall
        )
        ConstructionHistory(
            session = session,
            ledger = ledger,
            recent = decision.recentThread,
            expanded = historyOpen,
            reviewingIndex = reviewingIndex,
            onToggleExpanded = { historyOpen = !historyOpen },
            onToggleReview = { index ->
                reviewingIndex = if (reviewingIndex == index) null else index
            },
            onApplyBinding = { index, slots ->
                viewModel.replaceHistoryBinding(index, slots)
                reviewingIndex = null
            }
        )
        confirmation?.let { added ->
            Text(
                "✓ Añadido a tu historia",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                added,
                style = MaterialTheme.typography.bodyMedium
            )
        }
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(
                Modifier.padding(AppDimens.spaceMd),
                verticalArrangement = Arrangement.spacedBy(AppDimens.spaceSm)
            ) {
                Text(
                    when {
                        decision.causedByLast -> "Ahora la historia necesita una decisión"
                        decision.openPaths -> "La historia puede seguir por varios caminos"
                        else -> "Ahora"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(decision.prompt.question, style = MaterialTheme.typography.headlineSmall)
                Text(
                    decision.prompt.why,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (session.spineClosed) {
            ClosedSpineCard(onReopen = viewModel::reopenSpine)
        } else {
            Text("Posibilidades", style = MaterialTheme.typography.titleSmall)
            ConstructionOptions(
                session = session,
                decisionSize = decision.allOptions.size,
                visible = visible,
                selectedId = selectedId,
                hidden = hidden,
                reveal = reveal,
                drafts = drafts,
                changingId = changingId,
                onSelect = { id ->
                    selectedId = if (selectedId == id) selectedId else id
                    changingId = null
                },
                onRevealMore = {
                    reveal = when (reveal) {
                        ConstructionReveal.PRIMARY ->
                            if (decision.more.isNotEmpty()) ConstructionReveal.MORE
                            else ConstructionReveal.ALL
                        ConstructionReveal.MORE -> ConstructionReveal.ALL
                        ConstructionReveal.ALL -> ConstructionReveal.ALL
                    }
                },
                onToggleChange = { changingId = if (changingId == it) null else it },
                onPick = { pointId, slot, entityId ->
                    val current = drafts[pointId]
                        ?: selected?.offer?.bind?.assignment.orEmpty()
                    drafts = drafts + (pointId to LaboratorySpine.withPicked(current, slot, entityId))
                },
                onContinue = {
                    val option = selected ?: return@ConstructionOptions
                    val assignment = drafts[option.id] ?: option.offer.bind.assignment
                    viewModel.acceptPlotPoint(option.id, assignment)
                }
            )
            if (customOpen) {
                CustomEventCard(
                    draft = customDraft,
                    onDraft = { customDraft = it },
                    onAdd = {
                        viewModel.acceptCustom(customDraft.trim())
                    }
                )
            } else {
                TextButton(
                    onClick = { customOpen = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Crear la mía")
                }
            }
        }
        if (seatDraft == null) {
            pendingSeats.forEach { support ->
                SeatSupportCard(
                    support = support,
                    onCreate = {
                        seatDraft = support.suggestion.seat?.name ?: support.suggestion.prompt
                        relationPick = ""
                        wantPick = ""
                    },
                    onSkip = {
                        dismissedSeats = dismissedSeats +
                            (support.suggestion.seat?.name ?: support.suggestion.prompt)
                    }
                )
            }
        } else {
            val seat = pendingSeats.firstOrNull {
                (it.suggestion.seat?.name ?: it.suggestion.prompt) == seatDraft
            }?.suggestion?.seat
            SeatMicroForm(
                seat = seat,
                relation = relationPick,
                want = wantPick,
                onRelation = { relationPick = it },
                onWant = { wantPick = it },
                onConfirm = { choiceId ->
                    viewModel.addSeatCharacter(choiceId, relationPick, wantPick)
                    dismissedSeats = dismissedSeats + seatDraft.orEmpty()
                    seatDraft = null
                    relationPick = ""
                    wantPick = ""
                },
                onCancel = { seatDraft = null }
            )
        }
    }
}

@Composable
private fun ConstructionOptions(
    session: GuideSession,
    decisionSize: Int,
    visible: List<ConstructionOption>,
    selectedId: String?,
    hidden: Int,
    reveal: ConstructionReveal,
    drafts: Map<String, Map<String, String>>,
    changingId: String?,
    onSelect: (String) -> Unit,
    onRevealMore: () -> Unit,
    onToggleChange: (String) -> Unit,
    onPick: (String, String, String) -> Unit,
    onContinue: () -> Unit
) {
    when {
        decisionSize == 0 -> {
            Text("No hay una propuesta disponible para este punto", style = MaterialTheme.typography.titleMedium)
            Text(
                "Puedes escribir la tuya, deshacer o revisar la historia.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        decisionSize == 1 -> {
            Text("Una posibilidad disponible", style = MaterialTheme.typography.titleSmall)
            EventMosaic(visible, selectedId, onSelect)
            Text(
                "No hay más posibilidades compatibles con lo construido hasta ahora.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        else -> {
            EventMosaic(visible, selectedId, onSelect)
            if (hidden > 0 && reveal != ConstructionReveal.ALL) {
                OutlinedButton(
                    onClick = onRevealMore,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Ver más opciones")
                }
            }
        }
    }
    val selected = visible.find { it.id == selectedId }
    if (selected != null) {
        val assignment = drafts[selected.id] ?: selected.offer.bind.assignment
        val canChoose = Laboratory.assignmentHolds(session, selected.offer.point, assignment)
        if (changingId == selected.id) {
            BindingPicker(
                offer = selected,
                assignment = assignment,
                onPick = { slot, entityId -> onPick(selected.id, slot, entityId) }
            )
        }
        Button(
            onClick = onContinue,
            enabled = canChoose,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (decisionSize == 1) "Elegir esta" else "Continuar")
        }
        if (selected.offer.bind.slots.any { it.candidates.size > 1 }) {
            TextButton(onClick = { onToggleChange(selected.id) }) {
                Text(if (changingId == selected.id) "Listo" else "Cambiar personajes")
            }
        }
    }
}

@Composable
private fun EventMosaic(
    options: List<ConstructionOption>,
    selectedId: String?,
    onSelect: (String) -> Unit
) {
    val items = options.map { option ->
        LaboratoryMosaicItem.Choice(
            GuideChoice(
                id = option.id,
                icon = "",
                title = option.title,
                description = option.explanation
            )
        )
    }
    LaboratoryMosaic(
        items = items,
        selectedChoiceIds = listOfNotNull(selectedId),
        customSelected = false,
        onChoiceClick = onSelect,
        onCustomClick = {},
        tileHeight = 148.dp
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BindingPicker(
    offer: ConstructionOption,
    assignment: Map<String, String>,
    onPick: (String, String) -> Unit
) {
    offer.offer.point.slots.forEach { slot ->
        val options = offer.offer.bind.slots.find { it.name == slot.name }?.candidates.orEmpty()
        if (options.size > 1) {
            Text(LaboratorySpine.slotLabel(slot), style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(AppDimens.spaceXs)) {
                options.forEach { entity ->
                    val usedElsewhere = assignment.any { it.key != slot.name && it.value == entity.id }
                    SelectableChip(
                        selected = assignment[slot.name] == entity.id,
                        onClick = { onPick(slot.name, entity.id) },
                        label = entity.label,
                        enabled = !usedElsewhere || assignment[slot.name] == entity.id
                    )
                }
            }
        }
    }
}

@Composable
private fun ClosedSpineCard(onReopen: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            Modifier.padding(AppDimens.spaceMd),
            verticalArrangement = Arrangement.spacedBy(AppDimens.spaceSm)
        ) {
            Text(
                "Has dejado de recibir nuevas direcciones. La historia no está terminada.",
                style = MaterialTheme.typography.bodyMedium
            )
            Button(onClick = onReopen, modifier = Modifier.fillMaxWidth()) {
                Text("Seguir construyendo")
            }
        }
    }
}

@Composable
private fun CustomEventCard(
    draft: String,
    onDraft: (String) -> Unit,
    onAdd: () -> Unit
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
            Text("¿Qué ocurre en tu historia?", style = MaterialTheme.typography.titleMedium)
            GuideTextField(
                value = draft,
                onValueChange = onDraft,
                label = "Qué ocurre",
                hint = "Escribe el acontecimiento que quieres añadir.",
                minLines = 2
            )
            Button(
                onClick = onAdd,
                enabled = draft.trim().isNotEmpty(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Añadir a la historia")
            }
        }
    }
}

@Composable
private fun ConstructionHistory(
    session: GuideSession,
    ledger: StoryLedger,
    recent: List<String>,
    expanded: Boolean,
    reviewingIndex: Int?,
    onToggleExpanded: () -> Unit,
    onToggleReview: (Int) -> Unit,
    onApplyBinding: (Int, Map<String, String>) -> Unit
) {
    if (session.history.isEmpty()) return
    val startIndex = session.history.size - recent.size
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(Modifier.padding(horizontal = AppDimens.spaceSm, vertical = AppDimens.spaceXs)) {
            TextButton(onClick = onToggleExpanded, modifier = Modifier.fillMaxWidth()) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Tu historia", style = MaterialTheme.typography.titleSmall)
                    Icon(
                        if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                        contentDescription = if (expanded) "Ocultar" else "Mostrar"
                    )
                }
            }
            if (!expanded) {
                Column(
                    Modifier.padding(start = AppDimens.spaceXs, bottom = AppDimens.spaceXs),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    recent.forEachIndexed { offset, line ->
                        val number = startIndex + offset + 1
                        Text(
                            "$number  $line",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2
                        )
                    }
                }
            }
            AnimatedVisibility(visible = expanded) {
                Column(
                    Modifier.padding(start = AppDimens.spaceXs, bottom = AppDimens.spaceSm),
                    verticalArrangement = Arrangement.spacedBy(AppDimens.spaceSm)
                ) {
                    session.history.forEachIndexed { index, entry ->
                        HistoryEntryCard(
                            session = session,
                            ledger = ledger,
                            entry = entry,
                            index = index,
                            reviewing = reviewingIndex == index,
                            onToggleReview = { onToggleReview(index) },
                            onApplyBinding = { onApplyBinding(index, it) }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HistoryEntryCard(
    session: GuideSession,
    ledger: StoryLedger,
    entry: HistoryEntry,
    index: Int,
    reviewing: Boolean,
    onToggleReview: () -> Unit,
    onApplyBinding: (Map<String, String>) -> Unit
) {
    val context = remember(session) { NarrativeContext.from(session) }
    val point = PlotPointCatalog.find(entry.plotPointId)
    Column(verticalArrangement = Arrangement.spacedBy(AppDimens.spaceXxs)) {
        Text(
            "${index + 1}  ${LaboratorySpine.historyPrompt(entry)}",
            style = MaterialTheme.typography.bodyMedium
        )
        if (entry.needsReview) {
            Text(
                "Esta decisión necesita revisión porque las circunstancias de la historia han cambiado.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
            TextButton(onClick = onToggleReview) {
                Text(if (reviewing) "Cerrar" else "Revisar")
            }
            if (reviewing && point != null) {
                val bind = remember(session, point.id) { Bind.bind(point, ledger, context) }
                if (bind.complete) {
                    var assignment by remember(bind.assignment) { mutableStateOf(bind.assignment) }
                    point.slots.forEach { slot ->
                        val options = bind.slots.find { it.name == slot.name }?.candidates.orEmpty()
                        if (options.size > 1) {
                            Text(LaboratorySpine.slotLabel(slot), style = MaterialTheme.typography.labelLarge)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(AppDimens.spaceXs)) {
                                options.forEach { entity ->
                                    val usedElsewhere = assignment.any { it.key != slot.name && it.value == entity.id }
                                    SelectableChip(
                                        selected = assignment[slot.name] == entity.id,
                                        onClick = {
                                            assignment = LaboratorySpine.withPicked(assignment, slot.name, entity.id)
                                        },
                                        label = entity.label,
                                        enabled = !usedElsewhere || assignment[slot.name] == entity.id
                                    )
                                }
                            }
                        }
                    }
                    Button(
                        onClick = { onApplyBinding(assignment) },
                        enabled = Bind.bindingValid(point, ledger, assignment),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Guardar este elenco")
                    }
                }
            }
        }
    }
}

@Composable
private fun SeatSupportCard(
    support: SeatSupport,
    onCreate: () -> Unit,
    onSkip: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            Modifier.padding(AppDimens.spaceMd),
            verticalArrangement = Arrangement.spacedBy(AppDimens.spaceSm)
        ) {
            Text("Puede ayudarte un personaje", style = MaterialTheme.typography.labelLarge)
            Text(support.title, style = MaterialTheme.typography.titleMedium)
            Text(support.body, style = MaterialTheme.typography.bodyMedium)
            OutlinedButton(onClick = onCreate, modifier = Modifier.fillMaxWidth()) {
                Text("Añadir personaje")
            }
            TextButton(onClick = onSkip, modifier = Modifier.fillMaxWidth()) {
                Text("Continuar sin añadir")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SeatMicroForm(
    seat: NarrativeSeat?,
    relation: String,
    want: String,
    onRelation: (String) -> Unit,
    onWant: (String) -> Unit,
    onConfirm: (String) -> Unit,
    onCancel: () -> Unit
) {
    val choices = remember(seat) {
        seat?.let { LaboratoryExperience.neededChoicesFor(it) }.orEmpty()
            .take(LaboratoryExperience.PRIMARY_LIMIT)
    }
    var picked by rememberSaveable { mutableStateOf("") }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            Modifier.padding(AppDimens.spaceMd),
            verticalArrangement = Arrangement.spacedBy(AppDimens.spaceSm)
        ) {
            Text("¿Qué relación tiene con el protagonista?", style = MaterialTheme.typography.titleMedium)
            if (choices.isNotEmpty() && picked.isBlank()) {
                choices.forEach { choice ->
                    GuideChoiceCard(
                        choice = choice,
                        selected = false,
                        onClick = { picked = choice.id }
                    )
                }
                TextButton(onClick = { picked = GuideIds.CUSTOM }) {
                    Text("Crear la mía")
                }
            } else {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(AppDimens.spaceXs)) {
                    LaboratoryExperience.relationOptions.forEach { option ->
                        SelectableChip(
                            selected = relation == option,
                            onClick = { onRelation(option) },
                            label = option
                        )
                    }
                }
                Text("¿Qué quiere de él?", style = MaterialTheme.typography.titleMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(AppDimens.spaceXs)) {
                    LaboratoryExperience.wantOptions.forEach { option ->
                        SelectableChip(
                            selected = want == option,
                            onClick = { onWant(option) },
                            label = option
                        )
                    }
                }
                Button(
                    onClick = { onConfirm(picked.ifBlank { GuideIds.CUSTOM }) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Añadir y seguir en esta decisión")
                }
            }
            TextButton(onClick = onCancel, modifier = Modifier.fillMaxWidth()) {
                Text("Cancelar")
            }
        }
    }
}
