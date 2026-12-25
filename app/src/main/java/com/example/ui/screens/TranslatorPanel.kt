package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.audio.AudioPlaybackState
import com.example.data.model.VocabWordEntity
import com.example.data.model.WordCategory
import com.example.data.search.KhuriTranslator
import com.example.data.search.SentenceSearchResult
import com.example.data.search.SmartSearchEngine
import com.example.data.search.TokenTranslation
import com.example.data.search.TranslationDirection
import com.example.data.search.TranslationResult
import com.example.data.seed.BookSentence
import com.example.ui.components.EmptyStateView
import com.example.ui.components.LtrPhoneticText
import com.example.ui.components.SmallStatusPill
import com.example.ui.components.VocabWordRowCard
import com.example.ui.theme.NotoSerifFontFamily
import com.example.ui.theme.SuccessJade

enum class LexiconTab(val id: String, val labelFa: String) {
    DICTIONARY("dict", "فرهنگ لغت"),
    TRANSLATOR("translator", "مترجم دوطرفه"),
    SENTENCES("sentences", "جملات کتاب"),
}

private fun copyTextToClipboard(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BidirectionalTranslatorPanel(
    query: String,
    direction: TranslationDirection,
    result: TranslationResult,
    playbackState: AudioPlaybackState,
    onQueryChange: (String) -> Unit,
    onSelectDirection: (TranslationDirection) -> Unit,
    onSwapDirection: () -> Unit,
    onPlayWord: (VocabWordEntity) -> Unit,
    onPlayCustom: (key: String, persianText: String, latinText: String) -> Unit,
    onOpenWord: (Long) -> Unit,
    onCopiedMessage: (String) -> Unit,
) {
    var showPhoneticBar by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    val context = LocalContext.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("translator_panel"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Direction selector + Swap button
        item {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        TranslationDirection.entries.forEach { dir ->
                            val selected = dir == direction
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectDirection(dir) },
                                label = {
                                    Text(
                                        text = dir.labelFa,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.labelMedium,
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                ),
                                modifier = Modifier.testTag("translator_dir_${dir.id}"),
                            )
                        }
                    }
                    IconButton(
                        onClick = onSwapDirection,
                        modifier = Modifier.testTag("translator_swap_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SwapHoriz,
                            contentDescription = "جابه‌جایی جهت ترجمه",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }

        // Input box
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    placeholder = {
                        Text(
                            when (direction) {
                                TranslationDirection.FA_TO_KHURI -> "واژه یا جملهٔ فارسی بنویسید..."
                                TranslationDirection.KHURI_TO_FA -> "واژه یا جملهٔ خوری (لاتین یا فره‌وشی)..."
                                TranslationDirection.AUTO -> "متن فارسی یا خوری را بنویسید (تشخیص خودکار)..."
                            }
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Translate,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    },
                    trailingIcon = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { showPhoneticBar = !showPhoneticBar },
                                modifier = Modifier.testTag("translator_phonetic_toggle"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Keyboard,
                                    contentDescription = "نمادهای آوانگاری فره‌وشی",
                                    tint = if (showPhoneticBar) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (query.isNotEmpty()) {
                                IconButton(
                                    onClick = { onQueryChange("") },
                                    modifier = Modifier.testTag("translator_clear_btn"),
                                ) {
                                    Icon(Icons.Filled.Close, contentDescription = "پاک کردن متن")
                                }
                            }
                        }
                    },
                    minLines = 2,
                    maxLines = 4,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("translator_input"),
                )

                AnimatedVisibility(
                    visible = showPhoneticBar,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut(),
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            items(SmartSearchEngine.FARAVASHI_SYMBOLS, key = { it }) { sym ->
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.surface)
                                        .clickable { onQueryChange(query + sym) }
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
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
        }

        // Quick sample phrases when input is empty
        if (query.isBlank()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "نمونه عبارت‌های فارسی از کتاب:",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        KhuriTranslator.SAMPLE_FA_PHRASES.forEach { sample ->
                            AssistChip(
                                onClick = {
                                    onSelectDirection(TranslationDirection.FA_TO_KHURI)
                                    onQueryChange(sample)
                                },
                                label = { Text(sample) },
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "نمونه عبارت‌های خوری (آوانگاری فره‌وشی):",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        KhuriTranslator.SAMPLE_KHURI_PHRASES.forEach { sample ->
                            AssistChip(
                                onClick = {
                                    onSelectDirection(TranslationDirection.KHURI_TO_FA)
                                    onQueryChange(sample)
                                },
                                label = {
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                        Text(sample, fontFamily = NotoSerifFontFamily)
                                    }
                                },
                            )
                        }
                    }
                }
            }
        } else {
            // Assembled Translation Output Card
            item {
                val isTargetLatin = result.resolvedDirection == TranslationDirection.FA_TO_KHURI
                val output = result.assembledTranslation
                val playKey = "tr_${query.hashCode()}"
                val isPartial = result.unmatchedCount > 0 && output != null
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (output != null) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        }
                    ),
                    border = BorderStroke(
                        1.dp,
                        if (output != null) MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                        else MaterialTheme.colorScheme.outlineVariant,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("translator_output_card"),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            SmallStatusPill(
                                text = result.resolvedDirection.labelFa,
                                containerColor = MaterialTheme.colorScheme.surface,
                                contentColor = MaterialTheme.colorScheme.primary,
                                icon = Icons.Filled.Translate,
                            )
                            if (output != null) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = {
                                            if (isTargetLatin) {
                                                onPlayCustom(playKey, "", output)
                                            } else {
                                                onPlayCustom(playKey, output, "")
                                            }
                                        },
                                        modifier = Modifier.testTag("translator_play_btn"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                            contentDescription = "پخش تلفظ ترجمه",
                                            tint = if (playbackState.activeKey == playKey) {
                                                SuccessJade
                                            } else {
                                                MaterialTheme.colorScheme.primary
                                            },
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            copyTextToClipboard(context, "Khuri translation", output)
                                            onCopiedMessage("ترجمه کپی شد.")
                                        },
                                        modifier = Modifier.testTag("translator_copy_btn"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.ContentCopy,
                                            contentDescription = "کپی ترجمه",
                                            tint = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }
                            }
                        }

                        if (output != null) {
                            if (isTargetLatin) {
                                LtrPhoneticText(
                                    text = output,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                )
                            } else {
                                Text(
                                    text = output,
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        } else {
                            Text(
                                text = "معادل معتبری یافت نشد",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = if (isPartial) Icons.Filled.WarningAmber else Icons.Filled.Info,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = if (isPartial) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = result.noteFa,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            // Token-by-token breakdown
            if (result.tokenBreakdown.size >= 2) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "تجزیهٔ واژه‌به‌واژه",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            result.tokenBreakdown.forEach { tok ->
                                TokenBreakdownChip(
                                    token = tok,
                                    isTargetLatin = result.resolvedDirection == TranslationDirection.FA_TO_KHURI,
                                    onClick = { tok.matchedWord?.let { onOpenWord(it.id) } },
                                )
                            }
                        }
                    }
                }
            }

            // Matching Book Sentences
            if (result.sentenceMatches.isNotEmpty()) {
                item {
                    Text(
                        text = "جملات و گفتگوهای منطبق در کتاب (${result.sentenceMatches.size})",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    )
                }
                items(result.sentenceMatches, key = { "tr_sent_${it.sentence.id}" }) { match ->
                    BookSentenceCard(
                        sentence = match.sentence,
                        isPlaying = playbackState.activeKey == "sent_${match.sentence.id}",
                        isFuzzy = match.isFuzzyMatch,
                        onPlay = {
                            onPlayCustom("sent_${match.sentence.id}", match.sentence.persian, match.sentence.khuriLatin)
                        },
                        onCopy = {
                            val txt = "${match.sentence.khuriLatin}\n${match.sentence.persian}"
                            copyTextToClipboard(context, "Khuri sentence", txt)
                            onCopiedMessage("جمله کپی شد.")
                        },
                    )
                }
            }

            // Direct Dictionary Word Matches
            if (result.directWordMatches.isNotEmpty()) {
                item {
                    Text(
                        text = "مدخل‌های مستقیم واژه‌نامه (${result.directWordMatches.size})",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    )
                }
                items(result.directWordMatches, key = { "tr_word_${it.word.id}" }) { match ->
                    VocabWordRowCard(
                        word = match.word,
                        isPlayingTts = playbackState.activeKey?.contains("${match.word.id}") == true,
                        matchedFieldFa = match.matchedFieldFa,
                        isFuzzyMatch = match.isFuzzyMatch,
                        highlightQuery = query,
                        onWordClick = { onOpenWord(match.word.id) },
                        onQuickPreviewClick = { onOpenWord(match.word.id) },
                        onPlayClick = { onPlayWord(match.word) },
                    )
                }
            }
        }
    }
}

