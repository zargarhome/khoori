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
    val storageMode: String = "auto",
    val message: String,
)

data class CpanelPullResult(
    val words: List<VocabWordEntity>,
    val quizzes: List<QuizAttemptEntity>,
    val studyLogs: List<StudyLogEntity>,
    val serverTime: Long,
    val storageMode: String = "auto",
)

data class CpanelPingResult(
    val version: String,
    val configuredMode: String,
    val activeMode: String,
    val allowClientModeSwitch: Boolean,
    val modeLocked: Boolean,
    val mysqlAvailable: Boolean,
    val fileStorageWritable: Boolean,
    val adminConfigured: Boolean,
    val message: String,
)

data class CpanelStorageBackendStats(
    val users: Int,
    val snapshots: Int,
    val sizeBytes: Long,
)

data class CpanelStorageStatusResult(
    val configuredMode: String,
    val activeMode: String,
    val allowClientModeSwitch: Boolean,
    val modeLocked: Boolean,
    val mysqlAvailable: Boolean,
    val mysqlStats: CpanelStorageBackendStats?,
    val fileStorageWritable: Boolean,
    val fileStats: CpanelStorageBackendStats?,
)

fun storageModeLabelFa(mode: String): String = when (mode.lowercase()) {
    "mysql" -> "دیتابیس MySQL"
    "file" -> "فایل JSON (بدون دیتابیس)"
    "auto" -> "خودکار (MySQL / فایل)"
    else -> mode
}

