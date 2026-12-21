package com.example.data

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.Ringtone
import android.media.RingtoneManager
import android.util.Log
import com.example.R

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
