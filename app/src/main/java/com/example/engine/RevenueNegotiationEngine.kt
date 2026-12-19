package com.example.engine

import com.example.data.SatiricalBrandGenerator
import com.example.model.*
import kotlin.math.roundToInt
import kotlin.random.Random

object RevenueNegotiationEngine {

    /** Extended catalog ensuring all 4 Media & TV Rights slots are negotiable. */
    fun mediaCatalog(): List<BroadcastDeal> {
        val base = SportsConfig.broadcastCatalog
        val pacific = listOf(
            BroadcastDeal("b_pac_1", "pacificStreamingSlot", "PacificPrime Late Window", 18.0, 4, 3, 45, fanDelta = 2),
            BroadcastDeal("b_pac_2", "pacificStreamingSlot", "GlobalStream Midnight Showcase", 28.0, 8, 5, 62, fanDelta = -2)
        )
        return base + pacific
    }

    /**
     * Calculates negotiated broadcast deal terms from Contract Length (3/5/7 yrs)
     * and Flex/Exclusivity clause ("flexible" | "balanced" | "exclusive").
     */
    fun computeBroadcastOffer(
        base: BroadcastDeal,
        contractYears: Int,
        clauseMode: String
    ): BroadcastDeal {
        val lenMult = when (contractYears) {
            3 -> 0.94
            7 -> 1.16
            else -> 1.0
        }
        val clauseMult = when (clauseMode) {
            "flexible" -> 0.95
            "exclusive" -> 1.18
            else -> 1.0
        }
        val fanMod = when (contractYears) {
            3 -> 2
            7 -> -3
            else -> 0
        } + when (clauseMode) {
            "flexible" -> 4
            "exclusive" -> -5
            else -> 0
        }
        val adjustedPay = ((base.annualValueMillions * lenMult * clauseMult) * 10.0).roundToInt() / 10.0
        val adjustedHype = base.hypeBonus + (if (clauseMode == "exclusive") 3 else 0)
        return base.copy(
            annualValueMillions = adjustedPay,
            yearsRemaining = contractYears,
            hypeBonus = adjustedHype,
            fanDelta = base.fanDelta + fanMod
        )
    }

    fun unionDeltaForTerms(contractYears: Int, clauseMode: String): Int {
        val len = if (contractYears == 7) -3 else if (contractYears == 3) 2 else 0
        val cl = if (clauseMode == "exclusive") -4 else if (clauseMode == "flexible") 3 else 0
        return len + cl
    }

    fun applyNegotiatedBroadcast(
        state: LeagueState,
        deal: BroadcastDeal,
        contractYears: Int,
        clauseMode: String
    ): LeagueState {
        val negotiated = computeBroadcastOffer(deal, contractYears, clauseMode)
        val unionDelta = unionDeltaForTerms(contractYears, clauseMode)
        val capBoost = ((negotiated.annualValueMillions * 0.12) * 10.0).roundToInt() / 10.0
        val deals = state.broadcastDeals
        val updatedDeals = when (deal.slot) {
            "flagshipNetwork" -> deals.copy(flagshipNetwork = negotiated)
            "cablePackage" -> deals.copy(cablePackage = negotiated)
            "streamingExclusive" -> deals.copy(streamingExclusive = negotiated)
            "pacificStreamingSlot" -> deals.copy(pacificStreamingSlot = negotiated)
            else -> deals
        }
        val headline = "MEDIA DEAL (${contractYears}y ${clauseMode.uppercase()}): ${negotiated.partnerName} ($${negotiated.annualValueMillions}M/yr, +$${capBoost}M Cap)!"
        return state.copy(
            broadcastDeals = updatedDeals,
            salaryCap = ((state.salaryCap + capBoost) * 10.0).roundToInt() / 10.0,
            tvHype = (state.tvHype + negotiated.hypeBonus).coerceIn(0, 100),
            fanSentiment = (state.fanSentiment + negotiated.fanDelta).coerceIn(0, 100),
            unionHappiness = (state.unionHappiness + unionDelta).coerceIn(0, 100),
            bigMarketApproval = (state.bigMarketApproval + 3).coerceIn(0, 100),
            newsTicker = (listOf(NewsItem("n_med_${System.currentTimeMillis()}", state.year, state.week, "BUSINESS", headline)) + state.newsTicker).take(40)
        )
    }

    /** Computes counter-pitch odds (0..100) for a +15% sponsor bonus using sponsorTrust & tvHype. */
    fun counterPitchSuccessChance(state: LeagueState, deal: SponsorDeal): Int {
        val raw = (state.sponsorTrust * 0.55 + state.tvHype * 0.45).roundToInt()
        val penalty = if (deal.tier == "high") 10 else 0
        return (raw - penalty).coerceIn(15, 95)
    }

    data class CounterPitchResult(
        val nextState: LeagueState,
        val succeeded: Boolean,
        val message: String
    )

    fun attemptSponsorCounterPitch(
        state: LeagueState,
        deal: SponsorDeal,
        rng: Random = Random.Default
    ): CounterPitchResult {
        val chance = counterPitchSuccessChance(state, deal)
        val roll = rng.nextInt(1, 101)
        val succeeded = roll <= chance
        val finalPay = if (succeeded) {
            ((deal.annualValueMillions * 1.15) * 10.0).roundToInt() / 10.0
        } else {
            ((deal.annualValueMillions * 0.96) * 10.0).roundToInt() / 10.0
        }
        val signedDeal = deal.copy(annualValueMillions = finalPay, slashedByDemandFailure = false)
        val sp = state.leagueSponsors
        val updatedSponsors = when (deal.category) {
            "apparel" -> sp.copy(apparel = signedDeal)
            "beverage" -> sp.copy(beverage = signedDeal)
            "tech" -> sp.copy(tech = signedDeal)
            "betting" -> sp.copy(betting = signedDeal)
            else -> sp
        }
        val msg = if (succeeded) {
            "COUNTER-PITCH WON ($chance% odds)! ${deal.brandName} signed +15% bonus at $${finalPay}M/yr!"
        } else {
            "Counter-pitch cooled ($chance% odds). ${deal.brandName} signed at $${finalPay}M/yr (-3 Sponsor Trust)."
        }
        val next = state.copy(
            leagueSponsors = updatedSponsors,
            sponsorTrust = (state.sponsorTrust + if (succeeded) 2 else -3).coerceIn(0, 100),
            tvHype = (state.tvHype + if (succeeded) 2 else 0).coerceIn(0, 100),
            newsTicker = (listOf(NewsItem("n_sp_cp_${System.currentTimeMillis()}", state.year, state.week, "BUSINESS", msg)) + state.newsTicker).take(40)
        )
        return CounterPitchResult(next, succeeded, msg)
    }

    fun generateNamingBidsForTeam(team: Team, rng: Random = Random.Default): List<NamingRightsDeal> =
        SatiricalBrandGenerator.generateNamingRightsCatalog(team.city, rng)
}
