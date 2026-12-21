package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.AdminAuditLog
import com.example.data.ModerationReport
import com.example.data.UserProfile
import com.example.ui.components.GlassCard
import com.example.ui.components.VnVerifiedBadge
import com.example.ui.theme.LocalVnColors

@Composable
fun AdminDashboardScreen(
    users: List<UserProfile>,
    reports: List<ModerationReport>,
    auditLogs: List<AdminAuditLog>,
    onLoad: () -> Unit,
    onToggleVerified: (targetUid: String, verified: Boolean, reason: String) -> Unit,
    onResolveReport: (reportId: String, status: String) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler { onBack() }
    LaunchedEffect(Unit) { onLoad() }

    val vn = LocalVnColors.current
    var query by remember { mutableStateOf("") }
    var targetUser by remember { mutableStateOf<UserProfile?>(null) }

    val filteredUsers = remember(users, query) {
        if (query.isBlank()) users else users.filter {
            it.displayName.contains(query, true) ||
                it.username.contains(query, true) ||
                it.userCode.contains(query, true)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(color = vn.glassSurface, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع")
                    }
                    Text("لوحة المالك والتوثيق الأزرق", style = MaterialTheme.typography.titleLarge)
                }
                IconButton(onClick = onLoad) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "تحديث")
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricBox("المستخدمون", users.size.toString(), Modifier.weight(1f))
                    MetricBox("الموثقون", users.count { it.verified }.toString(), Modifier.weight(1f))
                    MetricBox("البلاغات", reports.count { it.status == "OPEN" }.toString(), Modifier.weight(1f))
                }
            }

            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("بحث بالاسم أو @username أو رمز VN") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_user_search"),
                )
            }

            items(filteredUsers, key = { it.id }) { u ->
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(u.displayName, style = MaterialTheme.typography.titleMedium)
                                if (u.verified) {
                                    Spacer(Modifier.width(5.dp))
                                    VnVerifiedBadge(size = 15.dp)
                                }
                            }
                            Text("@${u.username} • ${u.userCode}", style = MaterialTheme.typography.labelSmall, color = vn.accentPrimary)
                        }
                        Button(onClick = { targetUser = u }) {
                            Icon(Icons.Rounded.Verified, null)
                            Spacer(Modifier.width(4.dp))
                            Text(if (u.verified) "إلغاء" else "توثيق")
                        }
                    }
                }
            }

            if (reports.isNotEmpty()) {
                item { Text("البلاغات المفتوحة", style = MaterialTheme.typography.titleMedium) }
                items(reports, key = { it.id }) { r ->
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("${r.targetType}: ${r.targetId}", style = MaterialTheme.typography.labelLarge)
                            Text(r.reason, style = MaterialTheme.typography.bodySmall)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { onResolveReport(r.id, "RESOLVED") }) { Text("إغلاق البلاغ") }
                                OutlinedButton(onClick = { onResolveReport(r.id, "DISMISSED") }) { Text("رفض") }
                            }
                        }
                    }
                }
            }

            if (auditLogs.isNotEmpty()) {
                item { Text("سجل التدقيق الإداري (Audit Logs)", style = MaterialTheme.typography.titleMedium) }
                items(auditLogs, key = { it.id }) { log ->
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("${log.action} → ${log.targetUid}", style = MaterialTheme.typography.labelLarge, color = vn.accentPrimary)
                            Text(log.reason, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }

    targetUser?.let { u ->
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { targetUser = null },
            title = { Text(if (u.verified) "إلغاء التوثيق عن ${u.displayName}" else "توثيق ${u.displayName}") },
            text = {
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("سبب القرار الإداري (يُسجّل في Audit Log)") },
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(onClick = {
                    onToggleVerified(u.ownerId, !u.verified, reason)
                    targetUser = null
                }) { Text("تأكيد") }
            },
            dismissButton = { TextButton(onClick = { targetUser = null }) { Text("إلغاء") } },
        )
    }
}

@Composable
private fun MetricBox(label: String, value: String, modifier: Modifier = Modifier) {
    GlassCard(modifier = modifier) {
        Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.headlineMedium, color = LocalVnColors.current.accentPrimary)
            Text(label, style = MaterialTheme.typography.labelSmall)
        }
    }
}
