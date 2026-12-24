package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class WordCategory(val id: String, val labelFa: String, val subtitleFa: String) {
    ALL("all", "همه", "تمام واژگان"),
    GREETINGS("greetings", "سلام و مکالمه", "احوال‌پرسی و روزمره"),
    FAMILY("family", "خانواده", "خویشاوندی"),
    TIME("time", "گاه و شمار", "زمان، فصل و اعداد"),
    BODY("body", "اعضای بدن", "تن و اندام"),
    FEELINGS("feelings", "احساسات", "حالات درونی و عواطف"),
    NATURE("nature", "طبیعت و هوا", "آسمان، کوه و آب"),
    OASIS("oasis", "کشاورزی و نخل", "درختان، غلات و کشت"),
    ANIMALS("animals", "حیوانات", "دام، پرندگان و وحش"),
    FOOD("food", "غذا و خوراک", "آشپزی و پختن نان"),
    CLOTHING("clothing", "پوشاک", "لباس و زیورآلات"),
    HOME("home", "خانه و زندگی", "سرا، ابزار و بافتنی"),
    JOBS("jobs", "مشاغل", "پیشه‌ها و هنرهای سنتی");

    companion object {
        fun fromId(id: String): WordCategory = entries.firstOrNull { it.id == id } ?: GREETINGS
    }
}

@Entity(tableName = "vocab_words")
data class VocabWordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val khuriScript: String,
    val khuriLatin: String,
    val persianMeaning: String,
    val pronunciationHint: String = "",
    val partOfSpeech: String = "اسم", // اسم، فعل، صفت، قید، عبارت
    val categoryId: String,
    val notes: String = "",
    val exampleKhuri: String = "",
    val examplePersian: String = "",
    val storyId: String? = null,
    val pdfReference: String = "",
    val verificationNote: String = "تأییدشده از منبع کتاب",
    val isPendingApproval: Boolean = false,
    val isDifficult: Boolean = false,
    val userAudioPath: String? = null,
    val referenceAudioPath: String? = null,
    val imagePath: String? = null,
    val isUserAdded: Boolean = false,
    val isFavorite: Boolean = false,
    val syncDirty: Boolean = false,
    // Spaced Repetition (SM-2 inspired) retention fields
    val reviewCount: Int = 0,
    val correctCount: Int = 0,
    val streakCount: Int = 0,
    val easeFactor: Float = 2.5f,
    val intervalDays: Int = 0,
    val masteryLevel: Int = 0, // 0=جدید, 1=آشنا, 2=در حال یادگیری, 3=تسلط
    val nextReviewAt: Long = 0L,
    val lastReviewedAt: Long = 0L,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
) {
    val retentionPercent: Int
        get() = if (reviewCount == 0) 0 else ((correctCount.toFloat() / reviewCount.toFloat()) * 100f).toInt().coerceIn(0, 100)

    val forgettingPercent: Int
        get() = if (reviewCount == 0) 0 else (100 - retentionPercent).coerceIn(0, 100)
}

@Entity(tableName = "stories")
data class StoryEntity(
    @PrimaryKey val id: String,
    val titleFa: String,
    val subtitleFa: String,
    val narratorNote: String,
    val type: String, // "story", "short_story", or "song"
    val khuriLatinText: String,
    val persianText: String,
    val linkedKeywords: String, // comma-separated khuriLatin tokens
    val imageKey: String, // "shah_abbas", "rostam_sohrab", "songs", "oasis"
    val pdfPages: String,
    val userAudioPath: String? = null,
    val isUserAdded: Boolean = false,
)

@Entity(tableName = "story_questions")
data class StoryComprehensionQuestionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val storyId: String,
    val questionFa: String,
    val optionA: String,
    val optionB: String,
    val optionC: String,
    val optionD: String,
    val correctIndex: Int, // 0..3
    val explanationFa: String,
) {
    val options: List<String> get() = listOf(optionA, optionB, optionC, optionD)
}

@Entity(tableName = "voice_takes")
data class VoiceTakeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val wordId: Long,
    val label: String,
    val filePath: String,
    val isReference: Boolean = false,
    val isPendingApproval: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "custom_grammar_lessons")
data class CustomGrammarLessonEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val titleFa: String,
    val category: String, // "grammar" or "pronunciation"
    val summaryFa: String,
    val khuriExample: String,
    val persianExample: String,
    val verificationStatus: String = "نیازمند تأیید گویشور بومی",
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "quiz_attempts")
data class QuizAttemptEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val mode: String, // "khuri_to_fa", "fa_to_khuri", "listening", "fill_blank", "grammar", "story_usage"
    val totalQuestions: Int,
    val correctAnswers: Int,
    val durationSeconds: Int = 60,
    val completedAt: Long = System.currentTimeMillis(),
) {
    val accuracyPercent: Int
        get() = if (totalQuestions == 0) 0 else ((correctAnswers.toFloat() / totalQuestions) * 100f).toInt()
}

@Entity(tableName = "study_logs")
data class StudyLogEntity(
    @PrimaryKey val dateIso: String, // yyyy-MM-dd
    val wordsReviewed: Int = 0,
    val quizzesCompleted: Int = 0,
    val studySeconds: Int = 0,
)

data class PhoneticSymbol(
    val latin: String,
    val persianEquiv: String,
    val soundDescription: String,
    val sampleWord: String,
    val sampleMeaning: String,
)

data class GrammarRuleItem(
    val khuri: String,
    val persian: String,
    val note: String = "",
    val needsNativeVerification: Boolean = false,
)

data class GrammarSection(
    val id: String,
    val titleFa: String,
    val summaryFa: String,
    val pdfPages: String,
    val items: List<GrammarRuleItem>,
    val quizQuestion: String = "",
    val quizOptions: List<String> = emptyList(),
    val quizCorrectIndex: Int = 0,
    val quizExplanation: String = "",
)

data class VerbConjugationRow(
    val personLabel: String,
    val form: String,
)

data class VerbTenseBlock(
    val tenseTitle: String,
    val persianBase: String,
    val negativeHint: String = "",
    val rows: List<VerbConjugationRow>,
)

data class VerbConjugation(
    val infinitiveFa: String,
    val summaryNote: String,
    val pdfPages: String,
    val tenses: List<VerbTenseBlock>,
)

data class RetentionStats(
    val totalWords: Int = 0,
    val masteredCount: Int = 0,
    val learningCount: Int = 0,
    val newCount: Int = 0,
    val dueTodayCount: Int = 0,
    val difficultCount: Int = 0,
    val pendingApprovalCount: Int = 0,
    val overallRetentionPercent: Int = 0,
    val forgettingRatePercent: Int = 0,
    val totalReviews: Int = 0,
    val totalQuizzes: Int = 0,
    val totalStudyMinutes: Int = 0,
    val recordedWordsCount: Int = 0,
    val favoriteCount: Int = 0,
    val pendingSyncCount: Int = 0,
    val categoryMastery: Map<String, Float> = emptyMap(),
)

data class SyncStatus(
    val isCloudConnected: Boolean = false,
    val isOfflineAvailable: Boolean = true,
    val serverHost: String = "",
    val accountEmail: String = "",
    val storageMode: String = "auto",
    val pendingChangesCount: Int = 0,
    val lastLocalBackupAt: Long? = null,
    val lastCloudSyncAt: Long? = null,
    val statusMessage: String = "حالت آفلاین فعال — برای همگام‌سازی ابری، آدرس هاست اشتراکی cPanel را تنظیم کنید.",
)
