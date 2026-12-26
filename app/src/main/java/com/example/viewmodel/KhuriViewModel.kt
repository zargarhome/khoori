package com.example.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.AudioPlaybackState
import com.example.audio.PronunciationPlayer
import com.example.audio.RecordingState
import com.example.audio.SequenceItem
import com.example.audio.VoiceRecorder
import com.example.data.db.KhuriDatabase
import com.example.data.model.CustomGrammarLessonEntity
import com.example.data.model.QuizAttemptEntity
import com.example.data.model.RetentionStats
import com.example.data.model.StoryComprehensionQuestionEntity
import com.example.data.model.StoryEntity
import com.example.data.model.StudyLogEntity
import com.example.data.model.SyncStatus
import com.example.data.model.VocabWordEntity
import com.example.data.model.VoiceTakeEntity
import com.example.data.model.WordCategory
import com.example.data.prefs.UserPreferences
import com.example.data.prefs.UserSettings
import com.example.data.repository.KhuriRepository
import com.example.data.repository.ReviewQuality
import com.example.data.search.DictionarySearchResult
import com.example.data.search.DictionarySearchScope
import com.example.data.search.DictionarySortOrder
import com.example.data.search.KhuriTranslator
import com.example.data.search.SentenceSearchResult
import com.example.data.search.SmartSearchEngine
import com.example.data.search.TranslationDirection
import com.example.data.search.TranslationResult
import com.example.data.seed.BookSentence
import com.example.data.seed.SeedBookAll
import com.example.data.seed.SeedGrammar
import com.example.data.sync.CpanelPingResult
import com.example.data.sync.CpanelStorageStatusResult
import com.example.notifications.DailyReminderScheduler
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

enum class FlashcardSetMode(
    val id: String,
    val labelFa: String,
    val subtitleFa: String,
) {
    DUE_TODAY("due", "نیازمند مرور", "کارت‌های امروز بر اساس الگوریتم SM-2"),
    ALL("all", "همه واژگان", "تمامی واژگان استخراج‌شده از کتاب فره‌وشی"),
    NEW_WORDS("new", "واژگان جدید", "واژگانی که هنوز مرور نشده‌اند"),
    DIFFICULT("difficult", "دشوار", "واژگان نشان‌گذاری‌شده برای تمرین بیشتر"),
    FAVORITES("favorites", "نشان‌شده‌ها", "واژگان برگزیده و محبوب شما"),
    MASTERED("mastered", "تسلط کامل", "واژگانی که در حافظه بلندمدت تثبیت شده‌اند"),
    RECORDED("recorded", "دارای صدا", "واژگان دارای ضبط صوتی بومی یا صدای شما"),
    STORY_WORDS("stories", "واژگان داستان‌ها", "کلمات به‌کاررفته در قصه‌ها و ترانه‌های خوری");

    fun matches(word: VocabWordEntity, now: Long): Boolean = when (this) {
        DUE_TODAY -> word.reviewCount == 0 || word.nextReviewAt <= now || word.intervalDays == 0
        ALL -> true
        NEW_WORDS -> word.reviewCount == 0
        DIFFICULT -> word.isDifficult
        FAVORITES -> word.isFavorite
        MASTERED -> word.masteryLevel >= 3
        RECORDED -> !word.referenceAudioPath.isNullOrBlank() || !word.userAudioPath.isNullOrBlank()
        STORY_WORDS -> !word.storyId.isNullOrBlank()
    }
}

enum class FlashcardDirection(val labelFa: String) {
    KHURI_TO_FA("خوری ← فارسی"),
    FA_TO_KHURI("فارسی ← خوری"),
}

enum class QuizMode(val id: String, val labelFa: String, val subtitleFa: String) {
    KHURI_TO_FA("khuri_to_fa", "خوری به فارسی", "معنی فارسی واژه خوری را بیابید"),
    FA_TO_KHURI("fa_to_khuri", "فارسی به خوری", "معادل گویش خوری را انتخاب کنید"),
    LISTENING("listening", "شنیداری و تلفظ", "تلفظ را بشنوید و معنی را تشخیص دهید"),
    FILL_BLANK("fill_blank", "جای خالی در جمله", "واژه مناسب را در جمله خوری بگذارید"),
    GRAMMAR("grammar", "قواعد و گرامر", "نکات دستوری واژه‌نامه خوری را بیازمایید"),
    STORY_USAGE("story_usage", "کاربرد در داستان", "واژگان مرتبط با داستان‌های خوری را بشناسید"),
}

data class QuizQuestion(
    val promptMain: String,
    val promptSub: String = "",
    val targetWord: VocabWordEntity? = null,
    val options: List<String>,
    val correctIndex: Int,
    val explanationFa: String,
    val mode: QuizMode,
)

data class QuizSessionState(
    val isActive: Boolean = false,
    val isFinished: Boolean = false,
    val mode: QuizMode = QuizMode.KHURI_TO_FA,
    val questions: List<QuizQuestion> = emptyList(),
    val currentIndex: Int = 0,
    val selectedOptionIndex: Int? = null,
    val correctCount: Int = 0,
    val startedAtMs: Long = 0L,
) {
    val currentQuestion: QuizQuestion?
        get() = questions.getOrNull(currentIndex)
}

class KhuriViewModel(application: Application) : AndroidViewModel(application) {

    private val database = KhuriDatabase.getInstance(application)
    private val repository = KhuriRepository(application, database.khuriDao())
    private val prefs = UserPreferences(application)

    val audioPlayer = PronunciationPlayer(application)
    val voiceRecorder = VoiceRecorder(application)

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow(WordCategory.ALL)
    val selectedCategory: StateFlow<WordCategory> = _selectedCategory.asStateFlow()

    private val _onlyFavorites = MutableStateFlow(false)
    val onlyFavorites: StateFlow<Boolean> = _onlyFavorites.asStateFlow()

    private val _onlyRecorded = MutableStateFlow(false)
    val onlyRecorded: StateFlow<Boolean> = _onlyRecorded.asStateFlow()

    private val _onlyDifficult = MutableStateFlow(false)
    val onlyDifficult: StateFlow<Boolean> = _onlyDifficult.asStateFlow()

