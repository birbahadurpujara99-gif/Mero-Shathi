package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DynamicFeed
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.DynamicFeed
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.MeroSathiRepository
import com.example.data.onGoogleSignInClicked
import com.example.data.signOutUser
import com.example.model.AppSettings
import com.example.model.Post
import com.example.model.UiState
import com.example.ui.components.CommentsDialog
import com.example.ui.components.CreatePostDialog
import com.example.ui.components.EditProfileDialog
import com.example.ui.components.MediaPreviewDialog
import com.example.ui.components.RepostDialog
import com.example.ui.components.ReportDialog
import com.example.ui.components.VerificationApplicationDialog
import com.example.ui.components.VerifiedBadge
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.FriendsScreen
import com.example.ui.screens.HomeFeedScreen
import com.example.ui.screens.MessagesScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.theme.CobaltBlue
import com.example.ui.theme.MeroSathiTheme
import com.example.viewmodel.MeroSathiViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      MeroSathiTheme {
        MeroSathiRoot()
      }
    }
  }
}

private enum class MainTab(val route: String, val labelRes: Int) {
  FEED("feed", R.string.nav_feed),
  FRIENDS("friends", R.string.nav_friends),
  MESSAGES("messages", R.string.nav_messages),
  ALERTS("alerts", R.string.nav_alerts),
  PROFILE("profile", R.string.nav_profile),
}

