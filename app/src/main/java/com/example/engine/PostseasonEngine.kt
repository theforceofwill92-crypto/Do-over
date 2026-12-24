package com.example.engine

import com.example.model.*
import kotlin.math.roundToInt
import kotlin.random.Random

data class FinalsSeriesOutcome(
    val playedGames: List<ScheduledGame>,
    val championId: String,
    val runnerUpId: String,
    val finalScoreSummary: String,
    val mvpName: String,
    val gateCashEarned: Double,
    val hitGame7Jackpot: Boolean,
    val updatedTeams: Map<String, Team>,
    val updatedPlayers: List<Player>,
    val series: FinalsSeriesState = FinalsSeriesState(
        year = 0,
        label = "Finals",
        championId = championId,
        runnerUpId = runnerUpId,
        summary = finalScoreSummary,
        isBestOf7 = playedGames.size > 1,
        games = playedGames
    )
)

object PostseasonEngine {

    fun isWorldBracketActive(state: LeagueState): Boolean {
        if (state.alignment.worldChampionshipActive && state.alignment.conferences.size >= 2) return true
        val hasNa = state.teams.any { it.continentBloc == "NorthAmerica" }
        val hasOverseas = state.teams.any { it.continentBloc != "NorthAmerica" }
        return hasNa && hasOverseas && state.alignment.conferences.size >= 2
    }

    fun effectivePlayoffPreset(state: LeagueState, teamCount: Int = state.teams.size): String {
        return when (state.alignment.playoffPreset) {
            "pennant_only", "division_winners" -> "pennant_only"
            "expanded_14" -> when {
                teamCount >= 14 -> "expanded_14"
                teamCount >= 8 -> "wildcard"
                else -> "pennant_only"
            }
            else -> if (teamCount >= 8) "wildcard" else "pennant_only"
        }
    }

    fun effectivePlayoffFieldSize(state: LeagueState, teamCount: Int = state.teams.size): Int {
        return when (effectivePlayoffPreset(state, teamCount)) {
            "expanded_14" -> 14
            "wildcard" -> 8
            else -> minOf(4, teamCount)
        }
    }

    fun playoffFormatSummary(state: LeagueState): String {
        val requested = state.alignment.playoffPreset
        val effective = effectivePlayoffPreset(state)
        val fieldSize = effectivePlayoffFieldSize(state)
        return if (requested != effective) {
            val reqLabel = if (requested == "expanded_14") "14-team" else "8-team"
            "$fieldSize-Team Bracket (auto-sized from $reqLabel for ${state.teams.size} clubs)"
        } else {
            "$fieldSize-Team Bracket (${state.teams.size} clubs)"
        }
    }

    fun playoffRoundCount(state: LeagueState): Int {
        val base = when (effectivePlayoffPreset(state)) {
            "pennant_only", "division_winners" -> 2
            "expanded_14" -> 4
            else -> 3 // wildcard
        }
        return if (isWorldBracketActive(state) && state.alignment.worldChampionshipFormat == "finalFour" && base < 3) {
            3
        } else {
            base
        }
    }

    fun maxPlayoffWeekFor(state: LeagueState): Int {
        val regWeeks = SportsConfig.totalRegularWeeks(state.sport, state.alignment.byeWeeksPerTeam)
        return regWeeks + playoffRoundCount(state)
    }

    fun usesBestOf7Finals(state: LeagueState): Boolean {
        return if (isWorldBracketActive(state)) {
            state.alignment.worldChampionshipFormat == "split232"
        } else {
            state.alignment.finalsFormat == "bestOf7"
        }
    }

    fun isNeutralSuperBowlFinals(state: LeagueState): Boolean {
        return if (isWorldBracketActive(state)) {
            state.alignment.worldChampionshipFormat == "neutralSuperBowl"
        } else {
            state.alignment.finalsFormat == "superBowlNeutral"
        }
    }

