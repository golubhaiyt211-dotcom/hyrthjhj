package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PermMedia
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.CreatorProfile
import com.example.data.Reel
import com.example.data.ThemeMode
import com.example.data.UiState
import com.example.data.UserAccount
import com.example.ui.ReelPulseViewModel
import com.example.ui.components.CreatorAvatar
import com.example.ui.components.EmptySectionCard
import com.example.ui.components.PulseGradientButton
import com.example.ui.components.ReelMediaImage
import com.example.ui.components.SelectablePill
import com.example.ui.components.VerifiedCreatorTag
import com.example.ui.components.formatCompactCount
import com.example.ui.theme.PulseAmber
import com.example.ui.theme.PulseCoral
import com.example.ui.theme.PulseMint

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    viewModel: ReelPulseViewModel,
    themeMode: ThemeMode,
    ultraSmoothEnabled: Boolean,
    onThemeModeChanged: (ThemeMode) -> Unit,
    onUltraSmoothChanged: (Boolean) -> Unit,
    onSignOut: () -> Unit
) {
    val accountState by viewModel.accountState.collectAsStateWithLifecycle()
    val creatorsState by viewModel.creatorsState.collectAsStateWithLifecycle()
    val reelsState by viewModel.reelsState.collectAsStateWithLifecycle()
    val savedIds by viewModel.savedIds.collectAsStateWithLifecycle()
    val followingIds by viewModel.followingIds.collectAsStateWithLifecycle()
    val subscriptions by viewModel.subscriptions.collectAsStateWithLifecycle()

    val account = (accountState as? UiState.Success)?.data
    val allCreators = remember(creatorsState) {
        (creatorsState as? UiState.Success)?.data ?: emptyList()
    }
    val myCreator = remember(allCreators, viewModel.currentUserId) {
        allCreators.firstOrNull { it.creatorId == viewModel.currentUserId }
    }
    val allReels = remember(reelsState) {
        (reelsState as? UiState.Success)?.data ?: emptyList()
    }
    val myReels = remember(allReels, viewModel.currentUserId) {
        allReels.filter { it.authorId == viewModel.currentUserId }
    }
    val savedReels = remember(allReels, savedIds) {
        allReels.filter { savedIds.contains(it.id) }
    }
    val subIds = remember(subscriptions) {
        subscriptions.filter { it.active }.map { it.creatorId }.toSet()
    }
    val otherCreators = remember(allCreators, viewModel.currentUserId) {
        allCreators.filter { it.creatorId != viewModel.currentUserId }
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var showEditSheet by remember { mutableStateOf(false) }

    val scroll = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(scroll)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.widthIn(max = 680.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.profile_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                OutlinedButton(
                    onClick = onSignOut,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("sign_out_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Sign Out")
                }
            }

            Spacer(Modifier.height(16.dp))

            // Profile Header Card
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CreatorAvatar(
                            avatarKey = account?.avatarKey ?: "studio_desk",
                            avatarUri = account?.avatarUri.orEmpty(),
                            displayName = account?.displayName ?: "Creator",
                            size = 76.dp,
                            showVerifiedRing = true
                        )
                        Spacer(Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = account?.displayName ?: "Creator",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            VerifiedCreatorTag(
                                handle = account?.handle ?: "@creator",
                                verified = myCreator?.verified ?: true,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = account?.bio ?: "Short-form video creator on ReelPulse.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            val contactLabel = account?.phoneNumber?.takeIf { it.isNotBlank() }
                                ?: account?.email?.takeIf { it.isNotBlank() }
                            if (!contactLabel.isNullOrBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = contactLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PulseMint,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(18.dp))

                    // Live Followers / Following / Reels / VIP stats
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        ProfileStatColumn(formatCompactCount(myReels.size.toLong()), "Reels")
                        ProfileStatColumn(formatCompactCount(myCreator?.followersCount ?: 0L), "Followers")
                        ProfileStatColumn(formatCompactCount((myCreator?.followingCount ?: 0L).coerceAtLeast(followingIds.size.toLong())), "Following")
                        ProfileStatColumn(formatCompactCount(myCreator?.subscriberCount ?: 0L), "VIP Subs")
                    }

                    Spacer(Modifier.height(16.dp))

                    PulseGradientButton(
                        text = "Edit Profile & Avatar",
                        icon = Icons.Rounded.Edit,
                        onClick = { showEditSheet = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_profile_button")
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // Dark Mode / Theme Support Switcher
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.DarkMode,
                            contentDescription = null,
                            tint = PulseAmber
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Appearance",
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeMode.entries.forEach { mode ->
                            SelectablePill(
                                label = mode.label,
                                selected = themeMode == mode,
                                onClick = { onThemeModeChanged(mode) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("theme_${mode.name.lowercase()}")
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bolt,
                                contentDescription = null,
                                tint = PulseCoral
                            )
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "Ultra Smooth UI",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "GPU layer rendering & instant transitions for zero lag",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = ultraSmoothEnabled,
                            onCheckedChange = onUltraSmoothChanged,
                            modifier = Modifier.testTag("ultra_smooth_switch")
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // Content Tabs
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SelectablePill(
                    label = "Reels",
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    modifier = Modifier.weight(1f)
                )
                SelectablePill(
                    label = "Saved",
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    modifier = Modifier.weight(1f)
                )
                SelectablePill(
                    label = "Creators",
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(14.dp))

            when (selectedTab) {
                0 -> ReelThumbnailGrid(
                    reels = myReels,
                    emptyTitle = "No reels uploaded",
                    emptySubtitle = "Publish a reel from the Upload tab to build your grid."
                )

                1 -> ReelThumbnailGrid(
                    reels = savedReels,
                    emptyTitle = "No saved reels yet",
                    emptySubtitle = "Tap Save on any reel in the feed to bookmark it here."
                )

                else -> {
                    if (otherCreators.isEmpty() && myCreator != null) {
                        EmptySectionCard(
                            icon = Icons.Rounded.People,
                            title = "Your Creator Card is Live",
                            subtitle = "As more creators join ReelPulse, follow and subscribe to their VIP tiers here."
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            otherCreators.forEach { creator ->
                                CreatorDirectoryRow(
                                    creator = creator,
                                    isFollowing = followingIds.contains(creator.creatorId),
                                    isSubscribed = subIds.contains(creator.creatorId),
                                    onFollow = { viewModel.toggleFollow(creator) },
                                    onSubscribe = { viewModel.toggleSubscribe(creator) }
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }

    if (showEditSheet && account != null) {
        ModalBottomSheet(
            onDismissRequest = { showEditSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            EditProfileSheet(
                account = account,
                onSave = { name, handle, bio, uri ->
                    viewModel.updateProfile(name, handle, bio, uri)
                    showEditSheet = false
                }
            )
        }
    }
}

@Composable
private fun ProfileStatColumn(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ReelThumbnailGrid(
    reels: List<Reel>,
    emptyTitle: String,
    emptySubtitle: String
) {
    if (reels.isEmpty()) {
        EmptySectionCard(
            icon = Icons.Rounded.GridOn,
            title = emptyTitle,
            subtitle = emptySubtitle
        )
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        reels.chunked(3).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowItems.forEach { reel ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(9f / 14f)
                            .clip(RoundedCornerShape(14.dp))
                    ) {
                        ReelMediaImage(
                            coverKey = reel.coverKey,
                            mediaUri = reel.mediaUri,
                            contentDescription = reel.caption,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(listOf(Color.Transparent, Color(0xCC000000)))
                                )
                        )
                        if (reel.monetized) {
                            Icon(
                                imageVector = Icons.Rounded.MonetizationOn,
                                contentDescription = "Monetized",
                                tint = PulseMint,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(6.dp)
                                    .size(16.dp)
                            )
                        }
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = formatCompactCount(reel.viewsCount),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                        }
                    }
                }
                repeat(3 - rowItems.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun CreatorDirectoryRow(
    creator: CreatorProfile,
    isFollowing: Boolean,
    isSubscribed: Boolean,
    onFollow: () -> Unit,
    onSubscribe: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CreatorAvatar(
                    avatarKey = creator.avatarKey,
                    displayName = creator.displayName,
                    size = 48.dp,
                    showVerifiedRing = creator.verified
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(creator.displayName, style = MaterialTheme.typography.titleSmall)
                    Text(
                        "${creator.handle} • ${formatCompactCount(creator.followersCount)} followers",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onFollow,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text(if (isFollowing) "Following" else "Follow")
                }
                OutlinedButton(
                    onClick = onSubscribe,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = PulseAmber,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (isSubscribed) "VIP Active" else "\$${String.format("%.2f", creator.subscriptionPriceUsd)}/mo")
                }
            }
        }
    }
}

@Composable
private fun EditProfileSheet(
    account: UserAccount,
    onSave: (String, String, String, String?) -> Unit
) {
    var displayName by remember { mutableStateOf(account.displayName) }
    var handle by remember { mutableStateOf(account.handle) }
    var bio by remember { mutableStateOf(account.bio) }
    var avatarUri by remember { mutableStateOf(account.avatarUri) }

    val avatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            avatarUri = uri.toString()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .imePadding()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(20.dp)
    ) {
        Text("Edit Profile", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(14.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            CreatorAvatar(
                avatarKey = account.avatarKey,
                avatarUri = avatarUri,
                displayName = displayName,
                size = 64.dp,
                showVerifiedRing = true
            )
            Spacer(Modifier.width(14.dp))
            OutlinedButton(
                onClick = {
                    avatarPicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.height(48.dp)
            ) {
                Icon(Icons.Rounded.PermMedia, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Change Photo")
            }
        }

        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = displayName,
            onValueChange = { if (it.length <= 60) displayName = it },
            label = { Text("Display Name") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = handle,
            onValueChange = { if (it.length <= 40) handle = it },
            label = { Text("Handle") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = bio,
            onValueChange = { if (it.length <= 240) bio = it },
            label = { Text("Bio") },
            minLines = 2,
            maxLines = 4,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(16.dp))
        PulseGradientButton(
            text = "Save Changes",
            onClick = { onSave(displayName, handle, bio, avatarUri.ifBlank { null }) },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("save_profile_button")
        )
    }
}
