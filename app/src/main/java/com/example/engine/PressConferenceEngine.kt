package com.example.engine

import com.example.model.LeagueState
import com.example.model.NewsItem
import com.example.model.PressAnswerOption
import com.example.model.PressQuestion

/**
 * Generates contextual Weekly Press Conference sessions (3 reporter questions,
 * each with Diplomatic / Bold Spin / Transparent strategic answers).
 */
object PressConferenceEngine {

    fun isDue(state: LeagueState): Boolean {
        if (state.week < 2) return false
        return state.lastPressConferenceYear != state.year || (state.week - state.lastPressConferenceWeek) >= 3
    }

    fun generateSession(state: LeagueState): List<PressQuestion> {
        val riskVenues = state.teams.count { it.stadiumCondition < 40 }
        val overCap = FreeAgencyMarketEngine.overCapCount(state)

        val q1 = if (state.fanSentiment < 50) {
            PressQuestion(
                id = "pq_fans_${state.year}_${state.week}",
                outlet = "National Sports Daily",
                topic = "Fan Sentiment",
                prompt = "Supporter polls sit at ${state.fanSentiment}% after recent friction. How do you win the stands back?",
                options = listOf(
                    PressAnswerOption("a1", "DIPLOMATIC", "Listen & Reset", "We hear every supporter clearly and we're investing in fan-first experiences.", fanDelta = 5, ownerDelta = 1, securityDelta = 2),
                    PressAnswerOption("a2", "BOLD", "Promise Fireworks", "Watch the product over the next month — the best stretch of the year starts now.", fanDelta = 4, tvHypeDelta = 6, ownerDelta = -2, securityDelta = 1),
                    PressAnswerOption("a3", "TRANSPARENT", "Own the Missteps", "We fell short of our standard and we're publishing our corrective roadmap.", fanDelta = 6, sponsorDelta = 3, ownerDelta = -3, securityDelta = 2)
                )
            )
        } else {
            PressQuestion(
                id = "pq_hype_${state.year}_${state.week}",
                outlet = "PrimeTime Wire",
                topic = "Ratings Surge",
                prompt = "TV Hype sits at ${state.tvHype}% entering Week ${state.week}. Is this league built for sustained growth?",
                options = listOf(
                    PressAnswerOption("b1", "DIPLOMATIC", "Credit the Athletes", "Our players and clubs deserve the credit — competitive balance drives ratings.", unionDelta = 4, fanDelta = 3, tvHypeDelta = 2),
                    PressAnswerOption("b2", "BOLD", "Crown the Era", "We are setting the pace for global sports media — bigger deals are coming.", tvHypeDelta = 6, sponsorDelta = 4, ownerDelta = 2, unionDelta = -2),
                    PressAnswerOption("b3", "TRANSPARENT", "Stay Disciplined", "Growth only lasts if we keep ticket access affordable and books balanced.", sponsorDelta = 3, fanDelta = 4, ownerDelta = 1, securityDelta = 2)
                )
            )
        }

        val q2 = if (overCap > 0) {
            PressQuestion(
                id = "pq_cap_${state.year}_${state.week}",
                outlet = "Cap & Contract Ledger",
                topic = "Salary Cap",
                prompt = "$overCap club(s) are currently over the \$${state.salaryCap.toInt()}M salary cap. Will you enforce stricter discipline?",
                options = listOf(
                    PressAnswerOption("c1", "DIPLOMATIC", "Balance Parity", "Competitive parity matters, and we're working closely with all ownership groups.", ownerDelta = 3, unionDelta = 1),
                    PressAnswerOption("c2", "BOLD", "Defend Big Spenders", "Ambitious spending puts superstars on prime-time TV — fans love it.", tvHypeDelta = 5, ownerDelta = -3, unionDelta = 5, fanDelta = 2),
                    PressAnswerOption("c3", "TRANSPARENT", "Back the Cap Floor", "Every club signed the CBA rules. Luxury tax enforcement stays firm.", ownerDelta = 5, sponsorDelta = 2, unionDelta = -4, securityDelta = 2)
                )
            )
        } else {
            PressQuestion(
                id = "pq_cba_${state.year}_${state.week}",
                outlet = "Players Tribune Beat",
                topic = "Labor Relations",
                prompt = "With ${state.cbaYearsLeft} year(s) left on the CBA and union mood at ${state.unionHappiness}%, what's your priority?",
                options = listOf(
                    PressAnswerOption("d1", "DIPLOMATIC", "Collaborative Talks", "We want open dialogue with players year-round so negotiations never boil over.", unionDelta = 5, fanDelta = 2),
                    PressAnswerOption("d2", "BOLD", "Hold the Line", "The owners have invested billions — sustainability drives every decision.", ownerDelta = 5, unionDelta = -5, sponsorDelta = 2),
                    PressAnswerOption("d3", "TRANSPARENT", "Share the Upside", "When revenue rises, both rosters and clubs should share in the growth.", unionDelta = 6, fanDelta = 3, ownerDelta = -3)
                )
            )
        }

        val q3 = if (riskVenues > 0) {
            PressQuestion(
                id = "pq_venue_${state.year}_${state.week}",
                outlet = "Civic Stadium Desk",
                topic = "Relocation Risk",
                prompt = "$riskVenues stadium(s) have dipped below 40% condition. Could fans lose their hometown team?",
                options = listOf(
                    PressAnswerOption("e1", "DIPLOMATIC", "Keep Teams Home", "Our first goal is modernizing venues right where those fans live today.", fanDelta = 5, ownerDelta = -2),
                    PressAnswerOption("e2", "BOLD", "Open to Bids", "Cities that partner with ownership earn world-class sports franchises.", ownerDelta = 6, fanDelta = -5, tvHypeDelta = 3),
                    PressAnswerOption("e3", "TRANSPARENT", "Co-Fund Upgrades", "Targeted league grants and refreshes can stabilize venues without giveaways.", sponsorDelta = 2, ownerDelta = 2, fanDelta = 2, securityDelta = 2)
                )
            )
        } else {
            PressQuestion(
                id = "pq_global_${state.year}_${state.week}",
                outlet = "Global Hoops Journal",
                topic = "League Vision",
                prompt = "With ${state.teams.size} clubs competing for the crown, where should the commissioner's office focus next?",
                options = listOf(
                    PressAnswerOption("f1", "DIPLOMATIC", "Strengthen Foundations", "Deepening existing rivalries and academies builds a century-long legacy.", fanDelta = 4, ownerDelta = 2, securityDelta = 2),
                    PressAnswerOption("f2", "BOLD", "Expand Globally", "New continents and bigger stages are the future of this sport.", tvHypeDelta = 6, sponsorDelta = 3, ownerDelta = 2, unionDelta = -2),
                    PressAnswerOption("f3", "TRANSPARENT", "Let Data Decide", "We track attendance, health, and parity every week before making moves.", sponsorDelta = 4, ownerDelta = 3, securityDelta = 2)
                )
            )
        }

        return listOf(q1, q2, q3)
    }

