package com.shadow.storyvault.ui.projects

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.shadow.storyvault.StoryVaultApplication
import com.shadow.storyvault.data.backup.RestoreResult
import com.shadow.storyvault.data.model.Project
import com.shadow.storyvault.data.model.ProjectSummary
import com.shadow.storyvault.data.prefs.ThemeMode
import com.shadow.storyvault.domain.ProjectStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Una historia tal como se enseña en la estantería. */
data class ShelfItem(val project: Project, val summary: ProjectSummary)

/** @property current la última que se abrió: es la que se ofrece para continuar. */
data class Shelf(val current: ShelfItem?, val others: List<ShelfItem>) {
    val isEmpty: Boolean get() = current == null
}

class ProjectListViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as StoryVaultApplication
    private val repo = app.container.repository
    private val prefs = app.container.preferences

    /** Nulo mientras se lee la base: así no se enseña «vacío» durante un instante. */
    val shelf: StateFlow<Shelf?> = combine(
        repo.observeProjects(), repo.observeProjectSummaries(), prefs.lastProjectId
    ) { projects, summaries, last ->
        val items = projects.map { ShelfItem(it, summaries[it.id] ?: ProjectSummary()) }
        val current = items.find { it.project.id == last } ?: items.firstOrNull()
        Shelf(current, items - setOfNotNull(current))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val themeMode: StateFlow<ThemeMode> = prefs.themeMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ThemeMode.SYSTEM)

    fun createProject(name: String, onCreated: (String) -> Unit) {
        viewModelScope.launch {
            val id = repo.createProject(name)
            prefs.setLastProjectId(id)
            onCreated(id)
        }
    }

    fun saveDetails(id: String, name: String, synopsis: String, status: ProjectStatus) {
        viewModelScope.launch {
            repo.renameProject(id, name)
            repo.updateProjectDetails(id, synopsis, status)
        }
    }

    fun setCover(project: Project, uri: Uri?) {
        viewModelScope.launch {
            val path = uri?.let {
                withContext(Dispatchers.IO) { app.container.imageStore.copyFromUri(it) } ?: return@launch
            }
            repo.updateProjectImage(project.id, path)
            app.container.imageStore.delete(project.imagePath)
        }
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

    /** Lo que hay que contar tras guardar o recuperar una copia. */
    val notice = MutableStateFlow<String?>(null)

    /** Guardar o recuperar puede tardar si hay muchas imágenes. */
    val working = MutableStateFlow<String?>(null)

    fun saveBackup(target: Uri, projectId: String?) = work("Guardando la copia…") {
        if (app.container.backup.export(target, projectId)) {
            if (projectId == null) "Copia guardada, con todas las historias y la Biblioteca. Consérvala fuera de este teléfono."
            else "Copia guardada. Puedes recuperarla aquí o en otro dispositivo con StoryVault."
        } else "No se pudo guardar la copia. Comprueba que haya espacio y prueba en otra carpeta. Tus historias no han cambiado."
    }

    fun restoreBackup(source: Uri) = work("Recuperando…") {
        when (val r = app.container.backup.restore(source)) {
            is RestoreResult.Done -> summary(r)
            RestoreResult.NotABackup -> "Ese archivo no es una copia de StoryVault. No se ha cambiado nada."
            RestoreResult.Newer -> "La copia se hizo con una versión más nueva de StoryVault. Actualiza la aplicación y vuelve a intentarlo."
            RestoreResult.Failed -> "No se pudo leer la copia; puede estar incompleta. No se ha cambiado nada."
        }
    }

    private fun work(label: String, block: suspend () -> String) {
        if (working.value != null) return
        working.value = label
        viewModelScope.launch {
            try {
                notice.value = block()
            } finally {
                working.value = null
            }
        }
    }

    private fun summary(r: RestoreResult.Done): String {
        val parts = buildList {
            when (r.projects.size) {
                0 -> Unit
                1 -> add("Se ha añadido «${r.projects.single()}».")
                else -> add("Se han añadido ${r.projects.size} historias.")
            }
            if (r.ideas > 0) add(if (r.ideas == 1) "Una idea nueva en la Biblioteca." else "${r.ideas} ideas nuevas en la Biblioteca.")
            if (r.repeatedIdeas > 0) add("Las ideas que ya tenías no se han repetido.")
            if (r.missingImages > 0) add(if (r.missingImages == 1) "Falta una imagen que no venía en la copia." else "Faltan ${r.missingImages} imágenes que no venían en la copia.")
        }
        return parts.joinToString(" ").ifBlank { "La copia estaba vacía." }
    }

    fun setTheme(mode: ThemeMode) {
        viewModelScope.launch { prefs.setThemeMode(mode) }
    }

    fun rememberProject(id: String) {
        viewModelScope.launch { prefs.setLastProjectId(id) }
    }
}
