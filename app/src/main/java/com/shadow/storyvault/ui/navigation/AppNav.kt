package com.shadow.storyvault.ui.navigation

import android.app.Application
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.shadow.storyvault.StoryVaultApplication
import com.shadow.storyvault.ui.characters.CharacterCreateChooserScreen
import com.shadow.storyvault.ui.characters.CharacterEditorScreen
import com.shadow.storyvault.ui.characters.CharacterEditorViewModel
import com.shadow.storyvault.ui.characters.CastSection
import com.shadow.storyvault.ui.characters.builder.CharacterBuilderScreen
import com.shadow.storyvault.ui.characters.builder.CharacterBuilderViewModel
import com.shadow.storyvault.ui.events.EventEditorScreen
import com.shadow.storyvault.ui.events.EventEditorViewModel
import com.shadow.storyvault.ui.events.EventTypePickerScreen
import com.shadow.storyvault.domain.IdeaCategory
import com.shadow.storyvault.ui.library.IdeaCategoryPickerScreen
import com.shadow.storyvault.ui.library.IdeaEditorScreen
import com.shadow.storyvault.ui.library.IdeaEditorViewModel
import com.shadow.storyvault.ui.library.LibraryScreen
import com.shadow.storyvault.ui.library.LibraryViewModel
import com.shadow.storyvault.ui.notes.NoteEditorScreen
import com.shadow.storyvault.ui.notes.NoteEditorViewModel
import com.shadow.storyvault.ui.projects.ProjectListScreen
import com.shadow.storyvault.ui.projects.ProjectListViewModel
import com.shadow.storyvault.ui.tools.CreativeQuestionsScreen
import com.shadow.storyvault.ui.tools.CreativeQuestionsViewModel
import com.shadow.storyvault.ui.tools.IdeaMixerScreen
import com.shadow.storyvault.ui.tools.IdeaMixerViewModel
import com.shadow.storyvault.ui.tools.ToolsHubScreen
import com.shadow.storyvault.ui.tools.guide.ScriptGuideScreen
import com.shadow.storyvault.ui.tools.guide.ScriptGuideViewModel
import com.shadow.storyvault.ui.scenarios.ScenarioEditorScreen
import com.shadow.storyvault.ui.scenarios.ScenarioEditorViewModel
import com.shadow.storyvault.ui.search.SearchScreen
import com.shadow.storyvault.ui.theme.StoryVaultTheme
import com.shadow.storyvault.ui.workspace.WorkspaceScreen
import com.shadow.storyvault.ui.workspace.WorkspaceTab
import com.shadow.storyvault.ui.workspace.WorkspaceViewModel
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope

object Routes {
    const val Projects = "projects"
    const val Library = "library"
    const val LibraryNew = "library/new"
    const val Idea = "library/idea/{ideaId}"
    const val Tools = "tools"
    const val Mixer = "tools/mixer"
    const val MixerNew = "tools/mixer/new"
    const val Questions = "tools/questions"
    const val Guide = "tools/guide"
    const val Workspace = "project/{projectId}?fromGuide={fromGuide}"
    const val EventTypes = "project/{projectId}/event-types?x={x}&y={y}"
    const val Event = "project/{projectId}/event/{eventId}"
    const val CharacterNew = "project/{projectId}/character/new"
    const val CharacterBuilder = "project/{projectId}/character/builder"
    const val Character = "project/{projectId}/character/{characterId}"
    const val Scenario = "project/{projectId}/scenario/{scenarioId}"
    const val Note = "project/{projectId}/note/{noteId}"
    const val Search = "project/{projectId}/search"

