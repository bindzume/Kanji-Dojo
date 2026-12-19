package ua.syt0r.kanji.presentation.screen.main.screen.practice_vocab

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ua.syt0r.kanji.core.app_data.data.JapaneseWord
import ua.syt0r.kanji.presentation.common.MultiplatformBackHandler
import ua.syt0r.kanji.presentation.common.ScreenVocabPracticeType
import ua.syt0r.kanji.presentation.common.resources.string.resolveString
import ua.syt0r.kanji.presentation.common.theme.snapToBiggerContainerCrossfadeTransitionSpec
import ua.syt0r.kanji.presentation.common.ui.FancyLoading
import ua.syt0r.kanji.presentation.common.ui.FuriganaText
import ua.syt0r.kanji.presentation.dialog.SaveWordsDialog
import ua.syt0r.kanji.presentation.screen.main.screen.practice_common.PracticeAnswer
import ua.syt0r.kanji.presentation.screen.main.screen.practice_common.PracticeConfigurationContainer
import ua.syt0r.kanji.presentation.screen.main.screen.practice_common.PracticeConfigurationItemsSelector
import ua.syt0r.kanji.presentation.screen.main.screen.practice_common.PracticeConfigurationOption
import ua.syt0r.kanji.presentation.screen.main.screen.practice_common.PracticeEarlyFinishDialog
import ua.syt0r.kanji.presentation.screen.main.screen.practice_common.PracticeSummaryActionButton
import ua.syt0r.kanji.presentation.screen.main.screen.practice_common.PracticeSummaryContainer
import ua.syt0r.kanji.presentation.screen.main.screen.practice_common.CramPracticeSummaryItem
import ua.syt0r.kanji.presentation.screen.main.screen.practice_common.PracticeSummaryEmptyList
import ua.syt0r.kanji.presentation.screen.main.screen.practice_common.PracticeSummaryItem
import ua.syt0r.kanji.presentation.screen.main.screen.practice_common.PracticeToolbar
import ua.syt0r.kanji.presentation.screen.main.screen.practice_common.PracticeToolbarState
import ua.syt0r.kanji.presentation.screen.main.screen.practice_vocab.VocabPracticeScreenContract.ScreenState
import ua.syt0r.kanji.presentation.screen.main.screen.practice_vocab.data.VocabReviewState
import ua.syt0r.kanji.presentation.screen.main.screen.practice_vocab.data.VocabSummaryItem
import ua.syt0r.kanji.presentation.screen.main.screen.practice_vocab.ui.VocabPracticeFlashcardUI
import ua.syt0r.kanji.presentation.screen.main.screen.practice_vocab.ui.VocabPracticeReadingPickerUI
import ua.syt0r.kanji.presentation.screen.main.screen.practice_vocab.ui.VocabPracticeWritingUI

@Composable
fun VocabPracticeScreenUI(
    state: State<ScreenState>,
    onConfigured: () -> Unit,
    onFlashcardAnswerRevealClick: () -> Unit,
    onReadingPickerAnswerSelected: (String) -> Unit,
    onNext: (PracticeAnswer) -> Unit,
    onInfoClick: (VocabReviewState) -> Unit,
    onSummaryItemClick: (VocabSummaryItem) -> Unit,
    onFeedback: (JapaneseWord) -> Unit,
    navigateBack: () -> Unit,
    finishPractice: () -> Unit,
    onCramAgain: ((List<VocabSummaryItem>) -> Unit)? = null
) {

    var showPracticeFinishDialog by rememberSaveable { mutableStateOf(false) }
    if (showPracticeFinishDialog) {
        PracticeEarlyFinishDialog(
            onDismissRequest = { showPracticeFinishDialog = false },
            onConfirmClick = {
                finishPractice()
                showPracticeFinishDialog = false
            }
        )
    }

    val tryNavigateBack = {
        val isSafeToLeave = state.value.let {
            it is ScreenState.Configuration || it is ScreenState.Summary
        }

        if (isSafeToLeave) navigateBack()
        else showPracticeFinishDialog = true
    }

    MultiplatformBackHandler(onBack = tryNavigateBack)

    Scaffold(
        topBar = {
            PracticeToolbar(
                state = state.toPracticeToolbarState(),
                onUpButtonClick = tryNavigateBack
            )
        },
        modifier = Modifier.fillMaxSize()
    ) { paddingValues ->

        AnimatedContent(
            targetState = state.value,
            transitionSpec = snapToBiggerContainerCrossfadeTransitionSpec(),
            modifier = Modifier.fillMaxSize().padding(paddingValues)
        ) {

            when (it) {
                ScreenState.Loading -> {
                    FancyLoading(Modifier.fillMaxSize().wrapContentSize())
                }

                is ScreenState.Configuration -> {
                    ScreenConfiguration(
                        screenState = it,
                        onConfigured = onConfigured
                    )
                }

                is ScreenState.Review -> {
                    ScreenReview(
                        screenState = it,
                        onFlashcardAnswerRevealClick = onFlashcardAnswerRevealClick,
                        onAnswerSelected = onReadingPickerAnswerSelected,
                        onNextClick = onNext,
                        onInfoClick = onInfoClick,
                        onFeedbackClick = onFeedback
                    )
                }

                is ScreenState.Summary -> {
                    ScreenSummary(
                        screenState = it,
                        onVocabClick = onSummaryItemClick,
                        onFinishClick = navigateBack,
                        onCramAgain = onCramAgain
                    )
                }
            }

        }

    }

}

