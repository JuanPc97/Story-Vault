package com.shadow.storyvault.ui.tools.guide

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.shadow.storyvault.domain.guide.GuideSession
import com.shadow.storyvault.domain.guide.HistoryEntry
import com.shadow.storyvault.domain.laboratory.Bind
import com.shadow.storyvault.domain.laboratory.Laboratory
import com.shadow.storyvault.domain.laboratory.LaboratorySpine
import com.shadow.storyvault.domain.laboratory.OfferedPlotPoint
import com.shadow.storyvault.domain.laboratory.PlotPointCatalog
import com.shadow.storyvault.domain.laboratory.StoryLedger
import com.shadow.storyvault.domain.narrative.NarrativeContext
import com.shadow.storyvault.ui.components.SectionLabel
import com.shadow.storyvault.ui.components.SelectableChip
import com.shadow.storyvault.ui.theme.AppDimens

@Composable
fun LaboratorySpineSection(
    session: GuideSession,
    viewModel: ScriptGuideViewModel,
    modifier: Modifier = Modifier
) {
    if (!LaboratorySpine.visible(session)) return
    val ledger = remember(session) { Laboratory.currentLedger(session) }
    val offers = remember(session) { Laboratory.offeredPlotPoints(session) }
    val suggestions = remember(session) { Laboratory.suggest(session) }
    var customOpen by rememberSaveable { mutableStateOf(false) }
    var customDraft by rememberSaveable { mutableStateOf("") }
    var changingId by rememberSaveable { mutableStateOf<String?>(null) }
    var reviewingIndex by rememberSaveable { mutableStateOf<Int?>(null) }
    var drafts by remember(session.history.size, session.spineClosed) {
        mutableStateOf<Map<String, Map<String, String>>>(emptyMap())
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(AppDimens.spaceMd)
    ) {
        Text(
            "Una posibilidad para tu historia",
            style = MaterialTheme.typography.titleMedium
        )
        Text(
            "¿Qué te parece esta dirección? Elige solo si te inspira. Puedes seguir sin elegir ninguna.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (session.history.isNotEmpty()) {
            HistoryBlock(
                session = session,
                ledger = ledger,
                reviewingIndex = reviewingIndex,
                onToggleReview = { index ->
                    reviewingIndex = if (reviewingIndex == index) null else index
                },
                onApplyBinding = { index, slots ->
                    viewModel.replaceHistoryBinding(index, slots)
                    reviewingIndex = null
                },
                onReviewCast = {
                    val seat = suggestions.firstOrNull()?.seat
                    if (seat != null) viewModel.followMissingSeat(seat)
                    else viewModel.goToCharacters()
                }
            )
        }
        if (session.history.isNotEmpty()) {
            TextButton(
                onClick = viewModel::undoNarrative,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Deshacer la última dirección")
            }
        }
        if (session.spineClosed) {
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
                        "Por ahora es suficiente. La historia no está terminada: solo dejas de recibir nuevas direcciones.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Button(
                        onClick = viewModel::reopenSpine,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Seguir desarrollando")
                    }
                }
            }
        } else {
            if (offers.isEmpty()) {
                Text(
                    "Por ahora no hay una dirección clara que encaje con lo que has construido. Puedes escribir la tuya o seguir tomando decisiones.",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            offers.forEach { offer ->
                val assignment = drafts[offer.point.id] ?: offer.bind.assignment
                PlotPointOfferCard(
                    session = session,
                    offer = offer,
                    assignment = assignment,
                    changing = changingId == offer.point.id,
                    onToggleChange = {
                        changingId = if (changingId == offer.point.id) null else offer.point.id
                    },
                    onPick = { slot, entityId ->
                        drafts = drafts + (offer.point.id to LaboratorySpine.withPicked(assignment, slot, entityId))
                    },
                    onChoose = {
                        viewModel.acceptPlotPoint(offer.point.id, assignment)
                        changingId = null
                    }
                )
            }
            suggestions.forEach { suggestion ->
                SuggestionCard(
                    text = LaboratorySpine.suggestionText(suggestion),
                    onFollow = {
                        val seat = suggestion.seat ?: return@SuggestionCard
                        viewModel.followMissingSeat(seat)
                    }
                )
            }
            if (customOpen) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(
                        Modifier.padding(AppDimens.spaceMd),
                        verticalArrangement = Arrangement.spacedBy(AppDimens.spaceSm)
                    ) {
                        Text("Tu propia dirección", style = MaterialTheme.typography.titleMedium)
                        GuideTextField(
                            value = customDraft,
                            onValueChange = { customDraft = it },
                            label = "Qué ocurre",
                            hint = "Una escena, un giro o una decisión que quieres explorar.",
                            minLines = 3
                        )
                        Button(
                            onClick = {
                                viewModel.acceptCustom(customDraft.trim())
                                customDraft = ""
                                customOpen = false
                            },
                            enabled = customDraft.trim().isNotEmpty(),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Guardar esta dirección")
                        }
                    }
                }
            } else {
                OutlinedButton(
                    onClick = { customOpen = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Personalizar")
                }
            }
            OutlinedButton(
                onClick = viewModel::closeSpine,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Ya es suficiente")
            }
        }
    }
}

