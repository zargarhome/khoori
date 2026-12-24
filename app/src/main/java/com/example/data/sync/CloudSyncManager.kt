package com.example.data.sync

import com.example.data.model.QuizAttemptEntity
import com.example.data.model.StudyLogEntity
import com.example.data.model.SyncStatus
import com.example.data.model.VocabWordEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URI
import java.util.concurrent.TimeUnit

data class CpanelAuthResult(
    val token: String,
    val email: String,
    val message: String,
)

data class CpanelPullResult(
    val words: List<VocabWordEntity>,
    val quizzes: List<QuizAttemptEntity>,
    val studyLogs: List<StudyLogEntity>,
    val serverTime: Long,
)

/**
 * HTTPS client for self-hosted cPanel PHP/MySQL sync backend (see cpanel_backend/api.php).
 * Validates HTTPS endpoints, sends Bearer auth tokens, and gracefully surfaces Persian errors.
 */
class CpanelSyncClient {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .build()

    fun buildStatus(
        baseUrl: String,
        email: String,
        apiToken: String,
        pendingChanges: Int,
        lastBackupAt: Long?,
        lastCloudSyncAt: Long?,
    ): SyncStatus {
        val cleanUrl = baseUrl.trim()
        val isConfigured = cleanUrl.isNotBlank() && apiToken.isNotBlank()
        val host = runCatching { URI(cleanUrl).host.orEmpty() }.getOrDefault("")
        val message = when {
            isConfigured && pendingChanges > 0 ->
                "متصل به هاست cPanel ($host) — $pendingChanges تغییر آفلاین در صف همگام‌سازی است."
            isConfigured ->
                "متصل به هاست cPanel ($host) — تمام داده‌ها روی دستگاه نیز به‌صورت آفلاین در دسترس‌اند."
            cleanUrl.isNotBlank() ->
                "آدرس هاست ثبت شده است؛ برای همگام‌سازی، وارد حساب کاربری شوید یا توکن API را وارد کنید."
            else ->
                "حالت آفلاین کامل فعال است. برای همگام‌سازی بین دستگاه‌ها، آدرس هاست اشتراکی cPanel خود را در تنظیمات وارد کنید."
        }
        return SyncStatus(
            isCloudConnected = isConfigured,
            isOfflineAvailable = true,
            serverHost = host,
            accountEmail = email,
            pendingChangesCount = pendingChanges,
            lastLocalBackupAt = lastBackupAt?.takeIf { it > 0L },
            lastCloudSyncAt = lastCloudSyncAt?.takeIf { it > 0L },
            statusMessage = message,
        )
    }

    private fun validateEndpoint(baseUrl: String, action: String): String {
        val trimmed = baseUrl.trim().trimEnd('/')
        require(trimmed.isNotBlank()) { "آدرس سرور cPanel را وارد کنید." }
        val uri = runCatching { URI(trimmed) }.getOrNull()
            ?: throw IllegalArgumentException("آدرس سرور معتبر نیست.")
        val scheme = uri.scheme?.lowercase().orEmpty()
        require(scheme == "https") {
            "برای امنیت اطلاعات، آدرس سرور باید با https:// شروع شود."
        }
        val endpoint = if (trimmed.endsWith(".php")) trimmed else "$trimmed/api.php"
        return "$endpoint?action=$action"
    }

