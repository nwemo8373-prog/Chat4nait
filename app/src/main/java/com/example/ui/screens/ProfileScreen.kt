package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.example.data.QrCodec
import com.example.data.UserProfile
import com.example.ui.components.GlassCard
import com.example.ui.components.VnLogoMark
import com.example.ui.components.VnVerifiedBadge
import com.example.ui.theme.LocalVnColors

@Composable
fun ProfileScreen(
    profile: UserProfile,
    isAr: Boolean,
    onUpdateProfile: (displayName: String, bio: String) -> Unit,
    onRotateQr: () -> Unit,
    onNotify: (String) -> Unit,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val vn = LocalVnColors.current
    var showQrDialog by remember { mutableStateOf(false) }
    var showEditDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 24.dp) {
            Column {
                // Luxury Cover Banner
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(112.dp)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(vn.voidBg, vn.accentPrimary.copy(alpha = 0.35f), vn.voidBg)
                            )
                        )
                        .padding(14.dp),
                    contentAlignment = Alignment.TopEnd,
                ) {
                    VnLogoMark(size = 34.dp)
                }

                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .clip(CircleShape)
                                .background(vn.accentPrimary.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = profile.displayName.take(1).uppercase().ifBlank { "V" },
                                style = MaterialTheme.typography.headlineLarge,
                                color = vn.accentPrimary,
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = { showEditDialog = true },
                                modifier = Modifier.testTag("edit_profile_button"),
                            ) {
                                Icon(Icons.Rounded.Edit, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (isAr) "تعديل" else "Edit")
                            }
                            Button(
                                onClick = { showQrDialog = true },
                                modifier = Modifier.testTag("my_qr_button"),
                            ) {
                                Icon(Icons.Rounded.QrCode2, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("My QR")
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(profile.displayName, style = MaterialTheme.typography.headlineMedium)
                        if (profile.verified) {
                            Spacer(Modifier.width(6.dp))
                            VnVerifiedBadge(size = 20.dp)
                        }
                    }
                    Text(
                        "@${profile.username}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = vn.accentPrimary,
                    )
                    if (profile.bio.isNotBlank()) {
                        Text(profile.bio, style = MaterialTheme.typography.bodyMedium)
                    }

                    // Immutable VN User Code pill
                    GlassCard(cornerRadius = 12.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text(
                                    if (isAr) "رمز المستخدم الفريد" else "Unique User Code",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(profile.userCode, style = MaterialTheme.typography.titleMedium, color = vn.accentPrimary)
                            }
                            Row {
                                IconButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(profile.userCode))
                                        onNotify("تم نسخ رمز المستخدم ${profile.userCode}")
                                    },
                                    modifier = Modifier.testTag("copy_vn_code"),
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "نسخ رمز المستخدم")
                                }
                                IconButton(
                                    onClick = {
                                        QrCodec.shareProfileText(
                                            context,
                                            "${profile.displayName} (@${profile.username}) • ${profile.userCode}\nhttps://veranegm.app/u/${profile.username}",
                                            "مشاركة حساب VERA NEGM",
                                        )
                                    }
                                ) {
                                    Icon(Icons.Rounded.Share, contentDescription = "مشاركة الحساب")
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        StatColumn(profile.postsCount.toString(), if (isAr) "المنشورات" else "Posts")
                        StatColumn(profile.followersCount.toString(), if (isAr) "المتابعون" else "Followers")
                        StatColumn(profile.followingCount.toString(), if (isAr) "المتابَعون" else "Following")
                    }
                }
            }
        }
    }

    if (showQrDialog) {
        val qrPayload = "veranegm://u/${profile.username}?code=${profile.userCode}&t=${profile.qrToken}"
        val bitmap = remember(qrPayload) { QrCodec.generateQrBitmap(qrPayload, 560) }

        AlertDialog(
            onDismissRequest = { showQrDialog = false },
            title = { Text("My VERA NEGM QR") },
            text = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = "رمز QR للحساب",
                        modifier = Modifier.size(210.dp).clip(RoundedCornerShape(16.dp)),
                    )
                    Text("${profile.userCode} • @${profile.username}", style = MaterialTheme.typography.labelSmall)
                    Text(
                        if (isAr) "لا يحتوي هذا الرمز على أي كلمات مرور أو بيانات دخول سرية."
                        else "Contains zero passwords or private credentials.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                QrCodec.saveToGallery(context, bitmap, "VERA_${profile.userCode}")
                                    .onSuccess { onNotify("تم حفظ QR في الصور") }
                                    .onFailure { onNotify("تعذر حفظ الصورة") }
                            }
                        ) {
                            Icon(Icons.Rounded.Download, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("حفظ")
                        }
                        OutlinedButton(onClick = onRotateQr) {
                            Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("تجديد")
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showQrDialog = false }) { Text(if (isAr) "إغلاق" else "Close") }
            },
        )
    }

    if (showEditDialog) {
        var name by remember { mutableStateOf(profile.displayName) }
        var bio by remember { mutableStateOf(profile.bio) }
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text(if (isAr) "تعديل الملف الشخصي" else "Edit Profile") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("اسم العرض") }, singleLine = true)
                    OutlinedTextField(value = bio, onValueChange = { bio = it.take(280) }, label = { Text("النبذة") }, maxLines = 3)
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateProfile(name, bio)
                    showEditDialog = false
                }) { Text(if (isAr) "حفظ" else "Save") }
            },
            dismissButton = { TextButton(onClick = { showEditDialog = false }) { Text("إلغاء") } },
        )
    }
}

@Composable
private fun StatColumn(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge)
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
