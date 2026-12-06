package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.SwitchAccount
import androidx.compose.material.icons.outlined.WorkOutline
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.MediaHelper
import com.example.model.AppSettings
import com.example.model.Follow
import com.example.model.FriendRequest
import com.example.model.Post
import com.example.model.PrivateUserInfo
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.model.VerificationApplication
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.PostCard
import com.example.ui.components.UserAvatar
import com.example.ui.components.VerifiedBadge
import com.example.ui.theme.CobaltBlue
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.VerifiedBlue

@Composable
fun ProfileScreen(
  profile: UserProfile,
  isSelf: Boolean,
  currentUserId: String,
  isAdmin: Boolean,
  privateInfo: PrivateUserInfo?,
  posts: List<Post>,
  usersMap: Map<String, UserProfile>,
  likedPostIds: Set<String>,
  friendRequests: List<FriendRequest>,
  following: List<Follow>,
  followers: List<Follow>,
  verificationApps: List<VerificationApplication>,
  appSettings: AppSettings,
  onBack: (() -> Unit)? = null,
  onOpenEditProfile: () -> Unit,
  onOpenVerificationDialog: () -> Unit,
  onOpenAdminDashboard: () -> Unit,
  onSwitchAccount: () -> Unit,
  onSignOut: () -> Unit,
  onSendFriendRequest: (UserProfile) -> Unit,
  onToggleFollow: (UserProfile, Boolean) -> Unit,
  onMessageUser: (UserProfile) -> Unit,
  onLikePost: (Post) -> Unit,
  onOpenComments: (Post) -> Unit,
  onOpenRepost: (Post) -> Unit,
  onDeletePost: (Post) -> Unit,
  onReportPost: (Post) -> Unit,
  onSharePost: (Post) -> Unit,
  onPreviewMedia: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  if (!isSelf && onBack != null) {
    BackHandler { onBack() }
  }

  val coverModel = remember(profile.coverUrl) { MediaHelper.decodeCoilModel(profile.coverUrl) }
  val userPosts = remember(posts, profile.uid) { posts.filter { it.authorId == profile.uid } }
  val latestApp =
    remember(verificationApps, profile.uid) {
      verificationApps.firstOrNull { it.applicantUid == profile.uid }
    }
  val friendCount =
    remember(friendRequests, profile.uid) {
      if (isSelf) friendRequests.count { it.status == "accepted" } else 0
    }
  val isFollowingTarget = remember(following, profile.uid) { following.any { it.followingUid == profile.uid } }
  val existingFriendReq =
    remember(friendRequests, profile.uid) {
      friendRequests.firstOrNull { (it.fromUid == profile.uid || it.toUid == profile.uid) && it.status != "rejected" }
    }

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.widthIn(max = 640.dp).fillMaxSize(),
      contentPadding = PaddingValues(bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item(key = "profile_header") {
        Card(
          shape = RoundedCornerShape(bottomStart = 22.dp, bottomEnd = 22.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        ) {
          Column(modifier = Modifier.fillMaxWidth()) {
            Box(modifier = Modifier.fillMaxWidth().height(190.dp)) {
              if (coverModel != null) {
                AsyncImage(
                  model = coverModel,
                  contentDescription = "Cover photo",
                  contentScale = ContentScale.Crop,
                  modifier =
                    Modifier
                      .fillMaxWidth()
                      .height(150.dp)
                      .clickable { onPreviewMedia(profile.coverUrl) },
                )
              } else {
                Image(
                  painter = painterResource(id = R.drawable.img_default_cover),
                  contentDescription = "Default cover photo",
                  contentScale = ContentScale.Crop,
                  modifier = Modifier.fillMaxWidth().height(150.dp),
                )
              }

              if (onBack != null) {
                IconButton(
                  onClick = onBack,
                  modifier =
                    Modifier
                      .padding(10.dp)
                      .background(Color.Black.copy(alpha = 0.45f), shape = RoundedCornerShape(50)),
                ) {
                  Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = Color.White,
                  )
                }
              }

              Box(
                modifier =
                  Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 18.dp),
              ) {
                UserAvatar(
                  name = profile.displayName,
                  avatarUrl = profile.avatarUrl,
                  size = 86.dp,
                  showBorder = true,
                  modifier =
                    Modifier.clickable {
                      if (profile.avatarUrl.isNotBlank()) onPreviewMedia(profile.avatarUrl)
                    },
                )
              }
            }

            Column(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 10.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                  text = profile.displayName.ifBlank { "Mero Sathi Member" },
                  style = MaterialTheme.typography.headlineSmall,
                  fontWeight = FontWeight.Bold,
                )
                if (profile.verified) {
                  Spacer(Modifier.width(6.dp))
                  VerifiedBadge(size = 20.dp)
                }
              }
              Text(
                text = "@${profile.username}" + (if (isSelf && privateInfo?.email?.isNotBlank() == true) " • ${privateInfo.email}" else ""),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )

              if (profile.bio.isNotBlank()) {
                Text(text = profile.bio, style = MaterialTheme.typography.bodyMedium)
              }

              if (profile.workplace.isNotBlank() || profile.location.isNotBlank()) {
                Row(
                  horizontalArrangement = Arrangement.spacedBy(14.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  if (profile.workplace.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                      Icon(Icons.Outlined.WorkOutline, contentDescription = null, modifier = Modifier.size(15.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                      Spacer(Modifier.width(4.dp))
                      Text(profile.workplace, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                  }
                  if (profile.location.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                      Icon(Icons.Outlined.LocationOn, contentDescription = null, modifier = Modifier.size(15.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                      Spacer(Modifier.width(4.dp))
                      Text(profile.location, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                  }
                }
              }

              if (isSelf) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                  horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                  StatChip(count = userPosts.size, label = "Posts")
                  StatChip(count = friendCount, label = "Friends")
                  StatChip(count = followers.size, label = "Followers")
                  StatChip(count = following.size, label = "Following")
                }

                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Button(
                    onClick = onOpenEditProfile,
                    modifier = Modifier.weight(1f).testTag("edit_profile_button"),
                  ) {
                    Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Edit Profile")
                  }
                  OutlinedButton(
                    onClick = onSwitchAccount,
                    modifier = Modifier.weight(1f).testTag("switch_account_button"),
                  ) {
                    Icon(Icons.Outlined.SwitchAccount, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Switch")
                  }
                }
              } else {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Button(
                    onClick = {
                      when (existingFriendReq?.status) {
                        "accepted" -> onMessageUser(profile)
                        "pending" -> Unit
                        else -> onSendFriendRequest(profile)
                      }
                    },
                    modifier = Modifier.weight(1f),
                  ) {
                    Icon(
                      if (existingFriendReq?.status == "accepted") Icons.Outlined.ChatBubbleOutline
                      else Icons.Outlined.PersonAdd,
                      contentDescription = null,
                      modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                      when (existingFriendReq?.status) {
                        "accepted" -> "Message"
                        "pending" -> "Requested"
                        else -> "Add Friend"
                      }
                    )
                  }
                  OutlinedButton(
                    onClick = { onToggleFollow(profile, isFollowingTarget) },
                    modifier = Modifier.weight(1f),
                  ) {
                    Text(if (isFollowingTarget) "Following" else "Follow")
                  }
                }
              }
            }
          }
        }
      }

      if (isSelf) {
        // Blue Verification Status / Application Card
        item(key = "verification_card") {
          Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp),
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                VerifiedBadge(size = 20.dp)
                Spacer(Modifier.width(8.dp))
                Text("Official Blue Verification", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              }
              when {
                profile.verified -> {
                  Surface(
                    color = VerifiedBlue.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                  ) {
                    Text(
                      text = "Your account carries the official Mero Sathi verified blue badge.",
                      style = MaterialTheme.typography.bodyMedium,
                      color = CobaltBlue,
                      modifier = Modifier.padding(12.dp),
                    )
                  }
                }
                latestApp?.status == "pending" -> {
                  Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                  ) {
                    Text(
                      text = "Application pending review (${latestApp.documentType} • ${latestApp.category}). Submitted documents are strictly private to you and the admin.",
                      style = MaterialTheme.typography.bodySmall,
                      modifier = Modifier.padding(12.dp),
                    )
                  }
                }
                else -> {
                  if (latestApp?.status == "rejected") {
                    Text(
                      text = "Previous review note: ${latestApp.reviewNote.ifBlank { "Please re-submit clearer documentation." }}",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.error,
                    )
                  }
                  Text(
                    text = if (appSettings.verificationOpen) "Verify your identity with a private ID document to earn the official blue tick." else "Verification applications are temporarily paused by the administrator.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  OutlinedButton(
                    onClick = onOpenVerificationDialog,
                    enabled = appSettings.verificationOpen,
                    modifier = Modifier.fillMaxWidth().testTag("apply_verification_button"),
                  ) {
                    Icon(Icons.Outlined.Badge, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Apply for Blue Badge")
                  }
                }
              }
            }
          }
        }

        // Admin Dashboard Entry Card (Strictly visible only to authorized Admin!)
        if (isAdmin) {
          item(key = "admin_entry_card") {
            Card(
              shape = RoundedCornerShape(18.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
              border = BorderStroke(1.dp, CobaltBlue.copy(alpha = 0.35f)),
              modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.AdminPanelSettings, contentDescription = null, tint = CobaltBlue)
                    Spacer(Modifier.width(6.dp))
                    Text(
                      text = "Owner Admin Dashboard",
                      style = MaterialTheme.typography.titleMedium,
                      fontWeight = FontWeight.Bold,
                    )
                  }
                  Text(
                    text = "Review verification IDs, grant/remove blue ticks, moderate users & posts.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                  )
                }
                Spacer(Modifier.width(10.dp))
                Button(
                  onClick = onOpenAdminDashboard,
                  modifier = Modifier.testTag("open_admin_dashboard_button"),
                ) {
                  Text("Open")
                }
              }
            }
          }
        }

        item(key = "share_app_button_row") {
          val context = LocalContext.current
          val publicUrl = stringResource(R.string.public_app_url)
          OutlinedButton(
            onClick = {
              val shareIntent =
                Intent(Intent.ACTION_SEND).apply {
                  type = "text/plain"
                  putExtra(Intent.EXTRA_TEXT, "Join me on Mero Sathi! Open: $publicUrl")
                }
              context.startActivity(Intent.createChooser(shareIntent, "Share Mero Sathi"))
            },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp).testTag("share_app_link_profile_button"),
          ) {
            Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.share_app_link))
          }
        }

        item(key = "logout_button_row") {
          OutlinedButton(
            onClick = onSignOut,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp).testTag("sign_out_button"),
          ) {
            Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Log Out")
          }
        }
      }

      item(key = "user_posts_header") {
        Text(
          text = "${profile.displayName.split(" ").firstOrNull() ?: "User"}'s Posts (${userPosts.size})",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
        )
      }

      if (userPosts.isEmpty()) {
        item(key = "user_posts_empty") {
          Box(modifier = Modifier.padding(horizontal = 14.dp)) {
            EmptyStateCard(
              icon = Icons.Outlined.Edit,
              title = "No posts yet",
              subtitle = if (isSelf) "Share your first update from the Feed tab!" else "This user hasn't shared public posts yet.",
            )
          }
        }
      } else {
        items(userPosts, key = { "prof_post_${it.id}" }) { post ->
          Box(modifier = Modifier.padding(horizontal = 14.dp)) {
            PostCard(
              post = post,
              authorProfile = usersMap[post.authorId],
              currentUserId = currentUserId,
              isAdmin = isAdmin,
              isLiked = post.id in likedPostIds,
              onAuthorClick = {},
              onLikeClick = { onLikePost(post) },
              onCommentClick = { onOpenComments(post) },
              onRepostClick = { onOpenRepost(post) },
              onShareClick = { onSharePost(post) },
              onDeleteClick = { onDeletePost(post) },
              onReportClick = { onReportPost(post) },
              onImageClick = onPreviewMedia,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun StatChip(count: Int, label: String) {
  Column {
    Text(
      text = count.toString(),
      style = MaterialTheme.typography.titleMedium,
      fontWeight = FontWeight.Bold,
    )
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}
