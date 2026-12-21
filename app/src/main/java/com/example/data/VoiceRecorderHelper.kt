package com.example.data

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.media.PlaybackParams
import android.os.Build
import android.util.Log
import java.io.File

/**
 * Real Android voice note recorder and variable-speed player (1x, 1.5x, 2x)
 * with pause/resume/cancel and waveform amplitude sampling.
 */
class VoiceRecorderHelper(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var currentFile: File? = null
    private var player: MediaPlayer? = null
    private var activePlayingPath: String? = null

    fun startRecording(): Result<File> {
        return try {
            stopRecording()
            val dir = File(context.cacheDir, "voice_notes").apply { mkdirs() }
            val file = File(dir, "vn_voice_${System.currentTimeMillis()}.m4a")
            val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            mr.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(64000)
                setAudioSamplingRate(24000)
                setOutputFile(file.absolutePath)
                prepare()
                start()
            }
            recorder = mr
            currentFile = file
            Result.success(file)
        } catch (e: Exception) {
            Log.e("VoiceRecorder", "Failed to start recording", e)
            Result.failure(e)
        }
    }

    fun pauseRecording() {
        try {
            recorder?.pause()
        } catch (e: Exception) {
            Log.w("VoiceRecorder", "Pause failed: ${e.message}")
        }
    }

    fun resumeRecording() {
        try {
            recorder?.resume()
        } catch (e: Exception) {
            Log.w("VoiceRecorder", "Resume failed: ${e.message}")
        }
    }

    fun sampleAmplitude(): Float {
        return try {
            ((recorder?.maxAmplitude ?: 0) / 32767f).coerceIn(0.08f, 1.0f)
        } catch (_: Exception) {
            0.12f
        }
    }

    fun stopRecording(): File? {
        val file = currentFile
        try {
            recorder?.stop()
        } catch (_: Exception) {
        } finally {
            try {
                recorder?.release()
            } catch (_: Exception) {
            }
            recorder = null
            currentFile = null
        }
        return file?.takeIf { it.exists() && it.length() > 0L }
    }

    fun cancelRecording() {
        val file = currentFile
        stopRecording()
        file?.delete()
    }

    fun playAudio(
        filePath: String,
        speed: Float = 1.0f,
        onComplete: () -> Unit = {},
    ): Boolean {
        stopPlayback()
        if (filePath.isBlank() || !File(filePath).exists()) return false
        return try {
            val mp = MediaPlayer().apply {
                setDataSource(filePath)
                prepare()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    playbackParams = PlaybackParams().setSpeed(speed.coerceIn(0.5f, 2.5f))
                }
                setOnCompletionListener {
                    stopPlayback()
                    onComplete()
                }
                start()
            }
            player = mp
            activePlayingPath = filePath
            true
        } catch (e: Exception) {
            Log.e("VoiceRecorder", "Playback failed", e)
            stopPlayback()
            false
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                player?.let { mp ->
                    if (mp.isPlaying) {
                        mp.playbackParams = PlaybackParams().setSpeed(speed.coerceIn(0.5f, 2.5f))
                    }
                }
            }
        } catch (_: Exception) {
        }
    }

    fun isPlaying(filePath: String): Boolean = activePlayingPath == filePath && player?.isPlaying == true

    fun stopPlayback() {
        try {
            player?.let {
                if (it.isPlaying) it.stop()
                it.release()
            }
        } catch (_: Exception) {
        } finally {
            player = null
            activePlayingPath = null
        }
    }
}
