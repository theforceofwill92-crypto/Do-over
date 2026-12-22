package com.example.engine

import com.example.data.WorldMarkets
import com.example.model.LeagueState
import com.example.model.MunicipalityBidOption
import com.example.model.NewsItem
import com.example.model.Team
import kotlin.math.roundToInt
import kotlin.random.Random

data class MayorNegotiationResult(
    val state: LeagueState,
    val approved: Boolean,
    val summary: String
)

/**
 * Powers the Venues & Relocation Hub:
 * - Stadium directory metadata & color health tiers
 * - Routine Refresh (-$4M, +15% cond) & Luxury Suite Mega-Expansion (-$15M, +20% gate/concession rev, +6 BM)
 * - Host Mayor public subsidy negotiations (20% / 50% / 80%)
 * - 3 Competing Relocation Bids, League G-4 Stadium Loan (-$18M), and Relocation Veto (+10 Fans / -18 Owner)
 */
object StadiumRelocationEngine {

    const val REFRESH_COST = 4.0
    const val LUXURY_EXPANSION_COST = 15.0
    const val G4_LOAN_COST = 18.0

    fun effectiveStadiumName(team: Team): String {
        if (team.stadiumName.isNotBlank()) return team.stadiumName
        val deal = team.namingRights?.sponsorName
        if (!deal.isNullOrBlank()) return "$deal Arena"
        return WorldMarkets.findByCity(team.city)?.stadiumName ?: "${team.city} Arena"
    }

    fun effectiveCapacity(team: Team, sport: String): Int {
        if (team.stadiumCapacity > 0) return team.stadiumCapacity
        val base = when (sport) {
            "football" -> 64000
            "soccer" -> 38000
            "baseball" -> 38000
            else -> 18500
        }
        val tierBonus = when (team.marketTier) {
            "big" -> (base * 0.2).toInt()
            "medium" -> (base * 0.08).toInt()
            else -> 0
        }
        return base + tierBonus + if (team.luxurySuiteBoost) 2200 else 0
    }

    fun healthTier(condition: Int): String = when {
        condition >= 75 -> "HEALTHY"
        condition >= 40 -> "AGING"
        else -> "RISK"
    }

    /** a) Routine Turf & Concourse Refresh (-$4M Cash, +15% stadiumCondition). */
    fun applyRoutineRefresh(state: LeagueState, teamId: String): LeagueState {
        if (state.leagueCash < REFRESH_COST) return state
        val target = state.teams.find { it.id == teamId } ?: return state
        val nextCond = (target.stadiumCondition + 15).coerceIn(0, 100)
        val updatedTeams = state.teams.map { t ->
            if (t.id == teamId) {
                t.copy(
                    stadiumCondition = nextCond,
                    stadiumStatus = if (nextCond >= 75 && t.stadiumStatus == "Aging") "Modern" else t.stadiumStatus
                )
            } else t
        }
        val news = NewsTickerHelper.prepend(
            state.newsTicker,
            NewsItem(
                id = "n_ref_${state.year}_${state.week}_$teamId",
                year = state.year,
                week = state.week,
                category = "general",
                headline = "VENUE REFRESH: ${effectiveStadiumName(target)} renovated (-$4M • $nextCond% condition).",
                targetType = "team",
                targetId = teamId
            )
        )
        return state.copy(
            teams = updatedTeams,
            leagueCash = ((state.leagueCash - REFRESH_COST) * 10.0).roundToInt() / 10.0,
            newsTicker = news
        )
    }

    /** b) Luxury Suite & LED Mega-Expansion (-$15M Cash, +20% gate/concession rev, +6 bigMarketApproval). */
    fun applyLuxuryExpansion(state: LeagueState, teamId: String): LeagueState {
        if (state.leagueCash < LUXURY_EXPANSION_COST) return state
        val target = state.teams.find { it.id == teamId } ?: return state
        val nextCond = (target.stadiumCondition + 8).coerceIn(0, 100)
        val updatedTeams = state.teams.map { t ->
            if (t.id == teamId) {
                t.copy(
                    luxurySuiteBoost = true,
                    stadiumCondition = nextCond,
                    stadiumCapacity = effectiveCapacity(t, state.sport) + 2200
                )
            } else t
        }
        val news = NewsTickerHelper.prepend(
            state.newsTicker,
            NewsItem(
                id = "n_lux_${state.year}_${state.week}_$teamId",
                year = state.year,
                week = state.week,
                category = "general",
                headline = "LUXURY UPGRADE: ${effectiveStadiumName(target)} adds Suites & LED ribbon (+20% gate rev, +6 Big Mkt).",
                targetType = "team",
                targetId = teamId
            )
        )
        return state.copy(
            teams = updatedTeams,
            leagueCash = ((state.leagueCash - LUXURY_EXPANSION_COST) * 10.0).roundToInt() / 10.0,
            bigMarketApproval = (state.bigMarketApproval + 6).coerceIn(0, 100),
            tvHype = (state.tvHype + 2).coerceIn(0, 100),
            newsTicker = news
        )
    }