    fun workspace(id: String, fromGuide: Boolean = false) =
        if (fromGuide) "project/$id?fromGuide=true" else "project/$id"
    fun eventTypes(projectId: String, x: Float, y: Float) =
        "project/$projectId/event-types?x=$x&y=$y"
    fun event(projectId: String, eventId: String) = "project/$projectId/event/$eventId"
    fun characterNew(projectId: String) = "project/$projectId/character/new"
    fun characterBuilder(projectId: String) = "project/$projectId/character/builder"
    fun character(projectId: String, characterId: String) = "project/$projectId/character/$characterId"
    fun scenario(projectId: String, scenarioId: String) = "project/$projectId/scenario/$scenarioId"
    fun note(projectId: String, noteId: String) = "project/$projectId/note/$noteId"
    fun search(projectId: String) = "project/$projectId/search"
    fun idea(ideaId: String) = "library/idea/$ideaId"
}

@Composable
fun StoryVaultRoot() {
    val context = LocalContext.current
    val application = context.applicationContext as StoryVaultApplication
    val listVm: ProjectListViewModel = viewModel()
    val theme by listVm.themeMode.collectAsStateWithLifecycle()
    StoryVaultTheme(themeMode = theme) {
        StoryVaultNavHost(application, listVm)
    }
}

