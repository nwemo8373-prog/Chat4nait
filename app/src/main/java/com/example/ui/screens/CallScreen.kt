package com.example.ui.screens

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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.components.GlassCard
import com.example.ui.components.VnLogoMark
import com.example.ui.components.VnVerifiedBadge
import com.example.ui.theme.DangerRed
import com.example.ui.theme.LocalVnColors
import com.example.viewmodel.ActiveCallUi

@Composable
fun CallOverlayScreen(
    call: ActiveCallUi,
    onToggleMute: () -> Unit,
    onToggleSpeaker: () -> Unit,
    onToggleCamera: () -> Unit,
    onEndCall: () -> Unit,
) {
    val vn = LocalVnColors.current
    val mm = (call.elapsedSeconds / 60).toString().padStart(2, '0')
    val ss = (call.elapsedSeconds % 60).toString().padStart(2, '0')

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(vn.voidBg, vn.accentPrimary.copy(alpha = 0.14f), vn.voidBg)
                )
            )
            .safeDrawingPadding()
            .padding(24.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                VnLogoMark(size = 42.dp)
                Spacer(Modifier.height(6.dp))
                Text(
                    if (call.isVideo) "VERA NEGM VIDEO CALL" else "VERA NEGM VOICE CALL",
                    style = MaterialTheme.typography.labelSmall,
                    color = vn.accentPrimary,
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(120.dp)
                        .clip(CircleShape)
                        .background(vn.accentPrimary.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = call.peerName.take(1).uppercase().ifBlank { "V" },
                        style = MaterialTheme.typography.displayLarge,
                        color = vn.accentPrimary,
                    )
                }
                Spacer(Modifier.height(16.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(call.peerName, style = MaterialTheme.typography.headlineMedium)
                    if (call.peerVerified) VnVerifiedBadge(size = 20.dp)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (call.connected) "$mm:$ss" else "جارٍ الرنين...",
                    style = MaterialTheme.typography.titleMedium,
                    color = vn.silverAccent,
                )
                Spacer(Modifier.height(14.dp))
                GlassCard(cornerRadius = 14.dp) {
                    Text(
                        text = "يتطلب الاتصال الصوتي/المرئي الفعلي بين جهازين ربط خادم إشارات WebRTC و TURN.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (call.muted) MaterialTheme.colorScheme.primary else vn.glassSurface,
                ) {
                    IconButton(onClick = onToggleMute, modifier = Modifier.size(56.dp).testTag("call_mute")) {
                        Icon(
                            if (call.muted) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                            contentDescription = "كتم الميكروفون",
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = if (call.speakerOn) MaterialTheme.colorScheme.primary else vn.glassSurface,
                ) {
                    IconButton(onClick = onToggleSpeaker, modifier = Modifier.size(56.dp).testTag("call_speaker")) {
                        Icon(Icons.Rounded.VolumeUp, contentDescription = "مكبر الصوت")
                    }
                }
                if (call.isVideo) {
                    Surface(
                        shape = CircleShape,
                        color = if (!call.cameraEnabled) MaterialTheme.colorScheme.primary else vn.glassSurface,
                    ) {
                        IconButton(onClick = onToggleCamera, modifier = Modifier.size(56.dp).testTag("call_camera")) {
                            Icon(
                                if (call.cameraEnabled) Icons.Rounded.Videocam else Icons.Rounded.VideocamOff,
                                contentDescription = "تبديل الكاميرا",
                            )
                        }
                    }
                }
                FloatingActionButton(
                    onClick = onEndCall,
                    containerColor = DangerRed,
                    contentColor = Color.White,
                    shape = CircleShape,
                    modifier = Modifier.size(62.dp).testTag("call_end"),
                ) {
                    Icon(Icons.Rounded.CallEnd, contentDescription = "إنهاء المكالمة")
                }
            }
        }
    }
}