    fun buildNextPlayoffRound(
        state: LeagueState,
        teams: List<Team>,
        roundWeek: Int,
        existingGames: List<ScheduledGame>,
        regWeeks: Int
    ): List<ScheduledGame> {
        val totalRounds = playoffRoundCount(state)
        val roundIndex = roundWeek - regWeeks
        val worldActive = isWorldBracketActive(state)
        val preset = effectivePlayoffPreset(state, teams.size)

        // Final Round
        if (roundIndex >= totalRounds) {
            return buildFinalsMatchup(state, teams, roundWeek, existingGames, worldActive)
        }

        // World Championship Mode: Regional Playoffs First!
        if (worldActive) {
            val naTeams = teams.filter { it.continentBloc == "NorthAmerica" }
                .sortedByDescending { it.wins * 1000 + (it.pointsFor - it.pointsAgainst) }
            val ovTeams = teams.filter { it.continentBloc != "NorthAmerica" }
                .sortedByDescending { it.wins * 1000 + (it.pointsFor - it.pointsAgainst) }

            if (roundIndex == 1 && totalRounds >= 3) {
                val games = mutableListOf<ScheduledGame>()
                if (naTeams.size >= 4) {
                    games += ScheduledGame("po_na_sf1", roundWeek, naTeams[0].id, naTeams[3].id, "primeTime", 91, isPlayoff = true, playoffRoundLabel = "North America Semi 1")
                    games += ScheduledGame("po_na_sf2", roundWeek, naTeams[1].id, naTeams[2].id, "streaming", 89, isPlayoff = true, playoffRoundLabel = "North America Semi 2")
                } else if (naTeams.size >= 2) {
                    games += ScheduledGame("po_na_f", roundWeek, naTeams[0].id, naTeams[1].id, "primeTime", 92, isPlayoff = true, playoffRoundLabel = "North America Final")
                }
                if (ovTeams.size >= 4) {
                    games += ScheduledGame("po_ov_sf1", roundWeek, ovTeams[0].id, ovTeams[3].id, "primeTime", 90, isPlayoff = true, playoffRoundLabel = "Overseas Semi 1", isOverseasShowcase = true)
                    games += ScheduledGame("po_ov_sf2", roundWeek, ovTeams[1].id, ovTeams[2].id, "streaming", 88, isPlayoff = true, playoffRoundLabel = "Overseas Semi 2", isOverseasShowcase = true)
                } else if (ovTeams.size >= 2) {
                    games += ScheduledGame("po_ov_f", roundWeek, ovTeams[0].id, ovTeams[1].id, "primeTime", 91, isPlayoff = true, playoffRoundLabel = "Overseas Final", isOverseasShowcase = true)
                }
                return games
            }

            if (roundIndex == 2 && totalRounds >= 3) {
                val prevNa = winnersFromRound(existingGames, roundWeek - 1, prefix = "po_na_")
                val prevOv = winnersFromRound(existingGames, roundWeek - 1, prefix = "po_ov_")
                val naHadGames = existingGames.any { it.week == roundWeek - 1 && it.isPlayoff && it.id.startsWith("po_na_") }
                val ovHadGames = existingGames.any { it.week == roundWeek - 1 && it.isPlayoff && it.id.startsWith("po_ov_") }
                val games = mutableListOf<ScheduledGame>()
                val na1 = prevNa.getOrNull(0) ?: if (!naHadGames) naTeams.getOrNull(0)?.id else null
                val na2 = prevNa.getOrNull(1) ?: if (!naHadGames) naTeams.getOrNull(1)?.id else null
                val ov1 = prevOv.getOrNull(0) ?: if (!ovHadGames) ovTeams.getOrNull(0)?.id else null
                val ov2 = prevOv.getOrNull(1) ?: if (!ovHadGames) ovTeams.getOrNull(1)?.id else null

                if (state.alignment.worldChampionshipFormat == "finalFour" && na1 != null && na2 != null && ov1 != null && ov2 != null) {
                    games += ScheduledGame("po_ff_1", roundWeek, na1, ov2, "primeTime", 95, isPlayoff = true, playoffRoundLabel = "World Final Four Semi 1", isOverseasShowcase = true)
                    games += ScheduledGame("po_ff_2", roundWeek, ov1, na2, "primeTime", 95, isPlayoff = true, playoffRoundLabel = "World Final Four Semi 2", isOverseasShowcase = true)
                } else {
                    if (na1 != null && na2 != null && na1 != na2) {
                        games += ScheduledGame("po_na_champ", roundWeek, na1, na2, "primeTime", 94, isPlayoff = true, playoffRoundLabel = "North America Championship")
                    }
                    if (ov1 != null && ov2 != null && ov1 != ov2) {
                        games += ScheduledGame("po_ov_champ", roundWeek, ov1, ov2, "primeTime", 94, isPlayoff = true, playoffRoundLabel = "Overseas Championship", isOverseasShowcase = true)
                    }
                }
                return games
            }

            if (roundIndex == 3 && totalRounds == 4) {
                // Regional Championship round after 4-round expanded start
                val prevWinners = winnersFromRound(existingGames, roundWeek - 1)
                val naW = prevWinners.filter { id -> teams.find { it.id == id }?.continentBloc == "NorthAmerica" }
                val ovW = prevWinners.filter { id -> teams.find { it.id == id }?.continentBloc != "NorthAmerica" }
                val games = mutableListOf<ScheduledGame>()
                if (naW.size >= 2) games += ScheduledGame("po_na_champ", roundWeek, naW[0], naW[1], "primeTime", 95, isPlayoff = true, playoffRoundLabel = "North America Championship")
                if (ovW.size >= 2) games += ScheduledGame("po_ov_champ", roundWeek, ovW[0], ovW[1], "primeTime", 95, isPlayoff = true, playoffRoundLabel = "Overseas Championship", isOverseasShowcase = true)
                return games
            }
        }

        // Standard Domestic / Unified Bracket by Preset
        val divWinners = state.alignment.divisions.mapNotNull { div ->
            teams.filter { it.divisionId == div.id }
                .maxByOrNull { it.wins * 1000 + (it.pointsFor - it.pointsAgainst) }
        }
        val rankedAll = teams.sortedByDescending {
            if (state.sport == "soccer") (it.wins * 3 + it.ties) * 1000 + (it.pointsFor - it.pointsAgainst)
            else it.wins * 1000 + (it.pointsFor - it.pointsAgainst)
        }

        if (preset == "pennant_only" || preset == "division_winners") {
            val champs = (divWinners + rankedAll.filter { r -> divWinners.none { it.id == r.id } }).take(4)
            return if (champs.size >= 4) {
                listOf(
                    ScheduledGame("po_dw_1", roundWeek, champs[0].id, champs[3].id, "primeTime", 92, isPlayoff = true, playoffRoundLabel = "Division Winners Semi 1"),
                    ScheduledGame("po_dw_2", roundWeek, champs[1].id, champs[2].id, "primeTime", 92, isPlayoff = true, playoffRoundLabel = "Division Winners Semi 2")
                )
            } else if (champs.size >= 2) {
                listOf(
                    ScheduledGame("po_dw_1", roundWeek, champs[0].id, champs[1].id, "primeTime", 94, isPlayoff = true, playoffRoundLabel = "Play-In Semifinal")
                )
            } else emptyList()
        }

        if (preset == "expanded_14") {
            return when (roundIndex) {
                1 -> {
                    // 14-team field: top 2 overall (1 per conf) get Round 1 Bye; seeds 3..14 play 6 Wild Card games
                    val seeded14 = (divWinners + rankedAll.filter { r -> divWinners.none { it.id == r.id } }).take(14)
                    val games = mutableListOf<ScheduledGame>()
                    if (seeded14.size >= 14) {
                        val pairs = listOf(2 to 13, 3 to 12, 4 to 11, 5 to 10, 6 to 9, 7 to 8)
                        pairs.forEachIndexed { idx, (hIdx, aIdx) ->
                            games += ScheduledGame(
                                id = "po_wc14_${idx + 1}",
                                week = roundWeek,
                                homeId = seeded14[hIdx].id,
                                awayId = seeded14[aIdx].id,
                                broadcastSlot = if (idx < 2) "primeTime" else "streaming",
                                hypeScore = 88 - idx,
                                isPlayoff = true,
                                playoffRoundLabel = "Wild Card 14-Team #${idx + 1}"
                            )
                        }
                    }
                    games
                }
                2 -> {
                    val byeSeeds = (divWinners + rankedAll.filter { r -> divWinners.none { it.id == r.id } }).take(2).map { it.id }
                    val wcWinners = winnersFromRound(existingGames, roundWeek - 1)
                    val qfPool = (byeSeeds + wcWinners).distinct().take(8)
                    val games = mutableListOf<ScheduledGame>()
                    for (i in 0 until (qfPool.size / 2)) {
                        games += ScheduledGame(
                            id = "po_qf_${i + 1}",
                            week = roundWeek,
                            homeId = qfPool[i],
                            awayId = qfPool[qfPool.lastIndex - i],
                            broadcastSlot = if (i < 2) "primeTime" else "streaming",
                            hypeScore = 92,
                            isPlayoff = true,
                            playoffRoundLabel = "Quarterfinal ${i + 1}"
                        )
                    }
                    games
                }
                else -> {
                    val prevWinners = winnersFromRound(existingGames, roundWeek - 1)
                    val games = mutableListOf<ScheduledGame>()
                    if (prevWinners.size >= 4) {
                        games += ScheduledGame("po_sf_1", roundWeek, prevWinners[0], prevWinners[3], "primeTime", 95, isPlayoff = true, playoffRoundLabel = "Semifinal 1")
                        games += ScheduledGame("po_sf_2", roundWeek, prevWinners[1], prevWinners[2], "primeTime", 95, isPlayoff = true, playoffRoundLabel = "Semifinal 2")
                    }
                    games
                }
            }
        }

        // Default "wildcard" (8-team bracket: 3 rounds)
        return when (roundIndex) {
            1 -> {
                val seeded = (divWinners + rankedAll.filter { r -> divWinners.none { it.id == r.id } }).take(8)
                val games = mutableListOf<ScheduledGame>()
                if (seeded.size >= 8) {
                    games += ScheduledGame("po_qf_1", roundWeek, seeded[0].id, seeded[7].id, "primeTime", 91, isPlayoff = true, playoffRoundLabel = "Quarterfinal 1")
                    games += ScheduledGame("po_qf_2", roundWeek, seeded[3].id, seeded[4].id, "streaming", 88, isPlayoff = true, playoffRoundLabel = "Quarterfinal 2")
                    games += ScheduledGame("po_qf_3", roundWeek, seeded[1].id, seeded[6].id, "primeTime", 90, isPlayoff = true, playoffRoundLabel = "Quarterfinal 3")
                    games += ScheduledGame("po_qf_4", roundWeek, seeded[2].id, seeded[5].id, "streaming", 89, isPlayoff = true, playoffRoundLabel = "Quarterfinal 4")
                }
                games
            }
            else -> {
                val prevWinners = winnersFromRound(existingGames, roundWeek - 1)
                val games = mutableListOf<ScheduledGame>()
                if (prevWinners.size >= 4) {
                    games += ScheduledGame("po_cf_1", roundWeek, prevWinners[0], prevWinners[3], "primeTime", 95, isPlayoff = true, playoffRoundLabel = "Semifinal 1")
                    games += ScheduledGame("po_cf_2", roundWeek, prevWinners[1], prevWinners[2], "primeTime", 95, isPlayoff = true, playoffRoundLabel = "Semifinal 2")
                }
                games
            }
        }
    }

