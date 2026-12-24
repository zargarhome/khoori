package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarOutline
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.example.ui.components.PhoneticPill
import com.example.ui.components.SmallStatusPill
import com.example.ui.theme.SuccessJade

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AudioStudioScreen(
    words: List<VocabWordEntity>,
    voiceTakes: List<VoiceTakeEntity>,
    playbackState: AudioPlaybackState,
    recordingState: RecordingState,
    onBack: () -> Unit,
    onSetSpeed: (Float) -> Unit,
    onToggleLoop: () -> Unit,
    onPlayReference: (VocabWordEntity) -> Unit,
    onCompare: (VocabWordEntity, String?) -> Unit,
    onStopAudio: () -> Unit,
    onStartRecording: (Long) -> Unit,
    onStopRecording: (Long, String, Boolean) -> Unit,
    onImportAudio: (Long, Uri, String, Boolean) -> Unit,
    onPlayTake: (VoiceTakeEntity) -> Unit,
    onSetAsReference: (VoiceTakeEntity) -> Unit,
    onDeleteTake: (VoiceTakeEntity) -> Unit,
    onNotify: (String) -> Unit,
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    var selectedWordId by remember(words) { mutableStateOf(words.firstOrNull()?.id ?: 0L) }
    val selectedWord = words.firstOrNull { it.id == selectedWordId } ?: words.firstOrNull()
    var wordDropdownOpen by remember { mutableStateOf(false) }
    var importAsReference by remember { mutableStateOf(false) }

    val takesForWord = remember(voiceTakes, selectedWord?.id) {
        if (selectedWord == null) emptyList() else voiceTakes.filter { it.wordId == selectedWord.id }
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
                            text = "تلفظ ماشینی (TTS) هرگز جایگزین صدای واقعی گویشور خوری نمی‌شود. فایل‌های MP3، WAV یا M4A گویشور بومی را وارد کنید و به‌عنوان «تلفظ مرجع» علامت بزنید تا تمرین مقایسه دقیق‌تر شود.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                }
            }

            // Word picker
            item {
                ExposedDropdownMenuBox(
                    expanded = wordDropdownOpen,
                    onExpandedChange = { wordDropdownOpen = it },
                ) {
                    OutlinedTextField(
                        value = selectedWord?.let { "${it.khuriScript} — ${it.persianMeaning}" } ?: "واژه‌ای موجود نیست",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("انتخاب واژه برای تمرین و ضبط") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = wordDropdownOpen) },
                        modifier = Modifier.menuAnchor().fillMaxWidth().testTag("studio_word_picker"),
                    )
                    ExposedDropdownMenu(
                        expanded = wordDropdownOpen,
                        onDismissRequest = { wordDropdownOpen = false },
                    ) {
                        words.take(40).forEach { w ->
                            DropdownMenuItem(
                                text = {
                                    Text("${w.khuriScript} (${w.khuriLatin}) — ${w.persianMeaning}", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                },
                                onClick = {
                                    selectedWordId = w.id
                                    wordDropdownOpen = false
                                },
                            )
                        }
                    }
                }
            }

            if (selectedWord != null) {
                // Active Word Card + Playback Speed & Repeat
                item {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        tonalElevation = 2.dp,
                        modifier = Modifier.fillMaxWidth(),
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
                                Column {
                                    Text(
                                        text = selectedWord.khuriScript,
                                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    PhoneticPill(text = selectedWord.khuriLatin)
                                }
                                SmallStatusPill(
                                    text = if (!selectedWord.referenceAudioPath.isNullOrBlank()) "دارای مرجع بومی" else "نمونه موقت TTS",
                                    containerColor = if (!selectedWord.referenceAudioPath.isNullOrBlank())
                                        SuccessJade.copy(alpha = 0.16f) else MaterialTheme.colorScheme.tertiaryContainer,
                                    contentColor = if (!selectedWord.referenceAudioPath.isNullOrBlank())
                                        SuccessJade else MaterialTheme.colorScheme.onTertiaryContainer,
                                )
                            }
                            Text(
                                text = selectedWord.persianMeaning,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            if (playbackState.sequenceLabel != null) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(10.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        Text(playbackState.sequenceLabel, style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                            }

                            // Speed & Repeat controls
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("سرعت:", style = MaterialTheme.typography.labelLarge)
                                listOf(0.75f to "۰.۷۵×", 1.0f to "۱×", 1.25f to "۱.۲۵×").forEach { (spd, label) ->
                                    FilterChip(
                                        selected = playbackState.playbackSpeed == spd,
                                        onClick = { onSetSpeed(spd) },
                                        label = { Text(label) },
                                    )
                                }
                                Spacer(modifier = Modifier.weight(1f))
                                FilterChip(
                                    selected = playbackState.isLooping,
                                    onClick = onToggleLoop,
                                    leadingIcon = { Icon(Icons.Filled.Repeat, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                    label = { Text("تکرار") },
                                )
                            }

                            // Action buttons
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Button(
                                    onClick = { onPlayReference(selectedWord) },
                                    modifier = Modifier.weight(1f).testTag("studio_play_ref"),
                                ) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("پخش مرجع")
                                }
                                OutlinedButton(
                                    onClick = {
                                        val latestUserTake = takesForWord.firstOrNull { !it.isReference }?.filePath
                                            ?: selectedWord.userAudioPath
                                        onCompare(selectedWord, latestUserTake)
                                    },
                                    modifier = Modifier.weight(1f).testTag("studio_compare_seq"),
                                ) {
                                    Icon(Icons.Filled.CompareArrows, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("مقایسه پیاپی")
                                }
                            }
                            if (playbackState.isPlaying) {
                                OutlinedButton(
                                    onClick = onStopAudio,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Icon(Icons.Filled.Stop, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("توقف پخش")
                                }
                            }
                        }
                    }
                }

                // Record & Import Controls
                item {
                    val isRecordingThis = recordingState.isRecording && recordingState.activeWordId == selectedWord.id
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text("ضبط یا افزودن فایل صوتی جدید", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = {
                                        if (isRecordingThis) {
                                            onStopRecording(selectedWord.id, "ضبط کاربر (${takesForWord.size + 1})", false)
                                        } else {
                                            val ok = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                            if (ok) onStartRecording(selectedWord.id)
                                            else micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        }
                                    },
                                    colors = if (isRecordingThis) ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                                    else ButtonDefaults.buttonColors(),
                                    modifier = Modifier.weight(1f).testTag("studio_record_btn"),
                                ) {
                                    Icon(if (isRecordingThis) Icons.Filled.Stop else Icons.Filled.Mic, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (isRecordingThis) "توقف و ذخیره" else "ضبط صدای من")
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
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                1.dp,
                                if (take.isReference) SuccessJade else MaterialTheme.colorScheme.outlineVariant,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                IconButton(onClick = { onPlayTake(take) }) {
                                    Icon(
                                        imageVector = if (playbackState.activeKey == "take_${take.id}") Icons.Filled.GraphicEq else Icons.Filled.PlayArrow,
                                        contentDescription = "پخش",
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(take.label, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        if (take.isReference) {
                                            SmallStatusPill("مرجع اصلی", SuccessJade.copy(alpha = 0.16f), SuccessJade)
                                        }
                                        if (take.isPendingApproval) {
                                            SmallStatusPill("در صف بررسی", MaterialTheme.colorScheme.tertiaryContainer, MaterialTheme.colorScheme.onTertiaryContainer)
                                        }
                                    }
                                }
                                IconButton(onClick = { onSetAsReference(take) }) {
                                    Icon(
                                        imageVector = if (take.isReference) Icons.Filled.Star else Icons.Filled.StarOutline,
                                        contentDescription = "انتخاب به‌عنوان مرجع",
                                        tint = if (take.isReference) SuccessJade else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                IconButton(onClick = { onDeleteTake(take) }) {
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
}
