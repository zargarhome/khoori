package com.example.audio

import android.content.Context
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.util.Locale

data class AudioPlaybackState(
    val activeKey: String? = null,
    val isPlaying: Boolean = false,
    val ttsReady: Boolean = false,
    val playbackSpeed: Float = 1.0f,
    val isLooping: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val sequenceLabel: String? = null,
    val sequenceIndex: Int = 0,
    val sequenceTotal: Int = 0,
    val lastError: String? = null,
)

sealed class SequenceItem {
    data class Recording(val key: String, val filePath: String, val label: String) : SequenceItem()
    data class Tts(val key: String, val khuriScript: String, val khuriLatin: String, val label: String) : SequenceItem()
}

class PronunciationPlayer(context: Context) {

    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private var tts: TextToSpeech? = null
    private var mediaPlayer: MediaPlayer? = null
    private var currentLocaleIsPersian = false

    private var currentSequence: List<SequenceItem> = emptyList()
    private var sequenceIndex = 0
    private var sequenceGapMs = 450L
    private var isPlayingSequence = false
    private var activeSingleTts: Triple<String, String, String>? = null
    private var activeSingleTtsSpeed: Float = 1.0f

    private val _state = MutableStateFlow(AudioPlaybackState())
    val state: StateFlow<AudioPlaybackState> = _state.asStateFlow()

    private val progressRunnable = object : Runnable {
        override fun run() {
            val mp = mediaPlayer ?: return
            val playing = runCatching { mp.isPlaying }.getOrDefault(false)
            if (playing) {
                val pos = runCatching { mp.currentPosition.toLong() }.getOrDefault(0L)
                val dur = runCatching { mp.duration.toLong() }.getOrDefault(0L)
                _state.value = _state.value.copy(
                    positionMs = pos.coerceAtLeast(0L),
                    durationMs = dur.coerceAtLeast(0L),
                )
                mainHandler.postDelayed(this, 80L)
            }
        }
    }

