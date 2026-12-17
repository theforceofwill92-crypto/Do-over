package com.example.ui.modals

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.LeagueState
import com.example.model.SportsConfig
import com.example.ui.components.TeamLogo
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleCustomizerModal(
    league: LeagueState,
    onSwapByes: (teamAId: String, teamBId: String) -> Unit,
    onLockMatchup: (week: Int, homeId: String, awayId: String, holidayTag: String) -> Unit,
    onUnlockMatchup: (specId: String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val sportMeta = SportsConfig.sports[league.sport] ?: SportsConfig.sports.getValue("football")
    val totalWeeks = SportsConfig.totalRegularWeeks(league.sport, league.alignment.byeWeeksPerTeam)
    val teams = league.teams

    val teamByeWeekMap = remember(league.schedule, teams, totalWeeks) {
        teams.associate { t ->
            val byes = (1..totalWeeks).filter { wk ->
                league.schedule.none { it.week == wk && (it.homeId == t.id || it.awayId == t.id) }
            }
            t.id to byes
        }
    }

    var swapTeamA by remember(teams) { mutableStateOf(teams.getOrNull(0)?.id ?: "") }
    var swapTeamB by remember(teams) { mutableStateOf(teams.getOrNull(1)?.id ?: "") }

    var lockWeek by remember { mutableIntStateOf(1) }
    var lockHomeId by remember(teams) { mutableStateOf(teams.getOrNull(0)?.id ?: "") }
    var lockAwayId by remember(teams) { mutableStateOf(teams.getOrNull(1)?.id ?: "") }
    val holidayTags = listOf("Season Opener", "Holiday Showcase", "Rivalry Prime", "International Classic")
    var selectedTag by remember { mutableStateOf(holidayTags.first()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = BroadcastSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("PRE-SEASON SCHEDULE CUSTOMIZER", style = MaterialTheme.typography.labelMedium, color = BroadcastAmber)
                    Text("${sportMeta.gamesPerTeam} Games + ${league.alignment.byeWeeksPerTeam} Bye (${totalWeeks} Weeks)", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close Customizer", tint = TextSecondary)
                }
            }

            // Section 1: Swap Byes
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(BroadcastBg)
                    .border(1.dp, BroadcastBorder, RoundedCornerShape(10.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.SwapHoriz, contentDescription = null, tint = BroadcastSky)
                    Spacer(Modifier.width(6.dp))
                    Text("SWAP BYE WEEKS", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                }
                Text(
                    text = "Select two franchises to trade bye weeks while keeping stadium co-tenants and game counts valid.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )

                Text("TEAM A", style = MaterialTheme.typography.labelSmall, color = BroadcastSky)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    teams.forEach { t ->
                        val byes = teamByeWeekMap[t.id].orEmpty().joinToString(",") { "W$it" }.ifEmpty { "None" }
                        FilterChip(
                            selected = swapTeamA == t.id,
                            onClick = { swapTeamA = t.id },
                            leadingIcon = { TeamLogo(team = t, size = 20.dp) },
                            label = { Text("${t.abbreviation} ($byes)") },
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }

                Text("TEAM B", style = MaterialTheme.typography.labelSmall, color = BroadcastAmber)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    teams.forEach { t ->
                        val byes = teamByeWeekMap[t.id].orEmpty().joinToString(",") { "W$it" }.ifEmpty { "None" }
                        FilterChip(
                            selected = swapTeamB == t.id,
                            onClick = { swapTeamB = t.id },
                            leadingIcon = { TeamLogo(team = t, size = 20.dp) },
                            label = { Text("${t.abbreviation} ($byes)") },
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }

                val canSwap = swapTeamA.isNotBlank() && swapTeamB.isNotBlank() && swapTeamA != swapTeamB && league.alignment.byeWeeksPerTeam > 0
                Button(
                    onClick = { onSwapByes(swapTeamA, swapTeamB) },
                    enabled = canSwap,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("swap_byes_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = BroadcastSky, contentColor = BroadcastBg)
                ) {
                    Text("Swap Bye Weeks")
                }
            }

            // Section 2: Lock up to 3 Holiday / Prime-Time Matchups
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(BroadcastBg)
                    .border(1.dp, BroadcastBorder, RoundedCornerShape(10.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Lock, contentDescription = null, tint = BroadcastAmber)
                    Spacer(Modifier.width(6.dp))
                    Text("LOCK HOLIDAY / PRIME MATCHUPS (${league.alignment.lockedMatchups.size}/3)", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                }

                if (league.alignment.lockedMatchups.isNotEmpty()) {
                    league.alignment.lockedMatchups.forEach { spec ->
                        val home = teams.find { it.id == spec.homeId }
                        val away = teams.find { it.id == spec.awayId }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(BroadcastSurfaceElevated)
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("WK ${spec.week}: ${away?.abbreviation ?: "AWY"} @ ${home?.abbreviation ?: "HOM"}", style = MaterialTheme.typography.titleMedium, color = BroadcastAmber)
                                Text(spec.holidayTag, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            }
                            IconButton(onClick = { onUnlockMatchup(spec.id) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Unlock Matchup", tint = BroadcastRed)
                            }
                        }
                    }
                }

                if (league.alignment.lockedMatchups.size < 3) {
                    Text("TARGET WEEK", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        (1..totalWeeks).forEach { wk ->
                            FilterChip(
                                selected = lockWeek == wk,
                                onClick = { lockWeek = wk },
                                label = { Text("W$wk") },
                                modifier = Modifier.height(48.dp)
                            )
                        }
                    }

                    Text("HOME CLUB", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        teams.forEach { t ->
                            FilterChip(
                                selected = lockHomeId == t.id,
                                onClick = { lockHomeId = t.id },
                                leadingIcon = { TeamLogo(team = t, size = 20.dp) },
                                label = { Text(t.abbreviation) },
                                modifier = Modifier.height(48.dp)
                            )
                        }
                    }

                    Text("AWAY CLUB", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        teams.forEach { t ->
                            FilterChip(
                                selected = lockAwayId == t.id,
                                onClick = { lockAwayId = t.id },
                                leadingIcon = { TeamLogo(team = t, size = 20.dp) },
                                label = { Text(t.abbreviation) },
                                modifier = Modifier.height(48.dp)
                            )
                        }
                    }

                    Text("HOLIDAY / SHOWCASE TAG", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        holidayTags.forEach { tag ->
                            FilterChip(
                                selected = selectedTag == tag,
                                onClick = { selectedTag = tag },
                                label = { Text(tag) },
                                modifier = Modifier.height(48.dp)
                            )
                        }
                    }

                    Button(
                        onClick = { onLockMatchup(lockWeek, lockHomeId, lockAwayId, selectedTag) },
                        enabled = lockHomeId.isNotBlank() && lockAwayId.isNotBlank() && lockHomeId != lockAwayId,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("lock_matchup_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = BroadcastAmber, contentColor = BroadcastBg)
                    ) {
                        Text("Lock Prime-Time Matchup")
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}
