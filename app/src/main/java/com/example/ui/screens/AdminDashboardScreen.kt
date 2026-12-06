package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.MediaHelper
import com.example.model.AppSettings
import com.example.model.ContentReport
import com.example.model.Post
import com.example.model.UserProfile
import com.example.model.VerificationApplication
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MediaImage
import com.example.ui.components.UserAvatar
import com.example.ui.components.VerifiedBadge
import com.example.ui.theme.CobaltBlue
import com.example.ui.theme.EmeraldSuccess

@Composable
fun AdminDashboardScreen(
  isAdmin: Boolean,
  users: List<UserProfile>,
  posts: List<Post>,
  verificationApps: List<VerificationApplication>,
  reports: List<ContentReport>,
  appSettings: AppSettings,
  onBack: () -> Unit,
  onReviewVerification: (VerificationApplication, Boolean, String) -> Unit,
  onToggleUserVerified: (UserProfile) -> Unit,
  onToggleUserSuspended: (UserProfile) -> Unit,
  onDeletePost: (String) -> Unit,
  onUpdateReportStatus: (String, String) -> Unit,
  onSaveAppSettings: (String, Boolean, Boolean, String) -> Unit,
  onPreviewMedia: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler { onBack() }

  if (!isAdmin) {
    Column(modifier = modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
      EmptyStateCard(
        icon = Icons.Outlined.Lock,
        title = "Admin Access Restricted",
        subtitle = "Only the authorized Mero Sathi owner account can access moderation, verification approvals, and app settings.",
      )
      Spacer(Modifier.height(16.dp))
      Button(onClick = onBack) { Text("Return to App") }
    }
    return
  }

  var selectedTab by remember { mutableStateOf("verify") }
  val pendingApps = remember(verificationApps) { verificationApps.filter { it.status == "pending" } }
  val openReports = remember(reports) { reports.filter { it.status == "open" } }

  Column(modifier = modifier.fillMaxSize()) {
    Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_button")) {
          Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
        }
        Icon(Icons.Outlined.AdminPanelSettings, contentDescription = null, tint = CobaltBlue)
        Spacer(Modifier.width(8.dp))
        Column {
          Text("Admin Dashboard", style = MaterialTheme.typography.titleLarge)
          Text(
            "${users.size} users • ${pendingApps.size} pending badges • ${openReports.size} open reports",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
    HorizontalDivider()

    LazyRow(
      contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      item {
        FilterChip(
          selected = selectedTab == "verify",
          onClick = { selectedTab = "verify" },
          label = { Text("Verification (${pendingApps.size})") },
        )
      }
      item {
        FilterChip(
          selected = selectedTab == "users",
          onClick = { selectedTab = "users" },
          label = { Text("Users (${users.size})") },
        )
      }
      item {
        FilterChip(
          selected = selectedTab == "posts",
          onClick = { selectedTab = "posts" },
          label = { Text("Posts (${posts.size})") },
        )
      }
      item {
        FilterChip(
          selected = selectedTab == "reports",
          onClick = { selectedTab = "reports" },
          label = { Text("Reports (${openReports.size})") },
        )
      }
      item {
        FilterChip(
          selected = selectedTab == "settings",
          onClick = { selectedTab = "settings" },
          label = { Text("Settings") },
        )
      }
    }

    Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
      LazyColumn(
        modifier = Modifier.widthIn(max = 680.dp).fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        when (selectedTab) {
          "verify" -> {
            if (verificationApps.isEmpty()) {
              item {
                EmptyStateCard(
                  icon = Icons.Outlined.Verified,
                  title = "No Verification Applications",
                  subtitle = "When users apply for the blue badge with ID documents, their applications will appear here.",
                )
              }
            } else {
              items(verificationApps, key = { it.id }) { app ->
                VerificationReviewCard(
                  app = app,
                  onApprove = { note -> onReviewVerification(app, true, note) },
                  onReject = { note -> onReviewVerification(app, false, note) },
                  onPreviewMedia = onPreviewMedia,
                )
              }
            }
          }
          "users" -> {
            items(users, key = { it.uid }) { user ->
              Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
              ) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    UserAvatar(name = user.displayName, avatarUrl = user.avatarUrl, size = 44.dp)
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                      Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(user.displayName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        if (user.verified) {
                          Spacer(Modifier.width(5.dp))
                          VerifiedBadge(size = 16.dp)
                        }
                      }
                      Text(
                        "@${user.username} • ${if (user.suspended) "Suspended" else "Active"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (user.suspended) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }
                  }
                  Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                      onClick = { onToggleUserVerified(user) },
                      modifier = Modifier.weight(1f),
                      colors = ButtonDefaults.buttonColors(containerColor = if (user.verified) MaterialTheme.colorScheme.surfaceVariant else CobaltBlue),
                    ) {
                      Icon(Icons.Outlined.Verified, contentDescription = null, modifier = Modifier.size(16.dp))
                      Spacer(Modifier.width(6.dp))
                      Text(if (user.verified) "Remove Tick" else "Grant Blue Tick")
                    }
                    OutlinedButton(
                      onClick = { onToggleUserSuspended(user) },
                      modifier = Modifier.weight(1f),
                    ) {
                      Icon(Icons.Outlined.Block, contentDescription = null, modifier = Modifier.size(16.dp))
                      Spacer(Modifier.width(6.dp))
                      Text(if (user.suspended) "Restore" else "Suspend")
                    }
                  }
                }
              }
            }
          }
          "posts" -> {
            items(posts, key = { it.id }) { post ->
              Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(14.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                      "${post.authorName} • ${post.mediaType.uppercase()} • ${MediaHelper.formatRelativeTime(post.createdAt)}",
                      style = MaterialTheme.typography.labelMedium,
                      fontWeight = FontWeight.Bold,
                    )
                    Text(post.content.ifBlank { "[Media post]" }, style = MaterialTheme.typography.bodyMedium, maxLines = 3)
                  }
                  IconButton(onClick = { onDeletePost(post.id) }) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete post", tint = MaterialTheme.colorScheme.error)
                  }
                }
              }
            }
          }
          "reports" -> {
            if (reports.isEmpty()) {
              item {
                EmptyStateCard(
                  icon = Icons.Outlined.CheckCircle,
                  title = "No Moderation Reports",
                  subtitle = "Community reports will appear here for review.",
                )
              }
            } else {
              items(reports, key = { it.id }) { report ->
                Card(
                  shape = RoundedCornerShape(16.dp),
                  colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                  border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                ) {
                  Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                      "${report.targetType.uppercase()} Report • Status: ${report.status.uppercase()}",
                      style = MaterialTheme.typography.labelLarge,
                      fontWeight = FontWeight.Bold,
                      color = if (report.status == "open") MaterialTheme.colorScheme.error else EmeraldSuccess,
                    )
                    Text("Reported by ${report.reporterName}: ${report.reason}", style = MaterialTheme.typography.bodyMedium)
                    if (report.targetSummary.isNotBlank()) {
                      Text("Target: ${report.targetSummary}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (report.status == "open") {
                      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                          onClick = {
                            if (report.targetType == "post") onDeletePost(report.targetId)
                            onUpdateReportStatus(report.id, "resolved")
                          },
                          modifier = Modifier.weight(1f),
                        ) {
                          Text(if (report.targetType == "post") "Delete & Resolve" else "Resolve")
                        }
                        OutlinedButton(
                          onClick = { onUpdateReportStatus(report.id, "dismissed") },
                          modifier = Modifier.weight(1f),
                        ) {
                          Text("Dismiss")
                        }
                      }
                    }
                  }
                }
              }
            }
          }
          "settings" -> {
            item(key = "settings_form") {
              AdminSettingsEditor(
                initial = appSettings,
                onSave = onSaveAppSettings,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun VerificationReviewCard(
  app: VerificationApplication,
  onApprove: (String) -> Unit,
  onReject: (String) -> Unit,
  onPreviewMedia: (String) -> Unit,
) {
  var reviewNote by remember { mutableStateOf(app.reviewNote) }
  Card(
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          UserAvatar(name = app.applicantName, avatarUrl = app.applicantAvatarUrl, size = 40.dp)
          Spacer(Modifier.width(10.dp))
          Column {
            Text(app.applicantName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("${app.category} • ${app.documentType} (${app.documentNumberMasked})", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
        }
        Surface(
          color =
            when (app.status) {
              "approved" -> EmeraldSuccess.copy(alpha = 0.16f)
              "rejected" -> MaterialTheme.colorScheme.errorContainer
              else -> MaterialTheme.colorScheme.primaryContainer
            },
          shape = RoundedCornerShape(8.dp),
        ) {
          Text(
            text = app.status.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          )
        }
      }

      Text("Legal Name: ${app.fullName}", style = MaterialTheme.typography.bodyMedium)
      Text(app.reason, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

      if (app.documentImageData.isNotBlank()) {
        MediaImage(
          urlOrDataUri = app.documentImageData,
          contentDescription = "Private ID document",
          onClick = { onPreviewMedia(app.documentImageData) },
        )
      }

      if (app.status == "pending") {
        OutlinedTextField(
          value = reviewNote,
          onValueChange = { reviewNote = it },
          label = { Text("Admin review note") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Button(
            onClick = { onApprove(reviewNote) },
            colors = ButtonDefaults.buttonColors(containerColor = CobaltBlue, contentColor = Color.White),
            modifier = Modifier.weight(1f),
          ) {
            Text("Approve & Grant Badge")
          }
          OutlinedButton(
            onClick = { onReject(reviewNote) },
            modifier = Modifier.weight(1f),
          ) {
            Text("Reject")
          }
        }
      } else if (app.reviewNote.isNotBlank()) {
        Text("Review note: ${app.reviewNote}", style = MaterialTheme.typography.bodySmall)
      }
    }
  }
}

@Composable
private fun AdminSettingsEditor(
  initial: AppSettings,
  onSave: (String, Boolean, Boolean, String) -> Unit,
) {
  var banner by remember(initial.appBanner) { mutableStateOf(initial.appBanner) }
  var verificationOpen by remember(initial.verificationOpen) { mutableStateOf(initial.verificationOpen) }
  var allowMediaPosts by remember(initial.allowMediaPosts) { mutableStateOf(initial.allowMediaPosts) }
  var maintenanceNotice by remember(initial.maintenanceNotice) { mutableStateOf(initial.maintenanceNotice) }

  Card(
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
      Text("Platform Settings", style = MaterialTheme.typography.titleLarge)
      OutlinedTextField(
        value = banner,
        onValueChange = { banner = it },
        label = { Text("Global Announcement Banner") },
        modifier = Modifier.fillMaxWidth(),
      )
      OutlinedTextField(
        value = maintenanceNotice,
        onValueChange = { maintenanceNotice = it },
        label = { Text("Community / Maintenance Notice") },
        modifier = Modifier.fillMaxWidth(),
      )
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text("Accept Blue Badge Applications", style = MaterialTheme.typography.bodyMedium)
        Switch(checked = verificationOpen, onCheckedChange = { verificationOpen = it })
      }
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text("Allow Photo & Video Posts", style = MaterialTheme.typography.bodyMedium)
        Switch(checked = allowMediaPosts, onCheckedChange = { allowMediaPosts = it })
      }
      Button(
        onClick = { onSave(banner, verificationOpen, allowMediaPosts, maintenanceNotice) },
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text("Save App Settings")
      }
    }
  }
}
