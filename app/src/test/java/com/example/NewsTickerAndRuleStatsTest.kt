package com.example

import com.example.engine.LeagueGenerator
import com.example.engine.NewsTickerHelper
import com.example.engine.SeasonAnalyticsEngine
import com.example.engine.SimEngine
import com.example.model.LeagueState
import com.example.model.NewsItem
import com.example.model.SeasonAnalyticsSnapshot
import com.example.model.SportsConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class NewsTickerAndRuleStatsTest {

    private fun baseLeague(sport: String = "basketball"): LeagueState = LeagueGenerator.createNewLeague(
        commissionerName = "Riley Vance",
        leagueName = "Metro Pro League",
        sport = sport,
        playerMakeup = "mixed",
        eraId = "modern_streaming",
        archetype = "mogul",
        seed = 55L,
        customTeamCount = 8
    )

    @Test
    fun `news ticker normalizes all 4 priority categories and caps at 15 items`() {
        assertEquals("trade", NewsTickerHelper.normalizeCategory("BUSINESS", "OFFICIAL TRADE: NYK acquire Star"))
        assertEquals("injury", NewsTickerHelper.normalizeCategory("GAME", "INJURY REPORT: Star sidelined 3 wks."))
        assertEquals("crisis", NewsTickerHelper.normalizeCategory("CRISIS", "COMMISSIONER VETO blocked trade"))
        assertEquals("general", NewsTickerHelper.normalizeCategory("GAME", "PLAYER OF THE WEEK: Guard leads Week 3"))

        assertEquals("TRADE ALERT", NewsTickerHelper.badgeLabelFor("trade"))
        assertEquals("INJURY REPORT", NewsTickerHelper.badgeLabelFor("injury"))
        assertEquals("BREAKING", NewsTickerHelper.badgeLabelFor("crisis"))
        assertEquals("LEAGUE WIRE", NewsTickerHelper.badgeLabelFor("general"))

        val many = (1..22).map { idx ->
            NewsItem("n_$idx", 2026, idx, "general", "Headline $idx")
        }
        val capped = NewsTickerHelper.cap(many)
        assertEquals(15, capped.size)
        assertEquals("n_1", capped.first().id)

        val prepended = NewsTickerHelper.prepend(capped, NewsItem("n_new", 2026, 23, "trade", "OFFICIAL TRADE: Blockbuster"))
        assertEquals(15, prepended.size)
        assertEquals("n_new", prepended.first().id)
    }

    @Test
    fun `end of regular season appends seasonAnalytics snapshot and tracks rule impact delta`() {
        var state = baseLeague("basketball")
        val regWeeks = SportsConfig.totalRegularWeeks(state.sport, state.alignment.byeWeeksPerTeam)
        for (wk in 1..regWeeks) {
            state = SimEngine.advanceWeek(state.copy(activeCrisis = null), Random(wk.toLong()))
        }
        assertTrue(state.seasonAnalytics.isNotEmpty())
        val snap = state.seasonAnalytics.first()
        assertEquals(2026, snap.year)
        assertEquals("True Shooting %", snap.efficiencyLabel)
        assertTrue(snap.avgScore > 0.0)
        assertTrue(snap.topOffense.isNotBlank())
        assertTrue(snap.topDefense.isNotBlank())

        // Test Before vs. After impact report math
        val synthetic = state.copy(
            seasonAnalytics = listOf(
                SeasonAnalyticsSnapshot(2026, 102.0, 54.0, "True Shooting %", emptyList(), emptyList(), 6, "NYK (108.0)", "BOS (96.0)", 18.0),
                SeasonAnalyticsSnapshot(2027, 108.8, 56.4, "True Shooting %", listOf("expanded_scoring"), listOf("expanded_scoring"), 8, "NYK (114.2)", "BOS (101.0)", 22.0)
            )
        )
        val report = SeasonAnalyticsEngine.analyzeRuleImpact(synthetic, "expanded_scoring")
        assertEquals(2027, report.enactedYear)
        assertEquals(6.8, report.scoringDelta, 0.05)
        assertEquals(2.0, report.injuryDelta, 0.05)
        assertTrue(report.hasBeforeAndAfter)
    }

    @Test
    fun `computeCurrentTeamRatings returns every team with valid off def and fatigue`() {
        var state = baseLeague("football")
        state = SimEngine.advanceWeek(state, Random(9L))
        val rows = SeasonAnalyticsEngine.computeCurrentTeamRatings(state)
        assertEquals(state.teams.size, rows.size)
        assertTrue(rows.all { it.offRating >= 0.0 && it.defRating >= 0.0 && it.avgFatigue >= 0.0 })
    }
}
