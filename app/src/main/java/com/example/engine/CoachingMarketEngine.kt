package com.example.engine

import com.example.data.NamePools
import com.example.model.CoachCandidate
import com.example.model.HeadCoach
import com.example.model.LeagueState
import com.example.model.NewsItem
import com.example.model.SportsConfig
import com.example.model.Team
import kotlin.math.roundToInt
import kotlin.random.Random

data class HotSeatTeamRow(
    val team: Team,
    val pressureScore: Int, // 0..100
    val reason: String,
    val schemeFitLabel: String
)

/**
 * Manages the Coaching Hot-Seat tracker, hiring market candidates, and scheme fit bonuses.
 */
object CoachingMarketEngine {

    private val specialties = listOf(
        "Playoff Strategist",
        "Youth Development",
        "Cap Maximizer",
        "Locker Room Culture",
        "Media Darling",
        "Defensive Architect"
    )

    fun ensureCandidates(state: LeagueState, rng: Random = Random(state.year * 97L + state.week)): List<CoachCandidate> {
        if (state.coachMarket.size >= 4) return state.coachMarket
        val needed = 6 - state.coachMarket.size
        val generated = (0 until needed).map { idx ->
            val scheme = SportsConfig.coachSchemes[(idx + rng.nextInt(SportsConfig.coachSchemes.size)) % SportsConfig.coachSchemes.size]
            val rep = rng.nextInt(64, 94)
            val buyout = ((rep - 52) * 0.18).coerceIn(1.5, 8.5).let { (it * 10.0).roundToInt() / 10.0 }
            val impact = when (scheme) {
                "Pace & Space" -> "+2 Offense • +3 TV Hype"
                "Grind-It-Out" -> "+2 Defense • -10% Fatigue"
                "Player Developer" -> "+1 Youth Growth • +4 Union"
                else -> "+3 Discipline • +4 Owners"
            }
            CoachCandidate(
                id = "coach_${state.year}_${state.week}_${idx}_${rng.nextInt(100, 999)}",
                name = "${NamePools.coachFirstNames.random(rng)} ${NamePools.coachLastNames.random(rng)}",
                scheme = scheme,
                reputation = rep,
                specialty = specialties.random(rng),
                buyoutMillions = buyout,
                expectedImpact = impact
            )
        }
        return state.coachMarket + generated
    }

    fun schemeFitBonus(team: Team, rosterAvgAge: Double): Pair<Int, String> = when (team.headCoach.scheme) {
        "Player Developer" -> if (rosterAvgAge <= 26.5) 2 to "Strong Fit (+2 Youth)" else 1 to "Steady (+1 Dev)"
        "Pace & Space" -> if (team.marketTier == "big") 2 to "Strong Fit (+2 Showtime)" else 1 to "Good (+1 Pace)"
        "Grind-It-Out" -> if (team.stadiumCondition < 60 || team.marketTier == "small") 2 to "Strong Fit (+2 Grit)" else 1 to "Good (+1 Def)"
        else -> if (team.ownerGroup.individualApproval >= 60) 1 to "Aligned (+1 Discipline)" else 0 to "Tense Fit"
    }

    fun hotSeatTeams(state: LeagueState): List<HotSeatTeamRow> {
        return state.teams.map { team ->
            val gp = team.wins + team.losses + team.ties
            val roster = state.players.filter { it.teamId == team.id }
            val avgAge = if (roster.isNotEmpty()) roster.map { it.age }.average() else 26.0
            val winPct = if (gp > 0) team.wins.toDouble() / gp else 0.5
            val lossPressure = if (gp >= 3) ((0.55 - winPct) * 120.0).roundToInt().coerceIn(0, 65) else 15
            val repPressure = ((75 - team.headCoach.reputation) * 0.9).roundToInt().coerceIn(0, 35)
            val ownerPressure = if (team.ownerGroup.individualApproval < 45) 18 else 0
            val score = (lossPressure + repPressure + ownerPressure).coerceIn(5, 100)
            val reason = when {
                gp >= 3 && team.losses > team.wins + 2 -> "Struggling (${team.wins}-${team.losses})"
                team.headCoach.reputation < 62 -> "Low Reputation (${team.headCoach.reputation})"
                ownerPressure > 0 -> "Impatient Ownership"
                else -> "Routine Evaluation"
            }
            val (_, fitLabel) = schemeFitBonus(team, avgAge)
            HotSeatTeamRow(team = team, pressureScore = score, reason = reason, schemeFitLabel = fitLabel)
        }.sortedByDescending { it.pressureScore }
    }

    fun hireCoach(state: LeagueState, teamId: String, candidate: CoachCandidate): LeagueState {
        val team = state.teams.find { it.id == teamId } ?: return state
        if (state.leagueCash < candidate.buyoutMillions) return state

        val nextCash = ((state.leagueCash - candidate.buyoutMillions) * 10.0).roundToInt() / 10.0
        val ownerBump = if (candidate.scheme == "Hardliner") 6 else 3
        val fanBump = if (candidate.scheme == "Pace & Space") 4 else 2
        val unionBump = if (candidate.scheme == "Player Developer") 4 else if (candidate.scheme == "Hardliner") -2 else 1

        val updatedTeams = state.teams.map { t ->
            if (t.id == teamId) {
                t.copy(
                    headCoach = HeadCoach(
                        name = candidate.name,
                        scheme = candidate.scheme,
                        reputation = candidate.reputation
                    ),
                    ownerGroup = t.ownerGroup.copy(
                        individualApproval = (t.ownerGroup.individualApproval + ownerBump).coerceIn(5, 100)
                    )
                )
            } else t
        }
        val remainingPool = state.coachMarket.filterNot { it.id == candidate.id }
        val updatedPlayers = state.players.map { p ->
            if (p.teamId == teamId) p.copy(morale = (p.morale + 5).coerceIn(10, 100)) else p
        }
        return state.copy(
            leagueCash = nextCash,
            teams = updatedTeams,
            players = updatedPlayers,
            coachMarket = remainingPool,
            fanSentiment = (state.fanSentiment + fanBump).coerceIn(0, 100),
            unionHappiness = (state.unionHappiness + unionBump).coerceIn(0, 100),
            tvHype = (state.tvHype + if (candidate.scheme == "Pace & Space") 3 else 1).coerceIn(0, 100),
            newsTicker = NewsTickerHelper.prepend(
                state.newsTicker,
                NewsItem(
                    id = "n_hire_${state.year}_${state.week}_${team.abbreviation}",
                    year = state.year,
                    week = state.week,
                    category = "BUSINESS",
                    headline = "COACHING HIRE: ${team.abbreviation} lands ${candidate.name} (${candidate.scheme}, ${candidate.reputation} REP, -$${candidate.buyoutMillions}M).",
                    targetType = "team",
                    targetId = team.id
                )
            )
        )
    }
}