    suspend fun testConnection(baseUrl: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val url = validateEndpoint(baseUrl, "ping")
            val request = Request.Builder().url(url).get().build()
            client.newCall(request).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    error("سرور پاسخ ناموفق داد (${resp.code}). مسیر api.php را بررسی کنید.")
                }
                val json = JSONObject(body)
                if (!json.optBoolean("ok", false)) {
                    error(json.optString("error", "پاسخ سرور معتبر نیست."))
                }
                "اتصال امن HTTPS به هاست cPanel برقرار است (${json.optString("version", "v2")})."
            }
        }
    }

    suspend fun loginOrRegister(
        baseUrl: String,
        email: String,
        password: String,
        isRegister: Boolean,
    ): Result<CpanelAuthResult> = withContext(Dispatchers.IO) {
        runCatching {
            require(email.isNotBlank() && email.contains("@")) { "ایمیل معتبر وارد کنید." }
            require(password.length >= 6) { "رمز عبور باید حداقل ۶ کاراکتر باشد." }
            val action = if (isRegister) "register" else "login"
            val url = validateEndpoint(baseUrl, action)
            val payload = JSONObject().apply {
                put("email", email.trim())
                put("password", password)
            }
            val request = Request.Builder()
                .url(url)
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(request).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                val json = runCatching { JSONObject(body) }.getOrNull()
                    ?: error("پاسخ نامعتبر از سرور (${resp.code}).")
                if (!resp.isSuccessful || !json.optBoolean("ok", false)) {
                    error(json.optString("error", "خطا در احراز هویت (${resp.code})."))
                }
                val token = json.getString("token")
                CpanelAuthResult(
                    token = token,
                    email = json.optString("email", email.trim()),
                    message = if (isRegister) "حساب کاربری روی هاست ساخته شد." else "ورود به حساب هاست انجام شد.",
                )
            }
        }
    }

    suspend fun pushSync(
        baseUrl: String,
        apiToken: String,
        words: List<VocabWordEntity>,
        quizzes: List<QuizAttemptEntity>,
        studyLogs: List<StudyLogEntity>,
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            require(apiToken.isNotBlank()) { "ابتدا وارد حساب هاست cPanel شوید." }
            val url = validateEndpoint(baseUrl, "push")
            val jsonBody = BackupJsonSerializer.exportToJson(words, quizzes, studyLogs)
            val request = Request.Builder()
                .url(url)
                .header("Authorization", "Bearer $apiToken")
                .post(jsonBody.toRequestBody(jsonMediaType))
                .build()
            client.newCall(request).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                val json = runCatching { JSONObject(body) }.getOrNull()
                    ?: error("پاسخ سرور قابل خواندن نیست (${resp.code}).")
                if (!resp.isSuccessful || !json.optBoolean("ok", false)) {
                    error(json.optString("error", "خطا در ارسال داده‌ها (${resp.code})."))
                }
                val syncedCount = json.optInt("wordsSynced", words.size)
                "$syncedCount واژه و سوابق یادگیری روی هاست cPanel ذخیره شد."
            }
        }
    }

    suspend fun pullSync(
        baseUrl: String,
        apiToken: String,
    ): Result<CpanelPullResult> = withContext(Dispatchers.IO) {
        runCatching {
            require(apiToken.isNotBlank()) { "ابتدا وارد حساب هاست cPanel شوید." }
            val url = validateEndpoint(baseUrl, "pull")
            val request = Request.Builder()
                .url(url)
                .header("Authorization", "Bearer $apiToken")
                .get()
                .build()
            client.newCall(request).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                val json = runCatching { JSONObject(body) }.getOrNull()
                    ?: error("پاسخ سرور قابل خواندن نیست (${resp.code}).")
                if (!resp.isSuccessful || !json.optBoolean("ok", false)) {
                    error(json.optString("error", "خطا در دریافت داده‌ها (${resp.code})."))
                }
                val (words, quizzes, logs) = BackupJsonSerializer.parseBackupFull(body)
                CpanelPullResult(
                    words = words,
                    quizzes = quizzes,
                    studyLogs = logs,
                    serverTime = json.optLong("serverTime", System.currentTimeMillis()),
                )
            }
        }
    }
}

data class FullBackupData(
    val words: List<VocabWordEntity>,
    val quizzes: List<QuizAttemptEntity>,
    val studyLogs: List<StudyLogEntity>,
)

object BackupJsonSerializer {

    fun exportToJson(
        words: List<VocabWordEntity>,
        quizzes: List<QuizAttemptEntity>,
        studyLogs: List<StudyLogEntity> = emptyList(),
    ): String {
        val root = JSONObject()
        root.put("format", "khuri_dialect_backup_v2")
        root.put("exportedAt", System.currentTimeMillis())

        val wordsArray = JSONArray()
        for (w in words) {
            wordsArray.put(
                JSONObject().apply {
                    put("khuriScript", w.khuriScript)
                    put("khuriLatin", w.khuriLatin)
                    put("persianMeaning", w.persianMeaning)
                    put("pronunciationHint", w.pronunciationHint)
                    put("partOfSpeech", w.partOfSpeech)
                    put("categoryId", w.categoryId)
                    put("notes", w.notes)
                    put("exampleKhuri", w.exampleKhuri)
                    put("examplePersian", w.examplePersian)
                    put("storyId", w.storyId ?: JSONObject.NULL)
                    put("pdfReference", w.pdfReference)
                    put("verificationNote", w.verificationNote)
                    put("isPendingApproval", w.isPendingApproval)
                    put("isDifficult", w.isDifficult)
                    put("isUserAdded", w.isUserAdded)
                    put("isFavorite", w.isFavorite)
                    put("reviewCount", w.reviewCount)
                    put("correctCount", w.correctCount)
                    put("streakCount", w.streakCount)
                    put("easeFactor", w.easeFactor.toDouble())
                    put("intervalDays", w.intervalDays)
                    put("masteryLevel", w.masteryLevel)
                    put("nextReviewAt", w.nextReviewAt)
                    put("lastReviewedAt", w.lastReviewedAt)
                    put("updatedAt", w.updatedAt)
                }
            )
        }
        root.put("words", wordsArray)

        val quizzesArray = JSONArray()
        for (q in quizzes) {
            quizzesArray.put(
                JSONObject().apply {
                    put("mode", q.mode)
                    put("totalQuestions", q.totalQuestions)
                    put("correctAnswers", q.correctAnswers)
                    put("durationSeconds", q.durationSeconds)
                    put("completedAt", q.completedAt)
                }
            )
        }
        root.put("quizzes", quizzesArray)

        val logsArray = JSONArray()
        for (l in studyLogs) {
            logsArray.put(
                JSONObject().apply {
                    put("dateIso", l.dateIso)
                    put("wordsReviewed", l.wordsReviewed)
                    put("quizzesCompleted", l.quizzesCompleted)
                    put("studySeconds", l.studySeconds)
                }
            )
        }
        root.put("studyLogs", logsArray)
        return root.toString(2)
    }

