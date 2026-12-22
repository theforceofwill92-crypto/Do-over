package com.example

import com.example.data.CrisisBatchACatalog
import com.example.engine.CrisisDirector
import com.example.engine.LeagueGenerator
import com.example.engine.SimEngine
import com.example.model.CrisisHistoryEntry
import com.example.model.LeagueState
import com.example.model.NamingRightsDeal
import com.example.model.SponsorDeal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class CrisisDirectorPacingTest {

    private fun healthyLeague(): LeagueState {
        val base = LeagueGenerator.createNewLeague(
            commissionerName = "Alex Vance",
            leagueName = "Calm Pro League",
            sport = "basketball",
            playerMakeup = "mixed",
            eraId = "modern_streaming",
            archetype = "diplomat",
            seed = 123L,
            customTeamCount = 8
        )
        return base.copy(
            week = 6,
            unionHappiness = 75,
            fanSentiment = 75,
            leagueSponsors = base.leagueSponsors.copy(apparel = null, beverage = null, tech = null, betting = null),
            teams = base.teams.map { it.copy(namingRights = null) },
            shortRestFlexGames = 0,
            crisisCooldownWeeks = 0,
            crisesThisSeason = 0,
            recentCrisisHistory = emptyList(),
            activeCrisis = null,
            pendingCrisisActs = emptyList()
        )
    }

    @Test
    fun `dynamic risk odds start at calm 4 percent and cap strictly at 15 percent`() {
        val calm = healthyLeague()
        assertEquals(0.04, CrisisDirector.calculateWeeklyCrisisChance(calm), 0.0001)

        val betting = calm.copy(
            leagueSponsors = calm.leagueSponsors.copy(
                betting = SponsorDeal("sp_bet", "betting", "OddsMax", 18.0, 50, scandalMultiplier = 3, tier = "high")
            ),
            propBetsBanned = false
        )
        val bettingChance = CrisisDirector.calculateWeeklyCrisisChance(betting)
        assertTrue(bettingChance > 0.04 && bettingChance <= 0.15)

        val extremeRisk = betting.copy(
            unionHappiness = 20,
            fanSentiment = 25,
            shortRestFlexGames = 5,
            teams = betting.teams.mapIndexed { idx, t ->
                if (idx == 0) t.copy(namingRights = NamingRightsDeal("nr1", 3, "ShadyCoin Arena", 11.0, 3, 0.2)) else t
            }
        )
        assertEquals(0.15, CrisisDirector.calculateWeeklyCrisisChance(extremeRisk), 0.0001)
    }

    @Test
    fun `hard guards block weeks 1-3, cooldowns, season cap, and active crises`() {
        val base = healthyLeague()

        assertFalse(CrisisDirector.canTriggerNewCrisis(base.copy(week = 1)))
        assertFalse(CrisisDirector.canTriggerNewCrisis(base.copy(week = 2)))
        assertFalse(CrisisDirector.canTriggerNewCrisis(base.copy(week = 3)))
        assertTrue(CrisisDirector.canTriggerNewCrisis(base.copy(week = 4)))

        assertFalse(CrisisDirector.canTriggerNewCrisis(base.copy(crisisCooldownWeeks = 1)))
        assertFalse(CrisisDirector.canTriggerNewCrisis(base.copy(crisesThisSeason = 2)))
        assertTrue(CrisisDirector.canTriggerNewCrisis(base.copy(crisesThisSeason = 1)))

        val (_, act1) = CrisisBatchACatalog.triggerBatchACrisis("rsn_bankruptcy", 1, base, "", Random(1L))
        assertFalse(CrisisDirector.canTriggerNewCrisis(base.copy(activeCrisis = act1)))
        assertNull(CrisisDirector.evaluateWeeklyCrisis(base.copy(week = 2), Random(0L)))
        assertNull(CrisisDirector.evaluateWeeklyCrisis(base.copy(crisisCooldownWeeks = 3), Random(0L)))
        assertNull(CrisisDirector.evaluateWeeklyCrisis(base.copy(crisesThisSeason = 2), Random(0L)))
    }

    @Test
    fun `repeat exclusion blocks crisis types for 4 seasons then unlocks`() {
        val base = healthyLeague().copy(
            year = 2026,
            recentCrisisHistory = listOf(CrisisHistoryEntry(type = "rsn_bankruptcy", year = 2026))
        )
        assertFalse(CrisisDirector.isTypeEligible("rsn_bankruptcy", base))
        assertFalse(CrisisDirector.isTypeEligible("rsn_bankruptcy", base.copy(year = 2029)))
        assertTrue(CrisisDirector.isTypeEligible("rsn_bankruptcy", base.copy(year = 2030)))
    }

    @Test
    fun `3-act crisis sets 7 week cooldown and increments count only after final act resolves`() {
        val base = healthyLeague()
        val (prep1, act1) = CrisisBatchACatalog.triggerBatchACrisis("scorched_earth_podcast", 1, base, "", Random(5L))
        val afterAct1 = SimEngine.applyCrisisResolution(prep1.copy(activeCrisis = act1), act1.options.first(), Random(5L))
        assertEquals(0, afterAct1.crisesThisSeason)
        assertEquals(0, afterAct1.crisisCooldownWeeks)
        assertTrue(afterAct1.recentCrisisHistory.isEmpty())

        val pending2 = afterAct1.pendingCrisisActs.first()
        val (prep2, act2) = CrisisBatchACatalog.triggerBatchACrisis(
            pending2.eventKey,
            pending2.nextAct,
            afterAct1.copy(pendingCrisisActs = emptyList()),
            pending2.contextData,
            Random(6L)
        )
        val afterAct2 = SimEngine.applyCrisisResolution(prep2.copy(activeCrisis = act2), act2.options.first(), Random(6L))
        assertEquals(0, afterAct2.crisesThisSeason)
        assertEquals(0, afterAct2.crisisCooldownWeeks)

        val pending3 = afterAct2.pendingCrisisActs.first()
        val (prep3, act3) = CrisisBatchACatalog.triggerBatchACrisis(
            pending3.eventKey,
            pending3.nextAct,
            afterAct2.copy(pendingCrisisActs = emptyList()),
            pending3.contextData,
            Random(7L)
        )
        val afterAct3 = SimEngine.applyCrisisResolution(prep3.copy(activeCrisis = act3), act3.options.first(), Random(7L))
        assertNull(afterAct3.activeCrisis)
        assertEquals(1, afterAct3.crisesThisSeason)
        assertEquals(7, afterAct3.crisisCooldownWeeks)
        assertEquals(1, afterAct3.recentCrisisHistory.size)
        assertEquals("scorched_earth_podcast", afterAct3.recentCrisisHistory.first().type)
        assertEquals(base.year, afterAct3.recentCrisisHistory.first().year)

        // Decrements by 1 each simulated week
        val ticked = CrisisDirector.tickWeeklyCooldown(afterAct3)
        assertEquals(6, ticked.crisisCooldownWeeks)

        // Resets seasonal counter at new season start and prunes old history
        val newSeason = CrisisDirector.resetForNewSeason(afterAct3.copy(shortRestFlexGames = 2), nextYear = base.year + 5)
        assertEquals(0, newSeason.crisesThisSeason)
        assertEquals(0, newSeason.shortRestFlexGames)
        assertTrue(newSeason.recentCrisisHistory.isEmpty())
    }
}
