package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.AppLanguage
import com.example.data.CallRingtone
import com.example.data.ChatBubbleStyle
import com.example.data.LinkedDevice
import com.example.data.NotificationTone
import com.example.data.SoundEngine
import com.example.data.VeraPreferences
import com.example.ui.components.GlassCard
import com.example.ui.theme.LocalVnColors

@Composable
fun ControlCenterScreen(
    preferences: VeraPreferences,
    linkedDevices: List<LinkedDevice>,
    isAdmin: Boolean,
    soundEngine: SoundEngine,
    onUpdatePrefs: ((VeraPreferences) -> VeraPreferences) -> Unit,
    onScanDesktopQr: () -> Unit,
    onRevokeDevice: (String) -> Unit,
    onOpenAdminDashboard: () -> Unit,
    onReplayIntro: () -> Unit,
    onSignOut: () -> Unit,
) {
    val vn = LocalVnColors.current
    val isAr = preferences.language == AppLanguage.AR

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Appearance Studio
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Palette, null, tint = vn.accentPrimary)
                        Text(if (isAr) "Appearance Studio — استوديو المظهر" else "Appearance Studio", style = MaterialTheme.typography.titleMedium)
                    }
                    PrefSwitchRow(if (isAr) "الوضع الداكن الفاخر" else "Dark Luxury Mode", preferences.darkTheme) { v ->
                        onUpdatePrefs { it.copy(darkTheme = v) }
                    }
                    PrefSwitchRow(if (isAr) "تقليل الحركة والانتقالات" else "Reduce Motion", preferences.reduceMotion) { v ->
                        onUpdatePrefs { it.copy(reduceMotion = v) }
                    }
                    Text(if (isAr) "هوية الشعار والألوان" else "Logo Accent Style", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = preferences.accentCyan,
                            onClick = { onUpdatePrefs { it.copy(accentCyan = true) } },
                            label = { Text("Electric Cyan") },
                            modifier = Modifier.testTag("accent_cyan_chip"),
                        )
                        FilterChip(
                            selected = !preferences.accentCyan,
                            onClick = { onUpdatePrefs { it.copy(accentCyan = false) } },
                            label = { Text("Crimson VN") },
                            modifier = Modifier.testTag("accent_crimson_chip"),
                        )
                    }

                    Text(if (isAr) "اللغة والاتجاه (RTL / LTR)" else "Language (RTL / LTR)", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = isAr,
                            onClick = { onUpdatePrefs { it.copy(language = AppLanguage.AR) } },
                            label = { Text("العربية (RTL)") },
                        )
                        FilterChip(
                            selected = !isAr,
                            onClick = { onUpdatePrefs { it.copy(language = AppLanguage.EN) } },
                            label = { Text("English (LTR)") },
                        )
                    }

                    Text(if (isAr) "شكل فقاعات الرسائل" else "Bubble Style", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ChatBubbleStyle.entries.forEach { st ->
                            FilterChip(
                                selected = preferences.bubbleStyle == st,
                                onClick = { onUpdatePrefs { it.copy(bubbleStyle = st) } },
                                label = { Text(st.name) },
                            )
                        }
                    }

                    Text(if (isAr) "حجم الخط: ${(preferences.fontScale * 100).toInt()}%" else "Font Scale: ${(preferences.fontScale * 100).toInt()}%")
                    Slider(
                        value = preferences.fontScale,
                        onValueChange = { v -> onUpdatePrefs { it.copy(fontScale = v) } },
                        valueRange = 0.85f..1.25f,
                    )
                    OutlinedButton(onClick = onReplayIntro, modifier = Modifier.fillMaxWidth().testTag("replay_intro_button")) {
                        Text(if (isAr) "إعادة تشغيل مقدمة VN المتحركة (Netflix Style)" else "Replay Animated VN Intro")
                    }
                }
            }
        }

        // Sound Studio: iOS-style & Android native chimes/ringtones
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.MusicNote, null, tint = vn.accentPrimary)
                        Text(if (isAr) "أصوات الإشعارات والرنين (iOS + Android)" else "Sound Studio (iOS + Android)", style = MaterialTheme.typography.titleMedium)
                    }

                    PrefSwitchRow(
                        label = if (isAr) "أصوات إرسال واستلام الرسائل" else "Message Send & Receive Sounds",
                        checked = preferences.messageSoundsEnabled,
                    ) { enabled ->
                        onUpdatePrefs { it.copy(messageSoundsEnabled = enabled) }
                        if (enabled) soundEngine.playMessageSent()
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = { soundEngine.playMessageSent() },
                            modifier = Modifier.weight(1f).testTag("preview_msg_sent_sound"),
                        ) {
                            Icon(Icons.Rounded.VolumeUp, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isAr) "صوت الإرسال" else "Sent")
                        }
                        OutlinedButton(
                            onClick = { soundEngine.playMessageReceived() },
                            modifier = Modifier.weight(1f).testTag("preview_msg_received_sound"),
                        ) {
                            Icon(Icons.Rounded.VolumeUp, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isAr) "صوت الاستلام" else "Received")
                        }
                    }

                    Spacer(Modifier.height(4.dp))
                    Text(if (isAr) "نغمة الإشعارات" else "Notification Tone", style = MaterialTheme.typography.labelLarge)
                    NotificationTone.entries.forEach { tone ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            FilterChip(
                                selected = preferences.notificationTone == tone,
                                onClick = {
                                    onUpdatePrefs { it.copy(notificationTone = tone) }
                                    soundEngine.playNotificationTone(tone)
                                },
                                label = { Text(if (isAr) tone.arLabel else tone.enLabel) },
                            )
                            IconButton(
                                onClick = { soundEngine.playNotificationTone(tone) },
                                modifier = Modifier.testTag("preview_tone_${tone.key}"),
                            ) {
                                Icon(Icons.Rounded.VolumeUp, contentDescription = "معاينة النغمة", tint = vn.accentPrimary)
                            }
                        }
                    }

                    Spacer(Modifier.height(4.dp))
                    Text(if (isAr) "نغمة المكالمات (الرنين)" else "Call Ringtone", style = MaterialTheme.typography.labelLarge)
                    CallRingtone.entries.forEach { ring ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            FilterChip(
                                selected = preferences.callRingtone == ring,
                                onClick = {
                                    onUpdatePrefs { it.copy(callRingtone = ring) }
                                    soundEngine.playRingtone(ring, loop = false)
                                },
                                label = { Text(if (isAr) ring.arLabel else ring.enLabel) },
                            )
                            IconButton(
                                onClick = { soundEngine.playRingtone(ring, loop = false) },
                                modifier = Modifier.testTag("preview_ring_${ring.key}"),
                            ) {
                                Icon(Icons.Rounded.VolumeUp, contentDescription = "معاينة الرنين", tint = vn.accentPrimary)
                            }
                        }
                    }
                }
            }
        }

        // Linked Devices & QR Desktop Web Login
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Computer, null, tint = vn.accentPrimary)
                        Text(if (isAr) "الأجهزة المرتبطة (دخول الويب عبر QR)" else "Linked Devices (QR Web Login)", style = MaterialTheme.typography.titleMedium)
                    }
                    Button(
                        onClick = onScanDesktopQr,
                        modifier = Modifier.fillMaxWidth().testTag("scan_desktop_qr_button"),
                    ) {
                        Icon(Icons.Rounded.QrCodeScanner, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (isAr) "ربط جهاز كمبيوتر (مسح QR)" else "Link Desktop Device (Scan QR)")
                    }
                }
            }
        }

        items(linkedDevices, key = { it.id }) { dev ->
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(dev.deviceName, style = MaterialTheme.typography.titleMedium)
                        Text("${dev.browser} • ${dev.approxLocation}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { onRevokeDevice(dev.id) }) {
                        Icon(Icons.Rounded.Delete, contentDescription = "إزالة الجهاز", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }

        // Owner Admin Dashboard entry (verified admin only)
        if (isAdmin) {
            item {
                Button(
                    onClick = onOpenAdminDashboard,
                    modifier = Modifier.fillMaxWidth().testTag("open_admin_dashboard"),
                ) {
                    Icon(Icons.Rounded.AdminPanelSettings, null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (isAr) "لوحة المالك والتوثيق الأزرق" else "Owner Verification Dashboard")
                }
            }
        }

        // Sign out
        item {
            OutlinedButton(
                onClick = onSignOut,
                modifier = Modifier.fillMaxWidth().testTag("sign_out_button"),
            ) {
                Icon(Icons.Rounded.Logout, null)
                Spacer(Modifier.width(8.dp))
                Text(if (isAr) "تسجيل الخروج" else "Sign Out")
            }
        }
    }
}
