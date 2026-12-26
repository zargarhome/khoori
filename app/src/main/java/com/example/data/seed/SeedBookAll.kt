package com.example.data.seed

import com.example.data.model.VocabWordEntity
import com.example.data.search.SmartSearchEngine

/**
 * Aggregator for the complete converted vocabulary and sentence corpus
 * from Bahram Faravashi's "Vāže Nāme-ye Xūri".
 */
object SeedBookAll {

    fun allWords(): List<VocabWordEntity> {
        val raw = SeedVocabulary.allWords() +
            SeedExtraContent.extraWords() +
            SeedBookWordsBodyTimeFamily.words() +
            SeedBookWordsLivestock.words() +
            SeedBookWordsAgriculture.words() +
            SeedBookWordsNatureMetals.words() +
            SeedBookWordsHomeCrafts.words() +
            SeedBookWordsCultureMisc.words()
        // Deduplicate by (normalized latin + normalized persian meaning) so homonyms with distinct senses are preserved
        val seen = HashSet<String>(raw.size)
        return raw.filter { word ->
            val key = dedupKey(word)
            seen.add(key)
        }
    }

    fun allSentences(): List<BookSentence> =
        SeedBookSentences1.sentences() + SeedBookSentences2.sentences()

    fun dedupKey(word: VocabWordEntity): String =
        "${SmartSearchEngine.foldLatinPhonetic(word.khuriLatin)}::${SmartSearchEngine.normalizePersian(word.persianMeaning)}"
}
