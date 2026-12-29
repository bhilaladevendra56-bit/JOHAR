package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.MatchMode
import com.example.data.Tournament
import com.example.data.TournamentStatus
import com.example.data.UiState
import com.example.ui.components.BooyahTopBar
import com.example.ui.components.EmptyArenaState
import com.example.ui.components.LoadingArenaState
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
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.FlameContainer
import com.example.ui.theme.FlamePrimary
import com.example.ui.theme.TacticalEmerald
import com.example.ui.theme.TextSecondary

@Composable
fun HomeScreen(
    tournamentsState: UiState<List<Tournament>>,
    joinedTournamentIds: Set<String>,
    selectedMode: MatchMode?,
    walletBalance: Long,
    onSelectMode: (MatchMode?) -> Unit,
    onTournamentClick: (String) -> Unit,
    onWalletClick: () -> Unit,
    onCreateMatchClick: () -> Unit
) {
    val allTournaments = (tournamentsState as? UiState.Success)?.data.orEmpty()
    val filteredTournaments = remember(allTournaments, selectedMode) {
        if (selectedMode == null) allTournaments
        else allTournaments.filter { it.matchMode == selectedMode }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                BooyahTopBar(
                    title = "Booyah Arena",
                    walletBalance = walletBalance,
                    onWalletClick = onWalletClick
                )
            }

            item {
                HeroBannerCard(
                    liveCount = allTournaments.count { it.tournamentStatus == TournamentStatus.LIVE },
                    openCount = allTournaments.count { it.tournamentStatus == TournamentStatus.OPEN },
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }

            item {
                ModeFilterRow(
                    selectedMode = selectedMode,
                    onSelectMode = onSelectMode,
                    counts = mapOf(
                        null to allTournaments.size,
                        MatchMode.SOLO to allTournaments.count { it.matchMode == MatchMode.SOLO },
                        MatchMode.DUO to allTournaments.count { it.matchMode == MatchMode.DUO },
                        MatchMode.SQUAD to allTournaments.count { it.matchMode == MatchMode.SQUAD }
                    )
                )
            }

            when (tournamentsState) {
                is UiState.Loading -> item {
                    LoadingArenaState(
                        message = "टूर्नामेंट लोड हो रहे हैं..."
                    )
                }

                is UiState.Error -> item {
                    EmptyArenaState(
                        title = "टूर्नामेंट लोड नहीं हो सके",
                        subtitle = tournamentsState.message,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }

                is UiState.Success -> {
                    if (filteredTournaments.isEmpty()) {
                        item {
                            EmptyArenaState(
                                icon = Icons.Rounded.SportsEsports,
                                title = "इस मोड में अभी कोई मैच नहीं",
                                subtitle = "नीचे 'मैच बनाएँ' बटन दबाकर नया ${selectedMode?.labelEn ?: ""} टूर्नामेंट शुरू करें।",
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    } else {
                        items(filteredTournaments, key = { it.id }) { tournament ->
                            TournamentCard(
                                tournament = tournament,
                                isJoined = joinedTournamentIds.contains(tournament.id),
                                onClick = { onTournamentClick(tournament.id) },
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    }
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = onCreateMatchClick,
            icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
            text = { Text("मैच बनाएँ", style = MaterialTheme.typography.labelLarge) },
            containerColor = FlamePrimary,
            contentColor = Color.White,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("create_tournament_fab")
        )
    }
}

@Composable
private fun HeroBannerCard(
    liveCount: Int,
    openCount: Int,
    modifier: Modifier = Modifier
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_hero_arena)
    } else {
        null
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = ArenaSurface,
        border = BorderStroke(1.dp, FlamePrimary.copy(alpha = 0.45f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(178.dp)
        ) {
            AsyncImage(
                model = R.drawable.img_hero_arena,
                contentDescription = "Free Fire Battle Royale Tournament Banner",
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            0.0f to ArenaObsidian.copy(alpha = 0.94f),
                            0.55f to ArenaObsidian.copy(alpha = 0.72f),
                            1.0f to ArenaObsidian.copy(alpha = 0.25f)
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = FlamePrimary
                    ) {
                        Text(
                            text = if (liveCount > 0) "● $liveCount लाइव मैच" else "$openCount मैच खुले",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.Black.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, CyberGold.copy(alpha = 0.55f))
                    ) {
                        Text(
                            text = "Solo • Duo • Squad",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = CyberGold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                Column {
                    Text(
                        text = "हर Kill पर ₹5 इनाम",
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 26.sp
                        ),
                        color = Color.White
                    )
                    Text(
                        text = "सिर्फ़ ₹10 Entry Fee • Bermuda, Purgatory & Kalahari",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.88f)
                    )
                }
            }
        }
    }
}

@Composable
private fun ModeFilterRow(
    selectedMode: MatchMode?,
    onSelectMode: (MatchMode?) -> Unit,
    counts: Map<MatchMode?, Int>
) {
    val options: List<Pair<MatchMode?, String>> = listOf(
        null to "सभी",
        MatchMode.SOLO to "Solo",
        MatchMode.DUO to "Duo",
        MatchMode.SQUAD to "Squad"
    )
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(options) { (mode, label) ->
            val isSelected = selectedMode == mode
            val count = counts[mode] ?: 0
            FilterChip(
                selected = isSelected,
                onClick = { onSelectMode(mode) },
                label = {
                    Text(
                        text = "$label ($count)",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = ArenaSurface,
                    labelColor = TextSecondary,
                    selectedContainerColor = FlameContainer,
                    selectedLabelColor = FlamePrimary
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = isSelected,
                    borderColor = ArenaOutline,
                    selectedBorderColor = FlamePrimary.copy(alpha = 0.7f)
                ),
                modifier = Modifier.testTag("mode_chip_${mode?.name?.lowercase() ?: "all"}")
            )
        }
    }
}

@Composable
private fun TournamentCard(
    tournament: Tournament,
    isJoined: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("tournament_card_${tournament.id}"),
        shape = RoundedCornerShape(20.dp),
        color = ArenaSurface,
        border = BorderStroke(
            width = if (isJoined) 1.5.dp else 1.dp,
            color = if (isJoined) TacticalEmerald.copy(alpha = 0.75f) else ArenaOutline.copy(alpha = 0.65f)
        )
    ) {
        Column {
            // Map Artwork Header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(126.dp)
            ) {
                MapArtImage(
                    mapName = tournament.mapName,
                    contentDescription = "${tournament.mapName} map",
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color.Black.copy(alpha = 0.35f),
                                0.55f to Color.Transparent,
                                1.0f to ArenaSurface
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    ModeBadge(mode = tournament.matchMode)
                    StatusPill(status = tournament.tournamentStatus)
                }

                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocationOn,
                        contentDescription = null,
                        tint = CyberGold,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = tournament.mapName,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                }
            }

            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column {
                    Text(
                        text = tournament.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(3.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = TextSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = tournament.matchTimeLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatMetricBox(
                        label = "प्रति Kill",
                        value = "₹${tournament.perKillReward}",
                        accent = CyberGold,
                        icon = Icons.Rounded.Bolt,
                        modifier = Modifier.weight(1f)
                    )
                    StatMetricBox(
                        label = "Booyah",
                        value = "₹${tournament.booyahPrize}",
                        accent = TacticalEmerald,
                        icon = Icons.Rounded.EmojiEvents,
                        modifier = Modifier.weight(1f)
                    )
                    StatMetricBox(
                        label = "Entry Fee",
                        value = "₹${tournament.entryFee}",
                        accent = FlamePrimary,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SlotProgressBar(
                        filled = tournament.filledSlots,
                        max = tournament.maxSlots,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = onClick,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = when {
                                isJoined -> EmeraldContainer
                                tournament.isFull || tournament.tournamentStatus == TournamentStatus.COMPLETED -> ArenaSurfaceHigh
                                else -> FlamePrimary
                            },
                            contentColor = when {
                                isJoined -> TacticalEmerald
                                else -> Color.White
                            }
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        if (isJoined) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "जुड़े हुए",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        } else {
                            Text(
                                text = when {
                                    tournament.tournamentStatus == TournamentStatus.COMPLETED -> "परिणाम"
                                    tournament.isFull -> "फुल"
                                    else -> "जॉइन ₹${tournament.entryFee}"
                                },
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }
        }
    }
}
