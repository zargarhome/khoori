package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.audio.AudioPlaybackState
import com.example.audio.AudioWaveformExtractor
import com.example.audio.AudioWaveformSummary
import com.example.audio.RecordingState
import com.example.data.model.VocabWordEntity
import com.example.data.model.VoiceTakeEntity
import com.example.data.model.WordCategory
import com.example.data.search.DictionarySearchScope
import com.example.data.search.DictionarySortOrder
import com.example.data.search.SmartSearchEngine
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.SuccessJade
import kotlin.math.abs

@Composable
fun LiveRecordingPanel(
    recordingState: RecordingState,
    onStopAndSave: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pulseTransition = rememberInfiniteTransition(label = "rec_pulse")
    val dotAlpha by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(tween(550), RepeatMode.Reverse),
        label = "rec_dot_alpha",
    )

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = ErrorCrimson.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, ErrorCrimson.copy(alpha = 0.45f)),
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .alpha(dotAlpha)
                            .clip(CircleShape)
                            .background(ErrorCrimson),
                    )
                    Text(
                        text = "در حال ضبط صدای شما...",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = ErrorCrimson,
                    )
                }
                Text(
                    text = AudioWaveformExtractor.formatDurationMs(recordingState.elapsedMs),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = ErrorCrimson,
                )
            }

            WaveformBarsCanvas(
                bars = recordingState.waveformLevels.ifEmpty { listOf(0.1f) },
                progressFraction = 1f,
                activeColor = ErrorCrimson,
                inactiveColor = ErrorCrimson.copy(alpha = 0.25f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onCancel,
                    modifier = Modifier.weight(1f).testTag("recording_cancel_btn"),
                ) {
                    Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("لغو")
                }
                Button(
                    onClick = onStopAndSave,
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorCrimson),
                    modifier = Modifier.weight(1f).testTag("recording_stop_save_btn"),
                ) {
                    Icon(Icons.Filled.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("توقف و ذخیره")
                }
            }
        }
    }
}

@Composable
fun WaveformBarsCanvas(
    bars: List<Float>,
    progressFraction: Float,
    activeColor: Color,
    inactiveColor: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val count = bars.size.coerceAtLeast(1)
        val slotWidth = size.width / count
        val barWidth = (slotWidth * 0.62f).coerceAtLeast(2f)
        val gapOffset = (slotWidth - barWidth) / 2f
        val centerY = size.height / 2f
        val maxHeight = size.height * 0.90f
        val activeThreshold = (progressFraction.coerceIn(0f, 1f) * count).toInt()

        bars.forEachIndexed { idx, amp ->
            val h = (amp.coerceIn(0.08f, 1f) * maxHeight).coerceAtLeast(4f)
            val x = idx * slotWidth + gapOffset
            val y = centerY - h / 2f
            drawRoundRect(
                color = if (idx < activeThreshold) activeColor else inactiveColor,
                topLeft = Offset(x, y),
                size = Size(barWidth, h),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
            )
        }
    }
}