    fun parseBackup(jsonString: String): Pair<List<VocabWordEntity>, List<QuizAttemptEntity>> {
        val full = parseBackupFull(jsonString)
        return full.words to full.quizzes
    }

    fun parseBackupFull(jsonString: String): FullBackupData {
        val root = JSONObject(jsonString)
        val format = root.optString("format", "")
        if (format.isNotBlank()) {
            require(format == "khuri_dialect_backup_v1" || format == "khuri_dialect_backup_v2") {
                "فرمت فایل پشتیبان معتبر نیست."
            }
        }

        val words = mutableListOf<VocabWordEntity>()
        val wordsArray = root.optJSONArray("words") ?: JSONArray()
        for (i in 0 until wordsArray.length()) {
            val obj = wordsArray.getJSONObject(i)
            val storyRaw = if (obj.isNull("storyId")) null else obj.optString("storyId").takeIf { it.isNotBlank() }
            words.add(
                VocabWordEntity(
                    khuriScript = obj.getString("khuriScript"),
                    khuriLatin = obj.getString("khuriLatin"),
                    persianMeaning = obj.getString("persianMeaning"),
                    pronunciationHint = obj.optString("pronunciationHint", ""),
                    partOfSpeech = obj.optString("partOfSpeech", "اسم"),
                    categoryId = obj.optString("categoryId", "greetings"),
                    notes = obj.optString("notes", ""),
                    exampleKhuri = obj.optString("exampleKhuri", ""),
                    examplePersian = obj.optString("examplePersian", ""),
                    storyId = storyRaw,
                    pdfReference = obj.optString("pdfReference", ""),
                    verificationNote = obj.optString("verificationNote", "تأییدشده از منبع کتاب"),
                    isPendingApproval = obj.optBoolean("isPendingApproval", false),
                    isDifficult = obj.optBoolean("isDifficult", false),
                    isUserAdded = obj.optBoolean("isUserAdded", false),
                    isFavorite = obj.optBoolean("isFavorite", false),
                    syncDirty = false,
                    reviewCount = obj.optInt("reviewCount", 0),
                    correctCount = obj.optInt("correctCount", 0),
                    streakCount = obj.optInt("streakCount", 0),
                    easeFactor = obj.optDouble("easeFactor", 2.5).toFloat(),
                    intervalDays = obj.optInt("intervalDays", 0),
                    masteryLevel = obj.optInt("masteryLevel", 0),
                    nextReviewAt = obj.optLong("nextReviewAt", 0L),
                    lastReviewedAt = obj.optLong("lastReviewedAt", 0L),
                    updatedAt = obj.optLong("updatedAt", System.currentTimeMillis()),
                )
            )
        }

        val quizzes = mutableListOf<QuizAttemptEntity>()
        val quizzesArray = root.optJSONArray("quizzes") ?: JSONArray()
        for (i in 0 until quizzesArray.length()) {
            val obj = quizzesArray.getJSONObject(i)
            quizzes.add(
                QuizAttemptEntity(
                    mode = obj.optString("mode", "khuri_to_fa"),
                    totalQuestions = obj.optInt("totalQuestions", 0),
                    correctAnswers = obj.optInt("correctAnswers", 0),
                    durationSeconds = obj.optInt("durationSeconds", 60),
                    completedAt = obj.optLong("completedAt", System.currentTimeMillis()),
                )
            )
        }

        val logs = mutableListOf<StudyLogEntity>()
        val logsArray = root.optJSONArray("studyLogs") ?: JSONArray()
        for (i in 0 until logsArray.length()) {
            val obj = logsArray.getJSONObject(i)
            val dateIso = obj.optString("dateIso", "")
            if (dateIso.isNotBlank()) {
                logs.add(
                    StudyLogEntity(
                        dateIso = dateIso,
                        wordsReviewed = obj.optInt("wordsReviewed", 0),
                        quizzesCompleted = obj.optInt("quizzesCompleted", 0),
                        studySeconds = obj.optInt("studySeconds", 0),
                    )
                )
            }
        }
        return FullBackupData(words, quizzes, logs)
    }

