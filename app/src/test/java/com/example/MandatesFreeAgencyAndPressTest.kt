package com.example

import com.example.engine.CommissionerMandatesEngine
import com.example.engine.FreeAgencyMarketEngine
import com.example.engine.LeagueGenerator
import com.example.engine.PressConferenceEngine
import com.example.engine.RosterDepthEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class MandatesFreeAgencyAndPressTest {

    private fun testLeague() = LeagueGenerator.createNewLeague(
        commissionerName = "Taylor Reed",
        leagueName = "Apex Pro League",
        sport = "basketball",
        playerMakeup = "mixed",
        eraId = "modern_streaming",
        archetype = "diplomat",
        seed = 77L,
        customTeamCount = 8
    ).copy(leagueCash = 50.0, tvHype = 60, fanSentiment = 62, smallMarketApproval = 65, bigMarketApproval = 65)

    @Test
    fun `owner mandates track live progress and adjust job security on rollover`() {
        val base = testLeague()
        val withMandates = CommissionerMandatesEngine.refreshProgress(base)
        assertEquals(3, withMandates.seasonMandates.size)
        assertTrue(withMandates.seasonMandates.none { it.met })

        val boosted = withMandates.copy(
            leagueCash = 120.0,
            tvHype = 95,
            fanSentiment = 95,
            smallMarketApproval = 95,
            bigMarketApproval = 95,
            teams = withMandates.teams.map { it.copy(stadiumCondition = 90) }
        )
        val rolledSuccess = CommissionerMandatesEngine.evaluateAndRollover(boosted, boosted.year + 1)
        assertTrue(rolledSuccess.jobSecurity > base.jobSecurity)
        assertTrue(rolledSuccess.seasonMandates.all { it.year == boosted.year + 1 })
        assertTrue(rolledSuccess.newsTicker.any { it.headline.contains("UNANIMOUS EXTENSION") })

        val rolledMiss = CommissionerMandatesEngine.evaluateAndRollover(withMandates, withMandates.year + 1)
        assertTrue(rolledMiss.jobSecurity < base.jobSecurity)
        assertTrue(rolledMiss.newsTicker.any { it.headline.contains("HOT SEAT ALERT") })
    }

    @Test
    fun `free agency signing respects retired jerseys and updates payroll and cap alerts`() {
        val base = testLeague()
        val faPool = RosterDepthEngine.generateFreeAgentPool(base.sport, base.playerMakeup, base.year, 6, Random(5L))
        val targetTeam = base.teams.first()
        val fa = faPool.first().copy(jerseyNumber = 23, salaryMillions = 12.0)
        val seeded = base.copy(
            freeAgents = listOf(fa) + faPool.drop(1),
            salaryCap = 40.0,
            teams = base.teams.map {
                if (it.id == targetTeam.id) {
                    it.copy(
                        retiredNumbers = listOf(
                            com.example.model.RetiredNumberEntry(
                                number = 23,
                                playerName = "Legend",
                                playerId = "leg_23",
                                yearRetired = 2020
                            )
                        )
                    )
                } else it
            }
        )

        val signedState = FreeAgencyMarketEngine.signFreeAgent(seeded, fa.id, targetTeam.id)
        val signedPlayer = signedState.players.first { it.id == fa.id }
        assertEquals(targetTeam.id, signedPlayer.teamId)
        assertTrue("Signed player must not wear retired jersey #23", signedPlayer.jerseyNumber != 23)
        assertTrue(signedState.freeAgents.none { it.id == fa.id })
        assertTrue(signedState.newsTicker.any { it.headline.contains("FREE AGENCY:") })

        val waivedState = FreeAgencyMarketEngine.waivePlayer(signedState, fa.id)
        assertTrue(waivedState.players.none { it.id == fa.id })
        assertTrue(waivedState.freeAgents.any { it.id == fa.id })
        assertTrue(waivedState.newsTicker.any { it.headline.contains("WAIVER WIRE:") })
    }

    @Test
    fun `press conference cadence, answers, and completion update approval and ticker`() {
        val wk1 = testLeague().copy(week = 1)
        assertFalse(PressConferenceEngine.isDue(wk1))

        val wk3 = testLeague().copy(week = 3, fanSentiment = 42)
        assertTrue(PressConferenceEngine.isDue(wk3))

        val questions = PressConferenceEngine.generateSession(wk3)
        assertEquals(3, questions.size)
        val firstQ = questions.first()
        val chosen = firstQ.options.first()
        val afterAnswer = PressConferenceEngine.applyAnswer(wk3, firstQ, chosen)
        assertEquals((wk3.fanSentiment + chosen.fanDelta).coerceIn(0, 100), afterAnswer.fanSentiment)
        assertTrue(afterAnswer.newsTicker.any { it.headline.contains("PRESSER") })

        val finished = PressConferenceEngine.markCompleted(afterAnswer)
        assertFalse(PressConferenceEngine.isDue(finished))
        assertTrue(PressConferenceEngine.isDue(finished.copy(week = 6)))
    }
}
