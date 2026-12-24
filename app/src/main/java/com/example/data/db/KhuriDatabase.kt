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
import com.example.data.seed.SeedExtraContent
import com.example.data.seed.SeedStories
import com.example.data.seed.SeedVocabulary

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
            val allSeedWords = SeedVocabulary.allWords() + SeedExtraContent.extraWords()
            if (dao.countWords() == 0) {
                dao.insertWords(allSeedWords)
            } else {
                val existingKeys = dao.getAllWordsSnapshot().map { it.khuriLatin.trim().lowercase() }.toSet()
                val missing = allSeedWords.filter { it.khuriLatin.trim().lowercase() !in existingKeys }
                if (missing.isNotEmpty()) {
                    dao.insertWords(missing)
                }
            }
            if (dao.countStories() == 0) {
                dao.insertStories(SeedStories.allStories() + SeedExtraContent.extraShortStories())
            }
            if (dao.countStoryQuestions() == 0) {
                dao.insertStoryQuestions(SeedExtraContent.storyQuestions())
            }
        }
    }
}
