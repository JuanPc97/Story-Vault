package com.shadow.storyvault.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.shadow.storyvault.data.model.Project

@Composable
fun ProjectPickerDialog(
    title: String,
    projects: List<Project>,
    onPick: (Project) -> Unit,
    onDismiss: () -> Unit,
    emptyMessage: String = "No hay historias todavía."
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            if (projects.isEmpty()) {
                Text(emptyMessage)
            } else {
                LazyColumn(Modifier.fillMaxWidth().heightIn(max = 360.dp)) {
                    items(projects, key = { it.id }) { project ->
                        VaultRow(
                            title = project.name,
                            authored = true,
                            leading = {
                                StoryCover(project.id, project.name, project.imagePath, Modifier.size(30.dp, 42.dp))
                            },
                            onClick = { onPick(project) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
