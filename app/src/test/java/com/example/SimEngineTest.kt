package com.example

import com.example.engine.LeagueGenerator
import com.example.engine.SimEngine
import com.example.model.SportsConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class SimEngineTest {

    @Test
    fun `create league and simulate full season through offseason`() {
        val rng = Random(42L)
        var state = LeagueGenerator.createNewLeague(
            commissionerName = "Alex Vance",
            leagueName = "Apex League",
            sport = "basketball",
            playerMakeup = "mixed",
            eraId = "global_superleague",
            archetype = "diplomat",
            seed = 42L
        )
        assertEquals(24, state.teams.size)
        assertTrue(state.players.size >= 160)

        val sportMeta = SportsConfig.sports.getValue("basketball")
        val maxPlayoffWeek = sportMeta.regularSeasonWeeks + 3

        var safetySteps = 0
        while (state.seasonsCompleted == 0 && state.firedReason == null && safetySteps < 40) {
            if (state.activeCrisis != null) {
                state = SimEngine.applyCrisisResolution(state, state.activeCrisis!!.options.first())
            }
            state = SimEngine.advanceWeek(state, rng)
            safetySteps++
        }

        assertEquals(1, state.seasonsCompleted)
        assertEquals(1, state.week)
        assertEquals(2036, state.year)
        assertTrue(state.championshipsAwarded >= 1 || state.championsHistory.isNotEmpty())
        assertTrue(state.notableArchiveGames.isNotEmpty())
        assertNotNull(state.schedule.firstOrNull())
        assertTrue(maxPlayoffWeek > sportMeta.regularSeasonWeeks)
    }

    @Test
    fun `verify eras and archetypes match spec`() {
        val merger = LeagueGenerator.createNewLeague(
            commissionerName = "Pat Quinn",
            leagueName = "Merger Bowl",
            sport = "football",
            playerMakeup = "women",
            eraId = "1970s_merger",
            archetype = "mogul",
            seed = 7L
        )
        assertEquals(1976, merger.year)
        assertEquals(12.0, merger.salaryCap, 0.01)
        assertTrue(merger.rivalLeague.isActive)
        assertEquals(80, merger.smallMarketApproval)
        assertEquals(55, merger.unionHappiness)
        assertEquals(50.0, merger.leagueCash, 0.01)
        assertTrue(merger.players.all { it.gender == "F" })

        val global = LeagueGenerator.createNewLeague(
            commissionerName = "Jordan Vance",
            leagueName = "World League",
            sport = "hockey",
            playerMakeup = "men",
            eraId = "global_superleague",
            archetype = "traditionalist",
            seed = 9L
        )
        assertEquals(2035, global.year)
        assertEquals(300.0, global.salaryCap, 0.01)
        assertEquals(listOf("North America", "Overseas"), global.alignment.conferences)
        assertEquals(90, global.sponsorTrust)
        assertEquals(80, global.fanSentiment)
    }

    @Test
    fun `verify monogram extraction and 2-tier auto realignment rules`() {
        assertEquals("EMP", com.example.ui.components.extractTeamMonogram("Empire"))
        assertEquals("VT", com.example.ui.components.extractTeamMonogram("Vice Tide"))
        assertEquals("BH", com.example.ui.components.extractTeamMonogram("Bay Hawks"))

        val base = LeagueGenerator.createNewLeague(
            commissionerName = "Alex Vance",
            leagueName = "Test League",
            sport = "football",
            playerMakeup = "men",
            eraId = "modern_streaming",
            archetype = "mogul",
            seed = 11L
        )
        // Add 2 overseas teams (< 4 threshold) + 1 dual-franchise New York team
        val extraTeams = listOf(
            base.teams[0].copy(id = "ov_1", city = "London", name = "Royals", abbreviation = "LDN", continentBloc = "Europe", timeZoneBelt = "UTC+0"),
            base.teams[1].copy(id = "ov_2", city = "Tokyo", name = "Shoguns", abbreviation = "TYO", continentBloc = "AsiaOceania", timeZoneBelt = "UTC+9"),
            base.teams[0].copy(id = "ny_2", city = "New York", name = "Metros", abbreviation = "NYB", continentBloc = "NorthAmerica", timeZoneBelt = "UTC-5")
        )
        val under4 = com.example.engine.AlignmentEngine.autoRealign(base.copy(teams = base.teams + extraTeams))
        assertEquals(listOf("National", "American"), under4.alignment.conferences)
        assertNotNull(under4.alignment.travelWarning)
        val nyTeamsUnder4 = under4.teams.filter { it.city == "New York" }
        assertEquals(2, nyTeamsUnder4.size)
        assertTrue(nyTeamsUnder4[0].conferenceId != nyTeamsUnder4[1].conferenceId)

        // Add 2 more overseas teams (4 total >= threshold) -> Overseas conference strictly reserved for non-NorthAmerica
        val moreOv = listOf(
            base.teams[0].copy(id = "ov_3", city = "Berlin", name = "Eagles", abbreviation = "BER", continentBloc = "Europe", timeZoneBelt = "UTC+1"),
            base.teams[1].copy(id = "ov_4", city = "Sao Paulo", name = "Samba", abbreviation = "SAO", continentBloc = "SouthAmerica", timeZoneBelt = "UTC-3")
        )
        val at4 = com.example.engine.AlignmentEngine.autoRealign(under4.copy(teams = under4.teams + moreOv))
        assertTrue("Overseas" in at4.alignment.conferences)
        assertEquals(null, at4.alignment.travelWarning)
        assertTrue(at4.teams.filter { it.conferenceId == "Overseas" }.all { it.continentBloc != "NorthAmerica" })
        assertTrue(at4.teams.filter { it.continentBloc == "NorthAmerica" }.all { it.conferenceId != "Overseas" })
        val nyTeamsAt4 = at4.teams.filter { it.city == "New York" }
        assertTrue(nyTeamsAt4[0].conferenceId != nyTeamsAt4[1].conferenceId)
    }

    @Test
    fun `verify schedule bye constraints co-tenants and bye swapping`() {
        val state = LeagueGenerator.createNewLeague(
            commissionerName = "Alex Vance",
            leagueName = "Gridiron Pro",
            sport = "football",
            playerMakeup = "men",
            eraId = "global_superleague",
            archetype = "mogul",
            seed = 99L
        )
        val sportMeta = SportsConfig.sports.getValue("football")
        val totalWeeks = sportMeta.gamesPerTeam + state.alignment.byeWeeksPerTeam
        assertEquals(17, totalWeeks)

        // Every team plays gamesPerTeam games
        state.teams.forEach { t ->
            val playedCount = state.schedule.count { it.homeId == t.id || it.awayId == t.id }
            assertEquals(sportMeta.gamesPerTeam, playedCount)
        }

        // Every week has even number of teams on bye (for even-team league) & valid broadcastSlot tags
        val validSlots = setOf("regional", "primeTime", "streaming")
        assertTrue(state.schedule.all { it.broadcastSlot in validSlots })
        for (wk in 1..totalWeeks) {
            val onBye = com.example.engine.ScheduleEngine.teamsOnByeForWeek(state, wk)
            assertEquals(0, onBye.size % 2)
        }

        // Dual-market co-tenants never at home in same week
        val baseWithDual = state.copy(
            teams = state.teams + state.teams[0].copy(
                id = "team_dual_ny",
                city = state.teams[0].city,
                name = "Empire B",
                abbreviation = "NYB"
            )
        ).let { com.example.engine.AlignmentEngine.autoRealign(it) }
        val dualSched = com.example.engine.ScheduleEngine.generateRegularSchedule(
            teams = baseWithDual.teams,
            players = baseWithDual.players,
            gamesPerTeam = sportMeta.gamesPerTeam,
            byeWeeksPerTeam = baseWithDual.alignment.byeWeeksPerTeam,
            rng = Random(55L)
        )
        val coTenantA = baseWithDual.teams.first { it.sharedStadiumWithTeamId != null }
        val coTenantBId = coTenantA.sharedStadiumWithTeamId!!
        for (wk in 1..totalWeeks) {
            val homeIds = dualSched.filter { it.week == wk }.map { it.homeId }.toSet()
            assertTrue(!(coTenantA.id in homeIds && coTenantBId in homeIds))
        }

        // Bye swap preserves game counts
        val swapped = com.example.engine.ScheduleEngine.swapTeamByes(
            schedule = state.schedule,
            teams = state.teams,
            players = state.players,
            teamAId = state.teams[0].id,
            teamBId = state.teams[1].id,
            gamesPerTeam = sportMeta.gamesPerTeam,
            byeWeeksPerTeam = state.alignment.byeWeeksPerTeam,
            lockedMatchups = emptyList()
        )
        assertNotNull(swapped)
        state.teams.forEach { t ->
            assertEquals(sportMeta.gamesPerTeam, swapped!!.count { it.homeId == t.id || it.awayId == t.id })
        }
    }

    @Test
    fun `verify score-first box score splits and stat reconciliation`() {
        val state = LeagueGenerator.createNewLeague(
            commissionerName = "Alex Vance",
            leagueName = "Hoop Showcase",
            sport = "basketball",
            playerMakeup = "mixed",
            eraId = "modern_streaming",
            archetype = "diplomat",
            seed = 123L
        )
        val game = state.schedule.first()
        val home = state.teams.first { it.id == game.homeId }
        val away = state.teams.first { it.id == game.awayId }
        val modifiedState = state.copy(
            alignment = state.alignment.copy(
                conferenceRules = state.alignment.conferenceRules + (home.conferenceId to listOf("designated_offense"))
            )
        )
        val box = com.example.engine.BoxScoreGenerator.simulateGame(
            game = game,
            home = home,
            away = away,
            homeRoster = state.players.filter { it.teamId == home.id },
            awayRoster = state.players.filter { it.teamId == away.id },
            state = modifiedState,
            rng = Random(123L)
        )

        assertTrue(box.periodSplits.isNotEmpty())
        assertEquals(box.homeScore, box.periodSplits.sumOf { it.homeScore })
        assertEquals(box.awayScore, box.periodSplits.sumOf { it.awayScore })
        assertTrue("designated_offense" in box.homeConferenceRulesApplied)
        assertEquals(box.homeScore, box.playerStats.filter { it.teamId == home.id }.sumOf { it.stat1 })
        assertEquals(box.awayScore, box.playerStats.filter { it.teamId == away.id }.sumOf { it.stat1 })
    }

    @Test
    fun `verify stadium ultimatum tier3 naming rights and dual market rival stadium`() {
        val base = LeagueGenerator.createNewLeague(
            commissionerName = "Alex Vance",
            leagueName = "Metro League",
            sport = "football",
            playerMakeup = "men",
            eraId = "modern_streaming",
            archetype = "mogul",
            seed = 77L
        )
        val nyTeam = base.teams.first { it.marketTier == "big" }
        val catalog = com.example.data.SatiricalBrandGenerator.generateNamingRightsCatalog(nyTeam.city, Random(1L))
        assertEquals(3, catalog.size)
        assertEquals(0.20, catalog[2].bankruptcyScandalRisk, 0.001)

        // Separate Rival dual-market club stays in opposite conference without sharing stadium
        val rivalClub = nyTeam.copy(
            id = "team_rival_ny",
            name = "Metros",
            abbreviation = "NYM",
            stadiumStatus = "Separate_Rival",
            metroPoolSplit = true,
            localTvModel = "Metro_Pool_Split"
        )
        val aligned = com.example.engine.AlignmentEngine.autoRealign(base.copy(teams = base.teams + rivalClub))
        val a = aligned.teams.first { it.id == nyTeam.id }
        val b = aligned.teams.first { it.id == "team_rival_ny" }
        assertTrue(a.conferenceId != b.conferenceId)
        assertEquals(null, b.sharedStadiumWithTeamId)

        // Stadium Ultimatum triggers when stadiumAge > 25
        val agingState = base.copy(
            week = 1,
            teams = base.teams.mapIndexed { i, t -> if (i == 0) t.copy(stadiumAge = 29, stadiumCondition = 42) else t }
        )
        var ultimatumSeen = false
        for (s in 1L..25L) {
            val c = com.example.data.EconomyCrisisBuilders.evaluateEconomyAndMediaCrisis(agingState, Random(s))
            if (c?.type == "stadium_ultimatum") {
                ultimatumSeen = true
                val resolved = SimEngine.applyCrisisResolution(agingState.copy(activeCrisis = c), c.options.first())
                assertEquals(0, resolved.teams.first().stadiumAge)
                assertEquals(100, resolved.teams.first().stadiumCondition)
                break
            }
        }
        assertTrue(ultimatumSeen)
    }

    @Test
    fun `verify network flex demand boycott grace period and insurance auto reimbursement`() {
        val base = LeagueGenerator.createNewLeague(
            commissionerName = "Alex Vance",
            leagueName = "Flex League",
            sport = "football",
            playerMakeup = "men",
            eraId = "modern_streaming",
            archetype = "mogul",
            seed = 88L
        )
        // Broadcast package fan deltas match spec (+5 / -2 / -6)
        assertEquals(5, SportsConfig.broadcastCatalog.first { it.slot == "flagshipNetwork" }.fanDelta)
        assertEquals(-2, SportsConfig.broadcastCatalog.first { it.slot == "cablePackage" }.fanDelta)
        assertEquals(-6, SportsConfig.broadcastCatalog.first { it.slot == "streamingExclusive" }.fanDelta)

        // Network Flex Demand in Weeks 10-16 when primeTime/streaming hype < 45 and regional > 75
        val wk12Games = base.schedule.filter { it.week == 12 }
        assertTrue(wk12Games.size >= 2)
        val gLow = wk12Games[0].copy(broadcastSlot = "primeTime", hypeScore = 38)
        val gHot = wk12Games[1].copy(broadcastSlot = "regional", hypeScore = 84)
        val flexSched = base.schedule.map {
            when (it.id) {
                gLow.id -> gLow
                gHot.id -> gHot
                else -> it
            }
        }
        val flexState = base.copy(week = 12, schedule = flexSched)
        val flexCrisis = com.example.data.EconomyCrisisBuilders.evaluateEconomyAndMediaCrisis(flexState, Random(5L))
        assertNotNull(flexCrisis)
        assertEquals("network_flex_demand", flexCrisis!!.type)
        val afterFlex = SimEngine.applyCrisisResolution(flexState.copy(activeCrisis = flexCrisis), flexCrisis.options.first())
        assertEquals(-4, flexCrisis.options.first().unionDelta)
        assertEquals(10, afterFlex.teams.first { it.id == gHot.homeId }.fatigue)

        // Comprehensive insurance reimburses 85% and sets 3-yr +40% rate hike
        val insuredState = base.copy(
            leagueCash = 50.0,
            leagueInsurance = com.example.model.LeagueInsurance(tier = "comprehensive", annualPremium = 20.0, rateHikeYears = 0),
            activeCrisis = com.example.model.ActiveCrisis(
                id = "cat_test",
                type = "catastrophe_claim",
                stage = 1,
                title = "Storm",
                headline = "Storm",
                description = "Storm",
                severity = "CRITICAL",
                options = listOf(
                    com.example.model.CrisisOption("claim", "Pay $20M", "Claim", cashDelta = -20.0)
                )
            )
        )
        val afterClaim = SimEngine.applyCrisisResolution(insuredState, insuredState.activeCrisis!!.options.first())
        // 50 - 20 + 17 (85% of 20) = 47.0
        assertEquals(47.0, afterClaim.leagueCash, 0.01)
        assertEquals(3, afterClaim.leagueInsurance.rateHikeYears)
        assertEquals(28.0, afterClaim.leagueInsurance.annualPremium, 0.01) // 20 * 1.4 = 28

        // Satirical sponsors attach ruleDemandId on high tier
        val slate = com.example.data.SatiricalBrandGenerator.generateSponsorSlate(Random(33L))
        assertTrue(slate.any { it.tier == "high" && it.ruleDemandId != null })
    }

    @Test
    fun `verify coach schemes allstar vote flight risk defection merger outcomes and multi expansion`() {
        // 1. Exact 4 coaching schemes
        assertEquals(
            listOf("Pace & Space", "Grind-It-Out", "Player Developer", "Hardliner"),
            SportsConfig.coachSchemes
        )

        val mergerEra = LeagueGenerator.createNewLeague(
            commissionerName = "Alex Vance",
            leagueName = "Heritage League",
            sport = "basketball",
            playerMakeup = "men",
            eraId = "1970s_merger",
            archetype = "mogul",
            seed = 101L
        )
        assertTrue(mergerEra.teams.all { it.headCoach.scheme in SportsConfig.coachSchemes })

        // 2. Mid-season All-Star Weekend format vote (3 options) & MVP milestone
        val regWeeks = SportsConfig.totalRegularWeeks(mergerEra.sport, mergerEra.alignment.byeWeeksPerTeam)
        val midWeek = regWeeks / 2
        val asCrisis = com.example.data.TalentRivalCrisisBuilders.evaluateTalentAndRivalCrises(
            mergerEra.copy(week = midWeek, lastAllStarYear = 0),
            Random(1L)
        )
        assertNotNull(asCrisis)
        assertEquals("all_star_weekend", asCrisis!!.type)
        assertEquals(3, asCrisis.options.size)
        val afterAs = SimEngine.applyCrisisResolution(mergerEra.copy(week = midWeek, activeCrisis = asCrisis), asCrisis.options[2])
        assertEquals("elam_target", afterAs.allStarFormat)
        assertEquals(mergerEra.year, afterAs.lastAllStarYear)
        assertTrue(afterAs.players.any { p -> p.milestones.any { it.contains("All-Star MVP") } })

        // 3. Rival League 1-week Flight Risk -> defection (+20 Rival Hype) if not intervened
        val star = mergerEra.players.first { it.rating >= 85 }.copy(morale = 32, flightRiskWeeks = 1)
        val flightState = mergerEra.copy(
            week = 3,
            players = mergerEra.players.map { if (it.id == star.id) star else it }
        )
        val initialRivalHype = flightState.rivalLeague.hype
        val afterFlightWeek = SimEngine.advanceWeek(flightState, Random(12L))
        assertTrue(star.id in afterFlightWeek.rivalLeague.poachedPlayers)
        assertTrue(afterFlightWeek.rivalLeague.hype >= initialRivalHype + 19)

        // 4. Propose Merger -> MLB Dual-Circuit Truce enables Asymmetric Conference Rules + periodic Rule Unification
        val leverage = com.example.engine.MergerAndExpansionEngine.calculateRivalLeverage(afterFlightWeek)
        assertTrue(leverage in 0..100)
        val mlbMerged = com.example.engine.MergerAndExpansionEngine.executeMerger(afterFlightWeek, "mlb_dual_circuit", Random(7L))
        assertEquals(false, mlbMerged.rivalLeague.isActive)
        assertTrue(mlbMerged.periodicRuleUnificationActive)
        assertTrue(mlbMerged.alignment.conferenceRules.values.any { it.isNotEmpty() })
        assertEquals(mergerEra.teams.size + 2, mlbMerged.teams.size)

        // AFL-NFL Equal Merger adds 4 clubs
        val aflMerged = com.example.engine.MergerAndExpansionEngine.executeMerger(afterFlightWeek, "afl_nfl_equal", Random(7L))
        assertEquals(mergerEra.teams.size + 4, aflMerged.teams.size)

        // 5. Simultaneous Multi-Team Expansion Draft respecting protectionLimit & maxLossesPerTeam
        val initialCountsByTeam = mlbMerged.players.groupingBy { it.teamId }.eachCount()
        val expState = com.example.engine.MergerAndExpansionEngine.executeMultiTeamExpansionDraft(
            state = mlbMerged,
            selectedCities = listOf("Austin", "Las Vegas"),
            protectionLimit = 4,
            maxLossesPerTeam = 1,
            expansionLotteryBan = true,
            rng = Random(44L)
        )
        assertEquals(mlbMerged.teams.size + 2, expState.teams.size)
        assertTrue(expState.alignment.expansionLotteryBan)
        // Verify no original team lost more than maxLossesPerTeam (1) in the expansion draft
        val existingIds = mlbMerged.teams.map { it.id }.toSet()
        existingIds.forEach { tid ->
            val before = initialCountsByTeam[tid] ?: 0
            val after = expState.players.count { it.teamId == tid }
            assertTrue("Team $tid lost ${before - after} > 1", before - after <= 1)
        }
    }

    @Test
    fun `verify 3 playoff presets neutral super bowl bye reset best of 7 2-2-1-1-1 and game 7 jackpot`() {
        val base = LeagueGenerator.createNewLeague(
            commissionerName = "Alex Vance",
            leagueName = "Finals Test League",
            sport = "basketball",
            playerMakeup = "men",
            eraId = "modern_streaming",
            archetype = "mogul",
            seed = 202L
        )
        // 1. Playoff round counts for the 3 presets
        assertEquals(2, com.example.engine.PostseasonEngine.playoffRoundCount(base.copy(alignment = base.alignment.copy(playoffPreset = "pennant_only"))))
        assertEquals(3, com.example.engine.PostseasonEngine.playoffRoundCount(base.copy(alignment = base.alignment.copy(playoffPreset = "wildcard"))))
        assertEquals(4, com.example.engine.PostseasonEngine.playoffRoundCount(base.copy(alignment = base.alignment.copy(playoffPreset = "expanded_14"))))

        // Expanded 14-team Round 1 generates 6 Wild Card games
        val regWeeks = SportsConfig.totalRegularWeeks(base.sport, base.alignment.byeWeeksPerTeam)
        val expState = base.copy(alignment = base.alignment.copy(playoffPreset = "expanded_14"))
        val expRound1 = com.example.engine.PostseasonEngine.buildNextPlayoffRound(
            state = expState,
            teams = expState.teams,
            roundWeek = regWeeks + 1,
            existingGames = expState.schedule,
            regWeeks = regWeeks
        )
        assertEquals(6, expRound1.size)

        // 2. Neutral-Site Super Bowl resets 2 finalists' fatigue to 0
        val sbTemplate = com.example.model.ScheduledGame(
            id = "po_final",
            week = regWeeks + 3,
            homeId = base.teams[0].id,
            awayId = base.teams[1].id,
            broadcastSlot = "primeTime",
            hypeScore = 99,
            isPlayoff = true
        )
        val tiredMap = base.teams.associate { t ->
            t.id to if (t.id == sbTemplate.homeId || t.id == sbTemplate.awayId) t.copy(fatigue = 26) else t
        }.toMutableMap()
        val sbState = base.copy(alignment = base.alignment.copy(finalsFormat = "superBowlNeutral"))
        val sbOutcome = com.example.engine.PostseasonEngine.simulateFinalsWeek(
            state = sbState,
            finalsTemplate = sbTemplate,
            teamsMap = tiredMap,
            playersList = base.players.toMutableList(),
            rng = Random(77L)
        )
        assertEquals(1, sbOutcome.playedGames.size)
        assertEquals(0, sbOutcome.updatedTeams[sbTemplate.homeId]?.fatigue)
        assertEquals(0, sbOutcome.updatedTeams[sbTemplate.awayId]?.fatigue)

        // 3. Best-of-7 (2-2-1-1-1): runs 4..7 games, +3 fatigue/game, $4M/game gate cash (+$14M if Game 7)
        val bo7State = base.copy(alignment = base.alignment.copy(finalsFormat = "bestOf7"))
        var seenGame7 = false
        for (seed in 1L..60L) {
            val freshMap = base.teams.associateBy { it.id }.toMutableMap()
            val bo7Outcome = com.example.engine.PostseasonEngine.simulateFinalsWeek(
                state = bo7State,
                finalsTemplate = sbTemplate,
                teamsMap = freshMap,
                playersList = base.players.toMutableList(),
                rng = Random(seed)
            )
            assertTrue(bo7Outcome.playedGames.size in 4..7)
            assertEquals(sbTemplate.homeId, bo7Outcome.playedGames[0].homeId)
            assertEquals(sbTemplate.homeId, bo7Outcome.playedGames[1].homeId)
            assertEquals(sbTemplate.awayId, bo7Outcome.playedGames[2].homeId)
            assertEquals(sbTemplate.awayId, bo7Outcome.playedGames[3].homeId)
            val expectedCash = bo7Outcome.playedGames.size * 4.0 + if (bo7Outcome.hitGame7Jackpot) 14.0 else 0.0
            assertEquals(expectedCash, bo7Outcome.gateCashEarned, 0.01)
            if (bo7Outcome.hitGame7Jackpot) {
                seenGame7 = true
                assertEquals(7, bo7Outcome.playedGames.size)
                assertEquals("4-3 Series", bo7Outcome.finalScoreSummary)
                break
            }
        }
        assertTrue(seenGame7)
    }

    @Test
    fun `verify world championship regional bracket global timezone auction and cross border mini events`() {
        val globalLeague = LeagueGenerator.createNewLeague(
            commissionerName = "Alex Vance",
            leagueName = "World Pro League",
            sport = "football",
            playerMakeup = "mixed",
            eraId = "global_superleague",
            archetype = "mogul",
            seed = 303L
        )
        assertTrue(com.example.engine.PostseasonEngine.isWorldBracketActive(globalLeague))

        val regWeeks = SportsConfig.totalRegularWeeks(globalLeague.sport, globalLeague.alignment.byeWeeksPerTeam)
        val maxPlayoffWeek = com.example.engine.PostseasonEngine.maxPlayoffWeekFor(globalLeague)

        // Regional Round 1 separates NorthAmerica & Overseas teams
        val round1 = com.example.engine.PostseasonEngine.buildNextPlayoffRound(
            state = globalLeague,
            teams = globalLeague.teams,
            roundWeek = regWeeks + 1,
            existingGames = globalLeague.schedule,
            regWeeks = regWeeks
        )
        assertTrue(round1.any { it.id.startsWith("po_na_") })
        assertTrue(round1.any { it.id.startsWith("po_ov_") })

        // Global Broadcast Time-Zone Choice & Super Bowl Host City Auction crises
        val tzCrisis = com.example.data.InternationalCrisisBuilders.evaluatePostseasonShowcaseCrisis(
            state = globalLeague.copy(week = regWeeks + 1, lastGlobalTimezoneYear = 0),
            regWeeks = regWeeks,
            maxPlayoffWeek = maxPlayoffWeek
        )
        assertNotNull(tzCrisis)
        assertEquals("global_broadcast_timezone", tzCrisis!!.type)
        val afterTz = SimEngine.applyCrisisResolution(globalLeague.copy(week = regWeeks + 1, activeCrisis = tzCrisis), tzCrisis.options[2])
        assertEquals("apac_dual", afterTz.globalBroadcastTimezone)

        val neutralWorld = globalLeague.copy(
            alignment = globalLeague.alignment.copy(worldChampionshipFormat = "neutralSuperBowl"),
            week = maxPlayoffWeek,
            lastFinalsAuctionYear = 0
        )
        val sbAuction = com.example.data.InternationalCrisisBuilders.evaluatePostseasonShowcaseCrisis(
            state = neutralWorld,
            regWeeks = regWeeks,
            maxPlayoffWeek = maxPlayoffWeek
        )
        assertNotNull(sbAuction)
        assertEquals("super_bowl_auction", sbAuction!!.type)
        val afterAuction = SimEngine.applyCrisisResolution(neutralWorld.copy(activeCrisis = sbAuction), sbAuction.options[1])
        assertEquals("London", afterAuction.finalsHostCity)

        // Cross-Border Mini-Events for non-US clubs (country != "USA")
        var fxSeen = false
        var visaSeen = false
        for (s in 1L..80L) {
            val c = com.example.data.InternationalCrisisBuilders.evaluateSeasonalInternationalCrisis(globalLeague, Random(s))
            if (c?.type == "currency_exchange_squeeze") fxSeen = true
            if (c?.type == "border_visa_delay") visaSeen = true
            if (fxSeen && visaSeen) break
        }
        assertTrue(fxSeen)
        assertTrue(visaSeen)
    }

    @Test
    fun `verify soccer 38 match season 7 stats draws and extra time penalty shootout`() {
        val soccer = LeagueGenerator.createNewLeague(
            commissionerName = "Elena Vasquez",
            leagueName = "World Premier Football",
            sport = "soccer",
            playerMakeup = "mixed",
            eraId = "global_superleague",
            archetype = "diplomat",
            seed = 505L
        )
        val meta = SportsConfig.sports.getValue("soccer")
        assertEquals(38, meta.gamesPerTeam)
        assertEquals(listOf("G", "A", "SH", "SV", "YC", "RC", "MIN"), meta.statHeaders)
        assertEquals(38, soccer.schedule.count { it.homeId == soccer.teams[0].id || it.awayId == soccer.teams[0].id })

        // Verify regular season allows draws & produces 7 stats
        var sim = soccer
        var drawSeen = false
        for (w in 1..10) {
            if (sim.activeCrisis != null) sim = SimEngine.applyCrisisResolution(sim, sim.activeCrisis!!.options.first())
            sim = SimEngine.advanceWeek(sim, Random(505L + w))
            if (sim.schedule.any { it.played && it.boxScore != null && it.boxScore!!.homeScore == it.boxScore!!.awayScore }) {
                drawSeen = true
            }
        }
        assertTrue(drawSeen)
        val sampleBox = sim.schedule.first { it.played && it.boxScore != null }.boxScore!!
        assertTrue(sampleBox.playerStats.any { it.stat7 == 90 })

        // Verify knockout match breaks tie with Extra Time / Penalty Shootout
        val koGame = com.example.model.ScheduledGame(
            id = "soccer_ko_final",
            week = 40,
            homeId = soccer.teams[0].id,
            awayId = soccer.teams[1].id,
            broadcastSlot = "primeTime",
            hypeScore = 99,
            isPlayoff = true
        )
        var shootoutSeen = false
        for (s in 1L..50L) {
            val koBox = com.example.engine.BoxScoreGenerator.simulateGame(
                game = koGame,
                home = soccer.teams[0],
                away = soccer.teams[1],
                homeRoster = soccer.players.filter { it.teamId == soccer.teams[0].id },
                awayRoster = soccer.players.filter { it.teamId == soccer.teams[1].id },
                state = soccer,
                rng = Random(s)
            )
            if (koBox.shootoutWinnerId != null) {
                shootoutSeen = true
                assertNotNull(koBox.penaltySummary)
                assertTrue(koBox.periodSplits.size >= 3)
                break
            }
        }
        assertTrue(shootoutSeen)
    }

    @Test
    fun `verify 70 color palette 132 world markets 10 open pool and custom expansion draft`() {
        assertEquals(70, com.example.ui.components.COLOR_PALETTE_70.size)
        assertEquals(132, com.example.data.WorldMarkets.all132.size)
        assertTrue(com.example.data.WorldMarkets.all132.any { it.continentBloc == "Europe" })
        assertTrue(com.example.data.WorldMarkets.all132.any { it.continentBloc == "SouthAmerica" })
        assertTrue(com.example.data.WorldMarkets.all132.any { it.continentBloc == "AsiaOceania" })

        val base = LeagueGenerator.createNewLeague(
            commissionerName = "Alex Vance",
            leagueName = "Global Association",
            sport = "basketball",
            playerMakeup = "men",
            eraId = "modern_streaming",
            archetype = "mogul",
            seed = 606L
        )
        assertEquals(10, base.openMarketPool.size)
        val pickedCities = base.openMarketPool.take(3)
        val customMap = pickedCities.associateWith { city ->
            "Custom $city" to com.example.model.TeamBranding(
                primaryColor = com.example.ui.components.COLOR_PALETTE_70[2].hex,
                secondaryColor = com.example.ui.components.COLOR_PALETTE_70[38].hex,
                badgeStyle = "diamond"
            )
        }
        val expanded = com.example.engine.MergerAndExpansionEngine.executeMultiTeamExpansionDraft(
            state = base,
            selectedCities = pickedCities,
            protectionLimit = 4,
            maxLossesPerTeam = 1,
            expansionLotteryBan = false,
            customTeams = customMap,
            rng = Random(606L)
        )
        assertEquals(base.teams.size + 3, expanded.teams.size)
        assertTrue(expanded.teams.any { it.name == "Custom ${pickedCities[0]}" && it.branding.badgeStyle == "diamond" })
        assertEquals(10, expanded.openMarketPool.size)
    }

    @Test
    fun `verify trade rumors proposals approval and veto for league reasons`() {
        val base = LeagueGenerator.createNewLeague(
            commissionerName = "Alex Vance",
            leagueName = "Trade Test League",
            sport = "basketball",
            playerMakeup = "men",
            eraId = "modern_streaming",
            archetype = "mogul",
            seed = 707L
        )
        val unhappyStar = base.players.first { it.rating >= 84 }.copy(morale = 34)
        val teamRecords = base.teams.mapIndexed { idx, t ->
            if (idx < 4) t.copy(wins = 20, losses = 5)
            else if (idx >= base.teams.size - 4) t.copy(wins = 4, losses = 21)
            else t.copy(wins = 12, losses = 13)
        }
        val midState = base.copy(
            week = 12,
            teams = teamRecords,
            players = base.players.map { if (it.id == unhappyStar.id) unhappyStar else it }
        )

        var proposals = emptyList<com.example.model.TradeProposal>()
        var rumors = emptyList<com.example.model.TradeRumor>()
        for (s in 1L..30L) {
            val (r, p, _) = com.example.engine.TradeEngine.generateWeeklyTradeActivity(midState, Random(s))
            if (r.isNotEmpty()) rumors = r
            if (p.isNotEmpty()) {
                proposals = p
                break
            }
        }
        assertTrue(rumors.any { it.playerId == unhappyStar.id })
        assertTrue(proposals.isNotEmpty())

        val stateWithTrade = midState.copy(tradeRumors = rumors, tradeProposals = proposals)
        val targetId = proposals.first().id

        val afterVeto = com.example.engine.TradeEngine.vetoTrade(stateWithTrade, targetId)
        assertEquals("VETOED", afterVeto.tradeProposals.first { it.id == targetId }.status)
        assertEquals((stateWithTrade.unionHappiness - 10).coerceIn(0, 100), afterVeto.unionHappiness)
        assertEquals((stateWithTrade.smallMarketApproval - 10).coerceIn(0, 100), afterVeto.smallMarketApproval)

        val afterApprove = com.example.engine.TradeEngine.approveTrade(stateWithTrade, targetId)
        assertEquals("APPROVED", afterApprove.tradeProposals.first { it.id == targetId }.status)
        assertEquals(1, afterApprove.completedTradesCount)
    }

    @Test
    fun `verify 10 step offseason wizard rings hof progression and career records`() {
        var state = LeagueGenerator.createNewLeague(
            commissionerName = "Alex Vance",
            leagueName = "Dynasty Test",
            sport = "basketball",
            playerMakeup = "mixed",
            eraId = "modern_streaming",
            archetype = "diplomat",
            seed = 808L
        )
        // Simulate 1 season to generate stats, champion, and career record leaders
        var steps = 0
        val regWks = SportsConfig.totalRegularWeeks(state.sport, state.alignment.byeWeeksPerTeam)
        val maxPo = com.example.engine.PostseasonEngine.maxPlayoffWeekFor(state)
        while (state.week <= maxPo && steps < 40) {
            if (state.activeCrisis != null) state = SimEngine.applyCrisisResolution(state, state.activeCrisis!!.options.first())
            state = SimEngine.advanceWeek(state, Random(808L + steps))
            steps++
        }
        assertTrue(state.championshipRings.isNotEmpty())
        assertTrue(state.recordBook.containsKey("career_1"))

        var wiz = com.example.engine.OffseasonEngine.startOffseasonWizard(state, Random(808L))
        assertTrue(wiz.offseasonWizard.active)
        assertEquals(1, wiz.offseasonWizard.currentStep)

        wiz = com.example.engine.OffseasonEngine.executeStep1RingsAndAwards(wiz)
        assertEquals(2, wiz.offseasonWizard.currentStep)
        wiz = com.example.engine.OffseasonEngine.finishStep2Hof(wiz)
        assertEquals(3, wiz.offseasonWizard.currentStep)
        wiz = com.example.engine.OffseasonEngine.executeStep3Progression(wiz, Random(808L))
        assertTrue(wiz.offseasonWizard.progressionApplied)
        assertEquals(4, wiz.offseasonWizard.currentStep)

        val launched = com.example.engine.OffseasonEngine.completeStep10AndLaunchNextSeason(wiz, Random(808L))
        assertEquals(false, launched.offseasonWizard.active)
        assertEquals(state.year + 1, launched.year)
        assertEquals(1, launched.week)
        assertEquals(10, launched.openMarketPool.size)
    }
}


