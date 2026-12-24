package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarOutline
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.audio.AudioPlaybackState
import com.example.audio.RecordingState
import com.example.data.model.VocabWordEntity
import com.example.data.model.VoiceTakeEntity
import com.example.ui.components.AudioComparisonDeck
import com.example.ui.components.LiveRecordingPanel
import com.example.ui.components.PhoneticPill
import com.example.ui.components.SearchableWordPickerDialog
import com.example.ui.components.SmallStatusPill
import com.example.ui.theme.SuccessJade

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AudioStudioScreen(
    words: List<VocabWordEntity>,
    voiceTakes: List<VoiceTakeEntity>,
    playbackState: AudioPlaybackState,
    recordingState: RecordingState,
    initialWordId: Long? = null,
    onBack: () -> Unit,
    onSetSpeed: (Float) -> Unit,
    onToggleLoop: () -> Unit,
    onPlayReference: (VocabWordEntity) -> Unit,
    onPlayUserRecording: (VocabWordEntity) -> Unit,
    onCompare: (VocabWordEntity, String?, Boolean, Long) -> Unit,
    onStopAudio: () -> Unit,
    onStartRecording: (Long) -> Unit,
    onStopRecording: (Long, String, Boolean) -> Unit,
    onCancelRecording: () -> Unit,
    onImportAudio: (Long, Uri, String, Boolean) -> Unit,
    onPlayTake: (VoiceTakeEntity) -> Unit,
    onSetAsReference: (VoiceTakeEntity) -> Unit,
    onDeleteTake: (VoiceTakeEntity) -> Unit,
    onNotify: (String) -> Unit,
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    var selectedWordId by remember(initialWordId) { mutableStateOf(initialWordId ?: words.firstOrNull()?.id ?: 0L) }
    val selectedWord = words.firstOrNull { it.id == selectedWordId } ?: words.firstOrNull()
    var showWordPicker by remember { mutableStateOf(false) }
    var importAsReference by remember { mutableStateOf(false) }
    var pauseGapMs by remember { mutableLongStateOf(400L) }
    var selectedCompareTakeId by remember(selectedWord?.id) { mutableStateOf<Long?>(null) }

    val takesForWord = remember(voiceTakes, selectedWord?.id) {
        if (selectedWord == null) emptyList() else voiceTakes.filter { it.wordId == selectedWord.id }
    }
    val selectedUserTake = remember(takesForWord, selectedCompareTakeId) {
        takesForWord.firstOrNull { !it.isReference && it.id == selectedCompareTakeId }
            ?: takesForWord.firstOrNull { !it.isReference }
    }

    val micLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted && selectedWord != null) {
            onStartRecording(selectedWord.id)
        } else {
            onNotify("برای ضبط تلفظ، مجوز میکروفون لازم است.")
        }
    }

    val audioPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null && selectedWord != null) {
            onImportAudio(
                selectedWord.id,
                uri,
                if (importAsReference) "مرجع گویشور بومی" else "فایل تلفظ کاربر",
                importAsReference,
            )
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("استودیو تلفظ و مقایسه", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("audio_studio_back")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "بازگشت")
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
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Native speaker honesty banner
            item {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                        Text(
                            text = "تلفظ ماشینی (TTS) هرگز جایگزین صدای واقعی گویشور خوری نمی‌شود. فایل‌های MP3، WAV یا M4A گویشور بومی را وارد کنید و به‌عنوان «تلفظ مرجع» علامت بزنید تا مقایسه موج صدا و زمان‌بندی دقیق‌تر شود.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                }
            }

            // Searchable Word Selector Card (covers all dictionary words)
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    tonalElevation = 1.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.large)
                        .clickable { showWordPicker = true }
                        .testTag("studio_word_picker"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = "جست‌وجو و تغییر واژه",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "واژه انتخاب‌شده (${words.size} واژه در دسترس)",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (selectedWord != null) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = selectedWord.khuriScript,
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    )
                                    PhoneticPill(text = selectedWord.khuriLatin)
                                }
                                Text(
                                    text = selectedWord.persianMeaning,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            } else {
                                Text("واژه‌ای موجود نیست", style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                        SmallStatusPill(
                            text = "تغییر واژه",
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
            }

            if (selectedWord != null) {
                // Playback Speed Row
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("سرعت پخش:", style = MaterialTheme.typography.labelLarge)
                        listOf(0.75f to "۰.۷۵×", 1.0f to "۱×", 1.25f to "۱.۲۵×").forEach { (spd, label) ->
                            FilterChip(
                                selected = playbackState.playbackSpeed == spd,
                                onClick = { onSetSpeed(spd) },
                                label = { Text(label) },
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        SmallStatusPill(
                            text = if (!selectedWord.referenceAudioPath.isNullOrBlank()) "مرجع بومی" else "نمونه موقت TTS",
                            containerColor = if (!selectedWord.referenceAudioPath.isNullOrBlank())
                                SuccessJade.copy(alpha = 0.16f) else MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = if (!selectedWord.referenceAudioPath.isNullOrBlank())
                                SuccessJade else MaterialTheme.colorScheme.onTertiaryContainer,
                        )
                    }
                }

                // Studio A/B Comparison Deck
                item {
                    AudioComparisonDeck(
                        word = selectedWord,
                        selectedUserTake = selectedUserTake,
                        playbackState = playbackState,
                        pauseGapMs = pauseGapMs,
                        onSelectPauseGap = { pauseGapMs = it },
                        onToggleLoop = onToggleLoop,
                        onPlayReference = { onPlayReference(selectedWord) },
                        onPlayUserTake = {
                            if (selectedUserTake != null) {
                                onPlayTake(selectedUserTake)
                            } else {
                                onPlayUserRecording(selectedWord)
                            }
                        },
                        onCompareSeq = { refFirst ->
                            val targetPath = selectedUserTake?.filePath ?: selectedWord.userAudioPath
                            onCompare(selectedWord, targetPath, refFirst, pauseGapMs)
                        },
                        onStopAudio = onStopAudio,
                    )
                }

                // Live Recording Panel or Record / Import Controls
                item {
                    val isRecordingThis = recordingState.isRecording && recordingState.activeWordId == selectedWord.id
                    if (isRecordingThis) {
                        LiveRecordingPanel(
                            recordingState = recordingState,
                            onStopAndSave = {
                                onStopRecording(selectedWord.id, "ضبط کاربر (${takesForWord.size + 1})", false)
                            },
                            onCancel = onCancelRecording,
                        )
                    } else {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    text = "ضبط یا افزودن فایل صوتی جدید",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Button(
                                        onClick = {
                                            val ok = ContextCompat.checkSelfPermission(
                                                context,
                                                Manifest.permission.RECORD_AUDIO,
                                            ) == PackageManager.PERMISSION_GRANTED
                                            if (ok) onStartRecording(selectedWord.id)
                                            else micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        },
                                        modifier = Modifier.weight(1f).testTag("studio_record_btn"),
                                    ) {
                                        Icon(Icons.Filled.Mic, contentDescription = null)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("ضبط صدای من")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            importAsReference = false
                                            audioPicker.launch(arrayOf("audio/mpeg", "audio/wav", "audio/x-wav", "audio/mp4", "audio/m4a", "audio/*"))
                                        },
                                        modifier = Modifier.weight(1f).testTag("studio_import_user"),
                                    ) {
                                        Icon(Icons.Filled.UploadFile, contentDescription = null)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("افزودن فایل")
                                    }
                                }
                                OutlinedButton(
                                    onClick = {
                                        importAsReference = true
                                        audioPicker.launch(arrayOf("audio/mpeg", "audio/wav", "audio/x-wav", "audio/mp4", "audio/m4a", "audio/*"))
                                    },
                                    modifier = Modifier.fillMaxWidth().testTag("studio_import_native_ref"),
                                ) {
                                    Icon(Icons.Filled.Star, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("بارگذاری صدای واقعی گویشور بومی (MP3 / WAV / M4A)")
                                }
                            }
                        }
                    }
                }

                // List of saved voice takes for this word
                item {
                    Text(
                        text = "تلفظ‌های ذخیره‌شده برای این واژه (${takesForWord.size})",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    )
                }

                if (takesForWord.isEmpty()) {
                    item {
                        Text(
                            text = "هنوز هیچ فایل صوتی برای این واژه ضبط یا وارد نشده است.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    items(takesForWord, key = { it.id }) { take ->
                        val isSelectedCompare = !take.isReference && selectedUserTake?.id == take.id
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = when {
                                isSelectedCompare -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                                else -> MaterialTheme.colorScheme.surface
                            },
                            border = BorderStroke(
                                1.dp,
                                when {
                                    take.isReference -> SuccessJade
                                    isSelectedCompare -> MaterialTheme.colorScheme.primary
                                    else -> MaterialTheme.colorScheme.outlineVariant
                                },
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                IconButton(
                                    onClick = { onPlayTake(take) },
                                    modifier = Modifier.testTag("studio_play_take_${take.id}"),
                                ) {
                                    Icon(
                                        imageVector = if (playbackState.activeKey == "take_${take.id}") Icons.Filled.GraphicEq else Icons.Filled.PlayArrow,
                                        contentDescription = "پخش تلفظ",
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = take.label,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        if (take.isReference) {
                                            SmallStatusPill("مرجع اصلی", SuccessJade.copy(alpha = 0.16f), SuccessJade)
                                        }
                                        if (isSelectedCompare) {
                                            SmallStatusPill(
                                                "انتخاب در B",
                                                MaterialTheme.colorScheme.primaryContainer,
                                                MaterialTheme.colorScheme.onPrimaryContainer,
                                            )
                                        }
                                        if (take.isPendingApproval) {
                                            SmallStatusPill(
                                                "در صف بررسی",
                                                MaterialTheme.colorScheme.tertiaryContainer,
                                                MaterialTheme.colorScheme.onTertiaryContainer,
                                            )
                                        }
                                    }
                                }
                                if (!take.isReference) {
                                    IconButton(
                                        onClick = {
                                            selectedCompareTakeId = take.id
                                            onCompare(selectedWord, take.filePath, true, pauseGapMs)
                                        },
                                        modifier = Modifier.testTag("studio_compare_take_${take.id}"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.CompareArrows,
                                            contentDescription = "مقایسه این ضبط با مرجع",
                                            tint = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { onSetAsReference(take) },
                                    modifier = Modifier.testTag("studio_ref_take_${take.id}"),
                                ) {
                                    Icon(
                                        imageVector = if (take.isReference) Icons.Filled.Star else Icons.Filled.StarOutline,
                                        contentDescription = "انتخاب به‌عنوان مرجع",
                                        tint = if (take.isReference) SuccessJade else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteTake(take) },
                                    modifier = Modifier.testTag("studio_delete_take_${take.id}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Delete,
                                        contentDescription = "حذف صدا",
                                        tint = MaterialTheme.colorScheme.error,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showWordPicker) {
        SearchableWordPickerDialog(
            words = words,
            selectedWordId = selectedWord?.id,
            onSelect = { chosen ->
                selectedWordId = chosen.id
                selectedCompareTakeId = null
            },
            onDismiss = { showWordPicker = false },
        )
    }
}
