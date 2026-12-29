package com.shadow.storyvault.ui.tools.guide

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.shadow.storyvault.domain.guide.GuideConversion
import com.shadow.storyvault.domain.guide.GuideSession
import com.shadow.storyvault.domain.guide.LaboratoryExperience
import com.shadow.storyvault.domain.guide.StoryAct
import com.shadow.storyvault.domain.guide.StoryOutlineBuilder
import com.shadow.storyvault.domain.guide.StoryOutlineEntry
import com.shadow.storyvault.domain.guide.StructuralNote
import com.shadow.storyvault.domain.guide.StructuralNoteKind
import com.shadow.storyvault.ui.theme.AppDimens

@Composable
fun LaboratoryReviewSection(
    session: GuideSession,
    viewModel: ScriptGuideViewModel,
    converting: Boolean,
    convertError: String?,
    canCreate: Boolean,
    onCreate: () -> Unit,
    modifier: Modifier = Modifier
) {
    val outline = remember(session) { LaboratoryExperience.storyOutline(session) }
    val foundation = remember(session) { LaboratoryExperience.foundationSummary(session) }
    val draft = remember(session) { GuideConversion.toDraft(session) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(AppDimens.spaceMd)
    ) {
        Text("Tu historia", style = MaterialTheme.typography.headlineSmall)
        Text("Fundación", style = MaterialTheme.typography.titleMedium)
        if (foundation.isEmpty()) {
            Text(
                "Todavía no hay una base escrita.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            foundation.forEach { line ->
                ReviewLineCard(
                    label = line.label,
                    value = line.value,
                    action = "Editar",
                    onAction = viewModel::goToFoundation
                )
            }
        }
        outline.acts.forEach { act ->
            ActMapCard(act = act)
        }
        StructureNotesCard(
            notes = outline.structuralNotes,
            complete = outline.isStructurallyComplete,
            onBuild = viewModel::goToConstruction
        )
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(
                Modifier.padding(AppDimens.spaceMd),
                verticalArrangement = Arrangement.spacedBy(AppDimens.spaceSm)
            ) {
                Text("Crear proyecto", style = MaterialTheme.typography.titleMedium)
                Text(
                    buildString {
                        append(draft.projectName)
                        append("  ·  ")
                        append(draft.characterCount)
                        append(" personajes")
                        append("  ·  ")
                        append(draft.eventCount)
                        append(" acontecimientos")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = onCreate,
                    enabled = canCreate,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (converting) "Creando…" else "Crear proyecto")
                }
                if (!outline.isStructurallyComplete && draft.conversionAvailable) {
                    Text(
                        "Tu historia todavía tiene partes estructurales sin desarrollar.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (!draft.conversionAvailable) {
                    Text(
                        "Añade un título, un protagonista o algún acontecimiento para crear el proyecto.",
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
}

@Composable
private fun ActMapCard(
    act: StoryAct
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
            Text(act.title, style = MaterialTheme.typography.titleMedium)
            Text(
                act.subtitle,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (act.entries.isEmpty()) {
                Text(
                    "Todavía no hay acontecimientos aquí.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                act.entries.forEach { entry ->
                    OutlineEventRow(entry = entry)
                }
            }
        }
    }
}

@Composable
private fun OutlineEventRow(
    entry: StoryOutlineEntry
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(AppDimens.spaceSm)
    ) {
        Text(
            (entry.historyIndex + 1).toString().padStart(2, '0'),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary
        )
        Column(Modifier.weight(1f)) {
            Text(entry.title, style = MaterialTheme.typography.bodyLarge)
            Text(
                StoryOutlineBuilder.roleLabel(entry.role),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun StructureNotesCard(
    notes: List<StructuralNote>,
    complete: Boolean,
    onBuild: () -> Unit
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
            Text("Estructura detectada", style = MaterialTheme.typography.titleMedium)
            notes.forEach { note ->
                val mark = if (note.kind == StructuralNoteKind.PRESENT) "✓" else "⚠"
                Text(
                    "$mark  ${note.text}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (note.kind == StructuralNoteKind.MISSING) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                )
            }
            if (!complete) {
                OutlinedButton(
                    onClick = onBuild,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Seguir construyendo")
                }
            }
        }
    }
}

@Composable
private fun ReviewLineCard(
    label: String,
    value: String,
    action: String,
    onAction: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(Modifier.padding(AppDimens.spaceMd)) {
            Text(
                label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(value, style = MaterialTheme.typography.bodyLarge)
            TextButton(onClick = onAction) { Text(action) }
        }
    }
}
