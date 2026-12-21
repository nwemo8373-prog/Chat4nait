package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.sanitizeUsername
import com.example.ui.components.GlassCard
import com.example.ui.components.VnLogoMark
import com.example.ui.theme.LocalVnColors

@Composable
fun OnboardingProfileScreen(
    defaultDisplayName: String,
    isBusy: Boolean,
    errorMessage: String?,
    onCreateProfile: (displayName: String, username: String, bio: String) -> Unit,
) {
    val vn = LocalVnColors.current
    var displayName by remember { mutableStateOf(defaultDisplayName) }
    var username by remember { mutableStateOf(sanitizeUsername(defaultDisplayName.ifBlank { "negm_user" })) }
    var bio by remember { mutableStateOf("") }

    Box(
        modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(20.dp),
        contentAlignment = Alignment.Center,
    ) {
        GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 460.dp)) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                VnLogoMark(size = 56.dp)
                Text("إنشاء هوية VERA NEGM", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "سيتم إنشاء رمز مستخدم فريد وثابت بصيغة VN-xxxxxx مرتبط بحسابك.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it },
                    label = { Text("اسم العرض") },
                    leadingIcon = { Icon(Icons.Rounded.Badge, null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("onboarding_display_name"),
                )
                OutlinedTextField(
                    value = username,
                    onValueChange = { username = sanitizeUsername(it) },
                    label = { Text("اسم المستخدم الفريد") },
                    leadingIcon = { Icon(Icons.Rounded.AlternateEmail, null) },
                    supportingText = { Text("حروف إنجليزية صغيرة وأرقام فقط (3 إلى 32 حرفاً)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("onboarding_username"),
                )
                OutlinedTextField(
                    value = bio,
                    onValueChange = { bio = it.take(280) },
                    label = { Text("نبذة شخصية (اختياري)") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )

                if (!errorMessage.isNullOrBlank()) {
                    Text(errorMessage, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }

                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = { onCreateProfile(displayName, username, bio) },
                    enabled = !isBusy && displayName.isNotBlank() && username.length >= 3,
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("onboarding_submit"),
                ) {
                    if (isBusy) CircularProgressIndicator(color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                    else Text("تأكيد وإنشاء رمز VN الخاص بي")
                }

                Text(
                    text = "ملاحظة: رمز VN هو معرّف عام للحساب وليس كلمة مرور.",
                    style = MaterialTheme.typography.labelSmall,
                    color = vn.accentPrimary,
                )
            }
        }
    }
}