    private val _onlyPending = MutableStateFlow(false)
    val onlyPending: StateFlow<Boolean> = _onlyPending.asStateFlow()

    private val _searchScope = MutableStateFlow(DictionarySearchScope.ALL)
    val searchScope: StateFlow<DictionarySearchScope> = _searchScope.asStateFlow()

    private val _sortOrder = MutableStateFlow(DictionarySortOrder.RELEVANCE)
    val sortOrder: StateFlow<DictionarySortOrder> = _sortOrder.asStateFlow()

    private val _partOfSpeechFilter = MutableStateFlow("همه")
    val partOfSpeechFilter: StateFlow<String> = _partOfSpeechFilter.asStateFlow()

    val bookSentences: List<BookSentence> = SeedBookAll.allSentences()

    private val _translatorQuery = MutableStateFlow("")
    val translatorQuery: StateFlow<String> = _translatorQuery.asStateFlow()

    private val _translationDirection = MutableStateFlow(TranslationDirection.AUTO)
    val translationDirection: StateFlow<TranslationDirection> = _translationDirection.asStateFlow()

    private val _sentenceQuery = MutableStateFlow("")
    val sentenceQuery: StateFlow<String> = _sentenceQuery.asStateFlow()

    private val _sentenceCategory = MutableStateFlow(WordCategory.ALL)
    val sentenceCategory: StateFlow<WordCategory> = _sentenceCategory.asStateFlow()

    val sentenceCategoryCounts: Map<WordCategory, Int> = buildMap {
        put(WordCategory.ALL, bookSentences.size)
        for (cat in WordCategory.entries) {
            if (cat != WordCategory.ALL) {
                put(cat, bookSentences.count { it.categoryId == cat.id })
            }
        }
    }

    private val _quizSession = MutableStateFlow(QuizSessionState())
    val quizSession: StateFlow<QuizSessionState> = _quizSession.asStateFlow()

    private val _flashcardIndex = MutableStateFlow(0)
    val flashcardIndex: StateFlow<Int> = _flashcardIndex.asStateFlow()

    private val _flashcardCategory = MutableStateFlow(WordCategory.ALL)
    val flashcardCategory: StateFlow<WordCategory> = _flashcardCategory.asStateFlow()

    private val _flashcardSetMode = MutableStateFlow(FlashcardSetMode.DUE_TODAY)
    val flashcardSetMode: StateFlow<FlashcardSetMode> = _flashcardSetMode.asStateFlow()

    private val _flashcardDirection = MutableStateFlow(FlashcardDirection.KHURI_TO_FA)
    val flashcardDirection: StateFlow<FlashcardDirection> = _flashcardDirection.asStateFlow()

    private val _flashcardSessionReviewed = MutableStateFlow(0)
    val flashcardSessionReviewed: StateFlow<Int> = _flashcardSessionReviewed.asStateFlow()

    private val _flashcardSessionCorrect = MutableStateFlow(0)
    val flashcardSessionCorrect: StateFlow<Int> = _flashcardSessionCorrect.asStateFlow()

    private val _shuffleSeed = MutableStateFlow(0)

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private val _cpanelPingInfo = MutableStateFlow<CpanelPingResult?>(null)
    val cpanelPingInfo: StateFlow<CpanelPingResult?> = _cpanelPingInfo.asStateFlow()

    private val _cpanelServerStatus = MutableStateFlow<CpanelStorageStatusResult?>(null)
    val cpanelServerStatus: StateFlow<CpanelStorageStatusResult?> = _cpanelServerStatus.asStateFlow()

    private val _snackbarMessages = MutableSharedFlow<String>(extraBufferCapacity = 6)
    val snackbarMessages: SharedFlow<String> = _snackbarMessages.asSharedFlow()

