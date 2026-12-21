package com.example.data

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import android.media.Ringtone
import android.media.RingtoneManager
import android.util.Log
import com.example.R
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Plays built-in luxury iOS-inspired and Android-native notification chimes,
 * ringtones, and the Netflix-style VN splash intro audio sting.
 */
class SoundEngine(private val context: Context) {
    private var mediaPlayer: MediaPlayer? = null
    private var systemRingtone: Ringtone? = null

    fun playIntroSting() {
        playRaw(R.raw.vn_intro_whoosh, loop = false, usage = AudioAttributes.USAGE_MEDIA)
    }

    /**
     * Subtle ascending soft pop (~75ms) played when the user sends a message.
     */
    fun playMessageSent() {
        playSynthAsync { sampleRate ->
            val durationMs = 75
            val count = (sampleRate * durationMs) / 1000
            val pcm = ShortArray(count)
            var phase = 0.0
            for (i in 0 until count) {
                val t = i.toDouble() / count
                val freq = 520.0 + (420.0 * t * t)
                phase += (2.0 * PI * freq) / sampleRate
                val attack = (i.toDouble() / (sampleRate * 0.006)).coerceIn(0.0, 1.0)
                val decay = exp(-t * 5.2)
                val sample = sin(phase) * attack * decay * 0.22
                pcm[i] = (sample * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
            pcm
        }
    }

    /**
     * Subtle warm two-note harmonic pluck (~190ms) played when an incoming message arrives.
     */
    fun playMessageReceived() {
        playSynthAsync { sampleRate ->
            val durationMs = 190
            val count = (sampleRate * durationMs) / 1000
            val pcm = ShortArray(count)
            val noteGapSamples = (sampleRate * 0.055).toInt()
            for (i in 0 until count) {
                val t1 = i.toDouble() / sampleRate
                val attack1 = (i.toDouble() / (sampleRate * 0.006)).coerceIn(0.0, 1.0)
                val env1 = attack1 * exp(-t1 * 18.0)
                var sample = sin(2.0 * PI * 784.0 * t1) * env1 * 0.16

                if (i >= noteGapSamples) {
                    val j = i - noteGapSamples
                    val t2 = j.toDouble() / sampleRate
                    val attack2 = (j.toDouble() / (sampleRate * 0.006)).coerceIn(0.0, 1.0)
                    val env2 = attack2 * exp(-t2 * 16.0)
                    sample += sin(2.0 * PI * 1174.66 * t2) * env2 * 0.18
                    sample += sin(2.0 * PI * 1567.98 * t2) * env2 * 0.05
                }
                pcm[i] = (sample * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
            pcm
        }
    }

    private fun playSynthAsync(generator: (sampleRate: Int) -> ShortArray) {
        Thread {
            try {
                val sampleRate = 24000
                val pcm = generator(sampleRate)
                val bufferBytes = pcm.size * 2
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .setBufferSizeInBytes(bufferBytes)
                    .build()
                track.write(pcm, 0, pcm.size)
                track.play()
                val sleepMs = ((pcm.size * 1000L) / sampleRate) + 40L
                Thread.sleep(sleepMs)
                track.stop()
                track.release()
            } catch (e: Exception) {
                Log.w("SoundEngine", "Subtle message sound failed: ${e.message}")
            }
        }.start()
    }

    fun playNotificationTone(tone: NotificationTone) {
        stop()
        when (tone) {
            NotificationTone.IOS_TRI -> playRaw(R.raw.vn_chime_ios_tri, false, AudioAttributes.USAGE_NOTIFICATION)
            NotificationTone.IOS_AURORA -> playRaw(R.raw.vn_chime_ios_aurora, false, AudioAttributes.USAGE_NOTIFICATION)
            NotificationTone.ANDROID_HORIZON -> playRaw(R.raw.vn_chime_android_horizon, false, AudioAttributes.USAGE_NOTIFICATION)
            NotificationTone.ANDROID_SYSTEM -> playSystemDefault(RingtoneManager.TYPE_NOTIFICATION)
        }
    }

    fun playRingtone(ringtone: CallRingtone, loop: Boolean = true) {
        stop()
        when (ringtone) {
            CallRingtone.IOS_PULSE -> playRaw(R.raw.vn_ringtone_ios_pulse, loop, AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
            CallRingtone.ANDROID_NOVA -> playRaw(R.raw.vn_ringtone_android_nova, loop, AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
            CallRingtone.ANDROID_SYSTEM -> playSystemDefault(RingtoneManager.TYPE_RINGTONE)
        }
    }

    private fun playRaw(resId: Int, loop: Boolean, usage: Int) {
        stop()
        try {
            val afd = context.resources.openRawResourceFd(resId) ?: return
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(usage)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                isLooping = loop
                setOnCompletionListener {
                    if (!loop) {
                        it.release()
                        if (mediaPlayer === it) mediaPlayer = null
                    }
                }
                prepare()
                start()
            }
            afd.close()
            mediaPlayer = player
        } catch (e: Exception) {
            Log.w("SoundEngine", "Failed to play raw sound $resId: ${e.message}")
        }
    }

    private fun playSystemDefault(type: Int) {
        try {
            val uri = RingtoneManager.getDefaultUri(type) ?: return
            val r = RingtoneManager.getRingtone(context, uri)
            systemRingtone = r
            r?.play()
        } catch (e: Exception) {
            Log.w("SoundEngine", "Failed to play system ringtone: ${e.message}")
        }
    }

    fun stop() {
        try {
            mediaPlayer?.let {
                if (it.isPlaying) it.stop()
                it.release()
            }
        } catch (_: Exception) {
        } finally {
            mediaPlayer = null
        }
        try {
            systemRingtone?.stop()
        } catch (_: Exception) {
        } finally {
            systemRingtone = null
        }
    }
}
