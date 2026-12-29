package com.shadow.storyvault.ui.workspace

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.shadow.storyvault.data.model.Act
import com.shadow.storyvault.data.model.Event
import com.shadow.storyvault.data.model.StoryLine
import com.shadow.storyvault.domain.StoryLineKind
import com.shadow.storyvault.domain.StoryLinePalette
import com.shadow.storyvault.ui.components.ConfirmDialog
import com.shadow.storyvault.ui.components.SectionLabel
import com.shadow.storyvault.ui.components.SelectableChip
import com.shadow.storyvault.ui.components.VaultField
import com.shadow.storyvault.ui.components.VaultSheet
import com.shadow.storyvault.ui.components.plural
import com.shadow.storyvault.ui.components.threadColor
import com.shadow.storyvault.ui.projects.NameDialog

@Composable
internal fun ActsSheet(
    acts: List<Act>,
    events: List<Event>,
    onDismiss: () -> Unit,
    onAdd: (String) -> Unit,
    onRename: (Act, String) -> Unit,
    onMove: (String, Boolean) -> Unit,
    onDelete: (String) -> Unit
) {
    var newName by remember { mutableStateOf("") }
    var renaming by remember { mutableStateOf<Act?>(null) }
    var deleting by remember { mutableStateOf<Act?>(null) }
    val counts = remember(events) { events.groupingBy { it.actId }.eachCount() }
    VaultSheet("Actos", onDismiss, subtitle = "Las grandes partes de la historia. Usa los que necesites.") {
        Column {
            acts.forEachIndexed { index, act ->
                StructureRow(
                    name = act.name,
                    detail = plural(counts[act.id] ?: 0, "acontecimiento", "acontecimientos"),
                    onRename = { renaming = act },
                    actions = listOf(
                        RowAction("Subir", Icons.Outlined.KeyboardArrowUp, index > 0) { onMove(act.id, true) },
                        RowAction("Bajar", Icons.Outlined.KeyboardArrowDown, index < acts.lastIndex) { onMove(act.id, false) },
                        RowAction("Eliminar", Icons.Outlined.Delete, acts.size > 1) {
                            if ((counts[act.id] ?: 0) == 0) onDelete(act.id) else deleting = act
                        }
                    )
                )
            }
        }
        AddRow("Nuevo acto", newName, { newName = it }) { onAdd(newName.trim()); newName = "" }
    }
    renaming?.let { act ->
        NameDialog("Renombrar acto", act.name, "Guardar", { onRename(act, it.ifBlank { act.name }); renaming = null }, { renaming = null })
    }
    deleting?.let { act ->
        val at = acts.indexOf(act)
        val target = acts.getOrNull(at - 1) ?: acts.getOrNull(at + 1)
        ConfirmDialog(
            title = "¿Eliminar «${act.name}»?",
            message = "Sus acontecimientos no se borran: pasan a «${target?.name.orEmpty()}».",
            onConfirm = { onDelete(act.id); deleting = null },
            onDismiss = { deleting = null }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun StoryLinesSheet(
    lines: List<StoryLine>,
    events: List<Event>,
    onDismiss: () -> Unit,
    onAdd: (String, StoryLineKind) -> Unit,
    onUpdate: (StoryLine) -> Unit,
    onMove: (String, Boolean) -> Unit,
    onDelete: (String) -> Unit,
    onToggle: (String, Boolean) -> Unit
) {
    var newName by remember { mutableStateOf("") }
    var newType by remember { mutableStateOf(StoryLineKind.CUSTOM) }
    var renaming by remember { mutableStateOf<StoryLine?>(null) }
    var coloring by remember { mutableStateOf<String?>(null) }
    var deleting by remember { mutableStateOf<StoryLine?>(null) }
    val counts = remember(events) { events.flatMap { it.storyLineIds }.groupingBy { it }.eachCount() }
    VaultSheet("Tramas", onDismiss, subtitle = "Los hilos que recorren la historia: la principal, los arcos y las subtramas.") {
        Column {
            lines.forEachIndexed { index, line ->
                StructureRow(
                    name = line.name,
                    detail = "${line.type.label} · " + plural(counts[line.id] ?: 0, "acontecimiento", "acontecimientos") +
                        if (line.visible) "" else " · oculta",
                    leading = { Box(Modifier.size(width = 22.dp, height = 6.dp).background(line.threadColor(), RoundedCornerShape(3.dp))) },
                    onRename = { renaming = line },
                    actions = listOf(
                        RowAction("Color del hilo", Icons.Outlined.Palette) { coloring = if (coloring == line.id) null else line.id },
                        RowAction(
                            if (line.visible) "Ocultar en el telar" else "Mostrar en el telar",
                            if (line.visible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility
                        ) { onToggle(line.id, !line.visible) },
                        RowAction("Subir", Icons.Outlined.KeyboardArrowUp, index > 0) { onMove(line.id, true) },
                        RowAction("Bajar", Icons.Outlined.KeyboardArrowDown, index < lines.lastIndex) { onMove(line.id, false) },
                        RowAction("Eliminar", Icons.Outlined.Delete, lines.size > 1) { deleting = line }
                    )
                )
                if (coloring == line.id) {
                    FlowRow(
                        Modifier.fillMaxWidth().padding(bottom = 10.dp),
                        Arrangement.spacedBy(4.dp)
                    ) {
                        StoryLinePalette.defaultArgb.forEachIndexed { i, argb ->
                            Box(
                                Modifier.size(44.dp).clickable(onClickLabel = "Color ${i + 1}") {
                                    onUpdate(line.copy(color = argb)); coloring = null
                                },
                                contentAlignment = Alignment.Center
                            ) {
                                Box(Modifier.size(28.dp).background(Color(argb), CircleShape), contentAlignment = Alignment.Center) {
                                    if (argb == line.color) Icon(Icons.Outlined.Check, "Actual", Modifier.size(16.dp), tint = Color.White)
                                }
                            }
                        }
                    }
                }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            AddRow("Nueva trama", newName, { newName = it }) { onAdd(newName.trim(), newType); newName = "" }
            SectionLabel("Qué clase de trama es")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                StoryLineKind.entries.filter { it != StoryLineKind.MAIN }.forEach { kind ->
                    SelectableChip(newType == kind, { newType = kind }, kind.label)
                }
            }
        }
    }
    renaming?.let { line ->
        NameDialog("Renombrar trama", line.name, "Guardar", { onUpdate(line.copy(name = it.ifBlank { line.name })); renaming = null }, { renaming = null })
    }
    deleting?.let { line ->
        ConfirmDialog(
            title = "¿Eliminar la trama «${line.name}»?",
            message = "Sus acontecimientos no se borran; solo dejan de pertenecer a ella. Puedes deshacerlo.",
            onConfirm = { onDelete(line.id); deleting = null },
            onDismiss = { deleting = null }
        )
    }
}

private class RowAction(val label: String, val icon: ImageVector, val enabled: Boolean = true, val run: () -> Unit)

@Composable
private fun StructureRow(
    name: String,
    detail: String,
    onRename: () -> Unit,
    actions: List<RowAction>,
    leading: (@Composable () -> Unit)? = null
) {
    var menu by remember { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth().clickable(onClickLabel = "Renombrar", onClick = onRename).heightIn(min = 58.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (leading != null) {
            leading()
            Box(Modifier.width(12.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
        }
        Box {
            IconButton(onClick = { menu = true }) { Icon(Icons.Outlined.MoreVert, "Opciones de $name") }
            DropdownMenu(menu, { menu = false }) {
                DropdownMenuItem(
                    { Text("Renombrar") }, { menu = false; onRename() }, leadingIcon = { Icon(Icons.Outlined.Edit, null) }
                )
                actions.forEach { a ->
                    DropdownMenuItem(
                        { Text(a.label) }, { menu = false; a.run() }, enabled = a.enabled, leadingIcon = { Icon(a.icon, null) }
                    )
                }
            }
        }
    }
}

@Composable
private fun AddRow(label: String, value: String, onChange: (String) -> Unit, onAdd: () -> Unit) {
    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        VaultField(value, onChange, Modifier.weight(1f), label = label, placeholder = "Nombre", singleLine = true)
        Button(onClick = onAdd, enabled = value.isNotBlank()) { Text("Añadir") }
    }
}
