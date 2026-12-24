package com.example.data.search

import com.example.data.model.VocabWordEntity
import com.example.data.model.WordCategory

enum class DictionarySearchScope(val id: String, val labelFa: String) {
    ALL("all", "همه بخش‌ها"),
    KHURI("khuri", "واژه خوری"),
    PERSIAN("persian", "معنی فارسی"),
    PHONETIC("phonetic", "آوانگاری لاتین"),
    EXAMPLES("examples", "مثال و توضیحات"),
}

enum class DictionarySortOrder(val id: String, val labelFa: String) {
    RELEVANCE("relevance", "مرتبط‌ترین"),
    PERSIAN_ALPHA("persian_alpha", "الفبای فارسی"),
    LATIN_ALPHA("latin_alpha", "الفبای لاتین"),
    BOOK_PAGE("book_page", "صفحه کتاب"),
    MASTERY("mastery", "میزان تسلط"),
}

data class DictionarySearchResult(
    val word: VocabWordEntity,
    val score: Int = 0,
    val matchedFieldFa: String? = null,
    val isFuzzyMatch: Boolean = false,
)

/**
 * Fully offline smart search and ranking engine tailored for
 * Bahram Faravashi's "Vāže Nāme-ye Xūri" (Persian script + Latin phonetic alphabet).
 */
object SmartSearchEngine {

    val FARAVASHI_SYMBOLS: List<String> = listOf(
        "ā", "ä", "ē", "ī", "ō", "ū", "č", "ǰ", "š", "ž", "ɣ", "°", "~",
    )

    val PART_OF_SPEECH_FILTERS: List<String> = listOf(
        "همه", "اسم", "فعل", "صفت", "قید", "عبارت", "عدد", "ضمیر",
    )

    private val persianDiacritics = Regex("[\u064B-\u065F\u0670\u0640\u0610-\u061A\u06D6-\u06ED]")
    private val multiSpaces = Regex("\\s+")
    private val bookPageDigits = Regex("[0-9۰-۹٠-٩]+")

    fun normalizePersian(raw: String): String {
        if (raw.isEmpty()) return ""
        val sb = StringBuilder(raw.length)
        for (ch in raw) {
            when (ch) {
                'ي', 'ى', 'ئ', 'ێ' -> sb.append('ی')
                'ك' -> sb.append('ک')
                'ة', 'ۀ' -> sb.append('ه')
                'أ', 'إ', 'آ' -> sb.append('ا')
                'ؤ' -> sb.append('و')
                '\u200C', '\u200D', '\u200E', '\u200F' -> sb.append(' ')
                in '۰'..'۹' -> sb.append(('0'.code + (ch.code - '۰'.code)).toChar())
                in '٠'..'٩' -> sb.append(('0'.code + (ch.code - '٠'.code)).toChar())
                else -> sb.append(ch.lowercaseChar())
            }
        }
        return sb.toString()
            .replace(persianDiacritics, "")
            .replace(multiSpaces, " ")
            .trim()
    }

