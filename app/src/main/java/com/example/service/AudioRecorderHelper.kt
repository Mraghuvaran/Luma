package com.example.service

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File

/**
 * Robust audio recorder for microphone input using Android's MediaRecorder.
 * Captures audio to AAC/M4A format and encodes to Base64 for Gemini transcription
 * and Live API processing.
 */
class AudioRecorderHelper(private val context: Context) {

    private var mediaRecorder: MediaRecorder? = null
    private var currentAudioFile: File? = null
    private var amplitudeJob: Job? = null
    private var isRecording = false

    fun isCurrentlyRecording(): Boolean = isRecording

    /**
     * Starts recording audio from the microphone.
     * @param onAmplitudeUpdate Callback with normalized amplitude (0.0 to 1.0) for visualizer.
     */
    fun startRecording(
        scope: CoroutineScope,
        onAmplitudeUpdate: (Float) -> Unit = {}
    ): Boolean {
        if (isRecording) return true

        try {
            val audioFile = File(context.cacheDir, "luma_audio_${System.currentTimeMillis()}.m4a")
            currentAudioFile = audioFile

            val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }

            recorder.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioSamplingRate(44100)
                setAudioEncodingBitRate(128000)
                setOutputFile(audioFile.absolutePath)
                prepare()
                start()
            }

            mediaRecorder = recorder
            isRecording = true

            // Amplitude sampling loop
            amplitudeJob = scope.launch(Dispatchers.Default) {
                while (isActive && isRecording) {
                    val maxAmp = try {
                        mediaRecorder?.maxAmplitude ?: 0
                    } catch (e: Exception) {
                        0
                    }
                    val normalized = (maxAmp / 32767f).coerceIn(0.05f, 1f)
                    onAmplitudeUpdate(normalized)
                    delay(80)
                }
            }

            return true
        } catch (e: Exception) {
            Log.e("AudioRecorderHelper", "Failed to start audio recording", e)
            release()
            return false
        }
    }

    /**
     * Stops recording and returns the raw audio bytes read from the temporary cache file.
     * The cached m4a is always deleted afterwards (on success and on failure alike) so
     * recordings never linger in the app cache.
     */
    fun stopRecording(): AudioRecordingResult? {
        if (!isRecording) return null

        amplitudeJob?.cancel()
        amplitudeJob = null

        try {
            mediaRecorder?.stop()
        } catch (e: Exception) {
            Log.w("AudioRecorderHelper", "Exception stopping recorder: ${e.message}")
        } finally {
            try {
                mediaRecorder?.release()
            } catch (e: Exception) {
                // Ignore release errors
            }
            mediaRecorder = null
            isRecording = false
        }

        val file = currentAudioFile ?: return null
        currentAudioFile = null
        return try {
            if (!file.exists() || file.length() == 0L) {
                null
            } else {
                val bytes = file.readBytes()
                AudioRecordingResult(
                    file = file,
                    bytes = bytes,
                    mimeType = "audio/mp4",
                    durationMs = 0L // Approximate or calculated by player
                )
            }
        } finally {
            try {
                file.delete()
            } catch (e: Exception) {
                Log.w("AudioRecorderHelper", "Could not delete cached recording: ${e.message}")
            }
        }
    }

    fun release() {
        amplitudeJob?.cancel()
        amplitudeJob = null
        try {
            mediaRecorder?.stop()
        } catch (e: Exception) {
            // Ignore
        }
        try {
            mediaRecorder?.release()
        } catch (e: Exception) {
            // Ignore
        }
        mediaRecorder = null
        isRecording = false
        currentAudioFile?.let { file ->
            try {
                file.delete()
            } catch (e: Exception) {
                // Ignore: cache cleanup is best-effort
            }
        }
        currentAudioFile = null
    }
}

/**
 * In-memory result of one recording. [file] pointed at the temporary cache file, which is
 * deleted before this result is returned — only [bytes] remain usable.
 */
data class AudioRecordingResult(
    val file: File,
    val bytes: ByteArray,
    val mimeType: String = "audio/mp4",
    val durationMs: Long = 0L
)
