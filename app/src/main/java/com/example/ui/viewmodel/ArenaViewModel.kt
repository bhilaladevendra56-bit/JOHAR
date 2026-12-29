package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.KillProof
import com.example.data.LeaderboardEntry
import com.example.data.MatchMode
import com.example.data.MatchRegistration
import com.example.data.RosterSlot
import com.example.data.Tournament
import com.example.data.TournamentRepository
import com.example.data.TournamentStatus
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.WalletTransaction
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ArenaViewModel(
    private val repository: TournamentRepository,
    val currentUserId: String,
    private val userDisplayName: String,
    private val userEmail: String
) : ViewModel() {

    private val _selectedMode = MutableStateFlow<MatchMode?>(null)
    val selectedMode: StateFlow<MatchMode?> = _selectedMode.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _events = MutableSharedFlow<UiEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<UiEvent> = _events.asSharedFlow()

    val profileState: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId)
            .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = unwrapFirestoreError(error)
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, "Profile observation failed", root)
                emit(UiState.Error(root.message ?: "प्रोफ़ाइल लोड नहीं हो सकी।"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )

    val tournamentsState: StateFlow<UiState<List<Tournament>>> =
        repository.observeTournaments(currentUserId)
            .map<List<Tournament>, UiState<List<Tournament>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = unwrapFirestoreError(error)
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, "Tournaments observation failed", root)
                emit(UiState.Error(root.message ?: "टूर्नामेंट सूची लोड नहीं हो सकी।"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )

    val registrationsState: StateFlow<UiState<List<MatchRegistration>>> =
        repository.observeRegistrations(currentUserId)
            .map<List<MatchRegistration>, UiState<List<MatchRegistration>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = unwrapFirestoreError(error)
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, "Registrations observation failed", root)
                emit(UiState.Error(root.message ?: "आपके मैच लोड नहीं हो सके।"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )

    val transactionsState: StateFlow<UiState<List<WalletTransaction>>> =
        repository.observeTransactions(currentUserId)
            .map<List<WalletTransaction>, UiState<List<WalletTransaction>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = unwrapFirestoreError(error)
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, "Transactions observation failed", root)
                emit(UiState.Error(root.message ?: "वॉलेट इतिहास लोड नहीं हो सका।"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )

    val myProofsState: StateFlow<UiState<List<KillProof>>> =
        repository.observeMyKillProofs(currentUserId)
            .map<List<KillProof>, UiState<List<KillProof>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = unwrapFirestoreError(error)
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, "My kill proofs observation failed", root)
                emit(UiState.Error(root.message ?: "स्क्रीनशॉट प्रूफ लोड नहीं हो सके।"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )

    val hostProofsState: StateFlow<UiState<List<KillProof>>> =
        repository.observeHostKillProofs(currentUserId)
            .map<List<KillProof>, UiState<List<KillProof>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = unwrapFirestoreError(error)
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, "Host kill proofs observation failed", root)
                emit(UiState.Error(root.message ?: "वेरिफिकेशन कतार लोड नहीं हो सकी।"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )

    val leaderboardState: StateFlow<UiState<List<LeaderboardEntry>>> =
        repository.observeLeaderboard(currentUserId)
            .map<List<LeaderboardEntry>, UiState<List<LeaderboardEntry>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = unwrapFirestoreError(error)
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, "Leaderboard observation failed", root)
                emit(UiState.Error(root.message ?: "लीडरबोर्ड लोड नहीं हो सका।"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )

    init {
        viewModelScope.launch {
            val result = repository.ensureUserAndSeedData(
                displayName = userDisplayName,
                email = userEmail
            )
            result.onFailure { error ->
                _events.tryEmit(
                    UiEvent.Snackbar(
                        error.message ?: "डेटा तैयार करने में समस्या आई। कृपया पुनः प्रयास करें।"
                    )
                )
            }
        }
    }

    fun observeTournamentRoster(tournamentId: String): Flow<UiState<List<RosterSlot>>> =
        repository.observeRoster(tournamentId, currentUserId)
            .map<List<RosterSlot>, UiState<List<RosterSlot>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = unwrapFirestoreError(error)
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, "Roster observation failed", root)
                emit(UiState.Error(root.message ?: "लॉबी सूची लोड नहीं हो सकी।"))
            }

    fun selectMode(mode: MatchMode?) {
        _selectedMode.value = mode
    }

    fun emitMessage(message: String) {
        _events.tryEmit(UiEvent.Snackbar(message))
    }

    fun joinTournament(
        tournament: Tournament,
        playerIgn: String,
        playerUid: String,
        teammates: List<String>,
        onSuccess: () -> Unit
    ) {
        val currentProfile = (profileState.value as? UiState.Success)?.data
        if (currentProfile == null) {
            emitMessage("प्रोफ़ाइल लोड हो रही है, कृपया एक क्षण प्रतीक्षा करें।")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.joinTournament(
                tournament = tournament,
                currentProfile = currentProfile,
                playerIgn = playerIgn,
                playerUid = playerUid,
                teammates = teammates
            )
            _isBusy.value = false
            result.onSuccess { slot ->
                emitMessage("सफलतापूर्वक जुड़े! आपका स्लॉट #$slot है। Room ID 15 मिनट पहले खुलेगा।")
                onSuccess()
            }.onFailure { err ->
                emitMessage(err.message ?: "जॉइन करने में समस्या आई।")
            }
        }
    }

    fun createTournament(
        title: String,
        mode: MatchMode,
        mapName: String,
        entryFee: Long,
        perKillReward: Long,
        booyahPrize: Long,
        maxSlots: Long,
        matchTimeLabel: String,
        matchStartTimeMs: Long,
        roomAutoRelease: Boolean,
        roomId: String,
        roomPassword: String,
        onCreated: (String) -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.createTournament(
                title = title,
                mode = mode,
                mapName = mapName,
                entryFee = entryFee,
                perKillReward = perKillReward,
                booyahPrize = booyahPrize,
                maxSlots = maxSlots,
                matchTimeLabel = matchTimeLabel,
                matchStartTimeMs = matchStartTimeMs,
                roomAutoRelease = roomAutoRelease,
                roomId = roomId,
                roomPassword = roomPassword
            )
            _isBusy.value = false
            result.onSuccess { id ->
                emitMessage("नया ${mode.labelEn} टूर्नामेंट बन गया!")
                onCreated(id)
            }.onFailure { err ->
                emitMessage(err.message ?: "टूर्नामेंट बनाने में समस्या आई।")
            }
        }
    }

    fun updateTournamentRoom(
        tournamentId: String,
        roomId: String,
        roomPassword: String,
        status: TournamentStatus,
        roomReleased: Boolean? = null,
        roomAutoRelease: Boolean? = null,
        matchStartTimeMs: Long? = null,
        matchTimeLabel: String? = null,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.updateTournamentRoom(
                tournamentId = tournamentId,
                roomId = roomId,
                roomPassword = roomPassword,
                status = status,
                roomReleased = roomReleased,
                roomAutoRelease = roomAutoRelease,
                matchStartTimeMs = matchStartTimeMs,
                matchTimeLabel = matchTimeLabel
            )
            _isBusy.value = false
            result.onSuccess {
                emitMessage("रूम सेटिंग्स अपडेट हो गईं!")
                onDone()
            }.onFailure { err ->
                emitMessage(err.message ?: "अपडेट विफल रहा।")
            }
        }
    }

    fun submitKillProof(
        registration: MatchRegistration,
        tournament: Tournament,
        claimedKills: Long,
        booyahClaimed: Boolean,
        screenshotBase64: String,
        playerNote: String,
        existingProofId: String? = null,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.submitKillProof(
                registration = registration,
                tournament = tournament,
                claimedKills = claimedKills,
                booyahClaimed = booyahClaimed,
                screenshotBase64 = screenshotBase64,
                playerNote = playerNote,
                existingProofId = existingProofId
            )
            _isBusy.value = false
            result.onSuccess {
                emitMessage("Kill स्क्रीनशॉट जाँच के लिए भेज दिया गया!")
                onDone()
            }.onFailure { err ->
                emitMessage(err.message ?: "स्क्रीनशॉट भेजने में समस्या आई।")
            }
        }
    }

    fun reviewKillProof(
        proof: KillProof,
        approve: Boolean,
        verifiedKills: Long,
        reviewerNote: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.reviewKillProof(
                proof = proof,
                approve = approve,
                verifiedKills = verifiedKills,
                reviewerNote = reviewerNote
            )
            _isBusy.value = false
            result.onSuccess {
                emitMessage(
                    if (approve) "स्क्रीनशॉट स्वीकृत! खिलाड़ी अब इनाम वॉलेट में जोड़ सकता है।"
                    else "स्क्रीनशॉट अस्वीकृत किया गया।"
                )
                onDone()
            }.onFailure { err ->
                emitMessage(err.message ?: "समीक्षा सेव नहीं हो सकी।")
            }
        }
    }

    fun logMatchResult(
        registration: MatchRegistration,
        booyahPrizeAmount: Long,
        kills: Long,
        booyahWon: Boolean,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.logMatchResult(
                registration = registration,
                booyahPrizeAmount = booyahPrizeAmount,
                kills = kills,
                booyahWon = booyahWon
            )
            _isBusy.value = false
            result.onSuccess { earned ->
                emitMessage("परिणाम दर्ज! आपके वॉलेट में ₹$earned जुड़े।")
                onDone()
            }.onFailure { err ->
                emitMessage(err.message ?: "परिणाम दर्ज नहीं हो सका।")
            }
        }
    }

    fun updateProfile(
        displayName: String,
        freeFireIgn: String,
        freeFireUid: String,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.updatePlayerProfile(displayName, freeFireIgn, freeFireUid)
            _isBusy.value = false
            result.onSuccess {
                emitMessage("खिलाड़ी प्रोफ़ाइल सहेजी गई!")
                onDone()
            }.onFailure { err ->
                emitMessage(err.message ?: "प्रोफ़ाइल अपडेट नहीं हो सकी।")
            }
        }
    }

    private fun unwrapFirestoreError(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()

    sealed interface UiEvent {
        data class Snackbar(val message: String) : UiEvent
    }

    private companion object {
        const val TAG = "ArenaViewModel"
        const val STOP_TIMEOUT_MS = 5000L
    }
}
