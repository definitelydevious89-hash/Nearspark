package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

const val ADMIN_BOOTSTRAP_EMAIL = "definitelydevious89@gmail.com"

val AVAILABLE_INTERESTS = listOf(
    "Coffee",
    "Hiking",
    "Live Music",
    "Photography",
    "Street Food",
    "Art Galleries",
    "Fitness",
    "Cooking",
    "Board Games",
    "Travel",
    "Movies",
    "Dogs",
    "Books",
    "Cycling",
)

enum class AccountStatus(val wireValue: String) {
    PENDING("pending"),
    APPROVED("approved"),
    REJECTED("rejected");

    companion object {
        fun fromWire(raw: String?): AccountStatus =
            entries.firstOrNull { it.wireValue == raw } ?: PENDING
    }
}

enum class LiveStreamStatus(val wireValue: String) {
    LIVE("live"),
    ENDED("ended"),
    FLAGGED("flagged");

    companion object {
        fun fromWire(raw: String?): LiveStreamStatus =
            entries.firstOrNull { it.wireValue == raw } ?: ENDED
    }
}

const val ONLINE_PRESENCE_WINDOW_MS = 180_000L

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val age: Long = 18L,
    val city: String = "",
    val bio: String = "",
    val interests: List<String> = emptyList(),
    val photoData: String = "",
    val aiPhotoVerdict: String = "",
    val status: String = AccountStatus.PENDING.wireValue,
    val rejectionReason: String? = null,
    val latitude: Double = 37.77,
    val longitude: Double = -122.42,
    val onlineNow: Boolean = false,
    val lastActiveAt: Timestamp? = null,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
) {
    val accountStatus: AccountStatus
        get() = AccountStatus.fromWire(status)

    fun isEffectivelyOnline(nowMs: Long = System.currentTimeMillis()): Boolean {
        if (!onlineNow) return false
        val activeMs = lastActiveAt?.toDate()?.time ?: updatedAt?.toDate()?.time ?: return true
        return (nowMs - activeMs) <= ONLINE_PRESENCE_WINDOW_MS
    }
}

@Keep
@IgnoreExtraProperties
data class UserLike(
    @DocumentId val id: String = "",
    val fromUserId: String = "",
    val toUserId: String = "",
    val sharedInterests: List<String> = emptyList(),
    val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class UserMatch(
    @DocumentId val id: String = "",
    val userAId: String = "",
    val userBId: String = "",
    val userAName: String = "",
    val userBName: String = "",
    val userAPhoto: String = "",
    val userBPhoto: String = "",
    val participantIds: List<String> = emptyList(),
    val sharedInterests: List<String> = emptyList(),
    val lastMessage: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
) {
    fun partnerId(myUid: String): String = if (userAId == myUid) userBId else userAId
    fun partnerName(myUid: String): String = if (userAId == myUid) userBName else userAName
    fun partnerPhoto(myUid: String): String = if (userAId == myUid) userBPhoto else userAPhoto
}

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val matchId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val participantIds: List<String> = emptyList(),
    val text: String = "",
    val createdAt: Timestamp? = null,
)

val CHAT_ROOM_TOPICS = listOf(
    "Worldwide Lounge",
    "Coffee & Music",
    "Travel & Culture",
    "Gaming & Tech",
    "Foodies",
    "Late Night Talk",
)

enum class ChatRoomStatus(val wireValue: String) {
    OPEN("open"),
    CLOSED("closed");

    companion object {
        fun fromWire(raw: String?): ChatRoomStatus =
            entries.firstOrNull { it.wireValue == raw } ?: CLOSED
    }
}

@Keep
@IgnoreExtraProperties
data class ChatRoom(
    @DocumentId val id: String = "",
    val title: String = "",
    val topic: String = "Worldwide Lounge",
    val description: String = "",
    val creatorId: String = "",
    val creatorName: String = "",
    val lastMessage: String = "",
    val messageCount: Long = 0L,
    val status: String = ChatRoomStatus.OPEN.wireValue,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
) {
    val roomStatus: ChatRoomStatus
        get() = ChatRoomStatus.fromWire(status)
}

