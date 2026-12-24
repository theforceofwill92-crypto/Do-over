package com.example

import com.example.engine.AlignmentEngine
import com.example.engine.LeagueGenerator
import com.example.engine.MergerAndExpansionEngine
import com.example.engine.PostseasonEngine
import com.example.model.SportsConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class TeamCountAndExpansionAdaptationTest {

    @Test
    fun `domestic and global eras honor every starting team count from 6 to 32`() {
        val counts = listOf(6, 8, 10, 12, 16, 20, 24, 28, 32)
        counts.forEach { target ->
            val domestic = LeagueGenerator.createNewLeague(
                commissionerName = "Alex Vance",
                leagueName = "Domestic $target",
                sport = "football",
                playerMakeup = "men",
                eraId = "modern_streaming",
                archetype = "mogul",
                seed = 100L + target,
                customTeamCount = target
            )
            assertEquals("Domestic target $target mismatch", target, domestic.teams.size)
            assertEquals(target, domestic.teams.map { it.city.lowercase() }.distinct().size)
            assertEquals(target, domestic.teams.map { it.id }.distinct().size)
            assertTrue(
                "Free agent pool should scale for $target teams",
                domestic.freeAgents.size >= maxOf(16, target)
            )

            val global = LeagueGenerator.createNewLeague(
                commissionerName = "Alex Vance",
                leagueName = "Global $target",
                sport = "soccer",
                playerMakeup = "mixed",
                eraId = "global_superleague",
                archetype = "diplomat",
                seed = 200L + target,
                customTeamCount = target
            )
            assertEquals("Global target $target mismatch", target, global.teams.size)
            assertEquals(target, global.teams.map { it.city.lowercase() }.distinct().size)
            val naInRightConf = global.teams
                .filter { it.continentBloc == "NorthAmerica" }
                .all { it.conferenceId == "North America" }
            val ovInRightConf = global.teams
                .filter { it.continentBloc != "NorthAmerica" }
                .all { it.conferenceId == "Overseas" }
            assertTrue("Global $target NA conference split failed", naInRightConf)
            assertTrue("Global $target Overseas conference split failed", ovInRightConf)
        }
    }

    @Test
    fun `postseason bracket dynamically adapts to compact and expanded team counts`() {
        val sixTeamBball = LeagueGenerator.createNewLeague(
            commissionerName = "Commish",
            leagueName = "Small Six",
            sport = "basketball",
            playerMakeup = "men",
            eraId = "modern_streaming",
            archetype = "mogul",
            seed = 11L,
            customTeamCount = 6
        )
        assertEquals("pennant_only", PostseasonEngine.effectivePlayoffPreset(sixTeamBball))
        assertEquals(2, PostseasonEngine.playoffRoundCount(sixTeamBball))
        val reg6 = SportsConfig.totalRegularWeeks(sixTeamBball.sport, sixTeamBball.alignment.byeWeeksPerTeam)
        val r1Six = PostseasonEngine.buildNextPlayoffRound(sixTeamBball, sixTeamBball.teams, reg6 + 1, emptyList(), reg6)
        assertEquals(2, r1Six.size)
        assertTrue(PostseasonEngine.playoffFormatSummary(sixTeamBball).contains("auto-sized"))

        val tenTeamBball = LeagueGenerator.createNewLeague(
            commissionerName = "Commish",
            leagueName = "Mid Ten",
            sport = "basketball",
            playerMakeup = "men",
            eraId = "modern_streaming",
            archetype = "mogul",
            seed = 12L,
            customTeamCount = 10
        )
        assertEquals("wildcard", PostseasonEngine.effectivePlayoffPreset(tenTeamBball))
        assertEquals(3, PostseasonEngine.playoffRoundCount(tenTeamBball))
        val reg10 = SportsConfig.totalRegularWeeks(tenTeamBball.sport, tenTeamBball.alignment.byeWeeksPerTeam)
        val r1Ten = PostseasonEngine.buildNextPlayoffRound(tenTeamBball, tenTeamBball.teams, reg10 + 1, emptyList(), reg10)
        assertEquals(4, r1Ten.size)

        val twentyTeamBball = LeagueGenerator.createNewLeague(
            commissionerName = "Commish",
            leagueName = "Full Twenty",
            sport = "basketball",
            playerMakeup = "men",
            eraId = "modern_streaming",
            archetype = "mogul",
            seed = 13L,
            customTeamCount = 20
        )
        assertEquals("expanded_14", PostseasonEngine.effectivePlayoffPreset(twentyTeamBball))
        assertEquals(4, PostseasonEngine.playoffRoundCount(twentyTeamBball))
        val reg20 = SportsConfig.totalRegularWeeks(twentyTeamBball.sport, twentyTeamBball.alignment.byeWeeksPerTeam)
        val r1Twenty = PostseasonEngine.buildNextPlayoffRound(twentyTeamBball, twentyTeamBball.teams, reg20 + 1, emptyList(), reg20)
        assertEquals(6, r1Twenty.size)
    }

    @Test
    fun `expansion draft updates divisions, draft picks, schedule, and playoff sizing`() {
        val base = LeagueGenerator.createNewLeague(
            commissionerName = "Commish",
            leagueName = "Grow League",
            sport = "basketball",
            playerMakeup = "men",
            eraId = "modern_streaming",
            archetype = "mogul",
            seed = 31L,
            customTeamCount = 10
        )
        assertEquals(2, base.alignment.divisions.size)
        assertEquals("wildcard", PostseasonEngine.effectivePlayoffPreset(base))

        val expanded = MergerAndExpansionEngine.executeMultiTeamExpansionDraft(
            state = base,
            selectedCities = listOf("Las Vegas", "Austin", "Charlotte", "Orlando"),
            protectionLimit = 6,
            maxLossesPerTeam = 2,
            expansionLotteryBan = true,
            rng = Random(55L)
        )
        assertEquals(14, expanded.teams.size)
        assertEquals("expanded_14", PostseasonEngine.effectivePlayoffPreset(expanded))

        val realigned = AlignmentEngine.autoRealign(expanded)
        assertEquals(4, realigned.alignment.divisions.size)

        // Every expansion franchise must own future R1 & R2 draft picks immediately
        val pickTeamIds = expanded.draftPicks.filter { it.year == expanded.year && it.round == 1 }.map { it.originalTeamId }.toSet()
        expanded.teams.forEach { team ->
            assertTrue("Missing R1 draft pick for ${team.city}", team.id in pickTeamIds)
        }

        // Pre-season expansion must rebuild Week 1+ schedule so new teams play right away
        val scheduledTeamIds = expanded.schedule.flatMap { listOf(it.homeId, it.awayId) }.toSet()
        expanded.teams.forEach { team ->
            assertTrue("Missing scheduled games for ${team.city}", team.id in scheduledTeamIds)
        }
    }
}
