package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class ReactionType(val emoji: String, val labelEn: String, val labelUr: String) {
    LIKE("👍", "Like", "پسند"),
    LOVE("❤️", "Love", "محبت"),
    CARE("🤗", "Care", "خیال"),
    HAHA("😂", "Haha", "ہنسی"),
    WOW("😮", "Wow", "حیرت"),
    SAD("😢", "Sad", "اداس"),
    ANGRY("😡", "Angry", "غصہ");

    companion object {
        fun fromRaw(raw: String?): ReactionType? = entries.firstOrNull { it.name == raw }
    }
}

enum class PostAudience(val labelEn: String, val labelUr: String) {
    PUBLIC("Public", "عوامی"),
    FRIENDS("Friends", "دوست"),
    ONLY_ME("Only me", "صرف میں");

    companion object {
        fun fromRaw(raw: String?): PostAudience = entries.firstOrNull { it.name == raw } ?: PUBLIC
    }
}

enum class PostBgStyle(val key: String, val label: String) {
    NONE("NONE", "Plain"),
    TEAL("TEAL", "Teal"),
    SAFFRON("SAFFRON", "Saffron"),
    ROSE("ROSE", "Rose"),
    MIDNIGHT("MIDNIGHT", "Midnight");

    companion object {
        fun fromRaw(raw: String?): PostBgStyle = entries.firstOrNull { it.key == raw } ?: NONE
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val username: String = "",
    val bio: String = "",
    val location: String = "",
    val workplace: String = "",
    val education: String = "",
    val website: String = "",
    val avatarUrl: String = "",
    val coverUrl: String = "",
    val publicKeyBase64: String = "",
    val verified: Boolean = false,
    val friendsCount: Long = 0L,
    val followersCount: Long = 0L,
    val followingCount: Long = 0L,
    val preferredLanguage: String = "en",
    val postVisibility: String = "PUBLIC",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class UserPrivateSettings(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val phone: String = "",
    val birthDate: String = "",
    val twoFactorEnabled: Boolean = false,
    val hideOnlineStatus: Boolean = false,
    val disableReadReceipts: Boolean = false,
    val whoCanMessage: String = "EVERYONE",
    val whoCanSendRequests: String = "EVERYONE",
    val blockedUids: List<String> = emptyList(),
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SavedPostRef(
    @DocumentId val id: String = "",
    val postId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val recipientId: String = "",
    val actorId: String = "",
    val actorName: String = "",
    val type: String = "REACTION",
    val targetId: String = "",
    val text: String = "",
    val readFlag: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Post(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorUsername: String = "",
    val authorVerified: Boolean = false,
    val content: String = "",
    val postType: String = "TEXT",
    val audience: String = "PUBLIC",
    val backgroundStyle: String = "NONE",
    val mediaPreviewKey: String = "",
    val mediaUri: String = "",
    val locationLabel: String = "",
    val hashtags: List<String> = emptyList(),
    val pollOptions: List<String> = emptyList(),
    val pollCounts: Map<String, Long> = emptyMap(),
    val groupId: String = "",
    val pageId: String = "",
    val likesCount: Long = 0L,
    val commentsCount: Long = 0L,
    val sharesCount: Long = 0L,
    val pinned: Boolean = false,
    val commentsDisabled: Boolean = false,
    val sponsoredLabel: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Comment(
    @DocumentId val id: String = "",
    val postId: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val text: String = "",
    val reactionCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Reaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val type: String = "LIKE",
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Story(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val text: String = "",
    val backgroundStyle: String = "TEAL",
    val audience: String = "PUBLIC",
    val expiresAtMillis: Long = 0L,
    val viewersCount: Long = 0L,
    val archived: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class FriendRequest(
    @DocumentId val id: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val receiverId: String = "",
    val receiverName: String = "",
    val participantUids: List<String> = emptyList(),
    val status: String = "PENDING",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class FollowEdge(
    @DocumentId val id: String = "",
    val followerId: String = "",
    val targetId: String = "",
    val targetName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CommunityGroup(
    @DocumentId val id: String = "",
    val name: String = "",
    val description: String = "",
    val privacy: String = "PUBLIC",
    val creatorId: String = "",
    val memberUids: List<String> = emptyList(),
    val membersCount: Long = 1L,
    val rulesText: String = "",
    val bannerKey: String = "group",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class DostiPage(
    @DocumentId val id: String = "",
    val name: String = "",
    val username: String = "",
    val category: String = "",
    val description: String = "",
    val ownerId: String = "",
    val followerUids: List<String> = emptyList(),
    val followersCount: Long = 0L,
    val verified: Boolean = false,
    val publicPage: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CommunityEvent(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val dateLabel: String = "",
    val location: String = "",
    val hostId: String = "",
    val hostName: String = "",
    val goingUids: List<String> = emptyList(),
    val interestedUids: List<String> = emptyList(),
    val publicEvent: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Conversation(
    @DocumentId val id: String = "",
    val participantUids: List<String> = emptyList(),
    val participantNames: Map<String, String> = emptyMap(),
    val lastCipherPreview: String = "Encrypted message",
    val disappearingHours: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class EncryptedMessage(
    @DocumentId val id: String = "",
    val senderId: String = "",
    val memberUids: List<String> = emptyList(),
    val ciphertextBase64: String = "",
    val ivBase64: String = "",
    val senderPublicKeyBase64: String = "",
    val encryptionScheme: String = "ECDH-P256-HKDF-AES256GCM-v1",
    val messageType: String = "TEXT",
    val reactionEmoji: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SafetyReport(
    @DocumentId val id: String = "",
    val reporterId: String = "",
    val targetType: String = "POST",
    val targetId: String = "",
    val reason: String = "",
    val status: String = "OPEN",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

data class DecryptedMessageItem(
    val id: String,
    val senderId: String,
    val plaintext: String,
    val messageType: String,
    val reactionEmoji: String,
    val decryptedOk: Boolean,
    val createdAt: Timestamp?,
)
