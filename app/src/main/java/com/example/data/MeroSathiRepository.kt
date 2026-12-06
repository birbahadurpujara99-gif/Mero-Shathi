package com.example.data

import android.content.Context
import android.util.Log
import com.example.R
import com.example.model.AdminConfig
import com.example.model.AppSettings
import com.example.model.Comment
import com.example.model.ContentReport
import com.example.model.Conversation
import com.example.model.Follow
import com.example.model.FriendRequest
import com.example.model.Message
import com.example.model.NotificationItem
import com.example.model.Post
import com.example.model.PostLike
import com.example.model.PrivateUserInfo
import com.example.model.UserProfile
import com.example.model.VerificationApplication
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class MeroSathiRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth,
) {
  constructor(context: Context) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id)
    )
  )

  private fun requireUserId(): String {
    return auth.currentUser?.uid
      ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
  }

  private fun <T> Flow<T>.logFirestoreErrors(uid: String, op: OperationType, path: String): Flow<T> =
    catch { error ->
      val firestoreError =
        generateSequence(error) { it.cause }
          .filterIsInstance<FirebaseFirestoreException>()
          .firstOrNull()
      if (firestoreError == null && error is CancellationException) throw error
      val exceptionToLog = firestoreError ?: (error as? Exception)
      if (exceptionToLog != null && auth.currentUser?.uid == uid) {
        handleFirestoreError(exceptionToLog, op, path)
      }
      throw error
    }

  suspend fun ensureUserInitialized(user: FirebaseUser): Result<Boolean> {
    val uid = user.uid
    val userPath = "users/$uid"
    return try {
      val userRef = db.collection("users").document(uid)
      val userSnap = userRef.get().await()
      if (!userSnap.exists()) {
        val rawName = user.displayName?.takeIf { it.isNotBlank() } ?: "Mero Sathi Member"
        val cleanName = rawName.take(80)
        val rawHandle =
          (user.email?.substringBefore('@') ?: cleanName.lowercase().replace(Regex("[^a-z0-9_]"), ""))
            .ifBlank { "user_${uid.take(6)}" }
            .take(40)
            .let { if (it.length < 2) "${it}_ms" else it }
        val payload =
          mapOf(
            "uid" to uid,
            "displayName" to cleanName,
            "username" to rawHandle,
            "bio" to "Connecting with friends on Mero Sathi",
            "avatarUrl" to (user.photoUrl?.toString()?.take(260000) ?: ""),
            "coverUrl" to "",
            "verified" to false,
            "suspended" to false,
            "discoverable" to true,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        userRef.set(payload).await()
      }

      val privateRef = userRef.collection("private").document("info")
      val privateSnap = privateRef.get().await()
      if (!privateSnap.exists()) {
        val privatePayload =
          mapOf(
            "uid" to uid,
            "email" to (user.email ?: "").take(120),
            "verificationStatus" to "none",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        privateRef.set(privatePayload).await()
      }

      val isEmailAdmin =
        user.isEmailVerified &&
          user.email?.equals(AdminConfig.OWNER_ADMIN_EMAIL, ignoreCase = true) == true
      val isDocAdmin =
        runCatching { db.collection("admins").document(uid).get().await().exists() }.getOrDefault(false)
      Result.success(isEmailAdmin || isDocAdmin)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, userPath)
      Result.failure(e)
    }
  }

  fun observeCurrentUser(uid: String): Flow<UserProfile?> = flow {
    if (uid.isBlank()) {
      emit(null)
      return@flow
    }
    emitAll(
      db.collection("users")
        .document(uid)
        .snapshots()
        .map { snap -> snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .logFirestoreErrors(uid, OperationType.GET, "users/$uid")
    )
  }

  fun observePrivateInfo(uid: String): Flow<PrivateUserInfo?> = flow {
    if (uid.isBlank()) {
      emit(null)
      return@flow
    }
    emitAll(
      db.collection("users")
        .document(uid)
        .collection("private")
        .document("info")
        .snapshots()
        .map { snap -> snap.toObject(PrivateUserInfo::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .logFirestoreErrors(uid, OperationType.GET, "users/$uid/private/info")
    )
  }

  fun observeUsers(uid: String, isAdmin: Boolean): Flow<List<UserProfile>> = flow {
    if (uid.isBlank()) {
      emit(emptyList())
      return@flow
    }
    val query =
      if (isAdmin) {
        db.collection("users")
      } else {
        db.collection("users").whereEqualTo("discoverable", true)
      }
    emitAll(
      query
        .snapshots()
        .map { snap ->
          snap
            .toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }
        .logFirestoreErrors(uid, OperationType.LIST, "users")
    )
  }

  fun observeFeedPosts(uid: String, isAdmin: Boolean): Flow<List<Post>> = flow {
    if (uid.isBlank()) {
      emit(emptyList())
      return@flow
    }
    val query =
      if (isAdmin) {
        db.collection("posts")
      } else {
        db.collection("posts").whereEqualTo("visibility", "public")
      }
    emitAll(
      query
        .snapshots()
        .map { snap ->
          snap
            .toObjects(Post::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }
        .logFirestoreErrors(uid, OperationType.LIST, "posts")
    )
  }

  fun observeUserPosts(targetUid: String, currentUid: String): Flow<List<Post>> = flow {
    if (currentUid.isBlank() || targetUid.isBlank()) {
      emit(emptyList())
      return@flow
    }
    val query =
      if (targetUid == currentUid) {
        db.collection("posts").whereEqualTo("authorId", targetUid)
      } else {
        db.collection("posts")
          .whereEqualTo("authorId", targetUid)
          .whereEqualTo("visibility", "public")
      }
    emitAll(
      query
        .snapshots()
        .map { snap ->
          snap
            .toObjects(Post::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }
        .logFirestoreErrors(currentUid, OperationType.LIST, "posts")
    )
  }

  fun observePostLikes(postId: String): Flow<List<PostLike>> = flow {
    val uid = auth.currentUser?.uid ?: return@flow
    if (postId.isBlank()) {
      emit(emptyList())
      return@flow
    }
    emitAll(
      db.collection("posts")
        .document(postId)
        .collection("likes")
        .whereEqualTo("postId", postId)
        .snapshots()
        .map { snap ->
          snap.toObjects(PostLike::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
        .logFirestoreErrors(uid, OperationType.LIST, "posts/$postId/likes")
    )
  }

  fun observePostComments(postId: String): Flow<List<Comment>> = flow {
    val uid = auth.currentUser?.uid ?: return@flow
    if (postId.isBlank()) {
      emit(emptyList())
      return@flow
    }
    emitAll(
      db.collection("posts")
        .document(postId)
        .collection("comments")
        .whereEqualTo("postId", postId)
        .snapshots()
        .map { snap ->
          snap
            .toObjects(Comment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedBy { it.createdAt ?: Timestamp(0, 0) }
        }
        .logFirestoreErrors(uid, OperationType.LIST, "posts/$postId/comments")
    )
  }

  fun observeFriendRequests(uid: String): Flow<List<FriendRequest>> = flow {
    if (uid.isBlank()) {
      emit(emptyList())
      return@flow
    }
    emitAll(
      db.collection("friend_requests")
        .whereArrayContains("participants", uid)
        .snapshots()
        .map { snap ->
          snap
            .toObjects(FriendRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
        }
        .logFirestoreErrors(uid, OperationType.LIST, "friend_requests")
    )
  }

  fun observeFollowing(uid: String): Flow<List<Follow>> = flow {
    if (uid.isBlank()) {
      emit(emptyList())
      return@flow
    }
    emitAll(
      db.collection("follows")
        .whereEqualTo("followerUid", uid)
        .snapshots()
        .map { snap ->
          snap.toObjects(Follow::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
        .logFirestoreErrors(uid, OperationType.LIST, "follows")
    )
  }

  fun observeFollowers(uid: String): Flow<List<Follow>> = flow {
    if (uid.isBlank()) {
      emit(emptyList())
      return@flow
    }
    emitAll(
      db.collection("follows")
        .whereEqualTo("followingUid", uid)
        .snapshots()
        .map { snap ->
          snap.toObjects(Follow::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
        .logFirestoreErrors(uid, OperationType.LIST, "follows")
    )
  }

  fun observeConversations(uid: String): Flow<List<Conversation>> = flow {
    if (uid.isBlank()) {
      emit(emptyList())
      return@flow
    }
    emitAll(
      db.collection("conversations")
        .whereArrayContains("participants", uid)
        .snapshots()
        .map { snap ->
          snap
            .toObjects(Conversation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
        }
        .logFirestoreErrors(uid, OperationType.LIST, "conversations")
    )
  }

  fun observeMessages(conversationId: String, uid: String): Flow<List<Message>> = flow {
    if (uid.isBlank() || conversationId.isBlank()) {
      emit(emptyList())
      return@flow
    }
    emitAll(
      db.collection("conversations")
        .document(conversationId)
        .collection("messages")
        .whereArrayContains("participants", uid)
        .snapshots()
        .map { snap ->
          snap
            .toObjects(Message::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedBy { it.createdAt ?: Timestamp(0, 0) }
        }
        .logFirestoreErrors(uid, OperationType.LIST, "conversations/$conversationId/messages")
    )
  }

  fun observeNotifications(uid: String): Flow<List<NotificationItem>> = flow {
    if (uid.isBlank()) {
      emit(emptyList())
      return@flow
    }
    emitAll(
      db.collection("users")
        .document(uid)
        .collection("notifications")
        .snapshots()
        .map { snap ->
          snap
            .toObjects(NotificationItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }
        .logFirestoreErrors(uid, OperationType.LIST, "users/$uid/notifications")
    )
  }

  fun observeVerificationApplications(uid: String, isAdmin: Boolean): Flow<List<VerificationApplication>> = flow {
    if (uid.isBlank()) {
      emit(emptyList())
      return@flow
    }
    val query =
      if (isAdmin) {
        db.collection("verification_applications")
      } else {
        db.collection("verification_applications").whereEqualTo("applicantUid", uid)
      }
    emitAll(
      query
        .snapshots()
        .map { snap ->
          snap
            .toObjects(VerificationApplication::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }
        .logFirestoreErrors(uid, OperationType.LIST, "verification_applications")
    )
  }

  fun observeReports(uid: String, isAdmin: Boolean): Flow<List<ContentReport>> = flow {
    if (uid.isBlank()) {
      emit(emptyList())
      return@flow
    }
    val query =
      if (isAdmin) {
        db.collection("reports")
      } else {
        db.collection("reports").whereEqualTo("reporterUid", uid)
      }
    emitAll(
      query
        .snapshots()
        .map { snap ->
          snap
            .toObjects(ContentReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }
        .logFirestoreErrors(uid, OperationType.LIST, "reports")
    )
  }

  fun observeAppSettings(uid: String): Flow<AppSettings> = flow {
    if (uid.isBlank()) {
      emit(AppSettings())
      return@flow
    }
    emitAll(
      db.collection("app_settings")
        .document("global")
        .snapshots()
        .map { snap ->
          snap.toObject(AppSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            ?: AppSettings()
        }
        .logFirestoreErrors(uid, OperationType.GET, "app_settings/global")
    )
  }

  suspend fun updateUserProfile(
    displayName: String,
    username: String,
    bio: String,
    location: String,
    workplace: String,
    avatarUrl: String?,
    coverUrl: String?,
  ): Result<Unit> {
    var docPath = "users"
    return try {
      val uid = requireUserId()
      docPath = "users/$uid"
      val cleanName = displayName.trim().take(80)
      val cleanHandle = username.trim().replace(" ", "_").take(40)
      require(cleanName.isNotEmpty()) { "Display name cannot be empty" }
      require(cleanHandle.length >= 2) { "Username must be at least 2 characters" }
      val updates =
        mutableMapOf<String, Any>(
          "displayName" to cleanName,
          "username" to cleanHandle,
          "bio" to bio.trim().take(300),
          "location" to location.trim().take(80),
          "workplace" to workplace.trim().take(80),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      if (avatarUrl != null) updates["avatarUrl"] = avatarUrl.take(260_000)
      if (coverUrl != null) updates["coverUrl"] = coverUrl.take(260_000)
      db.collection("users").document(uid).update(updates).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun createPost(
    author: UserProfile,
    content: String,
    mediaType: String,
    mediaUrl: String?,
    videoCaption: String?,
    visibility: String = "public",
  ): Result<Unit> {
    var docPath = "posts"
    return try {
      val uid = requireUserId()
      check(uid == author.uid) { "Authenticated user mismatch" }
      require(!author.suspended) { "Your account is currently suspended from posting." }
      val trimmedContent = content.trim().take(3000)
      val trimmedMedia = mediaUrl?.trim()?.take(280_000)
      require(trimmedContent.isNotEmpty() || !trimmedMedia.isNullOrEmpty()) {
        "Write something or attach a photo/video before posting."
      }
      val docRef = db.collection("posts").document()
      docPath = docRef.path
      val payload =
        mutableMapOf<String, Any>(
          "authorId" to uid,
          "authorName" to author.displayName.ifBlank { "Member" }.take(80),
          "authorAvatarUrl" to author.avatarUrl.take(260_000),
          "authorVerified" to author.verified,
          "content" to trimmedContent,
          "mediaType" to (if (mediaType in listOf("text", "photo", "video", "repost")) mediaType else "text"),
          "visibility" to (if (visibility in listOf("public", "friends")) visibility else "public"),
          "likesCount" to 0L,
          "commentsCount" to 0L,
          "sharesCount" to 0L,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      if (!trimmedMedia.isNullOrEmpty()) payload["mediaUrl"] = trimmedMedia
      if (!videoCaption.isNullOrBlank()) payload["videoCaption"] = videoCaption.trim().take(300)
      docRef.set(payload).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun repost(
    originalPost: Post,
    commentary: String,
    actor: UserProfile,
  ): Result<Unit> {
    var docPath = "posts"
    return try {
      val uid = requireUserId()
      require(!actor.suspended) { "Your account is currently suspended." }
      val newRef = db.collection("posts").document()
      docPath = newRef.path
      val origRef = db.collection("posts").document(originalPost.id)

      val payload =
        mutableMapOf<String, Any>(
          "authorId" to uid,
          "authorName" to actor.displayName.ifBlank { "Member" }.take(80),
          "authorAvatarUrl" to actor.avatarUrl.take(260_000),
          "authorVerified" to actor.verified,
          "content" to commentary.trim().take(3000),
          "mediaType" to "repost",
          "visibility" to "public",
          "originalPostId" to originalPost.id.take(128),
          "originalAuthorName" to originalPost.authorName.take(80),
          "originalContent" to originalPost.content.take(3000),
          "likesCount" to 0L,
          "commentsCount" to 0L,
          "sharesCount" to 0L,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      if (originalPost.mediaUrl.isNotBlank()) {
        payload["originalMediaUrl"] = originalPost.mediaUrl.take(280_000)
      }

      db.runBatch { batch ->
        batch.set(newRef, payload)
        batch.update(
          origRef,
          mapOf("sharesCount" to FieldValue.increment(1L), "updatedAt" to FieldValue.serverTimestamp()),
        )
      }.await()

      if (originalPost.authorId != uid) {
        sendNotification(
          recipientUid = originalPost.authorId,
          actor = actor,
          type = "repost",
          title = "Post Reposted",
          body = "${actor.displayName} reposted your update",
          targetId = originalPost.id,
        )
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  suspend fun recordExternalShare(postId: String): Result<Unit> {
    val path = "posts/$postId"
    return try {
      requireUserId()
      db.collection("posts")
        .document(postId)
        .update(
          mapOf("sharesCount" to FieldValue.increment(1L), "updatedAt" to FieldValue.serverTimestamp())
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun fetchUserLikedPostIds(postIds: List<String>, uid: String): Set<String> {
    if (uid.isBlank() || postIds.isEmpty()) return emptySet()
    val liked = mutableSetOf<String>()
    for (postId in postIds.take(40)) {
      runCatching {
        val snap = db.collection("posts").document(postId).collection("likes").document(uid).get().await()
        if (snap.exists()) liked.add(postId)
      }
    }
    return liked
  }

  suspend fun toggleLike(post: Post, actor: UserProfile): Result<Boolean> {
    val path = "posts/${post.id}/likes"
    return try {
      val uid = requireUserId()
      val postRef = db.collection("posts").document(post.id)
      val likeRef = postRef.collection("likes").document(uid)
      val existing = likeRef.get().await()
      val nowLiked = !existing.exists()
      db.runBatch { batch ->
        if (nowLiked) {
          batch.set(
            likeRef,
            mapOf(
              "userId" to uid,
              "postId" to post.id,
              "createdAt" to FieldValue.serverTimestamp(),
            ),
          )
          batch.update(
            postRef,
            mapOf(
              "likesCount" to FieldValue.increment(1L),
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
        } else {
          batch.delete(likeRef)
          if (post.likesCount > 0L) {
            batch.update(
              postRef,
              mapOf(
                "likesCount" to FieldValue.increment(-1L),
                "updatedAt" to FieldValue.serverTimestamp(),
              ),
            )
          }
        }
      }.await()

      if (nowLiked && post.authorId != uid) {
        sendNotification(
          recipientUid = post.authorId,
          actor = actor,
          type = "like",
          title = "New Like",
          body = "${actor.displayName} liked your post",
          targetId = post.id,
        )
      }
      Result.success(nowLiked)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun addComment(post: Post, text: String, actor: UserProfile): Result<Unit> {
    val path = "posts/${post.id}/comments"
    return try {
      val uid = requireUserId()
      val clean = text.trim().take(1000)
      require(clean.isNotEmpty()) { "Comment cannot be empty" }
      val postRef = db.collection("posts").document(post.id)
      val commentRef = postRef.collection("comments").document()
      val payload =
        mapOf(
          "postId" to post.id,
          "authorId" to uid,
          "authorName" to actor.displayName.ifBlank { "Member" }.take(80),
          "authorAvatarUrl" to actor.avatarUrl.take(260_000),
          "authorVerified" to actor.verified,
          "text" to clean,
          "createdAt" to FieldValue.serverTimestamp(),
        )
      db.runBatch { batch ->
        batch.set(commentRef, payload)
        batch.update(
          postRef,
          mapOf(
            "commentsCount" to FieldValue.increment(1L),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
      }.await()

      if (post.authorId != uid) {
        sendNotification(
          recipientUid = post.authorId,
          actor = actor,
          type = "comment",
          title = "New Comment",
          body = "${actor.displayName} commented: ${clean.take(60)}",
          targetId = post.id,
        )
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun deletePost(postId: String): Result<Unit> {
    val path = "posts/$postId"
    return try {
      requireUserId()
      db.collection("posts").document(postId).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  suspend fun sendFriendRequest(actor: UserProfile, target: UserProfile): Result<Unit> {
    val uid = requireUserId()
    val sorted = listOf(uid, target.uid).sorted()
    val reqId = "${sorted[0]}_${sorted[1]}"
    val path = "friend_requests/$reqId"
    return try {
      val docRef = db.collection("friend_requests").document(reqId)
      val existing = docRef.get().await()
      if (existing.exists()) {
        val status = existing.getString("status")
        if (status == "accepted" || status == "pending") {
          return Result.success(Unit)
        }
        docRef.delete().await()
      }
      val payload =
        mapOf(
          "fromUid" to uid,
          "fromName" to actor.displayName.ifBlank { "Member" }.take(80),
          "fromAvatarUrl" to actor.avatarUrl.take(260_000),
          "toUid" to target.uid,
          "toName" to target.displayName.ifBlank { "Member" }.take(80),
          "toAvatarUrl" to target.avatarUrl.take(260_000),
          "participants" to listOf(uid, target.uid),
          "status" to "pending",
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      docRef.set(payload).await()
      sendNotification(
        recipientUid = target.uid,
        actor = actor,
        type = "friend_request",
        title = "New Friend Request",
        body = "${actor.displayName} sent you a friend request",
        targetId = reqId,
      )
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun respondFriendRequest(
    request: FriendRequest,
    accept: Boolean,
    actor: UserProfile,
  ): Result<Unit> {
    val path = "friend_requests/${request.id}"
    return try {
      val uid = requireUserId()
      check(request.toUid == uid) { "Only recipient can respond to friend request" }
      val status = if (accept) "accepted" else "rejected"
      db.collection("friend_requests")
        .document(request.id)
        .update(mapOf("status" to status, "updatedAt" to FieldValue.serverTimestamp()))
        .await()
      if (accept) {
        sendNotification(
          recipientUid = request.fromUid,
          actor = actor,
          type = "friend_accepted",
          title = "Friend Request Accepted",
          body = "${actor.displayName} accepted your friend request",
          targetId = request.id,
        )
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun removeFriendOrCancel(requestId: String): Result<Unit> {
    val path = "friend_requests/$requestId"
    return try {
      requireUserId()
      db.collection("friend_requests").document(requestId).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  suspend fun toggleFollow(actor: UserProfile, target: UserProfile, isCurrentlyFollowing: Boolean): Result<Unit> {
    val uid = requireUserId()
    val followId = "${uid}_${target.uid}"
    val path = "follows/$followId"
    return try {
      val ref = db.collection("follows").document(followId)
      if (isCurrentlyFollowing) {
        ref.delete().await()
      } else {
        ref
          .set(
            mapOf(
              "followerUid" to uid,
              "followingUid" to target.uid,
              "createdAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
        sendNotification(
          recipientUid = target.uid,
          actor = actor,
          type = "follow",
          title = "New Follower",
          body = "${actor.displayName} started following you",
          targetId = uid,
        )
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun openOrCreateConversation(actor: UserProfile, target: UserProfile): Result<String> {
    val uid = requireUserId()
    val participants = listOf(uid, target.uid).sorted()
    val convId = "${participants[0]}_${participants[1]}"
    val path = "conversations/$convId"
    return try {
      val ref = db.collection("conversations").document(convId)
      val snap = ref.get().await()
      if (!snap.exists()) {
        val payload =
          mapOf(
            "participants" to participants,
            "participantNames" to mapOf(uid to actor.displayName, target.uid to target.displayName),
            "participantAvatars" to mapOf(uid to actor.avatarUrl, target.uid to target.avatarUrl),
            "lastMessage" to "",
            "lastSenderId" to uid,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ref.set(payload).await()
      }
      Result.success(convId)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun sendMessage(
    conversation: Conversation,
    actor: UserProfile,
    text: String,
    mediaUrl: String? = null,
  ): Result<Unit> {
    val path = "conversations/${conversation.id}/messages"
    return try {
      val uid = requireUserId()
      val clean = text.trim().take(2000)
      require(clean.isNotEmpty()) { "Message cannot be empty" }
      val convRef = db.collection("conversations").document(conversation.id)
      val msgRef = convRef.collection("messages").document()
      val msgPayload =
        mutableMapOf<String, Any>(
          "conversationId" to conversation.id,
          "senderId" to uid,
          "senderName" to actor.displayName.ifBlank { "Member" }.take(80),
          "participants" to conversation.participants,
          "text" to clean,
          "createdAt" to FieldValue.serverTimestamp(),
        )
      if (!mediaUrl.isNullOrBlank()) {
        msgPayload["mediaUrl"] = mediaUrl.take(260_000)
      }
      val updatedNames = conversation.participantNames.toMutableMap().apply { put(uid, actor.displayName) }
      val updatedAvatars = conversation.participantAvatars.toMutableMap().apply { put(uid, actor.avatarUrl) }
      db.runBatch { batch ->
        batch.set(msgRef, msgPayload)
        batch.update(
          convRef,
          mapOf(
            "lastMessage" to clean.take(500),
            "lastSenderId" to uid,
            "participantNames" to updatedNames,
            "participantAvatars" to updatedAvatars,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
      }.await()

      val peerUid = conversation.participants.firstOrNull { it != uid }
      if (!peerUid.isNullOrBlank()) {
        sendNotification(
          recipientUid = peerUid,
          actor = actor,
          type = "message",
          title = "Message from ${actor.displayName}",
          body = clean.take(120),
          targetId = conversation.id,
        )
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun markNotificationRead(notificationId: String): Result<Unit> {
    val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
    val path = "users/$uid/notifications/$notificationId"
    return try {
      db.collection("users")
        .document(uid)
        .collection("notifications")
        .document(notificationId)
        .update(mapOf("read" to true))
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun markAllNotificationsRead(notifications: List<NotificationItem>): Result<Unit> {
    val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
    val path = "users/$uid/notifications"
    return try {
      val unread = notifications.filter { !it.read }
      if (unread.isEmpty()) return Result.success(Unit)
      db.runBatch { batch ->
        unread.forEach { item ->
          val ref = db.collection("users").document(uid).collection("notifications").document(item.id)
          batch.update(ref, mapOf("read" to true))
        }
      }.await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun submitVerificationApplication(
    actor: UserProfile,
    category: String,
    fullName: String,
    documentType: String,
    documentNumberMasked: String,
    documentImageData: String,
    reason: String,
  ): Result<Unit> {
    var docPath = "verification_applications"
    return try {
      val uid = requireUserId()
      require(fullName.trim().length >= 2) { "Full legal name is required" }
      require(documentNumberMasked.trim().length >= 2) { "Document ID number is required" }
      require(documentImageData.length >= 10) { "Please upload a verification document image" }
      require(reason.trim().length >= 10) { "Please describe why your account should be verified (min 10 chars)" }

      val docRef = db.collection("verification_applications").document()
      docPath = docRef.path
      val payload =
        mapOf(
          "applicantUid" to uid,
          "applicantName" to actor.displayName.ifBlank { "Member" }.take(80),
          "applicantAvatarUrl" to actor.avatarUrl.take(260_000),
          "category" to category.trim().take(60),
          "fullName" to fullName.trim().take(100),
          "documentType" to documentType.trim().take(60),
          "documentNumberMasked" to documentNumberMasked.trim().take(40),
          "documentImageData" to documentImageData.take(280_000),
          "reason" to reason.trim().take(600),
          "status" to "pending",
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      docRef.set(payload).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun reviewVerificationApplication(
    application: VerificationApplication,
    approve: Boolean,
    reviewNote: String,
    adminProfile: UserProfile,
  ): Result<Unit> {
    val path = "verification_applications/${application.id}"
    return try {
      val adminUid = requireUserId()
      val appRef = db.collection("verification_applications").document(application.id)
      val userRef = db.collection("users").document(application.applicantUid)
      val status = if (approve) "approved" else "rejected"

      db.runBatch { batch ->
        batch.update(
          appRef,
          mapOf(
            "status" to status,
            "reviewedBy" to adminUid,
            "reviewNote" to reviewNote.trim().ifBlank { if (approve) "Approved by Admin" else "Rejected by Admin" }.take(300),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
        batch.update(
          userRef,
          mapOf(
            "verified" to approve,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
      }.await()

      sendNotification(
        recipientUid = application.applicantUid,
        actor = adminProfile,
        type = "verification",
        title = if (approve) "Blue Badge Approved!" else "Verification Update",
        body = if (approve) "Congratulations! Your Mero Sathi verified blue badge is now active." else "Your verification request was reviewed: ${reviewNote.ifBlank { "Please re-submit clearer documentation." }}",
        targetId = application.id,
      )
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun adminSetUserVerified(targetUid: String, verified: Boolean): Result<Unit> {
    val path = "users/$targetUid"
    return try {
      requireUserId()
      db.collection("users")
        .document(targetUid)
        .update(mapOf("verified" to verified, "updatedAt" to FieldValue.serverTimestamp()))
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun adminSetUserSuspended(targetUid: String, suspended: Boolean): Result<Unit> {
    val path = "users/$targetUid"
    return try {
      requireUserId()
      db.collection("users")
        .document(targetUid)
        .update(mapOf("suspended" to suspended, "updatedAt" to FieldValue.serverTimestamp()))
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun submitReport(
    actor: UserProfile,
    targetType: String,
    targetId: String,
    targetSummary: String,
    reason: String,
  ): Result<Unit> {
    var path = "reports"
    return try {
      val uid = requireUserId()
      val cleanReason = reason.trim().take(400)
      require(cleanReason.length >= 3) { "Please explain why you are reporting this." }
      val ref = db.collection("reports").document()
      path = ref.path
      ref
        .set(
          mapOf(
            "reporterUid" to uid,
            "reporterName" to actor.displayName.ifBlank { "Member" }.take(80),
            "targetType" to targetType,
            "targetId" to targetId.take(128),
            "targetSummary" to targetSummary.take(200),
            "reason" to cleanReason,
            "status" to "open",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun adminUpdateReportStatus(reportId: String, status: String): Result<Unit> {
    val path = "reports/$reportId"
    return try {
      requireUserId()
      db.collection("reports")
        .document(reportId)
        .update(mapOf("status" to status, "updatedAt" to FieldValue.serverTimestamp()))
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun adminSaveAppSettings(
    appBanner: String,
    verificationOpen: Boolean,
    allowMediaPosts: Boolean,
    maintenanceNotice: String,
  ): Result<Unit> {
    val path = "app_settings/global"
    return try {
      val uid = requireUserId()
      db.collection("app_settings")
        .document("global")
        .set(
          mapOf(
            "appBanner" to appBanner.trim().take(200),
            "verificationOpen" to verificationOpen,
            "allowMediaPosts" to allowMediaPosts,
            "maintenanceNotice" to maintenanceNotice.trim().take(200),
            "updatedBy" to uid,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  private suspend fun sendNotification(
    recipientUid: String,
    actor: UserProfile,
    type: String,
    title: String,
    body: String,
    targetId: String,
  ) {
    val uid = auth.currentUser?.uid ?: return
    if (recipientUid.isBlank() || recipientUid == uid) return
    val path = "users/$recipientUid/notifications"
    try {
      val ref = db.collection("users").document(recipientUid).collection("notifications").document()
      ref
        .set(
          mapOf(
            "recipientUid" to recipientUid,
            "actorUid" to uid,
            "actorName" to actor.displayName.ifBlank { "Member" }.take(80),
            "actorAvatarUrl" to actor.avatarUrl.take(260_000),
            "type" to type,
            "title" to title.take(120),
            "body" to body.take(300),
            "targetId" to targetId.take(128),
            "read" to false,
            "createdAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.w("MeroSathiRepo", "Notification skipped: ${e.message}")
      handleFirestoreError(e, OperationType.CREATE, path)
    }
  }
}
