package com.example.engine

import com.example.model.*
import kotlin.math.roundToInt
import kotlin.random.Random

object BoxScoreGenerator {

    private data class SchemeModifiers(
        val ratingBonus: Double,
        val ownPaceMult: Double,
        val oppPaceMult: Double
    )

    private fun schemeModifiers(scheme: String): SchemeModifiers = when (scheme) {
        "AirRaid" -> SchemeModifiers(ratingBonus = 1.4, ownPaceMult = 1.10, oppPaceMult = 1.04)
        "TempoBlitz" -> SchemeModifiers(ratingBonus = 1.0, ownPaceMult = 1.12, oppPaceMult = 1.08)
        "GrindItOut" -> SchemeModifiers(ratingBonus = 1.3, ownPaceMult = 0.90, oppPaceMult = 0.88)
        "SmallBall" -> SchemeModifiers(ratingBonus = 1.1, ownPaceMult = 1.07, oppPaceMult = 1.03)
        else -> SchemeModifiers(ratingBonus = 0.8, ownPaceMult = 1.0, oppPaceMult = 1.0)
    }

    /**
     * Score-First Box Score Engine:
     * 1. Computes final scores first using team ratings, team fatigue, headCoach.scheme,
     *    cinderellaBuffWeeks, and the home team's conferenceRules (Asymmetric Conference Rules).
     * 2. Generates exact period/inning splits matching the final scores.
     * 3. Reverse-generates individual player stats from usageRate so player totals reconcile
     *    to the team's final score.
     */
    fun simulateGame(
        game: ScheduledGame,
        home: Team,
        away: Team,
        homeRoster: List<Player>,
        awayRoster: List<Player>,
        state: LeagueState,
        rng: Random
    ): BoxScore {
        val sportMeta = SportsConfig.sports[state.sport] ?: SportsConfig.sports.getValue("football")
        val homeConfRules = state.alignment.conferenceRules[home.conferenceId].orEmpty()
        val effectiveRules = (state.alignment.leagueRules + homeConfRules).toSet()

        val hasHighScoring = "designated_offense" in effectiveRules
        val hasPaceClock = "pace_clock" in effectiveRules
        val hasOvertimeShootout = "overtime_shootout" in effectiveRules
        val hasSafetyProtocol = "player_safety_protocol" in effectiveRules

        val rulePaceBoost = (if (hasHighScoring) 1.15 else 1.0) *
            (if (hasPaceClock) 1.06 else 1.0) *
            (if (hasSafetyProtocol) 0.97 else 1.0)

        val homeActive = homeRoster.filter { it.injuryWeeks == 0 && !it.bannedForLife }
        val awayActive = awayRoster.filter { it.injuryWeeks == 0 && !it.bannedForLife }

        val homeScheme = schemeModifiers(home.headCoach.scheme)
        val awayScheme = schemeModifiers(away.headCoach.scheme)

        val homeBaseRating = homeActive.map { it.rating }.average().takeIf { !it.isNaN() } ?: 75.0
        val awayBaseRating = awayActive.map { it.rating }.average().takeIf { !it.isNaN() } ?: 75.0

        val homeStrength = homeBaseRating +
            homeScheme.ratingBonus +
            (if (home.cinderellaBuffWeeks > 0) 6.0 else 0.0) -
            (home.fatigue * 0.14) + 2.2
        val awayStrength = awayBaseRating +
            awayScheme.ratingBonus +
            (if (away.cinderellaBuffWeeks > 0) 6.0 else 0.0) -
            (away.fatigue * 0.14)

        val diffBias = (homeStrength - awayStrength) / 3.8
        val homeScoringBoost = rulePaceBoost * homeScheme.ownPaceMult * awayScheme.oppPaceMult
        val awayScoringBoost = rulePaceBoost * awayScheme.ownPaceMult * homeScheme.oppPaceMult

        var homeRegScore = generateScore(sportMeta, diffBias, homeScoringBoost, rng)
        var awayRegScore = generateScore(sportMeta, -diffBias, awayScoringBoost, rng)

        var wentToOt = false
        var homeOtPts = 0
        var awayOtPts = 0

        // Prevent ties in basketball, baseball, hockey, playoffs, or when home conference/league enables showcase OT
        if (homeRegScore == awayRegScore && (state.sport != "football" || hasOvertimeShootout || game.isPlayoff)) {
            wentToOt = true
            val otMargin = when (state.sport) {
                "football" -> if (hasOvertimeShootout) 6 else 3
                "basketball" -> rng.nextInt(3, 8)
                else -> 1
            }
            val otLoserPts = if (state.sport == "basketball") rng.nextInt(6, 11) else 0
            if (homeStrength + rng.nextDouble(-3.0, 3.0) >= awayStrength) {
                homeOtPts = otLoserPts + otMargin
                awayOtPts = otLoserPts
            } else {
                homeOtPts = otLoserPts
                awayOtPts = otLoserPts + otMargin
            }
        }

        val homeScore = homeRegScore + homeOtPts
        val awayScore = awayRegScore + awayOtPts

        val periodSplits = buildPeriodSplits(
            sportMeta = sportMeta,
            homeReg = homeRegScore,
            awayReg = awayRegScore,
            wentToOt = wentToOt,
            homeOt = homeOtPts,
            awayOt = awayOtPts,
            rng = rng
        )

        val homeStats = reverseGeneratePlayerStats(
            sport = state.sport,
            roster = homeActive,
            teamScore = homeScore,
            scheme = home.headCoach.scheme,
            rng = rng
        )
        val awayStats = reverseGeneratePlayerStats(
            sport = state.sport,
            roster = awayActive,
            teamScore = awayScore,
            scheme = away.headCoach.scheme,
            rng = rng
        )
        val allStats = (homeStats + awayStats).sortedByDescending { it.gameGrade }

        val mvp = allStats.firstOrNull()
        val mvpSummary = if (mvp != null) {
            val h1 = sportMeta.statHeaders[0]
            val h2 = sportMeta.statHeaders[1]
            "${mvp.stat1} $h1, ${mvp.stat2} $h2"
        } else "Team Effort"

        val recordThreshold = state.recordBook["single_game_1"]?.value ?: 999
        val topStatPlayer = allStats.maxByOrNull { it.stat1 }
        val isRecord = topStatPlayer != null && topStatPlayer.stat1 > recordThreshold
        val recordNote = if (isRecord && topStatPlayer != null) {
            "NEW LEAGUE RECORD: ${topStatPlayer.playerName} posted ${topStatPlayer.stat1} ${sportMeta.statHeaders[0]}!"
        } else null

        val baseAttendance = when {
            game.isPlayoff -> 58000
            home.marketTier == "big" -> 42000
            home.marketTier == "medium" -> 31000
            else -> 22000
        }
        val sentimentFactor = (state.fanSentiment / 75.0).coerceIn(0.45, 1.25)
        val attendance = (baseAttendance * sentimentFactor + rng.nextInt(-2500, 3500)).toInt().coerceAtLeast(6500)

        val slotMult = when (game.broadcastSlot) {
            "primeTime", "Prime_Flagship" -> 4.2
            "streaming", "Global_Stream", "Pacific_Late" -> 2.3
            else -> 0.95
        }
        val viewers = ((slotMult * (state.tvHype / 60.0) * (game.hypeScore / 70.0)) * 10.0).roundToInt() / 10.0

        return BoxScore(
            gameId = game.id,
            week = game.week,
            homeScore = homeScore,
            awayScore = awayScore,
            mvpPlayerId = mvp?.playerId ?: "",
            mvpName = mvp?.playerName ?: "N/A",
            mvpSummary = mvpSummary,
            attendance = attendance,
            tvViewersMillions = viewers.coerceAtLeast(0.3),
            isPlayoff = game.isPlayoff,
            isRecordBreaking = isRecord,
            recordNote = recordNote,
            isScandalTagged = game.isFlaggedScandal,
            periodSplits = periodSplits,
            homeConferenceRulesApplied = homeConfRules,
            playerStats = allStats
        )
    }

