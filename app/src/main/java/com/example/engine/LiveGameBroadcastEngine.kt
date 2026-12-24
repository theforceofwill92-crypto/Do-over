package com.example.engine

import com.example.model.BoxScore
import com.example.model.LeagueState
import com.example.model.PlayByPlayEvent
import com.example.model.ScheduledGame
import com.example.model.SportsConfig
import kotlin.random.Random

data class LiveBroadcastSession(
    val game: ScheduledGame,
    val finalBoxScore: BoxScore,
    val events: List<PlayByPlayEvent>
)

/**
 * Generates period-by-period play-by-play broadcasts synced to the final BoxScore
 * for marquee regular-season matchups, rivalries, and Championship Finals.
 */
object LiveGameBroadcastEngine {

    fun buildSession(
        state: LeagueState,
        game: ScheduledGame,
        rng: Random = Random(game.id.hashCode().toLong() + state.year * 31L)
    ): LiveBroadcastSession {
        val home = state.teams.find { it.id == game.homeId } ?: state.teams.first()
        val away = state.teams.find { it.id == game.awayId } ?: state.teams.last()
        val sportMeta = SportsConfig.sports[state.sport] ?: SportsConfig.sports.getValue("football")
        val homeRoster = state.players.filter { it.teamId == home.id }
        val awayRoster = state.players.filter { it.teamId == away.id }

        val box = game.boxScore ?: BoxScoreGenerator.simulateGame(
            game = game,
            home = home,
            away = away,
            homeRoster = homeRoster,
            awayRoster = awayRoster,
            state = state,
            rng = rng
        )

        val periods = sportMeta.periodHeaders
        val events = mutableListOf<PlayByPlayEvent>()
        var runningHome = 0
        var runningAway = 0

        events += PlayByPlayEvent(
            id = "${game.id}_pbp_tip",
            periodLabel = periods.first(),
            clockLabel = "START",
            scoringTeamAbbr = null,
            headline = "Broadcast live! ${away.city} ${away.name} at ${home.city} ${home.name} (${game.playoffRoundLabel ?: "Week ${game.week}"}).",
            homeScore = 0,
            awayScore = 0,
            isKeyMoment = true
        )

        val homeChunks = splitScore(box.homeScore, periods.size, rng)
        val awayChunks = splitScore(box.awayScore, periods.size, rng)
        val homeStar = homeRoster.maxByOrNull { it.rating }?.name ?: home.name
        val awayStar = awayRoster.maxByOrNull { it.rating }?.name ?: away.name

        periods.forEachIndexed { idx, period ->
            val hAdd = homeChunks[idx]
            val aAdd = awayChunks[idx]
            val hMid = (hAdd / 2)
            val aMid = (aAdd / 2)

            runningHome += hMid
            runningAway += aMid
            val midLeader = if (runningHome >= runningAway) home.abbreviation else away.abbreviation
            val midStar = if (runningHome >= runningAway) homeStar else awayStar
            events += PlayByPlayEvent(
                id = "${game.id}_pbp_${idx}_mid",
                periodLabel = period,
                clockLabel = "MID",
                scoringTeamAbbr = midLeader,
                headline = "$midStar sparks a swing for $midLeader in $period!",
                homeScore = runningHome,
                awayScore = runningAway,
                isKeyMoment = (idx == periods.lastIndex)
            )

            runningHome += (hAdd - hMid)
            runningAway += (aAdd - aMid)
            val endLead = when {
                runningHome > runningAway -> "${home.abbreviation} leads"
                runningAway > runningHome -> "${away.abbreviation} leads"
                else -> "Deadlocked"
            }
            events += PlayByPlayEvent(
                id = "${game.id}_pbp_${idx}_end",
                periodLabel = period,
                clockLabel = "END",
                scoringTeamAbbr = if (hAdd >= aAdd) home.abbreviation else away.abbreviation,
                headline = "End of $period — $endLead ($runningAway–$runningHome).",
                homeScore = runningHome,
                awayScore = runningAway,
                isKeyMoment = (idx == periods.lastIndex - 1)
            )
        }

        val isOvertime = box.periodSplits.size > sportMeta.periodHeaders.size || box.shootoutWinnerId != null
        val winner = if (box.homeScore >= box.awayScore) home else away
        events += PlayByPlayEvent(
            id = "${game.id}_pbp_final",
            periodLabel = if (isOvertime) sportMeta.overtimeLabel else "FINAL",
            clockLabel = "0:00",
            scoringTeamAbbr = winner.abbreviation,
            headline = "FINAL: ${winner.city} ${winner.name} wins ${box.awayScore}–${box.homeScore}! MVP: ${box.mvpName}.",
            homeScore = box.homeScore,
            awayScore = box.awayScore,
            isKeyMoment = true
        )

        return LiveBroadcastSession(
            game = game.copy(played = true, boxScore = box),
            finalBoxScore = box,
            events = events
        )
    }

    private fun splitScore(total: Int, parts: Int, rng: Random): List<Int> {
        if (parts <= 0) return emptyList()
        val result = IntArray(parts)
        var remaining = total
        for (i in 0 until parts - 1) {
            val avg = remaining.toFloat() / (parts - i)
            val share = if (remaining <= 0) 0 else (avg + rng.nextInt(-2, 3)).toInt().coerceIn(0, remaining)
            result[i] = share
            remaining -= share
        }
        result[parts - 1] = remaining.coerceAtLeast(0)
        return result.toList()
    }
}
