package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.ModeComment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Poll
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.CreatorProfile
import com.example.data.Reel
import com.example.data.ReelComment
import com.example.data.UiState
import com.example.ui.ReelPulseViewModel
import com.example.ui.components.CreatorAvatar
import com.example.ui.components.EmptySectionCard
import com.example.ui.components.PulseGradientButton
import com.example.ui.components.ReelMediaImage
import com.example.ui.components.VerifiedCreatorTag
import com.example.ui.components.formatCompactCount
import com.example.ui.theme.PulseAmber
import com.example.ui.theme.PulseCoral
import com.example.ui.theme.PulseMagenta
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private data class FloatingPulse(
    val id: Long,
    val emoji: String,
    val offsetX: Float
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReelsScreen(
    viewModel: ReelPulseViewModel,
    ultraSmoothEnabled: Boolean,
    onNavigateToUpload: () -> Unit
) {
    val reelsState by viewModel.reelsState.collectAsStateWithLifecycle()
    val creatorsState by viewModel.creatorsState.collectAsStateWithLifecycle()
    val likedIds by viewModel.likedIds.collectAsStateWithLifecycle()
    val savedIds by viewModel.savedIds.collectAsStateWithLifecycle()
    val followingIds by viewModel.followingIds.collectAsStateWithLifecycle()
    val subscriptions by viewModel.subscriptions.collectAsStateWithLifecycle()
    val votedPolls by viewModel.votedPolls.collectAsStateWithLifecycle()
    val activeCommentReelId by viewModel.activeCommentReelId.collectAsStateWithLifecycle()
    val commentsState by viewModel.commentsState.collectAsStateWithLifecycle()

    val creatorsMap = remember(creatorsState) {
        ((creatorsState as? UiState.Success)?.data ?: emptyList()).associateBy { it.creatorId }
    }
    val subscribedCreatorIds = remember(subscriptions) {
        subscriptions.filter { it.active }.map { it.creatorId }.toSet()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF07070D))
    ) {
        when (val state = reelsState) {
            is UiState.Loading -> {
                CircularProgressIndicator(
                    color = PulseCoral,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            is UiState.Error -> {
                EmptySectionCard(
                    icon = Icons.Rounded.VideoLibrary,
                    title = "Couldn't load Reels",
                    subtitle = state.message,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(24.dp)
                )
            }

            is UiState.Success -> {
                val reels = state.data
                if (reels.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        EmptySectionCard(
                            icon = Icons.Rounded.VideoLibrary,
                            title = "No Reels yet",
                            subtitle = "Upload your first monetized reel with live polls and earn from views."
                        )
                        Spacer(Modifier.height(16.dp))
                        PulseGradientButton(
                            text = "Upload First Reel",
                            onClick = onNavigateToUpload,
                            modifier = Modifier.testTag("empty_upload_button")
                        )
                    }
                } else {
                    val pagerState = rememberPagerState(pageCount = { reels.size })
                    VerticalPager(
                        state = pagerState,
                        key = { index -> reels[index].id },
                        beyondViewportPageCount = if (ultraSmoothEnabled) 1 else 0,
                        modifier = Modifier.fillMaxSize()
                    ) { page ->
                        val reel = reels[page]
                        val creator = creatorsMap[reel.authorId]
                        val isOwn = reel.authorId == viewModel.currentUserId
                        val isSubscribed = isOwn || subscribedCreatorIds.contains(reel.authorId)
                        val isActivePage = pagerState.currentPage == page
                        ReelFeedPage(
                            reel = reel,
                            creator = creator,
                            isOwnReel = isOwn,
                            isActivePage = isActivePage,
                            ultraSmoothEnabled = ultraSmoothEnabled,
                            isLiked = likedIds.contains(reel.id),
                            isSaved = savedIds.contains(reel.id),
                            isFollowing = followingIds.contains(reel.authorId),
                            isSubscribed = isSubscribed,
                            pollVoteChoice = votedPolls[reel.id],
                            onLike = { viewModel.toggleLike(reel) },
                            onSave = { viewModel.toggleSave(reel.id) },
                            onPulse = { viewModel.sendPulseBoost(reel) },
                            onComment = { viewModel.openComments(reel.id) },
                            onShare = { viewModel.shareReel(reel) },
                            onFollow = { if (creator != null) viewModel.toggleFollow(creator) },
                            onSubscribe = { if (creator != null) viewModel.toggleSubscribe(creator) },
                            onVotePoll = { chooseA -> viewModel.votePoll(reel, chooseA) }
                        )
                    }
                }
            }
        }

        // Top floating header overlay
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "ReelPulse",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.width(8.dp))
                Surface(
                    color = Color(0x44FF4D6D),
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(PulseCoral)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "LIVE PULSE",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White
                        )
                    }
                }
            }
        }

        // Comments Modal Sheet
        val commentReel = (reelsState as? UiState.Success)?.data?.firstOrNull { it.id == activeCommentReelId }
        if (commentReel != null) {
            val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ModalBottomSheet(
                onDismissRequest = { viewModel.openComments(null) },
                sheetState = sheetState,
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                CommentsSheetContent(
                    reel = commentReel,
                    commentsState = commentsState,
                    onSend = { text -> viewModel.addComment(commentReel, text) },
                    onClose = { viewModel.openComments(null) }
                )
            }
        }
    }
}

