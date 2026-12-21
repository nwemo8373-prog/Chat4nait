package com.example.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AdminAuditLog
import com.example.data.CallRecord
import com.example.data.ChatMessage
import com.example.data.Conversation
import com.example.data.LinkedDevice
import com.example.data.ModerationReport
import com.example.data.NotificationItem
import com.example.data.PostItem
import com.example.data.PreferencesManager
import com.example.data.SoundEngine
import com.example.data.StoryItem
import com.example.data.TranscriptionService
import com.example.data.UserProfile
import com.example.data.VeraNotificationHelper
import com.example.data.VeraPreferences
import com.example.data.VeraRepository
import com.example.data.VoiceRecorderHelper
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class ActiveCallUi(
    val peerName: String,
    val peerVerified: Boolean,
    val isVideo: Boolean,
    val isOutgoing: Boolean,
    val connected: Boolean = false,
    val muted: Boolean = false,
    val speakerOn: Boolean = false,
    val cameraEnabled: Boolean = true,
    val elapsedSeconds: Long = 0L,
)

data class VeraUiState(
    val userProfile: UserProfile? = null,
    val needsOnboarding: Boolean = false,
    val isCloudMode: Boolean = false,
    val isAdmin: Boolean = false,
    val isBusy: Boolean = false,
    val statusBanner: String? = null,
    val errorMessage: String? = null,
    val suggestedUsers: List<UserProfile> = emptyList(),
    val followingIds: Set<String> = emptySet(),
    val conversations: List<Conversation> = emptyList(),
    val activeConversationId: String? = null,
    val messages: List<ChatMessage> = emptyList(),
    val posts: List<PostItem> = emptyList(),
    val stories: List<StoryItem> = emptyList(),
    val linkedDevices: List<LinkedDevice> = emptyList(),
    val notifications: List<NotificationItem> = emptyList(),
    val callHistory: List<CallRecord> = emptyList(),
    val adminUsers: List<UserProfile> = emptyList(),
    val adminReports: List<ModerationReport> = emptyList(),
    val adminAuditLogs: List<AdminAuditLog> = emptyList(),
    val activeCall: ActiveCallUi? = null,
    val recordingVoice: Boolean = false,
    val recordingPaused: Boolean = false,
    val recordingSeconds: Long = 0L,
    val waveformSamples: List<Float> = emptyList(),
    val transcribingMessageId: String? = null,
    val playingAudioPath: String? = null,
    val playbackSpeed: Float = 1.0f,
    val pendingQrApproval: Triple<String, String, String>? = null, // sessionId, deviceName, browser
)

