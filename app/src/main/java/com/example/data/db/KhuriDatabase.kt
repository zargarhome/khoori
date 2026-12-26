package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.CustomGrammarLessonEntity
import com.example.data.model.QuizAttemptEntity
import com.example.data.model.StoryComprehensionQuestionEntity
import com.example.data.model.StoryEntity
import com.example.data.model.StudyLogEntity
import com.example.data.model.VocabWordEntity
import com.example.data.model.VoiceTakeEntity
import com.example.data.seed.SeedBookAll
import com.example.data.seed.SeedExtraContent
import com.example.data.seed.SeedStories

@Database(
    entities = [
        VocabWordEntity::class,
        StoryEntity::class,
        StoryComprehensionQuestionEntity::class,
        VoiceTakeEntity::class,
        CustomGrammarLessonEntity::class,
        QuizAttemptEntity::class,
        StudyLogEntity::class,
    ],
    version = 2,
    exportSchema = false,
)
abstract class KhuriDatabase : RoomDatabase() {
    abstract fun khuriDao(): KhuriDao

    companion object {
        @Volatile
        private var INSTANCE: KhuriDatabase? = null

        fun getInstance(context: Context): KhuriDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    KhuriDatabase::class.java,
                    "khuri_dialect.db",
                )
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }

        suspend fun ensureSeeded(dao: KhuriDao) {
            removeDuplicateWords(dao)
            val allSeedWords = SeedBookAll.allWords()
            if (dao.countWords() == 0) {
                dao.insertWords(allSeedWords)
            } else {
                val existingKeys = dao.getAllWordsSnapshot().map { SeedBookAll.dedupKey(it) }.toSet()
                val missing = allSeedWords.filter { SeedBookAll.dedupKey(it) !in existingKeys }
                if (missing.isNotEmpty()) {
                    dao.insertWords(missing)
                }
            }
            val allSeedStories = SeedStories.allStories() + SeedExtraContent.extraShortStories()
            if (dao.countStories() == 0) {
                dao.insertStories(allSeedStories)
            } else {
                val existingStoryIds = dao.getAllStoriesSnapshot().map { it.id }.toSet()
                val missingStories = allSeedStories.filter { it.id !in existingStoryIds }
                if (missingStories.isNotEmpty()) {
                    dao.insertStories(missingStories)
                }
            }
            val allSeedQuestions = SeedExtraContent.storyQuestions()
            if (dao.countStoryQuestions() == 0) {
                dao.insertStoryQuestions(allSeedQuestions)
            } else {
                val existingQKeys = dao.getAllStoryQuestionsSnapshot()
                    .map { "${it.storyId}::${it.questionFa.trim()}" }
                    .toSet()
                val missingQuestions = allSeedQuestions.filter { "${it.storyId}::${it.questionFa.trim()}" !in existingQKeys }
                if (missingQuestions.isNotEmpty()) {
                    dao.insertStoryQuestions(missingQuestions)
                }
            }
        }

        /**
         * Losslessly removes duplicate rows from vocab_words sharing the same normalized
         * (folded Khuri Latin + normalized Persian meaning) key. Keeps the richest row and
         * merges any user recordings, images, favorites, notes, examples, and SM-2 progress,
         * while reassigning voice_takes so no audio is orphaned.
         */
        suspend fun removeDuplicateWords(dao: KhuriDao): Int {
            val allWords = dao.getAllWordsSnapshot()
            if (allWords.size <= 1) return 0

            val groups = allWords.groupBy { SeedBookAll.dedupKey(it) }
            var removedCount = 0

            for ((_, rows) in groups) {
                if (rows.size <= 1) continue

                val sorted = rows.sortedWith(
                    compareByDescending<VocabWordEntity> { wordRichnessScore(it) }
                        .thenBy { it.id }
                )
                val base = sorted.first()
                val duplicates = sorted.drop(1)

                var merged = base
                for (dup in duplicates) {
                    merged = merged.copy(
                        pronunciationHint = merged.pronunciationHint.ifBlank { dup.pronunciationHint },
                        notes = if (dup.notes.length > merged.notes.length) dup.notes else merged.notes,
                        exampleKhuri = merged.exampleKhuri.ifBlank { dup.exampleKhuri },
                        examplePersian = merged.examplePersian.ifBlank { dup.examplePersian },
                        storyId = merged.storyId ?: dup.storyId,
                        pdfReference = merged.pdfReference.ifBlank { dup.pdfReference },
                        userAudioPath = merged.userAudioPath ?: dup.userAudioPath,
                        referenceAudioPath = merged.referenceAudioPath ?: dup.referenceAudioPath,
                        imagePath = merged.imagePath ?: dup.imagePath,
                        isFavorite = merged.isFavorite || dup.isFavorite,
                        isDifficult = merged.isDifficult || dup.isDifficult,
                        isPendingApproval = merged.isPendingApproval && dup.isPendingApproval,
                        reviewCount = maxOf(merged.reviewCount, dup.reviewCount),
                        correctCount = maxOf(merged.correctCount, dup.correctCount),
                        streakCount = maxOf(merged.streakCount, dup.streakCount),
                        easeFactor = maxOf(merged.easeFactor, dup.easeFactor),
                        intervalDays = maxOf(merged.intervalDays, dup.intervalDays),
                        masteryLevel = maxOf(merged.masteryLevel, dup.masteryLevel),
                        nextReviewAt = if (dup.reviewCount > merged.reviewCount) dup.nextReviewAt else merged.nextReviewAt,
                        lastReviewedAt = maxOf(merged.lastReviewedAt, dup.lastReviewedAt),
                        syncDirty = merged.syncDirty || dup.syncDirty,
                        updatedAt = maxOf(merged.updatedAt, dup.updatedAt),
                    )
                    dao.reassignVoiceTakes(oldWordId = dup.id, newWordId = base.id)
                    dao.deleteWordById(dup.id)
                    removedCount++
                }

                if (merged != base) {
                    dao.updateWord(merged)
                }
            }
            return removedCount
        }

        private fun wordRichnessScore(w: VocabWordEntity): Int {
            var score = 0
            if (!w.referenceAudioPath.isNullOrBlank()) score += 1000
            if (!w.userAudioPath.isNullOrBlank()) score += 500
            if (!w.imagePath.isNullOrBlank()) score += 200
            score += w.masteryLevel * 25
            score += w.reviewCount * 10
            if (w.notes.isNotBlank()) score += 15
            if (w.exampleKhuri.isNotBlank()) score += 15
            if (w.examplePersian.isNotBlank()) score += 10
            if (w.isFavorite) score += 8
            if (!w.isPendingApproval) score += 5
            if (w.pdfReference.isNotBlank()) score += 3
            return score
        }
    }
}
