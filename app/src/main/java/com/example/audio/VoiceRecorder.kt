package com.example.audio

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

data class RecordingState(
    val isRecording: Boolean = false,
    val activeWordId: Long? = null,
    val startedAtMs: Long = 0L,
    val elapsedMs: Long = 0L,
    val amplitudeLevel: Float = 0f,
    val waveformLevels: List<Float> = emptyList(),
    val error: String? = null,
)

class VoiceRecorder(context: Context) {

    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private var recorder: MediaRecorder? = null
    private var currentFile: File? = null

    private val _state = MutableStateFlow(RecordingState())
    val state: StateFlow<RecordingState> = _state.asStateFlow()

    private val meterRunnable = object : Runnable {
        override fun run() {
            val activeRecorder = recorder ?: return
            val current = _state.value
            if (!current.isRecording) return
            val rawAmp = runCatching { activeRecorder.maxAmplitude }.getOrDefault(0)
            // Normalize MediaRecorder amplitude (0..32767) with a gentle speech curve
            val normalized = (kotlin.math.sqrt((rawAmp / 32767f).coerceIn(0f, 1f))).coerceIn(0.05f, 1f)
            val updatedBars = (current.waveformLevels + normalized).takeLast(MAX_LIVE_BARS)
            _state.value = current.copy(
                elapsedMs = (System.currentTimeMillis() - current.startedAtMs).coerceAtLeast(0L),
                amplitudeLevel = normalized,
                waveformLevels = updatedBars,
            )
            mainHandler.postDelayed(this, METER_INTERVAL_MS)
        }
    }

    fun startRecording(wordId: Long): Boolean {
        stopRecording()
        return try {
            val dir = File(appContext.filesDir, "recordings").apply { mkdirs() }
            val outFile = File(dir, "khuri_rec_${wordId}_${System.currentTimeMillis()}.m4a")
            val mediaRecorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(appContext)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            mediaRecorder.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(96_000)
                setAudioSamplingRate(44_100)
                setOutputFile(outFile.absolutePath)
                prepare()
                start()
            }
            val now = System.currentTimeMillis()
            recorder = mediaRecorder
            currentFile = outFile
            _state.value = RecordingState(
                isRecording = true,
                activeWordId = wordId,
                startedAtMs = now,
                elapsedMs = 0L,
                amplitudeLevel = 0.08f,
                waveformLevels = listOf(0.08f),
                error = null,
            )
            mainHandler.postDelayed(meterRunnable, METER_INTERVAL_MS)
            true
        } catch (_: Exception) {
            cleanup()
            _state.value = RecordingState(
                isRecording = false,
                error = "شروع ضبط صدا ممکن نشد. دسترسی میکروفون را بررسی کنید.",
            )
            false
        }
    }

    fun stopRecording(): String? {
        mainHandler.removeCallbacks(meterRunnable)
        val file = currentFile
        val wasRecording = _state.value.isRecording
        if (!wasRecording || recorder == null) {
            cleanup()
            return null
        }
        return try {
            recorder?.stop()
            val validPath = file?.takeIf { it.exists() && it.length() > 0L }?.absolutePath
            cleanup()
            _state.value = RecordingState(isRecording = false, activeWordId = null)
            validPath
        } catch (_: Exception) {
            runCatching { file?.delete() }
            cleanup()
            _state.value = RecordingState(
                isRecording = false,
                error = "ضبط کوتاه بود؛ لطفاً دوباره امتحان کنید.",
            )
            null
        }
    }

    fun cancelRecording() {
        mainHandler.removeCallbacks(meterRunnable)
        val file = currentFile
        cleanup()
        runCatching { file?.delete() }
        _state.value = RecordingState(isRecording = false, activeWordId = null)
    }

    fun clearError() {
        _state.value = _state.value.copy(error = null)
    }

    private fun cleanup() {
        mainHandler.removeCallbacks(meterRunnable)
        runCatching { recorder?.release() }
        recorder = null
        currentFile = null
    }

    companion object {
        private const val METER_INTERVAL_MS = 85L
        private const val MAX_LIVE_BARS = 36
    }
}
