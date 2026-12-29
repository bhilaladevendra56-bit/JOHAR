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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.LeaderboardEntry
import com.example.data.UiState
import com.example.ui.components.BooyahTopBar
import com.example.ui.components.EmptyArenaState
import com.example.ui.components.LoadingArenaState
import com.example.ui.theme.ArenaOutline
import com.example.ui.theme.ArenaSurface
import com.example.ui.theme.ArenaSurfaceHigh
import com.example.ui.theme.CyberGold
import com.example.ui.theme.FlameContainer
import com.example.ui.theme.FlamePrimary
import com.example.ui.theme.RankBronze
import com.example.ui.theme.RankSilver
import com.example.ui.theme.TacticalEmerald
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary

private enum class LeaderboardSort(val labelHi: String) {
    EARNINGS("कमाई ₹"),
    KILLS("कुल Kills"),
    BOOYAH("Booyah")
}

@Composable
fun LeaderboardScreen(
    leaderboardState: UiState<List<LeaderboardEntry>>,
    currentUserId: String,
    walletBalance: Long,
    onWalletClick: () -> Unit
) {
    var sortMode by remember { mutableStateOf(LeaderboardSort.EARNINGS) }
    val sorted = remember(leaderboardState, sortMode) {
        val raw = (leaderboardState as? UiState.Success)?.data.orEmpty()
        when (sortMode) {
            LeaderboardSort.EARNINGS -> raw.sortedWith(
                compareByDescending<LeaderboardEntry> { it.earnings }.thenByDescending { it.kills }
            )
            LeaderboardSort.KILLS -> raw.sortedWith(
                compareByDescending<LeaderboardEntry> { it.kills }.thenByDescending { it.earnings }
            )
            LeaderboardSort.BOOYAH -> raw.sortedWith(
                compareByDescending<LeaderboardEntry> { it.booyahCount }.thenByDescending { it.kills }
            )
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            BooyahTopBar(
                title = "टॉप खिलाड़ी",
                walletBalance = walletBalance,
                onWalletClick = onWalletClick
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LeaderboardSort.entries.forEach { mode ->
                    FilterChip(
                        selected = sortMode == mode,
                        onClick = { sortMode = mode },
                        label = { Text(mode.labelHi, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = ArenaSurface,
                            labelColor = TextSecondary,
                            selectedContainerColor = FlameContainer,
                            selectedLabelColor = FlamePrimary
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        when (leaderboardState) {
            is UiState.Loading -> item {
                LoadingArenaState(message = "रैंकिंग लोड हो रही है...")
            }

            is UiState.Error -> item {
                EmptyArenaState(
                    title = "लीडरबोर्ड लोड नहीं हुआ",
                    subtitle = leaderboardState.message,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }

            is UiState.Success -> {

                if (sorted.isEmpty()) {
                    item {
                        EmptyArenaState(
                            icon = Icons.Rounded.EmojiEvents,
                            title = "रैंकिंग जल्द शुरू होगी",
                            subtitle = "पहला मैच खेलकर लीडरबोर्ड पर अपना नाम दर्ज करें!",
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                } else {
                    if (sorted.size >= 2) {
                        item {
                            PodiumRow(
                                entries = sorted.take(3),
                                sortMode = sortMode,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    }

                    itemsIndexed(sorted, key = { _, item -> item.userId }) { index, entry ->
                        LeaderboardRow(
                            rank = index + 1,
                            entry = entry,
                            isCurrentUser = entry.userId == currentUserId,
                            sortMode = sortMode,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PodiumRow(
    entries: List<LeaderboardEntry>,
    sortMode: LeaderboardSort,
    modifier: Modifier = Modifier
) {
    val first = entries.getOrNull(0)
    val second = entries.getOrNull(1)
    val third = entries.getOrNull(2)

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        if (second != null) {
            PodiumCard(
                rank = 2,
                entry = second,
                sortMode = sortMode,
                accent = RankSilver,
                height = 132.dp,
                modifier = Modifier.weight(1f)
            )
        }
        if (first != null) {
            PodiumCard(
                rank = 1,
                entry = first,
                sortMode = sortMode,
                accent = CyberGold,
                height = 156.dp,
                modifier = Modifier.weight(1.1f)
            )
        }
        if (third != null) {
            PodiumCard(
                rank = 3,
                entry = third,
                sortMode = sortMode,
                accent = RankBronze,
                height = 122.dp,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun PodiumCard(
    rank: Int,
    entry: LeaderboardEntry,
    sortMode: LeaderboardSort,
    accent: Color,
    height: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier
) {
    val metricText = when (sortMode) {
        LeaderboardSort.EARNINGS -> "₹${entry.earnings}"
        LeaderboardSort.KILLS -> "${entry.kills} Kills"
        LeaderboardSort.BOOYAH -> "${entry.booyahCount} Win"
    }

    Surface(
        modifier = modifier.height(height),
        shape = RoundedCornerShape(18.dp),
        color = ArenaSurface,
        border = BorderStroke(1.5.dp, accent.copy(alpha = 0.65f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (rank == 1) Icons.Rounded.EmojiEvents else Icons.Rounded.MilitaryTech,
                    contentDescription = "रैंक $rank",
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = entry.freeFireIgn.ifBlank { entry.displayName },
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = metricText,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    ),
                    color = accent
                )
            }
            Text(
                text = "#$rank",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = TextMuted
            )
        }
    }
}

@Composable
private fun LeaderboardRow(
    rank: Int,
    entry: LeaderboardEntry,
    isCurrentUser: Boolean,
    sortMode: LeaderboardSort,
    modifier: Modifier = Modifier
) {
    val rankColor = when (rank) {
        1 -> CyberGold
        2 -> RankSilver
        3 -> RankBronze
        else -> TextMuted
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = if (isCurrentUser) FlameContainer.copy(alpha = 0.45f) else ArenaSurface,
        border = BorderStroke(
            1.dp,
            if (isCurrentUser) FlamePrimary.copy(alpha = 0.7f) else ArenaOutline.copy(alpha = 0.55f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(ArenaSurfaceHigh),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "#$rank",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = rankColor
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.freeFireIgn.ifBlank { entry.displayName } + if (isCurrentUser) " (आप)" else "",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${entry.matchesPlayed} मैच • ${entry.kills} Kills • ${entry.booyahCount} Booyah",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (sortMode == LeaderboardSort.KILLS) {
                    Icon(Icons.Rounded.Bolt, contentDescription = null, tint = CyberGold, modifier = Modifier.size(16.dp))
                }
                Text(
                    text = when (sortMode) {
                        LeaderboardSort.EARNINGS -> "₹${entry.earnings}"
                        LeaderboardSort.KILLS -> "${entry.kills}"
                        LeaderboardSort.BOOYAH -> "${entry.booyahCount}"
                    },
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (sortMode == LeaderboardSort.BOOYAH) TacticalEmerald else CyberGold
                )
            }
        }
    }
}
