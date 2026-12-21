package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Idle : UiState<Nothing>
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class AppLanguage(val code: String, val rtl: Boolean) {
    AR("ar", true),
    EN("en", false),
}

enum class ChatBubbleStyle { GLASS, MINIMAL, CAPSULE }

enum class NotificationTone(val key: String, val arLabel: String, val enLabel: String, val category: String) {
    IOS_TRI("ios_tri", "نغمة آيفون ثلاثية (Tri-Tone)", "iOS Tri-Tone", "iOS"),
    IOS_AURORA("ios_aurora", "أورورا زجاجية (iOS)", "iOS Aurora Glass", "iOS"),
    ANDROID_HORIZON("android_horizon", "هورايزون أندرويد", "Android Horizon", "Android"),
    ANDROID_SYSTEM("android_system", "صوت النظام الافتراضي (أندرويد)", "Android System Default", "Android"),
}

enum class CallRingtone(val key: String, val arLabel: String, val enLabel: String, val category: String) {
    IOS_PULSE("ios_pulse", "رنين آيفون النبضي", "iOS Luxury Pulse", "iOS"),
    ANDROID_NOVA("android_nova", "رنين نوفا أندرويد", "Android Nova Bell", "Android"),
    ANDROID_SYSTEM("android_system", "رنين النظام الافتراضي", "Android System Ringtone", "Android"),
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val displayName: String = "",
    val username: String = "",
    val userCode: String = "",
    val bio: String = "",
    val avatarUrl: String = "",
    val coverUrl: String = "",
    val verified: Boolean = false,
    val verifiedReason: String = "",
    val verifiedBy: String = "",
    val qrToken: String = "",
    val socialLinks: List<String> = emptyList(),
    val followersCount: Long = 0L,
    val followingCount: Long = 0L,
    val postsCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class UserPrivate(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val email: String = "",
    val phone: String = "",
    val accountStatus: String = "ACTIVE",
    val quietHoursEnabled: Boolean = false,
    val hideMessagePreview: Boolean = false,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class LinkedDevice(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val deviceName: String = "",
    val deviceType: String = "Desktop Web",
    val browser: String = "Chrome",
    val approxLocation: String = "",
    val status: String = "ACTIVE",
    @ServerTimestamp val lastActiveAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class NotificationItem(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val type: String = "MESSAGE",
    val title: String = "",
    val body: String = "",
    val actorUid: String = "",
    val actorName: String = "",
    val actorVerified: Boolean = false,
    val targetId: String = "",
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Conversation(
    @DocumentId val id: String = "",
    val memberUids: List<String> = emptyList(),
    val title: String = "",
    val groupChat: Boolean = false,
    val lastMessage: String = "",
    val lastSenderId: String = "",
    val pinnedMessageId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
    val unreadCount: Int = 0,
    val muted: Boolean = false,
    val archived: Boolean = false,
    val peerVerified: Boolean = false,
    val peerUsername: String = "",
    val peerOnline: Boolean = false,
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val conversationId: String = "",
    val senderId: String = "",
    val memberUids: List<String> = emptyList(),
    val type: String = "TEXT", // TEXT, VOICE, MEDIA, LINK_CARD
    val text: String = "",
    val replyPreview: String = "",
    val voiceDurationSec: Long = 0L,
    val transcript: String = "",
    val transcriptLang: String = "",
    val localAudioPath: String = "",
    val localMediaUris: List<String> = emptyList(),
    val reactions: List<String> = emptyList(),
    val pinned: Boolean = false,
    val edited: Boolean = false,
    val deleted: Boolean = false,
    val pendingSync: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PostItem(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorUsername: String = "",
    val authorVerified: Boolean = false,
    val caption: String = "",
    val mediaType: String = "TEXT", // TEXT, IMAGE, VIDEO
    val mediaUrl: String = "",
    val aspectRatio: String = "16:9",
    val hashtags: List<String> = emptyList(),
    val visibility: String = "PUBLIC", // PUBLIC, FOLLOWERS, PRIVATE
    val likesCount: Long = 0L,
    val commentsCount: Long = 0L,
    val viewsCount: Long = 0L,
    val likedByMe: Boolean = false,
    val savedByMe: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PostComment(
    @DocumentId val id: String = "",
    val postId: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorVerified: Boolean = false,
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class StoryItem(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorVerified: Boolean = false,
    val caption: String = "",
    val mediaType: String = "TEXT",
    val visibility: String = "PUBLIC",
    val viewCount: Int = 0,
    val expiresHours: Int = 24,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CallRecord(
    @DocumentId val id: String = "",
    val callerId: String = "",
    val calleeId: String = "",
    val peerName: String = "",
    val peerVerified: Boolean = false,
    val memberUids: List<String> = emptyList(),
    val callType: String = "AUDIO", // AUDIO, VIDEO
    val status: String = "ENDED", // RINGING, ACTIVE, ENDED, MISSED, DECLINED
    val durationSec: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class QrSession(
    @DocumentId val id: String = "",
    val status: String = "PENDING", // PENDING, APPROVED, EXPIRED, CONSUMED
    val deviceName: String = "",
    val browser: String = "",
    val approxLocation: String = "",
    val approvedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ModerationReport(
    @DocumentId val id: String = "",
    val reporterId: String = "",
    val targetType: String = "USER",
    val targetId: String = "",
    val reason: String = "",
    val status: String = "OPEN",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AdminAuditLog(
    @DocumentId val id: String = "",
    val adminId: String = "",
    val adminEmail: String = "",
    val action: String = "",
    val targetUid: String = "",
    val reason: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

data class PrivacySettings(
    val profilePhoto: String = "EVERYONE",
    val posts: String = "EVERYONE",
    val followers: String = "EVERYONE",
    val onlineStatus: String = "EVERYONE",
    val lastSeen: String = "CONTACTS",
    val stories: String = "FOLLOWERS",
    val whoCanMessage: String = "EVERYONE",
    val whoCanFollow: String = "EVERYONE",
)

data class VeraPreferences(
    val darkTheme: Boolean = true,
    val accentCyan: Boolean = true,
    val language: AppLanguage = AppLanguage.AR,
    val fontScale: Float = 1.0f,
    val bubbleStyle: ChatBubbleStyle = ChatBubbleStyle.GLASS,
    val reduceMotion: Boolean = false,
    val notificationTone: NotificationTone = NotificationTone.IOS_TRI,
    val callRingtone: CallRingtone = CallRingtone.IOS_PULSE,
    val hideMessagePreview: Boolean = false,
    val quietHoursEnabled: Boolean = false,
    val notifyMessages: Boolean = true,
    val notifyCalls: Boolean = true,
    val notifySocial: Boolean = true,
    val notifySecurity: Boolean = true,
    val messageSoundsEnabled: Boolean = true,
)

fun generateVeraUserCode(): String {
    val num = (100000..999999).random()
    return "VN-$num"
}

fun sanitizeUsername(raw: String): String {
    return raw.trim().lowercase().replace("@", "").replace(Regex("[^a-z0-9_.]"), "")
}
