package com.example

import com.example.engine.DebugToolsEngine
import com.example.engine.EndgameEngine
import com.example.engine.LeagueGenerator
import com.example.engine.SimEngine
import com.example.model.LockoutState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.roundToInt
import kotlin.random.Random

class EndgameAndDevToolsTest {

    private fun baseLeague() = LeagueGenerator.createNewLeague(
        commissionerName = "Taylor Sterling",
        leagueName = "Apex Association",
        sport = "basketball",
        playerMakeup = "mixed",
        eraId = "modern_streaming",
        archetype = "diplomat",
        seed = 909L
    )

    @Test
    fun `evaluateSeasonFiringTriggers catches all 5 Board termination conditions`() {
        val base = baseLeague()
        assertNull(EndgameEngine.evaluateSeasonFiringTriggers(base))

        // 1. Owner Mutiny (averageOwnerApproval < 20)
        val mutinyState = base.copy(smallMarketApproval = 18, bigMarketApproval = 21) // avg = 19.5 < 20
        val mutinyReason = EndgameEngine.evaluateSeasonFiringTriggers(mutinyState)
        assertNotNull(mutinyReason)
        assertTrue(mutinyReason!!.contains("Owner Mutiny"))

        // 2. League Bankruptcy (leagueCash < -25)
        val bankruptState = base.copy(leagueCash = -25.1)
        val bankruptReason = EndgameEngine.evaluateSeasonFiringTriggers(bankruptState)
        assertNotNull(bankruptReason)
        assertTrue(bankruptReason!!.contains("League Bankruptcy"))

        // 3. Catastrophic Labor War (consecutiveCanceledSeasons >= 2)
        val laborState = base.copy(
            lockoutState = LockoutState(stage = 3, consecutiveCanceledSeasons = 2)
        )
        val laborReason = EndgameEngine.evaluateSeasonFiringTriggers(laborState)
        assertNotNull(laborReason)
        assertTrue(laborReason!!.contains("Catastrophic Labor War"))

        // 4. Conflict of Interest (league-owned team without Blind Trust hits conflictMeter >= 100)
        val conflictTeam = base.teams.first().copy(
            isLeagueOwned = true,
            blindTrustActive = false,
            conflictMeter = 100
        )
        val conflictState = base.copy(teams = listOf(conflictTeam) + base.teams.drop(1))
        val conflictReason = EndgameEngine.evaluateSeasonFiringTriggers(conflictState)
        assertNotNull(conflictReason)
        assertTrue(conflictReason!!.contains("Conflict of Interest"))

        // Blind Trust shields against Conflict of Interest trigger
        val blindTrustState = base.copy(
            teams = listOf(conflictTeam.copy(blindTrustActive = true)) + base.teams.drop(1)
        )
        assertNull(EndgameEngine.evaluateSeasonFiringTriggers(blindTrustState))

        // 5. Integrity Collapse (fanSentiment < 15 && sponsorTrust < 15)
        val integrityState = base.copy(fanSentiment = 14, sponsorTrust = 14)
        val integrityReason = EndgameEngine.evaluateSeasonFiringTriggers(integrityState)
        assertNotNull(integrityReason)
        assertTrue(integrityReason!!.contains("Integrity Collapse"))

        // Partial collapse (only fan < 15, sponsor >= 15) should not trigger Integrity Collapse
        assertNull(EndgameEngine.evaluateSeasonFiringTriggers(base.copy(fanSentiment = 10, sponsorTrust = 25)))
    }

    @Test
    fun `evaluateMidSeasonFiringTriggers catches immediate conflict and integrity breaches`() {
        val base = baseLeague()
        val conflictTeam = base.teams.first().copy(
            isLeagueOwned = true,
            blindTrustActive = false,
            conflictMeter = 100
        )
        val conflictState = base.copy(teams = listOf(conflictTeam) + base.teams.drop(1))
        assertTrue(EndgameEngine.evaluateMidSeasonFiringTriggers(conflictState)!!.contains("Conflict of Interest"))

        val integrityState = base.copy(fanSentiment = 12, sponsorTrust = 11)
        assertTrue(EndgameEngine.evaluateMidSeasonFiringTriggers(integrityState)!!.contains("Integrity Collapse"))
    }

