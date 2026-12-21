package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.NotificationItem
import com.example.data.VeraNotificationHelper
import com.example.data.VeraPreferences
import com.example.ui.components.GlassCard
import com.example.ui.components.VnVerifiedBadge
import com.example.ui.theme.LocalVnColors

@Composable
fun NotificationsScreen(
    notifications: List<NotificationItem>,
    preferences: VeraPreferences,
    isAr: Boolean,
    onMarkRead: (String) -> Unit,
    onUpdatePrefs: ((VeraPreferences) -> VeraPreferences) -> Unit,
) {
    val vn = LocalVnColors.current
    val context = LocalContext.current
    var hasPerm by remember { mutableStateOf(VeraNotificationHelper.hasNotificationPermission(context)) }
    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPerm = granted
        if (granted) VeraNotificationHelper.showTestNotification(context, isAr)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.NotificationsActive, null, tint = vn.accentPrimary)
                        Text(if (isAr) "محرك إشعارات VERA NEGM" else "Notifications Engine", style = MaterialTheme.typography.titleMedium)
                    }
                    Button(
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasPerm) {
                                permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                VeraNotificationHelper.showTestNotification(context, isAr)
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("test_notification_btn"),
                    ) {
                        Icon(Icons.Rounded.NotificationsActive, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (hasPerm) (if (isAr) "إرسال إشعار اختباري فوري" else "Send Test Notification")
                            else (if (isAr) "تفعيل الإشعارات على الجهاز" else "Enable Device Notifications")
                        )
                    }
                    PrefSwitchRow(if (isAr) "إخفاء معاينة الرسالة" else "Hide message preview", preferences.hideMessagePreview) { v ->
                        onUpdatePrefs { it.copy(hideMessagePreview = v) }
                    }
                    PrefSwitchRow(if (isAr) "ساعات الهدوء" else "Quiet Hours", preferences.quietHoursEnabled) { v ->
                        onUpdatePrefs { it.copy(quietHoursEnabled = v) }
                    }
                    PrefSwitchRow(if (isAr) "إشعارات الرسائل" else "Messages", preferences.notifyMessages) { v ->
                        onUpdatePrefs { it.copy(notifyMessages = v) }
                    }
                    PrefSwitchRow(if (isAr) "إشعارات المكالمات" else "Calls", preferences.notifyCalls) { v ->
                        onUpdatePrefs { it.copy(notifyCalls = v) }
                    }
                    PrefSwitchRow(if (isAr) "التفاعل الاجتماعي" else "Social Activity", preferences.notifySocial) { v ->
                        onUpdatePrefs { it.copy(notifySocial = v) }
                    }
                    PrefSwitchRow(if (isAr) "تنبيهات الأمان والدخول" else "Security Alerts", preferences.notifySecurity) { v ->
                        onUpdatePrefs { it.copy(notifySecurity = v) }
                    }
                }
            }
        }

        if (notifications.isEmpty()) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Rounded.NotificationsNone, null, tint = vn.accentPrimary, modifier = Modifier.size(40.dp))
                        Text(if (isAr) "لا توجد إشعارات جديدة" else "All caught up", style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        } else {
            items(notifications, key = { it.id }) { n ->
                GlassCard(
                    modifier = Modifier.fillMaxWidth().clickable { onMarkRead(n.id) },
                ) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(n.title, style = MaterialTheme.typography.titleMedium)
                                if (n.actorVerified) {
                                    Spacer(Modifier.width(5.dp))
                                    VnVerifiedBadge(size = 14.dp)
                                }
                            }
                            Text(
                                text = if (preferences.hideMessagePreview && n.type == "MESSAGE")
                                    (if (isAr) "محتوى مخفي للخصوصية" else "Preview hidden")
                                else n.body,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (!n.read) {
                            Text("جديد", style = MaterialTheme.typography.labelSmall, color = vn.accentPrimary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun PrefSwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
