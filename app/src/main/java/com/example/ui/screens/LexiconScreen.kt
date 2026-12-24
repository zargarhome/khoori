package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PriorityHigh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.audio.AudioPlaybackState
import com.example.data.model.StoryEntity
import com.example.data.model.VocabWordEntity
import com.example.data.model.WordCategory
import com.example.ui.components.AddEditWordDialog
import com.example.ui.components.CategoryChipRow
import com.example.ui.components.EmptyStateView
import com.example.ui.components.VocabWordRowCard

@Composable
fun LexiconScreen(
    words: List<VocabWordEntity>,
    stories: List<StoryEntity>,
    searchQuery: String,
    selectedCategory: WordCategory,
    onlyFavorites: Boolean,
    onlyRecorded: Boolean,
    onlyDifficult: Boolean,
    onlyPending: Boolean,
    playbackState: AudioPlaybackState,
    onSearchChange: (String) -> Unit,
    onSelectCategory: (WordCategory) -> Unit,
    onToggleFavorites: () -> Unit,
    onToggleRecorded: () -> Unit,
    onToggleDifficult: () -> Unit,
    onTogglePending: () -> Unit,
    onPlayWord: (VocabWordEntity) -> Unit,
    onOpenWord: (Long) -> Unit,
    onAddWord: (VocabWordEntity) -> Unit,
) {
    var showAddDialog by remember { mutableStateOf(false) }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag("lexicon_add_word_fab"),
            ) {
                Icon(Icons.Filled.Add, contentDescription = "افزودن واژه جدید")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("فرهنگ لغت هوشمند خوری", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
                Text("${words.size} واژه", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("جست‌وجو در واژه، معنی، نوع یا مثال...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(Icons.Filled.Close, contentDescription = "پاک کردن جست‌وجو")
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("lexicon_search_input"),
            )

            Spacer(modifier = Modifier.height(10.dp))
            CategoryChipRow(selectedCategory = selectedCategory, onCategorySelected = onSelectCategory)

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    FilterChip(
                        selected = onlyFavorites,
                        onClick = onToggleFavorites,
                        leadingIcon = { Icon(Icons.Filled.Bookmark, contentDescription = null) },
                        label = { Text("نشان‌شده‌ها") },
                    )
                }
                item {
                    FilterChip(
                        selected = onlyRecorded,
                        onClick = onToggleRecorded,
                        leadingIcon = { Icon(Icons.Filled.Mic, contentDescription = null) },
                        label = { Text("دارای صدا") },
                    )
                }
                item {
                    FilterChip(
                        selected = onlyDifficult,
                        onClick = onToggleDifficult,
                        leadingIcon = { Icon(Icons.Filled.PriorityHigh, contentDescription = null) },
                        label = { Text("دشوار") },
                        modifier = Modifier.testTag("filter_difficult_chip"),
                    )
                }
                item {
                    FilterChip(
                        selected = onlyPending,
                        onClick = onTogglePending,
                        leadingIcon = { Icon(Icons.Filled.HourglassTop, contentDescription = null) },
                        label = { Text("در صف تأیید") },
                        modifier = Modifier.testTag("filter_pending_chip"),
                    )
                }
            }

            if (words.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Filled.SearchOff,
                    title = "واژه‌ای یافت نشد",
                    subtitle = "فیلترها را تغییر دهید یا واژه جدیدی اضافه کنید.",
                    actionLabel = "افزودن واژه جدید",
                    onAction = { showAddDialog = true },
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(words, key = { it.id }) { word ->
                        VocabWordRowCard(
                            word = word,
                            isPlayingTts = playbackState.activeKey?.contains("${word.id}") == true,
                            onWordClick = { onOpenWord(word.id) },
                            onPlayClick = { onPlayWord(word) },
                        )
                    }
                }
            }
        }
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
