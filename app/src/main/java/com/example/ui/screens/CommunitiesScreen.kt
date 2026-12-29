package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.CommunityEvent
import com.example.data.CommunityGroup
import com.example.data.DostiPage
import com.example.ui.DostiCopy
import com.example.ui.DostiViewModel
import com.example.ui.UiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.NastaleeqText
import com.example.ui.components.VerifiedBadge

@Composable
fun CommunitiesScreen(
    viewModel: DostiViewModel,
    copy: DostiCopy,
    groupsState: UiState<List<CommunityGroup>>,
    pagesState: UiState<List<DostiPage>>,
    eventsState: UiState<List<CommunityEvent>>,
) {
    var tab by remember { mutableIntStateOf(0) } // 0=Groups, 1=Pages, 2=Events, 3=Live
    var showCreateDialog by remember { mutableStateOf(false) }

    val groups = (groupsState as? UiState.Success)?.data.orEmpty()
    val pages = (pagesState as? UiState.Success)?.data.orEmpty()
    val events = (eventsState as? UiState.Success)?.data.orEmpty()

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_group_banner_1798575007758)
    } else null

    Scaffold(
        floatingActionButton = {
            if (tab in 0..2) {
                FloatingActionButton(onClick = { showCreateDialog = true }) {
                    Icon(Icons.Filled.Add, contentDescription = "Create")
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    NastaleeqText(copy.navCommunities, MaterialTheme.typography.headlineMedium, forceUrdu = copy.isUrdu)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = tab == 0, onClick = { tab = 0 }, label = { Text(copy.groups) })
                        FilterChip(selected = tab == 1, onClick = { tab = 1 }, label = { Text(copy.pages) })
                        FilterChip(selected = tab == 2, onClick = { tab = 2 }, label = { Text(copy.events) })
                        FilterChip(selected = tab == 3, onClick = { tab = 3 }, label = { Text(copy.live) })
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                when (tab) {
                    0 -> {
                        item {
                            AsyncImage(
                                model = R.drawable.img_group_banner_1798575007758,
                                contentDescription = "Dosti Communities banner",
                                placeholder = previewPainter,
                                error = previewPainter,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(16f / 9f)
                                    .clip(RoundedCornerShape(20.dp)),
                            )
                        }
                        if (groups.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    icon = Icons.Filled.Groups,
                                    title = if (copy.isUrdu) "پہلا گروپ بنائیں" else "Create the first Group",
                                    subtitle = if (copy.isUrdu) "شاعری، ٹیکنالوجی، یا دوستوں کے لیے کمیونٹی شروع کریں۔" else "Start a public or private community for shared interests, discussions, and events.",
                                    actionLabel = if (copy.isUrdu) "گروپ بنائیں" else "Create Group",
                                    onAction = { showCreateDialog = true },
                                    isUrdu = copy.isUrdu,
                                )
                            }
                        } else {
                            items(groups, key = { it.id }) { group ->
                                val isMember = viewModel.currentUserId in group.memberUids
                                Card(
                                    shape = RoundedCornerShape(18.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        NastaleeqText(group.name, MaterialTheme.typography.titleMedium)
                                        Text("${group.privacy} · ${group.membersCount} members", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        if (group.description.isNotBlank()) {
                                            NastaleeqText(group.description, MaterialTheme.typography.bodyMedium)
                                        }
                                        Button(onClick = { viewModel.toggleJoinGroup(group) }) {
                                            Text(if (isMember) "Joined" else "Join Group")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        if (pages.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    icon = Icons.Filled.Storefront,
                                    title = if (copy.isUrdu) "عوامی صفحہ بنائیں" else "Launch a Public Page",
                                    subtitle = if (copy.isUrdu) "تخلیق کاروں، کاروبار اور برانڈز کے لیے صفحات۔" else "Build a creator, community, or business page (ad-SDK free, Creator Program compliant).",
                                    actionLabel = if (copy.isUrdu) "صفحہ بنائیں" else "Create Page",
                                    onAction = { showCreateDialog = true },
                                    isUrdu = copy.isUrdu,
                                )
                            }
                        } else {
                            items(pages, key = { it.id }) { page ->
                                val isFollowing = viewModel.currentUserId in page.followerUids
                                Card(
                                    shape = RoundedCornerShape(18.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            NastaleeqText(page.name, MaterialTheme.typography.titleMedium)
                                            if (page.verified) VerifiedBadge()
                                        }
                                        Text("@${page.username} · ${page.category} · ${page.followersCount} followers", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        if (page.description.isNotBlank()) NastaleeqText(page.description, MaterialTheme.typography.bodyMedium)
                                        OutlinedButton(onClick = { viewModel.toggleFollowPage(page) }) {
                                            Text(if (isFollowing) copy.following else copy.follow)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    2 -> {
                        if (events.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    icon = Icons.Filled.CalendarMonth,
                                    title = if (copy.isUrdu) "کوئی تقریب نہیں" else "No Upcoming Events",
                                    subtitle = if (copy.isUrdu) "اپنی کمیونٹی کے لیے نیا ایونٹ شائع کریں۔" else "Host meetups, mushairas, workshops, or online gatherings.",
                                    actionLabel = if (copy.isUrdu) "ایونٹ بنائیں" else "Create Event",
                                    onAction = { showCreateDialog = true },
                                    isUrdu = copy.isUrdu,
                                )
                            }
                        } else {
                            items(events, key = { it.id }) { event ->
                                val going = viewModel.currentUserId in event.goingUids
                                val interested = viewModel.currentUserId in event.interestedUids
                                Card(
                                    shape = RoundedCornerShape(18.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        NastaleeqText(event.title, MaterialTheme.typography.titleMedium)
                                        Text("${event.dateLabel} · ${event.location.ifBlank { "Online" }}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                                        if (event.description.isNotBlank()) NastaleeqText(event.description, MaterialTheme.typography.bodyMedium)
                                        Text("${event.goingUids.size} Going · ${event.interestedUids.size} Interested", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(onClick = { viewModel.rsvpEvent(event, true) }, modifier = Modifier.weight(1f)) {
                                                Text(if (going) "Going ✓" else "Going")
                                            }
                                            OutlinedButton(onClick = { viewModel.rsvpEvent(event, false) }, modifier = Modifier.weight(1f)) {
                                                Text(if (interested) "Interested ✓" else "Interested")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    3 -> {
                        item {
                            EmptyStateCard(
                                icon = Icons.Filled.LiveTv,
                                title = if (copy.isUrdu) "لائیو اسٹریمنگ سیٹ اپ" else "Managed Live Streaming",
                                subtitle = if (copy.isUrdu) {
                                    "لائیو براڈکاسٹنگ کے لیے LiveKit، Mux یا Agora جیسا مینیجڈ ویڈیو سرور جوڑنا ضروری ہے۔"
                                } else {
                                    "Real-time live video requires a managed WebRTC/HLS infrastructure provider (such as LiveKit, Mux, or Agora) configured with API credentials in your cloud console."
                                },
                                isUrdu = copy.isUrdu,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        when (tab) {
            0 -> CreateGroupDialog(copy, onDismiss = { showCreateDialog = false }) { name, desc, rules ->
                viewModel.createGroup(name, desc, "PUBLIC", rules)
                showCreateDialog = false
            }
            1 -> CreatePageDialog(copy, onDismiss = { showCreateDialog = false }) { name, user, cat, desc ->
                viewModel.createPage(name, user, cat, desc)
                showCreateDialog = false
            }
            2 -> CreateEventDialog(copy, onDismiss = { showCreateDialog = false }) { title, date, loc, desc ->
                viewModel.createEvent(title, date, loc, desc)
                showCreateDialog = false
            }
        }
    }
}

@Composable
private fun CreateGroupDialog(copy: DostiCopy, onDismiss: () -> Unit, onCreate: (String, String, String) -> Unit) {
    var name by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var rules by remember { mutableStateOf("Be kind and respectful.") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Group") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Group Name") }, singleLine = true)
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, minLines = 2)
                OutlinedTextField(value = rules, onValueChange = { rules = it }, label = { Text("Group Rules") })
            }
        },
        confirmButton = {
            Button(onClick = { onCreate(name, desc, rules) }, enabled = name.trim().length >= 2) { Text(copy.publish) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun CreatePageDialog(copy: DostiCopy, onDismiss: () -> Unit, onCreate: (String, String, String, String) -> Unit) {
    var name by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Community") }
    var desc by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Public Page") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Page Name") }, singleLine = true)
                OutlinedTextField(value = username, onValueChange = { username = it }, label = { Text("Handle (e.g. dostiurdu)") }, singleLine = true)
                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category") }, singleLine = true)
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, minLines = 2)
            }
        },
        confirmButton = {
            Button(onClick = { onCreate(name, username.ifBlank { name }, category, desc) }, enabled = name.trim().length >= 2) { Text(copy.publish) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun CreateEventDialog(copy: DostiCopy, onDismiss: () -> Unit, onCreate: (String, String, String, String) -> Unit) {
    var title by remember { mutableStateOf("") }
    var dateLabel by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Event") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Event Title") }, singleLine = true)
                OutlinedTextField(value = dateLabel, onValueChange = { dateLabel = it }, label = { Text("Date & Time") }, singleLine = true)
                OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text("Location (optional)") }, singleLine = true)
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, minLines = 2)
            }
        },
        confirmButton = {
            Button(onClick = { onCreate(title, dateLabel, location, desc) }, enabled = title.trim().length >= 2) { Text(copy.publish) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
