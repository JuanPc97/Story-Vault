package com.shadow.storyvault.ui.projects

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.shadow.storyvault.data.model.Project
import com.shadow.storyvault.domain.ProjectStatus
import com.shadow.storyvault.ui.components.SectionLabel
import com.shadow.storyvault.ui.components.Segmented
import com.shadow.storyvault.ui.components.StoryCover
import com.shadow.storyvault.ui.components.VaultField
import com.shadow.storyvault.ui.components.VaultSheet

/** Portada, título, sinopsis y estado: la contraportada de la historia. */
@Composable
fun ProjectDetailsSheet(
    project: Project,
    onSave: (name: String, synopsis: String, status: ProjectStatus) -> Unit,
    onCover: (Uri?) -> Unit,
    onDismiss: () -> Unit
) {
    var name by rememberSaveable(project.id) { mutableStateOf(project.name) }
    var synopsis by rememberSaveable(project.id) { mutableStateOf(project.synopsis) }
    var status by rememberSaveable(project.id) { mutableStateOf(project.status) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { if (it != null) onCover(it) }
    VaultSheet(
        title = "Datos de la historia",
        onDismiss = onDismiss,
        footer = {
            Button(onClick = { onSave(name, synopsis.trim(), status) }, enabled = name.isNotBlank()) { Text("Guardar") }
        }
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            StoryCover(project.id, name, project.imagePath, Modifier.width(96.dp).aspectRatio(0.7f))
            Column(Modifier.padding(start = 16.dp)) {
                OutlinedButton(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                    Icon(Icons.Outlined.Image, null, Modifier.size(18.dp))
                    Text(if (project.imagePath == null) "Poner imagen" else "Cambiar imagen", Modifier.padding(start = 8.dp))
                }
                if (project.imagePath != null) TextButton(onClick = { onCover(null) }) { Text("Volver a la tela") }
            }
        }
        VaultField(
            name, { name = it }, label = "Título", singleLine = true,
            keyboardOptions = KeyboardOptions(KeyboardCapitalization.Sentences)
        )
        VaultField(
            synopsis, { synopsis = it }, label = "Sinopsis", placeholder = "De qué va, en dos o tres frases", minLines = 3,
            keyboardOptions = KeyboardOptions(KeyboardCapitalization.Sentences)
        )
        Column {
            SectionLabel("Estado")
            Segmented(ProjectStatus.entries.map { it to it.label }, status, { status = it })
        }
    }
}
