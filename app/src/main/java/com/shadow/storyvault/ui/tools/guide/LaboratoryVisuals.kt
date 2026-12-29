package com.shadow.storyvault.ui.tools.guide

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.shadow.storyvault.domain.guide.GuideChoice
import com.shadow.storyvault.domain.guide.GuideContent
import com.shadow.storyvault.domain.guide.GuideSession
import com.shadow.storyvault.domain.guide.LaboratoryExperience
import com.shadow.storyvault.domain.guide.LaboratoryMode
import com.shadow.storyvault.domain.guide.LaboratoryStep
import com.shadow.storyvault.ui.components.keepVisibleOnFocus
import com.shadow.storyvault.ui.theme.AppDimens
import kotlin.math.max

enum class LaboratoryChoiceMark {
    None,
    Recommended,
    Related
}

sealed class LaboratoryMosaicItem {
    data class Choice(
        val choice: GuideChoice,
        val mark: LaboratoryChoiceMark = LaboratoryChoiceMark.None
    ) : LaboratoryMosaicItem()

    data class Custom(
        val title: String,
        val description: String
    ) : LaboratoryMosaicItem()
}

private val MosaicMinTile = 140.dp
private val MosaicGap = 10.dp
private val MosaicTileHeight = 132.dp

internal fun laboratoryMosaicColumns(maxWidth: Dp): Int {
    if (maxWidth < 260.dp) return 1
    val raw = ((maxWidth + MosaicGap) / (MosaicMinTile + MosaicGap)).toInt()
    return max(2, raw).coerceAtMost(5)
}