    private fun generateScore(sportMeta: SportMeta, bias: Double, boost: Double, rng: Random): Int {
        val raw = (sportMeta.baseScore + bias + (rng.nextGaussianApprox() * (sportMeta.scoreSpread / 2.2))) * boost
        return when (sportMeta.id) {
            "football" -> raw.roundToInt().coerceIn(3, 56)
            "basketball" -> raw.roundToInt().coerceIn(78, 148)
            "baseball" -> raw.roundToInt().coerceIn(0, 14)
            else -> raw.roundToInt().coerceIn(0, 8)
        }
    }

    private fun buildPeriodSplits(
        sportMeta: SportMeta,
        homeReg: Int,
        awayReg: Int,
        wentToOt: Boolean,
        homeOt: Int,
        awayOt: Int,
        rng: Random
    ): List<PeriodSplit> {
        val labels = sportMeta.periodHeaders
        val homeParts = partitionInteger(homeReg, labels.size, rng)
        val awayParts = partitionInteger(awayReg, labels.size, rng)
        val splits = labels.mapIndexed { idx, lbl ->
            PeriodSplit(label = lbl, homeScore = homeParts[idx], awayScore = awayParts[idx])
        }.toMutableList()
        if (wentToOt) {
            splits.add(PeriodSplit(label = sportMeta.overtimeLabel, homeScore = homeOt, awayScore = awayOt))
        }
        return splits
    }

