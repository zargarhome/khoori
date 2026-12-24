package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.SlowMotionVideo
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.audio.AudioPlaybackState
import com.example.data.seed.InteractiveStoryScenario
import com.example.data.seed.StoryWordNote
import com.example.ui.components.LtrPhoneticText
import com.example.ui.components.SmallStatusPill
import com.example.ui.theme.SuccessJade

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun InteractiveStoryReader(
    scenario: InteractiveStoryScenario,
    playbackState: AudioPlaybackState,
    onBack: () -> Unit,
    onPlayLine: (key: String, scriptText: String, latinText: String, slow: Boolean) -> Unit,
    onStopAudio: () -> Unit,
    onSetSpeed: (Float) -> Unit,
    onMarkCompleted: (String) -> Unit,
    onOpenLinkedStory: (String) -> Unit,
) {
    BackHandler {
        onStopAudio()
        onBack()
    }

    val history = remember(scenario.id) { mutableStateListOf(scenario.startNodeId) }
    var showTranslation by remember(scenario.id) { mutableStateOf(true) }
    var autoPlayAudio by remember(scenario.id) { mutableStateOf(false) }
    var lastFeedback by remember(scenario.id) { mutableStateOf<String?>(null) }
    var completedTriggered by remember(scenario.id) { mutableStateOf(false) }

    val currentNodeId = history.lastOrNull() ?: scenario.startNodeId
    val node = remember(scenario, currentNodeId) { scenario.nodeById(currentNodeId) }
    val nodeAudioKey = "interactive_${scenario.id}_${node.id}"
    val nodeSlowAudioKey = "interactive_slow_${scenario.id}_${node.id}"
    val isPlayingNode = playbackState.isPlaying && (playbackState.activeKey == nodeAudioKey || playbackState.activeKey == nodeSlowAudioKey)

    val collectedWords = remember(scenario.id, history.size) {
        history.flatMap { scenario.nodeById(it).wordNotes }.distinctBy { it.latin }
    }

    LaunchedEffect(node.id, autoPlayAudio) {
        if (autoPlayAudio) {
            onPlayLine(nodeAudioKey, node.khuriScriptGuide, node.khuriLatin, false)
        }
        if (node.isEnding && !completedTriggered) {
            completedTriggered = true
            onMarkCompleted(scenario.id)
        }
    }

    val progressFraction = if (node.isEnding) {
        1f
    } else {
        (history.size.toFloat() / scenario.nodes.size.coerceAtLeast(1).toFloat()).coerceIn(0.15f, 0.92f)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = scenario.titleFa,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = "${scenario.difficultyFa} · ${scenario.pdfPages}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            onStopAudio()
                            onBack()
                        },
                        modifier = Modifier.testTag("interactive_story_back_btn"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "بازگشت")
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            onStopAudio()
                            history.clear()
                            history.add(scenario.startNodeId)
                            lastFeedback = null
                            completedTriggered = false
                        },
                        modifier = Modifier.testTag("interactive_story_restart_btn"),
                    ) {
                        Icon(Icons.Filled.Replay, contentDescription = "شروع مجدد داستان")
                    }
                },
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Progress & Controls Bar
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "گام ${history.size} · ${node.stepTitleFa}",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = "${(progressFraction * 100).toInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        LinearProgressIndicator(
                            progress = { progressFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(999.dp)),
                        )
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
                                Text("نمایش ترجمه", style = MaterialTheme.typography.labelMedium)
                                Switch(
                                    checked = showTranslation,
                                    onCheckedChange = { showTranslation = it },
                                    modifier = Modifier.testTag("interactive_translation_toggle"),
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text("پخش خودکار", style = MaterialTheme.typography.labelMedium)
                                Switch(
                                    checked = autoPlayAudio,
                                    onCheckedChange = { autoPlayAudio = it },
                                    modifier = Modifier.testTag("interactive_autoplay_toggle"),
                                )
                            }
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("سرعت پخش:", style = MaterialTheme.typography.labelSmall)
                            listOf(0.7f to "۰.۷x", 1.0f to "۱.۰x", 1.2f to "۱.۲x").forEach { (spd, label) ->
                                FilterChip(
                                    selected = kotlin.math.abs(playbackState.playbackSpeed - spd) < 0.05f,
                                    onClick = { onSetSpeed(spd) },
                                    label = { Text(label) },
                                )
                            }
                        }
                    }
                }
            }

            // Feedback from previous choice
            if (!lastFeedback.isNullOrBlank()) {
                item {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = SuccessJade.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, SuccessJade.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth().testTag("interactive_feedback_banner"),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = SuccessJade, modifier = Modifier.size(20.dp))
                            Text(
                                text = lastFeedback.orEmpty(),
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }

            // Main Scene Card
            item {
                Surface(
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        width = if (isPlayingNode) 2.dp else 1.dp,
                        color = if (isPlayingNode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                    ),
                    tonalElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth().testTag("interactive_scene_card"),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            SmallStatusPill(
                                text = node.speakerFa,
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                            if (isPlayingNode) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                    Text("در حال پخش...", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }

                        // Clear Khuri script pronunciation guide
                        Text(
                            text = node.khuriScriptGuide,
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )

                        // Authentic Latin phonetic transcription from Faravashi PDF
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = "آوانگاری اصلی کتاب (خوری):",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                LtrPhoneticText(
                                    text = node.khuriLatin,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                )
                            }
                        }

                        // Audio playback row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Button(
                                onClick = {
                                    if (isPlayingNode) {
                                        onStopAudio()
                                    } else {
                                        onPlayLine(nodeAudioKey, node.khuriScriptGuide, node.khuriLatin, false)
                                    }
                                },
                                modifier = Modifier.weight(1f).testTag("interactive_play_btn"),
                            ) {
                                Icon(
                                    imageVector = if (isPlayingNode) Icons.Filled.Stop else Icons.Filled.VolumeUp,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (isPlayingNode) "توقف" else "پخش تلفظ")
                            }
                            OutlinedButton(
                                onClick = {
                                    onPlayLine(nodeSlowAudioKey, node.khuriScriptGuide, node.khuriLatin, true)
                                },
                                modifier = Modifier.testTag("interactive_play_slow_btn"),
                            ) {
                                Icon(Icons.Filled.SlowMotionVideo, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("آهسته")
                            }
                        }

                        Text(
                            text = "خوانش صوتی با موتور گوینده دستگاه انجام می‌شود (برای صدای اصیل بومی از بخش ضبط در داستان‌ها استفاده کنید).",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        // Toggleable Persian translation
                        AnimatedVisibility(visible = showTranslation) {
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                                modifier = Modifier.fillMaxWidth().testTag("interactive_translation_box"),
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = "ترجمه فارسی:",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.secondary,
                                    )
                                    Text(
                                        text = node.persianTranslation,
                                        style = MaterialTheme.typography.bodyLarge,
                                    )
                                }
                            }
                        }

                        // Optional grammar tip
                        if (node.grammarTipFa.isNotBlank()) {
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.38f),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    Icon(Icons.Filled.School, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                    Text(
                                        text = node.grammarTipFa,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }

                        // Tappable word notes with instant pronunciation
                        if (node.wordNotes.isNotEmpty()) {
                            Text(
                                text = "واژگان این بخش (برای شنیدن تلفظ لمس کنید):",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                node.wordNotes.forEach { wn ->
                                    WordNoteChip(
                                        note = wn,
                                        isPlaying = playbackState.isPlaying && playbackState.activeKey == "wn_${scenario.id}_${wn.latin}",
                                        onClick = { onPlayLine("wn_${scenario.id}_${wn.latin}", wn.script, wn.latin, false) },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Choices or Ending Summary
            if (!node.isEnding) {
                item {
                    Text(
                        text = "انتخاب شما برای ادامه داستان:",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    )
                }
                node.choices.forEach { choice ->
                    item(key = choice.id) {
                        val choiceAudioKey = "choice_${scenario.id}_${choice.id}"
                        Surface(
                            onClick = {
                                onStopAudio()
                                lastFeedback = choice.feedbackFa
                                history.add(choice.nextNodeId)
                            },
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                            tonalElevation = 1.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("interactive_choice_${choice.id}"),
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = choice.labelKhuriScript,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    LtrPhoneticText(
                                        text = choice.labelKhuri,
                                        style = MaterialTheme.typography.labelMedium,
                                    )
                                    AnimatedVisibility(visible = showTranslation) {
                                        Text(
                                            text = choice.labelFa,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { onPlayLine(choiceAudioKey, choice.labelKhuriScript, choice.labelKhuri, false) },
                                    modifier = Modifier.testTag("interactive_choice_play_${choice.id}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.RecordVoiceOver,
                                        contentDescription = "پخش تلفظ این پاسخ",
                                        tint = MaterialTheme.colorScheme.secondary,
                                    )
                                }
                            }
                        }
                    }
                }
                if (history.size > 1) {
                    item {
                        OutlinedButton(
                            onClick = {
                                onStopAudio()
                                if (history.size > 1) history.removeAt(history.lastIndex)
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("بازگشت به گام قبل")
                        }
                    }
                }
            } else {
                // Ending Card
                item {
                    Surface(
                        shape = MaterialTheme.shapes.extraLarge,
                        color = SuccessJade.copy(alpha = 0.12f),
                        border = BorderStroke(1.5.dp, SuccessJade),
                        modifier = Modifier.fillMaxWidth().testTag("interactive_ending_card"),
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = SuccessJade)
                                Text(
                                    text = "پایان داستان · ${node.endingBadgeFa}",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = SuccessJade,
                                )
                            }
                            Text(node.endingSummaryFa, style = MaterialTheme.typography.bodyMedium)
                            if (collectedWords.isNotEmpty()) {
                                Text(
                                    text = "واژگان مرور‌شده در این مسیر (${collectedWords.size}):",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    collectedWords.forEach { wn ->
                                        WordNoteChip(
                                            note = wn,
                                            isPlaying = playbackState.isPlaying && playbackState.activeKey == "end_wn_${wn.latin}",
                                            onClick = { onPlayLine("end_wn_${wn.latin}", wn.script, wn.latin, false) },
                                        )
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        onStopAudio()
                                        history.clear()
                                        history.add(scenario.startNodeId)
                                        lastFeedback = null
                                        completedTriggered = false
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = SuccessJade),
                                    modifier = Modifier.weight(1f).testTag("interactive_replay_btn"),
                                ) {
                                    Icon(Icons.Filled.Replay, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("تکرار داستان")
                                }
                                OutlinedButton(
                                    onClick = {
                                        onStopAudio()
                                        onBack()
                                    },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text("فهرست داستان‌ها")
                                }
                            }
                            scenario.linkedStoryId?.let { linkedId ->
                                OutlinedButton(
                                    onClick = {
                                        onStopAudio()
                                        onOpenLinkedStory(linkedId)
                                    },
                                    modifier = Modifier.fillMaxWidth().testTag("interactive_open_full_story"),
                                ) {
                                    Icon(Icons.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("مطالعه متن کامل کتاب با آزمون درک مطلب")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WordNoteChip(
    note: StoryWordNote,
    isPlaying: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = if (isPlaying) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (isPlaying) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = Modifier.testTag("interactive_word_${note.latin}"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.Filled.GraphicEq else Icons.Filled.VolumeUp,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = note.script,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = "«${note.meaningFa}»",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
