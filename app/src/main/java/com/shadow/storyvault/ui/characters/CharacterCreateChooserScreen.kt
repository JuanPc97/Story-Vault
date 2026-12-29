package com.shadow.storyvault.ui.characters

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.shadow.storyvault.ui.components.VaultCard
import com.shadow.storyvault.ui.components.VaultTopBar
import com.shadow.storyvault.ui.components.readable
import com.shadow.storyvault.ui.theme.AppDimens
import com.shadow.storyvault.ui.theme.StoryType

@Composable
fun CharacterCreateChooserScreen(onBack: () -> Unit, onCreateFromScratch: () -> Unit, onCreateWithHelp: () -> Unit) {
    Scaffold(topBar = { VaultTopBar("Nuevo personaje", onBack) }) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(AppDimens.spaceMd),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(Modifier.readable(), verticalArrangement = Arrangement.spacedBy(AppDimens.spaceSm)) {
                Text("¿Ya sabes quién es?", style = StoryType.headline, modifier = Modifier.padding(bottom = AppDimens.spaceXs))
                Option("Sí, abrir su ficha", "En blanco, para escribir lo que quieras.", Icons.Outlined.EditNote, onCreateFromScratch)
                Option(
                    "Vamos a descubrirlo", "Papeles, tensiones y rasgos entre los que elegir. Puedes saltarte cualquiera.",
                    Icons.Outlined.AutoAwesome, onCreateWithHelp
                )
            }
        }
    }
}

@Composable
private fun Option(title: String, body: String, icon: ImageVector, onClick: () -> Unit) {
    VaultCard(Modifier.fillMaxWidth(), onClick = onClick) {
        Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, Modifier.size(28.dp), tint = MaterialTheme.colorScheme.primary)
            Column(Modifier.padding(start = 16.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(
                    body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }
    }
}
