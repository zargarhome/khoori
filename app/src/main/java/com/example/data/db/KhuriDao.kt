package com.example.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.CustomGrammarLessonEntity
import com.example.data.model.QuizAttemptEntity
import com.example.data.model.StoryComprehensionQuestionEntity
import com.example.data.model.StoryEntity
import com.example.data.model.StudyLogEntity
import com.example.data.model.VocabWordEntity
import com.example.data.model.VoiceTakeEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface KhuriDao {

    @Query("SELECT * FROM vocab_words ORDER BY isFavorite DESC, isDifficult DESC, khuriLatin ASC")
    fun observeAllWords(): Flow<List<VocabWordEntity>>

    @Query("SELECT * FROM vocab_words WHERE id = :id LIMIT 1")
    fun observeWordById(id: Long): Flow<VocabWordEntity?>

    @Query("SELECT * FROM vocab_words WHERE id = :id LIMIT 1")
    suspend fun getWordById(id: Long): VocabWordEntity?

    @Query("SELECT * FROM vocab_words")
    suspend fun getAllWordsSnapshot(): List<VocabWordEntity>

    @Query("SELECT COUNT(*) FROM vocab_words")
    suspend fun countWords(): Int

    @Query("SELECT COUNT(*) FROM vocab_words WHERE syncDirty = 1")
    suspend fun countDirtyWords(): Int

    @Query("UPDATE vocab_words SET syncDirty = 0")
    suspend fun markAllWordsSynced()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWord(word: VocabWordEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWords(words: List<VocabWordEntity>)

    @Update
    suspend fun updateWord(word: VocabWordEntity)

    @Delete
    suspend fun deleteWord(word: VocabWordEntity)

    @Query("DELETE FROM vocab_words WHERE id = :id")
    suspend fun deleteWordById(id: Long)

    @Query("DELETE FROM vocab_words")
    suspend fun clearAllWords()

    @Query("UPDATE vocab_words SET userAudioPath = :path, syncDirty = 1, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateUserAudioPath(id: Long, path: String?, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE vocab_words SET referenceAudioPath = :path, syncDirty = 1, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateReferenceAudioPath(id: Long, path: String?, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE vocab_words SET imagePath = :path, syncDirty = 1, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateImagePath(id: Long, path: String?, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE vocab_words SET isFavorite = :isFavorite, syncDirty = 1, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateFavorite(id: Long, isFavorite: Boolean, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE vocab_words SET isDifficult = :isDifficult, syncDirty = 1, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateDifficult(id: Long, isDifficult: Boolean, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE vocab_words SET isPendingApproval = :pending, verificationNote = :note, syncDirty = 1, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateApproval(id: Long, pending: Boolean, note: String, updatedAt: Long = System.currentTimeMillis())

    // Voice Takes (multiple pronunciations per word)
    @Query("SELECT * FROM voice_takes ORDER BY isReference DESC, createdAt DESC")
    fun observeAllVoiceTakes(): Flow<List<VoiceTakeEntity>>

    @Query("SELECT * FROM voice_takes WHERE wordId = :wordId ORDER BY isReference DESC, createdAt DESC")
    fun observeVoiceTakesForWord(wordId: Long): Flow<List<VoiceTakeEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVoiceTake(take: VoiceTakeEntity): Long

    @Delete
    suspend fun deleteVoiceTake(take: VoiceTakeEntity)

    @Query("UPDATE voice_takes SET isReference = 0 WHERE wordId = :wordId")
    suspend fun clearReferenceFlagForWord(wordId: Long)

    @Query("UPDATE voice_takes SET isReference = 1, isPendingApproval = 0 WHERE id = :takeId")
    suspend fun markTakeAsReference(takeId: Long)

    @Query("UPDATE voice_takes SET isPendingApproval = 0 WHERE id = :takeId")
    suspend fun approveVoiceTake(takeId: Long)

    @Query("UPDATE voice_takes SET wordId = :newWordId WHERE wordId = :oldWordId")
    suspend fun reassignVoiceTakes(oldWordId: Long, newWordId: Long)

    // Stories & Comprehension Questions
    @Query("SELECT * FROM stories ORDER BY CASE WHEN type = 'story' THEN 0 WHEN type = 'short_story' THEN 1 ELSE 2 END, id ASC")
    fun observeAllStories(): Flow<List<StoryEntity>>

    @Query("SELECT * FROM stories WHERE id = :id LIMIT 1")
    fun observeStoryById(id: String): Flow<StoryEntity?>

    @Query("SELECT COUNT(*) FROM stories")
    suspend fun countStories(): Int

    @Query("SELECT * FROM stories")
    suspend fun getAllStoriesSnapshot(): List<StoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStory(story: StoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStories(stories: List<StoryEntity>)

    @Delete
    suspend fun deleteStory(story: StoryEntity)

    @Query("UPDATE stories SET userAudioPath = :path WHERE id = :storyId")
    suspend fun updateStoryAudio(storyId: String, path: String?)

    @Query("SELECT * FROM story_questions")
    fun observeAllStoryQuestions(): Flow<List<StoryComprehensionQuestionEntity>>

    @Query("SELECT * FROM story_questions")
    suspend fun getAllStoryQuestionsSnapshot(): List<StoryComprehensionQuestionEntity>

    @Query("SELECT COUNT(*) FROM story_questions")
    suspend fun countStoryQuestions(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStoryQuestions(questions: List<StoryComprehensionQuestionEntity>)

    // Custom Grammar Lessons
    @Query("SELECT * FROM custom_grammar_lessons ORDER BY createdAt DESC")
    fun observeCustomGrammarLessons(): Flow<List<CustomGrammarLessonEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomGrammarLesson(lesson: CustomGrammarLessonEntity): Long

    @Delete
    suspend fun deleteCustomGrammarLesson(lesson: CustomGrammarLessonEntity)

    // Quiz Attempts
    @Query("SELECT * FROM quiz_attempts ORDER BY completedAt DESC LIMIT 50")
    fun observeQuizHistory(): Flow<List<QuizAttemptEntity>>

    @Query("SELECT * FROM quiz_attempts ORDER BY completedAt DESC")
    suspend fun getAllQuizAttemptsSnapshot(): List<QuizAttemptEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuizAttempt(attempt: QuizAttemptEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuizAttempts(attempts: List<QuizAttemptEntity>)

    @Query("DELETE FROM quiz_attempts")
    suspend fun clearQuizHistory()

    // Study Logs
    @Query("SELECT * FROM study_logs ORDER BY dateIso DESC LIMIT 30")
    fun observeStudyLogs(): Flow<List<StudyLogEntity>>

    @Query("SELECT * FROM study_logs WHERE dateIso = :dateIso LIMIT 1")
    suspend fun getStudyLog(dateIso: String): StudyLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStudyLog(log: StudyLogEntity)
}
