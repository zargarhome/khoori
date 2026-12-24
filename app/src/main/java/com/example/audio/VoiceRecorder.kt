package com.example.audio

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

data class RecordingState(
    val isRecording: Boolean = false,
    val activeWordId: Long? = null,
    val startedAtMs: Long = 0L,
    val error: String? = null,
)

class VoiceRecorder(context: Context) {

    private val appContext = context.applicationContext
    private var recorder: MediaRecorder? = null
    private var currentFile: File? = null

    private val _state = MutableStateFlow(RecordingState())
    val state: StateFlow<RecordingState> = _state.asStateFlow()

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
            recorder = mediaRecorder
            currentFile = outFile
            _state.value = RecordingState(
                isRecording = true,
                activeWordId = wordId,
                startedAtMs = System.currentTimeMillis(),
                error = null,
            )
            true
        } catch (e: Exception) {
            cleanup()
            _state.value = RecordingState(
                isRecording = false,
                error = "شروع ضبط صدا ممکن نشد. دسترسی میکروفون را بررسی کنید.",
            )
            false
        }
    }

    fun stopRecording(): String? {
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
        val file = currentFile
        cleanup()
        runCatching { file?.delete() }
        _state.value = RecordingState(isRecording = false, activeWordId = null)
    }

    fun clearError() {
        _state.value = _state.value.copy(error = null)
    }

    private fun cleanup() {
        runCatching { recorder?.release() }
        recorder = null
        currentFile = null
    }
}