@Composable
private fun ReelFeedPage(
    reel: Reel,
    creator: CreatorProfile?,
    isOwnReel: Boolean,
    isActivePage: Boolean,
    ultraSmoothEnabled: Boolean,
    isLiked: Boolean,
    isSaved: Boolean,
    isFollowing: Boolean,
    isSubscribed: Boolean,
    pollVoteChoice: Boolean?,
    onLike: () -> Unit,
    onSave: () -> Unit,
    onPulse: () -> Unit,
    onComment: () -> Unit,
    onShare: () -> Unit,
    onFollow: () -> Unit,
    onSubscribe: () -> Unit,
    onVotePoll: (Boolean) -> Unit
) {
    val scope = rememberCoroutineScope()
    var showDoubleTapHeart by remember { mutableStateOf(false) }
    var showPollOverlay by remember { mutableStateOf(reel.pollQuestion.isNotBlank()) }
    val floatingPulses = remember { mutableStateListOf<FloatingPulse>() }
    val lockedForViewer = reel.subscriberOnly && !isSubscribed

    fun spawnPulse(emoji: String) {
        val id = System.nanoTime()
        val x = (-45..45).random().toFloat()
        floatingPulses.add(FloatingPulse(id, emoji, x))
        scope.launch {
            delay(1300)
            floatingPulses.removeAll { it.id == id }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(reel.id, isLiked) {
                detectTapGestures(
                    onDoubleTap = {
                        if (!isLiked) onLike()
                        onPulse()
                        spawnPulse("❤️")
                        spawnPulse("⚡")
                        showDoubleTapHeart = true
                        scope.launch {
                            delay(650)
                            showDoubleTapHeart = false
                        }
                    }
                )
            }
    ) {
        // Full-bleed vertical cover / media
        ReelMediaImage(
            coverKey = reel.coverKey,
            mediaUri = reel.mediaUri,
            contentDescription = reel.caption,
            modifier = Modifier.fillMaxSize()
        )

        // Atmospheric gradients for high contrast overlays
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0x66000000),
                            Color(0x11000000),
                            Color(0x55000000),
                            Color(0xDD07070D)
                        )
                    )
                )
        )

        // Subscriber-only VIP lock scrim
        if (lockedForViewer) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xB807070D)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color(0xCC161626),
                    modifier = Modifier.padding(28.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(PulseAmber, PulseCoral))),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = "Subscriber only",
                                tint = Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = "VIP Subscriber Reel",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Unlock ${reel.authorHandle}'s exclusive reels, breakdowns, and perks.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFBCBCD6)
                        )
                        Spacer(Modifier.height(18.dp))
                        PulseGradientButton(
                            text = "Subscribe • \$${String.format("%.2f", creator?.subscriptionPriceUsd ?: 4.99)}/mo",
                            icon = Icons.Rounded.AutoAwesome,
                            onClick = onSubscribe,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("subscribe_unlock_button")
                        )
                    }
                }
            }
        }

        // Double-tap heart burst
        AnimatedVisibility(
            visible = showDoubleTapHeart,
            enter = scaleIn(spring(dampingRatio = 0.45f)) + fadeIn(),
            exit = scaleOut(tween(260)) + fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Icon(
                imageVector = Icons.Rounded.Favorite,
                contentDescription = null,
                tint = PulseCoral,
                modifier = Modifier.size(110.dp)
            )
        }

        // Floating Live Pulse Reaction Emoji particles
        floatingPulses.forEach { item ->
            FloatingPulseItem(
                pulse = item,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 68.dp, bottom = 140.dp)
            )
        }

        // Bottom content row (metadata + right action rail)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(start = 16.dp, end = 8.dp, bottom = 18.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            // Left creator info, caption, interactive poll & audio pill
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp)
            ) {
                // Monetization + VIP badge row
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (reel.monetized) {
                        Surface(
                            color = Color(0x5510B981),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MonetizationOn,
                                    contentDescription = "Monetized",
                                    tint = Color(0xFF6EE7B7),
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = if (isOwnReel) "Monetized • \$${String.format("%.2f", reel.estimatedRevenueUsd)}" else "Monetized",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White
                                )
                            }
                        }
                    }
                    if (reel.subscriberOnly) {
                        Surface(
                            color = Color(0x66FFB703),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = "VIP",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Author header + follow button
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CreatorAvatar(
                        avatarKey = reel.authorAvatarKey,
                        displayName = reel.authorName,
                        size = 40.dp,
                        showVerifiedRing = true
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f, fill = false)) {
                        VerifiedCreatorTag(
                            handle = reel.authorHandle,
                            verified = creator?.verified ?: true,
                            color = Color.White
                        )
                        Text(
                            text = "${formatCompactCount(reel.viewsCount)} views • ${reel.pulseScore} pulse",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFD6D6EA)
                        )
                    }
                    if (!isOwnReel && creator != null) {
                        Spacer(Modifier.width(10.dp))
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (isFollowing) Color(0x44FFFFFF) else PulseCoral,
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable(onClick = onFollow)
                                .testTag("reel_follow_button")
                        ) {
                            Text(
                                text = if (isFollowing) "Following" else "Follow",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                Text(
                    text = reel.caption,
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )

                if (reel.hashtags.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = reel.hashtags.joinToString(" "),
                        style = MaterialTheme.typography.bodySmall,
                        color = PulseAmber,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // FAADU FEATURE #1: Live Interactive Poll Overlay
                if (reel.pollQuestion.isNotBlank() && showPollOverlay && !lockedForViewer) {
                    Spacer(Modifier.height(10.dp))
                    LivePollOverlayCard(
                        question = reel.pollQuestion,
                        optionA = reel.pollOptionA.ifBlank { "Yes" },
                        optionB = reel.pollOptionB.ifBlank { "No" },
                        votesA = reel.pollOptionAVotes,
                        votesB = reel.pollOptionBVotes,
                        votedChoice = pollVoteChoice,
                        onVote = { chooseA ->
                            onVotePoll(chooseA)
                            spawnPulse("🔥")
                        },
                        onDismiss = { showPollOverlay = false }
                    )
                }

                Spacer(Modifier.height(10.dp))

                // Audio track pill
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color(0x55000000)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MusicNote,
                            contentDescription = "Audio track",
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = reel.audioTrack,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Right Action Rail (all buttons >= 48.dp touch target!)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ReelRailButton(
                    icon = if (isLiked) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                    tint = if (isLiked) PulseCoral else Color.White,
                    label = formatCompactCount(reel.likesCount),
                    contentDescription = "Like reel",
                    tag = "reel_like_button",
                    onClick = {
                        onLike()
                        if (!isLiked) spawnPulse("❤️")
                    }
                )
                ReelRailButton(
                    icon = Icons.Outlined.ModeComment,
                    tint = Color.White,
                    label = formatCompactCount(reel.commentsCount),
                    contentDescription = "Comments",
                    tag = "reel_comment_button",
                    onClick = onComment
                )
                ReelRailButton(
                    icon = Icons.Rounded.Bolt,
                    tint = PulseAmber,
                    label = "+5",
                    contentDescription = "Send live pulse boost",
                    tag = "reel_pulse_button",
                    onClick = {
                        onPulse()
                        spawnPulse("⚡")
                        spawnPulse("🔥")
                    }
                )
                if (reel.pollQuestion.isNotBlank()) {
                    ReelRailButton(
                        icon = Icons.Rounded.Poll,
                        tint = if (showPollOverlay) PulseMagenta else Color.White,
                        label = "Poll",
                        contentDescription = "Toggle live poll",
                        tag = "reel_poll_toggle",
                        onClick = { showPollOverlay = !showPollOverlay }
                    )
                }
                ReelRailButton(
                    icon = if (isSaved) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                    tint = if (isSaved) PulseAmber else Color.White,
                    label = "Save",
                    contentDescription = "Save reel",
                    tag = "reel_save_button",
                    onClick = onSave
                )
                ReelRailButton(
                    icon = Icons.Rounded.Share,
                    tint = Color.White,
                    label = formatCompactCount(reel.sharesCount),
                    contentDescription = "Share reel",
                    tag = "reel_share_button",
                    onClick = onShare
                )

                Spacer(Modifier.height(4.dp))
                SpinningAudioDisc(
                    coverKey = reel.coverKey,
                    animate = isActivePage && ultraSmoothEnabled
                )
            }
        }
    }
}

