package com.shadow.storyvault.ui.tools

import com.shadow.storyvault.ui.library.icon
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.outlined.Face
import androidx.compose.material.icons.outlined.Flag
import com.shadow.storyvault.ui.components.VaultTopBar
import com.shadow.storyvault.ui.components.VaultCard
import com.shadow.storyvault.ui.components.VaultField
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.items
import com.shadow.storyvault.ui.theme.StoryType
import com.shadow.storyvault.ui.theme.Dyes
import com.shadow.storyvault.ui.theme.LocalDarkTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.height
import com.shadow.storyvault.ui.components.readable
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.outlined.Casino
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.Alignment
import android.app.Application
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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

private val QuestionCategory.icon: ImageVector
    get() = when (this) {
        QuestionCategory.ANTAGONISTS -> Icons.Outlined.Face
        QuestionCategory.ENDING -> Icons.Outlined.Flag
        else -> ideaCategory.icon
    }

@Composable
fun CreativeQuestionsScreen(
    viewModel: CreativeQuestionsViewModel,
    onBack: () -> Unit,
    onSavedIdea: (String) -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val question = state.current
    BackHandler(enabled = question != null) { viewModel.clearCategory() }
    Scaffold(
        topBar = { VaultTopBar(state.category?.label ?: "Preguntas creativas", { if (question != null) viewModel.clearCategory() else onBack() }) }
    ) { padding ->
        if (question == null) LazyVerticalGrid(
            GridCells.Adaptive(150.dp), Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(AppDimens.spaceMd),
            horizontalArrangement = Arrangement.spacedBy(AppDimens.spaceSm), verticalArrangement = Arrangement.spacedBy(AppDimens.spaceSm)
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    "¿Dónde te has atascado?", style = StoryType.headline, modifier = Modifier.padding(bottom = AppDimens.spaceSm)
                )
            }
            items(QuestionCategory.entries, key = { it.id }) { category ->
                val dye = Dyes.all[category.ordinal % Dyes.all.size]
                val dark = LocalDarkTheme.current
                VaultCard(
                    Modifier.fillMaxWidth(), onClick = { viewModel.pickCategory(category) }, color = dye.wash(dark), border = Color.Transparent
                ) {
                    Column(Modifier.height(104.dp).padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
                        Icon(category.icon, null, tint = dye.onWash(dark))
                        Text(category.label, style = MaterialTheme.typography.titleMedium, color = dye.onWash(dark))
                    }
                }
            }
        } else Column(
            Modifier.fillMaxSize().editorWindowInsets(padding).verticalScroll(rememberScrollState()).padding(horizontal = AppDimens.spaceLg),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                Modifier.readable().fillMaxWidth().padding(top = AppDimens.spaceSm, bottom = AppDimens.spaceXl),
                verticalArrangement = Arrangement.spacedBy(AppDimens.spaceMd)
            ) {
                Text(question.text, style = StoryType.display)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (state.canGoPrevious) TextButton(onClick = viewModel::previous) { Text("Anterior") }
                    OutlinedButton(onClick = viewModel::another) { Text("Otra") }
                    IconButton(onClick = viewModel::randomAny) { Icon(Icons.Outlined.Casino, "Una al azar, de cualquier tema") }
                }
                VaultField(
                    state.answer, viewModel::setAnswer, Modifier.keepVisibleOnFocus(), placeholder = "Lo primero que se te ocurra", minLines = 6,
                    keyboardOptions = KeyboardOptions(KeyboardCapitalization.Sentences)
                )
                Button(onClick = { viewModel.saveAsIdea(onSavedIdea) }) { Text("Guardar como idea") }
            }
        }
    }
}
