package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.MatchMode
import com.example.data.MatchRegistration
import com.example.data.RosterSlot
import com.example.data.Tournament
import com.example.data.TournamentStatus
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.formatCountdown
import com.example.ui.components.MapArtImage
import com.example.ui.components.ModeBadge
import com.example.ui.components.SlotProgressBar
import com.example.ui.components.StatMetricBox
import com.example.ui.components.StatusPill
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
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Composable
fun TournamentDetailScreen(
    tournament: Tournament?,
    registration: MatchRegistration?,
    rosterState: UiState<List<RosterSlot>>,
    userProfile: UserProfile?,
    currentUserId: String,
    isBusy: Boolean,
    onBack: () -> Unit,
    onJoin: (playerIgn: String, playerUid: String, teammates: List<String>, onSuccess: () -> Unit) -> Unit,
    onUpdateRoom: (
        roomId: String,
        roomPassword: String,
        status: TournamentStatus,
        roomReleased: Boolean?,
        roomAutoRelease: Boolean?,
        matchStartTimeMs: Long?,
        matchTimeLabel: String?,
        onDone: () -> Unit
    ) -> Unit,
    onShowMessage: (String) -> Unit
) {
    if (tournament == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("टूर्नामेंट नहीं मिला", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(12.dp))
                Button(onClick = onBack) { Text("वापस जाएँ") }
            }
        }
        return
    }

    val nowMs by produceState(initialValue = System.currentTimeMillis()) {
        while (true) {
            value = System.currentTimeMillis()
            delay(1000L)
        }
    }

    val isJoined = registration != null
    val isCreator = tournament.creatorId == currentUserId
    val isRoomUnlocked = tournament.isRoomUnlocked(nowMs)
    val canSeeCredentials = isCreator || (isJoined && isRoomUnlocked)
    val clipboard = LocalClipboardManager.current

    var showJoinSheet by remember { mutableStateOf(false) }
    var showEditRoomDialog by remember { mutableStateOf(false) }
    var simulatedKills by remember { mutableFloatStateOf(5f) }
    var simulateBooyah by remember { mutableStateOf(false) }

    val killCount = simulatedKills.roundToInt()
    val projectedReward = (killCount * tournament.perKillReward) +
        if (simulateBooyah) tournament.booyahPrize else 0L
    val projectedNetProfit = projectedReward - tournament.entryFee

    Box(modifier = Modifier.fillMaxSize().background(ArenaObsidian)) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Map Hero Header
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(230.dp)
                ) {
                    MapArtImage(
                        mapName = tournament.mapName,
                        contentDescription = "${tournament.mapName} map banner",
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0.0f to Color.Black.copy(alpha = 0.55f),
                                    0.5f to Color.Black.copy(alpha = 0.25f),
                                    1.0f to ArenaObsidian
                                )
                            )
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.statusBars)
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.55f)
                        ) {
                            IconButton(
                                onClick = onBack,
                                modifier = Modifier.testTag("detail_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "वापस जाएँ",
                                    tint = Color.White
                                )
                            }
                        }

                        if (isCreator) {
                            Surface(
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.55f)
                            ) {
                                IconButton(
                                    onClick = { showEditRoomDialog = true },
                                    modifier = Modifier.testTag("edit_room_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = "Room ID बदलें",
                                        tint = CyberGold
                                    )
                                }
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ModeBadge(mode = tournament.matchMode)
                            StatusPill(status = tournament.tournamentStatus)
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = tournament.title,
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Rounded.LocationOn,
                                contentDescription = null,
                                tint = CyberGold,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = tournament.mapName,
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.9f)
                            )
                            Spacer(Modifier.width(12.dp))
                            Icon(
                                Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = TextSecondary,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = tournament.matchTimeLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }

            // Key Prize Metrics
            item {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatMetricBox(
                            label = "Entry Fee",
                            value = "₹${tournament.entryFee}",
                            accent = FlamePrimary,
                            modifier = Modifier.weight(1f)
                        )
                        StatMetricBox(
                            label = "प्रति Kill",
                            value = "₹${tournament.perKillReward}",
                            accent = CyberGold,
                            icon = Icons.Rounded.Bolt,
                            modifier = Modifier.weight(1f)
                        )
                        StatMetricBox(
                            label = "Booyah इनाम",
                            value = "₹${tournament.booyahPrize}",
                            accent = TacticalEmerald,
                            icon = Icons.Rounded.EmojiEvents,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = ArenaSurface,
                        border = BorderStroke(1.dp, ArenaOutline.copy(alpha = 0.65f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        SlotProgressBar(
                            filled = tournament.filledSlots,
                            max = tournament.maxSlots,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }

            // Room ID & Password Card with live T-15m gate + host controls
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (canSeeCredentials) ArenaSurface else ArenaSurface.copy(alpha = 0.8f),
                    border = BorderStroke(
                        1.dp,
                        if (canSeeCredentials) TacticalEmerald.copy(alpha = 0.55f) else ArenaOutline
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (canSeeCredentials) Icons.Rounded.Key else Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = if (canSeeCredentials) TacticalEmerald else CyberGold,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "कस्टम रूम ID और Password",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            if (registration != null) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = EmeraldContainer
                                ) {
                                    Text(
                                        text = "स्लॉट #${registration.slotNumber}",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = TacticalEmerald,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (isRoomUnlocked) EmeraldContainer else CyberGoldContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (isRoomUnlocked) Icons.Rounded.LockOpen else Icons.Rounded.Schedule,
                                    contentDescription = null,
                                    tint = if (isRoomUnlocked) TacticalEmerald else CyberGold,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = tournament.releaseReasonLabel(nowMs),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (isRoomUnlocked) TacticalEmerald else CyberGold
                                )
                            }
                        }

                        if (canSeeCredentials) {
                            val idText = tournament.roomId.ifBlank { "जल्द साझा होगा" }
                            val passText = tournament.roomPassword.ifBlank { "जल्द साझा होगा" }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                RoomCredentialChip(
                                    label = "ROOM ID",
                                    value = idText,
                                    onCopy = {
                                        if (tournament.roomId.isNotBlank()) {
                                            clipboard.setText(AnnotatedString(tournament.roomId))
                                            onShowMessage("Room ID कॉपी हो गया")
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                                RoomCredentialChip(
                                    label = "PASSWORD",
                                    value = passText,
                                    onCopy = {
                                        if (tournament.roomPassword.isNotBlank()) {
                                            clipboard.setText(AnnotatedString(tournament.roomPassword))
                                            onShowMessage("Password कॉपी हो गया")
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        } else if (isJoined) {
                            val countdown = formatCountdown(tournament.msUntilAutoRelease(nowMs))
                            Text(
                                text = if (tournament.roomAutoRelease && tournament.matchStartTimeMs > 0L) {
                                    "मैच से 15 मिनट पहले Room ID और Password अपने आप खुल जाएगा (बाकी: $countdown)।"
                                } else {
                                    "होस्ट द्वारा Room ID जारी करने का इंतज़ार है।"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = CyberGold
                            )
                        } else {
                            Text(
                                text = "मैच जॉइन करने के बाद मैच से 15 मिनट पहले या होस्ट रिलीज़ पर आपको Room ID और Password मिलेगा।",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }

                        if (isCreator && tournament.tournamentStatus != TournamentStatus.COMPLETED) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { showEditRoomDialog = true },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                ) {
                                    Text("ID / समय संपादित", maxLines = 1, fontSize = 12.sp)
                                }
                                Button(
                                    onClick = {
                                        val releaseNow = !tournament.roomReleased
                                        onUpdateRoom(
                                            tournament.roomId,
                                            tournament.roomPassword,
                                            if (releaseNow && tournament.tournamentStatus == TournamentStatus.OPEN) TournamentStatus.LIVE else tournament.tournamentStatus,
                                            releaseNow,
                                            null,
                                            null,
                                            null
                                        ) {}
                                    },
                                    enabled = !isBusy,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (tournament.roomReleased) ArenaSurfaceHigh else TacticalEmerald
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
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
            }

            // Registered Lobby Roster
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = ArenaSurface,
                    border = BorderStroke(1.dp, ArenaOutline.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Rounded.Groups,
                                    contentDescription = null,
                                    tint = CyberGold,
                                    modifier = Modifier.size(19.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "रजिस्टर्ड खिलाड़ी लॉबी",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White
                                )
                            }
                            Text(
                                text = "${tournament.filledSlots}/${tournament.maxSlots}",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = TacticalEmerald
                            )
                        }

                        when (rosterState) {
                            is UiState.Loading -> Text(
                                text = "लॉबी सूची लोड हो रही है...",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )

                            is UiState.Error -> Text(
                                text = rosterState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )

                            is UiState.Success -> {
                                val slots = rosterState.data
                                if (slots.isEmpty()) {
                                    Text(
                                        text = "अभी कोई खिलाड़ी ऐप के ज़रिए इस लॉबी में नहीं जुड़ा है।",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                } else {
                                    slots.forEach { slot ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(ArenaSurfaceHigh)
                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = slot.playerIgn,
                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = Color.White
                                                )
                                                Text(
                                                    text = "UID: ${slot.playerUid}" +
                                                        if (slot.teammates.isNotEmpty()) " • टीम: ${slot.teammates.joinToString(", ")}" else "",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = TextSecondary
                                                )
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = EmeraldContainer
                                            ) {
                                                Text(
                                                    text = "#${slot.slotNumber}",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = TacticalEmerald,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Interactive Kill Reward Calculator
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = ArenaSurface,
                    border = BorderStroke(1.dp, CyberGold.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "इनाम कैलकुलेटर",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = CyberGoldContainer
                            ) {
                                Text(
                                    text = "$killCount Kills = ₹${killCount * tournament.perKillReward}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = CyberGold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Slider(
                            value = simulatedKills,
                            onValueChange = { simulatedKills = it },
                            valueRange = 0f..15f,
                            steps = 14,
                            colors = SliderDefaults.colors(
                                thumbColor = CyberGold,
                                activeTrackColor = FlamePrimary,
                                inactiveTrackColor = ArenaSurfaceHigh
                            )
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Booyah जीत शामिल करें (+₹${tournament.booyahPrize})",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                            Switch(
                                checked = simulateBooyah,
                                onCheckedChange = { simulateBooyah = it }
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(ArenaSurfaceHigh)
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("कुल अनुमानित इनाम", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                Text(
                                    text = "₹$projectedReward",
                                    style = MaterialTheme.typography.displayMedium.copy(fontSize = 24.sp),
                                    color = CyberGold
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Entry ₹${tournament.entryFee} घटाने के बाद", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                Text(
                                    text = if (projectedNetProfit >= 0) "+₹$projectedNetProfit लाभ" else "-₹${-projectedNetProfit}",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (projectedNetProfit >= 0) TacticalEmerald else FlamePrimary
                                )
                            }
                        }
                    }
                }
            }

            // Tournament Rules Card
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = ArenaSurface,
                    border = BorderStroke(1.dp, ArenaOutline.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = FlamePrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "टूर्नामेंट नियम (Fair Play)",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        RuleLine("1. किसी भी प्रकार का हैक, पैनल या एम्युलेटर पूर्णतः प्रतिबंधित है।")
                        RuleLine("2. मैच शुरू होने से 15 मिनट पहले Room ID & Password स्वतः खुलता है।")
                        RuleLine("3. Solo/Duo/Squad में गलत स्लॉट पर बैठने से एंट्री रद्द हो सकती है।")
                        RuleLine("4. प्रत्येक सत्यापित Kill पर ₹${tournament.perKillReward} वॉलेट में जोड़े जाते हैं।")
                        RuleLine("5. मैच के बाद 'मेरे मैच' से Kill स्क्रीनशॉट अपलोड कर इनाम सत्यापित कराएँ।")
                    }
                }
            }
        }

        // Sticky Bottom Action Bar
        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(),
            color = ArenaSurface,
            tonalElevation = 8.dp,
            border = BorderStroke(1.dp, ArenaOutline.copy(alpha = 0.7f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column {
                    Text(
                        text = if (isJoined) "आपकी स्थिति" else "वॉलेट: ₹${userProfile?.walletBalance ?: 0}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                    Text(
                        text = if (isJoined) "स्लॉट #${registration.slotNumber} पक्का" else "Entry Fee ₹${tournament.entryFee}",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (isJoined) TacticalEmerald else CyberGold
                    )
                }

                Button(
                    onClick = { if (!isJoined) showJoinSheet = true },
                    enabled = !isJoined && !tournament.isFull && tournament.tournamentStatus != TournamentStatus.COMPLETED && !isBusy,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isJoined) EmeraldContainer else FlamePrimary,
                        disabledContainerColor = if (isJoined) EmeraldContainer else ArenaSurfaceHigh,
                        disabledContentColor = if (isJoined) TacticalEmerald else TextMuted
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("detail_join_button")
                ) {
                    if (isJoined) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("जुड़े हुए हैं", style = MaterialTheme.typography.labelLarge)
                    } else {
                        Text(
                            text = when {
                                tournament.tournamentStatus == TournamentStatus.COMPLETED -> "मैच समाप्त"
                                tournament.isFull -> "स्लॉट फुल"
                                else -> "जॉइन करें • ₹${tournament.entryFee}"
                            },
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }

    if (showJoinSheet) {
        JoinMatchBottomSheet(
            tournament = tournament,
            initialIgn = userProfile?.freeFireIgn.orEmpty(),
            initialUid = userProfile?.freeFireUid.orEmpty(),
            walletBalance = userProfile?.walletBalance ?: 0L,
            isBusy = isBusy,
            onDismiss = { showJoinSheet = false },
            onConfirm = { ign, uid, teammates ->
                onJoin(ign, uid, teammates) { showJoinSheet = false }
            }
        )
    }

    if (showEditRoomDialog) {
        EditRoomDialog(
            tournament = tournament,
            isBusy = isBusy,
            onDismiss = { showEditRoomDialog = false },
            onSave = { id, pass, status, autoRel, offsetMinutes, timeLabel ->
                val startMs = if (offsetMinutes != null) {
                    System.currentTimeMillis() + offsetMinutes * 60L * 1000L
                } else {
                    tournament.matchStartTimeMs
                }
                onUpdateRoom(id, pass, status, null, autoRel, startMs, timeLabel) {
                    showEditRoomDialog = false
                }
            }
        )
    }
}

@Composable
private fun RoomCredentialChip(
    label: String,
    value: String,
    onCopy: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = ArenaSurfaceHigh,
        border = BorderStroke(1.dp, ArenaOutline)
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, top = 6.dp, bottom = 6.dp, end = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    ),
                    color = CyberGold,
                    maxLines = 1
                )
            }
            IconButton(onClick = onCopy) {
                Icon(
                    imageVector = Icons.Rounded.ContentCopy,
                    contentDescription = "$label कॉपी करें",
                    tint = TextSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun RuleLine(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = TextSecondary
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun JoinMatchBottomSheet(
    tournament: Tournament,
    initialIgn: String,
    initialUid: String,
    walletBalance: Long,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (ign: String, uid: String, teammates: List<String>) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var ign by remember { mutableStateOf(initialIgn) }
    var ffUid by remember { mutableStateOf(initialUid) }
    var mate1 by remember { mutableStateOf("") }
    var mate2 by remember { mutableStateOf("") }
    var mate3 by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    val hasEnoughBalance = walletBalance >= tournament.entryFee

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ArenaSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "रजिस्ट्रेशन (${tournament.matchMode.labelEn})",
                style = MaterialTheme.typography.headlineMedium
            )
            Text(
                text = "${tournament.title} • Entry ₹${tournament.entryFee} • ₹${tournament.perKillReward}/Kill",
                style = MaterialTheme.typography.bodySmall,
                color = CyberGold
            )

            OutlinedTextField(
                value = ign,
                onValueChange = { ign = it.take(40); error = null },
                label = { Text("आपका Free Fire नाम (IGN)") },
                placeholder = { Text("जैसे: PRO_KILLER_99") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("join_ign_input")
            )

            OutlinedTextField(
                value = ffUid,
                onValueChange = { ffUid = it.filter(Char::isDigit).take(20); error = null },
                label = { Text("Free Fire UID (नंबर)") },
                placeholder = { Text("जैसे: 1234567890") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("join_uid_input")
            )

            if (tournament.matchMode == MatchMode.DUO || tournament.matchMode == MatchMode.SQUAD) {
                Text(
                    text = "टीम के खिलाड़ियों के नाम",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextSecondary
                )
                OutlinedTextField(
                    value = mate1,
                    onValueChange = { mate1 = it.take(30) },
                    label = { Text("खिलाड़ी 2 (वैकल्पिक)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (tournament.matchMode == MatchMode.SQUAD) {
                OutlinedTextField(
                    value = mate2,
                    onValueChange = { mate2 = it.take(30) },
                    label = { Text("खिलाड़ी 3 (वैकल्पिक)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = mate3,
                    onValueChange = { mate3 = it.take(30) },
                    label = { Text("खिलाड़ी 4 (वैकल्पिक)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (!hasEnoughBalance) {
                Text(
                    text = "आपके वॉलेट में केवल ₹$walletBalance हैं। Entry Fee ₹${tournament.entryFee} है।",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            if (error != null) {
                Text(
                    text = error.orEmpty(),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Button(
                onClick = {
                    val cleanIgn = ign.trim()
                    val cleanUid = ffUid.trim()
                    if (cleanIgn.length < 2) {
                        error = "कृपया सही Free Fire नाम (कम से कम 2 अक्षर) लिखें।"
                        return@Button
                    }
                    if (cleanUid.length < 5) {
                        error = "कृपया कम से कम 5 अंकों का Free Fire UID लिखें।"
                        return@Button
                    }
                    val teammates = listOf(mate1, mate2, mate3).map { it.trim() }.filter { it.isNotBlank() }
                    onConfirm(cleanIgn, cleanUid, teammates)
                },
                enabled = hasEnoughBalance && !isBusy,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = FlamePrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("confirm_join_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                } else {
                    Text(
                        text = "₹${tournament.entryFee} देकर स्लॉट बुक करें",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun EditRoomDialog(
    tournament: Tournament,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        roomId: String,
        password: String,
        status: TournamentStatus,
        roomAutoRelease: Boolean,
        offsetMinutes: Long?,
        timeLabel: String
    ) -> Unit
) {
    var roomId by remember { mutableStateOf(tournament.roomId) }
    var password by remember { mutableStateOf(tournament.roomPassword) }
    var status by remember { mutableStateOf(tournament.tournamentStatus) }
    var autoRelease by remember { mutableStateOf(tournament.roomAutoRelease) }
    var selectedOffset by remember { mutableStateOf<Long?>(null) }
    var timeLabel by remember { mutableStateOf(tournament.matchTimeLabel) }

    val offsets = listOf(10L to "+10m", 15L to "+15m", 30L to "+30m", 60L to "+1h")

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ArenaSurface,
        title = { Text("Room ID और रिलीज़ सेटिंग्स") },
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("15m पहले ऑटो रिलीज़", style = MaterialTheme.typography.bodySmall, color = Color.White)
                    Switch(checked = autoRelease, onCheckedChange = { autoRelease = it })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    offsets.forEach { (mins, label) ->
                        FilterChip(
                            selected = selectedOffset == mins,
                            onClick = {
                                selectedOffset = mins
                                timeLabel = "$label बाद • कस्टम रूम"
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
                onClick = { onSave(roomId, password, status, autoRelease, selectedOffset, timeLabel) },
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
