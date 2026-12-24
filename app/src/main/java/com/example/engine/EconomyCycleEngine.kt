package com.example.engine

import com.example.model.EconomyState
import com.example.model.LeagueState
import com.example.model.NewsItem
import kotlin.math.roundToInt
import kotlin.random.Random

data class LuxuryTaxSummary(
    val overCapClubs: Int,
    val recipientClubs: Int,
    val totalTaxPoolMillions: Double,
    val checkPerRecipientMillions: Double
)

/**
 * Dynamic league economy engine handling business cycles, inflation-driven cap shifts,
 * broadcast ad demand, and luxury tax pool redistribution.
 */
object EconomyCycleEngine {

    private fun round1(v: Double): Double = (v * 10.0).roundToInt() / 10.0

    fun cycleLabel(cycle: String): String = when (cycle) {
        "BOOM" -> "Media Boom"
        "CORD_CUTTING" -> "Cord-Cutting Squeeze"
        "RECESSION" -> "Market Correction"
        else -> "Steady Expansion"
    }

    fun liveLuxuryTaxSummary(state: LeagueState): LuxuryTaxSummary {
        val alerts = FreeAgencyMarketEngine.capOverview(state)
        val overCap = alerts.filter { it.delta > 0.0 }
        val recipients = alerts.filter { it.delta <= 0.0 }
        val taxPool = round1(
            overCap.sumOf { row ->
                val rate = if (row.status == "SECOND_APRON") 1.5 else 0.75
                row.delta * rate
            }
        )
        val perCheck = if (recipients.isNotEmpty()) round1((taxPool * 0.85) / recipients.size) else 0.0
        return LuxuryTaxSummary(
            overCapClubs = overCap.size,
            recipientClubs = recipients.size,
            totalTaxPoolMillions = taxPool,
            checkPerRecipientMillions = perCheck
        )
    }

    fun distributeLuxuryTax(state: LeagueState): LeagueState {
        val summary = liveLuxuryTaxSummary(state)
        if (summary.totalTaxPoolMillions <= 0.0 || state.economyState.lastRedistributionYear == state.year) {
            return state
        }
        val leagueCut = round1(summary.totalTaxPoolMillions * 0.15)
        val nextCash = round1(state.leagueCash + leagueCut)
        val smallBoost = if (summary.recipientClubs > 0 && summary.checkPerRecipientMillions >= 2.0) 5 else 3
        val bigHit = if (summary.overCapClubs >= 4) -3 else -1
        val note = "Distributed $${summary.totalTaxPoolMillions}M tax pool ($${summary.checkPerRecipientMillions}M/under-cap club, +$${leagueCut}M league fee)."

        return state.copy(
            leagueCash = nextCash,
            peakCash = maxOf(state.peakCash, nextCash),
            smallMarketApproval = (state.smallMarketApproval + smallBoost).coerceIn(0, 100),
            bigMarketApproval = (state.bigMarketApproval + bigHit).coerceIn(0, 100),
            economyState = state.economyState.copy(
                luxuryTaxPoolMillions = summary.totalTaxPoolMillions,
                lastRedistributionYear = state.year,
                lastRedistributionSummary = note
            ),
            newsTicker = NewsTickerHelper.prepend(
                state.newsTicker,
                NewsItem(
                    id = "n_tax_${state.year}_${state.week}",
                    year = state.year,
                    week = state.week,
                    category = "BUSINESS",
                    headline = "LUXURY TAX CHECKS: $note"
                )
            )
        )
    }

    fun rolloverSeason(
        state: LeagueState,
        nextYear: Int,
        rng: Random = Random.Default
    ): LeagueState {
        val taxDistributed = if (state.economyState.lastRedistributionYear != state.year) {
            distributeLuxuryTax(state)
        } else state

        val roll = rng.nextFloat()
        val nextCycle = when {
            roll < 0.24f -> "BOOM"
            roll < 0.62f -> "STEADY"
            roll < 0.84f -> "CORD_CUTTING"
            else -> "RECESSION"
        }
        val (inflation, capMult, adDemand, cashShift, hypeShift) = when (nextCycle) {
            "BOOM" -> Tuple5(4.8, 1.08, 118, 6.0, 5)
            "CORD_CUTTING" -> Tuple5(3.5, 1.01, 88, -2.5, -3)
            "RECESSION" -> Tuple5(1.6, 0.96, 78, -5.0, -4)
            else -> Tuple5(3.0, 1.03, 102, 1.5, 1)
        }
        val nextCap = round1((taxDistributed.salaryCap * capMult).coerceAtLeast(10.0))
        val nextCash = round1(taxDistributed.leagueCash + cashShift)
        val econ = EconomyState(
            cycle = nextCycle,
            inflationRatePct = inflation,
            capGrowthMultiplier = capMult,
            tvAdDemandIndex = adDemand,
            luxuryTaxPoolMillions = liveLuxuryTaxSummary(taxDistributed).totalTaxPoolMillions,
            lastRedistributionYear = taxDistributed.economyState.lastRedistributionYear,
            lastRedistributionSummary = taxDistributed.economyState.lastRedistributionSummary
        )
        val headline = "ECONOMY ${cycleLabel(nextCycle).uppercase()}: Cap ${if (capMult >= 1.0) "↑" else "↓"} to $${nextCap}M (Inflation ${inflation}%, Ad Index $adDemand)."
        return taxDistributed.copy(
            salaryCap = nextCap,
            peakSalaryCap = maxOf(taxDistributed.peakSalaryCap, nextCap),
            leagueCash = nextCash,
            peakCash = maxOf(taxDistributed.peakCash, nextCash),
            tvHype = (taxDistributed.tvHype + hypeShift).coerceIn(0, 100),
            economyState = econ,
            newsTicker = NewsTickerHelper.prepend(
                taxDistributed.newsTicker,
                NewsItem(
                    id = "n_econ_$nextYear",
                    year = nextYear,
                    week = 1,
                    category = "BUSINESS",
                    headline = headline
                )
            )
        )
    }

    private data class Tuple5<A, B, C, D, E>(val a: A, val b: B, val c: C, val d: D, val e: E)
}
