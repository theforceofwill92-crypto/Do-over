package com.example.ui.modals

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PhoneInTalk
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.engine.DraftPickEngine
import com.example.engine.TradeDeadlineEngine
import com.example.model.*
import com.example.ui.components.TeamLogo
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import java.util.Locale

private fun formatDeadlineClock(minutesLeft: Int): String {
    val clamped = minutesLeft.coerceIn(0, 240)
    val hrs = clamped / 60
    val mins = clamped % 60
    return String.format(Locale.US, "%d:%02d", hrs, mins)
}

@Composable
fun TradeDeadlineDayModal(
    league: LeagueState,
    onApproveTrade: (String) -> Unit,
    onVetoTrade: (String) -> Unit,
    onGenerateLiveTrade: () -> Unit,
    onResolveOwnerCall: (OwnerInterferenceCall, Boolean) -> Unit,
    onCloseBroadcast: () -> Unit
) {
    var minutesLeft by remember(league.year) { mutableStateOf(240) } // 4:00 -> 0:00
    var paused by remember(league.year) { mutableStateOf(false) }
    var rumorFeed by remember(league.year) {
        mutableStateOf(TradeDeadlineEngine.buildInitialRumorFeed(league))
    }
    var ownerCall by remember(league.year) { mutableStateOf<OwnerInterferenceCall?>(null) }
    var callTriggered by remember(league.year) { mutableStateOf(false) }
    var callDismissed by remember(league.year) { mutableStateOf(false) }
    val buzzerSounded = minutesLeft <= 0

    // Automatic ticking countdown (each 1.1s ticks 5 broadcast minutes)
    LaunchedEffect(paused, buzzerSounded, ownerCall != null && ownerCall?.resolved == false && !callDismissed) {
        val callBlocking = ownerCall != null && ownerCall?.resolved == false && !callDismissed
        if (paused || buzzerSounded || callBlocking) return@LaunchedEffect
        while (minutesLeft > 0) {
            delay(1100L)
            val nextMins = (minutesLeft - 5).coerceAtLeast(0)
            minutesLeft = nextMins
            val label = formatDeadlineClock(nextMins)
            // Drop fresh insider rumors every 30 min
            if (nextMins % 30 == 0 && nextMins > 0) {
                rumorFeed = (listOf(TradeDeadlineEngine.generateClockRumor(league, label)) + rumorFeed).take(12)
            }
            // Drop fresh trade proposals at key hourly alerts
            if (nextMins == 195 || nextMins == 145 || nextMins == 95 || nextMins == 45) {
                onGenerateLiveTrade()
            }
            // Trigger Last-Minute Owner Interference Call in the final hour
            if (nextMins <= 60 && !callTriggered) {
                callTriggered = true
                ownerCall = TradeDeadlineEngine.buildOwnerInterferenceCall(league)
                break
            }
        }
    }

    val pendingProposals = league.tradeProposals.filter { it.status == "PENDING" }
    val completedProposals = league.tradeProposals.filter { it.status == "APPROVED" }
    val clockLabel = formatDeadlineClock(minutesLeft)
    val inFinalHour = minutesLeft in 1..60

    Dialog(
        onDismissRequest = onCloseBroadcast,
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            if (inFinalHour || buzzerSounded) Color(0xFF1A0C12) else Color(0xFF0A1020),
                            BroadcastBg
                        )
                    )
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header with live badge and close
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(if (buzzerSounded) TextMuted else BroadcastRed)
                        )
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "DEADLINE DAY LIVE • WK ${league.week}",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = if (buzzerSounded) "0:00 BUZZER SOUNDED — Rosters Locked" else "Real-Time Trade Desk • ${league.completedTradesCount} completed",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (buzzerSounded) BroadcastRed else BroadcastAmber
                            )
                        }
                    }
                    IconButton(onClick = onCloseBroadcast, modifier = Modifier.testTag("close_deadline_day_btn")) {
                        Icon(Icons.Filled.Close, contentDescription = "Close Deadline Broadcast", tint = TextSecondary)
                    }
                }

                // Ticking Clock Panel
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(BroadcastSurface)
                        .border(
                            1.5.dp,
                            when {
                                buzzerSounded -> BroadcastRed
                                inFinalHour -> BroadcastAmber
                                else -> BroadcastSky
                            },
                            RoundedCornerShape(14.dp)
                        )
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(
                                Icons.Filled.Timer,
                                contentDescription = "Clock",
                                tint = when {
                                    buzzerSounded -> BroadcastRed
                                    inFinalHour -> BroadcastAmber
                                    else -> BroadcastSky
                                }
                            )
                            Column {
                                Text("HOURS REMAINING", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                Text(
                                    text = if (buzzerSounded) "0:00 BUZZER" else "$clockLabel LEFT",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = when {
                                        buzzerSounded -> BroadcastRed
                                        inFinalHour -> BroadcastAmber
                                        else -> TextPrimary
                                    },
                                    fontWeight = FontWeight.Black,
                                    modifier = Modifier.testTag("deadline_clock_label")
                                )
                            }
                        }
                        if (!buzzerSounded) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                IconButton(
                                    onClick = { paused = !paused },
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(BroadcastBg)
                                ) {
                                    Icon(
                                        if (paused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                                        contentDescription = if (paused) "Resume Clock" else "Pause Clock",
                                        tint = BroadcastAmber
                                    )
                                }
                                FilledTonalButton(
                                    onClick = {
                                        val nextMins = (minutesLeft - 30).coerceAtLeast(0)
                                        minutesLeft = nextMins
                                        if (nextMins > 0) {
                                            rumorFeed = (listOf(
                                                TradeDeadlineEngine.generateClockRumor(league, formatDeadlineClock(nextMins))
                                            ) + rumorFeed).take(12)
                                            onGenerateLiveTrade()
                                        }
                                        if (nextMins <= 60 && !callTriggered) {
                                            callTriggered = true
                                            ownerCall = TradeDeadlineEngine.buildOwnerInterferenceCall(league)
                                        }
                                    },
                                    modifier = Modifier.height(48.dp).testTag("deadline_ff_btn")
                                ) {
                                    Icon(Icons.Filled.FastForward, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("-30m")
                                }
                            }
                        }
                    }
                    LinearProgressIndicator(
                        progress = { (minutesLeft / 240f).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                        color = if (inFinalHour || buzzerSounded) BroadcastRed else BroadcastAmber,
                        trackColor = BroadcastBg
                    )
                }

                // Buzzer Summary CTA
                if (buzzerSounded) {
                    Button(
                        onClick = onCloseBroadcast,
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("deadline_buzzer_done_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = BroadcastEmerald, contentColor = BroadcastBg)
                    ) {
                        Text("BUZZER! ${completedProposals.size} DEALS EXECUTED • RETURN TO DESK", fontWeight = FontWeight.Bold)
                    }
                }

                // Resolved owner call badge
                ownerCall?.takeIf { it.resolved }?.let { resolved ->
                    Surface(
                        color = BroadcastEmeraldContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "📞 Owner Call Resolved (${resolved.teamAbbr}): ${resolved.choiceLabel}",
                            style = MaterialTheme.typography.bodySmall,
                            color = BroadcastEmerald,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                // Live 2-Team & 3-Team Trade Alerts
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "LIVE TRADE ALERTS (${pendingProposals.size} PENDING)",
                        style = MaterialTheme.typography.labelMedium,
                        color = BroadcastAmber
                    )
                    if (!buzzerSounded) {
                        TextButton(onClick = onGenerateLiveTrade, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) {
                            Text("+ Ping Wire", color = BroadcastSky)
                        }
                    }
                }
                if (pendingProposals.isEmpty()) {
                    Text(
                        text = if (buzzerSounded) "No deals left on the wire at the buzzer." else "Waiting on next GM offer... tap '+ Ping Wire' or let the clock tick!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                } else {
                    pendingProposals.take(4).forEach { prop ->
                        DeadlineTradeAlertCard(
                            proposal = prop,
                            league = league,
                            locked = buzzerSounded,
                            onApprove = { onApproveTrade(prop.id) },
                            onVeto = { onVetoTrade(prop.id) }
                        )
                    }
                }

                // Live Insider Rumor Mill Feed
                Text(
                    text = "LIVE INSIDER RUMOR MILL",
                    style = MaterialTheme.typography.labelMedium,
                    color = BroadcastSky
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    rumorFeed.forEach { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(BroadcastSurface)
                                .border(
                                    1.dp,
                                    if (item.isUrgent) BroadcastAmber.copy(alpha = 0.7f) else BroadcastBorder,
                                    RoundedCornerShape(10.dp)
                                )
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(item.source, style = MaterialTheme.typography.labelSmall, color = if (item.isUrgent) BroadcastAmber else BroadcastSky)
                                    Text(item.timestampLabel, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                }
                                Text(item.text, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                            }
                        }
                    }
                }
            }

            // Final-Hour Last-Minute Owner Interference Call Overlay
            AnimatedVisibility(
                visible = ownerCall != null && ownerCall?.resolved == false && !callDismissed,
                enter = fadeIn() + slideInVertically(initialOffsetY = { it / 2 }),
                modifier = Modifier.align(Alignment.Center).padding(20.dp)
            ) {
                ownerCall?.let { call ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(BroadcastSurfaceElevated)
                            .border(2.dp, BroadcastAmber, RoundedCornerShape(18.dp))
                            .padding(18.dp)
                            .testTag("owner_interference_popup"),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Filled.PhoneInTalk, contentDescription = "Incoming Call", tint = BroadcastAmber)
                            Column {
                                Text("LAST-MINUTE OWNER INTERFERENCE CALL", style = MaterialTheme.typography.labelSmall, color = BroadcastRed, fontWeight = FontWeight.ExtraBold)
                                Text(call.headline, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            }
                        }
                        Text(call.pitchText, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        Button(
                            onClick = {
                                onResolveOwnerCall(call, true)
                                ownerCall = call.copy(resolved = true, choiceLabel = "Greenlit Blockbuster (+10 Owners, -8 Union)")
                            },
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("owner_call_greenlight_btn"),
                            colors = ButtonDefaults.buttonColors(containerColor = BroadcastEmerald, contentColor = BroadcastBg)
                        ) {
                            Text("Greenlight Blockbuster (+10 Owners, -8 Union)")
                        }
                        Button(
                            onClick = {
                                onResolveOwnerCall(call, false)
                                ownerCall = call.copy(resolved = true, choiceLabel = "Vetoed Superteam (+10 Small, -12 Big Markets)")
                            },
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("owner_call_veto_btn"),
                            colors = ButtonDefaults.buttonColors(containerColor = BroadcastRed, contentColor = TextPrimary)
                        ) {
                            Icon(Icons.Filled.Gavel, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Veto Collusion (+10 Small, -12 Big)")
                        }
                        TextButton(
                            onClick = { callDismissed = true },
                            modifier = Modifier.align(Alignment.End).defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text("Hold Line", color = TextMuted)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DeadlineTradeAlertCard(
    proposal: TradeProposal,
    league: LeagueState,
    locked: Boolean,
    onApprove: () -> Unit,
    onVeto: () -> Unit
) {
    val buyer = league.teams.find { it.id == proposal.buyerTeamId }
    val seller = league.teams.find { it.id == proposal.sellerTeamId }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(BroadcastSurface)
            .border(1.dp, if (proposal.isSuperteamBlockbuster) BroadcastAmber else BroadcastBorder, RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (buyer != null) TeamLogo(team = buyer, size = 24.dp)
                Text(
                    text = if (proposal.isThreeTeam && proposal.thirdTeamAbbr != null) {
                        "${proposal.buyerTeamAbbr} ⇄ ${proposal.sellerTeamAbbr} ⇄ ${proposal.thirdTeamAbbr}"
                    } else {
                        "${proposal.buyerTeamAbbr} ⇄ ${proposal.sellerTeamAbbr}"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary
                )
                if (seller != null) TeamLogo(team = seller, size = 24.dp)
            }
            Text(
                text = if (proposal.isThreeTeam) "3-TEAM" else if (proposal.isSuperteamBlockbuster) "BLOCKBUSTER" else "ALERT",
                style = MaterialTheme.typography.labelSmall,
                color = BroadcastAmber
            )
        }
        proposal.summaryLines.forEach { line ->
            Text("• $line", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
        }
        if (proposal.tradedDraftPicks.isNotEmpty()) {
            Text(
                text = "Picks: " + proposal.tradedDraftPicks.joinToString(" | ") { DraftPickEngine.formatPickLabel(it) },
                style = MaterialTheme.typography.labelSmall,
                color = BroadcastSky
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = onApprove,
                enabled = !locked,
                modifier = Modifier.weight(1f).height(48.dp),
                colors = ButtonDefaults.buttonColors(containerColor = BroadcastEmerald, contentColor = BroadcastBg)
            ) {
                Text("Execute Deal")
            }
            OutlinedButton(
                onClick = onVeto,
                enabled = !locked,
                modifier = Modifier.weight(1f).height(48.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = BroadcastRed)
            ) {
                Text("Veto")
            }
        }
    }
}