@Composable
private fun HistoryBlock(
    session: GuideSession,
    ledger: StoryLedger,
    reviewingIndex: Int?,
    onToggleReview: (Int) -> Unit,
    onApplyBinding: (Int, Map<String, String>) -> Unit,
    onReviewCast: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(AppDimens.spaceSm)) {
        SectionLabel("Lo que ya hemos construido")
        session.history.forEachIndexed { index, entry ->
            HistoryEntryCard(
                session = session,
                ledger = ledger,
                entry = entry,
                reviewing = reviewingIndex == index,
                onToggleReview = { onToggleReview(index) },
                onApplyBinding = { onApplyBinding(index, it) },
                onReviewCast = onReviewCast
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HistoryEntryCard(
    session: GuideSession,
    ledger: StoryLedger,
    entry: HistoryEntry,
    reviewing: Boolean,
    onToggleReview: () -> Unit,
    onApplyBinding: (Map<String, String>) -> Unit,
    onReviewCast: () -> Unit
) {
    val context = remember(session) { NarrativeContext.from(session) }
    val point = PlotPointCatalog.find(entry.plotPointId)
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            Modifier.padding(AppDimens.spaceMd),
            verticalArrangement = Arrangement.spacedBy(AppDimens.spaceSm)
        ) {
            Text(LaboratorySpine.historyPrompt(entry), style = MaterialTheme.typography.titleMedium)
            val people = LaboratorySpine.participantLabels(entry, ledger)
            if (people.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(AppDimens.spaceXs)) {
                    people.forEach { label ->
                        Text(
                            label,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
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
                    } else {
                        OutlinedButton(onClick = onReviewCast, modifier = Modifier.fillMaxWidth()) {
                            Text("Revisar el elenco")
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlotPointOfferCard(
    session: GuideSession,
    offer: OfferedPlotPoint,
    assignment: Map<String, String>,
    changing: Boolean,
    onToggleChange: () -> Unit,
    onPick: (String, String) -> Unit,
    onChoose: () -> Unit
) {
    val ledger = remember(session) { Laboratory.currentLedger(session) }
    val canChoose = Laboratory.assignmentHolds(session, offer.point, assignment)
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
                LaboratorySpine.stageLabel(offer.point.stage),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Text(offer.point.prompt, style = MaterialTheme.typography.titleMedium)
            Text(
                "Personajes implicados",
                style = MaterialTheme.typography.labelLarge
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(AppDimens.spaceXs)) {
                offer.point.slots.forEach { slot ->
                    val id = assignment[slot.name]
                    val label = id?.let { ledger.entity(it)?.label } ?: LaboratorySpine.slotLabel(slot)
                    Text(
                        "${LaboratorySpine.slotLabel(slot)}: $label",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (changing) {
                offer.point.slots.forEach { slot ->
                    val options = offer.bind.slots.find { it.name == slot.name }?.candidates.orEmpty()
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
            Button(
                onClick = onChoose,
                enabled = canChoose,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Elegir")
            }
            if (offer.bind.slots.any { it.candidates.size > 1 }) {
                TextButton(onClick = onToggleChange) {
                    Text(if (changing) "Listo" else "Cambiar personajes")
                }
            }
        }
    }
}

@Composable
private fun SuggestionCard(
    text: String,
    onFollow: () -> Unit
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
            Text(text, style = MaterialTheme.typography.bodyMedium)
            OutlinedButton(onClick = onFollow, modifier = Modifier.fillMaxWidth()) {
                Text("Definir a esa persona")
            }
        }
    }
}
