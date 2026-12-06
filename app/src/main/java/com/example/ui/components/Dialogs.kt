package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.MediaHelper
import com.example.model.Comment
import com.example.model.Post
import com.example.model.UiState
import com.example.model.UserProfile

@Composable
fun CreatePostDialog(
  allowMediaPosts: Boolean,
  initialMediaType: String = "text",
  onDismiss: () -> Unit,
  onSubmit: (content: String, mediaType: String, mediaUrl: String?, videoCaption: String?) -> Unit,
) {
  val context = LocalContext.current
  var content by remember { mutableStateOf("") }
  var mediaType by remember { mutableStateOf(if (allowMediaPosts) initialMediaType else "text") }
  var mediaUrl by remember { mutableStateOf("") }
  var videoCaption by remember { mutableStateOf("") }
  var statusMsg by remember { mutableStateOf<String?>(null) }

  val photoPicker =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
      if (uri != null) {
        val encoded = MediaHelper.encodeImageUriToDataUri(context, uri)
        if (encoded != null) {
          mediaUrl = encoded
          mediaType = "photo"
          statusMsg = "Photo attached"
        } else {
          statusMsg = "Could not process selected photo"
        }
      }
    }

  val videoPicker =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
      if (uri != null) {
        mediaUrl = uri.toString()
        mediaType = "video"
        statusMsg = "Video selected"
      }
    }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      shape = RoundedCornerShape(22.dp),
      color = MaterialTheme.colorScheme.surface,
      tonalElevation = 4.dp,
    ) {
      Column(
        modifier = Modifier.padding(18.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("Create Post", style = MaterialTheme.typography.titleLarge)
          IconButton(onClick = onDismiss) {
            Icon(Icons.Filled.Close, contentDescription = "Close")
          }
        }

        if (allowMediaPosts) {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
              selected = mediaType == "text",
              onClick = { mediaType = "text"; mediaUrl = "" },
              label = { Text("Text") },
              leadingIcon = { Icon(Icons.Outlined.TextFields, contentDescription = null, modifier = Modifier.size(16.dp)) },
            )
            FilterChip(
              selected = mediaType == "photo",
              onClick = { mediaType = "photo" },
              label = { Text("Photo") },
              leadingIcon = { Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp)) },
            )
            FilterChip(
              selected = mediaType == "video",
              onClick = { mediaType = "video" },
              label = { Text("Video") },
              leadingIcon = { Icon(Icons.Outlined.Videocam, contentDescription = null, modifier = Modifier.size(16.dp)) },
            )
          }
        }

        OutlinedTextField(
          value = content,
          onValueChange = { content = it },
          label = { Text("Share an update with your friends...") },
          modifier = Modifier.fillMaxWidth().heightIn(min = 110.dp).testTag("create_post_content_input"),
          maxLines = 6,
        )

        if (mediaType == "photo" && allowMediaPosts) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            OutlinedButton(
              onClick = {
                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
              },
              modifier = Modifier.testTag("pick_post_photo_button"),
            ) {
              Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("Pick Photo")
            }
            if (mediaUrl.startsWith("data:image")) {
              Text("Image ready", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            }
          }
          if (!mediaUrl.startsWith("data:image")) {
            OutlinedTextField(
              value = mediaUrl,
              onValueChange = { mediaUrl = it },
              label = { Text("Or paste HTTPS photo URL") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )
          } else {
            MediaImage(urlOrDataUri = mediaUrl, contentDescription = "Selected post photo")
          }
        } else if (mediaType == "video" && allowMediaPosts) {
          OutlinedButton(
            onClick = {
              videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
            },
          ) {
            Icon(Icons.Outlined.Videocam, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Pick Video")
          }
          OutlinedTextField(
            value = mediaUrl,
            onValueChange = { mediaUrl = it },
            label = { Text("Video URL (YouTube, MP4, or selected clip)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = videoCaption,
            onValueChange = { videoCaption = it },
            label = { Text("Video title / caption (optional)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
        }

        if (statusMsg != null) {
          Text(
            text = statusMsg!!,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.primary,
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.End,
        ) {
          TextButton(onClick = onDismiss) { Text("Cancel") }
          Spacer(Modifier.width(8.dp))
          Button(
            onClick = {
              onSubmit(content, mediaType, mediaUrl.ifBlank { null }, videoCaption.ifBlank { null })
              onDismiss()
            },
            enabled = content.isNotBlank() || mediaUrl.isNotBlank(),
            modifier = Modifier.testTag("submit_post_button"),
          ) {
            Text("Publish")
          }
        }
      }
    }
  }
}

@Composable
fun CommentsDialog(
  post: Post,
  commentsState: UiState<List<Comment>>,
  usersMap: Map<String, UserProfile>,
  onDismiss: () -> Unit,
  onSendComment: (String) -> Unit,
) {
  var commentText by remember { mutableStateOf("") }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier = Modifier.fillMaxWidth().padding(16.dp).heightIn(min = 340.dp, max = 560.dp),
      shape = RoundedCornerShape(22.dp),
      color = MaterialTheme.colorScheme.surface,
    ) {
      Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("Comments (${post.commentsCount})", style = MaterialTheme.typography.titleLarge)
          IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, contentDescription = "Close") }
        }
        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
          when (commentsState) {
            is UiState.Loading -> Text("Loading comments...", style = MaterialTheme.typography.bodyMedium)
            is UiState.Error -> Text(commentsState.message, color = MaterialTheme.colorScheme.error)
            is UiState.Success -> {
              if (commentsState.data.isEmpty()) {
                Text(
                  "No comments yet. Start the conversation!",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.align(Alignment.Center),
                )
              } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                  items(commentsState.data, key = { it.id }) { comment ->
                    val author = usersMap[comment.authorId]
                    val name = author?.displayName ?: comment.authorName
                    val verified = author?.verified ?: comment.authorVerified
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      verticalAlignment = Alignment.Top,
                    ) {
                      UserAvatar(
                        name = name,
                        avatarUrl = author?.avatarUrl ?: comment.authorAvatarUrl,
                        size = 34.dp,
                      )
                      Spacer(Modifier.width(8.dp))
                      Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.weight(1f),
                      ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                          Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(name, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            if (verified) {
                              Spacer(Modifier.width(4.dp))
                              VerifiedBadge(size = 14.dp)
                            }
                            Spacer(Modifier.width(6.dp))
                            Text(
                              MediaHelper.formatRelativeTime(comment.createdAt),
                              style = MaterialTheme.typography.labelSmall,
                              color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                          }
                          Spacer(Modifier.height(3.dp))
                          Text(comment.text, style = MaterialTheme.typography.bodyMedium)
                        }
                      }
                    }
                  }
                }
              }
            }
          }
        }

        Spacer(Modifier.height(8.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          OutlinedTextField(
            value = commentText,
            onValueChange = { commentText = it },
            placeholder = { Text("Write a comment...") },
            modifier = Modifier.weight(1f).testTag("comment_input"),
            maxLines = 3,
          )
          Spacer(Modifier.width(8.dp))
          IconButton(
            onClick = {
              if (commentText.isNotBlank()) {
                onSendComment(commentText)
                commentText = ""
              }
            },
            modifier = Modifier.testTag("send_comment_button"),
          ) {
            Icon(
              Icons.AutoMirrored.Filled.Send,
              contentDescription = "Send comment",
              tint = MaterialTheme.colorScheme.primary,
            )
          }
        }
      }
    }
  }
}

