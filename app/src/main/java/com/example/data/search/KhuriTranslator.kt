package com.example.data.search

import com.example.data.model.VocabWordEntity
import com.example.data.model.WordCategory
import com.example.data.seed.BookSentence
import kotlin.math.abs

enum class TranslationDirection(val id: String, val labelFa: String) {
    AUTO("auto", "خودکار"),
    FA_TO_KHURI("fa_to_khuri", "فارسی ← خوری"),
    KHURI_TO_FA("khuri_to_fa", "خوری ← فارسی"),
}

data class TokenTranslation(
    val sourceToken: String,
    val targetText: String?,
    val matchedWord: VocabWordEntity?,
    val isPhrase: Boolean = false,
    val isApproximate: Boolean = false,
)

data class SentenceSearchResult(
    val sentence: BookSentence,
    val score: Int,
    val isFuzzyMatch: Boolean = false,
)

data class TranslationResult(
    val input: String,
    val resolvedDirection: TranslationDirection,
    val directWordMatches: List<DictionarySearchResult>,
    val sentenceMatches: List<SentenceSearchResult>,
    val tokenBreakdown: List<TokenTranslation>,
    val assembledTranslation: String?,
    val unmatchedCount: Int,
    val noteFa: String,
)

/**
 * Offline bidirectional Persian ↔ Khori smart translator and sentence search engine
 * grounded strictly in Bahram Faravashi's "Vāže Nāme-ye Xūri".
 * Never fabricates unknown words: unmatched tokens are clearly flagged.
 */
object KhuriTranslator {

    private val parenPattern = Regex("\\([^)]*\\)")
    private val splitMeaningPattern = Regex("[,،/؛;]+")
    private val punctuationPattern = Regex("[.,،!؟?;؛:\"'«»()\\[\\]{}…—–-]+")
    private val multiSpaces = Regex("\\s+")
    private val persianCharPattern = Regex("[\u0600-\u06FF]")
    private val latinCharPattern = Regex("[A-Za-zāäăēīōūčǰšžɣĀÄĒĪŌŪČŠŽ]")

    private val persianPrefixes = listOf("نمی", "می", "ب", "ن")
    private val persianSuffixes = listOf(
        "ترین", "های", "ها", "تر", "را", "ام", "ات", "اش", "یم", "ید", "ند", "ی",
    )

    val SAMPLE_FA_PHRASES: List<String> = listOf(
        "سلام",
        "صبح شد",
        "باران می‌آید",
        "نمک به پنیر بریز",
        "او بیشتر از من آب می‌خورد",
        "برادر من بهتر از برادر تو است",
    )

    val SAMPLE_KHURI_PHRASES: List<String> = listOf(
        "sālā~",
        "barf to fa°r ow debu",
        "nemeg be panīr beriž",
        "mu dedušām",
        "ev gištār az mo ow defā°",
    )

    fun detectDirection(input: String): TranslationDirection {
        val faCount = persianCharPattern.findAll(input).count()
        val latCount = latinCharPattern.findAll(input).count()
        return if (latCount > faCount) {
            TranslationDirection.KHURI_TO_FA
        } else {
            TranslationDirection.FA_TO_KHURI
        }
    }

    fun cleanTokens(raw: String, isPersian: Boolean): List<String> {
        val cleaned = if (isPersian) {
            SmartSearchEngine.normalizePersian(raw.replace(punctuationPattern, " "))
        } else {
            raw.replace(punctuationPattern, " ")
                .replace(multiSpaces, " ")
                .trim()
        }
        return cleaned.split(' ').filter { it.isNotBlank() }
    }

    private fun extractPersianSynonyms(meaning: String): List<String> {
        val stripped = meaning.replace(parenPattern, " ")
        return stripped.split(splitMeaningPattern)
            .map { SmartSearchEngine.normalizePersian(it) }
            .filter { it.isNotBlank() }
            .distinct()
    }

    private fun ultraLooseLatin(folded: String): String =
        folded
            .replace("sh", "s")
            .replace("ch", "c")
            .replace("zh", "z")
            .replace("gh", "g")
            .replace("kh", "x")
            .replace("oo", "u")
            .replace("aa", "a")
            .replace("ee", "i")
            .replace("q", "g")

