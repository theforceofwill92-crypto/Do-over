package com.example.engine

import com.example.model.LeagueState
import com.example.model.NewsItem
import com.example.model.SeasonMandate
import kotlin.math.roundToInt

/**
 * Generates and tracks 3 Owner Season Mandates per year and evaluates Commissioner job security.
 */
object CommissionerMandatesEngine {

    fun ensureMandates(state: LeagueState): List<SeasonMandate> {
        val existing = state.seasonMandates.filter { it.year == state.year }
        if (existing.size >= 3) return refreshList(state, existing)
        return refreshList(state, generateForSeason(state))
    }

    fun generateForSeason(state: LeagueState): List<SeasonMandate> {
        val avgOwner = ((state.smallMarketApproval + state.bigMarketApproval) / 2.0).roundToInt()
        val cashTarget = (state.leagueCash.roundToInt() + 12).coerceAtLeast(35)
        val audienceIsHype = state.tvHype <= state.fanSentiment
        val riskVenues = state.teams.count { it.stadiumCondition < 40 }

        val m1 = SeasonMandate(
            id = "mand_cash_${state.year}",
            year = state.year,
            title = "Treasury Growth",
            description = "Finish ${state.year} with at least \$${cashTarget}M in League Cash.",
            metricKey = "CASH",
            targetValue = cashTarget,
            currentValue = state.leagueCash.roundToInt()
        )
        val m2 = if (audienceIsHype) {
            val target = (state.tvHype + 8).coerceIn(55, 90)
            SeasonMandate(
                id = "mand_hype_${state.year}",
                year = state.year,
                title = "Prime-Time Momentum",
                description = "Drive TV Hype to $target% or higher.",
                metricKey = "TV_HYPE",
                targetValue = target,
                currentValue = state.tvHype
            )
        } else {
            val target = (state.fanSentiment + 7).coerceIn(55, 90)
            SeasonMandate(
                id = "mand_fans_${state.year}",
                year = state.year,
                title = "Fan Trust Rebound",
                description = "Push Fan Sentiment to $target% or higher.",
                metricKey = "FANS",
                targetValue = target,
                currentValue = state.fanSentiment
            )
        }
        val m3 = if (riskVenues > 0) {
            SeasonMandate(
                id = "mand_venues_${state.year}",
                year = state.year,
                title = "Venue Stability",
                description = "Reduce Relocation Risk venues (<40% health) to 0.",
                metricKey = "VENUES",
                targetValue = 0,
                currentValue = riskVenues
            )
        } else {
            val target = (avgOwner + 6).coerceIn(55, 86)
            SeasonMandate(
                id = "mand_owners_${state.year}",
                year = state.year,
                title = "Board Confidence",
                description = "Hold average owner approval at $target%+.",
                metricKey = "OWNER_AVG",
                targetValue = target,
                currentValue = avgOwner
            )
        }
        return refreshList(state, listOf(m1, m2, m3))
    }

    fun refreshProgress(state: LeagueState): LeagueState {
        val current = state.seasonMandates.filter { it.year == state.year }
        val updated = if (current.size >= 3) refreshList(state, current) else generateForSeason(state)
        return state.copy(seasonMandates = updated)
    }

    private fun refreshList(state: LeagueState, list: List<SeasonMandate>): List<SeasonMandate> {
        val avgOwner = ((state.smallMarketApproval + state.bigMarketApproval) / 2.0).roundToInt()
        val riskVenues = state.teams.count { it.stadiumCondition < 40 }
        return list.map { m ->
            val cur = when (m.metricKey) {
                "CASH" -> state.leagueCash.roundToInt()
                "TV_HYPE" -> state.tvHype
                "FANS" -> state.fanSentiment
                "VENUES" -> riskVenues
                else -> avgOwner
            }
            val met = if (m.metricKey == "VENUES") cur <= m.targetValue else cur >= m.targetValue
            m.copy(currentValue = cur, met = met)
        }
    }

    /**
     * Evaluates mandates at end of season, updates jobSecurity & owner approval,
     * logs a headline, and generates fresh mandates for the upcoming season.
     */
    fun evaluateAndRollover(state: LeagueState, nextYear: Int): LeagueState {
        val evaluated = ensureMandates(state)
        val metCount = evaluated.count { it.met }
        val missedCount = evaluated.size - metCount
        val secDelta = (metCount * 7) - (missedCount * 11)
        val nextSecurity = (state.jobSecurity + secDelta).coerceIn(10, 100)
        val ownerDelta = when (metCount) {
            3 -> 6
            2 -> 2
            1 -> -4
            else -> -9
        }
        val verdict = when (metCount) {
            3 -> "UNANIMOUS EXTENSION: All 3 Owner Mandates cleared (+${secDelta}% security)."
            2 -> "BOARD SATISFIED: $metCount/3 Owner Mandates cleared."
            1 -> "SEAT WARMING: Only $metCount/3 Owner Mandates met ($secDelta% security)."
            else -> "HOT SEAT ALERT: 0/3 Owner Mandates met! Board demands turnaround."
        }
        val nextNews = NewsTickerHelper.prepend(
            state.newsTicker,
            NewsItem(
                id = "n_mand_${state.year}",
                year = state.year,
                week = state.week,
                category = if (metCount >= 2) "general" else "crisis",
                headline = verdict
            )
        )
        val rolled = state.copy(
            jobSecurity = nextSecurity,
            smallMarketApproval = (state.smallMarketApproval + ownerDelta).coerceIn(0, 100),
            bigMarketApproval = (state.bigMarketApproval + ownerDelta).coerceIn(0, 100),
            newsTicker = nextNews
        )
        return rolled.copy(seasonMandates = generateForSeason(rolled.copy(year = nextYear)))
    }
}