@Composable
private fun SpinningAudioDisc(
    coverKey: String,
    animate: Boolean
) {
    val rotationZ = if (animate) {
        val infiniteTransition = rememberInfiniteTransition(label = "disc")
        val angle by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(7000, easing = LinearEasing), RepeatMode.Restart),
            label = "discAngle"
        )
        angle
    } else {
        0f
    }

    Box(
        modifier = Modifier
            .size(40.dp)
            .graphicsLayer { this.rotationZ = rotationZ }
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    listOf(Color(0xFF1F1F2E), Color(0xFF0A0A12))
                )
            )
            .padding(6.dp),
        contentAlignment = Alignment.Center
    ) {
        CreatorAvatar(
            avatarKey = coverKey,
            displayName = "Audio disc",
            size = 24.dp
        )
    }
}

@Composable
private fun ReelRailButton(
    icon: ImageVector,
    tint: Color,
    label: String,
    contentDescription: String,
    tag: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        IconButton(
            onClick = onClick,
            modifier = Modifier.testTag(tag)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(28.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White
        )
    }
}

@Composable
private fun LivePollOverlayCard(
    question: String,
    optionA: String,
    optionB: String,
    votesA: Long,
    votesB: Long,
    votedChoice: Boolean?,
    onVote: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val total = (votesA + votesB).coerceAtLeast(1L)
    val fracA by animateFloatAsState(
        targetValue = votesA.toFloat() / total.toFloat(),
        animationSpec = tween(450, easing = FastOutSlowInEasing),
        label = "pollA"
    )
    val fracB = (1f - fracA).coerceIn(0f, 1f)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color(0xAA131320),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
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
                        imageVector = Icons.Rounded.Poll,
                        contentDescription = null,
                        tint = PulseAmber,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = question,
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onDismiss
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Hide poll",
                        tint = Color(0xFFB5B5CE),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            PollBarOption(
                label = optionA,
                pct = (fracA * 100).roundToInt(),
                fraction = fracA,
                selected = votedChoice == true,
                showResults = votedChoice != null,
                onClick = { onVote(true) }
            )
            Spacer(Modifier.height(6.dp))
            PollBarOption(
                label = optionB,
                pct = (fracB * 100).roundToInt(),
                fraction = fracB,
                selected = votedChoice == false,
                showResults = votedChoice != null,
                onClick = { onVote(false) }
            )
        }
    }
}

