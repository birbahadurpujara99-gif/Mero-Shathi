package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.DynamicFeed
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AppSettings
import com.example.model.Follow
import com.example.model.FriendRequest
import com.example.model.Post
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.PostCard
import com.example.ui.components.UserAvatar
import com.example.ui.theme.CobaltBlue
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.CoralHeart
import com.example.ui.theme.SkyCyan

@Composable
fun HomeFeedScreen(
  currentUser: UserProfile?,
  currentUserId: String,
  isAdmin: Boolean,
  postsState: UiState<List<Post>>,
  usersMap: Map<String, UserProfile>,
  likedPostIds: Set<String>,
  friendRequests: List<FriendRequest>,
  following: List<Follow>,
  appSettings: AppSettings,
  onOpenCreatePost: (String) -> Unit,
  onLikePost: (Post) -> Unit,
  onOpenComments: (Post) -> Unit,
  onOpenRepost: (Post) -> Unit,
  onDeletePost: (Post) -> Unit,
  onReportPost: (Post) -> Unit,
  onSharePost: (Post) -> Unit,
  onOpenUserProfile: (String) -> Unit,
  onPreviewMedia: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  var selectedFilter by remember { mutableStateOf("all") }

  val friendUids =
    remember(friendRequests, currentUserId) {
      friendRequests
        .filter { it.status == "accepted" }
        .mapNotNull { req -> if (req.fromUid == currentUserId) req.toUid else req.fromUid }
        .toSet()
    }
  val followingUids = remember(following) { following.map { it.followingUid }.toSet() }

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.widthIn(max = 640.dp).fillMaxSize(),
      contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      if (appSettings.appBanner.isNotBlank() || appSettings.maintenanceNotice.isNotBlank()) {
        item(key = "admin_banner") {
          Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            border = BorderStroke(1.dp, CobaltBlue.copy(alpha = 0.3f)),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.padding(14.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(
                imageVector = Icons.Outlined.Campaign,
                contentDescription = "Announcement",
                tint = CobaltBlue,
              )
              Column {
                if (appSettings.appBanner.isNotBlank()) {
                  Text(
                    text = appSettings.appBanner,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                  )
                }
                if (appSettings.maintenanceNotice.isNotBlank()) {
                  Text(
                    text = appSettings.maintenanceNotice,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                  )
                }
              }
            }
          }
        }
      }

      // Composer bar
      item(key = "composer_card") {
        Card(
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
          border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(14.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              UserAvatar(
                name = currentUser?.displayName ?: "Member",
                avatarUrl = currentUser?.avatarUrl,
                size = 44.dp,
              )
              Spacer(Modifier.width(10.dp))
              Surface(
                modifier =
                  Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(24.dp))
                    .clickable { onOpenCreatePost("text") }
                    .testTag("open_post_composer_button"),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
              ) {
                Text(
                  text = stringResource(R.string.whats_on_your_mind),
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                )
              }
            }
            if (appSettings.allowMediaPosts) {
              Spacer(Modifier.height(10.dp))
              HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
              Spacer(Modifier.height(6.dp))
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
              ) {
                QuickMediaPill(
                  icon = Icons.Outlined.TextFields,
                  label = "Status",
                  tint = CobaltBlue,
                  onClick = { onOpenCreatePost("text") },
                  modifier = Modifier.weight(1f),
                )
                QuickMediaPill(
                  icon = Icons.Outlined.PhotoLibrary,
                  label = "Photo",
                  tint = EmeraldSuccess,
                  onClick = { onOpenCreatePost("photo") },
                  modifier = Modifier.weight(1f),
                )
                QuickMediaPill(
                  icon = Icons.Outlined.Videocam,
                  label = "Video",
                  tint = CoralHeart,
                  onClick = { onOpenCreatePost("video") },
                  modifier = Modifier.weight(1f),
                )
              }
            }
          }
        }
      }

      // Filter chips
      item(key = "feed_filters") {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          item {
            FilterChip(
              selected = selectedFilter == "all",
              onClick = { selectedFilter = "all" },
              label = { Text("All Feed") },
            )
          }
          item {
            FilterChip(
              selected = selectedFilter == "circle",
              onClick = { selectedFilter = "circle" },
              label = { Text("Friends & Following") },
            )
          }
          item {
            FilterChip(
              selected = selectedFilter == "media",
              onClick = { selectedFilter = "media" },
              label = { Text("Photos & Videos") },
            )
          }
        }
      }

      when (postsState) {
        is UiState.Loading -> {
          item(key = "feed_loading") {
            Box(
              modifier = Modifier.fillMaxWidth().padding(32.dp),
              contentAlignment = Alignment.Center,
            ) {
              CircularProgressIndicator()
            }
          }
        }
        is UiState.Error -> {
          item(key = "feed_error") {
            EmptyStateCard(
              icon = Icons.Outlined.DynamicFeed,
              title = "Could not load feed",
              subtitle = postsState.message,
            )
          }
        }
        is UiState.Success -> {
          val filteredPosts =
            postsState.data.filter { post ->
              val authorSuspended = usersMap[post.authorId]?.suspended == true
              if (authorSuspended && !isAdmin) return@filter false
              when (selectedFilter) {
                "circle" ->
                  post.authorId == currentUserId ||
                    post.authorId in friendUids ||
                    post.authorId in followingUids
                "media" -> post.mediaType == "photo" || post.mediaType == "video"
                else -> true
              }
            }
          if (filteredPosts.isEmpty()) {
            item(key = "feed_empty") {
              EmptyStateCard(
                icon = Icons.Outlined.DynamicFeed,
                title = "No posts here yet",
                subtitle = "Be the first to share a story, photo, or video with your Mero Sathi community!",
              )
            }
          } else {
            items(filteredPosts, key = { it.id }) { post ->
              PostCard(
                post = post,
                authorProfile = usersMap[post.authorId],
                currentUserId = currentUserId,
                isAdmin = isAdmin,
                isLiked = post.id in likedPostIds,
                onAuthorClick = onOpenUserProfile,
                onLikeClick = { onLikePost(post) },
                onCommentClick = { onOpenComments(post) },
                onRepostClick = { onOpenRepost(post) },
                onShareClick = {
                  onSharePost(post)
                  val shareBody =
                    buildString {
                      append("${post.authorName} on Mero Sathi:\n")
                      if (post.content.isNotBlank()) append(post.content)
                      if (post.mediaType == "video" && post.mediaUrl.isNotBlank()) {
                        append("\n${post.mediaUrl}")
                      }
                    }
                  val intent =
                    Intent(Intent.ACTION_SEND).apply {
                      type = "text/plain"
                      putExtra(Intent.EXTRA_TEXT, shareBody)
                    }
                  context.startActivity(Intent.createChooser(intent, "Share Mero Sathi post"))
                },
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
}

@Composable
private fun QuickMediaPill(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  label: String,
  tint: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier =
      modifier
        .minimumInteractiveComponentSize()
        .clip(RoundedCornerShape(10.dp))
        .clickable { onClick() }
        .padding(vertical = 8.dp),
    horizontalArrangement = Arrangement.Center,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(19.dp))
    Spacer(Modifier.width(6.dp))
    Text(text = label, style = MaterialTheme.typography.labelLarge)
  }
}