    private fun buildFinalsMatchup(
        state: LeagueState,
        teams: List<Team>,
        roundWeek: Int,
        existingGames: List<ScheduledGame>,
        worldActive: Boolean
    ): List<ScheduledGame> {
        val prevWinners = winnersFromRound(existingGames, roundWeek - 1)
        val rankedAll = teams.sortedByDescending { it.wins * 1000 + (it.pointsFor - it.pointsAgainst) }
        val finalist1 = prevWinners.getOrNull(0) ?: rankedAll.getOrNull(0)?.id ?: return emptyList()
        val finalist2 = prevWinners.getOrNull(1) ?: rankedAll.firstOrNull { it.id != finalist1 }?.id ?: return emptyList()

        val label = when {
            worldActive && state.alignment.worldChampionshipFormat == "split232" -> "World Series 2-3-2"
            worldActive && state.alignment.worldChampionshipFormat == "finalFour" -> "World Final Four Championship"
            worldActive -> "Neutral-Site World Super Bowl"
            state.alignment.finalsFormat == "bestOf7" -> "Finals Best-of-7 (2-2-1-1-1)"
            else -> "Neutral-Site Super Bowl"
        }

        return listOf(
            ScheduledGame(
                id = "po_final",
                week = roundWeek,
                homeId = finalist1,
                awayId = finalist2,
                broadcastSlot = "primeTime",
                hypeScore = 99,
                isPlayoff = true,
                playoffRoundLabel = label,
                isOverseasShowcase = worldActive
            )
        )
    }

