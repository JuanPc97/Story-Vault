package com.shadow.storyvault.ui.overview

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Notes
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.FactCheck
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.shadow.storyvault.data.model.Character
import com.shadow.storyvault.data.model.Event
import com.shadow.storyvault.data.model.Project
import com.shadow.storyvault.data.model.Secret
import com.shadow.storyvault.data.model.StoryLine
import com.shadow.storyvault.domain.ProjectStatus
import com.shadow.storyvault.domain.StoryProgress
import com.shadow.storyvault.ui.components.EventBadge
import com.shadow.storyvault.ui.components.PersonAvatar
import com.shadow.storyvault.ui.components.ScrollRow
import com.shadow.storyvault.ui.components.SectionHeader
import com.shadow.storyvault.ui.components.StoryCover
import com.shadow.storyvault.ui.components.Tag
import com.shadow.storyvault.ui.components.ThreadProgress
import com.shadow.storyvault.ui.components.VaultCard
import com.shadow.storyvault.ui.components.VaultRow
import com.shadow.storyvault.ui.components.plural
import com.shadow.storyvault.ui.components.relativeDate
import com.shadow.storyvault.ui.components.threadColor
import com.shadow.storyvault.ui.theme.AppDimens
import com.shadow.storyvault.ui.theme.StoryType
import com.shadow.storyvault.ui.workspace.ReviewState
import java.text.NumberFormat
import java.util.Locale

/** Puerta de entrada al proyecto: dónde lo dejaste, cuánto llevas y qué queda suelto. */
@Composable
fun OverviewScreen(
    project: Project,
    progress: StoryProgress,
    events: List<Event>,
    storyLines: List<StoryLine>,
    characters: List<Character>,
    secrets: List<Secret>,
    review: ReviewState,
    wide: Boolean,
    onEditDetails: () -> Unit,
    onOpenEvent: (String) -> Unit,
    onOpenCharacter: (String) -> Unit,
    onOpenReview: () -> Unit,
    onOpenSecrets: () -> Unit,
    onManageThreads: () -> Unit,
    onCreateEvent: () -> Unit,
    onCreateCharacter: () -> Unit,
    onCreateNote: () -> Unit,
    onShowCast: () -> Unit
) {
    val latest = remember(events) { events.maxByOrNull { it.updatedAt } }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = AppDimens.spaceMd),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            Modifier.widthIn(max = 1040.dp).fillMaxWidth().padding(top = 8.dp, bottom = AppDimens.spaceXl),
            verticalArrangement = Arrangement.spacedBy(AppDimens.spaceLg)
        ) {
            Header(project, progress, onEditDetails)
            if (events.isEmpty()) {
                StartHere(onCreateEvent, onCreateCharacter, onCreateNote)
            } else if (wide) {
                Row(horizontalArrangement = Arrangement.spacedBy(AppDimens.spaceLg)) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(AppDimens.spaceLg)) {
                        latest?.let { Resume(it, onOpenEvent) }
                        Progress(progress)
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(AppDimens.spaceLg)) {
                        Continuity(review, secrets, onOpenReview, onOpenSecrets)
                        Threads(storyLines, events, onManageThreads)
                    }
                }
            } else {
                latest?.let { Resume(it, onOpenEvent) }
                Progress(progress)
                Continuity(review, secrets, onOpenReview, onOpenSecrets)
                Threads(storyLines, events, onManageThreads)
            }
            if (characters.isNotEmpty()) People(characters, events, onOpenCharacter, onShowCast)
        }
    }
}

@Composable
private fun Header(project: Project, progress: StoryProgress, onEdit: () -> Unit) {
    val soft = MaterialTheme.colorScheme.onSurfaceVariant
    VaultCard(onClick = onEdit, color = Color.Transparent, border = Color.Transparent) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            StoryCover(
                project.id, project.name, project.imagePath,
                Modifier.width(92.dp).aspectRatio(0.7f), showTitle = false
            )
            Column(Modifier.weight(1f).padding(start = AppDimens.spaceMd)) {
                Text(project.name, style = StoryType.headline, maxLines = 3, overflow = TextOverflow.Ellipsis)
                Text(
                    project.synopsis.ifBlank { "Añade una sinopsis: de qué va, en dos o tres frases." },
                    style = StoryType.excerpt, color = soft, maxLines = 4, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 4.dp)
                )
                Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (project.status != ProjectStatus.ACTIVE) Tag(project.status.label)
                    if (progress.words > 0) Tag("${number(progress.words)} palabras")
                }
            }
        }
    }
}

@Composable
private fun StartHere(onEvent: () -> Unit, onCharacter: () -> Unit, onNote: () -> Unit) {
    Column {
        SectionHeader("Empieza por donde quieras")
        VaultCard {
            VaultRow(
                "Algo que ocurre", subtitle = "Una escena, un giro, el final… lo que ya tengas claro.",
                leading = { RowIcon(Icons.Outlined.Add) }, chevron = true, onClick = onEvent
            )
            HorizontalDivider()
            VaultRow(
                "Alguien", subtitle = "La persona a la que le pasa la historia.",
                leading = { RowIcon(Icons.Outlined.PersonAdd) }, chevron = true, onClick = onCharacter
            )
            HorizontalDivider()
            VaultRow(
                "Una idea suelta", subtitle = "Apúntala ahora y decide después dónde va.",
                leading = { RowIcon(Icons.AutoMirrored.Outlined.Notes) }, chevron = true, onClick = onNote
            )
        }
    }
}

