package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.PostItem
import com.example.data.QrCodec
import com.example.data.StoryItem
import com.example.ui.components.GlassCard
import com.example.ui.components.VnLogoMark
import com.example.ui.components.VnVerifiedBadge
import com.example.ui.theme.LocalVnColors

@Composable
fun VeraFeedScreen(
    posts: List<PostItem>,
    stories: List<StoryItem>,
    isAr: Boolean,
    onPublishPost: (caption: String, mediaType: String, visibility: String, hashtags: String) -> Unit,
    onPublishStory: (caption: String, visibility: String) -> Unit,
    onLikePost: (String) -> Unit,
    onReportPost: (String, String) -> Unit,
) {
    val context = LocalContext.current
    val vn = LocalVnColors.current
    var showComposer by remember { mutableStateOf(false) }
    var showStoryDialog by remember { mutableStateOf(false) }
    var activeStory by remember { mutableStateOf<StoryItem?>(null) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showComposer = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("feed_compose_fab"),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = if (isAr) "نشر في VERA FEED" else "New Post")
            }
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Stories Rail
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    item {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.clickable { showStoryDialog = true }.testTag("add_story_chip"),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(62.dp)
                                    .clip(CircleShape)
                                    .background(vn.accentPrimary.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "إضافة قصة", tint = vn.accentPrimary)
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(if (isAr) "قصتي" else "Story", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    items(stories, key = { it.id }) { story ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.clickable { activeStory = story },
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(62.dp)
                                    .clip(CircleShape)
                                    .background(vn.accentPrimary.copy(alpha = 0.25f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(story.authorName.take(1).uppercase(), style = MaterialTheme.typography.titleLarge)
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(story.authorName.take(10), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

            if (posts.isEmpty()) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            VnLogoMark(size = 48.dp)
                            Text(
                                if (isAr) "مرحباً بك في VERA FEED" else "Welcome to VERA FEED",
                                style = MaterialTheme.typography.titleLarge,
                            )
                            Text(
                                if (isAr) "انشر صوراً أو مقاطع فيديو أو منشورات مع هاشتاجات وبطاقات مشاركة ذكية."
                                else "Share posts, videos, hashtags, and smart link cards.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Button(onClick = { showComposer = true }) {
                                Text(if (isAr) "أنشئ أول منشور" else "Create First Post")
                            }
                        }
                    }
                }
            } else {
                items(posts, key = { it.id }) { post ->
                    GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier.size(42.dp).clip(CircleShape)
                                            .background(vn.accentPrimary.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(post.authorName.take(1).uppercase(), color = vn.accentPrimary)
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Column {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(post.authorName, style = MaterialTheme.typography.titleMedium)
                                            if (post.authorVerified) {
                                                Spacer(Modifier.width(4.dp))
                                                VnVerifiedBadge(size = 15.dp)
                                            }
                                        }
                                        Text(
                                            "@${post.authorUsername}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                IconButton(onClick = { onReportPost(post.id, "محتوى بحاجة لمراجعة") }) {
                                    Icon(Icons.Rounded.Flag, contentDescription = "إبلاغ", modifier = Modifier.size(18.dp))
                                }
                            }

                            if (post.mediaType != "TEXT") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(150.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(vn.voidBg),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Icon(
                                            if (post.mediaType == "VIDEO") Icons.Rounded.Movie else Icons.Rounded.Image,
                                            contentDescription = null,
                                            tint = vn.accentPrimary,
                                            modifier = Modifier.size(30.dp),
                                        )
                                        Text(
                                            if (post.mediaType == "VIDEO") "مقطع فيديو VERA FEED" else "صورة مرفقة",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = vn.silverAccent,
                                        )
                                    }
                                }
                            }

                            Text(post.caption, style = MaterialTheme.typography.bodyLarge)

                            if (post.hashtags.isNotEmpty()) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    post.hashtags.take(4).forEach { tag ->
                                        Text("#$tag", style = MaterialTheme.typography.labelSmall, color = vn.accentPrimary)
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = { onLikePost(post.id) }) {
                                        Icon(
                                            if (post.likedByMe) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                            contentDescription = "إعجاب",
                                            tint = if (post.likedByMe) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Text(post.likesCount.toString(), style = MaterialTheme.typography.labelSmall)
                                    Spacer(Modifier.width(10.dp))
                                    Icon(Icons.Rounded.ChatBubbleOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(post.commentsCount.toString(), style = MaterialTheme.typography.labelSmall)
                                }
                                IconButton(
                                    onClick = {
                                        val shareUrl = "https://veranegm.app/post/${post.id}"
                                        QrCodec.shareProfileText(
                                            context,
                                            "${post.caption}\n$shareUrl",
                                            "مشاركة رابط VERA NEGM",
                                        )
                                    }
                                ) {
                                    Icon(Icons.Rounded.Share, contentDescription = "مشاركة بطاقة ذكية", tint = vn.accentPrimary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showComposer) {
        var caption by remember { mutableStateOf("") }
        var hashtags by remember { mutableStateOf("") }
        var mediaType by remember { mutableStateOf("TEXT") }
        var visibility by remember { mutableStateOf("PUBLIC") }
        val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) mediaType = "IMAGE"
        }

        AlertDialog(
            onDismissRequest = { showComposer = false },
            title = { Text(if (isAr) "منشور جديد في VERA FEED" else "New VERA FEED Post") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = caption,
                        onValueChange = { caption = it },
                        label = { Text(if (isAr) "اكتب منشورك أو وصف الفيديو" else "Caption") },
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth().testTag("post_caption_input"),
                    )
                    OutlinedTextField(
                        value = hashtags,
                        onValueChange = { hashtags = it },
                        label = { Text(if (isAr) "الهاشتاجات (مفصولة بمسافة)" else "Hashtags") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = mediaType == "TEXT",
                            onClick = { mediaType = "TEXT" },
                            label = { Text("نص") },
                        )
                        FilterChip(
                            selected = mediaType == "IMAGE",
                            onClick = {
                                picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                mediaType = "IMAGE"
                            },
                            label = { Text("صورة") },
                        )
                        FilterChip(
                            selected = mediaType == "VIDEO",
                            onClick = { mediaType = "VIDEO" },
                            label = { Text("فيديو") },
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = visibility == "PUBLIC", onClick = { visibility = "PUBLIC" }, label = { Text("عام") })
                        FilterChip(selected = visibility == "FOLLOWERS", onClick = { visibility = "FOLLOWERS" }, label = { Text("متابعون") })
                        FilterChip(selected = visibility == "PRIVATE", onClick = { visibility = "PRIVATE" }, label = { Text("خاص") })
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = caption.isNotBlank(),
                    onClick = {
                        onPublishPost(caption, mediaType, visibility, hashtags)
                        showComposer = false
                    },
                    modifier = Modifier.testTag("publish_post_button"),
                ) { Text(if (isAr) "نشر" else "Publish") }
            },
            dismissButton = { TextButton(onClick = { showComposer = false }) { Text("إلغاء") } },
        )
    }

    if (showStoryDialog) {
        var text by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showStoryDialog = false },
            title = { Text(if (isAr) "قصة جديدة (24 ساعة)" else "New Story (24h)") },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it.take(280) },
                    label = { Text(if (isAr) "ماذا تشارك الآن؟" else "What's happening?") },
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(
                    enabled = text.isNotBlank(),
                    onClick = {
                        onPublishStory(text, "PUBLIC")
                        showStoryDialog = false
                    },
                ) { Text(if (isAr) "نشر القصة" else "Share") }
            },
            dismissButton = { TextButton(onClick = { showStoryDialog = false }) { Text("إلغاء") } },
        )
    }

    activeStory?.let { s ->
        AlertDialog(
            onDismissRequest = { activeStory = null },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(s.authorName)
                    if (s.authorVerified) VnVerifiedBadge(size = 16.dp)
                }
            },
            text = { Text(s.caption) },
            confirmButton = { TextButton(onClick = { activeStory = null }) { Text("إغلاق") } },
        )
    }
}
