package com.example.ui.modals

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.engine.BoardLobbyAction
import com.example.engine.BoardroomEngine
import com.example.model.LeagueState
import com.example.model.Team
import com.example.ui.theme.*
import com.example.util.BroadcastCue
import com.example.util.BroadcastFeedback

@Composable
fun BoardOfGovernorsModal(
    league: LeagueState,
    onLobbyOwner: (teamId: String, action: BoardLobbyAction) -> Unit,
    onOpenTeam: (Team) -> Unit,
    onDismiss: () -> Unit
) {
    val view = LocalView.current
    var filter by remember { mutableStateOf("ALL") }
    val factions = remember(league.teams) { BoardroomEngine.factionBreakdown(league.teams) }
    val filteredTeams = remember(league.teams, filter) {
        if (filter == "ALL") league.teams.sortedBy { it.ownerGroup.individualApproval }
        else league.teams.filter { it.ownerGroup.personality == filter }.sortedBy { it.ownerGroup.individualApproval }
    }
    val previewProposal = league.activeRuleProposals.firstOrNull()
    val voteProjection = remember(league.teams, previewProposal) {
        previewProposal?.let { BoardroomEngine.projectVote(league, it) }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .background(BroadcastBg)
                .safeDrawingPadding(),
            color = BroadcastBg
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(BroadcastSurface)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Groups, contentDescription = "Board of Governors", tint = BroadcastSky, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("BOARDROOM & LOBBYING", style = MaterialTheme.typography.labelMedium, color = BroadcastSky)
                        }
                        Text("Board of Governors", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                        Text("Treasury: $${String.format("%.1f", league.leagueCash)}M • ${league.teams.size} Voting Seats", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_boardroom_button")) {
                        Icon(Icons.Filled.Close, contentDescription = "Close Boardroom", tint = TextSecondary)
                    }
                }

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Coalition summary strip
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(BroadcastSurface)
                                .border(1.dp, BroadcastBorder, RoundedCornerShape(12.dp))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("COALITION BLOCS", style = MaterialTheme.typography.labelSmall, color = BroadcastAmber)
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                factions.forEach { f ->
                                    val moodColor = when {
                                        f.avgApproval >= 70 -> BroadcastEmerald
                                        f.avgApproval >= 45 -> BroadcastAmber
                                        else -> BroadcastRed
                                    }
                                    Column(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(BroadcastSurfaceElevated)
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Text("${f.personality} (${f.count})", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                                        Text("Avg ${f.avgApproval}%", style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily), color = moodColor)
                                    }
                                }
                            }
                            if (previewProposal != null && voteProjection != null) {
                                HorizontalDivider(color = BroadcastBorder)
                                Text("NEXT VOTE: ${previewProposal.title}", style = MaterialTheme.typography.labelMedium, color = BroadcastSky)
                                Text(voteProjection.summary, style = MaterialTheme.typography.bodySmall, color = if (voteProjection.passed) BroadcastEmerald else BroadcastRed)
                            }
                        }
                    }

                    // Personality filter chips
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val options = listOf("ALL") + factions.map { it.personality }
                            options.forEach { label ->
                                FilterChip(
                                    selected = filter == label,
                                    onClick = { filter = label },
                                    label = { Text(if (label == "ALL") "All Owners" else label) },
                                    modifier = Modifier.height(48.dp)
                                )
                            }
                        }
                    }

                    items(filteredTeams, key = { it.id }) { team ->
                        OwnerLobbyCard(
                            league = league,
                            team = team,
                            onLobby = { action ->
                                BroadcastFeedback.trigger(view, BroadcastCue.GAVEL, league.soundEffectsEnabled, league.hapticsEnabled)
                                onLobbyOwner(team.id, action)
                            },
                            onInspect = { onOpenTeam(team) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OwnerLobbyCard(
    league: LeagueState,
    team: Team,
    onLobby: (BoardLobbyAction) -> Unit,
    onInspect: () -> Unit
) {
    val approval = team.ownerGroup.individualApproval
    val tint = when {
        approval >= 70 -> BroadcastEmerald
        approval >= 45 -> BroadcastAmber
        else -> BroadcastRed
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(BroadcastSurface)
            .border(1.dp, BroadcastBorder, RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("${team.city} ${team.name} (${team.abbreviation})", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Text("${team.ownerGroup.name} • ${team.ownerGroup.personality}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
            TextButton(onClick = onInspect, modifier = Modifier.height(48.dp)) {
                Text("$approval%", style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily), color = tint)
            }
        }
        LinearProgressIndicator(
            progress = { approval / 100f },
            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp)),
            color = tint,
            trackColor = BroadcastSurfaceElevated
        )
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            BoardLobbyAction.entries.forEach { action ->
                val enabled = BoardroomEngine.canLobby(league, team.id, action)
                OutlinedButton(
                    onClick = { onLobby(action) },
                    enabled = enabled,
                    modifier = Modifier.height(48.dp).testTag("lobby_${team.id}_${action.key}"),
                    contentPadding = PaddingValues(horizontal = 10.dp)
                ) {
                    Text(
                        text = if (action.costMillions > 0) "${action.label} ($${action.costMillions}M)" else action.label,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }
    }
}
