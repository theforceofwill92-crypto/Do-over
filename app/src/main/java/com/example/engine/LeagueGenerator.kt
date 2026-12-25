package com.example.engine

import com.example.data.CityTemplate
import com.example.data.NamePools
import com.example.model.*
import kotlin.math.roundToInt
import kotlin.random.Random

private data class ArchetypeBonus(
    val sm: Int,
    val bm: Int,
    val union: Int,
    val fan: Int,
    val sponsor: Int,
    val cash: Double
)

object LeagueGenerator {

    fun createNewLeague(
        commissionerName: String,
        leagueName: String,
        sport: String,
        playerMakeup: String,
        eraId: String,
        archetype: String,
        seed: Long = System.currentTimeMillis(),
        customStartCash: Double? = null,
        customSalaryCap: Double? = null,
        customRevenueSharing: Int = 20,
        customTeamCount: Int? = null,
        simPace: String = "balanced"
    ): LeagueState {
        val rng = Random(seed)
        val sportMeta = SportsConfig.sports[sport] ?: SportsConfig.sports.getValue("football")
        val eraMeta = SportsConfig.eras.find { it.id == eraId } ?: SportsConfig.eras[2]
        val effectiveTeamCount = (customTeamCount ?: eraMeta.teamCount).coerceIn(6, 32)
        val effectiveSalaryCap = (customSalaryCap ?: eraMeta.salaryCap).coerceAtLeast(5.0)
        val effectiveStartCashBase = customStartCash ?: eraMeta.startCash

        val naOverflow = com.example.data.WorldMarkets.all132
            .filter { it.continentBloc == "NorthAmerica" }
            .map { it.toCityTemplate() }
        val ovOverflow = com.example.data.WorldMarkets.all132
            .filter { it.continentBloc != "NorthAmerica" }
            .map { it.toCityTemplate() }
        val fullNaPool = (NamePools.northAmericaCities + naOverflow)
            .distinctBy { it.city.trim().lowercase() }
        val fullOvPool = (NamePools.globalCities.filter { it.continentBloc != "NorthAmerica" } + ovOverflow)
            .distinctBy { it.city.trim().lowercase() }

        val cityPool: List<CityTemplate> = if (eraMeta.isGlobal) {
            val ovTarget = (effectiveTeamCount - (effectiveTeamCount / 2)).coerceAtLeast(0)
            val ovPicked = fullOvPool.take(ovTarget)
            val pickedKeys = ovPicked.map { it.city.trim().lowercase() }.toSet()
            val naPicked = fullNaPool
                .filter { it.city.trim().lowercase() !in pickedKeys }
                .take((effectiveTeamCount - ovPicked.size).coerceAtLeast(0))
            (naPicked + ovPicked).take(effectiveTeamCount)
        } else {
            fullNaPool.take(effectiveTeamCount)
        }

        val conferences = if (eraMeta.isGlobal) listOf("North America", "Overseas") else listOf("National", "American")
        val isCompactLeague = effectiveTeamCount <= 10
        val divisions = if (isCompactLeague) {
            listOf(
                Division("div_0", "${conferences[0]} Division", conferences[0], "NorthAmerica"),
                Division("div_1", "${conferences[1]} Division", conferences[1], if (eraMeta.isGlobal) "Europe" else "NorthAmerica")
            )
        } else {
            listOf(
                Division("div_0", "${conferences[0]} East", conferences[0], "NorthAmerica"),
                Division("div_1", "${conferences[0]} West", conferences[0], "NorthAmerica"),
                Division("div_2", if (eraMeta.isGlobal) "${conferences[1]} Europe" else "${conferences[1]} Central", conferences[1], if (eraMeta.isGlobal) "Europe" else "NorthAmerica"),
                Division("div_3", if (eraMeta.isGlobal) "${conferences[1]} Asia-Pac" else "${conferences[1]} West", conferences[1], if (eraMeta.isGlobal) "AsiaOceania" else "NorthAmerica")
            )
        }

        val teams = cityPool.mapIndexed { idx, tpl ->
            val confIdx = if (eraMeta.isGlobal) {
                if (tpl.continentBloc == "NorthAmerica") 0 else 1
            } else {
                idx % 2
            }
            val divIdx = if (isCompactLeague) confIdx else (confIdx * 2) + ((idx / 2) % 2)
            val conf = conferences[confIdx]
            val div = divisions[divIdx]
            val coach = HeadCoach(
                name = "${NamePools.coachFirstNames.random(rng)} ${NamePools.coachLastNames.random(rng)}",
                scheme = SportsConfig.coachSchemes.random(rng)
            )
            val isOwned = (eraId == "1970s_merger" && idx == cityPool.lastIndex)
            Team(
                id = "team_$idx",
                name = tpl.nickname,
                city = tpl.city,
                abbreviation = tpl.abbr,
                country = tpl.country,
                continentBloc = tpl.continentBloc,
                timeZoneBelt = tpl.timeZoneBelt,
                currencyZone = tpl.currencyZone,
                marketTier = tpl.marketTier,
                conferenceId = conf,
                divisionId = div.id,
                isLeagueOwned = isOwned,
                conflictMeter = if (isOwned) 30 else 0,
                weeksHeld = if (isOwned) 1 else 0,
                localTvModel = if (eraId == "modern_streaming" || eraId == "global_superleague") {
                    if (idx % 4 == 0) "Direct_To_Consumer" else "RSN_Traditional"
                } else {
                    "RSN_Traditional"
                },
                stadiumStatus = if (idx % 5 == 0) "Aging" else "Modern",
                stadiumAge = if (idx % 5 == 0) 24 + rng.nextInt(0, 3) else rng.nextInt(4, 21),
                stadiumCondition = if (idx % 5 == 0) rng.nextInt(44, 62) else rng.nextInt(74, 96),
                namingRights = com.example.data.SatiricalBrandGenerator.generateNamingRightsCatalog(tpl.city, rng)[if (tpl.marketTier == "big") 1 else 0],
                headCoach = coach,
                branding = NamePools.toBranding(tpl),
                payroll = run {
                    val basePay = (effectiveSalaryCap * (0.75 + rng.nextDouble() * 0.35)).toInt().toDouble()
                    if (tpl.country != "USA") ((basePay * 1.08) * 10.0).roundToInt() / 10.0 else basePay
                },
                ownerGroup = com.example.data.OwnerProfiles.generateOwnerGroup(tpl.city, tpl.marketTier, idx, rng),
                nickname = tpl.nickname
            )
        }

        val players = mutableListOf<Player>()
        var playerCounter = 1
        teams.forEachIndexed { tIdx, team ->
            val positions = sportMeta.positions
            val rosterSize = 8
            for (slot in 0 until rosterSize) {
                val pos = positions[slot % positions.size]
                val isGen = (slot == 0 && tIdx % 3 == 0)
                val baseRating = when {
                    isGen -> rng.nextInt(91, 98)
                    slot < 2 -> rng.nextInt(82, 91)
                    slot < 5 -> rng.nextInt(74, 84)
                    else -> rng.nextInt(67, 77)
                }
                players += generatePlayer(
                    id = "pl_${playerCounter++}",
                    teamId = team.id,
                    position = pos,
                    rating = baseRating,
                    isGenerational = isGen,
                    playerMakeup = playerMakeup,
                    currentYear = eraMeta.startYear,
                    rng = rng,
                    slotIndex = slot
                )
            }
        }

        val (smStart, bmStart, unionStart, fanStart, sponsorStart, cashBonus) = when (archetype) {
            // Mogul: +15 Owners, +$20M Cash, +15% TV Deals, -10 Union
            "mogul" -> ArchetypeBonus(80, 80, 55, 70, 75, 20.0)
            // Diplomat: +15 Union, +10 Fans, -10 Owners
            "diplomat" -> ArchetypeBonus(55, 55, 80, 80, 75, 0.0)
            // Traditionalist: +15 Sponsors, +10 Purist Fans
            "traditionalist" -> ArchetypeBonus(65, 65, 65, 80, 90, 0.0)
            else -> ArchetypeBonus(65, 65, 65, 70, 75, 0.0)
        }

        val rivalActive = eraId == "1970s_merger"
        val initialBroadcast = if (eraId == "modern_streaming" || eraId == "global_superleague") {
            BroadcastDeals(flagshipNetwork = SportsConfig.broadcastCatalog[0])
        } else {
            BroadcastDeals()
        }

        val initNews = listOf(
            NewsItem(
                id = "news_init_1",
                year = eraMeta.startYear,
                week = 1,
                category = "BUSINESS",
                headline = "$commissionerName named Commissioner of $leagueName (${sportMeta.displayName})."
            ),
            NewsItem(
                id = "news_init_2",
                year = eraMeta.startYear,
                week = 1,
                category = "LABOR",
                headline = if (rivalActive) "Rival Continental Pro League launches with $60M war chest!" else "Current CBA runs 5 years; broadcast & sponsor negotiations now open."
            )
        )

        val startCash = effectiveStartCashBase + cashBonus
        val initialFreeAgents = RosterDepthEngine.generateFreeAgentPool(
            sport = sport,
            playerMakeup = playerMakeup,
            currentYear = eraMeta.startYear,
            count = maxOf(16, (effectiveTeamCount * 1.25).roundToInt()),
            rng = rng
        )
        val initialOfficiating = if (eraId == "futuristic_2050") {
            OfficiatingState(crewQuality = 88, replayTech = "Hawk-Eye / Sky Judge", refUnionHappiness = 82)
        } else {
            OfficiatingState(crewQuality = 70, replayTech = "Standard", refUnionHappiness = 70)
        }
        val baseState = LeagueState(
            commissionerName = commissionerName.ifBlank { "Alex Vance" },
            leagueName = leagueName.ifBlank { "Premier Pro League" },
            sport = sport,
            playerMakeup = playerMakeup,
            eraId = eraId,
            archetype = archetype,
            year = eraMeta.startYear,
            week = 1,
            seasonsCompleted = 0,
            leagueCash = startCash,
            peakCash = startCash,
            salaryCap = effectiveSalaryCap,
            revenueSharingRate = customRevenueSharing.coerceIn(10, 50),
            smallMarketApproval = smStart,
            bigMarketApproval = bmStart,
            unionHappiness = unionStart,
            fanSentiment = fanStart,
            sponsorTrust = sponsorStart,
            tvHype = 65,
            leagueInsurance = LeagueInsurance(tier = "standard", annualPremium = 8.0, rateHikeYears = 0),
            cbaYearsLeft = 5,
            alignment = LeagueAlignment(
                conferences = conferences,
                divisions = divisions,
                leagueRules = emptyList(),
                conferenceRules = mapOf(conferences[0] to emptyList(), conferences[1] to emptyList()),
                byeWeeksPerTeam = if (sport == "soccer") 0 else 1,
                playoffPreset = sportMeta.defaultPlayoffPreset,
                finalsFormat = sportMeta.defaultFinalsFormat,
                worldChampionshipFormat = if (eraMeta.isGlobal) "finalFour" else "neutralSuperBowl",
                singleTableStandings = (sport == "soccer"),
                unlockedRegions = if (eraId == "global_superleague" || eraMeta.isGlobal) {
                    listOf("USA", "NorthAmerica", "Europe", "SouthAmerica", "AsiaOceania")
                } else {
                    listOf("USA")
                },
                worldChampionshipActive = (eraId == "global_superleague" || eraMeta.isGlobal)
            ),
            broadcastDeals = initialBroadcast,
            rivalLeague = if (rivalActive) {
                RivalLeague(isActive = true, name = "Continental Pro League", capital = 60.0, hype = 48)
            } else {
                RivalLeague()
            },
            teams = teams,
            players = players,
            freeAgents = initialFreeAgents,
            officiating = initialOfficiating,
            activeRuleProposals = com.example.data.RulesPool.getCommitteeSlate(sport),
            schedule = emptyList(),
            newsTicker = initNews,
            recordBook = defaultRecordBook(sportMeta),
            availableSatiricalSponsors = com.example.data.SatiricalBrandGenerator.generateSponsorSlate(rng),
            openMarketPool = com.example.data.WorldMarkets.refreshOpenMarketPool(teams, rng)
        )
        val aligned = if (isCompactLeague) {
            baseState
        } else {
            AlignmentEngine.autoRealign(baseState, isGlobalStart = eraMeta.isGlobal)
        }
        val schedule = ScheduleEngine.generateRegularSchedule(
            teams = aligned.teams,
            players = aligned.players,
            gamesPerTeam = sportMeta.gamesPerTeam,
            byeWeeksPerTeam = aligned.alignment.byeWeeksPerTeam,
            lockedMatchups = aligned.alignment.lockedMatchups,
            rng = rng
        )
        val initialTalk = SportsTalkTickerEngine.seedInitialFeed(
            leagueName = leagueName.ifBlank { "Premier Pro League" },
            sport = sport,
            commishName = commissionerName.ifBlank { "Alex Vance" }
        )
        val initialPicks = DraftPickEngine.ensureLeaguePicks(
            teams = aligned.teams,
            baseYear = eraMeta.startYear,
            existingPicks = emptyList()
        )
        val withAffiliates = MinorLeagueEngine.ensureAffiliates(
            aligned.copy(
                simPace = simPace,
                schedule = schedule,
                newsTicker = initNews,
                sportsTalkFeed = initialTalk,
                draftPicks = initialPicks
            ),
            rng = rng
        )
        val withNumbers = JerseyRetirementEngine.ensureLeagueJerseyNumbers(
            withAffiliates,
            seed = seed
        )
        return RivalryEngine.ensureSeedRivalries(withNumbers)
            .let { FreeAgentPoolManager.replenishFreeAgentsIfLow(it, rng) }
    }

