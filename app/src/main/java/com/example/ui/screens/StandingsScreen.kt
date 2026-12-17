package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.engine.PostseasonEngine
import com.example.engine.ScheduleEngine
import com.example.model.LeagueState
import com.example.model.ScheduledGame
import com.example.model.Team
import com.example.ui.components.ScrollableStatsTable
import com.example.ui.components.StickyTableRow
import com.example.ui.components.TableColumn
import com.example.ui.theme.*
import java.util.Locale

@Composable
fun StandingsScreen(
    league: LeagueState,
    onOpenTeamDetail: (Team) -> Unit,
    onOpenBoxScore: (ScheduledGame) -> Unit,
    onOpenScheduleCustomizer: () -> Unit,
    onToggleSingleTable: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var selectedConf by remember(league.alignment.conferences, league.alignment.singleTableStandings) {
        mutableStateOf(if (league.alignment.singleTableStandings) "ALL" else "ALL")
    }
    var viewMode by remember { mutableStateOf("STANDINGS") } // "STANDINGS" | "SCHEDULE" | "NOTABLE"
    var selectedScheduleWeek by remember(league.week) {
        mutableIntStateOf((league.week - 1).coerceAtLeast(1))
    }
    val isSoccer = league.sport == "soccer"

    val filteredTeams = remember(league.teams, selectedConf, isSoccer, league.alignment.singleTableStandings) {
        val list = if (selectedConf == "ALL" || league.alignment.singleTableStandings) {
            league.teams
        } else {
            league.teams.filter { it.conferenceId == selectedConf }
        }
        if (isSoccer) {
            list.sortedByDescending { (it.wins * 3 + it.ties) * 1000 + (it.pointsFor - it.pointsAgainst) }
        } else {
            list.sortedByDescending { it.wins * 1000 + (it.pointsFor - it.pointsAgainst) }
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(BroadcastBg),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Sub-view tabs
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("STANDINGS" to "Standings", "SCHEDULE" to "Schedule", "NOTABLE" to "Archive").forEach { (id, label) ->
                    FilterChip(
                        selected = viewMode == id,
                        onClick = { viewMode = id },
                        label = { Text(label) },
                        modifier = Modifier.height(48.dp)
                    )
                }
            }
        }

        if (viewMode == "STANDINGS") {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = league.alignment.singleTableStandings,
                            onClick = {
                                onToggleSingleTable()
                                selectedConf = "ALL"
                            },
                            label = { Text(if (league.alignment.singleTableStandings) "Single Table ✓" else "Single Table") },
                            modifier = Modifier.height(48.dp)
                        )
                    }
                    if (!league.alignment.singleTableStandings) {
                        item {
                            FilterChip(
                                selected = selectedConf == "ALL",
                                onClick = { selectedConf = "ALL" },
                                label = { Text("All League") },
                                modifier = Modifier.height(48.dp)
                            )
                        }
                        items(league.alignment.conferences) { conf ->
                            FilterChip(
                                selected = selectedConf == conf,
                                onClick = { selectedConf = conf },
                                label = { Text(conf) },
                                modifier = Modifier.height(48.dp)
                            )
                        }
                    }
                }
            }

            item {
                val cols = if (isSoccer) {
                    listOf(
                        TableColumn("W", 40.dp),
                        TableColumn("D", 40.dp),
                        TableColumn("L", 40.dp),
                        TableColumn("PTS", 48.dp),
                        TableColumn("GD", 52.dp),
                        TableColumn("MKT", 56.dp),
                        TableColumn("FAT", 48.dp)
                    )
                } else {
                    listOf(
                        TableColumn("W", 44.dp),
                        TableColumn("L", 44.dp),
                        TableColumn("PCT", 58.dp),
                        TableColumn("DIFF", 56.dp),
                        TableColumn("MKT", 56.dp),
                        TableColumn("FAT", 48.dp),
                        TableColumn("TV", 88.dp, alignEnd = false)
                    )
                }
                val rows = filteredTeams.mapIndexed { idx, t ->
                    val gp = (t.wins + t.losses + t.ties).coerceAtLeast(1)
                    val pct = t.wins.toDouble() / gp.toDouble()
                    val diff = t.pointsFor - t.pointsAgainst
                    val diffStr = if (diff >= 0) "+$diff" else "$diff"
                    val cells = if (isSoccer) {
                        val pts = t.wins * 3 + t.ties
                        listOf(
                            t.wins.toString(),
                            t.ties.toString(),
                            t.losses.toString(),
                            pts.toString(),
                            diffStr,
                            if (t.country != "USA") "${t.marketTier.uppercase()}★" else t.marketTier.uppercase(),
                            "${t.fatigue}%"
                        )
                    } else {
                        listOf(
                            t.wins.toString(),
                            t.losses.toString(),
                            String.format(Locale.US, ".%03d", (pct * 1000).toInt()),
                            diffStr,
                            if (t.country != "USA") "${t.marketTier.uppercase()}★" else t.marketTier.uppercase(),
                            "${t.fatigue}%",
                            t.localTvModel.replace("_", " ")
                        )
                    }
                    StickyTableRow(
                        id = t.id,
                        stickyTitle = "${idx + 1}. ${t.city}",
                        stickySubtitle = "${t.abbreviation} • ${t.conferenceId.take(4).uppercase()}",
                        team = t,
                        badgeColor = Color(t.branding.primaryColor),
                        cells = cells,
                        highlight = t.isLeagueOwned
                    )
                }

                ScrollableStatsTable(
                    stickyHeader = "FRANCHISE",
                    stickyWidth = 152.dp,
                    columns = cols,
                    rows = rows,
                    onRowClick = { teamId ->
                        league.teams.find { it.id == teamId }?.let(onOpenTeamDetail)
                    }
                )
            }
        } else if (viewMode == "SCHEDULE") {
            val allWeeks = league.schedule.map { it.week }.distinct().sorted()
            val isPreSeason = league.week == 1 && league.schedule.none { it.played }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(allWeeks) { wk ->
                        FilterChip(
                            selected = selectedScheduleWeek == wk,
                            onClick = { selectedScheduleWeek = wk },
                            label = { Text("Wk $wk") },
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }
            }
            if (isPreSeason) {
                item {
                    OutlinedButton(
                        onClick = onOpenScheduleCustomizer,
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = BroadcastAmber)
                    ) {
                        Text("Customize Pre-Season Schedule (Swap Byes & Lock Matchups)")
                    }
                }
            }
            val weekByeTeams = ScheduleEngine.teamsOnByeForWeek(league, selectedScheduleWeek)
            if (weekByeTeams.isNotEmpty()) {
                item {
                    TeamsOnByeStrip(
                        week = selectedScheduleWeek,
                        teamsOnBye = weekByeTeams,
                        onOpenTeamDetail = onOpenTeamDetail
                    )
                }
            }
            val gamesForWeek = league.schedule.filter { it.week == selectedScheduleWeek }
            items(gamesForWeek, key = { it.id }) { game ->
                MatchupCard(
                    game = game,
                    teams = league.teams,
                    onClick = { if (game.played) onOpenBoxScore(game) }
                )
            }
        } else {
            val notableGames = (
                league.schedule.filter {
                    it.played && it.boxScore != null && (it.isPlayoff || it.boxScore.isRecordBreaking || it.isFlaggedScandal)
                } + league.notableArchiveGames
                ).distinctBy { it.id }

            if (notableGames.isEmpty()) {
                item {
                    Text(
                        text = "No Playoff, Record-Breaking, or Scandal box scores archived yet. Simulate games to build league history.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextSecondary,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                items(notableGames, key = { it.id }) { game ->
                    MatchupCard(
                        game = game,
                        teams = league.teams,
                        onClick = { onOpenBoxScore(game) }
                    )
                }
            }
        }
    }
}
