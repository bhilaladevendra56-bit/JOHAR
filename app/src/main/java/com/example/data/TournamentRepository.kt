package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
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
import java.util.UUID

class TournamentRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("कृपया पहले Google से साइन इन करें।")
    }

    private fun handleStreamError(error: Throwable, path: String, op: OperationType, uid: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(
                        UserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    handleStreamError(error, path, OperationType.GET, userId)
                    throw error
                }
        )
    }

    fun observeTransactions(userId: String): Flow<List<WalletTransaction>> = flow {
        val path = "users/$userId/transactions"
        emitAll(
            db.collection("users").document(userId).collection("transactions")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        WalletTransaction::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    handleStreamError(error, path, OperationType.LIST, userId)
                    throw error
                }
        )
    }

    fun observeRegistrations(userId: String): Flow<List<MatchRegistration>> = flow {
        val path = "users/$userId/registrations"
        emitAll(
            db.collection("users").document(userId).collection("registrations")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        MatchRegistration::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    handleStreamError(error, path, OperationType.LIST, userId)
                    throw error
                }
        )
    }

    fun observeTournaments(userId: String): Flow<List<Tournament>> = flow {
        val path = "tournaments"
        emitAll(
            db.collection("tournaments")
                .whereEqualTo("visibility", "PUBLIC")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Tournament::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareBy<Tournament> {
                            when (it.tournamentStatus) {
                                TournamentStatus.LIVE -> 0
                                TournamentStatus.OPEN -> 1
                                TournamentStatus.COMPLETED -> 2
                            }
                        }.thenBy { if (it.matchStartTimeMs > 0L) it.matchStartTimeMs else Long.MAX_VALUE }
                            .thenByDescending { it.createdAt ?: Timestamp(0, 0) }
                    )
                }
                .catch { error ->
                    handleStreamError(error, path, OperationType.LIST, userId)
                    throw error
                }
        )
    }

    fun observeRoster(tournamentId: String, userId: String): Flow<List<RosterSlot>> = flow {
        val path = "tournaments/$tournamentId/roster"
        emitAll(
            db.collection("tournaments").document(tournamentId).collection("roster")
                .whereEqualTo("visibility", "PUBLIC")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        RosterSlot::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.slotNumber }
                }
                .catch { error ->
                    handleStreamError(error, path, OperationType.LIST, userId)
                    throw error
                }
        )
    }

    fun observeMyKillProofs(userId: String): Flow<List<KillProof>> = flow {
        val path = "kill_proofs"
        emitAll(
            db.collection("kill_proofs")
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        KillProof::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    handleStreamError(error, path, OperationType.LIST, userId)
                    throw error
                }
        )
    }

    fun observeHostKillProofs(hostId: String): Flow<List<KillProof>> = flow {
        val path = "kill_proofs"
        emitAll(
            db.collection("kill_proofs")
                .whereEqualTo("hostId", hostId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        KillProof::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareBy<KillProof> {
                            when (it.proofStatus) {
                                ProofStatus.PENDING -> 0
                                ProofStatus.REJECTED -> 1
                                ProofStatus.APPROVED -> 2
                            }
                        }.thenByDescending { it.updatedAt ?: Timestamp(0, 0) }
                    )
                }
                .catch { error ->
                    handleStreamError(error, path, OperationType.LIST, hostId)
                    throw error
                }
        )
    }

    fun observeLeaderboard(userId: String): Flow<List<LeaderboardEntry>> = flow {
        val path = "leaderboard"
        emitAll(
            db.collection("leaderboard")
                .whereEqualTo("visibility", "PUBLIC")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        LeaderboardEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareByDescending<LeaderboardEntry> { it.earnings }
                            .thenByDescending { it.kills }
                            .thenByDescending { it.booyahCount }
                    )
                }
                .catch { error ->
                    handleStreamError(error, path, OperationType.LIST, userId)
                    throw error
                }
        )
    }

    suspend fun ensureUserAndSeedData(
        displayName: String,
        email: String
    ): Result<Unit> {
        var activePath = "users"
        return try {
            val uid = requireUserId()
            val cleanName = displayName.trim().ifBlank { "Warrior" }.take(60)
            val defaultIgn = cleanName.replace(Regex("[^a-zA-Z0-9_]"), "_").take(14).ifBlank { "FF_Player" }

            val userRef = db.collection("users").document(uid)
            activePath = userRef.path
            val userSnap = userRef.get().await()

            if (!userSnap.exists()) {
                val txRef = userRef.collection("transactions").document("tx_welcome_bonus")
                val lbRef = db.collection("leaderboard").document(uid)
                val profilePayload = buildMap<String, Any> {
                    put("userId", uid)
                    put("displayName", cleanName)
                    if (email.isNotBlank()) put("email", email.take(120))
                    put("freeFireIgn", defaultIgn)
                    put("freeFireUid", "")
                    put("walletBalance", 100L)
                    put("totalKills", 0L)
                    put("totalEarnings", 0L)
                    put("matchesPlayed", 0L)
                    put("booyahCount", 0L)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                val bonusTxPayload = mapOf<String, Any>(
                    "userId" to uid,
                    "title" to "वेलकम बोनस (10 मुफ़्त एंट्री)",
                    "type" to TransactionType.BONUS.name,
                    "amount" to 100L,
                    "createdAt" to FieldValue.serverTimestamp()
                )
                val lbPayload = mapOf<String, Any>(
                    "userId" to uid,
                    "visibility" to "PUBLIC",
                    "displayName" to cleanName,
                    "freeFireIgn" to defaultIgn,
                    "kills" to 0L,
                    "booyahCount" to 0L,
                    "earnings" to 0L,
                    "matchesPlayed" to 0L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                db.runBatch { batch ->
                    batch.set(userRef, profilePayload)
                    batch.set(txRef, bonusTxPayload)
                    batch.set(lbRef, lbPayload)
                }.await()
            } else {
                val lbRef = db.collection("leaderboard").document(uid)
                activePath = lbRef.path
                if (!lbRef.get().await().exists()) {
                    val existingIgn = userSnap.getString("freeFireIgn").orEmpty().ifBlank { defaultIgn }
                    val kills = userSnap.getLong("totalKills") ?: 0L
                    val booyah = userSnap.getLong("booyahCount") ?: 0L
                    val earnings = userSnap.getLong("totalEarnings") ?: 0L
                    val played = userSnap.getLong("matchesPlayed") ?: 0L
                    lbRef.set(
                        mapOf<String, Any>(
                            "userId" to uid,
                            "visibility" to "PUBLIC",
                            "displayName" to (userSnap.getString("displayName") ?: cleanName).take(60),
                            "freeFireIgn" to existingIgn.take(40),
                            "kills" to kills,
                            "booyahCount" to booyah,
                            "earnings" to earnings,
                            "matchesPlayed" to played,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            activePath = "tournaments"
            val existingTournaments = db.collection("tournaments")
                .whereEqualTo("visibility", "PUBLIC")
                .limit(1)
                .get()
                .await()

            if (existingTournaments.isEmpty) {
                seedStarterTournaments(uid)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, activePath)
            Result.failure(e)
        }
    }

    private suspend fun seedStarterTournaments(creatorId: String) {
        val nowMs = System.currentTimeMillis()
        val minuteMs = 60L * 1000L
        val starters = listOf(
            StarterTournament(
                id = "ff_solo_bermuda_live",
                title = "Bermuda Solo क्लैश #101",
                mode = MatchMode.SOLO,
                mapName = "Bermuda",
                entryFee = 10L,
                perKillReward = 5L,
                booyahPrize = 50L,
                prizePool = 290L,
                maxSlots = 48L,
                filledSlots = 31L,
                status = TournamentStatus.LIVE,
                matchTimeLabel = "अभी लाइव • कस्टम रूम",
                matchStartTimeMs = nowMs + 2L * minuteMs,
                roomReleased = true,
                roomAutoRelease = true,
                roomId = "78451236",
                roomPassword = "4421"
            ),
            StarterTournament(
                id = "ff_duo_purgatory_eve",
                title = "Purgatory Duo रश #204",
                mode = MatchMode.DUO,
                mapName = "Purgatory",
                entryFee = 10L,
                perKillReward = 5L,
                booyahPrize = 60L,
                prizePool = 300L,
                maxSlots = 24L,
                filledSlots = 15L,
                status = TournamentStatus.OPEN,
                matchTimeLabel = "12 मिनट बाद • रूम खुला",
                matchStartTimeMs = nowMs + 12L * minuteMs,
                roomReleased = false,
                roomAutoRelease = true,
                roomId = "62903418",
                roomPassword = "8890"
            ),
            StarterTournament(
                id = "ff_squad_kalahari_prime",
                title = "Kalahari Squad चैंपियनशिप",
                mode = MatchMode.SQUAD,
                mapName = "Kalahari",
                entryFee = 10L,
                perKillReward = 5L,
                booyahPrize = 80L,
                prizePool = 320L,
                maxSlots = 12L,
                filledSlots = 8L,
                status = TournamentStatus.OPEN,
                matchTimeLabel = "40 मिनट बाद • T-15m ऑटो",
                matchStartTimeMs = nowMs + 40L * minuteMs,
                roomReleased = false,
                roomAutoRelease = true,
                roomId = "55019284",
                roomPassword = "3107"
            ),
            StarterTournament(
                id = "ff_solo_kalahari_night",
                title = "Kalahari Solo स्निपर कप",
                mode = MatchMode.SOLO,
                mapName = "Kalahari",
                entryFee = 10L,
                perKillReward = 5L,
                booyahPrize = 50L,
                prizePool = 290L,
                maxSlots = 48L,
                filledSlots = 19L,
                status = TournamentStatus.OPEN,
                matchTimeLabel = "75 मिनट बाद • T-15m ऑटो",
                matchStartTimeMs = nowMs + 75L * minuteMs,
                roomReleased = false,
                roomAutoRelease = true,
                roomId = "91204755",
                roomPassword = "7742"
            ),
            StarterTournament(
                id = "ff_duo_bermuda_showdown",
                title = "Bermuda Duo शोडाउन #308",
                mode = MatchMode.DUO,
                mapName = "Bermuda",
                entryFee = 10L,
                perKillReward = 5L,
                booyahPrize = 60L,
                prizePool = 300L,
                maxSlots = 24L,
                filledSlots = 9L,
                status = TournamentStatus.OPEN,
                matchTimeLabel = "2 घंटे बाद • T-15m ऑटो",
                matchStartTimeMs = nowMs + 120L * minuteMs,
                roomReleased = false,
                roomAutoRelease = true,
                roomId = "34881209",
                roomPassword = "6510"
            ),
            StarterTournament(
                id = "ff_squad_purgatory_war",
                title = "Purgatory Squad वॉर ज़ोन",
                mode = MatchMode.SQUAD,
                mapName = "Purgatory",
                entryFee = 10L,
                perKillReward = 5L,
                booyahPrize = 80L,
                prizePool = 320L,
                maxSlots = 12L,
                filledSlots = 5L,
                status = TournamentStatus.OPEN,
                matchTimeLabel = "3 घंटे बाद • मैनुअल रिलीज़",
                matchStartTimeMs = nowMs + 180L * minuteMs,
                roomReleased = false,
                roomAutoRelease = false,
                roomId = "40992311",
                roomPassword = "2026"
            )
        )

        db.runBatch { batch ->
            starters.forEach { item ->
                val docRef = db.collection("tournaments").document(item.id)
                batch.set(
                    docRef,
                    mapOf<String, Any>(
                        "creatorId" to creatorId,
                        "visibility" to "PUBLIC",
                        "title" to item.title,
                        "mode" to item.mode.name,
                        "mapName" to item.mapName,
                        "entryFee" to item.entryFee,
                        "perKillReward" to item.perKillReward,
                        "booyahPrize" to item.booyahPrize,
                        "prizePool" to item.prizePool,
                        "maxSlots" to item.maxSlots,
                        "filledSlots" to item.filledSlots,
                        "status" to item.status.name,
                        "matchTimeLabel" to item.matchTimeLabel,
                        "matchStartTimeMs" to item.matchStartTimeMs,
                        "roomReleased" to item.roomReleased,
                        "roomAutoRelease" to item.roomAutoRelease,
                        "roomId" to item.roomId,
                        "roomPassword" to item.roomPassword,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
        }.await()
    }

    suspend fun createTournament(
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
        roomPassword: String
    ): Result<String> {
        var docPath = "tournaments"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim()
            require(cleanTitle.length in 3..80) { "टूर्नामेंट नाम 3 से 80 अक्षरों का होना चाहिए।" }
            require(entryFee in 0L..10000L) { "Entry Fee ₹0 से ₹10,000 के बीच रखें।" }
            require(perKillReward in 0L..5000L) { "प्रति Kill इनाम ₹0 से ₹5,000 के बीच रखें।" }
            require(maxSlots in 2L..100L) { "स्लॉट 2 से 100 के बीच होने चाहिए।" }

            val docId = "match_${UUID.randomUUID().toString().replace("-", "").take(12)}"
            val docRef = db.collection("tournaments").document(docId)
            docPath = docRef.path

            val estimatedPool = (48L * perKillReward) + booyahPrize
            val payload = mapOf<String, Any>(
                "creatorId" to uid,
                "visibility" to "PUBLIC",
                "title" to cleanTitle,
                "mode" to mode.name,
                "mapName" to mapName.trim().ifBlank { "Bermuda" }.take(40),
                "entryFee" to entryFee,
                "perKillReward" to perKillReward,
                "booyahPrize" to booyahPrize.coerceIn(0L, 100000L),
                "prizePool" to estimatedPool.coerceIn(0L, 500000L),
                "maxSlots" to maxSlots,
                "filledSlots" to 0L,
                "status" to TournamentStatus.OPEN.name,
                "matchTimeLabel" to matchTimeLabel.trim().ifBlank { "आज • शाम 8:00 बजे" }.take(60),
                "matchStartTimeMs" to matchStartTimeMs.coerceIn(0L, 4102444800000L),
                "roomReleased" to false,
                "roomAutoRelease" to roomAutoRelease,
                "roomId" to roomId.trim().take(40),
                "roomPassword" to roomPassword.trim().take(40),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateTournamentRoom(
        tournamentId: String,
        roomId: String,
        roomPassword: String,
        status: TournamentStatus,
        roomReleased: Boolean? = null,
        roomAutoRelease: Boolean? = null,
        matchStartTimeMs: Long? = null,
        matchTimeLabel: String? = null
    ): Result<Unit> {
        val docPath = "tournaments/$tournamentId"
        return try {
            requireUserId()
            require(tournamentId.isNotBlank()) { "अमान्य टूर्नामेंट ID" }
            val updates = buildMap<String, Any> {
                put("roomId", roomId.trim().take(40))
                put("roomPassword", roomPassword.trim().take(40))
                put("status", status.name)
                if (roomReleased != null) put("roomReleased", roomReleased)
                if (roomAutoRelease != null) put("roomAutoRelease", roomAutoRelease)
                if (matchStartTimeMs != null) put("matchStartTimeMs", matchStartTimeMs.coerceIn(0L, 4102444800000L))
                if (matchTimeLabel != null && matchTimeLabel.trim().length in 2..60) {
                    put("matchTimeLabel", matchTimeLabel.trim())
                }
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db.collection("tournaments").document(tournamentId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun joinTournament(
        tournament: Tournament,
        currentProfile: UserProfile,
        playerIgn: String,
        playerUid: String,
        teammates: List<String>
    ): Result<Long> {
        val tournamentPath = "tournaments/${tournament.id}"
        return try {
            val uid = requireUserId()
            val cleanIgn = playerIgn.trim()
            val cleanPlayerUid = playerUid.trim()
            require(cleanIgn.length in 2..40) { "कृपया सही Free Fire नाम (IGN) लिखें।" }
            require(cleanPlayerUid.length in 5..20) { "कृपया 5-20 अंकों का Free Fire UID लिखें।" }
            require(tournament.tournamentStatus != TournamentStatus.COMPLETED) { "यह मैच पहले ही समाप्त हो चुका है।" }
            require(!tournament.isFull) { "सभी स्लॉट भर चुके हैं।" }
            require(currentProfile.walletBalance >= tournament.entryFee) {
                "वॉलेट में पर्याप्त बैलेंस नहीं है (आवश्यक: ₹${tournament.entryFee})।"
            }

            val cleanTeammates = teammates.map { it.trim().take(30) }.filter { it.isNotBlank() }.take(3)
            val regRef = db.collection("users").document(uid)
                .collection("registrations").document(tournament.id)
            if (regRef.get().await().exists()) {
                return Result.failure(IllegalStateException("आप पहले से इस मैच में जुड़े हुए हैं।"))
            }

            val nextSlot = (tournament.filledSlots + 1L).coerceIn(1L, tournament.maxSlots)
            val txId = "tx_entry_${tournament.id.take(40)}"
            val txRef = db.collection("users").document(uid).collection("transactions").document(txId)
            val userRef = db.collection("users").document(uid)
            val lbRef = db.collection("leaderboard").document(uid)
            val tournamentRef = db.collection("tournaments").document(tournament.id)
            val rosterRef = tournamentRef.collection("roster").document(uid)

            val regPayload = mapOf<String, Any>(
                "userId" to uid,
                "tournamentId" to tournament.id,
                "tournamentTitle" to tournament.title.take(80),
                "mode" to tournament.mode,
                "mapName" to tournament.mapName.take(40),
                "entryFee" to tournament.entryFee,
                "perKillReward" to tournament.perKillReward,
                "playerIgn" to cleanIgn,
                "playerUid" to cleanPlayerUid,
                "teammates" to cleanTeammates,
                "slotNumber" to nextSlot,
                "killsLogged" to 0L,
                "killRewardEarned" to 0L,
                "booyahWon" to false,
                "matchStatus" to RegistrationStatus.JOINED.name,
                "matchTimeLabel" to tournament.matchTimeLabel.take(60),
                "roomId" to tournament.roomId.take(40),
                "roomPassword" to tournament.roomPassword.take(40),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val rosterPayload = mapOf<String, Any>(
                "userId" to uid,
                "tournamentId" to tournament.id,
                "visibility" to "PUBLIC",
                "mode" to tournament.mode,
                "slotNumber" to nextSlot,
                "playerIgn" to cleanIgn,
                "playerUid" to cleanPlayerUid,
                "teammates" to cleanTeammates,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val txPayload = mapOf<String, Any>(
                "userId" to uid,
                "title" to "${tournament.title.take(48)} • Entry",
                "type" to TransactionType.ENTRY_FEE.name,
                "amount" to -tournament.entryFee,
                "tournamentId" to tournament.id,
                "createdAt" to FieldValue.serverTimestamp()
            )

            db.runBatch { batch ->
                batch.update(
                    tournamentRef,
                    mapOf<String, Any>(
                        "filledSlots" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.set(regRef, regPayload)
                batch.set(rosterRef, rosterPayload)
                batch.set(txRef, txPayload)
                batch.update(
                    userRef,
                    mapOf<String, Any>(
                        "freeFireIgn" to cleanIgn,
                        "freeFireUid" to cleanPlayerUid,
                        "walletBalance" to FieldValue.increment(-tournament.entryFee),
                        "matchesPlayed" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(
                    lbRef,
                    mapOf<String, Any>(
                        "freeFireIgn" to cleanIgn,
                        "matchesPlayed" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()

            Result.success(nextSlot)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, tournamentPath)
            Result.failure(e)
        }
    }

    suspend fun submitKillProof(
        registration: MatchRegistration,
        tournament: Tournament,
        claimedKills: Long,
        booyahClaimed: Boolean,
        screenshotBase64: String,
        playerNote: String,
        existingProofId: String? = null
    ): Result<String> {
        val docId = existingProofId ?: "proof_${registration.tournamentId}_${auth.currentUser?.uid ?: "anon"}".take(120)
        val docPath = "kill_proofs/$docId"
        return try {
            val uid = requireUserId()
            require(claimedKills in 0L..48L) { "Kill संख्या 0 से 48 के बीच होनी चाहिए।" }
            require(screenshotBase64.length in 10..150_000) {
                "कृपया वैध स्क्रीनशॉट चुनें (अधिकतम संपीड़ित आकार पार)।"
            }
            require(tournament.creatorId.isNotBlank()) { "टूर्नामेंट होस्ट जानकारी उपलब्ध नहीं है।" }

            val cleanNote = playerNote.trim().take(180)
            val proofRef = db.collection("kill_proofs").document(docId)
            val snap = proofRef.get().await()

            if (snap.exists()) {
                val currentStatus = snap.getString("status").orEmpty()
                if (currentStatus == ProofStatus.APPROVED.name) {
                    return Result.failure(IllegalStateException("यह स्क्रीनशॉट पहले ही स्वीकृत हो चुका है।"))
                }
                proofRef.update(
                    mapOf<String, Any>(
                        "claimedKills" to claimedKills,
                        "booyahClaimed" to booyahClaimed,
                        "screenshotBase64" to screenshotBase64,
                        "playerNote" to cleanNote,
                        "status" to ProofStatus.PENDING.name,
                        "reviewerNote" to "",
                        "verifiedKills" to 0L,
                        "verifiedReward" to 0L,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val payload = mapOf<String, Any>(
                    "userId" to uid,
                    "hostId" to tournament.creatorId,
                    "tournamentId" to registration.tournamentId,
                    "tournamentTitle" to registration.tournamentTitle.take(80),
                    "mode" to registration.mode,
                    "slotNumber" to registration.slotNumber.coerceIn(1L, 100L),
                    "playerIgn" to registration.playerIgn.take(40),
                    "playerUid" to registration.playerUid.take(20),
                    "claimedKills" to claimedKills,
                    "booyahClaimed" to booyahClaimed,
                    "perKillReward" to registration.perKillReward.coerceIn(0L, 5000L),
                    "booyahPrize" to tournament.booyahPrize.coerceIn(0L, 100000L),
                    "screenshotBase64" to screenshotBase64,
                    "playerNote" to cleanNote,
                    "status" to ProofStatus.PENDING.name,
                    "reviewerNote" to "",
                    "verifiedKills" to 0L,
                    "verifiedReward" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                proofRef.set(payload).await()
            }
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun reviewKillProof(
        proof: KillProof,
        approve: Boolean,
        verifiedKills: Long,
        reviewerNote: String
    ): Result<Unit> {
        val docPath = "kill_proofs/${proof.id}"
        return try {
            val uid = requireUserId()
            require(proof.id.isNotBlank()) { "अमान्य प्रूफ ID" }
            require(proof.hostId == uid) { "केवल टूर्नामेंट होस्ट ही इस स्क्रीनशॉट की जाँच कर सकता है।" }
            require(proof.userId != uid) { "सुरक्षा नियम: आप अपना खुद का Kill प्रूफ स्वीकृत नहीं कर सकते।" }
            require(proof.proofStatus == ProofStatus.PENDING) { "केवल लंबित प्रूफ की जाँच की जा सकती है।" }
            val safeKills = verifiedKills.coerceIn(0L, 48L)
            val totalReward = if (approve) {
                (safeKills * proof.perKillReward) + if (proof.booyahClaimed) proof.booyahPrize else 0L
            } else {
                0L
            }

            db.collection("kill_proofs").document(proof.id).update(
                mapOf<String, Any>(
                    "status" to if (approve) ProofStatus.APPROVED.name else ProofStatus.REJECTED.name,
                    "reviewerNote" to reviewerNote.trim().take(180),
                    "verifiedKills" to if (approve) safeKills else 0L,
                    "verifiedReward" to totalReward.coerceIn(0L, 200000L),
                    "updatedAt" to FieldValue.serverTimestamp()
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

    suspend fun logMatchResult(
        registration: MatchRegistration,
        booyahPrizeAmount: Long,
        kills: Long,
        booyahWon: Boolean
    ): Result<Long> {
        val regPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/registrations/${registration.tournamentId}"
        return try {
            val uid = requireUserId()
            require(registration.registrationStatus != RegistrationStatus.COMPLETED) {
                "इस मैच का परिणाम पहले ही दर्ज किया जा चुका है।"
            }
            require(kills in 0L..48L) { "Kill संख्या 0 से 48 के बीच होनी चाहिए।" }

            val killReward = kills * registration.perKillReward
            val booyahBonus = if (booyahWon) booyahPrizeAmount.coerceAtLeast(0L) else 0L
            val totalReward = killReward + booyahBonus

            val regRef = db.collection("users").document(uid)
                .collection("registrations").document(registration.tournamentId)
            val userRef = db.collection("users").document(uid)
            val lbRef = db.collection("leaderboard").document(uid)

            db.runBatch { batch ->
                batch.update(
                    regRef,
                    mapOf<String, Any>(
                        "killsLogged" to kills,
                        "killRewardEarned" to killReward,
                        "booyahWon" to booyahWon,
                        "matchStatus" to RegistrationStatus.COMPLETED.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                if (killReward > 0L) {
                    val killTxRef = db.collection("users").document(uid)
                        .collection("transactions")
                        .document("tx_kill_${registration.tournamentId.take(40)}")
                    batch.set(
                        killTxRef,
                        mapOf<String, Any>(
                            "userId" to uid,
                            "title" to "$kills Kill × ₹${registration.perKillReward} • ${registration.tournamentTitle.take(36)}",
                            "type" to TransactionType.KILL_REWARD.name,
                            "amount" to killReward,
                            "tournamentId" to registration.tournamentId,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                if (booyahBonus > 0L) {
                    val booyahTxRef = db.collection("users").document(uid)
                        .collection("transactions")
                        .document("tx_booyah_${registration.tournamentId.take(40)}")
                    batch.set(
                        booyahTxRef,
                        mapOf<String, Any>(
                            "userId" to uid,
                            "title" to "Booyah विजेता इनाम • ${registration.tournamentTitle.take(36)}",
                            "type" to TransactionType.BOOYAH_PRIZE.name,
                            "amount" to booyahBonus,
                            "tournamentId" to registration.tournamentId,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                batch.update(
                    userRef,
                    mapOf<String, Any>(
                        "walletBalance" to FieldValue.increment(totalReward),
                        "totalKills" to FieldValue.increment(kills),
                        "totalEarnings" to FieldValue.increment(totalReward),
                        "booyahCount" to FieldValue.increment(if (booyahWon) 1L else 0L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                batch.update(
                    lbRef,
                    mapOf<String, Any>(
                        "kills" to FieldValue.increment(kills),
                        "earnings" to FieldValue.increment(totalReward),
                        "booyahCount" to FieldValue.increment(if (booyahWon) 1L else 0L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()

            Result.success(totalReward)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, regPath)
            Result.failure(e)
        }
    }

    suspend fun updatePlayerProfile(
        displayName: String,
        freeFireIgn: String,
        freeFireUid: String
    ): Result<Unit> {
        val docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val cleanName = displayName.trim()
            val cleanIgn = freeFireIgn.trim()
            val cleanUid = freeFireUid.trim()
            require(cleanName.length in 1..60) { "नाम 1 से 60 अक्षरों का होना चाहिए।" }
            require(cleanIgn.length <= 40) { "IGN अधिकतम 40 अक्षरों का हो सकता है।" }
            require(cleanUid.length <= 20) { "Free Fire UID अधिकतम 20 अंकों का हो सकता है।" }

            val userRef = db.collection("users").document(uid)
            val lbRef = db.collection("leaderboard").document(uid)
            db.runBatch { batch ->
                batch.update(
                    userRef,
                    mapOf<String, Any>(
                        "displayName" to cleanName,
                        "freeFireIgn" to cleanIgn,
                        "freeFireUid" to cleanUid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(
                    lbRef,
                    mapOf<String, Any>(
                        "displayName" to cleanName,
                        "freeFireIgn" to cleanIgn,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    private data class StarterTournament(
        val id: String,
        val title: String,
        val mode: MatchMode,
        val mapName: String,
        val entryFee: Long,
        val perKillReward: Long,
        val booyahPrize: Long,
        val prizePool: Long,
        val maxSlots: Long,
        val filledSlots: Long,
        val status: TournamentStatus,
        val matchTimeLabel: String,
        val matchStartTimeMs: Long,
        val roomReleased: Boolean,
        val roomAutoRelease: Boolean,
        val roomId: String,
        val roomPassword: String
    )
}
