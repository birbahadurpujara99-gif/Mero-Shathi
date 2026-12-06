package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Comment
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.MediaHelper
import com.example.model.Post
import com.example.model.UserProfile
import com.example.ui.theme.CobaltBlue
import com.example.ui.theme.CoralHeart
import com.example.ui.theme.SkyCyan
import com.example.ui.theme.VerifiedBlue

@Composable
fun VerifiedBadge(
  modifier: Modifier = Modifier,
  size: Dp = 17.dp,
) {
  Box(
    modifier =
      modifier
        .size(size)
        .clip(CircleShape)
        .background(VerifiedBlue),
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      imageVector = Icons.Filled.Check,
      contentDescription = stringResource(R.string.verified_badge_desc),
      tint = Color.White,
      modifier = Modifier.size(size * 0.68f),
    )
  }
}

@Composable
fun UserAvatar(
  name: String,
  avatarUrl: String?,
  modifier: Modifier = Modifier,
  size: Dp = 44.dp,
  showBorder: Boolean = false,
) {
  val decoded = remember(avatarUrl) { MediaHelper.decodeCoilModel(avatarUrl) }
  val initials =
    remember(name) {
      name
        .trim()
        .split(Regex("\\s+"))
        .filter { it.isNotEmpty() }
        .take(2)
        .joinToString("") { it.first().uppercase() }
        .ifEmpty { "MS" }
    }
  Box(
    modifier =
      modifier
        .size(size)
        .clip(CircleShape)
        .background(Brush.linearGradient(listOf(CobaltBlue, SkyCyan)))
        .then(
          if (showBorder) Modifier.border(2.5.dp, MaterialTheme.colorScheme.surface, CircleShape)
          else Modifier
        ),
    contentAlignment = Alignment.Center,
  ) {
    if (decoded != null) {
      AsyncImage(
        model = decoded,
        contentDescription = "$name avatar",
        contentScale = ContentScale.Crop,
        modifier = Modifier.size(size).clip(CircleShape),
      )
    } else {
      Text(
        text = initials,
        color = Color.White,
        style =
          if (size >= 64.dp) MaterialTheme.typography.titleLarge
          else MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
      )
    }
  }
}

@Composable
fun MediaImage(
  urlOrDataUri: String,
  contentDescription: String,
  modifier: Modifier = Modifier,
  onClick: (() -> Unit)? = null,
) {
  val decoded = remember(urlOrDataUri) { MediaHelper.decodeCoilModel(urlOrDataUri) }
  if (decoded != null) {
    AsyncImage(
      model = decoded,
      contentDescription = contentDescription,
      contentScale = ContentScale.Crop,
      modifier =
        modifier
          .fillMaxWidth()
          .heightIn(min = 180.dp, max = 340.dp)
          .clip(RoundedCornerShape(14.dp))
          .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier),
    )
  }
}

