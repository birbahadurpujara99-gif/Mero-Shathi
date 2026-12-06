package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.Follow
import com.example.model.FriendRequest
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.UserAvatar
import com.example.ui.components.VerifiedBadge

@Composable
fun FriendsScreen(
  currentUserId: String,
  usersState: UiState<List<UserProfile>>,
  friendRequestsState: UiState<List<FriendRequest>>,
  followingState: UiState<List<Follow>>,
  onSendFriendRequest: (UserProfile) -> Unit,
  onRespondFriendRequest: (FriendRequest, Boolean) -> Unit,
  onRemoveFriendOrCancel: (String) -> Unit,
  onToggleFollow: (UserProfile, Boolean) -> Unit,
  onMessageUser: (UserProfile) -> Unit,
  onOpenUserProfile: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  var searchQuery by remember { mutableStateOf("") }

  val users = (usersState as? UiState.Success)?.data ?: emptyList()
  val usersMap = remember(users) { users.associateBy { it.uid } }
  val requests = (friendRequestsState as? UiState.Success)?.data ?: emptyList()
  val followingUids =
    remember(followingState) {
      ((followingState as? UiState.Success)?.data ?: emptyList()).map { it.followingUid }.toSet()
    }

  val incomingPending = requests.filter { it.toUid == currentUserId && it.status == "pending" }
  val outgoingPending = requests.filter { it.fromUid == currentUserId && it.status == "pending" }
  val acceptedFriends = requests.filter { it.status == "accepted" }

  val connectedOrPendingUids =
    remember(requests, currentUserId) {
      requests
        .filter { it.status == "pending" || it.status == "accepted" }
        .mapNotNull { if (it.fromUid == currentUserId) it.toUid else it.fromUid }
        .toSet()
    }

  val discoverPeople =
    remember(users, currentUserId, connectedOrPendingUids, searchQuery) {
      users
        .filter { it.uid != currentUserId && !it.suspended }
        .filter {
          searchQuery.isBlank() ||
            it.displayName.contains(searchQuery, ignoreCase = true) ||
            it.username.contains(searchQuery, ignoreCase = true)
        }
    }

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.widthIn(max = 640.dp).fillMaxSize(),
      contentPadding = PaddingValues(14.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item(key = "friends_search") {
        OutlinedTextField(
          value = searchQuery,
          onValueChange = { searchQuery = it },
          leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = "Search people") },
          placeholder = { Text("Search people on Mero Sathi...") },
          singleLine = true,
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier.fillMaxWidth().testTag("friends_search_input"),
        )
      }

      if (incomingPending.isNotEmpty()) {
        item(key = "incoming_header") {
          Text(
            text = "Friend Requests (${incomingPending.size})",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
        }
        items(incomingPending, key = { "in_${it.id}" }) { req ->
          val sender = usersMap[req.fromUid]
          Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(12.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              UserAvatar(
                name = sender?.displayName ?: req.fromName,
                avatarUrl = sender?.avatarUrl ?: req.fromAvatarUrl,
                size = 48.dp,
                modifier = Modifier.clickable { onOpenUserProfile(req.fromUid) },
              )
              Spacer(Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Text(
                    text = sender?.displayName ?: req.fromName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                  )
                  if (sender?.verified == true) {
                    Spacer(Modifier.width(4.dp))
                    VerifiedBadge(size = 15.dp)
                  }
                }
                Text("Sent you a friend request", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  Button(
                    onClick = { onRespondFriendRequest(req, true) },
                    modifier = Modifier.weight(1f).testTag("accept_friend_${req.id}"),
                  ) {
                    Text("Accept")
                  }
                  OutlinedButton(
                    onClick = { onRespondFriendRequest(req, false) },
                    modifier = Modifier.weight(1f).testTag("reject_friend_${req.id}"),
                  ) {
                    Text("Decline")
                  }
                }
              }
            }
          }
        }
      }

      if (acceptedFriends.isNotEmpty()) {
        item(key = "friends_header") {
          Text(
            text = "Your Friends (${acceptedFriends.size})",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
        }
        items(acceptedFriends, key = { "friend_${it.id}" }) { req ->
          val friendUid = if (req.fromUid == currentUserId) req.toUid else req.fromUid
          val friendProfile =
            usersMap[friendUid]
              ?: UserProfile(
                uid = friendUid,
                displayName = if (req.fromUid == currentUserId) req.toName else req.fromName,
                avatarUrl = if (req.fromUid == currentUserId) req.toAvatarUrl else req.fromAvatarUrl,
              )
          val isFollowing = friendUid in followingUids
          PersonCard(
            profile = friendProfile,
            subtitle = "Friends • ${if (isFollowing) "Following" else "Connected"}",
            primaryLabel = "Message",
            onPrimaryClick = { onMessageUser(friendProfile) },
            secondaryLabel = if (isFollowing) "Unfollow" else "Follow",
            onSecondaryClick = { onToggleFollow(friendProfile, isFollowing) },
            tertiaryLabel = "Unfriend",
            onTertiaryClick = { onRemoveFriendOrCancel(req.id) },
            onCardClick = { onOpenUserProfile(friendUid) },
          )
        }
      }

      if (outgoingPending.isNotEmpty()) {
        item(key = "sent_header") {
          Text(
            text = "Sent Requests (${outgoingPending.size})",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
        }
        items(outgoingPending, key = { "out_${it.id}" }) { req ->
          val target =
            usersMap[req.toUid]
              ?: UserProfile(uid = req.toUid, displayName = req.toName, avatarUrl = req.toAvatarUrl)
          PersonCard(
            profile = target,
            subtitle = "Friend request pending",
            primaryLabel = "Cancel Request",
            onPrimaryClick = { onRemoveFriendOrCancel(req.id) },
            secondaryLabel = if (req.toUid in followingUids) "Unfollow" else "Follow",
            onSecondaryClick = { onToggleFollow(target, req.toUid in followingUids) },
            onCardClick = { onOpenUserProfile(req.toUid) },
          )
        }
      }

      item(key = "discover_header") {
        Text(
          text = "Discover People",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
      }

      val suggestions = discoverPeople.filter { it.uid !in connectedOrPendingUids || searchQuery.isNotBlank() }
      if (suggestions.isEmpty()) {
        item(key = "discover_empty") {
          EmptyStateCard(
            icon = Icons.Outlined.Group,
            title = "No matching members found",
            subtitle = "As more people sign in to Mero Sathi, they will appear here so you can add friends and follow them.",
          )
        }
      } else {
        items(suggestions, key = { "person_${it.uid}" }) { person ->
          val isFollowing = person.uid in followingUids
          val existingReq = requests.firstOrNull { (it.fromUid == person.uid || it.toUid == person.uid) && it.status != "rejected" }
          val primaryLabel =
            when {
              existingReq?.status == "accepted" -> "Message"
              existingReq?.status == "pending" -> "Pending"
              else -> "Add Friend"
            }
          PersonCard(
            profile = person,
            subtitle = "@${person.username}${if (person.location.isNotBlank()) " • ${person.location}" else ""}",
            primaryLabel = primaryLabel,
            onPrimaryClick = {
              when (existingReq?.status) {
                "accepted" -> onMessageUser(person)
                "pending" -> Unit
                else -> onSendFriendRequest(person)
              }
            },
            secondaryLabel = if (isFollowing) "Following" else "Follow",
            onSecondaryClick = { onToggleFollow(person, isFollowing) },
            onCardClick = { onOpenUserProfile(person.uid) },
          )
        }
      }
    }
  }
}

