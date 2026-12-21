package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.DynamicFeed
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.AppLanguage
import com.example.data.FirebaseSafe
import com.example.data.VeraNotificationHelper
import com.example.data.attemptAutoSignIn
import com.example.data.configureAppCheck
import com.example.data.signOutSafely
import com.example.ui.components.QrScannerDialog
import com.example.ui.components.VnLogoMark
import com.example.ui.components.VnSplashIntro
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CallOverlayScreen
import com.example.ui.screens.ChatRoomScreen
import com.example.ui.screens.ChatsListScreen
import com.example.ui.screens.ControlCenterScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.OnboardingProfileScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.VeraFeedScreen
import com.example.ui.theme.LocalVnColors
import com.example.ui.theme.VeraNegmTheme
import com.example.ui.theme.VnAccentStyle
import com.example.viewmodel.VeraViewModel
import com.google.firebase.auth.FirebaseAuth

private enum class VeraTab(val arLabel: String, val enLabel: String) {
    CHATS("المحادثات", "Chats"),
    FEED("VERA FEED", "VERA FEED"),
    ALERTS("الإشعارات", "Alerts"),
    PROFILE("حسابي", "Profile"),
    CONTROL("التحكم", "Control"),
}

class MainActivity : ComponentActivity() {
    private var initialDeepLink: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Step 1: Configure App Check with launch Intent before Compose UI or ViewModels.
        configureAppCheck(this, intent)
        VeraNotificationHelper.ensureChannels(this)
        initialDeepLink = intent?.dataString
        enableEdgeToEdge()

        setContent {
            VeraNegmRoot(initialDeepLink = initialDeepLink)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
    }
}

