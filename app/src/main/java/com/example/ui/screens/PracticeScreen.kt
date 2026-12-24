package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.audio.AudioPlaybackState
import com.example.data.model.QuizAttemptEntity
import com.example.data.model.RetentionStats
import com.example.data.model.StudyLogEntity
import com.example.data.model.VocabWordEntity
import com.example.data.model.WordCategory
import com.example.data.repository.ReviewQuality
import com.example.ui.components.RetentionGaugeRing
import com.example.ui.components.SmallStatusPill
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.SuccessJade
import com.example.viewmodel.FlashcardDirection
import com.example.viewmodel.FlashcardSetMode
import com.example.viewmodel.QuizMode
import com.example.viewmodel.QuizSessionState

@Composable
fun PracticeScreen(
    initialTab: Int,
    flashcardDeck: List<VocabWordEntity>,
    flashcardIndex: Int,
    flashcardCategory: WordCategory,
    flashcardSetMode: FlashcardSetMode,
    flashcardSetCounts: Map<FlashcardSetMode, Int>,
    flashcardDirection: FlashcardDirection,
    dailyGoal: Int,
    reviewedToday: Int,
    sessionReviewed: Int,
    sessionCorrect: Int,
    quizSession: QuizSessionState,
    quizHistory: List<QuizAttemptEntity>,
    studyLogs: List<StudyLogEntity>,
    weakWords: List<VocabWordEntity>,
    stats: RetentionStats,
    playbackState: AudioPlaybackState,
    onSelectFlashcardCategory: (WordCategory) -> Unit,
    onSelectFlashcardSetMode: (FlashcardSetMode) -> Unit,
    onToggleFlashcardDirection: () -> Unit,
    onShuffleFlashcards: () -> Unit,
    onMoveFlashcard: (Int) -> Unit,
    onRateFlashcard: (VocabWordEntity, ReviewQuality) -> Unit,
    onResetFlashcardSession: () -> Unit,
    onToggleFavorite: (VocabWordEntity) -> Unit,
    onToggleDifficult: (VocabWordEntity) -> Unit,
    onPlayWord: (VocabWordEntity) -> Unit,
    onPlayWordSlow: (VocabWordEntity) -> Unit,
    onOpenWord: (Long) -> Unit,
    onOpenStory: (String) -> Unit,
    onStartQuiz: (QuizMode) -> Unit,
    onAnswerQuiz: (Int) -> Unit,
    onNextQuizQuestion: () -> Unit,
    onExitQuiz: () -> Unit,
) {
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab) }
    val tabs = listOf("فلش‌کارت", "آزمون روزانه", "آمار و ماندگاری")

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
            Column {
                Text(
                    text = "تمرین، آزمون و آمار",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                )
                TabRow(selectedTabIndex = selectedTab) {
                    tabs.forEachIndexed { idx, label ->
                        Tab(
                            selected = selectedTab == idx,
                            onClick = { selectedTab = idx },
                            text = { Text(label, maxLines = 1) },
                            modifier = Modifier.testTag("practice_tab_$idx"),
                        )
                    }
                }
            }
        }

        when (selectedTab) {
            0 -> FlashcardsTab(
                deck = flashcardDeck,
                index = flashcardIndex,
                category = flashcardCategory,
                setMode = flashcardSetMode,
                setCounts = flashcardSetCounts,
                direction = flashcardDirection,
                dailyGoal = dailyGoal,
                reviewedToday = reviewedToday,
                sessionReviewed = sessionReviewed,
                sessionCorrect = sessionCorrect,
                playbackState = playbackState,
                onSelectCategory = onSelectFlashcardCategory,
                onSelectSetMode = onSelectFlashcardSetMode,
                onToggleDirection = onToggleFlashcardDirection,
                onShuffle = onShuffleFlashcards,
                onMove = onMoveFlashcard,
                onRate = onRateFlashcard,
                onResetSession = onResetFlashcardSession,
                onToggleFavorite = onToggleFavorite,
                onToggleDifficult = onToggleDifficult,
                onPlayWord = onPlayWord,
                onPlayWordSlow = onPlayWordSlow,
                onOpenWord = onOpenWord,
                onOpenStory = onOpenStory,
            )
            1 -> QuizTab(
                session = quizSession,
                quizHistory = quizHistory,
                playbackState = playbackState,
                onStartQuiz = onStartQuiz,
                onAnswer = onAnswerQuiz,
                onNext = onNextQuizQuestion,
                onExit = onExitQuiz,
                onPlayWord = onPlayWord,
            )
            else -> StatsTab(
                stats = stats,
                studyLogs = studyLogs,
                weakWords = weakWords,
                onOpenWord = onOpenWord,
            )
        }
    }
}

