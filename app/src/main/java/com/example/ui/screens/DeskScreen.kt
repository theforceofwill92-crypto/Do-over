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
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.engine.PostseasonEngine
import com.example.engine.ScheduleEngine
import com.example.model.LeagueState
import com.example.model.ScheduledGame
import com.example.model.SportsConfig
import com.example.model.Team
import com.example.ui.components.ApprovalMetersGrid
import com.example.ui.components.LiveSportsTalkTicker
import com.example.ui.components.TeamLogo
import com.example.ui.theme.*

@Composable
fun DeskScreen(
    league: LeagueState,
    onSimWeek: () -> Unit,
    onSimFourWeeks: () -> Unit,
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
    modifier: Modifier = Modifier
) {
    val regWeeks = SportsConfig.totalRegularWeeks(league.sport, league.alignment.byeWeeksPerTeam)
    val maxPlayoffWeek = PostseasonEngine.maxPlayoffWeekFor(league)
    val isOffseasonReady = league.week > maxPlayoffWeek || league.lockoutState.stage == 3
    val isPreSeason = league.week == 1 && league.schedule.none { it.played }

    val displayWeek = if (league.week > 1) league.week - 1 else 1
    val weekGames = league.schedule.filter { it.week == displayWeek }
        .sortedByDescending { it.hypeScore }
        .take(5)
    val upcomingGames = league.schedule.filter { it.week == league.week && !it.played }
        .sortedByDescending { it.hypeScore }
        .take(3)
    val teamsOnBye = remember(league.schedule, league.teams, league.week) {
        ScheduleEngine.teamsOnByeForWeek(league, league.week)
    }
    val leagueOwnedTeams = league.teams.filter { it.isLeagueOwned }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(BroadcastBg),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Live Sports-Talk & Social Media Ticker
        item {
            LiveSportsTalkTicker(league = league)
        }

        // 30-Season Golden Gavel Retirement Banner
        if (league.seasonsCompleted >= 30) {
            item {
                AlertCard(
                    title = "30-SEASON LEGACY UNLOCKED • ANNOUNCE RETIREMENT",
                    body = "Tap to choose your Successor (Mogul / Diplomat / Purist) and engrave your 0-1000 Legacy Score Plaque!",
                    accent = BroadcastEmerald,
                    onClick = onAnnounceRetirement
                )
            }
        }

        // Simulation Action Bar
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
                    Column {
                        Text(
                            text = if (isOffseasonReady) "SEASON COMPLETE" else if (league.week > regWeeks) "POSTSEASON ACTION" else "WEEK ${league.week} BRIEFING",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                        Text(
                            text = "Commish: ${league.commissionerName} (${league.archetype.replaceFirstChar { it.uppercase() }})",
                            style = MaterialTheme.typography.bodyMedium,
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
                            style = MaterialTheme.typography.labelSmall,
                            color = BroadcastSky
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = if (isOffseasonReady) onStartOffseasonWizard else onSimWeek,
                        enabled = league.activeCrisis == null,
                        modifier = Modifier
                            .weight(1.3f)
                            .height(50.dp)
                            .testTag("sim_week_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isOffseasonReady) BroadcastEmerald else BroadcastAmber,
                            contentColor = BroadcastBg
                        ),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (isOffseasonReady) "10-STEP OFFSEASON" else "SIM WEEK ${league.week}",
                            style = MaterialTheme.typography.titleMedium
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
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = BroadcastSky)
                        ) {
                            Icon(Icons.Filled.FastForward, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("SIM 4 WKS", style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }

                if (isPreSeason) {
                    OutlinedButton(
                        onClick = onOpenScheduleCustomizer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("open_schedule_customizer_button"),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = BroadcastAmber)
                    ) {
                        Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Pre-Season Schedule Customizer (Byes & Prime Locks)", style = MaterialTheme.typography.titleMedium)
                    }
                }

                val pendingTrades = league.tradeProposals.count { it.status == "PENDING" }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onOpenTradeWire,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("open_trade_wire_button"),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = if (pendingTrades > 0) BroadcastAmber else BroadcastSky
                        )
                    ) {
                        Icon(Icons.Filled.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (pendingTrades > 0) "Trade Wire ($pendingTrades)" else "Trade Wire (${league.tradeRumors.size})",
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1
                        )
                    }
                    OutlinedButton(
                        onClick = onOpenBracketTrophy,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("open_bracket_trophy_button"),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = BroadcastEmerald)
                    ) {
                        Icon(Icons.Filled.EmojiEvents, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Bracket & Rings (${league.championshipRings.size})",
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1
                        )
                    }
                }
                OutlinedButton(
                    onClick = onOpenDebugTester,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("open_debug_tester_button"),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TextSecondary)
                ) {
                    Text(
                        text = "Debug Event Tester Drawer (24 Crises + CBA Summit)",
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1
                    )
                }
            }
        }

        // Teams on Bye Strip or Postseason / World Bracket Status Card
        if (league.week <= regWeeks) {
            item {
                TeamsOnByeStrip(
                    week = league.week,
                    teamsOnBye = teamsOnBye,
                    onOpenTeamDetail = onOpenTeamDetail
                )
            }
        } else {
            item {
                val isWorld = PostseasonEngine.isWorldBracketActive(league)
                val finalsModeLabel = if (PostseasonEngine.usesBestOf7Finals(league)) {
                    if (isWorld) "2-3-2 Best-of-7" else "Best-of-7 (2-2-1-1-1)"
                } else {
                    if (isWorld && league.alignment.worldChampionshipFormat == "finalFour") "Host-City Final Four" else "Neutral-Site Super Bowl"
                }
                val tzLabel = when (league.globalBroadcastTimezone) {
                    "na_prime" -> "NA Prime"
                    "apac_dual" -> "APAC Dual Stream"
                    else -> "Atlantic Balanced"
                }
                val hostLabel = league.finalsHostCity?.let { " • Host: $it" } ?: ""
                val summaryLabel = league.finalsSeriesSummary?.let { " • Result: $it" } ?: ""
                AlertCard(
                    title = if (isWorld) "WORLD CHAMPIONSHIP BRACKET • $finalsModeLabel" else "POSTSEASON • $finalsModeLabel",
                    body = "Bracket: ${league.alignment.playoffPreset.replace("_", " ").uppercase()}${if (isWorld) " • TV Window: $tzLabel" else ""}$hostLabel$summaryLabel",
                    accent = BroadcastAmber,
                    onClick = onGoToOffice
                )
            }
        }

        // Stakeholder Pulse Grid + PR Damage Control button
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ApprovalMetersGrid(league = league)
                val prUrgent = league.fanSentiment < 40
                OutlinedButton(
                    onClick = onOpenPrDrawer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("open_pr_drawer_button"),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = if (prUrgent) BroadcastRed else BroadcastSky
                    )
                ) {
                    Icon(Icons.Filled.Campaign, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (prUrgent) "OPEN PR DAMAGE CONTROL (FAN CRISIS)" else "PR Damage Control Drawer (5 Actions)",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
        }

        // Active Alerts (Boycott, Social Outrage, Lockout, Rival League, Expansion Promise, Travel Warning)
        val hasFanCrisis = league.fanSentiment < 40
        if (hasFanCrisis || league.lockoutState.active || league.rivalLeague.isActive || league.alignment.promisedExpansionCity != null || league.alignment.travelWarning != null) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (league.fanSentiment < 25) {
                        val graceLeft = (2 - league.lowFanBoycottWeeks).coerceAtLeast(0)
                        AlertCard(
                            title = "FAN BOYCOTT (<25% SENTIMENT) — $graceLeft WK GRACE LEFT",
                            body = "Attendance & TV cratering! Tap to launch PR Damage Control before forced resignation.",
                            accent = BroadcastRed,
                            onClick = onOpenPrDrawer
                        )
                    } else if (league.fanSentiment < 40) {
                        AlertCard(
                            title = "SOCIAL OUTRAGE ALERT (FANS ${league.fanSentiment}%)",
                            body = "Supporters are furious online. Tap to open PR Damage Control before a Boycott starts.",
                            accent = BroadcastAmber,
                            onClick = onOpenPrDrawer
                        )
                    }
                    if (league.lockoutState.active || league.cbaYearsLeft == 0) {
                        AlertCard(
                            title = if (league.lockoutState.active) "LOCKOUT ACTIVE — STAGE ${league.lockoutState.stage}" else "CBA EXPIRED — SUMMIT REQUIRED",
                            body = "Tap to open the CBA Bargaining Summit before games/seasons are canceled.",
                            accent = BroadcastRed,
                            onClick = onOpenCbaSummit
                        )
                    }
                    if (league.rivalLeague.isActive) {
                        val lev = com.example.engine.MergerAndExpansionEngine.calculateRivalLeverage(league)
                        AlertCard(
                            title = "RIVAL THREAT: ${league.rivalLeague.name.uppercase()} (LEV $lev)",
                            body = "Hype: ${league.rivalLeague.hype}% • War Chest: $${league.rivalLeague.capital.toInt()}M • Poached: ${league.rivalLeague.poachedPlayers.size} • Tap to Propose Merger",
                            accent = BroadcastAmber,
                            onClick = onOpenMergerModal
                        )
                    }
                    if (league.alignment.travelWarning != null) {
                        AlertCard(
                            title = "OVERSEAS TRAVEL ALERT",
                            body = league.alignment.travelWarning,
                            accent = BroadcastAmber,
                            onClick = onGoToOffice
                        )
                    }
                    if (league.alignment.promisedExpansionCity != null) {
                        AlertCard(
                            title = "EXPANSION PROMISED: ${league.alignment.promisedExpansionCity}",
                            body = "Launch the new franchise from the Front Office to collect the $35M expansion fee.",
                            accent = BroadcastEmerald,
                            onClick = onGoToOffice
                        )
                    }
                }
            }
        }

        // League-Owned Franchise Conflicts
        if (leagueOwnedTeams.isNotEmpty()) {
            items(leagueOwnedTeams, key = { it.id }) { owned ->
                AlertCard(
                    title = "LEAGUE-OWNED: ${owned.city} ${owned.name}",
                    body = "Conflict Meter: ${owned.conflictMeter}% • Blind Trust: ${if (owned.blindTrustActive) "ACTIVE" else "NONE"}. Tap to manage.",
                    accent = if (owned.blindTrustActive) BroadcastSky else BroadcastAmber,
                    onClick = { onOpenTeamDetail(owned) }
                )
            }
        }

        // Executive Snapshot Card (Insurance, CBA, Media)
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
                            text = "Insurance: ${league.leagueInsurance.tier.uppercase()} ($${league.leagueInsurance.annualPremium.toInt()}M/yr)",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = "CBA: ${league.cbaYearsLeft} yrs left • Rules: ${league.alignment.leagueRules.size} active",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
                Icon(Icons.Filled.Gavel, contentDescription = "Open Front Office", tint = BroadcastAmber)
            }
        }

        // Latest Results / Marquee Matchups
        if (weekGames.any { it.played }) {
            item {
                Text(
                    text = "WEEK $displayWeek MARQUEE RESULTS",
                    style = MaterialTheme.typography.labelMedium,
                    color = BroadcastAmber
                )
            }
            items(weekGames.filter { it.played }, key = { it.id }) { game ->
                MatchupCard(
                    game = game,
                    teams = league.teams,
                    onClick = { onOpenBoxScore(game) }
                )
            }
        } else if (upcomingGames.isNotEmpty()) {
            item {
                Text(
                    text = "WEEK ${league.week} FEATURED SLATE",
                    style = MaterialTheme.typography.labelMedium,
                    color = BroadcastSky
                )
            }
            items(upcomingGames, key = { it.id }) { game ->
                MatchupCard(
                    game = game,
                    teams = league.teams,
                    onClick = { if (game.played) onOpenBoxScore(game) }
                )
            }
        }

        // Recent Headlines
        item {
            Text(
                text = "LEAGUE WIRE",
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary
            )
        }
        items(league.newsTicker.take(6), key = { it.id }) { item ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(BroadcastSurface)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "W${item.week}",
                    style = MaterialTheme.typography.labelSmall,
                    color = BroadcastAmber,
                    modifier = Modifier.width(34.dp)
                )
                Text(
                    text = item.headline,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary
                )
            }
        }
    }
}