@Composable
fun AudioComparisonDeck(
    word: VocabWordEntity,
    selectedUserTake: VoiceTakeEntity?,
    playbackState: AudioPlaybackState,
    pauseGapMs: Long,
    onSelectPauseGap: (Long) -> Unit,
    onToggleLoop: () -> Unit,
    onPlayReference: () -> Unit,
    onPlayUserTake: () -> Unit,
    onCompareSeq: (referenceFirst: Boolean) -> Unit,
    onStopAudio: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val refPath = word.referenceAudioPath
    val userPath = selectedUserTake?.filePath ?: word.userAudioPath
    val hasNativeRef = !refPath.isNullOrBlank()
    val hasUserAudio = !userPath.isNullOrBlank()

    var refWave by remember(refPath) { mutableStateOf(AudioWaveformSummary()) }
    var userWave by remember(userPath) { mutableStateOf(AudioWaveformSummary()) }

    LaunchedEffect(refPath) {
        refWave = AudioWaveformExtractor.extract(refPath, barCount = 28)
    }
    LaunchedEffect(userPath) {
        userWave = AudioWaveformExtractor.extract(userPath, barCount = 28)
    }

    val isPlayingRef = playbackState.isPlaying && (
        playbackState.activeKey == "ref_${word.id}" ||
            playbackState.activeKey == "cmp_ref_${word.id}" ||
            playbackState.activeKey == "cmp_tts_${word.id}" ||
            playbackState.activeKey?.startsWith("tts_${word.id}") == true
        )
    val isPlayingUser = playbackState.isPlaying && (
        playbackState.activeKey == "cmp_usr_${word.id}" ||
            playbackState.activeKey == "rec_${word.id}" ||
            (selectedUserTake != null && playbackState.activeKey == "take_${selectedUserTake.id}")
        )

    val refProgress = when {
        isPlayingRef && playbackState.durationMs > 0L ->
            (playbackState.positionMs.toFloat() / playbackState.durationMs.toFloat()).coerceIn(0f, 1f)
        isPlayingRef -> 0.5f
        else -> 0f
    }
    val userProgress = when {
        isPlayingUser && playbackState.durationMs > 0L ->
            (playbackState.positionMs.toFloat() / playbackState.durationMs.toFloat()).coerceIn(0f, 1f)
        isPlayingUser -> 0.5f
        else -> 0f
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 2.dp,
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Filled.CompareArrows, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(
                        text = "مقایسه صوتی A / B",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    )
                }
                if (hasNativeRef && hasUserAudio && refWave.durationMs > 0L && userWave.durationMs > 0L) {
                    val diffPct = ((abs(userWave.durationMs - refWave.durationMs).toFloat() / refWave.durationMs.toFloat()) * 100f).toInt()
                    val (label, bg, fg) = when {
                        diffPct <= 22 -> Triple("زمان‌بندی نزدیک", SuccessJade.copy(alpha = 0.14f), SuccessJade)
                        userWave.durationMs > refWave.durationMs -> Triple("کمی کشیده‌تر", MaterialTheme.colorScheme.tertiaryContainer, MaterialTheme.colorScheme.onTertiaryContainer)
                        else -> Triple("کمی سریع‌تر", MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
                    }
                    SmallStatusPill(text = label, containerColor = bg, contentColor = fg)
                }
            }

            // Track A: Reference
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = if (isPlayingRef) SuccessJade.copy(alpha = 0.10f) else MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, if (isPlayingRef) SuccessJade else MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    IconButton(onClick = onPlayReference, modifier = Modifier.testTag("ab_play_ref")) {
                        Icon(
                            imageVector = if (isPlayingRef) Icons.Filled.GraphicEq else Icons.Filled.PlayArrow,
                            contentDescription = "پخش مرجع",
                            tint = if (hasNativeRef) SuccessJade else MaterialTheme.colorScheme.primary,
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = if (hasNativeRef) "A · تلفظ مرجع گویشور بومی" else "A · نمونه موقت ماشینی (TTS)",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (hasNativeRef) SuccessJade else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = if (refWave.durationMs > 0L) AudioWaveformExtractor.formatDurationMs(refWave.durationMs) else "TTS",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (hasNativeRef && refWave.bars.isNotEmpty()) {
                            WaveformBarsCanvas(
                                bars = refWave.bars,
                                progressFraction = refProgress,
                                activeColor = SuccessJade,
                                inactiveColor = SuccessJade.copy(alpha = 0.28f),
                                modifier = Modifier.fillMaxWidth().height(28.dp),
                            )
                        } else {
                            Text(
                                text = "برای مقایسه موج صدا، فایل MP3/WAV/M4A گویشور بومی را اضافه کنید.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            // Track B: User Take
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = if (isPlayingUser) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                else MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, if (isPlayingUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    IconButton(
                        onClick = onPlayUserTake,
                        enabled = hasUserAudio,
                        modifier = Modifier.testTag("ab_play_user"),
                    ) {
                        Icon(
                            imageVector = if (isPlayingUser) Icons.Filled.GraphicEq else Icons.Filled.PlayArrow,
                            contentDescription = "پخش ضبط شما",
                            tint = if (hasUserAudio) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = if (hasUserAudio) "B · ${selectedUserTake?.label ?: "ضبط اخیر شما"}" else "B · هنوز صدایی ضبط نشده",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (hasUserAudio) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (userWave.durationMs > 0L) {
                                Text(
                                    text = AudioWaveformExtractor.formatDurationMs(userWave.durationMs),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        if (hasUserAudio && userWave.bars.isNotEmpty()) {
                            WaveformBarsCanvas(
                                bars = userWave.bars,
                                progressFraction = userProgress,
                                activeColor = MaterialTheme.colorScheme.primary,
                                inactiveColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                                modifier = Modifier.fillMaxWidth().height(28.dp),
                            )
                        } else {
                            Text(
                                text = "دکمه «ضبط صدای من» را بزنید تا تلفظ شما در این بخش مقایسه شود.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            // Active sequence progress
            if (playbackState.sequenceTotal > 0 && playbackState.isPlaying) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = playbackState.sequenceLabel ?: "",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = "مرحله ${playbackState.sequenceIndex} از ${playbackState.sequenceTotal}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    val stepFrac = if (playbackState.durationMs > 0L) {
                        ((playbackState.sequenceIndex - 1) + (playbackState.positionMs.toFloat() / playbackState.durationMs.toFloat())) / playbackState.sequenceTotal.toFloat()
                    } else {
                        playbackState.sequenceIndex.toFloat() / playbackState.sequenceTotal.toFloat()
                    }
                    LinearProgressIndicator(
                        progress = { stepFrac.coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp)),
                    )
                }
            }

            // Pause gap & Loop controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("مکث:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FilterChip(
                    selected = pauseGapMs == 400L,
                    onClick = { onSelectPauseGap(400L) },
                    label = { Text("۰.۴ ث") },
                )
                FilterChip(
                    selected = pauseGapMs == 850L,
                    onClick = { onSelectPauseGap(850L) },
                    label = { Text("۰.۸ ث") },
                )
                Spacer(modifier = Modifier.weight(1f))
                FilterChip(
                    selected = playbackState.isLooping,
                    onClick = onToggleLoop,
                    leadingIcon = { Icon(Icons.Filled.Repeat, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("تکرار") },
                )
            }

            // Sequential Compare Buttons
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { onCompareSeq(true) },
                    enabled = hasUserAudio,
                    modifier = Modifier.weight(1f).testTag("ab_compare_ref_first"),
                ) {
                    Icon(Icons.Filled.CompareArrows, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("مرجع ← شما")
                }
                OutlinedButton(
                    onClick = { onCompareSeq(false) },
                    enabled = hasUserAudio,
                    modifier = Modifier.weight(1f).testTag("ab_compare_user_first"),
                ) {
                    Text("شما ← مرجع")
                }
            }
            if (playbackState.isPlaying) {
                OutlinedButton(
                    onClick = onStopAudio,
                    modifier = Modifier.fillMaxWidth().testTag("ab_stop_btn"),
                ) {
                    Icon(Icons.Filled.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("توقف پخش")
                }
            }
        }
    }
}

@Composable
fun SearchableWordPickerDialog(
    words: List<VocabWordEntity>,
    selectedWordId: Long?,
    onSelect: (VocabWordEntity) -> Unit,
    onDismiss: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(words, query) {
        SmartSearchEngine.searchAndSort(
            words = words,
            rawQuery = query,
            scope = DictionarySearchScope.ALL,
            sortOrder = DictionarySortOrder.RELEVANCE,
            category = WordCategory.ALL,
            partOfSpeechFilter = "همه",
            onlyFavorites = false,
            onlyRecorded = false,
            onlyDifficult = false,
            onlyPending = false,
        ).map { it.word }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 28.dp),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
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
                    Text(
                        text = "انتخاب واژه (${filtered.size})",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "بستن")
                    }
                }
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("جست‌وجو در همه واژگان خوری...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("studio_picker_search"),
                )
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().height(380.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(filtered, key = { it.id }) { w ->
                        val isSelected = w.id == selectedWordId
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                            else MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.small)
                                .clickable {
                                    onSelect(w)
                                    onDismiss()
                                }
                                .testTag("studio_pick_word_${w.id}"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            text = w.khuriScript,
                                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                                        )
                                        PhoneticPill(text = w.khuriLatin)
                                    }
                                    Text(
                                        text = w.persianMeaning,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    if (!w.referenceAudioPath.isNullOrBlank()) {
                                        Icon(
                                            imageVector = Icons.Filled.VolumeUp,
                                            contentDescription = "دارای مرجع بومی",
                                            tint = SuccessJade,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                    if (!w.userAudioPath.isNullOrBlank()) {
                                        Icon(
                                            imageVector = Icons.Filled.Mic,
                                            contentDescription = "دارای ضبط کاربر",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
