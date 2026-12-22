package com.example.ui.modals

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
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
import com.example.model.displayNameWithNickname
import com.example.ui.components.TeamLogo
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerDetailModal(
    player: Player,
    league: LeagueState,
    onInterveneFlightRisk: (String) -> Unit,
    onUpdatePlayerNickname: (String, String) -> Unit = { _, _ -> },
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val team = league.teams.find { it.id == player.teamId }
    val sportMeta = SportsConfig.sports[league.sport] ?: SportsConfig.sports.getValue("football")
    val isPoached = player.id in league.rivalLeague.poachedPlayers
    var editingNickname by remember(player.id) { mutableStateOf(false) }
    var nicknameInput by remember(player.id, player.nickname) { mutableStateOf(player.nickname.orEmpty()) }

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
                        val jerseyTag = if (player.jerseyNumber in 0..99) " • #${player.jerseyNumber}" else ""
                        Text(
                            text = if (isPoached) "DEFECTED TO ${league.rivalLeague.name.uppercase()} • ${player.position}$jerseyTag" else "${team?.city ?: ""} ${team?.name ?: "Free Agent"} • ${player.position}$jerseyTag",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isPoached) BroadcastRed else BroadcastAmber
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = player.displayNameWithNickname(),
                                style = MaterialTheme.typography.headlineMedium,
                                color = TextPrimary,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            IconButton(
                                onClick = { editingNickname = !editingNickname },
                                modifier = Modifier.testTag("edit_player_nickname_btn")
                            ) {
                                Icon(
                                    Icons.Filled.Edit,
                                    contentDescription = "Edit Player Nickname",
                                    tint = BroadcastAmber
                                )
                            }
                        }
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close Player Career Card", tint = TextSecondary)
                }
            }

            if (editingNickname) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = nicknameInput,
                        onValueChange = { nicknameInput = it },
                        label = { Text("Nickname (e.g., The Freak, Primetime)") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("player_nickname_input")
                    )
                    Button(
                        onClick = {
                            onUpdatePlayerNickname(player.id, nicknameInput.trim())
                            editingNickname = false
                        },
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("save_player_nickname_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = BroadcastEmerald, contentColor = BroadcastBg)
                    ) {
                        Text("Save")
                    }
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
                val ageStage = when {
                    player.age <= 23 -> "Growth Phase (19–23)"
                    player.age <= 29 -> "Prime Peak (24–29)"
                    else -> "Veteran Decline (30+)"
                }
                Text("Archetype: ${player.archetype} ${if (player.isGenerational) "• WONDERKID / GENERATIONAL" else ""}", style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
                Text("Drafted: ${player.draftYear} (Pick #${player.draftPick}) • $ageStage", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                Text(
                    text = "Current Season: ${player.currentPrimaryStat} ${sportMeta.leaderLabel1} • ${player.currentSecondaryStat} ${sportMeta.leaderLabel2} • ${player.currentTertiaryStat} ${sportMeta.leaderLabel3}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = BroadcastEmerald
                )
                if (player.grievanceTag != null) {
                    Text("Active Grievance: ${player.grievanceTag}", style = MaterialTheme.typography.labelSmall, color = BroadcastSky)
                }
                if (league.hallOfFame.any { it.playerId == player.id }) {
                    val hofEntry = league.hallOfFame.first { it.playerId == player.id }
                    Text(
                        text = "🏛️ HALL OF FAMER — Class of ${hofEntry.inductedYear} (${hofEntry.votePercent}%)",
                        style = MaterialTheme.typography.labelMedium,
                        color = BroadcastAmber
                    )
                }
                if (player.potwCount > 0) {
                    Text("AWARDS: Player of the Week ×${player.potwCount} (POTW)", style = MaterialTheme.typography.labelSmall, color = BroadcastAmber)
                }
                if (player.pedTainted) {
                    Text("INTEGRITY FLAG: [TAINTED*] PED Audit — Single-season record voided.", style = MaterialTheme.typography.labelSmall, color = BroadcastRed)
                }
                if (player.bannedForLife) {
                    Text("STATUS: BANNED FOR LIFE", style = MaterialTheme.typography.labelSmall, color = BroadcastRed)
                } else if (player.suspensionWeeks > 0) {
                    Text("SUSPENDED: Out ${player.suspensionWeeks} game${if (player.suspensionWeeks == 1) "" else "s"} (Discipline Desk)", style = MaterialTheme.typography.labelSmall, color = BroadcastRed)
                } else if (player.injuryWeeks > 0) {
                    Text("INJURED: Out ${player.injuryWeeks} weeks (Career injuries: ${player.careerInjuries})", style = MaterialTheme.typography.labelSmall, color = BroadcastAmber)
                }
            }

            if (player.flightRiskWeeks > 0 && !isPoached && league.rivalLeague.isActive) {
                Button(
                    onClick = { onInterveneFlightRisk(player.id) },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BroadcastRed, contentColor = TextPrimary)
                ) {
                    Text("FLIGHT RISK ALERT: Intervene Retention (-$8M)")
                }
            }

            if (player.milestones.isNotEmpty()) {
                Text("CAREER MILESTONES", style = MaterialTheme.typography.labelMedium, color = BroadcastAmber)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    player.milestones.forEach { m ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(BroadcastSurfaceElevated)
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text("★ $m", style = MaterialTheme.typography.bodyMedium, color = BroadcastEmerald)
                        }
                    }
                }
            }

            if (player.seasonLogs.isNotEmpty()) {
                Text("CAREER SEASON LOGS", style = MaterialTheme.typography.labelMedium, color = BroadcastSky)
                player.seasonLogs.reversed().forEach { log ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(BroadcastSurfaceElevated)
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val taintedTag = if (log.isTainted) " [TAINTED*]" else ""
                        Text(
                            "${log.year} (${log.teamAbbr}) • ${log.gamesPlayed} GP$taintedTag",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (log.isTainted) BroadcastRed else TextPrimary
                        )
                        Text(
                            "${log.primaryStat} ${sportMeta.leaderLabel1} • ${log.secondaryStat} ${sportMeta.leaderLabel2}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (log.isTainted) BroadcastRed else BroadcastAmber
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