    fun generatePlayer(
        id: String,
        teamId: String,
        position: String,
        rating: Int,
        isGenerational: Boolean,
        playerMakeup: String,
        currentYear: Int,
        rng: Random,
        slotIndex: Int = 0
    ): Player {
        val gender = when (playerMakeup) {
            "women" -> "F"
            "mixed" -> if (rng.nextBoolean()) "M" else "F"
            else -> "M"
        }
        val firstName = if (gender == "F") NamePools.womenFirstNames.random(rng) else NamePools.menFirstNames.random(rng)
        val lastName = NamePools.lastNames.random(rng)
        val age = if (slotIndex == 0 && isGenerational) rng.nextInt(21, 26) else rng.nextInt(21, 34)
        val draftYear = currentYear - (age - 20).coerceAtLeast(1)
        val draftPick = if (isGenerational) rng.nextInt(1, 4) else rng.nextInt(1, 65)
        val usage = (92 - slotIndex * 6 + rng.nextInt(-4, 6)).coerceIn(45, 98)
        val grievance = if (rng.nextFloat() < 0.12f) {
            listOf("Contract", "Role", "Market", "Safety", "Rule_Bias").random(rng)
        } else null

        val estSalary = when {
            rating >= 92 -> 34.0
            rating >= 86 -> 24.0
            rating >= 80 -> 15.0
            rating >= 74 -> 8.5
            else -> 4.2
        }

        return Player(
            id = id,
            name = "$firstName $lastName",
            gender = gender,
            age = age,
            position = position,
            rating = rating.coerceIn(60, 99),
            usageRate = usage,
            teamId = teamId,
            morale = rng.nextInt(65, 92),
            grievanceTag = grievance,
            isGenerational = isGenerational,
            archetype = NamePools.playerArchetypes.random(rng),
            draftYear = draftYear,
            draftPick = draftPick,
            salaryMillions = estSalary
        )
    }

