package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.AudioPlaybackState
import com.example.data.model.RetentionStats
import com.example.data.model.VocabWordEntity
import com.example.data.prefs.UserSettings
import com.example.data.seed.SeedGrammar
import com.example.ui.components.PhoneticPill
import com.example.ui.components.RetentionGaugeRing
import com.example.ui.components.SmallStatusPill
import java.util.Calendar

@Composable
fun HomeScreen(
    dailyWord: VocabWordEntity?,
    stats: RetentionStats,
    settings: UserSettings,
    playbackState: AudioPlaybackState,
    onPlayWord: (VocabWordEntity) -> Unit,
    onOpenWordDetail: (Long) -> Unit,
    onOpenFlashcards: () -> Unit,
    onOpenDailyQuiz: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenStories: () -> Unit,
    onOpenGrammar: () -> Unit,
    onOpenAudioStudio: () -> Unit,
    onOpenAdminPanel: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val lessonOfDay = SeedGrammar.grammarSections[Calendar.getInstance().get(Calendar.DAY_OF_YEAR) % SeedGrammar.grammarSections.size]

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Brand Hero Banner: خوری‌آموز | Khori Learn
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp),
            ) {
                Image(
                    painter = painterResource(R.drawable.img_khur_oasis_hero),
                    contentDescription = "نخلستان خور و بیابانک",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Black.copy(alpha = 0.25f),
                                    Color.Black.copy(alpha = 0.72f),
                                )
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SmallStatusPill(
                        text = "آفلاین‌محور | cPanel",
                        containerColor = Color.Black.copy(alpha = 0.45f),
                        contentColor = Color.White,
                    )
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.35f))
                            .testTag("home_settings_btn"),
                    ) {
                        Icon(Icons.Filled.Settings, contentDescription = "تنظیمات", tint = Color.White)
                    }
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "خوری‌آموز | Khori Learn",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                    )
                    Text(
                        text = "آموزش جامع گویش خوری بر پایه واژه‌نامه بهرام فره‌وشی",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.9f),
                    )
                }
            }
        }

        // Progress & Mastered Count Card
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clickable(onClick = onOpenStats)
                    .testTag("home_progress_card"),
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    RetentionGaugeRing(
                        percent = stats.overallRetentionPercent,
                        size = 80.dp,
                        strokeWidth = 8.dp,
                        centerLabel = "ماندگاری",
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("پیشرفت امروز شما", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        Text(
                            text = "${stats.masteredCount} واژه مسلط از ${stats.totalWords}  |  تداوم: ${settings.dailyStreak} روز",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "نیازمند مرور: ${stats.dueTodayCount} واژه  |  زمان مطالعه: ${stats.totalStudyMinutes} دقیقه",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }

        // Word of the Day Card
        if (dailyWord != null) {
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clickable { onOpenWordDetail(dailyWord.id) }
                        .testTag("home_daily_word_card"),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("واژه روز", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(dailyWord.khuriScript, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold))
                                PhoneticPill(text = dailyWord.khuriLatin)
                            }
                            Text(dailyWord.persianMeaning, style = MaterialTheme.typography.bodyMedium)
                        }
                        IconButton(
                            onClick = { onPlayWord(dailyWord) },
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                                .testTag("home_daily_word_play"),
                        ) {
                            Icon(
                                imageVector = if (playbackState.activeKey?.contains("${dailyWord.id}") == true) Icons.Filled.GraphicEq else Icons.Filled.VolumeUp,
                                contentDescription = "پخش تلفظ واژه روز",
                                tint = MaterialTheme.colorScheme.onPrimary,
                            )
                        }
                    }
                }
            }
        }

        // Daily Quiz & Flashcards CTAs
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = onOpenDailyQuiz,
                    modifier = Modifier.weight(1f).testTag("home_quiz_cta"),
                ) {
                    Icon(Icons.Filled.Quiz, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("آزمون روزانه")
                }
                OutlinedButton(
                    onClick = onOpenFlashcards,
                    modifier = Modifier.weight(1f).testTag("home_flashcards_cta"),
                ) {
                    Icon(Icons.Filled.Style, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("فلش‌کارت")
                }
            }
        }

        // Lesson of the Day
        item {
            Surface(
                onClick = onOpenGrammar,
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("home_lesson_of_day"),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.School, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                        Text("درس روز (${lessonOfDay.pdfPages})", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                    }
                    Text(lessonOfDay.titleFa, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    Text(lessonOfDay.summaryFa, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                }
            }
        }

        // Quick Shortcuts Grid (Audio Studio, Admin Panel, Stories, Stats)
        item {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("دسترسی سریع", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickShortcutCard(
                        icon = Icons.Filled.Mic,
                        title = "استودیو صدا",
                        subtitle = "ضبط و مقایسه پیاپی",
                        onClick = onOpenAudioStudio,
                        modifier = Modifier.weight(1f).testTag("home_shortcut_studio"),
                    )
                    QuickShortcutCard(
                        icon = Icons.Filled.AdminPanelSettings,
                        title = "پنل مدیریت",
                        subtitle = if (stats.pendingApprovalCount > 0) "${stats.pendingApprovalCount} مورد در صف تأیید" else "ویرایش، CSV و تأیید",
                        onClick = onOpenAdminPanel,
                        modifier = Modifier.weight(1f).testTag("home_shortcut_admin"),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickShortcutCard(
                        icon = Icons.Filled.MenuBook,
                        title = "داستان تعاملی",
                        subtitle = "ترجمه، صوت و انتخاب مسیر",
                        onClick = onOpenStories,
                        modifier = Modifier.weight(1f).testTag("home_shortcut_stories"),
                    )
                    QuickShortcutCard(
                        icon = Icons.Filled.Analytics,
                        title = "آمار یادگیری",
                        subtitle = "فراموشی و نمودارها",
                        onClick = onOpenStats,
                        modifier = Modifier.weight(1f).testTag("home_shortcut_stats"),
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickShortcutCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp,
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f))
                    .padding(8.dp)
                    .size(20.dp),
            )
            Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}
