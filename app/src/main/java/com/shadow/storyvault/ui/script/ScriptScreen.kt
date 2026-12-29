package com.shadow.storyvault.ui.script

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.IosShare
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.ui.semantics.Role
import com.shadow.storyvault.ui.components.EmptyState
import com.shadow.storyvault.ui.components.VaultCard
import com.shadow.storyvault.ui.components.VaultRow
import com.shadow.storyvault.ui.components.VaultSheet
import com.shadow.storyvault.ui.components.readable
import com.shadow.storyvault.ui.overview.RowIcon
import com.shadow.storyvault.ui.theme.StoryType
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.shadow.storyvault.StoryVaultApplication
import com.shadow.storyvault.data.model.Act
import com.shadow.storyvault.data.model.Character
import com.shadow.storyvault.data.model.Event
import com.shadow.storyvault.data.model.EventRelation
import com.shadow.storyvault.data.model.Project
import com.shadow.storyvault.data.model.Scenario
import com.shadow.storyvault.domain.Markup
import com.shadow.storyvault.domain.ScriptBlock
import com.shadow.storyvault.domain.ScriptConfig
import com.shadow.storyvault.domain.ScriptFormatter
import com.shadow.storyvault.domain.ScriptPreset
import com.shadow.storyvault.ui.components.SelectableChip
import com.shadow.storyvault.ui.theme.AppDimens
import kotlinx.coroutines.launch

@Composable
fun ScriptScreen(
    projectName: String,
    acts: List<Act>,
    events: List<Event>,
    characters: List<Character>,
    scenarios: List<Scenario>,
    relations: List<EventRelation>,
    config: ScriptConfig,
    onConfigChange: (ScriptConfig) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    var showExport by remember { mutableStateOf(false) }
    var optionsOpen by remember { mutableStateOf(false) }
    val project = remember(projectName) {
        Project(id = "", name = projectName.ifBlank { "Historia" }, imagePath = null, createdAt = 0, updatedAt = 0)
    }
    val document = remember(projectName, acts, events, characters, scenarios, relations, config) {
        ScriptFormatter.build(project, acts, events, config, characters, scenarios, relations)
    }
    val plainText = remember(projectName, acts, events, characters, scenarios, relations, config) {
        ScriptFormatter.format(project, acts, events, config, characters, scenarios, relations)
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(start = AppDimens.spaceLg, end = AppDimens.spaceXs),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Se arma solo con tus acontecimientos", style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f)
            )
            IconButton(onClick = { optionsOpen = true }) { Icon(Icons.Outlined.Tune, "Qué se muestra") }
            IconButton(onClick = {
                clipboard.setText(AnnotatedString(plainText))
                scope.launch { snackbar.showSnackbar("Guion copiado") }
            }) { Icon(Icons.Outlined.ContentCopy, "Copiar guion") }
            IconButton(onClick = { showExport = true }) { Icon(Icons.Outlined.IosShare, "Exportar guion") }
        }
        Box(Modifier.weight(1f)) {
            val empty = document.emptyMessage
            if (empty != null) EmptyState("El guion está en blanco", empty, modifier = Modifier.fillMaxSize())
            else SelectionContainer {
                // Solo se componen las escenas visibles: una novela entera no frena la pantalla.
                LazyColumn(
                    Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = AppDimens.spaceLg, vertical = AppDimens.spaceSm),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    item {
                        Column(Modifier.readable().fillMaxWidth().padding(bottom = AppDimens.spaceMd)) {
                            Text(document.projectName, style = StoryType.display)
                        }
                    }
                    items(document.blocks) { block ->
                        Column(Modifier.readable().fillMaxWidth()) {
                            when (block) {
                                is ScriptBlock.ActHeader -> Text(
                                    block.name, style = StoryType.headline, color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(top = AppDimens.spaceLg, bottom = AppDimens.spaceSm)
                                )
                                is ScriptBlock.EventItem -> Scene(block)
                            }
                        }
                    }
                }
            }
            SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(AppDimens.spaceMd))
        }
    }

    if (optionsOpen) VaultSheet("Qué se muestra", { optionsOpen = false }) { ScriptOptionsPanel(config, onConfigChange) }
    if (showExport) {
        val exporter = (context.applicationContext as StoryVaultApplication).container.scriptExporter
        VaultSheet("Exportar guion", { showExport = false }, subtitle = "Sale exactamente lo que ves ahora.") {
            VaultCard(Modifier.fillMaxWidth()) {
                VaultRow(
                    "PDF", subtitle = "Para leer o imprimir", chevron = true, leading = { RowIcon(Icons.Outlined.PictureAsPdf) },
                    onClick = { exporter.sharePdf(project.name, plainText); showExport = false }
                )
                VaultRow(
                    "Texto", subtitle = "Para seguir en otro programa", chevron = true, leading = { RowIcon(Icons.Outlined.Description) },
                    onClick = { exporter.shareTxt(project.name, plainText); showExport = false }
                )
            }
        }
    }
}

