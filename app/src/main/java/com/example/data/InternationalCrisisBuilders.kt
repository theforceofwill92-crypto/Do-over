package com.example.data

import com.example.engine.PostseasonEngine
import com.example.model.ActiveCrisis
import com.example.model.CrisisOption
import com.example.model.LeagueState
import kotlin.random.Random

object InternationalCrisisBuilders {

    /**
     * Cross-Border Mini-Events for non-US clubs (country != "USA"):
     * - Currency Exchange Squeeze (payroll FX gap)
     * - Border Visa/Customs Delay
     */
    fun evaluateSeasonalInternationalCrisis(state: LeagueState, rng: Random): ActiveCrisis? {
        if (state.activeCrisis != null) return null
        val intlTeams = state.teams.filter { it.country != "USA" }
        if (intlTeams.isEmpty()) return null

        // 1. Currency Exchange Squeeze (approx 6% weekly chance when non-US teams are active)
        if (rng.nextFloat() < 0.06f) {
            val club = intlTeams.random(rng)
            val fxGap = ((club.payroll * 0.08).coerceIn(4.0, 12.0)).toInt()
            return ActiveCrisis(
                id = "crisis_fx_${state.year}_${state.week}_${club.id}",
                type = "currency_exchange_squeeze",
                stage = 1,
                title = "CURRENCY EXCHANGE SQUEEZE (${club.currencyZone})",
                headline = "${club.city} ${club.name} hit by $${fxGap}M USD/${club.currencyZone} payroll FX gap!",
                description = "Sharp ${club.currencyZone} depreciation inflated ${club.city}'s +8% non-US free-agent salary premium above local cap projections. Resolve the payroll gap before the Union files a grievance.",
                severity = "WARNING",
                affectedTeamId = club.id,
                options = listOf(
                    CrisisOption(
                        id = "fx_league_grant",
                        label = "Issue -$$fxGap M League FX Stabilization Grant",
                        subtitle = "Covers the payroll exchange gap cleanly; +5 Union, +4 Small Market.",
                        cashDelta = -fxGap.toDouble(),
                        unionDelta = 5,
                        smallMarketDelta = 4
                    ),
                    CrisisOption(
                        id = "fx_cap_exemption",
                        label = "Grant Temporary FX Cap Exemption (+5% Flex)",
                        subtitle = "Keeps club roster intact, annoys US Big Markets (-4 Big Market, +4 Union).",
                        bigMarketDelta = -4,
                        unionDelta = 4,
                        fanDelta = 2
                    ),
                    CrisisOption(
                        id = "fx_transfer_freeze",
                        label = "Enforce Hard USD Cap & Freeze Signings",
                        subtitle = "Protects owner parity (+4 Big Market), infuriates Union (-7 Union, -4 Fans).",
                        bigMarketDelta = 4,
                        unionDelta = -7,
                        fanDelta = -4
                    )
                )
            )
        }

        // 2. Border Visa / Customs Delay
        if (rng.nextFloat() < 0.055f) {
            val club = intlTeams.random(rng)
            return ActiveCrisis(
                id = "crisis_visa_${state.year}_${state.week}_${club.id}",
                type = "border_visa_delay",
                stage = 1,
                title = "BORDER VISA & CUSTOMS DELAY",
                headline = "${club.city} ${club.name} equipment & work permits detained at ${club.country} border!",
                description = "Cross-border customs clearance stalled key imports ahead of this week's slate. Expedite diplomatic charters or absorb travel fatigue.",
                severity = "WARNING",
                affectedTeamId = club.id,
                options = listOf(
                    CrisisOption(
                        id = "visa_charter",
                        label = "Fund -$5M Diplomatic Express Charter",
                        subtitle = "Clears gear & visas overnight with zero roster fatigue.",
                        cashDelta = -5.0,
                        unionDelta = 3,
                        fanDelta = 2,
                        tvHypeDelta = 2
                    ),
                    CrisisOption(
                        id = "visa_delay_tipoff",
                        label = "Push Back Broadcast Window (+4 Team Fatigue)",
                        subtitle = "Broadcast slot slips slightly; club carries +4 fatigue.",
                        tvHypeDelta = -3,
                        unionDelta = -3,
                        specialEffect = "border_delay_fatigue"
                    ),
                    CrisisOption(
                        id = "visa_short_handed",
                        label = "Play Short-Handed Under League Rules",
                        subtitle = "Saves cash & broadcast slot; upsets players and fans (-5 Union, -4 Fans).",
                        unionDelta = -5,
                        fanDelta = -4,
                        sponsorDelta = 2
                    )
                )
            )
        }

        return null
    }

