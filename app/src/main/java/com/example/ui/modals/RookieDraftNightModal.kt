package com.example.ui.modals

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.*
import com.example.ui.components.TeamLogo
import com.example.ui.theme.*

@Composable
fun RookieDraftNightModal(
    league: LeagueState,
    session: RookieDraftNightSession,
    onSimNextPick: () -> Unit,
    onDraftSpecificProspect: (String) -> Unit,
    onSimToNextTrade: () -> Unit,
    onSimRestOfDraft: () -> Unit,
    onAcceptTradeUp: () -> Unit,
    onDeclineTradeUp: () -> Unit,
    onFinalizeDraft: () -> Unit,
    onDismiss: () -> Unit
) {
    val view = androidx.compose.ui.platform.LocalView.current
    val currentSlot = session.draftOrder.getOrNull(session.currentPickIndex)
    val currentTeam = currentSlot?.let { slot -> league.teams.find { it.id == slot.currentTeamId } }
    val sportMeta = SportsConfig.sports[league.sport] ?: SportsConfig.sports.getValue("football")
    LaunchedEffect(session.currentPickIndex) {
        if (session.currentPickIndex > 0) {
            com.example.util.BroadcastFeedback.trigger(view, com.example.util.BroadcastCue.DRAFT_PICK, league.soundEffectsEnabled, league.hapticsEnabled)
        }
    }
    LaunchedEffect(session.pendingTradeUp?.id) {
        if (session.pendingTradeUp != null) {
            com.example.util.BroadcastFeedback.trigger(view, com.example.util.BroadcastCue.TRADE_ALERT, league.soundEffectsEnabled, league.hapticsEnabled)
        }
    }
    val teamNeedPos = remember(currentTeam?.id, league.players) {
        if (currentTeam == null) sportMeta.positions.first()
        else {
            val roster = league.players.filter { it.teamId == currentTeam.id && !it.bannedForLife }
            val byPos = roster.groupBy { it.position }
            sportMeta.positions.minByOrNull { pos -> byPos[pos]?.maxOfOrNull { it.rating } ?: 0 }
                ?: sportMeta.positions.first()
        }
    }
    var expandedProspectId by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color(0xFF060B16), BroadcastBg, Color(0xFF0B1221))))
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
                // Header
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
                                .background(if (session.isComplete) BroadcastEmerald else BroadcastRed)
                        )
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "LIVE • ${session.draftYear} ROOKIE DRAFT NIGHT",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = if (session.isComplete) {
                                    "Round 1 Complete • ${session.completedPicks.size} rookies logged"
                                } else {
                                    "Pick ${session.currentPickIndex + 1} of ${session.draftOrder.size} • On the Clock"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (session.isComplete) BroadcastEmerald else BroadcastAmber
                            )
                        }
                    }
                    Icon(Icons.Filled.Tv, contentDescription = "Draft Broadcast", tint = BroadcastAmber)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close Draft Night", tint = TextSecondary)
                    }
                }

                // Scrolling Ticker of Completed Picks
                if (session.completedPicks.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(BroadcastSurface)
                            .border(1.dp, BroadcastBorder, RoundedCornerShape(10.dp))
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        session.completedPicks.take(12).forEach { pick ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(BroadcastBg)
                                    .border(
                                        1.dp,
                                        if (pick.isGenerational) BroadcastAmber else if (pick.wasTradeUp) BroadcastSky else BroadcastBorder,
                                        RoundedCornerShape(6.dp)
                                    )
                                    .padding(horizontal = 8.dp, vertical = 5.dp)
                            ) {
                                Text("#${pick.pickNumber}", style = MaterialTheme.typography.labelSmall, color = BroadcastAmber, fontWeight = FontWeight.Black)
                                Text("${pick.teamAbbr}: ${pick.playerName} (${pick.position} ${pick.rating})", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                                if (pick.wasTradeUp) {
                                    Text("⇄", style = MaterialTheme.typography.labelSmall, color = BroadcastSky)
                                }
                            }
                        }
                    }
                }

                // On-the-Clock Hero Card
                if (!session.isComplete && currentSlot != null) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color(currentSlot.primaryColor).copy(alpha = 0.45f), BroadcastSurface)
                                )
                            )
                            .border(2.dp, BroadcastAmber, RoundedCornerShape(16.dp))
                            .padding(14.dp)
                            .testTag("draft_on_clock_card"),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                                if (currentTeam != null) TeamLogo(team = currentTeam, size = 44.dp)
                                Column {
                                    Text("ON THE CLOCK • PICK #${currentSlot.pickNumber}", style = MaterialTheme.typography.labelSmall, color = BroadcastAmber, fontWeight = FontWeight.ExtraBold)
                                    Text(currentSlot.teamName, style = MaterialTheme.typography.titleLarge, color = TextPrimary, fontWeight = FontWeight.Black)
                                }
                            }
                            Surface(color = BroadcastBg, shape = RoundedCornerShape(8.dp)) {
                                Text(
                                    text = "NEED: $teamNeedPos",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BroadcastSky,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                )
                            }
                        }
                        currentSlot.tradedNote?.let { note ->
                            Text("↪ $note", style = MaterialTheme.typography.bodySmall, color = BroadcastSky)
                        }
                    }
                }

                // Live On-the-Clock Trade-Up Alert Card
                AnimatedVisibility(
                    visible = session.pendingTradeUp != null,
                    enter = fadeIn() + slideInVertically()
                ) {
                    session.pendingTradeUp?.let { offer ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(BroadcastRedContainer)
                                .border(2.dp, BroadcastAmber, RoundedCornerShape(14.dp))
                                .padding(14.dp)
                                .testTag("draft_trade_up_alert"),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Filled.SwapHoriz, contentDescription = "Trade Up", tint = BroadcastAmber)
                                Text(offer.headline, style = MaterialTheme.typography.titleSmall, color = BroadcastAmber, fontWeight = FontWeight.ExtraBold)
                            }
                            Text(offer.packageSummary, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                            Text(
                                text = "Reason: ${offer.slidingProspectName} (${offer.slidingProspectPos}, ${offer.slidingProspectRating} OVR) slid from #${offer.projectedPick} to #${offer.pickNumber}!",
                                style = MaterialTheme.typography.labelSmall,
                                color = BroadcastSky
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = onAcceptTradeUp,
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("draft_accept_tradeup_btn"),
                                    colors = ButtonDefaults.buttonColors(containerColor = BroadcastEmerald, contentColor = BroadcastBg)
                                ) {
                                    Text("Accept Trade-Up")
                                }
                                OutlinedButton(
                                    onClick = onDeclineTradeUp,
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("draft_decline_tradeup_btn"),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary)
                                ) {
                                    Text("Pass / Stay Put")
                                }
                            }
                        }
                    }
                }

                // Controls
                if (!session.isComplete) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onSimNextPick,
                            enabled = session.pendingTradeUp == null,
                            modifier = Modifier.weight(1.1f).height(48.dp).testTag("draft_sim_next_btn"),
                            colors = ButtonDefaults.buttonColors(containerColor = BroadcastAmber, contentColor = BroadcastBg)
                        ) {
                            Text("Sim Next Pick", maxLines = 1)
                        }
                        FilledTonalButton(
                            onClick = onSimToNextTrade,
                            enabled = session.pendingTradeUp == null,
                            modifier = Modifier.weight(1.1f).height(48.dp).testTag("draft_sim_trade_btn")
                        ) {
                            Icon(Icons.Filled.FastForward, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("To Trade", maxLines = 1)
                        }
                    }
                    OutlinedButton(
                        onClick = onSimRestOfDraft,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("draft_sim_rest_btn")
                    ) {
                        Text("Sim Rest of Draft", color = BroadcastSky)
                    }
                } else {
                    Button(
                        onClick = onFinalizeDraft,
                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("draft_finalize_season_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = BroadcastEmerald, contentColor = BroadcastBg)
                    ) {
                        Text("COMPLETE DRAFT & LAUNCH ${session.draftYear} SEASON", fontWeight = FontWeight.ExtraBold)
                    }
                }

                // Top Available Prospects Board with Scouting Reports
                if (!session.isComplete) {
                    Text(
                        text = "TOP AVAILABLE PROSPECTS (TAP TO SCOUT / DRAFT)",
                        style = MaterialTheme.typography.labelMedium,
                        color = BroadcastSky
                    )
                    val curPickNum = session.currentPickIndex + 1
                    session.availableProspects.take(8).forEach { prospect ->
                        val report = session.scoutingReports[prospect.id]
                        val projPick = report?.projectedPick ?: prospect.draftPick
                        val sliding = (prospect.isGenerational || prospect.rating >= 85) && (curPickNum - projPick >= 3)
                        val expanded = expandedProspectId == prospect.id
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(BroadcastSurface)
                                .border(
                                    1.dp,
                                    when {
                                        sliding -> BroadcastRed
                                        prospect.isGenerational -> BroadcastAmber
                                        else -> BroadcastBorder
                                    },
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable { expandedProspectId = if (expanded) null else prospect.id }
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                        if (prospect.isGenerational) Icon(Icons.Filled.Star, contentDescription = "Wonderkid", tint = BroadcastAmber, modifier = Modifier.size(16.dp))
                                        Text(
                                            text = "${prospect.name} (${prospect.position})",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = "Proj #$projPick • ${prospect.rating} OVR • Age ${prospect.age}${if (sliding) " • SLIDING!" else ""}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (sliding) BroadcastRed else if (prospect.isGenerational) BroadcastAmber else BroadcastSky
                                    )
                                }
                                Button(
                                    onClick = { onDraftSpecificProspect(prospect.id) },
                                    enabled = session.pendingTradeUp == null,
                                    modifier = Modifier.height(48.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = BroadcastAmber, contentColor = BroadcastBg)
                                ) {
                                    Text("Draft")
                                }
                            }
                            if (expanded && report != null) {
                                HorizontalDivider(color = BroadcastBorder)
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    report.measurables.forEach { m ->
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(m.label, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                            Text(m.value, style = MaterialTheme.typography.bodySmall, color = BroadcastAmber)
                                        }
                                    }
                                }
                                Text("Comp: ${report.proComparison} • ${report.strength}", style = MaterialTheme.typography.bodySmall, color = BroadcastEmerald)
                                Text("Flag: ${report.redFlag}", style = MaterialTheme.typography.bodySmall, color = BroadcastRed)
                            }
                        }
                    }
                }

                // Completed Round 1 Recap
                if (session.isComplete) {
                    Text("ROUND 1 DRAFT BOARD RECAP", style = MaterialTheme.typography.labelMedium, color = BroadcastAmber)
                    session.completedPicks.reversed().forEach { pick ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(BroadcastSurface)
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("#${pick.pickNumber} ${pick.teamAbbr} — ${pick.playerName} (${pick.position})", style = MaterialTheme.typography.bodySmall, color = TextPrimary, modifier = Modifier.weight(1f))
                            Text(
                                text = "${pick.rating} OVR${if (pick.wasTradeUp) " ⇄" else ""}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (pick.isGenerational) BroadcastAmber else BroadcastSky
                            )
                        }
                    }
                }
            }
        }
    }
}
