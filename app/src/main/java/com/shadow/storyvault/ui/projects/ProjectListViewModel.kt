package com.shadow.storyvault.ui.projects

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.shadow.storyvault.StoryVaultApplication
import com.shadow.storyvault.data.model.Project
import com.shadow.storyvault.data.prefs.ThemeMode
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ProjectListViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as StoryVaultApplication
    private val repo = app.container.repository
    private val prefs = app.container.preferences

    val projects: StateFlow<List<Project>> = repo.observeProjects()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val themeMode: StateFlow<ThemeMode> = prefs.themeMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ThemeMode.SYSTEM)

    fun createProject(name: String, onCreated: (String) -> Unit) {
        viewModelScope.launch {
            val id = repo.createProject(name)
            prefs.setLastProjectId(id)
            onCreated(id)
        }
    }

    fun renameProject(id: String, name: String) {
        viewModelScope.launch { repo.renameProject(id, name) }
    }

    fun deleteProject(id: String) {
        viewModelScope.launch { repo.deleteProject(id) }
    }

    fun seedDemo(onCreated: (String) -> Unit) {
        viewModelScope.launch {
            val id = repo.seedDemoProject()
            prefs.setLastProjectId(id)
            onCreated(id)
        }
    }

    fun setTheme(mode: ThemeMode) {
        viewModelScope.launch { prefs.setThemeMode(mode) }
    }

    fun rememberProject(id: String) {
        viewModelScope.launch { prefs.setLastProjectId(id) }
    }
}
