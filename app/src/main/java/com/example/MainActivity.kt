package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.notifications.DailyReminderScheduler
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.AudioStudioScreen
import com.example.ui.screens.GrammarScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LexiconScreen
import com.example.ui.screens.PracticeScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StoriesScreen
import com.example.ui.screens.WordDetailScreen
import com.example.ui.theme.KhuriDialectTheme
import com.example.viewmodel.KhuriViewModel
import com.example.viewmodel.QuizMode

private enum class TopTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    HOME("home", R.string.nav_home, Icons.Filled.Home, Icons.Outlined.Home),
    LEXICON("lexicon", R.string.nav_lexicon, Icons.Filled.Translate, Icons.Outlined.Translate),
    PRACTICE("practice", R.string.nav_practice, Icons.Filled.Style, Icons.Outlined.Style),
    STORIES("stories", R.string.nav_stories, Icons.Filled.MenuBook, Icons.Outlined.MenuBook),
    GRAMMAR("grammar", R.string.nav_grammar, Icons.Filled.School, Icons.Outlined.School),
}

class MainActivity : ComponentActivity() {

    private val viewModel: KhuriViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val openPracticeFromNotification = intent?.getBooleanExtra(DailyReminderScheduler.EXTRA_OPEN_PRACTICE, false) == true

        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val darkTheme = when (settings.darkThemeOverride) {
                1 -> false
                2 -> true
                else -> isSystemInDarkTheme()
            }