@Composable
fun MeroSathiRoot() {
  var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

  DisposableEffect(Unit) {
    val listener = FirebaseAuth.AuthStateListener { auth -> currentUser = auth.currentUser }
    Firebase.auth.addAuthStateListener(listener)
    onDispose { Firebase.auth.removeAuthStateListener(listener) }
  }

  val user = currentUser
  if (user == null) {
    AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
  } else {
    val uid = user.uid
    key(uid) {
      val viewModel: MeroSathiViewModel =
        viewModel(
          key = uid,
          factory =
            viewModelFactory {
              initializer {
                val app =
                  checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                  }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                MeroSathiViewModel(
                  repository = MeroSathiRepository(db),
                  currentUserId = uid,
                )
              }
            },
        )
      MeroSathiAppShell(
        viewModel = viewModel,
        onAuthUpdated = { currentUser = Firebase.auth.currentUser },
      )
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MeroSathiAppShell(
  viewModel: MeroSathiViewModel,
  onAuthUpdated: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }
  val snackbarHostState = remember { SnackbarHostState() }

  val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
  val currentUserState by viewModel.currentUserProfile.collectAsStateWithLifecycle()
  val privateInfoState by viewModel.privateUserInfo.collectAsStateWithLifecycle()
  val usersState by viewModel.usersState.collectAsStateWithLifecycle()
  val feedPostsState by viewModel.feedPostsState.collectAsStateWithLifecycle()
  val likedPostIds by viewModel.likedPostIds.collectAsStateWithLifecycle()
  val friendRequestsState by viewModel.friendRequestsState.collectAsStateWithLifecycle()
  val followingState by viewModel.followingState.collectAsStateWithLifecycle()
  val followersState by viewModel.followersState.collectAsStateWithLifecycle()
  val conversationsState by viewModel.conversationsState.collectAsStateWithLifecycle()
  val activeMessagesState by viewModel.activeMessagesState.collectAsStateWithLifecycle()
  val notificationsState by viewModel.notificationsState.collectAsStateWithLifecycle()
  val verificationAppsState by viewModel.verificationAppsState.collectAsStateWithLifecycle()
  val reportsState by viewModel.reportsState.collectAsStateWithLifecycle()
  val appSettingsState by viewModel.appSettingsState.collectAsStateWithLifecycle()
  val activeCommentsState by viewModel.activePostCommentsState.collectAsStateWithLifecycle()
  val feedbackMessage by viewModel.feedbackMessage.collectAsStateWithLifecycle()

  LaunchedEffect(feedbackMessage) {
    val msg = feedbackMessage
    if (!msg.isNullOrBlank()) {
      snackbarHostState.showSnackbar(msg)
      viewModel.clearFeedback()
    }
  }

  var currentTab by remember { mutableStateOf(MainTab.FEED) }
  var showAdminScreen by remember { mutableStateOf(false) }
  var viewedOtherUserId by remember { mutableStateOf<String?>(null) }
  var activeConversationId by remember { mutableStateOf<String?>(null) }

  var createPostMediaType by remember { mutableStateOf<String?>(null) }
  var commentsPost by remember { mutableStateOf<Post?>(null) }
  var repostTarget by remember { mutableStateOf<Post?>(null) }
  var reportPostTarget by remember { mutableStateOf<Post?>(null) }
  var showEditProfile by remember { mutableStateOf(false) }
  var showVerificationDialog by remember { mutableStateOf(false) }
  var previewMediaUrl by remember { mutableStateOf<String?>(null) }

  val currentProfile = (currentUserState as? UiState.Success)?.data
  val privateInfo = (privateInfoState as? UiState.Success)?.data
  val users = (usersState as? UiState.Success)?.data ?: emptyList()
  val usersMap = remember(users) { users.associateBy { it.uid } }
  val posts = (feedPostsState as? UiState.Success)?.data ?: emptyList()
  val friendRequests = (friendRequestsState as? UiState.Success)?.data ?: emptyList()
  val following = (followingState as? UiState.Success)?.data ?: emptyList()
  val followers = (followersState as? UiState.Success)?.data ?: emptyList()
  val conversations = (conversationsState as? UiState.Success)?.data ?: emptyList()
  val notifications = (notificationsState as? UiState.Success)?.data ?: emptyList()
  val verificationApps = (verificationAppsState as? UiState.Success)?.data ?: emptyList()
  val reports = (reportsState as? UiState.Success)?.data ?: emptyList()
  val appSettings = (appSettingsState as? UiState.Success)?.data ?: AppSettings()

  val unreadNotifications = remember(notifications) { notifications.count { !it.read } }
  val pendingRequestsCount =
    remember(friendRequests, viewModel.currentUserId) {
      friendRequests.count { it.toUid == viewModel.currentUserId && it.status == "pending" }
    }
  val activeConversation =
    remember(conversations, activeConversationId) {
      conversations.firstOrNull { it.id == activeConversationId }
    }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useRail = maxWidth >= 720.dp

    Scaffold(
      contentWindowInsets = WindowInsets.safeDrawing,
      snackbarHost = { SnackbarHost(snackbarHostState) },
      topBar = {
        if (!showAdminScreen && viewedOtherUserId == null && activeConversation == null) {
          TopAppBar(
            colors =
              TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.surface,
              ),
            title = {
              Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Text(
                  text = stringResource(R.string.app_name),
                  style = MaterialTheme.typography.headlineSmall,
                  color = CobaltBlue,
                  fontWeight = FontWeight.ExtraBold,
                )
                if (currentProfile?.verified == true) {
                  Spacer(Modifier.width(6.dp))
                  VerifiedBadge(size = 17.dp)
                }
              }
            },
            actions = {
              if (isAdmin) {
                IconButton(
                  onClick = { showAdminScreen = true },
                  modifier = Modifier.testTag("top_admin_button"),
                ) {
                  Icon(
                    imageVector = Icons.Outlined.AdminPanelSettings,
                    contentDescription = "Admin Dashboard",
                    tint = CobaltBlue,
                  )
                }
              }
            },
          )
        }
      },
      bottomBar = {
        if (!useRail && !showAdminScreen && viewedOtherUserId == null && activeConversation == null) {
          NavigationBar {
            MainTab.entries.forEach { tab ->
              val selected = currentTab == tab
              val badgeCount =
                when (tab) {
                  MainTab.ALERTS -> unreadNotifications
                  MainTab.FRIENDS -> pendingRequestsCount
                  else -> 0
                }
              NavigationBarItem(
                selected = selected,
                onClick = { currentTab = tab },
                modifier = Modifier.testTag("nav_${tab.route}"),
                icon = {
                  TabIconWithBadge(tab = tab, selected = selected, badgeCount = badgeCount)
                },
                label = { Text(stringResource(tab.labelRes)) },
              )
            }
          }
        }
      },
    ) { innerPadding ->
      Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
        if (useRail && !showAdminScreen && viewedOtherUserId == null) {
          NavigationRail {
            MainTab.entries.forEach { tab ->
              val selected = currentTab == tab
              val badgeCount =
                when (tab) {
                  MainTab.ALERTS -> unreadNotifications
                  MainTab.FRIENDS -> pendingRequestsCount
                  else -> 0
                }
              NavigationRailItem(
                selected = selected,
                onClick = {
                  activeConversationId = null
                  currentTab = tab
                },
                icon = {
                  TabIconWithBadge(tab = tab, selected = selected, badgeCount = badgeCount)
                },
                label = { Text(stringResource(tab.labelRes)) },
              )
            }
          }
        }

        Box(modifier = Modifier.weight(1f).fillMaxSize()) {
          when {
            showAdminScreen -> {
              AdminDashboardScreen(
                isAdmin = isAdmin,
                users = users,
                posts = posts,
                verificationApps = verificationApps,
                reports = reports,
                appSettings = appSettings,
                onBack = { showAdminScreen = false },
                onReviewVerification = { app, approve, note ->
                  viewModel.reviewVerification(app, approve, note)
                },
                onToggleUserVerified = { viewModel.adminToggleVerified(it) },
                onToggleUserSuspended = { viewModel.adminToggleSuspended(it) },
                onDeletePost = { viewModel.deletePost(it) },
                onUpdateReportStatus = { id, status -> viewModel.adminUpdateReportStatus(id, status) },
                onSaveAppSettings = { banner, verOpen, mediaAllowed, maint ->
                  viewModel.adminSaveSettings(banner, verOpen, mediaAllowed, maint)
                },
                onPreviewMedia = { previewMediaUrl = it },
              )
            }
            viewedOtherUserId != null -> {
              val otherProfile = usersMap[viewedOtherUserId]
              if (otherProfile != null) {
                ProfileScreen(
                  profile = otherProfile,
                  isSelf = otherProfile.uid == viewModel.currentUserId,
                  currentUserId = viewModel.currentUserId,
                  isAdmin = isAdmin,
                  privateInfo = null,
                  posts = posts,
                  usersMap = usersMap,
                  likedPostIds = likedPostIds,
                  friendRequests = friendRequests,
                  following = following,
                  followers = followers,
                  verificationApps = verificationApps,
                  appSettings = appSettings,
                  onBack = { viewedOtherUserId = null },
                  onOpenEditProfile = {},
                  onOpenVerificationDialog = {},
                  onOpenAdminDashboard = {},
                  onSwitchAccount = {},
                  onSignOut = {},
                  onSendFriendRequest = { viewModel.sendFriendRequest(it) },
                  onToggleFollow = { target, isFol -> viewModel.toggleFollow(target, isFol) },
                  onMessageUser = { target ->
                    viewModel.openConversationWith(target) { convId ->
                      viewedOtherUserId = null
                      activeConversationId = convId
                      currentTab = MainTab.MESSAGES
                    }
                  },
                  onLikePost = { viewModel.toggleLike(it) },
                  onOpenComments = { post ->
                    viewModel.setActivePostForComments(post.id)
                    commentsPost = post
                  },
                  onOpenRepost = { repostTarget = it },
                  onDeletePost = { viewModel.deletePost(it.id) },
                  onReportPost = { reportPostTarget = it },
                  onSharePost = { viewModel.recordShare(it.id) },
                  onPreviewMedia = { previewMediaUrl = it },
                )
              } else {
                viewedOtherUserId = null
              }
            }
            else -> {
              when (currentTab) {
                MainTab.FEED -> {
                  HomeFeedScreen(
                    currentUser = currentProfile,
                    currentUserId = viewModel.currentUserId,
                    isAdmin = isAdmin,
                    postsState = feedPostsState,
                    usersMap = usersMap,
                    likedPostIds = likedPostIds,
                    friendRequests = friendRequests,
                    following = following,
                    appSettings = appSettings,
                    onOpenCreatePost = { mediaType -> createPostMediaType = mediaType },
                    onLikePost = { viewModel.toggleLike(it) },
                    onOpenComments = { post ->
                      viewModel.setActivePostForComments(post.id)
                      commentsPost = post
                    },
                    onOpenRepost = { repostTarget = it },
                    onDeletePost = { viewModel.deletePost(it.id) },
                    onReportPost = { reportPostTarget = it },
                    onSharePost = { viewModel.recordShare(it.id) },
                    onOpenUserProfile = { targetUid ->
                      if (targetUid == viewModel.currentUserId) currentTab = MainTab.PROFILE
                      else viewedOtherUserId = targetUid
                    },
                    onPreviewMedia = { previewMediaUrl = it },
                  )
                }
                MainTab.FRIENDS -> {
                  FriendsScreen(
                    currentUserId = viewModel.currentUserId,
                    usersState = usersState,
                    friendRequestsState = friendRequestsState,
                    followingState = followingState,
                    onSendFriendRequest = { viewModel.sendFriendRequest(it) },
                    onRespondFriendRequest = { req, accept ->
                      viewModel.respondFriendRequest(req, accept)
                    },
                    onRemoveFriendOrCancel = { viewModel.removeFriendOrCancel(it) },
                    onToggleFollow = { target, isFol -> viewModel.toggleFollow(target, isFol) },
                    onMessageUser = { target ->
                      viewModel.openConversationWith(target) { convId ->
                        activeConversationId = convId
                        currentTab = MainTab.MESSAGES
                      }
                    },
                    onOpenUserProfile = { targetUid ->
                      if (targetUid == viewModel.currentUserId) currentTab = MainTab.PROFILE
                      else viewedOtherUserId = targetUid
                    },
                  )
                }
                MainTab.MESSAGES -> {
                  MessagesScreen(
                    currentUserId = viewModel.currentUserId,
                    conversationsState = conversationsState,
                    activeConversation = activeConversation,
                    messagesState = activeMessagesState,
                    usersMap = usersMap,
                    allUsers = users,
                    onSelectConversation = { conv ->
                      viewModel.setActiveConversation(conv.id)
                      activeConversationId = conv.id
                    },
                    onClearActiveConversation = {
                      viewModel.setActiveConversation(null)
                      activeConversationId = null
                    },
                    onStartChatWithUser = { target ->
                      viewModel.openConversationWith(target) { convId ->
                        activeConversationId = convId
                      }
                    },
                    onSendMessage = { conv, text, media ->
                      viewModel.sendMessage(conv, text, media)
                    },
                    onPreviewMedia = { previewMediaUrl = it },
                  )
                }
                MainTab.ALERTS -> {
                  NotificationsScreen(
                    notificationsState = notificationsState,
                    onMarkRead = { viewModel.markNotificationRead(it) },
                    onMarkAllRead = { viewModel.markAllNotificationsRead(it) },
                  )
                }
                MainTab.PROFILE -> {
                  if (currentProfile != null) {
                    ProfileScreen(
                      profile = currentProfile,
                      isSelf = true,
                      currentUserId = viewModel.currentUserId,
                      isAdmin = isAdmin,
                      privateInfo = privateInfo,
                      posts = posts,
                      usersMap = usersMap,
                      likedPostIds = likedPostIds,
                      friendRequests = friendRequests,
                      following = following,
                      followers = followers,
                      verificationApps = verificationApps,
                      appSettings = appSettings,
                      onOpenEditProfile = { showEditProfile = true },
                      onOpenVerificationDialog = { showVerificationDialog = true },
                      onOpenAdminDashboard = { showAdminScreen = true },
                      onSwitchAccount = {
                        signOutUser(credentialManager, scope) {
                          onAuthUpdated()
                          onGoogleSignInClicked(
                            context = context,
                            credentialManager = credentialManager,
                            onAuthSuccess = onAuthUpdated,
                            onAuthError = { viewModel.showFeedback(it) },
                            scope = scope,
                          )
                        }
                      },
                      onSignOut = {
                        signOutUser(credentialManager, scope) { onAuthUpdated() }
                      },
                      onSendFriendRequest = {},
                      onToggleFollow = { _, _ -> },
                      onMessageUser = {},
                      onLikePost = { viewModel.toggleLike(it) },
                      onOpenComments = { post ->
                        viewModel.setActivePostForComments(post.id)
                        commentsPost = post
                      },
                      onOpenRepost = { repostTarget = it },
                      onDeletePost = { viewModel.deletePost(it.id) },
                      onReportPost = { reportPostTarget = it },
                      onSharePost = { viewModel.recordShare(it.id) },
                      onPreviewMedia = { previewMediaUrl = it },
                    )
                  }
                }
              }
            }
          }
        }
      }
    }
  }

  // Modal Dialogs
  if (createPostMediaType != null) {
    CreatePostDialog(
      allowMediaPosts = appSettings.allowMediaPosts,
      initialMediaType = createPostMediaType!!,
      onDismiss = { createPostMediaType = null },
      onSubmit = { content, mediaType, mediaUrl, videoCaption ->
        viewModel.createPost(content, mediaType, mediaUrl, videoCaption)
      },
    )
  }

  if (commentsPost != null) {
    CommentsDialog(
      post = commentsPost!!,
      commentsState = activeCommentsState,
      usersMap = usersMap,
      onDismiss = {
        viewModel.setActivePostForComments(null)
        commentsPost = null
      },
      onSendComment = { text -> viewModel.addComment(commentsPost!!, text) },
    )
  }

  if (repostTarget != null) {
    RepostDialog(
      post = repostTarget!!,
      onDismiss = { repostTarget = null },
      onConfirmRepost = { commentary -> viewModel.repost(repostTarget!!, commentary) },
    )
  }

  if (reportPostTarget != null) {
    ReportDialog(
      targetSummary = reportPostTarget!!.content.ifBlank { "Post by ${reportPostTarget!!.authorName}" },
      onDismiss = { reportPostTarget = null },
      onSubmit = { reason ->
        viewModel.submitReport(
          targetType = "post",
          targetId = reportPostTarget!!.id,
          targetSummary = reportPostTarget!!.content.take(160),
          reason = reason,
        )
      },
    )
  }

  if (showEditProfile && currentProfile != null) {
    EditProfileDialog(
      profile = currentProfile,
      onDismiss = { showEditProfile = false },
      onSave = { name, username, bio, location, workplace, avatar, cover ->
        viewModel.updateProfile(name, username, bio, location, workplace, avatar, cover)
      },
    )
  }

  if (showVerificationDialog && currentProfile != null) {
    VerificationApplicationDialog(
      initialName = currentProfile.displayName,
      onDismiss = { showVerificationDialog = false },
      onSubmit = { category, fullName, docType, docNum, docImage, reason ->
        viewModel.submitVerificationApplication(
          category = category,
          fullName = fullName,
          documentType = docType,
          documentNumberMasked = docNum,
          documentImageData = docImage,
          reason = reason,
        )
      },
    )
  }

  if (previewMediaUrl != null) {
    MediaPreviewDialog(
      urlOrDataUri = previewMediaUrl!!,
      onDismiss = { previewMediaUrl = null },
    )
  }
}

@Composable
private fun TabIconWithBadge(
  tab: MainTab,
  selected: Boolean,
  badgeCount: Int,
) {
  val icon =
    when (tab) {
      MainTab.FEED -> if (selected) Icons.Filled.DynamicFeed else Icons.Outlined.DynamicFeed
      MainTab.FRIENDS -> if (selected) Icons.Filled.Group else Icons.Outlined.Group
      MainTab.MESSAGES -> if (selected) Icons.Filled.Forum else Icons.Outlined.Forum
      MainTab.ALERTS -> if (selected) Icons.Filled.Notifications else Icons.Outlined.Notifications
      MainTab.PROFILE -> if (selected) Icons.Filled.Person else Icons.Outlined.Person
    }
  val label = stringResource(tab.labelRes)
  if (badgeCount > 0) {
    BadgedBox(badge = { Badge { Text(if (badgeCount > 9) "9+" else badgeCount.toString()) } }) {
      Icon(imageVector = icon, contentDescription = label, modifier = Modifier.size(22.dp))
    }
  } else {
    Icon(imageVector = icon, contentDescription = label, modifier = Modifier.size(22.dp))
  }
}
