package com.example.ui.viewmodel

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.LiveModerationResult
import com.example.data.ai.ModerationAiRepository
import com.example.data.ai.PhotoModerationResult
import com.example.data.model.ADMIN_BOOTSTRAP_EMAIL
import com.example.data.model.AccountStatus
import com.example.data.model.ChallengeItem
import com.example.data.model.ChatMessage
import com.example.data.model.ChatRoom
import com.example.data.model.ChatRoomMessage
import com.example.data.model.LiveComment
import com.example.data.model.LiveGesture
import com.example.data.model.LiveStream
import com.example.data.model.LiveStreamStatus
import com.example.data.model.ModerationAlert
import com.example.data.model.StageBackground
import com.example.data.model.SupportMessage
import com.example.data.model.SupportThread
import com.example.data.model.SupportThreadStatus
import com.example.data.model.UserLike
import com.example.data.model.UserMatch
import com.example.data.model.UserProfile
import com.example.data.model.UserProgress
import com.example.data.model.VideoCallSession
import com.example.data.model.VideoCallStatus
import com.example.data.model.VirtualGift
import com.example.data.repository.NearSparkRepository
import com.example.ui.components.BeautyFilterPreset
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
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

private const val TAG = "NearSparkVM"
private const val STOP_TIMEOUT_MILLIS = 5000L

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface PhotoCheckState {
    data object Idle : PhotoCheckState
    data object Checking : PhotoCheckState
    data class Safe(val result: PhotoModerationResult, val dataUri: String) : PhotoCheckState
    data class Rejected(val reason: String) : PhotoCheckState
    data class Error(val message: String) : PhotoCheckState
}

