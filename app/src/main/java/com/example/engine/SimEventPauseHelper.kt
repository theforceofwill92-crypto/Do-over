package com.example.engine

import com.example.model.LeagueState
import com.example.model.SportsConfig
import kotlin.random.Random

data class SimToEventResult(
    val state: LeagueState,
    val weeksAdvanced: Int,
    val pauseReason: String,
    val openDeadlineDay: Boolean = false
)

/**
 * Advances simulation week-by-week and pauses immediately upon any high-stakes commissioner event:
 * Crisis, Trade Deadline Day Live, CBA/Lockout expiration, Postseason start, Offseason Ready, or Firing.
 */
object SimEventPauseHelper {

    fun simUntilNextEvent(
        initialState: LeagueState,
        maxWeeks: Int = 30,
        rng: Random = Random.Default
    ): SimToEventResult {
        if (initialState.firedReason != null) {
            return SimToEventResult(initialState, 0, "Terminated by Board of Governors.")
        }
        if (initialState.activeCrisis != null) {
            return SimToEventResult(initialState, 0, "Active Crisis on desk: ${initialState.activeCrisis.title}")
        }
        val regWeeks = SportsConfig.totalRegularWeeks(initialState.sport, initialState.alignment.byeWeeksPerTeam)
        val maxPlayoffWeek = PostseasonEngine.maxPlayoffWeekFor(initialState)
        if (initialState.week > maxPlayoffWeek || initialState.lockoutState.stage == 3) {
            return SimToEventResult(initialState, 0, "Season complete — ready for the 10-Step Offseason Wizard.")
        }

        var state = initialState
        val initialOpenDisc = initialState.disciplineCases.count { !it.resolved }
        var steps = 0

        while (steps < maxWeeks) {
            val prevWeek = state.week
            val wasRegular = prevWeek <= regWeeks
            state = SimEngine.advanceWeek(state, rng)
            steps++

            if (state.firedReason != null) {
                return SimToEventResult(state, steps, "Paused: Board terminated commissioner (${state.firedReason}).")
            }
            if (state.activeCrisis != null) {
                val actSuffix = if (state.activeCrisis.totalActs > 1) " (Act ${state.activeCrisis.stage}/${state.activeCrisis.totalActs})" else ""
                return SimToEventResult(state, steps, "Paused Wk ${state.week}: ${state.activeCrisis.title}$actSuffix")
            }
            val deadlineWk = TradeEngine.tradeDeadlineWeek(state)
            if (state.week == deadlineWk && state.lastDeadlineDayYear != state.year) {
                val flagged = state.copy(lastDeadlineDayYear = state.year)
                return SimToEventResult(flagged, steps, "Paused Wk ${state.week}: Trade Deadline Day Live!", openDeadlineDay = true)
            }
            if (state.lockoutState.active && !initialState.lockoutState.active) {
                return SimToEventResult(state, steps, "Paused Wk ${state.week}: Lockout Stage ${state.lockoutState.stage} triggered!")
            }
            if (state.fanSentiment < 25 && initialState.fanSentiment >= 25) {
                return SimToEventResult(state, steps, "Paused Wk ${state.week}: Fan Boycott triggered (${state.fanSentiment}%)!")
            }
            if (wasRegular && state.week > regWeeks) {
                return SimToEventResult(state, steps, "Paused Wk ${state.week}: Postseason bracket begins!")
            }
            val nowOpenDisc = state.disciplineCases.count { !it.resolved }
            if (nowOpenDisc >= 3 && nowOpenDisc > initialOpenDisc) {
                return SimToEventResult(state, steps, "Paused Wk ${state.week}: $nowOpenDisc open Discipline rulings awaiting review.")
            }
            if (state.week > maxPlayoffWeek || state.lockoutState.stage == 3 || prevWeek > maxPlayoffWeek) {
                return SimToEventResult(state, steps, "Season complete — 10-Step Offseason Wizard ready!")
            }
        }
        return SimToEventResult(state, steps, "Simulated $steps weeks to Week ${state.week}.")
    }
}