@Composable
private fun Scene(block: ScriptBlock.EventItem) {
    val soft = MaterialTheme.colorScheme.onSurfaceVariant
    block.title?.let { Text(it, style = StoryType.title) }
    (listOfNotNull(block.secondary, block.scenarioLine) + block.relationLines + listOfNotNull(block.markersLine)).forEach {
        Text(it, style = MaterialTheme.typography.bodySmall, color = soft, modifier = Modifier.padding(top = 2.dp))
    }
    block.summary?.let { Text(it, style = StoryType.excerpt, color = soft, modifier = Modifier.padding(top = AppDimens.spaceXs)) }
    block.development?.let { text ->
        Text(
            remember(text) { Markup.toAnnotatedString(text) }, style = StoryType.body, modifier = Modifier.padding(top = AppDimens.spaceXs)
        )
    }
    block.charactersLine?.let {
        Text(it, style = MaterialTheme.typography.bodySmall, color = soft, modifier = Modifier.padding(top = AppDimens.spaceXs))
    }
    Spacer(Modifier.height(AppDimens.spaceXl))
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScriptOptionsPanel(
    config: ScriptConfig,
    onConfigChange: (ScriptConfig) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(AppDimens.spaceSm)) {
        Text("Plantillas", style = MaterialTheme.typography.titleSmall)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(AppDimens.spaceSm),
            verticalArrangement = Arrangement.spacedBy(AppDimens.spaceXs)
        ) {
            ScriptPreset.entries.forEach { preset ->
                SelectableChip(
                    selected = config.preset == preset,
                    onClick = { onConfigChange(ScriptConfig.fromPreset(preset, config)) },
                    label = preset.label
                )
            }
        }
        Text("Mostrar", style = MaterialTheme.typography.titleSmall)
        ConfigToggle("Actos", config.showActs) {
            onConfigChange(config.withFlag { copy(showActs = it) })
        }
        ConfigToggle("Títulos", config.showTitles) {
            onConfigChange(config.withFlag { copy(showTitles = it) })
        }
        ConfigToggle("Desarrollo", config.showDevelopment) {
            onConfigChange(config.withFlag { copy(showDevelopment = it) })
        }
        ConfigToggle("Resumen", config.showSummary) {
            onConfigChange(config.withFlag { copy(showSummary = it) })
        }
        ConfigToggle("Tipo de acontecimiento", config.showEventType) {
            onConfigChange(config.withFlag { copy(showEventType = it) })
        }
        ConfigToggle("Categoría", config.showCategory) {
            onConfigChange(config.withFlag { copy(showCategory = it) })
        }
        ConfigToggle("Lugar", config.showScenario) {
            onConfigChange(config.withFlag { copy(showScenario = it) })
        }
        ConfigToggle("Conexiones", config.showRelations) {
            onConfigChange(config.withFlag { copy(showRelations = it) })
        }
        ConfigToggle("Marcas", config.showMarkers) {
            onConfigChange(config.withFlag { copy(showMarkers = it) })
        }
        ConfigToggle("Personajes", config.showCharacters) {
            onConfigChange(config.withFlag { copy(showCharacters = it) })
        }
    }
}

@Composable
private fun ConfigToggle(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        Modifier.fillMaxWidth().toggleable(checked, role = Role.Switch, onValueChange = onCheckedChange).heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = null)
    }
}