@Composable
fun VideoPostCardMedia(
  mediaUrl: String,
  caption: String,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  Surface(
    modifier =
      modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(14.dp))
        .clickable {
          runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(mediaUrl))
            context.startActivity(intent)
          }
        },
    color = Color(0xFF0F172A),
    shape = RoundedCornerShape(14.dp),
  ) {
    Box(
      modifier = Modifier.fillMaxWidth().height(190.dp).padding(16.dp),
      contentAlignment = Alignment.Center,
    ) {
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Box(
          modifier =
            Modifier
              .size(56.dp)
              .clip(CircleShape)
              .background(CobaltBlue.copy(alpha = 0.92f)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Filled.PlayArrow,
            contentDescription = "Play video",
            tint = Color.White,
            modifier = Modifier.size(32.dp),
          )
        }
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(
            imageVector = Icons.Outlined.Videocam,
            contentDescription = null,
            tint = SkyCyan,
            modifier = Modifier.size(16.dp),
          )
          Text(
            text = caption.ifBlank { "Tap to watch video" },
            color = Color.White,
            style = MaterialTheme.typography.titleSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Text(
          text = mediaUrl,
          color = Color(0xFF94A3B8),
          style = MaterialTheme.typography.bodySmall,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
fun PostCard(
  post: Post,
  authorProfile: UserProfile?,
  currentUserId: String,
  isAdmin: Boolean,
  isLiked: Boolean,
  onAuthorClick: (String) -> Unit,
  onLikeClick: () -> Unit,
  onCommentClick: () -> Unit,
  onRepostClick: () -> Unit,
  onShareClick: () -> Unit,
  onDeleteClick: () -> Unit,
  onReportClick: () -> Unit,
  onImageClick: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val displayName = authorProfile?.displayName?.ifBlank { post.authorName } ?: post.authorName
  val avatarUrl = authorProfile?.avatarUrl?.ifBlank { post.authorAvatarUrl } ?: post.authorAvatarUrl
  val isVerified = authorProfile?.verified ?: post.authorVerified
  var menuExpanded by remember { mutableStateOf(false) }
  val canDelete = isAdmin || post.authorId == currentUserId

  Card(
    modifier = modifier.fillMaxWidth().testTag("post_card_${post.id}"),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
      // Header
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          modifier =
            Modifier
              .weight(1f)
              .clip(RoundedCornerShape(12.dp))
              .clickable { onAuthorClick(post.authorId) }
              .padding(vertical = 2.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          UserAvatar(name = displayName, avatarUrl = avatarUrl, size = 44.dp)
          Spacer(modifier = Modifier.width(10.dp))
          Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Text(
                text = displayName,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              if (isVerified) {
                Spacer(modifier = Modifier.width(5.dp))
                VerifiedBadge(size = 16.dp)
              }
              if (post.mediaType == "repost") {
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = "reposted",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Text(
                text = MediaHelper.formatRelativeTime(post.createdAt),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text = "•",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Icon(
                imageVector =
                  if (post.visibility == "public") Icons.Filled.Public else Icons.Outlined.Group,
                contentDescription = post.visibility,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(13.dp),
              )
            }
          }
        }

        Box {
          IconButton(
            onClick = { menuExpanded = true },
            modifier = Modifier.minimumInteractiveComponentSize().testTag("post_menu_${post.id}"),
          ) {
            Icon(
              imageVector = Icons.Filled.MoreHoriz,
              contentDescription = "Post options",
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
            if (canDelete) {
              DropdownMenuItem(
                text = { Text("Delete post") },
                leadingIcon = { Icon(Icons.Filled.DeleteOutline, contentDescription = null) },
                onClick = {
                  menuExpanded = false
                  onDeleteClick()
                },
              )
            }
            if (post.authorId != currentUserId) {
              DropdownMenuItem(
                text = { Text("Report post") },
                leadingIcon = { Icon(Icons.Outlined.Flag, contentDescription = null) },
                onClick = {
                  menuExpanded = false
                  onReportClick()
                },
              )
            }
          }
        }
      }

      if (post.content.isNotBlank()) {
        Spacer(modifier = Modifier.height(10.dp))
        Text(
          text = post.content,
          style = MaterialTheme.typography.bodyLarge,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }

      if (post.mediaType == "photo" && post.mediaUrl.isNotBlank()) {
        Spacer(modifier = Modifier.height(10.dp))
        MediaImage(
          urlOrDataUri = post.mediaUrl,
          contentDescription = "Post photo by $displayName",
          onClick = { onImageClick(post.mediaUrl) },
        )
      } else if (post.mediaType == "video" && post.mediaUrl.isNotBlank()) {
        Spacer(modifier = Modifier.height(10.dp))
        VideoPostCardMedia(mediaUrl = post.mediaUrl, caption = post.videoCaption)
      } else if (post.mediaType == "repost" && post.originalPostId.isNotBlank()) {
        Spacer(modifier = Modifier.height(10.dp))
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(12.dp)) {
            Text(
              text = post.originalAuthorName.ifBlank { "Original Post" },
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
            )
            if (post.originalContent.isNotBlank()) {
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = post.originalContent,
                style = MaterialTheme.typography.bodyMedium,
              )
            }
            if (post.originalMediaUrl.isNotBlank()) {
              Spacer(modifier = Modifier.height(8.dp))
              MediaImage(
                urlOrDataUri = post.originalMediaUrl,
                contentDescription = "Reposted media",
                onClick = { onImageClick(post.originalMediaUrl) },
              )
            }
          }
        }
      }

      // Counts bar
      Spacer(modifier = Modifier.height(10.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = "${post.likesCount} likes",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = "${post.commentsCount} comments • ${post.sharesCount} shares",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      Spacer(modifier = Modifier.height(8.dp))
      HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
      Spacer(modifier = Modifier.height(4.dp))

      // Action bar
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
      ) {
        PostActionButton(
          icon = if (isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
          label = if (isLiked) "Liked" else "Like",
          tint = if (isLiked) CoralHeart else MaterialTheme.colorScheme.onSurfaceVariant,
          onClick = onLikeClick,
          modifier = Modifier.weight(1f).testTag("like_button_${post.id}"),
        )
        PostActionButton(
          icon = Icons.AutoMirrored.Outlined.Comment,
          label = "Comment",
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          onClick = onCommentClick,
          modifier = Modifier.weight(1f).testTag("comment_button_${post.id}"),
        )
        PostActionButton(
          icon = Icons.Filled.Repeat,
          label = "Repost",
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          onClick = onRepostClick,
          modifier = Modifier.weight(1f).testTag("repost_button_${post.id}"),
        )
        PostActionButton(
          icon = Icons.Outlined.Share,
          label = "Share",
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          onClick = onShareClick,
          modifier = Modifier.weight(1f).testTag("share_button_${post.id}"),
        )
      }
    }
  }
}

@Composable
private fun PostActionButton(
  icon: ImageVector,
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
        .padding(vertical = 8.dp, horizontal = 4.dp),
    horizontalArrangement = Arrangement.Center,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(18.dp))
    Spacer(modifier = Modifier.width(5.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.labelMedium,
      color = tint,
      maxLines = 1,
    )
  }
}

@Composable
fun EmptyStateCard(
  icon: ImageVector,
  title: String,
  subtitle: String,
  modifier: Modifier = Modifier,
) {
  Card(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(28.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Box(
        modifier =
          Modifier
            .size(56.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(28.dp),
        )
      }
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}
