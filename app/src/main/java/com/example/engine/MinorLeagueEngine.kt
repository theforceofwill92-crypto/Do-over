package com.example.engine

import com.example.model.LeagueState
import com.example.model.MinorAffiliate
import com.example.model.NewsItem
import com.example.model.Player
import com.example.model.SportsConfig
import com.example.model.Team
import kotlin.random.Random

/**
 * Manages lightweight developmental Minor League Affiliates for every franchise.
 * Tracks affiliate W–L records without storing full minor-league schedules in JSON,
 * grows age <= 24 prospects (boosted by Player Developer coaches), and supports
 * manual & injury-triggered Call-Ups / Option-Downs emitting CALLUP presser tags.
 */
object MinorLeagueEngine {

    private val affiliateSuffixes = listOf(
        "Cubs", "Prospects", "Harbor", "Comets", "Rangers", "Knights",
        "Surge", "Clippers", "Bears", "Aviators", "Founders", "Aces"
    )

    private val regionalSuburbs = mapOf(
        "NorthAmerica" to listOf("Bridgeport", "Des Moines", "Salt Lake", "Syracuse", "Durham", "Tacoma", "Fresno", "Reno", "Worcester", "Omaha", "Norfolk", "Tucson"),
        "Europe" to listOf("Lyon", "Bilbao", "Rotterdam", "Zurich", "Porto", "Antwerp", "Naples", "Malmo"),
        "AsiaOceania" to listOf("Osaka", "Busan", "Adelaide", "Fukuoka", "Brisbane", "Nagoya"),
        "SouthAmerica" to listOf("Cordoba", "Medellin", "Rosario", "Recife", "Valparaiso")
    )

    fun ensureAffiliates(state: LeagueState, rng: Random = Random.Default): LeagueState {
        val sportMeta = SportsConfig.sports[state.sport] ?: SportsConfig.sports.getValue("football")
        val positions = sportMeta.positions
        val existingIds = (state.players.map { it.id } + state.freeAgents.map { it.id }).toMutableSet()
        var seq = 1

        fun uniqueProspectId(teamAbbr: String): String {
            while (true) {
                val id = "min_${teamAbbr.lowercase()}_${state.year}_${rng.nextInt(1000, 99999)}_$seq"
                seq++
                if (existingIds.add(id)) return id
            }
        }

        val updatedTeams = state.teams.mapIndexed { idx, team ->
            if (team.minorAffiliate != null) team
            else {
                val cityPool = regionalSuburbs[team.continentBloc] ?: regionalSuburbs.getValue("NorthAmerica")
                val affCity = cityPool[(idx + team.city.hashCode().let { if (it < 0) -it else it }) % cityPool.size]
                val affName = affiliateSuffixes[(idx + team.abbreviation.hashCode().let { if (it < 0) -it else it }) % affiliateSuffixes.size]
                team.copy(
                    minorAffiliate = MinorAffiliate(
                        id = "aff_${team.id}",
                        name = affName,
                        city = affCity,
                        wins = 0,
                        losses = 0
                    )
                )
            }
        }

        val mutablePlayers = state.players.toMutableList()
        var addedAny = false
        for (team in updatedTeams) {
            val existingMinor = mutablePlayers.count { it.teamId == team.id && it.rosterLevel == "MINOR" }
            val needed = (2 - existingMinor).coerceAtLeast(0)
            for (i in 0 until needed) {
                val pos = positions[(i + team.abbreviation.hashCode().let { if (it < 0) -it else it }) % positions.size]
                val takenNums = mutablePlayers.filter { it.teamId == team.id }.map { it.jerseyNumber }.toSet()
                val retiredNums = team.retiredNumbers.map { it.number }.toSet()
                val safeJersey = JerseyRetirementEngine.assignAvailableNumber(takenNums, retiredNums)
                mutablePlayers += LeagueGenerator.generatePlayer(
                    id = uniqueProspectId(team.abbreviation),
                    teamId = team.id,
                    position = pos,
                    rating = rng.nextInt(60, 73),
                    isGenerational = false,
                    playerMakeup = state.playerMakeup,
                    currentYear = state.year,
                    rng = rng,
                    slotIndex = 7
                ).copy(
                    age = rng.nextInt(19, 23),
                    salaryMillions = 0.8,
                    morale = rng.nextInt(70, 86),
                    jerseyNumber = safeJersey,
                    rosterLevel = "MINOR"
                )
                addedAny = true
            }
        }

        val teamsChanged = updatedTeams != state.teams
        return if (!teamsChanged && !addedAny) state else state.copy(teams = updatedTeams, players = mutablePlayers)
    }