    fun mayorApprovalOdds(subsidyPct: Int): Double = when (subsidyPct) {
        20 -> 0.85
        50 -> 0.55
        80 -> 0.25
        else -> 0.55
    }

    fun mayorFanDelta(subsidyPct: Int): Int = when (subsidyPct) {
        20 -> -4
        50 -> -10
        80 -> -16
        else -> -10
    }

    fun mayorOwnerDelta(subsidyPct: Int): Int = when (subsidyPct) {
        20 -> 4
        50 -> 8
        80 -> 12
        else -> 8
    }

    fun mayorLeagueCost(subsidyPct: Int): Double = when (subsidyPct) {
        20 -> 18.0
        50 -> 11.0
        80 -> 4.0
        else -> 11.0
    }

    /** Negotiates a brand-new $1.5B State-of-the-Art Stadium Project with the host city's mayor. */
    fun negotiateWithMayor(
        state: LeagueState,
        teamId: String,
        subsidyPct: Int,
        rng: Random = Random.Default
    ): MayorNegotiationResult {
        val target = state.teams.find { it.id == teamId }
            ?: return MayorNegotiationResult(state, false, "Team not found.")
        val odds = mayorApprovalOdds(subsidyPct)
        val fanDelta = mayorFanDelta(subsidyPct)
        val ownerDelta = mayorOwnerDelta(subsidyPct)
        val cost = mayorLeagueCost(subsidyPct)
        val approved = rng.nextDouble() < odds

        return if (approved) {
            val newStadiumName = "${target.city} Sovereign Dome"
            val updatedTeams = state.teams.map { t ->
                if (t.id == teamId) {
                    t.copy(
                        stadiumName = newStadiumName,
                        stadiumAge = 0,
                        stadiumCondition = 100,
                        stadiumStatus = "Modern",
                        sharedStadiumWithTeamId = null,
                        luxurySuiteBoost = true,
                        ownerGroup = t.ownerGroup.copy(
                            individualApproval = (t.ownerGroup.individualApproval + ownerDelta).coerceIn(5, 100)
                        )
                    )
                } else t
            }
            val news = NewsTickerHelper.prepend(
                state.newsTicker,
                NewsItem(
                    id = "n_newstad_${state.year}_${state.week}_$teamId",
                    year = state.year,
                    week = state.week,
                    category = "general",
                    headline = "NEW $1.5B STADIUM APPROVED: ${target.city} backs $subsidyPct% taxpayer deal for ${target.name}!",
                    targetType = "team",
                    targetId = teamId
                )
            )
            val updated = EndgameEngine.logDynastyMilestone(
                state.copy(
                    teams = updatedTeams,
                    leagueCash = ((state.leagueCash - cost) * 10.0).roundToInt() / 10.0,
                    fanSentiment = (state.fanSentiment + fanDelta).coerceIn(0, 100),
                    tvHype = (state.tvHype + 4).coerceIn(0, 100),
                    newsTicker = news
                ),
                "${state.year}: ${target.city} ${target.name} opened $newStadiumName ($subsidyPct% public funding)."
            )
            MayorNegotiationResult(
                state = updated,
                approved = true,
                summary = "Mayor approved the $subsidyPct% public subsidy! $newStadiumName breaks ground (+$ownerDelta Owner, $fanDelta Fans, -$${cost.toInt()}M)."
            )
        } else {
            val updatedTeams = state.teams.map { t ->
                if (t.id == teamId) {
                    t.copy(
                        ownerGroup = t.ownerGroup.copy(
                            individualApproval = (t.ownerGroup.individualApproval - 6).coerceIn(5, 100)
                        )
                    )
                } else t
            }
            val updated = state.copy(
                teams = updatedTeams,
                fanSentiment = (state.fanSentiment + (fanDelta / 2)).coerceIn(0, 100)
            )
            MayorNegotiationResult(
                state = updated,
                approved = false,
                summary = "City Council REJECTED the $subsidyPct% subsidy proposal. Open Relocation Bidding is now active!"
            )
        }
    }

    /** Generates 3 competing relocation bids from open global markets offering free public stadiums + cash incentives. */
    fun generateThreeRelocationBids(state: LeagueState, teamId: String, rng: Random = Random.Default): List<MunicipalityBidOption> {
        val takenCities = state.teams.map { it.city.lowercase() }.toSet()
        val openPool = state.openMarketPool.mapNotNull { WorldMarkets.findByCity(it) }
            .filter { it.city.lowercase() !in takenCities }
        val fallback = WorldMarkets.all132.filter { it.city.lowercase() !in takenCities }
        val source = (openPool + fallback).distinctBy { it.city }
        val picks = source.shuffled(rng).take(3)
        return picks.map { m ->
            val incentive = when (m.marketTier) {
                3 -> 28.0
                2 -> 19.0
                else -> 12.0
            }
            MunicipalityBidOption(
                city = m.city,
                abbr = m.abbr,
                country = m.country,
                continentBloc = m.continentBloc,
                marketTier = m.marketTierLabel(),
                stadiumName = m.stadiumName,
                cashIncentiveMillions = incentive,
                timeZoneBelt = m.timeZoneBelt,
                currencyZone = m.currencyZone
            )
        }
    }

