package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.ModeComment
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.AppNotification
import com.example.data.NotificationKind
import com.example.data.UiState
import com.example.notifications.ReelPulseNotifier
import com.example.ui.ReelPulseViewModel
import com.example.ui.components.EmptySectionCard
import com.example.ui.components.PulseGradientButton
import com.example.ui.components.SelectablePill
import com.example.ui.theme.PulseAmber
import com.example.ui.theme.PulseCoral
import com.example.ui.theme.PulseCyan
import com.example.ui.theme.PulseMagenta
import com.example.ui.theme.PulseMint

@Composable
fun NotificationsScreen(
    viewModel: ReelPulseViewModel
) {
    val context = LocalContext.current
    val notificationsState by viewModel.notificationsState.collectAsStateWithLifecycle()
    val accountState by viewModel.accountState.collectAsStateWithLifecycle()
    val account = (accountState as? UiState.Success)?.data

    var hasNotifPermission by remember { mutableStateOf(ReelPulseNotifier.hasPermission(context)) }
    var selectedFilter by remember { mutableStateOf("ALL") }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.notifications_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Inline replies, boost actions & live push sync",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = account?.notificationsEnabled ?: true,
                    onCheckedChange = { enabled ->
                        viewModel.toggleNotifications(enabled)
                        if (enabled && !hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    },
                    modifier = Modifier.testTag("notifications_toggle")
                )
            }

            Spacer(Modifier.height(14.dp))

            // Real-time Interactive Push Banner
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = PulseAmber
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Interactive Push Actions",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = if (hasNotifPermission) {
                                    "Enabled! Reply or Boost straight from Android notification shade."
                                } else {
                                    "Allow notifications for real-time inline reply & boost alerts."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (!hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            OutlinedButton(
                                onClick = { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp)
                                    .testTag("grant_notif_permission_button")
                            ) {
                                Text("Enable Push")
                            }
                        }
                        PulseGradientButton(
                            text = "Send Live Alert",
                            icon = Icons.Rounded.Bolt,
                            onClick = {
                                if (!hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                                viewModel.triggerLiveNotification { notifId, title, body ->
                                    ReelPulseNotifier.showInteractiveNotification(
                                        context = context,
                                        notifDocId = notifId,
                                        reelId = "",
                                        title = title,
                                        body = body
                                    )
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("send_live_alert_button")
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // Filter Pills
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                listOf("ALL" to "All", "UNREAD" to "Unread", "VIP" to "VIP", "FUND" to "Fund").forEach { (key, label) ->
                    SelectablePill(
                        label = label,
                        selected = selectedFilter == key,
                        onClick = { selectedFilter = key },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            when (val state = notificationsState) {
                is UiState.Loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = PulseCoral)
                    }
                }

                is UiState.Error -> {
                    EmptySectionCard(
                        icon = Icons.Rounded.NotificationsNone,
                        title = "Couldn't load alerts",
                        subtitle = state.message
                    )
                }

                is UiState.Success -> {
                    val filtered = remember(state.data, selectedFilter) {
                        state.data.filter { n ->
                            when (selectedFilter) {
                                "UNREAD" -> !n.read
                                "VIP" -> n.type == "SUBSCRIPTION"
                                "FUND" -> n.type == "CREATOR_FUND" || n.type == "MILESTONE"
                                else -> true
                            }
                        }
                    }

                    if (filtered.isEmpty()) {
                        EmptySectionCard(
                            icon = Icons.Rounded.NotificationsNone,
                            title = "All caught up",
                            subtitle = "New real-time engagement, subscriber drops, and fund alerts show up here."
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(bottom = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(
                                items = filtered,
                                key = { it.id },
                                contentType = { "notification_card" }
                            ) { notif ->
                                InteractiveNotificationCard(
                                    notif = notif,
                                    onMarkRead = { viewModel.markNotificationRead(notif.id) },
                                    onQuickReply = { text -> viewModel.replyToNotification(notif.id, text) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InteractiveNotificationCard(
    notif: AppNotification,
    onMarkRead: () -> Unit,
    onQuickReply: (String) -> Unit
) {
    var replying by remember { mutableStateOf(false) }
    var draft by remember { mutableStateOf("") }

    val kind = NotificationKind.safeParse(notif.type)
    val (icon, tint) = when (kind) {
        NotificationKind.SUBSCRIPTION -> Icons.Rounded.AutoAwesome to PulseAmber
        NotificationKind.CREATOR_FUND -> Icons.Rounded.MonetizationOn to PulseMint
        NotificationKind.COMMENT -> Icons.Rounded.ModeComment to PulseCoral
        NotificationKind.FOLLOW -> Icons.Rounded.PersonAdd to PulseCyan
        NotificationKind.MILESTONE -> Icons.Rounded.Bolt to PulseMagenta
        else -> Icons.Rounded.Favorite to PulseCoral
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (!notif.read) {
            MaterialTheme.colorScheme.surfaceContainerHigh
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        modifier = Modifier
            .fillMaxWidth()
            .clickable { if (!notif.read) onMarkRead() }
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(tint.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = kind.name,
                        tint = tint,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = notif.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = if (!notif.read) FontWeight.Bold else FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        if (!notif.read) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(PulseCoral)
                            )
                        }
                    }
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = notif.body,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (notif.replied && notif.replyText.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = PulseMint.copy(alpha = 0.12f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = PulseMint,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "You replied: ${notif.replyText}",
                            style = MaterialTheme.typography.labelSmall,
                            color = PulseMint
                        )
                    }
                }
            } else if (replying) {
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { if (it.length <= 240) draft = it },
                        placeholder = { Text("Instant reply…") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("notif_reply_input")
                    )
                    Spacer(Modifier.width(8.dp))
                    IconButton(
                        onClick = {
                            if (draft.trim().isNotEmpty()) {
                                onQuickReply(draft)
                                draft = ""
                                replying = false
                            }
                        },
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                            .testTag("notif_send_reply_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "Send reply",
                            tint = Color.White
                        )
                    }
                }
            } else {
                Spacer(Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { replying = true }
                            .testTag("notif_quick_reply_chip")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Reply,
                                contentDescription = "Reply",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Quick Reply",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}
