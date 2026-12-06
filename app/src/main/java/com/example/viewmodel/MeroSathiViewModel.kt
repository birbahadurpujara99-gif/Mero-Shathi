package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.MeroSathiRepository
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
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.model.VerificationApplication
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class MeroSathiViewModel(
  private val repository: MeroSathiRepository,
  val currentUserId: String,
) : ViewModel() {

  private val _isAdmin = MutableStateFlow(false)
  val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

  private val _feedbackMessage = MutableStateFlow<String?>(null)
  val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

  private val _activePostIdForComments = MutableStateFlow<String?>(null)
  private val _activeConversationId = MutableStateFlow<String?>(null)
  private val _likedPostIds = MutableStateFlow<Set<String>>(emptySet())
  val likedPostIds: StateFlow<Set<String>> = _likedPostIds.asStateFlow()

  init {
    viewModelScope.launch {
      val currentUser = Firebase.auth.currentUser
      if (currentUser != null && currentUser.uid == currentUserId) {
        repository.ensureUserInitialized(currentUser)
          .onSuccess { admin -> _isAdmin.value = admin }
          .onFailure { err -> _feedbackMessage.value = err.localizedMessage ?: "Profile sync failed" }
      }
    }
    viewModelScope.launch {
      feedPostsState.collect { state ->
        if (state is UiState.Success && state.data.isNotEmpty()) {
          val liked = repository.fetchUserLikedPostIds(state.data.map { it.id }, currentUserId)
          _likedPostIds.value = liked
        }
      }
    }
  }

  private fun <T> Flow<T>.toUiState(tag: String, initial: UiState<T> = UiState.Loading): StateFlow<UiState<T>> =
    map<T, UiState<T>> { UiState.Success(it) }
      .catch { error ->
        val firestoreError =
          generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, "Error observing $tag", rootError)
        emit(UiState.Error(rootError.localizedMessage ?: "Failed to load $tag"))
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = initial,
      )

  val currentUserProfile: StateFlow<UiState<UserProfile?>> =
    repository.observeCurrentUser(currentUserId).toUiState("profile")

  val privateUserInfo: StateFlow<UiState<PrivateUserInfo?>> =
    repository.observePrivateInfo(currentUserId).toUiState("private info")

  val usersState: StateFlow<UiState<List<UserProfile>>> =
    isAdmin
      .flatMapLatest { admin -> repository.observeUsers(currentUserId, admin) }
      .toUiState("users")

  val feedPostsState: StateFlow<UiState<List<Post>>> =
    isAdmin
      .flatMapLatest { admin -> repository.observeFeedPosts(currentUserId, admin) }
      .toUiState("feed posts")

  val friendRequestsState: StateFlow<UiState<List<FriendRequest>>> =
    repository.observeFriendRequests(currentUserId).toUiState("friend requests")

  val followingState: StateFlow<UiState<List<Follow>>> =
    repository.observeFollowing(currentUserId).toUiState("following")

  val followersState: StateFlow<UiState<List<Follow>>> =
    repository.observeFollowers(currentUserId).toUiState("followers")

  val conversationsState: StateFlow<UiState<List<Conversation>>> =
    repository.observeConversations(currentUserId).toUiState("conversations")

  val notificationsState: StateFlow<UiState<List<NotificationItem>>> =
    repository.observeNotifications(currentUserId).toUiState("notifications")

  val verificationAppsState: StateFlow<UiState<List<VerificationApplication>>> =
    isAdmin
      .flatMapLatest { admin -> repository.observeVerificationApplications(currentUserId, admin) }
      .toUiState("verification applications")

  val reportsState: StateFlow<UiState<List<ContentReport>>> =
    isAdmin
      .flatMapLatest { admin -> repository.observeReports(currentUserId, admin) }
      .toUiState("reports")

  val appSettingsState: StateFlow<UiState<AppSettings>> =
    repository.observeAppSettings(currentUserId).toUiState("app settings")

  val activePostCommentsState: StateFlow<UiState<List<Comment>>> =
    _activePostIdForComments
      .flatMapLatest { postId ->
        if (postId.isNullOrBlank()) flowOf(emptyList())
        else repository.observePostComments(postId)
      }
      .toUiState("comments")

  val activePostLikesState: StateFlow<UiState<List<PostLike>>> =
    _activePostIdForComments
      .flatMapLatest { postId ->
        if (postId.isNullOrBlank()) flowOf(emptyList())
        else repository.observePostLikes(postId)
      }
      .toUiState("likes")

  val activeMessagesState: StateFlow<UiState<List<Message>>> =
    _activeConversationId
      .flatMapLatest { convId ->
        if (convId.isNullOrBlank()) flowOf(emptyList())
        else repository.observeMessages(convId, currentUserId)
      }
      .toUiState("messages")

  fun clearFeedback() {
    _feedbackMessage.value = null
  }

  fun showFeedback(msg: String) {
    _feedbackMessage.value = msg
  }

  fun setActivePostForComments(postId: String?) {
    _activePostIdForComments.value = postId
  }

  fun setActiveConversation(conversationId: String?) {
    _activeConversationId.value = conversationId
  }

  private fun currentActorOrFallback(): UserProfile {
    val profile = (currentUserProfile.value as? UiState.Success)?.data
    if (profile != null) return profile
    val authUser = Firebase.auth.currentUser
    return UserProfile(
      uid = currentUserId,
      displayName = authUser?.displayName ?: "Mero Sathi Member",
      username = authUser?.email?.substringBefore('@') ?: "member",
      avatarUrl = authUser?.photoUrl?.toString() ?: "",
    )
  }

  fun createPost(content: String, mediaType: String, mediaUrl: String?, videoCaption: String?) {
    viewModelScope.launch {
      val actor = currentActorOrFallback()
      repository.createPost(actor, content, mediaType, mediaUrl, videoCaption)
        .onSuccess { _feedbackMessage.value = "Post shared!" }
        .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Failed to create post" }
    }
  }

  fun toggleLike(post: Post) {
    viewModelScope.launch {
      val actor = currentActorOrFallback()
      repository.toggleLike(post, actor)
        .onSuccess { liked ->
          _likedPostIds.value =
            if (liked) _likedPostIds.value + post.id else _likedPostIds.value - post.id
        }
        .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Failed to update like" }
    }
  }

  fun addComment(post: Post, text: String) {
    viewModelScope.launch {
      val actor = currentActorOrFallback()
      repository.addComment(post, text, actor)
        .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Failed to post comment" }
    }
  }

  fun repost(post: Post, commentary: String) {
    viewModelScope.launch {
      val actor = currentActorOrFallback()
      repository.repost(post, commentary, actor)
        .onSuccess { _feedbackMessage.value = "Reposted to your feed" }
        .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Failed to repost" }
    }
  }

  fun recordShare(postId: String) {
    viewModelScope.launch {
      repository.recordExternalShare(postId)
    }
  }

  fun deletePost(postId: String) {
    viewModelScope.launch {
      repository.deletePost(postId)
        .onSuccess { _feedbackMessage.value = "Post deleted" }
        .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Unable to delete post" }
    }
  }

  fun updateProfile(
    displayName: String,
    username: String,
    bio: String,
    location: String,
    workplace: String,
    avatarUrl: String?,
    coverUrl: String?,
  ) {
    viewModelScope.launch {
      repository.updateUserProfile(displayName, username, bio, location, workplace, avatarUrl, coverUrl)
        .onSuccess { _feedbackMessage.value = "Profile updated" }
        .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Failed to update profile" }
    }
  }

  fun sendFriendRequest(target: UserProfile) {
    viewModelScope.launch {
      val actor = currentActorOrFallback()
      repository.sendFriendRequest(actor, target)
        .onSuccess { _feedbackMessage.value = "Friend request sent to ${target.displayName}" }
        .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Could not send request" }
    }
  }

  fun respondFriendRequest(request: FriendRequest, accept: Boolean) {
    viewModelScope.launch {
      val actor = currentActorOrFallback()
      repository.respondFriendRequest(request, accept, actor)
        .onSuccess {
          _feedbackMessage.value = if (accept) "You are now friends with ${request.fromName}" else "Request declined"
        }
        .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Action failed" }
    }
  }

  fun removeFriendOrCancel(requestId: String) {
    viewModelScope.launch {
      repository.removeFriendOrCancel(requestId)
        .onSuccess { _feedbackMessage.value = "Connection updated" }
        .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Action failed" }
    }
  }

  fun toggleFollow(target: UserProfile, isCurrentlyFollowing: Boolean) {
    viewModelScope.launch {
      val actor = currentActorOrFallback()
      repository.toggleFollow(actor, target, isCurrentlyFollowing)
        .onSuccess {
          _feedbackMessage.value = if (isCurrentlyFollowing) "Unfollowed ${target.displayName}" else "Following ${target.displayName}"
        }
        .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Action failed" }
    }
  }

  fun openConversationWith(target: UserProfile, onOpened: (String) -> Unit) {
    viewModelScope.launch {
      val actor = currentActorOrFallback()
      repository.openOrCreateConversation(actor, target)
        .onSuccess { convId ->
          _activeConversationId.value = convId
          onOpened(convId)
        }
        .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Could not open chat" }
    }
  }

  fun sendMessage(conversation: Conversation, text: String, mediaUrl: String? = null) {
    viewModelScope.launch {
      val actor = currentActorOrFallback()
      repository.sendMessage(conversation, actor, text, mediaUrl)
        .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Failed to send message" }
    }
  }

  fun markNotificationRead(id: String) {
    viewModelScope.launch { repository.markNotificationRead(id) }
  }

  fun markAllNotificationsRead(items: List<NotificationItem>) {
    viewModelScope.launch { repository.markAllNotificationsRead(items) }
  }

  fun submitVerificationApplication(
    category: String,
    fullName: String,
    documentType: String,
    documentNumberMasked: String,
    documentImageData: String,
    reason: String,
  ) {
    viewModelScope.launch {
      val actor = currentActorOrFallback()
      repository.submitVerificationApplication(
        actor = actor,
        category = category,
        fullName = fullName,
        documentType = documentType,
        documentNumberMasked = documentNumberMasked,
        documentImageData = documentImageData,
        reason = reason,
      )
        .onSuccess { _feedbackMessage.value = "Verification application submitted for admin review" }
        .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Submission failed" }
    }
  }

  fun reviewVerification(app: VerificationApplication, approve: Boolean, note: String) {
    viewModelScope.launch {
      if (!isAdmin.value) {
        _feedbackMessage.value = "Only authorized admin can review verification applications"
        return@launch
      }
      val admin = currentActorOrFallback()
      repository.reviewVerificationApplication(app, approve, note, admin)
        .onSuccess {
          _feedbackMessage.value =
            if (approve) "Blue tick granted to ${app.applicantName}" else "Application rejected"
        }
        .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Review failed" }
    }
  }

  fun adminToggleVerified(target: UserProfile) {
    viewModelScope.launch {
      if (!isAdmin.value) return@launch
      repository.adminSetUserVerified(target.uid, !target.verified)
        .onSuccess {
          _feedbackMessage.value =
            if (!target.verified) "Blue badge granted to ${target.displayName}" else "Blue badge removed from ${target.displayName}"
        }
        .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Update failed" }
    }
  }

  fun adminToggleSuspended(target: UserProfile) {
    viewModelScope.launch {
      if (!isAdmin.value) return@launch
      repository.adminSetUserSuspended(target.uid, !target.suspended)
        .onSuccess {
          _feedbackMessage.value =
            if (!target.suspended) "${target.displayName} suspended" else "${target.displayName} restored"
        }
        .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Update failed" }
    }
  }

  fun submitReport(targetType: String, targetId: String, targetSummary: String, reason: String) {
    viewModelScope.launch {
      val actor = currentActorOrFallback()
      repository.submitReport(actor, targetType, targetId, targetSummary, reason)
        .onSuccess { _feedbackMessage.value = "Report submitted to moderators" }
        .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Could not submit report" }
    }
  }

  fun adminUpdateReportStatus(reportId: String, status: String) {
    viewModelScope.launch {
      if (!isAdmin.value) return@launch
      repository.adminUpdateReportStatus(reportId, status)
        .onSuccess { _feedbackMessage.value = "Report marked as $status" }
        .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Update failed" }
    }
  }

  fun adminSaveSettings(
    banner: String,
    verificationOpen: Boolean,
    allowMediaPosts: Boolean,
    maintenanceNotice: String,
  ) {
    viewModelScope.launch {
      if (!isAdmin.value) return@launch
      repository.adminSaveAppSettings(banner, verificationOpen, allowMediaPosts, maintenanceNotice)
        .onSuccess { _feedbackMessage.value = "App settings updated" }
        .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Failed to save settings" }
    }
  }

  private companion object {
    const val TAG = "MeroSathiVM"
    const val STOP_TIMEOUT_MILLIS = 5000L
  }
}
