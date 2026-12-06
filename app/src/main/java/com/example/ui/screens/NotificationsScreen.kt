package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Comment
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.MediaHelper
import com.example.model.NotificationItem
import com.example.model.UiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.UserAvatar
import com.example.ui.theme.CobaltBlue
import com.example.ui.theme.CoralHeart
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.VerifiedBlue

@Composable
fun NotificationsScreen(
  notificationsState: UiState<List<NotificationItem>>,
  onMarkRead: (String) -> Unit,
  onMarkAllRead: (List<NotificationItem>) -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    when (notificationsState) {
      is UiState.Loading -> {
        CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
      }
      is UiState.Error -> {
        Box(modifier = Modifier.widthIn(max = 640.dp).padding(16.dp)) {
          EmptyStateCard(Icons.Outlined.NotificationsNone, "Unable to load alerts", notificationsState.message)
        }
      }
      is UiState.Success -> {
        val list = notificationsState.data
        val unreadCount = list.count { !it.read }
        LazyColumn(
          modifier = Modifier.widthIn(max = 640.dp).fillMaxSize(),
          contentPadding = PaddingValues(14.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          item(key = "notif_header") {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = if (unreadCount > 0) "Notifications ($unreadCount new)" else "Notifications",
                style = MaterialTheme.typography.titleLarge,
              )
              if (unreadCount > 0) {
                TextButton(onClick = { onMarkAllRead(list) }) {
                  Text("Mark all read")
                }
              }
            }
          }

          if (list.isEmpty()) {
            item(key = "notif_empty") {
              EmptyStateCard(
                icon = Icons.Outlined.NotificationsNone,
                title = "You're all caught up",
                subtitle = "Likes, comments, friend requests, messages, and blue badge updates appear here.",
              )
            }
          } else {
            items(list, key = { it.id }) { item ->
              val (badgeIcon, badgeColor) =
                when (item.type) {
                  "like" -> Icons.Outlined.FavoriteBorder to CoralHeart
                  "comment" -> Icons.AutoMirrored.Outlined.Comment to CobaltBlue
                  "repost" -> Icons.Outlined.Repeat to EmeraldSuccess
                  "friend_request", "friend_accepted", "follow" -> Icons.Outlined.PersonAdd to CobaltBlue
                  "message" -> Icons.Outlined.Forum to CobaltBlue
                  "verification" -> Icons.Outlined.Verified to VerifiedBlue
                  else -> Icons.Outlined.NotificationsNone to CobaltBlue
                }
              Card(
                shape = RoundedCornerShape(16.dp),
                colors =
                  CardDefaults.cardColors(
                    containerColor =
                      if (!item.read) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                      else MaterialTheme.colorScheme.surface
                  ),
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                modifier =
                  Modifier
                    .fillMaxWidth()
                    .clickable { if (!item.read) onMarkRead(item.id) },
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(14.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Box {
                    UserAvatar(name = item.actorName, avatarUrl = item.actorAvatarUrl, size = 44.dp)
                    Box(
                      modifier =
                        Modifier
                          .align(Alignment.BottomEnd)
                          .size(20.dp)
                          .clip(CircleShape)
                          .background(badgeColor),
                      contentAlignment = Alignment.Center,
                    ) {
                      Icon(
                        imageVector = badgeIcon,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(12.dp),
                      )
                    }
                  }
                  Spacer(Modifier.width(12.dp))
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = item.title,
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = if (!item.read) FontWeight.Bold else FontWeight.SemiBold,
                    )
                    Text(
                      text = item.body,
                      style = MaterialTheme.typography.bodyMedium,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                      text = MediaHelper.formatRelativeTime(item.createdAt),
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  if (!item.read) {
                    Box(
                      modifier =
                        Modifier
                          .size(10.dp)
                          .clip(CircleShape)
                          .background(CobaltBlue)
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
}
