package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PriorityHigh
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SlowMotionVideo
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.audio.AudioPlaybackState
import com.example.data.model.VocabWordEntity
import com.example.data.model.WordCategory
import com.example.data.repository.ReviewQuality
import com.example.data.repository.Sm2Scheduler
import com.example.ui.components.CategoryChipRow
import com.example.ui.components.EmptyStateView
import com.example.ui.components.LtrPhoneticText
import com.example.ui.components.MasteryBadge
import com.example.ui.components.PhoneticPill
import com.example.ui.components.SmallStatusPill
import com.example.ui.theme.SuccessJade
import com.example.viewmodel.FlashcardDirection
import com.example.viewmodel.FlashcardSetMode
import java.io.File
import java.util.Locale

@Composable
fun FlashcardsTab(
    deck: List<VocabWordEntity>,
    index: Int,
    category: WordCategory,
    setMode: FlashcardSetMode,
    setCounts: Map<FlashcardSetMode, Int>,
    direction: FlashcardDirection,
    dailyGoal: Int,
    reviewedToday: Int,
    sessionReviewed: Int,
    sessionCorrect: Int,
    playbackState: AudioPlaybackState,
    onSelectCategory: (WordCategory) -> Unit,
    onSelectSetMode: (FlashcardSetMode) -> Unit,
    onToggleDirection: () -> Unit,
    onShuffle: () -> Unit,
    onMove: (Int) -> Unit,
    onRate: (VocabWordEntity, ReviewQuality) -> Unit,
    onResetSession: () -> Unit,
    onToggleFavorite: (VocabWordEntity) -> Unit,
    onToggleDifficult: (VocabWordEntity) -> Unit,
    onPlayWord: (VocabWordEntity) -> Unit,
    onPlayWordSlow: (VocabWordEntity) -> Unit,
    onOpenWord: (Long) -> Unit,
    onOpenStory: (String) -> Unit,
) {
    val safeIndex = if (deck.isEmpty()) 0 else index.coerceIn(0, deck.size - 1)
    val currentCard = deck.getOrNull(safeIndex)
    val cardKey = currentCard?.id ?: -1L

    var isFlipped by remember(cardKey, category, setMode, direction) { mutableStateOf(false) }
    var typingMode by remember { mutableStateOf(false) }
    var typedAnswer by remember(cardKey, category, setMode, direction) { mutableStateOf("") }
    var checkResult by remember(cardKey, category, setMode, direction) { mutableStateOf<Boolean?>(null) }

    val dueCount = setCounts[FlashcardSetMode.DUE_TODAY] ?: 0
    val goalTarget = dailyGoal.coerceAtLeast(1)
    val goalProgress = (reviewedToday.toFloat() / goalTarget.toFloat()).coerceIn(0f, 1f)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Daily Goal & Session Progress Card
        item {
            DailyFlashcardProgressCard(
                reviewedToday = reviewedToday,
                dailyGoal = goalTarget,
                progress = goalProgress,
                dueCount = dueCount,
                sessionReviewed = sessionReviewed,
                sessionCorrect = sessionCorrect,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }

        // Vocabulary Sets Row (SM-2 & curated book sets)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "مجموعه‌های مطالعه (تکرار فاصله‌دار SM-2)",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(FlashcardSetMode.entries, key = { it.id }) { mode ->
                        val selected = mode == setMode
                        val count = setCounts[mode] ?: 0
                        VocabularySetChip(
                            mode = mode,
                            count = count,
                            selected = selected,
                            onClick = { onSelectSetMode(mode) },
                        )
                    }
                }
            }
        }

        // Category Filter Row
        item {
            CategoryChipRow(
                selectedCategory = category,
                onCategorySelected = onSelectCategory,
            )
        }

        // Toolbar: Shuffle, Direction, Typing mode, Counter
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                item {
                    FilterChip(
                        selected = false,
                        onClick = onShuffle,
                        leadingIcon = {
                            Icon(Icons.Filled.Shuffle, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = { Text("تصادفی", maxLines = 1) },
                        modifier = Modifier.testTag("flashcard_shuffle_btn"),
                    )
                }
                item {
                    FilterChip(
                        selected = direction == FlashcardDirection.FA_TO_KHURI,
                        onClick = onToggleDirection,
                        leadingIcon = {
                            Icon(Icons.Filled.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = { Text(direction.labelFa, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        ),
                        modifier = Modifier.testTag("flashcard_direction_toggle"),
                    )
                }
                item {
                    FilterChip(
                        selected = typingMode,
                        onClick = { typingMode = !typingMode },
                        label = { Text("بررسی نوشتاری", maxLines = 1) },
                        modifier = Modifier.testTag("flashcard_typing_toggle"),
                    )
                }
            }
        }

        if (currentCard == null) {
            item {
                if (setMode == FlashcardSetMode.DUE_TODAY && sessionReviewed > 0) {
                    DueCompletedCard(
                        sessionReviewed = sessionReviewed,
                        sessionCorrect = sessionCorrect,
                        onStudyAll = { onSelectSetMode(FlashcardSetMode.ALL) },
                        onResetSession = onResetSession,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                } else {
                    EmptyStateView(
                        icon = Icons.Filled.Quiz,
                        title = when (setMode) {
                            FlashcardSetMode.DUE_TODAY -> "همه کارت‌های امروز مرور شده‌اند!"
                            FlashcardSetMode.FAVORITES -> "هنوز واژه‌ای نشان نشده است"
                            FlashcardSetMode.DIFFICULT -> "واژه دشواری ثبت نشده است"
                            FlashcardSetMode.MASTERED -> "هنوز واژه‌ای به تسلط کامل نرسیده"
                            FlashcardSetMode.RECORDED -> "واژه‌ای با فایل صوتی در این دسته نیست"
                            else -> "کارتی در این مجموعه یافت نشد"
                        },
                        subtitle = setMode.subtitleFa,
                        actionLabel = "مرور همه واژگان",
                        onAction = { onSelectSetMode(FlashcardSetMode.ALL) },
                    )
                }
            }
            return@LazyColumn
        }

        // Deck progress strip
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${setMode.labelFa} • ${category.labelFa}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "کارت ${safeIndex + 1} از ${deck.size}",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }

        // Animated Flip Flashcard
        item {
            FlipFlashcard(
                word = currentCard,
                isFlipped = isFlipped,
                direction = direction,
                typingMode = typingMode,
                typedAnswer = typedAnswer,
                checkResult = checkResult,
                isPlaying = playbackState.isPlaying && playbackState.activeKey?.contains("${currentCard.id}") == true,
                onFlip = { isFlipped = !isFlipped },
                onTypedAnswerChange = {
                    typedAnswer = it
                    checkResult = null
                },
                onCheckTyping = {
                    val cleanInput = typedAnswer.trim().lowercase(Locale.ROOT)
                    val target = if (direction == FlashcardDirection.KHURI_TO_FA) {
                        currentCard.persianMeaning.trim().lowercase(Locale.ROOT)
                    } else {
                        currentCard.khuriLatin.trim().lowercase(Locale.ROOT)
                    }
                    val firstMeaningPart = target.split("،", "-", "/", "؛").first().trim()
                    val matchedKhuriScript = direction == FlashcardDirection.FA_TO_KHURI &&
                        cleanInput.isNotEmpty() &&
                        currentCard.khuriScript.trim().contains(cleanInput)
                    checkResult = cleanInput.isNotEmpty() &&
                        (target.contains(cleanInput) || (firstMeaningPart.isNotEmpty() && cleanInput.contains(firstMeaningPart)) || matchedKhuriScript)
                    isFlipped = true
                },
                onToggleFavorite = { onToggleFavorite(currentCard) },
                onToggleDifficult = { onToggleDifficult(currentCard) },
                onPlayWord = { onPlayWord(currentCard) },
                onPlayWordSlow = { onPlayWordSlow(currentCard) },
                onOpenStory = onOpenStory,
                onOpenWord = { onOpenWord(currentCard.id) },
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }

        // Navigation Row: Previous, Flip, Next
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    onClick = { onMove(-1) },
                    modifier = Modifier.weight(1f).testTag("flashcard_prev_btn"),
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("قبلی", maxLines = 1)
                }
                OutlinedButton(
                    onClick = { isFlipped = !isFlipped },
                    modifier = Modifier.testTag("flashcard_flip_btn"),
                ) {
                    Icon(Icons.Filled.Flip, contentDescription = "برگرداندن کارت", modifier = Modifier.size(18.dp))
                }
                OutlinedButton(
                    onClick = { onMove(1) },
                    modifier = Modifier.weight(1f).testTag("flashcard_next_btn"),
                ) {
                    Text("بعدی", maxLines = 1)
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                }
            }
        }

        // SM-2 Rating Buttons with live next interval previews
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "میزان یادآوری شما (زمان‌بندی SM-2):",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    )
                    if (!isFlipped) {
                        Text(
                            text = "ابتدا کارت را برگردانید",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    ReviewQuality.entries.forEach { q ->
                        val preview = remember(currentCard.id, currentCard.intervalDays, currentCard.easeFactor, currentCard.streakCount, q) {
                            Sm2Scheduler.formatIntervalLabelFa(Sm2Scheduler.compute(currentCard, q).intervalDays)
                        }
                        val bg = when (q) {
                            ReviewQuality.AGAIN -> MaterialTheme.colorScheme.error
                            ReviewQuality.HARD -> MaterialTheme.colorScheme.secondary
                            ReviewQuality.GOOD -> MaterialTheme.colorScheme.primary
                            ReviewQuality.EASY -> SuccessJade
                        }
                        Button(
                            onClick = { onRate(currentCard, q) },
                            colors = ButtonDefaults.buttonColors(containerColor = bg),
                            shape = MaterialTheme.shapes.medium,
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("rate_${q.name.lowercase()}"),
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = q.labelFa,
                                    maxLines = 1,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                )
                                Text(
                                    text = preview,
                                    maxLines = 1,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.88f),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyFlashcardProgressCard(
    reviewedToday: Int,
    dailyGoal: Int,
    progress: Float,
    dueCount: Int,
    sessionReviewed: Int,
    sessionCorrect: Int,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = if (reviewedToday >= dailyGoal) Icons.Filled.CheckCircle else Icons.Filled.Schedule,
                        contentDescription = null,
                        tint = if (reviewedToday >= dailyGoal) SuccessJade else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "هدف روزانه: $reviewedToday از $dailyGoal کارت",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    )
                }
                SmallStatusPill(
                    text = "$dueCount آماده مرور",
                    containerColor = if (dueCount > 0) MaterialTheme.colorScheme.primary else SuccessJade.copy(alpha = 0.16f),
                    contentColor = if (dueCount > 0) MaterialTheme.colorScheme.onPrimary else SuccessJade,
                )
            }
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = if (reviewedToday >= dailyGoal) SuccessJade else MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
            )
            if (sessionReviewed > 0) {
                val acc = (sessionCorrect * 100) / sessionReviewed
                Text(
                    text = "این نشست: $sessionReviewed مرور • دقت $acc٪",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun VocabularySetChip(
    mode: FlashcardSetMode,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val icon: ImageVector = when (mode) {
        FlashcardSetMode.DUE_TODAY -> Icons.Filled.Schedule
        FlashcardSetMode.ALL -> Icons.Filled.CollectionsBookmark
        FlashcardSetMode.NEW_WORDS -> Icons.Filled.AutoAwesome
        FlashcardSetMode.DIFFICULT -> Icons.Filled.PriorityHigh
        FlashcardSetMode.FAVORITES -> Icons.Filled.Bookmark
        FlashcardSetMode.MASTERED -> Icons.Filled.Verified
        FlashcardSetMode.RECORDED -> Icons.Filled.Mic
        FlashcardSetMode.STORY_WORDS -> Icons.Filled.MenuBook
    }
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = Modifier.testTag("flashcard_set_${mode.id}"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
            )
            Text(
                text = mode.labelFa,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = if (selected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.22f)
                else MaterialTheme.colorScheme.surfaceContainerHigh,
            ) {
                Text(
                    text = "$count",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
        }
    }
}

@Composable
private fun FlipFlashcard(
    word: VocabWordEntity,
    isFlipped: Boolean,
    direction: FlashcardDirection,
    typingMode: Boolean,
    typedAnswer: String,
    checkResult: Boolean?,
    isPlaying: Boolean,
    onFlip: () -> Unit,
    onTypedAnswerChange: (String) -> Unit,
    onCheckTyping: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleDifficult: () -> Unit,
    onPlayWord: () -> Unit,
    onPlayWordSlow: () -> Unit,
    onOpenStory: (String) -> Unit,
    onOpenWord: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current.density
    val rotation by animateFloatAsState(
        targetValue = if (isFlipped) 180f else 0f,
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "flashcard_flip_rotation",
    )
    val showBack = rotation > 90f

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                rotationY = rotation
                cameraDistance = 12f * density
            }
            .clickable(onClick = onFlip)
            .testTag("flashcard_surface"),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.5.dp,
            color = if (showBack) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        ),
        tonalElevation = 3.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    // Counter-rotate back face text so it reads normally
                    if (showBack) rotationY = 180f
                }
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Top bar: face label + mastery + actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    SmallStatusPill(
                        text = when {
                            showBack && direction == FlashcardDirection.KHURI_TO_FA -> "معنی فارسی"
                            showBack -> "معادل خوری"
                            direction == FlashcardDirection.KHURI_TO_FA -> "گویش خوری"
                            else -> "معنی فارسی"
                        },
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    MasteryBadge(word.masteryLevel)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onToggleDifficult,
                        modifier = Modifier.testTag("flashcard_difficult_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PriorityHigh,
                            contentDescription = "علامت‌گذاری دشوار",
                            tint = if (word.isDifficult) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier.testTag("flashcard_favorite_btn"),
                    ) {
                        Icon(
                            imageVector = if (word.isFavorite) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                            contentDescription = "نشان‌گذاری واژه",
                            tint = if (word.isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            if (!showBack) {
                // Front face
                if (direction == FlashcardDirection.KHURI_TO_FA) {
                    if (!word.imagePath.isNullOrBlank() && File(word.imagePath).exists()) {
                        AsyncImage(
                            model = File(word.imagePath),
                            contentDescription = word.khuriScript,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(140.dp)
                                .clip(RoundedCornerShape(14.dp)),
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = word.khuriScript,
                        style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                        textAlign = TextAlign.Center,
                    )
                    PhoneticPill(text = word.khuriLatin)
                    AudioPlaybackBar(
                        hasNativeAudio = !word.referenceAudioPath.isNullOrBlank(),
                        isPlaying = isPlaying,
                        onPlayNormal = onPlayWord,
                        onPlaySlow = onPlayWordSlow,
                    )
                } else {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = word.persianMeaning,
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = "معادل این واژه در گویش خوری چیست؟",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SmallStatusPill(
                        text = word.partOfSpeech,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (word.pdfReference.isNotBlank()) {
                        SmallStatusPill(
                            text = word.pdfReference,
                            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                    if (word.reviewCount > 0) {
                        SmallStatusPill(
                            text = "ماندگاری ${word.retentionPercent}٪",
                            containerColor = SuccessJade.copy(alpha = 0.14f),
                            contentColor = SuccessJade,
                        )
                    }
                }

                if (typingMode) {
                    OutlinedTextField(
                        value = typedAnswer,
                        onValueChange = onTypedAnswerChange,
                        label = {
                            Text(
                                if (direction == FlashcardDirection.KHURI_TO_FA) "معنی فارسی را بنویسید..."
                                else "واژه خوری (لاتین یا فارسی) را بنویسید..."
                            )
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("flashcard_typing_input"),
                    )
                    Button(
                        onClick = onCheckTyping,
                        modifier = Modifier.fillMaxWidth().testTag("flashcard_check_typing_btn"),
                    ) {
                        Text("بررسی پاسخ")
                    }
                } else {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "برای مشاهده پشت کارت روی آن ضربه بزنید",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                // Back face
                if (checkResult != null) {
                    SmallStatusPill(
                        text = if (checkResult) "پاسخ نوشتاری درست بود!" else "نیازمند مرور بیشتر",
                        containerColor = if (checkResult) SuccessJade.copy(alpha = 0.16f) else MaterialTheme.colorScheme.errorContainer,
                        contentColor = if (checkResult) SuccessJade else MaterialTheme.colorScheme.onErrorContainer,
                    )
                }

                if (direction == FlashcardDirection.KHURI_TO_FA) {
                    Text(
                        text = word.persianMeaning,
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = word.khuriScript,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        )
                        PhoneticPill(text = word.khuriLatin)
                    }
                } else {
                    Text(
                        text = word.khuriScript,
                        style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center,
                    )
                    PhoneticPill(text = word.khuriLatin)
                    Text(
                        text = word.persianMeaning,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                AudioPlaybackBar(
                    hasNativeAudio = !word.referenceAudioPath.isNullOrBlank(),
                    isPlaying = isPlaying,
                    onPlayNormal = onPlayWord,
                    onPlaySlow = onPlayWordSlow,
                )

                if (word.pronunciationHint.isNotBlank()) {
                    Text(
                        text = "راهنمای تلفظ: ${word.pronunciationHint}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
                if (word.notes.isNotBlank()) {
                    Text(
                        text = word.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (word.exampleKhuri.isNotBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            LtrPhoneticText(text = word.exampleKhuri, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                text = word.examplePersian,
                                style = MaterialTheme.typography.bodySmall,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }

                // Story & Word Detail quick links
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (!word.storyId.isNullOrBlank()) {
                        OutlinedButton(
                            onClick = { onOpenStory(word.storyId) },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                        ) {
                            Icon(Icons.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("در داستان", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    OutlinedButton(
                        onClick = onOpenWord,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                    ) {
                        Icon(Icons.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("جزئیات و صدا", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                    }
                }

                // SM-2 Card Telemetry Footer
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    val easeFormatted = String.format(Locale.US, "%.2f", word.easeFactor)
                    Text(
                        text = "مرور: ${word.reviewCount} • پیوستگی: ${word.streakCount} • فاصله: ${Sm2Scheduler.formatIntervalLabelFa(word.intervalDays)} • ضریب سهولت: $easeFormatted",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun AudioPlaybackBar(
    hasNativeAudio: Boolean,
    isPlaying: Boolean,
    onPlayNormal: () -> Unit,
    onPlaySlow: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedButton(
                onClick = onPlayNormal,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier.testTag("flashcard_play_audio"),
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Filled.GraphicEq else Icons.Filled.VolumeUp,
                    contentDescription = "پخش تلفظ عادی",
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("پخش تلفظ", style = MaterialTheme.typography.labelMedium)
            }
            OutlinedButton(
                onClick = onPlaySlow,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                modifier = Modifier.testTag("flashcard_play_slow"),
            ) {
                Icon(
                    imageVector = Icons.Filled.SlowMotionVideo,
                    contentDescription = "پخش آهسته",
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("آهسته", style = MaterialTheme.typography.labelMedium)
            }
        }
        Text(
            text = if (hasNativeAudio) "منبع صدا: ضبط مرجع گویشور بومی" else "منبع صدا: نمونه ماشینی موقت (TTS)",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun DueCompletedCard(
    sessionReviewed: Int,
    sessionCorrect: Int,
    onStudyAll: () -> Unit,
    onResetSession: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accuracy = if (sessionReviewed == 0) 0 else (sessionCorrect * 100) / sessionReviewed
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = SuccessJade.copy(alpha = 0.1f),
        border = BorderStroke(1.5.dp, SuccessJade.copy(alpha = 0.4f)),
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = SuccessJade,
                modifier = Modifier.size(48.dp),
            )
            Text(
                text = "آفرین! مرور امروز کامل شد",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                textAlign = TextAlign.Center,
            )
            Text(
                text = "در این نشست $sessionReviewed کارت مرور کردید و دقت پاسخگویی شما $accuracy٪ بود.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(top = 6.dp),
            ) {
                OutlinedButton(onClick = onResetSession) {
                    Text("شروع نشست تازه")
                }
                Button(onClick = onStudyAll) {
                    Text("مرور همه واژگان")
                }
            }
        }
    }
}