    /**
     * Folds Faravashi's Latin diacritics and special symbols into plain ASCII equivalents
     * so users can type e.g. "sala", "xosh", "shum", "juhu", or "guzh" offline.
     */
    fun foldLatinPhonetic(raw: String): String {
        if (raw.isEmpty()) return ""
        val sb = StringBuilder(raw.length + 4)
        for (ch in raw.lowercase()) {
            when (ch) {
                'ā', 'ä', 'ă', 'â', 'à', 'á' -> sb.append('a')
                'ē', 'ə', 'ë', 'ê', 'è', 'é' -> sb.append('e')
                'ī', 'î', 'ì', 'í', 'ï' -> sb.append('i')
                'ō', 'ö', 'ô', 'ò', 'ó' -> sb.append('o')
                'ū', 'ü', 'û', 'ù', 'ú' -> sb.append('u')
                'č' -> sb.append("ch")
                'ǰ', 'ǧ' -> sb.append('j')
                'š' -> sb.append("sh")
                'ž' -> sb.append("zh")
                'ɣ', 'ğ', 'ġ' -> sb.append("gh")
                'ň', 'ñ' -> sb.append('n')
                '°', '~', '\u02BC', '\'', '`' -> Unit
                '/', '-', '_', ',', '،', ';', '؛', '.', '?', '؟', '!', '(', ')' -> sb.append(' ')
                else -> sb.append(ch)
            }
        }
        return sb.toString().replace(multiSpaces, " ").trim()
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

    private fun scoreField(
        rawField: String,
        rawQuery: String,
        normQueryFa: String,
        foldedQueryLat: String,
        looseQueryLat: String,
        isLatinField: Boolean,
        weight: Int,
        fieldLabelFa: String,
    ): Triple<Int, String?, Boolean> {
        if (rawField.isBlank()) return Triple(0, null, false)

        val rawFieldLower = rawField.lowercase()
        val rawQueryLower = rawQuery.lowercase()

        // Exact raw match (preserves Faravashi diacritics like "sālā~" or "š")
        if (rawFieldLower == rawQueryLower) return Triple(weight * 12, fieldLabelFa, false)
        if (rawFieldLower.startsWith(rawQueryLower)) return Triple(weight * 10, fieldLabelFa, false)

        if (isLatinField) {
            val fieldFolded = foldLatinPhonetic(rawField)
            val fieldLoose = ultraLooseLatin(fieldFolded)
            val tokens = fieldFolded.split(' ').filter { it.isNotEmpty() }

            if (foldedQueryLat.isNotEmpty()) {
                when {
                    fieldFolded == foldedQueryLat -> return Triple(weight * 11, fieldLabelFa, false)
                    tokens.any { it == foldedQueryLat } -> return Triple(weight * 9, fieldLabelFa, false)
                    fieldFolded.startsWith(foldedQueryLat) -> return Triple(weight * 8, fieldLabelFa, false)
                    tokens.any { it.startsWith(foldedQueryLat) } -> return Triple(weight * 7, fieldLabelFa, false)
                    rawFieldLower.contains(rawQueryLower) -> return Triple(weight * 7, fieldLabelFa, false)
                    fieldFolded.contains(foldedQueryLat) -> return Triple(weight * 6, fieldLabelFa, false)
                }
            }
            if (looseQueryLat.length >= 2) {
                val looseTokens = fieldLoose.split(' ').filter { it.isNotEmpty() }
                if (looseTokens.any { it == looseQueryLat }) return Triple(weight * 6, fieldLabelFa, false)
                if (fieldLoose.contains(looseQueryLat)) return Triple(weight * 4, fieldLabelFa, false)
            }
            // Fuzzy fallback for typos on tokens >= 3 chars
            if (foldedQueryLat.length >= 3 && !foldedQueryLat.contains(' ')) {
                val maxDist = if (foldedQueryLat.length <= 4) 1 else 2
                for (tok in tokens) {
                    if (kotlin.math.abs(tok.length - foldedQueryLat.length) <= maxDist && tok.length >= 3) {
                        val d = levenshtein(tok, foldedQueryLat, maxDist)
                        if (d in 1..maxDist) {
                            return Triple(weight * (3 - d.coerceAtMost(2)).coerceAtLeast(1), "$fieldLabelFa (مشابه)", true)
                        }
                    }
                }
            }
        } else {
            val fieldNorm = normalizePersian(rawField)
            val tokens = fieldNorm.split(' ').filter { it.isNotEmpty() }
            if (normQueryFa.isNotEmpty()) {
                when {
                    fieldNorm == normQueryFa -> return Triple(weight * 11, fieldLabelFa, false)
                    tokens.any { it == normQueryFa } -> return Triple(weight * 9, fieldLabelFa, false)
                    fieldNorm.startsWith(normQueryFa) -> return Triple(weight * 8, fieldLabelFa, false)
                    tokens.any { it.startsWith(normQueryFa) } -> return Triple(weight * 7, fieldLabelFa, false)
                    fieldNorm.contains(normQueryFa) -> return Triple(weight * 6, fieldLabelFa, false)
                }
            }
            if (normQueryFa.length >= 3 && !normQueryFa.contains(' ')) {
                val maxDist = if (normQueryFa.length <= 4) 1 else 2
                for (tok in tokens) {
                    if (kotlin.math.abs(tok.length - normQueryFa.length) <= maxDist && tok.length >= 3) {
                        val d = levenshtein(tok, normQueryFa, maxDist)
                        if (d in 1..maxDist) {
                            return Triple(weight * (3 - d.coerceAtMost(2)).coerceAtLeast(1), "$fieldLabelFa (مشابه)", true)
                        }
                    }
                }
            }
        }

        return Triple(0, null, false)
    }

    private fun levenshtein(a: String, b: String, limit: Int): Int {
        if (a == b) return 0
        val n = a.length
        val m = b.length
        if (kotlin.math.abs(n - m) > limit) return limit + 1
        var prev = IntArray(m + 1) { it }
        var curr = IntArray(m + 1)
        for (i in 1..n) {
            curr[0] = i
            var minInRow = i
            for (j in 1..m) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                val v = minOf(
                    prev[j] + 1,
                    curr[j - 1] + 1,
                    prev[j - 1] + cost,
                )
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

    fun extractFirstBookPage(pdfReference: String): Int {
        val norm = normalizePersian(pdfReference)
        val match = bookPageDigits.find(norm) ?: return Int.MAX_VALUE
        return match.value.toIntOrNull() ?: Int.MAX_VALUE
    }

    fun searchAndSort(
        words: List<VocabWordEntity>,
        rawQuery: String,
        scope: DictionarySearchScope,
        sortOrder: DictionarySortOrder,
        category: WordCategory,
        partOfSpeechFilter: String,
        onlyFavorites: Boolean,
        onlyRecorded: Boolean,
        onlyDifficult: Boolean,
        onlyPending: Boolean,
    ): List<DictionarySearchResult> {
        val trimmedQuery = rawQuery.trim()
        val normQueryFa = normalizePersian(trimmedQuery)
        val foldedQueryLat = foldLatinPhonetic(trimmedQuery)
        val looseQueryLat = ultraLooseLatin(foldedQueryLat)
        val hasQuery = trimmedQuery.isNotEmpty()

        val matches = words.mapNotNull { w ->
            if (category != WordCategory.ALL && w.categoryId != category.id) return@mapNotNull null
            if (partOfSpeechFilter != "همه" && !w.partOfSpeech.contains(partOfSpeechFilter)) return@mapNotNull null
            if (onlyFavorites && !w.isFavorite) return@mapNotNull null
            if (onlyRecorded && w.userAudioPath.isNullOrBlank() && w.referenceAudioPath.isNullOrBlank()) return@mapNotNull null
            if (onlyDifficult && !w.isDifficult) return@mapNotNull null
            if (onlyPending && !w.isPendingApproval) return@mapNotNull null

            if (!hasQuery) {
                return@mapNotNull DictionarySearchResult(word = w)
            }

            var bestScore = 0
            var bestField: String? = null
            var bestFuzzy = false

            fun check(
                fieldText: String,
                isLatin: Boolean,
                weight: Int,
                label: String,
            ) {
                val (s, f, fz) = scoreField(
                    rawField = fieldText,
                    rawQuery = trimmedQuery,
                    normQueryFa = normQueryFa,
                    foldedQueryLat = foldedQueryLat,
                    looseQueryLat = looseQueryLat,
                    isLatinField = isLatin,
                    weight = weight,
                    fieldLabelFa = label,
                )
                if (s > bestScore) {
                    bestScore = s
                    bestField = f
                    bestFuzzy = fz
                }
            }

            when (scope) {
                DictionarySearchScope.ALL -> {
                    check(w.khuriScript, isLatin = false, weight = 12, label = "واژه خوری")
                    check(w.khuriLatin, isLatin = true, weight = 12, label = "آوانگاری لاتین")
                    check(w.persianMeaning, isLatin = false, weight = 10, label = "معنی فارسی")
                    check(w.pronunciationHint, isLatin = false, weight = 7, label = "راهنمای تلفظ")
                    check(w.partOfSpeech, isLatin = false, weight = 6, label = "نوع واژه")
                    check(w.exampleKhuri, isLatin = true, weight = 5, label = "مثال خوری")
                    check(w.examplePersian, isLatin = false, weight = 5, label = "ترجمه مثال")
                    check(w.notes, isLatin = false, weight = 4, label = "توضیحات")
                    check(w.pdfReference, isLatin = false, weight = 3, label = "مرجع کتاب")
                }
                DictionarySearchScope.KHURI -> {
                    check(w.khuriScript, isLatin = false, weight = 12, label = "واژه خوری")
                    check(w.khuriLatin, isLatin = true, weight = 10, label = "آوانگاری لاتین")
                }
                DictionarySearchScope.PERSIAN -> {
                    check(w.persianMeaning, isLatin = false, weight = 12, label = "معنی فارسی")
                }
                DictionarySearchScope.PHONETIC -> {
                    check(w.khuriLatin, isLatin = true, weight = 12, label = "آوانگاری لاتین")
                    check(w.pronunciationHint, isLatin = false, weight = 8, label = "راهنمای تلفظ")
                }
                DictionarySearchScope.EXAMPLES -> {
                    check(w.exampleKhuri, isLatin = true, weight = 10, label = "مثال خوری")
                    check(w.examplePersian, isLatin = false, weight = 10, label = "ترجمه مثال")
                    check(w.notes, isLatin = false, weight = 8, label = "توضیحات")
                    check(w.pdfReference, isLatin = false, weight = 5, label = "مرجع کتاب")
                }
            }

            if (bestScore <= 0) return@mapNotNull null

            val bonus = (if (w.isFavorite) 2 else 0) + (if (!w.referenceAudioPath.isNullOrBlank()) 1 else 0)
            DictionarySearchResult(
                word = w,
                score = bestScore + bonus,
                matchedFieldFa = bestField,
                isFuzzyMatch = bestFuzzy,
            )
        }

        return when (sortOrder) {
            DictionarySortOrder.RELEVANCE -> if (hasQuery) {
                matches.sortedWith(
                    compareByDescending<DictionarySearchResult> { it.score }
                        .thenByDescending { it.word.isFavorite }
                        .thenBy { foldLatinPhonetic(it.word.khuriLatin) }
                )
            } else {
                matches.sortedWith(
                    compareByDescending<DictionarySearchResult> { it.word.isFavorite }
                        .thenByDescending { it.word.isDifficult }
                        .thenBy { extractFirstBookPage(it.word.pdfReference) }
                        .thenBy { foldLatinPhonetic(it.word.khuriLatin) }
                )
            }
            DictionarySortOrder.PERSIAN_ALPHA -> matches.sortedBy { normalizePersian(it.word.persianMeaning) }
            DictionarySortOrder.LATIN_ALPHA -> matches.sortedBy { foldLatinPhonetic(it.word.khuriLatin) }
            DictionarySortOrder.BOOK_PAGE -> matches.sortedWith(
                compareBy<DictionarySearchResult> { extractFirstBookPage(it.word.pdfReference) }
                    .thenBy { foldLatinPhonetic(it.word.khuriLatin) }
            )
            DictionarySortOrder.MASTERY -> matches.sortedWith(
                compareByDescending<DictionarySearchResult> { it.word.masteryLevel }
                    .thenByDescending { it.word.retentionPercent }
                    .thenBy { foldLatinPhonetic(it.word.khuriLatin) }
            )
        }
    }
}
