package com.example.data

import android.content.Context
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

const val PRIMARY_OWNER_EMAIL = "njma6797@gmail.com"
val OWNER_ADMIN_EMAILS = setOf("njma6797@gmail.com", "nwemo8373@gmail.com")

class VeraRepository(private val context: Context) {
    private val db: FirebaseFirestore?
        get() = FirebaseSafe.firestoreOrNull(context)

    private val auth
        get() = FirebaseSafe.authOrNull(context)

    val isCloudConfigured: Boolean
        get() = db != null && auth != null

    val currentUserId: String?
        get() = auth?.currentUser?.uid

    val currentUserEmail: String?
        get() = auth?.currentUser?.email

    val isCurrentUserVerifiedAdmin: Boolean
        get() {
            val u = auth?.currentUser ?: return false
            val email = u.email?.lowercase() ?: return false
            return u.isEmailVerified && email in OWNER_ADMIN_EMAILS
        }

    private fun requireDb(): FirebaseFirestore =
        db ?: throw IllegalStateException("Firebase Firestore غير مهيأ.")

    private fun requireUid(): String =
        auth?.currentUser?.uid ?: throw IllegalStateException("يرجى تسجيل الدخول باستخدام Google أولاً.")

    private fun <T> Flow<T>.guardFirestore(operation: OperationType, path: String, uid: String): Flow<T> =
        this.catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            val toLog = fsError ?: (error as? Exception)
            if (toLog != null && auth?.currentUser?.uid == uid) {
                handleFirestoreError(toLog, operation, path)
            }
            throw error
        }

    suspend fun checkIsAdminDoc(uid: String): Boolean {
        val firestore = db ?: return false
        if (isCurrentUserVerifiedAdmin) return true
        return try {
            firestore.collection("admins").document(uid).get().await().exists()
        } catch (_: Exception) {
            false
        }
    }

    suspend fun loadProfile(uid: String): Result<UserProfile?> {
        val path = "users/$uid"
        return try {
            val snap = requireDb().document(path).get().await()
            val profile = snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            Result.success(profile)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    fun observeProfile(uid: String): Flow<UserProfile?> = flow {
        val path = "users/$uid"
        requireDb().document(path)
            .snapshots()
            .map { it.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .guardFirestore(OperationType.GET, path, uid)
            .collect { emit(it) }
    }

    /** Checks whether a sanitized username (3..20 chars, lowercase letters/digits/_) is free. */
    suspend fun isUsernameAvailable(rawUsername: String): Result<Boolean> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        val username = rawUsername.trim().lowercase().removePrefix("@").replace(Regex("[^a-z0-9_]"), "")
        if (username.length !in 3..20) return Result.success(false)
        return try {
            val snap = requireDb().collection("usernames").document(username).get().await()
            Result.success(!snap.exists() || snap.getString("ownerId") == uid)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /** Creates initial profile with atomic Firestore Transaction reserving unique username and VN-xxxxxx userCode. */
    suspend fun createInitialProfile(
        displayName: String,
        rawUsername: String,
        bio: String,
    ): Result<UserProfile> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        val username = rawUsername.trim().lowercase().removePrefix("@").replace(Regex("[^a-z0-9_]"), "")
        if (username.length !in 3..20) {
            return Result.failure(IllegalArgumentException("اسم المستخدم يجب أن يكون بين 3 و20 حرفاً إنجليزياً صغيراً أو أرقاماً أو _."))
        }
        val cleanName = displayName.trim().ifBlank { username }
        val qrToken = UUID.randomUUID().toString().replace("-", "").take(20)
        val firestore = try { requireDb() } catch (e: Exception) { return Result.failure(e) }

        var lastError: Exception? = null
        repeat(5) {
            val userCode = generateVeraUserCode()
            try {
                firestore.runTransaction { tx ->
                    val usernameRef = firestore.collection("usernames").document(username)
                    val codeRef = firestore.collection("userCodes").document(userCode)
                    val userRef = firestore.collection("users").document(uid)
                    val privateRef = userRef.collection("private").document("account")

                    val existingUsername = tx.get(usernameRef)
                    if (existingUsername.exists() && existingUsername.getString("ownerId") != uid) {
                        throw IllegalStateException("USERNAME_TAKEN")
                    }
                    val existingCode = tx.get(codeRef)
                    if (existingCode.exists()) {
                        throw IllegalStateException("CODE_COLLISION")
                    }

                    val now = FieldValue.serverTimestamp()
                    tx.set(usernameRef, mapOf("ownerId" to uid, "username" to username, "createdAt" to now))
                    tx.set(codeRef, mapOf("ownerId" to uid, "userCode" to userCode, "createdAt" to now))
                    tx.set(
                        userRef,
                        mapOf(
                            "ownerId" to uid,
                            "displayName" to cleanName.take(80),
                            "username" to username,
                            "userCode" to userCode,
                            "bio" to bio.trim().take(280),
                            "avatarUrl" to (auth?.currentUser?.photoUrl?.toString().orEmpty().take(500)),
                            "coverUrl" to "",
                            "verified" to false,
                            "qrToken" to qrToken,
                            "socialLinks" to emptyList<String>(),
                            "followersCount" to 0L,
                            "followingCount" to 0L,
                            "postsCount" to 0L,
                            "createdAt" to now,
                            "updatedAt" to now,
                        )
                    )
                    tx.set(
                        privateRef,
                        mapOf(
                            "ownerId" to uid,
                            "email" to (auth?.currentUser?.email.orEmpty().take(160)),
                            "phone" to (auth?.currentUser?.phoneNumber.orEmpty().take(32)),
                            "accountStatus" to "ACTIVE",
                            "quietHoursEnabled" to false,
                            "hideMessagePreview" to false,
                            "updatedAt" to now,
                        )
                    )
                }.await()

                return Result.success(
                    UserProfile(
                        id = uid,
                        ownerId = uid,
                        displayName = cleanName,
                        username = username,
                        userCode = userCode,
                        bio = bio.trim(),
                        avatarUrl = auth?.currentUser?.photoUrl?.toString().orEmpty(),
                        verified = false,
                        qrToken = qrToken,
                    )
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (e.message?.contains("USERNAME_TAKEN") == true) {
                    return Result.failure(IllegalStateException("اسم المستخدم @$username محجوز بالفعل، اختر اسماً آخر."))
                }
                if (e.message?.contains("CODE_COLLISION") == true) {
                    lastError = e
                    return@repeat
                }
                handleFirestoreError(e, OperationType.CREATE, "users/$uid")
                return Result.failure(e)
            }
        }
        return Result.failure(lastError ?: IllegalStateException("تعذر توليد كود VN فريد، حاول مرة أخرى."))
    }

    suspend fun updateProfile(displayName: String, bio: String): Result<Unit> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        val path = "users/$uid"
        return try {
            requireDb().document(path).update(
                mapOf(
                    "displayName" to displayName.trim().take(80),
                    "bio" to bio.trim().take(280),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun rotateQrToken(): Result<String> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        val next = UUID.randomUUID().toString().replace("-", "").take(20)
        val path = "users/$uid"
        return try {
            requireDb().document(path).update(
                mapOf("qrToken" to next, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(next)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Real Friend Suggestions & Following ---
    fun observeSuggestedUsers(uid: String): Flow<List<UserProfile>> = flow {
        val path = "users"
        requireDb().collection(path)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(30)
            .snapshots()
            .map { snap ->
                snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .filter { it.ownerId.isNotBlank() && it.ownerId != uid }
            }
            .guardFirestore(OperationType.LIST, path, uid)
            .collect { emit(it) }
    }

    fun observeFollowingIds(uid: String): Flow<Set<String>> = flow {
        val path = "users/$uid/following"
        requireDb().collection(path)
            .snapshots()
            .map { snap -> snap.documents.map { it.id }.toSet() }
            .guardFirestore(OperationType.LIST, path, uid)
            .collect { emit(it) }
    }

    suspend fun addFriend(actor: UserProfile, target: UserProfile): Result<Unit> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        if (target.ownerId.isBlank() || target.ownerId == uid) {
            return Result.failure(IllegalArgumentException("لا يمكن إضافة حسابك الشخصي."))
        }
        val firestore = try { requireDb() } catch (e: Exception) { return Result.failure(e) }
        val followRef = firestore.collection("users").document(uid).collection("following").document(target.ownerId)
        val notifRef = firestore.collection("users").document(target.ownerId).collection("notifications").document()
        return try {
            val now = FieldValue.serverTimestamp()
            val batch = firestore.batch()
            batch.set(
                followRef,
                mapOf(
                    "ownerId" to uid,
                    "targetUid" to target.ownerId,
                    "targetDisplayName" to target.displayName.take(80),
                    "targetUsername" to target.username.take(32),
                    "createdAt" to now,
                )
            )
            batch.set(
                notifRef,
                mapOf(
                    "ownerId" to target.ownerId,
                    "type" to "FOLLOW",
                    "title" to "طلب إضافة صديق جديد",
                    "body" to "${actor.displayName} (@${actor.username}) أضافك إلى قائمة الأصدقاء",
                    "actorUid" to uid,
                    "actorName" to actor.displayName.take(80),
                    "actorVerified" to actor.verified,
                    "targetId" to uid,
                    "read" to false,
                    "createdAt" to now,
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, followRef.path)
            Result.failure(e)
        }
    }

    suspend fun removeFriend(targetUid: String): Result<Unit> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        val path = "users/$uid/following/$targetUid"
        return try {
            requireDb().document(path).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Conversations & Messages ---
    fun observeConversations(uid: String): Flow<List<Conversation>> = flow {
        val path = "conversations"
        requireDb().collection(path)
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(Conversation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.updatedAt?.seconds ?: 0L }
            }
            .guardFirestore(OperationType.LIST, path, uid)
            .collect { emit(it) }
    }

    fun observeMessages(convId: String, uid: String): Flow<List<ChatMessage>> = flow {
        val path = "conversations/$convId/messages"
        requireDb().collection(path)
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.createdAt?.toDate()?.time ?: 0L }
            }
            .guardFirestore(OperationType.LIST, path, uid)
            .collect { emit(it) }
    }

    suspend fun createOrOpenConversation(title: String, memberUids: List<String>, groupChat: Boolean): Result<String> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        val members = (memberUids + uid).distinct().take(50)
        val docRef = try { requireDb().collection("conversations").document() } catch (e: Exception) { return Result.failure(e) }
        return try {
            val now = FieldValue.serverTimestamp()
            docRef.set(
                mapOf(
                    "memberUids" to members,
                    "title" to title.trim().take(80),
                    "groupChat" to groupChat,
                    "lastMessage" to "بدأت المحادثة",
                    "lastSenderId" to uid,
                    "createdAt" to now,
                    "updatedAt" to now,
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun sendMessage(
        convId: String,
        memberUids: List<String>,
        type: String,
        text: String,
        replyPreview: String? = null,
        voiceDurationSec: Long = 0L,
        transcript: String? = null,
        transcriptLang: String? = null,
    ): Result<Unit> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        val firestore = try { requireDb() } catch (e: Exception) { return Result.failure(e) }
        val msgRef = firestore.collection("conversations").document(convId).collection("messages").document()
        return try {
            val now = FieldValue.serverTimestamp()
            val payload = mutableMapOf<String, Any?>(
                "conversationId" to convId,
                "senderId" to uid,
                "memberUids" to (memberUids + uid).distinct(),
                "type" to type,
                "text" to text.take(2000),
                "pinned" to false,
                "edited" to false,
                "deleted" to false,
                "createdAt" to now,
                "updatedAt" to now,
            )
            if (!replyPreview.isNullOrBlank()) payload["replyPreview"] = replyPreview.take(160)
            if (voiceDurationSec > 0L) payload["voiceDurationSec"] = voiceDurationSec
            if (!transcript.isNullOrBlank()) payload["transcript"] = transcript.take(4000)
            if (!transcriptLang.isNullOrBlank()) payload["transcriptLang"] = transcriptLang.take(20)

            val previewText = if (type == "VOICE") "رسالة صوتية (${voiceDurationSec}ث)" else text.take(120)
            val allMembers = (memberUids + uid).distinct()
            val batch = firestore.batch()
            batch.set(msgRef, payload.filterValues { it != null })
            batch.update(
                firestore.collection("conversations").document(convId),
                mapOf(
                    "lastMessage" to previewText,
                    "lastSenderId" to uid,
                    "updatedAt" to now,
                )
            )
            // Deliver real Firestore notifications to every other member in the conversation
            val senderName = (auth?.currentUser?.displayName?.takeIf { it.isNotBlank() } ?: "VERA NEGM").take(80)
            allMembers.filter { it != uid && it.isNotBlank() }.take(15).forEach { targetUid ->
                val notifRef = firestore.collection("users").document(targetUid).collection("notifications").document()
                batch.set(
                    notifRef,
                    mapOf(
                        "ownerId" to targetUid,
                        "type" to "MESSAGE",
                        "title" to senderName,
                        "body" to previewText,
                        "actorUid" to uid,
                        "actorName" to senderName,
                        "actorVerified" to false,
                        "targetId" to convId,
                        "read" to false,
                        "createdAt" to now,
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, msgRef.path)
            Result.failure(e)
        }
    }

    suspend fun saveTranscript(convId: String, messageId: String, transcript: String, lang: String): Result<Unit> {
        val path = "conversations/$convId/messages/$messageId"
        return try {
            requireDb().document(path).update(
                mapOf(
                    "transcript" to transcript.take(4000),
                    "transcriptLang" to lang.take(20),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- VERA FEED Posts & Comments ---
    fun observePublicPosts(uid: String): Flow<List<PostItem>> = flow {
        val path = "posts"
        requireDb().collection(path)
            .whereEqualTo("visibility", "PUBLIC")
            .snapshots()
            .map { snap ->
                snap.toObjects(PostItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .guardFirestore(OperationType.LIST, path, uid)
            .collect { emit(it) }
    }

    suspend fun publishPost(
        author: UserProfile,
        caption: String,
        mediaType: String,
        visibility: String,
        hashtags: List<String>,
        mediaUrl: String = "",
    ): Result<String> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        val docRef = try { requireDb().collection("posts").document() } catch (e: Exception) { return Result.failure(e) }
        return try {
            val now = FieldValue.serverTimestamp()
            val payload = mutableMapOf<String, Any?>(
                "authorId" to uid,
                "authorName" to author.displayName.ifBlank { "VERA Member" }.take(80),
                "authorUsername" to author.username.ifBlank { "member" }.take(32),
                "authorVerified" to author.verified,
                "caption" to caption.trim().take(2000),
                "mediaType" to mediaType,
                "visibility" to visibility,
                "hashtags" to hashtags.take(10),
                "likesCount" to 0L,
                "commentsCount" to 0L,
                "viewsCount" to 0L,
                "createdAt" to now,
                "updatedAt" to now,
            )
            if (mediaUrl.isNotBlank()) payload["mediaUrl"] = mediaUrl.take(500)
            docRef.set(payload.filterValues { it != null }).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun incrementPostLike(postId: String): Result<Unit> {
        val path = "posts/$postId"
        return try {
            requireDb().document(path).update(
                mapOf(
                    "likesCount" to FieldValue.increment(1),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addComment(postId: String, author: UserProfile, text: String): Result<Unit> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        val firestore = try { requireDb() } catch (e: Exception) { return Result.failure(e) }
        val commentRef = firestore.collection("posts").document(postId).collection("comments").document()
        return try {
            val batch = firestore.batch()
            batch.set(
                commentRef,
                mapOf(
                    "postId" to postId,
                    "authorId" to uid,
                    "authorName" to author.displayName.take(80),
                    "authorVerified" to author.verified,
                    "text" to text.trim().take(600),
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.update(
                firestore.collection("posts").document(postId),
                mapOf(
                    "commentsCount" to FieldValue.increment(1),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, commentRef.path)
            Result.failure(e)
        }
    }

    // --- Stories ---
    fun observePublicStories(uid: String): Flow<List<StoryItem>> = flow {
        val path = "stories"
        requireDb().collection(path)
            .whereEqualTo("visibility", "PUBLIC")
            .snapshots()
            .map { snap ->
                snap.toObjects(StoryItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .guardFirestore(OperationType.LIST, path, uid)
            .collect { emit(it) }
    }

    suspend fun createStory(author: UserProfile, caption: String, visibility: String): Result<Unit> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        val ref = try { requireDb().collection("stories").document() } catch (e: Exception) { return Result.failure(e) }
        return try {
            ref.set(
                mapOf(
                    "authorId" to uid,
                    "authorName" to author.displayName.take(80),
                    "authorVerified" to author.verified,
                    "caption" to caption.trim().take(280),
                    "mediaType" to "TEXT",
                    "visibility" to visibility,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    // --- Linked Devices & QR Desktop Login ---
    fun observeLinkedDevices(uid: String): Flow<List<LinkedDevice>> = flow {
        val path = "users/$uid/linkedDevices"
        requireDb().collection(path)
            .snapshots()
            .map { snap ->
                snap.toObjects(LinkedDevice::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.lastActiveAt?.seconds ?: 0L }
            }
            .guardFirestore(OperationType.LIST, path, uid)
            .collect { emit(it) }
    }

    suspend fun approveQrSession(
        sessionId: String,
        deviceName: String,
        browser: String,
        approxLocation: String,
    ): Result<Unit> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        val firestore = try { requireDb() } catch (e: Exception) { return Result.failure(e) }
        return try {
            val now = FieldValue.serverTimestamp()
            val batch = firestore.batch()
            val sessionRef = firestore.collection("qrSessions").document(sessionId)
            batch.update(
                sessionRef,
                mapOf("status" to "APPROVED", "approvedBy" to uid, "updatedAt" to now)
            )
            val deviceRef = firestore.collection("users").document(uid).collection("linkedDevices").document(sessionId)
            batch.set(
                deviceRef,
                mapOf(
                    "ownerId" to uid,
                    "deviceName" to deviceName.take(80),
                    "deviceType" to "Desktop Web",
                    "browser" to browser.take(60),
                    "approxLocation" to approxLocation.take(80),
                    "status" to "ACTIVE",
                    "lastActiveAt" to now,
                    "createdAt" to now,
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "qrSessions/$sessionId")
            Result.failure(e)
        }
    }

    suspend fun revokeLinkedDevice(deviceId: String): Result<Unit> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        val path = "users/$uid/linkedDevices/$deviceId"
        return try {
            requireDb().document(path).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Notifications ---
    fun observeNotifications(uid: String): Flow<List<NotificationItem>> = flow {
        val path = "users/$uid/notifications"
        requireDb().collection(path)
            .snapshots()
            .map { snap ->
                snap.toObjects(NotificationItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .guardFirestore(OperationType.LIST, path, uid)
            .collect { emit(it) }
    }

    suspend fun markNotificationRead(notifId: String): Result<Unit> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        val path = "users/$uid/notifications/$notifId"
        return try {
            requireDb().document(path).update(mapOf("read" to true)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Reports ---
    suspend fun submitReport(targetType: String, targetId: String, reason: String): Result<Unit> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        val ref = try { requireDb().collection("reports").document() } catch (e: Exception) { return Result.failure(e) }
        return try {
            val now = FieldValue.serverTimestamp()
            ref.set(
                mapOf(
                    "reporterId" to uid,
                    "targetType" to targetType,
                    "targetId" to targetId.take(128),
                    "reason" to reason.trim().take(500),
                    "status" to "OPEN",
                    "createdAt" to now,
                    "updatedAt" to now,
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    // --- Admin Owner Verification & Audit Logs ---
    suspend fun adminSearchUsers(): Result<List<UserProfile>> {
        return try {
            val snap = requireDb().collection("users")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(50)
                .get()
                .await()
            Result.success(snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "users")
            Result.failure(e)
        }
    }

    suspend fun adminSetVerification(
        targetUid: String,
        verified: Boolean,
        reason: String,
    ): Result<Unit> {
        val adminUid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        val firestore = try { requireDb() } catch (e: Exception) { return Result.failure(e) }
        val cleanReason = reason.trim().ifBlank { if (verified) "مراجعة الحساب الرسمي" else "إلغاء التوثيق" }
        return try {
            val now = FieldValue.serverTimestamp()
            val batch = firestore.batch()
            batch.update(
                firestore.collection("users").document(targetUid),
                mapOf(
                    "verified" to verified,
                    "verifiedReason" to cleanReason.take(200),
                    "verifiedBy" to adminUid,
                    "updatedAt" to now,
                )
            )
            val logRef = firestore.collection("adminAuditLogs").document()
            batch.set(
                logRef,
                mapOf(
                    "adminId" to adminUid,
                    "adminEmail" to (auth?.currentUser?.email.orEmpty().take(160)),
                    "action" to (if (verified) "VERIFY_USER" else "REVOKE_VERIFY"),
                    "targetUid" to targetUid,
                    "reason" to cleanReason.take(240),
                    "createdAt" to now,
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$targetUid")
            Result.failure(e)
        }
    }

    suspend fun adminLoadAuditLogs(): Result<List<AdminAuditLog>> {
        return try {
            val snap = requireDb().collection("adminAuditLogs")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(40)
                .get()
                .await()
            Result.success(snap.toObjects(AdminAuditLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "adminAuditLogs")
            Result.failure(e)
        }
    }

    suspend fun adminLoadReports(): Result<List<ModerationReport>> {
        return try {
            val snap = requireDb().collection("reports")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(40)
                .get()
                .await()
            Result.success(snap.toObjects(ModerationReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "reports")
            Result.failure(e)
        }
    }

    suspend fun adminResolveReport(reportId: String, status: String): Result<Unit> {
        val path = "reports/$reportId"
        return try {
            requireDb().document(path).update(
                mapOf("status" to status, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}
