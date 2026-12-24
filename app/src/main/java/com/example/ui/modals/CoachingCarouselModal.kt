package com.example.ui.modals

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.CoachingMarketEngine
import com.example.model.CoachCandidate
import com.example.model.LeagueState
import com.example.ui.components.TeamLogo
import com.example.ui.theme.*

/**
 * Coaching Carousel modal featuring a Hot-Seat tracker and a Hiring Market
 * with scheme fit ratings, buyout costs, and 1-tap coaching hires.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CoachingCarouselModal(
    league: LeagueState,
    onHireCoach: (teamId: String, candidate: CoachCandidate) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var tab by remember { mutableStateOf("HOT_SEAT") }
    val hotSeat = remember(league.teams, league.players) { CoachingMarketEngine.hotSeatTeams(league) }
    val candidates = remember(league.coachMarket, league.year, league.week) {
        CoachingMarketEngine.ensureCandidates(league)
    }
    var selectedTeamId by remember(hotSeat) { mutableStateOf(hotSeat.firstOrNull()?.team?.id) }
    val selectedTeam = league.teams.find { it.id == selectedTeamId }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = BroadcastSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .testTag("coaching_carousel_modal"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.Groups, contentDescription = "Coaching Carousel", tint = BroadcastSky)
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text("COACHING CAROUSEL", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        Text(
                            text = "League Cash: $${league.leagueCash}M • Target: ${selectedTeam?.abbreviation ?: "Select Team"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close Coaching Carousel", tint = TextSecondary)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = tab == "HOT_SEAT",
                    onClick = { tab = "HOT_SEAT" },
                    label = { Text("Hot Seat (${hotSeat.count { it.pressureScore >= 55 }})") },
                    modifier = Modifier.weight(1f).height(48.dp).testTag("coach_tab_hot_seat")
                )
                FilterChip(
                    selected = tab == "MARKET",
                    onClick = { tab = "MARKET" },
                    label = { Text("Hiring Market (${candidates.size})") },
                    modifier = Modifier.weight(1f).height(48.dp).testTag("coach_tab_market")
                )
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 260.dp, max = 460.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (tab == "HOT_SEAT") {
                    items(hotSeat, key = { it.team.id }) { row ->
                        val pressureColor = when {
                            row.pressureScore >= 65 -> BroadcastRed
                            row.pressureScore >= 40 -> BroadcastAmber
                            else -> BroadcastEmerald
                        }
                        val isTarget = row.team.id == selectedTeamId
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isTarget) BroadcastSurfaceElevated else BroadcastBg)
                                .border(
                                    1.dp,
                                    if (isTarget) BroadcastSky else pressureColor.copy(alpha = 0.5f),
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable {
                                    selectedTeamId = row.team.id
                                    tab = "MARKET"
                                }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            TeamLogo(team = row.team, size = 34.dp)
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "${row.team.city} ${row.team.name} • ${row.team.headCoach.name}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "${row.team.headCoach.scheme} • ${row.schemeFitLabel}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = BroadcastSky
                                )
                                Text(
                                    text = row.reason,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "${row.pressureScore}",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = pressureColor
                                )
                                Text("HEAT", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            }
                        }
                    }
                } else {
                    items(candidates, key = { it.id }) { cand ->
                        val affordable = league.leagueCash >= cand.buyoutMillions && selectedTeam != null
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(BroadcastBg)
                                .border(1.dp, BroadcastBorder, RoundedCornerShape(10.dp))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(cand.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                    Text(
                                        "${cand.scheme} • ${cand.specialty}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = BroadcastSky
                                    )
                                }
                                Surface(color = BroadcastAmberContainer, shape = RoundedCornerShape(6.dp)) {
                                    Text(
                                        text = "${cand.reputation} REP",
                                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                                        color = BroadcastAmber,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            Text(cand.expectedImpact, style = MaterialTheme.typography.labelSmall, color = BroadcastEmerald)
                            Button(
                                onClick = {
                                    val targetId = selectedTeam?.id ?: return@Button
                                    onHireCoach(targetId, cand)
                                },
                                enabled = affordable,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("hire_coach_${cand.id}"),
                                colors = ButtonDefaults.buttonColors(containerColor = BroadcastEmerald)
                            ) {
                                Text(
                                    text = if (selectedTeam != null) {
                                        "Hire for ${selectedTeam.abbreviation} (-$${cand.buyoutMillions}M)"
                                    } else {
                                        "Select a Team First"
                                    },
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}
