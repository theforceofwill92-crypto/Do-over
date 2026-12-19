package com.example

import com.example.data.DynastyRecords
import com.example.data.WorldMarkets
import com.example.engine.EndgameEngine
import com.example.engine.LeagueGenerator
import com.example.engine.MergerAndExpansionEngine
import com.example.model.HallOfFameEntry
import com.example.model.LeagueState
import com.example.model.LockoutState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.roundToInt
import kotlin.random.Random

class DynastyArchiveAndExpansionTest {

    private fun sampleLeague(teamCount: Int = 10): LeagueState = LeagueGenerator.createNewLeague(
        commissionerName = "Taylor Reed",
        leagueName = "Global Pro League",
        sport = "basketball",
        playerMakeup = "mixed",
        eraId = "modern_streaming",
        archetype = "mogul",
        seed = 42L,
        customTeamCount = teamCount
    )

    @Test
    fun `5 pillar legacy calculator ranks titles and lockout penalty work accurately`() {
        assertEquals("Architect of the Modern Game", DynastyRecords.rankTitleFor(850))
        assertEquals("Hall of Fame Steward", DynastyRecords.rankTitleFor(700))
        assertEquals("Divisive Power Broker", DynastyRecords.rankTitleFor(450))
        assertEquals("Cautionary Tale", DynastyRecords.rankTitleFor(300))

        val base = sampleLeague(10).copy(
            seasonsCompleted = 30,
            leagueCash = 260.0,
            peakCash = 300.0,
            salaryCap = 240.0,
            peakSalaryCap = 250.0,
            championshipsAwarded = 28,
            hallOfFame = (1..10).map {
                HallOfFameEntry("hof_$it", "Legend $it", "PG", 2030 + it, "NYK", 95, "Champion")
            },
            smallMarketApproval = 88,
            bigMarketApproval = 90,
            unionHappiness = 85,
            fanSentiment = 90,
            sponsorTrust = 88
        )
        val retired = DynastyRecords.calculateLegacyScore(base, "Retired")
        assertTrue(retired.financePts in 0..250)
        assertTrue(retired.championshipPts in 0..250)
        assertTrue(retired.expansionPts in 0..200)
        assertTrue(retired.harmonyPts in 0..200)
        assertEquals(100, retired.longevityPts)
        assertEquals(retired.rawScore, retired.finalScore)

        val lockedOut = base.copy(lockoutState = LockoutState(active = true, stage = 3, consecutiveCanceledSeasons = 2))
        val lockoutScore = DynastyRecords.calculateLegacyScore(lockedOut, "Retired")
        assertTrue(lockoutScore.lockoutPenalty > 0)
        assertTrue(lockoutScore.harmonyPts < retired.harmonyPts)

        val fired = DynastyRecords.calculateLegacyScore(base, "Fired")
        assertEquals((base.let { retired.rawScore } * 0.60).roundToInt(), fired.finalScore)
        assertTrue(fired.slashedByFiring)
    }

    @Test
    fun `logDynastyMilestone prepends stamped milestone entries`() {
        val state = sampleLeague(8)
        val logged = DynastyRecords.logDynastyMilestone(state, "Approved London & Tokyo expansion!")
        assertEquals(1, logged.dynastyMilestones.size)
        assertTrue(logged.dynastyMilestones.first().contains("Approved London & Tokyo expansion!"))
    }

    @Test
    fun `world markets holds 132 real cities with tier bid fees`() {
        assertEquals(132, WorldMarkets.all132.size)
        assertEquals(60.0, WorldMarkets.bidFeeMillions(3), 0.01)
        assertEquals(40.0, WorldMarkets.bidFeeMillions(2), 0.01)
        assertEquals(25.0, WorldMarkets.bidFeeMillions(1), 0.01)
        val pool = WorldMarkets.refreshOpenMarkets(sampleLeague(10), Random(7L))
        assertEquals(10, pool.size)
    }

    @Test
    fun `simultaneous expansion uses tier bid fees indemnity override and logs milestone`() {
        val base = sampleLeague(10).copy(leagueCash = 100.0, bigMarketApproval = 70)
        // Pick two Tier 3 cities (London = $60M, Tokyo = $60M) -> $120M gross bid fees
        val expanded = MergerAndExpansionEngine.executeMultiTeamExpansionDraft(
            state = base,
            selectedCities = listOf("London", "Tokyo"),
            protectionLimit = 7,
            maxLossesPerTeam = 2,
            expansionLotteryBan = true,
            rng = Random(99L)
        )
        assertEquals(base.teams.size + 2, expanded.teams.size)
        assertEquals(220.0, expanded.leagueCash, 0.01)
        assertTrue(expanded.dynastyMilestones.any { it.contains("Expanded by 2 franchises") })

        // Verify exclusivity override penalty (-20 Big Market Approval per overlapping Tier-3 city)
        val existingBigCity = base.teams.first { it.marketTier == "big" }.city
        val overridden = MergerAndExpansionEngine.executeMultiTeamExpansionDraft(
            state = base,
            selectedCities = listOf(existingBigCity, "Sydney"),
            protectionLimit = 7,
            maxLossesPerTeam = 2,
            expansionLotteryBan = true,
            overrideExclusivity = true,
            rng = Random(101L)
        )
        assertEquals(base.bigMarketApproval - 20, overridden.bigMarketApproval)
    }
}
