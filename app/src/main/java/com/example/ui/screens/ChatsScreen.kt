package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.Conversation
import com.example.data.UserProfile
import com.example.ui.components.GlassCard
import com.example.ui.components.VnVerifiedBadge
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalVnColors

@Composable
fun ChatsListScreen(
    conversations: List<Conversation>,
    suggestedUsers: List<UserProfile>,
    followingIds: Set<String>,
    activeConversationId: String?,
    isAr: Boolean,
    onOpenConversation: (String) -> Unit,
    onCreateConversation: (title: String, peerUid: String, isGroup: Boolean) -> Unit,
    onToggleFriend: (UserProfile) -> Unit,
    onStartDirectChat: (UserProfile) -> Unit,
) {
    val vn = LocalVnColors.current
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("ALL") }
    var showNewChat by remember { mutableStateOf(false) }

    val filtered = remember(conversations, query, filter) {
        conversations.filter { c ->
            val matchQuery = query.isBlank() ||
                c.title.contains(query, ignoreCase = true) ||
                c.lastMessage.contains(query, ignoreCase = true) ||
                c.peerUsername.contains(query, ignoreCase = true)
            val matchFilter = when (filter) {
                "GROUPS" -> c.groupChat
                "UNREAD" -> c.unreadCount > 0
                "ARCHIVED" -> c.archived
                else -> !c.archived
            }
            matchQuery && matchFilter
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showNewChat = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("new_chat_fab"),
            ) {
                Icon(Icons.Rounded.AddComment, contentDescription = if (isAr) "محادثة جديدة" else "New Chat")
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
        ) {
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(if (isAr) "ابحث باسم أو @username أو رمز VN" else "Search name, @username, or VN code") },
                leadingIcon = { Icon(Icons.Rounded.Search, null) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().testTag("chats_search_input"),
            )
            Spacer(Modifier.height(10.dp))

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val filters = if (isAr) listOf(
                    "ALL" to "الكل",
                    "GROUPS" to "المجموعات",
                    "UNREAD" to "غير مقروء",
                    "ARCHIVED" to "الأرشيف",
                ) else listOf(
                    "ALL" to "All",
                    "GROUPS" to "Groups",
                    "UNREAD" to "Unread",
                    "ARCHIVED" to "Archived",
                )
                items(filters) { (key, label) ->
                    FilterChip(
                        selected = filter == key,
                        onClick = { filter = key },
                        label = { Text(label) },
                    )
                }
            }
            Spacer(Modifier.height(10.dp))

            // Real Friend Suggestions powered by Firestore /users
            val filteredSuggestions = remember(suggestedUsers, query, followingIds) {
                suggestedUsers
                    .filter { u ->
                        query.isBlank() ||
                            u.displayName.contains(query, ignoreCase = true) ||
                            u.username.contains(query, ignoreCase = true) ||
                            u.userCode.contains(query, ignoreCase = true)
                    }
                    .sortedBy { if (it.ownerId in followingIds) 1 else 0 }
            }

            if (filteredSuggestions.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (isAr) "اقتراحات إضافة الأصدقاء" else "Suggested People",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "${filteredSuggestions.size}",
                        style = MaterialTheme.typography.labelSmall,
                        color = vn.accentPrimary,
                        fontFamily = JetBrainsMonoFontFamily,
                    )
                }
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 12.dp),
                ) {
                    items(filteredSuggestions, key = { it.ownerId }) { person ->
                        val isAdded = person.ownerId in followingIds
                        GlassCard(
                            modifier = Modifier
                                .width(164.dp)
                                .testTag("suggested_user_card_${person.ownerId}"),
                            cornerRadius = 18.dp,
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(CircleShape)
                                        .background(vn.accentPrimary.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = person.displayName.take(1).uppercase().ifBlank { "V" },
                                        style = MaterialTheme.typography.titleMedium,
                                        color = vn.accentPrimary,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                ) {
                                    Text(
                                        text = person.displayName,
                                        style = MaterialTheme.typography.labelLarge,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (person.verified) {
                                        Spacer(Modifier.width(4.dp))
                                        VnVerifiedBadge(size = 13.dp)
                                    }
                                }
                                Text(
                                    text = "@${person.username}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = person.userCode,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    color = vn.accentPrimary,
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Button(
                                        onClick = { onToggleFriend(person) },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("add_friend_btn_${person.ownerId}"),
                                        shape = RoundedCornerShape(10.dp),
                                    ) {
                                        Icon(
                                            if (isAdded) Icons.Rounded.Check else Icons.Rounded.PersonAdd,
                                            contentDescription = null,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = if (isAdded) (if (isAr) "صديق" else "Added")
                                            else (if (isAr) "إضافة" else "Add"),
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                        )
                                    }
                                    TextButton(
                                        onClick = { onStartDirectChat(person) },
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("msg_friend_btn_${person.ownerId}"),
                                    ) {
                                        Icon(
                                            Icons.Rounded.ChatBubbleOutline,
                                            contentDescription = if (isAr) "مراسلة" else "Message",
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(6.dp))

            if (filtered.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize().padding(28.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                Icons.Rounded.ChatBubbleOutline,
                                contentDescription = null,
                                tint = vn.accentPrimary,
                                modifier = Modifier.size(44.dp),
                            )
                            Text(
                                text = if (isAr) "لا توجد محادثات بعد" else "No conversations yet",
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = if (isAr) "اضغط + لبدء محادثة جديدة أو مفكرة صوتية مع تفريغ ذكي."
                                else "Tap + to start a conversation or voice note with AI transcription.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Button(onClick = { showNewChat = true }, modifier = Modifier.testTag("empty_new_chat_button")) {
                                Text(if (isAr) "بدء محادثة" else "Start Chat")
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 96.dp),
                ) {
                    items(filtered, key = { it.id }) { conv ->
                        val selected = conv.id == activeConversationId
                        GlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenConversation(conv.id) }
                                .testTag("conversation_card_${conv.id}"),
                            cornerRadius = 18.dp,
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        if (selected) vn.accentPrimary.copy(alpha = 0.08f)
                                        else MaterialTheme.colorScheme.surface.copy(alpha = 0f)
                                    )
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(50.dp)
                                        .clip(CircleShape)
                                        .background(vn.accentPrimary.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (conv.groupChat) {
                                        Icon(Icons.Rounded.Group, null, tint = vn.accentPrimary)
                                    } else {
                                        Text(
                                            text = conv.title.take(1).uppercase().ifBlank { "V" },
                                            style = MaterialTheme.typography.titleLarge,
                                            color = vn.accentPrimary,
                                        )
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = conv.title.ifBlank { "VERA Chat" },
                                            style = MaterialTheme.typography.titleMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        if (conv.peerVerified) {
                                            Spacer(Modifier.width(5.dp))
                                            VnVerifiedBadge(size = 15.dp)
                                        }
                                    }
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = conv.lastMessage,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                if (conv.unreadCount > 0) {
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = conv.unreadCount.toString(),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNewChat) {
        var title by remember { mutableStateOf("") }
        var peerUid by remember { mutableStateOf("") }
        var isGroup by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showNewChat = false },
            title = { Text(if (isAr) "محادثة جديدة" else "New Conversation") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text(if (isAr) "عنوان المحادثة أو الاسم" else "Title or Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("new_chat_title_input"),
                    )
                    OutlinedTextField(
                        value = peerUid,
                        onValueChange = { peerUid = it },
                        label = { Text(if (isAr) "UID الطرف الآخر (اختياري)" else "Peer UID (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(if (isAr) "مجموعة" else "Group Chat")
                        Switch(checked = isGroup, onCheckedChange = { isGroup = it })
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateConversation(title, peerUid, isGroup)
                        showNewChat = false
                    },
                    modifier = Modifier.testTag("confirm_new_chat"),
                ) { Text(if (isAr) "إنشاء" else "Create") }
            },
            dismissButton = {
                TextButton(onClick = { showNewChat = false }) { Text(if (isAr) "إلغاء" else "Cancel") }
            },
        )
    }
}
