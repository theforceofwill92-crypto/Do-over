package com.example.engine

import com.example.data.OwnerProfiles
import com.example.model.LeagueState
import com.example.model.NewsItem
import com.example.model.OwnerVoteTally
import com.example.model.RuleProposal
import com.example.model.Team
import kotlin.math.roundToInt

enum class BoardLobbyAction(
    val key: String,
    val label: String,
    val costMillions: Double,
    val approvalDelta: Int,
    val summary: String
) {
    EXECUTIVE_DINNER("dinner", "Dinner", 1.5, 8, "+8 approval • $1.5M"),
    REVENUE_GRANT("grant", "Grant", 6.0, 14, "+14 approval • $6.0M"),
    MEDIA_SPOTLIGHT("media", "Spotlight", 0.0, 6, "+6 approval • +2 Hype / -2 Fans"),
    CHARTER_CONCESSION("charter", "Concession", 0.0, -4, "-4 approval • +4 Union")
}

data class BoardFactionBreakdown(
    val personality: String,
    val count: Int,
    val avgApproval: Int
)

/**
 * Handles Board of Governors owner relations, coalition health breakdown,
 * rule-vote projections, and seasonal lobbying actions.
 */
object BoardroomEngine {

    fun lobbyKey(year: Int, teamId: String, action: BoardLobbyAction): String =
        "${year}_${teamId}_${action.key}"

    fun canLobby(state: LeagueState, teamId: String, action: BoardLobbyAction): Boolean {
        if (lobbyKey(state.year, teamId, action) in state.boardLobbyUsedKeys) return false
        if (action.costMillions > 0.0 && state.leagueCash < action.costMillions) return false
        return true
    }

    fun factionBreakdown(teams: List<Team>): List<BoardFactionBreakdown> =
        teams.groupBy { it.ownerGroup.personality }
            .map { (personality, list) ->
                val avg = if (list.isEmpty()) 0 else list.map { it.ownerGroup.individualApproval }.average().roundToInt()
                BoardFactionBreakdown(personality, list.size, avg)
            }
            .sortedByDescending { it.count }

    fun projectVote(state: LeagueState, proposal: RuleProposal): OwnerVoteTally =
        OwnerProfiles.tallyRuleVote(state.teams, proposal)

    fun lobbyOwner(state: LeagueState, teamId: String, action: BoardLobbyAction): LeagueState {
        if (!canLobby(state, teamId, action)) return state
        val target = state.teams.find { it.id == teamId } ?: return state

        val updatedTeams = state.teams.map { t ->
            if (t.id == teamId) {
                t.copy(
                    ownerGroup = t.ownerGroup.copy(
                        individualApproval = (t.ownerGroup.individualApproval + action.approvalDelta).coerceIn(5, 100)
                    )
                )
            } else t
        }
        val nextCash = ((state.leagueCash - action.costMillions) * 10.0).roundToInt() / 10.0
        val nextSmall = if (target.marketTier == "small" && action == BoardLobbyAction.REVENUE_GRANT) {
            (state.smallMarketApproval + 3).coerceIn(0, 100)
        } else state.smallMarketApproval
        val nextBig = if (target.marketTier == "big" && action == BoardLobbyAction.REVENUE_GRANT) {
            (state.bigMarketApproval + 3).coerceIn(0, 100)
        } else state.bigMarketApproval
        val nextHype = if (action == BoardLobbyAction.MEDIA_SPOTLIGHT) (state.tvHype + 2).coerceIn(0, 100) else state.tvHype
        val nextFans = if (action == BoardLobbyAction.MEDIA_SPOTLIGHT) (state.fanSentiment - 2).coerceIn(0, 100) else state.fanSentiment
        val nextUnion = if (action == BoardLobbyAction.CHARTER_CONCESSION) (state.unionHappiness + 4).coerceIn(0, 100) else state.unionHappiness

        val news = NewsTickerHelper.prepend(
            state.newsTicker,
            NewsItem(
                id = "n_lobby_${state.year}_${state.week}_${teamId}_${action.key}",
                year = state.year,
                week = state.week,
                category = "general",
                headline = "BOARDROOM: Commissioner met ${target.ownerGroup.name} (${target.abbreviation}) — ${action.label}.",
                targetType = "team",
                targetId = target.id
            )
        )

        return state.copy(
            teams = updatedTeams,
            leagueCash = nextCash,
            smallMarketApproval = nextSmall,
            bigMarketApproval = nextBig,
            tvHype = nextHype,
            fanSentiment = nextFans,
            unionHappiness = nextUnion,
            boardLobbyUsedKeys = (state.boardLobbyUsedKeys + lobbyKey(state.year, teamId, action)).takeLast(200),
            newsTicker = news
        )
    }
}
