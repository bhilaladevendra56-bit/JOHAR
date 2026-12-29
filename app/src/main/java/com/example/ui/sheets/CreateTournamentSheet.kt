package com.example.ui.sheets

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.MatchMode
import com.example.ui.theme.ArenaOutline
import com.example.ui.theme.ArenaSurface
import com.example.ui.theme.ArenaSurfaceHigh
import com.example.ui.theme.CyberGold
import com.example.ui.theme.FlameContainer
import com.example.ui.theme.FlamePrimary
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateTournamentSheet(
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onCreate: (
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
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember { mutableStateOf("") }
    var selectedMode by remember { mutableStateOf(MatchMode.SOLO) }
    var selectedMap by remember { mutableStateOf("Bermuda") }
    var entryFeeText by remember { mutableStateOf("10") }
    var perKillText by remember { mutableStateOf("5") }
    var booyahPrizeText by remember { mutableStateOf("50") }
    var startOffsetMinutes by remember { mutableLongStateOf(30L) }
    var roomAutoRelease by remember { mutableStateOf(true) }
    var timeLabel by remember { mutableStateOf("30 मिनट बाद • कस्टम रूम") }
    var roomId by remember { mutableStateOf("") }
    var roomPassword by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    val maps = listOf("Bermuda", "Purgatory", "Kalahari")
    val startOffsets = listOf(
        10L to "10m",
        30L to "30m",
        60L to "1 घंटा",
        120L to "2 घंटे"
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ArenaSurface,
        contentColor = MaterialTheme.colorScheme.onSurface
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
                text = "नया टूर्नामेंट बनाएँ",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "डिफ़ॉल्ट सेटिंग: Entry Fee ₹10 • प्रति Kill इनाम ₹5",
                style = MaterialTheme.typography.bodySmall,
                color = CyberGold
            )

            OutlinedTextField(
                value = title,
                onValueChange = { title = it; validationError = null },
                label = { Text("मैच का नाम") },
                placeholder = { Text("जैसे: Bermuda Night Squad Cup") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("create_match_title_input")
            )

            Text(
                text = "मैच मोड चुनें",
                style = MaterialTheme.typography.labelLarge,
                color = TextSecondary
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MatchMode.entries.forEach { mode ->
                    FilterChip(
                        selected = selectedMode == mode,
                        onClick = {
                            selectedMode = mode
                            booyahPrizeText = when (mode) {
                                MatchMode.SOLO -> "50"
                                MatchMode.DUO -> "60"
                                MatchMode.SQUAD -> "80"
                            }
                        },
                        label = { Text(mode.labelEn) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = FlameContainer,
                            selectedLabelColor = FlamePrimary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("create_mode_${mode.name.lowercase()}")
                    )
                }
            }

            Text(
                text = "मैप चुनें",
                style = MaterialTheme.typography.labelLarge,
                color = TextSecondary
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                maps.forEach { map ->
                    FilterChip(
                        selected = selectedMap == map,
                        onClick = { selectedMap = map },
                        label = { Text(map, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ArenaSurfaceHigh,
                            selectedLabelColor = CyberGold
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = entryFeeText,
                    onValueChange = { if (it.length <= 5) entryFeeText = it.filter(Char::isDigit) },
                    label = { Text("Entry (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = perKillText,
                    onValueChange = { if (it.length <= 4) perKillText = it.filter(Char::isDigit) },
                    label = { Text("₹ / Kill") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = booyahPrizeText,
                    onValueChange = { if (it.length <= 5) booyahPrizeText = it.filter(Char::isDigit) },
                    label = { Text("Booyah ₹") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Text(
                text = "मैच शुरू होने का समय",
                style = MaterialTheme.typography.labelLarge,
                color = TextSecondary
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                startOffsets.forEach { (mins, label) ->
                    FilterChip(
                        selected = startOffsetMinutes == mins,
                        onClick = {
                            startOffsetMinutes = mins
                            timeLabel = "$label बाद • कस्टम रूम"
                        },
                        label = { Text(label, maxLines = 1, fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ArenaSurfaceHigh,
                            selectedLabelColor = CyberGold
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = ArenaSurfaceHigh,
                border = BorderStroke(1.dp, ArenaOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "15 मिनट पहले ऑटो Room ID रिलीज़",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White
                        )
                        Text(
                            text = "बंद रखने पर आप 'रूम हब' से मैनुअल रिलीज़ करेंगे",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }
                    Switch(
                        checked = roomAutoRelease,
                        onCheckedChange = { roomAutoRelease = it }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = roomId,
                    onValueChange = { roomId = it.take(20) },
                    label = { Text("Room ID (वैकल्पिक)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = roomPassword,
                    onValueChange = { roomPassword = it.take(20) },
                    label = { Text("Password") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            if (validationError != null) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = validationError.orEmpty(),
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            Spacer(Modifier.height(4.dp))

            Button(
                onClick = {
                    val cleanTitle = title.trim()
                    val fee = entryFeeText.toLongOrNull() ?: 10L
                    val perKill = perKillText.toLongOrNull() ?: 5L
                    val booyah = booyahPrizeText.toLongOrNull() ?: 50L
                    if (cleanTitle.length < 3) {
                        validationError = "कृपया कम से कम 3 अक्षरों का मैच नाम लिखें।"
                        return@Button
                    }
                    val startTimeMs = System.currentTimeMillis() + startOffsetMinutes * 60L * 1000L
                    onCreate(
                        cleanTitle,
                        selectedMode,
                        selectedMap,
                        fee,
                        perKill,
                        booyah,
                        selectedMode.defaultMaxSlots,
                        timeLabel,
                        startTimeMs,
                        roomAutoRelease,
                        roomId,
                        roomPassword
                    )
                },
                enabled = !isBusy,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = FlamePrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("submit_create_match_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.AddCircle,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "${selectedMode.labelEn} टूर्नामेंट लाइव करें",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}
