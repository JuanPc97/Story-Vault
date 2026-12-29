package com.shadow.storyvault.ui.navigation

import com.shadow.storyvault.ui.components.BarLabel
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.Handyman
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration

enum class HomeTab(val label: String, val icon: ImageVector) {
    Stories("Historias", Icons.AutoMirrored.Outlined.MenuBook),
    Library("Biblioteca", Icons.Outlined.Lightbulb),
    Workshop("Taller", Icons.Outlined.Handyman)
}

/** Primer nivel: tres sitios siempre a la vista en lugar de tarjetas que se confunden con proyectos. */
@Composable
fun HomeShell(content: @Composable (HomeTab) -> Unit) {
    var tab by rememberSaveable { mutableStateOf(HomeTab.Stories) }
    val states = rememberSaveableStateHolder()
    val wide = LocalConfiguration.current.screenWidthDp >= 600
    BackHandler(tab != HomeTab.Stories) { tab = HomeTab.Stories }
    val page: @Composable () -> Unit = { states.SaveableStateProvider(tab.name) { content(tab) } }
    if (wide) {
        Row(Modifier.fillMaxSize()) {
            NavigationRail(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                HomeTab.entries.forEach {
                    NavigationRailItem(tab == it, { tab = it }, { Icon(it.icon, null) }, label = { BarLabel(it.label) })
                }
            }
            Box(Modifier.weight(1f), contentAlignment = Alignment.TopCenter) { page() }
        }
    } else {
        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                    HomeTab.entries.forEach {
                        NavigationBarItem(tab == it, { tab = it }, { Icon(it.icon, null) }, label = { BarLabel(it.label) })
                    }
                }
            }
        ) { padding -> Box(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)) { page() } }
    }
}
