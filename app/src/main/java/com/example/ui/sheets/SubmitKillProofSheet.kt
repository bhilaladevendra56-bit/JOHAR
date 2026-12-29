package com.example.ui.sheets

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.KillProof
import com.example.data.MatchRegistration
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
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubmitKillProofSheet(
    registration: MatchRegistration,
    booyahPrize: Long,
    existingProof: KillProof? = null,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (
        claimedKills: Long,
        booyahClaimed: Boolean,
        screenshotBase64: String,
        playerNote: String
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var kills by remember(existingProof) {
        mutableIntStateOf((existingProof?.claimedKills ?: 0L).toInt().coerceIn(0, 48))
    }
    var booyahClaimed by remember(existingProof) {
        mutableStateOf(existingProof?.booyahClaimed ?: false)
    }
    var playerNote by remember(existingProof) {
        mutableStateOf(existingProof?.playerNote.orEmpty())
    }
    var screenshotBase64 by remember(existingProof) {
        mutableStateOf(existingProof?.screenshotBase64.orEmpty())
    }
    var isEncoding by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val previewBitmap = remember(screenshotBase64) {
        ScreenshotCodec.decodeBase64ToImageBitmap(screenshotBase64)
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isEncoding = true
            errorMessage = null
            scope.launch {
                val encoded = ScreenshotCodec.encodeUriToBase64(context, uri)
                isEncoding = false
                encoded.onSuccess { b64 ->
                    screenshotBase64 = b64
                }.onFailure { err ->
                    errorMessage = err.message ?: "स्क्रीनशॉट प्रोसेस करने में समस्या आई।"
                }
            }
        }
    }

    val killReward = kills * registration.perKillReward
    val totalExpected = killReward + if (booyahClaimed) booyahPrize else 0L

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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.VerifiedUser,
                    contentDescription = null,
                    tint = TacticalEmerald,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = if (existingProof != null) "Kill स्क्रीनशॉट पुनः भेजें" else "Kill स्क्रीनशॉट सत्यापन",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )
            }
            Text(
                text = "${registration.tournamentTitle} • स्लॉट #${registration.slotNumber} (${registration.matchMode.labelEn})",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )

            if (existingProof?.reviewerNote?.isNotBlank() == true) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "होस्ट टिप्पणी: ${existingProof.reviewerNote}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            // Zero-permission Photo Picker box
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = ArenaSurfaceHigh,
                border = BorderStroke(
                    1.dp,
                    if (previewBitmap != null) TacticalEmerald.copy(alpha = 0.6f) else ArenaOutline
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(175.dp)
                    .clickable(enabled = !isEncoding && !isBusy) {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                    .testTag("pick_kill_screenshot_box")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (isEncoding) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = CyberGold, strokeWidth = 3.dp)
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "स्क्रीनशॉट संपीड़ित हो रहा है...",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    } else if (previewBitmap != null) {
                        Image(
                            bitmap = previewBitmap,
                            contentDescription = "चुना गया Kill स्क्रीनशॉट",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(175.dp)
                                .clip(RoundedCornerShape(16.dp))
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.Black.copy(alpha = 0.72f),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(10.dp)
                        ) {
                            Text(
                                text = "बदलने के लिए टैप करें",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    } else {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(EmeraldContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AddPhotoAlternate,
                                    contentDescription = "स्क्रीनशॉट चुनें",
                                    tint = TacticalEmerald,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Text(
                                text = "मैच स्कोरबोर्ड स्क्रीनशॉट चुनें",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                            Text(
                                text = "बिना अतिरिक्त अनुमति के Android Photo Picker खुलता है",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                        }
                    }
                }
            }

            // Kill stepper
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                OutlinedButton(
                    onClick = { if (kills > 0) kills-- },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.size(50.dp),
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Icon(Icons.Rounded.Remove, contentDescription = "Kill घटाएँ")
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "$kills",
                        style = MaterialTheme.typography.displayLarge.copy(fontSize = 40.sp),
                        color = CyberGold
                    )
                    Text(
                        text = "दावा किए गए Kills",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }

                OutlinedButton(
                    onClick = { if (kills < 48) kills++ },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.size(50.dp),
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Kill बढ़ाएँ")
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
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "क्या आपने Booyah जीता?",
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White
                        )
                        Text(
                            text = "सत्यापन के बाद +₹$booyahPrize बोनस",
                            style = MaterialTheme.typography.labelSmall,
                            color = CyberGold
                        )
                    }
                    Switch(checked = booyahClaimed, onCheckedChange = { booyahClaimed = it })
                }
            }

            OutlinedTextField(
                value = playerNote,
                onValueChange = { playerNote = it.take(180) },
                label = { Text("वैकल्पिक टिप्पणी (जैसे: मैच राउंड / टीम नाम)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = CyberGoldContainer,
                border = BorderStroke(1.dp, CyberGold.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "$kills × ₹${registration.perKillReward}" + if (booyahClaimed) " + ₹$booyahPrize" else "",
                        style = MaterialTheme.typography.bodyMedium,
                        color = CyberGold
                    )
                    Text(
                        text = "₹$totalExpected",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = CyberGold
                    )
                }
            }

            if (errorMessage != null) {
                Text(
                    text = errorMessage.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Button(
                onClick = {
                    if (screenshotBase64.isBlank()) {
                        errorMessage = "कृपया पहले Kill स्कोरबोर्ड का स्क्रीनशॉट चुनें।"
                        return@Button
                    }
                    errorMessage = null
                    onSubmit(kills.toLong(), booyahClaimed, screenshotBase64, playerNote)
                },
                enabled = !isBusy && !isEncoding,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = FlamePrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("submit_kill_proof_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "होस्ट को जाँच के लिए भेजें",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}