    private fun partitionInteger(total: Int, buckets: Int, rng: Random): IntArray {
        val out = IntArray(buckets)
        if (total <= 0 || buckets <= 0) return out
        val weights = DoubleArray(buckets) { 0.7 + rng.nextDouble() * 0.6 }
        val wSum = weights.sum()
        var assigned = 0
        for (i in 0 until buckets - 1) {
            val part = ((total * weights[i]) / wSum).toInt().coerceAtMost(total - assigned)
            out[i] = part
            assigned += part
        }
        out[buckets - 1] = (total - assigned).coerceAtLeast(0)
        return out
    }

    private fun allocateByUsage(total: Int, weights: List<Double>): IntArray {
        val n = weights.size
        val out = IntArray(n)
        if (total <= 0 || n == 0) return out
        val sumW = weights.sum().coerceAtLeast(1.0)
        val exact = weights.map { (total * it) / sumW }
        val remainders = exact.mapIndexed { idx, v ->
            out[idx] = v.toInt()
            idx to (v - out[idx])
        }.sortedByDescending { it.second }

        var left = total - out.sum()
        var ptr = 0
        while (left > 0 && remainders.isNotEmpty()) {
            out[remainders[ptr % remainders.size].first]++
            left--
            ptr++
        }
        return out
    }

