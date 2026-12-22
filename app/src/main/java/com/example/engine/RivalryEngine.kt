package com.example.engine

import com.example.model.LeagueState
import com.example.model.RivalryRecord
import com.example.model.ScheduledGame
import com.example.model.Team
import kotlin.math.abs

/**
 * Tracks franchise rivalries, head-to-head series records, heat meters (0..100),
 * playoff rematches, and scheduled-game hype boosts.
 */
object RivalryEngine {

    private fun pairId(idA: String, idB: String): String =
        if (idA <= idB) "riv_${idA}_$idB" else "riv_${idB}_$idA"

    /** Seeds marquee opening rivalries if none exist yet (e.g., new or legacy league). */
    fun ensureSeedRivalries(state: LeagueState): LeagueState {
        if (state.rivalries.isNotEmpty() || state.teams.size < 2) return state
        val byDiv = state.teams.groupBy { it.divisionId }.values.filter { it.size >= 2 }
        val seeded = mutableListOf<RivalryRecord>()

        byDiv.take(3).forEachIndexed { idx, divTeams ->
            val a = divTeams[0]
            val b = divTeams[1]
            val title = when (idx) {
                0 -> "Division Crown Showdown"
                1 -> "Metropolitan Derby"
                else -> "Classic Grudge Match"
            }
            seeded += RivalryRecord(
                id = pairId(a.id, b.id),
                teamAId = a.id,
                teamBId = b.id,
                teamAAbbr = a.abbreviation,
                teamBAbbr = b.abbreviation,
                label = title,
                heat = 52 + idx * 6,
                storylineNote = "Longstanding ${a.city}–${b.city} division clash."
            )
        }
        if (seeded.isEmpty()) {
            val a = state.teams[0]
            val b = state.teams[1]
            seeded += RivalryRecord(
                id = pairId(a.id, b.id),
                teamAId = a.id,
                teamBId = b.id,
                teamAAbbr = a.abbreviation,
                teamBAbbr = b.abbreviation,
                label = "Founders' Rivalry",
                heat = 55,
                storylineNote = "Flagship head-to-head spotlight matchup."
            )
        }
        return state.copy(rivalries = seeded)
    }

    /** Records a completed game result and heats up close/playoff/division matchups. */
    fun recordGameResult(
        state: LeagueState,
        game: ScheduledGame,
        homeTeam: Team,
        awayTeam: Team,
        homeScore: Int,
        awayScore: Int,
        isPlayoff: Boolean
    ): LeagueState {
        val margin = abs(homeScore - awayScore)
        val sameDiv = homeTeam.divisionId == awayTeam.divisionId
        val id = pairId(homeTeam.id, awayTeam.id)
        val existing = state.rivalries.find { it.id == id }

        // Only create new rivalry entries for playoff games, close divisional games, or high-hype clashes
        if (existing == null && !isPlayoff && !(sameDiv && margin <= 7) && game.hypeScore < 82) {
            return state
        }

        val canonicalA = if (homeTeam.id <= awayTeam.id) homeTeam else awayTeam
        val canonicalB = if (homeTeam.id <= awayTeam.id) awayTeam else homeTeam
        val winnerId = if (homeScore >= awayScore) homeTeam.id else awayTeam.id
        val aWon = winnerId == canonicalA.id

        val heatGain = (if (isPlayoff) 18 else 6) +
            (if (margin <= 4) 10 else if (margin <= 8) 5 else 2) +
            (if (sameDiv) 4 else 0)

        val base = existing ?: RivalryRecord(
            id = id,
            teamAId = canonicalA.id,
            teamBId = canonicalB.id,
            teamAAbbr = canonicalA.abbreviation,
            teamBAbbr = canonicalB.abbreviation,
            label = if (isPlayoff) "Playoff Blood Feud" else if (sameDiv) "${canonicalA.city}–${canonicalB.city} Grudge" else "Prime-Time Rematch",
            heat = 28
        )

        val nextStreak = if (base.streakTeamId == winnerId) base.streakCount + 1 else 1
        val winnerAbbr = if (aWon) canonicalA.abbreviation else canonicalB.abbreviation
        val nextHeat = (base.heat + heatGain).coerceIn(0, 100)
        val storyline = when {
            isPlayoff && margin <= 5 -> "Instant classic playoff thriller (${homeScore}-${awayScore})!"
            isPlayoff -> "Postseason series fuels bitter rematch hype."
            nextStreak >= 3 -> "$winnerAbbr owns a $nextStreak-game rivalry winning streak."
            margin <= 3 -> "Buzzer-beater finish (${homeScore}-${awayScore}) boiled tensions over."
            else -> "Latest chapter in a heated ${canonicalA.abbreviation}/${canonicalB.abbreviation} clash."
        }

        val updated = base.copy(
            teamAAbbr = canonicalA.abbreviation,
            teamBAbbr = canonicalB.abbreviation,
            heat = nextHeat,
            totalMeetings = base.totalMeetings + 1,
            teamAWins = base.teamAWins + if (aWon) 1 else 0,
            teamBWins = base.teamBWins + if (!aWon) 1 else 0,
            playoffMeetings = base.playoffMeetings + if (isPlayoff) 1 else 0,
            lastScoreSummary = "${homeTeam.abbreviation} $homeScore – $awayScore ${awayTeam.abbreviation}",
            lastPlayedYear = state.year,
            lastPlayedWeek = game.week,
            streakTeamId = winnerId,
            streakCount = nextStreak,
            storylineNote = storyline
        )

        val nextList = (state.rivalries.filterNot { it.id == id } + updated)
            .sortedByDescending { it.heat }
            .take(18)
        return state.copy(rivalries = nextList)
    }

    /** Returns hype bonus (+8..+16) when two teams share an active heated rivalry. */
    fun matchupHypeBonus(state: LeagueState, homeId: String, awayId: String): Int {
        val riv = state.rivalries.find { it.id == pairId(homeId, awayId) } ?: return 0
        return when {
            riv.heat >= 85 -> 16
            riv.heat >= 65 -> 12
            riv.heat >= 45 -> 8
            else -> 0
        }
    }
}
