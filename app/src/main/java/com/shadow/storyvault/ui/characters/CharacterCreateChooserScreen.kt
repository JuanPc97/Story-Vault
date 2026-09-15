package com.shadow.storyvault.ui.characters

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.shadow.storyvault.domain.guide.GuideChoice
import com.shadow.storyvault.ui.components.editorWindowInsets
import com.shadow.storyvault.ui.theme.AppDimens
import com.shadow.storyvault.ui.tools.guide.GuideChoiceCard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CharacterCreateChooserScreen(
    onBack: () -> Unit,
    onCreateFromScratch: () -> Unit,
    onCreateWithHelp: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Nuevo personaje") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Volver")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .editorWindowInsets(padding)
                .verticalScroll(rememberScrollState())
                .padding(AppDimens.spaceMd),
            verticalArrangement = Arrangement.spacedBy(AppDimens.spaceMd)
        ) {
            Text(
                "¿Cómo quieres empezar?",
                style = MaterialTheme.typography.headlineSmall
            )
            Text(
                "Vamos a descubrir quién es este personaje. Elige el camino; nada está cerrado.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            GuideChoiceCard(
                choice = GuideChoice(
                    id = "from_scratch",
                    icon = "✏️",
                    title = "Crear desde cero",
                    description = "Abre la ficha en blanco. Tú decides nombre, rol y el resto, a tu ritmo."
                ),
                selected = false,
                onClick = onCreateFromScratch,
                modifier = Modifier.fillMaxWidth()
            )
            GuideChoiceCard(
                choice = GuideChoice(
                    id = "with_help",
                    icon = "🎮",
                    title = "Crear con ayuda",
                    description = "Un asistente visual con el banco narrativo: papeles, arquetipos y tensiones. Tú eliges."
                ),
                selected = false,
                onClick = onCreateWithHelp,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
