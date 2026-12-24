package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.LeagueState
import com.example.model.Player
import com.example.model.SportsConfig
import com.example.ui.components.ScrollableStatsTable
import com.example.ui.components.StickyTableRow
import com.example.ui.components.TableColumn
import com.example.ui.components.TeamLogo
import com.example.ui.theme.*

@Composable
fun PlayersScreen(
    league: LeagueState,
    onOpenPlayerDetail: (Player) -> Unit,
    onOpenFreeAgency: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var mode by remember { mutableStateOf("LEADERS") } // "LEADERS" | "WATCH" | "RECORDS"
    val sportMeta = SportsConfig.sports[league.sport] ?: SportsConfig.sports.getValue("football")
    val teamsById = remember(league.teams) { league.teams.associateBy { it.id } }

    val overCap = remember(league.teams, league.players, league.salaryCap) {
        com.example.engine.FreeAgencyMarketEngine.overCapCount(league)
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(BroadcastBg),
        contentPadding = PaddingValues(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(BroadcastSurface)
                    .border(1.dp, if (overCap > 0) BroadcastAmber.copy(alpha = 0.6f) else BroadcastBorder, RoundedCornerShape(10.dp))
                    .clickable(onClick = onOpenFreeAgency)
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("players_open_fa_desk_bar"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Free Agency & Cap Desk", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                    Text(
                        text = "${league.freeAgents.size} FAs available • " + if (overCap > 0) "$overCap club(s) over luxury tax" else "All clubs under cap",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (overCap > 0) BroadcastAmber else BroadcastEmerald
                    )
                }
                Text("OPEN →", style = MaterialTheme.typography.labelSmall, color = BroadcastSky)
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("LEADERS" to "Leaders", "WATCH" to "Watchlist", "RECORDS" to "Records & HOF").forEach { (id, label) ->
                    FilterChip(
                        selected = mode == id,
                        onClick = { mode = id },
                        label = { Text(label) },
                        modifier = Modifier.height(48.dp)
                    )
                }
            }
        }

        when (mode) {
            "LEADERS" -> {
                val sorted = league.players
                    .filter { !it.bannedForLife }
                    .sortedByDescending { it.currentPrimaryStat * 10 + it.rating }
                    .take(30)

                item {
                    val cols = listOf(
                        TableColumn("TM", 48.dp, alignEnd = false),
                        TableColumn("POS", 44.dp, alignEnd = false),
                        TableColumn("OVR", 46.dp),
                        TableColumn(sportMeta.leaderLabel1, 60.dp),
                        TableColumn(sportMeta.leaderLabel2, 50.dp),
                        TableColumn(sportMeta.leaderLabel3, 54.dp),
                        TableColumn("MRL", 48.dp)
                    )
                    val rows = sorted.map { p ->
                        val team = teamsById[p.teamId]
                        StickyTableRow(
                            id = p.id,
                            stickyTitle = p.name,
                            stickySubtitle = if (p.isGenerational) "GENERATIONAL" else p.archetype,
                            team = team,
                            badgeColor = team?.let { Color(it.branding.primaryColor) },
                            cells = listOf(
                                team?.abbreviation ?: "FA",
                                p.position,
                                p.rating.toString(),
                                p.currentPrimaryStat.toString(),
                                p.currentSecondaryStat.toString(),
                                p.currentTertiaryStat.toString(),
                                "${p.morale}%"
                            ),
                            highlight = p.isGenerational
                        )
                    }
                    ScrollableStatsTable(
                        stickyHeader = "PLAYER",
                        stickyWidth = 156.dp,
                        columns = cols,
                        rows = rows,
                        onRowClick = { pid ->
                            league.players.find { it.id == pid }?.let(onOpenPlayerDetail)
                        }
                    )
                }
            }
            "WATCH" -> {
                val flagged = league.players.filter {
                    it.bannedForLife ||
                        it.flightRiskWeeks > 0 ||
                        it.id in league.rivalLeague.poachedPlayers ||
                        it.injuryWeeks > 0 ||
                        it.grievanceTag != null ||
                        it.isGenerational
                }.sortedByDescending { it.rating }

                items(flagged, key = { it.id }) { p ->
                    val team = teamsById[p.teamId]
                    val isPoached = p.id in league.rivalLeague.poachedPlayers
                    val statusTag = when {
                        p.bannedForLife -> "BANNED FOR LIFE"
                        isPoached -> "DEFECTED TO RIVAL"
                        p.flightRiskWeeks > 0 -> "FLIGHT RISK (1 WK)"
                        p.injuryWeeks > 0 -> "INJURED (${p.injuryWeeks}w)"
                        p.grievanceTag != null -> "GRIEVANCE: ${p.grievanceTag}"
                        else -> "WONDERKID / ICON"
                    }
                    val tagColor = when {
                        p.bannedForLife || isPoached || p.flightRiskWeeks > 0 -> BroadcastRed
                        p.injuryWeeks > 0 -> BroadcastAmber
                        p.grievanceTag != null -> BroadcastSky
                        else -> BroadcastEmerald
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 52.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(BroadcastSurface)
                            .border(1.dp, BroadcastBorder, RoundedCornerShape(10.dp))
                            .clickable { onOpenPlayerDetail(p) }
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            if (team != null) {
                                TeamLogo(team = team, size = 30.dp)
                                Spacer(Modifier.width(8.dp))
                            }
                            Column {
                                Text(
                                    text = "${p.name} (${team?.abbreviation ?: "FA"} • ${p.position})",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "OVR ${p.rating} • Age ${p.age} • Morale ${p.morale}%",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            }
                        }
                        Text(
                            text = statusTag,
                            style = MaterialTheme.typography.labelSmall,
                            color = tagColor
                        )
                    }
                }
            }
            "RECORDS" -> {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(BroadcastSurface)
                            .border(1.dp, BroadcastAmber.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_championship_trophy_1797503266443),
                            contentDescription = "Championship Trophy",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(76.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "${sportMeta.championshipName.uppercase()} ARCHIVE",
                                style = MaterialTheme.typography.titleLarge,
                                color = BroadcastAmber
                            )
                            Text(
                                text = "${league.championshipsAwarded} Titles Awarded • ${league.championshipRings.size} Rings • ${league.hallOfFame.size} HOF",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }
                }

                if (league.championshipRings.isNotEmpty()) {
                    item {
                        Text("CHAMPIONSHIP RINGS", style = MaterialTheme.typography.labelMedium, color = BroadcastAmber)
                    }
                    items(league.championshipRings, key = { "${it.year}_${it.teamId}_ring" }) { ring ->
                        com.example.ui.modals.ChampionshipRingCard(ring = ring)
                    }
                }

                item {
                    Text("LEAGUE RECORD BOOK", style = MaterialTheme.typography.labelMedium, color = BroadcastAmber)
                }
                items(league.recordBook.values.toList(), key = { it.recordKey }) { rec ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(BroadcastSurface)
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(rec.label, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text("${rec.holderName} (${rec.teamAbbr}) • ${rec.yearSet}", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                        Text(rec.value.toString(), style = MaterialTheme.typography.headlineMedium, color = BroadcastEmerald)
                    }
                }

                if (league.championsHistory.isNotEmpty()) {
                    item {
                        Text("PAST CHAMPIONS", style = MaterialTheme.typography.labelMedium, color = BroadcastSky)
                    }
                    items(league.championsHistory, key = { "${it.year}_${it.teamId}" }) { ch ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(BroadcastSurface)
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("${ch.year} • ${ch.teamName}", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text("def. ${ch.runnerUpAbbr} (${ch.finalsScore}) • MVP: ${ch.mvpName}", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            }
                        }
                    }
                }

                if (league.hallOfFame.isNotEmpty()) {
                    item {
                        Text("HALL OF FAME", style = MaterialTheme.typography.labelMedium, color = BroadcastAmber)
                    }
                    items(league.hallOfFame, key = { it.playerId }) { h ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(BroadcastSurface)
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("${h.name} (${h.position} • ${h.primaryTeamAbbr})", style = MaterialTheme.typography.titleMedium, color = BroadcastAmber)
                                Text("Inducted ${h.inductedYear} • ${h.careerHighlight}", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            }
                            Text("${h.careerPeakRating} OVR", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                        }
                    }
                }
            }
        }
    }
}
