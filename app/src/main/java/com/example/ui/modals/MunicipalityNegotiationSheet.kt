package com.example.ui.modals

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.engine.StadiumRelocationEngine
import com.example.model.LeagueState
import com.example.model.MunicipalityBidOption
import com.example.model.Team
import com.example.ui.theme.*
import com.example.util.BroadcastCue
import com.example.util.BroadcastFeedback

/**
 * Interactive Host Mayor public subsidy negotiator (20% / 50% / 80%) and
 * 3-bid Open Relocation Bidding panel (Approve Move / G-4 Loan / Veto).
 */
@Composable
fun MunicipalityNegotiationPanel(
    league: LeagueState,
    team: Team,
    competingBids: List<MunicipalityBidOption>,
    mayorResultNote: String?,
    forceShowRelocation: Boolean,
    onNegotiateMayor: (subsidyPct: Int) -> Unit,
    onOpenRelocationBids: () -> Unit,
    onApproveMove: (MunicipalityBidOption) -> Unit,
    onBrokerG4Loan: () -> Unit,
    onVetoMove: () -> Unit,
    onClosePanel: () -> Unit
) {
    val view = LocalView.current
    var subsidyPct by remember { mutableIntStateOf(50) }
    val oddsPct = (StadiumRelocationEngine.mayorApprovalOdds(subsidyPct) * 100).toInt()
    val fanDelta = StadiumRelocationEngine.mayorFanDelta(subsidyPct)
    val ownerDelta = StadiumRelocationEngine.mayorOwnerDelta(subsidyPct)
    val costM = StadiumRelocationEngine.mayorLeagueCost(subsidyPct)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(BroadcastBg)
            .border(1.5.dp, BroadcastAmber, RoundedCornerShape(14.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "MUNICIPALITY & RELOCATION • ${team.city.uppercase()}",
                style = MaterialTheme.typography.labelMedium,
                color = BroadcastAmber
            )
            TextButton(onClick = onClosePanel, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) {
                Text("Back", color = TextSecondary)
            }
        }

        if (!forceShowRelocation) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Filled.AccountBalance, contentDescription = "Host Mayor Negotiation", tint = BroadcastSky, modifier = Modifier.size(18.dp))
                Text("1. Negotiate $1.5B Stadium With Host Mayor", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(20, 50, 80).forEach { pct ->
                    FilterChip(
                        selected = subsidyPct == pct,
                        onClick = { subsidyPct = pct },
                        label = { Text("$pct% Public") },
                        modifier = Modifier.weight(1f).height(48.dp).testTag("subsidy_pct_$pct")
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(BroadcastSurface)
                    .padding(10.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                StatChip("Mayor Odds", "$oddsPct%", if (oddsPct >= 60) BroadcastEmerald else if (oddsPct >= 45) BroadcastAmber else BroadcastRed)
                StatChip("Owner", "+$ownerDelta", BroadcastEmerald)
                StatChip("Fans", "$fanDelta", BroadcastRed)
                StatChip("Cost", "-$${costM.toInt()}M", BroadcastSky)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        BroadcastFeedback.trigger(view, BroadcastCue.GAVEL, league.soundEffectsEnabled, league.hapticsEnabled)
                        onNegotiateMayor(subsidyPct)
                    },
                    enabled = league.leagueCash >= costM,
                    modifier = Modifier.weight(1.3f).height(48.dp).testTag("submit_mayor_deal_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = BroadcastAmber, contentColor = BroadcastBg)
                ) {
                    Text("Pitch Mayor ($oddsPct%)")
                }
                OutlinedButton(
                    onClick = onOpenRelocationBids,
                    modifier = Modifier.weight(1f).height(48.dp).testTag("open_reloc_bids_btn")
                ) {
                    Text("View Bids")
                }
            }
        }

        mayorResultNote?.let { note ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(BroadcastSurfaceElevated)
                    .border(1.dp, BroadcastSky.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                    .padding(10.dp)
            ) {
                Text(note, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
            }
        }

        if (competingBids.isNotEmpty() || forceShowRelocation) {
            HorizontalDivider(color = BroadcastBorder)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Filled.FlightTakeoff, contentDescription = "Relocation Bids", tint = BroadcastEmerald, modifier = Modifier.size(18.dp))
                Text("2. Competing Global Relocation Bids (3)", style = MaterialTheme.typography.titleSmall, color = BroadcastEmerald)
            }
            competingBids.forEach { bid ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(BroadcastSurface)
                        .border(1.dp, BroadcastBorder, RoundedCornerShape(10.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${bid.city}, ${bid.country}", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text("Free ${bid.stadiumName} • ${bid.continentBloc} • ${bid.marketTier.uppercase()}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                        Text("+$${bid.cashIncentiveMillions.toInt()}M", style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily), color = BroadcastEmerald)
                    }
                    Button(
                        onClick = {
                            BroadcastFeedback.trigger(view, BroadcastCue.RELOCATE, league.soundEffectsEnabled, league.hapticsEnabled)
                            onApproveMove(bid)
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("approve_reloc_${bid.abbr}"),
                        colors = ButtonDefaults.buttonColors(containerColor = BroadcastEmerald, contentColor = BroadcastBg)
                    ) {
                        Text("Approve Relocation to ${bid.city}")
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        BroadcastFeedback.trigger(view, BroadcastCue.GAVEL, league.soundEffectsEnabled, league.hapticsEnabled)
                        onBrokerG4Loan()
                    },
                    enabled = league.leagueCash >= StadiumRelocationEngine.G4_LOAN_COST,
                    modifier = Modifier.weight(1f).height(48.dp).testTag("broker_g4_loan_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = BroadcastSky, contentColor = BroadcastBg)
                ) {
                    Text("G-4 Loan (-$18M)", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                }
                OutlinedButton(
                    onClick = {
                        BroadcastFeedback.trigger(view, BroadcastCue.GAVEL, league.soundEffectsEnabled, league.hapticsEnabled)
                        onVetoMove()
                    },
                    modifier = Modifier.weight(1f).height(48.dp).testTag("veto_reloc_btn"),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = BroadcastRed)
                ) {
                    Icon(Icons.Filled.Gavel, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Veto (+10F/-18O)", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun StatChip(label: String, value: String, color: androidx.compose.ui.graphics.Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextMuted)
        Text(value, style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily), color = color)
    }
}
