package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DynamicFeed
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Poll
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.Comment
import com.example.data.Post
import com.example.data.PostAudience
import com.example.data.PostBgStyle
import com.example.data.Story
import com.example.data.UserProfile
import com.example.ui.DostiCopy
import com.example.ui.DostiViewModel
import com.example.ui.UiState
import com.example.ui.components.AvatarCircle
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.NastaleeqText
import com.example.ui.components.PostCard
import com.example.ui.components.ReportDialog
import com.example.ui.components.formatRelativeTime
import com.example.ui.components.postBackgroundBrush
import com.example.ui.theme.DostiTealPrimary
import com.example.ui.theme.urduAdaptedStyle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeFeedScreen(
    viewModel: DostiViewModel,
    copy: DostiCopy,
    myProfile: UserProfile?,
    postsState: UiState<List<Post>>,
    storiesState: UiState<List<Story>>,
    savedIds: Set<String>,
    commentsState: UiState<List<Comment>>,
    unreadNotifications: Int,
    onOpenSearch: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenMessenger: () -> Unit,
) {
    val context = LocalContext.current
    var sortTrending by remember { mutableStateOf(false) }
    var showCreatePost by remember { mutableStateOf(false) }
    var showCreateStory by remember { mutableStateOf(false) }
    var activeStory by remember { mutableStateOf<Story?>(null) }
    var commentTargetPost by remember { mutableStateOf<Post?>(null) }
    var editTargetPost by remember { mutableStateOf<Post?>(null) }
    var reportTargetPost by remember { mutableStateOf<Post?>(null) }

    val posts = (postsState as? UiState.Success)?.data.orEmpty()
        .filter { it.postType != "REEL" }
        .let { list ->
            if (sortTrending) list.sortedByDescending { it.likesCount * 2 + it.commentsCount * 3 + it.sharesCount }
            else list
        }
    val stories = (storiesState as? UiState.Success)?.data.orEmpty()

    Column(modifier = Modifier.fillMaxSize()) {
        // Branded Top App Bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = CircleShape,
                    color = DostiTealPrimary,
                    modifier = Modifier.size(36.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = if (copy.isUrdu) "د" else "D",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                NastaleeqText(
                    text = copy.appName,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.primary,
                    forceUrdu = copy.isUrdu,
                )
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onOpenSearch, modifier = Modifier.testTag("top_search_btn")) {
                    Icon(Icons.Filled.Search, contentDescription = "Search Dosti")
                }
                IconButton(onClick = onOpenNotifications, modifier = Modifier.testTag("top_notif_btn")) {
                    BadgedBox(
                        badge = {
                            if (unreadNotifications > 0) {
                                Badge { Text(unreadNotifications.coerceAtMost(99).toString()) }
                            }
                        }
                    ) {
                        Icon(Icons.Filled.Notifications, contentDescription = "Notifications")
                    }
                }
                IconButton(onClick = onOpenMessenger, modifier = Modifier.testTag("top_messenger_btn")) {
                    Icon(Icons.Filled.ChatBubble, contentDescription = "Dosti Messenger", tint = MaterialTheme.colorScheme.primary)
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Create Post Entry Card
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showCreatePost = true }
                        .testTag("create_post_card"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AvatarCircle(name = myProfile?.fullName ?: "D", imageUrl = myProfile?.avatarUrl.orEmpty())
                        Spacer(Modifier.width(12.dp))
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            modifier = Modifier.weight(1f),
                        ) {
                            NastaleeqText(
                                text = copy.whatsOnMind,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                forceUrdu = copy.isUrdu,
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                        IconButton(onClick = { showCreatePost = true }) {
                            Icon(Icons.Filled.Image, contentDescription = "Add photo post", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }

            // Stories Rail
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(vertical = 2.dp),
                ) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .width(104.dp)
                                .height(152.dp)
                                .clickable { showCreateStory = true }
                                .testTag("add_story_card"),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(40.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Filled.Add, contentDescription = copy.addStory, tint = Color.White)
                                    }
                                }
                                Spacer(Modifier.height(10.dp))
                                NastaleeqText(
                                    text = copy.addStory,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    textAlign = TextAlign.Center,
                                    forceUrdu = copy.isUrdu,
                                )
                            }
                        }
                    }

                    items(stories, key = { it.id }) { story ->
                        val brush = postBackgroundBrush(PostBgStyle.fromRaw(story.backgroundStyle))
                            ?: Brush.linearGradient(listOf(DostiTealPrimary, DostiTealPrimary))
                        Box(
                            modifier = Modifier
                                .width(108.dp)
                                .height(152.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(brush)
                                .clickable {
                                    activeStory = story
                                    viewModel.markStoryViewed(story)
                                }
                                .padding(10.dp),
                        ) {
                            AvatarCircle(
                                name = story.authorName,
                                size = 30.dp,
                                containerColor = Color.White.copy(alpha = 0.25f),
                                contentColor = Color.White,
                                // border badge
                            )
                            NastaleeqText(
                                text = story.text,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                maxLines = 4,
                                modifier = Modifier.align(Alignment.CenterStart),
                            )
                            Text(
                                text = story.authorName,
                                style = urduAdaptedStyle(MaterialTheme.typography.labelSmall, story.authorName),
                                color = Color.White.copy(alpha = 0.9f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.align(Alignment.BottomStart),
                            )
                        }
                    }
                }
            }

            // Feed Sort Toggle
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = !sortTrending,
                        onClick = { sortTrending = false },
                        label = { Text(copy.latest, style = urduAdaptedStyle(MaterialTheme.typography.labelMedium, copy.latest, copy.isUrdu)) },
                    )
                    FilterChip(
                        selected = sortTrending,
                        onClick = { sortTrending = true },
                        label = { Text(copy.trending, style = urduAdaptedStyle(MaterialTheme.typography.labelMedium, copy.trending, copy.isUrdu)) },
                        leadingIcon = { Icon(Icons.Filled.AutoAwesome, null, modifier = Modifier.size(16.dp)) },
                    )
                }
            }

            when (postsState) {
                is UiState.Loading -> item {
                    Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                is UiState.Error -> item {
                    EmptyStateCard(
                        icon = Icons.Filled.DynamicFeed,
                        title = "Couldn't load feed",
                        subtitle = postsState.message,
                        isUrdu = copy.isUrdu,
                    )
                }
                is UiState.Success -> {
                    if (posts.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Filled.DynamicFeed,
                                title = copy.emptyFeedTitle,
                                subtitle = copy.emptyFeedSubtitle,
                                actionLabel = copy.createPost,
                                onAction = { showCreatePost = true },
                                isUrdu = copy.isUrdu,
                            )
                        }
                    } else {
                        items(posts, key = { it.id }) { post ->
                            PostCard(
                                post = post,
                                currentUserId = viewModel.currentUserId,
                                isSaved = post.id in savedIds,
                                copy = copy,
                                onReact = { reaction -> viewModel.reactToPost(post, reaction) },
                                onComment = {
                                    commentTargetPost = post
                                    viewModel.openComments(post.id)
                                },
                                onShare = {
                                    viewModel.sharePost(post)
                                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, "${post.authorName} on Dosti:\n${post.content}")
                                    }
                                    context.startActivity(Intent.createChooser(sendIntent, "Share via"))
                                },
                                onRepost = { viewModel.repostPost(post) },
                                onToggleSave = { viewModel.toggleSavePost(post.id, post.id in savedIds) },
                                onVotePoll = { idx -> viewModel.votePoll(post, idx) },
                                onTogglePin = { viewModel.togglePinPost(post) },
                                onEdit = { editTargetPost = post },
                                onDelete = { viewModel.deletePost(post.id) },
                                onReport = { reportTargetPost = post },
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCreatePost) {
        CreatePostSheet(
            copy = copy,
            onDismiss = { showCreatePost = false },
            onPublish = { content, type, audience, bg, uri, location, poll ->
                viewModel.createPost(
                    content = content,
                    postType = type,
                    audience = audience,
                    bgStyle = bg,
                    mediaUri = uri,
                    locationLabel = location,
                    pollOptions = poll,
                )
                showCreatePost = false
            },
        )
    }

    if (showCreateStory) {
        CreateStoryDialog(
            copy = copy,
            onDismiss = { showCreateStory = false },
            onCreate = { text, bg ->
                viewModel.createStory(text, bg)
                showCreateStory = false
            },
        )
    }

    activeStory?.let { story ->
        val brush = postBackgroundBrush(PostBgStyle.fromRaw(story.backgroundStyle))
            ?: Brush.linearGradient(listOf(DostiTealPrimary, DostiTealPrimary))
        AlertDialog(
            onDismissRequest = { activeStory = null },
            containerColor = Color.Transparent,
            text = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(brush)
                        .padding(20.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AvatarCircle(name = story.authorName, size = 34.dp, containerColor = Color.White.copy(alpha = 0.25f), contentColor = Color.White)
                            Text(story.authorName, color = Color.White, style = MaterialTheme.typography.titleSmall)
                        }
                        IconButton(onClick = { activeStory = null }) {
                            Icon(Icons.Filled.Close, contentDescription = "Close story", tint = Color.White)
                        }
                    }
                    NastaleeqText(
                        text = story.text,
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.align(Alignment.Center),
                    )
                    Row(
                        modifier = Modifier.align(Alignment.BottomStart),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Filled.Visibility, contentDescription = null, tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(16.dp))
                        Text("${story.viewersCount} views · 24h", color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.labelSmall)
                    }
                }
            },
            confirmButton = {},
        )
    }

    commentTargetPost?.let { post ->
        CommentsSheet(
            post = post,
            commentsState = commentsState,
            copy = copy,
            onDismiss = {
                commentTargetPost = null
                viewModel.openComments(null)
            },
            onSend = { text -> viewModel.addComment(post, text) },
        )
    }

    editTargetPost?.let { post ->
        var text by remember(post.id) { mutableStateOf(post.content) }
        AlertDialog(
            onDismissRequest = { editTargetPost = null },
            title = { Text(if (copy.isUrdu) "پوسٹ میں ترمیم" else "Edit Post") },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.editPost(post.id, text, post.audience)
                    editTargetPost = null
                }) {
                    Text(copy.saveChanges)
                }
            },
            dismissButton = {
                TextButton(onClick = { editTargetPost = null }) { Text("Cancel") }
            },
        )
    }

    reportTargetPost?.let { post ->
        ReportDialog(
            targetLabel = "post",
            isUrdu = copy.isUrdu,
            onDismiss = { reportTargetPost = null },
            onSubmit = { reason ->
                viewModel.submitReport("POST", post.id, reason)
                reportTargetPost = null
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreatePostSheet(
    copy: DostiCopy,
    onDismiss: () -> Unit,
    onPublish: (content: String, postType: String, audience: String, bgStyle: String, mediaUri: String, location: String, pollOptions: List<String>) -> Unit,
) {
    var content by remember { mutableStateOf("") }
    var audience by remember { mutableStateOf(PostAudience.PUBLIC) }
    var bgStyle by remember { mutableStateOf(PostBgStyle.NONE) }
    var pickedPhotoUri by remember { mutableStateOf("") }
    var locationLabel by remember { mutableStateOf("") }
    var showLocation by remember { mutableStateOf(false) }
    var showPoll by remember { mutableStateOf(false) }
    var pollA by remember { mutableStateOf("") }
    var pollB by remember { mutableStateOf("") }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) pickedPhotoUri = uri.toString()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            NastaleeqText(text = copy.createPost, style = MaterialTheme.typography.titleLarge, forceUrdu = copy.isUrdu)

            // Audience chips
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PostAudience.entries.forEach { aud ->
                    FilterChip(
                        selected = audience == aud,
                        onClick = { audience = aud },
                        label = { Text(if (copy.isUrdu) aud.labelUr else aud.labelEn) },
                    )
                }
            }

            OutlinedTextField(
                value = content,
                onValueChange = { content = it },
                placeholder = { Text(copy.whatsOnMind) },
                textStyle = urduAdaptedStyle(MaterialTheme.typography.bodyLarge, content, copy.isUrdu),
                minLines = 3,
                maxLines = 7,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("post_content_input"),
            )

            // Background style selector
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(PostBgStyle.entries) { style ->
                    val brush = postBackgroundBrush(style)
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        border = if (bgStyle == style) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .size(width = 64.dp, height = 36.dp)
                            .clickable { bgStyle = style },
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .then(if (brush != null) Modifier.background(brush) else Modifier.background(MaterialTheme.colorScheme.surfaceVariant)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = style.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (brush != null) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = pickedPhotoUri.isNotBlank(),
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    label = { Text(if (pickedPhotoUri.isNotBlank()) "Photo Added" else "Photo") },
                    leadingIcon = { Icon(Icons.Filled.Image, null, modifier = Modifier.size(16.dp)) },
                )
                FilterChip(
                    selected = showPoll,
                    onClick = { showPoll = !showPoll },
                    label = { Text("Poll") },
                    leadingIcon = { Icon(Icons.Filled.Poll, null, modifier = Modifier.size(16.dp)) },
                )
                FilterChip(
                    selected = showLocation,
                    onClick = { showLocation = !showLocation },
                    label = { Text("Location") },
                    leadingIcon = { Icon(Icons.Filled.LocationOn, null, modifier = Modifier.size(16.dp)) },
                )
            }

            if (showLocation) {
                OutlinedTextField(
                    value = locationLabel,
                    onValueChange = { locationLabel = it },
                    label = { Text("City or place (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            if (showPoll) {
                OutlinedTextField(
                    value = pollA,
                    onValueChange = { pollA = it },
                    label = { Text("Poll option 1") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = pollB,
                    onValueChange = { pollB = it },
                    label = { Text("Poll option 2") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Button(
                onClick = {
                    val poll = if (showPoll) listOf(pollA, pollB).filter { it.isNotBlank() } else emptyList()
                    val postType = when {
                        poll.isNotEmpty() -> "POLL"
                        pickedPhotoUri.isNotBlank() -> "PHOTO"
                        bgStyle != PostBgStyle.NONE -> "BACKGROUND_TEXT"
                        else -> "TEXT"
                    }
                    onPublish(content, postType, audience.name, bgStyle.key, pickedPhotoUri, locationLabel, poll)
                },
                enabled = content.isNotBlank() || pickedPhotoUri.isNotBlank() || (showPoll && pollA.isNotBlank() && pollB.isNotBlank()),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("publish_post_button"),
            ) {
                Text(copy.publish, style = urduAdaptedStyle(MaterialTheme.typography.titleMedium, copy.publish, copy.isUrdu))
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun CreateStoryDialog(
    copy: DostiCopy,
    onDismiss: () -> Unit,
    onCreate: (String, String) -> Unit,
) {
    var text by remember { mutableStateOf("") }
    var bg by remember { mutableStateOf(PostBgStyle.TEAL) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { NastaleeqText(copy.addStory, MaterialTheme.typography.titleLarge, forceUrdu = copy.isUrdu) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text(if (copy.isUrdu) "24 گھنٹے کی اسٹوری لکھیں" else "Share a 24-hour story") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(PostBgStyle.TEAL, PostBgStyle.SAFFRON, PostBgStyle.ROSE, PostBgStyle.MIDNIGHT).forEach { style ->
                        val brush = postBackgroundBrush(style)!!
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(brush)
                                .clickable { bg = style },
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onCreate(text, bg.key) }, enabled = text.isNotBlank()) {
                Text(copy.publish)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CommentsSheet(
    post: Post,
    commentsState: UiState<List<Comment>>,
    copy: DostiCopy,
    onDismiss: () -> Unit,
    onSend: (String) -> Unit,
) {
    var draft by remember { mutableStateOf("") }
    val comments = (commentsState as? UiState.Success)?.data.orEmpty()

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            NastaleeqText("${copy.comments} (${comments.size})", MaterialTheme.typography.titleLarge, forceUrdu = copy.isUrdu)
            HorizontalDivider()
            if (comments.isEmpty()) {
                Text(
                    text = if (copy.isUrdu) "پہلا تبصرہ لکھیں!" else "No comments yet. Start the conversation!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 16.dp),
                )
            } else {
                LazyColumn(
                    modifier = Modifier.height(220.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(comments, key = { it.id }) { comment ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    NastaleeqText(comment.authorName, MaterialTheme.typography.labelLarge)
                                    Text(formatRelativeTime(comment.createdAt, copy.isUrdu), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                NastaleeqText(comment.text, MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }
            if (!post.commentsDisabled) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        placeholder = { Text(if (copy.isUrdu) "تبصرہ لکھیں..." else "Write a comment...") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        onClick = {
                            if (draft.isNotBlank()) {
                                onSend(draft)
                                draft = ""
                            }
                        },
                        enabled = draft.isNotBlank(),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = copy.send, tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
