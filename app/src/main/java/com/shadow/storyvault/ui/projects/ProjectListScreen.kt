package com.shadow.storyvault.ui.projects

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shadow.storyvault.data.model.Project
import com.shadow.storyvault.data.prefs.ThemeMode
import com.shadow.storyvault.ui.components.ConfirmDialog
import com.shadow.storyvault.ui.components.EmptyState
import com.shadow.storyvault.ui.components.SelectableChip
import com.shadow.storyvault.ui.components.StoredImage
import com.shadow.storyvault.ui.components.formatUpdated
import com.shadow.storyvault.ui.theme.AppDimens

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectListScreen(
    viewModel: ProjectListViewModel,
    onOpenProject: (String) -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenTools: () -> Unit
) {
    val projects by viewModel.projects.collectAsStateWithLifecycle()
    val theme by viewModel.themeMode.collectAsStateWithLifecycle()
    var showCreate by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf<Project?>(null) }
    var deleting by remember { mutableStateOf<Project?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("StoryVault")
                        Text(
                            "Historias locales",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showCreate = true }) {
                Text("+", style = MaterialTheme.typography.titleLarge)
            }
        }
    ) { padding ->
        if (projects.isEmpty()) {
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                ThemeRow(theme, viewModel::setTheme)
                HomeSections(
                    onOpenLibrary = onOpenLibrary,
                    onOpenTools = onOpenTools,
                    modifier = Modifier.padding(AppDimens.spaceMd)
                )
                EmptyState(
                    title = "Tu archivo está vacío",
                    body = "Crea un proyecto o carga el relato de ejemplo para ver lienzo, línea temporal y guion trabajando juntos.",
                    actionLabel = "Crear proyecto",
                    onAction = { showCreate = true }
                )
                TextButton(
                    onClick = { viewModel.seedDemo(onOpenProject) },
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) { Text("Crear proyecto de ejemplo") }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(AppDimens.spaceMd),
                verticalArrangement = Arrangement.spacedBy(AppDimens.spaceSm)
            ) {
                item { ThemeRow(theme, viewModel::setTheme) }
                item {
                    HomeSections(
                        onOpenLibrary = onOpenLibrary,
                        onOpenTools = onOpenTools
                    )
                }
                item {
                    Text(
                        "Proyectos",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(top = AppDimens.spaceSm, bottom = AppDimens.spaceXs)
                    )
                }
                item {
                    TextButton(onClick = { viewModel.seedDemo(onOpenProject) }) {
                        Icon(Icons.Outlined.AutoStories, contentDescription = null)
                        Text("  Crear proyecto de ejemplo", modifier = Modifier.padding(start = 4.dp))
                    }
                }
                items(projects, key = { it.id }) { project ->
                    ProjectCard(
                        project = project,
                        onOpen = {
                            viewModel.rememberProject(project.id)
                            onOpenProject(project.id)
                        },
                        onRename = { renaming = project },
                        onDelete = { deleting = project }
                    )
                }
                item { Spacer(Modifier.height(72.dp)) }
            }
        }
    }

    if (showCreate) {
        NameDialog(
            title = "Nuevo proyecto",
            initial = "",
            confirmLabel = "Crear",
            onConfirm = { name ->
                showCreate = false
                viewModel.createProject(name, onOpenProject)
            },
            onDismiss = { showCreate = false }
        )
    }
    renaming?.let { project ->
        NameDialog(
            title = "Renombrar proyecto",
            initial = project.name,
            confirmLabel = "Guardar",
            onConfirm = { name ->
                viewModel.renameProject(project.id, name)
                renaming = null
            },
            onDismiss = { renaming = null }
        )
    }
    deleting?.let { project ->
        ConfirmDialog(
            title = "Eliminar proyecto",
            message = "Se borrarán «${project.name}» y todo su contenido. Esta acción no se puede deshacer.",
            onConfirm = {
                viewModel.deleteProject(project.id)
                deleting = null
            },
            onDismiss = { deleting = null }
        )
    }
}

@Composable
private fun HomeSections(
    onOpenLibrary: () -> Unit,
    onOpenTools: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(AppDimens.spaceSm)) {
        BibliotecaEntry(onOpenLibrary)
        HerramientasEntry(onOpenTools)
    }
}

@Composable
private fun HerramientasEntry(onOpen: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        onClick = onOpen,
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(Modifier.padding(AppDimens.spaceMd)) {
            Text("🧰  Herramientas", style = MaterialTheme.typography.titleMedium)
            Text(
                "Mezclador, preguntas y Laboratorio",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun BibliotecaEntry(onOpen: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        onClick = onOpen,
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(AppDimens.spaceMd),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Outlined.Lightbulb,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Column(Modifier.padding(start = AppDimens.spaceMd)) {
                Text("Biblioteca", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Ideas narrativas independientes de los proyectos",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ThemeRow(current: ThemeMode, onChange: (ThemeMode) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(AppDimens.spaceXs)
    ) {
        ThemeMode.entries.forEach { mode ->
            SelectableChip(
                selected = current == mode,
                onClick = { onChange(mode) },
                label = mode.label
            )
        }
    }
}

@Composable
private fun ProjectCard(
    project: Project,
    onOpen: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    var menu by remember { mutableStateOf(false) }
    Card(
        onClick = onOpen,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(AppDimens.spaceMd),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StoredImage(
                relativePath = project.imagePath,
                contentDescription = project.name,
                modifier = Modifier.height(64.dp).fillMaxWidth(0.22f),
                placeholder = Icons.Outlined.AutoStories,
                corner = AppDimens.radiusSm
            )
            Column(
                Modifier
                    .weight(1f)
                    .padding(start = AppDimens.spaceMd)
            ) {
                Text(project.name, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Actualizado ${formatUpdated(project.updatedAt)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Box {
                IconButton(onClick = { menu = true }) {
                    Icon(Icons.Outlined.MoreVert, contentDescription = "Más")
                }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(
                        text = { Text("Renombrar") },
                        onClick = { menu = false; onRename() },
                        leadingIcon = { Icon(Icons.Outlined.Edit, null) }
                    )
                    DropdownMenuItem(
                        text = { Text("Eliminar") },
                        onClick = { menu = false; onDelete() },
                        leadingIcon = { Icon(Icons.Outlined.Delete, null) }
                    )
                }
            }
        }
    }
}

@Composable
fun NameDialog(
    title: String,
    initial: String,
    confirmLabel: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var value by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = { value = it },
                singleLine = true,
                label = { Text("Nombre") },
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(value) }) { Text(confirmLabel) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
