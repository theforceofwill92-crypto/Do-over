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
    val championshipPts: Int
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

    /**
     * Computes 0-1000 Legacy Score; if fired, slashes Legacy Score by 40%.
     */
    fun calculateLegacyScore(state: LeagueState, isFired: Boolean): LegacyScoreBreakdown {
        val seasons = state.seasonsCompleted.coerceAtLeast(if (isFired) 0 else 1)
        val longevityPts = (seasons * 8.5).roundToInt().coerceIn(0, 250)

        val cashBonus = ((state.leagueCash.coerceAtLeast(0.0) * 0.6) + (state.peakCash.coerceAtLeast(0.0) * 0.4)).roundToInt()
        val financePts = cashBonus.coerceIn(0, 200)

        val avgMeters = (
            state.smallMarketApproval +
                state.bigMarketApproval +
                state.unionHappiness +
                state.fanSentiment +
                state.sponsorTrust +
                state.tvHype
            ) / 6.0
        val harmonyPts = (avgMeters * 2.5).roundToInt().coerceIn(0, 250)

        val champPts = (
            state.championshipsAwarded * 12 +
                (state.teams.size - 16).coerceAtLeast(0) * 10 +
                state.hallOfFame.size * 6 +
                (if (state.cbaYearsLeft > 0) 25 else 0)
            ).coerceIn(0, 300)

        val raw = (longevityPts + financePts + harmonyPts + champPts).coerceIn(0, 1000)
        val finalScore = if (isFired) (raw * 0.60).roundToInt().coerceIn(0, 1000) else raw
        return LegacyScoreBreakdown(
            rawScore = raw,
            finalScore = finalScore,
            slashedByFiring = isFired,
            longevityPts = longevityPts,
            financePts = financePts,
            harmonyPts = harmonyPts,
            championshipPts = champPts
        )
    }

    fun successorLabel(archetypeId: String): String = when (archetypeId) {
        "mogul" -> "Media Mogul"
        "diplomat" -> "Labor Diplomat"
        "traditionalist" -> "Traditionalist Purist"
        else -> archetypeId.replaceFirstChar { it.uppercase() }
    }
}