@Composable
private fun VeraNegmRoot(initialDeepLink: String?) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val vm: VeraViewModel = viewModel(
        key = "vera_root",
        factory = viewModelFactory {
            initializer { VeraViewModel(context.applicationContext) }
        }
    )

    val prefs by vm.preferences.collectAsStateWithLifecycle()
    val state by vm.uiState.collectAsStateWithLifecycle()

    val auth = remember { FirebaseSafe.authOrNull(context) }
    var firebaseUid by remember { mutableStateOf(auth?.currentUser?.uid) }
    var showSplash by remember { mutableStateOf(true) }
    var selectedTab by remember { mutableStateOf(VeraTab.CHATS) }
    var showChatRoomOnPhone by remember { mutableStateOf(false) }
    var showAdminDashboard by remember { mutableStateOf(false) }
    var showQrScanner by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }

    // Safely observe Firebase Auth state only when google-services.json initialized Firebase
    DisposableEffect(auth) {
        if (auth == null) return@DisposableEffect onDispose {}
        val listener = FirebaseAuth.AuthStateListener { a ->
            firebaseUid = a.currentUser?.uid
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        if (auth != null && auth.currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { firebaseUid = auth.currentUser?.uid },
                onUnauthenticated = {},
                scope = scope,
            )
        }
        if (!initialDeepLink.isNullOrBlank()) {
            vm.onQrScanned(initialDeepLink)
        }
    }

    LaunchedEffect(firebaseUid) {
        firebaseUid?.let { vm.attachCloudUser(it) }
    }

    LaunchedEffect(state.statusBanner, state.errorMessage) {
        val msg = state.errorMessage ?: state.statusBanner
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            vm.clearBanners()
        }
    }

    val isAr = prefs.language == AppLanguage.AR
    val direction = if (isAr) LayoutDirection.Rtl else LayoutDirection.Ltr
    val accentStyle = if (prefs.accentCyan) VnAccentStyle.CYAN else VnAccentStyle.CRIMSON

    CompositionLocalProvider(LocalLayoutDirection provides direction) {
        VeraNegmTheme(
            darkTheme = prefs.darkTheme,
            accentStyle = accentStyle,
            fontScale = prefs.fontScale,
        ) {
            val vn = LocalVnColors.current

            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background,
                contentColor = MaterialTheme.colorScheme.onBackground,
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                when {
                    showSplash -> {
                        VnSplashIntro(
                            reduceMotion = prefs.reduceMotion,
                            onPlaySting = { vm.soundEngine.playIntroSting() },
                            onFinished = { showSplash = false },
                        )
                    }

                    state.activeCall != null -> {
                        CallOverlayScreen(
                            call = state.activeCall!!,
                            onToggleMute = vm::toggleCallMute,
                            onToggleSpeaker = vm::toggleCallSpeaker,
                            onToggleCamera = vm::toggleCallCamera,
                            onEndCall = vm::endActiveCall,
                        )
                    }

                    firebaseUid == null -> {
                        AuthScreen(
                            isAr = isAr,
                            onToggleLanguage = {
                                vm.updatePreferences {
                                    it.copy(language = if (isAr) AppLanguage.EN else AppLanguage.AR)
                                }
                            },
                            onAuthSuccess = {
                                firebaseUid = auth?.currentUser?.uid
                                firebaseUid?.let { vm.attachCloudUser(it) }
                            },
                        )
                    }

                    state.needsOnboarding -> {
                        OnboardingProfileScreen(
                            defaultDisplayName = auth?.currentUser?.displayName.orEmpty(),
                            isBusy = state.isBusy,
                            errorMessage = state.errorMessage,
                            onCheckUsername = vm::checkUsernameAvailable,
                            onCreateProfile = vm::completeOnboarding,
                        )
                    }

                    showAdminDashboard -> {
                        Box(modifier = Modifier.fillMaxSize().safeDrawingPadding()) {
                            AdminDashboardScreen(
                                users = state.adminUsers,
                                reports = state.adminReports,
                                auditLogs = state.adminAuditLogs,
                                onLoad = vm::loadAdminDashboard,
                                onToggleVerified = vm::adminToggleVerified,
                                onResolveReport = vm::adminResolveReport,
                                onBack = { showAdminDashboard = false },
                            )
                        }
                    }

                    else -> {
                        val unreadAlerts = state.notifications.count { !it.read }
                        val activeConv = state.conversations.firstOrNull { it.id == state.activeConversationId }

                        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                            val isExpanded = maxWidth >= 840.dp

                            Scaffold(
                                containerColor = MaterialTheme.colorScheme.background,
                                snackbarHost = { SnackbarHost(snackbarHostState) },
                                topBar = {
                                    if (!(selectedTab == VeraTab.CHATS && showChatRoomOnPhone && !isExpanded)) {
                                        Surface(
                                            color = vn.glassSurface,
                                            contentColor = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .safeDrawingPadding()
                                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    VnLogoMark(size = 32.dp)
                                                    Spacer(Modifier.width(10.dp))
                                                    Column {
                                                        Text(
                                                            text = "VERA NEGM",
                                                            style = MaterialTheme.typography.titleMedium,
                                                        )
                                                    }
                                                }
                                                IconButton(
                                                    onClick = { showQrScanner = true },
                                                    modifier = Modifier.testTag("top_qr_scan_button"),
                                                ) {
                                                    Icon(
                                                        Icons.Rounded.QrCodeScanner,
                                                        contentDescription = "مسح QR",
                                                        tint = vn.accentPrimary,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                },
                                bottomBar = {
                                    if (!isExpanded && !(selectedTab == VeraTab.CHATS && showChatRoomOnPhone)) {
                                        NavigationBar(containerColor = vn.glassSurface) {
                                            VeraTab.entries.forEach { tab ->
                                                val icon = when (tab) {
                                                    VeraTab.CHATS -> Icons.Rounded.ChatBubble
                                                    VeraTab.FEED -> Icons.Rounded.DynamicFeed
                                                    VeraTab.ALERTS -> Icons.Rounded.Notifications
                                                    VeraTab.PROFILE -> Icons.Rounded.Person
                                                    VeraTab.CONTROL -> Icons.Rounded.Tune
                                                }
                                                NavigationBarItem(
                                                    selected = selectedTab == tab,
                                                    onClick = { selectedTab = tab },
                                                    icon = {
                                                        if (tab == VeraTab.ALERTS && unreadAlerts > 0) {
                                                            BadgedBox(badge = { Badge { Text("$unreadAlerts") } }) {
                                                                Icon(icon, contentDescription = null)
                                                            }
                                                        } else {
                                                            Icon(icon, contentDescription = null)
                                                        }
                                                    },
                                                    label = { Text(if (isAr) tab.arLabel else tab.enLabel) },
                                                    modifier = Modifier.testTag("nav_${tab.name.lowercase()}"),
                                                )
                                            }
                                        }
                                    }
                                },
                            ) { innerPadding ->
                                Row(
                                    modifier = Modifier.fillMaxSize().padding(innerPadding)
                                ) {
                                    if (isExpanded) {
                                        NavigationRail(
                                            containerColor = vn.glassSurface,
                                            modifier = Modifier.fillMaxHeight(),
                                        ) {
                                            VeraTab.entries.forEach { tab ->
                                                val icon = when (tab) {
                                                    VeraTab.CHATS -> Icons.Rounded.ChatBubble
                                                    VeraTab.FEED -> Icons.Rounded.DynamicFeed
                                                    VeraTab.ALERTS -> Icons.Rounded.Notifications
                                                    VeraTab.PROFILE -> Icons.Rounded.Person
                                                    VeraTab.CONTROL -> Icons.Rounded.Tune
                                                }
                                                NavigationRailItem(
                                                    selected = selectedTab == tab,
                                                    onClick = { selectedTab = tab },
                                                    icon = { Icon(icon, contentDescription = null) },
                                                    label = { Text(if (isAr) tab.arLabel else tab.enLabel) },
                                                )
                                            }
                                        }
                                    }

                                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                                        when (selectedTab) {
                                            VeraTab.CHATS -> {
                                                if (isExpanded) {
                                                    Row(modifier = Modifier.fillMaxSize()) {
                                                        Box(modifier = Modifier.weight(0.42f)) {
                                                            ChatsListScreen(
                                                                conversations = state.conversations,
                                                                suggestedUsers = state.suggestedUsers,
                                                                followingIds = state.followingIds,
                                                                activeConversationId = state.activeConversationId,
                                                                isAr = isAr,
                                                                onOpenConversation = { id -> vm.selectConversation(id) },
                                                                onCreateConversation = vm::createConversation,
                                                                onToggleFriend = vm::toggleFriend,
                                                                onStartDirectChat = vm::startDirectChat,
                                                            )
                                                        }
                                                        Box(modifier = Modifier.weight(0.58f)) {
                                                            if (activeConv != null) {
                                                                ChatRoomScreen(
                                                                    conversation = activeConv,
                                                                    messages = state.messages.filter { it.conversationId == activeConv.id },
                                                                    myUserId = firebaseUid.orEmpty(),
                                                                    bubbleStyle = prefs.bubbleStyle,
                                                                    recordingVoice = state.recordingVoice,
                                                                    recordingPaused = state.recordingPaused,
                                                                    recordingSeconds = state.recordingSeconds,
                                                                    waveformSamples = state.waveformSamples,
                                                                    transcribingMessageId = state.transcribingMessageId,
                                                                    playingAudioPath = state.playingAudioPath,
                                                                    playbackSpeed = state.playbackSpeed,
                                                                    showBack = false,
                                                                    onBack = {},
                                                                    onSendText = vm::sendTextMessage,
                                                                    onStartVoice = vm::startVoiceRecording,
                                                                    onTogglePauseVoice = vm::togglePauseVoiceRecording,
                                                                    onCancelVoice = vm::cancelVoiceRecording,
                                                                    onSendVoice = vm::sendVoiceRecording,
                                                                    onTogglePlayVoice = vm::togglePlayVoice,
                                                                    onCycleSpeed = vm::cyclePlaybackSpeed,
                                                                    onTranscribe = vm::transcribeVoiceMessage,
                                                                    onStartAudioCall = { vm.startCall(activeConv.title, activeConv.peerVerified, false) },
                                                                    onStartVideoCall = { vm.startCall(activeConv.title, activeConv.peerVerified, true) },
                                                                    onOpenLinkCard = { selectedTab = VeraTab.FEED },
                                                                )
                                                            }
                                                        }
                                                    }
                                                } else if (showChatRoomOnPhone && activeConv != null) {
                                                    ChatRoomScreen(
                                                        conversation = activeConv,
                                                        messages = state.messages.filter { it.conversationId == activeConv.id },
                                                        myUserId = firebaseUid.orEmpty(),
                                                        bubbleStyle = prefs.bubbleStyle,
                                                        recordingVoice = state.recordingVoice,
                                                        recordingPaused = state.recordingPaused,
                                                        recordingSeconds = state.recordingSeconds,
                                                        waveformSamples = state.waveformSamples,
                                                        transcribingMessageId = state.transcribingMessageId,
                                                        playingAudioPath = state.playingAudioPath,
                                                        playbackSpeed = state.playbackSpeed,
                                                        showBack = true,
                                                        onBack = { showChatRoomOnPhone = false },
                                                        onSendText = vm::sendTextMessage,
                                                        onStartVoice = vm::startVoiceRecording,
                                                        onTogglePauseVoice = vm::togglePauseVoiceRecording,
                                                        onCancelVoice = vm::cancelVoiceRecording,
                                                        onSendVoice = vm::sendVoiceRecording,
                                                        onTogglePlayVoice = vm::togglePlayVoice,
                                                        onCycleSpeed = vm::cyclePlaybackSpeed,
                                                        onTranscribe = vm::transcribeVoiceMessage,
                                                        onStartAudioCall = { vm.startCall(activeConv.title, activeConv.peerVerified, false) },
                                                        onStartVideoCall = { vm.startCall(activeConv.title, activeConv.peerVerified, true) },
                                                        onOpenLinkCard = {
                                                            showChatRoomOnPhone = false
                                                            selectedTab = VeraTab.FEED
                                                        },
                                                    )
                                                } else {
                                                    ChatsListScreen(
                                                        conversations = state.conversations,
                                                        suggestedUsers = state.suggestedUsers,
                                                        followingIds = state.followingIds,
                                                        activeConversationId = state.activeConversationId,
                                                        isAr = isAr,
                                                        onOpenConversation = { id ->
                                                            vm.selectConversation(id)
                                                            showChatRoomOnPhone = true
                                                        },
                                                        onCreateConversation = { title, peer, isGroup ->
                                                            vm.createConversation(title, peer, isGroup)
                                                            showChatRoomOnPhone = true
                                                        },
                                                        onToggleFriend = vm::toggleFriend,
                                                        onStartDirectChat = { user ->
                                                            vm.startDirectChat(user)
                                                            showChatRoomOnPhone = true
                                                        },
                                                    )
                                                }
                                            }

                                            VeraTab.FEED -> {
                                                VeraFeedScreen(
                                                    posts = state.posts,
                                                    stories = state.stories,
                                                    isAr = isAr,
                                                    onPublishPost = vm::publishPost,
                                                    onPublishStory = vm::publishStory,
                                                    onLikePost = vm::likePost,
                                                    onReportPost = { id, reason -> vm.submitReport("POST", id, reason) },
                                                )
                                            }

                                            VeraTab.ALERTS -> {
                                                NotificationsScreen(
                                                    notifications = state.notifications,
                                                    preferences = prefs,
                                                    isAr = isAr,
                                                    onMarkRead = vm::markNotificationRead,
                                                    onUpdatePrefs = vm::updatePreferences,
                                                )
                                            }

                                            VeraTab.PROFILE -> {
                                                state.userProfile?.let { p ->
                                                    ProfileScreen(
                                                        profile = p,
                                                        isAr = isAr,
                                                        onUpdateProfile = vm::updateProfile,
                                                        onRotateQr = vm::rotateQrToken,
                                                        onNotify = { msg ->
                                                            // Simple confirmation via snackbar
                                                            vm.soundEngine.playNotificationTone(prefs.notificationTone)
                                                        },
                                                    )
                                                }
                                            }

                                            VeraTab.CONTROL -> {
                                                ControlCenterScreen(
                                                    preferences = prefs,
                                                    linkedDevices = state.linkedDevices,
                                                    isAdmin = state.isAdmin,
                                                    soundEngine = vm.soundEngine,
                                                    onUpdatePrefs = vm::updatePreferences,
                                                    onScanDesktopQr = { showQrScanner = true },
                                                    onRevokeDevice = vm::revokeDevice,
                                                    onOpenAdminDashboard = { showAdminDashboard = true },
                                                    onReplayIntro = { showSplash = true },
                                                    onSignOut = {
                                                        signOutSafely(context, credentialManager, scope) {
                                                            vm.clearSession()
                                                            firebaseUid = null
                                                        }
                                                    },
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (showQrScanner) {
                    QrScannerDialog(
                        onScanned = { payload ->
                            showQrScanner = false
                            vm.onQrScanned(payload)
                        },
                        onDismiss = { showQrScanner = false },
                    )
                }

                state.pendingQrApproval?.let { (sessionId, deviceName, browser) ->
                    AlertDialog(
                        onDismissRequest = vm::dismissQrApproval,
                        title = { Text(if (isAr) "تأكيد دخول جهاز كمبيوتر" else "Approve Desktop Login") },
                        text = {
                            Text(
                                if (isAr) "هل ترغب في منح جلسة دخول آمنة للجهاز:\n$deviceName ($browser)\nمعرف الجلسة: $sessionId"
                                else "Grant secure login session to:\n$deviceName ($browser)\nSession: $sessionId"
                            )
                        },
                        confirmButton = {
                            Button(onClick = vm::confirmQrDesktopLogin, modifier = Modifier.testTag("confirm_qr_login")) {
                                Text(if (isAr) "تأكيد الدخول" else "Approve")
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = vm::dismissQrApproval) { Text(if (isAr) "رفض" else "Deny") }
                        },
                    )
                }
            }
        }
    }
}
}
