package ua.syt0r.kanji.presentation.dialog

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import ua.syt0r.kanji.Res
import ua.syt0r.kanji.core.user_data.database.VocabCardData
import ua.syt0r.kanji.core.user_data.database.VocabPracticeRepository
import ua.syt0r.kanji.presentation.common.AppListItem
import ua.syt0r.kanji.presentation.common.MultiplatformDialog
import ua.syt0r.kanji.presentation.common.theme.extraColorScheme
import ua.syt0r.kanji.presentation.common.ui.FilledTextField
import ua.syt0r.kanji.save_word_dialog_button_add
import ua.syt0r.kanji.save_word_dialog_button_cancel
import ua.syt0r.kanji.save_word_dialog_completed_state_message
import ua.syt0r.kanji.save_word_dialog_contains_hint
import ua.syt0r.kanji.save_word_dialog_create_deck_button
import ua.syt0r.kanji.save_word_dialog_create_deck_title_hint
import ua.syt0r.kanji.save_word_dialog_saving_state_message
import ua.syt0r.kanji.save_words_dialog_title

@Composable
fun SaveWordsDialog(
    cards: List<VocabCardData>,
    onSaved: () -> Unit,
    onDismissRequest: () -> Unit
) {

    val dialogState = rememberSaveWordsUiState(cards)

    MultiplatformDialog(
        onDismissRequest = onDismissRequest,
        title = { Text(stringResource(Res.string.save_words_dialog_title)) },
        paddedContent = false,
        content = {
            AnimatedContent(
                targetState = dialogState.state.value,
                modifier = Modifier.fillMaxWidth()
            ) {
                DialogContent(
                    state = it,
                    onSaved = {
                        onDismissRequest()
                        onSaved()
                    },
                    createNewDeck = { dialogState.createNewDeck() }
                )
            }
        },
        buttons = {
            TextButton(onDismissRequest) {
                Text(stringResource(Res.string.save_word_dialog_button_cancel))
            }
            val isAddButtonEnabled = remember {
                derivedStateOf {
                    dialogState.state.value.let {
                        (it is SaveWordsUiState.SelectingDeck && it.selectedDeck.value != null) ||
                                (it is SaveWordsUiState.CreateNewDeck && it.title.value.isNotEmpty())
                    }
                }
            }
            TextButton(
                onClick = { dialogState.save() },
                enabled = isAddButtonEnabled.value
            ) {
                Text(stringResource(Res.string.save_word_dialog_button_add))
            }
        }
    )

}

@Composable
private fun DialogContent(
    state: SaveWordsUiState,
    onSaved: () -> Unit,
    createNewDeck: () -> Unit
) {
    when (state) {
        SaveWordsUiState.Loading -> {
            CircularProgressIndicator(Modifier.fillMaxWidth().wrapContentWidth())
        }

        is SaveWordsUiState.SelectingDeck -> {
            Column {
                AppListItem(
                    headlineContent = {
                        Text(stringResource(Res.string.save_word_dialog_create_deck_button))
                    },
                    trailingContent = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null) },
                    onClick = createNewDeck,
                    modifier = Modifier.fillMaxWidth(),
                )
                state.decks.forEach { deck ->
                    AppListItem(
                        headlineContent = { Text(deck.title) },
                        supportingContent = if (deck.alreadyContains) {
                            { Text(stringResource(Res.string.save_word_dialog_contains_hint)) }
                        } else {
                            null
                        },
                        trailingContent = {
                            if (deck.id == state.selectedDeck.value?.id)
                                Icon(Icons.Default.Check, null)
                        },
                        onClick = { state.selectedDeck.value = deck },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        is SaveWordsUiState.CreateNewDeck -> {
            AppListItem(
                headlineContent = {
                    FilledTextField(
                        value = state.title.value,
                        onValueChange = { state.title.value = it },
                        modifier = Modifier.fillMaxWidth(),
                        hintContent = {
                            Text(
                                text = stringResource(Res.string.save_word_dialog_create_deck_title_hint),
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                            )
                        }
                    )
                }
            )
        }

        SaveWordsUiState.Saving -> {
            Text(
                text = stringResource(Res.string.save_word_dialog_saving_state_message),
                modifier = Modifier.fillMaxWidth().wrapContentWidth()
            )
        }

        SaveWordsUiState.Completed -> {
            Row(
                modifier = Modifier.fillMaxWidth().wrapContentWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(Res.string.save_word_dialog_completed_state_message)
                )
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .background(MaterialTheme.extraColorScheme.success, CircleShape)
                        .size(24.dp)
                        .padding(2.dp)
                )
            }
            LaunchedEffect(Unit) {
                delay(600)
                onSaved()
            }
        }
    }
}

private sealed interface SaveWordsUiState {

    data object Loading : SaveWordsUiState

    data class SelectingDeck(
        val decks: List<SaveWordsDeckInfo>,
        val selectedDeck: MutableState<SaveWordsDeckInfo?>
    ) : SaveWordsUiState

    data class CreateNewDeck(
        val title: MutableState<String>
    ) : SaveWordsUiState

    data object Saving : SaveWordsUiState
    data object Completed : SaveWordsUiState

}

private data class SaveWordsDeckInfo(
    val id: Long,
    val title: String,
    val alreadyContains: Boolean
)

@Composable
private fun rememberSaveWordsUiState(cards: List<VocabCardData>): SaveWordsFlowState {
    val repository = koinInject<VocabPracticeRepository>()
    val coroutineScope = rememberCoroutineScope()
    return remember {
        SaveWordsFlowState(
            cards = cards.distinct(),
            repository = repository,
            coroutineScope = coroutineScope
        )
    }
}

private class SaveWordsFlowState(
    private val cards: List<VocabCardData>,
    private val repository: VocabPracticeRepository,
    private val coroutineScope: CoroutineScope,
) {

    private val _state = mutableStateOf<SaveWordsUiState>(SaveWordsUiState.Loading)
    val state: State<SaveWordsUiState> = _state

    init {
        coroutineScope.launch {
            val decksWithWords = cards
                .flatMap { repository.getDecksContainingWord(it.kanjiReading, it.kanaReading) }
                .toSet()
            _state.value = SaveWordsUiState.SelectingDeck(
                decks = repository.getDecks().map {
                    SaveWordsDeckInfo(
                        id = it.id,
                        title = it.title,
                        alreadyContains = decksWithWords.contains(it.id)
                    )
                },
                selectedDeck = mutableStateOf(null)
            )
        }
    }

    fun createNewDeck() {
        _state.value = SaveWordsUiState.CreateNewDeck(
            title = mutableStateOf("")
        )
    }

    fun save() {
        val currentState = _state.value
        coroutineScope.launch {
            when (currentState) {
                is SaveWordsUiState.CreateNewDeck -> {
                    _state.value = SaveWordsUiState.Saving
                    repository.createDeck(
                        title = currentState.title.value,
                        words = cards
                    )
                }

                is SaveWordsUiState.SelectingDeck -> {
                    val deck = currentState.selectedDeck.value ?: return@launch
                    _state.value = SaveWordsUiState.Saving
                    repository.updateDeck(
                        id = deck.id,
                        title = deck.title,
                        cardsToAdd = cards,
                        cardsToUpdate = emptyList(),
                        cardsToRemove = emptyList()
                    )
                }

                else -> return@launch
            }
            _state.value = SaveWordsUiState.Completed
        }
    }

}
