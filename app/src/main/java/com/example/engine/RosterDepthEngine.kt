package com.example.engine

import com.example.model.*
import kotlin.random.Random

object RosterDepthEngine {

    /**
     * Seeds a lightweight pool of free agents covering every sport position.
     */
    fun generateFreeAgentPool(
        sport: String,
        playerMakeup: String,
        currentYear: Int,
        count: Int = 16,
        rng: Random = Random.Default
    ): List<Player> {
        val sportMeta = SportsConfig.sports[sport] ?: SportsConfig.sports.getValue("football")
        return (0 until count).map { idx ->
            val pos = sportMeta.positions[idx % sportMeta.positions.size]
            LeagueGenerator.generatePlayer(
                id = "fa_${currentYear}_$idx",
                teamId = "FA",
                position = pos,
                rating = rng.nextInt(64, 78),
                isGenerational = false,
                playerMakeup = playerMakeup,
                currentYear = currentYear,
                rng = rng,
                slotIndex = 6
            ).copy(
                salaryMillions = (1.5 + rng.nextDouble() * 3.5).let { Math.round(it * 10.0) / 10.0 },
                morale = 70
            )
        }
    }

    /**
     * Whenever a team suffers an injury/suspension leaving a position with 0 healthy players,
     * auto-signs the best affordable free agent to fill the depth chart and logs it on News Ticker.
     */
    fun autoSignInjuredGaps(
        teams: List<Team>,
        players: List<Player>,
        freeAgents: List<Player>,
        salaryCap: Double,
        year: Int,
        week: Int,
        newsOut: MutableList<NewsItem>
    ): Pair<List<Player>, List<Player>> {
        if (freeAgents.isEmpty()) return players to freeAgents
        val mutablePlayers = players.toMutableList()
        val mutableFa = freeAgents.toMutableList()

        for (team in teams) {
            val clubRoster = mutablePlayers.filter { it.teamId == team.id && it.rosterLevel != "MINOR" }
            val injuredPositions = clubRoster
                .filter { it.injuryWeeks > 0 || it.suspensionWeeks > 0 || it.bannedForLife }
                .map { it.position }
                .toSet()
            for (pos in injuredPositions) {
                val healthyAtPos = clubRoster.count {
                    it.position == pos && it.injuryWeeks == 0 && it.suspensionWeeks == 0 && !it.bannedForLife
                }
                if (healthyAtPos == 0) {
                    val room = (salaryCap - team.payroll + 10.0).coerceAtLeast(3.0)
                    val candidate = mutableFa
                        .filter { it.position == pos && it.salaryMillions <= room }
                        .maxByOrNull { it.rating }
                        ?: mutableFa.filter { it.salaryMillions <= room }.maxByOrNull { it.rating }
                    if (candidate != null) {
                        mutableFa.removeAll { it.id == candidate.id }
                        val retiredNums = team.retiredNumbers.map { it.number }.toSet()
                        val takenNums = mutablePlayers.filter { it.teamId == team.id }.map { it.jerseyNumber }.toSet()
                        val safeJersey = if (candidate.jerseyNumber in 0..99 &&
                            candidate.jerseyNumber !in retiredNums &&
                            candidate.jerseyNumber !in takenNums
                        ) {
                            candidate.jerseyNumber
                        } else {
                            JerseyRetirementEngine.assignAvailableNumber(takenNums, retiredNums)
                        }
                        val signed = candidate.copy(
                            teamId = team.id,
                            jerseyNumber = safeJersey,
                            milestones = (candidate.milestones + "$year Emergency FA Signing (${team.abbreviation})").distinct().takeLast(10)
                        )
                        mutablePlayers += signed
                        newsOut.add(
                            0,
                            NewsItem(
                                id = "n_fa_${year}_${week}_${team.id}_${candidate.id}",
                                year = year,
                                week = week,
                                category = "BUSINESS",
                                headline = "ROSTER SIGNING: ${team.abbreviation} signs FA ${signed.name} (${signed.position}, ${signed.rating} OVR) for depth."
                            )
                        )
                    }
                }
            }
        }
        return mutablePlayers to mutableFa
    }

    // --- Realistic Officiating Actions ---

    fun upgradeReplayTech(state: LeagueState): LeagueState {
        if (state.officiating.replayTech == "Hawk-Eye / Sky Judge") return state
        val nextOff = state.officiating.copy(
            replayTech = "Hawk-Eye / Sky Judge",
            crewQuality = (state.officiating.crewQuality + 12).coerceIn(0, 100),
            refUnionHappiness = (state.officiating.refUnionHappiness + 5).coerceIn(0, 100)
        )
        return state.copy(
            leagueCash = Math.round((state.leagueCash - 6.0) * 10.0) / 10.0,
            sponsorTrust = (state.sponsorTrust + 4).coerceIn(0, 100),
            fanSentiment = (state.fanSentiment + 4).coerceIn(0, 100),
            officiating = nextOff,
            newsTicker = (listOf(
                NewsItem("n_ref_tech_${state.year}_${state.week}", state.year, state.week, "BUSINESS", "OFFICIATING UPGRADE: Hawk-Eye / Sky Judge installed (-$6M); blown calls sharply reduced!")
            ) + state.newsTicker).take(40)
        )
    }

    fun adjustRefereePay(state: LeagueState, raise: Boolean): LeagueState {
        val cashDelta = if (raise) -3.0 else 0.0
        val unionDelta = if (raise) 12 else -10
        val qualDelta = if (raise) 4 else -3
        val nextOff = state.officiating.copy(
            crewQuality = (state.officiating.crewQuality + qualDelta).coerceIn(30, 100),
            refUnionHappiness = (state.officiating.refUnionHappiness + unionDelta).coerceIn(0, 100)
        )
        return state.copy(
            leagueCash = Math.round((state.leagueCash + cashDelta) * 10.0) / 10.0,
            officiating = nextOff,
            newsTicker = (listOf(
                NewsItem(
                    "n_ref_pay_${state.year}_${state.week}",
                    state.year,
                    state.week,
                    "LABOR",
                    if (raise) "REF PAY RAISE: Official union approves new bonus tier (+12% Ref Happiness)." else "REF PAY FREEZE: Referee union outraged (-10% Happiness)."
                )
            ) + state.newsTicker).take(40)
        )
    }

    fun reprimandCrew(state: LeagueState): LeagueState {
        val nextOff = state.officiating.copy(
            refUnionHappiness = (state.officiating.refUnionHappiness - 9).coerceIn(0, 100),
            crewQuality = (state.officiating.crewQuality + 2).coerceIn(30, 100)
        )
        return state.copy(
            fanSentiment = (state.fanSentiment + 5).coerceIn(0, 100),
            officiating = nextOff,
            newsTicker = (listOf(
                NewsItem(
                    "n_ref_rep_${state.year}_${state.week}",
                    state.year,
                    state.week,
                    "CRISIS",
                    "CREW REPRIMANDED: Commissioner publicly rebukes officiating crew (+5% Fans, -9% Ref Union)."
                )
            ) + state.newsTicker).take(40)
        )
    }
}