@Composable
private fun QuizTab(
    session: QuizSessionState,
    quizHistory: List<QuizAttemptEntity>,
    playbackState: AudioPlaybackState,
    onStartQuiz: (QuizMode) -> Unit,
    onAnswer: (Int) -> Unit,
    onNext: () -> Unit,
    onExit: () -> Unit,
    onPlayWord: (VocabWordEntity) -> Unit,
) {
    if (!session.isActive) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Text(
                    text = "انتخاب نوع آزمون",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )
            }
            items(QuizMode.entries, key = { it.id }) { mode ->
                Surface(
                    onClick = { onStartQuiz(mode) },
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth().testTag("start_quiz_${mode.id}"),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(mode.labelFa, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                            Text(mode.subtitleFa, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
            if (quizHistory.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "آزمون‌های اخیر",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    )
                }
                items(quizHistory.take(5), key = { it.id }) { att ->
                    val modeLabel = QuizMode.entries.firstOrNull { it.id == att.mode }?.labelFa ?: att.mode
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(modeLabel, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "${att.correctAnswers}/${att.totalQuestions} (${att.accuracyPercent}٪)",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (att.accuracyPercent >= 70) SuccessJade else MaterialTheme.colorScheme.secondary,
                            )
                        }
                    }
                }
            }
        }
        return
    }

    if (session.isFinished) {
        val pct = if (session.questions.isEmpty()) 0 else (session.correctCount * 100) / session.questions.size
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            RetentionGaugeRing(percent = pct, size = 128.dp, strokeWidth = 12.dp, centerLabel = "دقت")
            Spacer(modifier = Modifier.height(16.dp))
            Text("آزمون به پایان رسید!", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold))
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "شما به ${session.correctCount} سؤال از ${session.questions.size} سؤال پاسخ درست دادید.",
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
            )
            if (pct < 75) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "پیشنهاد: واژه‌های اشتباه‌شده به فهرست «دشوار» افزوده شدند؛ یک دور فلش‌کارت آن‌ها را مرور کنید.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary,
                    textAlign = TextAlign.Center,
                )
            }
            Spacer(modifier = Modifier.height(20.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onExit) { Text("بازگشت") }
                Button(onClick = { onStartQuiz(session.mode) }) { Text("تلاش دوباره") }
            }
        }
        return
    }

    val question = session.currentQuestion ?: return
    val progress = (session.currentIndex + 1).toFloat() / session.questions.size.toFloat()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${session.mode.labelFa} — سؤال ${session.currentIndex + 1} از ${session.questions.size}",
                    style = MaterialTheme.typography.labelLarge,
                )
                IconButton(onClick = onExit) {
                    Icon(Icons.Filled.Close, contentDescription = "خروج از آزمون")
                }
            }
            LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)))
        }

        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (question.mode == QuizMode.LISTENING && question.targetWord != null) {
                        Button(onClick = { onPlayWord(question.targetWord) }) {
                            Icon(
                                if (playbackState.isPlaying) Icons.Filled.GraphicEq else Icons.Filled.VolumeUp,
                                contentDescription = null,
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("پخش دوباره تلفظ")
                        }
                    } else {
                        Text(
                            text = question.promptMain,
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            textAlign = TextAlign.Center,
                        )
                    }
                    if (question.promptSub.isNotBlank()) {
                        Text(
                            text = question.promptSub,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }

        question.options.forEachIndexed { idx, optText ->
            item(key = "opt_${session.currentIndex}_$idx") {
                val selected = session.selectedOptionIndex
                val isAnswered = selected != null
                val isCorrectOpt = idx == question.correctIndex
                val isChosenWrong = selected == idx && !isCorrectOpt

                val borderColor = when {
                    isAnswered && isCorrectOpt -> SuccessJade
                    isChosenWrong -> ErrorCrimson
                    else -> MaterialTheme.colorScheme.outlineVariant
                }
                val bgColor = when {
                    isAnswered && isCorrectOpt -> SuccessJade.copy(alpha = 0.14f)
                    isChosenWrong -> ErrorCrimson.copy(alpha = 0.12f)
                    else -> MaterialTheme.colorScheme.surface
                }

                Surface(
                    onClick = { if (!isAnswered) onAnswer(idx) },
                    shape = MaterialTheme.shapes.medium,
                    color = bgColor,
                    border = BorderStroke(1.5.dp, borderColor),
                    modifier = Modifier.fillMaxWidth().testTag("quiz_option_$idx"),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(optText, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                        if (isAnswered && isCorrectOpt) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = "درست", tint = SuccessJade)
                        }
                    }
                }
            }
        }

        if (session.selectedOptionIndex != null) {
            item {
                val isRight = session.selectedOptionIndex == question.correctIndex
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = if (isRight) SuccessJade.copy(alpha = 0.12f) else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = if (isRight) "آفرین! پاسخ درست است." else "پاسخ صحیح را ببینید:",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        )
                        Text(question.explanationFa, style = MaterialTheme.typography.bodySmall)
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = onNext,
                    modifier = Modifier.fillMaxWidth().testTag("quiz_next_button"),
                ) {
                    Text(if (session.currentIndex + 1 >= session.questions.size) "مشاهده نتیجه" else "سؤال بعدی")
                }
            }
        }
    }
}