@OptIn(ExperimentalCoroutinesApi::class)
class NearSparkViewModel(
    private val repository: NearSparkRepository,
    private val aiRepository: ModerationAiRepository,
    val currentUserId: String,
    val currentUserEmail: String?,
    val isEmailVerified: Boolean,
) : ViewModel() {

    val isAdmin: Boolean =
        currentUserEmail?.trim().equals(ADMIN_BOOTSTRAP_EMAIL, ignoreCase = true)

    private fun <T> Flow<T>.asUiState(label: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing $label", rootError)
                emit(UiState.Error(rootError.message ?: "Failed to load $label"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading,
            )

    val myProfileState: StateFlow<UiState<UserProfile?>> =
        repository.observeMyProfile(currentUserId).asUiState("profile")

    val approvedLocalsState: StateFlow<UiState<List<UserProfile>>> =
        repository.observeApprovedLocals().asUiState("nearby locals")

    val myLikesState: StateFlow<UiState<List<UserLike>>> =
        repository.observeMyOutgoingLikes(currentUserId).asUiState("likes")

    val myMatchesState: StateFlow<UiState<List<UserMatch>>> =
        repository.observeMyMatches(currentUserId).asUiState("matches")

    val liveStreamsState: StateFlow<UiState<List<LiveStream>>> =
        repository.observeLiveStreams().asUiState("live streams")

    val myProgressState: StateFlow<UiState<UserProgress?>> =
        repository.observeMyProgress(currentUserId).asUiState("progress & rewards")

    val myVideoCallsState: StateFlow<UiState<List<VideoCallSession>>> =
        repository.observeMyVideoCalls(currentUserId).asUiState("video calls")

    val openChatRoomsState: StateFlow<UiState<List<ChatRoom>>> =
        repository.observeOpenChatRooms().asUiState("global chat rooms")

    init {
        viewModelScope.launch {
            repository.ensureMyProgress()
        }
    }

    val adminUsersState: StateFlow<UiState<List<UserProfile>>> =
        if (isAdmin) {
            repository.observeAllProfilesForAdmin().asUiState("all accounts")
        } else {
            MutableStateFlow<UiState<List<UserProfile>>>(UiState.Success(emptyList())).asStateFlow()
        }

    val adminAlertsState: StateFlow<UiState<List<ModerationAlert>>> =
        if (isAdmin) {
            repository.observeAllAlertsForAdmin().asUiState("moderation alerts")
        } else {
            MutableStateFlow<UiState<List<ModerationAlert>>>(UiState.Success(emptyList())).asStateFlow()
        }

    val adminLiveStreamsState: StateFlow<UiState<List<LiveStream>>> =
        if (isAdmin) {
            repository.observeAllLiveStreamsForAdmin().asUiState("all live streams")
        } else {
            MutableStateFlow<UiState<List<LiveStream>>>(UiState.Success(emptyList())).asStateFlow()
        }

    val adminMatchesState: StateFlow<UiState<List<UserMatch>>> =
        if (isAdmin) {
            repository.observeAllMatchesForAdmin().asUiState("all chats")
        } else {
            MutableStateFlow<UiState<List<UserMatch>>>(UiState.Success(emptyList())).asStateFlow()
        }

    val mySupportThreadState: StateFlow<UiState<SupportThread?>> =
        repository.observeMySupportThread(currentUserId).asUiState("support thread")

    val mySupportMessagesState: StateFlow<UiState<List<SupportMessage>>> =
        repository.observeSupportMessages(currentUserId).asUiState("support messages")

    val adminSupportThreadsState: StateFlow<UiState<List<SupportThread>>> =
        if (isAdmin) {
            repository.observeAllSupportThreadsForAdmin().asUiState("support inbox")
        } else {
            MutableStateFlow<UiState<List<SupportThread>>>(UiState.Success(emptyList())).asStateFlow()
        }

    val adminChatRoomsState: StateFlow<UiState<List<ChatRoom>>> =
        if (isAdmin) {
            repository.observeAllChatRoomsForAdmin().asUiState("all chat rooms")
        } else {
            MutableStateFlow<UiState<List<ChatRoom>>>(UiState.Success(emptyList())).asStateFlow()
        }

    private val activeMatchId = MutableStateFlow<String?>(null)
    val activeMatchMessagesState: StateFlow<UiState<List<ChatMessage>>> =
        activeMatchId.flatMapLatest { matchId ->
            if (matchId == null) flowOf(emptyList())
            else repository.observeMatchMessages(matchId, currentUserId)
        }.asUiState("chat messages")

    private val activeChatRoomId = MutableStateFlow<String?>(null)
    val activeChatRoomMessagesState: StateFlow<UiState<List<ChatRoomMessage>>> =
        activeChatRoomId.flatMapLatest { roomId ->
            if (roomId == null) flowOf(emptyList())
            else repository.observeChatRoomMessages(roomId)
        }.asUiState("global room messages")

    private val activeStreamId = MutableStateFlow<String?>(null)
    val activeStreamCommentsState: StateFlow<UiState<List<LiveComment>>> =
        activeStreamId.flatMapLatest { streamId ->
            if (streamId == null) flowOf(emptyList())
            else repository.observeStreamComments(streamId)
        }.asUiState("live stream chat")

    private val adminInspectStreamId = MutableStateFlow<String?>(null)
    val adminStreamCommentsState: StateFlow<UiState<List<LiveComment>>> =
        adminInspectStreamId.flatMapLatest { streamId ->
            if (!isAdmin || streamId == null) flowOf(emptyList())
            else repository.observeStreamComments(streamId)
        }.asUiState("admin stream chat")

    private val adminInspectMatchId = MutableStateFlow<String?>(null)
    val adminMatchMessagesState: StateFlow<UiState<List<ChatMessage>>> =
        adminInspectMatchId.flatMapLatest { matchId ->
            if (!isAdmin || matchId == null) flowOf(emptyList())
            else repository.observeAllMatchMessagesForAdmin(matchId)
        }.asUiState("admin chat messages")

    private val adminInspectSupportThreadId = MutableStateFlow<String?>(null)
    val adminSupportMessagesState: StateFlow<UiState<List<SupportMessage>>> =
        adminInspectSupportThreadId.flatMapLatest { threadId ->
            if (!isAdmin || threadId == null) flowOf(emptyList())
            else repository.observeSupportMessages(threadId)
        }.asUiState("admin support messages")

    private val adminInspectChatRoomId = MutableStateFlow<String?>(null)
    val adminChatRoomMessagesState: StateFlow<UiState<List<ChatRoomMessage>>> =
        adminInspectChatRoomId.flatMapLatest { roomId ->
            if (!isAdmin || roomId == null) flowOf(emptyList())
            else repository.observeChatRoomMessages(roomId)
        }.asUiState("admin chat room messages")

    private val _photoCheckState = MutableStateFlow<PhotoCheckState>(PhotoCheckState.Idle)
    val photoCheckState: StateFlow<PhotoCheckState> = _photoCheckState.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _isSavingProfile = MutableStateFlow(false)
    val isSavingProfile: StateFlow<Boolean> = _isSavingProfile.asStateFlow()

    private val _isModeratingLive = MutableStateFlow(false)
    val isModeratingLive: StateFlow<Boolean> = _isModeratingLive.asStateFlow()

    private val _isModeratingRoomMessage = MutableStateFlow(false)
    val isModeratingRoomMessage: StateFlow<Boolean> = _isModeratingRoomMessage.asStateFlow()

    private val _passedUserIds = MutableStateFlow<List<String>>(emptyList())
    val passedUserIds: StateFlow<List<String>> = _passedUserIds.asStateFlow()

    private val _latestMatchBanner = MutableStateFlow<UserProfile?>(null)
    val latestMatchBanner: StateFlow<UserProfile?> = _latestMatchBanner.asStateFlow()

    private val _beautyFilterPreset = MutableStateFlow(BeautyFilterPreset.SOFT_GLOW)
    val beautyFilterPreset: StateFlow<BeautyFilterPreset> = _beautyFilterPreset.asStateFlow()

    private val _beautyFilterIntensity = MutableStateFlow(0.6f)
    val beautyFilterIntensity: StateFlow<Float> = _beautyFilterIntensity.asStateFlow()

    private val _activeVideoCallMatch = MutableStateFlow<UserMatch?>(null)
    val activeVideoCallMatch: StateFlow<UserMatch?> = _activeVideoCallMatch.asStateFlow()

    fun clearActionMessage() {
        _actionMessage.value = null
    }

    fun dismissMatchBanner() {
        _latestMatchBanner.value = null
    }

    fun setBeautyFilterPreset(preset: BeautyFilterPreset) {
        _beautyFilterPreset.value = preset
    }

    fun setBeautyFilterIntensity(intensity: Float) {
        _beautyFilterIntensity.value = intensity.coerceIn(0.1f, 1f)
    }

    fun closeVideoCallOverlay() {
        _activeVideoCallMatch.value = null
    }

    fun selectMatch(matchId: String?) {
        activeMatchId.value = matchId
    }

    fun selectChatRoom(roomId: String?) {
        activeChatRoomId.value = roomId
    }

    fun selectStream(streamId: String?) {
        activeStreamId.value = streamId
    }

    fun selectAdminInspectStream(streamId: String?) {
        adminInspectStreamId.value = streamId
    }

    fun selectAdminInspectMatch(matchId: String?) {
        adminInspectMatchId.value = matchId
    }

    fun selectAdminInspectSupportThread(threadId: String?) {
        adminInspectSupportThreadId.value = threadId
    }

    fun selectAdminInspectChatRoom(roomId: String?) {
        adminInspectChatRoomId.value = roomId
    }

    fun screenPhotoForNudity(bitmap: Bitmap, dataUri: String) {
        viewModelScope.launch {
            _photoCheckState.value = PhotoCheckState.Checking
            aiRepository.screenProfilePhoto(bitmap)
                .onSuccess { result ->
                    if (result.safe) {
                        _photoCheckState.value = PhotoCheckState.Safe(result, dataUri)
                    } else {
                        _photoCheckState.value = PhotoCheckState.Rejected(result.summary)
                    }
                }
                .onFailure { error ->
                    _photoCheckState.value = PhotoCheckState.Error(
                        error.localizedMessage ?: "Could not verify photo safety. Please try again."
                    )
                }
        }
    }

    fun resetPhotoCheck() {
        _photoCheckState.value = PhotoCheckState.Idle
    }

    fun submitRegistration(
        existingProfile: UserProfile?,
        displayName: String,
        ageText: String,
        city: String,
        bio: String,
        interests: List<String>,
        photoData: String,
        aiPhotoVerdict: String,
        latitude: Double,
        longitude: Double,
        onSubmitted: () -> Unit = {},
    ) {
        val parsedAge = ageText.trim().toLongOrNull()
        if (parsedAge == null || parsedAge < 18L || parsedAge > 120L) {
            _actionMessage.value = "You must be 18 or older to register on NearSpark."
            return
        }
        viewModelScope.launch {
            _isSavingProfile.value = true
            repository.saveUserRegistration(
                existingProfile = existingProfile,
                displayName = displayName,
                age = parsedAge,
                city = city,
                bio = bio,
                interests = interests,
                photoData = photoData,
                aiPhotoVerdict = aiPhotoVerdict,
                latitude = latitude,
                longitude = longitude,
            ).onSuccess {
                _actionMessage.value = if (existingProfile == null) {
                    "Profile submitted! Awaiting Admin approval."
                } else {
                    "Profile updated."
                }
                onSubmitted()
            }.onFailure { error ->
                _actionMessage.value = error.localizedMessage ?: "Failed to save profile."
            }
            _isSavingProfile.value = false
        }
    }

    fun passLocalUser(userId: String) {
        if (userId !in _passedUserIds.value) {
            _passedUserIds.value = _passedUserIds.value + userId
            viewModelScope.launch {
                repository.recordSwipeProgress()
            }
        }
    }

    fun rewindLastPass() {
        val current = _passedUserIds.value
        if (current.isNotEmpty()) {
            _passedUserIds.value = current.dropLast(1)
            _actionMessage.value = "Brought back your last QuickPick profile."
        }
    }

    fun sparkLocalUser(myProfile: UserProfile, target: UserProfile) {
        viewModelScope.launch {
            repository.likeUser(myProfile, target)
                .onSuccess { outcome ->
                    repository.recordSwipeProgress()
                    if (outcome.matched) {
                        _latestMatchBanner.value = target
                    } else {
                        _actionMessage.value = "Connected with ${target.displayName}!"
                    }
                }
                .onFailure { error ->
                    _actionMessage.value = error.localizedMessage ?: "Could not connect with ${target.displayName}."
                }
        }
    }

    fun sendChatMessage(match: UserMatch, myProfile: UserProfile, text: String) {
        if (text.isBlank()) return
        viewModelScope.launch {
            repository.sendChatMessage(match, myProfile, text)
                .onFailure { error ->
                    _actionMessage.value = error.localizedMessage ?: "Failed to send message."
                }
        }
    }

    fun startOrJoinVideoCall(match: UserMatch, myProfile: UserProfile) {
        viewModelScope.launch {
            repository.startOrJoinVideoCall(match, myProfile)
                .onSuccess {
                    _activeVideoCallMatch.value = match
                }
                .onFailure { error ->
                    _actionMessage.value = error.localizedMessage ?: "Could not start video chat."
                }
        }
    }

    fun answerIncomingVideoCall(match: UserMatch, session: VideoCallSession) {
        viewModelScope.launch {
            val isCaller = session.callerId == currentUserId
            repository.updateVideoCallState(
                matchId = session.matchId,
                isCaller = isCaller,
                status = VideoCallStatus.ACTIVE,
            ).onSuccess {
                _activeVideoCallMatch.value = match
            }.onFailure { error ->
                _actionMessage.value = error.localizedMessage ?: "Could not answer video call."
            }
        }
    }

    fun updateVideoCallMedia(matchId: String, isCaller: Boolean, cameraOn: Boolean? = null, micMuted: Boolean? = null) {
        viewModelScope.launch {
            repository.updateVideoCallState(
                matchId = matchId,
                isCaller = isCaller,
                cameraOn = cameraOn,
                micMuted = micMuted,
            )
        }
    }

    fun endVideoCall(matchId: String, isCaller: Boolean) {
        viewModelScope.launch {
            repository.updateVideoCallState(
                matchId = matchId,
                isCaller = isCaller,
                status = VideoCallStatus.ENDED,
            )
            _activeVideoCallMatch.value = null
            _actionMessage.value = "Video chat ended."
        }
    }

    fun startLiveStream(
        hostProfile: UserProfile,
        title: String,
        stageBackground: StageBackground = StageBackground.CLEAN,
        spotlightItem: String = "",
        onCreated: (String) -> Unit,
    ) {
        viewModelScope.launch {
            repository.startLiveStream(
                hostProfile = hostProfile,
                title = title,
                beautyFilter = _beautyFilterPreset.value.name,
                stageBackground = stageBackground,
                spotlightItem = spotlightItem,
            )
                .onSuccess { streamId ->
                    activeStreamId.value = streamId
                    onCreated(streamId)
                }
                .onFailure { error ->
                    _actionMessage.value = error.localizedMessage ?: "Failed to start live stream."
                }
        }
    }

    fun endLiveStream(streamId: String, onEnded: () -> Unit = {}) {
        viewModelScope.launch {
            repository.endLiveStream(streamId)
                .onSuccess {
                    if (activeStreamId.value == streamId) {
                        activeStreamId.value = null
                    }
                    onEnded()
                }
                .onFailure { error ->
                    _actionMessage.value = error.localizedMessage ?: "Could not end stream."
                }
        }
    }

    fun sendModeratedLiveComment(stream: LiveStream, authorName: String, text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            _isModeratingLive.value = true
            val aiResult = aiRepository.moderateLiveComment(stream.title, authorName, clean)
            aiResult.onSuccess { moderation ->
                repository.postLiveCommentWithBotResult(stream, authorName, clean, moderation)
                    .onFailure { err ->
                        _actionMessage.value = err.localizedMessage ?: "Failed to post comment."
                    }
            }.onFailure { err ->
                _actionMessage.value = "Safety Bot check unavailable: ${err.localizedMessage ?: "try again"}"
            }
            _isModeratingLive.value = false
        }
    }

    fun scanLiveCameraFrame(stream: LiveStream, bitmap: Bitmap) {
        if (stream.streamStatus != LiveStreamStatus.LIVE) return
        viewModelScope.launch {
            aiRepository.moderateLiveStreamFrame(stream.title, bitmap)
                .onSuccess { moderation ->
                    repository.recordStreamFrameBotCheck(stream, moderation)
                }
                .onFailure { err ->
                    Log.w(TAG, "Frame bot scan error: ${err.localizedMessage}")
                }
        }
    }

    fun reportLiveStream(stream: LiveStream, reason: String) {
        viewModelScope.launch {
            repository.reportStreamToAdmin(stream, reason)
                .onSuccess {
                    _actionMessage.value = "Stream reported to Admin."
                }
                .onFailure { error ->
                    _actionMessage.value = error.localizedMessage ?: "Report failed."
                }
        }
    }

    fun adminApproveUser(userId: String) {
        viewModelScope.launch {
            repository.adminUpdateAccountStatus(userId, AccountStatus.APPROVED)
                .onSuccess { _actionMessage.value = "Account approved." }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Approval failed." }
        }
    }

    fun adminRejectUser(userId: String, reason: String) {
        viewModelScope.launch {
            repository.adminUpdateAccountStatus(
                targetUserId = userId,
                newStatus = AccountStatus.REJECTED,
                rejectionReason = reason.ifBlank { "Profile photo or info violates PG-13 guidelines." }
            )
                .onSuccess { _actionMessage.value = "Account rejected." }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Rejection failed." }
        }
    }

    fun adminResolveAlert(alertId: String) {
        viewModelScope.launch {
            repository.adminResolveAlert(alertId)
                .onSuccess { _actionMessage.value = "Alert resolved." }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Failed to resolve alert." }
        }
    }

    fun sendMessageToAdmin(
        existingThread: SupportThread?,
        userName: String,
        subject: String,
        text: String,
    ) {
        if (text.isBlank()) return
        viewModelScope.launch {
            repository.sendUserSupportMessage(
                existingThread = existingThread,
                userName = userName,
                userEmail = currentUserEmail,
                subject = subject,
                text = text,
            )
                .onSuccess { _actionMessage.value = "Message sent to Admin." }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Failed to send message to Admin." }
        }
    }

    fun adminReplyToSupportThread(thread: SupportThread, text: String) {
        if (text.isBlank()) return
        viewModelScope.launch {
            repository.sendAdminSupportReply(thread, text)
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Failed to send reply." }
        }
    }

    fun adminUpdateSupportThreadStatus(threadId: String, status: SupportThreadStatus) {
        viewModelScope.launch {
            repository.adminSetSupportThreadStatus(threadId, status)
                .onSuccess {
                    _actionMessage.value = if (status == SupportThreadStatus.RESOLVED) {
                        "Support thread marked resolved."
                    } else {
                        "Support thread reopened."
                    }
                }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Failed to update support thread." }
        }
    }

    fun toggleFavoriteCreator(hostId: String, hostName: String) {
        viewModelScope.launch {
            repository.toggleFavoriteCreator(hostId)
                .onSuccess { nowFav ->
                    _actionMessage.value = if (nowFav) {
                        "Favorited $hostName! You'll see alerts when they go live."
                    } else {
                        "Removed $hostName from Favorites."
                    }
                }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Could not update favorites." }
        }
    }

    fun claimChallengeReward(challenge: ChallengeItem) {
        viewModelScope.launch {
            repository.claimChallengeReward(challenge)
                .onSuccess {
                    _actionMessage.value = "Claimed +${challenge.rewardCoins} Spark Coins!"
                }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Could not claim challenge reward." }
        }
    }

    fun updateLiveStageEffects(
        streamId: String,
        spotlightItem: String? = null,
        stageBackground: StageBackground? = null,
        beautyFilter: String? = null,
    ) {
        viewModelScope.launch {
            repository.updateLiveStageEffects(
                streamId = streamId,
                spotlightItem = spotlightItem,
                stageBackground = stageBackground,
                beautyFilter = beautyFilter,
            ).onFailure { _actionMessage.value = it.localizedMessage ?: "Failed to update stage effect." }
        }
    }

    fun triggerLiveGesture(stream: LiveStream, gesture: LiveGesture, senderName: String) {
        viewModelScope.launch {
            repository.triggerLiveGesture(stream, gesture, senderName)
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Gesture failed." }
        }
    }

    fun requestJoinCoHost(stream: LiveStream, myName: String) {
        viewModelScope.launch {
            repository.requestGuestCoHost(stream, myName)
                .onSuccess { _actionMessage.value = "Guest request sent to ${stream.hostName}!" }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Could not request to join." }
        }
    }

    fun acceptGuestCoHost(stream: LiveStream, guestId: String, guestName: String) {
        viewModelScope.launch {
            repository.acceptGuestCoHost(stream, guestId, guestName)
                .onSuccess { _actionMessage.value = "$guestName added as co-streamer!" }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Could not add guest." }
        }
    }

    fun removeGuestOrPending(stream: LiveStream, guestId: String) {
        viewModelScope.launch {
            repository.removeGuestOrPending(stream, guestId)
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Could not update guests." }
        }
    }

    fun startLiveBattle(stream: LiveStream, opponentName: String) {
        viewModelScope.launch {
            repository.startLiveBattle(stream, opponentName)
                .onSuccess { _actionMessage.value = "Live Battle started!" }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Could not start battle." }
        }
    }

    fun cheerBattleSide(stream: LiveStream, cheerHost: Boolean, points: Long = 10L) {
        viewModelScope.launch {
            repository.cheerBattleSide(stream, cheerHost, points)
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Cheer failed." }
        }
    }

    fun endLiveBattle(stream: LiveStream) {
        viewModelScope.launch {
            repository.endLiveBattle(stream)
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Could not end battle." }
        }
    }

    fun sendVirtualGift(stream: LiveStream, senderName: String, gift: VirtualGift) {
        viewModelScope.launch {
            repository.sendVirtualGift(stream, senderName, gift)
                .onSuccess { _actionMessage.value = "Sent ${gift.emoji} ${gift.displayName}!" }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Could not send gift." }
        }
    }

    fun ensureGlobalChatRoomsSeeded(creatorName: String) {
        viewModelScope.launch {
            repository.ensureDefaultChatRooms(creatorName)
        }
    }

    fun createChatRoom(
        creatorProfile: UserProfile?,
        title: String,
        topic: String,
        description: String,
        onCreated: (String) -> Unit,
    ) {
        viewModelScope.launch {
            val fallbackName = currentUserEmail?.substringBefore("@").orEmpty().ifBlank { "NearSpark Member" }
            repository.createChatRoom(
                creatorProfile = creatorProfile,
                fallbackCreatorName = fallbackName,
                title = title,
                topic = topic,
                description = description,
            ).onSuccess { roomId ->
                activeChatRoomId.value = roomId
                _actionMessage.value = "Global room created!"
                onCreated(roomId)
            }.onFailure { error ->
                _actionMessage.value = error.localizedMessage ?: "Could not create chat room."
            }
        }
    }

    fun sendModeratedChatRoomMessage(
        room: ChatRoom,
        senderProfile: UserProfile,
        text: String,
    ) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            _isModeratingRoomMessage.value = true
            val authorName = senderProfile.displayName.ifBlank {
                currentUserEmail?.substringBefore("@").orEmpty().ifBlank { "NearSpark Member" }
            }
            val aiResult = aiRepository.moderateLiveComment("Global Room: ${room.title}", authorName, clean)
            aiResult.onSuccess { moderation ->
                repository.sendChatRoomMessageWithBot(
                    room = room,
                    senderName = authorName,
                    senderCity = senderProfile.city,
                    senderPhoto = senderProfile.photoData,
                    text = clean,
                    moderation = moderation,
                ).onFailure { err ->
                    _actionMessage.value = err.localizedMessage ?: "Failed to send room message."
                }
            }.onFailure { err ->
                _actionMessage.value = "Safety Bot check unavailable: ${err.localizedMessage ?: "try again"}"
            }
            _isModeratingRoomMessage.value = false
        }
    }

    fun closeChatRoom(roomId: String, onClosed: () -> Unit = {}) {
        viewModelScope.launch {
            repository.closeChatRoom(roomId)
                .onSuccess {
                    if (activeChatRoomId.value == roomId) {
                        activeChatRoomId.value = null
                    }
                    _actionMessage.value = "Chat room closed."
                    onClosed()
                }
                .onFailure { error ->
                    _actionMessage.value = error.localizedMessage ?: "Could not close room."
                }
        }
    }

    fun adminReopenChatRoom(roomId: String) {
        viewModelScope.launch {
            repository.reopenChatRoom(roomId)
                .onSuccess {
                    _actionMessage.value = "Chat room reopened."
                }
                .onFailure { error ->
                    _actionMessage.value = error.localizedMessage ?: "Could not reopen room."
                }
        }
    }

    fun adminDeleteChatRoomMessage(roomId: String, messageId: String) {
        viewModelScope.launch {
            repository.deleteChatRoomMessage(roomId, messageId)
                .onSuccess {
                    _actionMessage.value = "Message removed from room."
                }
                .onFailure { error ->
                    _actionMessage.value = error.localizedMessage ?: "Could not delete message."
                }
        }
    }

    fun adminSendChatRoomMessage(
        room: ChatRoom,
        adminName: String,
        adminPhoto: String,
        text: String,
    ) {
        if (text.isBlank()) return
        viewModelScope.launch {
            repository.sendAdminChatRoomMessage(
                room = room,
                adminName = adminName,
                adminPhoto = adminPhoto,
                text = text,
            ).onFailure { error ->
                _actionMessage.value = error.localizedMessage ?: "Could not send Admin message."
            }
        }
    }

    fun setOnlinePresence(onlineNow: Boolean) {
        viewModelScope.launch {
            repository.updateUserPresence(onlineNow)
        }
    }

    suspend fun markOfflineNow() {
        repository.updateUserPresence(false)
    }
}
