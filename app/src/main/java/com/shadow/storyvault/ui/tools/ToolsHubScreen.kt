package com.shadow.storyvault.ui.tools

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.shadow.storyvault.ui.theme.AppDimens

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ToolsHubScreen(
    onBack: () -> Unit,
    onOpenMixer: () -> Unit,
    onOpenQuestions: () -> Unit,
    onOpenGuide: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Herramientas") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Volver")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(AppDimens.spaceMd),
            verticalArrangement = Arrangement.spacedBy(AppDimens.spaceSm)
        ) {
            item {
                ToolCard(
                    emoji = "🔀",
                    title = "Mezclador de ideas",
                    onClick = onOpenMixer
                )
            }
            item {
                ToolCard(
                    emoji = "💡",
                    title = "Preguntas creativas",
                    onClick = onOpenQuestions
                )
            }
            item {
                ToolCard(
                    emoji = "🎮",
                    title = "Laboratorio",
                    subtitle = "Una decisión cada vez hasta tener una estructura",
                    onClick = onOpenGuide
                )
            }
        }
    }
}

@Composable
fun ToolCard(
    emoji: String,
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null
) {
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(Modifier.padding(AppDimens.spaceMd)) {
            Text(
                "$emoji  $title",
                style = MaterialTheme.typography.titleMedium
            )
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = AppDimens.spaceXs)
                )
            }
        }
    }
}
