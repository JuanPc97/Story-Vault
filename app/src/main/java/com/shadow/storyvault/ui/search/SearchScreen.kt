package com.shadow.storyvault.ui.search

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.style.TextOverflow
import com.shadow.storyvault.domain.ProjectSearchResults
import com.shadow.storyvault.ui.components.SectionLabel
import com.shadow.storyvault.ui.theme.AppDimens

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    query: String,
    results: ProjectSearchResults,
    onQueryChange: (String) -> Unit,
    onBack: () -> Unit,
    onOpenEvent: (String) -> Unit,
    onOpenCharacter: (String) -> Unit,
    onOpenScenario: (String) -> Unit
) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Buscar") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Volver")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = AppDimens.spaceMd),
            verticalArrangement = Arrangement.spacedBy(AppDimens.spaceXs)
        ) {
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focus)
                        .padding(vertical = AppDimens.spaceSm),
                    label = { Text("Buscar en proyecto…") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    singleLine = true
                )
            }
            when {
                query.isBlank() -> item {
                    Text(
                        "Título, resumen, desarrollo, personaje o escenario.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                results.isEmpty -> item {
                    Text(
                        "Sin coincidencias.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                else -> {
                    if (results.events.isNotEmpty()) {
                        item { SectionLabel("Eventos") }
                        items(results.events, key = { it.id }) { event ->
                            SearchHit(
                                title = event.title.ifBlank { "Sin título" },
                                subtitle = event.summary.trim().ifBlank { null },
                                onClick = { onOpenEvent(event.id) }
                            )
                        }
                    }
                    if (results.characters.isNotEmpty()) {
                        item { SectionLabel("Personajes") }
                        items(results.characters, key = { it.id }) { character ->
                            SearchHit(
                                title = character.name.ifBlank { "Sin nombre" },
                                subtitle = character.role,
                                onClick = { onOpenCharacter(character.id) }
                            )
                        }
                    }
                    if (results.scenarios.isNotEmpty()) {
                        item { SectionLabel("Escenarios") }
                        items(results.scenarios, key = { it.id }) { scenario ->
                            SearchHit(
                                title = scenario.name.ifBlank { "Sin nombre" },
                                subtitle = scenario.description.trim().ifBlank { null },
                                onClick = { onOpenScenario(scenario.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchHit(
    title: String,
    subtitle: String?,
    onClick: () -> Unit
) {
    Column(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = AppDimens.spaceXs)
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (!subtitle.isNullOrBlank()) {
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        HorizontalDivider(modifier = Modifier.padding(top = AppDimens.spaceXs))
    }
}