            KhuriDialectTheme(darkTheme = darkTheme) {
                KhuriAppRoot(
                    viewModel = viewModel,
                    openPracticeInitially = openPracticeFromNotification,
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
    }
}

@Composable
private fun KhuriAppRoot(
    viewModel: KhuriViewModel,
    openPracticeInitially: Boolean,
) {
    val allWords by viewModel.allWords.collectAsStateWithLifecycle()
    val searchResults by viewModel.searchResults.collectAsStateWithLifecycle()
    val categoryCounts by viewModel.categoryCounts.collectAsStateWithLifecycle()
    val allStories by viewModel.allStories.collectAsStateWithLifecycle()
    val allStoryQuestions by viewModel.allStoryQuestions.collectAsStateWithLifecycle()
    val allVoiceTakes by viewModel.allVoiceTakes.collectAsStateWithLifecycle()
    val customGrammarLessons by viewModel.customGrammarLessons.collectAsStateWithLifecycle()
    val flashcardDeck by viewModel.flashcardDeck.collectAsStateWithLifecycle()
    val flashcardIndex by viewModel.flashcardIndex.collectAsStateWithLifecycle()
    val flashcardCategory by viewModel.flashcardCategory.collectAsStateWithLifecycle()
    val flashcardSetMode by viewModel.flashcardSetMode.collectAsStateWithLifecycle()
    val flashcardSetCounts by viewModel.flashcardSetCounts.collectAsStateWithLifecycle()
    val flashcardDirection by viewModel.flashcardDirection.collectAsStateWithLifecycle()
    val flashcardsReviewedToday by viewModel.flashcardsReviewedToday.collectAsStateWithLifecycle()
    val flashcardSessionReviewed by viewModel.flashcardSessionReviewed.collectAsStateWithLifecycle()
    val flashcardSessionCorrect by viewModel.flashcardSessionCorrect.collectAsStateWithLifecycle()
    val quizSession by viewModel.quizSession.collectAsStateWithLifecycle()
    val quizHistory by viewModel.quizHistory.collectAsStateWithLifecycle()
    val studyLogs by viewModel.studyLogs.collectAsStateWithLifecycle()
    val weakWords by viewModel.weakWords.collectAsStateWithLifecycle()
    val dailyWord by viewModel.dailyWord.collectAsStateWithLifecycle()
    val retentionStats by viewModel.retentionStats.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val syncStatus by viewModel.syncStatus.collectAsStateWithLifecycle()
    val isSyncing by viewModel.isSyncing.collectAsStateWithLifecycle()
    val cpanelPingInfo by viewModel.cpanelPingInfo.collectAsStateWithLifecycle()
    val cpanelServerStatus by viewModel.cpanelServerStatus.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val searchScope by viewModel.searchScope.collectAsStateWithLifecycle()
    val sortOrder by viewModel.sortOrder.collectAsStateWithLifecycle()
    val partOfSpeechFilter by viewModel.partOfSpeechFilter.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val onlyFavorites by viewModel.onlyFavorites.collectAsStateWithLifecycle()
    val onlyRecorded by viewModel.onlyRecorded.collectAsStateWithLifecycle()
    val onlyDifficult by viewModel.onlyDifficult.collectAsStateWithLifecycle()
    val onlyPending by viewModel.onlyPending.collectAsStateWithLifecycle()
    val translatorQuery by viewModel.translatorQuery.collectAsStateWithLifecycle()
    val translationDirection by viewModel.translationDirection.collectAsStateWithLifecycle()
    val translationResult by viewModel.translationResult.collectAsStateWithLifecycle()
    val sentenceQuery by viewModel.sentenceQuery.collectAsStateWithLifecycle()
    val sentenceCategory by viewModel.sentenceCategory.collectAsStateWithLifecycle()
    val filteredSentences by viewModel.filteredSentences.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val recordingState by viewModel.recordingState.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(if (openPracticeInitially) TopTab.PRACTICE else TopTab.HOME) }
    var practiceInitialTab by remember { mutableIntStateOf(if (openPracticeInitially) 1 else 0) }
    var detailWordId by remember { mutableStateOf<Long?>(null) }
    var selectedStoryId by remember { mutableStateOf<String?>(null) }
    var showSettings by remember { mutableStateOf(false) }
    var showAudioStudio by remember { mutableStateOf(false) }
    var audioStudioWordId by remember { mutableStateOf<Long?>(null) }
    var showAdminPanel by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.snackbarMessages.collect { msg -> snackbarHostState.showSnackbar(msg) }
    }

    LaunchedEffect(playbackState.lastError) {
        playbackState.lastError?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.audioPlayer.clearError()
        }
    }

    LaunchedEffect(recordingState.error) {
        recordingState.error?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.voiceRecorder.clearError()
        }
    }

    val isFullScreenSubScreen = detailWordId != null || showSettings || showAudioStudio || showAdminPanel || (currentTab == TopTab.STORIES && selectedStoryId != null)

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (!isFullScreenSubScreen) {
                NavigationBar(
                    windowInsets = WindowInsets.navigationBars,
                ) {
                    TopTab.entries.forEach { tab ->
                        val selected = currentTab == tab
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                currentTab = tab
                                if (tab != TopTab.STORIES) selectedStoryId = null
                            },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = stringResource(tab.labelRes),
                                )
                            },
                            label = {
                                Text(
                                    text = stringResource(tab.labelRes),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            modifier = Modifier.testTag("nav_${tab.route}"),
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .then(if (isFullScreenSubScreen) Modifier.windowInsetsPadding(WindowInsets.navigationBars) else Modifier),
        ) {
            when {
                showAdminPanel -> {
                    AdminScreen(
                        words = allWords,
                        stories = allStories,
                        customLessons = customGrammarLessons,
                        voiceTakes = allVoiceTakes,
                        onBack = { showAdminPanel = false },
                        onSaveWord = { viewModel.saveWord(it) },
                        onDeleteWord = { viewModel.deleteWord(it) },
                        onApproveWord = { viewModel.approveWord(it) },
                        onSaveStory = { viewModel.saveStory(it) },
                        onDeleteStory = { viewModel.deleteStory(it) },
                        onSaveGrammarLesson = { viewModel.saveCustomGrammarLesson(it) },
                        onDeleteGrammarLesson = { viewModel.deleteCustomGrammarLesson(it) },
                        onPlayTake = { viewModel.playVoiceTake(it) },
                        onApproveTake = { viewModel.approveVoiceTake(it) },
                        onDeleteTake = { viewModel.deleteVoiceTake(it) },
                        onExportJson = { viewModel.exportBackup(it) },
                        onImportJson = { viewModel.importBackup(it) },
                        onExportCsv = { viewModel.exportCsv(it) },
                        onImportCsv = { viewModel.importCsv(it) },
                    )
                }

                showAudioStudio -> {
                    AudioStudioScreen(
                        words = allWords,
                        voiceTakes = allVoiceTakes,
                        playbackState = playbackState,
                        recordingState = recordingState,
                        initialWordId = audioStudioWordId,
                        onBack = {
                            viewModel.stopAudio()
                            showAudioStudio = false
                            audioStudioWordId = null
                        },
                        onSetSpeed = { viewModel.setPlaybackSpeed(it) },
                        onToggleLoop = { viewModel.toggleLooping() },
                        onPlayReference = { viewModel.playWordReference(it) },
                        onPlayUserRecording = { viewModel.playUserRecording(it) },
                        onCompare = { w, path, refFirst, gapMs -> viewModel.compareReferenceAndUser(w, path, refFirst, gapMs) },
                        onStopAudio = { viewModel.stopAudio() },
                        onStartRecording = { viewModel.startRecordingForWord(it) },
                        onStopRecording = { id, lbl, asRef -> viewModel.stopRecordingAndSave(id, lbl, asRef) },
                        onCancelRecording = { viewModel.cancelRecording() },
                        onImportAudio = { id, uri, lbl, asRef -> viewModel.importAudioFile(id, uri, lbl, asRef) },
                        onPlayTake = { viewModel.playVoiceTake(it) },
                        onSetAsReference = { viewModel.setVoiceTakeAsReference(it) },
                        onDeleteTake = { viewModel.deleteVoiceTake(it) },
                        onNotify = { viewModel.notifyMessage(it) },
                    )
                }

                showSettings -> {
                    SettingsScreen(
                        settings = settings,
                        syncStatus = syncStatus,
                        isSyncing = isSyncing,
                        cpanelPingInfo = cpanelPingInfo,
                        cpanelServerStatus = cpanelServerStatus,
                        onBack = { showSettings = false },
                        onUpdateReminder = { en, h, m, cnt, days -> viewModel.updateReminder(en, h, m, cnt, days) },
                        onSendTestNotification = { viewModel.sendTestNotification() },
                        onUpdateDarkTheme = { viewModel.updateDarkThemeMode(it) },
                        onUpdateDailyGoal = { viewModel.updateDailyGoal(it) },
                        onSaveCpanel = { url, email, tok, auto, mode -> viewModel.saveCpanelSettings(url, email, tok, auto, mode) },
                        onUpdateStorageMode = { viewModel.updateCpanelStorageMode(it) },
                        onTestCpanel = { url, mode -> viewModel.testCpanelConnection(url, mode) },
                        onAuthCpanel = { url, em, pw, reg, mode -> viewModel.authenticateCpanel(url, em, pw, reg, mode) },
                        onPushSync = { viewModel.pushCpanelSync() },
                        onPullSync = { viewModel.pullCpanelSync() },
                        onFetchServerStatus = { url, key -> viewModel.fetchCpanelStorageStatus(url, key) },
                        onSetServerStorageMode = { url, key, mode -> viewModel.setCpanelServerStorageMode(url, key, mode) },
                        onMigrateServerStorage = { url, key, dir -> viewModel.migrateCpanelServerStorage(url, key, dir) },
                        onExportJson = { viewModel.exportBackup(it) },
                        onImportJson = { viewModel.importBackup(it) },
                        onExportCsv = { viewModel.exportCsv(it) },
                        onImportCsv = { viewModel.importCsv(it) },
                        onOpenAdminPanel = {
                            showSettings = false
                            showAdminPanel = true
                        },
                        onRemoveDuplicates = { viewModel.removeDuplicateWords() },
                        onResetSeed = { viewModel.resetSeedData() },
                    )
                }

                detailWordId != null -> {
                    val word = allWords.firstOrNull { it.id == detailWordId }
                    if (word != null) {
                        WordDetailScreen(
                            word = word,
                            stories = allStories,
                            voiceTakes = allVoiceTakes,
                            playbackState = playbackState,
                            recordingState = recordingState,
                            onBack = {
                                viewModel.stopAudio()
                                detailWordId = null
                            },
                            onToggleFavorite = { viewModel.toggleFavorite(it) },
                            onToggleDifficult = { viewModel.toggleDifficult(it) },
                            onUpdateWord = { viewModel.saveWord(it) },
                            onDeleteWord = { viewModel.deleteWord(it) },
                            onAttachImage = { id, uri -> viewModel.attachWordImage(id, uri) },
                            onRemoveImage = { viewModel.removeWordImage(it) },
                            onPlayReference = { w, slow -> viewModel.playWordReference(w, slow) },
                            onPlayUserRecording = { viewModel.playUserRecording(it) },
                            onPlayTake = { viewModel.playVoiceTake(it) },
                            onCompare = { w, path, refFirst, gapMs -> viewModel.compareReferenceAndUser(w, path, refFirst, gapMs) },
                            onSetSpeed = { viewModel.setPlaybackSpeed(it) },
                            onToggleLoop = { viewModel.toggleLooping() },
                            onStopAudio = { viewModel.stopAudio() },
                            onStartRecording = { viewModel.startRecordingForWord(it) },
                            onStopRecording = { id, lbl, asRef -> viewModel.stopRecordingAndSave(id, lbl, asRef) },
                            onCancelRecording = { viewModel.cancelRecording() },
                            onSetTakeAsReference = { viewModel.setVoiceTakeAsReference(it) },
                            onDeleteTake = { viewModel.deleteVoiceTake(it) },
                            onImportAudio = { id, uri, lbl, asRef -> viewModel.importAudioFile(id, uri, lbl, asRef) },
                            onOpenStory = { storyId ->
                                detailWordId = null
                                selectedStoryId = storyId
                                currentTab = TopTab.STORIES
                            },
                            onOpenInAudioStudio = { wid ->
                                detailWordId = null
                                audioStudioWordId = wid
                                showAudioStudio = true
                            },
                            onNotify = { viewModel.notifyMessage(it) },
                        )
                    } else {
                        detailWordId = null
                    }
                }

                currentTab == TopTab.HOME -> {
                    HomeScreen(
                        dailyWord = dailyWord,
                        stats = retentionStats,
                        settings = settings,
                        playbackState = playbackState,
                        onPlayWord = { viewModel.playWordReference(it) },
                        onOpenWordDetail = { detailWordId = it },
                        onOpenFlashcards = {
                            practiceInitialTab = 0
                            currentTab = TopTab.PRACTICE
                        },
                        onOpenDailyQuiz = {
                            practiceInitialTab = 1
                            currentTab = TopTab.PRACTICE
                            viewModel.startQuiz(QuizMode.KHURI_TO_FA)
                        },
                        onOpenStats = {
                            practiceInitialTab = 2
                            currentTab = TopTab.PRACTICE
                        },
                        onOpenStories = { currentTab = TopTab.STORIES },
                        onOpenGrammar = { currentTab = TopTab.GRAMMAR },
                        onOpenAudioStudio = { showAudioStudio = true },
                        onOpenAdminPanel = { showAdminPanel = true },
                        onOpenSettings = { showSettings = true },
                    )
                }

                currentTab == TopTab.LEXICON -> {
                    LexiconScreen(
                        results = searchResults,
                        totalWordsCount = allWords.size,
                        categoryCounts = categoryCounts,
                        stories = allStories,
                        searchQuery = searchQuery,
                        searchScope = searchScope,
                        sortOrder = sortOrder,
                        partOfSpeechFilter = partOfSpeechFilter,
                        recentSearches = settings.recentSearches,
                        selectedCategory = selectedCategory,
                        onlyFavorites = onlyFavorites,
                        onlyRecorded = onlyRecorded,
                        onlyDifficult = onlyDifficult,
                        onlyPending = onlyPending,
                        playbackState = playbackState,
                        onSearchChange = { viewModel.setSearchQuery(it) },
                        onSearchCommit = { viewModel.commitSearchQuery(it) },
                        onClearRecentSearches = { viewModel.clearRecentSearches() },
                        onSelectScope = { viewModel.selectSearchScope(it) },
                        onSelectSort = { viewModel.selectSortOrder(it) },
                        onSelectPartOfSpeech = { viewModel.selectPartOfSpeechFilter(it) },
                        onSelectCategory = { viewModel.selectCategory(it) },
                        onToggleFavorites = { viewModel.toggleFavoritesFilter() },
                        onToggleRecorded = { viewModel.toggleRecordedFilter() },
                        onToggleDifficult = { viewModel.toggleDifficultFilter() },
                        onTogglePending = { viewModel.togglePendingFilter() },
                        onResetFilters = { viewModel.resetDictionaryFilters() },
                        onPlayWord = { viewModel.playWordReference(it) },
                        onOpenWord = { detailWordId = it },
                        onAddWord = { viewModel.saveWord(it, markPending = true) },
                        translatorQuery = translatorQuery,
                        translationDirection = translationDirection,
                        translationResult = translationResult,
                        sentenceQuery = sentenceQuery,
                        sentenceCategory = sentenceCategory,
                        filteredSentences = filteredSentences,
                        totalSentencesCount = viewModel.bookSentences.size,
                        sentenceCategoryCounts = viewModel.sentenceCategoryCounts,
                        onTranslatorQueryChange = { viewModel.setTranslatorQuery(it) },
                        onSelectTranslationDirection = { viewModel.setTranslationDirection(it) },
                        onSwapTranslationDirection = { viewModel.swapTranslationDirection() },
                        onSentenceQueryChange = { viewModel.setSentenceQuery(it) },
                        onSelectSentenceCategory = { viewModel.selectSentenceCategory(it) },
                        onPlayCustom = { key, fa, lat -> viewModel.playCustomKey(key, fa, lat) },
                        onNotifyMessage = { viewModel.notifyMessage(it) },
                    )
                }

                currentTab == TopTab.PRACTICE -> {
                    PracticeScreen(
                        initialTab = practiceInitialTab,
                        flashcardDeck = flashcardDeck,
                        flashcardIndex = flashcardIndex,
                        flashcardCategory = flashcardCategory,
                        flashcardSetMode = flashcardSetMode,
                        flashcardSetCounts = flashcardSetCounts,
                        flashcardDirection = flashcardDirection,
                        dailyGoal = settings.dailyGoalCards,
                        reviewedToday = flashcardsReviewedToday,
                        sessionReviewed = flashcardSessionReviewed,
                        sessionCorrect = flashcardSessionCorrect,
                        quizSession = quizSession,
                        quizHistory = quizHistory,
                        studyLogs = studyLogs,
                        weakWords = weakWords,
                        stats = retentionStats,
                        playbackState = playbackState,
                        onSelectFlashcardCategory = { viewModel.setFlashcardCategory(it) },
                        onSelectFlashcardSetMode = { viewModel.setFlashcardSetMode(it) },
                        onToggleFlashcardDirection = { viewModel.toggleFlashcardDirection() },
                        onShuffleFlashcards = { viewModel.shuffleFlashcards() },
                        onMoveFlashcard = { viewModel.moveFlashcard(it) },
                        onRateFlashcard = { w, q -> viewModel.rateFlashcard(w, q) },
                        onResetFlashcardSession = { viewModel.resetFlashcardSession() },
                        onToggleFavorite = { viewModel.toggleFavorite(it) },
                        onToggleDifficult = { viewModel.toggleDifficult(it) },
                        onPlayWord = { viewModel.playWordReference(it) },
                        onPlayWordSlow = { viewModel.playWordReference(it, slow = true) },
                        onOpenWord = { detailWordId = it },
                        onOpenStory = { sid ->
                            selectedStoryId = sid
                            currentTab = TopTab.STORIES
                        },
                        onStartQuiz = { viewModel.startQuiz(it) },
                        onAnswerQuiz = { viewModel.answerQuizQuestion(it) },
                        onNextQuizQuestion = { viewModel.nextQuizQuestion() },
                        onExitQuiz = { viewModel.exitQuiz() },
                    )
                }

                currentTab == TopTab.STORIES -> {
                    StoriesScreen(
                        stories = allStories,
                        selectedStoryId = selectedStoryId,
                        allQuestions = allStoryQuestions,
                        completedInteractiveIds = settings.completedInteractiveStoryIds,
                        playbackState = playbackState,
                        recordingState = recordingState,
                        getLinkedWords = { viewModel.getLinkedWordsForStory(it) },
                        onSelectStory = { selectedStoryId = it },
                        onPlayCustom = { key, fa, lat, slow -> viewModel.playCustomKey(key, fa, lat, slow) },
                        onPlaySequence = { viewModel.playStoryLinesSequence(it) },
                        onStopAudio = { viewModel.stopAudio() },
                        onSetSpeed = { viewModel.setPlaybackSpeed(it) },
                        onPlayWord = { viewModel.playWordReference(it) },
                        onOpenWord = { detailWordId = it },
                        onStartStoryRecording = { viewModel.startRecordingForStory(it) },
                        onStopStoryRecording = { viewModel.stopRecordingForStory(it) },
                        onPlayStoryRecording = { viewModel.playStoryRecording(it) },
                        onMarkInteractiveCompleted = { viewModel.markInteractiveStoryCompleted(it) },
                        onNotify = { viewModel.notifyMessage(it) },
                    )
                }

                currentTab == TopTab.GRAMMAR -> {
                    GrammarScreen(
                        customLessons = customGrammarLessons,
                        onPlaySample = { key, fa, lat -> viewModel.playCustomKey(key, fa, lat) },
                    )
                }
            }
        }
    }
}
