package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.SlowMotionVideo
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.audio.AudioPlaybackState
import com.example.audio.RecordingState
import com.example.audio.SequenceItem
import com.example.data.model.StoryComprehensionQuestionEntity
import com.example.data.model.StoryEntity
import com.example.data.model.VocabWordEntity
import com.example.data.seed.InteractiveStoryScenario
import com.example.data.seed.SeedInteractiveStories
import com.example.ui.components.LtrPhoneticText
import com.example.ui.components.PhoneticPill
import com.example.ui.components.SmallStatusPill
import com.example.ui.components.WordQuickSheet
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.SuccessJade

private enum class StoryFilterTab(val labelFa: String) {
    ALL("همه"),
    INTERACTIVE("داستان‌های تعاملی"),
    BOOK("داستان‌های کهن"),
    SHORT("داستانک‌ها"),
    SONGS("ترانه‌ها"),
}

private data class AlignedStorySegment(
    val index: Int,
    val khuriLatin: String,
    val persian: String,
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun StoriesScreen(
    stories: List<StoryEntity>,
    selectedStoryId: String?,
    allQuestions: List<StoryComprehensionQuestionEntity>,
    completedInteractiveIds: Set<String>,
    playbackState: AudioPlaybackState,
    recordingState: RecordingState,
    getLinkedWords: (StoryEntity) -> List<VocabWordEntity>,
    onSelectStory: (String?) -> Unit,
    onPlayCustom: (String, String, String, Boolean) -> Unit,
    onPlaySequence: (List<SequenceItem>) -> Unit,
    onStopAudio: () -> Unit,
    onSetSpeed: (Float) -> Unit,
    onPlayWord: (VocabWordEntity) -> Unit,
    onOpenWord: (Long) -> Unit,
    onStartStoryRecording: (String) -> Unit,
    onStopStoryRecording: (String) -> Unit,
    onPlayStoryRecording: (StoryEntity) -> Unit,
    onMarkInteractiveCompleted: (String) -> Unit,
    onNotify: (String) -> Unit,
) {
    val context = LocalContext.current
    val interactiveScenarios = remember { SeedInteractiveStories.allScenarios() }
    var selectedFilter by remember { mutableStateOf(StoryFilterTab.ALL) }
    var activeInteractiveId by remember { mutableStateOf<String?>(null) }

    val activeInteractive = remember(interactiveScenarios, activeInteractiveId) {
        activeInteractiveId?.let { id -> interactiveScenarios.firstOrNull { it.id == id } }
    }

    if (activeInteractive != null) {
        InteractiveStoryReader(
            scenario = activeInteractive,
            playbackState = playbackState,
            onBack = { activeInteractiveId = null },
            onPlayLine = { key, script, latin, slow -> onPlayCustom(key, script, latin, slow) },
            onStopAudio = onStopAudio,
            onSetSpeed = onSetSpeed,
            onMarkCompleted = onMarkInteractiveCompleted,
            onOpenLinkedStory = { linkedId ->
                activeInteractiveId = null
                onSelectStory(linkedId)
            },
        )
        return
    }

    val activeStory = remember(stories, selectedStoryId) {
        selectedStoryId?.let { id -> stories.firstOrNull { it.id == id } }
    }
    var quickWord by remember { mutableStateOf<VocabWordEntity?>(null) }

    val micLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted && activeStory != null) onStartStoryRecording(activeStory.id)
        else onNotify("برای ضبط خوانش داستان، مجوز میکروفون نیاز است.")
    }

    if (activeStory != null) {
        BackHandler {
            onStopAudio()
            onSelectStory(null)
        }

        val segments = remember(activeStory.id, activeStory.khuriLatinText, activeStory.persianText, activeStory.type) {
            buildAlignedSegments(activeStory)
        }
        val linkedWords = remember(activeStory) { getLinkedWords(activeStory) }
        val storyQuestions = remember(allQuestions, activeStory.id) {
            allQuestions.filter { it.storyId == activeStory.id }
        }
        val selectedAnswers = remember(activeStory.id) { mutableStateMapOf<Long, Int>() }
        val hiddenTranslationIndices = remember(activeStory.id) { mutableStateMapOf<Int, Boolean>() }
        var showAllTranslations by remember(activeStory.id) { mutableStateOf(true) }
        val isRecordingThisStory = recordingState.isRecording && recordingState.activeWordId == activeStory.id.hashCode().toLong()
        val isPlayingSequenceForStory = playbackState.isPlaying && playbackState.activeKey?.startsWith("seq_${activeStory.id}_") == true
        val relatedInteractive = remember(interactiveScenarios, activeStory.id) {
            interactiveScenarios.firstOrNull { it.linkedStoryId == activeStory.id }
        }

        val quizCorrectCount = storyQuestions.count { q -> selectedAnswers[q.id] == q.correctIndex }

        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(activeStory.titleFa, fontWeight = FontWeight.Bold, maxLines = 1) },
                    navigationIcon = {
                        IconButton(
                            onClick = {
                                onStopAudio()
                                onSelectStory(null)
                            },
                            modifier = Modifier.testTag("story_back_btn"),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "بازگشت")
                        }
                    },
                )
            }
        ) { innerPadding ->
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Image(
                        painter = painterResource(storyImageRes(activeStory.imageKey)),
                        contentDescription = activeStory.titleFa,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp)
                            .clip(MaterialTheme.shapes.large),
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(activeStory.subtitleFa, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    Text(
                        "${activeStory.narratorNote} — ${activeStory.pdfPages}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                // Shortcut to interactive branching version if available
                if (relatedInteractive != null) {
                    item {
                        Surface(
                            onClick = {
                                onStopAudio()
                                activeInteractiveId = relatedInteractive.id
                            },
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth().testTag("story_open_interactive_shortcut"),
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(Icons.Filled.TouchApp, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("نسخه تعاملی این داستان آماده است", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                    Text("گام‌به‌گام با انتخاب، تلفظ صوتی و ترجمه تمرین کنید", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }

                // Bilingual Audio & Reading Control Bar
                item {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Button(
                                    onClick = {
                                        if (isPlayingSequenceForStory) {
                                            onStopAudio()
                                        } else {
                                            val seqItems = segments.map { seg ->
                                                SequenceItem.Tts(
                                                    key = "seq_${activeStory.id}_${seg.index}",
                                                    khuriScript = seg.persian.take(260),
                                                    khuriLatin = seg.khuriLatin.take(260),
                                                    label = "بخش ${seg.index + 1} از ${segments.size}",
                                                )
                                            }
                                            onPlaySequence(seqItems)
                                        }
                                    },
                                    modifier = Modifier.weight(1f).testTag("story_play_sequence_btn"),
                                ) {
                                    Icon(
                                        imageVector = if (isPlayingSequenceForStory) Icons.Filled.Stop else Icons.Filled.PlaylistPlay,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (isPlayingSequenceForStory) "توقف پخش" else "پخش پیوسته")
                                }
                                Button(
                                    onClick = {
                                        if (isRecordingThisStory) {
                                            onStopStoryRecording(activeStory.id)
                                        } else {
                                            val ok = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                            if (ok) onStartStoryRecording(activeStory.id)
                                            else micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        }
                                    },
                                    colors = if (isRecordingThisStory) ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                                    else ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                                    modifier = Modifier.weight(1f).testTag("story_record_btn"),
                                ) {
                                    Icon(if (isRecordingThisStory) Icons.Filled.Stop else Icons.Filled.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (isRecordingThisStory) "توقف ضبط" else "ضبط خوانش")
                                }
                                if (!activeStory.userAudioPath.isNullOrBlank()) {
                                    IconButton(onClick = { onPlayStoryRecording(activeStory) }) {
                                        Icon(Icons.Filled.PlayArrow, contentDescription = "پخش خوانش شما", tint = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }

                            if (playbackState.isPlaying && !playbackState.sequenceLabel.isNullOrBlank()) {
                                Text(
                                    text = "در حال پخش: ${playbackState.sequenceLabel}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(Icons.Filled.Translate, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                                    Text("ترجمه فارسی", style = MaterialTheme.typography.labelMedium)
                                    Switch(
                                        checked = showAllTranslations,
                                        onCheckedChange = {
                                            showAllTranslations = it
                                            hiddenTranslationIndices.clear()
                                        },
                                        modifier = Modifier.testTag("story_translation_toggle"),
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf(0.7f to "۰.۷x", 1.0f to "۱x", 1.2f to "۱.۲x").forEach { (spd, label) ->
                                        FilterChip(
                                            selected = kotlin.math.abs(playbackState.playbackSpeed - spd) < 0.05f,
                                            onClick = { onSetSpeed(spd) },
                                            label = { Text(label) },
                                        )
                                    }
                                }
                            }

                            Text(
                                text = "برای صدای اصیل گویشور خوری می‌توانید خوانش خود یا فایل صوتی را ضبط کنید؛ پخش خودکار از گوینده دستگاه استفاده می‌کند.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                // Section Title for Aligned Bilingual Segments
                item {
                    Text(
                        text = if (activeStory.type == "song") "ابیات ترانه با ترجمه و تلفظ" else "بخش‌به‌بخش داستان با ترجمه و تلفظ",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    )
                }

                items(segments, key = { "${activeStory.id}_seg_${it.index}" }) { seg ->
                    val segKey = "seg_${activeStory.id}_${seg.index}"
                    val segSlowKey = "seg_slow_${activeStory.id}_${seg.index}"
                    val seqKey = "seq_${activeStory.id}_${seg.index}"
                    val isThisPlaying = playbackState.isPlaying && (
                        playbackState.activeKey == segKey ||
                            playbackState.activeKey == segSlowKey ||
                            playbackState.activeKey == seqKey
                        )
                    val isTranslationVisible = showAllTranslations != (hiddenTranslationIndices[seg.index] == true)

                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = if (isThisPlaying) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f) else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            width = if (isThisPlaying) 2.dp else 1.dp,
                            color = if (isThisPlaying) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("story_segment_${seg.index}"),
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
                                SmallStatusPill(
                                    text = if (activeStory.type == "song") "بیت ${seg.index + 1}" else "بخش ${seg.index + 1}",
                                    containerColor = if (isThisPlaying) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = if (isThisPlaying) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondaryContainer,
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = {
                                            hiddenTranslationIndices[seg.index] = !(hiddenTranslationIndices[seg.index] ?: false)
                                        },
                                    ) {
                                        Icon(
                                            imageVector = if (isTranslationVisible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                                            contentDescription = if (isTranslationVisible) "مخفی کردن ترجمه" else "نمایش ترجمه",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            onPlayCustom(segSlowKey, seg.persian, seg.khuriLatin, true)
                                        },
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.SlowMotionVideo,
                                            contentDescription = "پخش آهسته این بخش",
                                            tint = MaterialTheme.colorScheme.secondary,
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            if (isThisPlaying) onStopAudio()
                                            else onPlayCustom(segKey, seg.persian, seg.khuriLatin, false)
                                        },
                                        modifier = Modifier.testTag("story_segment_play_${seg.index}"),
                                    ) {
                                        Icon(
                                            imageVector = if (isThisPlaying) Icons.Filled.Stop else Icons.Filled.VolumeUp,
                                            contentDescription = if (isThisPlaying) "توقف پخش" else "پخش تلفظ این بخش",
                                            tint = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }
                            }

                            LtrPhoneticText(
                                text = seg.khuriLatin,
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                            )

                            AnimatedVisibility(visible = isTranslationVisible && seg.persian.isNotBlank()) {
                                Surface(
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = seg.persian,
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.padding(10.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                // Interactive clickable highlighted vocabulary words
                if (linkedWords.isNotEmpty()) {
                    item {
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("واژگان کلیدی این داستان (برای معنی و تلفظ لمس کنید)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    linkedWords.forEach { word ->
                                        Surface(
                                            onClick = { quickWord = word },
                                            shape = RoundedCornerShape(999.dp),
                                            color = MaterialTheme.colorScheme.surface,
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                                            modifier = Modifier.testTag("story_word_chip_${word.id}"),
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                Text(word.khuriScript, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                                PhoneticPill(text = word.khuriLatin)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Comprehension Quiz for the story
                if (storyQuestions.isNotEmpty()) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("آزمون درک مطلب این داستان", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                            if (selectedAnswers.isNotEmpty()) {
                                SmallStatusPill(
                                    text = "$quizCorrectCount از ${storyQuestions.size} درست",
                                    containerColor = SuccessJade.copy(alpha = 0.16f),
                                    contentColor = SuccessJade,
                                )
                            }
                        }
                    }
                    items(storyQuestions, key = { it.id }) { q ->
                        val chosen = selectedAnswers[q.id]
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(q.questionFa, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold))
                                q.options.forEachIndexed { idx, opt ->
                                    val isAnswered = chosen != null
                                    val isCorrect = idx == q.correctIndex
                                    val isWrongChosen = chosen == idx && !isCorrect
                                    Surface(
                                        onClick = { if (!isAnswered) selectedAnswers[q.id] = idx },
                                        shape = MaterialTheme.shapes.small,
                                        color = when {
                                            isAnswered && isCorrect -> SuccessJade.copy(alpha = 0.14f)
                                            isWrongChosen -> ErrorCrimson.copy(alpha = 0.12f)
                                            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                        },
                                        border = BorderStroke(
                                            1.dp,
                                            when {
                                                isAnswered && isCorrect -> SuccessJade
                                                isWrongChosen -> ErrorCrimson
                                                else -> MaterialTheme.colorScheme.outlineVariant
                                            },
                                        ),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(opt, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                            if (isAnswered && isCorrect) {
                                                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = SuccessJade, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }
                                }
                                if (chosen != null) {
                                    Text(
                                        text = q.explanationFa,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }
                    }
                    if (selectedAnswers.size == storyQuestions.size) {
                        item {
                            OutlinedButton(
                                onClick = { selectedAnswers.clear() },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Icon(Icons.Filled.Replay, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("تلاش مجدد در آزمون درک مطلب")
                            }
                        }
                    }
                }
            }
        }

        quickWord?.let { w ->
            WordQuickSheet(
                word = w,
                isPlaying = playbackState.activeKey?.contains("${w.id}") == true,
                onDismiss = { quickWord = null },
                onPlay = { onPlayWord(w) },
                onOpenDetail = {
                    quickWord = null
                    onOpenWord(w.id)
                },
            )
        }
        return
    }

    // Stories Hub List View
    val filteredClassicStories = remember(stories, selectedFilter) {
        when (selectedFilter) {
            StoryFilterTab.ALL -> stories
            StoryFilterTab.INTERACTIVE -> emptyList()
            StoryFilterTab.BOOK -> stories.filter { it.type == "story" }
            StoryFilterTab.SHORT -> stories.filter { it.type == "short_story" }
            StoryFilterTab.SONGS -> stories.filter { it.type == "song" }
        }
    }
    val showInteractiveSection = selectedFilter == StoryFilterTab.ALL || selectedFilter == StoryFilterTab.INTERACTIVE
    val completedCount = interactiveScenarios.count { it.id in completedInteractiveIds }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("داستان‌های تعاملی، قصه‌ها و ترانه‌ها", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
                Text(
                    "آموزش گویش خوری با ترجمه فارسی، تلفظ صوتی عادی و آهسته، انتخاب مسیر و آزمون درک مطلب",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Stats Summary Banner
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    StoryStatMini("${interactiveScenarios.size}", "تعاملی")
                    StoryStatMini("$completedCount/${interactiveScenarios.size}", "تکمیل‌شده")
                    StoryStatMini("${stories.count { it.type != "song" }}", "قصه و داستانک")
                    StoryStatMini("${stories.count { it.type == "song" }}", "ترانه محلی")
                }
            }
        }

        // Filter Chips
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                StoryFilterTab.entries.forEach { tab ->
                    FilterChip(
                        selected = selectedFilter == tab,
                        onClick = { selectedFilter = tab },
                        label = { Text(tab.labelFa) },
                        modifier = Modifier.testTag("stories_filter_${tab.name.lowercase()}"),
                    )
                }
            }
        }

        // Interactive Branching Stories Section
        if (showInteractiveSection) {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Filled.TouchApp, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    Text("داستان‌های تعاملی (انتخاب‌محور + صوتی)", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                }
            }
            items(interactiveScenarios, key = { it.id }) { scenario ->
                val isDone = scenario.id in completedInteractiveIds
                InteractiveScenarioCard(
                    scenario = scenario,
                    isCompleted = isDone,
                    onClick = { activeInteractiveId = scenario.id },
                )
            }
        }

        // Classic Stories, Short Stories & Folk Songs
        if (filteredClassicStories.isNotEmpty()) {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(top = 4.dp),
                ) {
                    Icon(Icons.Filled.AutoStories, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(20.dp))
                    Text("داستان‌های کتاب، داستانک‌ها و ترانه‌ها", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                }
            }
            items(filteredClassicStories, key = { it.id }) { story ->
                val typeLabel = when (story.type) {
                    "short_story" -> "داستانک آموزشی"
                    "song" -> "ترانه محلی"
                    else -> "داستان اصلی کتاب"
                }
                val qCount = allQuestions.count { it.storyId == story.id }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.large)
                        .clickable { onSelectStory(story.id) }
                        .testTag("story_card_${story.id}"),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    tonalElevation = 2.dp,
                ) {
                    Column {
                        Image(
                            painter = painterResource(storyImageRes(story.imageKey)),
                            contentDescription = story.titleFa,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxWidth().height(130.dp),
                        )
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                SmallStatusPill(
                                    text = typeLabel,
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                )
                                SmallStatusPill(
                                    text = "صوتی + ترجمه",
                                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                                if (qCount > 0) {
                                    SmallStatusPill(
                                        text = "$qCount پرسش",
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Text(story.titleFa, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                            Text(story.subtitleFa, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InteractiveScenarioCard(
    scenario: InteractiveStoryScenario,
    isCompleted: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (isCompleted) 1.5.dp else 1.dp,
            color = if (isCompleted) SuccessJade else MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
        ),
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth().testTag("interactive_card_${scenario.id}"),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SmallStatusPill(
                        text = "تعاملی · ${scenario.difficultyFa}",
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    SmallStatusPill(
                        text = "${scenario.nodes.size} صحنه · ${scenario.estimatedMinutes} دقیقه",
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (isCompleted) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = "تکمیل شده",
                        tint = SuccessJade,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Text(scenario.titleFa, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
            Text(scenario.subtitleFa, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.GraphicEq, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                Text(
                    text = "دارای تلفظ صوتی، ترجمه فارسی و واژگان کلیدی (${scenario.pdfPages})",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun StoryStatMini(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun buildAlignedSegments(story: StoryEntity): List<AlignedStorySegment> {
    val khuriBlocks = if (story.type == "song") {
        story.khuriLatinText.lines().map { it.trim() }.filter { it.isNotEmpty() }
    } else {
        story.khuriLatinText.split(Regex("\\n\\s*\\n")).map { it.trim() }.filter { it.isNotEmpty() }
    }
    val persianBlocks = if (story.type == "song") {
        story.persianText.lines().map { it.trim() }.filter { it.isNotEmpty() }
    } else {
        story.persianText.split(Regex("\\n\\s*\\n")).map { it.trim() }.filter { it.isNotEmpty() }
    }
    val maxLen = maxOf(khuriBlocks.size, persianBlocks.size)
    return (0 until maxLen).map { i ->
        AlignedStorySegment(
            index = i,
            khuriLatin = khuriBlocks.getOrElse(i) { "" },
            persian = persianBlocks.getOrElse(i) { "" },
        )
    }
}

private fun storyImageRes(imageKey: String): Int = when (imageKey) {
    "shah_abbas" -> R.drawable.img_story_shah_abbas
    "rostam_sohrab" -> R.drawable.img_story_rostam_sohrab
    else -> R.drawable.img_khur_oasis_hero
}
