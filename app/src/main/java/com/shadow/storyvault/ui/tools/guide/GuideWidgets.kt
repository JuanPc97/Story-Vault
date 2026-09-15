package com.shadow.storyvault.ui.tools.guide

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.shadow.storyvault.domain.guide.GuideChoice
import com.shadow.storyvault.domain.guide.GuideIds
import com.shadow.storyvault.domain.guide.GuideSession
import com.shadow.storyvault.domain.guide.LaboratoryFlow
import com.shadow.storyvault.domain.guide.ScriptGuide
import com.shadow.storyvault.domain.guide.SnapshotChip
import com.shadow.storyvault.ui.components.keepVisibleOnFocus
import com.shadow.storyvault.ui.theme.AppDimens

@Composable
fun GuideProgressHeader(
    session: GuideSession,
    modifier: Modifier = Modifier
) {
    val step = LaboratoryFlow.current(session)
    val stage = step.stage ?: session.current
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(AppDimens.spaceXs)) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "${stage.emoji}  ${stage.label}",
                style = MaterialTheme.typography.titleSmall
            )
            Text(
                "${session.progressNumber} / ${session.progressTotal}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        LinearProgressIndicator(
            progress = { session.progressFraction },
            modifier = Modifier.fillMaxWidth()
        )
        Text(
            "Paso ${session.progressNumber} de ${session.progressTotal}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@Composable
fun StorySnapshotCard(
    session: GuideSession,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val chips = ScriptGuide.snapshot(session)
    if (chips.isEmpty()) return
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(Modifier.padding(horizontal = AppDimens.spaceSm, vertical = AppDimens.spaceXs)) {
            TextButton(onClick = onToggle, modifier = Modifier.fillMaxWidth()) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Tu historia", style = MaterialTheme.typography.titleSmall)
                    Icon(
                        if (session.snapshotExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                        contentDescription = if (session.snapshotExpanded) "Ocultar" else "Mostrar"
                    )
                }
            }
            if (!session.snapshotExpanded) {
                Text(
                    chips.joinToString("   ") { "${it.icon} ${it.label}" },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    modifier = Modifier.padding(start = AppDimens.spaceXs, bottom = AppDimens.spaceXs)
                )
            }
            AnimatedVisibility(visible = session.snapshotExpanded) {
                Column(
                    Modifier.padding(start = AppDimens.spaceXs, bottom = AppDimens.spaceSm),
                    verticalArrangement = Arrangement.spacedBy(AppDimens.spaceXxs)
                ) {
                    chips.forEach { chip ->
                        SnapshotLine(chip)
                    }
                }
            }
        }
    }
}

@Composable
private fun SnapshotLine(chip: SnapshotChip) {
    Text(
        "${chip.icon}  ${chip.label}",
        style = MaterialTheme.typography.bodyMedium
    )
}

@Composable
fun GuideChoiceCard(
    choice: GuideChoice,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    reason: String? = null
) {
    val colors = MaterialTheme.colorScheme
    val container = if (selected) colors.primaryContainer else colors.surface
    val content = if (selected) colors.onPrimaryContainer else colors.onSurface
    val border = if (selected) colors.primary else colors.outlineVariant
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(AppDimens.radiusMd),
        color = container,
        contentColor = content,
        border = BorderStroke(if (selected) 2.dp else 1.dp, border),
        tonalElevation = if (selected) 0.dp else 1.dp
    ) {
        Row(
            Modifier.padding(AppDimens.spaceMd),
            horizontalArrangement = Arrangement.spacedBy(AppDimens.spaceSm),
            verticalAlignment = Alignment.Top
        ) {
            Text(choice.icon, style = MaterialTheme.typography.titleLarge)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(choice.title, style = MaterialTheme.typography.titleMedium, color = content)
                Text(
                    choice.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (selected) content.copy(alpha = 0.85f) else colors.onSurfaceVariant
                )
                if (!reason.isNullOrBlank()) {
                    Text(
                        reason,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant
                    )
                }
            }
            if (selected) {
                Icon(
                    Icons.Outlined.Check,
                    contentDescription = "Seleccionado",
                    modifier = Modifier.size(20.dp),
                    tint = content
                )
            }
        }
    }
}

@Composable
fun GuideCustomField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String = "Mi propia opción",
    hint: String = "Escribe tu propia idea...",
    minLines: Int = 2
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier
            .fillMaxWidth()
            .keepVisibleOnFocus(),
        label = { Text(label) },
        placeholder = { Text(hint) },
        minLines = minLines
    )
}

@Composable
fun GuideFieldHelper(
    text: String,
    modifier: Modifier = Modifier
) {
    if (text.isBlank()) return
    Text(
        text,
        modifier = modifier,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
fun GuideHelperQuestions(
    questions: List<String>,
    modifier: Modifier = Modifier
) {
    if (questions.isEmpty()) return
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(AppDimens.spaceXxs)
    ) {
        Text(
            "Si te ayuda, puedes preguntarte:",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        questions.forEach { question ->
            Text(
                "· $question",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun GuideThemeReminder(
    session: GuideSession,
    modifier: Modifier = Modifier
) {
    if (LaboratoryFlow.current(session).fieldId == GuideIds.IDEA_THEMES) return
    val reminder = ScriptGuide.themeReminder(session)
    if (reminder.titles.isEmpty()) return
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(AppDimens.radiusSm),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    ) {
        Text(
            reminder.label,
            modifier = Modifier.padding(horizontal = AppDimens.spaceSm, vertical = AppDimens.spaceXs),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun GuideSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    hint: String,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier
            .fillMaxWidth()
            .keepVisibleOnFocus(),
        label = { Text(hint) },
        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
        singleLine = true
    )
}

@Composable
fun GuideOptionalNote(
    modifier: Modifier = Modifier
) {
    Text(
        "Nada de esto es obligatorio. Elige solo lo que te inspire.",
        modifier = modifier,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
fun GuideTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    hint: String = "",
    minLines: Int = 1
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier
            .fillMaxWidth()
            .keepVisibleOnFocus(),
        label = { Text(label) },
        placeholder = if (hint.isNotBlank()) {
            { Text(hint) }
        } else {
            null
        },
        minLines = minLines
    )
}