    /**
     * Reverse-generates player box score stats directly from usageRate so team totals match teamScore.
     */
    private fun reverseGeneratePlayerStats(
        sport: String,
        roster: List<Player>,
        teamScore: Int,
        scheme: String,
        rng: Random
    ): List<BoxScorePlayerStat> {
        val active = roster.take(7)
        if (active.isEmpty()) return emptyList()

        return when (sport) {
            "basketball" -> {
                val weights = active.map { p ->
                    val schemeBoost = if (scheme == "SmallBall" && p.position in listOf("PG", "SG", "SF")) 1.15 else 1.0
                    (p.usageRate * (p.rating / 80.0) * schemeBoost).coerceAtLeast(10.0)
                }
                val ptsAlloc = allocateByUsage(teamScore, weights)
                active.mapIndexed { idx, p ->
                    val pts = ptsAlloc[idx]
                    val maxThrees = pts / 3
                    val rawThrees = ((pts * (if (p.position in listOf("PG", "SG", "SF")) 0.25 else 0.12)) / 3.0 + rng.nextInt(0, 2)).toInt()
                    val threes = rawThrees.coerceIn(0, maxThrees)
                    val reb = ((4.0 + (p.usageRate / 35.0)) * (if (p.position in listOf("PF", "C")) 1.5 else 0.85) + rng.nextInt(0, 5)).roundToInt()
                    val ast = ((2.5 + (p.usageRate / 40.0)) * (if (p.position in listOf("PG", "SG")) 1.5 else 0.7) + rng.nextInt(0, 4)).roundToInt()
                    val grade = 55.0 + pts * 1.1 + reb * 1.2 + ast * 1.5
                    BoxScorePlayerStat(p.id, p.name, p.teamId, p.position, pts, reb, ast, threes, (grade * 10.0).roundToInt() / 10.0)
                }
            }

            "football" -> {
                val totalTds = (teamScore / 7).coerceAtLeast(0)
                val qbs = active.filter { it.position == "QB" }
                val skillPlayers = active.filter { it.position in listOf("RB", "WR", "TE") }.ifEmpty { active }
                val skillWeights = skillPlayers.map { (it.usageRate * (it.rating / 80.0)).coerceAtLeast(10.0) }
                val skillTds = allocateByUsage(totalTds, skillWeights)
                val tdMap = skillPlayers.mapIndexed { i, p -> p.id to skillTds[i] }.toMap()
                val recTdSum = skillPlayers.filter { it.position in listOf("WR", "TE") }.sumOf { tdMap[it.id] ?: 0 }
                val airRaidMult = if (scheme == "AirRaid") 1.18 else if (scheme == "GrindItOut") 0.88 else 1.0

                val skillYardsTotal = ((teamScore * 14.5 + 180) * airRaidMult).roundToInt().coerceAtLeast(120)
                val skillYdsAlloc = allocateByUsage(skillYardsTotal, skillWeights)
                val ydsMap = skillPlayers.mapIndexed { i, p -> p.id to skillYdsAlloc[i] }.toMap()
                val totalPassingYds = skillPlayers.filter { it.position in listOf("WR", "TE") }.sumOf { ydsMap[it.id] ?: 0 }
                    .coerceAtLeast((140 * airRaidMult).toInt())

                active.map { p ->
                    val (s1, s2, s3, s4) = when (p.position) {
                        "QB" -> {
                            val qbPassYds = if (qbs.size <= 1) totalPassingYds else totalPassingYds / qbs.size
                            val qbPassTds = if (qbs.size <= 1) recTdSum else recTdSum / qbs.size
                            listOf(qbPassYds, qbPassTds, 0, 0)
                        }
                        "RB", "WR", "TE" -> {
                            val y = ydsMap[p.id] ?: 45
                            val td = tdMap[p.id] ?: 0
                            val rec = if (p.position == "RB") rng.nextInt(1, 5) else (y / 14).coerceIn(2, 12)
                            listOf(y, td, rec, 0)
                        }
                        else -> listOf(0, 0, 0, ((p.usageRate / 12.0) + rng.nextInt(3, 8)).roundToInt())
                    }
                    val grade = 60.0 + (s1 / 12.0) + (s2 * 7.5) + (s4 * 1.8)
                    BoxScorePlayerStat(p.id, p.name, p.teamId, p.position, s1, s2, s3, s4, (grade * 10.0).roundToInt() / 10.0)
                }
            }

            "baseball" -> {
                val hitters = active.filter { it.position !in listOf("SP", "RP") }.ifEmpty { active }
                val hitterWeights = hitters.map { (it.usageRate * (it.rating / 80.0)).coerceAtLeast(10.0) }
                val rbiAlloc = allocateByUsage(teamScore, hitterWeights)
                val rbiMap = hitters.mapIndexed { i, p -> p.id to rbiAlloc[i] }.toMap()

                active.map { p ->
                    val (s1, s2, s3, s4) = if (p.position in listOf("SP", "RP")) {
                        val so = ((p.rating / 12.0) + rng.nextInt(1, 5)).roundToInt().coerceIn(2, 12)
                        listOf(0, 0, 0, so)
                    } else {
                        val rbi = rbiMap[p.id] ?: 0
                        val hr = if (rbi > 0 && rng.nextFloat() < 0.45f) rng.nextInt(1, minOf(rbi, 2) + 1) else 0
                        val hits = (hr + (if (rbi > hr) 1 else 0) + (if (rng.nextFloat() < p.usageRate / 150f) 1 else 0)).coerceIn(hr, 4)
                        val so = rng.nextInt(0, 2)
                        listOf(hits, hr, rbi, so)
                    }
                    val grade = 58.0 + s1 * 6.0 + s2 * 12.0 + s3 * 4.0 + (if (p.position in listOf("SP", "RP")) s4 * 2.5 else 0.0)
                    BoxScorePlayerStat(p.id, p.name, p.teamId, p.position, s1, s2, s3, s4, (grade * 10.0).roundToInt() / 10.0)
                }
            }

            else -> { // hockey
                val skaters = active.filter { it.position != "G" }.ifEmpty { active }
                val skaterWeights = skaters.map { (it.usageRate * (it.rating / 80.0)).coerceAtLeast(10.0) }
                val goalAlloc = allocateByUsage(teamScore, skaterWeights)
                val goalMap = skaters.mapIndexed { i, p -> p.id to goalAlloc[i] }.toMap()
                val totalAssistsTarget = (teamScore * 1.5).roundToInt()
                val assistAlloc = allocateByUsage(totalAssistsTarget, skaterWeights)
                val assistMap = skaters.mapIndexed { i, p -> p.id to assistAlloc[i] }.toMap()

                active.map { p ->
                    val (g, a, pts, sog) = if (p.position == "G") {
                        listOf(0, 0, 0, rng.nextInt(22, 38))
                    } else {
                        val goals = goalMap[p.id] ?: 0
                        val assists = assistMap[p.id] ?: 0
                        val shots = (goals + (p.usageRate / 24) + rng.nextInt(0, 3)).coerceAtLeast(goals)
                        listOf(goals, assists, goals + assists, shots)
                    }
                    val grade = 60.0 + g * 11.0 + a * 7.0 + (if (p.position == "G") 8.0 else sog * 0.8)
                    BoxScorePlayerStat(p.id, p.name, p.teamId, p.position, g, a, pts, sog, (grade * 10.0).roundToInt() / 10.0)
                }
            }
        }
    }

    private fun Random.nextGaussianApprox(): Double {
        return (nextDouble() + nextDouble() + nextDouble() - 1.5) * 1.35
    }
}