    fun generateRegularSchedule(
        teams: List<Team>,
        players: List<Player>,
        regularWeeks: Int,
        byeWeeksPerTeam: Int = 1,
        lockedMatchups: List<LockedMatchupSpec> = emptyList(),
        rng: Random = Random.Default
    ): List<ScheduledGame> {
        val gamesPerTeam = (regularWeeks - byeWeeksPerTeam).coerceAtLeast(1)
        return ScheduleEngine.generateRegularSchedule(
            teams = teams,
            players = players,
            gamesPerTeam = gamesPerTeam,
            byeWeeksPerTeam = byeWeeksPerTeam,
            lockedMatchups = lockedMatchups,
            rng = rng
        )
    }

    private fun defaultRecordBook(sportMeta: SportMeta): Map<String, RecordEntry> {
        return mapOf(
            "single_game_1" to RecordEntry(
                recordKey = "single_game_1",
                label = "Single-Game ${sportMeta.leaderLabel1}",
                holderName = "League Benchmark",
                teamAbbr = "PRO",
                value = when (sportMeta.id) {
                    "football" -> 425
                    "basketball" -> 54
                    "baseball" -> 5
                    "soccer" -> 4
                    else -> 4
                },
                yearSet = 2018
            ),
            "season_1" to RecordEntry(
                recordKey = "season_1",
                label = "Single-Season ${sportMeta.leaderLabel1}",
                holderName = "Hall Benchmark",
                teamAbbr = "PRO",
                value = when (sportMeta.id) {
                    "football" -> 4800
                    "basketball" -> 2100
                    "baseball" -> 195
                    "soccer" -> 34
                    else -> 58
                },
                yearSet = 2021
            ),
            "career_1" to RecordEntry(
                recordKey = "career_1",
                label = "Career ${sportMeta.leaderLabel1} Leader",
                holderName = "Dynasty Legend",
                teamAbbr = "PRO",
                value = when (sportMeta.id) {
                    "football" -> 42000
                    "basketball" -> 18500
                    "baseball" -> 1950
                    "soccer" -> 220
                    else -> 480
                },
                yearSet = 2022
            ),
            "career_2" to RecordEntry(
                recordKey = "career_2",
                label = "Career ${sportMeta.leaderLabel2} Leader",
                holderName = "Ironman Star",
                teamAbbr = "PRO",
                value = when (sportMeta.id) {
                    "football" -> 310
                    "basketball" -> 7400
                    "baseball" -> 360
                    "soccer" -> 145
                    else -> 690
                },
                yearSet = 2023
            )
        )
    }
}
