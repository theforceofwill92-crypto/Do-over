package com.example

import com.example.data.CrisisBatchACatalog
import com.example.engine.CbaBargainingEngine
import com.example.engine.LeagueGenerator
import com.example.engine.SimEngine
import com.example.model.CbaSummitState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class CbaAndCrisisBatchATest {

    @Test
    fun `verify CBA Bargaining Summit 4 clauses ratification and 3-stage lockout`() {
        val base = LeagueGenerator.createNewLeague(
            commissionerName = "Alex Vance",
            leagueName = "Labor League",
            sport = "basketball",
            playerMakeup = "men",
            eraId = "modern_streaming",
            archetype = "diplomat",
            seed = 101L
        ).copy(
            cbaYearsLeft = 0,
            cbaSummit = CbaSummitState(active = true, revenueSplitClause = 0, capStructureClause = 0, scheduleByeClause = 0, disciplineClause = 0)
        )

        // All owner-slanted clauses should keep Union < 50% and block ratification
        val skewedApproval = CbaBargainingEngine.computeApproval(base, base.cbaSummit)
        assertTrue(skewedApproval.ownerApproval >= 50)
        assertTrue(skewedApproval.unionApproval < 50)
        assertEquals(false, skewedApproval.canRatify)

        // Balanced clauses + 2nd Bye Week reach >= 50% for both Owners and Union and ratify cleanly
        val balanced = base.copy(
            cbaSummit = CbaSummitState(active = true, revenueSplitClause = 1, capStructureClause = 1, scheduleByeClause = 1, disciplineClause = 1)
        )
        val okApproval = CbaBargainingEngine.computeApproval(balanced, balanced.cbaSummit)
        assertTrue(okApproval.ownerApproval >= 50)
        assertTrue(okApproval.unionApproval >= 50)
        assertTrue(okApproval.canRatify)

        val ratified = CbaBargainingEngine.ratifyCba(balanced)
        assertEquals(5, ratified.cbaYearsLeft)
        assertEquals(false, ratified.cbaSummit.active)
        assertEquals(false, ratified.lockoutState.active)
        assertEquals(2, ratified.alignment.byeWeeksPerTeam)

        // Lockout escalation: Stage 1 (Preseason) -> Stage 2 (Half-Season + Rival Poaching Blitz) -> Stage 3 (Full Season x2 = Fired)
        val stg1 = CbaBargainingEngine.escalateLockout(base, Random(1L))
        assertEquals(1, stg1.lockoutState.stage)
        assertTrue(stg1.lockoutState.active)

        val stg2 = CbaBargainingEngine.escalateLockout(stg1, Random(1L))
        assertEquals(2, stg2.lockoutState.stage)
        assertTrue(stg2.rivalLeague.isActive)
        assertTrue(stg2.rivalLeague.poachedPlayers.size >= 2)

        val stg3First = CbaBargainingEngine.escalateLockout(stg2, Random(1L))
        assertEquals(3, stg3First.lockoutState.stage)
        assertEquals(1, stg3First.lockoutState.consecutiveCanceledSeasons)
        assertNull(stg3First.firedReason)

        // Simulate 2nd consecutive canceled season reaching Stage 3 again -> Game Over
        val stg3Second = CbaBargainingEngine.escalateLockout(
            stg3First.copy(lockoutState = stg3First.lockoutState.copy(stage = 2)),
            Random(1L)
        )
        assertEquals(2, stg3Second.lockoutState.consecutiveCanceledSeasons)
        assertNotNull(stg3Second.firedReason)
    }

    @Test
    fun `verify all 10 Batch A crises build Acts 1 to 3 and execute branching mechanics`() {
        assertEquals(10, CrisisBatchACatalog.allBatchAKeys.size)

        var state = LeagueGenerator.createNewLeague(
            commissionerName = "Alex Vance",
            leagueName = "Crisis Test League",
            sport = "basketball",
            playerMakeup = "mixed",
            eraId = "modern_streaming",
            archetype = "mogul",
            seed = 222L
        )
        // Advance 2 weeks so played box scores exist for gambling_scandal anomaly injection
        repeat(2) {
            if (state.activeCrisis != null) state = SimEngine.applyCrisisResolution(state, state.activeCrisis!!.options.first())
            state = SimEngine.advanceWeek(state, Random(222L + it))
        }
        state = state.copy(activeCrisis = null)

        // Verify all 10 keys generate Act 1, Act 2, Act 3 with >= 2 options per act
        CrisisBatchACatalog.allBatchAKeys.forEach { meta ->
            val (prepared, act1) = CrisisBatchACatalog.triggerBatchACrisis(meta.key, 1, state, "", Random(9L))
            assertEquals(meta.key, act1.eventKey)
            assertEquals(1, act1.stage)
            assertEquals(3, act1.totalActs)
            assertTrue(act1.options.size in 2..3)

            val act2 = CrisisBatchACatalog.buildAct(meta.key, 2, prepared, act1.contextData, Random(9L))
            assertEquals(2, act2.stage)
            assertTrue(act2.options.size in 2..3)

            val act3 = CrisisBatchACatalog.buildAct(meta.key, 3, prepared, act1.contextData, Random(9L))
            assertEquals(3, act3.stage)
            assertTrue(act3.options.size in 2..3)
        }

        // 1. Gambling Scandal injects inspectable boxScore anomaly & Act 3 prop-bet ban sets propBetsBanned
        val (gamblePrep, gambleAct1) = CrisisBatchACatalog.triggerBatchACrisis("gambling_scandal", 1, state, "", Random(15L))
        val flagged = gamblePrep.schedule.find { it.id == gambleAct1.affectedGameId }
        assertNotNull(flagged)
        assertTrue(flagged!!.isFlaggedScandal)
        assertNotNull(flagged.boxScore?.scandalAnomalyNote)

        val g2 = SimEngine.applyCrisisResolution(gamblePrep.copy(activeCrisis = gambleAct1), gambleAct1.options[0])
        assertEquals(2, g2.activeCrisis?.stage)
        val g3 = SimEngine.applyCrisisResolution(g2, g2.activeCrisis!!.options[1])
        assertEquals(3, g3.activeCrisis?.stage)
        val gDone = SimEngine.applyCrisisResolution(g3, g3.activeCrisis!!.options[0]) // Ban player prop bets
        assertNull(gDone.activeCrisis)
        assertTrue(gDone.propBetsBanned)

        // 2. Retaliation Powder Keg: Act 1 8-game ban prevents Act 2 and jumps straight to Act 3!
        val (retPrep, retAct1) = CrisisBatchACatalog.triggerBatchACrisis("retaliation_powder_keg", 1, state, "", Random(21L))
        val retAfterBan = SimEngine.applyCrisisResolution(retPrep.copy(activeCrisis = retAct1), retAct1.options[0])
        assertEquals(3, retAfterBan.activeCrisis?.stage)

        // 3. Scorched-Earth Podcast: Act 2 expedite waivers poaches player to Rival + Act 3 sets cinderellaBuffWeeks = 8
        val (podPrep, podAct1) = CrisisBatchACatalog.triggerBatchACrisis("scorched_earth_podcast", 1, state, "", Random(33L))
        val pod2 = SimEngine.applyCrisisResolution(podPrep.copy(activeCrisis = podAct1), podAct1.options[0])
        val pod3 = SimEngine.applyCrisisResolution(pod2, pod2.activeCrisis!!.options[0])
        assertTrue(pod3.rivalLeague.isActive)
        val podDone = SimEngine.applyCrisisResolution(pod3, pod3.activeCrisis!!.options[0])
        assertTrue(podDone.teams.any { it.cinderellaBuffWeeks == 8 })

        // 4. League Receivership: Act 1 -$30M seizure (isLeagueOwned=true) -> Act 2 -> Act 3 sale clears isLeagueOwned
        val (recvPrep, recvAct1) = CrisisBatchACatalog.triggerBatchACrisis("league_receivership", 1, state, "", Random(44L))
        val recv2 = SimEngine.applyCrisisResolution(recvPrep.copy(activeCrisis = recvAct1), recvAct1.options[0])
        assertTrue(recv2.teams.any { it.id == recvAct1.affectedTeamId && it.isLeagueOwned })
        assertEquals(state.leagueCash - 30.0, recv2.leagueCash, 0.01)
        val recv3 = SimEngine.applyCrisisResolution(recv2, recv2.activeCrisis!!.options[0])
        assertEquals(3, recv3.activeCrisis?.options?.size)
        val recvDone = SimEngine.applyCrisisResolution(recv3, recv3.activeCrisis!!.options[0])
        assertTrue(recvDone.teams.none { it.id == recvAct1.affectedTeamId && it.isLeagueOwned })
    }
}
