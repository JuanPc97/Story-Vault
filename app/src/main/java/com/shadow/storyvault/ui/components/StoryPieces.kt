package com.shadow.storyvault.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.ChangeHistory
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.HourglassBottom
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.QuestionMark
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.shadow.storyvault.data.model.Character
import com.shadow.storyvault.data.model.Event
import com.shadow.storyvault.data.model.StoryLine
import com.shadow.storyvault.domain.EventCategory
import com.shadow.storyvault.domain.EventTypeKind
import com.shadow.storyvault.domain.Importance
import com.shadow.storyvault.domain.NarrativeMarker
import com.shadow.storyvault.ui.events.icon
import com.shadow.storyvault.ui.theme.LocalDarkTheme
import com.shadow.storyvault.ui.theme.NarrativePalette

/** El color guardado de cada trama se aclara en oscuro para que el hilo siga viéndose. */
@Composable
fun StoryLine.threadColor(): Color = threadColor(LocalDarkTheme.current)

fun StoryLine.threadColor(dark: Boolean): Color =
    Color(color).let { if (dark) lerp(it, Color.White, 0.38f) else it }

fun NarrativeMarker.icon(): ImageVector = when (this) {
    NarrativeMarker.KEY_EVENT -> Icons.Outlined.Star
    NarrativeMarker.PLOT_TWIST -> Icons.Outlined.ChangeHistory
    NarrativeMarker.CLIMAX -> Icons.Outlined.LocalFireDepartment
    NarrativeMarker.DEATH -> Icons.Outlined.HourglassBottom
    NarrativeMarker.MYSTERY -> Icons.Outlined.QuestionMark
    NarrativeMarker.GOAL -> Icons.Outlined.Flag
}

/** Sello de un acontecimiento: icono = qué ocurre; color = categoría; intensidad = importancia. */
@Composable
fun EventBadge(event: Event, modifier: Modifier = Modifier, size: Dp = 36.dp) {
    val dark = LocalDarkTheme.current
    val color = NarrativePalette.importanceColor(event.category, event.importance, dark)
    val type = EventTypeKind.fromIds(event.eventTypeIds).firstOrNull() ?: EventTypeKind.CUSTOM
    Box(
        modifier.size(size).background(color, RoundedCornerShape(size * 0.28f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(type.icon(), null, Modifier.size(size * 0.56f), tint = NarrativePalette.onImportance(color))
    }
}

/** Importancia de 1 a 5 como pasadas de hilo. */
@Composable
fun ImportanceTicks(
    importance: Importance,
    category: EventCategory,
    modifier: Modifier = Modifier,
    height: Dp = 10.dp
) {
    val on = NarrativePalette.categoryColor(category, LocalDarkTheme.current)
    val off = MaterialTheme.colorScheme.outlineVariant
    Row(
        modifier.semantics { contentDescription = "Importancia ${importance.label.lowercase()}" },
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        repeat(5) { i ->
            Box(
                Modifier.width(3.dp).height(height)
                    .background(if (i < importance.level) on else off, RoundedCornerShape(1.dp))
            )
        }
    }
}

@Composable
fun ThreadDots(lines: List<StoryLine>, modifier: Modifier = Modifier, size: Dp = 9.dp) {
    if (lines.isEmpty()) return
    val names = lines.joinToString { it.name }
    Row(modifier.semantics { contentDescription = "Tramas: $names" }, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        lines.take(5).forEach { Box(Modifier.size(size).background(it.threadColor(), CircleShape)) }
    }
}

@Composable
fun AvatarStack(people: List<Character>, modifier: Modifier = Modifier, size: Dp = 24.dp, max: Int = 4) {
    if (people.isEmpty()) return
    val ring = MaterialTheme.colorScheme.surface
    Row(
        modifier.semantics { contentDescription = "Personajes: " + people.joinToString { it.name } },
        horizontalArrangement = Arrangement.spacedBy(-(size * 0.28f)),
        verticalAlignment = Alignment.CenterVertically
    ) {
        people.take(max).forEach {
            PersonAvatar(
                it.id, it.name, it.imagePath,
                Modifier.border(1.5.dp, ring, CircleShape), size = size
            )
        }
        if (people.size > max) {
            Box(
                Modifier.size(size).background(MaterialTheme.colorScheme.surfaceContainerHighest, CircleShape)
                    .border(1.5.dp, ring, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text("+${people.size - max}", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}