    init {
        tts = TextToSpeech(appContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val engine = tts ?: return@TextToSpeech
                val persian = Locale("fa", "IR")
                val faRes = engine.setLanguage(persian)
                if (faRes != TextToSpeech.LANG_MISSING_DATA && faRes != TextToSpeech.LANG_NOT_SUPPORTED) {
                    currentLocaleIsPersian = true
                } else {
                    val arRes = engine.setLanguage(Locale("ar"))
                    currentLocaleIsPersian =
                        arRes != TextToSpeech.LANG_MISSING_DATA && arRes != TextToSpeech.LANG_NOT_SUPPORTED
                    if (!currentLocaleIsPersian) {
                        engine.setLanguage(Locale.US)
                    }
                }
                engine.setSpeechRate(0.86f * _state.value.playbackSpeed)
                engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        _state.value = _state.value.copy(
                            activeKey = utteranceId,
                            isPlaying = true,
                            lastError = null,
                        )
                    }

                    override fun onDone(utteranceId: String?) {
                        mainHandler.post { handleItemFinished() }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        mainHandler.post {
                            activeSingleTts = null
                            isPlayingSequence = false
                            _state.value = _state.value.copy(
                                activeKey = null,
                                isPlaying = false,
                                positionMs = 0L,
                                durationMs = 0L,
                                sequenceLabel = null,
                                sequenceIndex = 0,
                                sequenceTotal = 0,
                                lastError = "پخش صدا روی این دستگاه پشتیبانی نمی‌شود.",
                            )
                        }
                    }
                })
                _state.value = _state.value.copy(ttsReady = true)
            } else {
                _state.value = _state.value.copy(
                    ttsReady = false,
                    lastError = "موتور خواندن متن (TTS) در دسترس نیست.",
                )
            }
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.6f, 1.5f)
        _state.value = _state.value.copy(playbackSpeed = clamped)
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                mediaPlayer?.let { mp ->
                    if (mp.isPlaying) {
                        mp.playbackParams = PlaybackParams().setSpeed(clamped)
                    }
                }
            }
        }
        runCatching { tts?.setSpeechRate(0.86f * clamped) }
    }

    fun toggleLooping() {
        val next = !_state.value.isLooping
        _state.value = _state.value.copy(isLooping = next)
        runCatching {
            if (!isPlayingSequence) {
                mediaPlayer?.isLooping = next
            }
        }
    }

    fun speakReference(key: String, khuriScript: String, khuriLatin: String, slow: Boolean = false) {
        stopPlayback()
        val spd = if (slow) 0.65f else _state.value.playbackSpeed
        activeSingleTts = Triple(key, khuriScript, khuriLatin)
        activeSingleTtsSpeed = spd
        playTtsInternal(key, khuriScript, khuriLatin, spd, null, 0, 0)
    }

    fun playRecording(key: String, filePath: String) {
        stopPlayback()
        activeSingleTts = null
        playRecordingInternal(key, filePath, null, 0, 0)
    }

    /**
     * Plays two or more audio items sequentially (e.g. Reference -> User take) for comparison.
     */
    fun playSequence(items: List<SequenceItem>, gapMs: Long = 450L) {
        if (items.isEmpty()) return
        stopPlayback()
        activeSingleTts = null
        currentSequence = items
        sequenceIndex = 0
        sequenceGapMs = gapMs.coerceIn(150L, 2000L)
        isPlayingSequence = true
        playCurrentSequenceItem()
    }

    private fun playCurrentSequenceItem() {
        val item = currentSequence.getOrNull(sequenceIndex) ?: run {
            isPlayingSequence = false
            _state.value = _state.value.copy(
                activeKey = null,
                isPlaying = false,
                positionMs = 0L,
                durationMs = 0L,
                sequenceLabel = null,
                sequenceIndex = 0,
                sequenceTotal = 0,
            )
            return
        }
        val step = sequenceIndex + 1
        val total = currentSequence.size
        when (item) {
            is SequenceItem.Recording -> playRecordingInternal(item.key, item.filePath, item.label, step, total)
            is SequenceItem.Tts -> playTtsInternal(
                key = item.key,
                khuriScript = item.khuriScript,
                khuriLatin = item.khuriLatin,
                speedMultiplier = _state.value.playbackSpeed,
                label = item.label,
                seqStep = step,
                seqTotal = total,
            )
        }
    }

    private fun handleItemFinished() {
        mainHandler.removeCallbacks(progressRunnable)
        if (isPlayingSequence) {
            val nextIdx = sequenceIndex + 1
            if (nextIdx < currentSequence.size) {
                sequenceIndex = nextIdx
                mainHandler.postDelayed({ playCurrentSequenceItem() }, sequenceGapMs)
                return
            } else if (_state.value.isLooping) {
                sequenceIndex = 0
                mainHandler.postDelayed({ playCurrentSequenceItem() }, sequenceGapMs + 250L)
                return
            } else {
                isPlayingSequence = false
                currentSequence = emptyList()
                _state.value = _state.value.copy(
                    activeKey = null,
                    isPlaying = false,
                    positionMs = 0L,
                    durationMs = 0L,
                    sequenceLabel = null,
                    sequenceIndex = 0,
                    sequenceTotal = 0,
                )
                return
            }
        }
        val replayTts = activeSingleTts
        if (_state.value.isLooping && replayTts != null) {
            mainHandler.postDelayed({
                if (_state.value.isLooping && activeSingleTts == replayTts) {
                    playTtsInternal(
                        replayTts.first,
                        replayTts.second,
                        replayTts.third,
                        activeSingleTtsSpeed,
                        null,
                        0,
                        0,
                    )
                }
            }, 450L)
            return
        }
        activeSingleTts = null
        _state.value = _state.value.copy(
            activeKey = null,
            isPlaying = false,
            positionMs = 0L,
            durationMs = 0L,
            sequenceLabel = null,
            sequenceIndex = 0,
            sequenceTotal = 0,
        )
    }

    private fun playTtsInternal(
        key: String,
        khuriScript: String,
        khuriLatin: String,
        speedMultiplier: Float,
        label: String?,
        seqStep: Int,
        seqTotal: Int,
    ) {
        val engine = tts
        if (engine == null || !_state.value.ttsReady) {
            _state.value = _state.value.copy(
                lastError = "موتور صوتی دستگاه آماده نیست. می‌توانید فایل صوتی واقعی گویشور را اضافه کنید.",
                sequenceLabel = null,
                sequenceIndex = 0,
                sequenceTotal = 0,
            )
            isPlayingSequence = false
            activeSingleTts = null
            return
        }
        engine.setSpeechRate((0.86f * speedMultiplier).coerceIn(0.45f, 1.8f))
        val textToSpeak = if (currentLocaleIsPersian && khuriScript.isNotBlank()) {
            khuriScript.replace("/", "، ").replace("~", "")
        } else {
            cleanLatinForTts(khuriLatin)
        }
        _state.value = _state.value.copy(
            activeKey = key,
            isPlaying = true,
            positionMs = 0L,
            durationMs = 0L,
            sequenceLabel = label,
            sequenceIndex = seqStep,
            sequenceTotal = seqTotal,
            lastError = null,
        )
        engine.speak(textToSpeak, TextToSpeech.QUEUE_FLUSH, null, key)
    }

    private fun playRecordingInternal(
        key: String,
        filePath: String,
        label: String?,
        seqStep: Int,
        seqTotal: Int,
    ) {
        val file = File(filePath)
        if (!file.exists()) {
            _state.value = _state.value.copy(
                activeKey = null,
                isPlaying = false,
                positionMs = 0L,
                durationMs = 0L,
                sequenceLabel = null,
                sequenceIndex = 0,
                sequenceTotal = 0,
                lastError = "فایل صوتی یافت نشد.",
            )
            isPlayingSequence = false
            return
        }
        try {
            mediaPlayer = MediaPlayer().apply {
                setDataSource(file.absolutePath)
                setOnPreparedListener { mp ->
                    val speed = _state.value.playbackSpeed
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && speed != 1.0f) {
                        runCatching {
                            mp.playbackParams = PlaybackParams().setSpeed(speed)
                        }
                    }
                    mp.isLooping = _state.value.isLooping && !isPlayingSequence
                    val dur = runCatching { mp.duration.toLong() }.getOrDefault(0L)
                    _state.value = _state.value.copy(
                        activeKey = key,
                        isPlaying = true,
                        positionMs = 0L,
                        durationMs = dur.coerceAtLeast(0L),
                        sequenceLabel = label,
                        sequenceIndex = seqStep,
                        sequenceTotal = seqTotal,
                        lastError = null,
                    )
                    mp.start()
                    mainHandler.post(progressRunnable)
                }
                setOnCompletionListener {
                    mainHandler.removeCallbacks(progressRunnable)
                    releasePlayer()
                    mainHandler.post { handleItemFinished() }
                }
                setOnErrorListener { _, _, _ ->
                    mainHandler.removeCallbacks(progressRunnable)
                    releasePlayer()
                    isPlayingSequence = false
                    _state.value = _state.value.copy(
                        activeKey = null,
                        isPlaying = false,
                        positionMs = 0L,
                        durationMs = 0L,
                        sequenceLabel = null,
                        sequenceIndex = 0,
                        sequenceTotal = 0,
                        lastError = "خطا در پخش فایل صوتی (پشتیبانی از MP3، WAV و M4A).",
                    )
                    true
                }
                prepareAsync()
            }
        } catch (_: Exception) {
            releasePlayer()
            isPlayingSequence = false
            _state.value = _state.value.copy(
                activeKey = null,
                isPlaying = false,
                positionMs = 0L,
                durationMs = 0L,
                sequenceLabel = null,
                sequenceIndex = 0,
                sequenceTotal = 0,
                lastError = "پخش این فرمت صوتی امکان‌پذیر نیست.",
            )
        }
    }

    fun stopPlayback() {
        mainHandler.removeCallbacksAndMessages(null)
        isPlayingSequence = false
        currentSequence = emptyList()
        activeSingleTts = null
        runCatching { tts?.stop() }
        releasePlayer()
        _state.value = _state.value.copy(
            activeKey = null,
            isPlaying = false,
            positionMs = 0L,
            durationMs = 0L,
            sequenceLabel = null,
            sequenceIndex = 0,
            sequenceTotal = 0,
        )
    }

    fun clearError() {
        _state.value = _state.value.copy(lastError = null)
    }

    private fun releasePlayer() {
        mainHandler.removeCallbacks(progressRunnable)
        runCatching { mediaPlayer?.stop() }
        runCatching { mediaPlayer?.release() }
        mediaPlayer = null
    }

    private fun cleanLatinForTts(raw: String): String {
        return raw
            .replace("ā", "aa")
            .replace("ä", "a")
            .replace("ē", "eh")
            .replace("ī", "ee")
            .replace("ō", "oo")
            .replace("ū", "oo")
            .replace("č", "ch")
            .replace("š", "sh")
            .replace("ž", "zh")
            .replace("ǰ", "j")
            .replace("ɣ", "gh")
            .replace("°", "")
            .replace("~", "n")
            .replace("/", ", ")
    }

    fun shutdown() {
        stopPlayback()
        runCatching { tts?.shutdown() }
        tts = null
    }
}
