package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AnalyticsPoint
import com.example.data.AppNotification
import com.example.data.CreatorProfile
import com.example.data.PayoutRecord
import com.example.data.Reel
import com.example.data.ReelComment
import com.example.data.ReelPulseRepository
import com.example.data.Subscription
import com.example.data.UiState
import com.example.data.UserAccount
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class ReelPulseViewModel(
    private val repository: ReelPulseRepository,
    val currentUserId: String,
    private val firebaseUser: FirebaseUser?
) : ViewModel() {

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _activeCommentReelId = MutableStateFlow<String?>(null)
    val activeCommentReelId: StateFlow<String?> = _activeCommentReelId.asStateFlow()

    private val _votedPolls = MutableStateFlow<Map<String, Boolean>>(emptyMap())
    val votedPolls: StateFlow<Map<String, Boolean>> = _votedPolls.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    val accountState: StateFlow<UiState<UserAccount?>> =
        repository.observeUserAccount(currentUserId).toUiStateFlow("account")

    val creatorsState: StateFlow<UiState<List<CreatorProfile>>> =
        repository.observeCreators(currentUserId).toUiStateFlow("creators")

    val reelsState: StateFlow<UiState<List<Reel>>> =
        repository.observePublicReels(currentUserId).toUiStateFlow("reels")

    val likedIds: StateFlow<Set<String>> =
        repository.observeLikedIds(currentUserId).safeStateIn(emptySet(), "likedIds")

    val savedIds: StateFlow<Set<String>> =
        repository.observeSavedIds(currentUserId).safeStateIn(emptySet(), "savedIds")

    val followingIds: StateFlow<Set<String>> =
        repository.observeFollowingIds(currentUserId).safeStateIn(emptySet(), "followingIds")

    val subscriptions: StateFlow<List<Subscription>> =
        repository.observeSubscriptions(currentUserId).safeStateIn(emptyList(), "subscriptions")

    val notificationsState: StateFlow<UiState<List<AppNotification>>> =
        repository.observeNotifications(currentUserId).toUiStateFlow("notifications")

    val payoutsState: StateFlow<UiState<List<PayoutRecord>>> =
        repository.observePayouts(currentUserId).toUiStateFlow("payouts")

    val analyticsState: StateFlow<UiState<List<AnalyticsPoint>>> =
        repository.observeAnalytics(currentUserId).toUiStateFlow("analytics")

    val commentsState: StateFlow<UiState<List<ReelComment>>> = _activeCommentReelId
        .flatMapLatest { reelId ->
            if (reelId.isNullOrBlank()) flowOf(emptyList())
            else repository.observeComments(currentUserId, reelId)
        }
        .toUiStateFlow("comments")

    init {
        if (firebaseUser != null) {
            viewModelScope.launch {
                val (pendingName, pendingHandle) = com.example.auth.PendingPhoneSignup.consume()
                repository.ensureAccountInitialized(
                    user = firebaseUser,
                    preferredDisplayName = pendingName,
                    preferredHandle = pendingHandle
                ).onFailure { Log.w(TAG, "Account init warning: ${it.message}") }
            }
        }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun openComments(reelId: String?) {
        _activeCommentReelId.value = reelId
    }

    fun toggleLike(reel: Reel) {
        val currentlyLiked = likedIds.value.contains(reel.id)
        viewModelScope.launch {
            repository.toggleLike(reel, currentlyLiked)
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Couldn't update like." }
        }
    }

    fun toggleSave(reelId: String) {
        val currentlySaved = savedIds.value.contains(reelId)
        viewModelScope.launch {
            repository.toggleSave(reelId, currentlySaved)
                .onSuccess {
                    _statusMessage.value = if (currentlySaved) "Removed from saved" else "Saved to your collection"
                }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Couldn't save reel." }
        }
    }

    fun sendPulseBoost(reel: Reel) {
        viewModelScope.launch {
            repository.sendPulseBoost(reel)
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Pulse boost failed." }
        }
    }

    fun votePoll(reel: Reel, chooseA: Boolean) {
        if (_votedPolls.value.containsKey(reel.id)) return
        _votedPolls.value = _votedPolls.value + (reel.id to chooseA)
        viewModelScope.launch {
            repository.votePoll(reel, chooseA)
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Vote failed." }
        }
    }

    fun addComment(reel: Reel, text: String) {
        val account = (accountState.value as? UiState.Success)?.data ?: UserAccount(
            userId = currentUserId,
            displayName = firebaseUser?.displayName ?: "Creator",
            handle = "@creator"
        )
        viewModelScope.launch {
            repository.addComment(reel, account, text)
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Comment failed." }
        }
    }

    fun shareReel(reel: Reel) {
        viewModelScope.launch {
            repository.shareReel(reel)
                .onSuccess { _statusMessage.value = "Share link counted!" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Share failed." }
        }
    }

    fun toggleFollow(creator: CreatorProfile) {
        val currentlyFollowing = followingIds.value.contains(creator.creatorId)
        viewModelScope.launch {
            repository.toggleFollowCreator(creator, currentlyFollowing)
                .onSuccess {
                    _statusMessage.value = if (currentlyFollowing) "Unfollowed ${creator.handle}" else "Following ${creator.handle}"
                }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Couldn't update follow state." }
        }
    }

    fun toggleSubscribe(creator: CreatorProfile) {
        val active = subscriptions.value.any { it.creatorId == creator.creatorId && it.active }
        viewModelScope.launch {
            repository.toggleSubscription(creator, active)
                .onSuccess {
                    _statusMessage.value = if (active) {
                        "Unsubscribed from ${creator.displayName}"
                    } else {
                        "Subscribed to ${creator.subscriptionTierName}!"
                    }
                }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Subscription failed." }
        }
    }

    fun publishReel(
        caption: String,
        audioTrack: String,
        coverKey: String,
        mediaUri: String,
        hashtagsRaw: String,
        monetized: Boolean,
        subscriberOnly: Boolean,
        pollQuestion: String,
        pollOptionA: String,
        pollOptionB: String,
        onPublished: () -> Unit
    ) {
        val account = (accountState.value as? UiState.Success)?.data ?: UserAccount(
            userId = currentUserId,
            displayName = firebaseUser?.displayName ?: "Creator",
            handle = "@creator"
        )
        _isBusy.value = true
        viewModelScope.launch {
            repository.publishReel(
                account = account,
                caption = caption,
                audioTrack = audioTrack,
                coverKey = coverKey,
                mediaUri = mediaUri,
                hashtagsRaw = hashtagsRaw,
                monetized = monetized,
                subscriberOnly = subscriberOnly,
                pollQuestion = pollQuestion,
                pollOptionA = pollOptionA,
                pollOptionB = pollOptionB
            ).onSuccess {
                _statusMessage.value = if (monetized) "Reel published & monetized!" else "Reel published!"
                onPublished()
            }.onFailure {
                _statusMessage.value = it.localizedMessage ?: "Failed to publish reel."
            }
            _isBusy.value = false
        }
    }

    fun toggleCreatorFund(enroll: Boolean) {
        viewModelScope.launch {
            repository.toggleCreatorFund(enroll)
                .onSuccess {
                    _statusMessage.value = if (enroll) "Welcome to the Creator Fund!" else "Paused Creator Fund enrollment."
                }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Action failed." }
        }
    }

    fun toggleMonetization(enabled: Boolean) {
        viewModelScope.launch {
            repository.toggleGlobalMonetization(enabled)
                .onSuccess {
                    _statusMessage.value = if (enabled) "Ad monetization active" else "Ad monetization paused"
                }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Update failed." }
        }
    }

    fun updateSubscriptionTier(tierName: String, priceUsd: Double, perks: String) {
        viewModelScope.launch {
            repository.updateSubscriptionTier(tierName, priceUsd, perks)
                .onSuccess { _statusMessage.value = "Subscription tier updated!" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Tier update failed." }
        }
    }

    fun requestPayout(amountUsd: Double, source: String, method: String) {
        val account = (accountState.value as? UiState.Success)?.data ?: return
        _isBusy.value = true
        viewModelScope.launch {
            repository.requestPayout(account, amountUsd, source, method)
                .onSuccess { _statusMessage.value = "Payout requested successfully!" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Payout request failed." }
            _isBusy.value = false
        }
    }

    fun updateProfile(displayName: String, handle: String, bio: String, avatarUri: String?) {
        _isBusy.value = true
        viewModelScope.launch {
            repository.updateProfile(displayName, handle, bio, avatarUri)
                .onSuccess { _statusMessage.value = "Profile updated!" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Profile update failed." }
            _isBusy.value = false
        }
    }

    fun toggleNotifications(enabled: Boolean) {
        viewModelScope.launch {
            repository.toggleNotificationsEnabled(enabled)
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Setting update failed." }
        }
    }

    fun markNotificationRead(notifId: String) {
        viewModelScope.launch {
            repository.markNotificationRead(notifId)
        }
    }

    fun replyToNotification(notifId: String, replyText: String) {
        viewModelScope.launch {
            repository.replyToNotification(notifId, replyText)
                .onSuccess { _statusMessage.value = "Reply sent in real-time!" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Reply failed." }
        }
    }

    fun triggerLiveNotification(onCreated: (notifId: String, title: String, body: String) -> Unit) {
        val title = "Live Fan Pulse from @zoya.vfx"
        val body = "\"Whoa your neon reel is trending! Reply or boost right from this alert.\""
        viewModelScope.launch {
            repository.sendLiveTestNotification(
                actorName = "Zoya VFX",
                title = title,
                body = body
            ).onSuccess { notifId ->
                onCreated(notifId, title, body)
                _statusMessage.value = "Live interactive push alert dispatched!"
            }.onFailure {
                _statusMessage.value = it.localizedMessage ?: "Failed to create alert."
            }
        }
    }

    private fun <T> Flow<T>.toUiStateFlow(label: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                val root = fsError ?: error
                Log.w(TAG, "Error observing $label", root)
                emit(UiState.Error(root.message ?: "Failed to load $label"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    private fun <T> Flow<T>.safeStateIn(initial: T, label: String): StateFlow<T> =
        catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            Log.w(TAG, "Stream error on $label", fsError ?: error)
            emit(initial)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = initial
        )

    private companion object {
        const val TAG = "ReelPulseVM"
    }
}
