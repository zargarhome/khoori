package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PriorityHigh
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.model.StoryEntity
import com.example.data.model.VocabWordEntity
import com.example.data.model.WordCategory
import com.example.ui.theme.NotoSerifFontFamily
import com.example.ui.theme.SuccessJade
import java.io.File

private val PART_OF_SPEECH_OPTIONS = listOf("اسم", "فعل", "صفت", "قید", "عبارت", "عدد", "ضمیر")

@Composable
fun LtrPhoneticText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    style: androidx.compose.ui.text.TextStyle = MaterialTheme.typography.titleMedium,
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Text(
            text = text,
            modifier = modifier,
            color = color,
            style = style.copy(fontFamily = NotoSerifFontFamily),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun PhoneticPill(
    text: String,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
) {
    Surface(
        modifier = modifier,
        color = containerColor,
        shape = RoundedCornerShape(999.dp),
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Text(
                text = text,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = NotoSerifFontFamily,
                    fontStyle = FontStyle.Normal,
                ),
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun RetentionGaugeRing(
    percent: Int,
    size: Dp = 88.dp,
    strokeWidth: Dp = 9.dp,
    trackColor: Color = MaterialTheme.colorScheme.outlineVariant,
    progressColor: Color = MaterialTheme.colorScheme.primary,
    centerLabel: String = "ماندگاری",
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(size),
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val strokePx = strokeWidth.toPx()
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )
            val sweep = (percent.coerceIn(0, 100) / 100f) * 360f
            drawArc(
                color = progressColor,
                startAngle = -90f,
                sweepAngle = sweep,
                useCenter = false,
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$percent٪",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = centerLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun CategoryChipRow(
    selectedCategory: WordCategory,
    onCategorySelected: (WordCategory) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(WordCategory.entries, key = { it.id }) { cat ->
            val selected = cat == selectedCategory
            FilterChip(
                selected = selected,
                onClick = { onCategorySelected(cat) },
                label = {
                    Text(
                        text = cat.labelFa,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = selected,
                    borderColor = MaterialTheme.colorScheme.outlineVariant,
                ),
                modifier = Modifier.testTag("category_chip_${cat.id}"),
            )
        }
    }
}

@Composable
fun MasteryBadge(masteryLevel: Int, modifier: Modifier = Modifier) {
    val (label, bg, fg) = when (masteryLevel) {
        3 -> Triple("تسلط کامل", SuccessJade.copy(alpha = 0.16f), SuccessJade)
        2 -> Triple("در حال یادگیری", MaterialTheme.colorScheme.tertiaryContainer, MaterialTheme.colorScheme.onTertiaryContainer)
        1 -> Triple("آشنا", MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
        else -> Triple("جدید", MaterialTheme.colorScheme.surfaceContainerHigh, MaterialTheme.colorScheme.onSurfaceVariant)
    }
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(8.dp),
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            maxLines = 1,
        )
    }
}

@Composable
fun SmallStatusPill(
    text: String,
    containerColor: Color,
    contentColor: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
) {
    Surface(
        color = containerColor,
        shape = RoundedCornerShape(6.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(12.dp),
                    tint = contentColor,
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = contentColor,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun VocabWordRowCard(
    word: VocabWordEntity,
    isPlayingTts: Boolean,
    onWordClick: () -> Unit,
    onPlayClick: () -> Unit,
    modifier: Modifier = Modifier,
    matchedFieldFa: String? = null,
    isFuzzyMatch: Boolean = false,
    highlightQuery: String = "",
    onQuickPreviewClick: (() -> Unit)? = null,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onWordClick)
            .testTag("word_card_${word.id}"),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (matchedFieldFa != null) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            },
        ),
        tonalElevation = if (matchedFieldFa != null) 2.dp else 1.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (!word.imagePath.isNullOrBlank()) {
                val imgFile = File(word.imagePath)
                if (imgFile.exists()) {
                    AsyncImage(
                        model = imgFile,
                        contentDescription = word.khuriScript,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(12.dp)),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = buildHighlightedText(
                            text = word.khuriScript,
                            query = highlightQuery,
                            highlightBg = MaterialTheme.colorScheme.primaryContainer,
                            highlightFg = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    PhoneticPill(text = word.khuriLatin)
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = buildHighlightedText(
                        text = word.persianMeaning,
                        query = highlightQuery,
                        highlightBg = MaterialTheme.colorScheme.secondaryContainer,
                        highlightFg = MaterialTheme.colorScheme.onSecondaryContainer,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (matchedFieldFa != null) {
                    Spacer(modifier = Modifier.height(5.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        SmallStatusPill(
                            text = "تطابق: $matchedFieldFa",
                            containerColor = if (isFuzzyMatch) {
                                MaterialTheme.colorScheme.tertiaryContainer
                            } else {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f)
                            },
                            contentColor = if (isFuzzyMatch) {
                                MaterialTheme.colorScheme.onTertiaryContainer
                            } else {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            },
                        )
                        if (matchedFieldFa.contains("مثال") && word.exampleKhuri.isNotBlank()) {
                            Text(
                                text = word.examplePersian.ifBlank { word.exampleKhuri },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    MasteryBadge(word.masteryLevel)
                    SmallStatusPill(
                        text = word.partOfSpeech,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (word.pdfReference.isNotBlank()) {
                        SmallStatusPill(
                            text = word.pdfReference,
                            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                    if (word.isDifficult) {
                        SmallStatusPill(
                            text = "دشوار",
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer,
                            icon = Icons.Filled.PriorityHigh,
                        )
                    }
                    if (word.isPendingApproval) {
                        SmallStatusPill(
                            text = "در صف تأیید",
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                            icon = Icons.Filled.HourglassTop,
                        )
                    }
                    if (!word.referenceAudioPath.isNullOrBlank()) {
                        SmallStatusPill(
                            text = "مرجع بومی",
                            containerColor = SuccessJade.copy(alpha = 0.14f),
                            contentColor = SuccessJade,
                            icon = Icons.Filled.VolumeUp,
                        )
                    } else if (!word.userAudioPath.isNullOrBlank()) {
                        SmallStatusPill(
                            text = "صدای شما",
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            icon = Icons.Filled.Mic,
                        )
                    }
                    if (!word.storyId.isNullOrBlank()) {
                        Icon(
                            imageVector = Icons.Filled.MenuBook,
                            contentDescription = "مرتبط با داستان",
                            modifier = Modifier.size(15.dp),
                            tint = MaterialTheme.colorScheme.secondary,
                        )
                    }
                }
            }
            if (onQuickPreviewClick != null) {
                IconButton(
                    onClick = onQuickPreviewClick,
                    modifier = Modifier.testTag("quick_preview_${word.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.MenuBook,
                        contentDescription = "پیش‌نمایش سریع ${word.khuriScript}",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            IconButton(
                onClick = onPlayClick,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(
                        if (isPlayingTts) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                    )
                    .testTag("play_word_${word.id}"),
            ) {
                Icon(
                    imageVector = if (isPlayingTts) Icons.Filled.GraphicEq else Icons.Filled.VolumeUp,
                    contentDescription = "پخش تلفظ ${word.khuriScript}",
                    tint = if (isPlayingTts) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

private fun buildHighlightedText(
    text: String,
    query: String,
    highlightBg: Color,
    highlightFg: Color,
): androidx.compose.ui.text.AnnotatedString {
    val cleanQuery = query.trim()
    if (cleanQuery.length < 2) return androidx.compose.ui.text.AnnotatedString(text)
    val lowerText = text.lowercase()
    val lowerQuery = cleanQuery.lowercase()
    val idx = lowerText.indexOf(lowerQuery)
    if (idx < 0) return androidx.compose.ui.text.AnnotatedString(text)
    return androidx.compose.ui.text.buildAnnotatedString {
        append(text.substring(0, idx))
        pushStyle(
            androidx.compose.ui.text.SpanStyle(
                background = highlightBg,
                color = highlightFg,
                fontWeight = FontWeight.Bold,
            )
        )
        append(text.substring(idx, (idx + cleanQuery.length).coerceAtMost(text.length)))
        pop()
        if (idx + cleanQuery.length < text.length) {
            append(text.substring(idx + cleanQuery.length))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WordQuickSheet(
    word: VocabWordEntity,
    isPlaying: Boolean,
    onDismiss: () -> Unit,
    onPlay: () -> Unit,
    onOpenDetail: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = word.khuriScript,
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        PhoneticPill(text = word.khuriLatin)
                        SmallStatusPill(
                            text = word.partOfSpeech,
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                IconButton(
                    onClick = onPlay,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .testTag("quick_sheet_play"),
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Filled.GraphicEq else Icons.Filled.VolumeUp,
                        contentDescription = "پخش تلفظ",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }
            Text(
                text = "معنی فارسی: ${word.persianMeaning}",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            if (word.pronunciationHint.isNotBlank()) {
                Text(
                    text = "راهنمای تلفظ: ${word.pronunciationHint}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (word.exampleKhuri.isNotBlank()) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        LtrPhoneticText(text = word.exampleKhuri, style = MaterialTheme.typography.bodyMedium)
                        Text(text = word.examplePersian, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            if (word.referenceAudioPath.isNullOrBlank()) {
                Text(
                    text = "توجه: صدای فعلی نمونه ماشینی است و جایگزین صدای گویشور بومی نیست.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = onOpenDetail,
                modifier = Modifier.fillMaxWidth().testTag("quick_sheet_open_detail"),
            ) {
                Text("مشاهده صفحه کامل، ضبط صدا و مقایسه")
            }
        }
    }
}

@Composable
fun EmptyStateView(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Surface(
            modifier = Modifier.size(72.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(34.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (actionLabel != null && onAction != null) {
            Spacer(modifier = Modifier.height(18.dp))
            Button(onClick = onAction) {
                Text(actionLabel)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditWordDialog(
    initialWord: VocabWordEntity?,
    stories: List<StoryEntity>,
    onDismiss: () -> Unit,
    onSave: (VocabWordEntity) -> Unit,
) {
    var khuriScript by remember { mutableStateOf(initialWord?.khuriScript ?: "") }
    var khuriLatin by remember { mutableStateOf(initialWord?.khuriLatin ?: "") }
    var persianMeaning by remember { mutableStateOf(initialWord?.persianMeaning ?: "") }
    var pronunciationHint by remember { mutableStateOf(initialWord?.pronunciationHint ?: "") }
    var partOfSpeech by remember { mutableStateOf(initialWord?.partOfSpeech ?: "اسم") }
    var category by remember { mutableStateOf(WordCategory.fromId(initialWord?.categoryId ?: "greetings")) }
    var notes by remember { mutableStateOf(initialWord?.notes ?: "") }
    var exampleKhuri by remember { mutableStateOf(initialWord?.exampleKhuri ?: "") }
    var examplePersian by remember { mutableStateOf(initialWord?.examplePersian ?: "") }
    var selectedStoryId by remember { mutableStateOf(initialWord?.storyId) }
    var categoryMenuOpen by remember { mutableStateOf(false) }
    var posMenuOpen by remember { mutableStateOf(false) }
    var storyMenuOpen by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = if (initialWord == null) "افزودن واژه جدید خوری" else "ویرایش واژه",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "بستن")
                    }
                }

                if (validationError != null) {
                    Text(
                        text = validationError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }

                OutlinedTextField(
                    value = khuriScript,
                    onValueChange = { khuriScript = it; validationError = null },
                    label = { Text("واژه خوری (خط فارسی) *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("input_khuri_script"),
                )
                OutlinedTextField(
                    value = khuriLatin,
                    onValueChange = { khuriLatin = it; validationError = null },
                    label = { Text("آوانگاری لاتین (مانند sālā~ یا serā) *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("input_khuri_latin"),
                )
                OutlinedTextField(
                    value = persianMeaning,
                    onValueChange = { persianMeaning = it; validationError = null },
                    label = { Text("معنی دقیق فارسی *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("input_persian_meaning"),
                )
                OutlinedTextField(
                    value = pronunciationHint,
                    onValueChange = { pronunciationHint = it },
                    label = { Text("راهنمای تلفظ فارسی") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                // Part of speech dropdown
                ExposedDropdownMenuBox(
                    expanded = posMenuOpen,
                    onExpandedChange = { posMenuOpen = it },
                ) {
                    OutlinedTextField(
                        value = partOfSpeech,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("نوع واژه") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = posMenuOpen) },
                        modifier = Modifier.menuAnchor().fillMaxWidth(),
                    )
                    ExposedDropdownMenu(
                        expanded = posMenuOpen,
                        onDismissRequest = { posMenuOpen = false },
                    ) {
                        PART_OF_SPEECH_OPTIONS.forEach { pos ->
                            DropdownMenuItem(
                                text = { Text(pos) },
                                onClick = {
                                    partOfSpeech = pos
                                    posMenuOpen = false
                                },
                            )
                        }
                    }
                }

                // Category dropdown
                ExposedDropdownMenuBox(
                    expanded = categoryMenuOpen,
                    onExpandedChange = { categoryMenuOpen = it },
                ) {
                    OutlinedTextField(
                        value = category.labelFa,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("دسته‌بندی موضوعی") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryMenuOpen) },
                        modifier = Modifier.menuAnchor().fillMaxWidth(),
                    )
                    ExposedDropdownMenu(
                        expanded = categoryMenuOpen,
                        onDismissRequest = { categoryMenuOpen = false },
                    ) {
                        WordCategory.entries.filter { it != WordCategory.ALL }.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat.labelFa) },
                                onClick = {
                                    category = cat
                                    categoryMenuOpen = false
                                },
                            )
                        }
                    }
                }

                // Story link dropdown
                val currentStoryTitle = stories.firstOrNull { it.id == selectedStoryId }?.titleFa ?: "بدون پیوند داستان"
                ExposedDropdownMenuBox(
                    expanded = storyMenuOpen,
                    onExpandedChange = { storyMenuOpen = it },
                ) {
                    OutlinedTextField(
                        value = currentStoryTitle,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("پیوند به داستان یا ترانه") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = storyMenuOpen) },
                        modifier = Modifier.menuAnchor().fillMaxWidth(),
                    )
                    ExposedDropdownMenu(
                        expanded = storyMenuOpen,
                        onDismissRequest = { storyMenuOpen = false },
                    ) {
                        DropdownMenuItem(
                            text = { Text("بدون پیوند داستان") },
                            onClick = {
                                selectedStoryId = null
                                storyMenuOpen = false
                            },
                        )
                        stories.forEach { st ->
                            DropdownMenuItem(
                                text = { Text(st.titleFa, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                onClick = {
                                    selectedStoryId = st.id
                                    storyMenuOpen = false
                                },
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("توضیحات تکمیلی و ریشه‌شناسی واژه") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth().testTag("input_word_notes"),
                )
                OutlinedTextField(
                    value = exampleKhuri,
                    onValueChange = { exampleKhuri = it },
                    label = { Text("جمله نمونه خوری") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = examplePersian,
                    onValueChange = { examplePersian = it },
                    label = { Text("ترجمه فارسی جمله نمونه") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                        Text("انصراف")
                    }
                    Button(
                        onClick = {
                            if (khuriScript.isBlank() || persianMeaning.isBlank()) {
                                validationError = "لطفاً حداقل واژه خوری و معنی فارسی را وارد کنید."
                                return@Button
                            }
                            val result = (initialWord ?: VocabWordEntity(
                                khuriScript = "",
                                khuriLatin = "",
                                persianMeaning = "",
                                categoryId = category.id,
                            )).copy(
                                khuriScript = khuriScript.trim(),
                                khuriLatin = khuriLatin.trim().ifBlank { khuriScript.trim() },
                                persianMeaning = persianMeaning.trim(),
                                pronunciationHint = pronunciationHint.trim(),
                                partOfSpeech = partOfSpeech,
                                categoryId = category.id,
                                notes = notes.trim(),
                                exampleKhuri = exampleKhuri.trim(),
                                examplePersian = examplePersian.trim(),
                                storyId = selectedStoryId,
                            )
                            onSave(result)
                        },
                        modifier = Modifier.weight(1f).testTag("save_word_button"),
                    ) {
                        Text("ذخیره واژه")
                    }
                }
            }
        }
    }
}
