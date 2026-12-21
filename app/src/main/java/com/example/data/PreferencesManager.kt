package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.veraDataStore: DataStore<Preferences> by preferencesDataStore(name = "vera_negm_prefs")

class PreferencesManager(private val context: Context) {
    private object Keys {
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val ACCENT_CYAN = booleanPreferencesKey("accent_cyan")
        val LANGUAGE = stringPreferencesKey("language")
        val FONT_SCALE = floatPreferencesKey("font_scale")
        val BUBBLE_STYLE = stringPreferencesKey("bubble_style")
        val REDUCE_MOTION = booleanPreferencesKey("reduce_motion")
        val NOTIF_TONE = stringPreferencesKey("notif_tone")
        val CALL_RINGTONE = stringPreferencesKey("call_ringtone")
        val HIDE_PREVIEW = booleanPreferencesKey("hide_preview")
        val QUIET_HOURS = booleanPreferencesKey("quiet_hours")
        val NOTIFY_MESSAGES = booleanPreferencesKey("notify_messages")
        val NOTIFY_CALLS = booleanPreferencesKey("notify_calls")
        val NOTIFY_SOCIAL = booleanPreferencesKey("notify_social")
        val NOTIFY_SECURITY = booleanPreferencesKey("notify_security")
        val MESSAGE_SOUNDS = booleanPreferencesKey("message_sounds")
    }

    val preferencesFlow: Flow<VeraPreferences> = context.veraDataStore.data
        .catch { e ->
            if (e is IOException) emit(androidx.datastore.preferences.core.emptyPreferences())
            else throw e
        }
        .map { p ->
            VeraPreferences(
                darkTheme = p[Keys.DARK_THEME] ?: true,
                accentCyan = p[Keys.ACCENT_CYAN] ?: true,
                language = AppLanguage.entries.firstOrNull { it.code == p[Keys.LANGUAGE] } ?: AppLanguage.AR,
                fontScale = (p[Keys.FONT_SCALE] ?: 1.0f).coerceIn(0.85f, 1.25f),
                bubbleStyle = ChatBubbleStyle.entries.firstOrNull { it.name == p[Keys.BUBBLE_STYLE] } ?: ChatBubbleStyle.GLASS,
                reduceMotion = p[Keys.REDUCE_MOTION] ?: false,
                notificationTone = NotificationTone.entries.firstOrNull { it.key == p[Keys.NOTIF_TONE] } ?: NotificationTone.IOS_TRI,
                callRingtone = CallRingtone.entries.firstOrNull { it.key == p[Keys.CALL_RINGTONE] } ?: CallRingtone.IOS_PULSE,
                hideMessagePreview = p[Keys.HIDE_PREVIEW] ?: false,
                quietHoursEnabled = p[Keys.QUIET_HOURS] ?: false,
                notifyMessages = p[Keys.NOTIFY_MESSAGES] ?: true,
                notifyCalls = p[Keys.NOTIFY_CALLS] ?: true,
                notifySocial = p[Keys.NOTIFY_SOCIAL] ?: true,
                notifySecurity = p[Keys.NOTIFY_SECURITY] ?: true,
                messageSoundsEnabled = p[Keys.MESSAGE_SOUNDS] ?: true,
            )
        }

    suspend fun update(transform: (VeraPreferences) -> VeraPreferences) {
        context.veraDataStore.edit { p ->
            val current = VeraPreferences(
                darkTheme = p[Keys.DARK_THEME] ?: true,
                accentCyan = p[Keys.ACCENT_CYAN] ?: true,
                language = AppLanguage.entries.firstOrNull { it.code == p[Keys.LANGUAGE] } ?: AppLanguage.AR,
                fontScale = p[Keys.FONT_SCALE] ?: 1.0f,
                bubbleStyle = ChatBubbleStyle.entries.firstOrNull { it.name == p[Keys.BUBBLE_STYLE] } ?: ChatBubbleStyle.GLASS,
                reduceMotion = p[Keys.REDUCE_MOTION] ?: false,
                notificationTone = NotificationTone.entries.firstOrNull { it.key == p[Keys.NOTIF_TONE] } ?: NotificationTone.IOS_TRI,
                callRingtone = CallRingtone.entries.firstOrNull { it.key == p[Keys.CALL_RINGTONE] } ?: CallRingtone.IOS_PULSE,
                hideMessagePreview = p[Keys.HIDE_PREVIEW] ?: false,
                quietHoursEnabled = p[Keys.QUIET_HOURS] ?: false,
                notifyMessages = p[Keys.NOTIFY_MESSAGES] ?: true,
                notifyCalls = p[Keys.NOTIFY_CALLS] ?: true,
                notifySocial = p[Keys.NOTIFY_SOCIAL] ?: true,
                notifySecurity = p[Keys.NOTIFY_SECURITY] ?: true,
                messageSoundsEnabled = p[Keys.MESSAGE_SOUNDS] ?: true,
            )
            val next = transform(current)
            p[Keys.DARK_THEME] = next.darkTheme
            p[Keys.ACCENT_CYAN] = next.accentCyan
            p[Keys.LANGUAGE] = next.language.code
            p[Keys.FONT_SCALE] = next.fontScale.coerceIn(0.85f, 1.25f)
            p[Keys.BUBBLE_STYLE] = next.bubbleStyle.name
            p[Keys.REDUCE_MOTION] = next.reduceMotion
            p[Keys.NOTIF_TONE] = next.notificationTone.key
            p[Keys.CALL_RINGTONE] = next.callRingtone.key
            p[Keys.HIDE_PREVIEW] = next.hideMessagePreview
            p[Keys.QUIET_HOURS] = next.quietHoursEnabled
            p[Keys.NOTIFY_MESSAGES] = next.notifyMessages
            p[Keys.NOTIFY_CALLS] = next.notifyCalls
            p[Keys.NOTIFY_SOCIAL] = next.notifySocial
            p[Keys.NOTIFY_SECURITY] = next.notifySecurity
            p[Keys.MESSAGE_SOUNDS] = next.messageSoundsEnabled
        }
    }
}
