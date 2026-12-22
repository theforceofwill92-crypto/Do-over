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
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.LeagueState
import com.example.model.RivalryRecord
import com.example.model.Team
import com.example.ui.theme.*

@Composable
fun RivalriesModal(
    league: LeagueState,
    onOpenTeam: (Team) -> Unit,
    onDismiss: () -> Unit
) {
    val rivalries = league.rivalries.sortedByDescending { it.heat }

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
                            Icon(Icons.Filled.LocalFireDepartment, contentDescription = "League Rivalries", tint = BroadcastRed, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("HEATED REMATCH TRACKER", style = MaterialTheme.typography.labelMedium, color = BroadcastRed)
                        }
                        Text("Rivalries & Storylines", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                        Text("High-heat matchups gain +8 to +16 broadcast hype", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_rivalries_button")) {
                        Icon(Icons.Filled.Close, contentDescription = "Close Rivalries", tint = TextSecondary)
                    }
                }

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (rivalries.isEmpty()) {
                        item {
                            Text(
                                "Simulate a few divisional or playoff clashes to ignite heated league rivalries.",
                                color = TextSecondary,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    } else {
                        items(rivalries, key = { it.id }) { riv ->
                            RivalryCard(
                                rivalry = riv,
                                teamA = league.teams.find { it.id == riv.teamAId },
                                teamB = league.teams.find { it.id == riv.teamBId },
                                onOpenTeam = onOpenTeam
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RivalryCard(
    rivalry: RivalryRecord,
    teamA: Team?,
    teamB: Team?,
    onOpenTeam: (Team) -> Unit
) {
    val heatColor = when {
        rivalry.heat >= 80 -> BroadcastRed
        rivalry.heat >= 55 -> BroadcastAmber
        else -> BroadcastSky
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(BroadcastSurface)
            .border(1.dp, heatColor.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(rivalry.label.uppercase(), style = MaterialTheme.typography.labelSmall, color = heatColor)
            Text("HEAT ${rivalry.heat}/100", style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily), color = heatColor)
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${rivalry.teamAAbbr} (${rivalry.teamAWins})",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .clickable(enabled = teamA != null) { teamA?.let(onOpenTeam) }
                    .wrapContentHeight(Alignment.CenterVertically)
            )
            Text("VS", style = MaterialTheme.typography.labelMedium, color = TextMuted)
            Text(
                text = "(${rivalry.teamBWins}) ${rivalry.teamBAbbr}",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .clickable(enabled = teamB != null) { teamB?.let(onOpenTeam) }
                    .wrapContentHeight(Alignment.CenterVertically)
            )
        }
        LinearProgressIndicator(
            progress = { rivalry.heat / 100f },
            modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
            color = heatColor,
            trackColor = BroadcastSurfaceElevated
        )
        Text(rivalry.storylineNote, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        if (rivalry.lastScoreSummary.isNotBlank()) {
            Text(
                text = "Last: ${rivalry.lastScoreSummary} • ${rivalry.playoffMeetings} playoff mtg(s)",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                color = TextMuted
            )
        }
    }
}
