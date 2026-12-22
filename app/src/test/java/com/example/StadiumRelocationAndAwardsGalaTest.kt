package com.example

import com.example.engine.AwardsGalaEngine
import com.example.engine.LeagueGenerator
import com.example.engine.StadiumRelocationEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class StadiumRelocationAndAwardsGalaTest {

    private fun testLeague(sport: String = "basketball") =
        LeagueGenerator.createNewLeague(
            commissionerName = "Casey Jordan",
            leagueName = "Honors Pro League",
            sport = sport,
            playerMakeup = "mixed",
            eraId = "modern_streaming",
            archetype = "diplomat",
            seed = 55L,
            customTeamCount = 8
        ).copy(leagueCash = 80.0, fanSentiment = 65, bigMarketApproval = 60, tvHype = 55)

    @Test
    fun `venue refresh and luxury suite upgrades deduct cash and boost condition and approval`() {
        val base = testLeague()
        val target = base.teams.first()
        val aged = base.copy(
            teams = base.teams.map {
                if (it.id == target.id) it.copy(stadiumCondition = 52, stadiumAge = 24, stadiumStatus = "Aging") else it
            }
        )

        val refreshed = StadiumRelocationEngine.applyRoutineRefresh(aged, target.id)
        assertEquals(76.0, refreshed.leagueCash, 0.01)
        assertEquals(67, refreshed.teams.first { it.id == target.id }.stadiumCondition)

        val upgraded = StadiumRelocationEngine.applyLuxuryExpansion(refreshed, target.id)
        assertEquals(61.0, upgraded.leagueCash, 0.01)
        assertEquals(66, upgraded.bigMarketApproval)
        assertTrue(upgraded.teams.first { it.id == target.id }.luxurySuiteBoost)
    }

    @Test
    fun `mayor negotiation odds, relocation bids, G-4 loan, and veto behave as specified`() {
        assertEquals(0.85, StadiumRelocationEngine.mayorApprovalOdds(20), 0.001)
        assertEquals(0.55, StadiumRelocationEngine.mayorApprovalOdds(50), 0.001)
        assertEquals(0.25, StadiumRelocationEngine.mayorApprovalOdds(80), 0.001)
        assertEquals(-4, StadiumRelocationEngine.mayorFanDelta(20))
        assertEquals(-10, StadiumRelocationEngine.mayorFanDelta(50))
        assertEquals(-16, StadiumRelocationEngine.mayorFanDelta(80))

        val base = testLeague()
        val target = base.teams.first()
        val bids = StadiumRelocationEngine.generateThreeRelocationBids(base, target.id, Random(3L))
        assertEquals(3, bids.size)

        val relocated = StadiumRelocationEngine.approveRelocation(base, target.id, bids.first())
        val moved = relocated.teams.first { it.id == target.id }
        assertEquals(bids.first().city, moved.city)
        assertNotEquals(target.city, moved.city)
        assertEquals("Modern", moved.stadiumStatus)
        assertEquals(100, moved.stadiumCondition)
        assertTrue(relocated.dynastyMilestones.any { it.contains("relocated to ${bids.first().city}") })

        val loaned = StadiumRelocationEngine.brokerG4Loan(base, target.id)
        assertEquals(62.0, loaned.leagueCash, 0.01)
        assertEquals(100, loaned.teams.first { it.id == target.id }.stadiumCondition)
        assertEquals(target.city, loaned.teams.first { it.id == target.id }.city)

        val vetoed = StadiumRelocationEngine.vetoRelocation(base, target.id)
        assertEquals(75, vetoed.fanSentiment)
        assertEquals(
            (target.ownerGroup.individualApproval - 18).coerceIn(5, 100),
            vetoed.teams.first { it.id == target.id }.ownerGroup.individualApproval
        )
    }

    @Test
    fun `awards gala calculates 4 sport-adapted trophies with finalists and applies career impacts once`() {
        assertEquals("Cy Young Award", AwardsGalaEngine.specialistAwardLabel("baseball"))
        assertEquals("Vezina Trophy", AwardsGalaEngine.specialistAwardLabel("hockey"))
        assertEquals("Golden Boot", AwardsGalaEngine.specialistAwardLabel("soccer"))
        assertEquals("Defensive Player of the Year", AwardsGalaEngine.specialistAwardLabel("basketball"))

        val base = testLeague("baseball")
        val boostedPlayers = base.players.mapIndexed { idx, p ->
            p.copy(
                currentPrimaryStat = 100 + (idx * 19) % 190,
                currentSecondaryStat = 30 + (idx * 13) % 90,
                currentTertiaryStat = 10 + (idx * 7) % 40,
                draftYear = if (idx < 3) base.year else base.year - 4,
                isGenerational = idx == 0,
                morale = 60
            )
        }
        val (afterGala, gala) = AwardsGalaEngine.recordGala(base.copy(players = boostedPlayers))
        val keys = gala.winners.map { it.awardKey }.toSet()
        assertEquals(setOf("MVP", "ROY", "DPOY", "COY"), keys)
        assertEquals("Cy Young Award", gala.winners.first { it.awardKey == "DPOY" }.awardLabel)
        assertTrue(gala.winners.all { it.finalists.size == 3 })
        assertTrue(gala.impactApplied)

        val mvpWinner = gala.winners.first { it.awardKey == "MVP" }
        val mvpPlayer = afterGala.players.first { it.id == mvpWinner.playerId }
        assertTrue(mvpPlayer.milestones.any { it.contains("League MVP") })
        assertEquals(70, mvpPlayer.morale)
        assertEquals(65, afterGala.tvHype)
        assertTrue(afterGala.dynastyMilestones.any { it.contains("League MVP") })

        val coyTeamId = gala.winners.first { it.awardKey == "COY" }.teamId
        assertNotNull(coyTeamId)
        assertTrue(afterGala.teams.first { it.id == coyTeamId }.headCoach.reputation > 60)

        // Idempotent: re-applying impacts does not double-boost morale or tvHype
        val secondPass = AwardsGalaEngine.applyGalaImpacts(afterGala, gala)
        assertEquals(65, secondPass.tvHype)
    }
}
