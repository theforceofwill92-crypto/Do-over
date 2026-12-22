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
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.SatiricalBrandGenerator
import com.example.model.LeagueState
import com.example.model.NamingRightsDeal
import com.example.model.Player
import com.example.model.ScheduledGame
import com.example.model.Team
import com.example.ui.components.TeamLogo
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeamDetailModal(
    team: Team,
    league: LeagueState,
    onPlaceBlindTrust: (String) -> Unit,
    onSellTeam: (String) -> Unit,
    onSignNamingRights: (String, NamingRightsDeal) -> Unit,
    onOpenRebrand: (Team, Boolean) -> Unit,
    onOpenPlayer: (Player) -> Unit,
    onOpenBoxScore: (ScheduledGame) -> Unit,
    onOpenDepthChart: (Team) -> Unit = {},
    onQuickEditTeam: (Team) -> Unit = {},
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val roster = league.players.filter { it.teamId == team.id }.sortedByDescending { it.rating }
    val recentGames = league.schedule
        .filter { it.played && it.boxScore != null && (it.homeId == team.id || it.awayId == team.id) }
        .sortedByDescending { it.week }
        .take(5)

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
                    TeamLogo(team = team, size = 44.dp)
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("${team.city} ${team.name}", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        Text("${team.conferenceId} • ${team.continentBloc} (${team.timeZoneBelt}) • ${team.marketTier.uppercase()}", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { onQuickEditTeam(team) }) {
                        Icon(Icons.Filled.Edit, contentDescription = "Edit Team Name & Nickname", tint = BroadcastAmber)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close Team Dossier", tint = TextSecondary)
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { onOpenRebrand(team, false) },
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text("Rebrand (+5 Fans)")
                }
                OutlinedButton(
                    onClick = { onOpenRebrand(team, true) },
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text("Relocate Club")
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(BroadcastSurfaceElevated)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text("Record: ${team.wins}-${team.losses} • Championships: ${team.championships}", style = MaterialTheme.typography.titleMedium, color = BroadcastAmber)
                Text("Head Coach: ${team.headCoach.name} (${team.headCoach.scheme}) • Payroll: $${team.payroll.toInt()}M", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                Text("Local TV: ${team.localTvModel.replace("_", " ")}${if (team.metroPoolSplit) " (Split Metro)" else ""} • Fatigue: ${team.fatigue}%", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                Text(
                    text = "Venue: ${team.namingRights?.sponsorName ?: "${team.city} Civic Arena"} • Age: ${team.stadiumAge} yrs • Cond: ${team.stadiumCondition}% (${team.stadiumStatus})",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (team.stadiumAge > 25) BroadcastRed else BroadcastSky
                )
                Text(
                    text = "Owner: ${team.ownerGroup.name} (${team.ownerGroup.structure} • ${team.ownerGroup.personality}, ${team.ownerGroup.individualApproval}%)",
                    style = MaterialTheme.typography.bodySmall,
                    color = BroadcastAmber
                )
            }
            ArenaRaftersBannerStrip(team = team)
            OutlinedButton(
                onClick = { onOpenDepthChart(team) },
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text("View Position Depth Chart & Injuries")
            }

            val namingOffers = remember(team.id, team.city) {
                SatiricalBrandGenerator.generateNamingRightsCatalog(team.city)
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(BroadcastBg)
                    .border(1.dp, BroadcastBorder, RoundedCornerShape(10.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("STADIUM NAMING RIGHTS (3-TIER)", style = MaterialTheme.typography.labelMedium, color = BroadcastAmber)
                val currentDeal = team.namingRights
                if (currentDeal != null) {
                    val riskText = if (currentDeal.bankruptcyScandalRisk > 0.0) " • 20% Bankruptcy Risk" else ""
                    Text(
                        text = "Active: Tier ${currentDeal.tier} — ${currentDeal.sponsorName} ($${currentDeal.annualRevenueMillions.toInt()}M/yr$riskText)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (currentDeal.bankruptcyScandalRisk > 0.0) BroadcastAmber else BroadcastEmerald
                    )
                }
                namingOffers.forEach { offer ->
                    val isCurrentTier = currentDeal?.tier == offer.tier
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isCurrentTier) BroadcastEmeraldContainer.copy(alpha = 0.25f) else BroadcastSurface)
                            .clickable(enabled = !isCurrentTier) { onSignNamingRights(team.id, offer) }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Tier ${offer.tier}: ${offer.sponsorName}", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text(
                                text = "$${offer.annualRevenueMillions.toInt()}M/yr • ${if (offer.bankruptcyScandalRisk > 0.0) "20% Startup Scandal Risk" else "Safe Corporate"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (offer.bankruptcyScandalRisk > 0.0) BroadcastAmber else TextSecondary
                            )
                        }
                        Text(
                            text = if (isCurrentTier) "ACTIVE" else "SIGN",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isCurrentTier) BroadcastEmerald else BroadcastSky
                        )
                    }
                }
            }

            if (team.isLeagueOwned) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(BroadcastRedContainer.copy(alpha = 0.45f))
                        .border(1.dp, BroadcastRed, RoundedCornerShape(10.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("LEAGUE-OWNED TRUSTEESHIP", style = MaterialTheme.typography.titleMedium, color = BroadcastRed)
                    Text("Held ${team.weeksHeld} wks • Conflict Meter: ${team.conflictMeter}% • Blind Trust: ${if (team.blindTrustActive) "ACTIVE" else "INACTIVE"}", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (!team.blindTrustActive) {
                            OutlinedButton(
                                onClick = { onPlaceBlindTrust(team.id) },
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Text("Blind Trust (-$6M)")
                            }
                        }
                        Button(
                            onClick = { onSellTeam(team.id) },
                            modifier = Modifier.weight(1f).height(48.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = BroadcastEmerald, contentColor = BroadcastBg)
                        ) {
                            Text("Sell Team (+$25M)")
                        }
                    }
                }
            }

            if (recentGames.isNotEmpty()) {
                Text("RECENT COMPLETED SCORES", style = MaterialTheme.typography.labelMedium, color = BroadcastAmber)
                recentGames.forEach { g ->
                    val box = g.boxScore ?: return@forEach
                    val home = league.teams.find { it.id == g.homeId }
                    val away = league.teams.find { it.id == g.awayId }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(BroadcastBg)
                            .clickable { onOpenBoxScore(g) }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "WK ${g.week}: ${away?.abbreviation ?: "AWY"} ${box.awayScore} - ${box.homeScore} ${home?.abbreviation ?: "HOM"}",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Text("BOX SCORE >", style = MaterialTheme.typography.labelSmall, color = BroadcastSky)
                    }
                }
            }

            Text("KEY ROSTER (${roster.size})", style = MaterialTheme.typography.labelMedium, color = BroadcastSky)
            roster.forEach { p ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(BroadcastBg)
                        .clickable { onOpenPlayer(p) }
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("${p.name} (${p.position})", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text("Age ${p.age} • ${p.archetype}${if (p.isGenerational) " • GENERATIONAL" else ""}", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    }
                    Text("${p.rating} OVR", style = MaterialTheme.typography.labelSmall, color = if (p.bannedForLife) BroadcastRed else BroadcastAmber)
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