    /**
     * Exports vocabulary to UTF-8 BOM CSV so Persian text opens cleanly in Excel.
     */
    fun exportToCsv(words: List<VocabWordEntity>): String {
        val sb = StringBuilder("\uFEFF")
        sb.appendLine("khuriScript,khuriLatin,persianMeaning,pronunciationHint,partOfSpeech,categoryId,exampleKhuri,examplePersian,notes,pdfReference,isDifficult,isFavorite")
        for (w in words) {
            sb.appendLine(
                listOf(
                    w.khuriScript,
                    w.khuriLatin,
                    w.persianMeaning,
                    w.pronunciationHint,
                    w.partOfSpeech,
                    w.categoryId,
                    w.exampleKhuri,
                    w.examplePersian,
                    w.notes,
                    w.pdfReference,
                    w.isDifficult.toString(),
                    w.isFavorite.toString(),
                ).joinToString(",") { escapeCsv(it) }
            )
        }
        return sb.toString()
    }

    fun parseCsv(rawCsv: String): List<VocabWordEntity> {
        val cleaned = rawCsv.removePrefix("\uFEFF").trim()
        if (cleaned.isEmpty()) return emptyList()
        val lines = parseCsvLines(cleaned)
        if (lines.size < 2) return emptyList()

        val result = mutableListOf<VocabWordEntity>()
        for (idx in 1 until lines.size) {
            val cols = lines[idx]
            if (cols.size < 3) continue
            val script = cols.getOrElse(0) { "" }.trim()
            val latin = cols.getOrElse(1) { "" }.trim()
            val meaning = cols.getOrElse(2) { "" }.trim()
            if (script.isEmpty() || meaning.isEmpty()) continue
            result.add(
                VocabWordEntity(
                    khuriScript = script,
                    khuriLatin = latin.ifBlank { script },
                    persianMeaning = meaning,
                    pronunciationHint = cols.getOrElse(3) { "" }.trim(),
                    partOfSpeech = cols.getOrElse(4) { "اسم" }.trim().ifBlank { "اسم" },
                    categoryId = cols.getOrElse(5) { "greetings" }.trim().ifBlank { "greetings" },
                    exampleKhuri = cols.getOrElse(6) { "" }.trim(),
                    examplePersian = cols.getOrElse(7) { "" }.trim(),
                    notes = cols.getOrElse(8) { "" }.trim(),
                    pdfReference = cols.getOrElse(9) { "ورود CSV" }.trim(),
                    verificationNote = "واردشده با CSV (نیازمند بررسی)",
                    isPendingApproval = true,
                    isDifficult = cols.getOrElse(10) { "false" }.trim().equals("true", ignoreCase = true),
                    isFavorite = cols.getOrElse(11) { "false" }.trim().equals("true", ignoreCase = true),
                    isUserAdded = true,
                    syncDirty = true,
                )
            )
        }
        return result
    }

    private fun escapeCsv(value: String): String {
        val needsQuote = value.contains(',') || value.contains('"') || value.contains('\n') || value.contains('\r')
        return if (needsQuote) "\"${value.replace("\"", "\"\"")}\"" else value
    }

    private fun parseCsvLines(csv: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val currentRow = mutableListOf<String>()
        val currentField = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < csv.length) {
            val ch = csv[i]
            when {
                inQuotes -> {
                    if (ch == '"') {
                        if (i + 1 < csv.length && csv[i + 1] == '"') {
                            currentField.append('"')
                            i++
                        } else {
                            inQuotes = false
                        }
                    } else {
                        currentField.append(ch)
                    }
                }
                ch == '"' -> inQuotes = true
                ch == ',' -> {
                    currentRow.add(currentField.toString())
                    currentField.clear()
                }
                ch == '\n' -> {
                    currentRow.add(currentField.toString())
                    currentField.clear()
                    if (currentRow.any { it.isNotBlank() }) rows.add(currentRow.toList())
                    currentRow.clear()
                }
                ch == '\r' -> Unit
                else -> currentField.append(ch)
            }
            i++
        }
        currentRow.add(currentField.toString())
        if (currentRow.any { it.isNotBlank() }) rows.add(currentRow.toList())
        return rows
    }
}
