package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.OfflinePin
import androidx.compose.material.icons.filled.PriorityHigh
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AssistChip
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.audio.AudioPlaybackState
import com.example.data.model.StoryEntity
import com.example.data.model.VocabWordEntity
import com.example.data.model.WordCategory
import com.example.data.search.DictionarySearchResult
import com.example.data.search.DictionarySearchScope
import com.example.data.search.DictionarySortOrder
import com.example.data.search.SmartSearchEngine
import com.example.ui.components.AddEditWordDialog
import com.example.ui.components.EmptyStateView
import com.example.ui.components.SmallStatusPill
import com.example.ui.components.VocabWordRowCard
import com.example.ui.components.WordQuickSheet
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Tab
import com.example.data.search.SentenceSearchResult
import com.example.data.search.TranslationDirection
import com.example.data.search.TranslationResult
import com.example.ui.theme.NotoSerifFontFamily
import com.example.ui.theme.SuccessJade

@Composable
fun LexiconScreen(
    results: List<DictionarySearchResult>,
    totalWordsCount: Int,
    categoryCounts: Map<WordCategory, Int>,
    stories: List<StoryEntity>,
    searchQuery: String,
    searchScope: DictionarySearchScope,
    sortOrder: DictionarySortOrder,
    partOfSpeechFilter: String,
    recentSearches: List<String>,
    selectedCategory: WordCategory,
    onlyFavorites: Boolean,
    onlyRecorded: Boolean,
    onlyDifficult: Boolean,
    onlyPending: Boolean,
    playbackState: AudioPlaybackState,
    onSearchChange: (String) -> Unit,
    onSearchCommit: (String) -> Unit,
    onClearRecentSearches: () -> Unit,
    onSelectScope: (DictionarySearchScope) -> Unit,
    onSelectSort: (DictionarySortOrder) -> Unit,
    onSelectPartOfSpeech: (String) -> Unit,
    onSelectCategory: (WordCategory) -> Unit,
    onToggleFavorites: () -> Unit,
    onToggleRecorded: () -> Unit,
    onToggleDifficult: () -> Unit,
    onTogglePending: () -> Unit,
    onResetFilters: () -> Unit,
    onPlayWord: (VocabWordEntity) -> Unit,
    onOpenWord: (Long) -> Unit,
    onAddWord: (VocabWordEntity) -> Unit,
    translatorQuery: String,
    translationDirection: TranslationDirection,
    translationResult: TranslationResult,
    sentenceQuery: String,
    sentenceCategory: WordCategory,
    filteredSentences: List<SentenceSearchResult>,
    totalSentencesCount: Int,
    sentenceCategoryCounts: Map<WordCategory, Int>,
    onTranslatorQueryChange: (String) -> Unit,
    onSelectTranslationDirection: (TranslationDirection) -> Unit,
    onSwapTranslationDirection: () -> Unit,
    onSentenceQueryChange: (String) -> Unit,
    onSelectSentenceCategory: (WordCategory) -> Unit,
    onPlayCustom: (key: String, persianText: String, latinText: String) -> Unit,
    onNotifyMessage: (String) -> Unit,
) {
    var activeTab by remember { mutableStateOf(LexiconTab.DICTIONARY) }
    var showAddDialog by remember { mutableStateOf(false) }
    var showPhoneticBar by remember { mutableStateOf(false) }
    var showAdvancedFilters by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }
    var previewWord by remember { mutableStateOf<VocabWordEntity?>(null) }

    val focusManager = LocalFocusManager.current

    val activeFilterCount = listOf(
        selectedCategory != WordCategory.ALL,
        partOfSpeechFilter != "همه",
        searchScope != DictionarySearchScope.ALL,
        onlyFavorites,
        onlyRecorded,
        onlyDifficult,
        onlyPending,
    ).count { it }

    val hasAnyFilterOrQuery = activeFilterCount > 0 || searchQuery.isNotBlank() || sortOrder != DictionarySortOrder.RELEVANCE

    Scaffold(
        floatingActionButton = {
            if (activeTab == LexiconTab.DICTIONARY) {
                FloatingActionButton(
                    onClick = { showAddDialog = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.testTag("lexicon_add_word_fab"),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "افزودن واژه جدید")
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "فرهنگ لغت هوشمند خوری",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        )
                        SmallStatusPill(
                            text = "آفلاین",
                            containerColor = SuccessJade.copy(alpha = 0.14f),
                            contentColor = SuccessJade,
                            icon = Icons.Filled.OfflinePin,
                        )
                    }
                    Text(
                        text = "بر پایهٔ «واژه‌نامهٔ خوری» بهرام فره‌وشی",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = when (activeTab) {
                        LexiconTab.DICTIONARY -> if (results.size == totalWordsCount) "$totalWordsCount واژه" else "${results.size} از $totalWordsCount"
                        LexiconTab.TRANSLATOR -> "$totalWordsCount واژه + $totalSentencesCount جمله"
                        LexiconTab.SENTENCES -> if (filteredSentences.size == totalSentencesCount) "$totalSentencesCount جمله" else "${filteredSentences.size} از $totalSentencesCount"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            // Segmented mode switcher: Dictionary | Bidirectional Translator | Book Sentences
            SecondaryTabRow(
                selectedTabIndex = activeTab.ordinal,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
            ) {
                LexiconTab.entries.forEach { tab ->
                    val label = when (tab) {
                        LexiconTab.DICTIONARY -> "فرهنگ لغت"
                        LexiconTab.TRANSLATOR -> "مترجم دوطرفه"
                        LexiconTab.SENTENCES -> "جملات ($totalSentencesCount)"
                    }
                    Tab(
                        selected = activeTab == tab,
                        onClick = { activeTab = tab },
                        text = {
                            Text(
                                text = label,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontWeight = if (activeTab == tab) FontWeight.Bold else FontWeight.Medium,
                            )
                        },
                        modifier = Modifier.testTag("lexicon_tab_${tab.id}"),
                    )
                }
            }

            when (activeTab) {
                LexiconTab.TRANSLATOR -> {
                    BidirectionalTranslatorPanel(
                        query = translatorQuery,
                        direction = translationDirection,
                        result = translationResult,
                        playbackState = playbackState,
                        onQueryChange = onTranslatorQueryChange,
                        onSelectDirection = onSelectTranslationDirection,
                        onSwapDirection = onSwapTranslationDirection,
                        onPlayWord = onPlayWord,
                        onPlayCustom = onPlayCustom,
                        onOpenWord = onOpenWord,
                        onCopiedMessage = onNotifyMessage,
                    )
                }
                LexiconTab.SENTENCES -> {
                    SentencesBrowserPanel(
                        query = sentenceQuery,
                        selectedCategory = sentenceCategory,
                        results = filteredSentences,
                        totalCount = totalSentencesCount,
                        categoryCounts = sentenceCategoryCounts,
                        playbackState = playbackState,
                        onQueryChange = onSentenceQueryChange,
                        onSelectCategory = onSelectSentenceCategory,
                        onPlayCustom = onPlayCustom,
                        onCopiedMessage = onNotifyMessage,
                    )
                }
                LexiconTab.DICTIONARY -> {
                    // Smart Search Input
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("جست‌وجو (فارسی، لاتین ساده یا فره‌وشی)...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { showPhoneticBar = !showPhoneticBar },
                            modifier = Modifier.testTag("lexicon_phonetic_toggle"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Keyboard,
                                contentDescription = "نمادهای آوانگاری فره‌وشی",
                                tint = if (showPhoneticBar) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { onSearchChange("") },
                                modifier = Modifier.testTag("lexicon_clear_search"),
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = "پاک کردن جست‌وجو")
                            }
                        }
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(
                    onSearch = {
                        onSearchCommit(searchQuery)
                        focusManager.clearFocus()
                    }
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("lexicon_search_input"),
            )

            // Expandable Faravashi Latin Phonetic Symbols Bar
            AnimatedVisibility(
                visible = showPhoneticBar,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                ) {
                    Column(modifier = Modifier.padding(vertical = 6.dp)) {
                        Text(
                            text = "لمس کنید تا نماد آوانگاری به جست‌وجو افزوده شود:",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp),
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            items(SmartSearchEngine.FARAVASHI_SYMBOLS, key = { it }) { sym ->
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.surface)
                                        .clickable { onSearchChange(searchQuery + sym) }
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                        .testTag("phonetic_key_$sym"),
                                ) {
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                        Text(
                                            text = sym,
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontFamily = NotoSerifFontFamily,
                                                fontWeight = FontWeight.Bold,
                                            ),
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Recent Searches (when search input is empty)
            AnimatedVisibility(visible = searchQuery.isEmpty() && recentSearches.isNotEmpty()) {
                Column(modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.History,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = "جست‌وجوهای اخیر",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        TextButton(
                            onClick = onClearRecentSearches,
                            modifier = Modifier.testTag("clear_recent_searches_btn"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteSweep,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("پاک کردن", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(recentSearches, key = { it }) { item ->
                            AssistChip(
                                onClick = { onSearchChange(item) },
                                label = { Text(item, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                modifier = Modifier.testTag("recent_search_chip"),
                            )
                        }
                    }
                }
            }

            // Controls Row: Filter drawer toggle, Sort selector, Reset
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                item {
                    FilterChip(
                        selected = showAdvancedFilters || activeFilterCount > 0,
                        onClick = { showAdvancedFilters = !showAdvancedFilters },
                        leadingIcon = { Icon(Icons.Filled.Tune, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        label = {
                            Text(if (activeFilterCount > 0) "فیلترها ($activeFilterCount)" else "فیلترهای هوشمند")
                        },
                        modifier = Modifier.testTag("lexicon_advanced_filter_btn"),
                    )
                }
                item {
                    Box {
                        FilterChip(
                            selected = sortOrder != DictionarySortOrder.RELEVANCE,
                            onClick = { showSortMenu = true },
                            leadingIcon = { Icon(Icons.AutoMirrored.Filled.Sort, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            label = { Text("مرتب‌سازی: ${sortOrder.labelFa}") },
                            modifier = Modifier.testTag("lexicon_sort_btn"),
                        )
                        DropdownMenu(
                            expanded = showSortMenu,
                            onDismissRequest = { showSortMenu = false },
                        ) {
                            DictionarySortOrder.entries.forEach { order ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = order.labelFa,
                                            fontWeight = if (order == sortOrder) FontWeight.Bold else FontWeight.Normal,
                                        )
                                    },
                                    onClick = {
                                        onSelectSort(order)
                                        showSortMenu = false
                                    },
                                )
                            }
                        }
                    }
                }
                if (hasAnyFilterOrQuery) {
                    item {
                        AssistChip(
                            onClick = onResetFilters,
                            leadingIcon = { Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text("بازنشانی") },
                            modifier = Modifier.testTag("lexicon_reset_filters_btn"),
                        )
                    }
                }
            }

            // Expandable Smart Filters: Scope, Part of Speech, Status
            AnimatedVisibility(
                visible = showAdvancedFilters,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "محدوده جست‌وجو",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp),
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            items(DictionarySearchScope.entries, key = { it.id }) { scope ->
                                FilterChip(
                                    selected = searchScope == scope,
                                    onClick = { onSelectScope(scope) },
                                    label = { Text(scope.labelFa) },
                                    modifier = Modifier.testTag("scope_chip_${scope.id}"),
                                )
                            }
                        }

                        Text(
                            text = "نوع دستوری واژه",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp),
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            items(SmartSearchEngine.PART_OF_SPEECH_FILTERS, key = { it }) { pos ->
                                FilterChip(
                                    selected = partOfSpeechFilter == pos,
                                    onClick = { onSelectPartOfSpeech(pos) },
                                    label = { Text(pos) },
                                    modifier = Modifier.testTag("pos_chip_$pos"),
                                )
                            }
                        }

                        Text(
                            text = "وضعیت واژه",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp),
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            item {
                                FilterChip(
                                    selected = onlyFavorites,
                                    onClick = onToggleFavorites,
                                    leadingIcon = { Icon(Icons.Filled.Bookmark, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                    label = { Text("نشان‌شده‌ها") },
                                )
                            }
                            item {
                                FilterChip(
                                    selected = onlyRecorded,
                                    onClick = onToggleRecorded,
                                    leadingIcon = { Icon(Icons.Filled.Mic, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                    label = { Text("دارای صدا") },
                                )
                            }
                            item {
                                FilterChip(
                                    selected = onlyDifficult,
                                    onClick = onToggleDifficult,
                                    leadingIcon = { Icon(Icons.Filled.PriorityHigh, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                    label = { Text("دشوار") },
                                    modifier = Modifier.testTag("filter_difficult_chip"),
                                )
                            }
                            item {
                                FilterChip(
                                    selected = onlyPending,
                                    onClick = onTogglePending,
                                    leadingIcon = { Icon(Icons.Filled.HourglassTop, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                    label = { Text("در صف تأیید") },
                                    modifier = Modifier.testTag("filter_pending_chip"),
                                )
                            }
                        }
                    }
                }
            }

            // Category chips with live offline word counts
            LazyRow(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(WordCategory.entries, key = { it.id }) { cat ->
                    val selected = cat == selectedCategory
                    val count = categoryCounts[cat] ?: 0
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectCategory(cat) },
                        label = {
                            Text(
                                text = if (count > 0) "${cat.labelFa} ($count)" else cat.labelFa,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = MaterialTheme.colorScheme.outlineVariant,
                        ),
                        modifier = Modifier.testTag("category_chip_${cat.id}"),
                    )
                }
            }

            // Results list
            if (results.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Filled.SearchOff,
                    title = "واژه‌ای یافت نشد",
                    subtitle = "می‌توانید املای ساده‌تر لاتین (مثلاً sala یا xosh) را امتحان کنید، فیلترها را بازنشانی نمایید یا واژه جدیدی پیشنهاد دهید.",
                    actionLabel = if (hasAnyFilterOrQuery) "بازنشانی فیلترها" else "افزودن واژه جدید",
                    onAction = {
                        if (hasAnyFilterOrQuery) onResetFilters() else showAddDialog = true
                    },
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(results, key = { it.word.id }) { item ->
                        val word = item.word
                        VocabWordRowCard(
                            word = word,
                            isPlayingTts = playbackState.activeKey?.contains("${word.id}") == true,
                            matchedFieldFa = item.matchedFieldFa,
                            isFuzzyMatch = item.isFuzzyMatch,
                            highlightQuery = searchQuery,
                            onWordClick = {
                                if (searchQuery.trim().length >= 2) onSearchCommit(searchQuery)
                                onOpenWord(word.id)
                            },
                            onQuickPreviewClick = {
                                if (searchQuery.trim().length >= 2) onSearchCommit(searchQuery)
                                previewWord = word
                            },
                            onPlayClick = { onPlayWord(word) },
                        )
                    }
                }
            }
                } // end LexiconTab.DICTIONARY
            } // end when(activeTab)
        }
    }

    previewWord?.let { w ->
        WordQuickSheet(
            word = w,
            isPlaying = playbackState.activeKey?.contains("${w.id}") == true,
            onDismiss = { previewWord = null },
            onPlay = { onPlayWord(w) },
            onOpenDetail = {
                previewWord = null
                onOpenWord(w.id)
            },
        )
    }

    if (showAddDialog) {
        AddEditWordDialog(
            initialWord = null,
            stories = stories,
            onDismiss = { showAddDialog = false },
            onSave = { w ->
                onAddWord(w)
                showAddDialog = false
            },
        )
    }
}
