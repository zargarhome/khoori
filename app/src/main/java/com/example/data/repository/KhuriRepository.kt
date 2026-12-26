package com.example.data.repository

import android.content.Context
import android.net.Uri
import android.webkit.MimeTypeMap
import com.example.data.db.KhuriDao
import com.example.data.db.KhuriDatabase
import com.example.data.model.CustomGrammarLessonEntity
import com.example.data.model.QuizAttemptEntity
import com.example.data.model.StoryComprehensionQuestionEntity
import com.example.data.model.StoryEntity
import com.example.data.model.StudyLogEntity
import com.example.data.model.VocabWordEntity
import com.example.data.model.VoiceTakeEntity
import com.example.data.prefs.UserPreferences
import com.example.data.seed.SeedBookAll
import com.example.data.seed.SeedExtraContent
import com.example.data.seed.SeedStories
import com.example.data.sync.BackupJsonSerializer
import com.example.data.sync.CpanelAuthResult
import com.example.data.sync.CpanelPingResult
import com.example.data.sync.CpanelPullResult
import com.example.data.sync.CpanelStorageStatusResult
import com.example.data.sync.CpanelSyncClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.max
import kotlin.math.roundToInt

enum class ReviewQuality(val score: Int, val labelFa: String) {
    AGAIN(1, "دوباره"),
    HARD(3, "سخت"),
    GOOD(4, "خوب"),
    EASY(5, "عالی"),
}

data class Sm2Result(
    val easeFactor: Float,
    val streakCount: Int,
    val intervalDays: Int,
    val masteryLevel: Int,
    val nextReviewAt: Long,
    val isCorrect: Boolean,
)

object Sm2Scheduler {
    fun compute(
        word: VocabWordEntity,
        quality: ReviewQuality,
        now: Long = System.currentTimeMillis(),
    ): Sm2Result {
        val isCorrect = quality.score >= 3
        val q = quality.score
        val ef = max(1.3f, word.easeFactor + (0.1f - (5 - q) * (0.08f + (5 - q) * 0.02f)))
        val newStreak = if (isCorrect) word.streakCount + 1 else 0
        val newInterval = when (quality) {
            ReviewQuality.AGAIN -> 0
            ReviewQuality.HARD -> when (word.intervalDays) {
                0 -> 1
                1 -> 2
                else -> max(word.intervalDays + 1, (word.intervalDays * 1.2f).roundToInt())
            }
            ReviewQuality.GOOD -> when (word.intervalDays) {
                0 -> 2
                1 -> 3
                else -> max(word.intervalDays + 1, (word.intervalDays * ef).roundToInt())
            }
            ReviewQuality.EASY -> when (word.intervalDays) {
                0 -> 4
                1 -> 6
                else -> max(word.intervalDays + 2, (word.intervalDays * ef * 1.3f).roundToInt())
            }
        }
        val newMastery = when {
            !isCorrect -> if (word.reviewCount > 0) 1 else 0
            newStreak >= 4 && newInterval >= 6 -> 3
            newStreak >= 2 -> 2
            else -> 1
        }
        val nextReviewAt = if (newInterval == 0) now + 60_000L else now + newInterval * 86_400_000L
        return Sm2Result(
            easeFactor = ef,
            streakCount = newStreak,
            intervalDays = newInterval,
            masteryLevel = newMastery,
            nextReviewAt = nextReviewAt,
            isCorrect = isCorrect,
        )
    }

    fun formatIntervalLabelFa(intervalDays: Int): String = when {
        intervalDays <= 0 -> "۱ دقیقه"
        intervalDays == 1 -> "۱ روز"
        intervalDays < 30 -> "$intervalDays روز"
        intervalDays < 365 -> "${(intervalDays / 30).coerceAtLeast(1)} ماه"
        else -> "${(intervalDays / 365).coerceAtLeast(1)} سال"
    }
}

