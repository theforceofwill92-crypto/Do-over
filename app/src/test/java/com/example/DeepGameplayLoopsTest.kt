package com.example

import com.example.engine.CoachingMarketEngine
import com.example.engine.EconomyCycleEngine
import com.example.engine.FranchiseHistoryEngine
import com.example.engine.LeagueGenerator
import com.example.engine.LiveGameBroadcastEngine
import com.example.engine.RetentionVoteEngine
import com.example.model.ChampionRecord
import com.example.model.HallOfFameEntry
import com.example.model.RetiredPlayerRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class DeepGameplayLoopsTest {

    private fun baseLeague(seed: Long = 42L) = LeagueGenerator.createNewLeague(
        commissionerName = "Test Commish",
        leagueName = "Test League",
        sport = "basketball",
        playerMakeup = "men",
        eraId = "modern_streaming",
        archetype = "mogul",
        seed = seed,
        customTeamCount = 12
    )

    @Test
    fun economyCycle_rolloverUpdatesCycleAndLuxuryTaxDistributes() {
        val base = baseLeague(7L)
        // Push one team's salary well above cap to guarantee a tax pool
        val richTeamId = base.teams.first().id
        val inflatedPlayers = base.players.map { p ->
            if (p.teamId == richTeamId) p.copy(salaryMillions = 30.0) else p
        }
        val taxedState = base.copy(salaryCap = 100.0, players = inflatedPlayers)
        val summary = EconomyCycleEngine.liveLuxuryTaxSummary(taxedState)
        assertTrue("Expected positive luxury tax pool", summary.totalTaxPoolMillions > 0.0)
        assertTrue("Expected at least one over-cap club", summary.overCapClubs >= 1)

        val distributed = EconomyCycleEngine.distributeLuxuryTax(taxedState)
        assertEquals(taxedState.year, distributed.economyState.lastRedistributionYear)
        assertTrue("League should earn 15% tax fee", distributed.leagueCash > taxedState.leagueCash)

        val rolled = EconomyCycleEngine.rolloverSeason(distributed, taxedState.year + 1, Random(3L))
        assertTrue(rolled.economyState.cycle in setOf("BOOM", "STEADY", "CORD_CUTTING", "RECESSION"))
        assertTrue(rolled.economyState.tvAdDemandIndex in 70..130)
        assertTrue(rolled.salaryCap > 0.0)
    }

    @Test
    fun coachingMarket_generatesCandidatesComputesFitAndHires() {
        val base = baseLeague(11L)
        val candidates = CoachingMarketEngine.ensureCandidates(base, Random(11L))
        assertTrue("Expected >= 4 candidates", candidates.size >= 4)

        val withPool = base.copy(coachMarket = candidates, leagueCash = 50.0)
        val hotSeat = CoachingMarketEngine.hotSeatTeams(withPool)
        assertEquals(withPool.teams.size, hotSeat.size)
        assertTrue(hotSeat.first().pressureScore >= hotSeat.last().pressureScore)

        val targetTeam = hotSeat.first().team
        val pick = candidates.first()
        val hired = CoachingMarketEngine.hireCoach(withPool, targetTeam.id, pick)
        val updatedTeam = hired.teams.first { it.id == targetTeam.id }
        assertEquals(pick.name, updatedTeam.headCoach.name)
        assertEquals(pick.scheme, updatedTeam.headCoach.scheme)
        assertEquals(candidates.size - 1, hired.coachMarket.size)
        assertTrue(hired.leagueCash < withPool.leagueCash)

        val (bonus, label) = CoachingMarketEngine.schemeFitBonus(updatedTeam, 25.0)
        assertTrue(bonus >= 0 && label.isNotBlank())
    }

    @Test
    fun retentionVote_triggersAtLowSecurityAndResolvesSurviveOrFire() {
        val base = baseLeague(19L)
        val triggered = RetentionVoteEngine.checkUltimatum(base.copy(jobSecurity = 30))
        assertTrue(triggered.retentionUltimatum.active)

        // Friendly board survives
        val happyTeams = triggered.teams.map {
            it.copy(ownerGroup = it.ownerGroup.copy(individualApproval = 90))
        }
        val (survivedState, survivedResult) = RetentionVoteEngine.executeVote(
            triggered.copy(teams = happyTeams, leagueCash = 40.0),
            "CASH_DIVIDEND"
        )
        assertTrue(survivedResult.survived)
        assertNull(survivedState.firedReason)
        assertFalse(survivedState.retentionUltimatum.active)

        // Hostile board ousts commissioner
        val angryTeams = triggered.teams.map {
            it.copy(ownerGroup = it.ownerGroup.copy(individualApproval = 15))
        }
        val (firedState, firedResult) = RetentionVoteEngine.executeVote(
            triggered.copy(teams = angryTeams, jobSecurity = 10),
            "DEFY_BOARD"
        )
        assertFalse(firedResult.survived)
        assertNotNull(firedState.firedReason)
    }

    @Test
    fun liveGameBroadcast_buildsEventStreamMatchingFinalBoxScore() {
        val base = baseLeague(23L)
        val game = base.schedule.first { !it.played }
        val session = LiveGameBroadcastEngine.buildSession(base, game, Random(23L))

        assertTrue(session.events.size >= 4)
        val finalEvent = session.events.last()
        assertEquals(session.finalBoxScore.homeScore, finalEvent.homeScore)
        assertEquals(session.finalBoxScore.awayScore, finalEvent.awayScore)
        assertTrue(session.game.played)
        assertNotNull(session.game.boxScore)
    }

    @Test
    fun franchiseHistory_aggregatesTitlesLeadersAndTimeline() {
        val base = baseLeague(29L)
        val champTeam = base.teams.first()
        val runnerUp = base.teams[1]
        val state = base.copy(
            championsHistory = listOf(
                ChampionRecord(
                    year = 2026,
                    teamId = champTeam.id,
                    teamName = "${champTeam.city} ${champTeam.name}",
                    teamAbbr = champTeam.abbreviation,
                    runnerUpAbbr = runnerUp.abbreviation,
                    finalsScore = "4-2",
                    mvpName = "Legend Ace"
                )
            ),
            hallOfFame = listOf(
                HallOfFameEntry(
                    playerId = "hof_1",
                    name = "Legend Ace",
                    position = "PG",
                    inductedYear = 2027,
                    primaryTeamAbbr = champTeam.abbreviation,
                    careerPeakRating = 96,
                    careerHighlight = "1x MVP"
                )
            ),
            retiredPlayers = listOf(
                RetiredPlayerRecord(
                    playerId = "ret_1",
                    name = "Legend Ace",
                    position = "PG",
                    primaryTeamId = champTeam.id,
                    primaryTeamAbbr = champTeam.abbreviation,
                    retiredYear = 2026,
                    draftYear = 2014,
                    peakRating = 96,
                    championships = 1,
                    mvps = 1,
                    careerPrimaryStat = 15000
                )
            ),
            dynastyMilestones = listOf("S2026 Expansion Charter Signed")
        )

        val franchises = FranchiseHistoryEngine.buildFranchiseRows(state)
        assertEquals(champTeam.id, franchises.first().teamId)
        assertEquals(1, franchises.first().titles)
        assertEquals("Legend Ace", franchises.first().legendName)

        val leaders = FranchiseHistoryEngine.buildAllTimeLeaders(state)
        assertEquals("Legend Ace", leaders.first().playerName)
        assertTrue(leaders.first().isHallOfFame)
        assertEquals(15000, leaders.first().primaryStatTotal)

        val timeline = FranchiseHistoryEngine.buildDynastyTimeline(state)
        assertEquals(3, timeline.size)
        assertEquals(2027, timeline.first().year)
    }
}
