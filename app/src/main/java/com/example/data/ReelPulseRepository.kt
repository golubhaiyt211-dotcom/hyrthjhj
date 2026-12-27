package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.math.max
import kotlin.math.round

class ReelPulseRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in before accessing Firestore.")
    }

    private fun <T> Flow<T>.logFirestoreErrors(uid: String, op: OperationType, path: String): Flow<T> =
        catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val toLog = firestoreError ?: (error as? Exception)
            if (toLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(toLog, op, path)
            }
            throw error
        }

    // --- Real-time Streams ---

    fun observeUserAccount(uid: String): Flow<UserAccount?> = flow {
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { it.toObject(UserAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors(uid, OperationType.GET, path)
        )
    }

    fun observeCreators(uid: String): Flow<List<CreatorProfile>> = flow {
        emitAll(
            db.collection("creators")
                .whereEqualTo("publicProfile", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CreatorProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.followersCount }
                }
                .logFirestoreErrors(uid, OperationType.LIST, "creators")
        )
    }

    fun observePublicReels(uid: String): Flow<List<Reel>> = flow {
        emitAll(
            db.collection("reels")
                .whereEqualTo("visibility", "public")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Reel::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(uid, OperationType.LIST, "reels")
        )
    }

    fun observeComments(uid: String, reelId: String): Flow<List<ReelComment>> = flow {
        val path = "reels/$reelId/comments"
        emitAll(
            db.collection("reels").document(reelId).collection("comments")
                .whereEqualTo("visibility", "public")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ReelComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeLikedIds(uid: String): Flow<Set<String>> = flow {
        val path = "users/$uid/likedReels"
        emitAll(
            db.collection("users").document(uid).collection("likedReels")
                .snapshots()
                .map { snap -> snap.documents.map { it.id }.toSet() }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeSavedIds(uid: String): Flow<Set<String>> = flow {
        val path = "users/$uid/savedReels"
        emitAll(
            db.collection("users").document(uid).collection("savedReels")
                .snapshots()
                .map { snap -> snap.documents.map { it.id }.toSet() }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeFollowingIds(uid: String): Flow<Set<String>> = flow {
        val path = "users/$uid/following"
        emitAll(
            db.collection("users").document(uid).collection("following")
                .snapshots()
                .map { snap -> snap.documents.map { it.id }.toSet() }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeSubscriptions(uid: String): Flow<List<Subscription>> = flow {
        val path = "users/$uid/subscriptions"
        emitAll(
            db.collection("users").document(uid).collection("subscriptions")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Subscription::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.active }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeNotifications(uid: String): Flow<List<AppNotification>> = flow {
        val path = "users/$uid/notifications"
        emitAll(
            db.collection("users").document(uid).collection("notifications")
                .snapshots()
                .map { snap ->
                    snap.toObjects(AppNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observePayouts(uid: String): Flow<List<PayoutRecord>> = flow {
        val path = "users/$uid/payouts"
        emitAll(
            db.collection("users").document(uid).collection("payouts")
                .snapshots()
                .map { snap ->
                    snap.toObjects(PayoutRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeAnalytics(uid: String): Flow<List<AnalyticsPoint>> = flow {
        val path = "users/$uid/analytics"
        emitAll(
            db.collection("users").document(uid).collection("analytics")
                .snapshots()
                .map { snap ->
                    snap.toObjects(AnalyticsPoint::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.dayIndex }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    // --- Initial Provisioning for New Creator ---

    suspend fun ensureAccountInitialized(
        user: FirebaseUser,
        preferredDisplayName: String? = null,
        preferredHandle: String? = null
    ): Result<Unit> = runCatchingFirestore(
        OperationType.WRITE,
        "users/${user.uid}"
    ) {
        val uid = requireUserId()
        check(uid == user.uid)
        val userRef = db.collection("users").document(uid)
        val userSnap = userRef.get().await()
        val displayName = preferredDisplayName?.takeIf { it.isNotBlank() }?.take(60)
            ?: user.displayName?.takeIf { it.isNotBlank() }?.take(60)
            ?: user.phoneNumber?.takeLast(4)?.let { "Creator $it" }
            ?: "Creator"
        val cleanHandle = preferredHandle?.trim()?.removePrefix("@")
            ?.lowercase()?.replace(Regex("[^a-z0-9._]"), "")?.take(30)
            ?.takeIf { it.isNotBlank() }
        val handleSlug = cleanHandle
            ?: displayName.lowercase().replace(Regex("[^a-z0-9]"), "").take(18).ifBlank { "creator" }
        val handle = "@$handleSlug".take(40)
        val phone = (user.phoneNumber ?: "").take(24)

        if (!userSnap.exists()) {
            val userPayload = mapOf(
                "userId" to uid,
                "email" to (user.email ?: "").take(160),
                "phoneNumber" to phone,
                "displayName" to displayName,
                "handle" to handle,
                "bio" to "Creating cinematic short reels & sharing daily behind-the-scenes.",
                "avatarKey" to "studio_desk",
                "creatorFundEnrolled" to false,
                "monetizationEnabled" to true,
                "notificationsEnabled" to true,
                "subscriptionPriceUsd" to 4.99,
                "subscriptionTierName" to "Pulse VIP",
                "totalEarningsUsd" to 486.40,
                "pendingEarningsUsd" to 164.20,
                "creatorFundBonusUsd" to 180.00,
                "subscriptionRevenueUsd" to 194.60,
                "adRevenueUsd" to 111.80,
                "payoutMethod" to "UPI Instant",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            userRef.set(userPayload).await()
        } else if (phone.isNotBlank() && (userSnap.getString("phoneNumber").isNullOrBlank())) {
            userRef.update(
                mapOf(
                    "phoneNumber" to phone,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

        val creatorRef = db.collection("creators").document(uid)
        if (!creatorRef.get().await().exists()) {
            creatorRef.set(
                mapOf(
                    "creatorId" to uid,
                    "publicProfile" to true,
                    "displayName" to displayName,
                    "handle" to handle,
                    "bio" to "Creating cinematic short reels & sharing daily behind-the-scenes.",
                    "avatarKey" to "studio_desk",
                    "verified" to true,
                    "followersCount" to 1284L,
                    "followingCount" to 42L,
                    "subscriberCount" to 39L,
                    "reelsCount" to 3L,
                    "totalViews" to 94200L,
                    "subscriptionTierName" to "Pulse VIP",
                    "subscriptionPriceUsd" to 4.99,
                    "subscriptionPerks" to "Exclusive reels, early drops & live Q&A access",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

        // Seed starter reels for this creator if feed is completely empty so first-time UX looks vibrant
        val existingReels = db.collection("reels").whereEqualTo("visibility", "public").limit(1).get().await()
        if (existingReels.isEmpty) {
            seedStarterReels(uid, displayName, handle)
        }

        // Seed 7-day analytics if empty
        val existingAnalytics = db.collection("users").document(uid).collection("analytics").limit(1).get().await()
        if (existingAnalytics.isEmpty) {
            seedAnalytics(uid)
        }

        // Seed initial real-time notification if empty
        val existingNotifs = db.collection("users").document(uid).collection("notifications").limit(1).get().await()
        if (existingNotifs.isEmpty) {
            seedNotifications(uid)
        }
    }

    private suspend fun seedStarterReels(uid: String, name: String, handle: String) {
        val batch = db.batch()
        val starters = listOf(
            mapOf(
                "authorId" to uid,
                "visibility" to "public",
                "authorName" to name,
                "authorHandle" to handle,
                "authorAvatarKey" to "studio_desk",
                "caption" to "Rain-soaked neon streets in 60fps — shot handheld after midnight.",
                "audioTrack" to "Midnight Drift • Pulse Audio",
                "coverKey" to "neon_city",
                "monetized" to true,
                "subscriberOnly" to false,
                "hashtags" to listOf("#cinematic", "#reels", "#nightlife"),
                "likesCount" to 2480L,
                "commentsCount" to 142L,
                "sharesCount" to 318L,
                "viewsCount" to 48200L,
                "pulseScore" to 890L,
                "watchTimeSec" to 21L,
                "completionRate" to 84.2,
                "estimatedRevenueUsd" to 46.80,
                "pollQuestion" to "Drop the color grading LUT?",
                "pollOptionA" to "Yes, drop it!",
                "pollOptionB" to "Make a breakdown",
                "pollOptionAVotes" to 412L,
                "pollOptionBVotes" to 198L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            mapOf(
                "authorId" to uid,
                "visibility" to "public",
                "authorName" to name,
                "authorHandle" to handle,
                "authorAvatarKey" to "sunset_dance",
                "caption" to "Golden hour rooftop choreography — wait for the beat drop!",
                "audioTrack" to "Skyline Pulse • Original Mix",
                "coverKey" to "sunset_dance",
                "monetized" to true,
                "subscriberOnly" to false,
                "hashtags" to listOf("#dance", "#rooftop", "#trending"),
                "likesCount" to 1840L,
                "commentsCount" to 96L,
                "sharesCount" to 215L,
                "viewsCount" to 31600L,
                "pulseScore" to 640L,
                "watchTimeSec" to 18L,
                "completionRate" to 79.6,
                "estimatedRevenueUsd" to 32.40,
                "pollQuestion" to "Next reel location?",
                "pollOptionA" to "Beach Sunset",
                "pollOptionB" to "Studio Neon",
                "pollOptionAVotes" to 280L,
                "pollOptionBVotes" to 319L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            mapOf(
                "authorId" to uid,
                "visibility" to "public",
                "authorName" to name,
                "authorHandle" to handle,
                "authorAvatarKey" to "studio_desk",
                "caption" to "VIP Breakdown: My complete mobile creator studio & monetization workflow.",
                "audioTrack" to "Studio Flow • Lo-Fi",
                "coverKey" to "studio_desk",
                "monetized" to true,
                "subscriberOnly" to true,
                "hashtags" to listOf("#vip", "#studio", "#creatorfund"),
                "likesCount" to 920L,
                "commentsCount" to 64L,
                "sharesCount" to 88L,
                "viewsCount" to 14400L,
                "pulseScore" to 420L,
                "watchTimeSec" to 28L,
                "completionRate" to 91.4,
                "estimatedRevenueUsd" to 68.50,
                "pollQuestion" to "Want live gear Q&A?",
                "pollOptionA" to "Count me in",
                "pollOptionB" to "Post PDF guide",
                "pollOptionAVotes" to 194L,
                "pollOptionBVotes" to 76L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        starters.forEachIndexed { idx, payload ->
            val ref = db.collection("reels").document("starter_${uid.take(8)}_$idx")
            batch.set(ref, payload)
        }
        batch.commit().await()
    }

    private suspend fun seedAnalytics(uid: String) {
        val batch = db.batch()
        val days = listOf(
            Triple("Mon", 11200L, 18400L),
            Triple("Tue", 13600L, 21900L),
            Triple("Wed", 12900L, 20500L),
            Triple("Thu", 17400L, 28600L),
            Triple("Fri", 21800L, 35400L),
            Triple("Sat", 25900L, 42100L),
            Triple("Sun", 23200L, 38900L)
        )
        val rates = listOf(7.2, 8.1, 7.8, 9.4, 11.2, 12.6, 11.8)
        val watchMins = listOf(520L, 640L, 610L, 880L, 1140L, 1390L, 1260L)
        val revs = listOf(28.4, 34.2, 31.8, 49.6, 68.2, 84.5, 76.1)
        val followers = listOf(48L, 62L, 54L, 91L, 128L, 164L, 143L)

        days.forEachIndexed { index, (label, reach, views) ->
            val ref = db.collection("users").document(uid).collection("analytics").document("day_$index")
            batch.set(
                ref,
                mapOf(
                    "userId" to uid,
                    "dayLabel" to label,
                    "dayIndex" to index.toLong(),
                    "reach" to reach,
                    "views" to views,
                    "engagementRate" to rates[index],
                    "watchMinutes" to watchMins[index],
                    "revenueUsd" to revs[index],
                    "newFollowers" to followers[index],
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }
        batch.commit().await()
    }

    private suspend fun seedNotifications(uid: String) {
        val batch = db.batch()
        val items = listOf(
            mapOf(
                "userId" to uid,
                "actorName" to "Aarav Sharma",
                "actorHandle" to "@aaravfilms",
                "type" to "SUBSCRIPTION",
                "title" to "New Pulse VIP Subscriber!",
                "body" to "Aarav just subscribed to your Pulse VIP tier ($4.99/mo).",
                "read" to false,
                "replied" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            mapOf(
                "userId" to uid,
                "actorName" to "Creator Fund",
                "actorHandle" to "@reelpulse",
                "type" to "CREATOR_FUND",
                "title" to "Weekly Reach Bonus Unlocked",
                "body" to "Your reels hit 94.2K views! Enroll or claim your bonus inside Studio.",
                "read" to false,
                "replied" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            mapOf(
                "userId" to uid,
                "actorName" to "Meera Kapoor",
                "actorHandle" to "@meeracreates",
                "type" to "COMMENT",
                "title" to "Meera commented on your reel",
                "body" to "\"That transition on the beat drop is unreal! Drop a tutorial?\"",
                "read" to false,
                "replied" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        items.forEachIndexed { idx, data ->
            val ref = db.collection("users").document(uid).collection("notifications").document("welcome_$idx")
            batch.set(ref, data)
        }
        batch.commit().await()
    }

    // --- Reel Upload & Actions ---

    suspend fun publishReel(
        account: UserAccount,
        caption: String,
        audioTrack: String,
        coverKey: String,
        mediaUri: String,
        hashtagsRaw: String,
        monetized: Boolean,
        subscriberOnly: Boolean,
        pollQuestion: String,
        pollOptionA: String,
        pollOptionB: String
    ): Result<String> = runCatchingFirestore(OperationType.CREATE, "reels") {
        val uid = requireUserId()
        val safeCaption = caption.trim().take(300)
        require(safeCaption.isNotEmpty()) { "Caption cannot be empty." }
        val tags = hashtagsRaw.split(Regex("[\\s,]+"))
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .map { if (it.startsWith("#")) it else "#$it" }
            .take(10)

        val ref = db.collection("reels").document()
        val payload = mapOf(
            "authorId" to uid,
            "visibility" to "public",
            "authorName" to account.displayName.ifBlank { "Creator" }.take(60),
            "authorHandle" to account.handle.ifBlank { "@creator" }.take(40),
            "authorAvatarKey" to account.avatarKey.ifBlank { "studio_desk" }.take(80),
            "caption" to safeCaption,
            "audioTrack" to audioTrack.trim().ifBlank { "Original Audio" }.take(80),
            "coverKey" to coverKey.ifBlank { "neon_city" }.take(60),
            "mediaUri" to mediaUri.take(500).ifBlank { null },
            "monetized" to monetized,
            "subscriberOnly" to subscriberOnly,
            "hashtags" to tags,
            "likesCount" to 0L,
            "commentsCount" to 0L,
            "sharesCount" to 0L,
            "viewsCount" to 1L,
            "pulseScore" to 0L,
            "watchTimeSec" to 15L,
            "completionRate" to 0.0,
            "estimatedRevenueUsd" to 0.0,
            "pollQuestion" to pollQuestion.trim().take(120).ifBlank { null },
            "pollOptionA" to pollOptionA.trim().take(40).ifBlank { null },
            "pollOptionB" to pollOptionB.trim().take(40).ifBlank { null },
            "pollOptionAVotes" to 0L,
            "pollOptionBVotes" to 0L,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null }

        ref.set(payload).await()

        // Increment creator reelsCount safely
        db.collection("creators").document(uid)
            .update(
                mapOf(
                    "reelsCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

        // Create real-time notification confirming publish
        createLocalNotification(
            uid = uid,
            actorName = "ReelPulse Studio",
            actorHandle = "@studio",
            type = "MILESTONE",
            title = if (monetized) "Reel Live & Monetized!" else "Reel Published!",
            body = "Your reel \"${safeCaption.take(60)}\" is now live on the pulse feed.",
            reelId = ref.id
        )
        ref.id
    }

    suspend fun toggleLike(reel: Reel, currentlyLiked: Boolean): Result<Unit> =
        runCatchingFirestore(OperationType.UPDATE, "reels/${reel.id}") {
            val uid = requireUserId()
            val likeRef = db.collection("users").document(uid).collection("likedReels").document(reel.id)
            val reelRef = db.collection("reels").document(reel.id)
            val nextLikes = if (currentlyLiked) max(0L, reel.likesCount - 1L) else reel.likesCount + 1L
            if (currentlyLiked) {
                likeRef.delete().await()
            } else {
                likeRef.set(
                    mapOf(
                        "userId" to uid,
                        "targetId" to reel.id,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            reelRef.update(
                mapOf(
                    "likesCount" to nextLikes,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun toggleSave(reelId: String, currentlySaved: Boolean): Result<Unit> =
        runCatchingFirestore(OperationType.WRITE, "users/savedReels/$reelId") {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("savedReels").document(reelId)
            if (currentlySaved) {
                ref.delete().await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "targetId" to reelId,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        }

    suspend fun sendPulseBoost(reel: Reel): Result<Unit> =
        runCatchingFirestore(OperationType.UPDATE, "reels/${reel.id}") {
            requireUserId()
            db.collection("reels").document(reel.id).update(
                mapOf(
                    "pulseScore" to FieldValue.increment(5L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun votePoll(reel: Reel, chooseA: Boolean): Result<Unit> =
        runCatchingFirestore(OperationType.UPDATE, "reels/${reel.id}") {
            requireUserId()
            val field = if (chooseA) "pollOptionAVotes" else "pollOptionBVotes"
            db.collection("reels").document(reel.id).update(
                mapOf(
                    field to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun addComment(reel: Reel, account: UserAccount, text: String): Result<Unit> =
        runCatchingFirestore(OperationType.CREATE, "reels/${reel.id}/comments") {
            val uid = requireUserId()
            val clean = text.trim().take(300)
            require(clean.isNotEmpty()) { "Comment cannot be empty." }
            val cRef = db.collection("reels").document(reel.id).collection("comments").document()
            cRef.set(
                mapOf(
                    "authorId" to uid,
                    "authorName" to account.displayName.ifBlank { "Creator" }.take(60),
                    "authorHandle" to account.handle.ifBlank { "@creator" }.take(40),
                    "reelAuthorId" to reel.authorId,
                    "visibility" to "public",
                    "text" to clean,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("reels").document(reel.id).update(
                mapOf(
                    "commentsCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun shareReel(reel: Reel): Result<Unit> =
        runCatchingFirestore(OperationType.UPDATE, "reels/${reel.id}") {
            requireUserId()
            db.collection("reels").document(reel.id).update(
                mapOf(
                    "sharesCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun toggleFollowCreator(creator: CreatorProfile, currentlyFollowing: Boolean): Result<Unit> =
        runCatchingFirestore(OperationType.UPDATE, "creators/${creator.creatorId}") {
            val uid = requireUserId()
            val followRef = db.collection("users").document(uid).collection("following").document(creator.creatorId)
            val nextFollowers = if (currentlyFollowing) max(0L, creator.followersCount - 1L) else creator.followersCount + 1L
            if (currentlyFollowing) {
                followRef.delete().await()
            } else {
                followRef.set(
                    mapOf(
                        "userId" to uid,
                        "targetId" to creator.creatorId,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            if (nextFollowers != creator.followersCount) {
                db.collection("creators").document(creator.creatorId).update(
                    mapOf(
                        "followersCount" to nextFollowers,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            if (creator.creatorId != uid) {
                db.collection("creators").document(uid).update(
                    mapOf(
                        "followingCount" to FieldValue.increment(if (currentlyFollowing) -1L else 1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        }

    suspend fun toggleSubscription(creator: CreatorProfile, currentlySubscribed: Boolean): Result<Unit> =
        runCatchingFirestore(OperationType.WRITE, "users/subscriptions/${creator.creatorId}") {
            val uid = requireUserId()
            val subRef = db.collection("users").document(uid).collection("subscriptions").document(creator.creatorId)
            val nextCount = if (currentlySubscribed) max(0L, creator.subscriberCount - 1L) else creator.subscriberCount + 1L
            if (currentlySubscribed) {
                subRef.delete().await()
            } else {
                subRef.set(
                    mapOf(
                        "userId" to uid,
                        "creatorId" to creator.creatorId,
                        "creatorName" to creator.displayName.ifBlank { "Creator" }.take(60),
                        "tierName" to creator.subscriptionTierName.ifBlank { "Pulse VIP" }.take(40),
                        "monthlyPriceUsd" to creator.subscriptionPriceUsd,
                        "active" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                createLocalNotification(
                    uid = uid,
                    actorName = creator.displayName.ifBlank { "Creator" },
                    actorHandle = creator.handle,
                    type = "SUBSCRIPTION",
                    title = "Subscribed to ${creator.subscriptionTierName}",
                    body = "VIP reels and perks unlocked for \$${String.format("%.2f", creator.subscriptionPriceUsd)}/mo."
                )
            }
            if (nextCount != creator.subscriberCount) {
                db.collection("creators").document(creator.creatorId).update(
                    mapOf(
                        "subscriberCount" to nextCount,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        }

    // --- Creator Fund, Monetization & Payouts ---

    suspend fun toggleCreatorFund(enroll: Boolean): Result<Unit> =
        runCatchingFirestore(OperationType.UPDATE, "users/creatorFund") {
            val uid = requireUserId()
            db.collection("users").document(uid).update(
                mapOf(
                    "creatorFundEnrolled" to enroll,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (enroll) {
                createLocalNotification(
                    uid = uid,
                    actorName = "Creator Fund",
                    actorHandle = "@reelpulse",
                    type = "CREATOR_FUND",
                    title = "Creator Fund Active!",
                    body = "You are now earning bonus RPM payouts from eligible reels."
                )
            }
        }

    suspend fun toggleGlobalMonetization(enabled: Boolean): Result<Unit> =
        runCatchingFirestore(OperationType.UPDATE, "users/monetization") {
            val uid = requireUserId()
            db.collection("users").document(uid).update(
                mapOf(
                    "monetizationEnabled" to enabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun updateSubscriptionTier(tierName: String, priceUsd: Double, perks: String): Result<Unit> =
        runCatchingFirestore(OperationType.UPDATE, "users/subscriptionTier") {
            val uid = requireUserId()
            val cleanTier = tierName.trim().take(40).ifBlank { "Pulse VIP" }
            val safePrice = round(priceUsd.coerceIn(0.99, 499.99) * 100.0) / 100.0
            db.collection("users").document(uid).update(
                mapOf(
                    "subscriptionTierName" to cleanTier,
                    "subscriptionPriceUsd" to safePrice,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("creators").document(uid).update(
                mapOf(
                    "subscriptionTierName" to cleanTier,
                    "subscriptionPriceUsd" to safePrice,
                    "subscriptionPerks" to perks.trim().take(200),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun requestPayout(account: UserAccount, amountUsd: Double, source: String, method: String): Result<Unit> =
        runCatchingFirestore(OperationType.CREATE, "users/payouts") {
            val uid = requireUserId()
            require(amountUsd > 0.0 && amountUsd <= account.pendingEarningsUsd) {
                "Enter an amount up to your pending balance."
            }
            val safeAmount = round(amountUsd * 100.0) / 100.0
            val nextPending = max(0.0, round((account.pendingEarningsUsd - safeAmount) * 100.0) / 100.0)
            val payoutRef = db.collection("users").document(uid).collection("payouts").document()
            payoutRef.set(
                mapOf(
                    "userId" to uid,
                    "amountUsd" to safeAmount,
                    "source" to source,
                    "status" to "PENDING",
                    "method" to method.trim().ifBlank { "UPI Instant" }.take(80),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("users").document(uid).update(
                mapOf(
                    "pendingEarningsUsd" to nextPending,
                    "payoutMethod" to method.trim().ifBlank { "UPI Instant" }.take(80),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            createLocalNotification(
                uid = uid,
                actorName = "ReelPulse Payouts",
                actorHandle = "@finance",
                type = "CREATOR_FUND",
                title = "Payout Requested: \$${String.format("%.2f", safeAmount)}",
                body = "Transfer initiated to $method."
            )
        }

    // --- Profile Editing ---

    suspend fun updateProfile(
        displayName: String,
        handle: String,
        bio: String,
        avatarUri: String?
    ): Result<Unit> = runCatchingFirestore(OperationType.UPDATE, "users/profile") {
        val uid = requireUserId()
        val cleanName = displayName.trim().take(60)
        val rawHandle = handle.trim().take(39)
        val cleanHandle = if (rawHandle.startsWith("@")) rawHandle else "@$rawHandle"
        require(cleanName.isNotEmpty()) { "Display name cannot be empty." }
        require(cleanHandle.length >= 2) { "Handle must have at least 1 character." }

        val userUpdate = mutableMapOf<String, Any>(
            "displayName" to cleanName,
            "handle" to cleanHandle.take(40),
            "bio" to bio.trim().take(240),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (!avatarUri.isNullOrBlank()) {
            userUpdate["avatarUri"] = avatarUri.take(500)
        }
        db.collection("users").document(uid).update(userUpdate).await()
        db.collection("creators").document(uid).update(
            mapOf(
                "displayName" to cleanName,
                "handle" to cleanHandle.take(40),
                "bio" to bio.trim().take(240),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    // --- Notifications ---

    suspend fun toggleNotificationsEnabled(enabled: Boolean): Result<Unit> =
        runCatchingFirestore(OperationType.UPDATE, "users/notificationsEnabled") {
            val uid = requireUserId()
            db.collection("users").document(uid).update(
                mapOf(
                    "notificationsEnabled" to enabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun markNotificationRead(notifId: String): Result<Unit> =
        runCatchingFirestore(OperationType.UPDATE, "users/notifications/$notifId") {
            val uid = requireUserId()
            db.collection("users").document(uid).collection("notifications").document(notifId)
                .update(
                    mapOf(
                        "read" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
        }

    suspend fun replyToNotification(notifId: String, replyText: String): Result<Unit> =
        runCatchingFirestore(OperationType.UPDATE, "users/notifications/$notifId") {
            val uid = requireUserId()
            val clean = replyText.trim().take(240)
            require(clean.isNotEmpty()) { "Reply cannot be empty." }
            db.collection("users").document(uid).collection("notifications").document(notifId)
                .update(
                    mapOf(
                        "read" to true,
                        "replied" to true,
                        "replyText" to clean,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
        }

    suspend fun sendLiveTestNotification(
        actorName: String,
        title: String,
        body: String,
        reelId: String = ""
    ): Result<String> = runCatchingFirestore(OperationType.CREATE, "users/notifications") {
        val uid = requireUserId()
        createLocalNotification(
            uid = uid,
            actorName = actorName,
            actorHandle = "@livepulse",
            type = "COMMENT",
            title = title,
            body = body,
            reelId = reelId
        )
    }

    private suspend fun createLocalNotification(
        uid: String,
        actorName: String,
        actorHandle: String,
        type: String,
        title: String,
        body: String,
        reelId: String = ""
    ): String {
        val ref = db.collection("users").document(uid).collection("notifications").document()
        val payload = mapOf(
            "userId" to uid,
            "actorName" to actorName.take(60),
            "actorHandle" to actorHandle.take(40),
            "type" to type,
            "title" to title.take(100),
            "body" to body.take(280),
            "reelId" to reelId.take(128).ifBlank { null },
            "read" to false,
            "replied" to false,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null }
        ref.set(payload).await()
        return ref.id
    }

    private suspend fun <T> runCatchingFirestore(
        op: OperationType,
        path: String,
        block: suspend () -> T
    ): Result<T> {
        return try {
            Result.success(block())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, op, path)
            Result.failure(e)
        }
    }
}