class VeraViewModel(
    private val appContext: Context,
    private val repository: VeraRepository = VeraRepository(appContext),
    private val prefsManager: PreferencesManager = PreferencesManager(appContext),
    val soundEngine: SoundEngine = SoundEngine(appContext),
    private val voiceHelper: VoiceRecorderHelper = VoiceRecorderHelper(appContext),
    private val transcriptionService: TranscriptionService = TranscriptionService(appContext),
) : ViewModel() {

    val preferences: StateFlow<VeraPreferences> = prefsManager.preferencesFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = VeraPreferences(),
    )

    private val _uiState = MutableStateFlow(
        VeraUiState(isCloudMode = repository.isCloudConfigured)
    )
    val uiState: StateFlow<VeraUiState> = _uiState.asStateFlow()

    private var activeUserId: String? = null
    private var messagesJob: Job? = null
    private val seenMessageIdsByConv = mutableMapOf<String, Set<String>>()
    private val initialMessagesLoadedConvs = mutableSetOf<String>()
    private val seenNotificationIds = mutableSetOf<String>()
    private var initialNotificationsLoaded = false

    fun attachCloudUser(uid: String) {
        if (activeUserId == uid && _uiState.value.userProfile != null) return
        activeUserId = uid
        _uiState.update { it.copy(isCloudMode = true, isBusy = true, errorMessage = null) }

        viewModelScope.launch {
            val isAdmin = repository.checkIsAdminDoc(uid)
            repository.observeProfile(uid)
                .catch { e ->
                    val fs = generateSequence(e) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fs == null && e is CancellationException) throw e
                    _uiState.update { it.copy(isBusy = false, errorMessage = (fs ?: e).localizedMessage) }
                }
                .collect { profile ->
                    if (profile == null) {
                        _uiState.update { it.copy(isBusy = false, needsOnboarding = true, isAdmin = isAdmin) }
                    } else {
                        _uiState.update {
                            it.copy(
                                isBusy = false,
                                needsOnboarding = false,
                                userProfile = profile,
                                isAdmin = isAdmin,
                            )
                        }
                        subscribeCloudCollections(uid)
                    }
                }
        }
    }

    private var subscriptionsStartedFor: String? = null

    private fun subscribeCloudCollections(uid: String) {
        if (subscriptionsStartedFor == uid) return
        subscriptionsStartedFor = uid

        viewModelScope.launch {
            repository.observeConversations(uid)
                .catch { e -> handleStreamError(e) }
                .collect { list ->
                    _uiState.update { state ->
                        val nextActive = state.activeConversationId ?: list.firstOrNull()?.id
                        state.copy(conversations = list, activeConversationId = nextActive)
                    }
                }
        }
        viewModelScope.launch {
            repository.observePublicPosts(uid)
                .catch { e -> handleStreamError(e) }
                .collect { list -> _uiState.update { it.copy(posts = list) } }
        }
        viewModelScope.launch {
            repository.observePublicStories(uid)
                .catch { e -> handleStreamError(e) }
                .collect { list -> _uiState.update { it.copy(stories = list) } }
        }
        viewModelScope.launch {
            repository.observeLinkedDevices(uid)
                .catch { e -> handleStreamError(e) }
                .collect { list -> _uiState.update { it.copy(linkedDevices = list) } }
        }
        viewModelScope.launch {
            repository.observeNotifications(uid)
                .catch { e -> handleStreamError(e) }
                .collect { list ->
                    val p = preferences.value
                    if (initialNotificationsLoaded) {
                        val fresh = list.filter { it.id !in seenNotificationIds && !it.read && it.actorUid != uid }
                        fresh.take(3).forEach { n ->
                            val (allowed, channel) = when (n.type) {
                                "MESSAGE" -> p.notifyMessages to VeraNotificationHelper.CHANNEL_MESSAGES
                                "SECURITY" -> p.notifySecurity to VeraNotificationHelper.CHANNEL_SECURITY
                                else -> p.notifySocial to VeraNotificationHelper.CHANNEL_SOCIAL
                            }
                            if (allowed) {
                                VeraNotificationHelper.showNotification(
                                    context = appContext,
                                    channelId = channel,
                                    notificationId = n.id.hashCode(),
                                    title = n.title.ifBlank { "VERA NEGM" },
                                    body = n.body,
                                    hidePreview = p.hideMessagePreview && n.type == "MESSAGE",
                                    quietHours = p.quietHoursEnabled,
                                )
                                if (p.messageSoundsEnabled && !p.quietHoursEnabled) {
                                    soundEngine.playMessageReceived()
                                }
                            }
                        }
                    } else {
                        initialNotificationsLoaded = true
                    }
                    seenNotificationIds.addAll(list.map { it.id })
                    _uiState.update { it.copy(notifications = list) }
                }
        }
        viewModelScope.launch {
            repository.observeSuggestedUsers(uid)
                .catch { e -> handleStreamError(e) }
                .collect { list -> _uiState.update { it.copy(suggestedUsers = list) } }
        }
        viewModelScope.launch {
            repository.observeFollowingIds(uid)
                .catch { e -> handleStreamError(e) }
                .collect { ids -> _uiState.update { it.copy(followingIds = ids) } }
        }
    }

    fun clearSession() {
        activeUserId = null
        subscriptionsStartedFor = null
        messagesJob?.cancel()
        messagesJob = null
        seenMessageIdsByConv.clear()
        initialMessagesLoadedConvs.clear()
        seenNotificationIds.clear()
        initialNotificationsLoaded = false
        soundEngine.stop()
        voiceHelper.stopPlayback()
        voiceHelper.cancelRecording()
        _uiState.value = VeraUiState(isCloudMode = repository.isCloudConfigured)
    }

    private fun handleStreamError(e: Throwable) {
        val fs = generateSequence(e) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
        if (fs == null && e is CancellationException) throw e
        _uiState.update { it.copy(errorMessage = (fs ?: e).localizedMessage ?: "حدث خطأ في الاتصال.") }
    }

    // --- Friend Suggestions & Direct Messaging ---
    fun toggleFriend(target: UserProfile) {
        val me = _uiState.value.userProfile ?: return
        val already = target.ownerId in _uiState.value.followingIds
        viewModelScope.launch {
            if (already) {
                repository.removeFriend(target.ownerId)
                    .onSuccess { _uiState.update { it.copy(statusBanner = "تمت إزالة ${target.displayName} من الأصدقاء") } }
                    .onFailure { e -> _uiState.update { it.copy(errorMessage = e.message) } }
            } else {
                repository.addFriend(me, target)
                    .onSuccess {
                        soundEngine.playNotificationTone(preferences.value.notificationTone)
                        _uiState.update { it.copy(statusBanner = "تمت إضافة ${target.displayName} إلى الأصدقاء") }
                    }
                    .onFailure { e -> _uiState.update { it.copy(errorMessage = e.message) } }
            }
        }
    }

    fun startDirectChat(target: UserProfile) {
        val existing = _uiState.value.conversations.firstOrNull {
            !it.groupChat && target.ownerId in it.memberUids
        }
        if (existing != null) {
            selectConversation(existing.id)
            return
        }
        viewModelScope.launch {
            repository.createOrOpenConversation(target.displayName, listOf(target.ownerId), false)
                .onSuccess { id -> selectConversation(id) }
                .onFailure { e -> _uiState.update { it.copy(errorMessage = e.message) } }
        }
    }

    suspend fun checkUsernameAvailable(username: String): Boolean? {
        return repository.isUsernameAvailable(username).getOrNull()
    }

    fun completeOnboarding(displayName: String, username: String, bio: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null) }
            repository.createInitialProfile(displayName, username, bio)
                .onSuccess { profile ->
                    _uiState.update { it.copy(isBusy = false, needsOnboarding = false, userProfile = profile) }
                    soundEngine.playNotificationTone(preferences.value.notificationTone)
                    activeUserId?.let { subscribeCloudCollections(it) }
                }
                .onFailure { e ->
                    _uiState.update { it.copy(isBusy = false, errorMessage = e.message) }
                }
        }
    }

    fun updateProfile(displayName: String, bio: String) {
        viewModelScope.launch {
            repository.updateProfile(displayName, bio)
                .onSuccess { _uiState.update { it.copy(statusBanner = "تم حفظ التعديلات بنجاح") } }
                .onFailure { e -> _uiState.update { it.copy(errorMessage = e.message) } }
        }
    }

    fun rotateQrToken() {
        viewModelScope.launch {
            repository.rotateQrToken()
                .onSuccess { _uiState.update { it.copy(statusBanner = "تم تجديد رمز المشاركة QR") } }
                .onFailure { e -> _uiState.update { it.copy(errorMessage = e.message) } }
        }
    }

    // --- Conversations & Messaging ---
    fun selectConversation(convId: String) {
        _uiState.update { it.copy(activeConversationId = convId) }
        val uid = activeUserId ?: return
        messagesJob?.cancel()
        messagesJob = viewModelScope.launch {
            repository.observeMessages(convId, uid)
                .catch { e -> handleStreamError(e) }
                .collect { msgs ->
                    val currentIds = msgs.map { it.id }.toSet()
                    val loadedBefore = initialMessagesLoadedConvs.contains(convId)
                    val prevIds = seenMessageIdsByConv[convId].orEmpty()
                    if (loadedBefore) {
                        val hasNewIncoming = msgs.any { m ->
                            m.id !in prevIds && m.senderId.isNotBlank() && m.senderId != uid
                        }
                        if (hasNewIncoming && preferences.value.messageSoundsEnabled && !preferences.value.quietHoursEnabled) {
                            soundEngine.playMessageReceived()
                        }
                    } else {
                        initialMessagesLoadedConvs.add(convId)
                    }
                    seenMessageIdsByConv[convId] = currentIds
                    _uiState.update { it.copy(messages = msgs) }
                }
        }
    }

    fun createConversation(title: String, peerUid: String = "", isGroup: Boolean = false) {
        val cleanTitle = title.trim().ifBlank { "محادثة جديدة" }
        viewModelScope.launch {
            val members = if (peerUid.isBlank()) emptyList() else listOf(peerUid.trim())
            repository.createOrOpenConversation(cleanTitle, members, isGroup)
                .onSuccess { id -> selectConversation(id) }
                .onFailure { e -> _uiState.update { it.copy(errorMessage = e.message) } }
        }
    }

    fun sendTextMessage(text: String, replyPreview: String? = null) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        val convId = _uiState.value.activeConversationId ?: run {
            createConversation("مفكرة VERA NEGM")
            return
        }
        val type = if (clean.contains("https://veranegm.app/") || clean.contains("veranegm://")) "LINK_CARD" else "TEXT"
        val conv = _uiState.value.conversations.firstOrNull { it.id == convId }
        viewModelScope.launch {
            repository.sendMessage(convId, conv?.memberUids.orEmpty(), type, clean, replyPreview)
                .onSuccess {
                    if (preferences.value.messageSoundsEnabled) {
                        soundEngine.playMessageSent()
                    }
                }
                .onFailure { e -> _uiState.update { it.copy(errorMessage = e.message) } }
        }
    }

    // --- Voice Recording & Gemini AI Transcription ---
    fun startVoiceRecording() {
        voiceHelper.startRecording()
            .onSuccess {
                _uiState.update {
                    it.copy(
                        recordingVoice = true,
                        recordingPaused = false,
                        recordingSeconds = 0L,
                        waveformSamples = emptyList(),
                    )
                }
                viewModelScope.launch {
                    while (_uiState.value.recordingVoice) {
                        delay(200)
                        if (!_uiState.value.recordingPaused) {
                            val amp = voiceHelper.sampleAmplitude()
                            _uiState.update { st ->
                                val nextSamples = (st.waveformSamples + amp).takeLast(32)
                                st.copy(
                                    waveformSamples = nextSamples,
                                    recordingSeconds = (nextSamples.size / 5L).coerceAtLeast(st.recordingSeconds)
                                )
                            }
                        }
                    }
                }
            }
            .onFailure { e ->
                _uiState.update { it.copy(errorMessage = "يرجى السماح بصلاحية الميكروفون لتسجيل رسالة صوتية.") }
            }
    }

    fun togglePauseVoiceRecording() {
        val paused = _uiState.value.recordingPaused
        if (paused) voiceHelper.resumeRecording() else voiceHelper.pauseRecording()
        _uiState.update { it.copy(recordingPaused = !paused) }
    }

    fun cancelVoiceRecording() {
        voiceHelper.cancelRecording()
        _uiState.update { it.copy(recordingVoice = false, recordingPaused = false, waveformSamples = emptyList(), recordingSeconds = 0L) }
    }

    fun sendVoiceRecording() {
        val duration = _uiState.value.recordingSeconds.coerceAtLeast(1L)
        val file = voiceHelper.stopRecording()
        _uiState.update { it.copy(recordingVoice = false, recordingPaused = false, waveformSamples = emptyList(), recordingSeconds = 0L) }
        val convId = _uiState.value.activeConversationId ?: return
        val uid = activeUserId ?: return
        val localPath = file?.absolutePath.orEmpty()
        val msg = ChatMessage(
            id = "voice_${UUID.randomUUID().toString().take(8)}",
            conversationId = convId,
            senderId = uid,
            type = "VOICE",
            text = "رسالة صوتية",
            voiceDurationSec = duration,
            localAudioPath = localPath,
        )
        _uiState.update { st ->
            st.copy(
                messages = st.messages + msg,
                conversations = st.conversations.map { if (it.id == convId) it.copy(lastMessage = "رسالة صوتية (${duration}ث)") else it }
            )
        }
        val conv = _uiState.value.conversations.firstOrNull { it.id == convId }
        viewModelScope.launch {
            repository.sendMessage(convId, conv?.memberUids.orEmpty(), "VOICE", "رسالة صوتية", voiceDurationSec = duration)
                .onSuccess {
                    if (preferences.value.messageSoundsEnabled) {
                        soundEngine.playMessageSent()
                    }
                }
        }
    }

    fun togglePlayVoice(path: String) {
        if (path.isBlank()) {
            _uiState.update { it.copy(errorMessage = "لا يوجد ملف صوتي محلي متاح لهذا التسجيل.") }
            return
        }
        if (_uiState.value.playingAudioPath == path) {
            voiceHelper.stopPlayback()
            _uiState.update { it.copy(playingAudioPath = null) }
        } else {
            val ok = voiceHelper.playAudio(path, _uiState.value.playbackSpeed) {
                _uiState.update { it.copy(playingAudioPath = null) }
            }
            if (ok) {
                _uiState.update { it.copy(playingAudioPath = path) }
            } else {
                _uiState.update { it.copy(errorMessage = "تعذر تشغيل التسجيل الصوتي.") }
            }
        }
    }

    fun cyclePlaybackSpeed() {
        val next = when (_uiState.value.playbackSpeed) {
            1.0f -> 1.5f
            1.5f -> 2.0f
            else -> 1.0f
        }
        voiceHelper.setPlaybackSpeed(next)
        _uiState.update { it.copy(playbackSpeed = next) }
    }

    fun transcribeVoiceMessage(msg: ChatMessage) {
        viewModelScope.launch {
            _uiState.update { it.copy(transcribingMessageId = msg.id, errorMessage = null) }
            transcriptionService.transcribeAudioFile(msg.localAudioPath)
                .onSuccess { result ->
                    _uiState.update { st ->
                        st.copy(
                            transcribingMessageId = null,
                            messages = st.messages.map {
                                if (it.id == msg.id) it.copy(transcript = result.text, transcriptLang = result.detectedLanguage)
                                else it
                            }
                        )
                    }
                    if (msg.conversationId.isNotBlank()) {
                        repository.saveTranscript(msg.conversationId, msg.id, result.text, result.detectedLanguage)
                    }
                }
                .onFailure { e ->
                    _uiState.update { it.copy(transcribingMessageId = null, errorMessage = e.message) }
                }
        }
    }

    // --- VERA FEED Posts & Stories ---
    fun publishPost(caption: String, mediaType: String, visibility: String, rawHashtags: String) {
        val profile = _uiState.value.userProfile ?: return
        val clean = caption.trim()
        if (clean.isEmpty()) return
        val tags = rawHashtags.split(" ", ",", "،")
            .map { it.trim().removePrefix("#") }
            .filter { it.isNotBlank() }
            .take(10)

        viewModelScope.launch {
            repository.publishPost(profile, clean, mediaType, visibility, tags)
                .onSuccess { _uiState.update { it.copy(statusBanner = "تم نشر المنشور في VERA FEED") } }
                .onFailure { e -> _uiState.update { it.copy(errorMessage = e.message) } }
        }
    }

    fun likePost(postId: String) {
        _uiState.update { st ->
            st.copy(posts = st.posts.map {
                if (it.id == postId) it.copy(likesCount = it.likesCount + 1, likedByMe = true) else it
            })
        }
        viewModelScope.launch { repository.incrementPostLike(postId) }
    }

    fun publishStory(caption: String, visibility: String) {
        val profile = _uiState.value.userProfile ?: return
        val clean = caption.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            repository.createStory(profile, clean, visibility)
                .onSuccess { _uiState.update { it.copy(statusBanner = "تم نشر القصة لمدة 24 ساعة") } }
                .onFailure { e -> _uiState.update { it.copy(errorMessage = e.message) } }
        }
    }

    // --- Calls (Real ringtone playback + UI state machine + WebRTC status notice) ---
    fun startCall(peerName: String, peerVerified: Boolean, isVideo: Boolean) {
        soundEngine.playRingtone(preferences.value.callRingtone, loop = true)
        _uiState.update {
            it.copy(
                activeCall = ActiveCallUi(
                    peerName = peerName,
                    peerVerified = peerVerified,
                    isVideo = isVideo,
                    isOutgoing = true,
                    connected = false,
                    cameraEnabled = isVideo,
                )
            )
        }
        viewModelScope.launch {
            while (_uiState.value.activeCall != null) {
                delay(1000)
                _uiState.update { st ->
                    val c = st.activeCall ?: return@update st
                    if (c.connected) st.copy(activeCall = c.copy(elapsedSeconds = c.elapsedSeconds + 1))
                    else st
                }
            }
        }
    }

    fun toggleCallMute() {
        _uiState.update { st -> st.copy(activeCall = st.activeCall?.copy(muted = !st.activeCall.muted)) }
    }

    fun toggleCallSpeaker() {
        _uiState.update { st -> st.copy(activeCall = st.activeCall?.copy(speakerOn = !st.activeCall.speakerOn)) }
    }

    fun toggleCallCamera() {
        _uiState.update { st -> st.copy(activeCall = st.activeCall?.copy(cameraEnabled = !st.activeCall.cameraEnabled)) }
    }

    fun endActiveCall() {
        val c = _uiState.value.activeCall
        soundEngine.stop()
        if (c != null) {
            val record = CallRecord(
                id = "call_${UUID.randomUUID().toString().take(8)}",
                peerName = c.peerName,
                peerVerified = c.peerVerified,
                callType = if (c.isVideo) "VIDEO" else "AUDIO",
                status = if (c.connected) "ENDED" else "MISSED",
                durationSec = c.elapsedSeconds,
            )
            _uiState.update { it.copy(activeCall = null, callHistory = listOf(record) + it.callHistory) }
        } else {
            _uiState.update { it.copy(activeCall = null) }
        }
    }

    // --- QR Web Login & Linked Devices ---
    fun onQrScanned(payload: String) {
        val clean = payload.trim()
        if (clean.startsWith("veranegm://qr-login/")) {
            val sessionId = clean.removePrefix("veranegm://qr-login/").substringBefore("?").take(128)
            _uiState.update {
                it.copy(pendingQrApproval = Triple(sessionId, "VERA NEGM Web Desktop", "Browser Session"))
            }
        } else if (clean.startsWith("veranegm://u/")) {
            val userRef = clean.removePrefix("veranegm://u/")
            _uiState.update { it.copy(statusBanner = "تم مسح ملف المستخدم: @$userRef") }
        } else {
            _uiState.update { it.copy(statusBanner = "تمت قراءة الرمز: ${clean.take(40)}") }
        }
    }

    fun confirmQrDesktopLogin() {
        val pending = _uiState.value.pendingQrApproval ?: return
        _uiState.update { it.copy(pendingQrApproval = null) }
        viewModelScope.launch {
            repository.approveQrSession(pending.first, pending.second, pending.third, "Web Browser")
                .onSuccess { _uiState.update { it.copy(statusBanner = "تمت الموافقة وتأكيد دخول الويب!") } }
                .onFailure { e -> _uiState.update { it.copy(errorMessage = e.message) } }
        }
    }

    fun dismissQrApproval() {
        _uiState.update { it.copy(pendingQrApproval = null) }
    }

    fun revokeDevice(deviceId: String) {
        viewModelScope.launch {
            repository.revokeLinkedDevice(deviceId)
                .onSuccess { _uiState.update { it.copy(statusBanner = "تم تسجيل الخروج من الجهاز") } }
                .onFailure { e -> _uiState.update { it.copy(errorMessage = e.message) } }
        }
    }

    fun markNotificationRead(notifId: String) {
        _uiState.update { st ->
            st.copy(notifications = st.notifications.map { if (it.id == notifId) it.copy(read = true) else it })
        }
        viewModelScope.launch { repository.markNotificationRead(notifId) }
    }

    fun submitReport(targetType: String, targetId: String, reason: String) {
        viewModelScope.launch {
            repository.submitReport(targetType, targetId, reason)
                .onSuccess { _uiState.update { it.copy(statusBanner = "تم إرسال البلاغ لإدارة VERA NEGM") } }
                .onFailure { e -> _uiState.update { it.copy(errorMessage = e.message) } }
        }
    }

    // --- Admin Dashboard ---
    fun loadAdminDashboard() {
        if (!_uiState.value.isAdmin) return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            val users = repository.adminSearchUsers().getOrDefault(emptyList())
            val reports = repository.adminLoadReports().getOrDefault(emptyList())
            val logs = repository.adminLoadAuditLogs().getOrDefault(emptyList())
            _uiState.update {
                it.copy(isBusy = false, adminUsers = users, adminReports = reports, adminAuditLogs = logs)
            }
        }
    }

    fun adminToggleVerified(targetUid: String, verified: Boolean, reason: String) {
        viewModelScope.launch {
            repository.adminSetVerification(targetUid, verified, reason)
                .onSuccess {
                    _uiState.update {
                        it.copy(statusBanner = if (verified) "تم توثيق الحساب بالعلامة الزرقاء" else "تم إلغاء التوثيق")
                    }
                    loadAdminDashboard()
                }
                .onFailure { e -> _uiState.update { it.copy(errorMessage = e.message) } }
        }
    }

    fun adminResolveReport(reportId: String, status: String) {
        viewModelScope.launch {
            repository.adminResolveReport(reportId, status)
                .onSuccess { loadAdminDashboard() }
                .onFailure { e -> _uiState.update { it.copy(errorMessage = e.message) } }
        }
    }

    // --- Preferences ---
    fun updatePreferences(transform: (VeraPreferences) -> VeraPreferences) {
        viewModelScope.launch { prefsManager.update(transform) }
    }

    fun clearBanners() {
        _uiState.update { it.copy(statusBanner = null, errorMessage = null) }
    }

    override fun onCleared() {
        super.onCleared()
        soundEngine.stop()
        voiceHelper.stopPlayback()
        voiceHelper.cancelRecording()
    }
}