@Composable
private fun StatsTab(
    stats: RetentionStats,
    studyLogs: List<StudyLogEntity>,
    weakWords: List<VocabWordEntity>,
    onOpenWord: (Long) -> Unit,
) {
    var chartRange by remember { mutableIntStateOf(0) } // 0=روزانه/هفتگی, 1=ماهانه

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Dual Rings: Retention vs Forgetting
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RetentionGaugeRing(
                        percent = stats.overallRetentionPercent,
                        size = 104.dp,
                        strokeWidth = 10.dp,
                        progressColor = SuccessJade,
                        centerLabel = "نرخ ماندگاری",
                    )
                    RetentionGaugeRing(
                        percent = stats.forgettingRatePercent,
                        size = 104.dp,
                        strokeWidth = 10.dp,
                        progressColor = ErrorCrimson,
                        centerLabel = "نرخ فراموشی",
                    )
                }
            }
        }

        // Summary KPI grid
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatMiniCard("تسلط کامل", "${stats.masteredCount}", Modifier.weight(1f))
                StatMiniCard("زمان مطالعه", "${stats.totalStudyMinutes} دقیقه", Modifier.weight(1f))
                StatMiniCard("تعداد آزمون", "${stats.totalQuizzes}", Modifier.weight(1f))
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatMiniCard("کل مرورها", "${stats.totalReviews}", Modifier.weight(1f))
                StatMiniCard("واژگان دشوار", "${stats.difficultCount}", Modifier.weight(1f))
                StatMiniCard("دارای صدا", "${stats.recordedWordsCount}", Modifier.weight(1f))
            }
        }

        // Canvas activity chart (Daily / Weekly / Monthly)
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("نمودار پیشرفت مطالعه", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(selected = chartRange == 0, onClick = { chartRange = 0 }, label = { Text("۷ روز") })
                            FilterChip(selected = chartRange == 1, onClick = { chartRange = 1 }, label = { Text("۳۰ روز") })
                        }
                    }
                    val bars = remember(studyLogs, chartRange) {
                        val takeCount = if (chartRange == 0) 7 else 14
                        studyLogs.sortedBy { it.dateIso }.takeLast(takeCount).map { it.wordsReviewed + it.quizzesCompleted * 3 }
                    }
                    val barColor = MaterialTheme.colorScheme.primary
                    val trackColor = MaterialTheme.colorScheme.surfaceVariant
                    if (bars.isEmpty()) {
                        Text(
                            text = "هنوز فعالیت مطالعه‌ای ثبت نشده است. با مرور فلش‌کارت یا شرکت در آزمون، نمودار پر می‌شود.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        Canvas(modifier = Modifier.fillMaxWidth().height(130.dp)) {
                            val maxVal = (bars.maxOrNull() ?: 1).coerceAtLeast(1)
                            val count = bars.size
                            val slotW = size.width / count
                            val barW = slotW * 0.56f
                            bars.forEachIndexed { i, v ->
                                val ratio = (v.toFloat() / maxVal.toFloat()).coerceIn(0.06f, 1f)
                                val h = size.height * ratio
                                val x = i * slotW + (slotW - barW) / 2f
                                drawRoundRect(
                                    color = trackColor,
                                    topLeft = Offset(x, 0f),
                                    size = Size(barW, size.height),
                                    cornerRadius = CornerRadius(6f, 6f),
                                )
                                drawRoundRect(
                                    color = barColor,
                                    topLeft = Offset(x, size.height - h),
                                    size = Size(barW, h),
                                    cornerRadius = CornerRadius(6f, 6f),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Weak / Forgotten words list
        if (weakWords.isNotEmpty()) {
            item {
                Text(
                    text = "واژه‌های نیازمند تمرین فوری (فراموشی بیشتر)",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )
            }
            items(weakWords, key = { it.id }) { w ->
                Surface(
                    onClick = { onOpenWord(w.id) },
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${w.khuriScript} — ${w.persianMeaning}", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                            Text("فراموشی: ${w.forgettingPercent}٪  |  مرور: ${w.reviewCount}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        SmallStatusPill("تمرین", MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.onErrorContainer)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatMiniCard(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}
