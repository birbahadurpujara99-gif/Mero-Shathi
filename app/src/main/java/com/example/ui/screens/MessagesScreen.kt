package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.MediaHelper
import com.example.model.Conversation
import com.example.model.Message
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MediaImage
import com.example.ui.components.UserAvatar
import com.example.ui.components.VerifiedBadge

@Composable
fun MessagesScreen(
  currentUserId: String,
  conversationsState: UiState<List<Conversation>>,
  activeConversation: Conversation?,
  messagesState: UiState<List<Message>>,
  usersMap: Map<String, UserProfile>,
  allUsers: List<UserProfile>,
  onSelectConversation: (Conversation) -> Unit,
  onClearActiveConversation: () -> Unit,
  onStartChatWithUser: (UserProfile) -> Unit,
  onSendMessage: (Conversation, String, String?) -> Unit,
  onPreviewMedia: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  if (activeConversation != null) {
    BackHandler { onClearActiveConversation() }
    ChatThreadView(
      currentUserId = currentUserId,
      conversation = activeConversation,
      messagesState = messagesState,
      usersMap = usersMap,
      onBack = onClearActiveConversation,
      onSendMessage = { text, media -> onSendMessage(activeConversation, text, media) },
      onPreviewMedia = onPreviewMedia,
      modifier = modifier,
    )
    return
  }

  val otherUsers = remember(allUsers, currentUserId) { allUsers.filter { it.uid != currentUserId && !it.suspended } }

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.widthIn(max = 640.dp).fillMaxSize(),
      contentPadding = PaddingValues(14.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      if (otherUsers.isNotEmpty()) {
        item(key = "quick_start_chat") {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Start a Conversation", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
              items(otherUsers.take(15), key = { "chat_user_${it.uid}" }) { person ->
                Column(
                  horizontalAlignment = Alignment.CenterHorizontally,
                  modifier =
                    Modifier
                      .clip(RoundedCornerShape(12.dp))
                      .clickable { onStartChatWithUser(person) }
                      .padding(6.dp),
                ) {
                  UserAvatar(name = person.displayName, avatarUrl = person.avatarUrl, size = 50.dp)
                  Spacer(Modifier.height(4.dp))
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                      text = person.displayName.split(" ").firstOrNull() ?: person.displayName,
                      style = MaterialTheme.typography.labelMedium,
                      maxLines = 1,
                    )
                    if (person.verified) {
                      Spacer(Modifier.width(3.dp))
                      VerifiedBadge(size = 12.dp)
                    }
                  }
                }
              }
            }
          }
        }
      }

      item(key = "inbox_header") {
        Text("Messages", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
      }

      when (conversationsState) {
        is UiState.Loading -> {
          item {
            Box(Modifier.fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) {
              CircularProgressIndicator()
            }
          }
        }
        is UiState.Error -> {
          item {
            EmptyStateCard(Icons.Outlined.Forum, "Unable to load chats", conversationsState.message)
          }
        }
        is UiState.Success -> {
          if (conversationsState.data.isEmpty()) {
            item {
              EmptyStateCard(
                icon = Icons.Outlined.Forum,
                title = "No messages yet",
                subtitle = "Tap any member above or message a friend to start a private conversation.",
              )
            }
          } else {
            items(conversationsState.data, key = { it.id }) { conv ->
              val peerUid = conv.participants.firstOrNull { it != currentUserId } ?: ""
              val peer = usersMap[peerUid]
              val peerName = peer?.displayName ?: conv.participantNames[peerUid] ?: "Member"
              val peerAvatar = peer?.avatarUrl ?: conv.participantAvatars[peerUid]
              Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                modifier =
                  Modifier
                    .fillMaxWidth()
                    .clickable { onSelectConversation(conv) }
                    .testTag("conversation_${conv.id}"),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(14.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  UserAvatar(name = peerName, avatarUrl = peerAvatar, size = 48.dp)
                  Spacer(Modifier.width(12.dp))
                  Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                      Text(peerName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                      if (peer?.verified == true) {
                        Spacer(Modifier.width(4.dp))
                        VerifiedBadge(size = 15.dp)
                      }
                    }
                    Text(
                      text = conv.lastMessage.ifBlank { "Say Namaste!" },
                      style = MaterialTheme.typography.bodyMedium,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                  Text(
                    text = MediaHelper.formatRelativeTime(conv.updatedAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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

@Composable
private fun ChatThreadView(
  currentUserId: String,
  conversation: Conversation,
  messagesState: UiState<List<Message>>,
  usersMap: Map<String, UserProfile>,
  onBack: () -> Unit,
  onSendMessage: (String, String?) -> Unit,
  onPreviewMedia: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val peerUid = conversation.participants.firstOrNull { it != currentUserId } ?: ""
  val peer = usersMap[peerUid]
  val peerName = peer?.displayName ?: conversation.participantNames[peerUid] ?: "Chat"
  val peerAvatar = peer?.avatarUrl ?: conversation.participantAvatars[peerUid]

  var inputText by remember { mutableStateOf("") }
  var attachedImage by remember { mutableStateOf<String?>(null) }
  val listState = rememberLazyListState()

  val picker =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
      if (uri != null) attachedImage = MediaHelper.encodeImageUriToDataUri(context, uri)
    }

  val messageCount = (messagesState as? UiState.Success)?.data?.size ?: 0
  LaunchedEffect(messageCount) {
    if (messageCount > 0) {
      listState.animateScrollToItem(messageCount - 1)
    }
  }

  Column(modifier = modifier.fillMaxSize()) {
    Surface(
      color = MaterialTheme.colorScheme.surface,
      tonalElevation = 2.dp,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(onClick = onBack, modifier = Modifier.testTag("chat_back_button")) {
          Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to inbox")
        }
        UserAvatar(name = peerName, avatarUrl = peerAvatar, size = 38.dp)
        Spacer(Modifier.width(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(peerName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          if (peer?.verified == true) {
            Spacer(Modifier.width(5.dp))
            VerifiedBadge(size = 15.dp)
          }
        }
      }
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))

    Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
      when (messagesState) {
        is UiState.Loading -> CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
        is UiState.Error -> Text(messagesState.message, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(16.dp))
        is UiState.Success -> {
          if (messagesState.data.isEmpty()) {
            Text(
              "Start your private conversation with $peerName",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.align(Alignment.Center),
            )
          } else {
            LazyColumn(
              state = listState,
              modifier = Modifier.widthIn(max = 640.dp).fillMaxSize(),
              contentPadding = PaddingValues(14.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              items(messagesState.data, key = { it.id }) { msg ->
                val isMine = msg.senderId == currentUserId
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start,
                ) {
                  Surface(
                    shape =
                      RoundedCornerShape(
                        topStart = 16.dp,
                        topEnd = 16.dp,
                        bottomStart = if (isMine) 16.dp else 4.dp,
                        bottomEnd = if (isMine) 4.dp else 16.dp,
                      ),
                    color =
                      if (isMine) MaterialTheme.colorScheme.primary
                      else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.widthIn(max = 290.dp),
                  ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                      if (msg.mediaUrl.isNotBlank()) {
                        MediaImage(
                          urlOrDataUri = msg.mediaUrl,
                          contentDescription = "Chat image",
                          onClick = { onPreviewMedia(msg.mediaUrl) },
                        )
                        Spacer(Modifier.height(6.dp))
                      }
                      Text(
                        text = msg.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isMine) Color.White else MaterialTheme.colorScheme.onSurface,
                      )
                      Spacer(Modifier.height(3.dp))
                      Text(
                        text = MediaHelper.formatRelativeTime(msg.createdAt),
                        style = MaterialTheme.typography.labelSmall,
                        color =
                          if (isMine) Color.White.copy(alpha = 0.78f)
                          else MaterialTheme.colorScheme.onSurfaceVariant,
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

    if (attachedImage != null) {
      Surface(color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.fillMaxWidth()) {
        Row(
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("Photo attached to message", style = MaterialTheme.typography.labelMedium)
          Text(
            "Remove",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.clickable { attachedImage = null },
          )
        }
      }
    }

    Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 3.dp) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(
          onClick = {
            picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
          },
        ) {
          Icon(Icons.Outlined.PhotoLibrary, contentDescription = "Attach photo")
        }
        OutlinedTextField(
          value = inputText,
          onValueChange = { inputText = it },
          placeholder = { Text("Message $peerName...") },
          modifier = Modifier.weight(1f).testTag("chat_message_input"),
          maxLines = 4,
        )
        Spacer(Modifier.width(6.dp))
        IconButton(
          onClick = {
            if (inputText.isNotBlank() || attachedImage != null) {
              onSendMessage(inputText.ifBlank { "Sent a photo" }, attachedImage)
              inputText = ""
              attachedImage = null
            }
          },
          modifier = Modifier.testTag("chat_send_button"),
        ) {
          Icon(
            Icons.AutoMirrored.Filled.Send,
            contentDescription = "Send message",
            tint = MaterialTheme.colorScheme.primary,
          )
        }
      }
    }
  }
}
