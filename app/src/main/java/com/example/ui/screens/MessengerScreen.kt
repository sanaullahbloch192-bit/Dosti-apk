package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.example.data.Conversation
import com.example.data.EncryptedMessage
import com.example.data.UserProfile
import com.example.ui.DostiCopy
import com.example.ui.DostiViewModel
import com.example.ui.UiState
import com.example.ui.components.AvatarCircle
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.NastaleeqText
import com.example.ui.components.formatRelativeTime
import com.example.ui.theme.E2eeGreenColor
import com.example.ui.theme.E2eeGreenContainer

@Composable
fun MessengerScreen(
    viewModel: DostiViewModel,
    copy: DostiCopy,
    conversationsState: UiState<List<Conversation>>,
    activeConversationId: String?,
    messagesState: UiState<List<EncryptedMessage>>,
    profiles: List<UserProfile>,
    chatLockPinHash: String,
    isUnlocked: Boolean,
    onBack: () -> Unit,
) {
    BackHandler {
        if (activeConversationId != null) viewModel.openConversation(null)
        else onBack()
    }

    // Chat lock gate if user enabled a PIN
    if (chatLockPinHash.isNotBlank() && !isUnlocked) {
        var pinInput by remember { mutableStateOf("") }
        var pinError by remember { mutableStateOf(false) }
        Column(
            modifier = Modifier.fillMaxSize().padding(28.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(Icons.Filled.Lock, contentDescription = "Locked", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(48.dp))
            Spacer(Modifier.height(12.dp))
            NastaleeqText(if (copy.isUrdu) "دوستی میسنجر مقفل ہے" else "Dosti Messenger is Locked", MaterialTheme.typography.headlineMedium, forceUrdu = copy.isUrdu)
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = pinInput,
                onValueChange = { pinInput = it; pinError = false },
                label = { Text("Enter Chat Lock PIN") },
                isError = pinError,
                singleLine = true,
            )
            Spacer(Modifier.height(12.dp))
            Button(onClick = {
                if (!viewModel.unlockChats(pinInput, chatLockPinHash)) pinError = true
            }) {
                Text("Unlock")
            }
            TextButton(onClick = onBack) { Text("Back to Feed") }
        }
        return
    }

    val conversations = (conversationsState as? UiState.Success)?.data.orEmpty()
    val activeConv = conversations.firstOrNull { it.id == activeConversationId }

    if (activeConv != null) {
        ChatDetailView(
            viewModel = viewModel,
            copy = copy,
            conversation = activeConv,
            rawMessages = (messagesState as? UiState.Success)?.data.orEmpty(),
            profiles = profiles,
            onBack = { viewModel.openConversation(null) },
        )
        return
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Column(modifier = Modifier.weight(1f)) {
                    NastaleeqText(copy.messenger, MaterialTheme.typography.titleLarge, forceUrdu = copy.isUrdu)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Filled.Lock, null, tint = E2eeGreenColor, modifier = Modifier.size(13.dp))
                        Text(copy.e2eeBadge, style = MaterialTheme.typography.labelSmall, color = E2eeGreenColor)
                    }
                }
                if (chatLockPinHash.isNotBlank()) {
                    IconButton(onClick = { viewModel.lockChatsNow() }) {
                        Icon(Icons.Filled.Security, contentDescription = "Lock chats")
                    }
                }
                IconButton(onClick = { viewModel.startEncryptedVaultNote() }) {
                    Icon(Icons.Filled.Add, contentDescription = "New encrypted note vault")
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = E2eeGreenContainer.copy(alpha = 0.7f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Filled.VerifiedUser, null, tint = E2eeGreenColor)
                        Column {
                            Text(
                                text = "ECDH P-256 · HKDF-SHA256 · AES-256-GCM",
                                style = MaterialTheme.typography.labelMedium,
                                color = E2eeGreenColor,
                            )
                            Text(
                                text = "Messages are encrypted on-device before Firestore upload. Admins have zero access.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }

            if (conversations.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Filled.Lock,
                        title = if (copy.isUrdu) "خفیہ گفتگو شروع کریں" else "Start an Encrypted Chat",
                        subtitle = if (copy.isUrdu) {
                            "کسی دوست کو پیغام بھیجیں یا اپنے نجی خفیہ نوٹ والٹ کا آغاز کریں۔"
                        } else {
                            "Message a friend from the Friends tab, or open your private E2EE Personal Vault to test live device encryption."
                        },
                        actionLabel = if (copy.isUrdu) "نجی خفیہ والٹ" else "Open E2EE Vault",
                        onAction = { viewModel.startEncryptedVaultNote() },
                        isUrdu = copy.isUrdu,
                    )
                }
            } else {
                items(conversations, key = { it.id }) { conv ->
                    val otherUid = conv.participantUids.firstOrNull { it != viewModel.currentUserId }.orEmpty()
                    val title = if (otherUid.endsWith("_vault")) {
                        if (copy.isUrdu) "میرا خفیہ والٹ" else "Encrypted Personal Vault"
                    } else {
                        conv.participantNames[otherUid] ?: "Dosti Member"
                    }
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.openConversation(conv.id) },
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AvatarCircle(name = title)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                NastaleeqText(title, MaterialTheme.typography.titleMedium)
                                Text(conv.lastCipherPreview, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(formatRelativeTime(conv.updatedAt, copy.isUrdu), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatDetailView(
    viewModel: DostiViewModel,
    copy: DostiCopy,
    conversation: Conversation,
    rawMessages: List<EncryptedMessage>,
    profiles: List<UserProfile>,
    onBack: () -> Unit,
) {
    val otherUid = conversation.participantUids.firstOrNull { it != viewModel.currentUserId }.orEmpty()
    val peerName = if (otherUid.endsWith("_vault")) {
        if (copy.isUrdu) "میرا خفیہ والٹ" else "Encrypted Personal Vault"
    } else {
        conversation.participantNames[otherUid] ?: "Dosti Member"
    }

    val decrypted = remember(conversation.id, rawMessages, profiles) {
        viewModel.decryptMessages(conversation, rawMessages, profiles)
    }

    var draft by remember { mutableStateOf("") }
    var showSecurityInfo by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                AvatarCircle(name = peerName, size = 36.dp)
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    NastaleeqText(peerName, MaterialTheme.typography.titleMedium)
                    Text(
                        text = if (conversation.disappearingHours > 0) "E2EE · ${conversation.disappearingHours}h timer" else "E2EE active",
                        style = MaterialTheme.typography.labelSmall,
                        color = E2eeGreenColor,
                    )
                }
                IconButton(onClick = {
                    val nextHours = when (conversation.disappearingHours) {
                        0L -> 24L
                        24L -> 168L
                        else -> 0L
                    }
                    viewModel.updateDisappearingTimer(conversation.id, nextHours)
                }) {
                    Icon(Icons.Filled.Timer, contentDescription = "Toggle disappearing messages")
                }
                IconButton(onClick = { showSecurityInfo = true }) {
                    Icon(Icons.Filled.Lock, contentDescription = "View E2EE fingerprint", tint = E2eeGreenColor)
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(decrypted, key = { it.id }) { msg ->
                val isMine = msg.senderId == viewModel.currentUserId
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start,
                ) {
                    Surface(
                        shape = RoundedCornerShape(
                            topStart = 18.dp,
                            topEnd = 18.dp,
                            bottomStart = if (isMine) 18.dp else 4.dp,
                            bottomEnd = if (isMine) 4.dp else 18.dp,
                        ),
                        color = if (isMine) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .widthIn(max = 280.dp)
                            .clickable {
                                viewModel.reactToMessage(conversation.id, msg.id, "❤️")
                            },
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                            NastaleeqText(
                                text = msg.plaintext,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isMine) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            )
                            Spacer(Modifier.height(2.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = formatRelativeTime(msg.createdAt, copy.isUrdu),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isMine) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.75f) else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                if (msg.reactionEmoji.isNotBlank()) {
                                    Text(msg.reactionEmoji, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
        }

        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 3.dp, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    placeholder = { Text(copy.typeMessage) },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.weight(1f).testTag("message_input"),
                )
                IconButton(onClick = {
                    viewModel.sendEncryptedMessage(
                        conversation = conversation,
                        plaintext = "🎤 Voice memo metadata (upload audio storage in Firebase Console)",
                        profiles = profiles,
                        messageType = "VOICE_NOTE",
                    )
                }) {
                    Icon(Icons.Filled.Mic, contentDescription = "Voice note placeholder info")
                }
                IconButton(
                    onClick = {
                        viewModel.sendEncryptedMessage(conversation, draft, profiles)
                        draft = ""
                    },
                    enabled = draft.isNotBlank(),
                    modifier = Modifier.testTag("send_message_button"),
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = copy.send, tint = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }

    if (showSecurityInfo) {
        val peerFp = viewModel.peerFingerprint(conversation, profiles)
        AlertDialog(
            onDismissRequest = { showSecurityInfo = false },
            title = { Text("End-to-End Encryption Verification") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Cipher: ECDH (P-256) + HKDF-SHA256 + AES-256-GCM", style = MaterialTheme.typography.bodySmall)
                    Text("Your Key Fingerprint:", style = MaterialTheme.typography.labelLarge)
                    Text(viewModel.ownFingerprint, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
                    Text("Recipient Key Fingerprint:", style = MaterialTheme.typography.labelLarge)
                    Text(peerFp, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
                    Text("Firestore stores only ciphertext + IV. Administrators cannot read these messages.", style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                TextButton(onClick = { showSecurityInfo = false }) { Text("OK") }
            },
        )
    }
}