@Composable
fun RepostDialog(
  post: Post,
  onDismiss: () -> Unit,
  onConfirmRepost: (String) -> Unit,
) {
  var commentary by remember { mutableStateOf("") }
  Dialog(onDismissRequest = onDismiss) {
    Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface) {
      Column(
        modifier = Modifier.padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text("Repost to Your Feed", style = MaterialTheme.typography.titleLarge)
        OutlinedTextField(
          value = commentary,
          onValueChange = { commentary = it },
          label = { Text("Add your thoughts (optional)") },
          modifier = Modifier.fillMaxWidth(),
          maxLines = 4,
        )
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
        ) {
          Column(modifier = Modifier.padding(10.dp)) {
            Text(post.authorName, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            Text(post.content.take(160), style = MaterialTheme.typography.bodySmall)
          }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
          TextButton(onClick = onDismiss) { Text("Cancel") }
          Spacer(Modifier.width(8.dp))
          Button(
            onClick = {
              onConfirmRepost(commentary)
              onDismiss()
            },
          ) {
            Text("Repost")
          }
        }
      }
    }
  }
}

@Composable
fun EditProfileDialog(
  profile: UserProfile,
  onDismiss: () -> Unit,
  onSave: (
    displayName: String,
    username: String,
    bio: String,
    location: String,
    workplace: String,
    avatarUrl: String?,
    coverUrl: String?,
  ) -> Unit,
) {
  val context = LocalContext.current
  var displayName by remember { mutableStateOf(profile.displayName) }
  var username by remember { mutableStateOf(profile.username) }
  var bio by remember { mutableStateOf(profile.bio) }
  var location by remember { mutableStateOf(profile.location) }
  var workplace by remember { mutableStateOf(profile.workplace) }
  var newAvatarUrl by remember { mutableStateOf<String?>(null) }
  var newCoverUrl by remember { mutableStateOf<String?>(null) }

  val avatarPicker =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) newAvatarUrl = MediaHelper.encodeImageUriToDataUri(context, uri)
    }
  val coverPicker =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) newCoverUrl = MediaHelper.encodeImageUriToDataUri(context, uri)
    }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      shape = RoundedCornerShape(22.dp),
      color = MaterialTheme.colorScheme.surface,
    ) {
      Column(
        modifier = Modifier.padding(18.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("Edit Profile", style = MaterialTheme.typography.titleLarge)
          IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, contentDescription = "Close") }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedButton(
            onClick = {
              avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            modifier = Modifier.weight(1f),
          ) {
            Text(if (newAvatarUrl != null) "Avatar Ready" else "Change Avatar")
          }
          OutlinedButton(
            onClick = {
              coverPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            modifier = Modifier.weight(1f),
          ) {
            Text(if (newCoverUrl != null) "Cover Ready" else "Change Cover")
          }
        }

        OutlinedTextField(
          value = displayName,
          onValueChange = { displayName = it },
          label = { Text("Full Name") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = username,
          onValueChange = { username = it },
          label = { Text("Username") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = bio,
          onValueChange = { bio = it },
          label = { Text("Bio") },
          maxLines = 3,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = workplace,
          onValueChange = { workplace = it },
          label = { Text("Work or Education") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = location,
          onValueChange = { location = it },
          label = { Text("Location") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
          TextButton(onClick = onDismiss) { Text("Cancel") }
          Spacer(Modifier.width(8.dp))
          Button(
            onClick = {
              onSave(displayName, username, bio, location, workplace, newAvatarUrl, newCoverUrl)
              onDismiss()
            },
            enabled = displayName.isNotBlank() && username.trim().length >= 2,
          ) {
            Text("Save Changes")
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VerificationApplicationDialog(
  initialName: String,
  onDismiss: () -> Unit,
  onSubmit: (
    category: String,
    fullName: String,
    documentType: String,
    documentNumberMasked: String,
    documentImageData: String,
    reason: String,
  ) -> Unit,
) {
  val context = LocalContext.current
  val categories = listOf("Creator", "Public Figure", "Journalist", "Organization", "Brand", "Community Leader")
  val docTypes = listOf("National ID", "Passport", "Driver License", "Official Card")
  var selectedCategory by remember { mutableStateOf(categories.first()) }
  var selectedDocType by remember { mutableStateOf(docTypes.first()) }
  var fullName by remember { mutableStateOf(initialName) }
  var docNumber by remember { mutableStateOf("") }
  var docImageData by remember { mutableStateOf("") }
  var reason by remember { mutableStateOf("") }

  val docPicker =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) {
        docImageData = MediaHelper.encodeImageUriToDataUri(context, uri) ?: ""
      }
    }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      shape = RoundedCornerShape(22.dp),
      color = MaterialTheme.colorScheme.surface,
    ) {
      Column(
        modifier = Modifier.padding(18.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            VerifiedBadge(size = 22.dp)
            Spacer(Modifier.width(8.dp))
            Text("Apply for Blue Badge", style = MaterialTheme.typography.titleLarge)
          }
          IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, contentDescription = "Close") }
        }

        Text(
          "Your submitted ID document is encrypted in transit and strictly restricted so only you and the authorized Mero Sathi Admin can review it.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Text("Category", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          categories.forEach { cat ->
            FilterChip(
              selected = selectedCategory == cat,
              onClick = { selectedCategory = cat },
              label = { Text(cat) },
            )
          }
        }

        OutlinedTextField(
          value = fullName,
          onValueChange = { fullName = it },
          label = { Text("Full Legal Name (matches ID)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )

        Text("Document Type", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          docTypes.forEach { type ->
            FilterChip(
              selected = selectedDocType == type,
              onClick = { selectedDocType = type },
              label = { Text(type) },
            )
          }
        }

        OutlinedTextField(
          value = docNumber,
          onValueChange = { docNumber = it },
          label = { Text("Masked / Reference ID Number (e.g. ****1234)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )

        OutlinedButton(
          onClick = {
            docPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
          },
          modifier = Modifier.fillMaxWidth(),
        ) {
          Icon(Icons.Outlined.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text(if (docImageData.isNotBlank()) "Private Document Attached ✓" else "Upload Private Verification Document")
        }

        if (docImageData.isNotBlank()) {
          MediaImage(urlOrDataUri = docImageData, contentDescription = "Uploaded verification document")
        }

        OutlinedTextField(
          value = reason,
          onValueChange = { reason = it },
          label = { Text("Why should this account be verified? (min 10 chars)") },
          maxLines = 4,
          modifier = Modifier.fillMaxWidth(),
        )

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
          TextButton(onClick = onDismiss) { Text("Cancel") }
          Spacer(Modifier.width(8.dp))
          Button(
            onClick = {
              onSubmit(selectedCategory, fullName, selectedDocType, docNumber, docImageData, reason)
              onDismiss()
            },
            enabled =
              fullName.trim().length >= 2 &&
                docNumber.trim().length >= 2 &&
                docImageData.length >= 10 &&
                reason.trim().length >= 10,
            modifier = Modifier.testTag("submit_verification_button"),
          ) {
            Icon(Icons.Outlined.Badge, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Submit Application")
          }
        }
      }
    }
  }
}

@Composable
fun ReportDialog(
  targetSummary: String,
  onDismiss: () -> Unit,
  onSubmit: (String) -> Unit,
) {
  var reason by remember { mutableStateOf("") }
  Dialog(onDismissRequest = onDismiss) {
    Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface) {
      Column(
        modifier = Modifier.padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text("Report Content", style = MaterialTheme.typography.titleLarge)
        Text(
          "Reporting: ${targetSummary.take(80)}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
          value = reason,
          onValueChange = { reason = it },
          label = { Text("Reason (spam, harassment, misinformation...)") },
          maxLines = 4,
          modifier = Modifier.fillMaxWidth(),
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
          TextButton(onClick = onDismiss) { Text("Cancel") }
          Spacer(Modifier.width(8.dp))
          Button(
            onClick = {
              onSubmit(reason)
              onDismiss()
            },
            enabled = reason.trim().length >= 3,
          ) {
            Text("Submit Report")
          }
        }
      }
    }
  }
}

@Composable
fun MediaPreviewDialog(
  urlOrDataUri: String,
  onDismiss: () -> Unit,
) {
  val decoded = remember(urlOrDataUri) { MediaHelper.decodeCoilModel(urlOrDataUri) }
  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Box(
      modifier =
        Modifier
          .fillMaxSize()
          .background(Color.Black.copy(alpha = 0.92f))
          .clickable { onDismiss() },
      contentAlignment = Alignment.Center,
    ) {
      if (decoded != null) {
        AsyncImage(
          model = decoded,
          contentDescription = "Full media preview",
          contentScale = ContentScale.Fit,
          modifier = Modifier.fillMaxWidth().padding(16.dp),
        )
      }
      IconButton(
        onClick = onDismiss,
        modifier =
          Modifier
            .align(Alignment.TopEnd)
            .padding(20.dp)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.6f)),
      ) {
        Icon(Icons.Filled.Close, contentDescription = "Close preview", tint = Color.White)
      }
    }
  }
}