/**
 * HTTPS client for self-hosted dual-mode cPanel PHP backend (MySQL + database-free JSON files).
 * Validates HTTPS endpoints, sends Bearer auth & optional X-Storage-Mode headers, and surfaces Persian errors.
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
        storageMode: String,
        pendingChanges: Int,
        lastBackupAt: Long?,
        lastCloudSyncAt: Long?,
    ): SyncStatus {
        val cleanUrl = baseUrl.trim()
        val isConfigured = cleanUrl.isNotBlank() && apiToken.isNotBlank()
        val host = runCatching { URI(cleanUrl).host.orEmpty() }.getOrDefault("")
        val modeLabel = storageModeLabelFa(storageMode)
        val message = when {
            isConfigured && pendingChanges > 0 ->
                "متصل به هاست cPanel ($host · $modeLabel) — $pendingChanges تغییر آفلاین در صف همگام‌سازی است."
            isConfigured ->
                "متصل به هاست cPanel ($host · $modeLabel) — تمام داده‌ها روی دستگاه نیز به‌صورت آفلاین در دسترس‌اند."
            cleanUrl.isNotBlank() ->
                "آدرس هاست ثبت شده است ($modeLabel)؛ برای همگام‌سازی، وارد حساب کاربری شوید."
            else ->
                "حالت آفلاین کامل فعال است. برای همگام‌سازی با MySQL یا فایل JSON، آدرس هاست cPanel را وارد کنید."
        }
        return SyncStatus(
            isCloudConnected = isConfigured,
            isOfflineAvailable = true,
            serverHost = host,
            accountEmail = email,
            storageMode = storageMode,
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

    private fun Request.Builder.withStorageMode(storageMode: String): Request.Builder {
        val normalized = storageMode.lowercase().trim()
        if (normalized in listOf("auto", "mysql", "file")) {
            header("X-Storage-Mode", normalized)
        }
        return this
    }

    suspend fun testConnection(baseUrl: String, preferredMode: String = "auto"): Result<CpanelPingResult> =
        withContext(Dispatchers.IO) {
            runCatching {
                val url = validateEndpoint(baseUrl, "ping")
                val request = Request.Builder()
                    .url(url)
                    .withStorageMode(preferredMode)
                    .get()
                    .build()
                client.newCall(request).execute().use { resp ->
                    val body = resp.body?.string().orEmpty()
                    val json = runCatching { JSONObject(body) }.getOrNull()
                        ?: error("سرور پاسخ نامعتبر داد (${resp.code}). مسیر api.php را بررسی کنید.")
                    if (!resp.isSuccessful || !json.optBoolean("ok", false)) {
                        error(json.optString("error", json.optString("message", "پاسخ سرور معتبر نیست (${resp.code}).")))
                    }
                    val active = json.optString("activeMode", "mysql")
                    val configured = json.optString("configuredMode", "auto")
                    val version = json.optString("version", "v3")
                    CpanelPingResult(
                        version = version,
                        configuredMode = configured,
                        activeMode = active,
                        allowClientModeSwitch = json.optBoolean("allowClientModeSwitch", false),
                        modeLocked = json.optBoolean("modeLocked", false),
                        mysqlAvailable = json.optBoolean("mysqlAvailable", false),
                        fileStorageWritable = json.optBoolean("fileStorageWritable", false),
                        adminConfigured = json.optBoolean("adminConfigured", false),
                        message = json.optString(
                            "message",
                            "اتصال امن HTTPS برقرار است — حالت فعال: ${storageModeLabelFa(active)}",
                        ),
                    )
                }
            }
        }

    suspend fun loginOrRegister(
        baseUrl: String,
        email: String,
        password: String,
        isRegister: Boolean,
        preferredMode: String = "auto",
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
                .withStorageMode(preferredMode)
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
                val activeMode = json.optString("storageMode", preferredMode)
                CpanelAuthResult(
                    token = token,
                    email = json.optString("email", email.trim()),
                    storageMode = activeMode,
                    message = if (isRegister) {
                        "حساب کاربری روی ${storageModeLabelFa(activeMode)} ساخته شد."
                    } else {
                        "ورود به حساب (${storageModeLabelFa(activeMode)}) انجام شد."
                    },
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
        preferredMode: String = "auto",
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            require(apiToken.isNotBlank()) { "ابتدا وارد حساب هاست cPanel شوید." }
            val url = validateEndpoint(baseUrl, "push")
            val jsonBody = BackupJsonSerializer.exportToJson(words, quizzes, studyLogs)
            val request = Request.Builder()
                .url(url)
                .header("Authorization", "Bearer $apiToken")
                .withStorageMode(preferredMode)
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
                val activeMode = json.optString("storageMode", preferredMode)
                "$syncedCount واژه روی ${storageModeLabelFa(activeMode)} ذخیره شد."
            }
        }
    }

    suspend fun pullSync(
        baseUrl: String,
        apiToken: String,
        preferredMode: String = "auto",
    ): Result<CpanelPullResult> = withContext(Dispatchers.IO) {
        runCatching {
            require(apiToken.isNotBlank()) { "ابتدا وارد حساب هاست cPanel شوید." }
            val url = validateEndpoint(baseUrl, "pull")
            val request = Request.Builder()
                .url(url)
                .header("Authorization", "Bearer $apiToken")
                .withStorageMode(preferredMode)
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
                    storageMode = json.optString("storageMode", preferredMode),
                )
            }
        }
    }

    private fun parseBackendStats(obj: JSONObject?): CpanelStorageBackendStats? {
        obj ?: return null
        return CpanelStorageBackendStats(
            users = obj.optInt("users", 0),
            snapshots = obj.optInt("snapshots", 0),
            sizeBytes = obj.optLong("sizeBytes", 0L),
        )
    }

    suspend fun fetchStorageStatus(
        baseUrl: String,
        adminKey: String,
    ): Result<CpanelStorageStatusResult> = withContext(Dispatchers.IO) {
        runCatching {
            require(adminKey.isNotBlank()) { "کلید مدیریت سرور (admin_key) را وارد کنید." }
            val url = validateEndpoint(baseUrl, "storage_status")
            val request = Request.Builder()
                .url(url)
                .header("X-Admin-Key", adminKey.trim())
                .get()
                .build()
            client.newCall(request).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                val json = runCatching { JSONObject(body) }.getOrNull()
                    ?: error("پاسخ نامعتبر از سرور (${resp.code}).")
                if (!resp.isSuccessful || !json.optBoolean("ok", false)) {
                    error(json.optString("error", "خطا در دریافت وضعیت ذخیره‌سازی (${resp.code})."))
                }
                CpanelStorageStatusResult(
                    configuredMode = json.optString("configuredMode", "auto"),
                    activeMode = json.optString("activeMode", "unavailable"),
                    allowClientModeSwitch = json.optBoolean("allowClientModeSwitch", false),
                    modeLocked = json.optBoolean("modeLocked", false),
                    mysqlAvailable = json.optBoolean("mysqlAvailable", false),
                    mysqlStats = parseBackendStats(json.optJSONObject("mysqlStats")),
                    fileStorageWritable = json.optBoolean("fileStorageWritable", false),
                    fileStats = parseBackendStats(json.optJSONObject("fileStats")),
                )
            }
        }
    }

    suspend fun setServerStorageMode(
        baseUrl: String,
        adminKey: String,
        newMode: String,
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            require(adminKey.isNotBlank()) { "کلید مدیریت سرور (admin_key) را وارد کنید." }
            val safeMode = newMode.lowercase().trim()
            require(safeMode in listOf("auto", "mysql", "file")) { "حالت ذخیره‌سازی نامعتبر است." }
            val url = validateEndpoint(baseUrl, "set_mode")
            val payload = JSONObject().apply { put("storageMode", safeMode) }
            val request = Request.Builder()
                .url(url)
                .header("X-Admin-Key", adminKey.trim())
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(request).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                val json = runCatching { JSONObject(body) }.getOrNull()
                    ?: error("پاسخ نامعتبر از سرور (${resp.code}).")
                if (!resp.isSuccessful || !json.optBoolean("ok", false)) {
                    error(json.optString("error", "تغییر حالت ذخیره‌سازی ناموفق بود (${resp.code})."))
                }
                json.optString("message", "حالت ذخیره‌سازی سرور روی ${storageModeLabelFa(safeMode)} ذخیره شد.")
            }
        }
    }

    suspend fun migrateServerStorage(
        baseUrl: String,
        adminKey: String,
        direction: String,
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            require(adminKey.isNotBlank()) { "کلید مدیریت سرور (admin_key) را وارد کنید." }
            require(direction == "file_to_mysql" || direction == "mysql_to_file") {
                "جهت انتقال نامعتبر است."
            }
            val url = validateEndpoint(baseUrl, "migrate")
            val payload = JSONObject().apply { put("direction", direction) }
            val request = Request.Builder()
                .url(url)
                .header("X-Admin-Key", adminKey.trim())
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(request).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                val json = runCatching { JSONObject(body) }.getOrNull()
                    ?: error("پاسخ نامعتبر از سرور (${resp.code}).")
                if (!resp.isSuccessful || !json.optBoolean("ok", false)) {
                    error(json.optString("error", "انتقال داده‌ها ناموفق بود (${resp.code})."))
                }
                json.optString("message", "انتقال داده‌ها با موفقیت انجام شد.")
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
