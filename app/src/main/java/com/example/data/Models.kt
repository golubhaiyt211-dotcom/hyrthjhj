package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val phoneNumber: String = "",
    val displayName: String = "",
    val handle: String = "",
    val bio: String = "",
    val avatarKey: String = "studio_desk",
    val avatarUri: String = "",
    val creatorFundEnrolled: Boolean = false,
    val monetizationEnabled: Boolean = true,
    val notificationsEnabled: Boolean = true,
    val subscriptionPriceUsd: Double = 4.99,
    val subscriptionTierName: String = "Pulse VIP",
    val totalEarningsUsd: Double = 0.0,
    val pendingEarningsUsd: Double = 0.0,
    val creatorFundBonusUsd: Double = 0.0,
    val subscriptionRevenueUsd: Double = 0.0,
    val adRevenueUsd: Double = 0.0,
    val payoutMethod: String = "UPI Instant",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CreatorProfile(
    @DocumentId val id: String = "",
    val creatorId: String = "",
    val publicProfile: Boolean = true,
    val displayName: String = "",
    val handle: String = "",
    val bio: String = "",
    val avatarKey: String = "studio_desk",
    val verified: Boolean = false,
    val followersCount: Long = 0L,
    val followingCount: Long = 0L,
    val subscriberCount: Long = 0L,
    val reelsCount: Long = 0L,
    val totalViews: Long = 0L,
    val subscriptionTierName: String = "Pulse VIP",
    val subscriptionPriceUsd: Double = 4.99,
    val subscriptionPerks: String = "Subscriber-only reels, early drops & VIP badge",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Reel(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val visibility: String = "public",
    val authorName: String = "",
    val authorHandle: String = "",
    val authorAvatarKey: String = "studio_desk",
    val caption: String = "",
    val audioTrack: String = "Original Audio",
    val coverKey: String = "neon_city",
    val mediaUri: String = "",
    val monetized: Boolean = true,
    val subscriberOnly: Boolean = false,
    val hashtags: List<String> = emptyList(),
    val likesCount: Long = 0L,
    val commentsCount: Long = 0L,
    val sharesCount: Long = 0L,
    val viewsCount: Long = 0L,
    val pulseScore: Long = 0L,
    val watchTimeSec: Long = 16L,
    val completionRate: Double = 72.0,
    val estimatedRevenueUsd: Double = 0.0,
    val pollQuestion: String = "",
    val pollOptionA: String = "",
    val pollOptionB: String = "",
    val pollOptionAVotes: Long = 0L,
    val pollOptionBVotes: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ReelComment(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorHandle: String = "",
    val reelAuthorId: String = "",
    val visibility: String = "public",
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserInteractionRef(
    @DocumentId val id: String = "",
    val userId: String = "",
    val targetId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Subscription(
    @DocumentId val id: String = "",
    val userId: String = "",
    val creatorId: String = "",
    val creatorName: String = "",
    val tierName: String = "Pulse VIP",
    val monthlyPriceUsd: Double = 4.99,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val userId: String = "",
    val actorName: String = "",
    val actorHandle: String = "",
    val type: String = "LIKE",
    val title: String = "",
    val body: String = "",
    val reelId: String = "",
    val read: Boolean = false,
    val replied: Boolean = false,
    val replyText: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PayoutRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val amountUsd: Double = 0.0,
    val source: String = "CREATOR_FUND",
    val status: String = "PENDING",
    val method: String = "UPI Instant",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AnalyticsPoint(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dayLabel: String = "",
    val dayIndex: Long = 0L,
    val reach: Long = 0L,
    val views: Long = 0L,
    val engagementRate: Double = 0.0,
    val watchMinutes: Long = 0L,
    val revenueUsd: Double = 0.0,
    val newFollowers: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class ThemeMode(val label: String) {
    DARK("Dark"),
    LIGHT("Light"),
    SYSTEM("System")
}

enum class NotificationKind {
    LIKE, COMMENT, FOLLOW, SUBSCRIPTION, CREATOR_FUND, REPLY, MILESTONE;
    companion object {
        fun safeParse(raw: String): NotificationKind =
            entries.firstOrNull { it.name == raw } ?: LIKE
    }
}
