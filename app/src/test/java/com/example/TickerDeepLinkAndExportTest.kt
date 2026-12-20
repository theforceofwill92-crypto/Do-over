package com.example

import com.example.data.DynastyRecords
import com.example.engine.LeagueGenerator
import com.example.engine.NewsTickerHelper
import com.example.engine.SimEngine
import com.example.model.ChampionshipRing
import com.example.model.HallOfFameEntry
import com.example.model.LeagueState
import com.example.model.LegacyArchiveEntry
import com.example.model.NewsItem
import com.example.model.RecordEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class TickerDeepLinkAndExportTest {

    private fun baseLeague(): LeagueState = LeagueGenerator.createNewLeague(
        commissionerName = "Jordan Mercer",
        leagueName = "Apex Global League",
        sport = "basketball",
        playerMakeup = "mixed",
        eraId = "modern_streaming",
        archetype = "mogul",
        seed = 99L,
        customTeamCount = 8
    )

    @Test
    fun `resolveTarget honors explicit deep-link targets and smart fallback inference`() {
        val league = SimEngine.advanceWeek(baseLeague(), Random(7L))
        val samplePlayer = league.players.first()
        val playedGame = league.schedule.first { it.played && it.boxScore != null }

        // Explicit target takes precedence
        val explicitStats = NewsItem("e1", league.year, 1, "general", "Random wire", targetType = "stats", targetId = "rule_x")
        val resolvedStats = NewsTickerHelper.resolveTarget(explicitStats, league)
        assertEquals("stats", resolvedStats?.targetType)
        assertEquals("rule_x", resolvedStats?.targetId)

        val explicitBox = NewsItem("e2", league.year, 1, "general", "Game night", targetType = "boxScore", targetId = playedGame.id)
        assertEquals(playedGame.id, NewsTickerHelper.resolveTarget(explicitBox, league)?.targetId)

        // Fallback inference
        val tradeFallback = NewsItem("f1", league.year, 1, "BUSINESS", "OFFICIAL TRADE: NYK lands draft pick")
        assertEquals("tradeWire", NewsTickerHelper.resolveTarget(tradeFallback, league)?.targetType)

        val ruleFallback = NewsItem("f2", league.year, 1, "general", "Rule passed: 4-Point Arc enacted!")
        assertEquals("stats", NewsTickerHelper.resolveTarget(ruleFallback, league)?.targetType)

        val injuryFallback = NewsItem("f3", league.year, 1, "injury", "INJURY REPORT: ${samplePlayer.name} out 2 wks.")
        val injuryTarget = NewsTickerHelper.resolveTarget(injuryFallback, league)
        assertEquals("player", injuryTarget?.targetType)
        assertEquals(samplePlayer.id, injuryTarget?.targetId)

        val potwFallback = NewsItem("f4", league.year, 1, "general", "PLAYER OF THE WEEK: Big win")
        assertEquals("boxScore", NewsTickerHelper.resolveTarget(potwFallback, league)?.targetType)

        val genericItem = NewsItem("f5", league.year, 1, "general", "Owners meet for spring brunch.")
        assertNull(NewsTickerHelper.resolveTarget(genericItem, league))
    }

    @Test
    fun `legacy archive json export and import round-trip preserves full dynasty vault`() {
        val base = baseLeague()
        val ring = ChampionshipRing(
            year = 2028,
            teamId = base.teams.first().id,
            teamName = base.teams.first().name,
            teamAbbr = base.teams.first().abbreviation,
            primaryColor = 0xFF1D4ED8,
            secondaryColor = 0xFFF59E0B,
            badgeStyle = "shield",
            mvpName = "Devon Hale",
            finalsSummary = "4-2 vs West",
            sport = base.sport
        )
        val hof = HallOfFameEntry(
            playerId = "hof_1",
            name = "Devon Hale",
            position = "PG",
            inductedYear = 2034,
            primaryTeamAbbr = base.teams.first().abbreviation,
            careerPeakRating = 97,
            careerHighlight = "3x MVP"
        )
        val rec = RecordEntry("pts_game", "Single-Game Points", "Devon Hale", base.teams.first().abbreviation, 68, 2028)
        val league = base.copy(
            peakSalaryCap = 240.0,
            championshipRings = listOf(ring),
            hallOfFame = listOf(hof),
            recordBook = mapOf("pts_game" to rec),
            dynastyMilestones = listOf("2028: First Expansion Launch")
        )
        val plaque = LegacyArchiveEntry(
            id = "leg_100",
            commissionerName = "Jordan Mercer",
            leagueName = "Apex Global League",
            sport = "basketball",
            eraId = "modern_streaming",
            archetype = "mogul",
            yearsServed = 12,
            finalYear = 2038,
            championshipsAwarded = 4,
            finalCash = 420.5,
            peakCash = 510.0,
            endStatus = "RETIRED",
            reason = "Hall of Fame tenure.",
            legacyScore = 885,
            rankTitle = "Architect of the Modern Game",
            peakSalaryCap = 240.0,
            franchiseCount = 12,
            startYear = 2026
        )

        val fileName = DynastyRecords.suggestedExportFileName(league)
        assertEquals("Apex_Global_League_Legacy_Archive.json", fileName)

        val json = DynastyRecords.exportArchiveJson(listOf(plaque), league)
        val parsed = DynastyRecords.parseArchiveJson(json).getOrNull()
        assertNotNull(parsed)
        assertEquals("Apex Global League", parsed!!.leagueName)
        assertEquals(1, parsed.legacyArchive.size)
        assertEquals(885, parsed.legacyArchive.first().legacyScore)
        assertEquals(1, parsed.hallOfFame.size)
        assertEquals("Devon Hale", parsed.hallOfFame.first().name)
        assertEquals(1, parsed.championshipRings.size)
        assertEquals(68, parsed.recordBook["pts_game"]?.value)
        assertEquals(1, parsed.dynastyMilestones.size)

        val summary = DynastyRecords.buildShareableSummary(league, listOf(plaque))
        assertTrue(summary.contains("Apex Global League"))
        assertTrue(summary.contains("Jordan Mercer"))
        assertTrue(summary.contains("$240M"))
        assertTrue(summary.contains("Devon Hale"))
        assertTrue(summary.contains("🏆"))
        assertTrue(summary.contains("💍"))
    }
}
