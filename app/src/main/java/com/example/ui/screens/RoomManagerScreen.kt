package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.KillProof
import com.example.data.MatchMode
import com.example.data.ProofStatus
import com.example.data.Tournament
import com.example.data.TournamentStatus
import com.example.data.UiState
import com.example.data.formatCountdown
import com.example.ui.components.BooyahTopBar
import com.example.ui.components.EmptyArenaState
import com.example.ui.components.LoadingArenaState
import com.example.ui.components.ModeBadge
import com.example.ui.components.StatusPill
import com.example.ui.theme.ArenaObsidian
import com.example.ui.theme.ArenaOutline
import com.example.ui.theme.ArenaSurface
import com.example.ui.theme.ArenaSurfaceHigh
import com.example.ui.theme.CyberGold
import com.example.ui.theme.CyberGoldContainer
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.FlameContainer
import com.example.ui.theme.FlamePrimary
import com.example.ui.theme.TacticalEmerald
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.util.ScreenshotCodec
import kotlinx.coroutines.delay

@Composable
fun RoomManagerScreen(
    tournamentsState: UiState<List<Tournament>>,
    hostProofsState: UiState<List<KillProof>>,
    currentUserId: String,
    walletBalance: Long,
    isBusy: Boolean,
    onWalletClick: () -> Unit,
    onOpenTournament: (String) -> Unit,
    onUpdateRoom: (
        tournamentId: String,
        roomId: String,
        roomPassword: String,
        status: TournamentStatus,
        roomReleased: Boolean?,
        roomAutoRelease: Boolean?,
        matchStartTimeMs: Long?,
        matchTimeLabel: String?,
        onDone: () -> Unit
    ) -> Unit,
    onReviewProof: (
        proof: KillProof,
        approve: Boolean,
        verifiedKills: Long,
        reviewerNote: String,
        onDone: () -> Unit
    ) -> Unit
) {
    val nowMs by produceState(initialValue = System.currentTimeMillis()) {
        while (true) {
            value = System.currentTimeMillis()
            delay(1000L)
        }
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var modeFilter by remember { mutableStateOf<MatchMode?>(null) }
    var editingTournament by remember { mutableStateOf<Tournament?>(null) }
    var zoomScreenshot by remember { mutableStateOf<KillProof?>(null) }
    var reviewingProof by remember { mutableStateOf<Pair<KillProof, Boolean>?>(null) }

    val pendingCount = (hostProofsState as? UiState.Success)?.data
        ?.count { it.proofStatus == ProofStatus.PENDING } ?: 0

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ArenaObsidian),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            BooyahTopBar(
                title = "रूम हब",
                walletBalance = walletBalance,
                onWalletClick = onWalletClick
            )
        }

        item {
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = ArenaSurface,
                contentColor = FlamePrimary,
                indicator = { tabPositions ->
                    if (selectedTab < tabPositions.size) {
                        TabRowDefaults.SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                            color = FlamePrimary
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(14.dp))
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("रूम कंट्रोल", fontWeight = FontWeight.Bold) },
                    modifier = Modifier.testTag("room_hub_tab_controls")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = {
                        Text(
                            text = if (pendingCount > 0) "जाँच कतार ($pendingCount)" else "जाँच कतार",
                            fontWeight = FontWeight.Bold
                        )
                    },
                    modifier = Modifier.testTag("room_hub_tab_verify")
                )
            }
        }

        if (selectedTab == 0) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = modeFilter == null,
                        onClick = { modeFilter = null },
                        label = { Text("सभी") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = FlameContainer,
                            selectedLabelColor = FlamePrimary
                        )
                    )
                    MatchMode.entries.forEach { mode ->
                        FilterChip(
                            selected = modeFilter == mode,
                            onClick = { modeFilter = if (modeFilter == mode) null else mode },
                            label = { Text(mode.labelEn) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = FlameContainer,
                                selectedLabelColor = FlamePrimary
                            )
                        )
                    }
                }
            }

            when (tournamentsState) {
                is UiState.Loading -> item { LoadingArenaState("कस्टम रूम लोड हो रहे हैं...") }
                is UiState.Error -> item {
                    EmptyArenaState(
                        title = "रूम सूची लोड नहीं हुई",
                        subtitle = tournamentsState.message,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }

                is UiState.Success -> {
                    val myHosted = tournamentsState.data
                        .filter { it.creatorId == currentUserId }
                        .filter { modeFilter == null || it.matchMode == modeFilter }
                    if (myHosted.isEmpty()) {
                        item {
                            EmptyArenaState(
                                icon = Icons.Rounded.Key,
                                title = "कोई होस्ट किया गया रूम नहीं",
                                subtitle = "होम टैब के '+' बटन से नया Solo, Duo या Squad रूम बनाएँ।",
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    } else {
                        items(myHosted, key = { it.id }) { match ->
                            HostRoomControlCard(
                                tournament = match,
                                nowMs = nowMs,
                                isBusy = isBusy,
                                onOpenMatch = { onOpenTournament(match.id) },
                                onEditSchedule = { editingTournament = match },
                                onToggleAutoRelease = { enabled ->
                                    onUpdateRoom(
                                        match.id,
                                        match.roomId,
                                        match.roomPassword,
                                        match.tournamentStatus,
                                        null,
                                        enabled,
                                        null,
                                        null
                                    ) {}
                                },
                                onToggleManualRelease = { releaseNow ->
                                    onUpdateRoom(
                                        match.id,
                                        match.roomId,
                                        match.roomPassword,
                                        if (releaseNow && match.tournamentStatus == TournamentStatus.OPEN) TournamentStatus.LIVE else match.tournamentStatus,
                                        releaseNow,
                                        null,
                                        null,
                                        null
                                    ) {}
                                },
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    }
                }
            }
        } else {
            when (hostProofsState) {
                is UiState.Loading -> item { LoadingArenaState("स्क्रीनशॉट प्रूफ लोड हो रहे हैं...") }
                is UiState.Error -> item {
                    EmptyArenaState(
                        title = "वेरिफिकेशन कतार लोड नहीं हुई",
                        subtitle = hostProofsState.message,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }

                is UiState.Success -> {
                    val proofs = hostProofsState.data
                    if (proofs.isEmpty()) {
                        item {
                            EmptyArenaState(
                                icon = Icons.Rounded.VerifiedUser,
                                title = "अभी कोई स्क्रीनशॉट प्रूफ नहीं",
                                subtitle = "जब खिलाड़ी अपने मैच के Kill स्क्रीनशॉट भेजेंगे, तो वे यहाँ जाँच के लिए दिखेंगे।",
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    } else {
                        items(proofs, key = { it.id }) { proof ->
                            ProofReviewCard(
                                proof = proof,
                                currentUserId = currentUserId,
                                isBusy = isBusy,
                                onZoom = { zoomScreenshot = proof },
                                onApproveClick = { reviewingProof = proof to true },
                                onRejectClick = { reviewingProof = proof to false },
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    val editTarget = editingTournament
    if (editTarget != null) {
        QuickRoomScheduleDialog(
            tournament = editTarget,
            isBusy = isBusy,
            onDismiss = { editingTournament = null },
            onSave = { roomId, pass, status, offsetMinutes, timeLabel ->
                val startMs = if (offsetMinutes != null) {
                    System.currentTimeMillis() + offsetMinutes * 60L * 1000L
                } else {
                    editTarget.matchStartTimeMs
                }
                onUpdateRoom(
                    editTarget.id,
                    roomId,
                    pass,
                    status,
                    null,
                    null,
                    startMs,
                    timeLabel
                ) { editingTournament = null }
            }
        )
    }

    val zoomTarget = zoomScreenshot
    if (zoomTarget != null) {
        ZoomScreenshotDialog(
            proof = zoomTarget,
            onDismiss = { zoomScreenshot = null }
        )
    }

    val reviewTarget = reviewingProof
    if (reviewTarget != null) {
        ReviewDecisionDialog(
            proof = reviewTarget.first,
            approve = reviewTarget.second,
            isBusy = isBusy,
            onDismiss = { reviewingProof = null },
            onConfirm = { verifiedKills, note ->
                onReviewProof(reviewTarget.first, reviewTarget.second, verifiedKills, note) {
                    reviewingProof = null
                }
            }
        )
    }
}

@Composable
private fun HostRoomControlCard(
    tournament: Tournament,
    nowMs: Long,
    isBusy: Boolean,
    onOpenMatch: () -> Unit,
    onEditSchedule: () -> Unit,
    onToggleAutoRelease: (Boolean) -> Unit,
    onToggleManualRelease: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val unlocked = tournament.isRoomUnlocked(nowMs)
    val msUntilStart = tournament.msUntilMatchStart(nowMs)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenMatch),
        shape = RoundedCornerShape(18.dp),
        color = ArenaSurface,
        border = BorderStroke(
            1.dp,
            if (unlocked) TacticalEmerald.copy(alpha = 0.6f) else ArenaOutline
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
                    ModeBadge(mode = tournament.matchMode)
                    StatusPill(status = tournament.tournamentStatus)
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (unlocked) EmeraldContainer else CyberGoldContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (unlocked) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = if (unlocked) TacticalEmerald else CyberGold,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (unlocked) "रूम खुला" else "लॉक्ड",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (unlocked) TacticalEmerald else CyberGold
                        )
                    }
                }
            }

            Column {
                Text(
                    text = tournament.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.Schedule, contentDescription = null, tint = TextMuted, modifier = Modifier.size(14.dp))
                    Text(
                        text = if (msUntilStart > 0L) {
                            "${tournament.matchTimeLabel} • ${formatCountdown(msUntilStart)} में मैच"
                        } else {
                            tournament.matchTimeLabel
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = ArenaSurfaceHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("ROOM ID / PASS", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        Text(
                            text = "${tournament.roomId.ifBlank { "सेट नहीं" }}  •  ${tournament.roomPassword.ifBlank { "सेट नहीं" }}",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = CyberGold
                        )
                    }
                    Text(
                        text = "${tournament.filledSlots}/${tournament.maxSlots} स्लॉट",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "15 मिनट पहले ऑटो-रिलीज़",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White
                    )
                    Text(
                        text = tournament.releaseReasonLabel(nowMs),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (unlocked) TacticalEmerald else CyberGold
                    )
                }
                Switch(
                    checked = tournament.roomAutoRelease,
                    enabled = !isBusy && tournament.tournamentStatus != TournamentStatus.COMPLETED,
                    onCheckedChange = onToggleAutoRelease
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onEditSchedule,
                    enabled = !isBusy && tournament.tournamentStatus != TournamentStatus.COMPLETED,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text("ID / समय बदलें", maxLines = 1, fontSize = 12.sp)
                }
                Button(
                    onClick = { onToggleManualRelease(!tournament.roomReleased) },
                    enabled = !isBusy && tournament.tournamentStatus != TournamentStatus.COMPLETED,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (tournament.roomReleased) ArenaSurfaceHigh else TacticalEmerald
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("toggle_release_${tournament.id}")
                ) {
                    Text(
                        text = if (tournament.roomReleased) "लॉक करें" else "अभी जारी करें",
                        color = if (tournament.roomReleased) Color.White else ArenaObsidian,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun ProofReviewCard(
    proof: KillProof,
    currentUserId: String,
    isBusy: Boolean,
    onZoom: () -> Unit,
    onApproveClick: () -> Unit,
    onRejectClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val thumbBitmap = remember(proof.screenshotBase64) {
        ScreenshotCodec.decodeBase64ToImageBitmap(proof.screenshotBase64)
    }
    val statusColor = when (proof.proofStatus) {
        ProofStatus.PENDING -> CyberGold
        ProofStatus.APPROVED -> TacticalEmerald
        ProofStatus.REJECTED -> MaterialTheme.colorScheme.error
    }
    val statusBg = when (proof.proofStatus) {
        ProofStatus.PENDING -> CyberGoldContainer
        ProofStatus.APPROVED -> EmeraldContainer
        ProofStatus.REJECTED -> MaterialTheme.colorScheme.errorContainer
    }
    val isSelfProof = proof.userId == currentUserId

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = ArenaSurface,
        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.45f))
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
                    ModeBadge(mode = proof.matchMode)
                    Text(
                        text = "स्लॉट #${proof.slotNumber}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = statusBg
                ) {
                    Text(
                        text = proof.proofStatus.labelHi,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = statusColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(ArenaSurfaceHigh)
                        .clickable(onClick = onZoom)
                ) {
                    if (thumbBitmap != null) {
                        Image(
                            bitmap = thumbBitmap,
                            contentDescription = "Kill स्क्रीनशॉट देखें",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color.Black.copy(alpha = 0.6f),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ZoomIn,
                            contentDescription = "ज़ूम करें",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp).padding(2.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = proof.tournamentTitle,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        maxLines = 1
                    )
                    Text(
                        text = "IGN: ${proof.playerIgn} • UID: ${proof.playerUid}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Text(
                        text = "${proof.claimedKills} Kill" +
                            (if (proof.booyahClaimed) " + BOOYAH" else "") +
                            " • अनुमानित ₹${proof.expectedReward}",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = CyberGold
                    )
                    if (proof.playerNote.isNotBlank()) {
                        Text(
                            text = "नोट: ${proof.playerNote}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted,
                            maxLines = 2
                        )
                    }
                }
            }

            if (proof.proofStatus == ProofStatus.PENDING) {
                if (isSelfProof) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = ArenaSurfaceHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "सुरक्षा नियम: आप अपना खुद का स्क्रीनशॉट स्वीकृत नहीं कर सकते (अन्य होस्ट अकाउंट से जाँच करें)।",
                            style = MaterialTheme.typography.labelSmall,
                            color = CyberGold,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onRejectClick,
                            enabled = !isBusy,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Text("अस्वीकार", color = MaterialTheme.colorScheme.error)
                        }
                        Button(
                            onClick = onApproveClick,
                            enabled = !isBusy,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = TacticalEmerald),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = ArenaObsidian, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("स्वीकार करें", color = ArenaObsidian, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else {
                Text(
                    text = if (proof.proofStatus == ProofStatus.APPROVED) {
                        "स्वीकृत: ${proof.verifiedKills} Kill • ₹${proof.verifiedReward} " +
                            if (proof.reviewerNote.isNotBlank()) "(${proof.reviewerNote})" else ""
                    } else {
                        "अस्वीकृत: ${proof.reviewerNote.ifBlank { "स्पष्ट स्क्रीनशॉट पुनः भेजें" }}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = statusColor
                )
            }
        }
    }
}

@Composable
private fun QuickRoomScheduleDialog(
    tournament: Tournament,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        roomId: String,
        password: String,
        status: TournamentStatus,
        offsetMinutes: Long?,
        timeLabel: String
    ) -> Unit
) {
    var roomId by remember { mutableStateOf(tournament.roomId) }
    var password by remember { mutableStateOf(tournament.roomPassword) }
    var status by remember { mutableStateOf(tournament.tournamentStatus) }
    var selectedOffset by remember { mutableStateOf<Long?>(null) }
    var timeLabel by remember { mutableStateOf(tournament.matchTimeLabel) }

    val offsets = listOf(10L to "+10m", 15L to "+15m", 30L to "+30m", 60L to "+1 घंटा")

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ArenaSurface,
        title = { Text("रूम ID और समय सेटिंग") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = roomId,
                    onValueChange = { roomId = it.take(40) },
                    label = { Text("Room ID") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it.take(40) },
                    label = { Text("Password") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("मैच समय बदलें (T-15m टाइमर):", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    offsets.forEach { (mins, label) ->
                        FilterChip(
                            selected = selectedOffset == mins,
                            onClick = {
                                selectedOffset = mins
                                timeLabel = if (mins == 60L) "1 घंटे बाद • कस्टम रूम" else "$mins मिनट बाद • कस्टम रूम"
                            },
                            label = { Text(label, maxLines = 1, fontSize = 11.sp) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TournamentStatus.entries.forEach { st ->
                        FilterChip(
                            selected = status == st,
                            onClick = { status = st },
                            label = { Text(st.labelHi, maxLines = 1, fontSize = 10.sp) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(roomId, password, status, selectedOffset, timeLabel) },
                enabled = !isBusy,
                colors = ButtonDefaults.buttonColors(containerColor = FlamePrimary)
            ) {
                Text("सेव करें")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("रद्द करें") }
        }
    )
}

@Composable
private fun ZoomScreenshotDialog(
    proof: KillProof,
    onDismiss: () -> Unit
) {
    val fullBitmap = remember(proof.screenshotBase64) {
        ScreenshotCodec.decodeBase64ToImageBitmap(proof.screenshotBase64)
    }
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = ArenaSurface,
            border = BorderStroke(1.dp, ArenaOutline)
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(proof.playerIgn, style = MaterialTheme.typography.titleMedium, color = Color.White)
                        Text(
                            text = "${proof.claimedKills} Kill • ${proof.tournamentTitle}",
                            style = MaterialTheme.typography.labelSmall,
                            color = CyberGold
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "बंद करें", tint = Color.White)
                    }
                }
                if (fullBitmap != null) {
                    Image(
                        bitmap = fullBitmap,
                        contentDescription = "बड़ा Kill स्क्रीनशॉट",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(340.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.Black)
                    )
                }
            }
        }
    }
}

@Composable
private fun ReviewDecisionDialog(
    proof: KillProof,
    approve: Boolean,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (verifiedKills: Long, note: String) -> Unit
) {
    var verifiedKills by remember { mutableIntStateOf(proof.claimedKills.toInt().coerceIn(0, 48)) }
    var note by remember { mutableStateOf("") }
    val reward = (verifiedKills * proof.perKillReward) + if (proof.booyahClaimed) proof.booyahPrize else 0L

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ArenaSurface,
        title = { Text(if (approve) "Kill प्रूफ स्वीकार करें" else "प्रूफ अस्वीकार करें") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (approve) {
                    Text(
                        text = "सत्यापित Kill संख्या तय करें:",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { if (verifiedKills > 0) verifiedKills-- },
                            modifier = Modifier.size(48.dp),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Icon(Icons.Rounded.Remove, contentDescription = "Kill घटाएँ")
                        }
                        Text(
                            text = "$verifiedKills Kill",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = CyberGold
                        )
                        OutlinedButton(
                            onClick = { if (verifiedKills < 48) verifiedKills++ },
                            modifier = Modifier.size(48.dp),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Kill बढ़ाएँ")
                        }
                    }
                    Text(
                        text = "स्वीकृत इनाम: ₹$reward",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = TacticalEmerald
                    )
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(180) },
                    label = { Text(if (approve) "होस्ट टिप्पणी (वैकल्पिक)" else "अस्वीकार कारण लिखें") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(verifiedKills.toLong(), note) },
                enabled = !isBusy,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (approve) TacticalEmerald else MaterialTheme.colorScheme.error
                )
            ) {
                Text(
                    text = if (approve) "स्वीकृत करें" else "अस्वीकार करें",
                    color = if (approve) ArenaObsidian else Color.White,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("रद्द करें") }
        }
    )
}
