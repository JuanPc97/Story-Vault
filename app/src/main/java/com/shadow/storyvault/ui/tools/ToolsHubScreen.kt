package com.shadow.storyvault.ui.tools

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.shadow.storyvault.ui.components.VaultCard
import com.shadow.storyvault.ui.components.VaultTopBar
import com.shadow.storyvault.ui.components.WeavePattern
import com.shadow.storyvault.ui.components.woven
import com.shadow.storyvault.ui.theme.AppDimens
import com.shadow.storyvault.ui.theme.Dye
import com.shadow.storyvault.ui.theme.Dyes

@Composable
fun ToolsHubScreen(onOpenMixer: () -> Unit, onOpenQuestions: () -> Unit, onOpenGuide: () -> Unit) {
    Scaffold(topBar = { VaultTopBar("Taller", null) }) { padding ->
        LazyVerticalGrid(
            columns = GridCells.Adaptive(320.dp),
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(AppDimens.spaceMd),
            horizontalArrangement = Arrangement.spacedBy(AppDimens.spaceSm),
            verticalArrangement = Arrangement.spacedBy(AppDimens.spaceSm)
        ) {
            item {
                ToolCard(
                    "Laboratorio", "Monta una historia en tres actos: inicio, nudo y desenlace. Al terminar se convierte en una historia de verdad.",
                    Icons.Outlined.AccountTree, Dyes.all[0], WeavePattern.HERRINGBONE, onOpenGuide
                )
            }
            item {
                ToolCard(
                    "Mezclador de ideas", "Junta dos o más ideas de tu Biblioteca y mira qué sale.",
                    Icons.Outlined.Shuffle, Dyes.all[5], WeavePattern.STRIPES, onOpenMixer
                )
            }
            item {
                ToolCard(
                    "Preguntas creativas", "Una pregunta para desatascarte. Guarda la respuesta como idea.",
                    Icons.AutoMirrored.Outlined.HelpOutline, Dyes.all[2], WeavePattern.DIAMOND, onOpenQuestions
                )
            }
        }
    }
}

@Composable
private fun ToolCard(title: String, body: String, icon: ImageVector, dye: Dye, pattern: WeavePattern, onClick: () -> Unit) {
    VaultCard(Modifier.fillMaxWidth(), onClick = onClick) {
        Row(Modifier.height(IntrinsicSize.Min), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.width(76.dp).fillMaxHeight().woven(dye, pattern, 0), contentAlignment = Alignment.Center) {
                Icon(icon, null, Modifier.size(30.dp), tint = Color.White)
            }
            Column(Modifier.weight(1f).padding(horizontal = AppDimens.spaceMd, vertical = 20.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(
                    body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    }
}
