package com.example.engine

import com.example.model.LeagueState
import com.example.model.NewsItem
import com.example.model.RetentionUltimatumState
import com.example.model.RetentionVoteResult
import kotlin.math.roundToInt

/**
 * Evaluates low job-security ultimatums and executes the emergency
 * Board of Governors retention vote when jobSecurity drops to critical levels (<= 35).
 */
object RetentionVoteEngine {

    const val ULTIMATUM_THRESHOLD = 35

    fun checkUltimatum(state: LeagueState): LeagueState {
        if (state.firedReason != null) return state
        if (state.retentionUltimatum.active) return state
        if (state.retentionUltimatum.resolvedYear == state.year) return state
        if (state.jobSecurity > ULTIMATUM_THRESHOLD) return state

        val reason = "Job security dropped to ${state.jobSecurity}% (below ${ULTIMATUM_THRESHOLD}% Board threshold). Face the emergency retention vote."
        return state.copy(
            retentionUltimatum = RetentionUltimatumState(
                active = true,
                triggeredYear = state.year,
                resolvedYear = 0,
                triggerReason = reason
            ),
            newsTicker = NewsTickerHelper.prepend(
                state.newsTicker,
                NewsItem(
                    id = "n_ult_${state.year}_${state.week}",
                    year = state.year,
                    week = state.week,
                    category = "CRISIS",
                    headline = "EMERGENCY BOARD MEETING: Owners call retention vote on Commish ${state.commissionerName} (${state.jobSecurity}% security)!"
                )
            )
        )
    }

    fun projectVotes(state: LeagueState, pitchId: String): RetentionVoteResult {
        val total = state.teams.size.coerceAtLeast(1)
        val pitchBonus = when (pitchId) {
            "CASH_DIVIDEND" -> 18
            "HARD_CAP_PLEDGE" -> 10
            "MEDIA_BLITZ" -> 7
            else -> -6 // DEFY_BOARD
        }
        val yesCount = state.teams.count { t ->
            val score = (t.ownerGroup.individualApproval * 0.65) +
                (state.jobSecurity * 0.35) +
                pitchBonus +
                (if (pitchId == "HARD_CAP_PLEDGE" && t.marketTier == "small") 12 else 0) +
                (if (pitchId == "MEDIA_BLITZ" && t.marketTier == "big") 10 else 0)
            score >= 52.0
        }
        val noCount = total - yesCount
        val survived = yesCount > noCount
        val summary = if (survived) {
            "RETAINED ($yesCount-$noCount): Board grants a second chance with renewed oversight."
        } else {
            "OUSTED ($yesCount-$noCount): Board of Governors votes no-confidence."
        }
        return RetentionVoteResult(yesCount, noCount, total, survived, summary)
    }

    fun executeVote(state: LeagueState, pitchId: String): Pair<LeagueState, RetentionVoteResult> {
        val result = projectVotes(state, pitchId)
        val cashCost = if (pitchId == "CASH_DIVIDEND") 15.0 else if (pitchId == "MEDIA_BLITZ") 5.0 else 0.0
        val nextCash = ((state.leagueCash - cashCost) * 10.0).roundToInt() / 10.0
        val unionShift = when (pitchId) {
            "HARD_CAP_PLEDGE" -> -7
            "DEFY_BOARD" -> 8
            else -> 0
        }
        val hypeShift = if (pitchId == "MEDIA_BLITZ") 6 else 0

        val nextState = if (result.survived) {
            val boostedSecurity = (state.jobSecurity + if (pitchId == "CASH_DIVIDEND") 26 else 18).coerceIn(45, 78)
            state.copy(
                leagueCash = nextCash,
                jobSecurity = boostedSecurity,
                smallMarketApproval = (state.smallMarketApproval + 6).coerceIn(0, 100),
                bigMarketApproval = (state.bigMarketApproval + 4).coerceIn(0, 100),
                unionHappiness = (state.unionHappiness + unionShift).coerceIn(0, 100),
                tvHype = (state.tvHype + hypeShift).coerceIn(0, 100),
                retentionUltimatum = RetentionUltimatumState(
                    active = false,
                    triggeredYear = state.year,
                    resolvedYear = state.year,
                    triggerReason = "",
                    lastOutcomeSummary = result.summary
                ),
                newsTicker = NewsTickerHelper.prepend(
                    state.newsTicker,
                    NewsItem(
                        id = "n_ret_ok_${state.year}_${state.week}",
                        year = state.year,
                        week = state.week,
                        category = "BUSINESS",
                        headline = result.summary
                    )
                )
            )
        } else {
            state.copy(
                leagueCash = nextCash,
                firedReason = "Emergency Retention Vote Failed (${result.yesVotes}-${result.noVotes}): Board terminated your commissionership.",
                retentionUltimatum = RetentionUltimatumState(
                    active = false,
                    triggeredYear = state.year,
                    resolvedYear = state.year,
                    triggerReason = "",
                    lastOutcomeSummary = result.summary
                ),
                newsTicker = NewsTickerHelper.prepend(
                    state.newsTicker,
                    NewsItem(
                        id = "n_ret_fail_${state.year}_${state.week}",
                        year = state.year,
                        week = state.week,
                        category = "CRISIS",
                        headline = result.summary
                    )
                )
            )
        }
        return nextState to result
    }
}
