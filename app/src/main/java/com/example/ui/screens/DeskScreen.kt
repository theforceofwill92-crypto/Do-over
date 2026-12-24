package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Stadium
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.ui.platform.LocalView
import com.example.util.BroadcastCue
import com.example.util.BroadcastFeedback
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.engine.MergerAndExpansionEngine
import com.example.engine.PostseasonEngine
import com.example.engine.ScheduleEngine
import com.example.engine.TradeEngine
import com.example.model.LeagueState
import com.example.model.Player
import com.example.model.ScheduledGame
import com.example.model.SportsConfig
import com.example.model.Team
import com.example.ui.components.ApprovalMetersGrid
import com.example.ui.components.DeskAlertData
import com.example.ui.components.LiveSportsTalkTicker
import com.example.ui.components.MatchupCard
import com.example.ui.components.PlayersOfWeekBanner
import com.example.ui.components.PriorityAlertStack
import com.example.ui.components.TeamsOnByeStrip
import com.example.ui.theme.*

@Composable
fun DeskScreen(
    league: LeagueState,
    onSimWeek: () -> Unit,
    onSimFourWeeks: () -> Unit,
    onSimToEvent: () -> Unit = onSimFourWeeks,
    onOpenBoxScore: (ScheduledGame) -> Unit,
    onOpenTeamDetail: (Team) -> Unit,
    onOpenScheduleCustomizer: () -> Unit,
    onOpenPrDrawer: () -> Unit,
    onOpenTradeWire: () -> Unit,
    onOpenBracketTrophy: () -> Unit,
    onOpenMergerModal: () -> Unit,
    onStartOffseasonWizard: () -> Unit,
    onOpenDebugTester: () -> Unit,
    onOpenCbaSummit: () -> Unit,
    onGoToOffice: () -> Unit,
    onAnnounceRetirement: () -> Unit = {},
    onOpenDisciplineDesk: () -> Unit = {},
    onOpenPlayerDetail: (Player) -> Unit = {},
    onOpenDeadlineDay: () -> Unit = {},
    onTickerNavigate: (targetType: String, targetId: String?) -> Unit = { _, _ -> },
    onRespondCrisis: () -> Unit = {},
    onOpenRelocation: () -> Unit = {},
    onOpenHub: () -> Unit = {},
    onOpenFreeAgency: () -> Unit = {},
    onOpenPressConference: () -> Unit = {},
    onWatchLive: (ScheduledGame) -> Unit = {},
    onOpenRetentionVote: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val regWeeks = SportsConfig.totalRegularWeeks(league.sport, league.alignment.byeWeeksPerTeam)
    val maxPlayoffWeek = PostseasonEngine.maxPlayoffWeekFor(league)
    val isOffseasonReady = league.week > maxPlayoffWeek || league.lockoutState.stage == 3
    val isPreSeason = league.week == 1 && league.schedule.none { it.played }

    val displayWeek = if (league.week > 1) league.week - 1 else 1
    val weekGames = league.schedule.filter { it.week == displayWeek }.sortedByDescending { it.hypeScore }.take(5)
    val upcomingGames = league.schedule.filter { it.week == league.week && !it.played }.sortedByDescending { it.hypeScore }.take(3)
    val teamsOnBye = remember(league.schedule, league.teams, league.week) {
        ScheduleEngine.teamsOnByeForWeek(league, league.week)
    }

    val pendingTrades = league.tradeProposals.count { it.status == "PENDING" }
    val openDiscCount = league.disciplineCases.count { !it.resolved }
    val prUrgent = league.fanSentiment < 40
    val capViolators = remember(league.teams, league.players, league.salaryCap) {
        com.example.engine.FreeAgencyMarketEngine.overCapCount(league)
    }
    val presserDue = remember(league.year, league.week, league.lastPressConferenceYear, league.lastPressConferenceWeek) {
        com.example.engine.PressConferenceEngine.isDue(league)
    }

    // Consolidate alerts into a single priority-ordered stack (primary visible, rest expandable)
    val deskAlerts = buildList {
        if (league.retentionUltimatum.active || league.jobSecurity <= 35) {
            add(DeskAlertData(
                if (league.retentionUltimatum.active) "EMERGENCY BOARD RETENTION VOTE" else "JOB SECURITY CRITICAL (${league.jobSecurity}%)",
                "Board confidence has collapsed. Deliver your closing pitch before an ouster vote.",
                BroadcastRed,
                onOpenRetentionVote
            ))
        }
        if (league.seasonsCompleted >= 30) {
            add(DeskAlertData("30-SEASON LEGACY • ANNOUNCE RETIREMENT", "Choose your Successor and engrave your 0–1000 Legacy Plaque.", BroadcastEmerald, onAnnounceRetirement))
        }
        if (league.lockoutState.active || league.cbaYearsLeft == 0) {
            add(DeskAlertData(
                if (league.lockoutState.active) "LOCKOUT ACTIVE — STAGE ${league.lockoutState.stage}" else "CBA EXPIRED — SUMMIT REQUIRED",
                "Open the 4-clause CBA Bargaining Summit before games/seasons cancel.",
                BroadcastRed,
                onOpenCbaSummit
            ))
        }
        if (league.week <= regWeeks) {
            val wksLeft = TradeEngine.weeksUntilDeadline(league)
            val deadPassed = TradeEngine.isDeadlinePassed(league)
            if (!deadPassed && wksLeft == 0) {
                add(DeskAlertData("DEADLINE DAY LIVE! (4:00 Broadcast)", "Launch the live Trade Deadline Day broadcast & final-hour Owner Call.", BroadcastRed, onOpenDeadlineDay))
            } else if (!deadPassed && wksLeft <= 2) {
                add(DeskAlertData("TRADE DEADLINE: $wksLeft WK${if (wksLeft == 1) "" else "S"} LEFT", "$pendingTrades pending proposal(s) • 3x trade frenzy active.", BroadcastAmber, onOpenTradeWire))
            }
        }
        if (league.fanSentiment < 25) {
            val graceLeft = (2 - league.lowFanBoycottWeeks).coerceAtLeast(0)
            add(DeskAlertData("FAN BOYCOTT (<25%) — $graceLeft WK GRACE", "Launch PR Damage Control before forced resignation.", BroadcastRed, onOpenPrDrawer))
        } else if (league.fanSentiment < 40) {
            add(DeskAlertData("SOCIAL OUTRAGE ALERT (FANS ${league.fanSentiment}%)", "Supporters are furious online. Open PR Damage Control.", BroadcastAmber, onOpenPrDrawer))
        }
        league.pendingCrisisActs.forEach { pending ->
            val wkLabel = if (pending.weeksUntilDue <= 1) "next week" else "in ${pending.weeksUntilDue} weeks"
            add(DeskAlertData("DEVELOPING CRISIS: ${pending.title.uppercase()} (ACT ${pending.nextAct}/${pending.totalActs})", "Escalation expected $wkLabel. Use To Event to jump right there.", BroadcastAmber, onSimToEvent))
        }
        if (league.rivalLeague.isActive) {
            val lev = MergerAndExpansionEngine.calculateRivalLeverage(league)
            add(DeskAlertData("RIVAL THREAT: ${league.rivalLeague.name.uppercase()} (LEV $lev)", "Hype ${league.rivalLeague.hype}% • Poached ${league.rivalLeague.poachedPlayers.size} • Tap to propose merger.", BroadcastAmber, onOpenMergerModal))
        }
        league.teams.filter { it.isLeagueOwned }.forEach { owned ->
            add(DeskAlertData("LEAGUE-OWNED: ${owned.city} ${owned.name}", "Conflict ${owned.conflictMeter}% • Blind Trust: ${if (owned.blindTrustActive) "ON" else "OFF"}.", if (owned.blindTrustActive) BroadcastSky else BroadcastAmber) { onOpenTeamDetail(owned) })
        }
        league.alignment.travelWarning?.let { warn ->
            add(DeskAlertData("OVERSEAS TRAVEL ALERT", warn, BroadcastAmber, onGoToOffice))
        }
        league.alignment.promisedExpansionCity?.let { city ->
            add(DeskAlertData("EXPANSION PROMISED: $city", "Open the Front Office Expansion Module to launch.", BroadcastEmerald, onGoToOffice))
        }
        val pendingReloc = league.pendingRelocationBids.count { it.status == "PENDING" }
        if (pendingReloc > 0) {
            add(DeskAlertData("STADIUM & RELOCATION ($pendingReloc PENDING)", "Review arena subsidy battles or approve a franchise move.", BroadcastAmber, onOpenRelocation))
        }
        if (capViolators > 0) {
            add(DeskAlertData("CAP ALERT: $capViolators CLUB${if (capViolators == 1) "" else "S"} OVER TAX", "Open Free Agency & Cap Desk to inspect payrolls or waive deals.", BroadcastAmber, onOpenFreeAgency))
        }
        if (presserDue) {
            add(DeskAlertData("WEEKLY PRESSER READY (WK ${league.week})", "Step to the mic for 3 strategic questions that move approval.", BroadcastSky, onOpenPressConference))
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(BroadcastBg),
        contentPadding = PaddingValues(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                com.example.ui.components.NewsTickerBanner(
                    league = league,
                    onNavigate = onTickerNavigate,
                    onRespondCrisis = onRespondCrisis
                )
                LiveSportsTalkTicker(league = league)
            }
        }

        if (deskAlerts.isNotEmpty()) {
            item { PriorityAlertStack(alerts = deskAlerts) }
        }

        // Streamlined Week Briefing & 3-Button Sim Controls (Sim Wk / Sim 4 / To Event)
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(BroadcastSurface)
                    .border(1.dp, BroadcastBorder, RoundedCornerShape(12.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when {
                                isOffseasonReady -> "SEASON COMPLETE"
                                league.week > regWeeks -> "POSTSEASON • WK ${league.week}"
                                else -> "WEEK ${league.week} BRIEFING"
                            },
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                        val deadlineText = if (league.week <= regWeeks) {
                            val wksLeft = TradeEngine.weeksUntilDeadline(league)
                            if (TradeEngine.isDeadlinePassed(league)) " • Trade Deadline Passed"
                            else " • Deadline in $wksLeft wk${if (wksLeft == 1) "" else "s"}"
                        } else ""
                        Text(
                            text = "${league.teams.size} Clubs • Commish ${league.commissionerName}$deadlineText",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(BroadcastSurfaceElevated)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "CAP $${league.salaryCap.toInt()}M",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                            color = BroadcastSky
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(
                        onClick = {
                            BroadcastFeedback.trigger(
                                view,
                                if (isOffseasonReady) BroadcastCue.FANFARE else BroadcastCue.CLICK,
                                league.soundEffectsEnabled,
                                league.hapticsEnabled
                            )
                            if (isOffseasonReady) onStartOffseasonWizard() else onSimWeek()
                        },
                        enabled = league.activeCrisis == null,
                        modifier = Modifier
                            .weight(1.25f)
                            .height(50.dp)
                            .testTag("sim_week_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isOffseasonReady) BroadcastEmerald else BroadcastAmber,
                            contentColor = BroadcastBg
                        ),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = if (isOffseasonReady) "OFFSEASON" else "SIM WK ${league.week}",
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1
                        )
                    }
                    if (!isOffseasonReady) {
                        OutlinedButton(
                            onClick = onSimFourWeeks,
                            enabled = league.activeCrisis == null,
                            modifier = Modifier
                                .weight(0.9f)
                                .height(50.dp)
                                .testTag("sim_month_button"),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 6.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = BroadcastSky)
                        ) {
                            Icon(Icons.Filled.FastForward, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(3.dp))
                            Text("4 WKS", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onSimToEvent,
                            enabled = league.activeCrisis == null,
                            modifier = Modifier
                                .weight(1.05f)
                                .height(50.dp)
                                .testTag("sim_to_event_button"),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 6.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = BroadcastEmerald)
                        ) {
                            Icon(Icons.Filled.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(3.dp))
                            Text("TO EVENT", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                        }
                    }
                }
            }
        }

        // Single Compact Horizontal Quick-Desk Action Strip (replaces 4 stacked button rows)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickDeskChip(
                    label = if (pendingTrades > 0) "Trades ($pendingTrades)" else "Trade Wire",
                    icon = Icons.Filled.SwapHoriz,
                    tint = if (pendingTrades > 0) BroadcastAmber else BroadcastSky,
                    tag = "open_trade_wire_button",
                    onClick = onOpenTradeWire
                )
                QuickDeskChip(
                    label = if (openDiscCount > 0) "Discipline ($openDiscCount)" else "Discipline",
                    icon = Icons.Filled.Gavel,
                    tint = if (openDiscCount > 0) BroadcastRed else BroadcastAmber,
                    tag = "open_discipline_desk_button",
                    onClick = onOpenDisciplineDesk
                )
                QuickDeskChip(
                    label = "Bracket & Rings (${league.championshipRings.size})",
                    icon = Icons.Filled.EmojiEvents,
                    tint = BroadcastEmerald,
                    tag = "open_bracket_trophy_button",
                    onClick = onOpenBracketTrophy
                )
                QuickDeskChip(
                    label = if (prUrgent) "PR Crisis" else "PR Drawer",
                    icon = Icons.Filled.Campaign,
                    tint = if (prUrgent) BroadcastRed else BroadcastSky,
                    tag = "open_pr_drawer_button",
                    onClick = onOpenPrDrawer
                )
                QuickDeskChip(
                    label = if (league.pendingRelocationBids.any { it.status == "PENDING" }) "Arenas (!)" else "Hub Suite",
                    icon = Icons.Filled.Stadium,
                    tint = BroadcastAmber,
                    tag = "open_desk_hub_button",
                    onClick = onOpenHub
                )
                QuickDeskChip(
                    label = "Free Agency",
                    icon = Icons.Filled.Shield,
                    tint = BroadcastEmerald,
                    tag = "open_fa_desk_button",
                    onClick = onOpenFreeAgency
                )
                QuickDeskChip(
                    label = if (com.example.engine.PressConferenceEngine.isDue(league)) "Presser (!)" else "Presser",
                    icon = Icons.Filled.Campaign,
                    tint = BroadcastSky,
                    tag = "open_presser_button",
                    onClick = onOpenPressConference
                )
                if (isPreSeason) {
                    QuickDeskChip(
                        label = "Schedule",
                        icon = Icons.Filled.CalendarMonth,
                        tint = BroadcastAmber,
                        tag = "open_schedule_customizer_button",
                        onClick = onOpenScheduleCustomizer
                    )
                }
            }
        }

        // Stakeholder Pulse Grid
        item { ApprovalMetersGrid(league = league) }

        // Owner Season Mandates & Job Security
        item { com.example.ui.components.SeasonMandatesCard(league = league) }

        // Teams on Bye or Postseason Snapshot
        if (league.week <= regWeeks) {
            item { TeamsOnByeStrip(week = league.week, teamsOnBye = teamsOnBye, onOpenTeamDetail = onOpenTeamDetail) }
        } else {
            item {
                val isWorld = PostseasonEngine.isWorldBracketActive(league)
                val finalsModeLabel = if (PostseasonEngine.usesBestOf7Finals(league)) {
                    if (isWorld) "2-3-2 Best-of-7" else "Best-of-7"
                } else {
                    if (isWorld && league.alignment.worldChampionshipFormat == "finalFour") "Final Four" else "Neutral Super Bowl"
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(BroadcastSurface)
                        .border(1.dp, BroadcastAmber.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                        .clickable(onClick = onOpenBracketTrophy)
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(if (isWorld) "WORLD BRACKET • $finalsModeLabel" else "POSTSEASON • $finalsModeLabel", style = MaterialTheme.typography.titleMedium, color = BroadcastAmber)
                        Text("Tap to inspect live bracket, box scores & trophy vault", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                    Icon(Icons.Filled.EmojiEvents, contentDescription = "Open Bracket", tint = BroadcastAmber)
                }
            }
        }

        // Players of the Week Banner
        if (league.weeklyAwards.isNotEmpty()) {
            item {
                PlayersOfWeekBanner(
                    awards = league.weeklyAwards,
                    onClickPlayerId = { pid -> league.players.find { it.id == pid }?.let(onOpenPlayerDetail) }
                )
            }
        }

        // Featured Matchups / Latest Results
        if (weekGames.any { it.played }) {
            item { Text("WEEK $displayWeek MARQUEE RESULTS", style = MaterialTheme.typography.labelMedium, color = BroadcastAmber) }
            items(weekGames.filter { it.played }, key = { it.id }) { game ->
                MatchupCard(game = game, teams = league.teams, onClick = { onOpenBoxScore(game) })
            }
        } else if (upcomingGames.isNotEmpty()) {
            item { Text("WEEK ${league.week} FEATURED SLATE", style = MaterialTheme.typography.labelMedium, color = BroadcastSky) }
            items(upcomingGames, key = { it.id }) { game ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    MatchupCard(game = game, teams = league.teams, onClick = { if (game.played) onOpenBoxScore(game) else onWatchLive(game) })
                    if (game == upcomingGames.first()) {
                        OutlinedButton(
                            onClick = { onWatchLive(game) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("desk_watch_live_featured"),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = BroadcastAmber)
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = "Watch Live Broadcast", modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Watch Live Play-by-Play Broadcast", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        // Compact Front Office Pulse Link
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(BroadcastSurface)
                    .border(1.dp, BroadcastBorder, RoundedCornerShape(10.dp))
                    .clickable(onClick = onGoToOffice)
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.Shield, contentDescription = null, tint = BroadcastSky)
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "CBA: ${league.cbaYearsLeft}y left • Insurance: ${league.leagueInsurance.tier.uppercase()}",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = "View multi-season Trends, Rules & Expansion in Office",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
                Text("OPEN", style = MaterialTheme.typography.labelSmall, color = BroadcastAmber)
            }
        }

        // League Wire Headlines
        item { Text("LEAGUE WIRE", style = MaterialTheme.typography.labelMedium, color = TextSecondary) }
        items(league.newsTicker.take(5), key = { it.id }) { item ->
            val target = remember(item, league.players, league.schedule) {
                com.example.engine.NewsTickerHelper.resolveTarget(item, league)
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(BroadcastSurface)
                    .then(
                        if (target != null) {
                            Modifier.clickable { onTickerNavigate(target.targetType, target.targetId) }
                        } else Modifier
                    )
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("W${item.week}", style = MaterialTheme.typography.labelSmall, color = BroadcastAmber, modifier = Modifier.width(34.dp))
                Text(item.headline, style = MaterialTheme.typography.bodyMedium, color = TextPrimary, modifier = Modifier.weight(1f))
                if (target != null) {
                    Spacer(Modifier.width(6.dp))
                    Text("→", style = MaterialTheme.typography.labelSmall, color = BroadcastSky)
                }
            }
        }
    }
}

@Composable
private fun QuickDeskChip(
    label: String,
    icon: ImageVector,
    tint: Color,
    tag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .height(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(BroadcastSurface)
            .border(1.dp, tint.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = tint, maxLines = 1)
    }
}
