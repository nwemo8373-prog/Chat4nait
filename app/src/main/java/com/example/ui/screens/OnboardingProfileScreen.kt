package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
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
import com.example.ui.components.GlassCard
import com.example.ui.components.VnLogoMark
import com.example.ui.theme.LocalVnColors
import kotlinx.coroutines.delay

@Composable
fun OnboardingProfileScreen(
    defaultDisplayName: String,
    isBusy: Boolean,
    errorMessage: String?,
    onCheckUsername: suspend (String) -> Boolean?,
    onCreateProfile: (displayName: String, username: String, bio: String) -> Unit,
) {
    val vn = LocalVnColors.current
    val initialHandle = remember(defaultDisplayName) {
        defaultDisplayName.trim().lowercase().replace(Regex("[^a-z0-9_]"), "").take(20).ifBlank { "" }
    }
    var displayName by remember { mutableStateOf(defaultDisplayName) }
    var username by remember { mutableStateOf(initialHandle) }
    var bio by remember { mutableStateOf("") }

    var checkingUsername by remember { mutableStateOf(false) }
    var usernameAvailable by remember { mutableStateOf<Boolean?>(null) }

    LaunchedEffect(username) {
        if (username.length !in 3..20) {
            usernameAvailable = null
            checkingUsername = false
            return@LaunchedEffect
        }
        checkingUsername = true
        delay(350)
        usernameAvailable = onCheckUsername(username)
        checkingUsername = false
    }

    Box(
        modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(16.dp),
        contentAlignment = Alignment.Center,
    ) {
        GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 460.dp)) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                VnLogoMark(size = 64.dp)
                Text("إنشاء هوية VERA NEGM", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "سيتم حجز @username ورمز مستخدم فريد بصيغة VN-xxxxxx عبر معاملة Firestore ذرية.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it.take(80) },
                    label = { Text("اسم العرض") },
                    leadingIcon = { Icon(Icons.Rounded.Badge, null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("onboarding_display_name"),
                )
                OutlinedTextField(
                    value = username,
                    onValueChange = { raw ->
                        username = raw.lowercase().replace("@", "").replace(Regex("[^a-z0-9_]"), "").take(20)
                    },
                    label = { Text("اسم المستخدم الفريد") },
                    leadingIcon = { Icon(Icons.Rounded.AlternateEmail, null) },
                    trailingIcon = {
                        when {
                            checkingUsername -> CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            usernameAvailable == true -> Icon(Icons.Rounded.CheckCircle, "متاح", tint = vn.onlineGreen)
                            usernameAvailable == false -> Icon(Icons.Rounded.ErrorOutline, "مستخدم", tint = MaterialTheme.colorScheme.error)
                        }
                    },
                    supportingText = {
                        val msg = when {
                            username.length < 3 -> "من 3 إلى 20 حرفاً إنجليزياً صغيراً أو أرقاماً أو _"
                            checkingUsername -> "جاري فحص التوفر..."
                            usernameAvailable == true -> "متاح للاستخدام ✓"
                            usernameAvailable == false -> "هذا الاسم محجوز بالفعل، اختر اسماً آخر"
                            else -> "حروف إنجليزية صغيرة وأرقام و_ فقط"
                        }
                        val color = when (usernameAvailable) {
                            true -> vn.onlineGreen
                            false -> MaterialTheme.colorScheme.error
                            null -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        Text(msg, color = color)
                    },
                    singleLine = true,
                    isError = usernameAvailable == false,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("onboarding_username"),
                )
                OutlinedTextField(
                    value = bio,
                    onValueChange = { bio = it.take(280) },
                    label = { Text("نبذة شخصية (اختياري)") },
                    maxLines = 3,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                if (!errorMessage.isNullOrBlank()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.ErrorOutline, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                        Text(errorMessage, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }

                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = { onCreateProfile(displayName, username, bio) },
                    enabled = !isBusy && !checkingUsername && displayName.isNotBlank() && username.length in 3..20 && usernameAvailable != false,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("onboarding_submit"),
                ) {
                    if (isBusy) CircularProgressIndicator(color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp, modifier = Modifier.size(22.dp))
                    else Text("تأكيد وحجز رمز VN الخاص بي")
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
