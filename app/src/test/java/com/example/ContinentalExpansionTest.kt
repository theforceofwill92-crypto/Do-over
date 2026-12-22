package com.example

import com.example.data.WorldMarkets
import com.example.engine.ContinentalExpansionEngine
import com.example.engine.LeagueGenerator
import com.example.engine.PostseasonEngine
import com.example.model.TeamBranding
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ContinentalExpansionTest {

    @Test
    fun `new standard league starts USA only while global_superleague unlocks all regions`() {
        val domestic = LeagueGenerator.createNewLeague(
            commissionerName = "Alex Vance",
            leagueName = "Domestic Pro",
            sport = "basketball",
            playerMakeup = "men",
            eraId = "modern_streaming",
            archetype = "mogul",
            seed = 11L,
            customTeamCount = 8
        )
        assertEquals(listOf("USA"), domestic.alignment.unlockedRegions)
        assertFalse(domestic.alignment.worldChampionshipActive)
        val usaMarkets = WorldMarkets.unlockedMarkets(domestic.alignment.unlockedRegions)
        assertTrue(usaMarkets.isNotEmpty())
        assertTrue(usaMarkets.all { it.country.equals("USA", ignoreCase = true) })

        val global = LeagueGenerator.createNewLeague(
            commissionerName = "Elena Torres",
            leagueName = "Global League",
            sport = "basketball",
            playerMakeup = "mixed",
            eraId = "global_superleague",
            archetype = "mogul",
            seed = 12L,
            customTeamCount = 12
        )
        assertTrue(global.alignment.unlockedRegions.containsAll(WorldMarkets.ALL_REGIONS))
        assertTrue(global.alignment.worldChampionshipActive)
        assertEquals(WorldMarkets.all132.size, WorldMarkets.unlockedMarkets(global.alignment.unlockedRegions).size)
    }

    @Test
    fun `phased territory unlocks enforce 10-team gate, costs, and big market approval bonus`() {
        val small = LeagueGenerator.createNewLeague(
            commissionerName = "Alex Vance",
            leagueName = "Test League",
            sport = "football",
            playerMakeup = "men",
            eraId = "modern_streaming",
            archetype = "mogul",
            seed = 21L,
            customTeamCount = 8
        ).copy(leagueCash = 100.0, bigMarketApproval = 60)

        assertFalse(WorldMarkets.canUnlockRegion("NorthAmerica", small))
        assertEquals(small, ContinentalExpansionEngine.unlockTerritory(small, "NorthAmerica"))

        val tenTeams = LeagueGenerator.createNewLeague(
            commissionerName = "Alex Vance",
            leagueName = "Ten Team League",
            sport = "football",
            playerMakeup = "men",
            eraId = "modern_streaming",
            archetype = "mogul",
            seed = 22L,
            customTeamCount = 10
        ).copy(leagueCash = 100.0, bigMarketApproval = 60)

        assertTrue(WorldMarkets.canUnlockRegion("NorthAmerica", tenTeams))
        val withNa = ContinentalExpansionEngine.unlockTerritory(tenTeams, "NorthAmerica")
        assertTrue("NorthAmerica" in withNa.alignment.unlockedRegions)
        assertEquals(85.0, withNa.leagueCash, 0.01)
        assertEquals(68, withNa.bigMarketApproval)

        // Stage 3: Unlock Europe individually (-$25M) without unlocking SouthAmerica/AsiaOceania
        val withEu = ContinentalExpansionEngine.unlockTerritory(withNa, "Europe")
        assertTrue("Europe" in withEu.alignment.unlockedRegions)
        assertFalse("SouthAmerica" in withEu.alignment.unlockedRegions)
        assertFalse("AsiaOceania" in withEu.alignment.unlockedRegions)
        assertEquals(60.0, withEu.leagueCash, 0.01)
    }

    @Test
    fun `tier market directory sorts tiers properly and sets dual-market cap and multipliers`() {
        val tier3 = WorldMarkets.marketsByTier(listOf("USA"), 3)
        val tier2 = WorldMarkets.marketsByTier(listOf("USA"), 2)
        val tier1 = WorldMarkets.marketsByTier(listOf("USA"), 1)
        assertTrue(tier3.all { it.marketTier == 3 && it.bidFeeMillions == 60.0 })
        assertTrue(tier2.all { it.marketTier == 2 && it.bidFeeMillions == 40.0 })
        assertTrue(tier1.all { it.marketTier == 1 && it.bidFeeMillions == 25.0 })

        assertEquals(2, WorldMarkets.maxTeamsForCity(tier3.first()))
        assertEquals(1, WorldMarkets.maxTeamsForCity(tier2.first()))
        assertEquals(1.65, WorldMarkets.projectedRevenueMultiplier(tier3.first()), 0.001)
        assertEquals(1.25, WorldMarkets.projectedRevenueMultiplier(tier2.first()), 0.001)
        assertEquals(0.95, WorldMarkets.projectedRevenueMultiplier(tier1.first()), 0.001)
    }

    @Test
    fun `overseas clubs stay in coastal NA divisions until manual conference creation activates world finals`() {
        val base = LeagueGenerator.createNewLeague(
            commissionerName = "Alex Vance",
            leagueName = "Expansion Test",
            sport = "basketball",
            playerMakeup = "men",
            eraId = "modern_streaming",
            archetype = "mogul",
            seed = 31L,
            customTeamCount = 8
        )
        val template = base.teams.first()
        val london = template.copy(
            id = "tm_lon",
            city = "London",
            name = "Monarchs",
            abbreviation = "LDN",
            country = "UK",
            continentBloc = "Europe",
            timeZoneBelt = "UTC+0",
            currencyZone = "GBP",
            branding = TeamBranding(0xFF1D4ED8, 0xFFF59E0B, "shield")
        )
        val paris = template.copy(
            id = "tm_par",
            city = "Paris",
            name = "Lumiere",
            abbreviation = "PAR",
            country = "France",
            continentBloc = "Europe",
            timeZoneBelt = "UTC+1",
            currencyZone = "EUR",
            branding = TeamBranding(0xFF0F172A, 0xFFE11D48, "circle")
        )

        val coastal = ContinentalExpansionEngine.attachOverseasToCoastalDivisions(
            base.copy(teams = base.teams + listOf(london, paris))
        )
        // Still only original domestic conferences until manually created
        assertEquals(base.alignment.conferences, coastal.alignment.conferences)
        assertTrue("Europe" in ContinentalExpansionEngine.eligibleOverseasBlocs(
            coastal.alignment.conferences,
            coastal.alignment.divisions,
            coastal.teams
        ))

        val separated = ContinentalExpansionEngine.createOverseasConference(coastal, "Europe")
        assertTrue("Europe" in separated.alignment.conferences)
        assertTrue(separated.alignment.worldChampionshipActive)
        assertTrue(PostseasonEngine.isWorldBracketActive(separated))
        assertTrue(separated.teams.filter { it.continentBloc == "Europe" }.all { it.conferenceId == "Europe" })
        assertEquals(2, separated.alignment.divisions.count { it.conferenceId == "Europe" })
        assertTrue(separated.dynastyMilestones.any { it.contains("Europe Conference") })
    }
}