@Composable
fun LaboratoryModeProgress(
    session: GuideSession,
    modifier: Modifier = Modifier
) {
    val current = LaboratoryExperience.modeOf(session)
    val labels = listOf(
        LaboratoryMode.FOUNDATION to "Fundación",
        LaboratoryMode.CONSTRUCTION to "Construcción",
        LaboratoryMode.REVIEW to "Revisión"
    )
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(AppDimens.spaceXxs)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(AppDimens.spaceSm)
        ) {
            labels.forEach { (mode, label) ->
                val active = mode == current
                Text(
                    if (active) label else "· $label",
                    style = if (active) {
                        MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                    } else {
                        MaterialTheme.typography.labelLarge
                    },
                    color = if (active) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
        }
        if (current == LaboratoryMode.CONSTRUCTION && session.history.isNotEmpty()) {
            Text(
                if (session.history.size == 1) {
                    "1 acontecimiento construido"
                } else {
                    "${session.history.size} acontecimientos construidos"
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun LaboratoryStepHeader(
    session: GuideSession,
    step: LaboratoryStep,
    modifier: Modifier = Modifier
) {
    val heading = step.fieldId
        ?.let { GuideContent.field(it)?.label }
        ?: (step.stage ?: session.current).label
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(AppDimens.spaceXs)
    ) {
        LaboratoryModeProgress(session)
        Text(
            heading,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            step.question,
            style = MaterialTheme.typography.headlineSmall
        )
        if (step.helper.isNotBlank()) {
            Text(
                step.helper,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun LaboratoryNavigation(
    session: GuideSession,
    converting: Boolean,
    canCreate: Boolean,
    onBack: () -> Unit,
    onContinue: () -> Unit,
    onCreate: () -> Unit,
    onUndo: () -> Unit = {},
    onReview: () -> Unit = onContinue,
    onBuild: () -> Unit = onBack,
    modifier: Modifier = Modifier
) {
    val mode = LaboratoryExperience.modeOf(session)
    val continueLabel = when {
        session.currentStepId == com.shadow.storyvault.domain.guide.LaboratoryFlow.STEP_READY ->
            "Comenzar a construir"
        LaboratoryExperience.isOptionalField(session.currentStepId) -> "Decidir después"
        else -> "Continuar"
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = AppDimens.spaceMd, vertical = AppDimens.spaceSm),
        horizontalArrangement = Arrangement.spacedBy(AppDimens.spaceSm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        when (mode) {
            LaboratoryMode.FOUNDATION -> {
                OutlinedButton(
                    onClick = onBack,
                    enabled = !converting
                ) {
                    Text("Atrás")
                }
                Button(
                    onClick = onContinue,
                    enabled = !converting && session.canContinue,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(continueLabel)
                }
            }
            LaboratoryMode.CONSTRUCTION -> {
                OutlinedButton(
                    onClick = onUndo,
                    enabled = !converting && session.history.isNotEmpty()
                ) {
                    Text("Deshacer")
                }
                Button(
                    onClick = onReview,
                    enabled = !converting,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Revisar historia")
                }
            }
            LaboratoryMode.REVIEW -> {
                OutlinedButton(
                    onClick = onBuild,
                    enabled = !converting
                ) {
                    Text("Seguir construyendo")
                }
                Button(
                    onClick = onCreate,
                    enabled = canCreate,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (converting) "Creando…" else "Crear proyecto")
                }
            }
        }
    }
}

@Composable
fun LaboratorySearchField(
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
        placeholder = { Text(hint) },
        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyMedium
    )
}

@Composable
fun LaboratoryMosaic(
    items: List<LaboratoryMosaicItem>,
    selectedChoiceIds: Collection<String>,
    customSelected: Boolean,
    onChoiceClick: (String) -> Unit,
    onCustomClick: () -> Unit,
    modifier: Modifier = Modifier,
    tileHeight: Dp = MosaicTileHeight
) {
    LaboratoryChoiceGrid(items, modifier, tileHeight) { item, tileModifier ->
        when (item) {
            is LaboratoryMosaicItem.Choice -> LaboratoryChoiceCard(
                choice = item.choice,
                selected = item.choice.id in selectedChoiceIds,
                onClick = { onChoiceClick(item.choice.id) },
                modifier = tileModifier,
                mark = item.mark
            )
            is LaboratoryMosaicItem.Custom -> LaboratoryCustomChoiceCard(
                title = item.title,
                description = item.description,
                selected = customSelected,
                onClick = onCustomClick,
                modifier = tileModifier
            )
        }
    }
}

@Composable
fun LaboratoryChoiceCard(
    choice: GuideChoice,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    mark: LaboratoryChoiceMark = LaboratoryChoiceMark.None
) {
    LaboratoryOptionSurface(
        title = choice.title,
        description = choice.description,
        icon = choice.icon,
        selected = selected,
        onClick = onClick,
        modifier = modifier,
        mark = mark
    )
}

@Composable
fun LaboratoryCustomChoiceCard(
    title: String,
    description: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    LaboratoryOptionSurface(
        title = title,
        description = description,
        icon = "✦",
        selected = selected,
        onClick = onClick,
        modifier = modifier
    )
}

@Composable
private fun LaboratoryOptionSurface(
    title: String,
    description: String,
    icon: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    mark: LaboratoryChoiceMark = LaboratoryChoiceMark.None
) {
    val colors = MaterialTheme.colorScheme
    val targetContainer = if (selected) colors.primaryContainer else colors.surface
    val targetBorder = if (selected) colors.primary else colors.outlineVariant
    val container by animateColorAsState(targetContainer, label = "labTileFill")
    val border by animateColorAsState(targetBorder, label = "labTileBorder")
    val content = if (selected) colors.onPrimaryContainer else colors.onSurface
    Surface(
        onClick = onClick,
        modifier = modifier.semantics {
            this.role = Role.Button
            this.selected = selected
        },
        shape = RoundedCornerShape(AppDimens.radiusMd),
        color = container,
        contentColor = content,
        border = BorderStroke(if (selected) 2.dp else 1.dp, border),
        shadowElevation = if (selected) 2.dp else 0.dp,
        tonalElevation = if (selected) 0.dp else 1.dp
    ) {
        Box(Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(18.dp),
                contentAlignment = Alignment.Center
            ) {
                if (selected) {
                    Icon(
                        Icons.Outlined.Check,
                        contentDescription = "Seleccionado",
                        modifier = Modifier.size(16.dp),
                        tint = content
                    )
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = AppDimens.spaceXs, vertical = AppDimens.spaceSm),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                if (icon.isNotBlank()) {
                    Text(
                        icon,
                        style = MaterialTheme.typography.headlineSmall,
                        textAlign = TextAlign.Center
                    )
                }
                Text(
                    title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = content,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (description.isNotBlank()) {
                    Text(
                        description,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) content.copy(alpha = 0.82f) else colors.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (mark == LaboratoryChoiceMark.Recommended) {
                    Text(
                        "✨",
                        style = MaterialTheme.typography.labelSmall,
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun <T> LaboratoryChoiceGrid(
    items: List<T>,
    modifier: Modifier = Modifier,
    tileHeight: Dp = MosaicTileHeight,
    itemContent: @Composable (item: T, modifier: Modifier) -> Unit
) {
    if (items.isEmpty()) return
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val columns = laboratoryMosaicColumns(maxWidth)
        Column(verticalArrangement = Arrangement.spacedBy(MosaicGap)) {
            items.chunked(columns).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(MosaicGap)
                ) {
                    row.forEach { item ->
                        Box(
                            Modifier
                                .weight(1f)
                                .height(tileHeight)
                        ) {
                            itemContent(item, Modifier.fillMaxSize())
                        }
                    }
                    repeat(columns - row.size) {
                        Spacer(
                            Modifier
                                .weight(1f)
                                .height(tileHeight)
                        )
                    }
                }
            }
        }
    }
}
