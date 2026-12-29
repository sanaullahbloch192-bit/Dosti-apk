package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AppNotification
import com.example.data.AppPrefsState
import com.example.data.CommunityGroup
import com.example.data.DostiPage
import com.example.data.Post
import com.example.data.SafetyReport
import com.example.data.UserPrivateSettings
import com.example.data.UserProfile
import com.example.ui.DostiCopy
import com.example.ui.DostiViewModel
import com.example.ui.UiState
import com.example.ui.components.AvatarCircle
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.NastaleeqText
import com.example.ui.components.VerifiedBadge
import com.example.ui.components.formatRelativeTime
import com.example.ui.theme.DostiAccent
import com.example.ui.theme.DostiThemeMode

@Composable
fun ProfileAndMenuScreen(
    viewModel: DostiViewModel,
    copy: DostiCopy,
    prefs: AppPrefsState,
    profile: UserProfile?,
    privateSettings: UserPrivateSettings?,
    myPosts: List<Post>,
    savedIds: Set<String>,
    allPosts: List<Post>,
    allProfiles: List<UserProfile>,
    groups: List<CommunityGroup>,
    pages: List<DostiPage>,
    adminReports: List<SafetyReport>,
    onOpenNotifications: () -> Unit,
    onOpenSearch: () -> Unit,
    onSignOut: () -> Unit,
) {
    var showEditProfile by remember { mutableStateOf(false) }
    var showPrivacyCenter by remember { mutableStateOf(false) }
    var showAdminDashboard by remember { mutableStateOf(false) }
    var showPinDialog by remember { mutableStateOf(false) }
    var showSavedOnly by remember { mutableStateOf(false) }

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_profile_cover_1798575006575)
    } else null

    val savedPosts = allPosts.filter { it.id in savedIds }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Profile Header Card
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    AsyncImage(
                        model = R.drawable.img_profile_cover_1798575006575,
                        contentDescription = "Profile cover",
                        placeholder = previewPainter,
                        error = previewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 7f)
                            .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)),
                    )
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            AvatarCircle(
                                name = profile?.fullName ?: "D",
                                size = 56.dp,
                                imageUrl = profile?.avatarUrl.orEmpty(),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    NastaleeqText(profile?.fullName ?: "Dosti Member", MaterialTheme.typography.titleLarge)
                                    if (profile?.verified == true) VerifiedBadge()
                                }
                                Text("@${profile?.username ?: "member"}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { showEditProfile = true }) {
                                Icon(Icons.Filled.Edit, contentDescription = "Edit profile")
                            }
                        }
                        if (!profile?.bio.isNullOrBlank()) {
                            NastaleeqText(profile!!.bio, MaterialTheme.typography.bodyMedium)
                        }
                        if (!profile?.location.isNullOrBlank() || !profile?.workplace.isNullOrBlank()) {
                            Text(
                                text = listOfNotNull(
                                    profile?.location?.takeIf { it.isNotBlank() },
                                    profile?.workplace?.takeIf { it.isNotBlank() },
                                ).joinToString(" · "),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.padding(top = 6.dp)) {
                            StatChip("Posts", myPosts.size.toString())
                            StatChip("Saved", savedPosts.size.toString())
                            StatChip("Groups", groups.size.toString())
                        }
                    }
                }
            }
        }

        // Language & Appearance Card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Language, null, tint = MaterialTheme.colorScheme.primary)
                        NastaleeqText(copy.languageLabel, MaterialTheme.typography.titleMedium, forceUrdu = copy.isUrdu)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !copy.isUrdu,
                            onClick = { viewModel.setLanguage("en") },
                            label = { Text("English") },
                        )
                        FilterChip(
                            selected = copy.isUrdu,
                            onClick = { viewModel.setLanguage("ur") },
                            label = { NastaleeqText("اردو (نستعلیق)", MaterialTheme.typography.labelLarge, forceUrdu = true) },
                        )
                    }
                    HorizontalDivider()
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Palette, null, tint = MaterialTheme.colorScheme.primary)
                        NastaleeqText(copy.appearance, MaterialTheme.typography.titleMedium, forceUrdu = copy.isUrdu)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DostiThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = prefs.themeMode == mode,
                                onClick = { viewModel.setThemeMode(mode) },
                                label = { Text(mode.key.replaceFirstChar { it.uppercase() }) },
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DostiAccent.entries.forEach { accent ->
                            FilterChip(
                                selected = prefs.accent == accent,
                                onClick = { viewModel.setAccent(accent) },
                                label = { Text(accent.label) },
                            )
                        }
                    }
                }
            }
        }

        // Quick Actions Menu
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(8.dp)) {
                    MenuRow(Icons.Filled.Search, if (copy.isUrdu) "عالمی تلاش" else "Global Search", onOpenSearch)
                    MenuRow(Icons.Filled.Notifications, copy.notifications, onOpenNotifications)
                    MenuRow(Icons.Filled.Bookmark, "${copy.saved} (${savedPosts.size})") { showSavedOnly = !showSavedOnly }
                    MenuRow(Icons.Filled.Security, copy.privacyCenter) { showPrivacyCenter = true }
                    MenuRow(Icons.Filled.Lock, if (prefs.chatLockPinHash.isBlank()) "Set Messenger Chat Lock PIN" else "Update / Remove Chat Lock PIN") { showPinDialog = true }
                    if (viewModel.isOwnerAdmin) {
                        MenuRow(Icons.Filled.AdminPanelSettings, copy.ownerDashboard) { showAdminDashboard = true }
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    MenuRow(Icons.AutoMirrored.Filled.Logout, copy.signOut, onSignOut)
                }
            }
        }

        if (showSavedOnly) {
            item {
                NastaleeqText("${copy.saved} (${savedPosts.size})", MaterialTheme.typography.titleMedium, forceUrdu = copy.isUrdu)
            }
            if (savedPosts.isEmpty()) {
                item {
                    EmptyStateCard(Icons.Filled.Bookmark, "No saved posts yet", "Tap the menu on any post to bookmark it here.", isUrdu = copy.isUrdu)
                }
            } else {
                items(savedPosts, key = { it.id }) { post ->
                    Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            NastaleeqText(post.authorName, MaterialTheme.typography.titleSmall)
                            NastaleeqText(post.content, MaterialTheme.typography.bodyMedium, maxLines = 4)
                        }
                    }
                }
            }
        }
    }

    if (showEditProfile) {
        var name by remember { mutableStateOf(profile?.fullName.orEmpty()) }
        var username by remember { mutableStateOf(profile?.username.orEmpty()) }
        var bio by remember { mutableStateOf(profile?.bio.orEmpty()) }
        var location by remember { mutableStateOf(profile?.location.orEmpty()) }
        var workplace by remember { mutableStateOf(profile?.workplace.orEmpty()) }
        var education by remember { mutableStateOf(profile?.education.orEmpty()) }
        var website by remember { mutableStateOf(profile?.website.orEmpty()) }

        AlertDialog(
            onDismissRequest = { showEditProfile = false },
            title = { Text("Edit Profile") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full Name") }, singleLine = true)
                    OutlinedTextField(value = username, onValueChange = { username = it }, label = { Text("Username") }, singleLine = true)
                    OutlinedTextField(value = bio, onValueChange = { bio = it }, label = { Text("Bio (Urdu or English)") }, minLines = 2)
                    OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text("Location") }, singleLine = true)
                    OutlinedTextField(value = workplace, onValueChange = { workplace = it }, label = { Text("Workplace") }, singleLine = true)
                    OutlinedTextField(value = education, onValueChange = { education = it }, label = { Text("Education") }, singleLine = true)
                    OutlinedTextField(value = website, onValueChange = { website = it }, label = { Text("Website") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.updateProfile(
                        name, username, bio, location, workplace, education, website,
                        prefs.language, profile?.postVisibility ?: "PUBLIC"
                    )
                    showEditProfile = false
                }) { Text(copy.saveChanges) }
            },
            dismissButton = { TextButton(onClick = { showEditProfile = false }) { Text("Cancel") } },
        )
    }

    if (showPrivacyCenter) {
        var phone by remember { mutableStateOf(privateSettings?.phone.orEmpty()) }
        var twoFa by remember { mutableStateOf(privateSettings?.twoFactorEnabled ?: false) }
        var hideOnline by remember { mutableStateOf(privateSettings?.hideOnlineStatus ?: false) }
        var disableReceipts by remember { mutableStateOf(privateSettings?.disableReadReceipts ?: false) }
        AlertDialog(
            onDismissRequest = { showPrivacyCenter = false },
            title = { NastaleeqText(copy.privacyCenter, MaterialTheme.typography.titleLarge, forceUrdu = copy.isUrdu) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Private Phone (Owner Only)") }, singleLine = true)
                    ToggleLine("Two-Factor Preference", twoFa) { twoFa = it }
                    ToggleLine("Hide Online Status", hideOnline) { hideOnline = it }
                    ToggleLine("Disable Read Receipts", disableReceipts) { disableReceipts = it }
                    Text("All private settings live under /users/{uid}/private/ and are strictly owner-only.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.updatePrivacySettings(
                        phone, twoFa, hideOnline, disableReceipts,
                        privateSettings?.whoCanMessage ?: "EVERYONE",
                        privateSettings?.whoCanSendRequests ?: "EVERYONE",
                        privateSettings?.blockedUids.orEmpty(),
                    )
                    showPrivacyCenter = false
                }) { Text(copy.saveChanges) }
            },
            dismissButton = { TextButton(onClick = { showPrivacyCenter = false }) { Text("Close") } },
        )
    }

    if (showPinDialog) {
        var pin by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            title = { Text("Messenger Chat Lock PIN") },
            text = {
                OutlinedTextField(
                    value = pin,
                    onValueChange = { pin = it },
                    label = { Text("New PIN (leave blank to disable)") },
                    singleLine = true,
                )
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.saveChatLockPin(pin)
                    showPinDialog = false
                }) { Text("Save PIN") }
            },
            dismissButton = { TextButton(onClick = { showPinDialog = false }) { Text("Cancel") } },
        )
    }

    if (showAdminDashboard) {
        AlertDialog(
            onDismissRequest = { showAdminDashboard = false },
            title = { Text("Dosti Owner Dashboard") },
            text = {
                LazyColumn(modifier = Modifier.height(320.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        Text("Public Members: ${allProfiles.size}")
                        Text("Public Posts & Reels: ${allPosts.size}")
                        Text("Public Groups: ${groups.size} · Pages: ${pages.size}")
                        Text("Open Safety Reports: ${adminReports.count { it.status == "OPEN" }}")
                        Text("E2EE Privacy: Zero admin backdoor to private messages.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                    }
                    items(adminReports, key = { it.id }) { report ->
                        Card(shape = RoundedCornerShape(12.dp)) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("${report.targetType} · ${report.status}", style = MaterialTheme.typography.labelLarge)
                                Text(report.reason, style = MaterialTheme.typography.bodySmall)
                                if (report.status == "OPEN") {
                                    OutlinedButton(onClick = { viewModel.resolveReport(report.id, "RESOLVED") }) {
                                        Text("Mark Resolved")
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showAdminDashboard = false }) { Text("Close") } },
        )
    }
}

@Composable
private fun StatChip(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun MenuRow(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().height(48.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            NastaleeqText(label, MaterialTheme.typography.bodyLarge)
        }
    }
}

@Composable
private fun ToggleLine(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
fun NotificationsScreen(
    notificationsState: UiState<List<AppNotification>>,
    copy: DostiCopy,
    onMarkRead: (String) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val items = (notificationsState as? UiState.Success)?.data.orEmpty()
    Column(modifier = Modifier.fillMaxSize()) {
        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
            Row(modifier = Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
                NastaleeqText(copy.notifications, MaterialTheme.typography.titleLarge, forceUrdu = copy.isUrdu)
            }
        }
        LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (items.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Filled.Notifications,
                        title = if (copy.isUrdu) "کوئی نئی اطلاع نہیں" else "All caught up",
                        subtitle = if (copy.isUrdu) "نئے دوستوں اور تبصروں کی اطلاعات یہاں آئیں گی۔" else "Friend requests, reactions, comments, and follows will appear here.",
                        isUrdu = copy.isUrdu,
                    )
                }
            } else {
                items(items, key = { it.id }) { notif ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (notif.readFlag) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { if (!notif.readFlag) onMarkRead(notif.id) },
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            NastaleeqText(notif.text, MaterialTheme.typography.bodyMedium)
                            Text(formatRelativeTime(notif.createdAt, copy.isUrdu), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SearchScreen(
    copy: DostiCopy,
    profiles: List<UserProfile>,
    posts: List<Post>,
    groups: List<CommunityGroup>,
    pages: List<DostiPage>,
    onBack: () -> Unit,
    onOpenChatWith: (UserProfile) -> Unit,
) {
    BackHandler(onBack = onBack)
    var query by remember { mutableStateOf("") }
    val q = query.trim().lowercase()
    val matchedProfiles = if (q.isEmpty()) profiles.take(5) else profiles.filter { it.fullName.lowercase().contains(q) || it.username.lowercase().contains(q) }
    val matchedPosts = if (q.isEmpty()) emptyList() else posts.filter { it.content.lowercase().contains(q) || it.hashtags.any { t -> t.lowercase().contains(q) } }
    val matchedGroups = if (q.isEmpty()) groups.take(3) else groups.filter { it.name.lowercase().contains(q) }
    val matchedPages = if (q.isEmpty()) pages.take(3) else pages.filter { it.name.lowercase().contains(q) }

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
            Row(modifier = Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(copy.searchHint) },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.weight(1f).testTag("global_search_input"),
                )
            }
        }
        LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (matchedProfiles.isNotEmpty()) {
                item { Text("People", style = MaterialTheme.typography.titleMedium) }
                items(matchedProfiles, key = { it.userId }) { p ->
                    Card(onClick = { onOpenChatWith(p) }, modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            AvatarCircle(p.fullName, size = 38.dp)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                NastaleeqText(p.fullName, MaterialTheme.typography.titleSmall)
                                Text("@${p.username}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
            if (matchedPosts.isNotEmpty()) {
                item { Text("Posts & Hashtags", style = MaterialTheme.typography.titleMedium) }
                items(matchedPosts, key = { it.id }) { post ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            NastaleeqText(post.authorName, MaterialTheme.typography.titleSmall)
                            NastaleeqText(post.content, MaterialTheme.typography.bodyMedium, maxLines = 3)
                        }
                    }
                }
            }
            if (matchedGroups.isNotEmpty()) {
                item { Text(copy.groups, style = MaterialTheme.typography.titleMedium) }
                items(matchedGroups, key = { it.id }) { g ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            NastaleeqText(g.name, MaterialTheme.typography.titleSmall)
                            Text("${g.membersCount} members", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
            if (matchedPages.isNotEmpty()) {
                item { Text(copy.pages, style = MaterialTheme.typography.titleMedium) }
                items(matchedPages, key = { it.id }) { pg ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            NastaleeqText(pg.name, MaterialTheme.typography.titleSmall)
                            Text(pg.category, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}
