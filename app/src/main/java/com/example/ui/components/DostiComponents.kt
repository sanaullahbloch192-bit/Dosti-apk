package com.example.ui.components

import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Comment
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.Post
import com.example.data.PostBgStyle
import com.example.data.ReactionType
import com.example.ui.DostiCopy
import com.example.ui.theme.BgGradientMidnightEnd
import com.example.ui.theme.BgGradientMidnightStart
import com.example.ui.theme.BgGradientRoseEnd
import com.example.ui.theme.BgGradientRoseStart
import com.example.ui.theme.BgGradientSaffronEnd
import com.example.ui.theme.BgGradientSaffronStart
import com.example.ui.theme.BgGradientTealEnd
import com.example.ui.theme.BgGradientTealStart
import com.example.ui.theme.VerifiedBadgeColor
import com.example.ui.theme.containsUrdu
import com.example.ui.theme.urduAdaptedStyle
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun postBackgroundBrush(style: PostBgStyle): Brush? = when (style) {
    PostBgStyle.NONE -> null
    PostBgStyle.TEAL -> Brush.linearGradient(listOf(BgGradientTealStart, BgGradientTealEnd))
    PostBgStyle.SAFFRON -> Brush.linearGradient(listOf(BgGradientSaffronStart, BgGradientSaffronEnd))
    PostBgStyle.ROSE -> Brush.linearGradient(listOf(BgGradientRoseStart, BgGradientRoseEnd))
    PostBgStyle.MIDNIGHT -> Brush.linearGradient(listOf(BgGradientMidnightStart, BgGradientMidnightEnd))
}

fun formatRelativeTime(ts: Timestamp?, isUrdu: Boolean): String {
    if (ts == null) return if (isUrdu) "ابھی" else "Just now"
    val diffSec = ((System.currentTimeMillis() - ts.toDate().time) / 1000L).coerceAtLeast(0L)
    return when {
        diffSec < 60 -> if (isUrdu) "ابھی" else "Just now"
        diffSec < 3600 -> if (isUrdu) "${diffSec / 60} منٹ قبل" else "${diffSec / 60}m ago"
        diffSec < 86400 -> if (isUrdu) "${diffSec / 3600} گھنٹے قبل" else "${diffSec / 3600}h ago"
        diffSec < 604800 -> if (isUrdu) "${diffSec / 86400} دن قبل" else "${diffSec / 86400}d ago"
        else -> SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(ts.toDate().time))
    }
}

@Composable
fun NastaleeqText(
    text: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onSurface,
    textAlign: TextAlign? = null,
    maxLines: Int = Int.MAX_VALUE,
    forceUrdu: Boolean = false,
) {
    val adapted = remember(text, style, forceUrdu) { urduAdaptedStyle(style, text, forceUrdu) }
    val effectiveAlign = textAlign ?: if (containsUrdu(text)) TextAlign.End else TextAlign.Start
    Text(
        text = text,
        style = adapted,
        color = color,
        textAlign = effectiveAlign,
        maxLines = maxLines,
        modifier = modifier,
    )
}

