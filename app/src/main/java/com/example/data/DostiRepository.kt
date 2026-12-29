package com.example.data

import com.example.crypto.EncryptedEnvelope
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot.ServerTimestampBehavior
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.security.MessageDigest

class DostiRepository(private val db: FirebaseFirestore) {
    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google before continuing.")

    private fun deterministicId(prefix: String, a: String, b: String): String {
        val sorted = listOf(a, b).sorted().joinToString("_")
        val raw = "${prefix}_$sorted"
        return if (raw.length <= 120 && raw.matches(Regex("^[a-zA-Z0-9_\\-]+$"))) {
            raw
        } else {
            val hash = MessageDigest.getInstance("SHA-256")
                .digest(raw.toByteArray())
                .take(16)
                .joinToString("") { "%02x".format(it) }
            "${prefix}_$hash"
        }
    }

    private fun <T> Flow<T>.logFirestoreErrors(op: OperationType, path: String, uid: String): Flow<T> =
        catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            val toLog = fsError ?: (error as? Exception)
            if (toLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(toLog, op, path)
            }
            throw error
        }

    // ---- Profiles ----
    fun observeMyProfile(uid: String): Flow<UserProfile?> =
        db.collection("users").document(uid).snapshots()
            .map { snap -> snap.toObject(UserProfile::class.java, ServerTimestampBehavior.ESTIMATE) }
            .logFirestoreErrors(OperationType.GET, "users/$uid", uid)

    fun observePublicProfiles(uid: String): Flow<List<UserProfile>> =
        db.collection("users")
            .whereEqualTo("postVisibility", "PUBLIC")
            .limit(40)
            .snapshots()
            .map { it.toObjects(UserProfile::class.java, ServerTimestampBehavior.ESTIMATE) }
            .logFirestoreErrors(OperationType.LIST, "users", uid)

    suspend fun ensureUserProfile(
        uid: String,
        displayName: String,
        email: String,
        avatarUrl: String,
        publicKeyBase64: String,
    ): Result<Unit> {
        val docRef = db.collection("users").document(uid)
        val privRef = docRef.collection("private").document("settings")
        return try {
            requireUserId()
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val safeName = displayName.trim().ifBlank { "Dosti Member" }.take(80)
                val baseHandle = safeName.lowercase()
                    .replace(Regex("[^a-z0-9]"), "")
                    .ifBlank { "member" }
                    .take(24)
                val handle = "${baseHandle}_${uid.take(5).lowercase()}"
                val payload = mapOf(
                    "userId" to uid,
                    "fullName" to safeName,
                    "username" to handle,
                    "bio" to "",
                    "location" to "",
                    "workplace" to "",
                    "education" to "",
                    "website" to "",
                    "avatarUrl" to avatarUrl.take(500),
                    "coverUrl" to "",
                    "publicKeyBase64" to publicKeyBase64.take(500),
                    "verified" to false,
                    "friendsCount" to 0L,
                    "followersCount" to 0L,
                    "followingCount" to 0L,
                    "preferredLanguage" to "en",
                    "postVisibility" to "PUBLIC",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(payload).await()
            } else if (publicKeyBase64.isNotBlank() && snap.getString("publicKeyBase64") != publicKeyBase64) {
                docRef.update(
                    mapOf(
                        "publicKeyBase64" to publicKeyBase64.take(500),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            val privSnap = privRef.get().await()
            if (!privSnap.exists()) {
                privRef.set(
                    mapOf(
                        "userId" to uid,
                        "email" to email.take(160),
                        "phone" to "",
                        "birthDate" to "",
                        "twoFactorEnabled" to false,
                        "hideOnlineStatus" to false,
                        "disableReadReceipts" to false,
                        "whoCanMessage" to "EVERYONE",
                        "whoCanSendRequests" to "EVERYONE",
                        "blockedUids" to emptyList<String>(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateProfile(
        uid: String,
        fullName: String,
        username: String,
        bio: String,
        location: String,
        workplace: String,
        education: String,
        website: String,
        preferredLanguage: String,
        postVisibility: String,
    ): Result<Unit> {
        val docRef = db.collection("users").document(uid)
        return try {
            check(requireUserId() == uid) { "Account changed" }
            docRef.update(
                mapOf(
                    "fullName" to fullName.trim().ifBlank { "Dosti Member" }.take(80),
                    "username" to username.trim().ifBlank { "member" }.take(40),
                    "bio" to bio.trim().take(300),
                    "location" to location.trim().take(100),
                    "workplace" to workplace.trim().take(100),
                    "education" to education.trim().take(100),
                    "website" to website.trim().take(200),
                    "preferredLanguage" to if (preferredLanguage == "ur") "ur" else "en",
                    "postVisibility" to postVisibility,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    fun observePrivateSettings(uid: String): Flow<UserPrivateSettings?> =
        db.collection("users").document(uid).collection("private").document("settings").snapshots()
            .map { it.toObject(UserPrivateSettings::class.java, ServerTimestampBehavior.ESTIMATE) }
            .logFirestoreErrors(OperationType.GET, "users/$uid/private/settings", uid)

    suspend fun updatePrivateSettings(
        uid: String,
        phone: String,
        twoFactorEnabled: Boolean,
        hideOnlineStatus: Boolean,
        disableReadReceipts: Boolean,
        whoCanMessage: String,
        whoCanSendRequests: String,
        blockedUids: List<String>,
    ): Result<Unit> {
        val docRef = db.collection("users").document(uid).collection("private").document("settings")
        return try {
            check(requireUserId() == uid) { "Account changed" }
            docRef.update(
                mapOf(
                    "phone" to phone.trim().take(40),
                    "twoFactorEnabled" to twoFactorEnabled,
                    "hideOnlineStatus" to hideOnlineStatus,
                    "disableReadReceipts" to disableReadReceipts,
                    "whoCanMessage" to whoCanMessage,
                    "whoCanSendRequests" to whoCanSendRequests,
                    "blockedUids" to blockedUids.take(100),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    // ---- Posts & Reels ----
    fun observePublicPosts(uid: String): Flow<List<Post>> =
        db.collection("posts")
            .whereEqualTo("audience", "PUBLIC")
            .limit(60)
            .snapshots()
            .map { snap ->
                snap.toObjects(Post::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(
                        compareByDescending<Post> { it.pinned }
                            .thenByDescending { it.createdAt?.seconds ?: 0L }
                    )
            }
            .logFirestoreErrors(OperationType.LIST, "posts", uid)

    fun observeMyPosts(uid: String): Flow<List<Post>> =
        db.collection("posts")
            .whereEqualTo("authorId", uid)
            .limit(50)
            .snapshots()
            .map { snap ->
                snap.toObjects(Post::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .logFirestoreErrors(OperationType.LIST, "posts", uid)

    suspend fun createPost(
        author: UserProfile,
        content: String,
        postType: String,
        audience: String,
        backgroundStyle: String,
        mediaUri: String = "",
        mediaPreviewKey: String = "",
        locationLabel: String = "",
        pollOptions: List<String> = emptyList(),
        groupId: String = "",
        pageId: String = "",
        sponsoredLabel: Boolean = false,
    ): Result<Unit> {
        val docRef = db.collection("posts").document()
        return try {
            val uid = requireUserId()
            val cleanedText = content.trim().take(2500)
            val tags = Regex("#[\\p{L}0-9_]+")
                .findAll(cleanedText)
                .map { it.value.take(30) }
                .distinct()
                .take(10)
                .toList()
            val cleanPoll = pollOptions.map { it.trim().take(80) }.filter { it.isNotEmpty() }.take(6)
            val pollCounts = cleanPoll.indices.associate { it.toString() to 0L }
            val payload = mutableMapOf<String, Any>(
                "authorId" to uid,
                "authorName" to author.fullName.ifBlank { "Dosti Member" }.take(80),
                "authorUsername" to author.username.take(40),
                "authorVerified" to author.verified,
                "content" to cleanedText,
                "postType" to postType,
                "audience" to audience,
                "backgroundStyle" to backgroundStyle,
                "hashtags" to tags,
                "pollOptions" to cleanPoll,
                "likesCount" to 0L,
                "commentsCount" to 0L,
                "sharesCount" to 0L,
                "pinned" to false,
                "commentsDisabled" to false,
                "sponsoredLabel" to sponsoredLabel,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (mediaPreviewKey.isNotBlank()) payload["mediaPreviewKey"] = mediaPreviewKey.take(40)
            if (mediaUri.isNotBlank()) payload["mediaUri"] = mediaUri.take(500)
            if (locationLabel.isNotBlank()) payload["locationLabel"] = locationLabel.take(100)
            if (groupId.isNotBlank()) payload["groupId"] = groupId.take(128)
            if (pageId.isNotBlank()) payload["pageId"] = pageId.take(128)
            if (cleanPoll.isNotEmpty()) payload["pollCounts"] = pollCounts

            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun togglePinPost(post: Post): Result<Unit> {
        val docRef = db.collection("posts").document(post.id)
        return try {
            requireUserId()
            docRef.update(
                mapOf(
                    "pinned" to !post.pinned,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun updatePostContent(postId: String, newContent: String, audience: String): Result<Unit> {
        val docRef = db.collection("posts").document(postId)
        return try {
            requireUserId()
            docRef.update(
                mapOf(
                    "content" to newContent.trim().take(2500),
                    "audience" to audience,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deletePost(postId: String): Result<Unit> {
        val docRef = db.collection("posts").document(postId)
        return try {
            requireUserId()
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun reactToPost(post: Post, actor: UserProfile, reactionType: ReactionType): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val reactionRef = db.collection("posts").document(post.id).collection("reactions").document(uid)
        val postRef = db.collection("posts").document(post.id)
        return try {
            val existing = reactionRef.get().await()
            if (existing.exists() && existing.getString("type") == reactionType.name) {
                reactionRef.delete().await()
                val newCount = (post.likesCount - 1L).coerceAtLeast(0L)
                postRef.update(mapOf("likesCount" to newCount, "updatedAt" to FieldValue.serverTimestamp())).await()
            } else {
                val isNew = !existing.exists()
                reactionRef.set(
                    mapOf(
                        "userId" to uid,
                        "type" to reactionType.name,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
                if (isNew) {
                    postRef.update(
                        mapOf(
                            "likesCount" to (post.likesCount + 1L),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
                    if (post.authorId != uid) {
                        sendNotification(
                            recipientId = post.authorId,
                            actorId = uid,
                            actorName = actor.fullName,
                            type = "REACTION",
                            targetId = post.id,
                            text = "${actor.fullName} reacted ${reactionType.emoji} to your post",
                        )
                    }
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, postRef.path)
            Result.failure(e)
        }
    }

    suspend fun votePoll(post: Post, optionIndex: Int): Result<Unit> {
        val docRef = db.collection("posts").document(post.id)
        return try {
            requireUserId()
            val updated = post.pollCounts.toMutableMap()
            val key = optionIndex.toString()
            updated[key] = (updated[key] ?: 0L) + 1L
            docRef.update(
                mapOf(
                    "pollCounts" to updated,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun bumpShareCount(post: Post): Result<Unit> {
        val docRef = db.collection("posts").document(post.id)
        return try {
            requireUserId()
            docRef.update(
                mapOf(
                    "sharesCount" to (post.sharesCount + 1L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    fun observeComments(uid: String, postId: String): Flow<List<Comment>> =
        db.collection("posts").document(postId).collection("comments")
            .whereEqualTo("postId", postId)
            .snapshots()
            .map { snap ->
                snap.toObjects(Comment::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
            }
            .logFirestoreErrors(OperationType.LIST, "posts/$postId/comments", uid)

    suspend fun addComment(post: Post, actor: UserProfile, text: String): Result<Unit> {
        val trimmed = text.trim().take(800)
        if (trimmed.isEmpty()) return Result.failure(IllegalArgumentException("Comment cannot be empty"))
        val commentRef = db.collection("posts").document(post.id).collection("comments").document()
        val postRef = db.collection("posts").document(post.id)
        return try {
            val uid = requireUserId()
            commentRef.set(
                mapOf(
                    "postId" to post.id,
                    "authorId" to uid,
                    "authorName" to actor.fullName.ifBlank { "Dosti Member" }.take(80),
                    "text" to trimmed,
                    "reactionCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            postRef.update(
                mapOf(
                    "commentsCount" to (post.commentsCount + 1L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            if (post.authorId != uid) {
                sendNotification(
                    recipientId = post.authorId,
                    actorId = uid,
                    actorName = actor.fullName,
                    type = "COMMENT",
                    targetId = post.id,
                    text = "${actor.fullName} commented on your post",
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, commentRef.path)
            Result.failure(e)
        }
    }

    // ---- Saved Posts ----
    fun observeSavedPostIds(uid: String): Flow<Set<String>> =
        db.collection("users").document(uid).collection("saved_posts").snapshots()
            .map { snap -> snap.documents.map { it.id }.toSet() }
            .logFirestoreErrors(OperationType.LIST, "users/$uid/saved_posts", uid)

    suspend fun toggleSavePost(uid: String, postId: String, currentlySaved: Boolean): Result<Unit> {
        val docRef = db.collection("users").document(uid).collection("saved_posts").document(postId)
        return try {
            check(requireUserId() == uid) { "Account changed" }
            if (currentlySaved) {
                docRef.delete().await()
            } else {
                docRef.set(
                    mapOf(
                        "postId" to postId,
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    // ---- Stories ----
    fun observeActiveStories(uid: String): Flow<List<Story>> =
        db.collection("stories")
            .whereEqualTo("audience", "PUBLIC")
            .limit(30)
            .snapshots()
            .map { snap ->
                val now = System.currentTimeMillis()
                snap.toObjects(Story::class.java, ServerTimestampBehavior.ESTIMATE)
                    .filter { it.expiresAtMillis > now && !it.archived }
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .logFirestoreErrors(OperationType.LIST, "stories", uid)

    suspend fun createStory(author: UserProfile, text: String, bgStyle: String): Result<Unit> {
        val docRef = db.collection("stories").document()
        return try {
            val uid = requireUserId()
            val cleaned = text.trim().take(280)
            if (cleaned.isEmpty()) return Result.failure(IllegalArgumentException("Story text required"))
            val expiresAt = System.currentTimeMillis() + 24L * 60L * 60L * 1000L
            docRef.set(
                mapOf(
                    "authorId" to uid,
                    "authorName" to author.fullName.ifBlank { "Dosti Member" }.take(80),
                    "text" to cleaned,
                    "backgroundStyle" to bgStyle,
                    "audience" to "PUBLIC",
                    "expiresAtMillis" to expiresAt,
                    "viewersCount" to 0L,
                    "archived" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun markStoryViewed(story: Story): Result<Unit> {
        val docRef = db.collection("stories").document(story.id)
        return try {
            requireUserId()
            docRef.update(mapOf("viewersCount" to (story.viewersCount + 1L))).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    // ---- Friends & Follows ----
    fun observeFriendRequests(uid: String): Flow<List<FriendRequest>> =
        db.collection("friend_requests")
            .whereArrayContains("participantUids", uid)
            .snapshots()
            .map { it.toObjects(FriendRequest::class.java, ServerTimestampBehavior.ESTIMATE) }
            .logFirestoreErrors(OperationType.LIST, "friend_requests", uid)

    fun observeMyFollows(uid: String): Flow<List<FollowEdge>> =
        db.collection("follows")
            .whereEqualTo("followerId", uid)
            .snapshots()
            .map { it.toObjects(FollowEdge::class.java, ServerTimestampBehavior.ESTIMATE) }
            .logFirestoreErrors(OperationType.LIST, "follows", uid)

    suspend fun sendFriendRequest(sender: UserProfile, target: UserProfile): Result<Unit> {
        val reqId = deterministicId("fr", sender.userId, target.userId)
        val docRef = db.collection("friend_requests").document(reqId)
        return try {
            val uid = requireUserId()
            check(uid == sender.userId)
            docRef.set(
                mapOf(
                    "senderId" to sender.userId,
                    "senderName" to sender.fullName.ifBlank { "Dosti Member" }.take(80),
                    "receiverId" to target.userId,
                    "receiverName" to target.fullName.ifBlank { "Dosti Member" }.take(80),
                    "participantUids" to listOf(sender.userId, target.userId).sorted(),
                    "status" to "PENDING",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            sendNotification(
                recipientId = target.userId,
                actorId = uid,
                actorName = sender.fullName,
                type = "FRIEND_REQUEST",
                targetId = reqId,
                text = "${sender.fullName} sent you a friend request",
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun respondToFriendRequest(request: FriendRequest, accept: Boolean, responderName: String): Result<Unit> {
        val docRef = db.collection("friend_requests").document(request.id)
        return try {
            val uid = requireUserId()
            docRef.update(
                mapOf(
                    "status" to if (accept) "ACCEPTED" else "REJECTED",
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            if (accept) {
                sendNotification(
                    recipientId = request.senderId,
                    actorId = uid,
                    actorName = responderName,
                    type = "FRIEND_ACCEPT",
                    targetId = request.id,
                    text = "$responderName accepted your friend request",
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun removeFriendEdge(requestId: String): Result<Unit> {
        val docRef = db.collection("friend_requests").document(requestId)
        return try {
            requireUserId()
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun toggleFollow(actor: UserProfile, target: UserProfile, currentlyFollowing: Boolean): Result<Unit> {
        val followId = deterministicId("flw", actor.userId, target.userId)
        val docRef = db.collection("follows").document(followId)
        return try {
            val uid = requireUserId()
            if (currentlyFollowing) {
                docRef.delete().await()
            } else {
                docRef.set(
                    mapOf(
                        "followerId" to uid,
                        "targetId" to target.userId,
                        "targetName" to target.fullName.ifBlank { "Member" }.take(80),
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
                sendNotification(
                    recipientId = target.userId,
                    actorId = uid,
                    actorName = actor.fullName,
                    type = "FOLLOW",
                    targetId = uid,
                    text = "${actor.fullName} started following you",
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    // ---- Groups, Pages, Events ----
    fun observePublicGroups(uid: String): Flow<List<CommunityGroup>> =
        db.collection("groups")
            .whereEqualTo("privacy", "PUBLIC")
            .limit(40)
            .snapshots()
            .map { it.toObjects(CommunityGroup::class.java, ServerTimestampBehavior.ESTIMATE) }
            .logFirestoreErrors(OperationType.LIST, "groups", uid)

    suspend fun createGroup(name: String, description: String, privacy: String, rules: String): Result<Unit> {
        val docRef = db.collection("groups").document()
        return try {
            val uid = requireUserId()
            docRef.set(
                mapOf(
                    "name" to name.trim().take(80),
                    "description" to description.trim().take(500),
                    "privacy" to privacy,
                    "creatorId" to uid,
                    "memberUids" to listOf(uid),
                    "membersCount" to 1L,
                    "rulesText" to rules.trim().take(500),
                    "bannerKey" to "group",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun toggleJoinGroup(group: CommunityGroup, uid: String): Result<Unit> {
        val docRef = db.collection("groups").document(group.id)
        return try {
            requireUserId()
            val members = if (uid in group.memberUids) {
                (group.memberUids - uid).ifEmpty { listOf(group.creatorId) }
            } else {
                (group.memberUids + uid).distinct().take(50)
            }
            docRef.update(
                mapOf(
                    "memberUids" to members,
                    "membersCount" to members.size.toLong().coerceAtLeast(1L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    fun observePublicPages(uid: String): Flow<List<DostiPage>> =
        db.collection("pages")
            .whereEqualTo("publicPage", true)
            .limit(40)
            .snapshots()
            .map { it.toObjects(DostiPage::class.java, ServerTimestampBehavior.ESTIMATE) }
            .logFirestoreErrors(OperationType.LIST, "pages", uid)

    suspend fun createPage(name: String, username: String, category: String, description: String): Result<Unit> {
        val docRef = db.collection("pages").document()
        return try {
            val uid = requireUserId()
            docRef.set(
                mapOf(
                    "name" to name.trim().take(80),
                    "username" to username.trim().replace(" ", "").take(40),
                    "category" to category.trim().ifBlank { "Community" }.take(50),
                    "description" to description.trim().take(500),
                    "ownerId" to uid,
                    "followerUids" to listOf(uid),
                    "followersCount" to 1L,
                    "verified" to false,
                    "publicPage" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun toggleFollowPage(page: DostiPage, uid: String): Result<Unit> {
        val docRef = db.collection("pages").document(page.id)
        return try {
            requireUserId()
            val updated = if (uid in page.followerUids) page.followerUids - uid else (page.followerUids + uid).distinct().take(50)
            docRef.update(
                mapOf(
                    "followerUids" to updated,
                    "followersCount" to updated.size.toLong(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    fun observePublicEvents(uid: String): Flow<List<CommunityEvent>> =
        db.collection("events")
            .whereEqualTo("publicEvent", true)
            .limit(40)
            .snapshots()
            .map { it.toObjects(CommunityEvent::class.java, ServerTimestampBehavior.ESTIMATE) }
            .logFirestoreErrors(OperationType.LIST, "events", uid)

    suspend fun createEvent(hostName: String, title: String, dateLabel: String, location: String, description: String): Result<Unit> {
        val docRef = db.collection("events").document()
        return try {
            val uid = requireUserId()
            docRef.set(
                mapOf(
                    "title" to title.trim().take(100),
                    "description" to description.trim().take(600),
                    "dateLabel" to dateLabel.trim().ifBlank { "Upcoming" }.take(80),
                    "location" to location.trim().take(120),
                    "hostId" to uid,
                    "hostName" to hostName.ifBlank { "Host" }.take(80),
                    "goingUids" to listOf(uid),
                    "interestedUids" to emptyList<String>(),
                    "publicEvent" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun rsvpEvent(event: CommunityEvent, uid: String, going: Boolean): Result<Unit> {
        val docRef = db.collection("events").document(event.id)
        return try {
            requireUserId()
            val goingList = if (going) {
                if (uid in event.goingUids) event.goingUids - uid else (event.goingUids + uid).distinct().take(50)
            } else {
                event.goingUids - uid
            }
            val interestedList = if (!going) {
                if (uid in event.interestedUids) event.interestedUids - uid else (event.interestedUids + uid).distinct().take(50)
            } else {
                event.interestedUids - uid
            }
            docRef.update(
                mapOf(
                    "goingUids" to goingList,
                    "interestedUids" to interestedList,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    // ---- Notifications ----
    fun observeNotifications(uid: String): Flow<List<AppNotification>> =
        db.collection("users").document(uid).collection("notifications")
            .snapshots()
            .map { snap ->
                snap.toObjects(AppNotification::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .logFirestoreErrors(OperationType.LIST, "users/$uid/notifications", uid)

    suspend fun markNotificationRead(uid: String, notifId: String): Result<Unit> {
        val docRef = db.collection("users").document(uid).collection("notifications").document(notifId)
        return try {
            check(requireUserId() == uid)
            docRef.update(mapOf("readFlag" to true)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    private suspend fun sendNotification(
        recipientId: String,
        actorId: String,
        actorName: String,
        type: String,
        targetId: String,
        text: String,
    ) {
        runCatching {
            db.collection("users").document(recipientId).collection("notifications").document()
                .set(
                    mapOf(
                        "recipientId" to recipientId,
                        "actorId" to actorId,
                        "actorName" to actorName.ifBlank { "Member" }.take(80),
                        "type" to type,
                        "targetId" to targetId.take(128),
                        "text" to text.take(200),
                        "readFlag" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
        }.onFailure { error ->
            if (error is CancellationException) throw error
            handleFirestoreError(error, OperationType.CREATE, "users/$recipientId/notifications")
        }
    }

    // ---- E2EE Messenger ----
    fun observeConversations(uid: String): Flow<List<Conversation>> =
        db.collection("conversations")
            .whereArrayContains("participantUids", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(Conversation::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.updatedAt?.seconds ?: 0L }
            }
            .logFirestoreErrors(OperationType.LIST, "conversations", uid)

    suspend fun getOrCreateConversation(self: UserProfile, peer: UserProfile): Result<String> {
        val convId = deterministicId("dm", self.userId, peer.userId)
        val docRef = db.collection("conversations").document(convId)
        return try {
            requireUserId()
            val snap = docRef.get().await()
            if (!snap.exists()) {
                docRef.set(
                    mapOf(
                        "participantUids" to listOf(self.userId, peer.userId).distinct().sorted().let {
                            if (it.size == 1) listOf(self.userId, "${self.userId}_vault") else it
                        },
                        "participantNames" to mapOf(
                            self.userId to self.fullName.ifBlank { "Me" },
                            peer.userId to peer.fullName.ifBlank { "Friend" },
                        ),
                        "lastCipherPreview" to "E2EE chat started",
                        "disappearingHours" to 0L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(convId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    fun observeMessages(uid: String, conversationId: String): Flow<List<EncryptedMessage>> =
        db.collection("conversations").document(conversationId).collection("messages")
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(EncryptedMessage::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
            }
            .logFirestoreErrors(OperationType.LIST, "conversations/$conversationId/messages", uid)

    suspend fun sendEncryptedMessage(
        conversation: Conversation,
        envelope: EncryptedEnvelope,
        messageType: String = "TEXT",
    ): Result<Unit> {
        val convRef = db.collection("conversations").document(conversation.id)
        val msgRef = convRef.collection("messages").document()
        return try {
            val uid = requireUserId()
            msgRef.set(
                mapOf(
                    "senderId" to uid,
                    "memberUids" to conversation.participantUids,
                    "ciphertextBase64" to envelope.ciphertextBase64,
                    "ivBase64" to envelope.ivBase64,
                    "senderPublicKeyBase64" to envelope.senderPublicKeyBase64,
                    "encryptionScheme" to envelope.scheme,
                    "messageType" to messageType,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            convRef.update(
                mapOf(
                    "lastCipherPreview" to "🔒 Encrypted message",
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, msgRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateDisappearingTimer(conversationId: String, hours: Long): Result<Unit> {
        val convRef = db.collection("conversations").document(conversationId)
        return try {
            requireUserId()
            convRef.update(
                mapOf(
                    "disappearingHours" to hours,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, convRef.path)
            Result.failure(e)
        }
    }

    suspend fun reactToMessage(conversationId: String, messageId: String, emoji: String): Result<Unit> {
        val msgRef = db.collection("conversations").document(conversationId).collection("messages").document(messageId)
        return try {
            requireUserId()
            msgRef.update(mapOf("reactionEmoji" to emoji.take(16))).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, msgRef.path)
            Result.failure(e)
        }
    }

    // ---- Reports & Admin Moderation ----
    suspend fun submitReport(targetType: String, targetId: String, reason: String): Result<Unit> {
        val docRef = db.collection("reports").document()
        return try {
            val uid = requireUserId()
            docRef.set(
                mapOf(
                    "reporterId" to uid,
                    "targetType" to targetType,
                    "targetId" to targetId.take(128),
                    "reason" to reason.trim().ifBlank { "Community guideline concern" }.take(400),
                    "status" to "OPEN",
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    fun observeReportsForAdmin(uid: String): Flow<List<SafetyReport>> =
        db.collection("reports")
            .snapshots()
            .map { snap ->
                snap.toObjects(SafetyReport::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .logFirestoreErrors(OperationType.LIST, "reports", uid)

    suspend fun resolveReport(reportId: String, status: String): Result<Unit> {
        val docRef = db.collection("reports").document(reportId)
        return try {
            requireUserId()
            docRef.update(mapOf("status" to status)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }
}