@Composable
private fun TokenBreakdownChip(
    token: TokenTranslation,
    isTargetLatin: Boolean,
    onClick: () -> Unit,
) {
    val matched = token.targetText != null
    val bgColor = when {
        !matched -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.4f)
        token.isApproximate -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f)
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val borderColor = when {
        !matched -> MaterialTheme.colorScheme.error.copy(alpha = 0.35f)
        token.isApproximate -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.4f)
        else -> MaterialTheme.colorScheme.outlineVariant
    }

    Surface(
        color = bgColor,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .then(if (token.matchedWord != null) Modifier.clickable(onClick = onClick) else Modifier),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (!isTargetLatin) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(
                        text = token.sourceToken,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = NotoSerifFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                Text(
                    text = token.sourceToken,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (matched) {
                val target = token.targetText.orEmpty()
                if (isTargetLatin) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = if (token.isApproximate) "≈ $target" else target,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = NotoSerifFontFamily,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                } else {
                    Text(
                        text = if (token.isApproximate) "≈ $target" else target,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            } else {
                Text(
                    text = "ناموجود",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

@Composable
fun SentencesBrowserPanel(
    query: String,
    selectedCategory: WordCategory,
    results: List<SentenceSearchResult>,
    totalCount: Int,
    categoryCounts: Map<WordCategory, Int>,
    playbackState: AudioPlaybackState,
    onQueryChange: (String) -> Unit,
    onSelectCategory: (WordCategory) -> Unit,
    onPlayCustom: (key: String, persianText: String, latinText: String) -> Unit,
    onCopiedMessage: (String) -> Unit,
) {
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("sentences_browser_panel"),
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = { Text("جست‌وجو در جملات و گفتگوهای کتاب (فارسی یا خوری)...") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(Icons.Filled.Close, contentDescription = "پاک کردن جست‌وجو")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .testTag("sentences_search_input"),
        )

        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(WordCategory.entries, key = { "sent_cat_${it.id}" }) { cat ->
                val count = categoryCounts[cat] ?: 0
                if (cat == WordCategory.ALL || count > 0) {
                    val selected = cat == selectedCategory
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectCategory(cat) },
                        label = {
                            Text(if (count > 0) "${cat.labelFa} ($count)" else cat.labelFa)
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                    )
                }
            }
        }

        if (results.isEmpty()) {
            EmptyStateView(
                icon = Icons.Filled.SearchOff,
                title = "جمله‌ای یافت نشد",
                subtitle = "عبارت ساده‌تری به فارسی یا آوانگاری لاتین وارد کنید یا دسته‌بندی را روی «همه» بگذارید.",
                actionLabel = "نمایش همه جملات ($totalCount)",
                onAction = {
                    onQueryChange("")
                    onSelectCategory(WordCategory.ALL)
                },
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(results, key = { it.sentence.id }) { match ->
                    BookSentenceCard(
                        sentence = match.sentence,
                        isPlaying = playbackState.activeKey == "sent_${match.sentence.id}",
                        isFuzzy = match.isFuzzyMatch,
                        onPlay = {
                            onPlayCustom(
                                "sent_${match.sentence.id}",
                                match.sentence.persian,
                                match.sentence.khuriLatin,
                            )
                        },
                        onCopy = {
                            val txt = "${match.sentence.khuriLatin}\n${match.sentence.persian}"
                            copyTextToClipboard(context, "Khuri sentence", txt)
                            onCopiedMessage("جمله کپی شد.")
                        },
                    )
                }
            }
        }
    }
}

@Composable
fun BookSentenceCard(
    sentence: BookSentence,
    isPlaying: Boolean,
    isFuzzy: Boolean = false,
    onPlay: () -> Unit,
    onCopy: () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(
            1.dp,
            if (isPlaying) SuccessJade.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    SmallStatusPill(
                        text = sentence.topicFa,
                        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        icon = Icons.Filled.AutoStories,
                    )
                    Text(
                        text = sentence.pdfPage,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (isFuzzy) {
                        Text(
                            text = "نزدیک",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.tertiary,
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onPlay) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = "پخش تلفظ جمله",
                            tint = if (isPlaying) SuccessJade else MaterialTheme.colorScheme.primary,
                        )
                    }
                    IconButton(onClick = onCopy) {
                        Icon(
                            imageVector = Icons.Filled.ContentCopy,
                            contentDescription = "کپی جمله",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            LtrPhoneticText(
                text = sentence.khuriLatin,
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Text(
                text = sentence.persian,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}
