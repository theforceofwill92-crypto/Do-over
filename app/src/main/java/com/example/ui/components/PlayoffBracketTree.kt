package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.LeagueState
import com.example.model.ScheduledGame
import com.example.model.Team
import com.example.ui.theme.*

/**
 * Horizontal scrollable visual tournament bracket tree with connector lines,
 * team logos, scores, winner highlights, box-score tap, and live broadcast launch.
 */
@Composable
fun PlayoffBracketTree(
    league: LeagueState,
    playoffGames: List<ScheduledGame>,
    onOpenBoxScore: (ScheduledGame) -> Unit,
    onWatchLive: (ScheduledGame) -> Unit,
    modifier: Modifier = Modifier
) {
    val rounds = remember(playoffGames) {
        playoffGames.groupBy { it.week }.entries.sortedBy { it.key }.map { (wk, games) ->
            val label = games.firstOrNull()?.playoffRoundLabel ?: "Round $wk"
            Triple(wk, label, games.sortedBy { it.seriesGameNumber })
        }
    }
    val teamsById = remember(league.teams) { league.teams.associateBy { it.id } }

    if (rounds.isEmpty()) return

    Column(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(vertical = 4.dp)
            .testTag("playoff_bracket_tree")
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(0.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            rounds.forEachIndexed { rIdx, (_, label, games) ->
                Column(
                    modifier = Modifier.width(214.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(
                        color = if (rIdx == rounds.lastIndex) BroadcastAmberContainer else BroadcastSurfaceElevated,
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                1.dp,
                                if (rIdx == rounds.lastIndex) BroadcastAmber else BroadcastBorder,
                                RoundedCornerShape(6.dp)
                            )
                    ) {
                        Text(
                            text = label.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (rIdx == rounds.lastIndex) BroadcastAmber else BroadcastSky,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                        )
                    }

                    val spacerHeight = when (rIdx) {
                        0 -> 10.dp
                        1 -> 24.dp
                        else -> 40.dp
                    }
                    games.forEachIndexed { gIdx, game ->
                        BracketMatchupNode(
                            game = game,
                            away = teamsById[game.awayId],
                            home = teamsById[game.homeId],
                            isFinalRound = rIdx == rounds.lastIndex,
                            onOpenBoxScore = { onOpenBoxScore(game) },
                            onWatchLive = { onWatchLive(game) }
                        )
                        if (gIdx < games.lastIndex) {
                            Spacer(Modifier.height(spacerHeight))
                        }
                    }
                }

                if (rIdx < rounds.lastIndex) {
                    val nextCount = rounds[rIdx + 1].third.size
                    val currCount = games.size
                    val connectorHeight = (currCount.coerceAtLeast(nextCount) * 116).dp.coerceAtLeast(120.dp)
                    BracketConnectorColumn(
                        leftCount = currCount,
                        rightCount = nextCount,
                        modifier = Modifier
                            .width(34.dp)
                            .height(connectorHeight)
                    )
                }
            }
        }
    }
}

@Composable
private fun BracketConnectorColumn(
    leftCount: Int,
    rightCount: Int,
    modifier: Modifier = Modifier
) {
    val lineColor = BroadcastAmber.copy(alpha = 0.55f)
    Canvas(modifier = modifier) {
        if (leftCount <= 0 || rightCount <= 0) return@Canvas
        val midX = size.width * 0.5f
        val leftCenters = List(leftCount) { i -> size.height * (i + 0.5f) / leftCount }
        val rightCenters = List(rightCount) { i -> size.height * (i + 0.5f) / rightCount }

        leftCenters.forEach { ly ->
            drawLine(
                color = lineColor,
                start = Offset(0f, ly),
                end = Offset(midX, ly),
                strokeWidth = 3f,
                cap = StrokeCap.Round
            )
        }
        val topY = minOf(leftCenters.first(), rightCenters.first())
        val botY = maxOf(leftCenters.last(), rightCenters.last())
        drawLine(
            color = lineColor,
            start = Offset(midX, topY),
            end = Offset(midX, botY),
            strokeWidth = 3f,
            cap = StrokeCap.Round
        )
        rightCenters.forEach { ry ->
            drawLine(
                color = lineColor,
                start = Offset(midX, ry),
                end = Offset(size.width, ry),
                strokeWidth = 3f,
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
private fun BracketMatchupNode(
    game: ScheduledGame,
    away: Team?,
    home: Team?,
    isFinalRound: Boolean,
    onOpenBoxScore: () -> Unit,
    onWatchLive: () -> Unit
) {
    val box = game.boxScore
    val awayWon = box != null && box.awayScore > box.homeScore
    val homeWon = box != null && box.homeScore > box.awayScore
    val borderColor = when {
        isFinalRound -> BroadcastAmber
        game.played -> BroadcastEmerald.copy(alpha = 0.65f)
        else -> BroadcastBorder
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(BroadcastBg)
            .border(1.dp, borderColor, RoundedCornerShape(10.dp))
            .clickable(enabled = game.played) { onOpenBoxScore() }
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        BracketTeamRow(
            team = away,
            fallbackAbbr = "AWY",
            score = box?.awayScore,
            isWinner = awayWon
        )
        HorizontalDivider(color = BroadcastBorder.copy(alpha = 0.55f), thickness = 1.dp)
        BracketTeamRow(
            team = home,
            fallbackAbbr = "HOM",
            score = box?.homeScore,
            isWinner = homeWon
        )
        if (!game.seriesScoreLabel.isNullOrBlank()) {
            Text(
                text = game.seriesScoreLabel,
                style = MaterialTheme.typography.labelSmall,
                color = BroadcastSky,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (game.played) "Box Score" else "Upcoming",
                style = MaterialTheme.typography.labelSmall,
                color = if (game.played) BroadcastEmerald else TextMuted
            )
            TextButton(
                onClick = onWatchLive,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .testTag("bracket_watch_live_${game.id}")
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = "Watch Live Broadcast",
                    tint = BroadcastAmber,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(2.dp))
                Text(
                    text = if (game.played) "Replay" else "Watch Live",
                    style = MaterialTheme.typography.labelSmall,
                    color = BroadcastAmber
                )
            }
        }
    }
}

@Composable
private fun BracketTeamRow(
    team: Team?,
    fallbackAbbr: String,
    score: Int?,
    isWinner: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            if (team != null) {
                TeamLogo(team = team, size = 22.dp)
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = team?.let { "${it.abbreviation} ${it.name}" } ?: fallbackAbbr,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontWeight = if (isWinner) FontWeight.Bold else FontWeight.Normal
                ),
                color = if (isWinner) BroadcastEmerald else TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            text = score?.toString() ?: "—",
            style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily),
            color = if (isWinner) BroadcastAmber else TextSecondary
        )
    }
}