@Composable
private fun StoryVaultNavHost(
    application: Application,
    listVm: ProjectListViewModel
) {
    val nav = rememberNavController()
    val scope = rememberCoroutineScope()
    val app = application as StoryVaultApplication

    NavHost(navController = nav, startDestination = Routes.Projects) {
        composable(Routes.Projects) {
            ProjectListScreen(
                viewModel = listVm,
                onOpenProject = { id -> nav.navigate(Routes.workspace(id)) },
                onOpenLibrary = { nav.navigate(Routes.Library) },
                onOpenTools = { nav.navigate(Routes.Tools) }
            )
        }
        composable(Routes.Tools) {
            ToolsHubScreen(
                onBack = { nav.popBackStack() },
                onOpenMixer = { nav.navigate(Routes.Mixer) },
                onOpenQuestions = { nav.navigate(Routes.Questions) },
                onOpenGuide = { nav.navigate(Routes.Guide) }
            )
        }
        composable(Routes.Mixer) {
            val mixer: IdeaMixerViewModel = viewModel(
                factory = IdeaMixerViewModel.factory(application)
            )
            IdeaMixerScreen(
                viewModel = mixer,
                onBack = { nav.popBackStack() },
                onCreateIdea = { nav.navigate(Routes.MixerNew) },
                onSavedIdea = { id -> nav.navigate(Routes.idea(id)) }
            )
        }
        composable(Routes.MixerNew) {
            IdeaCategoryPickerScreen(
                onBack = { nav.popBackStack() },
                onPick = { category: IdeaCategory ->
                    scope.launch {
                        val id = app.container.ideaRepository.createIdea(category)
                        nav.navigate(Routes.idea(id)) {
                            popUpTo(Routes.Mixer)
                            launchSingleTop = true
                        }
                    }
                }
            )
        }
        composable(Routes.Guide) {
            val guide: ScriptGuideViewModel = viewModel(
                factory = ScriptGuideViewModel.factory(application)
            )
            ScriptGuideScreen(
                viewModel = guide,
                onBack = { nav.popBackStack() },
                onProjectCreated = { id ->
                    nav.navigate(Routes.workspace(id, fromGuide = true)) {
                        popUpTo(Routes.Projects) { inclusive = false }
                        launchSingleTop = true
                    }
                }
            )
        }
        composable(Routes.Questions) {
            val questions: CreativeQuestionsViewModel = viewModel(
                factory = CreativeQuestionsViewModel.factory(application)
            )
            CreativeQuestionsScreen(
                viewModel = questions,
                onBack = { nav.popBackStack() },
                onSavedIdea = { id -> nav.navigate(Routes.idea(id)) }
            )
        }
        composable(Routes.Library) {
            val vm: LibraryViewModel = viewModel(factory = LibraryViewModel.factory(application))
            LibraryScreen(
                viewModel = vm,
                onBack = { nav.popBackStack() },
                onCreate = { nav.navigate(Routes.LibraryNew) },
                onOpenIdea = { id -> nav.navigate(Routes.idea(id)) }
            )
        }
        composable(Routes.LibraryNew) {
            IdeaCategoryPickerScreen(
                onBack = { nav.popBackStack() },
                onPick = { category: IdeaCategory ->
                    scope.launch {
                        val id = app.container.ideaRepository.createIdea(category)
                        nav.navigate(Routes.idea(id)) {
                            popUpTo(Routes.Library)
                            launchSingleTop = true
                        }
                    }
                }
            )
        }
        composable(
            route = Routes.Idea,
            arguments = listOf(navArgument("ideaId") { type = NavType.StringType })
        ) { entry ->
            val ideaId = entry.arguments?.getString("ideaId") ?: return@composable
            val editor: IdeaEditorViewModel = viewModel(
                factory = IdeaEditorViewModel.factory(application, ideaId)
            )
            IdeaEditorScreen(
                viewModel = editor,
                onBack = { nav.popBackStack() },
                onDelete = {
                    scope.launch {
                        app.container.ideaRepository.deleteIdea(ideaId)
                        nav.popBackStack()
                    }
                }
            )
        }
        composable(
            route = Routes.Workspace,
            arguments = listOf(
                navArgument("projectId") { type = NavType.StringType },
                navArgument("fromGuide") { type = NavType.BoolType; defaultValue = false }
            )
        ) { entry ->
            val projectId = entry.arguments?.getString("projectId") ?: return@composable
            val fromGuide = entry.arguments?.getBoolean("fromGuide") == true
            val vm: WorkspaceViewModel = viewModel(
                factory = WorkspaceViewModel.factory(application, projectId)
            )
            WorkspaceScreen(
                viewModel = vm,
                welcomeMessage = if (fromGuide) {
                    "¡Proyecto creado! Tu borrador ya está listo para desarrollarlo."
                } else {
                    null
                },
                onBack = { nav.popBackStack() },
                onCreateEvent = { x, y -> nav.navigate(Routes.eventTypes(projectId, x, y)) },
                onOpenEvent = { eventId -> nav.navigate(Routes.event(projectId, eventId)) },
                onOpenCharacter = { id -> nav.navigate(Routes.character(projectId, id)) },
                onCreateCharacter = {
                    vm.setCastSection(CastSection.Characters)
                    nav.navigate(Routes.characterNew(projectId))
                },
                onOpenScenario = { id -> nav.navigate(Routes.scenario(projectId, id)) },
                onCreateScenario = {
                    scope.launch {
                        vm.setCastSection(CastSection.Scenarios)
                        val id = app.container.repository.createScenario(projectId)
                        nav.navigate(Routes.scenario(projectId, id))
                    }
                },
                onOpenNote = { id -> nav.navigate(Routes.note(projectId, id)) },
                onCreateNote = {
                    scope.launch {
                        val id = app.container.repository.createNote(projectId)
                        nav.navigate(Routes.note(projectId, id))
                    }
                },
                onCreateNoteAt = { x, y ->
                    scope.launch {
                        val id = app.container.repository.createNote(projectId, canvasX = x, canvasY = y)
                        nav.navigate(Routes.note(projectId, id))
                    }
                },
                onSearch = { nav.navigate(Routes.search(projectId)) }
            )
        }
        composable(
            route = Routes.EventTypes,
            arguments = listOf(
                navArgument("projectId") { type = NavType.StringType },
                navArgument("x") { type = NavType.FloatType; defaultValue = 160f },
                navArgument("y") { type = NavType.FloatType; defaultValue = 160f }
            )
        ) { entry ->
            val projectId = entry.arguments?.getString("projectId") ?: return@composable
            val x = entry.arguments?.getFloat("x") ?: 160f
            val y = entry.arguments?.getFloat("y") ?: 160f
            val workspace = sharedWorkspace(application, projectId, nav)
            EventTypePickerScreen(
                onBack = { nav.popBackStack() },
                onConfirm = { types ->
                    workspace.createEvent(types, x, y) { eventId ->
                        nav.navigate(Routes.event(projectId, eventId)) {
                            popUpTo(Routes.workspace(projectId))
                            launchSingleTop = true
                        }
                    }
                }
            )
        }
        composable(
            route = Routes.Event,
            arguments = listOf(
                navArgument("projectId") { type = NavType.StringType },
                navArgument("eventId") { type = NavType.StringType }
            )
        ) { entry ->
            val projectId = entry.arguments?.getString("projectId") ?: return@composable
            val eventId = entry.arguments?.getString("eventId") ?: return@composable
            val workspace = sharedWorkspace(application, projectId, nav)
            val editor: EventEditorViewModel = viewModel(
                factory = EventEditorViewModel.factory(application, eventId)
            )
            val acts by workspace.acts.collectAsStateWithLifecycle()
            val lines by workspace.storyLines.collectAsStateWithLifecycle()
            val characters by workspace.characters.collectAsStateWithLifecycle()
            val scenarios by workspace.scenarios.collectAsStateWithLifecycle()
            val connections by workspace.connections.collectAsStateWithLifecycle()
            val relations by workspace.eventRelations.collectAsStateWithLifecycle()
            val events by workspace.events.collectAsStateWithLifecycle()
            EventEditorScreen(
                viewModel = editor,
                acts = acts,
                storyLines = lines,
                characters = characters,
                scenarios = scenarios,
                connections = connections,
                relations = relations,
                events = events,
                onBack = { nav.popBackStack() },
                onDelete = {
                    workspace.deleteEvent(eventId)
                    nav.popBackStack()
                },
                onDeleteConnection = workspace::deleteConnection,
                onAddRelation = { targetId, type ->
                    workspace.addEventRelation(eventId, targetId, type)
                },
                onUpdateRelation = workspace::updateEventRelation,
                onDeleteRelation = workspace::deleteEventRelation,
                onOpenCharacter = { id -> nav.navigate(Routes.character(projectId, id)) },
                onOpenScenario = { id -> nav.navigate(Routes.scenario(projectId, id)) },
                onDuplicate = {
                    workspace.duplicateEvent(eventId) { newId ->
                        nav.navigate(Routes.event(projectId, newId))
                    }
                },
                onCommitEdit = workspace::recordEventEdit
            )
        }
        composable(
            route = Routes.CharacterNew,
            arguments = listOf(navArgument("projectId") { type = NavType.StringType })
        ) { entry ->
            val projectId = entry.arguments?.getString("projectId") ?: return@composable
            CharacterCreateChooserScreen(
                onBack = { nav.popBackStack() },
                onCreateFromScratch = {
                    scope.launch {
                        val id = app.container.repository.createCharacter(projectId)
                        nav.navigate(Routes.character(projectId, id)) {
                            popUpTo(Routes.characterNew(projectId)) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                },
                onCreateWithHelp = {
                    nav.navigate(Routes.characterBuilder(projectId))
                }
            )
        }
        composable(
            route = Routes.CharacterBuilder,
            arguments = listOf(navArgument("projectId") { type = NavType.StringType })
        ) { entry ->
            val projectId = entry.arguments?.getString("projectId") ?: return@composable
            val builder: CharacterBuilderViewModel = viewModel(
                factory = CharacterBuilderViewModel.factory(application, projectId)
            )
            CharacterBuilderScreen(
                viewModel = builder,
                onBack = { nav.popBackStack() },
                onCreated = { id ->
                    nav.navigate(Routes.character(projectId, id)) {
                        popUpTo(Routes.workspace(projectId))
                        launchSingleTop = true
                    }
                }
            )
        }
        composable(
            route = Routes.Character,
            arguments = listOf(
                navArgument("projectId") { type = NavType.StringType },
                navArgument("characterId") { type = NavType.StringType }
            )
        ) { entry ->
            val projectId = entry.arguments?.getString("projectId") ?: return@composable
            val characterId = entry.arguments?.getString("characterId") ?: return@composable
            val workspace = sharedWorkspace(application, projectId, nav)
            val editor: CharacterEditorViewModel = viewModel(
                factory = CharacterEditorViewModel.factory(application, characterId)
            )
            val characters by workspace.characters.collectAsStateWithLifecycle()
            val events by workspace.events.collectAsStateWithLifecycle()
            CharacterEditorScreen(
                viewModel = editor,
                allCharacters = characters,
                allEvents = events,
                onBack = { nav.popBackStack() },
                onDelete = {
                    workspace.deleteCharacter(characterId)
                    nav.popBackStack()
                },
                onOpenEvent = { id -> nav.navigate(Routes.event(projectId, id)) },
                onCommitEdit = workspace::recordCharacterEdit
            )
        }
        composable(
            route = Routes.Scenario,
            arguments = listOf(
                navArgument("projectId") { type = NavType.StringType },
                navArgument("scenarioId") { type = NavType.StringType }
            )
        ) { entry ->
            val projectId = entry.arguments?.getString("projectId") ?: return@composable
            val scenarioId = entry.arguments?.getString("scenarioId") ?: return@composable
            val workspace = sharedWorkspace(application, projectId, nav)
            val editor: ScenarioEditorViewModel = viewModel(
                factory = ScenarioEditorViewModel.factory(application, scenarioId)
            )
            val events by workspace.events.collectAsStateWithLifecycle()
            ScenarioEditorScreen(
                viewModel = editor,
                events = events,
                onBack = { nav.popBackStack() },
                onDelete = {
                    workspace.deleteScenario(scenarioId)
                    nav.popBackStack()
                },
                onOpenEvent = { id -> nav.navigate(Routes.event(projectId, id)) },
                onCommitEdit = workspace::recordScenarioEdit
            )
        }
        composable(
            route = Routes.Search,
            arguments = listOf(navArgument("projectId") { type = NavType.StringType })
        ) { entry ->
            val projectId = entry.arguments?.getString("projectId") ?: return@composable
            val workspace = sharedWorkspace(application, projectId, nav)
            val query by workspace.searchQuery.collectAsStateWithLifecycle()
            val results by workspace.searchResults.collectAsStateWithLifecycle()
            SearchScreen(
                query = query,
                results = results,
                onQueryChange = workspace::setSearchQuery,
                onBack = { nav.popBackStack() },
                onOpenEvent = { id -> nav.navigate(Routes.event(projectId, id)) },
                onOpenCharacter = { id -> nav.navigate(Routes.character(projectId, id)) },
                onOpenScenario = { id -> nav.navigate(Routes.scenario(projectId, id)) }
            )
        }
        composable(
            route = Routes.Note,
            arguments = listOf(
                navArgument("projectId") { type = NavType.StringType },
                navArgument("noteId") { type = NavType.StringType }
            )
        ) { entry ->
            val projectId = entry.arguments?.getString("projectId") ?: return@composable
            val noteId = entry.arguments?.getString("noteId") ?: return@composable
            val workspace = sharedWorkspace(application, projectId, nav)
            val editor: NoteEditorViewModel = viewModel(
                factory = NoteEditorViewModel.factory(application, noteId)
            )
            NoteEditorScreen(
                viewModel = editor,
                onBack = { nav.popBackStack() },
                onDelete = {
                    workspace.deleteNote(noteId)
                    nav.popBackStack()
                },
                onConvert = {
                    val keepNotes = workspace.tab.value == WorkspaceTab.Notes
                    workspace.convertNote(noteId) { eventId ->
                        nav.navigate(Routes.event(projectId, eventId)) {
                            popUpTo(Routes.workspace(projectId))
                        }
                        if (keepNotes) workspace.setTab(WorkspaceTab.Notes)
                    }
                }
            )
        }
    }
}

@Composable
private fun sharedWorkspace(
    application: Application,
    projectId: String,
    nav: NavHostController
): WorkspaceViewModel {
    val parent = remember(projectId) {
        runCatching { nav.getBackStackEntry(Routes.workspace(projectId)) }.getOrNull()
    }
    return if (parent != null) {
        viewModel(
            viewModelStoreOwner = parent,
            factory = WorkspaceViewModel.factory(application, projectId)
        )
    } else {
        viewModel(factory = WorkspaceViewModel.factory(application, projectId))
    }
}
