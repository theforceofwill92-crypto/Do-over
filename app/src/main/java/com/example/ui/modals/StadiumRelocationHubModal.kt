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
import androidx.compose.material.icons.filled.Stadium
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
import com.example.engine.StadiumRelocationEngine
import com.example.model.LeagueState
import com.example.model.MunicipalityBidOption
import com.example.model.Team
import com.example.ui.components.TeamLogo
import com.example.ui.theme.*
import com.example.util.BroadcastCue
import com.example.util.BroadcastFeedback
import java.util.Locale
import kotlin.random.Random

/**
 * Full-screen League Venue Directory with color-coded stadium health bars,
 * Arena Renovation & Luxury Suite action drawer, and Municipality Funding & Relocation panel.
 */
@Composable
fun StadiumRelocationHubModal(
    league: LeagueState,
    onRoutineRefresh: (String) -> Unit,
    onLuxuryExpansion: (String) -> Unit,
    onNegotiateMayor: (teamId: String, subsidyPct: Int) -> Pair<Boolean, String>,
    onApproveRelocation: (teamId: String, option: MunicipalityBidOption) -> Unit,
    onBrokerG4Loan: (String) -> Unit,
    onVetoRelocation: (String) -> Unit,
    onGenerateRelocationBid: () -> Unit = {},
    onApprovePendingSubsidy: (String) -> Unit = {},
    onForcePendingPrivate: (String) -> Unit = {},
    onApprovePendingMove: (String) -> Unit = {},
    onRejectPendingBid: (String) -> Unit = {},
    onDismiss: () -> Unit
) {
    val view = LocalView.current
    var selectedTeamId by remember { mutableStateOf<String?>(null) }
    var showNegotiationForId by remember { mutableStateOf<String?>(null) }
    var forceRelocationBids by remember { mutableStateOf(false) }
    var mayorResultNote by remember { mutableStateOf<String?>(null) }
    var bidsSeed by remember { mutableIntStateOf(0) }

    val selectedTeam = league.teams.find { it.id == selectedTeamId }
    val riskCount = league.teams.count { it.stadiumCondition < 40 }
    val sortedTeams = remember(league.teams) {
        league.teams.sortedBy { it.stadiumCondition }
    }
    val bids = remember(showNegotiationForId, bidsSeed, league.teams.size) {
        showNegotiationForId?.let { tid ->
            StadiumRelocationEngine.generateThreeRelocationBids(league, tid, Random(System.currentTimeMillis() + bidsSeed))
        }.orEmpty()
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
                            Icon(Icons.Filled.Stadium, contentDescription = "Venues & Relocation Hub", tint = BroadcastAmber, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("VENUES & RELOCATION", style = MaterialTheme.typography.labelMedium, color = BroadcastAmber)
                        }
                        Text("Stadium & Arena Hub", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                        Text(
                            text = "${league.teams.size} Venues • $riskCount Relocation Risk • Cash $${String.format(Locale.US, "%.1f", league.leagueCash)}M",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (riskCount > 0) BroadcastRed else TextSecondary
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_venues_hub_btn")) {
                        Icon(Icons.Filled.Close, contentDescription = "Close Venues Hub", tint = TextSecondary)
                    }
                }

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val pendingBids = league.pendingRelocationBids.filter { it.status == "PENDING" }
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (pendingBids.isNotEmpty()) "PENDING PETITIONS (${pendingBids.size})" else "VENUE & PETITION DOCKET",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (pendingBids.isNotEmpty()) BroadcastRed else TextSecondary
                            )
                            TextButton(
                                onClick = onGenerateRelocationBid,
                                enabled = pendingBids.size < 3,
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("convene_arena_review_btn")
                            ) {
                                Text(
                                    text = if (pendingBids.size >= 3) "Docket Full" else "+ Arena Review",
                                    color = if (pendingBids.size >= 3) TextMuted else BroadcastSky
                                )
                            }
                        }
                    }
                    if (pendingBids.isNotEmpty()) {
                        items(pendingBids, key = { "pet_${it.id}" }) { bid ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(BroadcastSurface)
                                    .border(1.dp, BroadcastAmber.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("${bid.currentCity} ${bid.teamName} → ${bid.targetCity}", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                    Text("${bid.stadiumAge}y", style = MaterialTheme.typography.labelSmall, color = BroadcastAmber)
                                }
                                Text(bid.reason, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Button(
                                        onClick = { onApprovePendingSubsidy(bid.id) },
                                        modifier = Modifier.weight(1f).height(48.dp).testTag("hub_bid_subsidy_${bid.id}"),
                                        colors = ButtonDefaults.buttonColors(containerColor = BroadcastAmber, contentColor = BroadcastBg),
                                        contentPadding = PaddingValues(horizontal = 4.dp)
                                    ) { Text("Subsidy -\$4M", style = MaterialTheme.typography.labelSmall, maxLines = 1) }
                                    OutlinedButton(
                                        onClick = { onForcePendingPrivate(bid.id) },
                                        modifier = Modifier.weight(1f).height(48.dp).testTag("hub_bid_private_${bid.id}"),
                                        contentPadding = PaddingValues(horizontal = 4.dp)
                                    ) { Text("Private", style = MaterialTheme.typography.labelSmall, maxLines = 1) }
                                    Button(
                                        onClick = { onApprovePendingMove(bid.id) },
                                        modifier = Modifier.weight(1f).height(48.dp).testTag("hub_bid_move_${bid.id}"),
                                        colors = ButtonDefaults.buttonColors(containerColor = BroadcastEmerald, contentColor = BroadcastBg),
                                        contentPadding = PaddingValues(horizontal = 4.dp)
                                    ) { Text("Move", style = MaterialTheme.typography.labelSmall, maxLines = 1) }
                                    OutlinedButton(
                                        onClick = { onRejectPendingBid(bid.id) },
                                        modifier = Modifier.weight(1f).height(48.dp).testTag("hub_bid_veto_${bid.id}"),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = BroadcastRed),
                                        contentPadding = PaddingValues(horizontal = 4.dp)
                                    ) { Text("Block", style = MaterialTheme.typography.labelSmall, maxLines = 1) }
                                }
                            }
                        }
                    }

                    if (selectedTeam != null && showNegotiationForId == selectedTeam.id) {
                        item {
                            MunicipalityNegotiationPanel(
                                league = league,
                                team = selectedTeam,
                                competingBids = bids,
                                mayorResultNote = mayorResultNote,
                                forceShowRelocation = forceRelocationBids,
                                onNegotiateMayor = { pct ->
                                    val (approved, msg) = onNegotiateMayor(selectedTeam.id, pct)
                                    mayorResultNote = msg
                                    if (!approved) {
                                        forceRelocationBids = true
                                        bidsSeed++
                                    }
                                },
                                onOpenRelocationBids = {
                                    forceRelocationBids = true
                                    bidsSeed++
                                },
                                onApproveMove = { opt ->
                                    onApproveRelocation(selectedTeam.id, opt)
                                    showNegotiationForId = null
                                    mayorResultNote = null
                                    forceRelocationBids = false
                                },
                                onBrokerG4Loan = {
                                    onBrokerG4Loan(selectedTeam.id)
                                    showNegotiationForId = null
                                    mayorResultNote = null
                                    forceRelocationBids = false
                                },
                                onVetoMove = {
                                    onVetoRelocation(selectedTeam.id)
                                    showNegotiationForId = null
                                    mayorResultNote = null
                                    forceRelocationBids = false
                                },
                                onClosePanel = {
                                    showNegotiationForId = null
                                    mayorResultNote = null
                                    forceRelocationBids = false
                                }
                            )
                        }
                    } else if (selectedTeam != null) {
                        item {
                            VenueActionDrawer(
                                league = league,
                                team = selectedTeam,
                                onRefresh = {
                                    BroadcastFeedback.trigger(view, BroadcastCue.CLICK, league.soundEffectsEnabled, league.hapticsEnabled)
                                    onRoutineRefresh(selectedTeam.id)
                                },
                                onLuxury = {
                                    BroadcastFeedback.trigger(view, BroadcastCue.FANFARE, league.soundEffectsEnabled, league.hapticsEnabled)
                                    onLuxuryExpansion(selectedTeam.id)
                                },
                                onNewStadium = {
                                    mayorResultNote = null
                                    forceRelocationBids = false
                                    showNegotiationForId = selectedTeam.id
                                },
                                onClose = { selectedTeamId = null }
                            )
                        }
                    }

                    items(sortedTeams, key = { it.id }) { team ->
                        VenueDirectoryCard(
                            team = team,
                            sport = league.sport,
                            isSelected = team.id == selectedTeamId,
                            onClick = {
                                selectedTeamId = team.id
                                if (team.stadiumCondition < 40) {
                                    mayorResultNote = "${team.city}'s venue fell below 40% condition — relocation pressure is active!"
                                    forceRelocationBids = false
                                    showNegotiationForId = team.id
                                } else {
                                    showNegotiationForId = null
                                    mayorResultNote = null
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VenueDirectoryCard(team: Team, sport: String, isSelected: Boolean, onClick: () -> Unit) {
    val stadiumName = StadiumRelocationEngine.effectiveStadiumName(team)
    val capacity = StadiumRelocationEngine.effectiveCapacity(team, sport)
    val cond = team.stadiumCondition.coerceIn(0, 100)
    val barColor = when {
        cond >= 75 -> BroadcastEmerald
        cond >= 40 -> BroadcastAmber
        else -> BroadcastRed
    }
    val statusBadge = when {
        cond < 40 -> "RELOCATION RISK"
        cond < 75 -> "AGING"
        else -> "HEALTHY"
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(BroadcastSurface)
            .border(1.dp, if (isSelected) BroadcastSky else if (cond < 40) BroadcastRed.copy(alpha = 0.7f) else BroadcastBorder, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(12.dp)
            .testTag("venue_card_${team.abbreviation}"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                TeamLogo(team = team, size = 34.dp)
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(stadiumName, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Text("${team.city} ${team.name} • Age ${team.stadiumAge}y • Cap ${String.format(Locale.US, "%,d", capacity)}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
            }
            Text(statusBadge, style = MaterialTheme.typography.labelSmall, color = barColor)
        }
        LinearProgressIndicator(
            progress = { cond / 100f },
            modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
            color = barColor,
            trackColor = BroadcastSurfaceElevated
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("$cond% Condition", style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily), color = barColor)
            if (team.sharedStadiumWithTeamId != null) {
                Text("• SHARED ARENA", style = MaterialTheme.typography.labelSmall, color = BroadcastAmber)
            }
            team.namingRights?.let { nr ->
                Text("• Naming T${nr.tier} (${nr.sponsorName})", style = MaterialTheme.typography.labelSmall, color = BroadcastSky)
            }
            if (team.luxurySuiteBoost) {
                Text("• +20% Suites", style = MaterialTheme.typography.labelSmall, color = BroadcastEmerald)
            }
        }
    }
}

@Composable
private fun VenueActionDrawer(
    league: LeagueState,
    team: Team,
    onRefresh: () -> Unit,
    onLuxury: () -> Unit,
    onNewStadium: () -> Unit,
    onClose: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(BroadcastBg)
            .border(1.5.dp, BroadcastSky, RoundedCornerShape(14.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("VENUE ACTION DRAWER", style = MaterialTheme.typography.labelSmall, color = BroadcastSky)
                Text(StadiumRelocationEngine.effectiveStadiumName(team), style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            }
            TextButton(onClick = onClose, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) { Text("Close") }
        }
        Button(
            onClick = onRefresh,
            enabled = league.leagueCash >= StadiumRelocationEngine.REFRESH_COST,
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("venue_refresh_btn"),
            colors = ButtonDefaults.buttonColors(containerColor = BroadcastEmerald, contentColor = BroadcastBg)
        ) {
            Text("Routine Turf & Concourse Refresh (-$4M • +15% Cond)")
        }
        Button(
            onClick = onLuxury,
            enabled = league.leagueCash >= StadiumRelocationEngine.LUXURY_EXPANSION_COST && !team.luxurySuiteBoost,
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("venue_luxury_btn"),
            colors = ButtonDefaults.buttonColors(containerColor = BroadcastSky, contentColor = BroadcastBg)
        ) {
            Text(if (team.luxurySuiteBoost) "Luxury Suites Installed (+20% Rev)" else "Luxury Suite & LED Mega-Expansion (-$15M • +6 BM)")
        }
        Button(
            onClick = onNewStadium,
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("venue_new_stadium_btn"),
            colors = ButtonDefaults.buttonColors(containerColor = BroadcastAmber, contentColor = BroadcastBg)
        ) {
            Text("Brand-New $1.5B Stadium / Relocation Talks")
        }
    }
}
