package com.shadow.storyvault.ui.events

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.shadow.storyvault.domain.EventTypeGroup
import com.shadow.storyvault.domain.EventTypeKind
import com.shadow.storyvault.ui.components.SelectableChip
import com.shadow.storyvault.ui.theme.AppDimens

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventTypePickerScreen(
    onBack: () -> Unit,
    onConfirm: (List<String>) -> Unit
) {
    val selected = remember { mutableStateListOf<String>() }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("¿Qué ocurre?") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Volver")
                    }
                },
                actions = {
                    TextButton(
                        onClick = { onConfirm(selected.ifEmpty { listOf(EventTypeKind.CUSTOM.id) }) }
                    ) { Text("Continuar") }
                }
            )
        }
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(AppDimens.spaceMd)
        ) {
            Text(
                "Elige uno o varios tipos. Son una ayuda para pensar, no una estructura rígida.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = AppDimens.spaceLg)
            )
            EventTypePickerBody(
                selectedIds = selected,
                onToggle = { id ->
                    if (id in selected) selected.remove(id) else selected.add(id)
                }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EventTypePickerBody(
    selectedIds: List<String>,
    onToggle: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier.fillMaxWidth()) {
        EventTypeGroup.entries.forEach { group ->
            val types = EventTypeKind.entries.filter { it.group == group }
            if (types.isEmpty()) return@forEach
            Text(
                group.label,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(bottom = AppDimens.spaceXs, top = AppDimens.spaceSm)
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(AppDimens.spaceXs),
                verticalArrangement = Arrangement.spacedBy(AppDimens.spaceXs),
                modifier = Modifier.fillMaxWidth()
            ) {
                types.forEach { type ->
                    SelectableChip(
                        selected = type.id in selectedIds,
                        onClick = { onToggle(type.id) },
                        label = type.label,
                        leadingIcon = type.icon()
                    )
                }
            }
        }
    }
}
