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
        "Pace & Space", "AirRaid", "TempoBlitz", "SmallBall" ->
            SchemeModifiers(ratingBonus = 1.2, ownPaceMult = 1.12, oppPaceMult = 1.06)
        "Grind-It-Out", "GrindItOut" ->
            SchemeModifiers(ratingBonus = 1.3, ownPaceMult = 0.89, oppPaceMult = 0.86)
        "Player Developer" ->
            SchemeModifiers(ratingBonus = 0.9, ownPaceMult = 1.03, oppPaceMult = 1.01)
        "Hardliner" ->
            SchemeModifiers(ratingBonus = 1.5, ownPaceMult = 0.97, oppPaceMult = 0.95)
        else -> SchemeModifiers(ratingBonus = 0.9, ownPaceMult = 1.0, oppPaceMult = 1.0)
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
        var wentToPk = false
        var homePk = 0
        var awayPk = 0
        var penaltySummary: String? = null
        var shootoutWinnerId: String? = null

        // Regular-season Football & Soccer allow draws unless showcase OT is enabled.
        // Knockout/playoff games always decide a winner (Soccer uses Extra Time + Penalty Shootout).
        val allowDrawHere = !game.isPlayoff && (state.sport == "football" || state.sport == "soccer") && !hasOvertimeShootout
        if (homeRegScore == awayRegScore && !allowDrawHere) {
            wentToOt = true
            if (state.sport == "soccer") {
                // Extra Time (30 min): chance of goal(s)
                if (rng.nextFloat() < 0.35f) {
                    if (homeStrength + rng.nextDouble(-3.0, 3.0) >= awayStrength) homeOtPts = 1 else awayOtPts = 1
                }
                if (homeRegScore + homeOtPts == awayRegScore + awayOtPts) {
                    wentToPk = true
                    val homeWinsPk = (homeStrength + rng.nextDouble(-4.0, 4.0)) >= awayStrength
                    val loserPk = rng.nextInt(3, 5)
                    val winnerPk = loserPk + 1
                    homePk = if (homeWinsPk) winnerPk else loserPk
                    awayPk = if (homeWinsPk) loserPk else winnerPk
                    shootoutWinnerId = if (homeWinsPk) home.id else away.id
                    val winAbbr = if (homeWinsPk) home.abbreviation else away.abbreviation
                    penaltySummary = "$winAbbr wins PK $homePk-$awayPk"
                }
            } else {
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
            wentToPk = wentToPk,
            homePk = homePk,
            awayPk = awayPk,
            rng = rng
        )

        val homeStats = reverseGeneratePlayerStats(
            sport = state.sport,
            roster = homeActive,
            teamScore = homeScore,
            oppScore = awayScore,
            wentToEt = wentToOt,
            scheme = home.headCoach.scheme,
            rng = rng
        )
        val awayStats = reverseGeneratePlayerStats(
            sport = state.sport,
            roster = awayActive,
            teamScore = awayScore,
            oppScore = homeScore,
            wentToEt = wentToOt,
            scheme = away.headCoach.scheme,
            rng = rng
        )
        val allStats = (homeStats + awayStats).sortedByDescending { it.gameGrade }

        val nickMap = (homeRoster + awayRoster).associate { it.id to it.displayNameWithNickname() }
        val mvp = allStats.firstOrNull()
        val mvpDisplayName = mvp?.let { nickMap[it.playerId] ?: it.playerName } ?: "N/A"
        val mvpSummary = if (mvp != null) {
            val h1 = sportMeta.statHeaders[0]
            val h2 = sportMeta.statHeaders[1]
            "${mvp.stat1} $h1, ${mvp.stat2} $h2"
        } else "Team Effort"

        val recordThreshold = state.recordBook["single_game_1"]?.value ?: 999
        val topStatPlayer = allStats.maxByOrNull { it.stat1 }
        val isRecord = topStatPlayer != null && topStatPlayer.stat1 > recordThreshold
        val recordNote = if (isRecord && topStatPlayer != null) {
            val recName = nickMap[topStatPlayer.playerId] ?: topStatPlayer.playerName
            "NEW LEAGUE RECORD: $recName posted ${topStatPlayer.stat1} ${sportMeta.statHeaders[0]}!"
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
            mvpName = mvpDisplayName,
            mvpSummary = mvpSummary,
            attendance = attendance,
            tvViewersMillions = viewers.coerceAtLeast(0.3),
            isPlayoff = game.isPlayoff,
            isRecordBreaking = isRecord,
            recordNote = recordNote,
            isScandalTagged = game.isFlaggedScandal,
            periodSplits = periodSplits,
            homeConferenceRulesApplied = homeConfRules,
            playerStats = allStats,
            penaltySummary = penaltySummary,
            shootoutWinnerId = shootoutWinnerId
        )
    }

    private fun generateScore(sportMeta: SportMeta, bias: Double, boost: Double, rng: Random): Int {
        val raw = (sportMeta.baseScore + bias + (rng.nextGaussianApprox() * (sportMeta.scoreSpread / 2.2))) * boost
        return when (sportMeta.id) {
            "football" -> raw.roundToInt().coerceIn(3, 56)
            "basketball" -> raw.roundToInt().coerceIn(78, 148)
            "baseball" -> raw.roundToInt().coerceIn(0, 14)
            "soccer" -> raw.roundToInt().coerceIn(0, 6)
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
        wentToPk: Boolean,
        homePk: Int,
        awayPk: Int,
        rng: Random
    ): List<PeriodSplit> {
        val labels = sportMeta.periodHeaders
        val homeParts = partitionInteger(homeReg, labels.size, rng)
        val awayParts = partitionInteger(awayReg, labels.size, rng)
        val splits = labels.mapIndexed { idx, lbl ->
            PeriodSplit(label = lbl, homeScore = homeParts[idx], awayScore = awayParts[idx])
        }.toMutableList()
        if (wentToOt) {
            val otLbl = if (sportMeta.id == "soccer") "ET" else sportMeta.overtimeLabel
            splits.add(PeriodSplit(label = otLbl, homeScore = homeOt, awayScore = awayOt))
        }
        if (wentToPk) {
            splits.add(PeriodSplit(label = "PK", homeScore = homePk, awayScore = awayPk))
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
        oppScore: Int,
        wentToEt: Boolean,
        scheme: String,
        rng: Random
    ): List<BoxScorePlayerStat> {
        val active = roster.take(7)
        if (active.isEmpty()) return emptyList()

        return when (sport) {
            "basketball" -> {
                val weights = active.map { p ->
                    val schemeBoost = if (scheme in listOf("Pace & Space", "SmallBall") && p.position in listOf("PG", "SG", "SF")) 1.15 else 1.0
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
                val airRaidMult = if (scheme in listOf("Pace & Space", "AirRaid")) 1.18 else if (scheme in listOf("Grind-It-Out", "GrindItOut")) 0.88 else 1.0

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

            "soccer" -> {
                val outfield = active.filter { it.position != "GK" }.ifEmpty { active }
                val fieldWeights = outfield.map { p ->
                    val posMult = when (p.position) {
                        "FWD" -> 1.65
                        "MID" -> 1.15
                        else -> 0.45
                    }
                    (p.usageRate * (p.rating / 80.0) * posMult).coerceAtLeast(8.0)
                }
                val goalAlloc = allocateByUsage(teamScore, fieldWeights)
                val goalMap = outfield.mapIndexed { i, p -> p.id to goalAlloc[i] }.toMap()
                val assistTarget = (teamScore * 0.85).roundToInt()
                val assistAlloc = allocateByUsage(assistTarget, fieldWeights)
                val assistMap = outfield.mapIndexed { i, p -> p.id to assistAlloc[i] }.toMap()

                active.map { p ->
                    if (p.position == "GK") {
                        val saves = (2 + rng.nextInt(1, 6) + (3 - oppScore).coerceAtLeast(0)).coerceIn(1, 10)
                        val yc = if (rng.nextFloat() < 0.08f) 1 else 0
                        val min = if (wentToEt) 120 else 90
                        val grade = (62.0 + saves * 2.4 - oppScore * 3.0).coerceIn(50.0, 96.0)
                        BoxScorePlayerStat(
                            p.id, p.name, p.teamId, p.position,
                            stat1 = 0, stat2 = 0, stat3 = 0, stat4 = saves,
                            gameGrade = (grade * 10.0).roundToInt() / 10.0,
                            stat5 = yc, stat6 = 0, stat7 = min
                        )
                    } else {
                        val g = goalMap[p.id] ?: 0
                        val a = assistMap[p.id] ?: 0
                        val sh = (g + (if (p.position == "FWD") 2 else 1) + rng.nextInt(0, 3)).coerceAtLeast(g)
                        val yc = if (rng.nextFloat() < 0.16f) 1 else 0
                        val rc = if (yc == 1 && rng.nextFloat() < 0.10f) 1 else 0
                        val min = if (rc == 1) rng.nextInt(48, 86) else if (wentToEt) rng.nextInt(98, 121) else rng.nextInt(68, 91)
                        val grade = (60.0 + g * 12.0 + a * 7.5 + sh * 0.9 - yc * 1.5 - rc * 8.0).coerceIn(45.0, 99.0)
                        BoxScorePlayerStat(
                            p.id, p.name, p.teamId, p.position,
                            stat1 = g, stat2 = a, stat3 = sh, stat4 = 0,
                            gameGrade = (grade * 10.0).roundToInt() / 10.0,
                            stat5 = yc, stat6 = rc, stat7 = min
                        )
                    }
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
