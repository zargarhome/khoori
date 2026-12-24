package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.CustomGrammarLessonEntity
import com.example.data.seed.SeedGrammar
import com.example.ui.components.LtrPhoneticText
import com.example.ui.components.PhoneticPill
import com.example.ui.components.SmallStatusPill
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.SuccessJade

@Composable
fun GrammarScreen(
    customLessons: List<CustomGrammarLessonEntity>,
    onPlaySample: (String, String, String) -> Unit,
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("قواعد دستور", "آوانگاری و تلفظ", "صرف افعال")

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
            Column {
                Text(
                    text = "گرامر و قوانین تلفظ خوری",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                )
                TabRow(selectedTabIndex = selectedTab) {
                    tabs.forEachIndexed { idx, title ->
                        Tab(
                            selected = selectedTab == idx,
                            onClick = { selectedTab = idx },
                            text = { Text(title, maxLines = 1) },
                            modifier = Modifier.testTag("grammar_tab_$idx"),
                        )
                    }
                }
            }
        }

        when (selectedTab) {
            0 -> GrammarRulesTab(customLessons.filter { it.category == "grammar" })
            1 -> PhoneticsTab(customLessons.filter { it.category == "pronunciation" }, onPlaySample)
            else -> VerbsTab()
        }
    }
}

@Composable
private fun GrammarRulesTab(customLessons: List<CustomGrammarLessonEntity>) {
    var expandedId by remember { mutableStateOf<String?>(SeedGrammar.grammarSections.firstOrNull()?.id) }
    val miniQuizAnswers = remember { mutableStateMapOf<String, Int>() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(SeedGrammar.grammarSections, key = { it.id }) { section ->
            val isExpanded = expandedId == section.id
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { expandedId = if (isExpanded) null else section.id }
                            .testTag("grammar_section_${section.id}"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(section.titleFa, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                            Text(section.pdfPages, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                        }
                        Icon(if (isExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, contentDescription = null)
                    }
                    AnimatedVisibility(visible = isExpanded) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 10.dp)) {
                            Text(section.summaryFa, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            HorizontalDivider()
                            section.items.forEach { item ->
                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(item.persian, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                                        if (item.needsNativeVerification) {
                                            SmallStatusPill(
                                                text = "نیازمند تأیید گویشور بومی",
                                                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                                icon = Icons.Filled.Warning,
                                            )
                                        }
                                    }
                                    LtrPhoneticText(text = item.khuri, style = MaterialTheme.typography.bodyMedium)
                                    if (item.note.isNotBlank()) {
                                        Text(item.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }

                            // Inline mini-quiz for this grammar section
                            if (section.quizQuestion.isNotBlank() && section.quizOptions.isNotEmpty()) {
                                val chosen = miniQuizAnswers[section.id]
                                Surface(
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text("تمرین کوتاه این بخش:", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                        Text(section.quizQuestion, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                                        section.quizOptions.forEachIndexed { idx, opt ->
                                            val isRight = idx == section.quizCorrectIndex
                                            val isWrongChosen = chosen == idx && !isRight
                                            Surface(
                                                onClick = { if (chosen == null) miniQuizAnswers[section.id] = idx },
                                                shape = MaterialTheme.shapes.small,
                                                color = when {
                                                    chosen != null && isRight -> SuccessJade.copy(alpha = 0.16f)
                                                    isWrongChosen -> ErrorCrimson.copy(alpha = 0.14f)
                                                    else -> MaterialTheme.colorScheme.surface
                                                },
                                                modifier = Modifier.fillMaxWidth(),
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    Text(opt, style = MaterialTheme.typography.bodySmall)
                                                    if (chosen != null && isRight) {
                                                        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = SuccessJade, modifier = Modifier.size(16.dp))
                                                    }
                                                }
                                            }
                                        }
                                        if (chosen != null && section.quizExplanation.isNotBlank()) {
                                            Text(section.quizExplanation, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (customLessons.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(6.dp))
                Text("درس‌های تکمیلی افزوده‌شده در پنل مدیریت", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
            }
            items(customLessons, key = { it.id }) { lesson ->
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(lesson.titleFa, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            SmallStatusPill(lesson.verificationStatus, MaterialTheme.colorScheme.tertiaryContainer, MaterialTheme.colorScheme.onTertiaryContainer)
                        }
                        Text(lesson.summaryFa, style = MaterialTheme.typography.bodySmall)
                        if (lesson.khuriExample.isNotBlank()) LtrPhoneticText(lesson.khuriExample, style = MaterialTheme.typography.bodyMedium)
                        if (lesson.persianExample.isNotBlank()) Text(lesson.persianExample, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun PhoneticsTab(
    customLessons: List<CustomGrammarLessonEntity>,
    onPlaySample: (String, String, String) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Text(
                "الفبای آوانگاری لاتین بهرام فره‌وشی و تفاوت آوایی خوری با فارسی معیار",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        items(SeedGrammar.phoneticAlphabet, key = { it.latin }) { sym ->
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    PhoneticPill(text = sym.latin)
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${sym.persianEquiv} — ${sym.soundDescription}", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                        Text("مثال: ${sym.sampleWord} (${sym.sampleMeaning})", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { onPlaySample("phon_${sym.latin}", sym.sampleMeaning, sym.sampleWord) }) {
                        Icon(Icons.Filled.VolumeUp, contentDescription = "شنیدن نمونه", tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
        items(customLessons, key = { it.id }) { lesson ->
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(lesson.titleFa, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    Text(lesson.summaryFa, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
private fun VerbsTab() {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        items(SeedGrammar.verbs, key = { it.infinitiveFa }) { verb ->
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("صرف فعل: ${verb.infinitiveFa} (${verb.pdfPages})", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    Text(verb.summaryNote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    verb.tenses.forEach { tense ->
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("${tense.tenseTitle} (${tense.persianBase})", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                if (tense.negativeHint.isNotBlank()) {
                                    Text(tense.negativeHint, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                                }
                                tense.rows.forEach { row ->
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(row.personLabel, style = MaterialTheme.typography.bodySmall)
                                        LtrPhoneticText(text = row.form, style = MaterialTheme.typography.bodySmall)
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
