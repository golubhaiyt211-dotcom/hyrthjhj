package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.AnalyticsPoint
import com.example.data.CreatorProfile
import com.example.data.PayoutRecord
import com.example.data.Reel
import com.example.data.UiState
import com.example.data.UserAccount
import com.example.ui.ReelPulseViewModel
import com.example.ui.components.AnalyticsReachChart
import com.example.ui.components.EmptySectionCard
import com.example.ui.components.PulseGradientButton
import com.example.ui.components.ReelMediaImage
import com.example.ui.components.SelectablePill
import com.example.ui.components.StatMetricCard
import com.example.ui.components.formatCompactCount
import com.example.ui.theme.PulseAmber
import com.example.ui.theme.PulseCoral
import com.example.ui.theme.PulseCyan
import com.example.ui.theme.PulseMagenta
import com.example.ui.theme.PulseMint

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    viewModel: ReelPulseViewModel
) {
    val accountState by viewModel.accountState.collectAsStateWithLifecycle()
    val creatorsState by viewModel.creatorsState.collectAsStateWithLifecycle()
    val analyticsState by viewModel.analyticsState.collectAsStateWithLifecycle()
    val reelsState by viewModel.reelsState.collectAsStateWithLifecycle()
    val payoutsState by viewModel.payoutsState.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    var showRevenueChart by remember { mutableStateOf(false) }
    var showPayoutSheet by remember { mutableStateOf(false) }
    var showTierSheet by remember { mutableStateOf(false) }

    val account = (accountState as? UiState.Success)?.data
    val myCreator = remember(creatorsState, viewModel.currentUserId) {
        ((creatorsState as? UiState.Success)?.data ?: emptyList())
            .firstOrNull { it.creatorId == viewModel.currentUserId }
    }
    val analytics = remember(analyticsState) {
        (analyticsState as? UiState.Success)?.data ?: emptyList()
    }
    val myReels = remember(reelsState, viewModel.currentUserId) {
        ((reelsState as? UiState.Success)?.data ?: emptyList())
            .filter { it.authorId == viewModel.currentUserId }
    }
    val payouts = remember(payoutsState) {
        (payoutsState as? UiState.Success)?.data ?: emptyList()
    }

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
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.creator_studio_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Monetization, Creator Fund & Live Analytics",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (account?.creatorFundEnrolled == true) {
                        PulseMint.copy(alpha = 0.2f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    }
                ) {
                    Text(
                        text = if (account?.creatorFundEnrolled == true) "FUND ACTIVE" else "ELIGIBLE",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (account?.creatorFundEnrolled == true) PulseMint else PulseAmber,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            if (accountState is UiState.Loading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = PulseCoral)
                }
            } else if (account != null) {
                // Hero Earnings Banner
                EarningsHeroCard(
                    account = account,
                    onWithdrawClick = { showPayoutSheet = true }
                )

                Spacer(Modifier.height(14.dp))

                // Quick Revenue Breakdown 2-column grid
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatMetricCard(
                        label = "Creator Fund",
                        value = "\$${String.format("%.2f", account.creatorFundBonusUsd)}",
                        delta = if (account.creatorFundEnrolled) "Active RPM" else "Tap to join",
                        accent = PulseMint,
                        modifier = Modifier.weight(1f)
                    )
                    StatMetricCard(
                        label = "Subscriptions",
                        value = "\$${String.format("%.2f", account.subscriptionRevenueUsd)}",
                        delta = "${myCreator?.subscriberCount ?: 0L} active VIPs",
                        accent = PulseAmber,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatMetricCard(
                        label = "Ad Revenue",
                        value = "\$${String.format("%.2f", account.adRevenueUsd)}",
                        delta = "+18.4% wk",
                        accent = PulseCoral,
                        modifier = Modifier.weight(1f)
                    )
                    StatMetricCard(
                        label = "Total Views",
                        value = formatCompactCount(myCreator?.totalViews ?: myReels.sumOf { it.viewsCount }),
                        delta = "${myReels.size} live reels",
                        accent = PulseCyan,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(Modifier.height(18.dp))

                // Creator Fund Enrollment Card
                CreatorFundCard(
                    account = account,
                    creator = myCreator,
                    onToggleFund = { viewModel.toggleCreatorFund(it) },
                    onToggleMonetization = { viewModel.toggleMonetization(it) }
                )

                Spacer(Modifier.height(18.dp))

                // Advanced Analytics Section
                AdvancedAnalyticsCard(
                    points = analytics,
                    reels = myReels,
                    showRevenue = showRevenueChart,
                    onToggleMetric = { showRevenueChart = it }
                )

                Spacer(Modifier.height(18.dp))

                // Subscription Tier Card
                SubscriptionTierCard(
                    account = account,
                    creator = myCreator,
                    onEditTier = { showTierSheet = true }
                )

                Spacer(Modifier.height(18.dp))

                // Payout History
                PayoutHistoryCard(
                    payouts = payouts,
                    onRequestPayout = { showPayoutSheet = true }
                )
            }

            Spacer(Modifier.height(24.dp))
        }
    }

    if (showPayoutSheet && account != null) {
        ModalBottomSheet(
            onDismissRequest = { showPayoutSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            PayoutSheetContent(
                account = account,
                isBusy = isBusy,
                onSubmit = { amt, source, method ->
                    viewModel.requestPayout(amt, source, method)
                    showPayoutSheet = false
                }
            )
        }
    }

    if (showTierSheet && account != null) {
        ModalBottomSheet(
            onDismissRequest = { showTierSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            TierEditorSheetContent(
                currentName = account.subscriptionTierName,
                currentPrice = account.subscriptionPriceUsd,
                currentPerks = myCreator?.subscriptionPerks ?: "Exclusive reels, early drops & live Q&A",
                onSave = { name, price, perks ->
                    viewModel.updateSubscriptionTier(name, price, perks)
                    showTierSheet = false
                }
            )
        }
    }
}

@Composable
private fun EarningsHeroCard(
    account: UserAccount,
    onWithdrawClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Color(0xFF0E0E1A))
    ) {
        ReelMediaImage(
            coverKey = "hero",
            contentDescription = "Creator earnings banner",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(190.dp)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(190.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0xEE0B0B14), Color(0x990B0B14), Color(0x550B0B14))
                    )
                )
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(190.dp)
                .padding(20.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column {
                    Text(
                        text = "LIFETIME EARNINGS",
                        style = MaterialTheme.typography.labelSmall,
                        color = PulseAmber
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "\$${String.format("%.2f", account.totalEarningsUsd)}",
                        style = MaterialTheme.typography.displaySmall,
                        color = Color.White
                    )
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0x44FFFFFF)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.TrendingUp,
                            contentDescription = null,
                            tint = PulseMint,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "+24%",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Available for payout",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFC5C5DF)
                    )
                    Text(
                        text = "\$${String.format("%.2f", account.pendingEarningsUsd)}",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White
                    )
                }
                PulseGradientButton(
                    text = "Withdraw",
                    icon = Icons.Rounded.AccountBalanceWallet,
                    onClick = onWithdrawClick,
                    modifier = Modifier.testTag("withdraw_payout_button")
                )
            }
        }
    }
}