    @Test
    fun `offseason entry and advanceWeek apply Board firing triggers when threshold is breached`() {
        val base = baseLeague().copy(leagueCash = -32.0)
        val rolled = com.example.engine.OffseasonEngine.startOffseasonWizard(base, Random(11L))
        assertNotNull(rolled.firedReason)
        assertTrue(rolled.firedReason!!.contains("League Bankruptcy"))

        val integrityBreach = baseLeague().copy(week = 2, fanSentiment = 10, sponsorTrust = 10)
        val advanced = SimEngine.advanceWeek(integrityBreach, Random(12L))
        assertNotNull(advanced.firedReason)
        assertTrue(advanced.firedReason!!.contains("Integrity Collapse"))
    }

    @Test
    fun `calculateLegacyScore stays within 0 to 1000 and slashes by 40 percent when fired`() {
        val veteranState = baseLeague().copy(
            seasonsCompleted = 30,
            leagueCash = 240.0,
            peakCash = 280.0,
            smallMarketApproval = 84,
            bigMarketApproval = 86,
            unionHappiness = 82,
            fanSentiment = 88,
            sponsorTrust = 85,
            tvHype = 83,
            championshipsAwarded = 30,
            cbaYearsLeft = 3
        )
        val retiredScore = EndgameEngine.calculateLegacyScore(veteranState, isFired = false)
        assertTrue(retiredScore.rawScore in 0..1000)
        assertEquals(retiredScore.rawScore, retiredScore.finalScore)
        assertEquals(false, retiredScore.slashedByFiring)

        val firedScore = EndgameEngine.calculateLegacyScore(veteranState, isFired = true)
        assertEquals(true, firedScore.slashedByFiring)
        assertEquals(retiredScore.rawScore, firedScore.rawScore)
        assertEquals((retiredScore.rawScore * 0.60).roundToInt(), firedScore.finalScore)

        assertEquals("Media Mogul", EndgameEngine.successorLabel("mogul"))
        assertEquals("Labor Diplomat", EndgameEngine.successorLabel("diplomat"))
        assertEquals("Traditionalist Purist", EndgameEngine.successorLabel("traditionalist"))
    }

    @Test
    fun `debug tools spawn prospect mutate meters fast forward to season 30 and prepare merger`() {
        val base = baseLeague()
        val startCount = base.players.size

        val withWonderkid = DebugToolsEngine.spawnGenerationalProspect(base, Random(10L))
        assertEquals(startCount + 1, withWonderkid.players.size)
        val added = withWonderkid.players.last()
        assertEquals(95, added.rating)
        assertTrue(added.isGenerational)

        val rich = DebugToolsEngine.mutateCash(base, 50.0)
        assertEquals(base.leagueCash + 50.0, rich.leagueCash, 0.01)

        val boosted = DebugToolsEngine.boostAllApprovals(base, 20)
        assertEquals((base.smallMarketApproval + 20).coerceIn(0, 100), boosted.smallMarketApproval)
        assertEquals((base.unionHappiness + 20).coerceIn(0, 100), boosted.unionHappiness)

        val s30 = DebugToolsEngine.fastForwardToSeason30(base)
        assertEquals(30, s30.seasonsCompleted)
        assertTrue(s30.championshipsAwarded >= 30)

        val mergerReady = DebugToolsEngine.prepareMergerModalState(base.copy(rivalLeague = base.rivalLeague.copy(isActive = false)))
        assertTrue(mergerReady.rivalLeague.isActive)

        assertTrue(DebugToolsEngine.triggerOwnerMutinyTest(base).firedReason!!.contains("Owner Mutiny"))
        assertTrue(DebugToolsEngine.triggerIntegrityCollapseTest(base).firedReason!!.contains("Integrity Collapse"))
        assertTrue(DebugToolsEngine.triggerConflictOfInterestTest(base).firedReason!!.contains("Conflict of Interest"))
    }
}