    /**
     * Postseason showcase events:
     * 1. Global Broadcast Time-Zone Choice when World Bracket begins.
     * 2. Neutral-Site Super Bowl Host City, Halftime Show & Ad Auction at Finals week.
     */
    fun evaluatePostseasonShowcaseCrisis(
        state: LeagueState,
        regWeeks: Int,
        maxPlayoffWeek: Int
    ): ActiveCrisis? {
        if (state.activeCrisis != null) return null

        // Global Broadcast Time-Zone Choice at start of World Championship Bracket
        if (PostseasonEngine.isWorldBracketActive(state) &&
            state.week == regWeeks + 1 &&
            state.lastGlobalTimezoneYear != state.year
        ) {
            return ActiveCrisis(
                id = "crisis_world_tz_${state.year}",
                type = "global_broadcast_timezone",
                stage = 1,
                title = "GLOBAL BROADCAST TIME-ZONE CHOICE",
                headline = "Select the prime global broadcast window for the ${state.year} World Championship Bracket!",
                description = "North American and Overseas champions are colliding across continents. Pick a kickoff window balancing domestic ratings, overseas viewers, and player circadian rest.",
                severity = "WARNING",
                options = listOf(
                    CrisisOption(
                        id = "tz_na_prime",
                        label = "North America Prime (8 PM ET / 1 AM CET)",
                        subtitle = "Maximizes US TV ad rates (+$6M, +6 Big Market) at slight overseas fan cost.",
                        cashDelta = 6.0,
                        bigMarketDelta = 6,
                        tvHypeDelta = 6,
                        unionDelta = -3,
                        specialEffect = "global_tz:na_prime"
                    ),
                    CrisisOption(
                        id = "tz_atlantic_balanced",
                        label = "Atlantic Balanced (3 PM ET / 8 PM CET)",
                        subtitle = "Best two-continent viewership (+5 Fans, +5 TV Hype, +3 Sponsors).",
                        cashDelta = 3.0,
                        fanDelta = 5,
                        tvHypeDelta = 5,
                        sponsorDelta = 3,
                        specialEffect = "global_tz:atlantic_balanced"
                    ),
                    CrisisOption(
                        id = "tz_apac_dual",
                        label = "Asia-Pacific Morning Dual Stream (+$8M Global)",
                        subtitle = "Massive Tokyo/Sydney streaming surge (+$8M, +8 Hype, -3 NA Fans).",
                        cashDelta = 8.0,
                        tvHypeDelta = 8,
                        sponsorDelta = 5,
                        fanDelta = -3,
                        specialEffect = "global_tz:apac_dual"
                    )
                )
            )
        }

        // Neutral-Site Super Bowl Host City, Halftime Show & Ad Auction at Finals week
        if (PostseasonEngine.isNeutralSuperBowlFinals(state) &&
            state.week == maxPlayoffWeek &&
            state.lastFinalsAuctionYear != state.year
        ) {
            return ActiveCrisis(
                id = "crisis_sb_auction_${state.year}",
                type = "super_bowl_auction",
                stage = 1,
                title = "HOST CITY, HALFTIME & AD AUCTION",
                headline = "2-Week Bye fatigue reset complete! Pick Host City & Ad Auction package for the Finals.",
                description = "Both finalists enter at 0% fatigue. Choose the Neutral-Site Host City stadium bid, Halftime headliner, and 30-second Super Bowl ad reserve.",
                severity = "WARNING",
                options = listOf(
                    CrisisOption(
                        id = "sb_miami_mega",
                        label = "Miami Sun Dome + Mega Pop Halftime (+$18M)",
                        subtitle = "Record 30s ad auction ($18M), +10 TV Hype, +6 Sponsors, slight purist grumble.",
                        cashDelta = 18.0,
                        tvHypeDelta = 10,
                        sponsorDelta = 6,
                        bigMarketDelta = 5,
                        fanDelta = 4,
                        specialEffect = "finals_host:Miami"
                    ),
                    CrisisOption(
                        id = "sb_london_world",
                        label = "London Wembley Showcase + Global Stream (+$14M)",
                        subtitle = "Neutral transatlantic neutral-site spectacle (+$14M, +8 TV Hype, +6 Fans).",
                        cashDelta = 14.0,
                        tvHypeDelta = 8,
                        fanDelta = 6,
                        smallMarketDelta = 4,
                        sponsorDelta = 4,
                        specialEffect = "finals_host:London"
                    ),
                    CrisisOption(
                        id = "sb_new_orleans_classic",
                        label = "New Orleans Classic + Heritage Band (+$10M)",
                        subtitle = "Purist favorite venue; +8 Fans, +6 Small Market, +5 Union goodwill.",
                        cashDelta = 10.0,
                        fanDelta = 8,
                        smallMarketDelta = 6,
                        unionDelta = 5,
                        tvHypeDelta = 5,
                        specialEffect = "finals_host:New Orleans"
                    )
                )
            )
        }

        return null
    }
}