@Composable
private fun Resume(event: Event, onOpen: (String) -> Unit) {
    Column {
        SectionHeader("Sigue donde lo dejaste")
        VaultCard(Modifier.fillMaxWidth(), onClick = { onOpen(event.id) }) {
            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                EventBadge(event, size = 40.dp)
                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                    Text(
                        event.title.ifBlank { "Sin título" }, style = StoryType.subtitle,
                        maxLines = 2, overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        event.developmentText.trim().takeLast(110).substringAfter(' ').ifBlank { null }?.let { "…$it" }
                            ?: event.summary.ifBlank { "Todavía en blanco" },
                        style = StoryType.excerpt, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2, overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        "Editado ${relativeDate(event.updatedAt)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                Icon(Icons.Outlined.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/** Cuánto hay escrito en cada acto. Los actos son pocos y se comparan entre sí. */
@Composable
private fun Progress(progress: StoryProgress) {
    Column {
        SectionHeader("Lo que llevas escrito")
        VaultCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    "${progress.written} de ${plural(progress.events, "acontecimiento", "acontecimientos")} con texto",
                    style = MaterialTheme.typography.titleSmall
                )
                progress.acts.forEach { act ->
                    Column {
                        Row {
                            Text(
                                act.act.name, style = MaterialTheme.typography.bodyMedium, maxLines = 1,
                                overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f)
                            )
                            Text(
                                when {
                                    act.total == 0 -> "vacío"
                                    act.words > 0 -> "${act.written}/${act.total} · ${number(act.words)} pal."
                                    else -> "${act.written}/${act.total}"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        ThreadProgress(
                            if (act.total == 0) 0f else act.written / act.total.toFloat(),
                            Modifier.fillMaxWidth().height(7.dp),
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Continuity(review: ReviewState, secrets: List<Secret>, onReview: () -> Unit, onSecrets: () -> Unit) {
    val contradictions = review.pending.count { it.contradiction }
    val open = secrets.count { it.revealEventId == null }
    Column {
        SectionHeader("Continuidad")
        VaultCard(Modifier.fillMaxWidth()) {
            VaultRow(
                title = "Revisión",
                subtitle = when {
                    !review.ready -> "Leyendo la historia…"
                    review.pending.isEmpty() -> "Nada suelto por ahora"
                    contradictions > 0 -> plural(contradictions, "contradicción", "contradicciones") +
                        (review.pending.size - contradictions).let { if (it > 0) " y ${plural(it, "detalle", "detalles")}" else "" }
                    else -> plural(review.pending.size, "detalle por mirar", "detalles por mirar")
                },
                leading = {
                    RowIcon(
                        Icons.Outlined.FactCheck,
                        if (contradictions > 0) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.secondary
                    )
                },
                chevron = true, onClick = onReview
            )
            HorizontalDivider()
            VaultRow(
                title = "Misterios y promesas",
                subtitle = when {
                    secrets.isEmpty() -> "Sigue tus pistas y dónde se revelan"
                    open == 0 -> plural(secrets.size, "resuelto", "resueltos")
                    else -> "${plural(open, "abierto", "abiertos")} de ${secrets.size}"
                },
                leading = { RowIcon(Icons.Outlined.Key) }, chevron = true, onClick = onSecrets
            )
        }
    }
}

@Composable
private fun Threads(lines: List<StoryLine>, events: List<Event>, onManage: () -> Unit) {
    val counts = remember(events) { events.flatMap { it.storyLineIds }.groupingBy { it }.eachCount() }
    val top = (counts.values.maxOrNull() ?: 1).toFloat()
    Column {
        SectionHeader("Tramas", actionLabel = "Gestionar", onAction = onManage)
        VaultCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                lines.forEach { line ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            line.name, style = MaterialTheme.typography.bodyMedium, maxLines = 1,
                            overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f)
                        )
                        ThreadProgress(
                            (counts[line.id] ?: 0) / top, Modifier.weight(1f).height(5.dp), color = line.threadColor()
                        )
                        Text(
                            "${counts[line.id] ?: 0}", style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 10.dp).widthIn(min = 18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun People(characters: List<Character>, events: List<Event>, onOpen: (String) -> Unit, onAll: () -> Unit) {
    val sorted = remember(characters, events) {
        val seen = events.flatMap { it.characterIds }.groupingBy { it }.eachCount()
        characters.sortedByDescending { seen[it.id] ?: 0 }
    }
    Column {
        SectionHeader("Elenco", count = characters.size, actionLabel = "Ver todo", onAction = onAll)
        ScrollRow(spacing = 4.dp) {
            sorted.take(12).forEach { person ->
                VaultCard(onClick = { onOpen(person.id) }, color = Color.Transparent, border = Color.Transparent) {
                    Column(Modifier.width(76.dp).padding(vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        PersonAvatar(person.id, person.name, person.imagePath, size = 54.dp)
                        Text(
                            person.name.ifBlank { "Sin nombre" }.substringBefore(' '),
                            style = StoryType.small, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun RowIcon(icon: ImageVector, tint: Color = MaterialTheme.colorScheme.primary) {
    Box(Modifier.size(32.dp), contentAlignment = Alignment.Center) { Icon(icon, null, tint = tint) }
}

internal fun number(n: Int): String = NumberFormat.getIntegerInstance(Locale.forLanguageTag("es-ES")).format(n)
