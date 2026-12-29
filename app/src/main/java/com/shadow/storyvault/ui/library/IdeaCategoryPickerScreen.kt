package com.shadow.storyvault.ui.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.shadow.storyvault.domain.IdeaCategory
import com.shadow.storyvault.ui.components.VaultCard
import com.shadow.storyvault.ui.components.VaultTopBar
import com.shadow.storyvault.ui.theme.AppDimens

/** La categoría solo sugiere apartados. «Libre» va primero para quien no quiera pensarlo. */
@Composable
fun IdeaCategoryPickerScreen(onBack: () -> Unit, onPick: (IdeaCategory) -> Unit) {
    val rest = IdeaCategory.entries - IdeaCategory.FREE
    Scaffold(topBar = { VaultTopBar("Nueva idea", onBack) }) { padding ->
        LazyVerticalGrid(
            GridCells.Adaptive(166.dp), Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(AppDimens.spaceMd),
            horizontalArrangement = Arrangement.spacedBy(AppDimens.spaceSm), verticalArrangement = Arrangement.spacedBy(AppDimens.spaceSm)
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                VaultCard(Modifier.fillMaxWidth(), onClick = { onPick(IdeaCategory.FREE) }, color = MaterialTheme.colorScheme.primaryContainer) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        IdeaGlyph(IdeaCategory.FREE, 40.dp)
                        Column(Modifier.padding(start = 14.dp)) {
                            Text("Escribir sin más", style = MaterialTheme.typography.titleMedium)
                            Text("Ya la clasificarás, o no.", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
            item(span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    "O empieza con unos apartados que ayudan a pensar", style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp)
                )
            }
            items(rest, key = { it.id }) { category ->
                VaultCard(Modifier.fillMaxWidth(), onClick = { onPick(category) }) {
                    Column(Modifier.heightIn(min = 148.dp).padding(14.dp)) {
                        IdeaGlyph(category)
                        Text(category.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 10.dp))
                        Text(
                            category.description, style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }
            }
        }
    }
}
