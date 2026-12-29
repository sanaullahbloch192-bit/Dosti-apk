package com.example.ui.screens

import android.content.Intent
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.Post
import com.example.data.PostBgStyle
import com.example.data.ReactionType
import com.example.ui.DostiCopy
import com.example.ui.DostiViewModel
import com.example.ui.UiState
import com.example.ui.components.AvatarCircle
import com.example.ui.components.NastaleeqText
import com.example.ui.components.ReportDialog

@Composable
fun ReelsScreen(
    viewModel: DostiViewModel,
    copy: DostiCopy,
    postsState: UiState<List<Post>>,
    savedIds: Set<String>,
) {
    val context = LocalContext.current
    var showCreateReel by remember { mutableStateOf(false) }
    var reportTarget by remember { mutableStateOf<Post?>(null) }

    val reels = (postsState as? UiState.Success)?.data.orEmpty().filter { it.postType == "REEL" }
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_reel_sunset_1798575007520)
    } else null

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        if (reels.isEmpty()) {
            // Atmospheric backdrop encouraging first real Reel post
            AsyncImage(
                model = R.drawable.img_reel_sunset_1798575007520,
                contentDescription = "Dosti Reels backdrop",
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Black.copy(alpha = 0.25f), Color.Black.copy(alpha = 0.8f))
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.secondary,
                ) {
                    Text(
                        text = copy.navReels,
                        color = Color.White,
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    )
                }
                NastaleeqText(
                    text = if (copy.isUrdu) "پہلی دوستی ریل شیئر کریں" else "Share the first Dosti Reel",
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                    forceUrdu = copy.isUrdu,
                )
                NastaleeqText(
                    text = if (copy.isUrdu) {
                        "ورٹیکل ریلز کی میزبانی کے لیے ویڈیو کیپشن شامل کریں یا Firebase Storage منسلک کریں۔"
                    } else {
                        "Create vertical reel cards synced live in Firestore. Connect Firebase Storage / Mux in console for adaptive HD video streaming."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.85f),
                    forceUrdu = copy.isUrdu,
                )
                Button(
                    onClick = { showCreateReel = true },
                    modifier = Modifier.testTag("create_reel_button"),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Spacer(Modifier.size(6.dp))
                    Text(if (copy.isUrdu) "ریل بنائیں" else "Create Reel")
                }
            }
        } else {
            val pagerState = rememberPagerState(pageCount = { reels.size })
            VerticalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { idx ->
                val reel = reels[idx]
                val isSaved = reel.id in savedIds
                Box(modifier = Modifier.fillMaxSize()) {
                    AsyncImage(
                        model = R.drawable.img_reel_sunset_1798575007520,
                        contentDescription = "Reel background",
                        placeholder = previewPainter,
                        error = previewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Black.copy(alpha = 0.25f), Color.Black.copy(alpha = 0.78f))
                                )
                            )
                    )

                    NastaleeqText(
                        text = reel.content,
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(horizontal = 32.dp),
                    )

                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                AvatarCircle(name = reel.authorName, size = 38.dp, containerColor = Color.White.copy(alpha = 0.25f), contentColor = Color.White)
                                NastaleeqText(reel.authorName, MaterialTheme.typography.titleMedium, color = Color.White)
                            }
                            if (reel.hashtags.isNotEmpty()) {
                                Text(reel.hashtags.joinToString(" "), color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.bodySmall)
                            }
                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            IconButton(onClick = { viewModel.reactToPost(reel, ReactionType.LOVE) }) {
                                Icon(Icons.Filled.Favorite, contentDescription = "Love reel", tint = Color(0xFFFB7185))
                            }
                            Text(reel.likesCount.toString(), color = Color.White, style = MaterialTheme.typography.labelSmall)
                            IconButton(onClick = { viewModel.toggleSavePost(reel.id, isSaved) }) {
                                Icon(
                                    if (isSaved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                    contentDescription = "Save reel",
                                    tint = Color.White,
                                )
                            }
                            IconButton(onClick = {
                                viewModel.sharePost(reel)
                                context.startActivity(
                                    Intent.createChooser(
                                        Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, "${reel.authorName}: ${reel.content}")
                                        },
                                        "Share Reel",
                                    )
                                )
                            }) {
                                Icon(Icons.Filled.Share, contentDescription = "Share reel", tint = Color.White)
                            }
                            IconButton(onClick = { reportTarget = reel }) {
                                Icon(Icons.Filled.Flag, contentDescription = "Report reel", tint = Color.White.copy(alpha = 0.8f))
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showCreateReel = true },
            shape = CircleShape,
            containerColor = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(16.dp),
        ) {
            Icon(Icons.Filled.Add, contentDescription = "Create reel", tint = Color.White)
        }
    }

    if (showCreateReel) {
        var caption by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateReel = false },
            title = { NastaleeqText(if (copy.isUrdu) "نئی ریل" else "New Dosti Reel", MaterialTheme.typography.titleLarge, forceUrdu = copy.isUrdu) },
            text = {
                OutlinedTextField(
                    value = caption,
                    onValueChange = { caption = it },
                    label = { Text(if (copy.isUrdu) "کیپشن اور ہیش ٹیگ لکھیں" else "Caption & #hashtags") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.createPost(
                            content = caption,
                            postType = "REEL",
                            audience = "PUBLIC",
                            bgStyle = PostBgStyle.MIDNIGHT.key,
                            mediaPreviewKey = "reel",
                        )
                        showCreateReel = false
                    },
                    enabled = caption.isNotBlank(),
                ) {
                    Text(copy.publish)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateReel = false }) { Text("Cancel") }
            },
        )
    }

    reportTarget?.let { target ->
        ReportDialog(
            targetLabel = "reel",
            isUrdu = copy.isUrdu,
            onDismiss = { reportTarget = null },
            onSubmit = { reason ->
                viewModel.submitReport("POST", target.id, reason)
                reportTarget = null
            },
        )
    }
}
