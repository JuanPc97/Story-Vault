package com.shadow.storyvault.ui.script

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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

@OptIn(ExperimentalMaterial3Api::class)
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
        Project(id = "", name = projectName.ifBlank { "Proyecto" }, imagePath = null, createdAt = 0, updatedAt = 0)
    }
    val document = remember(projectName, acts, events, characters, scenarios, relations, config) {
        ScriptFormatter.build(project, acts, events, config, characters, scenarios, relations)
    }
    val plainText = remember(projectName, acts, events, characters, scenarios, relations, config) {
        ScriptFormatter.format(project, acts, events, config, characters, scenarios, relations)
    }

    Box(Modifier.fillMaxSize()) {
        SelectionContainer {
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(AppDimens.spaceLg)
            ) {
                Text(
                    "Guion de trabajo",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "Se actualiza solo con los eventos, en el orden de la línea temporal. No inventa nada.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = AppDimens.spaceXxs, bottom = AppDimens.spaceMd)
                )
                ScriptOptionsHeader(
                    expanded = optionsOpen,
                    onToggle = { optionsOpen = !optionsOpen }
                )
                if (optionsOpen) {
                    ScriptOptionsPanel(
                        config = config,
                        onConfigChange = onConfigChange,
                        modifier = Modifier.padding(bottom = AppDimens.spaceMd)
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(AppDimens.spaceXs),
                    modifier = Modifier.padding(bottom = AppDimens.spaceLg)
                ) {
                    OutlinedButton(onClick = {
                        clipboard.setText(AnnotatedString(plainText))
                        scope.launch { snackbar.showSnackbar("Guion copiado") }
                    }) { Text("Copiar") }
                    Button(onClick = { showExport = true }) { Text("Exportar") }
                }

                Text(
                    document.projectName.uppercase(),
                    style = MaterialTheme.typography.headlineSmall
                )
                Text(
                    document.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp, bottom = AppDimens.spaceLg)
                )

                val empty = document.emptyMessage
                if (empty != null) {
                    Text(empty, style = MaterialTheme.typography.bodyLarge)
                } else {
                    document.blocks.forEach { block ->
                        when (block) {
                            is ScriptBlock.ActHeader -> {
                                Text(
                                    block.name.uppercase(),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(top = AppDimens.spaceMd, bottom = AppDimens.spaceSm)
                                )
                            }
                            is ScriptBlock.EventItem -> {
                                block.title?.let {
                                    Text(it, style = MaterialTheme.typography.titleMedium)
                                }
                                block.secondary?.let {
                                    Text(
                                        it,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(top = 2.dp)
                                    )
                                }
                                block.scenarioLine?.let {
                                    Text(
                                        it,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(top = 2.dp)
                                    )
                                }
                                block.relationLines.forEach { line ->
                                    Text(
                                        line,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(top = 2.dp)
                                    )
                                }
                                block.markersLine?.let {
                                    Text(
                                        it,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(top = 2.dp)
                                    )
                                }
                                block.summary?.let {
                                    Text(
                                        it,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(top = AppDimens.spaceXs)
                                    )
                                }
                                block.development?.let { text ->
                                    Text(
                                        Markup.toAnnotatedString(text),
                                        style = MaterialTheme.typography.bodyLarge,
                                        modifier = Modifier.padding(top = AppDimens.spaceXs)
                                    )
                                }
                                block.charactersLine?.let {
                                    Text(
                                        it,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(top = AppDimens.spaceXs)
                                    )
                                }
                                HorizontalDivider(
                                    modifier = Modifier.padding(vertical = AppDimens.spaceMd),
                                    color = MaterialTheme.colorScheme.outlineVariant
                                )
                            }
                        }
                    }
                }
            }
        }
        SnackbarHost(
            hostState = snackbar,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(AppDimens.spaceMd)
        )
    }

    if (showExport) {
        ModalBottomSheet(
            onDismissRequest = { showExport = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            val exporter = (context.applicationContext as StoryVaultApplication).container.scriptExporter
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = AppDimens.spaceMd)
                    .padding(bottom = AppDimens.spaceLg),
                verticalArrangement = Arrangement.spacedBy(AppDimens.spaceSm)
            ) {
                Text("Exportar guion", style = MaterialTheme.typography.titleLarge)
                Text(
                    "El archivo usa exactamente lo que ves ahora, con la configuración actual.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = {
                        exporter.shareTxt(project.name, plainText)
                        showExport = false
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Texto (.txt)") }
                OutlinedButton(
                    onClick = {
                        exporter.sharePdf(project.name, plainText)
                        showExport = false
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("PDF (.pdf)") }
            }
        }
    }
}

@Composable
private fun ScriptOptionsHeader(
    expanded: Boolean,
    onToggle: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = AppDimens.spaceSm)
            .clickable(onClick = onToggle),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    ) {
        Row(
            Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Opciones de visualización",
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.weight(1f)
            )
            Icon(
                if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                contentDescription = if (expanded) "Cerrar opciones" else "Abrir opciones"
            )
        }
    }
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
        ConfigToggle("Tipo de evento", config.showEventType) {
            onConfigChange(config.withFlag { copy(showEventType = it) })
        }
        ConfigToggle("Categoría", config.showCategory) {
            onConfigChange(config.withFlag { copy(showCategory = it) })
        }
        ConfigToggle("Escenario", config.showScenario) {
            onConfigChange(config.withFlag { copy(showScenario = it) })
        }
        ConfigToggle("Relaciones", config.showRelations) {
            onConfigChange(config.withFlag { copy(showRelations = it) })
        }
        ConfigToggle("Marcadores", config.showMarkers) {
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
    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = checked, onCheckedChange = onCheckedChange)
        Text(label, style = MaterialTheme.typography.bodyMedium)
    }
}