@Composable
private fun PersonCard(
  profile: UserProfile,
  subtitle: String,
  primaryLabel: String,
  onPrimaryClick: () -> Unit,
  secondaryLabel: String,
  onSecondaryClick: () -> Unit,
  tertiaryLabel: String? = null,
  onTertiaryClick: (() -> Unit)? = null,
  onCardClick: () -> Unit,
) {
  Card(
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
      Row(
        modifier =
          Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable { onCardClick() },
        verticalAlignment = Alignment.CenterVertically,
      ) {
        UserAvatar(name = profile.displayName, avatarUrl = profile.avatarUrl, size = 46.dp)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
              text = profile.displayName,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            if (profile.verified) {
              Spacer(Modifier.width(5.dp))
              VerifiedBadge(size = 15.dp)
            }
          }
          Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
      Spacer(Modifier.height(10.dp))
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Button(
          onClick = onPrimaryClick,
          modifier = Modifier.weight(1f),
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
        ) {
          if (primaryLabel == "Message") {
            Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(5.dp))
          } else if (primaryLabel == "Add Friend") {
            Icon(Icons.Outlined.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(5.dp))
          }
          Text(primaryLabel, maxLines = 1)
        }
        OutlinedButton(
          onClick = onSecondaryClick,
          modifier = Modifier.weight(1f),
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
        ) {
          Text(secondaryLabel, maxLines = 1)
        }
        if (tertiaryLabel != null && onTertiaryClick != null) {
          TextButton(onClick = onTertiaryClick) { Text(tertiaryLabel) }
        }
      }
    }
  }
}
