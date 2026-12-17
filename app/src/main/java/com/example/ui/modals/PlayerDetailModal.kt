package com.example.ui.modals

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.example.model.LeagueState
import com.example.model.Player
import com.example.model.SportsConfig
import com.example.ui.components.TeamLogo
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerDetailModal(
    player: Player,
    league: LeagueState,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val team = league.teams.find { it.id == player.teamId }
    val sportMeta = SportsConfig.sports[league.sport] ?: SportsConfig.sports.getValue("football")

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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    if (team != null) {
                        TeamLogo(team = team, size = 38.dp)
                        Spacer(Modifier.width(10.dp))
                    }
                    Column {
                        Text(
                            text = "${team?.city ?: ""} ${team?.name ?: "Free Agent"} • ${player.position}",
                            style = MaterialTheme.typography.labelMedium,
                            color = BroadcastAmber
                        )
                        Text(player.name, style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close Player Card", tint = TextSecondary)
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(BroadcastSurfaceElevated)
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                StatPill("OVR", player.rating.toString())
                StatPill("AGE", player.age.toString())
                StatPill("USAGE", "${player.usageRate}%")
                StatPill("MORALE", "${player.morale}%")
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(BroadcastBg)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text("Archetype: ${player.archetype} ${if (player.isGenerational) "(Generational)" else ""}", style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
                Text("Drafted: ${player.draftYear} (Pick #${player.draftPick})", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                Text(
                    text = "Current Season: ${player.currentPrimaryStat} ${sportMeta.leaderLabel1} • ${player.currentSecondaryStat} ${sportMeta.leaderLabel2} • ${player.currentTertiaryStat} ${sportMeta.leaderLabel3}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = BroadcastEmerald
                )
                if (player.grievanceTag != null) {
                    Text("Active Grievance: ${player.grievanceTag}", style = MaterialTheme.typography.labelSmall, color = BroadcastSky)
                }
                if (player.bannedForLife) {
                    Text("STATUS: BANNED FOR LIFE", style = MaterialTheme.typography.labelSmall, color = BroadcastRed)
                } else if (player.injuryWeeks > 0) {
                    Text("INJURED: Out ${player.injuryWeeks} weeks (Career injuries: ${player.careerInjuries})", style = MaterialTheme.typography.labelSmall, color = BroadcastAmber)
                }
            }

            if (player.seasonLogs.isNotEmpty()) {
                Text("CAREER LOGS", style = MaterialTheme.typography.labelMedium, color = BroadcastSky)
                player.seasonLogs.reversed().forEach { log ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(BroadcastSurfaceElevated)
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("${log.year} (${log.teamAbbr}) • ${log.gamesPlayed} GP", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                        Text(
                            "${log.primaryStat} ${sportMeta.leaderLabel1} • ${log.secondaryStat} ${sportMeta.leaderLabel2}",
                            style = MaterialTheme.typography.labelSmall,
                            color = BroadcastAmber
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun StatPill(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = TextMuted)
        Text(value, style = MaterialTheme.typography.titleLarge, color = BroadcastAmber)
    }
}
