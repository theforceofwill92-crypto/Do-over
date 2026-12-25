package com.example.engine

import com.example.model.LeagueState
import com.example.model.NewsItem
import com.example.model.TeamCapAlert
import kotlin.math.roundToInt

/**
 * Interactive Free Agency Desk & Salary Cap Alert calculator.
 * Computes live payroll from rostered players, flags tax/apron violators,
 * supports signing free agents (respecting retired jersey numbers), and waiving contracts.
 */
object FreeAgencyMarketEngine {

    fun calculateTeamPayroll(state: LeagueState, teamId: String): Double {
        val raw = state.players
            .filter { it.teamId == teamId && !it.bannedForLife }
            .sumOf { it.salaryMillions }
        return (raw * 10.0).roundToInt() / 10.0
    }

    fun capOverview(state: LeagueState): List<TeamCapAlert> {
        val cap = state.salaryCap.coerceAtLeast(1.0)
        return state.teams.map { team ->
            val payroll = calculateTeamPayroll(state, team.id).let { if (it > 0.0) it else team.payroll }
            val delta = ((payroll - cap) * 10.0).roundToInt() / 10.0
            val status = when {
                payroll >= cap * 1.15 -> "SECOND_APRON"
                payroll >= cap -> "LUXURY_TAX"
                else -> "UNDER_CAP"
            }
            TeamCapAlert(
                teamId = team.id,
                teamName = "${team.city} ${team.name}",
                teamAbbr = team.abbreviation,
                payroll = payroll,
                salaryCap = cap,
                delta = delta,
                status = status
            )
        }.sortedByDescending { it.delta }
    }

    fun overCapCount(state: LeagueState): Int =
        capOverview(state).count { it.status != "UNDER_CAP" }

    fun signFreeAgent(state: LeagueState, playerId: String, teamId: String): LeagueState {
        val fa = state.freeAgents.find { it.id == playerId } ?: return state
        val team = state.teams.find { it.id == teamId } ?: return state

        val retiredNums = team.retiredNumbers.map { it.number }.toSet()
        val takenNums = state.players.filter { it.teamId == team.id }.map { it.jerseyNumber }.toSet()
        val safeNumber = if (fa.jerseyNumber in 0..99 && fa.jerseyNumber !in retiredNums && fa.jerseyNumber !in takenNums) {
            fa.jerseyNumber
        } else {
            JerseyRetirementEngine.assignAvailableNumber(takenNums, retiredNums)
        }
        val signed = fa.copy(
            teamId = team.id,
            jerseyNumber = safeNumber,
            morale = (fa.morale + 8).coerceIn(10, 100),
            milestones = (fa.milestones + "${state.year} Signed with ${team.abbreviation}").distinct().takeLast(12)
        )
        val nextPlayers = state.players + signed
        val nextFa = state.freeAgents.filterNot { it.id == playerId }
        val newPayroll = (nextPlayers.filter { it.teamId == team.id && !it.bannedForLife }.sumOf { it.salaryMillions } * 10.0).roundToInt() / 10.0
        val nextTeams = state.teams.map {
            if (it.id == team.id) it.copy(payroll = newPayroll) else it
        }
        val overTag = if (newPayroll > state.salaryCap) " (Luxury Tax!)" else ""
        return FreeAgentPoolManager.replenishFreeAgentsIfLow(
            state.copy(
                teams = nextTeams,
                players = nextPlayers,
                freeAgents = nextFa,
                tvHype = (state.tvHype + 1).coerceAtMost(100),
                newsTicker = NewsTickerHelper.prepend(
                    state.newsTicker,
                    NewsItem(
                        id = "n_sign_${state.year}_${state.week}_$playerId",
                        year = state.year,
                        week = state.week,
                        category = "trade",
                        headline = "FREE AGENCY: ${team.abbreviation} signs ${signed.name} (${signed.position}, ${signed.rating} OVR, \$${signed.salaryMillions}M)$overTag.",
                        targetType = "player",
                        targetId = signed.id
                    )
                )
            )
        )
    }

    fun waivePlayer(state: LeagueState, playerId: String): LeagueState {
        val player = state.players.find { it.id == playerId } ?: return state
        val team = state.teams.find { it.id == player.teamId } ?: return state

        val nextPlayers = state.players.filterNot { it.id == playerId }
        val released = player.copy(teamId = "FA", morale = (player.morale - 10).coerceIn(10, 100))
        val nextFa = listOf(released) + state.freeAgents
        val newPayroll = (nextPlayers.filter { it.teamId == team.id && !it.bannedForLife }.sumOf { it.salaryMillions } * 10.0).roundToInt() / 10.0
        val nextTeams = state.teams.map {
            if (it.id == team.id) it.copy(payroll = newPayroll) else it
        }
        val deadCapHit = if (player.salaryMillions >= 6.0) 1.5 else 0.0
        return FreeAgentPoolManager.replenishFreeAgentsIfLow(
            state.copy(
                leagueCash = ((state.leagueCash - deadCapHit) * 10.0).roundToInt() / 10.0,
                unionHappiness = (state.unionHappiness - 1).coerceIn(0, 100),
                teams = nextTeams,
                players = nextPlayers,
                freeAgents = nextFa,
                newsTicker = NewsTickerHelper.prepend(
                    state.newsTicker,
                    NewsItem(
                        id = "n_waive_${state.year}_${state.week}_$playerId",
                        year = state.year,
                        week = state.week,
                        category = "general",
                        headline = "WAIVER WIRE: ${team.abbreviation} releases ${player.name} (${player.position}, ${player.rating} OVR) — frees \$${player.salaryMillions}M cap space.",
                        targetType = "team",
                        targetId = team.id
                    )
                )
            )
        )
    }
}
