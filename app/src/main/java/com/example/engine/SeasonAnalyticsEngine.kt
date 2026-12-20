package com.example.engine

import com.example.model.LeagueState
import com.example.model.ScheduledGame
import com.example.model.SeasonAnalyticsSnapshot
import com.example.model.SportsConfig
import com.example.model.Team
import kotlin.math.roundToInt

data class RuleImpactReport(
    val ruleId: String,
    val ruleName: String,
    val enactedYear: Int?,
    val beforeAvgScore: Double,
    val afterAvgScore: Double,
    val scoringDelta: Double,
    val beforeInjuries: Double,
    val afterInjuries: Double,
    val injuryDelta: Double,
    val beforeEfficiency: Double,
    val afterEfficiency: Double,
    val efficiencyLabel: String,
    val beforeFatigue: Double,
    val afterFatigue: Double,
    val hasBeforeAndAfter: Boolean
)

data class TeamRatingRow(
    val team: Team,
    val offRating: Double,
    val defRating: Double,
    val netRating: Double,
    val avgFatigue: Double,
    val record: String
)

/**
 * Computes end-of-regular-season analytics snapshots, rule impact before/after deltas,
 * and sortable current-season team offensive/defensive/fatigue ratings.
 */
object SeasonAnalyticsEngine {

    fun scoringUnit(sport: String): String = when (sport) {
        "basketball" -> "PPG"
        "baseball" -> "RPG"
        "hockey", "soccer" -> "GPG"
        else -> "PPG"
    }

    fun efficiencyLabel(sport: String): String = when (sport) {
        "basketball" -> "True Shooting %"
        "baseball" -> "OPS Proxy"
        "hockey" -> "Goals / 60"
        "soccer" -> "xG / 90"
        else -> "Pts / Drive"
    }

    private fun round1(v: Double): Double = (v * 10.0).roundToInt() / 10.0

    fun allActiveRuleIds(state: LeagueState): List<String> {
        val confRules = state.alignment.conferenceRules.values.flatten()
        return (state.alignment.leagueRules + confRules).distinct().sorted()
    }

    fun ruleDisplayName(ruleId: String): String {
        val found = SportsConfig.availableRules.find { it.id == ruleId }?.name
        if (found != null) return found
        return when (ruleId) {
            "overtime_shootout" -> "Asymmetric Showcase OT"
            "designated_offense" -> "Designated Offense (+15%)"
            else -> ruleId.split("_").joinToString(" ") { w ->
                w.replaceFirstChar { it.uppercase() }
            }
        }
    }

    fun allEverPassedRules(state: LeagueState): List<String> {
        val fromActive = allActiveRuleIds(state)
        val fromHistory = state.seasonAnalytics.flatMap { it.activeRules + it.newlyPassedRules }
        return (fromActive + fromHistory + state.pendingNewlyPassedRules).distinct()
    }

    fun computeSeasonSnapshot(
        state: LeagueState,
        schedule: List<ScheduledGame> = state.schedule,
        teams: List<Team> = state.teams
    ): SeasonAnalyticsSnapshot {
        val regGames = schedule.filter { !it.isPlayoff && it.played && it.boxScore != null }
        val totalTeamScores = regGames.sumOf { (it.boxScore?.homeScore ?: 0) + (it.boxScore?.awayScore ?: 0) }
        val avgScore = if (regGames.isNotEmpty()) totalTeamScores / (regGames.size * 2.0) else defaultBaseScore(state.sport)

        val effMetric = computeEfficiency(state.sport, avgScore, state.alignment.leagueRules)

        val teamsById = teams.associateBy { it.id }
        val scoredFor = mutableMapOf<String, MutableList<Int>>()
        val scoredAgainst = mutableMapOf<String, MutableList<Int>>()
        for (g in regGames) {
            val b = g.boxScore ?: continue
            scoredFor.getOrPut(g.homeId) { mutableListOf() }.add(b.homeScore)
            scoredAgainst.getOrPut(g.homeId) { mutableListOf() }.add(b.awayScore)
            scoredFor.getOrPut(g.awayId) { mutableListOf() }.add(b.awayScore)
            scoredAgainst.getOrPut(g.awayId) { mutableListOf() }.add(b.homeScore)
        }

        val topOffTeam = scoredFor.entries.maxByOrNull { (_, vals) -> vals.average() }
        val topDefTeam = scoredAgainst.entries.minByOrNull { (_, vals) -> vals.average() }
        val topOffStr = topOffTeam?.let { (tid, vals) ->
            val t = teamsById[tid]
            "${t?.abbreviation ?: "PRO"} (${round1(vals.average())})"
        } ?: teams.firstOrNull()?.let { "${it.abbreviation} (${round1(avgScore)})" } ?: "N/A"
        val topDefStr = topDefTeam?.let { (tid, vals) ->
            val t = teamsById[tid]
            "${t?.abbreviation ?: "PRO"} (${round1(vals.average())})"
        } ?: teams.lastOrNull()?.let { "${it.abbreviation} (${round1(avgScore)})" } ?: "N/A"

        val activeInjuries = state.players.count { it.injuryWeeks > 0 || it.careerInjuries > 0 }
        val avgFatigue = if (teams.isNotEmpty()) teams.map { it.fatigue }.average() else 0.0
        val activeRules = allActiveRuleIds(state)
        val prevRules = state.seasonAnalytics.lastOrNull()?.activeRules?.toSet().orEmpty()
        val newlyPassed = (state.pendingNewlyPassedRules + activeRules.filter { it !in prevRules }).distinct()

        return SeasonAnalyticsSnapshot(
            year = state.year,
            avgScore = round1(avgScore),
            efficiencyMetric = round1(effMetric),
            efficiencyLabel = efficiencyLabel(state.sport),
            activeRules = activeRules,
            newlyPassedRules = newlyPassed,
            injuryCount = activeInjuries,
            topOffense = topOffStr,
            topDefense = topDefStr,
            avgFatigue = round1(avgFatigue)
        )
    }

