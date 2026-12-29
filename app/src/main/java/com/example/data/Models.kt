package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val ROOM_AUTO_RELEASE_WINDOW_MS = 15L * 60L * 1000L

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class MatchMode(val labelHi: String, val labelEn: String, val defaultMaxSlots: Long, val teammateCount: Int) {
    SOLO("सोलो", "SOLO", 48L, 0),
    DUO("डुओ", "DUO", 24L, 1),
    SQUAD("स्क्वाड", "SQUAD", 12L, 3);

    companion object {
        fun fromRaw(raw: String): MatchMode =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: SOLO
    }
}

enum class TournamentStatus(val labelHi: String) {
    OPEN("रजिस्ट्रेशन खुला"),
    LIVE("लाइव"),
    COMPLETED("समाप्त");

    companion object {
        fun fromRaw(raw: String): TournamentStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: OPEN
    }
}

enum class TransactionType(val labelHi: String) {
    ENTRY_FEE("एंट्री शुल्क"),
    KILL_REWARD("Kill इनाम"),
    BONUS("वेलकम बोनस"),
    BOOYAH_PRIZE("Booyah इनाम");

    companion object {
        fun fromRaw(raw: String): TransactionType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: BONUS
    }
}

enum class RegistrationStatus(val labelHi: String) {
    JOINED("जुड़े हुए"),
    COMPLETED("पूर्ण");

    companion object {
        fun fromRaw(raw: String): RegistrationStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: JOINED
    }
}

enum class ProofStatus(val labelHi: String) {
    PENDING("जाँच लंबित"),
    APPROVED("स्वीकृत"),
    REJECTED("अस्वीकृत");

    companion object {
        fun fromRaw(raw: String): ProofStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PENDING
    }
}

