package com.shadow.storyvault.ui.library

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.AltRoute
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Diversity1
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.TheaterComedy
import androidx.compose.material.icons.outlined.Token
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.shadow.storyvault.domain.IdeaCategory
import com.shadow.storyvault.ui.theme.Dye
import com.shadow.storyvault.ui.theme.Dyes
import com.shadow.storyvault.ui.theme.LocalDarkTheme

val IdeaCategory.icon: ImageVector
    get() = when (this) {
        IdeaCategory.SCENE -> Icons.Outlined.Movie
        IdeaCategory.PLOT -> Icons.Outlined.AutoStories
        IdeaCategory.CONFLICT -> Icons.Outlined.Bolt
        IdeaCategory.TWIST -> Icons.AutoMirrored.Outlined.AltRoute
        IdeaCategory.FORESHADOWING -> Icons.Outlined.Key
        IdeaCategory.ARC -> Icons.AutoMirrored.Outlined.TrendingUp
        IdeaCategory.CHARACTER -> Icons.Outlined.Person
        IdeaCategory.ARCHETYPE -> Icons.Outlined.TheaterComedy
        IdeaCategory.RELATION -> Icons.Outlined.Diversity1
        IdeaCategory.DIALOGUE -> Icons.Outlined.Forum
        IdeaCategory.THEME -> Icons.Outlined.Psychology
        IdeaCategory.LESSON -> Icons.Outlined.School
        IdeaCategory.SYMBOL -> Icons.Outlined.Token
        IdeaCategory.VISUAL -> Icons.Outlined.Palette
        IdeaCategory.WORLD -> Icons.Outlined.Public
        IdeaCategory.FREE -> Icons.Outlined.Lightbulb
    }

/** Nombre en pantalla. El de dominio se conserva porque va en las copias y en las pruebas. */
val IdeaCategory.title: String get() = if (this == IdeaCategory.FORESHADOWING) "Anticipación" else label

val IdeaCategory.dye: Dye get() = Dyes.all[ordinal % Dyes.all.size]

@Composable
fun IdeaGlyph(category: IdeaCategory, size: Dp = 32.dp, modifier: Modifier = Modifier) {
    val dark = LocalDarkTheme.current
    Box(
        modifier.size(size).background(category.dye.wash(dark), RoundedCornerShape(size * 0.28f)),
        contentAlignment = Alignment.Center
    ) { Icon(category.icon, null, Modifier.size(size * 0.58f), tint = category.dye.onWash(dark)) }
}

@Composable
fun FavoriteButton(favorite: Boolean, onToggle: () -> Unit, modifier: Modifier = Modifier) {
    IconButton(onToggle, modifier) {
        Icon(
            if (favorite) Icons.Rounded.Star else Icons.Outlined.StarOutline,
            if (favorite) "Quitar de favoritas" else "Marcar favorita",
            tint = if (favorite) Dyes.all[3].ink(LocalDarkTheme.current) else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
