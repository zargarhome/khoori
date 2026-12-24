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
    val sequenceLabel: String? = null,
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
    private var isPlayingSequence = false

    private val _state = MutableStateFlow(AudioPlaybackState())
    val state: StateFlow<AudioPlaybackState> = _state.asStateFlow()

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
                            _state.value = _state.value.copy(
                                activeKey = null,
                                isPlaying = false,
                                sequenceLabel = null,
                                lastError = "پخش صدا روی این دستگاه پشتیبانی نمی‌شود.",
                            )
                            isPlayingSequence = false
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
        _state.value = _state.value.copy(isLooping = !_state.value.isLooping)
    }

    fun speakReference(key: String, khuriScript: String, khuriLatin: String, slow: Boolean = false) {
        stopPlayback()
        playTtsInternal(key, khuriScript, khuriLatin, if (slow) 0.65f else _state.value.playbackSpeed, null)
    }

    fun playRecording(key: String, filePath: String) {
        stopPlayback()
        playRecordingInternal(key, filePath, null)
    }

    /**
     * Plays two or more audio items sequentially (e.g. Reference -> User take) for comparison.
     */
    fun playSequence(items: List<SequenceItem>) {
        if (items.isEmpty()) return
        stopPlayback()
        currentSequence = items
        sequenceIndex = 0
        isPlayingSequence = true
        playCurrentSequenceItem()
    }

    private fun playCurrentSequenceItem() {
        val item = currentSequence.getOrNull(sequenceIndex) ?: run {
            isPlayingSequence = false
            _state.value = _state.value.copy(activeKey = null, isPlaying = false, sequenceLabel = null)
            return
        }
        when (item) {
            is SequenceItem.Recording -> playRecordingInternal(item.key, item.filePath, item.label)
            is SequenceItem.Tts -> playTtsInternal(
                key = item.key,
                khuriScript = item.khuriScript,
                khuriLatin = item.khuriLatin,
                speedMultiplier = _state.value.playbackSpeed,
                label = item.label,
            )
        }
    }

    private fun handleItemFinished() {
        if (isPlayingSequence) {
            val nextIdx = sequenceIndex + 1
            if (nextIdx < currentSequence.size) {
                sequenceIndex = nextIdx
                mainHandler.postDelayed({ playCurrentSequenceItem() }, 350L)
                return
            } else if (_state.value.isLooping) {
                sequenceIndex = 0
                mainHandler.postDelayed({ playCurrentSequenceItem() }, 550L)
                return
            } else {
                isPlayingSequence = false
                currentSequence = emptyList()
                _state.value = _state.value.copy(activeKey = null, isPlaying = false, sequenceLabel = null)
                return
            }
        }
        if (_state.value.isLooping && _state.value.activeKey != null) {
            _state.value = _state.value.copy(activeKey = null, isPlaying = false)
            return
        }
        _state.value = _state.value.copy(activeKey = null, isPlaying = false, sequenceLabel = null)
    }

    private fun playTtsInternal(
        key: String,
        khuriScript: String,
        khuriLatin: String,
        speedMultiplier: Float,
        label: String?,
    ) {
        val engine = tts
        if (engine == null || !_state.value.ttsReady) {
            _state.value = _state.value.copy(
                lastError = "موتور صوتی دستگاه آماده نیست. می‌توانید فایل صوتی واقعی گویشور را اضافه کنید.",
                sequenceLabel = null,
            )
            isPlayingSequence = false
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
            sequenceLabel = label,
            lastError = null,
        )
        engine.speak(textToSpeak, TextToSpeech.QUEUE_FLUSH, null, key)
    }

    private fun playRecordingInternal(key: String, filePath: String, label: String?) {
        val file = File(filePath)
        if (!file.exists()) {
            _state.value = _state.value.copy(
                activeKey = null,
                isPlaying = false,
                sequenceLabel = null,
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
                    _state.value = _state.value.copy(
                        activeKey = key,
                        isPlaying = true,
                        sequenceLabel = label,
                        lastError = null,
                    )
                    mp.start()
                }
                setOnCompletionListener {
                    releasePlayer()
                    mainHandler.post { handleItemFinished() }
                }
                setOnErrorListener { _, _, _ ->
                    releasePlayer()
                    isPlayingSequence = false
                    _state.value = _state.value.copy(
                        activeKey = null,
                        isPlaying = false,
                        sequenceLabel = null,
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
                sequenceLabel = null,
                lastError = "پخش این فرمت صوتی امکان‌پذیر نیست.",
            )
        }
    }

    fun stopPlayback() {
        mainHandler.removeCallbacksAndMessages(null)
        isPlayingSequence = false
        currentSequence = emptyList()
        runCatching { tts?.stop() }
        releasePlayer()
        _state.value = _state.value.copy(activeKey = null, isPlaying = false, sequenceLabel = null)
    }

    fun clearError() {
        _state.value = _state.value.copy(lastError = null)
    }

    private fun releasePlayer() {
        runCatching { mediaPlayer?.stop() }
        runCatching { mediaPlayer?.release() }
        mediaPlayer = null
    }

    private fun cleanLatinForTts(raw: String): String {
        return raw
            .replace("ā", "aa")
            .replace("ē", "eh")
            .replace("ī", "ee")
            .replace("ō", "oo")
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