@Composable
private fun State<ScreenState>.toPracticeToolbarState(): State<PracticeToolbarState> {
    return remember {
        derivedStateOf {
            when (val currentValue = value) {
                ScreenState.Loading,
                is ScreenState.Summary -> PracticeToolbarState.Idle

                is ScreenState.Configuration -> PracticeToolbarState.Configuration

                is ScreenState.Review -> PracticeToolbarState.Review(
                    practiceQueueProgress = currentValue.state.value.progress
                )
            }
        }
    }
}

@Composable
private fun ScreenConfiguration(
    screenState: ScreenState.Configuration,
    onConfigured: () -> Unit
) {

    val practiceTypeTitle = resolveString(screenState.practiceType.titleResolver)

    PracticeConfigurationContainer(
        onClick = onConfigured,
        practiceTypeMessage = resolveString { vocabPractice.configurationTitle(practiceTypeTitle) }
    ) {

        PracticeConfigurationItemsSelector(
            state = screenState.cardsSelectorState
        )

        when (screenState.practiceType) {
            ScreenVocabPracticeType.Flashcard -> {
                var translationInFront by screenState.flashcard.translationInFront
                PracticeConfigurationOption(
                    title = resolveString { vocabPractice.translationInFrontConfigurationTitle },
                    subtitle = resolveString { vocabPractice.translationInFrontConfigurationMessage },
                    checked = translationInFront,
                    onChange = { translationInFront = it }
                )
            }

            ScreenVocabPracticeType.ReadingPicker -> {
                var showMeaning by screenState.readingPicker.showMeaning
                PracticeConfigurationOption(
                    title = resolveString { vocabPractice.readingMeaningConfigurationTitle },
                    subtitle = resolveString { vocabPractice.readingMeaningConfigurationMessage },
                    checked = showMeaning,
                    onChange = { showMeaning = it }
                )
            }

            ScreenVocabPracticeType.Writing -> {
                var showKanaReading by screenState.writing.showKanaReading
                PracticeConfigurationOption(
                    title = resolveString { vocabPractice.writingKanaReadingConfigurationTitle },
                    subtitle = resolveString { vocabPractice.writingKanaReadingConfigurationMessage },
                    checked = showKanaReading,
                    onChange = { showKanaReading = it }
                )
            }
        }

    }

}

