package com.shadow.storyvault.ui.tools

import android.app.Application
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.shadow.storyvault.StoryVaultApplication
import com.shadow.storyvault.domain.CreativeQuestions
import com.shadow.storyvault.domain.QuestionBrowseState
import com.shadow.storyvault.domain.QuestionCategory
import com.shadow.storyvault.ui.components.editorWindowInsets
import com.shadow.storyvault.ui.components.keepVisibleOnFocus
import com.shadow.storyvault.ui.theme.AppDimens
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class CreativeQuestionsViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = (application as StoryVaultApplication).container.ideaRepository
    private val ui = MutableStateFlow(QuestionBrowseState())
    val state = ui.asStateFlow()

    fun pickCategory(category: QuestionCategory) {
        ui.value = CreativeQuestions.start(category)
    }

    fun clearCategory() {
        val answers = ui.value.answers
        ui.value = QuestionBrowseState(answers = answers)
    }

    fun setAnswer(text: String) {
        ui.update { CreativeQuestions.setAnswer(it, text) }
    }

    fun another() {
        ui.update { CreativeQuestions.another(it) }
    }

    fun randomAny() {
        ui.update { CreativeQuestions.randomAny(it) }
    }

    fun previous() {
        ui.update { CreativeQuestions.previous(it) }
    }

    fun saveAsIdea(onDone: (String) -> Unit) {
        val current = ui.value.current ?: return
        val seed = CreativeQuestions.toSeed(current, ui.value.answer)
        viewModelScope.launch {
            onDone(repo.createPreparedIdea(seed))
        }
    }

    companion object {
        fun factory(application: Application): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return CreativeQuestionsViewModel(application) as T
                }
            }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreativeQuestionsScreen(
    viewModel: CreativeQuestionsViewModel,
    onBack: () -> Unit,
    onSavedIdea: (String) -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val current = state.current

    BackHandler(enabled = current != null) { viewModel.clearCategory() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(state.category?.label ?: "Preguntas") },
                navigationIcon = {
                    IconButton(onClick = {
                        if (current != null) viewModel.clearCategory() else onBack()
                    }) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Volver")
                    }
                }
            )
        }
    ) { padding ->
        if (current == null) {
            CategoryGrid(
                padding = padding,
                onPick = viewModel::pickCategory
            )
        } else {
            QuestionPane(
                state = state,
                padding = padding,
                onAnswer = viewModel::setAnswer,
                onPrevious = viewModel::previous,
                onAnother = viewModel::another,
                onRandom = viewModel::randomAny,
                onSave = { viewModel.saveAsIdea(onSavedIdea) }
            )
        }
    }
}

@Composable
private fun CategoryGrid(
    padding: PaddingValues,
    onPick: (QuestionCategory) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding),
        contentPadding = PaddingValues(AppDimens.spaceMd),
        verticalArrangement = Arrangement.spacedBy(AppDimens.spaceSm)
    ) {
        items(QuestionCategory.entries, key = { it.id }) { category ->
            Card(
                onClick = { onPick(category) },
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Text(
                    "${category.emoji}  ${category.label}",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(AppDimens.spaceMd)
                )
            }
        }
    }
}

@Composable
private fun QuestionPane(
    state: QuestionBrowseState,
    padding: PaddingValues,
    onAnswer: (String) -> Unit,
    onPrevious: () -> Unit,
    onAnother: () -> Unit,
    onRandom: () -> Unit,
    onSave: () -> Unit
) {
    val question = state.current ?: return
    Column(
        modifier = Modifier
            .fillMaxSize()
            .editorWindowInsets(padding)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = AppDimens.spaceMd, vertical = AppDimens.spaceSm),
        verticalArrangement = Arrangement.spacedBy(AppDimens.spaceMd)
    ) {
        Text(
            "${question.category.emoji}  ${question.category.label}",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(question.text, style = MaterialTheme.typography.titleLarge)
        OutlinedTextField(
            value = state.answer,
            onValueChange = onAnswer,
            modifier = Modifier
                .fillMaxWidth()
                .keepVisibleOnFocus(),
            label = { Text("Respuesta") },
            minLines = 5
        )
        if (state.canGoPrevious) {
            TextButton(onClick = onPrevious) { Text("Anterior") }
        }
        Button(onClick = onSave, modifier = Modifier.fillMaxWidth()) {
            Text("💾  Guardar como Idea")
        }
        OutlinedButton(onClick = onAnother, modifier = Modifier.fillMaxWidth()) {
            Text("Otra pregunta")
        }
        OutlinedButton(onClick = onRandom, modifier = Modifier.fillMaxWidth()) {
            Text("Pregunta aleatoria")
        }
    }
}
