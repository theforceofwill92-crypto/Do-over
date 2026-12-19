package com.example.ui.modals

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.LeagueState
import com.example.model.TradeProposal
import com.example.ui.components.TeamLogo
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TradeWireModal(
    league: LeagueState,
    onApproveTrade: (String) -> Unit,
    onVetoTrade: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var tab by remember { mutableStateOf("PROPOSALS") } // "PROPOSALS" | "RUMORS"

    val pending = league.tradeProposals.filter { it.status == "PENDING" }
    val resolved = league.tradeProposals.filter { it.status != "PENDING" }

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
                    Icon(Icons.Filled.SwapHoriz, contentDescription = null, tint = BroadcastAmber)
                    Spacer(Modifier.width(8.dp))
                    Column {
                        val deadlineWk = com.example.engine.TradeEngine.tradeDeadlineWeek(league)
                        val wksLeft = com.example.engine.TradeEngine.weeksUntilDeadline(league)
                        val deadPassed = com.example.engine.TradeEngine.isDeadlinePassed(league)
                        Text("TRADE WIRE & RUMOR MILL", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        Text(
                            text = if (deadPassed) {
                                "🔒 Trade Deadline Passed (Wk $deadlineWk) • ${league.completedTradesCount} completed"
                            } else {
                                "⏳ Deadline: $wksLeft Wk${if (wksLeft == 1) "" else "s"} Left (Wk $deadlineWk) • ${pending.size} pending"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (deadPassed) BroadcastRed else if (wksLeft <= 2) BroadcastAmber else BroadcastSky
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close Trade Wire", tint = TextSecondary)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = tab == "PROPOSALS",
                    onClick = { tab = "PROPOSALS" },
                    label = { Text("GM Proposals (${pending.size})") },
                    modifier = Modifier.weight(1f).height(48.dp)
                )
                FilterChip(
                    selected = tab == "RUMORS",
                    onClick = { tab = "RUMORS" },
                    label = { Text("Trade Demands (${league.tradeRumors.size})") },
                    modifier = Modifier.weight(1f).height(48.dp)
                )
            }

            if (tab == "PROPOSALS") {
                if (league.tradeProposals.isEmpty()) {
                    Text(
                        text = "No GM trade proposals on the desk yet. Sim into mid-season (Week 3+) as contenders bid for unhappy veterans.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextSecondary,
                        modifier = Modifier.padding(12.dp)
                    )
                } else {
                    pending.forEach { proposal ->
                        TradeProposalCard(
                            proposal = proposal,
                            league = league,
                            onApprove = { onApproveTrade(proposal.id) },
                            onVeto = { onVetoTrade(proposal.id) }
                        )
                    }
                    if (resolved.isNotEmpty()) {
                        Text("RECENT TRANSACTION LOG", style = MaterialTheme.typography.labelMedium, color = TextMuted)
                        resolved.forEach { proposal ->
                            TradeProposalCard(
                                proposal = proposal,
                                league = league,
                                onApprove = {},
                                onVeto = {}
                            )
                        }
                    }
                }
            } else {
                if (league.tradeRumors.isEmpty()) {
                    Text(
                        text = "No stars with morale below 45% leaking trade demands right now.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextSecondary,
                        modifier = Modifier.padding(12.dp)
                    )
                } else {
                    league.tradeRumors.forEach { rumor ->
                        val team = league.teams.find { it.id == rumor.teamId }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(BroadcastBg)
                                .border(1.dp, BroadcastAmber.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (team != null) TeamLogo(team = team, size = 32.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${rumor.playerName} (${rumor.position}, ${rumor.rating} OVR • ${rumor.teamAbbr})",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "Morale ${rumor.morale}% • ${rumor.reason}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = BroadcastAmber
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun TradeProposalCard(
    proposal: TradeProposal,
    league: LeagueState,
    onApprove: () -> Unit,
    onVeto: () -> Unit
) {
    val buyer = league.teams.find { it.id == proposal.buyerTeamId }
    val seller = league.teams.find { it.id == proposal.sellerTeamId }
    val third = proposal.thirdTeamId?.let { id -> league.teams.find { it.id == id } }
    val borderColor = when {
        proposal.status == "APPROVED" -> BroadcastEmerald.copy(alpha = 0.5f)
        proposal.status == "VETOED" -> BroadcastRed.copy(alpha = 0.5f)
        proposal.isSuperteamBlockbuster -> BroadcastAmber
        proposal.isThreeTeam -> BroadcastSky
        else -> BroadcastBorder
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(BroadcastBg)
            .border(1.dp, borderColor, RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (buyer != null) TeamLogo(team = buyer, size = 26.dp)
                Text(
                    text = if (proposal.isThreeTeam && proposal.thirdTeamAbbr != null) {
                        "${proposal.buyerTeamAbbr} ⇄ ${proposal.sellerTeamAbbr} ⇄ ${proposal.thirdTeamAbbr}"
                    } else {
                        "${proposal.buyerTeamAbbr} ⇄ ${proposal.sellerTeamAbbr}"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary
                )
                if (seller != null) TeamLogo(team = seller, size = 26.dp)
                if (third != null) TeamLogo(team = third, size = 26.dp)
            }
            val badgeText = when {
                proposal.status != "PENDING" -> proposal.status
                proposal.isSuperteamBlockbuster -> "SUPERTEAM"
                proposal.isThreeTeam -> "3-TEAM"
                else -> "WK ${proposal.week}"
            }
            val badgeColor = when {
                proposal.status == "APPROVED" -> BroadcastEmerald
                proposal.status == "VETOED" -> BroadcastRed
                proposal.isSuperteamBlockbuster -> BroadcastAmber
                else -> BroadcastSky
            }
            Text(badgeText, style = MaterialTheme.typography.labelSmall, color = badgeColor)
        }

        if (proposal.summaryLines.isNotEmpty()) {
            proposal.summaryLines.forEachIndexed { idx, line ->
                Text(
                    text = "• $line",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (idx == 0) BroadcastEmerald else if (idx == 1) BroadcastSky else BroadcastAmber
                )
            }
        } else {
            Text(
                text = "${proposal.buyerTeamAbbr} receives: " + proposal.buyerIncomingPlayers.joinToString {
                    "${it.playerName} (${it.rating} OVR, $${it.salaryMillions}M)"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = BroadcastEmerald
            )
            Text(
                text = "${proposal.sellerTeamAbbr} receives: " + proposal.sellerIncomingPlayers.joinToString {
                    "${it.playerName} (${it.rating} OVR, $${it.salaryMillions}M)"
                } + " + ${proposal.draftPicksToSeller} Draft Pick(s)",
                style = MaterialTheme.typography.bodyMedium,
                color = BroadcastSky
            )
        }
        if (proposal.tradedDraftPicks.isNotEmpty()) {
            Text(
                text = "Draft Picks: " + proposal.tradedDraftPicks.joinToString("  •  ") {
                    com.example.engine.DraftPickEngine.formatPickLabel(it)
                },
                style = MaterialTheme.typography.labelSmall,
                color = BroadcastSky
            )
        }
        Text(proposal.rationale, style = MaterialTheme.typography.bodySmall, color = TextSecondary)

        if (proposal.status == "PENDING") {
            val deadPassed = com.example.engine.TradeEngine.isDeadlinePassed(league)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onApprove,
                    enabled = !deadPassed,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("approve_trade_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = BroadcastEmerald, contentColor = BroadcastBg)
                ) {
                    Text("Approve Trade")
                }
                OutlinedButton(
                    onClick = onVeto,
                    modifier = Modifier
                        .weight(1.25f)
                        .height(48.dp)
                        .testTag("veto_trade_btn"),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = BroadcastRed)
                ) {
                    Icon(Icons.Filled.Gavel, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (proposal.isSuperteamBlockbuster) "Veto (-10 U / -10 BM)" else "Veto (-10)",
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
    }
}