    val allWords: StateFlow<List<VocabWordEntity>> = repository.allWords
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allStories: StateFlow<List<StoryEntity>> = repository.allStories
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allStoryQuestions: StateFlow<List<StoryComprehensionQuestionEntity>> = repository.allStoryQuestions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allVoiceTakes: StateFlow<List<VoiceTakeEntity>> = repository.allVoiceTakes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val customGrammarLessons: StateFlow<List<CustomGrammarLessonEntity>> = repository.customGrammarLessons
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val quizHistory: StateFlow<List<QuizAttemptEntity>> = repository.quizHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val studyLogs: StateFlow<List<StudyLogEntity>> = repository.studyLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val settings: StateFlow<UserSettings> = prefs.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserSettings())

    val playbackState: StateFlow<AudioPlaybackState> = audioPlayer.state
    val recordingState: StateFlow<RecordingState> = voiceRecorder.state

    val syncStatus: StateFlow<SyncStatus> = combine(settings, allWords) { s, words ->
        val pending = words.count { it.syncDirty }
        repository.cpanelClient.buildStatus(
            baseUrl = s.cpanelBaseUrl,
            email = s.cpanelEmail,
            apiToken = s.cpanelApiToken,
            storageMode = s.cpanelStorageMode,
            pendingChanges = pending,
            lastBackupAt = s.lastBackupTimestamp,
            lastCloudSyncAt = s.lastCloudSyncTimestamp,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SyncStatus())

    val searchResults: StateFlow<List<DictionarySearchResult>> = combine(
        allWords,
        _searchQuery,
        _searchScope,
        _sortOrder,
        _selectedCategory,
        _partOfSpeechFilter,
        _onlyFavorites,
        _onlyRecorded,
        _onlyDifficult,
        _onlyPending,
    ) { arr ->
        @Suppress("UNCHECKED_CAST")
        val words = arr[0] as List<VocabWordEntity>
        val query = arr[1] as String
        val scope = arr[2] as DictionarySearchScope
        val sort = arr[3] as DictionarySortOrder
        val cat = arr[4] as WordCategory
        val pos = arr[5] as String
        val favOnly = arr[6] as Boolean
        val recOnly = arr[7] as Boolean
        val diffOnly = arr[8] as Boolean
        val pendingOnly = arr[9] as Boolean

        SmartSearchEngine.searchAndSort(
            words = words,
            rawQuery = query,
            scope = scope,
            sortOrder = sort,
            category = cat,
            partOfSpeechFilter = pos,
            onlyFavorites = favOnly,
            onlyRecorded = recOnly,
            onlyDifficult = diffOnly,
            onlyPending = pendingOnly,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredWords: StateFlow<List<VocabWordEntity>> = combine(searchResults, _searchQuery) { results, _ ->
        results.map { it.word }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val translationResult: StateFlow<TranslationResult> = combine(
        allWords,
        _translatorQuery,
        _translationDirection,
    ) { words, query, dir ->
        KhuriTranslator.translate(
            rawInput = query,
            requestedDirection = dir,
            allWords = words,
            allSentences = bookSentences,
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        TranslationResult(
            input = "",
            resolvedDirection = TranslationDirection.FA_TO_KHURI,
            directWordMatches = emptyList(),
            sentenceMatches = emptyList(),
            tokenBreakdown = emptyList(),
            assembledTranslation = null,
            unmatchedCount = 0,
            noteFa = "واژه یا جملهٔ فارسی یا خوری را وارد کنید.",
        ),
    )

    val filteredSentences: StateFlow<List<SentenceSearchResult>> = combine(
        _sentenceQuery,
        _sentenceCategory,
    ) { query, cat ->
        KhuriTranslator.searchSentences(bookSentences, query, cat)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        bookSentences.map { SentenceSearchResult(sentence = it, score = 0) },
    )

    val categoryCounts: StateFlow<Map<WordCategory, Int>> = combine(allWords, _searchQuery) { words, _ ->
        buildMap {
            put(WordCategory.ALL, words.size)
            for (cat in WordCategory.entries) {
                if (cat != WordCategory.ALL) {
                    put(cat, words.count { it.categoryId == cat.id })
                }
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val flashcardSetCounts: StateFlow<Map<FlashcardSetMode, Int>> = combine(
        allWords,
        _flashcardCategory,
    ) { words, category ->
        val pool = if (category == WordCategory.ALL) words else words.filter { it.categoryId == category.id }
        val now = System.currentTimeMillis()
        FlashcardSetMode.entries.associateWith { mode -> pool.count { mode.matches(it, now) } }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val flashcardsReviewedToday: StateFlow<Int> = combine(studyLogs, settings) { logs, _ ->
        val today = UserPreferences.todayIso()
        logs.firstOrNull { it.dateIso == today }?.wordsReviewed ?: 0
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val flashcardDeck: StateFlow<List<VocabWordEntity>> = combine(
        allWords,
        _flashcardCategory,
        _flashcardSetMode,
        _shuffleSeed,
    ) { words, category, setMode, seed ->
        val now = System.currentTimeMillis()
        val categoryPool = if (category == WordCategory.ALL) words else words.filter { it.categoryId == category.id }
        val pool = categoryPool.filter { setMode.matches(it, now) }
        if (seed > 0) {
            pool.shuffled(java.util.Random(seed.toLong()))
        } else {
            pool.sortedWith(
                compareBy<VocabWordEntity> {
                    when {
                        it.intervalDays == 0 && it.lastReviewedAt > 0 -> 0
                        it.isDifficult -> 1
                        it.nextReviewAt in 1..now -> 2
                        it.reviewCount == 0 -> 3
                        else -> 4
                    }
                }.thenBy { it.masteryLevel }.thenBy { it.nextReviewAt }
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val weakWords: StateFlow<List<VocabWordEntity>> = allWords
        .combine(settings) { words, _ ->
            words.filter { it.isDifficult || (it.reviewCount > 0 && it.retentionPercent < 70) }
                .sortedBy { it.retentionPercent }
                .take(15)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val dailyWord: StateFlow<VocabWordEntity?> = allWords
        .combine(settings) { words, _ ->
            if (words.isEmpty()) null
            else {
                val dayIndex = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
                words[dayIndex % words.size]
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val retentionStats: StateFlow<RetentionStats> = combine(
        allWords,
        quizHistory,
        studyLogs,
        allVoiceTakes,
    ) { words, quizzes, logs, takes ->
        val now = System.currentTimeMillis()
        val total = words.size
        val mastered = words.count { it.masteryLevel >= 3 }
        val learning = words.count { it.masteryLevel in 1..2 }
        val newCount = words.count { it.reviewCount == 0 }
        val dueToday = words.count { it.reviewCount == 0 || it.nextReviewAt <= now }
        val difficultCount = words.count { it.isDifficult }
        val pendingApprovalCount = words.count { it.isPendingApproval } + takes.count { it.isPendingApproval }
        val totalReviews = words.sumOf { it.reviewCount }
        val totalCorrect = words.sumOf { it.correctCount }
        val overallRetention = if (totalReviews == 0) 0 else ((totalCorrect.toFloat() / totalReviews.toFloat()) * 100f).toInt()
        val forgettingRate = if (totalReviews == 0) 0 else (100 - overallRetention).coerceIn(0, 100)
        val recordedCount = words.count { !it.userAudioPath.isNullOrBlank() || !it.referenceAudioPath.isNullOrBlank() }
        val favoriteCount = words.count { it.isFavorite }
        val pendingSync = words.count { it.syncDirty }
        val studyMins = (logs.sumOf { it.studySeconds } / 60).coerceAtLeast(if (logs.isNotEmpty()) 1 else 0)

        val catMastery = WordCategory.entries
            .filter { it != WordCategory.ALL }
            .associate { cat ->
                val catWords = words.filter { it.categoryId == cat.id }
                val score = if (catWords.isEmpty()) 0f else {
                    catWords.map { it.masteryLevel / 3f }.average().toFloat().coerceIn(0f, 1f)
                }
                cat.id to score
            }

        RetentionStats(
            totalWords = total,
            masteredCount = mastered,
            learningCount = learning,
            newCount = newCount,
            dueTodayCount = dueToday,
            difficultCount = difficultCount,
            pendingApprovalCount = pendingApprovalCount,
            overallRetentionPercent = overallRetention,
            forgettingRatePercent = forgettingRate,
            totalReviews = totalReviews,
            totalQuizzes = quizzes.size,
            totalStudyMinutes = studyMins,
            recordedWordsCount = recordedCount,
            favoriteCount = favoriteCount,
            pendingSyncCount = pendingSync,
            categoryMastery = catMastery,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), RetentionStats())

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            // Auto-sync on launch if user configured cPanel hosting
            val s = prefs.settings.first()
            if (s.autoSyncOnLaunch && s.cpanelBaseUrl.isNotBlank() && s.cpanelApiToken.isNotBlank()) {
                if (allWords.value.any { it.syncDirty }) {
                    repository.pushToCpanel(s.cpanelBaseUrl, s.cpanelApiToken, s.cpanelStorageMode).onSuccess {
                        prefs.setLastCloudSyncTimestamp(System.currentTimeMillis())
                    }
                }
            }
        }
    }

    // Filters & Smart Search
    fun setSearchQuery(query: String) { _searchQuery.value = query }
    fun commitSearchQuery(query: String) {
        val clean = query.trim()
        _searchQuery.value = clean
        if (clean.length >= 2) {
            viewModelScope.launch { prefs.addRecentSearch(clean) }
        }
    }
    fun clearRecentSearches() {
        viewModelScope.launch { prefs.clearRecentSearches() }
    }
    fun selectSearchScope(scope: DictionarySearchScope) { _searchScope.value = scope }
    fun selectSortOrder(order: DictionarySortOrder) { _sortOrder.value = order }
    fun selectPartOfSpeechFilter(pos: String) { _partOfSpeechFilter.value = pos }
    fun selectCategory(category: WordCategory) { _selectedCategory.value = category }
    fun toggleFavoritesFilter() { _onlyFavorites.value = !_onlyFavorites.value }
    fun toggleRecordedFilter() { _onlyRecorded.value = !_onlyRecorded.value }
    fun toggleDifficultFilter() { _onlyDifficult.value = !_onlyDifficult.value }
    fun togglePendingFilter() { _onlyPending.value = !_onlyPending.value }
    fun resetDictionaryFilters() {
        _searchQuery.value = ""
        _searchScope.value = DictionarySearchScope.ALL
        _sortOrder.value = DictionarySortOrder.RELEVANCE
        _selectedCategory.value = WordCategory.ALL
        _partOfSpeechFilter.value = "همه"
        _onlyFavorites.value = false
        _onlyRecorded.value = false
        _onlyDifficult.value = false
        _onlyPending.value = false
    }

    // Bidirectional Translator & Book Sentences Browser
    fun setTranslatorQuery(query: String) { _translatorQuery.value = query }
    fun setTranslationDirection(direction: TranslationDirection) { _translationDirection.value = direction }
    fun swapTranslationDirection() {
        val current = _translationDirection.value
        val resolved = if (current == TranslationDirection.AUTO) {
            KhuriTranslator.detectDirection(_translatorQuery.value)
        } else {
            current
        }
        val next = if (resolved == TranslationDirection.FA_TO_KHURI) {
            TranslationDirection.KHURI_TO_FA
        } else {
            TranslationDirection.FA_TO_KHURI
        }
        _translationDirection.value = next
        val assembled = translationResult.value.assembledTranslation
        if (!assembled.isNullOrBlank()) {
            _translatorQuery.value = assembled
        }
    }
    fun setSentenceQuery(query: String) { _sentenceQuery.value = query }
    fun selectSentenceCategory(category: WordCategory) { _sentenceCategory.value = category }

    // Word CRUD & Admin
    fun saveWord(word: VocabWordEntity, markPending: Boolean = false, onSaved: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val id = repository.saveWord(word, markPendingIfUser = markPending)
            _snackbarMessages.tryEmit(
                when {
                    markPending -> "پیشنهاد شما ثبت شد و در صف تأیید پنل مدیریت قرار گرفت."
                    word.id == 0L -> "واژه جدید ذخیره شد."
                    else -> "تغییرات واژه ثبت شد."
                }
            )
            onSaved(id)
        }
    }

    fun deleteWord(word: VocabWordEntity) {
        viewModelScope.launch {
            repository.deleteWord(word)
            _snackbarMessages.tryEmit("واژه «${word.khuriScript}» حذف شد.")
        }
    }

    fun toggleFavorite(word: VocabWordEntity) {
        viewModelScope.launch { repository.toggleFavorite(word) }
    }

    fun toggleDifficult(word: VocabWordEntity) {
        viewModelScope.launch {
            repository.toggleDifficult(word)
            _snackbarMessages.tryEmit(if (!word.isDifficult) "به فهرست واژگان دشوار افزوده شد." else "از فهرست دشوار خارج شد.")
        }
    }

    fun approveWord(wordId: Long) {
        viewModelScope.launch {
            repository.approveWord(wordId)
            _snackbarMessages.tryEmit("واژه تأیید و در فرهنگ لغت منتشر شد.")
        }
    }

    fun attachWordImage(wordId: Long, uri: Uri) {
        viewModelScope.launch {
            repository.attachWordImageFromUri(wordId, uri)
                .onSuccess { _snackbarMessages.tryEmit("تصویر واژه ذخیره شد.") }
                .onFailure { _snackbarMessages.tryEmit(it.message ?: "خطا در افزودن تصویر.") }
        }
    }

    fun removeWordImage(wordId: Long) {
        viewModelScope.launch {
            repository.removeWordImage(wordId)
            _snackbarMessages.tryEmit("تصویر واژه حذف شد.")
        }
    }

    // Stories & Custom Grammar
    fun saveStory(story: StoryEntity) {
        viewModelScope.launch {
            repository.saveStory(story)
            _snackbarMessages.tryEmit("داستان «${story.titleFa}» ذخیره شد.")
        }
    }

    fun deleteStory(story: StoryEntity) {
        viewModelScope.launch {
            repository.deleteStory(story)
            _snackbarMessages.tryEmit("داستان حذف شد.")
        }
    }

    fun startRecordingForStory(storyId: String) {
        audioPlayer.stopPlayback()
        voiceRecorder.startRecording(storyId.hashCode().toLong())
    }

    fun stopRecordingForStory(storyId: String) {
        val savedPath = voiceRecorder.stopRecording()
        if (savedPath != null) {
            viewModelScope.launch {
                repository.attachStoryAudio(storyId, savedPath)
                _snackbarMessages.tryEmit("صدای خوانش داستان شما ذخیره شد.")
            }
        }
    }

    fun playStoryRecording(story: StoryEntity) {
        val path = story.userAudioPath ?: return
        audioPlayer.playRecording("story_rec_${story.id}", path)
    }

    fun saveCustomGrammarLesson(lesson: CustomGrammarLessonEntity) {
        viewModelScope.launch {
            repository.saveCustomGrammarLesson(lesson)
            _snackbarMessages.tryEmit("درس جدید گرامر ذخیره شد.")
        }
    }

    fun deleteCustomGrammarLesson(lesson: CustomGrammarLessonEntity) {
        viewModelScope.launch {
            repository.deleteCustomGrammarLesson(lesson)
            _snackbarMessages.tryEmit("درس حذف شد.")
        }
    }

    // Audio Studio & Voice Takes
    fun setPlaybackSpeed(speed: Float) { audioPlayer.setPlaybackSpeed(speed) }
    fun toggleLooping() { audioPlayer.toggleLooping() }

    fun playWordReference(word: VocabWordEntity, slow: Boolean = false) {
        val refPath = word.referenceAudioPath
        if (!refPath.isNullOrBlank()) {
            audioPlayer.playRecording("ref_${word.id}", refPath)
        } else {
            audioPlayer.speakReference(
                key = "tts_${word.id}_${if (slow) "slow" else "norm"}",
                khuriScript = word.khuriScript,
                khuriLatin = word.khuriLatin,
                slow = slow,
            )
        }
    }

    fun playCustomKey(key: String, persianText: String, latinText: String, slow: Boolean = false) {
        audioPlayer.speakReference(key, persianText, latinText, slow = slow)
    }

    fun playStoryLinesSequence(items: List<SequenceItem>) {
        if (items.isEmpty()) return
        audioPlayer.playSequence(items, gapMs = 550L)
    }

    fun markInteractiveStoryCompleted(storyId: String) {
        viewModelScope.launch {
            prefs.markInteractiveStoryCompleted(storyId)
            prefs.recordDailyPractice()
        }
    }

    fun playUserRecording(word: VocabWordEntity) {
        val path = word.userAudioPath ?: return
        audioPlayer.playRecording("rec_${word.id}", path)
    }

    fun playVoiceTake(take: VoiceTakeEntity) {
        audioPlayer.playRecording("take_${take.id}", take.filePath)
    }

    fun compareReferenceAndUser(
        word: VocabWordEntity,
        userTakePath: String? = word.userAudioPath,
        referenceFirst: Boolean = true,
        gapMs: Long = 450L,
    ) {
        val userPath = userTakePath ?: run {
            _snackbarMessages.tryEmit("ابتدا یک تلفظ ضبط یا وارد کنید.")
            return
        }
        val refItem: SequenceItem = if (!word.referenceAudioPath.isNullOrBlank()) {
            SequenceItem.Recording("cmp_ref_${word.id}", word.referenceAudioPath, "تلفظ مرجع گویشور بومی")
        } else {
            SequenceItem.Tts("cmp_tts_${word.id}", word.khuriScript, word.khuriLatin, "نمونه موقت ماشینی (TTS)")
        }
        val userItem = SequenceItem.Recording("cmp_usr_${word.id}", userPath, "تلفظ ضبط‌شده شما")
        val seq = if (referenceFirst) listOf(refItem, userItem) else listOf(userItem, refItem)
        audioPlayer.playSequence(seq, gapMs = gapMs)
    }

    fun stopAudio() { audioPlayer.stopPlayback() }

    fun startRecordingForWord(wordId: Long) {
        audioPlayer.stopPlayback()
        voiceRecorder.startRecording(wordId)
    }

    fun cancelRecording() {
        voiceRecorder.cancelRecording()
        _snackbarMessages.tryEmit("ضبط لغو شد.")
    }

    fun stopRecordingAndSave(
        wordId: Long,
        label: String = "ضبط کاربر",
        asReference: Boolean = false,
    ) {
        val savedPath = voiceRecorder.stopRecording()
        if (savedPath != null) {
            viewModelScope.launch {
                repository.attachAudioRecording(
                    wordId = wordId,
                    audioPath = savedPath,
                    label = label,
                    asReference = asReference,
                    pendingApproval = asReference,
                )
                _snackbarMessages.tryEmit(
                    if (asReference) "تلفظ مرجع در صف بررسی مدیر قرار گرفت."
                    else "تلفظ شما ذخیره شد و آماده مقایسه پشت‌سرهم است."
                )
            }
        }
    }

    fun setVoiceTakeAsReference(take: VoiceTakeEntity) {
        viewModelScope.launch {
            repository.setVoiceTakeAsReference(take)
            _snackbarMessages.tryEmit("این فایل به‌عنوان تلفظ مرجع واژه انتخاب شد.")
        }
    }

    fun approveVoiceTake(take: VoiceTakeEntity) {
        viewModelScope.launch {
            repository.approveVoiceTake(take)
            _snackbarMessages.tryEmit("فایل صوتی تأیید شد.")
        }
    }

    fun deleteVoiceTake(take: VoiceTakeEntity) {
        viewModelScope.launch {
            repository.deleteVoiceTake(take)
            _snackbarMessages.tryEmit("فایل صوتی حذف شد.")
        }
    }

    fun deleteUserRecording(wordId: Long) {
        viewModelScope.launch {
            repository.attachAudioRecording(wordId, null)
            _snackbarMessages.tryEmit("فایل صوتی شما حذف شد.")
        }
    }

    fun importAudioFile(wordId: Long, uri: Uri, label: String = "فایل صوتی", asReference: Boolean = false) {
        viewModelScope.launch {
            repository.importAudioFromUri(wordId, uri, label, asReference)
                .onSuccess { _snackbarMessages.tryEmit("فایل صوتی (MP3/WAV/M4A) اضافه شد.") }
                .onFailure { _snackbarMessages.tryEmit(it.message ?: "خطا در افزودن فایل صوتی.") }
        }
    }

    // Flashcards & SM-2 Spaced Repetition
    fun setFlashcardCategory(category: WordCategory) {
        _flashcardCategory.value = category
        _flashcardIndex.value = 0
    }

    fun setFlashcardSetMode(mode: FlashcardSetMode) {
        _flashcardSetMode.value = mode
        _flashcardIndex.value = 0
        _shuffleSeed.value = 0
    }

    fun toggleFlashcardDirection() {
        _flashcardDirection.value = if (_flashcardDirection.value == FlashcardDirection.KHURI_TO_FA) {
            FlashcardDirection.FA_TO_KHURI
        } else {
            FlashcardDirection.KHURI_TO_FA
        }
    }

    fun resetFlashcardSession() {
        _flashcardSessionReviewed.value = 0
        _flashcardSessionCorrect.value = 0
        _flashcardIndex.value = 0
    }

    fun shuffleFlashcards() {
        _shuffleSeed.value = (System.currentTimeMillis() and 0xFFFF).toInt().coerceAtLeast(1)
        _flashcardIndex.value = 0
        _snackbarMessages.tryEmit("کارت‌ها به‌صورت تصادفی چیده شدند.")
    }

    fun rateFlashcard(word: VocabWordEntity, quality: ReviewQuality) {
        viewModelScope.launch {
            val mode = _flashcardSetMode.value
            val currentDeckSize = flashcardDeck.value.size
            repository.recordWordReview(word, quality)
            prefs.recordDailyPractice()
            _flashcardSessionReviewed.value = _flashcardSessionReviewed.value + 1
            if (quality.score >= 3) {
                _flashcardSessionCorrect.value = _flashcardSessionCorrect.value + 1
            }
            val dropsFromSet = (mode == FlashcardSetMode.DUE_TODAY && quality.score >= 3) ||
                mode == FlashcardSetMode.NEW_WORDS
            if (!dropsFromSet && currentDeckSize > 0) {
                _flashcardIndex.value = (_flashcardIndex.value + 1) % currentDeckSize
            } else if (currentDeckSize > 1) {
                _flashcardIndex.value = _flashcardIndex.value.coerceIn(0, currentDeckSize - 2)
            } else {
                _flashcardIndex.value = 0
            }
        }
    }

    fun moveFlashcard(delta: Int) {
        val size = flashcardDeck.value.size
        if (size == 0) return
        _flashcardIndex.value = (_flashcardIndex.value + delta + size) % size
    }

    // Quiz (6 modes)
    fun startQuiz(mode: QuizMode, questionCount: Int = 8) {
        val words = allWords.value
        val questions: List<QuizQuestion> = when (mode) {
            QuizMode.GRAMMAR -> {
                SeedGrammar.grammarSections.filter { it.quizQuestion.isNotBlank() && it.quizOptions.size >= 2 }.shuffled()
                    .map { sec ->
                        QuizQuestion(
                            promptMain = sec.quizQuestion,
                            promptSub = "مبحث: ${sec.titleFa} (${sec.pdfPages})",
                            options = sec.quizOptions,
                            correctIndex = sec.quizCorrectIndex,
                            explanationFa = sec.quizExplanation,
                            mode = mode,
                        )
                    }
            }
            QuizMode.FILL_BLANK -> {
                val withExamples = words.filter { it.exampleKhuri.isNotBlank() && it.exampleKhuri.length > 5 }
                val pool = if (withExamples.size >= 4) withExamples else words
                pool.shuffled().take(questionCount.coerceAtMost(pool.size)).map { target ->
                    val distractors = words.filter { it.id != target.id }.shuffled().take(3)
                    val choices = (distractors + target).shuffled()
                    val masked = target.exampleKhuri
                        .replace(target.khuriLatin, " ____ ", ignoreCase = true)
                        .let { if (it == target.exampleKhuri) "____  (${target.examplePersian})" else it }
                    QuizQuestion(
                        promptMain = masked,
                        promptSub = target.examplePersian,
                        targetWord = target,
                        options = choices.map { it.khuriLatin },
                        correctIndex = choices.indexOfFirst { it.id == target.id },
                        explanationFa = "«${target.khuriScript}» (${target.khuriLatin}) به‌معنای «${target.persianMeaning}» است.",
                        mode = mode,
                    )
                }
            }
            QuizMode.STORY_USAGE -> {
                val storyWords = words.filter { !it.storyId.isNullOrBlank() }
                val pool = if (storyWords.size >= 4) storyWords else words
                pool.shuffled().take(questionCount.coerceAtMost(pool.size)).map { target ->
                    val distractors = words.filter { it.id != target.id }.shuffled().take(3)
                    val choices = (distractors + target).shuffled()
                    val storyTitle = allStories.value.firstOrNull { it.id == target.storyId }?.titleFa ?: "داستان‌های خوری"
                    QuizQuestion(
                        promptMain = target.khuriScript,
                        promptSub = "از متن: $storyTitle — ${target.khuriLatin}",
                        targetWord = target,
                        options = choices.map { it.persianMeaning },
                        correctIndex = choices.indexOfFirst { it.id == target.id },
                        explanationFa = "در $storyTitle، «${target.khuriLatin}» یعنی «${target.persianMeaning}».",
                        mode = mode,
                    )
                }
            }
            else -> {
                if (words.size < 4) {
                    _snackbarMessages.tryEmit("برای شروع آزمون حداقل به ۴ واژه نیاز است.")
                    return
                }
                words.shuffled().take(questionCount.coerceAtMost(words.size)).map { target ->
                    val distractors = words.filter { it.id != target.id }.shuffled().take(3)
                    val choices = (distractors + target).shuffled()
                    val optionTexts = when (mode) {
                        QuizMode.FA_TO_KHURI -> choices.map { "${it.khuriScript} (${it.khuriLatin})" }
                        else -> choices.map { it.persianMeaning }
                    }
                    val promptMain = when (mode) {
                        QuizMode.KHURI_TO_FA -> target.khuriScript
                        QuizMode.FA_TO_KHURI -> target.persianMeaning
                        QuizMode.LISTENING -> "شنیدن تلفظ"
                        else -> target.khuriScript
                    }
                    QuizQuestion(
                        promptMain = promptMain,
                        promptSub = if (mode == QuizMode.KHURI_TO_FA) target.khuriLatin else "",
                        targetWord = target,
                        options = optionTexts,
                        correctIndex = choices.indexOfFirst { it.id == target.id },
                        explanationFa = "«${target.khuriScript}» (${target.khuriLatin}) = ${target.persianMeaning} (${target.pdfReference})",
                        mode = mode,
                    )
                }
            }
        }

        if (questions.isEmpty()) {
            _snackbarMessages.tryEmit("سؤالی برای این بخش یافت نشد.")
            return
        }

        _quizSession.value = QuizSessionState(
            isActive = true,
            isFinished = false,
            mode = mode,
            questions = questions,
            currentIndex = 0,
            selectedOptionIndex = null,
            correctCount = 0,
            startedAtMs = System.currentTimeMillis(),
        )
        if (mode == QuizMode.LISTENING) {
            questions.firstOrNull()?.targetWord?.let { playWordReference(it) }
        }
    }

    fun answerQuizQuestion(optionIndex: Int) {
        val state = _quizSession.value
        if (!state.isActive || state.selectedOptionIndex != null) return
        val question = state.currentQuestion ?: return
        val isCorrect = optionIndex == question.correctIndex
        _quizSession.value = state.copy(
            selectedOptionIndex = optionIndex,
            correctCount = state.correctCount + if (isCorrect) 1 else 0,
        )
        question.targetWord?.let { word ->
            viewModelScope.launch {
                repository.recordWordReview(
                    word,
                    if (isCorrect) ReviewQuality.GOOD else ReviewQuality.AGAIN,
                )
            }
        }
    }

    fun nextQuizQuestion() {
        val state = _quizSession.value
        if (!state.isActive) return
        val nextIndex = state.currentIndex + 1
        if (nextIndex >= state.questions.size) {
            val durationSec = (((System.currentTimeMillis() - state.startedAtMs) / 1000L).toInt()).coerceAtLeast(15)
            _quizSession.value = state.copy(isFinished = true)
            viewModelScope.launch {
                repository.saveQuizAttempt(state.mode.id, state.questions.size, state.correctCount, durationSec)
                prefs.recordDailyPractice()
            }
        } else {
            val nextQuestion = state.questions[nextIndex]
            _quizSession.value = state.copy(
                currentIndex = nextIndex,
                selectedOptionIndex = null,
            )
            if (state.mode == QuizMode.LISTENING) {
                nextQuestion.targetWord?.let { playWordReference(it) }
            }
        }
    }

    fun exitQuiz() {
        audioPlayer.stopPlayback()
        _quizSession.value = QuizSessionState()
    }

    // Settings & Smart Notifications
    fun updateReminder(
        enabled: Boolean,
        hour: Int,
        minute: Int,
        dailyCount: Int = settings.value.reminderDailyCount,
        daysCsv: String = settings.value.reminderDaysCsv,
    ) {
        viewModelScope.launch {
            prefs.setReminder(enabled, hour, minute, dailyCount, daysCsv)
            if (enabled) {
                DailyReminderScheduler.scheduleDaily(getApplication(), hour, minute, dailyCount, daysCsv)
                _snackbarMessages.tryEmit("یادآور هوشمند ($dailyCount بار در روز، ساعت %02d:%02d) فعال شد.".format(hour, minute))
            } else {
                DailyReminderScheduler.cancelDaily(getApplication())
                _snackbarMessages.tryEmit("یادآور روزانه خاموش شد.")
            }
        }
    }

    fun sendTestNotification() {
        DailyReminderScheduler.showReminderNotification(getApplication(), 0)
        _snackbarMessages.tryEmit("اعلان آزمایشی ارسال شد.")
    }

    fun updateDarkThemeMode(mode: Int) {
        viewModelScope.launch { prefs.setDarkThemeOverride(mode) }
    }

    fun updateDailyGoal(goal: Int) {
        viewModelScope.launch { prefs.setDailyGoal(goal) }
    }

    // cPanel Shared Hosting Sync (Dual-Mode: MySQL + File JSON)
    fun saveCpanelSettings(
        baseUrl: String,
        email: String,
        apiToken: String,
        autoSync: Boolean,
        storageMode: String = settings.value.cpanelStorageMode,
    ) {
        viewModelScope.launch {
            prefs.setCpanelConfig(baseUrl, email, apiToken, autoSync, storageMode)
            _snackbarMessages.tryEmit("تنظیمات هاست cPanel ذخیره شد.")
        }
    }

    fun updateCpanelStorageMode(storageMode: String) {
        viewModelScope.launch {
            prefs.setCpanelStorageMode(storageMode)
        }
    }

    fun testCpanelConnection(baseUrl: String, preferredMode: String = settings.value.cpanelStorageMode) {
        viewModelScope.launch {
            _isSyncing.value = true
            repository.testCpanelConnection(baseUrl, preferredMode)
                .onSuccess { info ->
                    _cpanelPingInfo.value = info
                    _snackbarMessages.tryEmit(info.message)
                }
                .onFailure { _snackbarMessages.tryEmit(it.message ?: "خطا در اتصال به سرور cPanel.") }
            _isSyncing.value = false
        }
    }

    fun authenticateCpanel(
        baseUrl: String,
        email: String,
        password: String,
        isRegister: Boolean,
        preferredMode: String = settings.value.cpanelStorageMode,
    ) {
        viewModelScope.launch {
            _isSyncing.value = true
            repository.authenticateCpanel(baseUrl, email, password, isRegister, preferredMode)
                .onSuccess { res ->
                    prefs.setCpanelConfig(baseUrl, res.email, res.token, settings.value.autoSyncOnLaunch, preferredMode)
                    _snackbarMessages.tryEmit(res.message)
                }
                .onFailure { _snackbarMessages.tryEmit(it.message ?: "خطا در ورود به هاست.") }
            _isSyncing.value = false
        }
    }

    fun pushCpanelSync() {
        viewModelScope.launch {
            val s = settings.value
            _isSyncing.value = true
            repository.pushToCpanel(s.cpanelBaseUrl, s.cpanelApiToken, s.cpanelStorageMode)
                .onSuccess { msg ->
                    prefs.setLastCloudSyncTimestamp(System.currentTimeMillis())
                    _snackbarMessages.tryEmit(msg)
                }
                .onFailure { _snackbarMessages.tryEmit(it.message ?: "خطا در ارسال به سرور.") }
            _isSyncing.value = false
        }
    }

    fun pullCpanelSync() {
        viewModelScope.launch {
            val s = settings.value
            _isSyncing.value = true
            repository.pullFromCpanel(s.cpanelBaseUrl, s.cpanelApiToken, s.cpanelStorageMode)
                .onSuccess { pulled ->
                    prefs.setLastCloudSyncTimestamp(System.currentTimeMillis())
                    _snackbarMessages.tryEmit("${pulled.words.size} واژه از هاست cPanel دریافت و همگام شد.")
                }
                .onFailure { _snackbarMessages.tryEmit(it.message ?: "خطا در دریافت از سرور.") }
            _isSyncing.value = false
        }
    }

    fun fetchCpanelStorageStatus(baseUrl: String, adminKey: String) {
        viewModelScope.launch {
            _isSyncing.value = true
            repository.fetchCpanelStorageStatus(baseUrl, adminKey)
                .onSuccess { status ->
                    _cpanelServerStatus.value = status
                    _snackbarMessages.tryEmit("وضعیت ذخیره‌سازی سرور دریافت شد.")
                }
                .onFailure { _snackbarMessages.tryEmit(it.message ?: "خطا در دریافت وضعیت سرور.") }
            _isSyncing.value = false
        }
    }

    fun setCpanelServerStorageMode(baseUrl: String, adminKey: String, newMode: String) {
        viewModelScope.launch {
            _isSyncing.value = true
            repository.setCpanelServerStorageMode(baseUrl, adminKey, newMode)
                .onSuccess { msg ->
                    _snackbarMessages.tryEmit(msg)
                    prefs.setCpanelStorageMode(newMode)
                    repository.fetchCpanelStorageStatus(baseUrl, adminKey)
                        .onSuccess { _cpanelServerStatus.value = it }
                    repository.testCpanelConnection(baseUrl, newMode)
                        .onSuccess { _cpanelPingInfo.value = it }
                }
                .onFailure { _snackbarMessages.tryEmit(it.message ?: "خطا در تغییر حالت ذخیره‌سازی سرور.") }
            _isSyncing.value = false
        }
    }

    fun migrateCpanelServerStorage(baseUrl: String, adminKey: String, direction: String) {
        viewModelScope.launch {
            _isSyncing.value = true
            repository.migrateCpanelServerStorage(baseUrl, adminKey, direction)
                .onSuccess { msg ->
                    _snackbarMessages.tryEmit(msg)
                    repository.fetchCpanelStorageStatus(baseUrl, adminKey)
                        .onSuccess { _cpanelServerStatus.value = it }
                }
                .onFailure { _snackbarMessages.tryEmit(it.message ?: "خطا در انتقال داده بین File و MySQL.") }
            _isSyncing.value = false
        }
    }

    // Export / Import JSON & CSV
    fun exportBackup(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val json = repository.exportBackupJson()
                getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(json.toByteArray(Charsets.UTF_8))
                } ?: error("نوشتن فایل JSON ممکن نشد.")
                prefs.setLastBackupTimestamp(System.currentTimeMillis())
            }.onSuccess {
                _snackbarMessages.tryEmit("فایل پشتیبان JSON با موفقیت ذخیره شد.")
            }.onFailure {
                _snackbarMessages.tryEmit(it.message ?: "خطا در ذخیره JSON.")
            }
        }
    }

    fun importBackup(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val json = getApplication<Application>().contentResolver.openInputStream(uri)?.use { input ->
                    input.bufferedReader(Charsets.UTF_8).readText()
                } ?: error("خواندن فایل JSON ممکن نشد.")
                repository.importBackupJson(json).getOrThrow()
            }.onSuccess { count ->
                _snackbarMessages.tryEmit("$count واژه از نسخه پشتیبان بازیابی شد.")
            }.onFailure {
                _snackbarMessages.tryEmit(it.message ?: "فایل پشتیبان معتبر نیست.")
            }
        }
    }

    fun exportCsv(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val csv = repository.exportBackupCsv()
                getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(csv.toByteArray(Charsets.UTF_8))
                } ?: error("نوشتن فایل CSV ممکن نشد.")
            }.onSuccess {
                _snackbarMessages.tryEmit("فایل CSV (سازگار با اکسل) با موفقیت ذخیره شد.")
            }.onFailure {
                _snackbarMessages.tryEmit(it.message ?: "خطا در خروجی CSV.")
            }
        }
    }

    fun importCsv(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val csv = getApplication<Application>().contentResolver.openInputStream(uri)?.use { input ->
                    input.bufferedReader(Charsets.UTF_8).readText()
                } ?: error("خواندن فایل CSV ممکن نشد.")
                repository.importBackupCsv(csv).getOrThrow()
            }.onSuccess { count ->
                _snackbarMessages.tryEmit("$count واژه از CSV در صف تأیید پنل مدیریت افزوده شد.")
            }.onFailure {
                _snackbarMessages.tryEmit(it.message ?: "ساختار فایل CSV معتبر نیست.")
            }
        }
    }

    fun removeDuplicateWords() {
        viewModelScope.launch {
            val removed = repository.removeDuplicateWords()
            _snackbarMessages.tryEmit(
                if (removed > 0) "$removed واژه تکراری با حفظ داده‌ها و صداهای ضبط‌شده حذف شد."
                else "هیچ واژه تکراری در دیتابیس یافت نشد."
            )
        }
    }

    fun resetSeedData() {
        viewModelScope.launch {
            repository.resetToBookSeed()
            _snackbarMessages.tryEmit("واژه‌نامه به داده‌های اصلی کتاب بازیابی شد.")
        }
    }

    fun getLinkedWordsForStory(story: StoryEntity): List<VocabWordEntity> {
        val keywords = story.linkedKeywords.split(",").map { it.trim().lowercase() }.filter { it.isNotEmpty() }
        return allWords.value.filter { word ->
            word.storyId == story.id || keywords.any { kw -> word.khuriLatin.lowercase().contains(kw) }
        }
    }

    fun notifyMessage(msg: String) {
        _snackbarMessages.tryEmit(msg)
    }

    override fun onCleared() {
        super.onCleared()
        audioPlayer.shutdown()
        voiceRecorder.cancelRecording()
    }
}
