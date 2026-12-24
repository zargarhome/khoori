package com.example.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CustomGrammarLessonEntity
import com.example.data.model.StoryEntity
import com.example.data.model.VocabWordEntity
import com.example.data.model.VoiceTakeEntity
import com.example.ui.components.AddEditWordDialog
import com.example.ui.components.SmallStatusPill
import com.example.ui.theme.SuccessJade

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminScreen(
    words: List<VocabWordEntity>,
    stories: List<StoryEntity>,
    customLessons: List<CustomGrammarLessonEntity>,
    voiceTakes: List<VoiceTakeEntity>,
    onBack: () -> Unit,
    onSaveWord: (VocabWordEntity) -> Unit,
    onDeleteWord: (VocabWordEntity) -> Unit,
    onApproveWord: (Long) -> Unit,
    onSaveStory: (StoryEntity) -> Unit,
    onDeleteStory: (StoryEntity) -> Unit,
    onSaveGrammarLesson: (CustomGrammarLessonEntity) -> Unit,
    onDeleteGrammarLesson: (CustomGrammarLessonEntity) -> Unit,
    onPlayTake: (VoiceTakeEntity) -> Unit,
    onApproveTake: (VoiceTakeEntity) -> Unit,
    onDeleteTake: (VoiceTakeEntity) -> Unit,
    onExportJson: (Uri) -> Unit,
    onImportJson: (Uri) -> Unit,
    onExportCsv: (Uri) -> Unit,
    onImportCsv: (Uri) -> Unit,
) {
    BackHandler(onBack = onBack)

    var selectedTab by remember { mutableIntStateOf(0) }
    val pendingWords = remember(words) { words.filter { it.isPendingApproval } }
    val pendingTakes = remember(voiceTakes) { voiceTakes.filter { it.isPendingApproval } }
    val totalPending = pendingWords.size + pendingTakes.size
    val tabs = listOf("واژگان", "داستان و گرامر", "صف تأیید ($totalPending)", "ورود و خروج")

    var editingWord by remember { mutableStateOf<VocabWordEntity?>(null) }
    var showAddWord by remember { mutableStateOf(false) }
    var showAddStory by remember { mutableStateOf(false) }
    var showAddLesson by remember { mutableStateOf(false) }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> if (uri != null) onExportJson(uri) }

    val importJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) onImportJson(uri) }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri -> if (uri != null) onExportCsv(uri) }

    val importCsvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) onImportCsv(uri) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("پنل مدیریت محتوا", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "بازگشت")
                    }
                },
            )
        }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            TabRow(selectedTabIndex = selectedTab) {
                tabs.forEachIndexed { idx, title ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        modifier = Modifier.testTag("admin_tab_$idx"),
                    )
                }
            }

            when (selectedTab) {
                0 -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        item {
                            Button(
                                onClick = { showAddWord = true },
                                modifier = Modifier.fillMaxWidth().testTag("admin_add_word_btn"),
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("افزودن واژه جدید")
                            }
                        }
                        items(words.take(60), key = { it.id }) { w ->
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${w.khuriScript} (${w.khuriLatin})", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
                                        Text(w.persianMeaning, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    IconButton(onClick = { editingWord = w }) {
                                        Icon(Icons.Filled.Edit, contentDescription = "ویرایش")
                                    }
                                    IconButton(onClick = { onDeleteWord(w) }) {
                                        Icon(Icons.Filled.Delete, contentDescription = "حذف", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
                1 -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { showAddStory = true }, modifier = Modifier.weight(1f).testTag("admin_add_story_btn")) {
                                    Text("افزودن داستان")
                                }
                                OutlinedButton(onClick = { showAddLesson = true }, modifier = Modifier.weight(1f).testTag("admin_add_lesson_btn")) {
                                    Text("افزودن درس گرامر")
                                }
                            }
                        }
                        item {
                            Text("داستان‌ها (${stories.size})", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        }
                        items(stories, key = { it.id }) { st ->
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(st.titleFa, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
                                        Text(st.subtitleFa, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    IconButton(onClick = { onDeleteStory(st) }) {
                                        Icon(Icons.Filled.Delete, contentDescription = "حذف داستان", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                        item {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text("درس‌های گرامر و تلفظ تکمیلی (${customLessons.size})", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        }
                        items(customLessons, key = { it.id }) { lesson ->
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(lesson.titleFa, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
                                        SmallStatusPill(lesson.verificationStatus, MaterialTheme.colorScheme.tertiaryContainer, MaterialTheme.colorScheme.onTertiaryContainer)
                                    }
                                    IconButton(onClick = { onDeleteGrammarLesson(lesson) }) {
                                        Icon(Icons.Filled.Delete, contentDescription = "حذف درس", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
                2 -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (pendingWords.isEmpty() && pendingTakes.isEmpty()) {
                            item {
                                Text(
                                    "صف تأیید خالی است. همه واژگان و فایل‌های صوتی بررسی شده‌اند.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        if (pendingWords.isNotEmpty()) {
                            item {
                                Text("واژگان پیشنهادی در صف تأیید", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                            }
                            items(pendingWords, key = { "pw_${it.id}" }) { w ->
                                Surface(
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("${w.khuriScript} — ${w.persianMeaning}", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
                                            Text(w.verificationNote, style = MaterialTheme.typography.labelSmall)
                                        }
                                        IconButton(onClick = { onApproveWord(w.id) }) {
                                            Icon(Icons.Filled.Check, contentDescription = "تأیید واژه", tint = SuccessJade)
                                        }
                                        IconButton(onClick = { onDeleteWord(w) }) {
                                            Icon(Icons.Filled.Delete, contentDescription = "رد و حذف", tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }
                        if (pendingTakes.isNotEmpty()) {
                            item {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text("فایل‌های صوتی در صف تأیید", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                            }
                            items(pendingTakes, key = { "pt_${it.id}" }) { take ->
                                Surface(
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        IconButton(onClick = { onPlayTake(take) }) {
                                            Icon(Icons.Filled.PlayArrow, contentDescription = "شنیدن صدا")
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(take.label, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
                                            Text("شناسه واژه: ${take.wordId}", style = MaterialTheme.typography.labelSmall)
                                        }
                                        IconButton(onClick = { onApproveTake(take) }) {
                                            Icon(Icons.Filled.Check, contentDescription = "تأیید صدا", tint = SuccessJade)
                                        }
                                        IconButton(onClick = { onDeleteTake(take) }) {
                                            Icon(Icons.Filled.Delete, contentDescription = "رد و حذف", tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        item {
                            Text("پشتیبان‌گیری و ورود دسته‌ای CSV / JSON", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                            Text(
                                "فایل‌های CSV با رمزگذاری UTF-8 BOM ساخته می‌شوند تا در نرم‌افزار Excel بدون به‌هم‌ریختگی حروف فارسی باز شوند. واژگان واردشده با CSV برای دقت علمی ابتدا در صف تأیید قرار می‌گیرند.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = { exportCsvLauncher.launch("khori_words.csv") },
                                    modifier = Modifier.weight(1f).testTag("admin_export_csv"),
                                ) {
                                    Icon(Icons.Filled.Download, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("خروجی CSV")
                                }
                                OutlinedButton(
                                    onClick = { importCsvLauncher.launch(arrayOf("text/*", "application/csv")) },
                                    modifier = Modifier.weight(1f).testTag("admin_import_csv"),
                                ) {
                                    Icon(Icons.Filled.UploadFile, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("ورود CSV")
                                }
                            }
                        }
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = { exportJsonLauncher.launch("khori_backup_v2.json") },
                                    modifier = Modifier.weight(1f).testTag("admin_export_json"),
                                ) {
                                    Icon(Icons.Filled.Download, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("خروجی JSON")
                                }
                                OutlinedButton(
                                    onClick = { importJsonLauncher.launch(arrayOf("application/json", "*/*")) },
                                    modifier = Modifier.weight(1f).testTag("admin_import_json"),
                                ) {
                                    Icon(Icons.Filled.UploadFile, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("ورود JSON")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddWord || editingWord != null) {
        AddEditWordDialog(
            initialWord = editingWord,
            stories = stories,
            onDismiss = { showAddWord = false; editingWord = null },
            onSave = { w ->
                onSaveWord(w)
                showAddWord = false
                editingWord = null
            },
        )
    }

    if (showAddStory) {
        var title by remember { mutableStateOf("") }
        var subtitle by remember { mutableStateOf("") }
        var khuri by remember { mutableStateOf("") }
        var persian by remember { mutableStateOf("") }
        var keywords by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddStory = false },
            title = { Text("افزودن داستان آموزشی جدید") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("عنوان داستان") }, singleLine = true)
                    OutlinedTextField(value = subtitle, onValueChange = { subtitle = it }, label = { Text("زیرعنوان کوتاه") }, singleLine = true)
                    OutlinedTextField(value = khuri, onValueChange = { khuri = it }, label = { Text("متن آوانگاری خوری") }, minLines = 2)
                    OutlinedTextField(value = persian, onValueChange = { persian = it }, label = { Text("ترجمه فارسی") }, minLines = 2)
                    OutlinedTextField(value = keywords, onValueChange = { keywords = it }, label = { Text("کلیدواژه‌های لاتین (با ویرگول)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (title.isNotBlank() && persian.isNotBlank()) {
                            onSaveStory(
                                StoryEntity(
                                    id = "user_${System.currentTimeMillis()}",
                                    titleFa = title.trim(),
                                    subtitleFa = subtitle.trim().ifBlank { "داستانک افزوده‌شده" },
                                    narratorNote = "ثبت‌شده در پنل مدیریت",
                                    type = "short_story",
                                    khuriLatinText = khuri.trim(),
                                    persianText = persian.trim(),
                                    linkedKeywords = keywords.trim(),
                                    imageKey = "oasis",
                                    pdfPages = "محتوای مدیریتی",
                                    isUserAdded = true,
                                )
                            )
                            showAddStory = false
                        }
                    }
                ) { Text("ذخیره") }
            },
            dismissButton = { TextButton(onClick = { showAddStory = false }) { Text("انصراف") } },
        )
    }

    if (showAddLesson) {
        var title by remember { mutableStateOf("") }
        var category by remember { mutableStateOf("grammar") }
        var summary by remember { mutableStateOf("") }
        var khuriEx by remember { mutableStateOf("") }
        var faEx by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddLesson = false },
            title = { Text("افزودن درس گرامر یا تلفظ") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("عنوان درس") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = category == "grammar", onClick = { category = "grammar" }, label = { Text("گرامر") })
                        FilterChip(selected = category == "pronunciation", onClick = { category = "pronunciation" }, label = { Text("تلفظ") })
                    }
                    OutlinedTextField(value = summary, onValueChange = { summary = it }, label = { Text("توضیح قاعده") }, minLines = 2)
                    OutlinedTextField(value = khuriEx, onValueChange = { khuriEx = it }, label = { Text("مثال خوری") }, singleLine = true)
                    OutlinedTextField(value = faEx, onValueChange = { faEx = it }, label = { Text("معنی فارسی مثال") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (title.isNotBlank() && summary.isNotBlank()) {
                            onSaveGrammarLesson(
                                CustomGrammarLessonEntity(
                                    titleFa = title.trim(),
                                    category = category,
                                    summaryFa = summary.trim(),
                                    khuriExample = khuriEx.trim(),
                                    persianExample = faEx.trim(),
                                )
                            )
                            showAddLesson = false
                        }
                    }
                ) { Text("ذخیره") }
            },
            dismissButton = { TextButton(onClick = { showAddLesson = false }) { Text("انصراف") } },
        )
    }
}