    private fun defaultBaseScore(sport: String): Double = when (sport) {
        "basketball" -> 108.0
        "baseball" -> 4.6
        "hockey" -> 3.1
        "soccer" -> 1.4
        else -> 22.5
    }

    private fun computeEfficiency(sport: String, avgScore: Double, rules: List<String>): Double {
        val ruleBoost = if ("designated_offense" in rules || "expanded_scoring" in rules) 0.03 else 0.0
        return when (sport) {
            "basketball" -> (54.0 + ((avgScore - 102.0) * 0.28) + ruleBoost * 45.0).coerceIn(42.0, 68.0)
            "baseball" -> (0.68 + ((avgScore - 4.0) * 0.045) + ruleBoost).coerceIn(0.55, 0.98)
            "hockey" -> avgScore.coerceIn(1.5, 6.5)
            "soccer" -> (avgScore * 0.96).coerceIn(0.6, 3.8)
            else -> (avgScore / 11.2).coerceIn(1.1, 3.8)
        }
    }

    fun analyzeRuleImpact(state: LeagueState, ruleId: String): RuleImpactReport {
        val snaps = state.seasonAnalytics.sortedBy { it.year }
        val enactedSnap = snaps.firstOrNull { ruleId in it.newlyPassedRules || ruleId in it.activeRules }
        val enactedYear = enactedSnap?.year

        val before = if (enactedYear != null) snaps.filter { it.year < enactedYear } else emptyList()
        val after = if (enactedYear != null) snaps.filter { it.year >= enactedYear } else snaps

        val bScore = if (before.isNotEmpty()) before.map { it.avgScore }.average() else defaultBaseScore(state.sport)
        val aScore = if (after.isNotEmpty()) after.map { it.avgScore }.average() else bScore
        val bInj = if (before.isNotEmpty()) before.map { it.injuryCount.toDouble() }.average() else 0.0
        val aInj = if (after.isNotEmpty()) after.map { it.injuryCount.toDouble() }.average() else bInj
        val bEff = if (before.isNotEmpty()) before.map { it.efficiencyMetric }.average() else computeEfficiency(state.sport, bScore, emptyList())
        val aEff = if (after.isNotEmpty()) after.map { it.efficiencyMetric }.average() else bEff
        val bFat = if (before.isNotEmpty()) before.map { it.avgFatigue }.average() else 0.0
        val aFat = if (after.isNotEmpty()) after.map { it.avgFatigue }.average() else bFat

        return RuleImpactReport(
            ruleId = ruleId,
            ruleName = ruleDisplayName(ruleId),
            enactedYear = enactedYear,
            beforeAvgScore = round1(bScore),
            afterAvgScore = round1(aScore),
            scoringDelta = round1(aScore - bScore),
            beforeInjuries = round1(bInj),
            afterInjuries = round1(aInj),
            injuryDelta = round1(aInj - bInj),
            beforeEfficiency = round1(bEff),
            afterEfficiency = round1(aEff),
            efficiencyLabel = efficiencyLabel(state.sport),
            beforeFatigue = round1(bFat),
            afterFatigue = round1(aFat),
            hasBeforeAndAfter = before.isNotEmpty() && after.isNotEmpty()
        )
    }

    fun computeCurrentTeamRatings(state: LeagueState): List<TeamRatingRow> {
        val regGames = state.schedule.filter { !it.isPlayoff && it.played }
        val gamesPlayedByTeam = mutableMapOf<String, Int>()
        for (g in regGames) {
            gamesPlayedByTeam[g.homeId] = (gamesPlayedByTeam[g.homeId] ?: 0) + 1
            gamesPlayedByTeam[g.awayId] = (gamesPlayedByTeam[g.awayId] ?: 0) + 1
        }
        val baseScore = defaultBaseScore(state.sport)
        return state.teams.map { t ->
            val gp = (gamesPlayedByTeam[t.id] ?: (t.wins + t.losses + t.ties)).coerceAtLeast(1)
            val off = if (t.wins + t.losses + t.ties > 0) t.pointsFor / gp.toDouble() else baseScore
            val def = if (t.wins + t.losses + t.ties > 0) t.pointsAgainst / gp.toDouble() else baseScore
            val rec = if (state.sport == "soccer") "${t.wins}-${t.losses}-${t.ties}" else "${t.wins}-${t.losses}"
            TeamRatingRow(
                team = t,
                offRating = round1(off),
                defRating = round1(def),
                netRating = round1(off - def),
                avgFatigue = round1(t.fatigue.toDouble()),
                record = rec
            )
        }
    }
}