    /** Approves relocation to one of the 3 bidding cities (free public stadium + cash incentive). */
    fun approveRelocation(state: LeagueState, teamId: String, option: MunicipalityBidOption): LeagueState {
        val oldTeam = state.teams.find { it.id == teamId } ?: return state
        val market = WorldMarkets.findByCity(option.city)
        val updatedTeams = state.teams.map { t ->
            if (t.id == teamId) {
                t.copy(
                    city = option.city,
                    abbreviation = option.abbr,
                    country = option.country,
                    continentBloc = option.continentBloc,
                    timeZoneBelt = option.timeZoneBelt,
                    currencyZone = option.currencyZone,
                    marketTier = option.marketTier,
                    stadiumName = option.stadiumName,
                    stadiumAge = 0,
                    stadiumCondition = 100,
                    stadiumStatus = "Modern",
                    sharedStadiumWithTeamId = null,
                    luxurySuiteBoost = true,
                    branding = if (market != null) WorldMarkets.toTeamBranding(market) else t.branding,
                    ownerGroup = t.ownerGroup.copy(
                        individualApproval = (t.ownerGroup.individualApproval + 14).coerceIn(5, 100)
                    )
                )
            } else t
        }
        val news = NewsTickerHelper.prepend(
            state.newsTicker,
            NewsItem(
                id = "n_mv_${state.year}_${state.week}_${option.abbr}",
                year = state.year,
                week = state.week,
                category = "general",
                headline = "FRANCHISE RELOCATED: ${oldTeam.city} ${oldTeam.name} move to ${option.city} (+$${option.cashIncentiveMillions.toInt()}M incentive)!",
                targetType = "team",
                targetId = teamId
            )
        )
        val nextCash = ((state.leagueCash + option.cashIncentiveMillions) * 10.0).roundToInt() / 10.0
        val next = state.copy(
            teams = updatedTeams,
            leagueCash = nextCash,
            peakCash = maxOf(state.peakCash, nextCash),
            fanSentiment = (state.fanSentiment - 8).coerceIn(0, 100),
            tvHype = (state.tvHype + 5).coerceIn(0, 100),
            openMarketPool = WorldMarkets.refreshOpenMarketPool(updatedTeams, Random(state.year.toLong() + option.city.hashCode())),
            newsTicker = news
        )
        return EndgameEngine.logDynastyMilestone(
            next,
            "${state.year}: ${oldTeam.city} ${oldTeam.name} relocated to ${option.city} (${option.stadiumName})."
        )
    }

    /** Brokers a League G-4 Stadium Loan (-$18M leagueCash) to keep the franchise in its home city. */
    fun brokerG4Loan(state: LeagueState, teamId: String): LeagueState {
        if (state.leagueCash < G4_LOAN_COST) return state
        val target = state.teams.find { it.id == teamId } ?: return state
        val updatedTeams = state.teams.map { t ->
            if (t.id == teamId) {
                t.copy(
                    stadiumName = "${t.city} Centennial Park",
                    stadiumAge = 0,
                    stadiumCondition = 100,
                    stadiumStatus = "Modern",
                    sharedStadiumWithTeamId = null,
                    ownerGroup = t.ownerGroup.copy(
                        individualApproval = (t.ownerGroup.individualApproval + 10).coerceIn(5, 100)
                    )
                )
            } else t
        }
        val news = NewsTickerHelper.prepend(
            state.newsTicker,
            NewsItem(
                id = "n_g4_${state.year}_${state.week}_$teamId",
                year = state.year,
                week = state.week,
                category = "general",
                headline = "G-4 STADIUM LOAN: League invests $18M to keep ${target.city} ${target.name} home!",
                targetType = "team",
                targetId = teamId
            )
        )
        return state.copy(
            teams = updatedTeams,
            leagueCash = ((state.leagueCash - G4_LOAN_COST) * 10.0).roundToInt() / 10.0,
            fanSentiment = (state.fanSentiment + 6).coerceIn(0, 100),
            newsTicker = news
        )
    }

    /** Vetoes relocation outright (+10 fanSentiment, -18 owner approval). */
    fun vetoRelocation(state: LeagueState, teamId: String): LeagueState {
        val target = state.teams.find { it.id == teamId } ?: return state
        val updatedTeams = state.teams.map { t ->
            if (t.id == teamId) {
                t.copy(
                    ownerGroup = t.ownerGroup.copy(
                        individualApproval = (t.ownerGroup.individualApproval - 18).coerceIn(5, 100)
                    )
                )
            } else t
        }
        val news = NewsTickerHelper.prepend(
            state.newsTicker,
            NewsItem(
                id = "n_veto_${state.year}_${state.week}_$teamId",
                year = state.year,
                week = state.week,
                category = "general",
                headline = "RELOCATION VETOED: Commissioner blocks ${target.city} ${target.name} from leaving (+10 Fans, -18 Owner).",
                targetType = "team",
                targetId = teamId
            )
        )
        return state.copy(
            teams = updatedTeams,
            fanSentiment = (state.fanSentiment + 10).coerceIn(0, 100),
            newsTicker = news
        )
    }
}
