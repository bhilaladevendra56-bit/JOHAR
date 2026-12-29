package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.SportsScore
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.KillProof
import com.example.data.MatchRegistration
import com.example.data.ProofStatus
import com.example.data.RegistrationStatus
import com.example.data.Tournament
import com.example.data.UiState
import com.example.data.formatCountdown
import com.example.ui.components.BooyahTopBar
import com.example.ui.components.EmptyArenaState
import com.example.ui.components.LoadingArenaState
import com.example.ui.components.ModeBadge
import com.example.ui.sheets.SubmitKillProofSheet
import com.example.ui.theme.ArenaObsidian
import com.example.ui.theme.ArenaOutline
import com.example.ui.theme.ArenaSurface
import com.example.ui.theme.ArenaSurfaceHigh
import com.example.ui.theme.CyberGold
import com.example.ui.theme.CyberGoldContainer
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.FlamePrimary
import com.example.ui.theme.TacticalEmerald
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.util.ScreenshotCodec
import kotlinx.coroutines.delay

@Composable
fun MyMatchesScreen(
    registrationsState: UiState<List<MatchRegistration>>,
    myProofsState: UiState<List<KillProof>>,
    tournaments: List<Tournament>,
    walletBalance: Long,
    isBusy: Boolean,
    onOpenTournament: (String) -> Unit,
    onWalletClick: () -> Unit,
    onSubmitProof: (
        registration: MatchRegistration,
        tournament: Tournament,
        claimedKills: Long,
        booyahClaimed: Boolean,
        screenshotBase64: String,
        playerNote: String,
        existingProofId: String?,
        onDone: () -> Unit
    ) -> Unit,
    onLogResult: (MatchRegistration, Long, Long, Boolean, () -> Unit) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val nowMs by produceState(initialValue = System.currentTimeMillis()) {
        while (true) {
            value = System.currentTimeMillis()
            delay(1000L)
        }
    }

    val tournamentMap = remember(tournaments) { tournaments.associateBy { it.id } }
    val proofByTournament = remember(myProofsState) {
        (myProofsState as? UiState.Success)?.data
            ?.associateBy { it.tournamentId }
            .orEmpty()
    }
    var pendingProofReg by remember { mutableStateOf<MatchRegistration?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            BooyahTopBar(
                title = "मेरे मैच",
                walletBalance = walletBalance,
                onWalletClick = onWalletClick
            )
        }

        when (registrationsState) {
            is UiState.Loading -> item {
                LoadingArenaState(message = "आपके मैच लोड हो रहे हैं...")
            }

            is UiState.Error -> item {
                EmptyArenaState(
                    title = "डेटा लोड नहीं हुआ",
                    subtitle = registrationsState.message,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }

            is UiState.Success -> {
                val regs = registrationsState.data
                if (regs.isEmpty()) {
                    item {
                        EmptyArenaState(
                            icon = Icons.Rounded.SportsScore,
                            title = "अभी तक कोई मैच जॉइन नहीं किया",
                            subtitle = "'टूर्नामेंट' टैब से Solo, Duo या Squad मैच में ₹10 एंट्री से स्लॉट बुक करें।",
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                } else {
                    items(regs, key = { it.tournamentId }) { reg ->
                        val liveTournament = tournamentMap[reg.tournamentId]
                        val proof = proofByTournament[reg.tournamentId]
                        RegistrationCard(
                            reg = reg,
                            tournament = liveTournament,
                            proof = proof,
                            nowMs = nowMs,
                            isBusy = isBusy,
                            onCardClick = { onOpenTournament(reg.tournamentId) },
                            onSubmitProofClick = {
                                if (liveTournament != null) {
                                    pendingProofReg = reg
                                } else {
                                    onShowMessage("टूर्नामेंट जानकारी लोड हो रही है, कृपया प्रतीक्षा करें।")
                                }
                            },
                            onClaimApprovedReward = { approvedProof ->
                                val booyahBonus = if (approvedProof.booyahClaimed) approvedProof.booyahPrize else 0L
                                onLogResult(
                                    reg,
                                    booyahBonus,
                                    approvedProof.verifiedKills,
                                    approvedProof.booyahClaimed
                                ) {}
                            },
                            onShowMessage = onShowMessage,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }
            }
        }
    }

    val target = pendingProofReg
    if (target != null) {
        val liveTournament = tournamentMap[target.tournamentId]
        val existingProof = proofByTournament[target.tournamentId]
        if (liveTournament != null) {
            SubmitKillProofSheet(
                registration = target,
                booyahPrize = liveTournament.booyahPrize,
                existingProof = existingProof,
                isBusy = isBusy,
                onDismiss = { pendingProofReg = null },
                onSubmit = { kills, booyah, base64, note ->
                    onSubmitProof(
                        target,
                        liveTournament,
                        kills,
                        booyah,
                        base64,
                        note,
                        existingProof?.id
                    ) {
                        pendingProofReg = null
                    }
                }
            )
        }
    }
}

@Composable
private fun RegistrationCard(
    reg: MatchRegistration,
    tournament: Tournament?,
    proof: KillProof?,
    nowMs: Long,
    isBusy: Boolean,
    onCardClick: () -> Unit,
    onSubmitProofClick: () -> Unit,
    onClaimApprovedReward: (KillProof) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val clipboard = LocalClipboardManager.current
    val isDone = reg.registrationStatus == RegistrationStatus.COMPLETED
    val isRoomUnlocked = tournament?.isRoomUnlocked(nowMs) ?: true
    val roomId = tournament?.roomId?.ifBlank { reg.roomId } ?: reg.roomId
    val roomPassword = tournament?.roomPassword?.ifBlank { reg.roomPassword } ?: reg.roomPassword
    val proofThumb = remember(proof?.screenshotBase64) {
        proof?.screenshotBase64?.let { ScreenshotCodec.decodeBase64ToImageBitmap(it) }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onCardClick),
        shape = RoundedCornerShape(18.dp),
        color = ArenaSurface,
        border = BorderStroke(
            1.dp,
            if (isDone) CyberGold.copy(alpha = 0.5f) else TacticalEmerald.copy(alpha = 0.5f)
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ModeBadge(mode = reg.matchMode)
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = ArenaSurfaceHigh
                    ) {
                        Text(
                            text = "स्लॉट #${reg.slotNumber}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isDone) CyberGoldContainer else EmeraldContainer
                ) {
                    Text(
                        text = reg.registrationStatus.labelHi,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (isDone) CyberGold else TacticalEmerald,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Column {
                Text(
                    text = reg.tournamentTitle,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${reg.mapName} • IGN: ${reg.playerIgn} • UID: ${reg.playerUid}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                if (reg.teammates.isNotEmpty()) {
                    Text(
                        text = "टीम: ${reg.teammates.joinToString(", ")}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }
            }

            if (!isDone) {
                if (isRoomUnlocked) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ArenaSurfaceHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Room ID", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                Text(
                                    text = roomId.ifBlank { "जल्द" },
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = CyberGold
                                )
                            }
                            Column {
                                Text("Password", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                Text(
                                    text = roomPassword.ifBlank { "जल्द" },
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = CyberGold
                                )
                            }
                            IconButton(onClick = {
                                if (roomId.isNotBlank()) {
                                    clipboard.setText(AnnotatedString("Room ID: $roomId | Pass: $roomPassword"))
                                    onShowMessage("Room ID व Password कॉपी हुआ")
                                }
                            }) {
                                Icon(
                                    Icons.Rounded.ContentCopy,
                                    contentDescription = "Room ID कॉपी करें",
                                    tint = TextSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = CyberGoldContainer,
                        border = BorderStroke(1.dp, CyberGold.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, tint = CyberGold, modifier = Modifier.size(18.dp))
                            Column {
                                Text(
                                    text = "Room ID व Password लॉक्ड है",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = CyberGold
                                )
                                val countdown = tournament?.let { formatCountdown(it.msUntilAutoRelease(nowMs)) } ?: "--:--"
                                Text(
                                    text = if (tournament?.roomAutoRelease == true) {
                                        "मैच से 15 मिनट पहले अपने आप खुलेगा ($countdown)"
                                    } else {
                                        "होस्ट द्वारा रिलीज़ का इंतज़ार है"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                }

                // Kill Proof Status & Action
                if (proof == null) {
                    Button(
                        onClick = onSubmitProofClick,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = FlamePrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("submit_proof_cta_${reg.tournamentId}")
                    ) {
                        Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Kill स्क्रीनशॉट भेजें (₹${reg.perKillReward}/Kill)",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                } else {
                    val badgeColor = when (proof.proofStatus) {
                        ProofStatus.PENDING -> CyberGold
                        ProofStatus.APPROVED -> TacticalEmerald
                        ProofStatus.REJECTED -> MaterialTheme.colorScheme.error
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ArenaSurfaceHigh,
                        border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (proofThumb != null) {
                                Image(
                                    bitmap = proofThumb,
                                    contentDescription = "भेजा गया स्क्रीनशॉट",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(54.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${proof.proofStatus.labelHi} • ${proof.claimedKills} Kill" +
                                        if (proof.booyahClaimed) " + BOOYAH" else "",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = badgeColor
                                )
                                Text(
                                    text = when (proof.proofStatus) {
                                        ProofStatus.PENDING -> "होस्ट जाँच लंबित है। सत्यापन के बाद इनाम क्लेम करें।"
                                        ProofStatus.APPROVED -> "सत्यापित: ${proof.verifiedKills} Kill • कुल ₹${proof.verifiedReward}"
                                        ProofStatus.REJECTED -> proof.reviewerNote.ifBlank { "स्पष्ट स्क्रीनशॉट पुनः अपलोड करें।" }
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    }

                    when (proof.proofStatus) {
                        ProofStatus.APPROVED -> {
                            Button(
                                onClick = { onClaimApprovedReward(proof) },
                                enabled = !isBusy,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = TacticalEmerald),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("claim_verified_reward_${reg.tournamentId}")
                            ) {
                                Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = ArenaObsidian, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "सत्यापित इनाम ₹${proof.verifiedReward} वॉलेट में जोड़ें",
                                    color = ArenaObsidian,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        ProofStatus.REJECTED -> {
                            OutlinedButton(
                                onClick = onSubmitProofClick,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, FlamePrimary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                            ) {
                                Text("नया स्क्रीनशॉट पुनः भेजें", color = FlamePrimary, fontWeight = FontWeight.Bold)
                            }
                        }

                        ProofStatus.PENDING -> {
                            OutlinedButton(
                                onClick = onSubmitProofClick,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, ArenaOutline),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                            ) {
                                Text("स्क्रीनशॉट बदलें / अपडेट करें", color = TextSecondary)
                            }
                        }
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = EmeraldContainer.copy(alpha = 0.6f),
                    border = BorderStroke(1.dp, TacticalEmerald.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                if (reg.booyahWon) Icons.Rounded.EmojiEvents else Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = if (reg.booyahWon) CyberGold else TacticalEmerald,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "${reg.killsLogged} Kill" + if (reg.booyahWon) " • BOOYAH!" else "",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }
                        Text(
                            text = "+₹${reg.killRewardEarned} Kill इनाम",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = CyberGold
                        )
                    }
                }
            }
        }
    }
}
