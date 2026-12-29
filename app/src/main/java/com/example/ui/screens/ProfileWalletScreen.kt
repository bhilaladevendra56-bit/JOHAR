package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.WalletTransaction
import com.example.ui.components.EmptyArenaState
import com.example.ui.components.LoadingArenaState
import com.example.ui.components.StatMetricBox
import com.example.ui.theme.ArenaOutline
import com.example.ui.theme.ArenaSurface
import com.example.ui.theme.ArenaSurfaceHigh
import com.example.ui.theme.CyberGold
import com.example.ui.theme.DangerCrimson
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.FlameContainer
import com.example.ui.theme.FlamePrimary
import com.example.ui.theme.TacticalEmerald
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary

@Composable
fun ProfileWalletScreen(
    profileState: UiState<UserProfile?>,
    transactionsState: UiState<List<WalletTransaction>>,
    isBusy: Boolean,
    onUpdateProfile: (displayName: String, ign: String, ffUid: String, onDone: () -> Unit) -> Unit,
    onSignOut: () -> Unit
) {
    val profile = (profileState as? UiState.Success)?.data
    var showEditDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "प्रोफ़ाइल और वॉलेट",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        // Player Identity Card
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = ArenaSurface,
                border = BorderStroke(1.dp, ArenaOutline.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(FlameContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = null,
                            tint = FlamePrimary,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = profile?.freeFireIgn?.ifBlank { profile.displayName } ?: "खिलाड़ी",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                        Text(
                            text = if (!profile?.freeFireUid.isNullOrBlank()) {
                                "UID: ${profile?.freeFireUid}"
                            } else {
                                "Free Fire UID जोड़ें"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = CyberGold
                        )
                        if (!profile?.email.isNullOrBlank()) {
                            Text(
                                text = profile?.email.orEmpty(),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                        }
                    }
                    IconButton(
                        onClick = { showEditDialog = true },
                        modifier = Modifier.testTag("edit_profile_button")
                    ) {
                        Icon(
                            Icons.Rounded.Edit,
                            contentDescription = "प्रोफ़ाइल एडिट करें",
                            tint = TextSecondary
                        )
                    }
                }
            }
        }

        // Wallet Balance Hero Card
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, CyberGold.copy(alpha = 0.55f)),
                color = Color.Transparent,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF2D2100), ArenaSurface)
                            )
                        )
                        .padding(20.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Rounded.AccountBalanceWallet,
                                    contentDescription = null,
                                    tint = CyberGold,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "टूर्नामेंट वॉलेट बैलेंस",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White
                                )
                            }
                            Text(
                                text = "₹10 / एंट्री",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = CyberGold
                            )
                        }

                        Text(
                            text = "₹${profile?.walletBalance ?: 0}",
                            style = MaterialTheme.typography.displayLarge.copy(fontSize = 42.sp),
                            color = CyberGold
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StatMetricBox(
                                label = "कुल कमाई",
                                value = "₹${profile?.totalEarnings ?: 0}",
                                accent = TacticalEmerald,
                                modifier = Modifier.weight(1f)
                            )
                            StatMetricBox(
                                label = "कुल Kills",
                                value = "${profile?.totalKills ?: 0}",
                                accent = CyberGold,
                                icon = Icons.Rounded.Bolt,
                                modifier = Modifier.weight(1f)
                            )
                            StatMetricBox(
                                label = "Booyah",
                                value = "${profile?.booyahCount ?: 0}",
                                accent = FlamePrimary,
                                icon = Icons.Rounded.EmojiEvents,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // Info note (Play Policy clarity)
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = ArenaSurfaceHigh,
                border = BorderStroke(1.dp, ArenaOutline.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Rounded.Info,
                        contentDescription = null,
                        tint = TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.fair_play_notice),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }
        }

        // Transactions Section
        item {
            Text(
                text = "वॉलेट लेनदेन इतिहास",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        when (transactionsState) {
            is UiState.Loading -> item {
                LoadingArenaState(message = "लेनदेन लोड हो रहे हैं...")
            }

            is UiState.Error -> item {
                EmptyArenaState(
                    title = "इतिहास लोड नहीं हो सका",
                    subtitle = transactionsState.message
                )
            }

            is UiState.Success -> {
                if (transactionsState.data.isEmpty()) {
                    item {
                        EmptyArenaState(
                            icon = Icons.Rounded.AccountBalanceWallet,
                            title = "अभी कोई लेनदेन नहीं",
                            subtitle = "मैच जॉइन करने और Kill इनाम जीतने पर यहाँ रिकॉर्ड दिखेगा।"
                        )
                    }
                } else {
                    items(transactionsState.data, key = { it.id }) { tx ->
                        TransactionRow(tx = tx)
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(6.dp))
            OutlinedButton(
                onClick = onSignOut,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, DangerCrimson.copy(alpha = 0.6f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = DangerCrimson),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("लॉग आउट करें", style = MaterialTheme.typography.labelLarge)
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    if (showEditDialog && profile != null) {
        EditProfileDialog(
            profile = profile,
            isBusy = isBusy,
            onDismiss = { showEditDialog = false },
            onSave = { name, ign, uid ->
                onUpdateProfile(name, ign, uid) { showEditDialog = false }
            }
        )
    }
}

@Composable
private fun TransactionRow(tx: WalletTransaction) {
    val isCredit = tx.amount >= 0L
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = ArenaSurface,
        border = BorderStroke(1.dp, ArenaOutline.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(if (isCredit) EmeraldContainer else FlameContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isCredit) Icons.Rounded.ArrowDownward else Icons.Rounded.ArrowUpward,
                    contentDescription = null,
                    tint = if (isCredit) TacticalEmerald else FlamePrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tx.title,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = Color.White,
                    maxLines = 1
                )
                Text(
                    text = tx.transactionType.labelHi,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }
            Text(
                text = if (isCredit) "+₹${tx.amount}" else "-₹${-tx.amount}",
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                ),
                color = if (isCredit) TacticalEmerald else FlamePrimary
            )
        }
    }
}

@Composable
private fun EditProfileDialog(
    profile: UserProfile,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (displayName: String, ign: String, ffUid: String) -> Unit
) {
    var name by remember { mutableStateOf(profile.displayName) }
    var ign by remember { mutableStateOf(profile.freeFireIgn) }
    var ffUid by remember { mutableStateOf(profile.freeFireUid) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ArenaSurface,
        title = { Text("खिलाड़ी प्रोफ़ाइल अपडेट करें") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(60) },
                    label = { Text("नाम") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = ign,
                    onValueChange = { ign = it.take(40) },
                    label = { Text("Free Fire IGN") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = ffUid,
                    onValueChange = { ffUid = it.filter(Char::isDigit).take(20) },
                    label = { Text("Free Fire UID") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, ign, ffUid) },
                enabled = !isBusy && name.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = FlamePrimary)
            ) {
                Text("सहेजें")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("रद्द करें") }
        }
    )
}
