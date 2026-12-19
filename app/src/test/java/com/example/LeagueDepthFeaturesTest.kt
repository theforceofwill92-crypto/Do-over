package com.example

import com.example.data.InfractionsData
import com.example.data.OwnerProfiles
import com.example.data.RulesPool
import com.example.engine.LeagueGenerator
import com.example.engine.RosterDepthEngine
import com.example.engine.ScoutingGenerator
import com.example.engine.WeeklyAwardsEngine
import com.example.model.BoxScore
import com.example.model.BoxScorePlayerStat
import com.example.model.NewsItem
import com.example.model.RivalLeague
import com.example.model.ScheduledGame
import com.example.model.SportsConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class LeagueDepthFeaturesTest {

    @Test
    fun multiEraFuturistic2050AndCustomFinancialsApply() {
        val state = LeagueGenerator.createNewLeague(
            commissionerName = "Alex Vance",
            leagueName = "Apex Global League",
            sport = "basketball",
            playerMakeup = "global",
            eraId = "futuristic_2050",
            archetype = "balanced",
            seed = 101L,
            customStartCash = 155.0,
            customSalaryCap = 450.0,
            customRevenueSharing = 35,
            customTeamCount = 24
        )
        assertEquals(2050, state.year)
        assertEquals(24, state.teams.size)
        assertEquals(450.0, state.salaryCap, 0.01)
        assertEquals(35, state.revenueSharingRate)
        assertTrue("Expected custom start cash near 155M", state.leagueCash >= 150.0)
        assertEquals("Hawk-Eye / Sky Judge", state.officiating.replayTech)
        assertTrue(state.freeAgents.isNotEmpty())
        assertEquals(5, state.activeRuleProposals.size)
        assertTrue(state.teams.all { it.ownerGroup.name.isNotBlank() && it.ownerGroup.personality.isNotBlank() })
    }

    @Test
    fun weeklyAwardsSelectOnePerConferenceAndBoostPlayer() {
        val state = LeagueGenerator.createNewLeague(
            commissionerName = "Commish",
            leagueName = "Test Gridiron",
            sport = "football",
            playerMakeup = "modern",
            eraId = "modern_streaming",
            archetype = "balanced",
            seed = 42L
        )
        val teamsByConf = state.teams.groupBy { it.conferenceId }
        val confNames = teamsByConf.keys.toList()
        val t0 = teamsByConf.getValue(confNames[0]).first()
        val t1 = teamsByConf.getValue(confNames[1]).first()
        val p0 = state.players.first { it.teamId == t0.id }
        val p1 = state.players.first { it.teamId == t1.id }
        val initialMorale0 = p0.morale
        val initialMorale1 = p1.morale

        val game = ScheduledGame(
            id = "g_potw",
            week = 1,
            homeId = t0.id,
            awayId = t1.id,
            broadcastSlot = "primeTime",
            hypeScore = 88,
            played = true,
            boxScore = BoxScore(
                gameId = "g_potw",
                week = 1,
                homeScore = 28,
                awayScore = 24,
                mvpPlayerId = p0.id,
                mvpName = p0.name,
                mvpSummary = "340 yds, 4 TD",
                attendance = 68000,
                tvViewersMillions = 18.4,
                playerStats = listOf(
                    BoxScorePlayerStat(p0.id, p0.name, t0.id, p0.position, 340, 4, 0, 0, 9.6),
                    BoxScorePlayerStat(p1.id, p1.name, t1.id, p1.position, 310, 3, 1, 0, 9.1)
                )
            )
        )

        val mutablePlayers = state.players.toMutableList()
        val awards = WeeklyAwardsEngine.computeAndApply(
            week = 1,
            year = state.year,
            sport = state.sport,
            weekGames = listOf(game),
            teamsMap = state.teams.associateBy { it.id },
            playersList = mutablePlayers
        )

        assertEquals(2, awards.size)
        val updated0 = mutablePlayers.first { it.id == p0.id }
        val updated1 = mutablePlayers.first { it.id == p1.id }
        assertEquals((initialMorale0 + 5).coerceIn(0, 100), updated0.morale)
        assertEquals((initialMorale1 + 5).coerceIn(0, 100), updated1.morale)
        assertEquals(1, updated0.potwCount)
        assertTrue(updated0.milestones.any { it.contains("POTW") })
        assertTrue(updated1.milestones.any { it.contains("POTW") })
    }

    @Test
    fun disciplineDeskAppliesAllThreeRulingTiersAndFlightRisk() {
        val base = LeagueGenerator.createNewLeague(
            commissionerName = "Commish",
            leagueName = "Test Hoops",
            sport = "basketball",
            playerMakeup = "modern",
            eraId = "modern_streaming",
            archetype = "balanced",
            seed = 77L
        ).copy(
            rivalLeague = RivalLeague(isActive = true, name = "Apex Rival")
        )
        val cases = InfractionsData.generateWeeklyCases(base, week = 2, rng = Random(7))
        assertTrue(cases.size in 1..2)
        val stateWithCase = base.copy(disciplineCases = cases)
        val targetCase = cases.first()
        val originalPlayer = base.players.first { it.id == targetCase.playerId }

        val fineResult = InfractionsData.applyRuling(stateWithCase, targetCase.id, "fine_only")
        assertEquals((base.unionHappiness + 4).coerceIn(0, 100), fineResult.unionHappiness)
        assertEquals((base.sponsorTrust - 4).coerceIn(0, 100), fineResult.sponsorTrust)
        assertEquals(0, fineResult.players.first { it.id == targetCase.playerId }.suspensionWeeks)

        val stdResult = InfractionsData.applyRuling(stateWithCase, targetCase.id, "standard_suspension")
        assertEquals(3, stdResult.players.first { it.id == targetCase.playerId }.suspensionWeeks)

        val primedPlayers = stateWithCase.players.map {
            if (it.id == targetCase.playerId) it.copy(morale = 60, rating = 86) else it
        }
        val heavyResult = InfractionsData.applyRuling(
            stateWithCase.copy(players = primedPlayers),
            targetCase.id,
            "heavy_hammer"
        )
        val hammered = heavyResult.players.first { it.id == targetCase.playerId }
        assertEquals(10, hammered.suspensionWeeks)
        assertEquals(45, hammered.morale)
        assertTrue("Heavy hammer should trigger flight risk with active rival", hammered.flightRiskWeeks >= 1)
        assertTrue(hammered.milestones.any { it.contains("Suspended (10G)") })
        assertTrue(heavyResult.disciplineCases.first { it.id == targetCase.id }.resolved)
        assertEquals(originalPlayer.id, hammered.id)
    }

    @Test
    fun rulesPoolProvidesTwoGeneralAndThreeSportSpecificPerSport() {
        val state = LeagueGenerator.createNewLeague(
            commissionerName = "Commish",
            leagueName = "Test League",
            sport = "soccer",
            playerMakeup = "global",
            eraId = "global_superleague",
            archetype = "balanced",
            seed = 12L
        )
        SportsConfig.sports.keys.forEach { sport ->
            val slate = RulesPool.getCommitteeSlate(sport)
            assertEquals("Expected 5 rules for $sport", 5, slate.size)
            assertEquals("Expected 2 general rules for $sport", 2, slate.count { it.scope == "general" })
            assertEquals("Expected 3 sport rules for $sport", 3, slate.count { it.scope == "sport" && it.sport == sport })
            val tally = OwnerProfiles.tallyRuleVote(state.teams, slate.first())
            assertEquals(state.teams.size, tally.yesVotes + tally.noVotes)
        }
        val dealTally = OwnerProfiles.evaluateStadiumDealVote(state.teams, requiresLeagueSubsidy = true)
        assertEquals(state.teams.size, dealTally.yesVotes + dealTally.noVotes)
    }

    @Test
    fun depthChartAutoSignsFaOnVacantInjuredPositionAndOfficiatingUpdates() {
        val state = LeagueGenerator.createNewLeague(
            commissionerName = "Commish",
            leagueName = "Test Ice",
            sport = "hockey",
            playerMakeup = "modern",
            eraId = "modern_streaming",
            archetype = "balanced",
            seed = 99L
        )
        val team = state.teams.first()
        val targetPos = state.players.first { it.teamId == team.id }.position
        val injuredRoster = state.players.map {
            if (it.teamId == team.id && it.position == targetPos) it.copy(injuryWeeks = 3) else it
        }
        val newsOut = mutableListOf<NewsItem>()
        val (updatedPlayers, remainingFa) = RosterDepthEngine.autoSignInjuredGaps(
            teams = listOf(team),
            players = injuredRoster,
            freeAgents = state.freeAgents,
            salaryCap = state.salaryCap,
            year = state.year,
            week = 4,
            newsOut = newsOut
        )
        assertTrue(updatedPlayers.size > injuredRoster.size)
        assertTrue(remainingFa.size < state.freeAgents.size)
        assertTrue(newsOut.any { it.headline.contains("ROSTER SIGNING") })

        val upgraded = RosterDepthEngine.upgradeReplayTech(state)
        assertEquals("Hawk-Eye / Sky Judge", upgraded.officiating.replayTech)
        assertEquals(state.leagueCash - 6.0, upgraded.leagueCash, 0.01)

        val paid = RosterDepthEngine.adjustRefereePay(upgraded, raise = true)
        assertTrue(paid.officiating.refUnionHappiness >= upgraded.officiating.refUnionHappiness)

        val reprimanded = RosterDepthEngine.reprimandCrew(paid)
        assertTrue(reprimanded.officiating.refUnionHappiness < paid.officiating.refUnionHappiness)
    }

    @Test
    fun scoutingGeneratorBuildsSportSpecificReportsForAllSports() {
        SportsConfig.sports.keys.forEach { sport ->
            val state = LeagueGenerator.createNewLeague(
                commissionerName = "Commish",
                leagueName = "Scout $sport",
                sport = sport,
                playerMakeup = "modern",
                eraId = "modern_streaming",
                archetype = "balanced",
                seed = 33L
            )
            val (prospects, reports) = ScoutingGenerator.generateDraftClass(state, size = 6, rng = Random(33))
            assertEquals(6, prospects.size)
            assertEquals(6, reports.size)
            prospects.forEach { p ->
                val report = reports[p.id]
                assertNotNull(report)
                assertEquals(3, report!!.measurables.size)
                assertTrue(report.proComparison.isNotBlank())
                assertTrue(report.strength.isNotBlank())
                assertTrue(report.redFlag.isNotBlank())
            }
        }
    }
}
