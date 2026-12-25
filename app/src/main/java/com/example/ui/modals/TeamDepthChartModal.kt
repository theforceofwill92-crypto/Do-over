package com.example.ui.modals

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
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
    onCallUpPlayer: (String) -> Unit = {},
    onOptionDownPlayer: (String) -> Unit = {},
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var tab by remember { mutableStateOf("MAJOR") } // "MAJOR" | "MINOR"
    val sportMeta = SportsConfig.sports[league.sport] ?: SportsConfig.sports.getValue("football")
    val liveTeam = league.teams.find { it.id == team.id } ?: team
    val majorPlayers = league.players.filter { it.teamId == liveTeam.id && it.rosterLevel != "MINOR" }
    val minorPlayers = league.players.filter { it.teamId == liveTeam.id && it.rosterLevel == "MINOR" }
        .sortedByDescending { it.rating }
    val injured = majorPlayers.filter { it.injuryWeeks > 0 || it.suspensionWeeks > 0 || it.bannedForLife }
    val activeByPos = majorPlayers
        .filter { it.injuryWeeks == 0 && it.suspensionWeeks == 0 && !it.bannedForLife }
        .groupBy { it.position }
    val aff = liveTeam.minorAffiliate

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
                    TeamLogo(team = liveTeam, size = 42.dp)
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("${liveTeam.city} ${liveTeam.name}", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        Text(
                            text = "${majorPlayers.size} Major • ${minorPlayers.size} Minor • ${league.freeAgents.size} FA Pool",
                            style = MaterialTheme.typography.labelSmall,
                            color = BroadcastSky
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close Depth Chart", tint = TextSecondary)
                }
            }

            // Tab Switcher: Major Roster | Minor Affiliate
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = tab == "MAJOR",
                    onClick = { tab = "MAJOR" },
                    label = { Text("Major Roster (${majorPlayers.size})") },
                    modifier = Modifier.weight(1f).height(48.dp).testTag("depth_tab_major")
                )
                FilterChip(
                    selected = tab == "MINOR",
                    onClick = { tab = "MINOR" },
                    label = { Text("Affiliate (${aff?.wins ?: 0}-${aff?.losses ?: 0})") },
                    modifier = Modifier.weight(1f).height(48.dp).testTag("depth_tab_affiliate")
                )
            }

            if (tab == "MAJOR") {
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
                    Text(liveTeam.ownerGroup.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Text(
                        text = "${liveTeam.ownerGroup.structure} • ${liveTeam.ownerGroup.personality} • Approval ${liveTeam.ownerGroup.individualApproval}%",
                        style = MaterialTheme.typography.bodySmall,
                        color = BroadcastSky
                    )
                }

                ArenaRaftersBannerStrip(team = liveTeam)

                OutlinedButton(
                    onClick = { onOpenTeamDossier(liveTeam) },
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Open Stadium, Naming Rights & Rebrand")
                }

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
                                text = "Vacant — checks Minor Affiliate first, then FA pool on next injury tick.",
                                style = MaterialTheme.typography.bodySmall,
                                color = BroadcastRed
                            )
                        } else {
                            group.forEachIndexed { idx, p ->
                                val roleLabel = if (idx == 0) "STARTER" else "BACKUP"
                                DepthRow(
                                    player = p,
                                    roleLabel = roleLabel,
                                    actionLabel = if (group.size > 1) "Option" else null,
                                    isCallUp = false,
                                    onAction = { onOptionDownPlayer(p.id) },
                                    onClick = { onOpenPlayer(p) }
                                )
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
            } else {
                // Developmental Minor League Affiliate Tab
                val isDevCoach = liveTeam.headCoach.scheme == "Player Developer"
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(BroadcastSurfaceElevated)
                        .border(1.dp, if (isDevCoach) BroadcastEmerald else BroadcastSky.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("DEVELOPMENTAL AFFILIATE", style = MaterialTheme.typography.labelSmall, color = BroadcastSky)
                    Text(
                        text = aff?.let { "${it.city} ${it.name}" } ?: "${liveTeam.city} Prospects",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                    Text(
                        text = "Season Record: ${aff?.wins ?: 0}–${aff?.losses ?: 0} • Coach: ${liveTeam.headCoach.name} (${liveTeam.headCoach.scheme})",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Text(
                        text = if (isDevCoach) {
                            "Player Developer boost active: 2x weekly prospect growth chance (age ≤ 24, up to 84 OVR)."
                        } else {
                            "Age ≤ 24 prospects grow steadily each week. Hire a Player Developer coach to double growth speed."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isDevCoach) BroadcastEmerald else BroadcastAmber
                    )
                }

                if (minorPlayers.isEmpty()) {
                    Text(
                        text = "No players currently assigned to the minor affiliate. Option a major-league backup down to develop them here.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        minorPlayers.forEach { p ->
                            DepthRow(
                                player = p,
                                roleLabel = "${p.position} • MIN",
                                actionLabel = "Call Up",
                                isCallUp = true,
                                onAction = { onCallUpPlayer(p.id) },
                                onClick = { onOpenPlayer(p) }
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun DepthRow(
    player: Player,
    roleLabel: String,
    actionLabel: String? = null,
    isCallUp: Boolean = false,
    onAction: () -> Unit = {},
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 52.dp)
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
                    color = when {
                        roleLabel == "STARTER" -> BroadcastEmerald
                        roleLabel == "BACKUP" || roleLabel.endsWith("MIN") -> BroadcastSky
                        else -> BroadcastRed
                    }
                )
                Text(player.name, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            }
            Text(
                text = "Age ${player.age} • ${player.rating} OVR • Morale ${player.morale}%${if (player.age <= 24 && player.rosterLevel == "MINOR") " • Dev+" else ""}",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
        }
        if (actionLabel != null) {
            TextButton(
                onClick = onAction,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .testTag(if (isCallUp) "call_up_${player.id}" else "option_down_${player.id}")
            ) {
                Icon(
                    imageVector = if (isCallUp) Icons.Filled.ArrowUpward else Icons.Filled.ArrowDownward,
                    contentDescription = if (isCallUp) "Call Up Player" else "Option Player Down",
                    tint = if (isCallUp) BroadcastEmerald else BroadcastAmber,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(2.dp))
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isCallUp) BroadcastEmerald else BroadcastAmber
                )
            }
        } else {
            Text("${player.rating} OVR", style = MaterialTheme.typography.titleSmall, color = BroadcastAmber)
        }
    }
}