@Composable
private fun ScreenReview(
    screenState: ScreenState.Review,
    onFlashcardAnswerRevealClick: () -> Unit,
    onAnswerSelected: (String) -> Unit,
    onNextClick: (PracticeAnswer) -> Unit,
    onInfoClick: (VocabReviewState) -> Unit,
    onFeedbackClick: (JapaneseWord) -> Unit
) {

    Box(
        modifier = Modifier.fillMaxSize()
    ) {
        val reviewState = screenState.state.value
        when (val currentState = reviewState.reviewState) {
            is VocabReviewState.Flashcard -> {
                VocabPracticeFlashcardUI(
                    reviewState = currentState,
                    answers = reviewState.answers,
                    onRevealAnswerClick = onFlashcardAnswerRevealClick,
                    onNextClick = onNextClick,
                    onInfoClick = { onInfoClick(currentState) },
                    isCramMode = reviewState.isCramMode
                )
            }

            is VocabReviewState.Reading -> {
                VocabPracticeReadingPickerUI(
                    reviewState = currentState,
                    answers = reviewState.answers,
                    onAnswerSelected = onAnswerSelected,
                    onNextClick = onNextClick,
                    onInfoClick = { onInfoClick(currentState) },
                    onFeedbackClick = onFeedbackClick,
                    isCramMode = reviewState.isCramMode
                )
            }

            is VocabReviewState.Writing -> {
                VocabPracticeWritingUI(
                    reviewState = currentState,
                    answers = reviewState.answers,
                    answerSelected = onNextClick,
                    onInfoClick = { onInfoClick(currentState) },
                    onFeedbackClick = onFeedbackClick,
                    isCramMode = reviewState.isCramMode
                )
            }
        }

    }

}

@Composable
private fun ScreenSummary(
    screenState: ScreenState.Summary,
    onVocabClick: (VocabSummaryItem) -> Unit,
    onFinishClick: () -> Unit,
    onCramAgain: ((List<VocabSummaryItem>) -> Unit)? = null
) {

    val selectedIndices = remember { mutableStateMapOf<Int, Boolean>() }
    var cardsToAddToDeck by remember { mutableStateOf<List<VocabSummaryItem>?>(null) }

    val selectedItems = screenState.results.filterIndexed { index, _ ->
        selectedIndices[index] == true
    }

    val summaryFooter: @Composable () -> Unit = {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (screenState.isCramMode && onCramAgain != null) {
                PracticeSummaryActionButton(
                    text = if (selectedItems.isEmpty()) {
                        resolveString { commonPractice.cramAgainSelectPrompt }
                    } else {
                        resolveString { commonPractice.cramAgainButton(selectedItems.size) }
                    },
                    enabled = selectedItems.isNotEmpty(),
                    onClick = { onCramAgain(selectedItems) }
                )
            }
            PracticeSummaryActionButton(
                text = if (selectedItems.isEmpty()) {
                    resolveString { commonPractice.addToDeckSelectPrompt }
                } else {
                    resolveString { commonPractice.addToDeckButton(selectedItems.size) }
                },
                enabled = selectedItems.isNotEmpty(),
                onClick = { cardsToAddToDeck = selectedItems }
            )
        }
    }

    cardsToAddToDeck?.let { items ->
        SaveWordsDialog(
            cards = items.map { it.cardData },
            onSaved = { selectedIndices.clear() },
            onDismissRequest = { cardsToAddToDeck = null }
        )
    }

    PracticeSummaryContainer(
        practiceDuration = screenState.practiceDuration,
        summaryItemsCount = screenState.results.size,
        onFinishClick = onFinishClick,
        extraFooterContent = summaryFooter
    ) {

        screenState.results.takeIf { it.isNotEmpty() }
            ?.forEachIndexed { index, item ->
                if (screenState.isCramMode) {
                    CramPracticeSummaryItem(
                        header = {
                            FuriganaText(
                                furiganaString = item.reading,
                                modifier = Modifier
                            )
                        },
                        fails = item.fails,
                        totalReviews = item.totalReviews,
                        nextInterval = item.nextInterval,
                        selected = selectedIndices[index] == true,
                        onSelectionChange = { selectedIndices[index] = it },
                        onClick = { onVocabClick(item) }
                    )
                } else {
                    PracticeSummaryItem(
                        index = index,
                        header = {
                            FuriganaText(
                                furiganaString = item.reading,
                                modifier = Modifier
                            )
                        },
                        totalReviews = item.totalReviews,
                        nextInterval = item.nextInterval,
                        selected = selectedIndices[index] == true,
                        onSelectionChange = { selectedIndices[index] = it },
                        onClick = { onVocabClick(item) }
                    )
                }
            }
            ?: PracticeSummaryEmptyList()

    }

}
