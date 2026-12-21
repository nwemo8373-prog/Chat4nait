package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.ChatBubbleStyle
import com.example.data.ChatMessage
import com.example.data.Conversation
import com.example.ui.components.GlassCard
import com.example.ui.components.SmartLinkPreviewCard
import com.example.ui.components.VnVerifiedBadge
import com.example.ui.theme.LocalVnColors

private fun formatVoiceDuration(sec: Long): String {
    val s = sec.coerceAtLeast(0L)
    val m = s / 60L
    val r = s % 60L
    return "%d:%02d".format(m, r)
}

@Composable
fun ChatRoomScreen(
    conversation: Conversation,
    messages: List<ChatMessage>,
    myUserId: String,
    bubbleStyle: ChatBubbleStyle,
    recordingVoice: Boolean,
    recordingPaused: Boolean,
    recordingSeconds: Long,
    waveformSamples: List<Float>,
    transcribingMessageId: String?,
    playingAudioPath: String?,
    playbackSpeed: Float,
    showBack: Boolean,
    onBack: () -> Unit,
    onSendText: (text: String, replyPreview: String?) -> Unit,
    onStartVoice: () -> Unit,
    onTogglePauseVoice: () -> Unit,
    onCancelVoice: () -> Unit,
    onSendVoice: () -> Unit,
    onTogglePlayVoice: (String) -> Unit,
    onCycleSpeed: () -> Unit,
    onTranscribe: (ChatMessage) -> Unit,
    onStartAudioCall: () -> Unit,
    onStartVideoCall: () -> Unit,
    onOpenLinkCard: (String) -> Unit,
) {
    if (showBack) BackHandler { onBack() }

    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val vn = LocalVnColors.current
    var draft by remember { mutableStateOf("") }
    var replyTarget by remember { mutableStateOf<String?>(null) }

    val micPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> if (granted) onStartVoice() }

    val mediaPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(maxItems = 5)
    ) { uris ->
        if (uris.isNotEmpty()) {
            onSendText("📎 تم اختيار ${uris.size} وسائط (جاهزة للرفع السحابي الموقّع)", replyTarget)
            replyTarget = null
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // Header
        Surface(
            color = vn.glassSurface,
            contentColor = MaterialTheme.colorScheme.onSurface,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (showBack) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("chat_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع")
                    }
                }
                Box(
                    modifier = Modifier.size(40.dp).clip(CircleShape).background(vn.accentPrimary.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = conversation.title.take(1).uppercase().ifBlank { "V" },
                        style = MaterialTheme.typography.titleMedium,
                        color = vn.accentPrimary,
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(conversation.title.ifBlank { "VERA Chat" }, style = MaterialTheme.typography.titleMedium)
                        if (conversation.peerVerified) {
                            Spacer(Modifier.width(5.dp))
                            VnVerifiedBadge(size = 15.dp)
                        }
                    }
                    Text(
                        if (conversation.peerOnline) "متصل الآن" else "جاهز للمراسلة الفورية",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (conversation.peerOnline) vn.onlineGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onStartAudioCall, modifier = Modifier.testTag("chat_audio_call")) {
                    Icon(Icons.Rounded.Call, contentDescription = "مكالمة صوتية", tint = vn.accentPrimary)
                }
                IconButton(onClick = onStartVideoCall, modifier = Modifier.testTag("chat_video_call")) {
                    Icon(Icons.Rounded.Videocam, contentDescription = "مكالمة فيديو", tint = vn.accentPrimary)
                }
            }
        }

        // Messages
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(vertical = 12.dp),
        ) {
            items(messages, key = { it.id }) { msg ->
                val mine = msg.senderId == myUserId
                val bubbleShape = when (bubbleStyle) {
                    ChatBubbleStyle.CAPSULE -> RoundedCornerShape(24.dp)
                    ChatBubbleStyle.MINIMAL -> RoundedCornerShape(10.dp)
                    ChatBubbleStyle.GLASS -> RoundedCornerShape(
                        topStart = 18.dp,
                        topEnd = 18.dp,
                        bottomStart = if (mine) 18.dp else 4.dp,
                        bottomEnd = if (mine) 4.dp else 18.dp,
                    )
                }
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = if (mine) Alignment.CenterEnd else Alignment.CenterStart,
                ) {
                    Surface(
                        shape = bubbleShape,
                        color = if (mine) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = if (mine) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .widthIn(max = 310.dp)
                            .clickable { replyTarget = msg.text.take(40) },
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (msg.replyPreview.isNotBlank()) {
                                Text(
                                    text = "رد على: ${msg.replyPreview}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = vn.accentPrimary,
                                )
                            }

                            when (msg.type) {
                                "VOICE" -> {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        val isThisPlaying = playingAudioPath == msg.localAudioPath && msg.localAudioPath.isNotBlank()
                                        val pulseTransition = rememberInfiniteTransition(label = "voice_pulse_${msg.id}")
                                        val pulseScale by pulseTransition.animateFloat(
                                            initialValue = 0.55f,
                                            targetValue = 1.0f,
                                            animationSpec = infiniteRepeatable(
                                                animation = tween(durationMillis = 480),
                                                repeatMode = RepeatMode.Reverse,
                                            ),
                                            label = "wave_amp_${msg.id}",
                                        )
                                        IconButton(
                                            onClick = { onTogglePlayVoice(msg.localAudioPath) },
                                            modifier = Modifier.testTag("play_voice_${msg.id}"),
                                        ) {
                                            Icon(
                                                imageVector = if (isThisPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                                contentDescription = "تشغيل الرسالة الصوتية",
                                                tint = vn.accentPrimary,
                                            )
                                        }
                                        // Animated waveform visual bars
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            val bars = listOf(0.4f, 0.7f, 0.5f, 0.9f, 0.6f, 0.8f, 0.35f, 0.75f, 0.55f, 0.85f)
                                            bars.forEachIndexed { idx, frac ->
                                                val animFactor = if (isThisPlaying) {
                                                    if (idx % 2 == 0) pulseScale else (1.45f - pulseScale).coerceIn(0.4f, 1.0f)
                                                } else 1.0f
                                                Box(
                                                    modifier = Modifier
                                                        .width(3.dp)
                                                        .height((8 + 20 * frac * animFactor).dp)
                                                        .clip(CircleShape)
                                                        .background(
                                                            vn.accentPrimary.copy(
                                                                alpha = if (isThisPlaying) 1.0f else 0.72f
                                                            )
                                                        )
                                                )
                                            }
                                        }
                                        Text(formatVoiceDuration(msg.voiceDurationSec), style = MaterialTheme.typography.labelSmall)
                                        AssistChip(
                                            onClick = onCycleSpeed,
                                            label = { Text("${playbackSpeed}x") },
                                            modifier = Modifier.height(48.dp),
                                        )
                                    }

                                    // Voice transcription button (Firebase AI Logic Gemini)
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        if (transcribingMessageId == msg.id) {
                                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                            Text("جاري التفريغ الصوتي...", style = MaterialTheme.typography.labelSmall)
                                        } else {
                                            AssistChip(
                                                onClick = { onTranscribe(msg) },
                                                leadingIcon = {
                                                    Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(15.dp))
                                                },
                                                label = { Text("تفريغ صوتي (AI)") },
                                                modifier = Modifier.height(48.dp).testTag("transcribe_voice_${msg.id}"),
                                            )
                                        }
                                    }

                                    if (msg.transcript.isNotBlank()) {
                                        GlassCard(cornerRadius = 12.dp) {
                                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    Text(
                                                        "النص (${msg.transcriptLang.ifBlank { "auto" }})",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = vn.accentPrimary,
                                                    )
                                                    IconButton(
                                                        onClick = { clipboard.setText(AnnotatedString(msg.transcript)) }
                                                    ) {
                                                        Icon(Icons.Rounded.ContentCopy, contentDescription = "نسخ النص", modifier = Modifier.size(16.dp))
                                                    }
                                                }
                                                Text(msg.transcript, style = MaterialTheme.typography.bodySmall)
                                            }
                                        }
                                    }
                                }

                                "LINK_CARD" -> {
                                    SmartLinkPreviewCard(
                                        url = msg.text,
                                        title = "محتوى مشترك من VERA NEGM",
                                        authorName = "VERA FEED",
                                        authorVerified = true,
                                        isVideo = true,
                                        onOpen = { onOpenLinkCard(msg.text) },
                                    )
                                }

                                else -> {
                                    Text(msg.text, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Reply banner
        if (!replyTarget.isNullOrBlank()) {
            Row(
                modifier = Modifier.fillMaxWidth().background(vn.glassSurface).padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("الرد على: $replyTarget", style = MaterialTheme.typography.labelSmall, color = vn.accentPrimary)
                IconButton(onClick = { replyTarget = null }) {
                    Icon(Icons.Rounded.Close, contentDescription = "إلغاء الرد")
                }
            }
        }

        // Input bar or active Voice Recorder
        Surface(
            color = vn.glassSurface,
            contentColor = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (recordingVoice) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    IconButton(onClick = onCancelVoice, modifier = Modifier.testTag("cancel_voice_button")) {
                        Icon(Icons.Rounded.Delete, contentDescription = "إلغاء التسجيل", tint = MaterialTheme.colorScheme.error)
                    }
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        val samples = if (waveformSamples.isEmpty()) listOf(0.2f, 0.3f, 0.25f) else waveformSamples.takeLast(20)
                        samples.forEach { a ->
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .height((8 + 22 * a).dp)
                                    .clip(CircleShape)
                                    .background(vn.accentPrimary)
                            )
                        }
                    }
                    Text(formatVoiceDuration(recordingSeconds), style = MaterialTheme.typography.labelSmall)
                    IconButton(onClick = onTogglePauseVoice) {
                        Icon(
                            if (recordingPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                            contentDescription = if (recordingPaused) "استئناف" else "إيقاف مؤقت",
                        )
                    }
                    IconButton(onClick = onSendVoice, modifier = Modifier.testTag("send_voice_button")) {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "إرسال التسجيل", tint = vn.accentPrimary)
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = {
                            mediaPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                        },
                        modifier = Modifier.testTag("attach_media_button"),
                    ) {
                        Icon(Icons.Rounded.AttachFile, contentDescription = "إرفاق وسائط")
                    }
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        placeholder = { Text("اكتب رسالة أو الصق رابط VERA...") },
                        singleLine = false,
                        maxLines = 3,
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier.weight(1f).testTag("chat_message_input"),
                    )
                    if (draft.isBlank()) {
                        IconButton(
                            onClick = {
                                val granted = ContextCompat.checkSelfPermission(
                                    context, Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) onStartVoice()
                                else micPermission.launch(Manifest.permission.RECORD_AUDIO)
                            },
                            modifier = Modifier.testTag("record_voice_button"),
                        ) {
                            Icon(Icons.Rounded.Mic, contentDescription = "تسجيل صوتي", tint = vn.accentPrimary)
                        }
                    } else {
                        IconButton(
                            onClick = {
                                onSendText(draft, replyTarget)
                                draft = ""
                                replyTarget = null
                            },
                            modifier = Modifier.testTag("send_message_button"),
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "إرسال", tint = vn.accentPrimary)
                        }
                    }
                }
            }
        }
    }
}