    private fun levenshtein(a: String, b: String, limit: Int): Int {
        if (a == b) return 0
        val n = a.length
        val m = b.length
        if (abs(n - m) > limit) return limit + 1
        var prev = IntArray(m + 1) { it }
        var curr = IntArray(m + 1)
        for (i in 1..n) {
            curr[0] = i
            var minInRow = i
            for (j in 1..m) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                val v = minOf(prev[j] + 1, curr[j - 1] + 1, prev[j - 1] + cost)
                curr[j] = v
                if (v < minInRow) minInRow = v
            }
            if (minInRow > limit) return limit + 1
            val tmp = prev
            prev = curr
            curr = tmp
        }
        return prev[m]
    }

    fun searchSentences(
        sentences: List<BookSentence>,
        rawQuery: String,
        category: WordCategory = WordCategory.ALL,
    ): List<SentenceSearchResult> {
        val pool = if (category == WordCategory.ALL) {
            sentences
        } else {
            sentences.filter { it.categoryId == category.id }
        }
        val trimmed = rawQuery.trim()
        if (trimmed.isEmpty()) {
            return pool.map { SentenceSearchResult(sentence = it, score = 0) }
        }

        val normFa = SmartSearchEngine.normalizePersian(trimmed)
        val normFaTokens = normFa.split(' ').filter { it.length >= 2 }
        val foldedLat = SmartSearchEngine.foldLatinPhonetic(trimmed)
        val foldedLatTokens = foldedLat.split(' ').filter { it.length >= 2 }
        val looseLat = ultraLooseLatin(foldedLat)
        val rawLower = trimmed.lowercase()

        return pool.mapNotNull { s ->
            val sFaNorm = SmartSearchEngine.normalizePersian(s.persian)
            val sTopicNorm = SmartSearchEngine.normalizePersian(s.topicFa)
            val sLatRaw = s.khuriLatin.lowercase()
            val sLatFold = SmartSearchEngine.foldLatinPhonetic(s.khuriLatin)
            val sLatLoose = ultraLooseLatin(sLatFold)

            var score = 0
            var fuzzy = false

            // Exact & prefix matches
            if (normFa.isNotEmpty() && sFaNorm == normFa) score = maxOf(score, 120)
            if (foldedLat.isNotEmpty() && sLatFold == foldedLat) score = maxOf(score, 120)
            if (sLatRaw == rawLower) score = maxOf(score, 125)

            if (normFa.isNotEmpty() && sFaNorm.contains(normFa)) {
                score = maxOf(score, if (sFaNorm.startsWith(normFa)) 98 else 85)
            }
            if (foldedLat.isNotEmpty() && sLatFold.contains(foldedLat)) {
                score = maxOf(score, if (sLatFold.startsWith(foldedLat)) 98 else 85)
            }
            if (sLatRaw.contains(rawLower)) {
                score = maxOf(score, 90)
            }
            if (normFa.isNotEmpty() && sTopicNorm.contains(normFa)) {
                score = maxOf(score, 45)
            }
            if (looseLat.length >= 3 && sLatLoose.contains(looseLat)) {
                score = maxOf(score, 62)
                fuzzy = true
            }

            // Token overlap scoring for multi-word queries
            if (normFaTokens.size >= 2) {
                val sTokens = sFaNorm.split(' ').filter { it.isNotEmpty() }.toSet()
                val hits = normFaTokens.count { t -> t in sTokens || sFaNorm.contains(t) }
                if (hits >= 2 || (hits == 1 && normFaTokens.size == 2)) {
                    val ratio = (hits * 72) / normFaTokens.size
                    if (ratio > score) {
                        score = ratio
                        fuzzy = hits < normFaTokens.size
                    }
                }
            }
            if (foldedLatTokens.size >= 2) {
                val sTokens = sLatFold.split(' ').filter { it.isNotEmpty() }.toSet()
                val hits = foldedLatTokens.count { t -> t in sTokens || sLatFold.contains(t) }
                if (hits >= 2 || (hits == 1 && foldedLatTokens.size == 2)) {
                    val ratio = (hits * 72) / foldedLatTokens.size
                    if (ratio > score) {
                        score = ratio
                        fuzzy = hits < foldedLatTokens.size
                    }
                }
            }

            if (score <= 0) null else SentenceSearchResult(sentence = s, score = score, isFuzzyMatch = fuzzy)
        }.sortedWith(
            compareByDescending<SentenceSearchResult> { it.score }
                .thenBy { SmartSearchEngine.extractFirstBookPage(it.sentence.pdfPage) }
                .thenBy { it.sentence.id }
        )
    }

    fun translate(
        rawInput: String,
        requestedDirection: TranslationDirection,
        allWords: List<VocabWordEntity>,
        allSentences: List<BookSentence>,
    ): TranslationResult {
        val trimmed = rawInput.trim()
        val resolvedDirection = if (requestedDirection == TranslationDirection.AUTO) {
            detectDirection(trimmed)
        } else {
            requestedDirection
        }

        if (trimmed.isEmpty()) {
            return TranslationResult(
                input = "",
                resolvedDirection = resolvedDirection,
                directWordMatches = emptyList(),
                sentenceMatches = emptyList(),
                tokenBreakdown = emptyList(),
                assembledTranslation = null,
                unmatchedCount = 0,
                noteFa = "واژه یا جملهٔ فارسی یا خوری را وارد کنید.",
            )
        }

        val isFaToKhuri = resolvedDirection == TranslationDirection.FA_TO_KHURI

        // 1. Direct dictionary lookup
        val scope = if (isFaToKhuri) DictionarySearchScope.PERSIAN else DictionarySearchScope.KHURI
        val directWordMatches = SmartSearchEngine.searchAndSort(
            words = allWords,
            rawQuery = trimmed,
            scope = scope,
            sortOrder = DictionarySortOrder.RELEVANCE,
            category = WordCategory.ALL,
            partOfSpeechFilter = "همه",
            onlyFavorites = false,
            onlyRecorded = false,
            onlyDifficult = false,
            onlyPending = false,
        ).take(12)

        // 2. Book sentences + word example sentences lookup
        val combinedSentences = buildList {
            addAll(allSentences)
            val seenLatin = allSentences.mapTo(HashSet()) { SmartSearchEngine.foldLatinPhonetic(it.khuriLatin) }
            for (w in allWords) {
                if (w.exampleKhuri.isNotBlank() && w.examplePersian.isNotBlank()) {
                    val key = SmartSearchEngine.foldLatinPhonetic(w.exampleKhuri)
                    if (key.isNotBlank() && seenLatin.add(key)) {
                        add(
                            BookSentence(
                                id = "ex_${w.id}",
                                khuriLatin = w.exampleKhuri,
                                persian = w.examplePersian,
                                topicFa = "مثال واژه",
                                pdfPage = w.pdfReference,
                                categoryId = w.categoryId,
                            )
                        )
                    }
                }
            }
        }
        val sentenceMatches = searchSentences(combinedSentences, trimmed).take(10)

        // 3. Build fast lookup indices for phrase & word tokenization
        val faIndex = HashMap<String, VocabWordEntity>(allWords.size * 2)
        val latFoldIndex = HashMap<String, VocabWordEntity>(allWords.size * 2)
        val latLooseIndex = HashMap<String, VocabWordEntity>(allWords.size * 2)
        val scriptIndex = HashMap<String, VocabWordEntity>(allWords.size)

        for (w in allWords) {
            for (syn in extractPersianSynonyms(w.persianMeaning)) {
                faIndex.putIfAbsent(syn, w)
            }
            val folded = SmartSearchEngine.foldLatinPhonetic(w.khuriLatin)
            if (folded.isNotBlank()) {
                latFoldIndex.putIfAbsent(folded, w)
                val loose = ultraLooseLatin(folded)
                if (loose.isNotBlank()) {
                    latLooseIndex.putIfAbsent(loose, w)
                }
            }
            val rawScript = SmartSearchEngine.normalizePersian(w.khuriScript)
            if (rawScript.isNotBlank()) {
                scriptIndex.putIfAbsent(rawScript, w)
            }
        }

        // 4. Greedy longest-phrase tokenization (window 3 -> 2 -> 1)
        val tokens = cleanTokens(trimmed, isPersian = isFaToKhuri)
        val breakdown = mutableListOf<TokenTranslation>()
        var idx = 0
        while (idx < tokens.size) {
            var matched = false
            val maxWindow = minOf(3, tokens.size - idx)
            for (win in maxWindow downTo 1) {
                val slice = tokens.subList(idx, idx + win).joinToString(" ")
                val wordMatch = if (isFaToKhuri) {
                    faIndex[slice]
                } else {
                    val f = SmartSearchEngine.foldLatinPhonetic(slice)
                    latFoldIndex[f] ?: scriptIndex[SmartSearchEngine.normalizePersian(slice)]
                }
                if (wordMatch != null) {
                    breakdown.add(
                        TokenTranslation(
                            sourceToken = slice,
                            targetText = if (isFaToKhuri) wordMatch.khuriLatin else wordMatch.persianMeaning,
                            matchedWord = wordMatch,
                            isPhrase = win > 1,
                            isApproximate = false,
                        )
                    )
                    idx += win
                    matched = true
                    break
                }
            }
            if (!matched) {
                val single = tokens[idx]
                val approxWord = if (isFaToKhuri) {
                    findPersianStemMatch(single, faIndex)
                } else {
                    findLatinApproxMatch(single, latFoldIndex, latLooseIndex)
                }
                if (approxWord != null) {
                    breakdown.add(
                        TokenTranslation(
                            sourceToken = single,
                            targetText = if (isFaToKhuri) approxWord.khuriLatin else approxWord.persianMeaning,
                            matchedWord = approxWord,
                            isPhrase = false,
                            isApproximate = true,
                        )
                    )
                } else {
                    breakdown.add(
                        TokenTranslation(
                            sourceToken = single,
                            targetText = null,
                            matchedWord = null,
                        )
                    )
                }
                idx += 1
            }
        }

        val unmatchedCount = breakdown.count { it.targetText == null }
        val approxCount = breakdown.count { it.isApproximate }
        val topSentence = sentenceMatches.firstOrNull()
        val topWord = directWordMatches.firstOrNull()

        val assembledTranslation: String?
        val noteFa: String

        when {
            topSentence != null && topSentence.score >= 95 -> {
                assembledTranslation = if (isFaToKhuri) topSentence.sentence.khuriLatin else topSentence.sentence.persian
                noteFa = "معادل دقیق جمله از کتاب بهرام فره‌وشی (${topSentence.sentence.pdfPage})."
            }
            tokens.size <= 2 && topWord != null && !topWord.isFuzzyMatch && topWord.score >= 95 -> {
                assembledTranslation = if (isFaToKhuri) topWord.word.khuriLatin else topWord.word.persianMeaning
                noteFa = "معادل مستقیم واژه از فرهنگ لغت (${topWord.word.pdfReference})."
            }
            breakdown.isNotEmpty() && unmatchedCount < breakdown.size -> {
                assembledTranslation = breakdown.joinToString(" ") { part ->
                    part.targetText ?: "[${part.sourceToken}]"
                }
                noteFa = when {
                    unmatchedCount == 0 && approxCount == 0 ->
                        "ترجمهٔ ترکیبی واژه‌به‌واژه بر اساس داده‌های کتاب."
                    unmatchedCount == 0 ->
                        "ترجمهٔ تقریبی واژه‌به‌واژه ($approxCount مورد بر پایهٔ ریشه/املای نزدیک)."
                    else ->
                        "ترجمهٔ جزئی: $unmatchedCount واژه در واژه‌نامه پیدا نشد و با [...] نمایش داده شده است."
                }
            }
            topWord != null -> {
                assembledTranslation = if (isFaToKhuri) topWord.word.khuriLatin else topWord.word.persianMeaning
                noteFa = if (topWord.isFuzzyMatch) {
                    "نزدیک‌ترین مورد مشابه در واژه‌نامه (${topWord.word.pdfReference})."
                } else {
                    "معادل مرتبط در واژه‌نامه (${topWord.word.pdfReference})."
                }
            }
            topSentence != null -> {
                assembledTranslation = if (isFaToKhuri) topSentence.sentence.khuriLatin else topSentence.sentence.persian
                noteFa = "نزدیک‌ترین جملهٔ مرتبط در کتاب (${topSentence.sentence.pdfPage})."
            }
            else -> {
                assembledTranslation = null
                noteFa = "معادل معتبری در واژه‌نامهٔ آفلاین فره‌وشی یافت نشد."
            }
        }

        return TranslationResult(
            input = trimmed,
            resolvedDirection = resolvedDirection,
            directWordMatches = directWordMatches,
            sentenceMatches = sentenceMatches,
            tokenBreakdown = breakdown,
            assembledTranslation = assembledTranslation,
            unmatchedCount = unmatchedCount,
            noteFa = noteFa,
        )
    }

    private fun findPersianStemMatch(
        token: String,
        faIndex: Map<String, VocabWordEntity>,
    ): VocabWordEntity? {
        if (token.length < 3) return null
        for (prefix in persianPrefixes) {
            if (token.startsWith(prefix)) {
                val stem = token.removePrefix(prefix)
                if (stem.length >= 2) {
                    faIndex[stem]?.let { return it }
                }
            }
        }
        for (suffix in persianSuffixes) {
            if (token.endsWith(suffix)) {
                val stem = token.removeSuffix(suffix)
                if (stem.length >= 2) {
                    faIndex[stem]?.let { return it }
                }
            }
        }
        for (prefix in persianPrefixes) {
            if (token.startsWith(prefix)) {
                val noPref = token.removePrefix(prefix)
                for (suffix in persianSuffixes) {
                    if (noPref.endsWith(suffix)) {
                        val stem = noPref.removeSuffix(suffix)
                        if (stem.length >= 2) {
                            faIndex[stem]?.let { return it }
                        }
                    }
                }
            }
        }
        return null
    }

    private fun findLatinApproxMatch(
        token: String,
        latFoldIndex: Map<String, VocabWordEntity>,
        latLooseIndex: Map<String, VocabWordEntity>,
    ): VocabWordEntity? {
        val folded = SmartSearchEngine.foldLatinPhonetic(token)
        if (folded.length < 2) return null
        val loose = ultraLooseLatin(folded)
        latLooseIndex[loose]?.let { return it }
        if (folded.length >= 4) {
            for ((key, word) in latFoldIndex) {
                if (key.length >= 4 && abs(key.length - folded.length) <= 1 && !key.contains(' ')) {
                    if (levenshtein(key, folded, 1) == 1) return word
                }
            }
        }
        return null
    }
}
