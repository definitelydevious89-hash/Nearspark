package com.example.data.repository

import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.data.ai.LiveModerationResult
import com.example.data.model.AccountStatus
import com.example.data.model.ChallengeItem
import com.example.data.model.ChatMessage
import com.example.data.model.ChatRoom
import com.example.data.model.ChatRoomMessage
import com.example.data.model.ChatRoomStatus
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
import com.example.data.model.currentDailyKey
import com.example.data.model.currentWeeklyKey
import com.example.data.model.sharedInterestsBetween
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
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

data class LikeOutcome(
    val matched: Boolean,
    val matchId: String? = null,
)

class NearSparkRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in before accessing Firestore.")

    private fun handleStreamError(error: Throwable, uid: String, path: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
        }
    }

    fun observeMyProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    handleStreamError(error, uid, path)
                    throw error
                }
        )
    }

    fun observeApprovedLocals(): Flow<List<UserProfile>> = flow {
        val uid = requireUserId()
        val path = "users"
        emitAll(
            db.collection("users")
                .whereEqualTo("status", AccountStatus.APPROVED.wireValue)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleStreamError(error, uid, path)
                    throw error
                }
        )
    }

    fun observeMyOutgoingLikes(userId: String): Flow<List<UserLike>> = flow {
        val uid = requireUserId()
        val path = "likes"
        emitAll(
            db.collection("likes")
                .whereEqualTo("fromUserId", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(UserLike::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleStreamError(error, uid, path)
                    throw error
                }
        )
    }

    fun observeMyMatches(userId: String): Flow<List<UserMatch>> = flow {
        val uid = requireUserId()
        val path = "matches"
        emitAll(
            db.collection("matches")
                .whereArrayContains("participantIds", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(UserMatch::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    handleStreamError(error, uid, path)
                    throw error
                }
        )
    }

    fun observeMatchMessages(matchId: String, userId: String): Flow<List<ChatMessage>> = flow {
        val uid = requireUserId()
        val path = "matches/$matchId/messages"
        emitAll(
            db.collection("matches").document(matchId).collection("messages")
                .whereArrayContains("participantIds", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .catch { error ->
                    handleStreamError(error, uid, path)
                    throw error
                }
        )
    }

    fun observeLiveStreams(): Flow<List<LiveStream>> = flow {
        val uid = requireUserId()
        val path = "liveStreams"
        emitAll(
            db.collection("liveStreams")
                .whereEqualTo("status", LiveStreamStatus.LIVE.wireValue)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(LiveStream::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    handleStreamError(error, uid, path)
                    throw error
                }
        )
    }

    fun observeStreamComments(streamId: String): Flow<List<LiveComment>> = flow {
        val uid = requireUserId()
        val path = "liveStreams/$streamId/comments"
        emitAll(
            db.collection("liveStreams").document(streamId).collection("comments")
                .whereEqualTo("streamId", streamId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(LiveComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .catch { error ->
                    handleStreamError(error, uid, path)
                    throw error
                }
        )
    }

    fun observeMyVideoCalls(userId: String): Flow<List<VideoCallSession>> = flow {
        val uid = requireUserId()
        val path = "videoCalls"
        emitAll(
            db.collection("videoCalls")
                .whereArrayContains("participantIds", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(VideoCallSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    handleStreamError(error, uid, path)
                    throw error
                }
        )
    }

    fun observeMyProgress(userId: String): Flow<UserProgress?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "userProgress/$userId"
        emitAll(
            db.collection("userProgress").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(UserProgress::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    handleStreamError(error, uid, path)
                    throw error
                }
        )
    }

    fun observeAllProfilesForAdmin(): Flow<List<UserProfile>> = flow {
        val uid = requireUserId()
        val path = "users"
        emitAll(
            db.collection("users")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    handleStreamError(error, uid, path)
                    throw error
                }
        )
    }

    fun observeAllAlertsForAdmin(): Flow<List<ModerationAlert>> = flow {
        val uid = requireUserId()
        val path = "moderationAlerts"
        emitAll(
            db.collection("moderationAlerts")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ModerationAlert::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    handleStreamError(error, uid, path)
                    throw error
                }
        )
    }

    fun observeAllLiveStreamsForAdmin(): Flow<List<LiveStream>> = flow {
        val uid = requireUserId()
        val path = "liveStreams"
        emitAll(
            db.collection("liveStreams")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(LiveStream::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    handleStreamError(error, uid, path)
                    throw error
                }
        )
    }

    fun observeAllMatchesForAdmin(): Flow<List<UserMatch>> = flow {
        val uid = requireUserId()
        val path = "matches"
        emitAll(
            db.collection("matches")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(UserMatch::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    handleStreamError(error, uid, path)
                    throw error
                }
        )
    }

    fun observeAllMatchMessagesForAdmin(matchId: String): Flow<List<ChatMessage>> = flow {
        val uid = requireUserId()
        val path = "matches/$matchId/messages"
        emitAll(
            db.collection("matches").document(matchId).collection("messages")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .catch { error ->
                    handleStreamError(error, uid, path)
                    throw error
                }
        )
    }

    suspend fun saveUserRegistration(
        existingProfile: UserProfile?,
        displayName: String,
        age: Long,
        city: String,
        bio: String,
        interests: List<String>,
        photoData: String,
        aiPhotoVerdict: String,
        latitude: Double,
        longitude: Double,
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val docPath = "users/$uid"
        return try {
            val cleanName = displayName.trim().take(40)
            val cleanCity = city.trim().take(60)
            val cleanBio = bio.trim().take(300)
            val cleanInterests = interests.distinct().take(8)
            require(cleanName.length >= 2) { "Display name must be at least 2 characters." }
            require(age in 18L..120L) { "You must be 18 or older to register." }
            require(cleanCity.length >= 2) { "City/neighborhood must be at least 2 characters." }
            require(cleanInterests.isNotEmpty()) { "Select at least 1 interest." }
            require(photoData.length in 10..200000) { "A valid profile photo is required." }

            val docRef = db.collection("users").document(uid)
            if (existingProfile == null) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to cleanName,
                    "age" to age,
                    "city" to cleanCity,
                    "bio" to cleanBio,
                    "interests" to cleanInterests,
                    "photoData" to photoData,
                    "aiPhotoVerdict" to aiPhotoVerdict.take(240),
                    "status" to AccountStatus.PENDING.wireValue,
                    "latitude" to latitude,
                    "longitude" to longitude,
                    "onlineNow" to true,
                    "lastActiveAt" to FieldValue.serverTimestamp(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(payload).await()
            } else {
                val nextStatus = if (existingProfile.accountStatus == AccountStatus.REJECTED) {
                    AccountStatus.PENDING.wireValue
                } else {
                    existingProfile.status
                }
                val updates = mapOf(
                    "displayName" to cleanName,
                    "age" to age,
                    "city" to cleanCity,
                    "bio" to cleanBio,
                    "interests" to cleanInterests,
                    "photoData" to photoData,
                    "aiPhotoVerdict" to aiPhotoVerdict.take(240),
                    "status" to nextStatus,
                    "latitude" to latitude,
                    "longitude" to longitude,
                    "onlineNow" to true,
                    "lastActiveAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateUserPresence(onlineNow: Boolean) {
        val uid = auth.currentUser?.uid ?: return
        try {
            db.collection("users").document(uid).update(
                mapOf(
                    "onlineNow" to onlineNow,
                    "lastActiveAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Presence heartbeat is best-effort (user may not have created profile doc yet)
        }
    }

    suspend fun adminUpdateAccountStatus(
        targetUserId: String,
        newStatus: AccountStatus,
        rejectionReason: String? = null,
    ): Result<Unit> {
        val docPath = "users/$targetUserId"
        return try {
            requireUserId()
            require(targetUserId.isNotBlank()) { "Target user ID required" }
            val updates = mutableMapOf<String, Any>(
                "status" to newStatus.wireValue,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (!rejectionReason.isNullOrBlank()) {
                updates["rejectionReason"] = rejectionReason.trim().take(240)
            } else if (newStatus == AccountStatus.APPROVED) {
                updates["rejectionReason"] = "Approved by Admin"
            }
            db.collection("users").document(targetUserId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun likeUser(fromProfile: UserProfile, toProfile: UserProfile): Result<LikeOutcome> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val targetUid = toProfile.id.ifBlank { toProfile.userId }.trim()
        if (targetUid.isBlank() || targetUid == uid) {
            return Result.failure(IllegalArgumentException("Invalid local profile selected."))
        }
        val likeId = "${uid}_${targetUid}"
        var currentPath = "likes/$likeId"
        var currentOp = OperationType.CREATE
        return try {
            val resolvedFrom = if (fromProfile.userId.isBlank()) fromProfile.copy(userId = uid) else fromProfile
            val resolvedTo = if (toProfile.userId.isBlank()) toProfile.copy(userId = targetUid) else toProfile
            check(uid == resolvedFrom.userId || uid == resolvedFrom.id) { "Signed-in user mismatch" }

            val shared = sharedInterestsBetween(resolvedFrom.interests, resolvedTo.interests).take(8)
            val likeRef = db.collection("likes").document(likeId)
            val existingLike = likeRef.get().await()
            if (!existingLike.exists()) {
                val likePayload = mapOf(
                    "fromUserId" to uid,
                    "toUserId" to targetUid,
                    "sharedInterests" to shared,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
                likeRef.set(likePayload).await()
            }

            val (a, b) = if (uid < targetUid) resolvedFrom to resolvedTo else resolvedTo to resolvedFrom
            val aId = if (a === resolvedFrom) uid else targetUid
            val bId = if (b === resolvedFrom) uid else targetUid
            val matchId = "${aId}_${bId}"
            currentPath = "matches/$matchId"
            currentOp = OperationType.GET
            val matchRef = db.collection("matches").document(matchId)
            val existingMatch = matchRef.get().await()
            if (!existingMatch.exists()) {
                currentOp = OperationType.CREATE
                val starterMsg = if (shared.isNotEmpty()) {
                    "Connected on ${shared.joinToString(", ")}!"
                } else {
                    "Connected nearby! Say hello or start a video chat."
                }
                val matchPayload = mapOf(
                    "userAId" to aId,
                    "userBId" to bId,
                    "userAName" to a.displayName.trim().take(40).ifBlank { "NearSpark User" },
                    "userBName" to b.displayName.trim().take(40).ifBlank { "NearSpark User" },
                    "userAPhoto" to a.photoData.take(200000),
                    "userBPhoto" to b.photoData.take(200000),
                    "participantIds" to listOf(aId, bId),
                    "sharedInterests" to shared,
                    "lastMessage" to starterMsg.take(500),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                matchRef.set(matchPayload).await()
            }
            Result.success(LikeOutcome(matched = true, matchId = matchId))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, currentOp, currentPath)
            Result.failure(e)
        }
    }

    suspend fun sendChatMessage(
        match: UserMatch,
        senderProfile: UserProfile,
        text: String,
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val msgPath = "matches/${match.id}/messages"
        return try {
            val cleanText = text.trim().take(500)
            require(cleanText.isNotEmpty()) { "Message cannot be empty" }
            val msgRef = db.collection("matches").document(match.id).collection("messages").document()
            val payload = mapOf(
                "matchId" to match.id,
                "senderId" to uid,
                "senderName" to senderProfile.displayName.take(40),
                "participantIds" to match.participantIds,
                "text" to cleanText,
                "createdAt" to FieldValue.serverTimestamp(),
            )
            msgRef.set(payload).await()
            db.collection("matches").document(match.id).update(
                mapOf(
                    "lastMessage" to cleanText,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            incrementUserProgressSafely(
                viewerXpDelta = 10L,
                chatsAndCallsWeekDelta = 1L,
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, msgPath)
            Result.failure(e)
        }
    }

    suspend fun startLiveStream(
        hostProfile: UserProfile,
        title: String,
        beautyFilter: String = "SOFT_GLOW",
        stageBackground: StageBackground = StageBackground.CLEAN,
        spotlightItem: String = "",
    ): Result<String> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val cleanTitle = title.trim().take(80)
        val docRef = db.collection("liveStreams").document()
        return try {
            require(cleanTitle.length >= 3) { "Stream title must be at least 3 characters." }
            val payload = mapOf(
                "hostId" to uid,
                "hostName" to hostProfile.displayName.take(40),
                "hostPhoto" to hostProfile.photoData,
                "title" to cleanTitle,
                "city" to hostProfile.city.take(60),
                "latitude" to hostProfile.latitude,
                "longitude" to hostProfile.longitude,
                "interests" to hostProfile.interests.take(8),
                "status" to LiveStreamStatus.LIVE.wireValue,
                "viewerCount" to 1L,
                "botStatus" to "NearSpark Safety Bot: Active & Monitoring",
                "violationCount" to 0L,
                "coHostIds" to emptyList<String>(),
                "coHostNames" to emptyList<String>(),
                "pendingGuestIds" to emptyList<String>(),
                "pendingGuestNames" to emptyList<String>(),
                "spotlightItem" to spotlightItem.trim().take(120),
                "stageBackground" to stageBackground.wireValue,
                "beautyFilter" to beautyFilter.take(40),
                "activeGesture" to "",
                "gestureSender" to "",
                "battleActive" to false,
                "battleOpponentName" to "",
                "battleHostScore" to 0L,
                "battleOpponentScore" to 0L,
                "battleEndsAtMs" to 0L,
                "totalGiftSparks" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()

            val welcomeCommentRef = docRef.collection("comments").document()
            welcomeCommentRef.set(
                mapOf(
                    "streamId" to docRef.id,
                    "authorId" to uid,
                    "authorName" to "NearSpark Safety Bot",
                    "text" to "Live safety bot is active. Keep chat and video PG-13 — no nudity or harassment.",
                    "botMessage" to true,
                    "flagged" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()

            incrementUserProgressSafely(
                streamerXpDelta = 25L,
                hostedSessionsTodayDelta = 1L,
            )

            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun endLiveStream(streamId: String): Result<Unit> {
        val docPath = "liveStreams/$streamId"
        return try {
            requireUserId()
            db.collection("liveStreams").document(streamId).update(
                mapOf(
                    "status" to LiveStreamStatus.ENDED.wireValue,
                    "botStatus" to "Stream ended",
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun adminClearStreamFlag(streamId: String): Result<Unit> {
        val docPath = "liveStreams/$streamId"
        return try {
            requireUserId()
            db.collection("liveStreams").document(streamId).update(
                mapOf(
                    "status" to LiveStreamStatus.LIVE.wireValue,
                    "botStatus" to "Verified by Admin — Stream Active",
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun postLiveCommentWithBotResult(
        stream: LiveStream,
        authorName: String,
        text: String,
        moderation: LiveModerationResult,
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val commentsCol = db.collection("liveStreams").document(stream.id).collection("comments")
        return try {
            val cleanText = text.trim().take(300)
            require(cleanText.isNotEmpty()) { "Comment cannot be empty" }

            val userCommentPayload = mutableMapOf<String, Any>(
                "streamId" to stream.id,
                "authorId" to uid,
                "authorName" to authorName.take(40),
                "text" to if (moderation.violation) "[Removed by Safety Bot]" else cleanText,
                "botMessage" to false,
                "flagged" to moderation.violation,
                "createdAt" to FieldValue.serverTimestamp(),
            )
            if (moderation.violation) {
                userCommentPayload["botReason"] = moderation.reason.take(200)
            }
            commentsCol.document().set(userCommentPayload).await()

            if (moderation.violation) {
                val botText = moderation.botReply.ifBlank {
                    "Policy alert (${moderation.reason}): Please keep chat PG-13 and respectful."
                }.take(300)
                commentsCol.document().set(
                    mapOf(
                        "streamId" to stream.id,
                        "authorId" to uid,
                        "authorName" to "NearSpark Safety Bot",
                        "text" to botText,
                        "botMessage" to true,
                        "flagged" to true,
                        "botReason" to moderation.reason.take(200),
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                ).await()

                val nextViolations = stream.violationCount + 1L
                val nextStatus = if (moderation.severity == "violation" && nextViolations >= 3L) {
                    LiveStreamStatus.FLAGGED.wireValue
                } else {
                    LiveStreamStatus.LIVE.wireValue
                }
                db.collection("liveStreams").document(stream.id).update(
                    mapOf(
                        "status" to nextStatus,
                        "violationCount" to FieldValue.increment(1L),
                        "botStatus" to "Alert: ${moderation.reason}".take(160),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()

                db.collection("moderationAlerts").document().set(
                    mapOf(
                        "streamId" to stream.id,
                        "targetUserId" to uid,
                        "targetUserName" to authorName.take(40),
                        "reporterId" to uid,
                        "source" to "live_bot",
                        "severity" to if (moderation.severity == "violation") "violation" else "warning",
                        "reason" to moderation.reason.take(240),
                        "excerpt" to cleanText.take(300),
                        "resolved" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                db.collection("liveStreams").document(stream.id).update(
                    mapOf(
                        "botStatus" to "NearSpark Safety Bot: Clean",
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
                incrementUserProgressSafely(
                    viewerXpDelta = 10L,
                    liveEngagementsTodayDelta = 1L,
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, commentsCol.path)
            Result.failure(e)
        }
    }

    suspend fun recordStreamFrameBotCheck(
        stream: LiveStream,
        moderation: LiveModerationResult,
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val streamRef = db.collection("liveStreams").document(stream.id)
        return try {
            if (moderation.violation) {
                streamRef.collection("comments").document().set(
                    mapOf(
                        "streamId" to stream.id,
                        "authorId" to uid,
                        "authorName" to "NearSpark Safety Bot",
                        "text" to moderation.botReply.ifBlank {
                            "Video monitor flagged: ${moderation.reason}. Stream paused for review."
                        }.take(300),
                        "botMessage" to true,
                        "flagged" to true,
                        "botReason" to moderation.reason.take(200),
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                ).await()

                streamRef.update(
                    mapOf(
                        "status" to LiveStreamStatus.FLAGGED.wireValue,
                        "violationCount" to FieldValue.increment(1L),
                        "botStatus" to "Flagged: ${moderation.reason}".take(160),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()

                db.collection("moderationAlerts").document().set(
                    mapOf(
                        "streamId" to stream.id,
                        "targetUserId" to stream.hostId,
                        "targetUserName" to stream.hostName.take(40),
                        "reporterId" to uid,
                        "source" to "live_bot",
                        "severity" to "violation",
                        "reason" to moderation.reason.take(240),
                        "excerpt" to "Live camera frame check during '${stream.title}'",
                        "resolved" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                streamRef.update(
                    mapOf(
                        "botStatus" to "NearSpark Safety Bot: Video & Chat Clean",
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, streamRef.path)
            Result.failure(e)
        }
    }

    suspend fun reportStreamToAdmin(
        stream: LiveStream,
        reason: String,
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val docRef = db.collection("moderationAlerts").document()
        return try {
            docRef.set(
                mapOf(
                    "streamId" to stream.id,
                    "targetUserId" to stream.hostId,
                    "targetUserName" to stream.hostName.take(40),
                    "reporterId" to uid,
                    "source" to "user_report",
                    "severity" to "violation",
                    "reason" to reason.trim().take(240),
                    "excerpt" to "Reported stream: ${stream.title}",
                    "resolved" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun adminResolveAlert(alertId: String): Result<Unit> {
        val docPath = "moderationAlerts/$alertId"
        return try {
            requireUserId()
            db.collection("moderationAlerts").document(alertId).update(
                mapOf(
                    "resolved" to true,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    fun observeMySupportThread(userId: String): Flow<SupportThread?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "supportThreads/$userId"
        emitAll(
            db.collection("supportThreads").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(SupportThread::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    handleStreamError(error, uid, path)
                    throw error
                }
        )
    }

    fun observeSupportMessages(threadId: String): Flow<List<SupportMessage>> = flow {
        val uid = requireUserId()
        val path = "supportThreads/$threadId/messages"
        emitAll(
            db.collection("supportThreads").document(threadId).collection("messages")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(SupportMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .catch { error ->
                    handleStreamError(error, uid, path)
                    throw error
                }
        )
    }

    fun observeAllSupportThreadsForAdmin(): Flow<List<SupportThread>> = flow {
        val uid = requireUserId()
        val path = "supportThreads"
        emitAll(
            db.collection("supportThreads")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(SupportThread::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    handleStreamError(error, uid, path)
                    throw error
                }
        )
    }

    suspend fun sendUserSupportMessage(
        existingThread: SupportThread?,
        userName: String,
        userEmail: String?,
        subject: String,
        text: String,
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val threadRef = db.collection("supportThreads").document(uid)
        val msgPath = "supportThreads/$uid/messages"
        return try {
            val cleanText = text.trim().take(500)
            val cleanSubject = subject.trim().ifBlank { "General Question" }.take(100)
            val cleanName = userName.trim().ifBlank { userEmail?.substringBefore("@").orEmpty().ifBlank { "NearSpark User" } }.take(40)
            val cleanEmail = (userEmail ?: "").trim().take(120)
            require(cleanText.isNotEmpty()) { "Message cannot be empty" }
            require(cleanSubject.length >= 2) { "Topic must be at least 2 characters" }

            if (existingThread == null) {
                threadRef.set(
                    mapOf(
                        "userId" to uid,
                        "userName" to cleanName,
                        "userEmail" to cleanEmail,
                        "subject" to cleanSubject,
                        "lastMessage" to cleanText,
                        "status" to SupportThreadStatus.OPEN.wireValue,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                threadRef.update(
                    mapOf(
                        "userName" to cleanName,
                        "subject" to cleanSubject,
                        "lastMessage" to cleanText,
                        "status" to SupportThreadStatus.OPEN.wireValue,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }

            threadRef.collection("messages").document().set(
                mapOf(
                    "threadId" to uid,
                    "senderId" to uid,
                    "senderName" to cleanName,
                    "fromAdmin" to false,
                    "text" to cleanText,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, msgPath)
            Result.failure(e)
        }
    }

    suspend fun sendAdminSupportReply(
        thread: SupportThread,
        text: String,
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val threadId = thread.userId.ifBlank { thread.id }
        val threadRef = db.collection("supportThreads").document(threadId)
        val msgPath = "supportThreads/$threadId/messages"
        return try {
            val cleanText = text.trim().take(500)
            require(cleanText.isNotEmpty()) { "Reply cannot be empty" }
            threadRef.collection("messages").document().set(
                mapOf(
                    "threadId" to threadId,
                    "senderId" to uid,
                    "senderName" to "NearSpark Admin",
                    "fromAdmin" to true,
                    "text" to cleanText,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            threadRef.update(
                mapOf(
                    "lastMessage" to cleanText,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, msgPath)
            Result.failure(e)
        }
    }

    suspend fun adminSetSupportThreadStatus(
        threadId: String,
        status: SupportThreadStatus,
    ): Result<Unit> {
        val docPath = "supportThreads/$threadId"
        return try {
            requireUserId()
            db.collection("supportThreads").document(threadId).update(
                mapOf(
                    "status" to status.wireValue,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // --- QUICKPICK PROGRESS, FAVORITES, LEVELS & CHALLENGES ---

    private suspend fun getOrCreateMyProgressDoc(uid: String): UserProgress {
        val docRef = db.collection("userProgress").document(uid)
        val snap = docRef.get().await()
        val today = currentDailyKey()
        val week = currentWeeklyKey()
        if (!snap.exists()) {
            val initPayload = mapOf(
                "userId" to uid,
                "viewerXp" to 0L,
                "streamerXp" to 0L,
                "sparkCoins" to 250L,
                "favoriteHostIds" to emptyList<String>(),
                "claimedChallengeIds" to emptyList<String>(),
                "swipesToday" to 0L,
                "liveEngagementsToday" to 0L,
                "hostedSessionsToday" to 0L,
                "chatsAndCallsWeek" to 0L,
                "battleAndGiftScoreWeek" to 0L,
                "dailyKey" to today,
                "weeklyKey" to week,
                "totalGiftsSent" to 0L,
                "totalGiftsReceived" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(initPayload).await()
            return UserProgress(
                id = uid,
                userId = uid,
                sparkCoins = 250L,
                dailyKey = today,
                weeklyKey = week,
            )
        }
        val existing = snap.toObject(UserProgress::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            ?: UserProgress(id = uid, userId = uid, dailyKey = today, weeklyKey = week)
        val rollovers = mutableMapOf<String, Any>()
        if (existing.dailyKey != today) {
            rollovers["dailyKey"] = today
            rollovers["swipesToday"] = 0L
            rollovers["liveEngagementsToday"] = 0L
            rollovers["hostedSessionsToday"] = 0L
        }
        if (existing.weeklyKey != week) {
            rollovers["weeklyKey"] = week
            rollovers["chatsAndCallsWeek"] = 0L
            rollovers["battleAndGiftScoreWeek"] = 0L
        }
        if (rollovers.isNotEmpty()) {
            rollovers["updatedAt"] = FieldValue.serverTimestamp()
            docRef.update(rollovers).await()
            return existing.copy(
                dailyKey = today,
                weeklyKey = week,
                swipesToday = if (existing.dailyKey != today) 0L else existing.swipesToday,
                liveEngagementsToday = if (existing.dailyKey != today) 0L else existing.liveEngagementsToday,
                hostedSessionsToday = if (existing.dailyKey != today) 0L else existing.hostedSessionsToday,
                chatsAndCallsWeek = if (existing.weeklyKey != week) 0L else existing.chatsAndCallsWeek,
                battleAndGiftScoreWeek = if (existing.weeklyKey != week) 0L else existing.battleAndGiftScoreWeek,
            )
        }
        return existing
    }

    suspend fun ensureMyProgress(): Result<UserProgress> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        return try {
            Result.success(getOrCreateMyProgressDoc(uid))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "userProgress/$uid")
            Result.failure(e)
        }
    }

    private suspend fun incrementUserProgressSafely(
        viewerXpDelta: Long = 0L,
        streamerXpDelta: Long = 0L,
        swipesTodayDelta: Long = 0L,
        liveEngagementsTodayDelta: Long = 0L,
        hostedSessionsTodayDelta: Long = 0L,
        chatsAndCallsWeekDelta: Long = 0L,
        battleAndGiftScoreWeekDelta: Long = 0L,
    ) {
        val uid = auth.currentUser?.uid ?: return
        try {
            val current = getOrCreateMyProgressDoc(uid)
            val updates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (viewerXpDelta > 0L) updates["viewerXp"] = current.viewerXp + viewerXpDelta
            if (streamerXpDelta > 0L) updates["streamerXp"] = current.streamerXp + streamerXpDelta
            if (swipesTodayDelta > 0L) updates["swipesToday"] = current.swipesToday + swipesTodayDelta
            if (liveEngagementsTodayDelta > 0L) updates["liveEngagementsToday"] = current.liveEngagementsToday + liveEngagementsTodayDelta
            if (hostedSessionsTodayDelta > 0L) updates["hostedSessionsToday"] = current.hostedSessionsToday + hostedSessionsTodayDelta
            if (chatsAndCallsWeekDelta > 0L) updates["chatsAndCallsWeek"] = current.chatsAndCallsWeek + chatsAndCallsWeekDelta
            if (battleAndGiftScoreWeekDelta > 0L) updates["battleAndGiftScoreWeek"] = current.battleAndGiftScoreWeek + battleAndGiftScoreWeekDelta
            if (updates.size > 1) {
                db.collection("userProgress").document(uid).update(updates).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Non-blocking progress update
        }
    }

    suspend fun recordSwipeProgress(): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        return try {
            incrementUserProgressSafely(
                viewerXpDelta = 5L,
                swipesTodayDelta = 1L,
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "userProgress/$uid")
            Result.failure(e)
        }
    }

    suspend fun toggleFavoriteCreator(hostId: String): Result<Boolean> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "userProgress/$uid"
        return try {
            val current = getOrCreateMyProgressDoc(uid)
            val alreadyFavorite = hostId in current.favoriteHostIds
            val updatedList = if (alreadyFavorite) {
                current.favoriteHostIds.filterNot { it == hostId }
            } else {
                (current.favoriteHostIds + hostId).distinct().take(50)
            }
            db.collection("userProgress").document(uid).update(
                mapOf(
                    "favoriteHostIds" to updatedList,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(!alreadyFavorite)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun claimChallengeReward(challenge: ChallengeItem): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "userProgress/$uid"
        return try {
            val current = getOrCreateMyProgressDoc(uid)
            require(challenge.completed) { "Complete this challenge first to claim your reward." }
            require(challenge.claimKey !in current.claimedChallengeIds) { "Reward already claimed for this period." }
            val updatedClaimed = (current.claimedChallengeIds + challenge.claimKey).takeLast(100)
            db.collection("userProgress").document(uid).update(
                mapOf(
                    "sparkCoins" to current.sparkCoins + challenge.rewardCoins,
                    "viewerXp" to current.viewerXp + challenge.rewardViewerXp,
                    "streamerXp" to current.streamerXp + challenge.rewardStreamerXp,
                    "claimedChallengeIds" to updatedClaimed,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- 1-ON-1 VIDEO CALL SIGNALING ---

    suspend fun startOrJoinVideoCall(match: UserMatch, myProfile: UserProfile): Result<VideoCallSession> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "videoCalls/${match.id}"
        return try {
            val docRef = db.collection("videoCalls").document(match.id)
            val snap = docRef.get().await()
            val partnerId = match.partnerId(uid)
            if (!snap.exists()) {
                val payload = mapOf(
                    "matchId" to match.id,
                    "callerId" to uid,
                    "callerName" to myProfile.displayName.take(40),
                    "calleeId" to partnerId,
                    "participantIds" to match.participantIds,
                    "status" to VideoCallStatus.RINGING.wireValue,
                    "callerCameraOn" to true,
                    "calleeCameraOn" to true,
                    "callerMicMuted" to false,
                    "calleeMicMuted" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(payload).await()
                incrementUserProgressSafely(viewerXpDelta = 20L, chatsAndCallsWeekDelta = 1L)
                Result.success(
                    VideoCallSession(
                        id = match.id,
                        matchId = match.id,
                        callerId = uid,
                        callerName = myProfile.displayName.take(40),
                        calleeId = partnerId,
                        participantIds = match.participantIds,
                        status = VideoCallStatus.RINGING.wireValue,
                    )
                )
            } else {
                val existing = snap.toObject(VideoCallSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                val nextStatus = if (existing?.callStatus == VideoCallStatus.RINGING && existing.callerId != uid) {
                    VideoCallStatus.ACTIVE.wireValue
                } else if (existing?.callStatus == VideoCallStatus.ENDED) {
                    VideoCallStatus.RINGING.wireValue
                } else {
                    existing?.status ?: VideoCallStatus.RINGING.wireValue
                }
                val updates = if (existing?.callStatus == VideoCallStatus.ENDED) {
                    mapOf(
                        "callerId" to uid,
                        "callerName" to myProfile.displayName.take(40),
                        "calleeId" to partnerId,
                        "status" to VideoCallStatus.RINGING.wireValue,
                        "callerCameraOn" to true,
                        "calleeCameraOn" to true,
                        "callerMicMuted" to false,
                        "calleeMicMuted" to false,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                } else {
                    mapOf(
                        "status" to nextStatus,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                }
                docRef.update(updates).await()
                incrementUserProgressSafely(viewerXpDelta = 20L, chatsAndCallsWeekDelta = 1L)
                val updatedSnap = docRef.get().await()
                val resolved = updatedSnap.toObject(VideoCallSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: VideoCallSession(id = match.id, matchId = match.id, callerId = uid, callerName = myProfile.displayName, calleeId = partnerId, participantIds = match.participantIds, status = nextStatus)
                Result.success(resolved)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateVideoCallState(
        matchId: String,
        isCaller: Boolean,
        status: VideoCallStatus? = null,
        cameraOn: Boolean? = null,
        micMuted: Boolean? = null,
    ): Result<Unit> {
        val path = "videoCalls/$matchId"
        return try {
            requireUserId()
            val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
            if (status != null) updates["status"] = status.wireValue
            if (cameraOn != null) {
                updates[if (isCaller) "callerCameraOn" else "calleeCameraOn"] = cameraOn
            }
            if (micMuted != null) {
                updates[if (isCaller) "callerMicMuted" else "calleeMicMuted"] = micMuted
            }
            db.collection("videoCalls").document(matchId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- LIVE CO-HOSTS, BATTLES, SPOTLIGHT, GESTURES, BACKGROUNDS & VIRTUAL GIFTS ---

    suspend fun updateLiveStageEffects(
        streamId: String,
        spotlightItem: String? = null,
        stageBackground: StageBackground? = null,
        beautyFilter: String? = null,
    ): Result<Unit> {
        val path = "liveStreams/$streamId"
        return try {
            requireUserId()
            val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
            if (spotlightItem != null) updates["spotlightItem"] = spotlightItem.trim().take(120)
            if (stageBackground != null) updates["stageBackground"] = stageBackground.wireValue
            if (beautyFilter != null) updates["beautyFilter"] = beautyFilter.take(40)
            db.collection("liveStreams").document(streamId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun triggerLiveGesture(
        stream: LiveStream,
        gesture: LiveGesture,
        senderName: String,
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "liveStreams/${stream.id}"
        return try {
            db.collection("liveStreams").document(stream.id).update(
                mapOf(
                    "activeGesture" to gesture.label.take(40),
                    "gestureSender" to senderName.take(40),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            if (stream.hostId != uid) {
                incrementUserProgressSafely(viewerXpDelta = 5L, liveEngagementsTodayDelta = 1L)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun requestGuestCoHost(stream: LiveStream, guestName: String): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "liveStreams/${stream.id}"
        return try {
            require(stream.hostId != uid) { "You are already the host of this stream." }
            require(uid !in stream.coHostIds) { "You are already live as a co-streamer!" }
            if (uid in stream.pendingGuestIds) return Result.success(Unit)
            val updatedIds = (stream.pendingGuestIds + uid).take(10)
            val updatedNames = (stream.pendingGuestNames + guestName.take(40)).take(10)
            db.collection("liveStreams").document(stream.id).update(
                mapOf(
                    "pendingGuestIds" to updatedIds,
                    "pendingGuestNames" to updatedNames,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun acceptGuestCoHost(stream: LiveStream, guestId: String, guestName: String): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "liveStreams/${stream.id}"
        return try {
            require(stream.coHostIds.size < 4) { "Maximum 4 co-streamers reached." }
            val nextPendingPairs = stream.pendingGuestIds.zip(stream.pendingGuestNames).filter { it.first != guestId }
            val nextCoHosts = (stream.coHostIds + guestId).distinct().take(4)
            val nextCoHostNames = if (guestId in stream.coHostIds) {
                stream.coHostNames
            } else {
                (stream.coHostNames + guestName.take(40)).take(4)
            }
            db.collection("liveStreams").document(stream.id).update(
                mapOf(
                    "coHostIds" to nextCoHosts,
                    "coHostNames" to nextCoHostNames,
                    "pendingGuestIds" to nextPendingPairs.map { it.first },
                    "pendingGuestNames" to nextPendingPairs.map { it.second },
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            db.collection("liveStreams").document(stream.id).collection("comments").document().set(
                mapOf(
                    "streamId" to stream.id,
                    "authorId" to uid,
                    "authorName" to "NearSpark Stage",
                    "text" to "$guestName joined as a co-streamer!",
                    "botMessage" to true,
                    "flagged" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun removeGuestOrPending(stream: LiveStream, guestId: String): Result<Unit> {
        val path = "liveStreams/${stream.id}"
        return try {
            requireUserId()
            val nextCoHostPairs = stream.coHostIds.zip(stream.coHostNames).filter { it.first != guestId }
            val nextPendingPairs = stream.pendingGuestIds.zip(stream.pendingGuestNames).filter { it.first != guestId }
            db.collection("liveStreams").document(stream.id).update(
                mapOf(
                    "coHostIds" to nextCoHostPairs.map { it.first },
                    "coHostNames" to nextCoHostPairs.map { it.second },
                    "pendingGuestIds" to nextPendingPairs.map { it.first },
                    "pendingGuestNames" to nextPendingPairs.map { it.second },
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun startLiveBattle(stream: LiveStream, opponentName: String): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "liveStreams/${stream.id}"
        return try {
            val cleanOpponent = opponentName.trim().ifBlank { "Neighborhood Challengers" }.take(40)
            val endsAt = System.currentTimeMillis() + 180_000L
            db.collection("liveStreams").document(stream.id).update(
                mapOf(
                    "battleActive" to true,
                    "battleOpponentName" to cleanOpponent,
                    "battleHostScore" to 0L,
                    "battleOpponentScore" to 0L,
                    "battleEndsAtMs" to endsAt,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            db.collection("liveStreams").document(stream.id).collection("comments").document().set(
                mapOf(
                    "streamId" to stream.id,
                    "authorId" to uid,
                    "authorName" to "Battle Arena",
                    "text" to "Live Battle started: ${stream.hostName} vs $cleanOpponent (3:00)!",
                    "botMessage" to true,
                    "flagged" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun cheerBattleSide(stream: LiveStream, cheerHost: Boolean, points: Long = 10L): Result<Unit> {
        val path = "liveStreams/${stream.id}"
        return try {
            requireUserId()
            require(stream.battleActive) { "No active battle right now." }
            val field = if (cheerHost) "battleHostScore" else "battleOpponentScore"
            db.collection("liveStreams").document(stream.id).update(
                mapOf(
                    field to FieldValue.increment(points),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            incrementUserProgressSafely(
                viewerXpDelta = 8L,
                liveEngagementsTodayDelta = 1L,
                battleAndGiftScoreWeekDelta = points,
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun endLiveBattle(stream: LiveStream): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "liveStreams/${stream.id}"
        return try {
            val hostWon = stream.battleHostScore >= stream.battleOpponentScore
            db.collection("liveStreams").document(stream.id).update(
                mapOf(
                    "battleActive" to false,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            db.collection("liveStreams").document(stream.id).collection("comments").document().set(
                mapOf(
                    "streamId" to stream.id,
                    "authorId" to uid,
                    "authorName" to "Battle Arena",
                    "text" to if (hostWon) {
                        "Battle ended! ${stream.hostName} wins ${stream.battleHostScore} to ${stream.battleOpponentScore}!"
                    } else {
                        "Battle ended! ${stream.battleOpponentName} leads ${stream.battleOpponentScore} to ${stream.battleHostScore}!"
                    },
                    "botMessage" to true,
                    "flagged" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            if (hostWon && stream.hostId == uid) {
                incrementUserProgressSafely(
                    streamerXpDelta = 45L,
                    battleAndGiftScoreWeekDelta = 25L,
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun sendVirtualGift(
        stream: LiveStream,
        senderName: String,
        gift: VirtualGift,
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val progressPath = "userProgress/$uid"
        return try {
            val myProgress = getOrCreateMyProgressDoc(uid)
            require(myProgress.sparkCoins >= gift.costCoins) {
                "You need ${gift.costCoins} Spark Coins for ${gift.displayName}. Complete challenges to earn more!"
            }

            // 1. Deduct coins and credit sender's Viewer XP + challenge progress
            db.collection("userProgress").document(uid).update(
                mapOf(
                    "sparkCoins" to myProgress.sparkCoins - gift.costCoins,
                    "viewerXp" to myProgress.viewerXp + gift.viewerXpGain,
                    "totalGiftsSent" to myProgress.totalGiftsSent + 1L,
                    "liveEngagementsToday" to myProgress.liveEngagementsToday + 1L,
                    "battleAndGiftScoreWeek" to myProgress.battleAndGiftScoreWeek + gift.costCoins,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()

            // 2. Update liveStream gift sparks (and battleHostScore if battle is active)
            val streamUpdates = mutableMapOf<String, Any>(
                "totalGiftSparks" to FieldValue.increment(gift.costCoins),
                "activeGesture" to gift.displayName.take(40),
                "gestureSender" to senderName.take(40),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (stream.battleActive) {
                streamUpdates["battleHostScore"] = FieldValue.increment(gift.costCoins)
            }
            db.collection("liveStreams").document(stream.id).update(streamUpdates).await()

            // 3. Post gift notification in live chat
            db.collection("liveStreams").document(stream.id).collection("comments").document().set(
                mapOf(
                    "streamId" to stream.id,
                    "authorId" to uid,
                    "authorName" to "Virtual Gift",
                    "text" to "$senderName sent ${gift.emoji} ${gift.displayName} (+${gift.costCoins} Sparks)!",
                    "botMessage" to true,
                    "flagged" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()

            // 4. Atomically credit recipient streamer's progress without reading their private doc
            if (stream.hostId != uid) {
                try {
                    val hostRef = db.collection("userProgress").document(stream.hostId)
                    hostRef.update(
                        mapOf(
                            "sparkCoins" to FieldValue.increment((gift.costCoins / 2L).coerceAtLeast(1L)),
                            "streamerXp" to FieldValue.increment(gift.streamerXpGain),
                            "totalGiftsReceived" to FieldValue.increment(1L),
                            "battleAndGiftScoreWeek" to FieldValue.increment(gift.costCoins),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
                } catch (_: Exception) {
                    // Host may not have initialized userProgress yet; stream totalGiftSparks still tracks it
                }
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, progressPath)
            Result.failure(e)
        }
    }

    // --- WORLDWIDE GLOBAL CHAT ROOMS ---

    fun observeOpenChatRooms(): Flow<List<ChatRoom>> = flow {
        val uid = requireUserId()
        val path = "chatRooms"
        emitAll(
            db.collection("chatRooms")
                .whereEqualTo("status", ChatRoomStatus.OPEN.wireValue)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ChatRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    handleStreamError(error, uid, path)
                    throw error
                }
        )
    }

    fun observeChatRoomMessages(roomId: String): Flow<List<ChatRoomMessage>> = flow {
        val uid = requireUserId()
        val path = "chatRooms/$roomId/messages"
        emitAll(
            db.collection("chatRooms").document(roomId).collection("messages")
                .whereEqualTo("roomId", roomId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ChatRoomMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .catch { error ->
                    handleStreamError(error, uid, path)
                    throw error
                }
        )
    }

    suspend fun ensureDefaultChatRooms(creatorName: String = "NearSpark Community") {
        val uid = auth.currentUser?.uid ?: return
        val existingOpen = try {
            db.collection("chatRooms")
                .whereEqualTo("status", ChatRoomStatus.OPEN.wireValue)
                .limit(1)
                .get()
                .await()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            return
        }
        if (!existingOpen.isEmpty) return

        val starterRooms = listOf(
            Triple(
                "room_global_welcome",
                "Global Welcome Lounge" to "Worldwide Lounge",
                "Meet anyone from around the world — share where you're tuning in from!",
            ),
            Triple(
                "room_music_coffee",
                "World Coffee & Music Club" to "Coffee & Music",
                "Drop what you're sipping or listening to from any city on Earth.",
            ),
            Triple(
                "room_travel_culture",
                "Travelers & Culture Exchange" to "Travel & Culture",
                "Swap favorite travel tips, food spots, and languages across timezones.",
            ),
            Triple(
                "room_night_lounge",
                "Late Night Chill Room" to "Late Night Talk",
                "Always awake somewhere — friendly late-night & early-morning conversations.",
            ),
        )
        val cleanCreator = creatorName.trim().ifBlank { "NearSpark Community" }.take(40)
        starterRooms.forEach { (roomId, titleAndTopic, description) ->
            try {
                val roomRef = db.collection("chatRooms").document(roomId)
                if (!roomRef.get().await().exists()) {
                    roomRef.set(
                        mapOf(
                            "title" to titleAndTopic.first,
                            "topic" to titleAndTopic.second,
                            "description" to description,
                            "creatorId" to uid,
                            "creatorName" to cleanCreator,
                            "lastMessage" to "Room open worldwide — say hello!",
                            "messageCount" to 0L,
                            "status" to ChatRoomStatus.OPEN.wireValue,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Ignore race conditions if another user just created the room
            }
        }
    }

    suspend fun createChatRoom(
        creatorProfile: UserProfile?,
        fallbackCreatorName: String,
        title: String,
        topic: String,
        description: String,
    ): Result<String> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val docRef = db.collection("chatRooms").document()
        return try {
            val cleanTitle = title.trim().take(60)
            val cleanTopic = topic.trim().ifBlank { "Worldwide Lounge" }.take(40)
            val cleanDesc = description.trim().ifBlank { "Open global chat room — everyone welcome!" }.take(200)
            val creatorName = creatorProfile?.displayName?.takeIf { it.isNotBlank() } ?: fallbackCreatorName
            val cleanCreator = creatorName.trim().ifBlank { "NearSpark Member" }.take(40)
            require(cleanTitle.length >= 3) { "Room title must be at least 3 characters." }

            docRef.set(
                mapOf(
                    "title" to cleanTitle,
                    "topic" to cleanTopic,
                    "description" to cleanDesc,
                    "creatorId" to uid,
                    "creatorName" to cleanCreator,
                    "lastMessage" to "Room opened — say hello from anywhere!",
                    "messageCount" to 0L,
                    "status" to ChatRoomStatus.OPEN.wireValue,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()

            docRef.collection("messages").document().set(
                mapOf(
                    "roomId" to docRef.id,
                    "senderId" to uid,
                    "senderName" to "NearSpark Global Bot",
                    "senderCity" to "Worldwide",
                    "senderPhoto" to "drawable:admin",
                    "text" to "Welcome to $cleanTitle! Anyone from anywhere can chat here. Please keep conversation PG-13 and respectful.",
                    "botMessage" to true,
                    "flagged" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()

            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun sendChatRoomMessageWithBot(
        room: ChatRoom,
        senderName: String,
        senderCity: String,
        senderPhoto: String,
        text: String,
        moderation: LiveModerationResult,
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val messagesCol = db.collection("chatRooms").document(room.id).collection("messages")
        return try {
            val cleanText = text.trim().take(500)
            val cleanName = senderName.trim().ifBlank { "NearSpark Member" }.take(40)
            val cleanCity = senderCity.trim().ifBlank { "Worldwide" }.take(60)
            val cleanPhoto = senderPhoto.take(200000)
            require(cleanText.isNotEmpty()) { "Message cannot be empty" }

            messagesCol.document().set(
                mapOf(
                    "roomId" to room.id,
                    "senderId" to uid,
                    "senderName" to cleanName,
                    "senderCity" to cleanCity,
                    "senderPhoto" to cleanPhoto,
                    "text" to if (moderation.violation) "[Removed by PG-13 Safety Bot]" else cleanText,
                    "botMessage" to false,
                    "flagged" to moderation.violation,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()

            if (moderation.violation) {
                val botText = moderation.botReply.ifBlank {
                    "PG-13 Reminder (${moderation.reason}): Please keep global rooms friendly and respectful."
                }.take(500)
                messagesCol.document().set(
                    mapOf(
                        "roomId" to room.id,
                        "senderId" to uid,
                        "senderName" to "NearSpark Safety Bot",
                        "senderCity" to "Worldwide",
                        "senderPhoto" to "drawable:admin",
                        "text" to botText,
                        "botMessage" to true,
                        "flagged" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                ).await()

                db.collection("moderationAlerts").document().set(
                    mapOf(
                        "targetUserId" to uid,
                        "targetUserName" to cleanName,
                        "reporterId" to uid,
                        "source" to "live_bot",
                        "severity" to if (moderation.severity == "violation") "violation" else "warning",
                        "reason" to moderation.reason.take(240),
                        "excerpt" to "[Room: ${room.title}] $cleanText".take(300),
                        "resolved" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                db.collection("chatRooms").document(room.id).update(
                    mapOf(
                        "lastMessage" to "$cleanName ($cleanCity): $cleanText".take(500),
                        "messageCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
                incrementUserProgressSafely(
                    viewerXpDelta = 8L,
                    chatsAndCallsWeekDelta = 1L,
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, messagesCol.path)
            Result.failure(e)
        }
    }

    suspend fun closeChatRoom(roomId: String): Result<Unit> {
        val docPath = "chatRooms/$roomId"
        return try {
            requireUserId()
            db.collection("chatRooms").document(roomId).update(
                mapOf(
                    "status" to ChatRoomStatus.CLOSED.wireValue,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    fun observeAllChatRoomsForAdmin(): Flow<List<ChatRoom>> = flow {
        val uid = requireUserId()
        val path = "chatRooms"
        emitAll(
            db.collection("chatRooms")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ChatRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareBy<ChatRoom> { if (it.roomStatus == ChatRoomStatus.OPEN) 0 else 1 }
                                .thenByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
                        )
                }
                .catch { error ->
                    handleStreamError(error, uid, path)
                    throw error
                }
        )
    }

    suspend fun reopenChatRoom(roomId: String): Result<Unit> {
        val docPath = "chatRooms/$roomId"
        return try {
            requireUserId()
            db.collection("chatRooms").document(roomId).update(
                mapOf(
                    "status" to ChatRoomStatus.OPEN.wireValue,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteChatRoomMessage(roomId: String, messageId: String): Result<Unit> {
        val docPath = "chatRooms/$roomId/messages/$messageId"
        return try {
            requireUserId()
            db.collection("chatRooms")
                .document(roomId)
                .collection("messages")
                .document(messageId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun sendAdminChatRoomMessage(
        room: ChatRoom,
        adminName: String,
        adminPhoto: String,
        text: String,
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val messagesCol = db.collection("chatRooms").document(room.id).collection("messages")
        return try {
            val cleanText = text.trim().take(500)
            val cleanName = adminName.trim().ifBlank { "NearSpark Admin" }.take(40)
            val cleanPhoto = adminPhoto.ifBlank { "drawable:admin" }.take(200000)
            require(cleanText.isNotEmpty()) { "Message cannot be empty" }
            require(room.roomStatus == ChatRoomStatus.OPEN) { "Reopen this room before posting a message." }

            messagesCol.document().set(
                mapOf(
                    "roomId" to room.id,
                    "senderId" to uid,
                    "senderName" to cleanName,
                    "senderCity" to "Admin",
                    "senderPhoto" to cleanPhoto,
                    "text" to cleanText,
                    "botMessage" to false,
                    "flagged" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()

            db.collection("chatRooms").document(room.id).update(
                mapOf(
                    "lastMessage" to "$cleanName (Admin): $cleanText".take(500),
                    "messageCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, messagesCol.path)
            Result.failure(e)
        }
    }
}