    /**
     * Simulates 1–2 lightweight affiliate games per franchise and ticks steady growth
     * for age <= 24 prospects on MINOR rosters (boosted by Player Developer coaches).
     */
    fun simulateWeeklyTick(state: LeagueState, rng: Random = Random.Default): LeagueState {
        val ensured = ensureAffiliates(state, rng)
        val playersByTeam = ensured.players.groupBy { it.teamId }

        val nextTeams = ensured.teams.map { team ->
            val aff = team.minorAffiliate ?: return@map team
            val minors = playersByTeam[team.id].orEmpty().filter { it.rosterLevel == "MINOR" }
            val avgMinorOvr = if (minors.isNotEmpty()) minors.map { it.rating }.average() else 65.0
            val coachBonus = if (team.headCoach.scheme == "Player Developer") 0.08 else 0.0
            val winProb = (0.42 + ((avgMinorOvr - 64.0) * 0.025) + coachBonus).coerceIn(0.25, 0.80)
            val gamesPlayed = 2
            var wAdd = 0
            var lAdd = 0
            repeat(gamesPlayed) {
                if (rng.nextDouble() < winProb) wAdd++ else lAdd++
            }
            team.copy(minorAffiliate = aff.copy(wins = aff.wins + wAdd, losses = aff.losses + lAdd))
        }

        val teamsById = nextTeams.associateBy { it.id }
        val nextPlayers = ensured.players.map { p ->
            if (p.rosterLevel == "MINOR" && p.age <= 24 && !p.bannedForLife && p.injuryWeeks == 0) {
                val isDevCoach = teamsById[p.teamId]?.headCoach?.scheme == "Player Developer"
                val growthChance = if (isDevCoach) 0.28 else 0.14
                val maxCap = if (isDevCoach) 84 else 81
                if (p.rating < maxCap && rng.nextDouble() < growthChance) {
                    p.copy(rating = (p.rating + 1).coerceAtMost(maxCap), morale = (p.morale + 1).coerceAtMost(99))
                } else p
            } else p
        }

        return ensured.copy(teams = nextTeams, players = nextPlayers)
    }