fun formatCountdown(msRemaining: Long): String {
    if (msRemaining <= 0L) return "00:00"
    val totalSeconds = msRemaining / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
        String.format("%02d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format("%02d:%02d", minutes, seconds)
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val freeFireIgn: String = "",
    val freeFireUid: String = "",
    val walletBalance: Long = 0L,
    val totalKills: Long = 0L,
    val totalEarnings: Long = 0L,
    val matchesPlayed: Long = 0L,
    val booyahCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WalletTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val type: String = "BONUS",
    val amount: Long = 0L,
    val tournamentId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val transactionType: TransactionType get() = TransactionType.fromRaw(type)
}

@Keep
@IgnoreExtraProperties
data class MatchRegistration(
    @DocumentId val id: String = "",
    val userId: String = "",
    val tournamentId: String = "",
    val tournamentTitle: String = "",
    val mode: String = "SOLO",
    val mapName: String = "Bermuda",
    val entryFee: Long = 10L,
    val perKillReward: Long = 5L,
    val playerIgn: String = "",
    val playerUid: String = "",
    val teammates: List<String> = emptyList(),
    val slotNumber: Long = 1L,
    val killsLogged: Long = 0L,
    val killRewardEarned: Long = 0L,
    val booyahWon: Boolean = false,
    val matchStatus: String = "JOINED",
    val matchTimeLabel: String = "",
    val roomId: String = "",
    val roomPassword: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val matchMode: MatchMode get() = MatchMode.fromRaw(mode)
    val registrationStatus: RegistrationStatus get() = RegistrationStatus.fromRaw(matchStatus)
}

@Keep
@IgnoreExtraProperties
data class Tournament(
    @DocumentId val id: String = "",
    val creatorId: String = "",
    val visibility: String = "PUBLIC",
    val title: String = "",
    val mode: String = "SOLO",
    val mapName: String = "Bermuda",
    val entryFee: Long = 10L,
    val perKillReward: Long = 5L,
    val booyahPrize: Long = 50L,
    val prizePool: Long = 290L,
    val maxSlots: Long = 48L,
    val filledSlots: Long = 0L,
    val status: String = "OPEN",
    val matchTimeLabel: String = "",
    val matchStartTimeMs: Long = 0L,
    val roomReleased: Boolean = false,
    val roomAutoRelease: Boolean = true,
    val roomId: String = "",
    val roomPassword: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val matchMode: MatchMode get() = MatchMode.fromRaw(mode)
    val tournamentStatus: TournamentStatus get() = TournamentStatus.fromRaw(status)
    val isFull: Boolean get() = filledSlots >= maxSlots
    val remainingSlots: Long get() = (maxSlots - filledSlots).coerceAtLeast(0L)

    fun isRoomUnlocked(nowMs: Long): Boolean {
        if (roomReleased || tournamentStatus == TournamentStatus.LIVE) return true
        if (roomAutoRelease && matchStartTimeMs > 0L) {
            return (matchStartTimeMs - nowMs) <= ROOM_AUTO_RELEASE_WINDOW_MS
        }
        return false
    }

    fun msUntilAutoRelease(nowMs: Long): Long {
        if (matchStartTimeMs <= 0L) return 0L
        return ((matchStartTimeMs - ROOM_AUTO_RELEASE_WINDOW_MS) - nowMs).coerceAtLeast(0L)
    }

    fun msUntilMatchStart(nowMs: Long): Long {
        if (matchStartTimeMs <= 0L) return 0L
        return (matchStartTimeMs - nowMs).coerceAtLeast(0L)
    }

    fun releaseReasonLabel(nowMs: Long): String = when {
        roomReleased -> "होस्ट द्वारा जारी"
        tournamentStatus == TournamentStatus.LIVE -> "मैच लाइव • खुला"
        roomAutoRelease && matchStartTimeMs > 0L && (matchStartTimeMs - nowMs) <= ROOM_AUTO_RELEASE_WINDOW_MS ->
            "T-15m ऑटो रिलीज़"
        roomAutoRelease && matchStartTimeMs > 0L ->
            "ऑटो रिलीज़ में ${formatCountdown(msUntilAutoRelease(nowMs))}"
        else -> "मैनुअल रिलीज़ प्रतीक्षित"
    }
}

@Keep
@IgnoreExtraProperties
data class RosterSlot(
    @DocumentId val id: String = "",
    val userId: String = "",
    val tournamentId: String = "",
    val visibility: String = "PUBLIC",
    val mode: String = "SOLO",
    val slotNumber: Long = 1L,
    val playerIgn: String = "",
    val playerUid: String = "",
    val teammates: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val matchMode: MatchMode get() = MatchMode.fromRaw(mode)
}

@Keep
@IgnoreExtraProperties
data class KillProof(
    @DocumentId val id: String = "",
    val userId: String = "",
    val hostId: String = "",
    val tournamentId: String = "",
    val tournamentTitle: String = "",
    val mode: String = "SOLO",
    val slotNumber: Long = 1L,
    val playerIgn: String = "",
    val playerUid: String = "",
    val claimedKills: Long = 0L,
    val booyahClaimed: Boolean = false,
    val perKillReward: Long = 5L,
    val booyahPrize: Long = 50L,
    val screenshotBase64: String = "",
    val playerNote: String = "",
    val status: String = "PENDING",
    val reviewerNote: String = "",
    val verifiedKills: Long = 0L,
    val verifiedReward: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val matchMode: MatchMode get() = MatchMode.fromRaw(mode)
    val proofStatus: ProofStatus get() = ProofStatus.fromRaw(status)
    val expectedReward: Long
        get() = (claimedKills * perKillReward) + if (booyahClaimed) booyahPrize else 0L
}

@Keep
@IgnoreExtraProperties
data class LeaderboardEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val visibility: String = "PUBLIC",
    val displayName: String = "",
    val freeFireIgn: String = "",
    val kills: Long = 0L,
    val booyahCount: Long = 0L,
    val earnings: Long = 0L,
    val matchesPlayed: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