@Composable
private fun CreatorFundCard(
    account: UserAccount,
    creator: CreatorProfile?,
    onToggleFund: (Boolean) -> Unit,
    onToggleMonetization: (Boolean) -> Unit
) {
    val followersProgress = ((creator?.followersCount ?: 0L).toFloat() / 1000f).coerceIn(0f, 1f)
    val viewsProgress = ((creator?.totalViews ?: 0L).toFloat() / 50000f).coerceIn(0f, 1f)

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(PulseMint.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MonetizationOn,
                            contentDescription = null,
                            tint = PulseMint
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Creator Fund Program",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (account.creatorFundEnrolled) "Bonus RPM enabled on eligible reels" else "You qualify! Enroll for monthly bonuses",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Switch(
                    checked = account.creatorFundEnrolled,
                    onCheckedChange = onToggleFund,
                    modifier = Modifier.testTag("creator_fund_switch")
                )
            }

            Spacer(Modifier.height(14.dp))

            EligibilityBar("Followers", "${creator?.followersCount ?: 0} / 1,000", followersProgress, PulseCoral)
            Spacer(Modifier.height(10.dp))
            EligibilityBar("30-Day Views", "${formatCompactCount(creator?.totalViews ?: 0)} / 50K", viewsProgress, PulseAmber)

            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Global Reel Ad Monetization",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Switch(
                    checked = account.monetizationEnabled,
                    onCheckedChange = onToggleMonetization,
                    modifier = Modifier.testTag("global_monetization_switch")
                )
            }
        }
    }
}

