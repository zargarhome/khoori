package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import com.example.data.model.StoryComprehensionQuestionEntity
import com.example.data.model.StoryEntity
import com.example.data.model.VocabWordEntity
import com.example.ui.components.LtrPhoneticText
import com.example.ui.components.PhoneticPill
import com.example.ui.components.SmallStatusPill
import com.example.ui.components.WordQuickSheet
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.SuccessJade

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun StoriesScreen(
    stories: List<StoryEntity>,
    selectedStoryId: String?,
    allQuestions: List<StoryComprehensionQuestionEntity>,
    playbackState: AudioPlaybackState,
    recordingState: RecordingState,
    getLinkedWords: (StoryEntity) -> List<VocabWordEntity>,
    onSelectStory: (String?) -> Unit,
    onPlayCustom: (String, String, String) -> Unit,
    onPlayWord: (VocabWordEntity) -> Unit,
    onOpenWord: (Long) -> Unit,
    onStartStoryRecording: (String) -> Unit,
    onStopStoryRecording: (String) -> Unit,
    onPlayStoryRecording: (StoryEntity) -> Unit,
    onNotify: (String) -> Unit,
) {
    val context = LocalContext.current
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
        val linkedWords = remember(activeStory) { getLinkedWords(activeStory) }
        val storyQuestions = remember(allQuestions, activeStory.id) {
            allQuestions.filter { it.storyId == activeStory.id }
        }
        val selectedAnswers = remember(activeStory.id) { mutableStateMapOf<Long, Int>() }
        val isRecordingThisStory = recordingState.isRecording && recordingState.activeWordId == activeStory.id.hashCode().toLong()

        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(activeStory.titleFa, fontWeight = FontWeight.Bold, maxLines = 1) },
                    navigationIcon = {
                        IconButton(onClick = { onSelectStory(null) }, modifier = Modifier.testTag("story_back_btn")) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "بازگشت")
                        }
                    },
                )
            }
        ) { innerPadding ->
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item {
                    val imgRes = storyImageRes(activeStory.imageKey)
                    Image(
                        painter = painterResource(imgRes),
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

                // Story reading recorder & audio player
                item {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            OutlinedButton(
                                onClick = {
                                    onPlayCustom("story_tts_${activeStory.id}", activeStory.persianText.take(260), activeStory.khuriLatinText.take(220))
                                },
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("خوانش متن")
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
                    }
                }

                // Persian text card
                item {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("متن فارسی", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                            Text(activeStory.persianText, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }

                // Khuri Latin phonetic text card
                item {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("آوانگاری خوری (بر پایه منبع کتاب)", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                            LtrPhoneticText(text = activeStory.khuriLatinText, style = MaterialTheme.typography.bodyMedium)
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
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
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
                        Text("آزمون درک مطلب این داستان", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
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

    // Stories List View
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Text("داستان‌ها، داستانک‌ها و ترانه‌ها", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
            Text(
                "داستان‌های آموزشی تعاملی با واژگان قابل کلیک، ضبط خوانش و آزمون درک مطلب",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        items(stories, key = { it.id }) { story ->
            val typeLabel = when (story.type) {
                "short_story" -> "داستانک آموزشی"
                "song" -> "ترانه محلی"
                else -> "داستان اصلی کتاب"
            }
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
                        modifier = Modifier.fillMaxWidth().height(135.dp),
                    )
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        SmallStatusPill(
                            text = typeLabel,
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                        Text(story.titleFa, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        Text(story.subtitleFa, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

private fun storyImageRes(imageKey: String): Int = when (imageKey) {
    "shah_abbas" -> R.drawable.img_story_shah_abbas
    "rostam_sohrab" -> R.drawable.img_story_rostam_sohrab
    else -> R.drawable.img_khur_oasis_hero
}