class KhuriRepository(
    private val context: Context,
    private val dao: KhuriDao,
) {
    val cpanelClient = CpanelSyncClient()

    val allWords: Flow<List<VocabWordEntity>> = dao.observeAllWords()
    val allStories: Flow<List<StoryEntity>> = dao.observeAllStories()
    val allStoryQuestions: Flow<List<StoryComprehensionQuestionEntity>> = dao.observeAllStoryQuestions()
    val allVoiceTakes: Flow<List<VoiceTakeEntity>> = dao.observeAllVoiceTakes()
    val customGrammarLessons: Flow<List<CustomGrammarLessonEntity>> = dao.observeCustomGrammarLessons()
    val quizHistory: Flow<List<QuizAttemptEntity>> = dao.observeQuizHistory()
    val studyLogs: Flow<List<StudyLogEntity>> = dao.observeStudyLogs()

    fun observeWord(id: Long): Flow<VocabWordEntity?> = dao.observeWordById(id)
    fun observeStory(id: String): Flow<StoryEntity?> = dao.observeStoryById(id)
    fun observeVoiceTakesForWord(wordId: Long): Flow<List<VoiceTakeEntity>> = dao.observeVoiceTakesForWord(wordId)

    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        KhuriDatabase.ensureSeeded(dao)
    }

    suspend fun saveWord(word: VocabWordEntity, markPendingIfUser: Boolean = false): Long = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        if (word.id == 0L) {
            dao.insertWord(
                word.copy(
                    isUserAdded = true,
                    isPendingApproval = markPendingIfUser,
                    verificationNote = if (markPendingIfUser) "پیشنهاد کاربر (در صف بررسی)" else word.verificationNote,
                    syncDirty = true,
                    createdAt = now,
                    updatedAt = now,
                )
            )
        } else {
            dao.updateWord(word.copy(syncDirty = true, updatedAt = now))
            word.id
        }
    }

    suspend fun deleteWord(word: VocabWordEntity) = withContext(Dispatchers.IO) {
        word.userAudioPath?.let { path -> runCatching { File(path).delete() } }
        word.imagePath?.let { path -> runCatching { File(path).delete() } }
        dao.deleteWord(word)
    }

    suspend fun toggleFavorite(word: VocabWordEntity) = withContext(Dispatchers.IO) {
        dao.updateFavorite(word.id, !word.isFavorite)
    }

    suspend fun toggleDifficult(word: VocabWordEntity) = withContext(Dispatchers.IO) {
        dao.updateDifficult(word.id, !word.isDifficult)
    }

    suspend fun approveWord(wordId: Long) = withContext(Dispatchers.IO) {
        dao.updateApproval(wordId, pending = false, note = "تأییدشده توسط مدیر")
    }

    suspend fun attachAudioRecording(
        wordId: Long,
        audioPath: String?,
        label: String = "ضبط کاربر",
        asReference: Boolean = false,
        pendingApproval: Boolean = false,
    ) = withContext(Dispatchers.IO) {
        if (audioPath == null) {
            val existing = dao.getWordById(wordId)
            existing?.userAudioPath?.let { runCatching { File(it).delete() } }
            dao.updateUserAudioPath(wordId, null)
            return@withContext
        }
        if (asReference) {
            dao.clearReferenceFlagForWord(wordId)
            dao.updateReferenceAudioPath(wordId, audioPath)
        } else {
            dao.updateUserAudioPath(wordId, audioPath)
        }
        dao.insertVoiceTake(
            VoiceTakeEntity(
                wordId = wordId,
                label = label,
                filePath = audioPath,
                isReference = asReference,
                isPendingApproval = pendingApproval,
            )
        )
    }

    suspend fun setVoiceTakeAsReference(take: VoiceTakeEntity) = withContext(Dispatchers.IO) {
        dao.clearReferenceFlagForWord(take.wordId)
        dao.markTakeAsReference(take.id)
        dao.updateReferenceAudioPath(take.wordId, take.filePath)
    }

    suspend fun approveVoiceTake(take: VoiceTakeEntity) = withContext(Dispatchers.IO) {
        dao.approveVoiceTake(take.id)
    }

    suspend fun deleteVoiceTake(take: VoiceTakeEntity) = withContext(Dispatchers.IO) {
        val word = dao.getWordById(take.wordId)
        if (word?.referenceAudioPath == take.filePath) {
            dao.updateReferenceAudioPath(take.wordId, null)
        }
        if (word?.userAudioPath == take.filePath) {
            dao.updateUserAudioPath(take.wordId, null)
        }
        runCatching { File(take.filePath).delete() }
        dao.deleteVoiceTake(take)
    }

    suspend fun importAudioFromUri(
        wordId: Long,
        uri: Uri,
        label: String = "فایل واردشده",
        asReference: Boolean = false,
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val mime = context.contentResolver.getType(uri).orEmpty()
            val ext = MimeTypeMap.getSingleton().getExtensionFromMimeType(mime)
                ?.lowercase()
                ?.takeIf { it in setOf("mp3", "wav", "m4a", "aac", "ogg") }
                ?: "m4a"
            val recordingsDir = File(context.filesDir, "recordings").apply { mkdirs() }
            val outFile = File(recordingsDir, "khuri_import_${wordId}_${System.currentTimeMillis()}.$ext")
            context.contentResolver.openInputStream(uri)?.use { input ->
                outFile.outputStream().use { output -> input.copyTo(output) }
            } ?: error("خواندن فایل صوتی ممکن نشد.")
            attachAudioRecording(
                wordId = wordId,
                audioPath = outFile.absolutePath,
                label = "$label ($ext)",
                asReference = asReference,
                pendingApproval = asReference,
            )
            outFile.absolutePath
        }
    }

    suspend fun attachWordImageFromUri(wordId: Long, uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val imgDir = File(context.filesDir, "word_images").apply { mkdirs() }
            val outFile = File(imgDir, "word_${wordId}_${System.currentTimeMillis()}.jpg")
            context.contentResolver.openInputStream(uri)?.use { input ->
                outFile.outputStream().use { output -> input.copyTo(output) }
            } ?: error("خواندن تصویر انتخاب‌شده ممکن نشد.")
            val old = dao.getWordById(wordId)?.imagePath
            if (old != null && old != outFile.absolutePath) {
                runCatching { File(old).delete() }
            }
            dao.updateImagePath(wordId, outFile.absolutePath)
            outFile.absolutePath
        }
    }

    suspend fun removeWordImage(wordId: Long) = withContext(Dispatchers.IO) {
        val old = dao.getWordById(wordId)?.imagePath
        if (old != null) runCatching { File(old).delete() }
        dao.updateImagePath(wordId, null)
    }

    // Stories & Custom Grammar CRUD
    suspend fun saveStory(story: StoryEntity) = withContext(Dispatchers.IO) {
        dao.insertStory(story)
    }

    suspend fun deleteStory(story: StoryEntity) = withContext(Dispatchers.IO) {
        story.userAudioPath?.let { runCatching { File(it).delete() } }
        dao.deleteStory(story)
    }

    suspend fun attachStoryAudio(storyId: String, audioPath: String?) = withContext(Dispatchers.IO) {
        dao.updateStoryAudio(storyId, audioPath)
    }

    suspend fun saveCustomGrammarLesson(lesson: CustomGrammarLessonEntity) = withContext(Dispatchers.IO) {
        dao.insertCustomGrammarLesson(lesson)
    }

    suspend fun deleteCustomGrammarLesson(lesson: CustomGrammarLessonEntity) = withContext(Dispatchers.IO) {
        dao.deleteCustomGrammarLesson(lesson)
    }

    /**
     * SM-2 inspired spaced repetition update for flashcards & quiz responses.
     */
    suspend fun recordWordReview(word: VocabWordEntity, quality: ReviewQuality) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val sm2 = Sm2Scheduler.compute(word, quality, now)

        dao.updateWord(
            word.copy(
                reviewCount = word.reviewCount + 1,
                correctCount = word.correctCount + if (sm2.isCorrect) 1 else 0,
                streakCount = sm2.streakCount,
                easeFactor = sm2.easeFactor,
                intervalDays = sm2.intervalDays,
                masteryLevel = sm2.masteryLevel,
                isDifficult = if (!sm2.isCorrect) true else word.isDifficult,
                syncDirty = true,
                nextReviewAt = sm2.nextReviewAt,
                lastReviewedAt = now,
                updatedAt = now,
            )
        )
        logStudySession(wordsDelta = 1, quizzesDelta = 0, secondsDelta = 15)
    }

    suspend fun saveQuizAttempt(mode: String, total: Int, correct: Int, durationSeconds: Int = 60) = withContext(Dispatchers.IO) {
        dao.insertQuizAttempt(
            QuizAttemptEntity(
                mode = mode,
                totalQuestions = total,
                correctAnswers = correct,
                durationSeconds = durationSeconds,
                completedAt = System.currentTimeMillis(),
            )
        )
        logStudySession(wordsDelta = 0, quizzesDelta = 1, secondsDelta = durationSeconds)
    }

    suspend fun logStudySession(wordsDelta: Int, quizzesDelta: Int, secondsDelta: Int) = withContext(Dispatchers.IO) {
        val today = UserPreferences.todayIso()
        val existing = dao.getStudyLog(today) ?: StudyLogEntity(dateIso = today)
        dao.upsertStudyLog(
            existing.copy(
                wordsReviewed = existing.wordsReviewed + wordsDelta,
                quizzesCompleted = existing.quizzesCompleted + quizzesDelta,
                studySeconds = existing.studySeconds + secondsDelta,
            )
        )
    }

    // Export / Import (JSON v2 & UTF-8 BOM CSV)
    suspend fun exportBackupJson(): String = withContext(Dispatchers.IO) {
        val words = dao.getAllWordsSnapshot()
        val quizzes = dao.getAllQuizAttemptsSnapshot()
        val logs = dao.getStudyLog(UserPreferences.todayIso())?.let { listOf(it) } ?: emptyList()
        BackupJsonSerializer.exportToJson(words, quizzes, logs)
    }

    suspend fun importBackupJson(json: String): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val full = BackupJsonSerializer.parseBackupFull(json)
            if (full.words.isEmpty()) error("هیچ واژه‌ای در فایل پشتیبان یافت نشد.")
            dao.clearAllWords()
            dao.insertWords(full.words)
            dao.clearQuizHistory()
            if (full.quizzes.isNotEmpty()) dao.insertQuizAttempts(full.quizzes)
            full.studyLogs.forEach { dao.upsertStudyLog(it) }
            full.words.size
        }
    }

    suspend fun exportBackupCsv(): String = withContext(Dispatchers.IO) {
        BackupJsonSerializer.exportToCsv(dao.getAllWordsSnapshot())
    }

    suspend fun importBackupCsv(csvText: String): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val parsed = BackupJsonSerializer.parseCsv(csvText)
            if (parsed.isEmpty()) error("هیچ ردیف معتبری در فایل CSV یافت نشد.")
            dao.insertWords(parsed)
            parsed.size
        }
    }

    // cPanel Cloud Sync (Dual-Mode: MySQL + File JSON)
    suspend fun testCpanelConnection(baseUrl: String, preferredMode: String = "auto"): Result<CpanelPingResult> =
        cpanelClient.testConnection(baseUrl, preferredMode)

    suspend fun authenticateCpanel(
        baseUrl: String,
        email: String,
        password: String,
        isRegister: Boolean,
        preferredMode: String = "auto",
    ): Result<CpanelAuthResult> = cpanelClient.loginOrRegister(baseUrl, email, password, isRegister, preferredMode)

    suspend fun pushToCpanel(baseUrl: String, apiToken: String, preferredMode: String = "auto"): Result<String> =
        withContext(Dispatchers.IO) {
            val words = dao.getAllWordsSnapshot()
            val quizzes = dao.getAllQuizAttemptsSnapshot()
            val todayLog = dao.getStudyLog(UserPreferences.todayIso())?.let { listOf(it) } ?: emptyList()
            cpanelClient.pushSync(baseUrl, apiToken, words, quizzes, todayLog, preferredMode).onSuccess {
                dao.markAllWordsSynced()
            }
        }

    suspend fun pullFromCpanel(
        baseUrl: String,
        apiToken: String,
        preferredMode: String = "auto",
    ): Result<CpanelPullResult> = withContext(Dispatchers.IO) {
        cpanelClient.pullSync(baseUrl, apiToken, preferredMode).onSuccess { pulled ->
            if (pulled.words.isNotEmpty()) {
                val existingByLatin = dao.getAllWordsSnapshot().associateBy { it.khuriLatin.lowercase() }
                val merged = pulled.words.map { remote ->
                    val local = existingByLatin[remote.khuriLatin.lowercase()]
                    if (local != null) {
                        remote.copy(
                            id = local.id,
                            userAudioPath = local.userAudioPath,
                            referenceAudioPath = local.referenceAudioPath,
                            imagePath = local.imagePath,
                            syncDirty = false,
                        )
                    } else {
                        remote.copy(syncDirty = false)
                    }
                }
                dao.insertWords(merged)
            }
            if (pulled.quizzes.isNotEmpty()) {
                dao.clearQuizHistory()
                dao.insertQuizAttempts(pulled.quizzes)
            }
            pulled.studyLogs.forEach { dao.upsertStudyLog(it) }
        }
    }

    suspend fun fetchCpanelStorageStatus(baseUrl: String, adminKey: String): Result<CpanelStorageStatusResult> =
        cpanelClient.fetchStorageStatus(baseUrl, adminKey)

    suspend fun setCpanelServerStorageMode(baseUrl: String, adminKey: String, newMode: String): Result<String> =
        cpanelClient.setServerStorageMode(baseUrl, adminKey, newMode)

    suspend fun migrateCpanelServerStorage(baseUrl: String, adminKey: String, direction: String): Result<String> =
        cpanelClient.migrateServerStorage(baseUrl, adminKey, direction)

    suspend fun removeDuplicateWords(): Int = withContext(Dispatchers.IO) {
        KhuriDatabase.removeDuplicateWords(dao)
    }

    suspend fun resetToBookSeed() = withContext(Dispatchers.IO) {
        dao.clearAllWords()
        dao.insertWords(SeedBookAll.allWords())
        dao.insertStories(SeedStories.allStories() + SeedExtraContent.extraShortStories())
        dao.insertStoryQuestions(SeedExtraContent.storyQuestions())
        dao.clearQuizHistory()
    }
}