    fun applyAnswer(state: LeagueState, question: PressQuestion, option: PressAnswerOption): LeagueState {
        val avgOwnerShift = option.ownerDelta
        return state.copy(
            fanSentiment = (state.fanSentiment + option.fanDelta).coerceIn(0, 100),
            smallMarketApproval = (state.smallMarketApproval + avgOwnerShift).coerceIn(0, 100),
            bigMarketApproval = (state.bigMarketApproval + avgOwnerShift).coerceIn(0, 100),
            unionHappiness = (state.unionHappiness + option.unionDelta).coerceIn(0, 100),
            sponsorTrust = (state.sponsorTrust + option.sponsorDelta).coerceIn(0, 100),
            tvHype = (state.tvHype + option.tvHypeDelta).coerceIn(0, 100),
            jobSecurity = (state.jobSecurity + option.securityDelta).coerceIn(10, 100),
            newsTicker = NewsTickerHelper.prepend(
                state.newsTicker,
                NewsItem(
                    id = "n_press_${state.year}_${state.week}_${question.id}",
                    year = state.year,
                    week = state.week,
                    category = "general",
                    headline = "PRESSER (${question.topic.uppercase()}): \"${option.quote}\""
                )
            )
        )
    }

    fun markCompleted(state: LeagueState): LeagueState =
        state.copy(
            lastPressConferenceWeek = state.week,
            lastPressConferenceYear = state.year
        )
}
