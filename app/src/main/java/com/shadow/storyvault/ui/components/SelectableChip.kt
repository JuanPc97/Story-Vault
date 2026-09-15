package com.shadow.storyvault.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.shadow.storyvault.ui.theme.AppDimens

/**
 * Control seleccionable reutilizable. Estados: normal, seleccionado, pulsado, deshabilitado.
 * La diferencia seleccionado / no seleccionado es inmediata: fondo, borde, check y contraste.
 */
@Composable
fun SelectableChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null
) {
    val colors = MaterialTheme.colorScheme
    val container = when {
        !enabled -> colors.surfaceVariant.copy(alpha = 0.45f)
        selected -> colors.primaryContainer
        else -> colors.surface
    }
    val content = when {
        !enabled -> colors.onSurface.copy(alpha = 0.38f)
        selected -> colors.onPrimaryContainer
        else -> colors.onSurface
    }
    val border = when {
        !enabled -> colors.outline.copy(alpha = 0.25f)
        selected -> colors.primary
        else -> colors.outlineVariant
    }
    val interaction = remember { MutableInteractionSource() }

    Surface(
        onClick = onClick,
        modifier = modifier.semantics {
            this.role = Role.Checkbox
            this.selected = selected
        },
        enabled = enabled,
        shape = RoundedCornerShape(AppDimens.radiusPill),
        color = container,
        contentColor = content,
        border = BorderStroke(if (selected) 2.dp else 1.dp, border),
        interactionSource = interaction
    ) {
        Row(
            modifier = Modifier
                .defaultMinSize(minHeight = 36.dp)
                .padding(PaddingValues(horizontal = 12.dp, vertical = 8.dp)),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (selected) {
                Icon(
                    Icons.Outlined.Check,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = content
                )
            }
            if (leadingIcon != null) {
                Icon(
                    leadingIcon,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = content
                )
            }
            Text(label, style = MaterialTheme.typography.labelLarge, color = content)
        }
    }
}
