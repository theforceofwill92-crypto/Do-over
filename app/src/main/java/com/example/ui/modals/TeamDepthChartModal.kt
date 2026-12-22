package com.example.ui.modals

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import com.example.model.Team
import com.example.ui.components.TeamLogo
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeamDepthChartModal(
    team: Team,
    league: LeagueState,
    onOpenPlayer: (Player) -> Unit,
    onOpenTeamDossier: (Team) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val sportMeta = SportsConfig.sports[league.sport] ?: SportsConfig.sports.getValue("football")
    val clubPlayers = league.players.filter { it.teamId == team.id }
    val injured = clubPlayers.filter { it.injuryWeeks > 0 || it.suspensionWeeks > 0 || it.bannedForLife }
    val activeByPos = clubPlayers
        .filter { it.injuryWeeks == 0 && it.suspensionWeeks == 0 && !it.bannedForLife }
        .groupBy { it.position }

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
                    TeamLogo(team = team, size = 42.dp)
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("${team.city} ${team.name}", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        Text(
                            text = "DEPTH CHART & ROSTER • ${clubPlayers.size} Players (${league.freeAgents.size} FA Pool)",
                            style = MaterialTheme.typography.labelSmall,
                            color = BroadcastSky
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close Depth Chart", tint = TextSecondary)
                }
            }

            // Owner Group Profile Banner
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(BroadcastSurfaceElevated)
                    .border(1.dp, BroadcastBorder, RoundedCornerShape(10.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text("OWNERSHIP GROUP", style = MaterialTheme.typography.labelSmall, color = BroadcastAmber)
                Text(team.ownerGroup.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Text(
                    text = "${team.ownerGroup.structure} • ${team.ownerGroup.personality} • Approval ${team.ownerGroup.individualApproval}%",
                    style = MaterialTheme.typography.bodySmall,
                    color = BroadcastSky
                )
            }

            ArenaRaftersBannerStrip(team = team)

            OutlinedButton(
                onClick = { onOpenTeamDossier(team) },
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text("Open Stadium, Naming Rights & Rebrand")
            }

            // Position Groups
            sportMeta.positions.forEach { pos ->
                val group = activeByPos[pos].orEmpty().sortedByDescending { it.rating }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(BroadcastBg)
                        .border(1.dp, BroadcastBorder, RoundedCornerShape(10.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "$pos DEPTH (${group.size} Active)",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (group.isEmpty()) BroadcastRed else BroadcastAmber
                    )
                    if (group.isEmpty()) {
                        Text(
                            text = "Vacant — AI auto-signs best affordable FA on next injury tick.",
                            style = MaterialTheme.typography.bodySmall,
                            color = BroadcastRed
                        )
                    } else {
                        group.forEachIndexed { idx, p ->
                            val roleLabel = if (idx == 0) "STARTER" else "BACKUP"
                            DepthRow(player = p, roleLabel = roleLabel, onClick = { onOpenPlayer(p) })
                        }
                    }
                }
            }

            if (injured.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(BroadcastRedContainer.copy(alpha = 0.25f))
                        .border(1.dp, BroadcastRed, RoundedCornerShape(10.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("INJURED / SUSPENDED (${injured.size})", style = MaterialTheme.typography.labelMedium, color = BroadcastRed)
                    injured.forEach { p ->
                        val status = when {
                            p.bannedForLife -> "BANNED"
                            p.suspensionWeeks > 0 -> "SUSP ${p.suspensionWeeks}W"
                            else -> "INJ ${p.injuryWeeks}W"
                        }
                        DepthRow(player = p, roleLabel = status, onClick = { onOpenPlayer(p) })
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun DepthRow(player: Player, roleLabel: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(BroadcastSurface)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = roleLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (roleLabel == "STARTER") BroadcastEmerald else if (roleLabel == "BACKUP") BroadcastSky else BroadcastRed
                )
                Text(player.name, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            }
            Text(
                text = "Age ${player.age} • Morale ${player.morale}%${if (player.potwCount > 0) " • POTW x${player.potwCount}" else ""}",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
        }
        Text("${player.rating} OVR", style = MaterialTheme.typography.titleSmall, color = BroadcastAmber)
    }
}
