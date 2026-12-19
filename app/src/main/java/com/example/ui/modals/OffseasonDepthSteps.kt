package com.example.ui.modals

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.OwnerProfiles
import com.example.data.RulesPool
import com.example.model.LeagueState
import com.example.model.RuleProposal
import com.example.ui.theme.*

@Composable
fun OffseasonStep7RulesVoting(
    league: LeagueState,
    onVoteCommitteeRule: (RuleProposal) -> Unit
) {
    val slate = remember(league.sport, league.activeRuleProposals) {
        league.activeRuleProposals.ifEmpty { RulesPool.getCommitteeSlate(league.sport) }
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "RULES COMMITTEE (2 GENERAL + 3 ${league.sport.uppercase()})",
            style = MaterialTheme.typography.labelMedium,
            color = BroadcastSky
        )
        slate.forEach { prop ->
            val tally = remember(league.teams, prop.id) {
                OwnerProfiles.tallyRuleVote(league.teams, prop)
            }
            val alreadyPassed = prop.id in league.alignment.leagueRules
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(BroadcastBg)
                    .border(
                        1.dp,
                        if (alreadyPassed) BroadcastEmerald else BroadcastBorder,
                        RoundedCornerShape(10.dp)
                    )
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (prop.scope == "general") "GENERAL RULE" else "${league.sport.uppercase()} RULE",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (prop.scope == "general") BroadcastSky else BroadcastAmber
                    )
                    Text(
                        text = tally.summary,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (tally.passed) BroadcastEmerald else BroadcastRed
                    )
                }
                Text(prop.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Text(prop.description, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                Button(
                    onClick = { onVoteCommitteeRule(prop) },
                    enabled = !alreadyPassed,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (alreadyPassed) BroadcastEmerald else if (tally.passed) BroadcastAmber else BroadcastSurfaceElevated,
                        contentColor = if (alreadyPassed || tally.passed) BroadcastBg else TextPrimary
                    )
                ) {
                    Text(
                        if (alreadyPassed) "ENACTED ✓" else "Call Owner Vote (${tally.yesVotes}-${tally.noVotes})",
                        style = MaterialTheme.typography.titleSmall
                    )
                }
            }
        }
    }
}

@Composable
fun OffseasonStep10ScoutingBoard(league: LeagueState) {
    var expandedId by remember { mutableStateOf<String?>(null) }
    val prospects = league.draftProspects
    if (prospects.isEmpty()) return

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "${league.year + 1} DRAFT SCOUTING REPORTS (TAP TO INSPECT)",
            style = MaterialTheme.typography.labelMedium,
            color = BroadcastAmber
        )
        prospects.take(6).forEach { prospect ->
            val report = league.scoutingReports[prospect.id]
            val expanded = expandedId == prospect.id
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(BroadcastBg)
                    .border(
                        1.dp,
                        if (prospect.isGenerational) BroadcastAmber else BroadcastBorder,
                        RoundedCornerShape(10.dp)
                    )
                    .clickable { expandedId = if (expanded) null else prospect.id }
                    .padding(10.dp)
                    .testTag("scouting_card_${prospect.id}"),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "#${report?.projectedPick ?: prospect.draftPick} ${prospect.name} (${prospect.position})",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary
                        )
                        Text(
                            text = "Age ${prospect.age} • ${prospect.rating} OVR • ${report?.potentialGrade ?: "B"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (prospect.isGenerational) BroadcastAmber else BroadcastSky
                        )
                    }
                    Text(
                        text = if (expanded) "HIDE ▲" else "SCOUT ▼",
                        style = MaterialTheme.typography.labelSmall,
                        color = BroadcastEmerald
                    )
                }
                if (expanded && report != null) {
                    HorizontalDivider(color = BroadcastBorder)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        report.measurables.forEach { m ->
                            Column(modifier = Modifier.weight(1f)) {
                                Text(m.label, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                Text(m.value, style = MaterialTheme.typography.titleSmall, color = BroadcastAmber)
                            }
                        }
                    }
                    Text("Pro Comp: ${report.proComparison}", style = MaterialTheme.typography.bodySmall, color = BroadcastSky)
                    Text("Strength: ${report.strength}", style = MaterialTheme.typography.bodySmall, color = BroadcastEmerald)
                    Text("Red Flag: ${report.redFlag}", style = MaterialTheme.typography.bodySmall, color = BroadcastRed)
                }
            }
        }
    }
}