@Composable
private fun PollBarOption(
    label: String,
    pct: Int,
    fraction: Float,
    selected: Boolean,
    showResults: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0x33FFFFFF))
            .clickable(enabled = !showResults, onClick = onClick)
    ) {
        if (showResults) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction.coerceIn(0.04f, 1f))
                    .height(48.dp)
                    .background(if (selected) PulseCoral.copy(alpha = 0.78f) else PulseMagenta.copy(alpha = 0.45f))
            )
        }
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (showResults) {
                Text(
                    text = "$pct%",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White
                )
            }
        }
    }
}

@Composable
private fun FloatingPulseItem(
    pulse: FloatingPulse,
    modifier: Modifier = Modifier
) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(pulse.id) {
        progress.animateTo(1f, tween(1100, easing = FastOutSlowInEasing))
    }

    Text(
        text = pulse.emoji,
        fontSize = 30.sp,
        modifier = modifier.graphicsLayer {
            val p = progress.value
            translationX = pulse.offsetX
            translationY = -p * 260f
            val s = 0.8f + (p * 0.6f)
            scaleX = s
            scaleY = s
            alpha = (1f - p).coerceIn(0f, 1f)
        }
    )
}

@Composable
private fun CommentsSheetContent(
    reel: Reel,
    commentsState: UiState<List<ReelComment>>,
    onSend: (String) -> Unit,
    onClose: () -> Unit
) {
    var draft by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .imePadding()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Comments (${reel.commentsCount})",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            IconButton(onClick = onClose) {
                Icon(Icons.Rounded.Close, contentDescription = "Close comments")
            }
        }

        Spacer(Modifier.height(8.dp))

        when (commentsState) {
            is UiState.Loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            }

            is UiState.Error -> {
                Text(
                    text = commentsState.message,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(16.dp)
                )
            }

            is UiState.Success -> {
                val list = commentsState.data
                if (list.isEmpty()) {
                    EmptySectionCard(
                        icon = Icons.Outlined.ModeComment,
                        title = "Start the conversation",
                        subtitle = "Drop the first comment on this reel.",
                        modifier = Modifier.padding(vertical = 16.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(260.dp),
                        contentPadding = PaddingValues(vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(list, key = { it.id }) { comment ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = "${comment.authorName} ${comment.authorHandle}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(Modifier.height(3.dp))
                                    Text(
                                        text = comment.text,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = draft,
                onValueChange = { if (it.length <= 300) draft = it },
                placeholder = { Text("Add a live comment…") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("comment_input")
            )
            Spacer(Modifier.width(8.dp))
            IconButton(
                onClick = {
                    val clean = draft.trim()
                    if (clean.isNotEmpty()) {
                        onSend(clean)
                        draft = ""
                    }
                },
                modifier = Modifier
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
                    .testTag("send_comment_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Send,
                    contentDescription = "Send comment",
                    tint = Color.White
                )
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}
