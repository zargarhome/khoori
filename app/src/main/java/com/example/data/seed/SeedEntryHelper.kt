package com.example.data.seed

import com.example.data.model.VocabWordEntity

/**
 * Shared compact record for authentic example sentences and conversations
 * transcribed directly from Bahram Faravashi's "Vāže Nāme-ye Xūri".
 */
data class BookSentence(
    val id: String,
    val khuriLatin: String,
    val persian: String,
    val topicFa: String,
    val pdfPage: String,
    val categoryId: String,
)

/**
 * Compact constructor helper for authentic vocabulary entries extracted from the book.
 * Parameter order: persianMeaning, khuriLatin, khuriScript, categoryId, pdfPage, pos, note.
 */
internal fun bw(
    fa: String,
    lat: String,
    script: String,
    cat: String,
    page: String,
    pos: String = "اسم",
    notes: String = "",
    exKhuri: String = "",
    exFa: String = "",
): VocabWordEntity = VocabWordEntity(
    khuriScript = script,
    khuriLatin = lat,
    persianMeaning = fa,
    pronunciationHint = script,
    partOfSpeech = pos,
    categoryId = cat,
    notes = notes,
    exampleKhuri = exKhuri,
    examplePersian = exFa,
    pdfReference = page,
    verificationNote = "تأییدشده از واژه‌نامه خوری بهرام فره‌وشی",
)

/**
 * Compact constructor helper for authentic book sentences & conversations.
 */
internal fun bs(
    id: String,
    lat: String,
    fa: String,
    topic: String,
    page: String,
    cat: String,
): BookSentence = BookSentence(
    id = id,
    khuriLatin = lat,
    persian = fa,
    topicFa = topic,
    pdfPage = page,
    categoryId = cat,
)
