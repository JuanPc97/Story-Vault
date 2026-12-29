package com.shadow.storyvault.ui.events

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.FormatBold
import androidx.compose.material.icons.outlined.FormatItalic
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.Title
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.shadow.storyvault.domain.Markup
import com.shadow.storyvault.domain.StoryProgress
import com.shadow.storyvault.ui.components.VaultCard
import com.shadow.storyvault.ui.components.VaultTopBar
import com.shadow.storyvault.ui.components.editorWindowInsets
import com.shadow.storyvault.ui.components.readable
import com.shadow.storyvault.ui.overview.number
import com.shadow.storyvault.ui.theme.AppDimens
import com.shadow.storyvault.ui.theme.StoryType

/** El texto de la escena dentro de la ficha. Las marcas se ven al escribir y desaparecen al leer. */
@Composable
internal fun ProseSection(value: TextFieldValue, onValueChange: (TextFieldValue) -> Unit, onExpand: () -> Unit) {
    var reading by rememberSaveable { mutableStateOf(false) }
    VaultCard(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(start = 14.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Texto", style = MaterialTheme.typography.titleSmall)
            Text(
                words(value.text), style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 8.dp)
            )
            Spacer(Modifier.weight(1f))
            if (value.text.isNotBlank()) IconButton(onClick = { reading = !reading }) {
                Icon(if (reading) Icons.Outlined.EditNote else Icons.Outlined.Visibility, if (reading) "Seguir escribiendo" else "Leer sin marcas")
            }
            IconButton(onClick = onExpand) { Icon(Icons.Outlined.Fullscreen, "Escribir a pantalla completa") }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        if (reading && value.text.isNotBlank()) {
            Text(
                remember(value.text) { Markup.toAnnotatedString(value.text) }, style = StoryType.body,
                modifier = Modifier.padding(16.dp)
            )
        } else {
            MarkupBar(value, onValueChange, Modifier.padding(horizontal = 2.dp))
            ProseField(
                value, onValueChange,
                Modifier.fillMaxWidth().heightIn(min = 200.dp).padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
            )
        }
    }
}

@Composable
internal fun WritingModeScreen(
    title: String,
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    onBack: () -> Unit
) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    Scaffold(
        topBar = { VaultTopBar(title.ifBlank { "Sin título" }, onBack, authored = true, subtitle = words(value.text)) }
    ) { padding ->
        Column(Modifier.fillMaxSize().editorWindowInsets(padding), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.weight(1f).readable().fillMaxWidth().verticalScroll(rememberScrollState())) {
                ProseField(
                    value, onValueChange,
                    Modifier.fillMaxWidth().focusRequester(focus).heightIn(min = 420.dp)
                        .padding(horizontal = AppDimens.spaceLg, vertical = AppDimens.spaceXs)
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            // Junto al teclado, donde está el pulgar.
            MarkupBar(value, onValueChange, Modifier.readable().fillMaxWidth().padding(horizontal = 8.dp))
        }
    }
}

@Composable
private fun ProseField(value: TextFieldValue, onValueChange: (TextFieldValue) -> Unit, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    BasicTextField(
        value, onValueChange, modifier.semantics { contentDescription = "Texto de la escena" },
        textStyle = StoryType.body.copy(color = colors.onSurface), cursorBrush = SolidColor(colors.primary),
        keyboardOptions = KeyboardOptions(KeyboardCapitalization.Sentences),
        decorationBox = { inner ->
            Box {
                if (value.text.isEmpty()) Text(
                    "Escribe la escena…", style = StoryType.body, color = colors.onSurfaceVariant.copy(alpha = 0.7f)
                )
                inner()
            }
        }
    )
}

@Composable
private fun MarkupBar(value: TextFieldValue, onValueChange: (TextFieldValue) -> Unit, modifier: Modifier) {
    fun wrap(mark: String) {
        val edit = Markup.wrapSelection(value.text, value.selection.start, value.selection.end, mark)
        onValueChange(TextFieldValue(edit.text, edit.selection))
    }
    fun line(prefix: String) {
        val edit = Markup.toggleLinePrefix(value.text, value.selection.start, prefix)
        onValueChange(TextFieldValue(edit.text, edit.selection))
    }
    Row(modifier, horizontalArrangement = Arrangement.Start) {
        IconButton(onClick = { wrap("**") }) { Icon(Icons.Outlined.FormatBold, "Negrita") }
        IconButton(onClick = { wrap("*") }) { Icon(Icons.Outlined.FormatItalic, "Cursiva") }
        IconButton(onClick = { line("# ") }) { Icon(Icons.Outlined.Title, "Encabezado") }
        IconButton(onClick = { line("- ") }) { Icon(Icons.AutoMirrored.Outlined.FormatListBulleted, "Lista") }
    }
}

private fun words(text: String): String = when (val n = StoryProgress.countWords(text)) {
    0 -> "en blanco"
    1 -> "1 palabra"
    else -> "${number(n)} palabras"
}
