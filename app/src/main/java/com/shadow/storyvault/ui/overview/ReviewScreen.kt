package com.shadow.storyvault.ui.overview

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Done
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Undo
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import com.shadow.storyvault.domain.ReviewArea
import com.shadow.storyvault.domain.ReviewFinding
import com.shadow.storyvault.domain.ReviewTarget
import com.shadow.storyvault.ui.components.EmptyState
import com.shadow.storyvault.ui.components.SectionHeader
import com.shadow.storyvault.ui.components.Tag
import com.shadow.storyvault.ui.components.VaultCard
import com.shadow.storyvault.ui.components.VaultRow
import com.shadow.storyvault.ui.components.VaultTopBar
import com.shadow.storyvault.ui.theme.AppDimens
import com.shadow.storyvault.ui.workspace.ReviewState

/** Observaciones sobre lo ya escrito. Cada una lleva a su sitio y se puede dar por buena. */
@Composable
fun ReviewScreen(
    review: ReviewState,
    hasEvents: Boolean,
    onBack: () -> Unit,
    onOpen: (ReviewTarget) -> Unit,
    onAccept: (String, Boolean) -> Unit
) {
    var showAccepted by rememberSaveable { mutableStateOf(false) }
    Scaffold(topBar = { VaultTopBar("Revisión", onBack, subtitle = "Solo mira lo que has escrito") }) { padding ->
        if (!review.ready) return@Scaffold
        if (review.pending.isEmpty() && review.accepted.isEmpty()) {
            EmptyState(
                title = if (hasEvents) "Todo encaja" else "Aún no hay nada que revisar",
                body = if (hasEvents) "No hay contradicciones, hilos sueltos ni personajes olvidados."
                else "Cuando haya acontecimientos, aquí verás contradicciones de orden, pistas sin resolver y personajes que desaparecen.",
                modifier = Modifier.fillMaxSize().padding(padding)
            )
            return@Scaffold
        }
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = AppDimens.spaceMd, end = AppDimens.spaceMd, bottom = AppDimens.spaceXl),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (review.pending.isEmpty()) item {
                Text(
                    "Nada pendiente. Lo que diste por bueno sigue abajo.",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            ReviewArea.entries.forEach { area ->
                val group = review.pending.filter { it.area == area }.sortedByDescending { it.contradiction }
                if (group.isNotEmpty()) {
                    item(key = area.name) { SectionHeader(area.label, Modifier.padding(top = 8.dp), count = group.size) }
                    items(group, key = { it.key }) { f ->
                        FindingCard(f, false, { onOpen(f.target) }, { onAccept(f.key, true) }, Modifier.animateItem())
                    }
                }
            }
            if (review.accepted.isNotEmpty()) {
                item(key = "ok") {
                    TextButton(onClick = { showAccepted = !showAccepted }, modifier = Modifier.padding(top = 12.dp)) {
                        Icon(if (showAccepted) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, null)
                        Text("Dado por bueno (${review.accepted.size})", Modifier.padding(start = 6.dp))
                    }
                }
                if (showAccepted) items(review.accepted, key = { "ok-${it.key}" }) { f ->
                    FindingCard(f, true, { onOpen(f.target) }, { onAccept(f.key, false) }, Modifier.animateItem())
                }
            }
        }
    }
}

@Composable
private fun FindingCard(f: ReviewFinding, accepted: Boolean, onOpen: () -> Unit, onToggle: () -> Unit, modifier: Modifier) {
    VaultCard(modifier.fillMaxWidth(), onClick = onOpen) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            VaultRow(
                title = f.title, subtitle = f.detail, modifier = Modifier.weight(1f),
                trailing = {
                    if (f.contradiction && !accepted) Tag(
                        "Contradicción", Modifier.padding(start = 8.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                }
            )
            IconButton(onClick = onToggle) {
                Icon(
                    if (accepted) Icons.Outlined.Undo else Icons.Outlined.Done,
                    if (accepted) "Volver a revisar" else "Dar por bueno",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
