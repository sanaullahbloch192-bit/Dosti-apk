package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.FollowEdge
import com.example.data.FriendRequest
import com.example.data.UserProfile
import com.example.ui.DostiCopy
import com.example.ui.DostiViewModel
import com.example.ui.UiState
import com.example.ui.components.AvatarCircle
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.NastaleeqText
import com.example.ui.components.VerifiedBadge

@Composable
fun FriendsScreen(
    viewModel: DostiViewModel,
    copy: DostiCopy,
    profilesState: UiState<List<UserProfile>>,
    requestsState: UiState<List<FriendRequest>>,
    followsState: UiState<List<FollowEdge>>,
    onOpenChatWith: (UserProfile) -> Unit,
) {
    val uid = viewModel.currentUserId
    val allProfiles = (profilesState as? UiState.Success)?.data.orEmpty().filter { it.userId != uid }
    val allRequests = (requestsState as? UiState.Success)?.data.orEmpty()
    val incoming = allRequests.filter { it.receiverId == uid && it.status == "PENDING" }
    val acceptedFriends = allRequests.filter { it.status == "ACCEPTED" }
    val followingIds = (followsState as? UiState.Success)?.data.orEmpty().map { it.targetId }.toSet()

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
            NastaleeqText(
                text = copy.friends,
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                forceUrdu = copy.isUrdu,
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (incoming.isNotEmpty()) {
                item {
                    NastaleeqText("${copy.requests} (${incoming.size})", MaterialTheme.typography.titleMedium, forceUrdu = copy.isUrdu)
                }
                items(incoming, key = { it.id }) { req ->
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                AvatarCircle(name = req.senderName)
                                Spacer(Modifier.width(10.dp))
                                NastaleeqText(req.senderName, MaterialTheme.typography.titleMedium)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { viewModel.respondToRequest(req, true) },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text(copy.accept)
                                }
                                OutlinedButton(
                                    onClick = { viewModel.respondToRequest(req, false) },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text(copy.reject)
                                }
                            }
                        }
                    }
                }
            }

            if (acceptedFriends.isNotEmpty()) {
                item {
                    NastaleeqText("${copy.friends} (${acceptedFriends.size})", MaterialTheme.typography.titleMedium, forceUrdu = copy.isUrdu)
                }
                items(acceptedFriends, key = { it.id }) { edge ->
                    val otherUid = edge.participantUids.firstOrNull { it != uid }.orEmpty()
                    val otherName = if (edge.senderId == uid) edge.receiverName else edge.senderName
                    val profile = allProfiles.firstOrNull { it.userId == otherUid }
                        ?: UserProfile(userId = otherUid, fullName = otherName, username = otherUid.take(6))
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AvatarCircle(name = profile.fullName, imageUrl = profile.avatarUrl)
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                NastaleeqText(profile.fullName, MaterialTheme.typography.titleSmall)
                                Text("@${profile.username}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { onOpenChatWith(profile) }) {
                                Icon(Icons.Filled.ChatBubble, contentDescription = "Message ${profile.fullName}", tint = MaterialTheme.colorScheme.primary)
                            }
                            OutlinedButton(onClick = { viewModel.removeFriend(edge.id) }) {
                                Text("Remove")
                            }
                        }
                    }
                }
            }

            item {
                NastaleeqText(copy.discoverPeople, MaterialTheme.typography.titleMedium, forceUrdu = copy.isUrdu)
            }

            if (allProfiles.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Filled.People,
                        title = if (copy.isUrdu) "مزید اراکین جلد آ رہے ہیں" else "Invite friends to Dosti",
                        subtitle = if (copy.isUrdu) {
                            "جیسے ہی دیگر صارفین گوگل سے سائن ان کریں گے وہ یہاں نظر آئیں گے۔"
                        } else {
                            "Other members who join Dosti with Google Sign-In will appear here for friend requests, follows, and encrypted chat."
                        },
                        isUrdu = copy.isUrdu,
                    )
                }
            } else {
                items(allProfiles, key = { it.userId }) { person ->
                    val existingReq = allRequests.firstOrNull { person.userId in it.participantUids }
                    val isFollowing = person.userId in followingIds
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                AvatarCircle(name = person.fullName, imageUrl = person.avatarUrl)
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        NastaleeqText(person.fullName, MaterialTheme.typography.titleMedium)
                                        if (person.verified) VerifiedBadge()
                                    }
                                    Text("@${person.username}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    if (person.bio.isNotBlank()) {
                                        NastaleeqText(person.bio, MaterialTheme.typography.bodySmall, maxLines = 2)
                                    }
                                }
                                IconButton(onClick = { onOpenChatWith(person) }) {
                                    Icon(Icons.Filled.ChatBubble, contentDescription = "Start encrypted chat", tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        when {
                                            existingReq == null -> viewModel.sendFriendRequest(person)
                                            existingReq.status == "PENDING" && existingReq.receiverId == uid -> viewModel.respondToRequest(existingReq, true)
                                            else -> viewModel.removeFriend(existingReq.id)
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(Icons.Filled.PersonAdd, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        when {
                                            existingReq == null -> copy.addFriend
                                            existingReq.status == "ACCEPTED" -> copy.friends
                                            existingReq.receiverId == uid -> copy.accept
                                            else -> "Cancel"
                                        }
                                    )
                                }
                                OutlinedButton(
                                    onClick = { viewModel.toggleFollow(person, isFollowing) },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text(if (isFollowing) copy.following else copy.follow)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