@Composable
private fun EligibilityBar(label: String, progressText: String, fraction: Float, color: Color) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(progressText, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
                if (fraction >= 1f) {
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "Qualified",
                        tint = PulseMint,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
        Spacer(Modifier.height(5.dp))
        LinearProgressIndicator(
            progress = { fraction },
            color = color,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(999.dp))
        )
    }
}

@Composable
private fun AdvancedAnalyticsCard(
    points: List<AnalyticsPoint>,
    reels: List<Reel>,
    showRevenue: Boolean,
    onToggleMetric: (Boolean) -> Unit
) {
    val totalReach = remember(points) { points.sumOf { it.reach } }
    val totalWatchMin = remember(points) { points.sumOf { it.watchMinutes } }
    val avgEng = remember(points) { if (points.isNotEmpty()) points.map { it.engagementRate }.average() else 0.0 }
    val netFollowers = remember(points) { points.sumOf { it.newFollowers } }
    val topReels = remember(reels) { reels.sortedByDescending { it.viewsCount }.take(3) }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Insights,
                        contentDescription = null,
                        tint = PulseMagenta
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Advanced Analytics",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = "7D LIVE",
                    style = MaterialTheme.typography.labelSmall,
                    color = PulseCoral
                )
            }

            Spacer(Modifier.height(12.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SelectablePill(
                    label = "Reach",
                    selected = !showRevenue,
                    onClick = { onToggleMetric(false) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("analytics_reach_tab")
                )
                SelectablePill(
                    label = "Revenue",
                    selected = showRevenue,
                    onClick = { onToggleMetric(true) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("analytics_revenue_tab")
                )
            }

            Spacer(Modifier.height(14.dp))

            if (points.isEmpty()) {
                EmptySectionCard(
                    icon = Icons.Rounded.BarChart,
                    title = "Analytics warming up",
                    subtitle = "Metrics update automatically as reels get views."
                )
            } else {
                AnalyticsReachChart(
                    points = points,
                    showRevenue = showRevenue,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MiniKpi("Reach", formatCompactCount(totalReach))
                MiniKpi("Eng Rate", "${String.format("%.1f", avgEng)}%")
                MiniKpi("Watch", "${formatCompactCount(totalWatchMin)}m")
                MiniKpi("Followers", "+$netFollowers")
            }

            if (reels.isNotEmpty()) {
                Spacer(Modifier.height(16.dp))
                Text(
                    text = "Top Performing Reels",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                topReels.forEach { reel ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ReelMediaImage(
                            coverKey = reel.coverKey,
                            mediaUri = reel.mediaUri,
                            contentDescription = reel.caption,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = reel.caption,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${formatCompactCount(reel.viewsCount)} views • ${String.format("%.1f", reel.completionRate)}% hold",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "\$${String.format("%.2f", reel.estimatedRevenueUsd)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = PulseMint,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniKpi(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SubscriptionTierCard(
    account: UserAccount,
    creator: CreatorProfile?,
    onEditTier: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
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
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = PulseAmber
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = account.subscriptionTierName,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "\$${String.format("%.2f", account.subscriptionPriceUsd)}/month • ${creator?.subscriberCount ?: 0L} subscribers",
                            style = MaterialTheme.typography.bodySmall,
                            color = PulseAmber
                        )
                    }
                }
                IconButton(
                    onClick = onEditTier,
                    modifier = Modifier.testTag("edit_tier_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Edit subscription tier",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = creator?.subscriptionPerks ?: "Exclusive reels, early drops & live Q&A access",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun PayoutHistoryCard(
    payouts: List<PayoutRecord>,
    onRequestPayout: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Payments, contentDescription = null, tint = PulseCyan)
                    Spacer(Modifier.width(8.dp))
                    Text("Payout History", style = MaterialTheme.typography.titleMedium)
                }
                OutlinedButton(
                    onClick = onRequestPayout,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("Cash Out")
                }
            }
            Spacer(Modifier.height(10.dp))
            if (payouts.isEmpty()) {
                Text(
                    text = "No payout requests yet. Request instant UPI or bank transfers anytime.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                payouts.forEach { rec ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = rec.method,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${rec.source.replace('_', ' ')} • ${rec.status}",
                                style = MaterialTheme.typography.labelSmall,
                                color = PulseAmber
                            )
                        }
                        Text(
                            text = "\$${String.format("%.2f", rec.amountUsd)}",
                            style = MaterialTheme.typography.titleSmall,
                            color = PulseMint,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PayoutSheetContent(
    account: UserAccount,
    isBusy: Boolean,
    onSubmit: (Double, String, String) -> Unit
) {
    var amountStr by remember { mutableStateOf(String.format("%.2f", account.pendingEarningsUsd.coerceAtMost(50.0))) }
    var method by remember { mutableStateOf(account.payoutMethod.ifBlank { "UPI Instant" }) }
    var source by remember { mutableStateOf("CREATOR_FUND") }
    var error by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .imePadding()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(20.dp)
    ) {
        Text("Request Payout", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Available balance: \$${String.format("%.2f", account.pendingEarningsUsd)}",
            style = MaterialTheme.typography.bodyMedium,
            color = PulseMint
        )
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("CREATOR_FUND" to "Fund", "SUBSCRIPTIONS" to "VIP", "AD_REVENUE" to "Ads").forEach { (key, label) ->
                SelectablePill(
                    label = label,
                    selected = source == key,
                    onClick = { source = key },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = amountStr,
            onValueChange = { amountStr = it; error = null },
            label = { Text("Amount (USD)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = method,
            onValueChange = { method = it },
            label = { Text("Payout Method (UPI / Bank)") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )
        if (!error.isNullOrBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(error.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
        Spacer(Modifier.height(16.dp))
        PulseGradientButton(
            text = "Confirm Transfer",
            enabled = !isBusy,
            onClick = {
                val parsed = amountStr.toDoubleOrNull()
                if (parsed == null || parsed <= 0.0 || parsed > account.pendingEarningsUsd) {
                    error = "Enter a valid amount up to \$${String.format("%.2f", account.pendingEarningsUsd)}"
                    return@PulseGradientButton
                }
                onSubmit(parsed, source, method)
            },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun TierEditorSheetContent(
    currentName: String,
    currentPrice: Double,
    currentPerks: String,
    onSave: (String, Double, String) -> Unit
) {
    var name by remember { mutableStateOf(currentName) }
    var priceStr by remember { mutableStateOf(String.format("%.2f", currentPrice)) }
    var perks by remember { mutableStateOf(currentPerks) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .imePadding()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(20.dp)
    ) {
        Text("Customize Subscription Tier", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(14.dp))
        OutlinedTextField(
            value = name,
            onValueChange = { if (it.length <= 40) name = it },
            label = { Text("Tier Name") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = priceStr,
            onValueChange = { priceStr = it },
            label = { Text("Monthly Price (USD)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = perks,
            onValueChange = { if (it.length <= 200) perks = it },
            label = { Text("Subscriber Perks") },
            minLines = 2,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(16.dp))
        PulseGradientButton(
            text = "Save Tier",
            onClick = {
                val p = priceStr.toDoubleOrNull() ?: currentPrice
                onSave(name, p, perks)
            },
            modifier = Modifier.fillMaxWidth()
        )
    }
}
