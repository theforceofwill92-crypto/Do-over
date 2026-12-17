package com.example.ui.modals

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.model.LeagueState
import com.example.model.ScheduledGame
import com.example.model.SportsConfig
import com.example.ui.components.ScrollableStatsTable
import com.example.ui.components.StickyTableRow
import com.example.ui.components.TableColumn
import com.example.ui.components.TeamLogo
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BoxScoreModal(
    game: ScheduledGame,
    league: LeagueState,
    onDismiss: () -> Unit
) {
    val box = game.boxScore ?: return
    val home = league.teams.find { it.id == game.homeId }
    val away = league.teams.find { it.id == game.awayId }
    val sportMeta = SportsConfig.sports[league.sport] ?: SportsConfig.sports.getValue("football")
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var teamFilter by remember { mutableStateOf("ALL") } // "ALL" | "AWAY" | "HOME"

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
                Column(modifier = Modifier.weight(1f)) {
                    val slotLabel = SportsConfig.formatBroadcastSlot(game.broadcastSlot)
                    val prefix = game.playoffRoundLabel ?: game.holidayTag ?: "WEEK ${box.week}"
                    Text(
                        text = "$prefix • $slotLabel",
                        style = MaterialTheme.typography.labelMedium,
                        color = BroadcastAmber
                    )
                    Text(
                        text = "${away?.city ?: "Away"} @ ${home?.city ?: "Home"}",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close Box Score", tint = TextSecondary)
                }
            }

            // Scoreboard Banner
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(BroadcastSurfaceElevated)
                    .border(1.dp, BroadcastBorder, RoundedCornerShape(10.dp))
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (away != null) {
                        TeamLogo(team = away, size = 36.dp)
                        Spacer(Modifier.height(4.dp))
                    }
                    Text(away?.abbreviation ?: "AWY", style = MaterialTheme.typography.titleMedium, color = TextSecondary)
                    Text(box.awayScore.toString(), style = MaterialTheme.typography.displaySmall, color = TextPrimary)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("FINAL", style = MaterialTheme.typography.labelSmall, color = BroadcastAmber)
                    if (box.shootoutWinnerId != null) {
                        Text("ET / PK", style = MaterialTheme.typography.labelSmall, color = BroadcastSky)
                    } else if (box.periodSplits.size > sportMeta.periodHeaders.size) {
                        Text(sportMeta.overtimeLabel, style = MaterialTheme.typography.labelSmall, color = BroadcastSky)
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (home != null) {
                        TeamLogo(team = home, size = 36.dp)
                        Spacer(Modifier.height(4.dp))
                    }
                    Text(home?.abbreviation ?: "HOM", style = MaterialTheme.typography.titleMedium, color = TextSecondary)
                    Text(box.homeScore.toString(), style = MaterialTheme.typography.displaySmall, color = TextPrimary)
                }
            }

            if (box.penaltySummary != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(BroadcastSky.copy(alpha = 0.14f))
                        .border(1.dp, BroadcastSky.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = box.penaltySummary,
                        style = MaterialTheme.typography.titleMedium,
                        color = BroadcastSky
                    )
                }
            }

            if (!box.scandalAnomalyNote.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(BroadcastRed.copy(alpha = 0.14f))
                        .border(1.dp, BroadcastRed, RoundedCornerShape(8.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = box.scandalAnomalyNote,
                        style = MaterialTheme.typography.bodyMedium,
                        color = BroadcastRed
                    )
                }
            }

            // Period Splits Table
            if (box.periodSplits.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(BroadcastBg)
                        .border(1.dp, BroadcastBorder, RoundedCornerShape(10.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("TEAM", style = MaterialTheme.typography.labelSmall, color = TextMuted, modifier = Modifier.weight(1.3f))
                        box.periodSplits.forEach { sp ->
                            Text(
                                text = sp.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Text("T", style = MaterialTheme.typography.labelSmall, color = BroadcastAmber, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                    }
                    HorizontalDivider(color = BroadcastBorder)
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(away?.abbreviation ?: "AWY", style = MaterialTheme.typography.titleMedium, color = TextPrimary, modifier = Modifier.weight(1.3f))
                        box.periodSplits.forEach { sp ->
                            Text(
                                text = sp.awayScore.toString(),
                                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFamily),
                                color = TextSecondary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Text(
                            text = box.awayScore.toString(),
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                            color = TextPrimary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(home?.abbreviation ?: "HOM", style = MaterialTheme.typography.titleMedium, color = TextPrimary, modifier = Modifier.weight(1.3f))
                        box.periodSplits.forEach { sp ->
                            Text(
                                text = sp.homeScore.toString(),
                                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFamily),
                                color = TextSecondary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Text(
                            text = box.homeScore.toString(),
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                            color = TextPrimary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // MVP Badge, Attendance & Conference Rule Info
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(BroadcastBg)
                    .border(1.dp, BroadcastEmerald.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = BroadcastAmber, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "MVP: ${box.mvpName} (${box.mvpSummary})",
                        style = MaterialTheme.typography.titleMedium,
                        color = BroadcastEmerald
                    )
                }
                Text(
                    text = "Attendance: ${box.attendance} • TV Viewers: ${box.tvViewersMillions}M (${SportsConfig.formatBroadcastSlot(game.broadcastSlot)})",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                if (box.homeConferenceRulesApplied.isNotEmpty()) {
                    Text(
                        text = "${home?.conferenceId ?: "Home"} Conf Rules: ${box.homeConferenceRulesApplied.joinToString(", ") { it.replace("_", " ") }}",
                        style = MaterialTheme.typography.labelSmall,
                        color = BroadcastSky
                    )
                }
                if (box.recordNote != null) {
                    Text(
                        text = box.recordNote,
                        style = MaterialTheme.typography.labelSmall,
                        color = BroadcastAmber
                    )
                }
            }

            // Team Filter Chips for Sticky Player Stats
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    "ALL" to "All Players",
                    "AWAY" to (away?.abbreviation ?: "Away"),
                    "HOME" to (home?.abbreviation ?: "Home")
                ).forEach { (id, label) ->
                    FilterChip(
                        selected = teamFilter == id,
                        onClick = { teamFilter = id },
                        label = { Text(label) },
                        modifier = Modifier.height(48.dp)
                    )
                }
            }

            val filteredStats = remember(box.playerStats, teamFilter, home?.id, away?.id) {
                when (teamFilter) {
                    "AWAY" -> box.playerStats.filter { it.teamId == away?.id }
                    "HOME" -> box.playerStats.filter { it.teamId == home?.id }
                    else -> box.playerStats
                }
            }

            val cols = sportMeta.statHeaders.map { h -> TableColumn(h, 48.dp) } + listOf(TableColumn("GRD", 52.dp))
            val rows = filteredStats.map { st ->
                val t = if (st.teamId == home?.id) home else away
                val mvpPrefix = if (st.playerId == box.mvpPlayerId) "★ " else ""
                val statValues = listOf(st.stat1, st.stat2, st.stat3, st.stat4, st.stat5, st.stat6, st.stat7)
                    .take(sportMeta.statHeaders.size)
                    .map { it.toString() }
                StickyTableRow(
                    id = st.playerId,
                    stickyTitle = "$mvpPrefix${st.playerName}",
                    stickySubtitle = "${t?.abbreviation ?: ""} • ${st.position}",
                    team = t,
                    badgeColor = t?.let { Color(it.branding.primaryColor) },
                    cells = statValues + listOf(st.gameGrade.toString()),
                    highlight = st.playerId == box.mvpPlayerId
                )
            }

            ScrollableStatsTable(
                stickyHeader = "PLAYER",
                stickyWidth = 144.dp,
                columns = cols,
                rows = rows
            )

            Spacer(Modifier.height(16.dp))
        }
    }
}