    /**
     * Resolves the Championship Finals week:
     * - Neutral-Site Super Bowl: 2-week bye fatigue reset (fatigue = 0), single championship showcase.
     * - Best-of-7 (2-2-1-1-1 or 2-3-2): runs up to 7 games with series fatigue, $4M home-gate cash per game,
     *   and Game 7 Ratings Jackpot (+$14M, +10 Hype, +8 Fans).
     */
    fun simulateFinalsWeek(
        state: LeagueState,
        finalsTemplate: ScheduledGame,
        teamsMap: MutableMap<String, Team>,
        playersList: MutableList<Player>,
        rng: Random
    ): FinalsSeriesOutcome {
        val isBestOf7 = usesBestOf7Finals(state)
        val isSplit232 = isWorldBracketActive(state) && state.alignment.worldChampionshipFormat == "split232"
        val t1Id = finalsTemplate.homeId
        val t2Id = finalsTemplate.awayId

        if (!isBestOf7) {
            // Neutral-Site Super Bowl: 2-week bye fatigue reset!
            teamsMap[t1Id]?.let { teamsMap[t1Id] = it.copy(fatigue = 0) }
            teamsMap[t2Id]?.let { teamsMap[t2Id] = it.copy(fatigue = 0) }
            val home = teamsMap[t1Id]!!
            val away = teamsMap[t2Id]!!
            val box = BoxScoreGenerator.simulateGame(
                game = finalsTemplate,
                home = home,
                away = away,
                homeRoster = playersList.filter { it.teamId == home.id },
                awayRoster = playersList.filter { it.teamId == away.id },
                state = state,
                rng = rng
            )
            val played = finalsTemplate.copy(
                played = true,
                boxScore = box,
                seriesGameNumber = 1,
                seriesScoreLabel = "${box.homeScore}-${box.awayScore}"
            )
            val winnerId = box.shootoutWinnerId ?: if (box.homeScore >= box.awayScore) home.id else away.id
            val loserId = if (winnerId == home.id) away.id else home.id
            val summary = if (box.penaltySummary != null) "${box.homeScore}-${box.awayScore} (${box.penaltySummary})" else "${box.homeScore}-${box.awayScore}"
            return FinalsSeriesOutcome(
                playedGames = listOf(played),
                championId = winnerId,
                runnerUpId = loserId,
                finalScoreSummary = summary,
                mvpName = box.mvpName,
                gateCashEarned = 6.0,
                hitGame7Jackpot = false,
                updatedTeams = teamsMap,
                updatedPlayers = playersList,
                series = FinalsSeriesState(
                    year = state.year,
                    label = finalsTemplate.playoffRoundLabel ?: "Finals",
                    championId = winnerId,
                    runnerUpId = loserId,
                    summary = summary,
                    isBestOf7 = false,
                    games = listOf(played)
                )
            )
        }

        // Best-of-7 Series: 2-2-1-1-1 ([T1, T1, T2, T2, T1, T2, T1]) or 2-3-2 ([T1, T1, T2, T2, T2, T1, T1])
        val homeOrder = if (isSplit232) listOf(0, 0, 1, 1, 1, 0, 0) else listOf(0, 0, 1, 1, 0, 1, 0)
        var t1Wins = 0
        var t2Wins = 0
        var gateCash = 0.0
        val seriesGames = mutableListOf<ScheduledGame>()
        var lastMvp = "Finals MVP"

        for (gIdx in 0 until 7) {
            if (t1Wins >= 4 || t2Wins >= 4) break
            val gameNum = gIdx + 1
            val isT1Home = homeOrder[gIdx] == 0
            val home = teamsMap[if (isT1Home) t1Id else t2Id]!!
            val away = teamsMap[if (isT1Home) t2Id else t1Id]!!
            val gTemplate = finalsTemplate.copy(
                id = "${finalsTemplate.id}_g$gameNum",
                homeId = home.id,
                awayId = away.id,
                playoffRoundLabel = "${finalsTemplate.playoffRoundLabel ?: "Finals"} • Gm $gameNum",
                seriesGameNumber = gameNum
            )
            val box = BoxScoreGenerator.simulateGame(
                game = gTemplate,
                home = home,
                away = away,
                homeRoster = playersList.filter { it.teamId == home.id },
                awayRoster = playersList.filter { it.teamId == away.id },
                state = state,
                rng = rng
            )
            val homeWon = if (box.shootoutWinnerId != null) box.shootoutWinnerId == home.id else box.homeScore >= box.awayScore
            val winnerIsT1 = if (isT1Home) homeWon else !homeWon
            if (winnerIsT1) t1Wins++ else t2Wins++
            gateCash += 4.0 // $4M home-gate cash per Finals game
            lastMvp = box.mvpName

            // Apply series fatigue (+3 per game)
            teamsMap[home.id] = home.copy(fatigue = (home.fatigue + 3).coerceAtMost(40))
            teamsMap[away.id] = away.copy(fatigue = (away.fatigue + 3).coerceAtMost(40))

            seriesGames += gTemplate.copy(
                played = true,
                boxScore = box,
                seriesScoreLabel = "Series $t1Wins-$t2Wins"
            )
        }

        val hitGame7 = seriesGames.size == 7
        val champId = if (t1Wins >= t2Wins) t1Id else t2Id
        val runnerId = if (champId == t1Id) t2Id else t1Id
        val winGames = maxOf(t1Wins, t2Wins)
        val loseGames = minOf(t1Wins, t2Wins)

        return FinalsSeriesOutcome(
            playedGames = seriesGames,
            championId = champId,
            runnerUpId = runnerId,
            finalScoreSummary = "$winGames-$loseGames Series",
            mvpName = lastMvp,
            gateCashEarned = gateCash + if (hitGame7) 14.0 else 0.0,
            hitGame7Jackpot = hitGame7,
            updatedTeams = teamsMap,
            updatedPlayers = playersList,
            series = FinalsSeriesState(
                year = state.year,
                label = finalsTemplate.playoffRoundLabel ?: "Finals Best-of-7",
                championId = champId,
                runnerUpId = runnerId,
                summary = "$winGames-$loseGames Series",
                isBestOf7 = true,
                games = seriesGames
            )
        )
    }

    private fun winnersFromRound(
        games: List<ScheduledGame>,
        week: Int,
        prefix: String? = null
    ): List<String> {
        return games.filter { g ->
            g.week == week && g.isPlayoff && g.played && (prefix == null || g.id.startsWith(prefix))
        }.mapNotNull { g ->
            val b = g.boxScore ?: return@mapNotNull null
            b.shootoutWinnerId ?: if (b.homeScore >= b.awayScore) g.homeId else g.awayId
        }
    }
}
