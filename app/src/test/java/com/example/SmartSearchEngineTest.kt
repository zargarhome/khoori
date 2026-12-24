package com.example

import com.example.data.model.VocabWordEntity
import com.example.data.model.WordCategory
import com.example.data.search.DictionarySearchScope
import com.example.data.search.DictionarySortOrder
import com.example.data.search.SmartSearchEngine
import com.example.data.seed.SeedExtraContent
import com.example.data.seed.SeedVocabulary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SmartSearchEngineTest {

    private val sampleWords: List<VocabWordEntity> =
        (SeedVocabulary.allWords() + SeedExtraContent.extraWords()).mapIndexed { idx, w ->
            w.copy(id = (idx + 1).toLong())
        }

    @Test
    fun plainLatinMatchesFaravashiDiacritics() {
        val results = SmartSearchEngine.searchAndSort(
            words = sampleWords,
            rawQuery = "sala",
            scope = DictionarySearchScope.ALL,
            sortOrder = DictionarySortOrder.RELEVANCE,
            category = WordCategory.ALL,
            partOfSpeechFilter = "همه",
            onlyFavorites = false,
            onlyRecorded = false,
            onlyDifficult = false,
            onlyPending = false,
        )
        assertTrue(results.isNotEmpty())
        assertEquals("sālā~", results.first().word.khuriLatin)
    }

    @Test
    fun arabicKeyboardLettersMatchPersianEntries() {
        val results = SmartSearchEngine.searchAndSort(
            words = sampleWords,
            rawQuery = "كلاه",
            scope = DictionarySearchScope.PERSIAN,
            sortOrder = DictionarySortOrder.RELEVANCE,
            category = WordCategory.CLOTHING,
            partOfSpeechFilter = "همه",
            onlyFavorites = false,
            onlyRecorded = false,
            onlyDifficult = false,
            onlyPending = false,
        )
        assertTrue(results.any { it.word.khuriLatin.contains("kolow") })
    }

    @Test
    fun fuzzyLatinQueryFindsCloseMatch() {
        val results = SmartSearchEngine.searchAndSort(
            words = sampleWords,
            rawQuery = "arxalok",
            scope = DictionarySearchScope.PHONETIC,
            sortOrder = DictionarySortOrder.RELEVANCE,
            category = WordCategory.ALL,
            partOfSpeechFilter = "همه",
            onlyFavorites = false,
            onlyRecorded = false,
            onlyDifficult = false,
            onlyPending = false,
        )
        assertTrue(results.isNotEmpty())
        assertEquals("arxaloq", results.first().word.khuriLatin)
        assertTrue(results.first().isFuzzyMatch)
    }

    @Test
    fun bookPageSortUsesPersianDigits() {
        assertEquals(1, SmartSearchEngine.extractFirstBookPage("ص ۱"))
        assertEquals(44, SmartSearchEngine.extractFirstBookPage("ص ۴۴ و ۵۷"))
        assertEquals(Int.MAX_VALUE, SmartSearchEngine.extractFirstBookPage(""))

        val sorted = SmartSearchEngine.searchAndSort(
            words = sampleWords,
            rawQuery = "",
            scope = DictionarySearchScope.ALL,
            sortOrder = DictionarySortOrder.BOOK_PAGE,
            category = WordCategory.ALL,
            partOfSpeechFilter = "همه",
            onlyFavorites = false,
            onlyRecorded = false,
            onlyDifficult = false,
            onlyPending = false,
        )
        val firstPage = SmartSearchEngine.extractFirstBookPage(sorted.first().word.pdfReference)
        val lastKnownPage = SmartSearchEngine.extractFirstBookPage(
            sorted.last { it.word.pdfReference.isNotBlank() }.word.pdfReference
        )
        assertTrue(firstPage <= lastKnownPage)
    }

    @Test
    fun noDuplicateKhuriLatinKeysInSeedCorpus() {
        val keys = sampleWords.map { it.khuriLatin.trim().lowercase() }
        assertEquals("Seed corpus should not contain duplicate khuriLatin entries", keys.size, keys.toSet().size)
    }
}
