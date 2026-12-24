package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PriorityHigh
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarOutline
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.audio.AudioPlaybackState
import com.example.audio.RecordingState
import com.example.data.model.StoryEntity
import com.example.data.model.VocabWordEntity
import com.example.data.model.VoiceTakeEntity
import com.example.data.model.WordCategory
import com.example.ui.components.AddEditWordDialog
import com.example.ui.components.AudioComparisonDeck
import com.example.ui.components.LiveRecordingPanel
import com.example.ui.components.LtrPhoneticText
import com.example.ui.components.MasteryBadge
import com.example.ui.components.PhoneticPill
import com.example.ui.components.RetentionGaugeRing
import com.example.ui.components.SmallStatusPill
import com.example.ui.theme.SuccessJade
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WordDetailScreen(
    word: VocabWordEntity,
    stories: List<StoryEntity>,
    voiceTakes: List<VoiceTakeEntity>,
    playbackState: AudioPlaybackState,
    recordingState: RecordingState,
    onBack: () -> Unit,
    onToggleFavorite: (VocabWordEntity) -> Unit,
    onToggleDifficult: (VocabWordEntity) -> Unit,
    onUpdateWord: (VocabWordEntity) -> Unit,
    onDeleteWord: (VocabWordEntity) -> Unit,
    onAttachImage: (Long, Uri) -> Unit,
    onRemoveImage: (Long) -> Unit,
    onPlayReference: (VocabWordEntity, Boolean) -> Unit,
    onPlayUserRecording: (VocabWordEntity) -> Unit,
    onPlayTake: (VoiceTakeEntity) -> Unit,
    onCompare: (VocabWordEntity, String?, Boolean, Long) -> Unit,
    onSetSpeed: (Float) -> Unit,
    onToggleLoop: () -> Unit,
    onStopAudio: () -> Unit,
    onStartRecording: (Long) -> Unit,
    onStopRecording: (Long, String, Boolean) -> Unit,
    onCancelRecording: () -> Unit,
    onSetTakeAsReference: (VoiceTakeEntity) -> Unit,
    onDeleteTake: (VoiceTakeEntity) -> Unit,
    onImportAudio: (Long, Uri, String, Boolean) -> Unit,
    onOpenStory: (String) -> Unit,
    onOpenInAudioStudio: (Long) -> Unit,
    onNotify: (String) -> Unit,
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    var showEditDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var importAsRef by remember { mutableStateOf(false) }
    var pauseGapMs by remember { mutableLongStateOf(400L) }
    var selectedCompareTakeId by remember(word.id) { mutableStateOf<Long?>(null) }

    val wordTakes = remember(voiceTakes, word.id) { voiceTakes.filter { it.wordId == word.id } }
    val selectedUserTake = remember(wordTakes, selectedCompareTakeId) {
        wordTakes.firstOrNull { !it.isReference && it.id == selectedCompareTakeId }
            ?: wordTakes.firstOrNull { !it.isReference }
    }
    val linkedStory = remember(stories, word.storyId) { stories.firstOrNull { it.id == word.storyId } }

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onAttachImage(word.id, uri)
    }

    val audioPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onImportAudio(
                word.id,
                uri,
                if (importAsRef) "مرجع گویشور بومی" else "فایل تلفظ کاربر",
                importAsRef,
            )
        }
    }

    val micPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onStartRecording(word.id)
        else onNotify("برای ضبط صدا، مجوز میکروفون نیاز است.")
    }

    val isRecordingThis = recordingState.isRecording && recordingState.activeWordId == word.id

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(word.khuriScript, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("detail_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "بازگشت")
                    }
                },
                actions = {
                    IconButton(onClick = { onToggleDifficult(word) }, modifier = Modifier.testTag("detail_difficult_btn")) {
                        Icon(
                            imageVector = Icons.Filled.PriorityHigh,
                            contentDescription = "نشانه‌گذاری دشوار",
                            tint = if (word.isDifficult) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = { onToggleFavorite(word) }, modifier = Modifier.testTag("detail_favorite_btn")) {
                        Icon(
                            imageVector = if (word.isFavorite) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                            contentDescription = "نشان کردن",
                            tint = if (word.isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = { showEditDialog = true }, modifier = Modifier.testTag("detail_edit_btn")) {
                        Icon(Icons.Filled.Edit, contentDescription = "ویرایش واژه")
                    }
                    IconButton(onClick = { showDeleteConfirm = true }, modifier = Modifier.testTag("detail_delete_btn")) {
                        Icon(Icons.Filled.Delete, contentDescription = "حذف واژه", tint = MaterialTheme.colorScheme.error)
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
            // Hero Word Header Card + Word Image Picker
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
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (!word.imagePath.isNullOrBlank() && File(word.imagePath).exists()) {
                            AsyncImage(
                                model = File(word.imagePath),
                                contentDescription = word.khuriScript,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(170.dp)
                                    .clip(RoundedCornerShape(14.dp)),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = word.khuriScript,
                                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    PhoneticPill(text = word.khuriLatin)
                                    SmallStatusPill(
                                        text = word.partOfSpeech,
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = word.persianMeaning,
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            RetentionGaugeRing(percent = word.retentionPercent, size = 76.dp, strokeWidth = 8.dp)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            MasteryBadge(word.masteryLevel)
                            SmallStatusPill(
                                text = WordCategory.fromId(word.categoryId).labelFa,
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                            SmallStatusPill(
                                text = word.verificationNote,
                                containerColor = if (word.isPendingApproval) MaterialTheme.colorScheme.tertiaryContainer else SuccessJade.copy(alpha = 0.14f),
                                contentColor = if (word.isPendingApproval) MaterialTheme.colorScheme.onTertiaryContainer else SuccessJade,
                            )
                        }
                        // Photo Picker buttons (zero storage permission)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                                modifier = Modifier.weight(1f).testTag("detail_pick_image_btn"),
                            ) {
                                Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (word.imagePath.isNullOrBlank()) "افزودن تصویر واژه" else "تغییر تصویر")
                            }
                            if (!word.imagePath.isNullOrBlank()) {
                                TextButton(onClick = { onRemoveImage(word.id) }) {
                                    Text("حذف تصویر", color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }

            // Pronunciation & Comparison Studio Card
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "تلفظ، ضبط صدا و مقایسه",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        )
                        TextButton(
                            onClick = { onOpenInAudioStudio(word.id) },
                            modifier = Modifier.testTag("detail_open_studio_btn"),
                        ) {
                            Text("باز کردن در استودیو صوتی")
                        }
                    }
                    if (word.pronunciationHint.isNotBlank()) {
                        Text(
                            text = "راهنمای تلفظ: ${word.pronunciationHint}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (word.referenceAudioPath.isNullOrBlank()) {
                        Text(
                            text = "توجه: صدای مرجع فعلی نمونه ماشینی (TTS) است و جایگزین صدای گویشور بومی نیست. فایل صوتی واقعی MP3/WAV/M4A را می‌توانید اضافه کنید.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("سرعت:", style = MaterialTheme.typography.labelLarge)
                        listOf(0.75f to "۰.۷۵×", 1.0f to "۱×", 1.25f to "۱.۲۵×").forEach { (spd, lbl) ->
                            FilterChip(
                                selected = playbackState.playbackSpeed == spd,
                                onClick = { onSetSpeed(spd) },
                                label = { Text(lbl) },
                            )
                        }
                    }
                    AudioComparisonDeck(
                        word = word,
                        selectedUserTake = selectedUserTake,
                        playbackState = playbackState,
                        pauseGapMs = pauseGapMs,
                        onSelectPauseGap = { pauseGapMs = it },
                        onToggleLoop = onToggleLoop,
                        onPlayReference = { onPlayReference(word, false) },
                        onPlayUserTake = {
                            if (selectedUserTake != null) {
                                onPlayTake(selectedUserTake)
                            } else {
                                onPlayUserRecording(word)
                            }
                        },
                        onCompareSeq = { refFirst ->
                            val userTakePath = selectedUserTake?.filePath ?: word.userAudioPath
                            onCompare(word, userTakePath, refFirst, pauseGapMs)
                        },
                        onStopAudio = onStopAudio,
                    )
                    if (isRecordingThis) {
                        LiveRecordingPanel(
                            recordingState = recordingState,
                            onStopAndSave = {
                                onStopRecording(word.id, "ضبط کاربر (${wordTakes.size + 1})", false)
                            },
                            onCancel = onCancelRecording,
                        )
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    val ok = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.RECORD_AUDIO,
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (ok) onStartRecording(word.id)
                                    else micPermission.launch(Manifest.permission.RECORD_AUDIO)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                                modifier = Modifier.weight(1f).testTag("detail_record_btn"),
                            ) {
                                Icon(Icons.Filled.Mic, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("ضبط صدای من")
                            }
                            OutlinedButton(
                                onClick = {
                                    importAsRef = false
                                    audioPicker.launch(arrayOf("audio/*"))
                                },
                                modifier = Modifier.weight(1f).testTag("detail_import_audio_btn"),
                            ) {
                                Icon(Icons.Filled.UploadFile, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("فایل صوتی")
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                importAsRef = true
                                audioPicker.launch(arrayOf("audio/*"))
                            },
                            modifier = Modifier.fillMaxWidth().testTag("detail_import_ref_btn"),
                        ) {
                            Icon(Icons.Filled.Star, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("ثبت فایل گویشور بومی به‌عنوان مرجع")
                        }
                    }
                }
            }

            // Multiple Voice Takes List
            if (wordTakes.isNotEmpty()) {
                item {
                    Text(
                        text = "نسخه‌های صوتی ذخیره‌شده (${wordTakes.size})",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    )
                }
                items(wordTakes, key = { it.id }) { take ->
                    val isSelectedCompare = !take.isReference && selectedUserTake?.id == take.id
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = if (isSelectedCompare) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                        else MaterialTheme.colorScheme.surface,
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
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconButton(
                                onClick = { onPlayTake(take) },
                                modifier = Modifier.testTag("detail_play_take_${take.id}"),
                            ) {
                                Icon(
                                    imageVector = if (playbackState.activeKey == "take_${take.id}") Icons.Filled.GraphicEq else Icons.Filled.PlayArrow,
                                    contentDescription = "پخش",
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(take.label, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                                when {
                                    take.isReference -> Text("مرجع گویشور بومی", style = MaterialTheme.typography.labelSmall, color = SuccessJade)
                                    isSelectedCompare -> Text("انتخاب‌شده برای مقایسه", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    take.isPendingApproval -> Text("در صف بررسی مدیر", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary)
                                }
                            }
                            if (!take.isReference) {
                                IconButton(
                                    onClick = {
                                        selectedCompareTakeId = take.id
                                        onCompare(word, take.filePath, true, pauseGapMs)
                                    },
                                    modifier = Modifier.testTag("detail_compare_take_${take.id}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CompareArrows,
                                        contentDescription = "مقایسه این ضبط با مرجع",
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                            IconButton(
                                onClick = { onSetTakeAsReference(take) },
                                modifier = Modifier.testTag("detail_ref_take_${take.id}"),
                            ) {
                                Icon(
                                    imageVector = if (take.isReference) Icons.Filled.Star else Icons.Filled.StarOutline,
                                    contentDescription = "تعیین به‌عنوان مرجع",
                                    tint = if (take.isReference) SuccessJade else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(
                                onClick = { onDeleteTake(take) },
                                modifier = Modifier.testTag("detail_delete_take_${take.id}"),
                            ) {
                                Icon(Icons.Filled.Delete, contentDescription = "حذف", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }

            // Example & Notes
            if (word.exampleKhuri.isNotBlank() || word.notes.isNotBlank()) {
                item {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            if (word.exampleKhuri.isNotBlank()) {
                                Text("نمونه در جمله", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        LtrPhoneticText(text = word.exampleKhuri, style = MaterialTheme.typography.bodyLarge)
                                        Text(word.examplePersian, style = MaterialTheme.typography.bodyMedium)
                                    }
                                }
                            }
                            if (word.notes.isNotBlank()) {
                                Text("توضیحات تکمیلی و منبع", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                                Text(word.notes, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (word.pdfReference.isNotBlank()) {
                                Text(
                                    text = "مرجع کتاب: ${word.pdfReference}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.secondary,
                                )
                            }
                        }
                    }
                }
            }

            // Linked Story card
            if (linkedStory != null) {
                item {
                    Surface(
                        onClick = { onOpenStory(linkedStory.id) },
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth().testTag("detail_story_link"),
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MenuBook,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.surface)
                                    .padding(10.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text("داستان مرتبط با این واژه", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                Text(linkedStory.titleFa, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                                Text(linkedStory.subtitleFa, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditDialog) {
        AddEditWordDialog(
            initialWord = word,
            stories = stories,
            onDismiss = { showEditDialog = false },
            onSave = { updated ->
                onUpdateWord(updated)
                showEditDialog = false
            },
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("حذف واژه") },
            text = { Text("آیا مطمئن هستید که می‌خواهید واژه «${word.khuriScript}» و فایل‌های صوتی آن را حذف کنید؟") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteWord(word)
                        onBack()
                    }
                ) {
                    Text("بله، حذف شود", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("انصراف") }
            },
        )
    }
}