@Composable
fun TeamsOnByeStrip(
    week: Int,
    teamsOnBye: List<Team>,
    onOpenTeamDetail: (Team) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(BroadcastSurface)
            .border(1.dp, BroadcastBorder, RoundedCornerShape(10.dp))
            .padding(10.dp)
            .testTag("teams_on_bye_strip"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "TEAMS ON BYE • WEEK $week",
                style = MaterialTheme.typography.labelMedium,
                color = BroadcastSky
            )
            Text(
                text = if (teamsOnBye.isEmpty()) "Full Slate" else "${teamsOnBye.size} Rested",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )
        }
        if (teamsOnBye.isEmpty()) {
            Text(
                text = "All franchises in action this week.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        } else {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                teamsOnBye.forEach { t ->
                    Row(
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(BroadcastSurfaceElevated)
                            .border(1.dp, BroadcastBorder, RoundedCornerShape(8.dp))
                            .clickable { onOpenTeamDetail(t) }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TeamLogo(team = t, size = 24.dp)
                        Spacer(Modifier.width(6.dp))
                        Column {
                            Text(t.abbreviation, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text("BYE", style = MaterialTheme.typography.labelSmall, color = BroadcastEmerald)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AlertCard(
    title: String,
    body: String,
    accent: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(accent.copy(alpha = 0.12f))
            .border(1.dp, accent.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Filled.Warning, contentDescription = null, tint = accent)
        Spacer(Modifier.width(10.dp))
        Column {
            Text(text = title, style = MaterialTheme.typography.titleMedium, color = accent)
            Text(text = body, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
        }
    }
}

@Composable
fun MatchupCard(
    game: ScheduledGame,
    teams: List<Team>,
    onClick: () -> Unit
) {
    val home = teams.find { it.id == game.homeId }
    val away = teams.find { it.id == game.awayId }
    val box = game.boxScore

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(BroadcastSurface)
            .border(
                1.dp,
                if (game.isFlaggedScandal) BroadcastRed else if (game.isPlayoff || game.isLockedMatchup) BroadcastAmber else BroadcastBorder,
                RoundedCornerShape(10.dp)
            )
            .clickable(enabled = game.played, onClick = onClick)
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = game.playoffRoundLabel ?: game.holidayTag ?: SportsConfig.formatBroadcastSlot(game.broadcastSlot),
                style = MaterialTheme.typography.labelMedium,
                color = if (game.isPlayoff || game.isLockedMatchup) BroadcastAmber else BroadcastSky
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (!game.seriesScoreLabel.isNullOrBlank()) {
                    BadgeTag(game.seriesScoreLabel, BroadcastEmerald)
                }
                if (game.isLockedMatchup) {
                    BadgeTag("LOCKED", BroadcastAmber)
                }
                if (game.isOverseasShowcase) {
                    BadgeTag("INTL", BroadcastSky)
                }
                if (box?.isRecordBreaking == true) {
                    BadgeTag("RECORD", BroadcastEmerald)
                }
                if (game.isFlaggedScandal) {
                    BadgeTag("SCANDAL", BroadcastRed)
                }
                BadgeTag("HYPE ${game.hypeScore}", BroadcastSurfaceElevated, TextSecondary)
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                if (away != null) {
                    TeamLogo(team = away, size = 28.dp)
                    Spacer(Modifier.width(6.dp))
                }
                Text(
                    text = "${away?.city ?: ""} ${away?.abbreviation ?: "AWY"}",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    maxLines = 1
                )
            }
            Text(
                text = if (box != null) "${box.awayScore} - ${box.homeScore}" else "VS",
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFamily),
                color = if (box != null) BroadcastAmber else TextMuted,
                modifier = Modifier.padding(horizontal = 6.dp)
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End,
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = "${home?.abbreviation ?: "HOM"} ${home?.city ?: ""}",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    maxLines = 1,
                    textAlign = androidx.compose.ui.text.style.TextAlign.End
                )
                if (home != null) {
                    Spacer(Modifier.width(6.dp))
                    TeamLogo(team = home, size = 28.dp)
                }
            }
        }
        if (box != null) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = "MVP: ${box.mvpName} (${box.mvpSummary}) • ${box.tvViewersMillions}M Viewers • Tap for Box Score",
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary
            )
        }
    }
}

@Composable
private fun BadgeTag(text: String, bg: Color, fg: Color = BroadcastBg) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(bg)
            .padding(horizontal = 5.dp, vertical = 2.dp)
    ) {
        Text(text = text, style = MaterialTheme.typography.labelSmall, color = fg)
    }
}