@Composable
fun AvatarCircle(
    name: String,
    size: Dp = 42.dp,
    imageUrl: String = "",
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
) {
    val initial = name.trim().firstOrNull()?.uppercase() ?: "D"
    if (imageUrl.isNotBlank()) {
        AsyncImage(
            model = imageUrl,
            contentDescription = name,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(containerColor),
        )
    } else {
        Surface(
            shape = CircleShape,
            color = containerColor,
            modifier = Modifier.size(size),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = initial,
                    style = urduAdaptedStyle(MaterialTheme.typography.titleMedium, initial),
                    color = contentColor,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
fun VerifiedBadge(modifier: Modifier = Modifier) {
    Icon(
        imageVector = Icons.Filled.Verified,
        contentDescription = "Verified account",
        tint = VerifiedBadgeColor,
        modifier = modifier.size(16.dp),
    )
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    isUrdu: Boolean = false,
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(56.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp),
                    )
                }
            }
            NastaleeqText(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
                forceUrdu = isUrdu,
            )
            NastaleeqText(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                forceUrdu = isUrdu,
            )
            if (actionLabel != null && onAction != null) {
                Button(onClick = onAction, shape = RoundedCornerShape(14.dp)) {
                    NastaleeqText(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimary,
                        forceUrdu = isUrdu,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PostCard(
    post: Post,
    currentUserId: String,
    isSaved: Boolean,
    copy: DostiCopy,
    onReact: (ReactionType) -> Unit,
    onComment: () -> Unit,
    onShare: () -> Unit,
    onRepost: () -> Unit,
    onToggleSave: () -> Unit,
    onVotePoll: (Int) -> Unit,
    onTogglePin: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onReport: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showMenu by remember { mutableStateOf(false) }
    var showReactionPicker by remember { mutableStateOf(false) }
    val isMine = post.authorId == currentUserId
    val bgStyle = PostBgStyle.fromRaw(post.backgroundStyle)
    val bgBrush = postBackgroundBrush(bgStyle)

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("post_card_${post.id}"),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 4.dp, top = 12.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AvatarCircle(name = post.authorName, size = 42.dp)
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        NastaleeqText(
                            text = post.authorName,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                        )
                        if (post.authorVerified) VerifiedBadge()
                        if (post.pinned) {
                            Icon(
                                Icons.Filled.PushPin,
                                contentDescription = "Pinned",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = formatRelativeTime(post.createdAt, copy.isUrdu),
                            style = urduAdaptedStyle(MaterialTheme.typography.bodySmall, "", copy.isUrdu),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text("·", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = if (post.sponsoredLabel) {
                                if (copy.isUrdu) "اسپانسرڈ" else "Sponsored"
                            } else post.audience.lowercase().replaceFirstChar { it.uppercase() },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (post.sponsoredLabel) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Box {
                    IconButton(
                        onClick = { showMenu = true },
                        modifier = Modifier.testTag("post_menu_${post.id}"),
                    ) {
                        Icon(Icons.Filled.MoreVert, contentDescription = "Post options")
                    }
                    DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                        DropdownMenuItem(
                            text = { Text(if (isSaved) copy.saved else copy.save) },
                            leadingIcon = { Icon(if (isSaved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder, null) },
                            onClick = { showMenu = false; onToggleSave() },
                        )
                        DropdownMenuItem(
                            text = { Text(if (copy.isUrdu) "ری پوسٹ کریں" else "Repost") },
                            leadingIcon = { Icon(Icons.Filled.Repeat, null) },
                            onClick = { showMenu = false; onRepost() },
                        )
                        if (isMine) {
                            DropdownMenuItem(
                                text = { Text(if (post.pinned) "Unpin" else "Pin post") },
                                leadingIcon = { Icon(Icons.Filled.PushPin, null) },
                                onClick = { showMenu = false; onTogglePin() },
                            )
                            DropdownMenuItem(
                                text = { Text(if (copy.isUrdu) "ترمیم کریں" else "Edit post") },
                                leadingIcon = { Icon(Icons.Filled.Edit, null) },
                                onClick = { showMenu = false; onEdit() },
                            )
                            DropdownMenuItem(
                                text = { Text(if (copy.isUrdu) "حذف کریں" else "Delete post") },
                                leadingIcon = { Icon(Icons.Filled.Delete, null) },
                                onClick = { showMenu = false; onDelete() },
                            )
                        } else {
                            DropdownMenuItem(
                                text = { Text(copy.report) },
                                leadingIcon = { Icon(Icons.Filled.Flag, null) },
                                onClick = { showMenu = false; onReport() },
                            )
                        }
                    }
                }
            }

            // Content
            if (post.content.isNotBlank()) {
                if (bgBrush != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(bgBrush)
                            .padding(horizontal = 20.dp, vertical = 30.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        NastaleeqText(
                            text = post.content,
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            textAlign = TextAlign.Center,
                        )
                    }
                } else {
                    NastaleeqText(
                        text = post.content,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                    )
                }
            }

            // Location tag
            if (post.locationLabel.isNotBlank()) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        Icons.Filled.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = post.locationLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Hashtags
            if (post.hashtags.isNotEmpty()) {
                FlowRow(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    post.hashtags.forEach { tag ->
                        Text(
                            text = tag,
                            style = urduAdaptedStyle(MaterialTheme.typography.labelMedium, tag),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }

            // Media attachment (Photo Picker URI or bundled preview key)
            if (post.mediaUri.isNotBlank() || post.mediaPreviewKey.isNotBlank()) {
                val resModel = when (post.mediaPreviewKey) {
                    "hero" -> R.drawable.img_dosti_hero_1798575006790
                    "cover" -> R.drawable.img_profile_cover_1798575006575
                    "reel" -> R.drawable.img_reel_sunset_1798575007520
                    "group" -> R.drawable.img_group_banner_1798575007758
                    else -> null
                }
                val model: Any? = resModel ?: post.mediaUri.takeIf { it.isNotBlank() }?.let { Uri.parse(it) }
                if (model != null) {
                    val previewPainter = if (LocalInspectionMode.current && resModel != null) {
                        painterResource(resModel)
                    } else null
                    AsyncImage(
                        model = model,
                        contentDescription = "Post media",
                        placeholder = previewPainter,
                        error = previewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp)
                            .aspectRatio(16f / 10f),
                    )
                }
            }

            // Poll options
            if (post.pollOptions.isNotEmpty()) {
                val totalVotes = post.pollCounts.values.sum().coerceAtLeast(1L)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    post.pollOptions.forEachIndexed { idx, opt ->
                        val votes = post.pollCounts[idx.toString()] ?: 0L
                        val pct = votes.toFloat() / totalVotes.toFloat()
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onVotePoll(idx) },
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    NastaleeqText(text = opt, style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        text = "$votes",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                LinearProgressIndicator(
                                    progress = { pct },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(4.dp)),
                                )
                            }
                        }
                    }
                }
            }

            // Stats row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "${post.likesCount} ${if (copy.isUrdu) "پسند" else "reactions"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "${post.commentsCount} ${copy.comments} · ${post.sharesCount} ${copy.share}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            // Reaction Picker Tray
            AnimatedVisibility(visible = showReactionPicker) {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    tonalElevation = 3.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        ReactionType.entries.forEach { reaction ->
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        showReactionPicker = false
                                        onReact(reaction)
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(text = reaction.emoji, style = MaterialTheme.typography.titleLarge)
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

            // Action Buttons (48dp touch targets)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                PostActionBtn(
                    icon = if (post.likesCount > 0) Icons.Filled.ThumbUp else Icons.Outlined.ThumbUp,
                    label = if (copy.isUrdu) "پسند" else "React",
                    tint = if (post.likesCount > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    onClick = { showReactionPicker = !showReactionPicker },
                    modifier = Modifier.weight(1f),
                )
                PostActionBtn(
                    icon = Icons.AutoMirrored.Filled.Comment,
                    label = copy.comments,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    onClick = onComment,
                    modifier = Modifier.weight(1f),
                )
                PostActionBtn(
                    icon = Icons.Filled.Share,
                    label = copy.share,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    onClick = onShare,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun PostActionBtn(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .height(48.dp)
            .clickable(onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            style = urduAdaptedStyle(MaterialTheme.typography.labelMedium, label),
            color = tint,
            maxLines = 1,
        )
    }
}

@Composable
fun ReportDialog(
    targetLabel: String,
    isUrdu: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (String) -> Unit,
) {
    var reason by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            NastaleeqText(
                text = if (isUrdu) "مواد کی رپورٹ کریں" else "Report $targetLabel",
                style = MaterialTheme.typography.titleLarge,
                forceUrdu = isUrdu,
            )
        },
        text = {
            OutlinedTextField(
                value = reason,
                onValueChange = { reason = it },
                label = { Text(if (isUrdu) "وجہ بیان کریں" else "Why are you reporting this?") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(reason.ifBlank { "Community guideline concern" }) },
            ) {
                Text(if (isUrdu) "رپورٹ بھیجیں" else "Submit")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isUrdu) "منسوخ" else "Cancel")
            }
        },
    )
}
