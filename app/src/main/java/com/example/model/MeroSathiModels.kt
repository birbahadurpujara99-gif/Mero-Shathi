package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
  data object Loading : UiState<Nothing>
  data class Success<T>(val data: T) : UiState<T>
  data class Error(val message: String) : UiState<Nothing>
}

object AdminConfig {
  const val OWNER_ADMIN_EMAIL = "birbahadurpujara99@gmail.com"
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
  @DocumentId val uidKey: String = "",
  val uid: String = "",
  val displayName: String = "",
  val username: String = "",
  val bio: String = "",
  val location: String = "",
  val workplace: String = "",
  val avatarUrl: String = "",
  val coverUrl: String = "",
  val verified: Boolean = false,
  val suspended: Boolean = false,
  val discoverable: Boolean = true,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PrivateUserInfo(
  @DocumentId val docId: String = "",
  val uid: String = "",
  val email: String = "",
  val phone: String = "",
  val verificationStatus: String = "none",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Post(
  @DocumentId val id: String = "",
  val authorId: String = "",
  val authorName: String = "",
  val authorAvatarUrl: String = "",
  val authorVerified: Boolean = false,
  val content: String = "",
  val mediaType: String = "text",
  val mediaUrl: String = "",
  val videoCaption: String = "",
  val visibility: String = "public",
  val originalPostId: String = "",
  val originalAuthorName: String = "",
  val originalContent: String = "",
  val originalMediaUrl: String = "",
  val likesCount: Long = 0L,
  val commentsCount: Long = 0L,
  val sharesCount: Long = 0L,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PostLike(
  @DocumentId val id: String = "",
  val userId: String = "",
  val postId: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Comment(
  @DocumentId val id: String = "",
  val postId: String = "",
  val authorId: String = "",
  val authorName: String = "",
  val authorAvatarUrl: String = "",
  val authorVerified: Boolean = false,
  val text: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class FriendRequest(
  @DocumentId val id: String = "",
  val fromUid: String = "",
  val fromName: String = "",
  val fromAvatarUrl: String = "",
  val toUid: String = "",
  val toName: String = "",
  val toAvatarUrl: String = "",
  val participants: List<String> = emptyList(),
  val status: String = "pending",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Follow(
  @DocumentId val id: String = "",
  val followerUid: String = "",
  val followingUid: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Conversation(
  @DocumentId val id: String = "",
  val participants: List<String> = emptyList(),
  val participantNames: Map<String, String> = emptyMap(),
  val participantAvatars: Map<String, String> = emptyMap(),
  val lastMessage: String = "",
  val lastSenderId: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Message(
  @DocumentId val id: String = "",
  val conversationId: String = "",
  val senderId: String = "",
  val senderName: String = "",
  val participants: List<String> = emptyList(),
  val text: String = "",
  val mediaUrl: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class NotificationItem(
  @DocumentId val id: String = "",
  val recipientUid: String = "",
  val actorUid: String = "",
  val actorName: String = "",
  val actorAvatarUrl: String = "",
  val type: String = "like",
  val title: String = "",
  val body: String = "",
  val targetId: String = "",
  val read: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class VerificationApplication(
  @DocumentId val id: String = "",
  val applicantUid: String = "",
  val applicantName: String = "",
  val applicantAvatarUrl: String = "",
  val category: String = "Creator",
  val fullName: String = "",
  val documentType: String = "National ID",
  val documentNumberMasked: String = "",
  val documentImageData: String = "",
  val reason: String = "",
  val status: String = "pending",
  val reviewNote: String = "",
  val reviewedBy: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ContentReport(
  @DocumentId val id: String = "",
  val reporterUid: String = "",
  val reporterName: String = "",
  val targetType: String = "post",
  val targetId: String = "",
  val targetSummary: String = "",
  val reason: String = "",
  val status: String = "open",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AppSettings(
  @DocumentId val id: String = "global",
  val appBanner: String = "",
  val verificationOpen: Boolean = true,
  val allowMediaPosts: Boolean = true,
  val maintenanceNotice: String = "",
  val updatedBy: String = "",
  @ServerTimestamp val updatedAt: Timestamp? = null,
)
