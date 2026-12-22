package com.example

import com.example.data.CrisisBatchACatalog
import com.example.engine.CrisisDirector
import com.example.engine.JerseyRetirementEngine
import com.example.engine.LeagueGenerator
import com.example.model.HallOfFameEntry
import com.example.model.LeagueState
import com.example.model.NamingRightsDeal
import com.example.model.RetiredPlayerRecord
import com.example.model.SponsorDeal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class JerseyRetirementAndSimPaceTest {

    private fun baseLeague(simPace: String = "balanced"): LeagueState {
        val base = LeagueGenerator.createNewLeague(
            commissionerName = "Jordan Cross",
            leagueName = "Apex Hoops League",
            sport = "basketball",
            playerMakeup = "mixed",
            eraId = "modern_streaming",
            archetype = "diplomat",
            seed = 77L,
            customTeamCount = 8,
            simPace = simPace
        )
        return base.copy(
            week = 6,
            unionHappiness = 75,
            fanSentiment = 60,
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
    fun `new league assigns valid unique jersey numbers 0 to 99 per team`() {
        val league = baseLeague()
        league.teams.forEach { team ->
            val numbers = league.players.filter { it.teamId == team.id }.map { it.jerseyNumber }
            assertTrue(numbers.isNotEmpty())
            assertTrue(numbers.all { it in 0..99 })
            assertEquals(numbers.size, numbers.toSet().size)
        }
        assertTrue(league.freeAgents.all { it.jerseyNumber in 0..99 })
    }

    @Test
    fun `ceremony offers flag first-ballot HoF and multi-title legends while excluding banned players`() {
        val league = baseLeague()
        val team = league.teams.first()
        val firstBallot = RetiredPlayerRecord(
            playerId = "ret_fb",
            name = "Marcus Sterling",
            position = "PG",
            primaryTeamId = team.id,
            primaryTeamAbbr = team.abbreviation,
            retiredYear = league.year - 3,
            draftYear = league.year - 18,
            peakRating = 97,
            championships = 1,
            mvps = 1,
            yearsOnBallot = 1,
            jerseyNumber = 24
        )
        val multiTitle = RetiredPlayerRecord(
            playerId = "ret_mt",
            name = "Dante Brooks",
            position = "SF",
            primaryTeamId = team.id,
            primaryTeamAbbr = team.abbreviation,
            retiredYear = league.year - 2,
            draftYear = league.year - 17,
            peakRating = 94,
            championships = 2,
            mvps = 0,
            yearsOnBallot = 0,
            jerseyNumber = 12
        )
        val bannedLegend = RetiredPlayerRecord(
            playerId = "ret_ban",
            name = "Victor Hayes",
            position = "C",
            primaryTeamId = team.id,
            primaryTeamAbbr = team.abbreviation,
            retiredYear = league.year - 3,
            draftYear = league.year - 16,
            peakRating = 95,
            championships = 3,
            mvps = 2,
            bannedForLife = true,
            jerseyNumber = 33
        )
        val nonEligible = RetiredPlayerRecord(
            playerId = "ret_avg",
            name = "Role Player",
            position = "SG",
            primaryTeamId = team.id,
            primaryTeamAbbr = team.abbreviation,
            retiredYear = league.year - 3,
            draftYear = league.year - 12,
            peakRating = 80,
            championships = 0,
            mvps = 0,
            yearsOnBallot = 2,
            jerseyNumber = 7
        )
        val hofEntry = HallOfFameEntry(
            playerId = firstBallot.playerId,
            name = firstBallot.name,
            position = firstBallot.position,
            inductedYear = league.year,
            primaryTeamAbbr = team.abbreviation,
            careerPeakRating = 97,
            careerHighlight = "Iconic Floor General",
            votePercent = 91.5
        )
        val prepared = league.copy(
            retiredPlayers = listOf(firstBallot, multiTitle, bannedLegend, nonEligible),
            hallOfFame = listOf(hofEntry)
        )

        val offers = JerseyRetirementEngine.buildCeremonyOffers(prepared)
        val ids = offers.map { it.playerId }.toSet()
        assertTrue("ret_fb" in ids)
        assertTrue("ret_mt" in ids)
        assertFalse("ret_ban" in ids)
        assertFalse("ret_avg" in ids)
        assertTrue(offers.first { it.playerId == "ret_fb" }.reason.contains("First-Ballot"))
        assertTrue(offers.first { it.playerId == "ret_mt" }.reason.contains("Champion"))
    }

    @Test
    fun `conductCeremony retires number, reassigns teammate, boosts fans and merch, and logs headline`() {
        val base = baseLeague()
        val team = base.teams.first()
        val currentWearer = base.players.first { it.teamId == team.id }
        val retiredNum = currentWearer.jerseyNumber
        val legend = RetiredPlayerRecord(
            playerId = "ret_legend",
            name = "Eli Vance",
            position = "PF",
            primaryTeamId = team.id,
            primaryTeamAbbr = team.abbreviation,
            retiredYear = base.year - 3,
            draftYear = base.year - 19,
            peakRating = 98,
            championships = 3,
            mvps = 2,
            jerseyNumber = retiredNum
        )
        val prepared = base.copy(retiredPlayers = listOf(legend))
        val after = JerseyRetirementEngine.conductCeremony(prepared, legend.playerId)

        val updatedTeam = after.teams.first { it.id == team.id }
        assertTrue(updatedTeam.retiredNumbers.any { it.number == retiredNum && it.playerId == legend.playerId })
        assertEquals(base.year + 1, updatedTeam.merchBoostSeasonYear)
        assertTrue(after.merchBoostActive)
        assertEquals(68, after.fanSentiment)

        val reassignedWearer = after.players.first { it.id == currentWearer.id }
        assertNotEquals(retiredNum, reassignedWearer.jerseyNumber)
        assertTrue(reassignedWearer.jerseyNumber in 0..99)

        assertNotNull(after.newsTicker.firstOrNull { it.headline.contains("JERSEY RETIRED") && it.headline.contains("#$retiredNum") })
        assertTrue(after.dynastyMilestones.any { it.contains("#$retiredNum") && it.contains(legend.name) })

        val offer = after.offseasonWizard.jerseyCeremonies.firstOrNull { it.playerId == legend.playerId }
        assertNotNull(offer)
        assertTrue(offer!!.completed)

        // Ensure retired number can never be assigned again
        val assigned = JerseyRetirementEngine.assignAvailableNumber(
            existingNumbers = (0..99).filter { it != retiredNum }.toSet(),
            retiredNumbers = setOf(retiredNum),
            rng = Random(42L)
        )
        assertNotEquals(retiredNum, assigned)
    }

    @Test
    fun `simPace profiles match calm, balanced, and chaos thresholds exactly`() {
        val calm = CrisisDirector.paceProfileFor("calm")
        assertEquals(1, calm.maxCrisesPerSeason)
        assertEquals(10, calm.cooldownWeeks)
        assertEquals(0.025, calm.baseWeeklyChance, 0.0001)
        assertEquals(0.10, calm.maxWeeklyChance, 0.0001)
        assertEquals(1.0, calm.rivalPoachMultiplier, 0.0001)

        val balanced = CrisisDirector.paceProfileFor("balanced")
        assertEquals(2, balanced.maxCrisesPerSeason)
        assertEquals(7, balanced.cooldownWeeks)
        assertEquals(0.04, balanced.baseWeeklyChance, 0.0001)
        assertEquals(0.15, balanced.maxWeeklyChance, 0.0001)
        assertEquals(1.0, balanced.rivalPoachMultiplier, 0.0001)

        val chaos = CrisisDirector.paceProfileFor("chaos")
        assertEquals(4, chaos.maxCrisesPerSeason)
        assertEquals(2, chaos.cooldownWeeks)
        assertEquals(0.12, chaos.baseWeeklyChance, 0.0001)
        assertEquals(0.25, chaos.maxWeeklyChance, 0.0001)
        assertEquals(2.0, chaos.rivalPoachMultiplier, 0.0001)

        // Unknown value safely falls back to balanced
        assertEquals("balanced", CrisisDirector.paceProfileFor("unknown_mode").id)
    }

    @Test
    fun `crisis director enforces caps, cooldowns, and odds per simPace`() {
        val risky = { pace: String ->
            val b = baseLeague(simPace = pace)
            b.copy(
                unionHappiness = 20,
                fanSentiment = 20,
                shortRestFlexGames = 4,
                leagueSponsors = b.leagueSponsors.copy(
                    betting = SponsorDeal("sp_b", "betting", "OddsMax", 20.0, 50, scandalMultiplier = 3, tier = "high")
                ),
                teams = b.teams.mapIndexed { i, t ->
                    if (i == 0) t.copy(namingRights = NamingRightsDeal("nr1", 3, "RiskArena", 10.0, 3, 0.25)) else t
                }
            )
        }

        val calmBase = baseLeague("calm")
        assertEquals(0.025, CrisisDirector.calculateWeeklyCrisisChance(calmBase), 0.0001)
        assertEquals(0.10, CrisisDirector.calculateWeeklyCrisisChance(risky("calm")), 0.0001)
        assertFalse(CrisisDirector.canTriggerNewCrisis(calmBase.copy(crisesThisSeason = 1)))

        val (_, sampleCrisis) = CrisisBatchACatalog.triggerBatchACrisis("rsn_bankruptcy", 1, calmBase, "", Random(1L))
        val calmResolved = CrisisDirector.recordCrisisResolved(calmBase, sampleCrisis)
        assertEquals(10, calmResolved.crisisCooldownWeeks)
        assertEquals(1, calmResolved.crisesThisSeason)

        val chaosBase = baseLeague("chaos")
        assertEquals(0.12, CrisisDirector.calculateWeeklyCrisisChance(chaosBase), 0.0001)
        assertEquals(0.25, CrisisDirector.calculateWeeklyCrisisChance(risky("chaos")), 0.0001)
        assertTrue(CrisisDirector.canTriggerNewCrisis(chaosBase.copy(crisesThisSeason = 3)))
        assertFalse(CrisisDirector.canTriggerNewCrisis(chaosBase.copy(crisesThisSeason = 4)))

        val chaosResolved = CrisisDirector.recordCrisisResolved(chaosBase, sampleCrisis)
        assertEquals(2, chaosResolved.crisisCooldownWeeks)
        assertEquals(1, chaosResolved.crisesThisSeason)
    }
}
