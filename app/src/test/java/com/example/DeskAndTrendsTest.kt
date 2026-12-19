package com.example

import com.example.data.DynastyRecords
import com.example.engine.LeagueGenerator
import com.example.engine.SimEventPauseHelper
import com.example.engine.TradeEngine
import com.example.model.ActiveCrisis
import com.example.model.LeagueState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class DeskAndTrendsTest {

    private fun baseLeague(): LeagueState = LeagueGenerator.createNewLeague(
        commissionerName = "Jordan Case",
        leagueName = "Apex Pro League",
        sport = "basketball",
        playerMakeup = "mixed",
        eraId = "modern_streaming",
        archetype = "diplomat",
        seed = 123L,
        customTeamCount = 8
    )

    @Test
    fun `recordSeasonSnapshot stores ordered history deduplicates year and updates peakSalaryCap`() {
        var state = baseLeague().copy(year = 2026, leagueCash = 60.0, salaryCap = 150.0)
        state = DynastyRecords.recordSeasonSnapshot(state)
        assertEquals(1, state.trendHistory.size)

        // Updating same year replaces snapshot rather than duplicating
        state = DynastyRecords.recordSeasonSnapshot(state.copy(leagueCash = 75.0))
        assertEquals(1, state.trendHistory.size)
        assertEquals(75.0, state.trendHistory.first().leagueCash, 0.01)

        // New year appends and updates peakSalaryCap
        state = DynastyRecords.recordSeasonSnapshot(state.copy(year = 2027, salaryCap = 190.0, leagueCash = 110.0))
        assertEquals(2, state.trendHistory.size)
        assertEquals(listOf(2026, 2027), state.trendHistory.map { it.year })
        assertEquals(190.0, state.peakSalaryCap, 0.01)
    }

    @Test
    fun `simUntilNextEvent pauses immediately when active crisis or fired state is present`() {
        val withCrisis = baseLeague().copy(
            activeCrisis = ActiveCrisis(
                id = "c_test",
                type = "media",
                title = "Blackout Standoff",
                headline = "Network threat",
                description = "Major standoff",
                severity = "CRITICAL"
            )
        )
        val crisisResult = SimEventPauseHelper.simUntilNextEvent(withCrisis, rng = Random(1L))
        assertEquals(0, crisisResult.weeksAdvanced)
        assertTrue(crisisResult.pauseReason.contains("Blackout Standoff"))

        val fired = baseLeague().copy(firedReason = "Owner Mutiny")
        val firedResult = SimEventPauseHelper.simUntilNextEvent(fired, rng = Random(1L))
        assertEquals(0, firedResult.weeksAdvanced)
        assertTrue(firedResult.pauseReason.contains("Terminated"))
    }

    @Test
    fun `simUntilNextEvent advances multiple weeks and pauses on an event`() {
        val start = baseLeague()
        val deadlineWk = TradeEngine.tradeDeadlineWeek(start)
        val result = SimEventPauseHelper.simUntilNextEvent(start, maxWeeks = deadlineWk + 2, rng = Random(7L))
        assertTrue(result.weeksAdvanced >= 1)
        assertTrue(result.state.week > start.week)
        assertTrue(result.pauseReason.isNotBlank())
    }
}