    /**
     * Checks healthy MINOR prospects BEFORE freeAgents when a MAJOR position is wiped out by injury/suspension.
     */
    fun autoCallUpInjuredGaps(
        teams: List<Team>,
        players: List<Player>,
        year: Int,
        week: Int,
        newsOut: MutableList<NewsItem>
    ): Pair<List<Player>, Boolean> {
        val mutablePlayers = players.toMutableList()
        var hadCallUp = false

        for (team in teams) {
            val majors = mutablePlayers.filter { it.teamId == team.id && it.rosterLevel != "MINOR" }
            val injuredPositions = majors
                .filter { it.injuryWeeks > 0 || it.suspensionWeeks > 0 || it.bannedForLife }
                .map { it.position }
                .toSet()

            for (pos in injuredPositions) {
                val healthyMajorAtPos = majors.count {
                    it.position == pos && it.injuryWeeks == 0 && it.suspensionWeeks == 0 && !it.bannedForLife
                }
                if (healthyMajorAtPos == 0) {
                    val idx = mutablePlayers.indexOfFirst { p ->
                        p.teamId == team.id &&
                            p.rosterLevel == "MINOR" &&
                            p.position == pos &&
                            p.injuryWeeks == 0 &&
                            p.suspensionWeeks == 0 &&
                            !p.bannedForLife
                    }
                    if (idx >= 0) {
                        val prospect = mutablePlayers[idx]
                        val affLabel = team.minorAffiliate?.let { "${it.city} ${it.name}" } ?: "Minor Affiliate"
                        mutablePlayers[idx] = prospect.copy(
                            rosterLevel = "MAJOR",
                            morale = (prospect.morale + 10).coerceIn(10, 100),
                            milestones = (prospect.milestones + "$year Called Up from $affLabel").distinct().takeLast(12)
                        )
                        hadCallUp = true
                        newsOut.add(
                            0,
                            NewsItem(
                                id = "n_callup_${year}_${week}_${team.id}_${prospect.id}",
                                year = year,
                                week = week,
                                category = "general",
                                headline = "CALL-UP: ${team.abbreviation} promotes ${prospect.name} (${prospect.position}, ${prospect.rating} OVR) from $affLabel!",
                                targetType = "player",
                                targetId = prospect.id
                            )
                        )
                    }
                }
            }
        }
        return mutablePlayers to hadCallUp
    }

    fun callUpPlayer(state: LeagueState, playerId: String): LeagueState {
        val player = state.players.find { it.id == playerId && it.rosterLevel == "MINOR" } ?: return state
        val team = state.teams.find { it.id == player.teamId } ?: return state
        val affLabel = team.minorAffiliate?.let { "${it.city} ${it.name}" } ?: "Minor Affiliate"

        val updatedPlayers = state.players.map { p ->
            if (p.id == playerId) {
                p.copy(
                    rosterLevel = "MAJOR",
                    morale = (p.morale + 10).coerceIn(10, 100),
                    milestones = (p.milestones + "${state.year} Called Up to ${team.abbreviation}").distinct().takeLast(12)
                )
            } else p
        }
        return state.copy(
            players = updatedPlayers,
            weeklyEventTags = (state.weeklyEventTags + "CALLUP").distinct(),
            newsTicker = NewsTickerHelper.prepend(
                state.newsTicker,
                NewsItem(
                    id = "n_callup_m_${state.year}_${state.week}_${player.id}",
                    year = state.year,
                    week = state.week,
                    category = "general",
                    headline = "CALL-UP: ${team.abbreviation} promotes ${player.name} (${player.position}, ${player.rating} OVR) from $affLabel.",
                    targetType = "player",
                    targetId = player.id
                )
            )
        )
    }

    fun optionDownPlayer(state: LeagueState, playerId: String): LeagueState {
        val player = state.players.find { it.id == playerId && it.rosterLevel != "MINOR" } ?: return state
        val team = state.teams.find { it.id == player.teamId } ?: return state
        val affLabel = team.minorAffiliate?.let { "${it.city} ${it.name}" } ?: "Minor Affiliate"

        val updatedPlayers = state.players.map { p ->
            if (p.id == playerId) {
                p.copy(
                    rosterLevel = "MINOR",
                    morale = (p.morale - 4).coerceIn(10, 100)
                )
            } else p
        }
        return state.copy(
            players = updatedPlayers,
            newsTicker = NewsTickerHelper.prepend(
                state.newsTicker,
                NewsItem(
                    id = "n_opt_${state.year}_${state.week}_${player.id}",
                    year = state.year,
                    week = state.week,
                    category = "general",
                    headline = "OPTIONED: ${team.abbreviation} assigns ${player.name} (${player.position}, ${player.rating} OVR) to $affLabel for development.",
                    targetType = "player",
                    targetId = player.id
                )
            )
        )
    }

    fun resetSeasonRecords(teams: List<Team>): List<Team> =
        teams.map { t -> t.minorAffiliate?.let { t.copy(minorAffiliate = it.copy(wins = 0, losses = 0)) } ?: t }
}
