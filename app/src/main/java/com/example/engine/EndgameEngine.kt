package com.example.engine

import com.example.model.LeagueState
import kotlin.math.roundToInt

data class LegacyScoreBreakdown(
    val rawScore: Int,
    val finalScore: Int,
    val slashedByFiring: Boolean,
    val longevityPts: Int,
    val financePts: Int,
    val harmonyPts: Int,
    val championshipPts: Int,
    val expansionPts: Int = 0,
    val lockoutPenalty: Int = 0,
    val rankTitle: String = "Cautionary Tale"
)

object EndgameEngine {

    /**
     * Checks all 5 Board Firing Triggers:
     * 1. Owner Mutiny: averageOwnerApproval < 20
     * 2. League Bankruptcy: leagueCash < -25
     * 3. Catastrophic Labor War: consecutiveCanceledSeasons >= 2
     * 4. Conflict of Interest: any league-owned team conflictMeter >= 100
     * 5. Integrity Collapse: fanSentiment < 15 && sponsorTrust < 15
     */
    fun evaluateSeasonFiringTriggers(state: LeagueState): String? {
        val avgOwner = (state.smallMarketApproval + state.bigMarketApproval) / 2.0
        if (avgOwner < 20.0) {
            return "Owner Mutiny: Average Owner Approval collapsed to ${avgOwner.toInt()}% (below 20% Board threshold)."
        }
        if (state.leagueCash < -25.0) {
            return "League Bankruptcy: Treasury fell to $${state.leagueCash}M (below -$25M solvency floor)."
        }
        if (state.lockoutState.consecutiveCanceledSeasons >= 2) {
            return "Catastrophic Labor War: Two consecutive seasons canceled under Lockout Stage 3."
        }
        val maxConflict = state.teams.maxOfOrNull {
            if (it.isLeagueOwned && !it.blindTrustActive) it.conflictMeter else 0
        } ?: 0
        if (maxConflict >= 100) {
            return "Conflict of Interest: League-owned franchise conflict meter hit $maxConflict% (100% threshold)."
        }
        if (state.fanSentiment < 15 && state.sponsorTrust < 15) {
            return "Integrity Collapse: Fan Sentiment (${state.fanSentiment}%) and Sponsor Trust (${state.sponsorTrust}%) both dropped below 15%."
        }
        return null
    }

    /**
     * Checks immediate mid-season triggers (Conflict of Interest >= 100 or Integrity Collapse < 15 & < 15)
     * plus existing fan boycott checks.
     */
    fun evaluateMidSeasonFiringTriggers(state: LeagueState): String? {
        val maxConflict = state.teams.maxOfOrNull {
            if (it.isLeagueOwned && !it.blindTrustActive) it.conflictMeter else 0
        } ?: 0
        if (maxConflict >= 100) {
            return "Conflict of Interest: League-owned franchise conflict meter reached $maxConflict% without a Blind Trust."
        }
        if (state.fanSentiment < 15 && state.sponsorTrust < 15) {
            return "Integrity Collapse: Fan Sentiment (${state.fanSentiment}%) and Sponsor Trust (${state.sponsorTrust}%) both collapsed below 15%."
        }
        return null
    }

    fun rankTitleFor(score: Int): String = when {
        score >= 850 -> "Architect of the Modern Game"
        score >= 650 -> "Hall of Fame Steward"
        score >= 400 -> "Divisive Power Broker"
        else -> "Cautionary Tale"
    }

    fun logDynastyMilestone(state: LeagueState, text: String): LeagueState {
        val clean = text.trim()
        if (clean.isEmpty()) return state
        val stamped = "S${state.year} W${state.week}: $clean"
        return state.copy(
            dynastyMilestones = (listOf(stamped) + state.dynastyMilestones).take(80)
        )
    }

    /**
     * Computes 0-1000 Legacy Score across 5 pillars:
     * 1. Financial & Salary Cap growth (250 pts)
     * 2. Championship Rings & Hall of Fame inductions (250 pts)
     * 3. Global Expansion footprint (200 pts)
     * 4. Avg Owner/Union/Fan/Sponsor harmony minus consecutive lockout penalties (200 pts)
     * 5. Tenure bonus (100 pts)
     * Applies a 40% penalty if fired.
     */
    fun calculateLegacyScore(state: LeagueState, isFired: Boolean): LegacyScoreBreakdown {
        val peakCap = maxOf(state.peakSalaryCap, state.salaryCap)
        val cashComponent = ((state.leagueCash.coerceAtLeast(0.0) * 0.45) + (state.peakCash.coerceAtLeast(0.0) * 0.35)).roundToInt()
        val capGrowthComponent = (((peakCap - 120.0).coerceAtLeast(0.0)) * 0.85).roundToInt()
        val financePts = (cashComponent + capGrowthComponent).coerceIn(0, 250)

        val ringCount = maxOf(state.championshipRings.size, state.championshipsAwarded)
        val championshipPts = (ringCount * 7 + state.hallOfFame.size * 8).coerceIn(0, 250)

        val internationalTeams = state.teams.count { !it.country.equals("USA", ignoreCase = true) }
        val distinctBlocs = state.teams.map { it.continentBloc }.distinct().size
        val sizeGrowth = (state.teams.size - 10).coerceAtLeast(0)
        val expansionPts = (
            sizeGrowth * 6 +
                internationalTeams * 10 +
                (distinctBlocs - 1).coerceAtLeast(0) * 28
            ).coerceIn(0, 200)

        val avgOwner = (state.smallMarketApproval + state.bigMarketApproval) / 2.0
        val avgHarmony = (avgOwner + state.unionHappiness + state.fanSentiment + state.sponsorTrust) / 4.0
        val lockoutPenalty = (state.lockoutState.consecutiveCanceledSeasons * 45) + (if (state.lockoutState.active) 20 else 0)
        val harmonyPts = ((avgHarmony * 2.0).roundToInt() - lockoutPenalty).coerceIn(0, 200)

        val seasons = state.seasonsCompleted.coerceAtLeast(if (isFired) 0 else 1)
        val longevityPts = ((seasons / 30.0) * 100.0).roundToInt().coerceIn(0, 100)

        val raw = (financePts + championshipPts + expansionPts + harmonyPts + longevityPts).coerceIn(0, 1000)
        val finalScore = if (isFired) (raw * 0.60).roundToInt().coerceIn(0, 1000) else raw

        return LegacyScoreBreakdown(
            rawScore = raw,
            finalScore = finalScore,
            slashedByFiring = isFired,
            longevityPts = longevityPts,
            financePts = financePts,
            harmonyPts = harmonyPts,
            championshipPts = championshipPts,
            expansionPts = expansionPts,
            lockoutPenalty = lockoutPenalty,
            rankTitle = rankTitleFor(finalScore)
        )
    }

    fun successorLabel(archetypeId: String): String = when (archetypeId) {
        "mogul" -> "Media Mogul"
        "diplomat" -> "Labor Diplomat"
        "traditionalist" -> "Traditionalist Purist"
        else -> archetypeId.replaceFirstChar { it.uppercase() }
    }
}