@Keep
@IgnoreExtraProperties
data class ChatRoomMessage(
    @DocumentId val id: String = "",
    val roomId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val senderCity: String = "",
    val senderPhoto: String = "",
    val text: String = "",
    val botMessage: Boolean = false,
    val flagged: Boolean = false,
    val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class LiveStream(
    @DocumentId val id: String = "",
    val hostId: String = "",
    val hostName: String = "",
    val hostPhoto: String = "",
    val title: String = "",
    val city: String = "",
    val latitude: Double = 37.77,
    val longitude: Double = -122.42,
    val interests: List<String> = emptyList(),
    val status: String = LiveStreamStatus.LIVE.wireValue,
    val viewerCount: Long = 1L,
    val botStatus: String = "NearSpark Safety Bot: Monitoring",
    val violationCount: Long = 0L,
    val coHostIds: List<String> = emptyList(),
    val coHostNames: List<String> = emptyList(),
    val pendingGuestIds: List<String> = emptyList(),
    val pendingGuestNames: List<String> = emptyList(),
    val spotlightItem: String = "",
    val stageBackground: String = StageBackground.CLEAN.wireValue,
    val beautyFilter: String = "",
    val activeGesture: String = "",
    val gestureSender: String = "",
    val battleActive: Boolean = false,
    val battleOpponentName: String = "",
    val battleHostScore: Long = 0L,
    val battleOpponentScore: Long = 0L,
    val battleEndsAtMs: Long = 0L,
    val totalGiftSparks: Long = 0L,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
) {
    val streamStatus: LiveStreamStatus
        get() = LiveStreamStatus.fromWire(status)

    val stageBg: StageBackground
        get() = StageBackground.fromWire(stageBackground)
}

enum class StageBackground(val wireValue: String, val label: String) {
    CLEAN("clean", "Clean"),
    NEON_DUSK("neon_dusk", "Neon Dusk"),
    SUNSET_AURA("sunset_aura", "Sunset Aura"),
    COZY_GLOW("cozy_glow", "Cozy Cafe"),
    STARLIGHT("starlight", "Starlight");

    companion object {
        fun fromWire(raw: String?): StageBackground =
            entries.firstOrNull { it.wireValue == raw } ?: CLEAN
    }
}

enum class LiveGesture(val label: String, val emoji: String) {
    WAVE("Wave", "\uD83D\uDC4B"),
    HEART_BURST("Heart Burst", "\uD83D\uDC96"),
    SPARKLE("Sparkle", "\u2728"),
    CROWN("Crown", "\uD83D\uDC51"),
    HYPE("Fire", "\uD83D\uDD25");

    companion object {
        fun fromLabel(raw: String?): LiveGesture? =
            entries.firstOrNull { it.label.equals(raw, ignoreCase = true) || it.name.equals(raw, ignoreCase = true) }
    }
}

enum class VirtualGift(
    val id: String,
    val emoji: String,
    val displayName: String,
    val costCoins: Long,
    val viewerXpGain: Long,
    val streamerXpGain: Long,
) {
    ROSE("rose", "\uD83C\uDF39", "Rose", 10L, 15L, 20L),
    ESPRESSO("espresso", "\u2615", "Espresso", 25L, 35L, 45L),
    STAR("star", "\u2B50", "Spotlight Star", 50L, 65L, 90L),
    HEART("heart", "\uD83D\uDC98", "Neon Heart", 100L, 130L, 180L),
    CROWN("crown", "\uD83D\uDC51", "Diamond Crown", 250L, 320L, 450L);
}

val SPOTLIGHT_PRESETS = listOf(
    "Coffee Tasting Q&A",
    "Live Acoustic Requests",
    "Weekend City Walk",
    "Ask Me Anything",
    "Favorite Local Spots",
)

enum class VideoCallStatus(val wireValue: String) {
    RINGING("ringing"),
    ACTIVE("active"),
    ENDED("ended");

    companion object {
        fun fromWire(raw: String?): VideoCallStatus =
            entries.firstOrNull { it.wireValue == raw } ?: ENDED
    }
}

@Keep
@IgnoreExtraProperties
data class VideoCallSession(
    @DocumentId val id: String = "",
    val matchId: String = "",
    val callerId: String = "",
    val callerName: String = "",
    val calleeId: String = "",
    val participantIds: List<String> = emptyList(),
    val status: String = VideoCallStatus.ENDED.wireValue,
    val callerCameraOn: Boolean = true,
    val calleeCameraOn: Boolean = true,
    val callerMicMuted: Boolean = false,
    val calleeMicMuted: Boolean = false,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
) {
    val callStatus: VideoCallStatus
        get() = VideoCallStatus.fromWire(status)
}

@Keep
@IgnoreExtraProperties
data class UserProgress(
    @DocumentId val id: String = "",
    val userId: String = "",
    val viewerXp: Long = 0L,
    val streamerXp: Long = 0L,
    val sparkCoins: Long = 250L,
    val favoriteHostIds: List<String> = emptyList(),
    val claimedChallengeIds: List<String> = emptyList(),
    val swipesToday: Long = 0L,
    val liveEngagementsToday: Long = 0L,
    val hostedSessionsToday: Long = 0L,
    val chatsAndCallsWeek: Long = 0L,
    val battleAndGiftScoreWeek: Long = 0L,
    val dailyKey: String = "",
    val weeklyKey: String = "",
    val totalGiftsSent: Long = 0L,
    val totalGiftsReceived: Long = 0L,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
)

enum class ChallengePeriod(val label: String) {
    DAILY("Daily"),
    WEEKLY("Weekly"),
}

data class ChallengeItem(
    val id: String,
    val claimKey: String,
    val title: String,
    val description: String,
    val period: ChallengePeriod,
    val current: Long,
    val target: Long,
    val rewardCoins: Long,
    val rewardViewerXp: Long,
    val rewardStreamerXp: Long,
    val claimed: Boolean,
) {
    val completed: Boolean get() = current >= target
}

fun currentDailyKey(timeMs: Long = System.currentTimeMillis()): String {
    val fmt = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
    return fmt.format(java.util.Date(timeMs))
}

fun currentWeeklyKey(timeMs: Long = System.currentTimeMillis()): String {
    val cal = java.util.Calendar.getInstance(java.util.Locale.US).apply { timeInMillis = timeMs }
    val year = cal.get(java.util.Calendar.YEAR)
    val week = cal.get(java.util.Calendar.WEEK_OF_YEAR)
    return "%04d-W%02d".format(year, week)
}

fun effectiveSwipesToday(progress: UserProgress?, todayKey: String = currentDailyKey()): Long =
    if (progress != null && progress.dailyKey == todayKey) progress.swipesToday else 0L

fun effectiveLiveEngagementsToday(progress: UserProgress?, todayKey: String = currentDailyKey()): Long =
    if (progress != null && progress.dailyKey == todayKey) progress.liveEngagementsToday else 0L

fun effectiveHostedSessionsToday(progress: UserProgress?, todayKey: String = currentDailyKey()): Long =
    if (progress != null && progress.dailyKey == todayKey) progress.hostedSessionsToday else 0L

fun effectiveChatsAndCallsWeek(progress: UserProgress?, weekKey: String = currentWeeklyKey()): Long =
    if (progress != null && progress.weeklyKey == weekKey) progress.chatsAndCallsWeek else 0L

fun effectiveBattleAndGiftScoreWeek(progress: UserProgress?, weekKey: String = currentWeeklyKey()): Long =
    if (progress != null && progress.weeklyKey == weekKey) progress.battleAndGiftScoreWeek else 0L

fun evaluateChallenges(progress: UserProgress?): List<ChallengeItem> {
    val dayKey = currentDailyKey()
    val weekKey = currentWeeklyKey()
    val claimed = progress?.claimedChallengeIds?.toSet().orEmpty()

    val swipes = effectiveSwipesToday(progress, dayKey)
    val liveEngage = effectiveLiveEngagementsToday(progress, dayKey)
    val hosted = effectiveHostedSessionsToday(progress, dayKey)
    val chatsCalls = effectiveChatsAndCallsWeek(progress, weekKey)
    val battleGifts = effectiveBattleAndGiftScoreWeek(progress, weekKey)

    return listOf(
        ChallengeItem(
            id = "daily_swipe",
            claimKey = "daily_swipe_$dayKey",
            title = "QuickPick Explorer",
            description = "Swipe or connect with 3 nearby locals in QuickPick or Discover today.",
            period = ChallengePeriod.DAILY,
            current = swipes.coerceAtMost(3L),
            target = 3L,
            rewardCoins = 45L,
            rewardViewerXp = 40L,
            rewardStreamerXp = 0L,
            claimed = "daily_swipe_$dayKey" in claimed,
        ),
        ChallengeItem(
            id = "daily_live_cheer",
            claimKey = "daily_live_cheer_$dayKey",
            title = "Live Cheer & Gift",
            description = "Send 2 live chat messages, gestures, or virtual gifts today.",
            period = ChallengePeriod.DAILY,
            current = liveEngage.coerceAtMost(2L),
            target = 2L,
            rewardCoins = 60L,
            rewardViewerXp = 55L,
            rewardStreamerXp = 0L,
            claimed = "daily_live_cheer_$dayKey" in claimed,
        ),
        ChallengeItem(
            id = "daily_host_stage",
            claimKey = "daily_host_stage_$dayKey",
            title = "Spotlight Creator",
            description = "Go live or join a live stream as a co-streamer today.",
            period = ChallengePeriod.DAILY,
            current = hosted.coerceAtMost(1L),
            target = 1L,
            rewardCoins = 80L,
            rewardViewerXp = 0L,
            rewardStreamerXp = 75L,
            claimed = "daily_host_stage_$dayKey" in claimed,
        ),
        ChallengeItem(
            id = "weekly_video_chat",
            claimKey = "weekly_video_chat_$weekKey",
            title = "Face-to-Face Connector",
            description = "Send 5 messages or start a 1-on-1 video chat with matches this week.",
            period = ChallengePeriod.WEEKLY,
            current = chatsCalls.coerceAtMost(5L),
            target = 5L,
            rewardCoins = 140L,
            rewardViewerXp = 120L,
            rewardStreamerXp = 0L,
            claimed = "weekly_video_chat_$weekKey" in claimed,
        ),
        ChallengeItem(
            id = "weekly_battle_star",
            claimKey = "weekly_battle_star_$weekKey",
            title = "Live Battle Legend",
            description = "Earn or contribute 50 battle/gift Sparks in live streams this week.",
            period = ChallengePeriod.WEEKLY,
            current = battleGifts.coerceAtMost(50L),
            target = 50L,
            rewardCoins = 200L,
            rewardViewerXp = 60L,
            rewardStreamerXp = 160L,
            claimed = "weekly_battle_star_$weekKey" in claimed,
        ),
    )
}

fun levelFromXp(xp: Long): Int = ((xp.coerceAtLeast(0L) / 100L).toInt() + 1).coerceAtLeast(1)

fun xpProgressFraction(xp: Long): Float = ((xp.coerceAtLeast(0L) % 100L) / 100f).coerceIn(0f, 1f)

fun xpRemainderInLevel(xp: Long): Long = xp.coerceAtLeast(0L) % 100L

fun viewerRankTitle(level: Int): String = when {
    level >= 10 -> "Diamond Patron"
    level >= 6 -> "VIP Supporter"
    level >= 3 -> "Super Fan"
    else -> "Local Explorer"
}

fun streamerRankTitle(level: Int): String = when {
    level >= 10 -> "NearSpark Legend"
    level >= 6 -> "Battle Champion"
    level >= 3 -> "Spotlight Star"
    else -> "Rising Creator"
}

@Keep
@IgnoreExtraProperties
data class LiveComment(
    @DocumentId val id: String = "",
    val streamId: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val text: String = "",
    val botMessage: Boolean = false,
    val flagged: Boolean = false,
    val botReason: String? = null,
    val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ModerationAlert(
    @DocumentId val id: String = "",
    val streamId: String? = null,
    val targetUserId: String = "",
    val targetUserName: String = "",
    val reporterId: String = "",
    val source: String = "live_bot",
    val severity: String = "warning",
    val reason: String = "",
    val excerpt: String = "",
    val resolved: Boolean = false,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
)

enum class SupportThreadStatus(val wireValue: String) {
    OPEN("open"),
    RESOLVED("resolved");

    companion object {
        fun fromWire(raw: String?): SupportThreadStatus =
            entries.firstOrNull { it.wireValue == raw } ?: OPEN
    }
}

@Keep
@IgnoreExtraProperties
data class SupportThread(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val userEmail: String = "",
    val subject: String = "",
    val lastMessage: String = "",
    val status: String = SupportThreadStatus.OPEN.wireValue,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
) {
    val threadStatus: SupportThreadStatus
        get() = SupportThreadStatus.fromWire(status)
}

@Keep
@IgnoreExtraProperties
data class SupportMessage(
    @DocumentId val id: String = "",
    val threadId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val fromAdmin: Boolean = false,
    val text: String = "",
    val createdAt: Timestamp? = null,
)

fun sharedInterestsBetween(myInterests: List<String>, otherInterests: List<String>): List<String> {
    val mine = myInterests.map { it.trim().lowercase() }.toSet()
    return otherInterests.filter { it.trim().lowercase() in mine }
}

fun matchCompatibilityPercent(myInterests: List<String>, otherInterests: List<String>): Int {
    if (myInterests.isEmpty() || otherInterests.isEmpty()) return 40
    val shared = sharedInterestsBetween(myInterests, otherInterests).size
    val unionSize = (myInterests + otherInterests).map { it.trim().lowercase() }.toSet().size.coerceAtLeast(1)
    val jaccard = shared.toDouble() / unionSize.toDouble()
    return (45 + (jaccard * 54)).roundToInt().coerceIn(45, 99)
}

fun distanceKmBetween(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Int {
    val earthRadiusKm = 6371.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val a = sin(dLat / 2) * sin(dLat / 2) +
        cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
        sin(dLon / 2) * sin(dLon / 2)
    val c = 2 * atan2(sqrt(a), sqrt(1 - a))
    return (earthRadiusKm * c).roundToInt().coerceAtLeast(1)
}
