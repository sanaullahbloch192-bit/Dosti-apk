package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.crypto.E2eeCryptoManager
import com.example.data.AppNotification
import com.example.data.Comment
import com.example.data.CommunityEvent
import com.example.data.CommunityGroup
import com.example.data.Conversation
import com.example.data.DecryptedMessageItem
import com.example.data.DostiPage
import com.example.data.DostiPreferences
import com.example.data.DostiRepository
import com.example.data.EncryptedMessage
import com.example.data.FollowEdge
import com.example.data.FriendRequest
import com.example.data.Post
import com.example.data.ReactionType
import com.example.data.SafetyReport
import com.example.data.Story
import com.example.data.UserPrivateSettings
import com.example.data.UserProfile
import com.example.ui.theme.DostiAccent
import com.example.ui.theme.DostiThemeMode
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

class DostiViewModel(
    private val repository: DostiRepository,
    private val preferences: DostiPreferences,
    private val cryptoManager: E2eeCryptoManager,
    val currentUserId: String,
    private val authDisplayName: String,
    private val authEmail: String,
    private val authEmailVerified: Boolean,
    private val authAvatarUrl: String,
) : ViewModel() {

    val isOwnerAdmin: Boolean =
        authEmail.equals(OWNER_EMAIL, ignoreCase = true) && authEmailVerified

    private val _toast = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toast: SharedFlow<String> = _toast.asSharedFlow()

    private val _selectedPostIdForComments = MutableStateFlow<String?>(null)
    private val _selectedConversationId = MutableStateFlow<String?>(null)
    val selectedConversationId: StateFlow<String?> = _selectedConversationId.asStateFlow()

    private val _chatUnlocked = MutableStateFlow(true)
    val chatUnlocked: StateFlow<Boolean> = _chatUnlocked.asStateFlow()

    val ownPublicKeyBase64: String = runCatching { cryptoManager.getPublicKeyBase64() }.getOrDefault("")
    val ownFingerprint: String = cryptoManager.fingerprintOf(ownPublicKeyBase64)

    private fun <T> Flow<T>.toSafeUiState(tag: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                val root = fsError ?: error
                Log.w("DostiVM", "Error observing $tag", root)
                emit(UiState.Error(root.message ?: "Unable to load $tag"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val myProfileState: StateFlow<UiState<UserProfile?>> =
        repository.observeMyProfile(currentUserId).toSafeUiState("profile")

    val privateSettingsState: StateFlow<UiState<UserPrivateSettings?>> =
        repository.observePrivateSettings(currentUserId).toSafeUiState("private settings")

    val publicProfilesState: StateFlow<UiState<List<UserProfile>>> =
        repository.observePublicProfiles(currentUserId).toSafeUiState("people")

    val publicPostsState: StateFlow<UiState<List<Post>>> =
        repository.observePublicPosts(currentUserId).toSafeUiState("feed")

    val myPostsState: StateFlow<UiState<List<Post>>> =
        repository.observeMyPosts(currentUserId).toSafeUiState("my posts")

    val savedPostIdsState: StateFlow<UiState<Set<String>>> =
        repository.observeSavedPostIds(currentUserId).toSafeUiState("saved posts")

    val storiesState: StateFlow<UiState<List<Story>>> =
        repository.observeActiveStories(currentUserId).toSafeUiState("stories")

    val friendRequestsState: StateFlow<UiState<List<FriendRequest>>> =
        repository.observeFriendRequests(currentUserId).toSafeUiState("friend requests")

    val followsState: StateFlow<UiState<List<FollowEdge>>> =
        repository.observeMyFollows(currentUserId).toSafeUiState("follows")

    val groupsState: StateFlow<UiState<List<CommunityGroup>>> =
        repository.observePublicGroups(currentUserId).toSafeUiState("groups")

    val pagesState: StateFlow<UiState<List<DostiPage>>> =
        repository.observePublicPages(currentUserId).toSafeUiState("pages")

    val eventsState: StateFlow<UiState<List<CommunityEvent>>> =
        repository.observePublicEvents(currentUserId).toSafeUiState("events")

    val notificationsState: StateFlow<UiState<List<AppNotification>>> =
        repository.observeNotifications(currentUserId).toSafeUiState("notifications")

    val conversationsState: StateFlow<UiState<List<Conversation>>> =
        repository.observeConversations(currentUserId).toSafeUiState("conversations")

    val adminReportsState: StateFlow<UiState<List<SafetyReport>>> =
        if (isOwnerAdmin) {
            repository.observeReportsForAdmin(currentUserId).toSafeUiState("reports")
        } else {
            MutableStateFlow<UiState<List<SafetyReport>>>(UiState.Success(emptyList())).asStateFlow()
        }

    @OptIn(ExperimentalCoroutinesApi::class)
    val activeCommentsState: StateFlow<UiState<List<Comment>>> =
        _selectedPostIdForComments.flatMapLatest { postId ->
            if (postId.isNullOrBlank()) flowOf(emptyList())
            else repository.observeComments(currentUserId, postId)
        }.toSafeUiState("comments")

    @OptIn(ExperimentalCoroutinesApi::class)
    val activeMessagesState: StateFlow<UiState<List<EncryptedMessage>>> =
        _selectedConversationId.flatMapLatest { convId ->
            if (convId.isNullOrBlank()) flowOf(emptyList())
            else repository.observeMessages(currentUserId, convId)
        }.toSafeUiState("messages")

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(
                uid = currentUserId,
                displayName = authDisplayName,
                email = authEmail,
                avatarUrl = authAvatarUrl,
                publicKeyBase64 = ownPublicKeyBase64,
            ).onFailure { err ->
                _toast.tryEmit(err.message ?: "Could not initialize profile")
            }
        }
    }

    private fun currentProfileOrFallback(): UserProfile {
        val loaded = (myProfileState.value as? UiState.Success)?.data
        return loaded ?: UserProfile(
            userId = currentUserId,
            fullName = authDisplayName.ifBlank { "Dosti Member" },
            username = currentUserId.take(8),
            publicKeyBase64 = ownPublicKeyBase64,
        )
    }

    private fun notifyResult(result: Result<Unit>, successMsg: String? = null) {
        result.onSuccess {
            if (successMsg != null) _toast.tryEmit(successMsg)
        }.onFailure { err ->
            _toast.tryEmit(err.localizedMessage ?: "Action failed. Please retry.")
        }
    }

    // ---- Preferences ----
    fun setLanguage(lang: String) {
        viewModelScope.launch {
            preferences.setLanguage(lang)
            val p = currentProfileOrFallback()
            if (p.id.isNotBlank()) {
                repository.updateProfile(
                    uid = currentUserId,
                    fullName = p.fullName,
                    username = p.username,
                    bio = p.bio,
                    location = p.location,
                    workplace = p.workplace,
                    education = p.education,
                    website = p.website,
                    preferredLanguage = lang,
                    postVisibility = p.postVisibility,
                )
            }
        }
    }

    fun setThemeMode(mode: DostiThemeMode) {
        viewModelScope.launch { preferences.setThemeMode(mode) }
    }

    fun setAccent(accent: DostiAccent) {
        viewModelScope.launch { preferences.setAccent(accent) }
    }

    fun saveChatLockPin(pin: String) {
        viewModelScope.launch {
            val hash = if (pin.isBlank()) "" else E2eeCryptoManager.hashPin(pin)
            preferences.setChatLockPinHash(hash)
            _chatUnlocked.value = true
            _toast.tryEmit(if (pin.isBlank()) "Chat lock removed" else "Chat lock enabled")
        }
    }

    fun unlockChats(pin: String, storedHash: String): Boolean {
        val ok = storedHash.isBlank() || E2eeCryptoManager.hashPin(pin) == storedHash
        if (ok) _chatUnlocked.value = true
        return ok
    }

    fun lockChatsNow() {
        _chatUnlocked.value = false
    }

    // ---- Feed & Posts ----
    fun createPost(
        content: String,
        postType: String,
        audience: String,
        bgStyle: String,
        mediaUri: String = "",
        mediaPreviewKey: String = "",
        locationLabel: String = "",
        pollOptions: List<String> = emptyList(),
        groupId: String = "",
        pageId: String = "",
        sponsoredLabel: Boolean = false,
    ) {
        viewModelScope.launch {
            val res = repository.createPost(
                author = currentProfileOrFallback(),
                content = content,
                postType = postType,
                audience = audience,
                backgroundStyle = bgStyle,
                mediaUri = mediaUri,
                mediaPreviewKey = mediaPreviewKey,
                locationLabel = locationLabel,
                pollOptions = pollOptions,
                groupId = groupId,
                pageId = pageId,
                sponsoredLabel = sponsoredLabel,
            )
            notifyResult(res, "Published to Dosti")
        }
    }

    fun reactToPost(post: Post, reaction: ReactionType) {
        viewModelScope.launch {
            notifyResult(repository.reactToPost(post, currentProfileOrFallback(), reaction))
        }
    }

    fun votePoll(post: Post, index: Int) {
        viewModelScope.launch {
            notifyResult(repository.votePoll(post, index), "Vote recorded")
        }
    }

    fun sharePost(post: Post) {
        viewModelScope.launch {
            notifyResult(repository.bumpShareCount(post), "Post shared")
        }
    }

    fun repostPost(post: Post) {
        viewModelScope.launch {
            val res = repository.createPost(
                author = currentProfileOrFallback(),
                content = "Reposted from ${post.authorName}:\n${post.content}",
                postType = "TEXT",
                audience = "PUBLIC",
                backgroundStyle = "NONE",
            )
            notifyResult(res, "Reposted to your feed")
        }
    }

    fun toggleSavePost(postId: String, currentlySaved: Boolean) {
        viewModelScope.launch {
            notifyResult(
                repository.toggleSavePost(currentUserId, postId, currentlySaved),
                if (currentlySaved) "Removed from saved" else "Saved"
            )
        }
    }

    fun togglePinPost(post: Post) {
        viewModelScope.launch {
            notifyResult(repository.togglePinPost(post), if (post.pinned) "Unpinned" else "Pinned to top")
        }
    }

    fun editPost(postId: String, content: String, audience: String) {
        viewModelScope.launch {
            notifyResult(repository.updatePostContent(postId, content, audience), "Post updated")
        }
    }

    fun deletePost(postId: String) {
        viewModelScope.launch {
            notifyResult(repository.deletePost(postId), "Post deleted")
        }
    }

    fun openComments(postId: String?) {
        _selectedPostIdForComments.value = postId
    }

    fun addComment(post: Post, text: String) {
        viewModelScope.launch {
            notifyResult(repository.addComment(post, currentProfileOrFallback(), text))
        }
    }

    // ---- Stories ----
    fun createStory(text: String, bgStyle: String) {
        viewModelScope.launch {
            notifyResult(repository.createStory(currentProfileOrFallback(), text, bgStyle), "Story shared for 24h")
        }
    }

    fun markStoryViewed(story: Story) {
        if (story.authorId == currentUserId) return
        viewModelScope.launch { repository.markStoryViewed(story) }
    }

    // ---- Friends & Follows ----
    fun sendFriendRequest(target: UserProfile) {
        viewModelScope.launch {
            notifyResult(repository.sendFriendRequest(currentProfileOrFallback(), target), "Request sent")
        }
    }

    fun respondToRequest(request: FriendRequest, accept: Boolean) {
        viewModelScope.launch {
            notifyResult(
                repository.respondToFriendRequest(request, accept, currentProfileOrFallback().fullName),
                if (accept) "Friend added!" else "Request declined"
            )
        }
    }

    fun removeFriend(requestId: String) {
        viewModelScope.launch {
            notifyResult(repository.removeFriendEdge(requestId), "Updated")
        }
    }

    fun toggleFollow(target: UserProfile, currentlyFollowing: Boolean) {
        viewModelScope.launch {
            notifyResult(
                repository.toggleFollow(currentProfileOrFallback(), target, currentlyFollowing),
                if (currentlyFollowing) "Unfollowed" else "Following ${target.fullName}"
            )
        }
    }

    // ---- Groups, Pages, Events ----
    fun createGroup(name: String, description: String, privacy: String, rules: String) {
        viewModelScope.launch {
            notifyResult(repository.createGroup(name, description, privacy, rules), "Group created")
        }
    }

    fun toggleJoinGroup(group: CommunityGroup) {
        viewModelScope.launch {
            val joining = currentUserId !in group.memberUids
            notifyResult(repository.toggleJoinGroup(group, currentUserId), if (joining) "Joined ${group.name}" else "Left ${group.name}")
        }
    }

    fun createPage(name: String, username: String, category: String, description: String) {
        viewModelScope.launch {
            notifyResult(repository.createPage(name, username, category, description), "Page created")
        }
    }

    fun toggleFollowPage(page: DostiPage) {
        viewModelScope.launch {
            notifyResult(repository.toggleFollowPage(page, currentUserId))
        }
    }

    fun createEvent(title: String, dateLabel: String, location: String, description: String) {
        viewModelScope.launch {
            notifyResult(
                repository.createEvent(currentProfileOrFallback().fullName, title, dateLabel, location, description),
                "Event published"
            )
        }
    }

    fun rsvpEvent(event: CommunityEvent, going: Boolean) {
        viewModelScope.launch {
            notifyResult(repository.rsvpEvent(event, currentUserId, going))
        }
    }

    // ---- Profile & Privacy ----
    fun updateProfile(
        fullName: String,
        username: String,
        bio: String,
        location: String,
        workplace: String,
        education: String,
        website: String,
        preferredLanguage: String,
        postVisibility: String,
    ) {
        viewModelScope.launch {
            notifyResult(
                repository.updateProfile(
                    currentUserId, fullName, username, bio, location, workplace, education, website, preferredLanguage, postVisibility
                ),
                "Profile saved"
            )
        }
    }

    fun updatePrivacySettings(
        phone: String,
        twoFactorEnabled: Boolean,
        hideOnlineStatus: Boolean,
        disableReadReceipts: Boolean,
        whoCanMessage: String,
        whoCanSendRequests: String,
        blockedUids: List<String>,
    ) {
        viewModelScope.launch {
            notifyResult(
                repository.updatePrivateSettings(
                    currentUserId, phone, twoFactorEnabled, hideOnlineStatus, disableReadReceipts, whoCanMessage, whoCanSendRequests, blockedUids
                ),
                "Privacy settings updated"
            )
        }
    }

    // ---- Notifications ----
    fun markNotificationRead(notifId: String) {
        viewModelScope.launch { repository.markNotificationRead(currentUserId, notifId) }
    }

    // ---- E2EE Messenger ----
    fun openConversation(conversationId: String?) {
        _selectedConversationId.value = conversationId
    }

    fun startChatWith(peer: UserProfile) {
        viewModelScope.launch {
            val res = repository.getOrCreateConversation(currentProfileOrFallback(), peer)
            res.onSuccess { convId ->
                _selectedConversationId.value = convId
            }.onFailure { err ->
                _toast.tryEmit(err.message ?: "Unable to open conversation")
            }
        }
    }

    fun startEncryptedVaultNote() {
        val self = currentProfileOrFallback()
        startChatWith(self)
    }

    fun decryptMessages(
        conversation: Conversation,
        messages: List<EncryptedMessage>,
        profiles: List<UserProfile>,
    ): List<DecryptedMessageItem> {
        val peerUid = conversation.participantUids.firstOrNull { it != currentUserId } ?: currentUserId
        val peerKey = profiles.firstOrNull { it.userId == peerUid }?.publicKeyBase64
            ?.takeIf { it.isNotBlank() }
            ?: ownPublicKeyBase64

        return messages.map { msg ->
            val remotePubKey = if (msg.senderId == currentUserId) peerKey else msg.senderPublicKeyBase64
            val decrypted = runCatching {
                cryptoManager.decryptMessage(
                    ciphertextBase64 = msg.ciphertextBase64,
                    ivBase64 = msg.ivBase64,
                    remotePublicKeyBase64 = remotePubKey,
                    conversationId = conversation.id,
                )
            }
            DecryptedMessageItem(
                id = msg.id,
                senderId = msg.senderId,
                plaintext = decrypted.getOrElse { "Encrypted with a different device key" },
                messageType = msg.messageType,
                reactionEmoji = msg.reactionEmoji,
                decryptedOk = decrypted.isSuccess,
                createdAt = msg.createdAt,
            )
        }
    }

    fun sendEncryptedMessage(
        conversation: Conversation,
        plaintext: String,
        profiles: List<UserProfile>,
        messageType: String = "TEXT",
    ) {
        val trimmed = plaintext.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            val peerUid = conversation.participantUids.firstOrNull { it != currentUserId } ?: currentUserId
            val peerKey = if (peerUid.endsWith("_vault") || peerUid == currentUserId) {
                ownPublicKeyBase64
            } else {
                profiles.firstOrNull { it.userId == peerUid }?.publicKeyBase64.orEmpty()
            }
            if (peerKey.isBlank()) {
                _toast.tryEmit("Waiting for recipient's encryption key before sending.")
                return@launch
            }
            val envelopeResult = runCatching {
                cryptoManager.encryptForPeer(trimmed, peerKey, conversation.id)
            }
            envelopeResult.onSuccess { envelope ->
                notifyResult(repository.sendEncryptedMessage(conversation, envelope, messageType))
            }.onFailure { err ->
                _toast.tryEmit("Encryption failed: ${err.message}")
            }
        }
    }

    fun updateDisappearingTimer(conversationId: String, hours: Long) {
        viewModelScope.launch {
            notifyResult(repository.updateDisappearingTimer(conversationId, hours), "Disappearing timer updated")
        }
    }

    fun reactToMessage(conversationId: String, messageId: String, emoji: String) {
        viewModelScope.launch { repository.reactToMessage(conversationId, messageId, emoji) }
    }

    // ---- Reports & Moderation ----
    fun submitReport(targetType: String, targetId: String, reason: String) {
        viewModelScope.launch {
            notifyResult(repository.submitReport(targetType, targetId, reason), "Report submitted for review")
        }
    }

    fun resolveReport(reportId: String, status: String) {
        viewModelScope.launch {
            notifyResult(repository.resolveReport(reportId, status), "Report marked $status")
        }
    }

    fun peerFingerprint(conversation: Conversation, profiles: List<UserProfile>): String {
        val peerUid = conversation.participantUids.firstOrNull { it != currentUserId } ?: currentUserId
        if (peerUid.endsWith("_vault") || peerUid == currentUserId) return ownFingerprint
        val peerKey = profiles.firstOrNull { it.userId == peerUid }?.publicKeyBase64.orEmpty()
        return cryptoManager.fingerprintOf(peerKey)
    }

    companion object {
        const val OWNER_EMAIL = "sanaullahbloch804@gmail.com"
    }
}
