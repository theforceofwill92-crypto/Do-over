package com.example.data

import com.example.model.ActiveCrisis
import com.example.model.CrisisOption
import com.example.model.LeagueState
import kotlin.random.Random

object EconomyCrisisBuilders {

    /**
     * Evaluates Network Flex Demand (Weeks 10-16), Stadium Ultimatums (stadiumAge > 25),
     * Tier-3 Naming Rights Scandal (20% bankruptcy risk), Cable Carriage Blackout,
     * Catastrophe Claim (insurance-covered), and Uninsurable Superstar mini-event.
     */
    fun evaluateEconomyAndMediaCrisis(state: LeagueState, rng: Random): ActiveCrisis? {
        if (state.activeCrisis != null) return null

        // 1. Network Flex Demand (Weeks 10-16):
        // Trigger if any primeTime/streaming game in state.week has hypeScore < 45 AND a regional game has hypeScore > 75
        if (state.week in 10..16) {
            val weekGames = state.schedule.filter { it.week == state.week && !it.played && !it.canceledByLockout }
            val lowMarquee = weekGames.firstOrNull {
                it.broadcastSlot in listOf("primeTime", "streaming") && it.hypeScore < 45
            }
            val hotRegional = weekGames.firstOrNull {
                it.broadcastSlot == "regional" && it.hypeScore > 75
            }
            if (lowMarquee != null && hotRegional != null) {
                val hotHome = state.teams.find { it.id == hotRegional.homeId }
                val hotAway = state.teams.find { it.id == hotRegional.awayId }
                val lowHome = state.teams.find { it.id == lowMarquee.homeId }
                val lowAway = state.teams.find { it.id == lowMarquee.awayId }
                return ActiveCrisis(
                    id = "crisis_flex_${state.year}_${state.week}",
                    type = "network_flex_demand",
                    stage = 1,
                    title = "NETWORK FLEX DEMAND • WEEK ${state.week}",
                    headline = "TV partners demand flexing ${hotAway?.abbreviation ?: "AWY"} @ ${hotHome?.abbreviation ?: "HOM"} (Hype ${hotRegional.hypeScore}) to Prime Time!",
                    description = "Current marquee ${lowAway?.abbreviation ?: "AWY"} @ ${lowHome?.abbreviation ?: "HOM"} sits at ${lowMarquee.hypeScore} hype. Flexing delivers +$9M TV cash but adds +10 team fatigue and angers the Union.",
                    severity = "WARNING",
                    affectedGameId = hotRegional.id,
                    options = listOf(
                        CrisisOption(
                            id = "approve_flex",
                            label = "Approve Network Flex (+$9M TV Cash)",
                            subtitle = "Moves hot regional clash to Prime Time; flexed clubs take +10 Fatigue, -4 Union.",
                            cashDelta = 9.0,
                            unionDelta = -4,
                            tvHypeDelta = 7,
                            bigMarketDelta = 5,
                            specialEffect = "approve_flex:${hotRegional.id}:${lowMarquee.id}"
                        ),
                        CrisisOption(
                            id = "reject_flex",
                            label = "Reject Flex & Protect Schedule Integrity",
                            subtitle = "Saves player legs and Union goodwill; TV partners & big markets grumble.",
                            unionDelta = 4,
                            fanDelta = 3,
                            tvHypeDelta = -5,
                            bigMarketDelta = -4
                        )
                    )
                )
            }
        }

        // 2. Stadium Ultimatum when stadiumAge > 25
        val agingTeam = state.teams.firstOrNull { it.stadiumAge > 25 }
        if (agingTeam != null && rng.nextFloat() < 0.45f) {
            return ActiveCrisis(
                id = "crisis_stad_${state.year}_${state.week}_${agingTeam.id}",
                type = "stadium_ultimatum",
                stage = 1,
                title = "STADIUM ULTIMATUM: ${agingTeam.city.uppercase()}",
                headline = "${agingTeam.city} ${agingTeam.name}'s ${agingTeam.stadiumAge}-yr-old venue fails structural audit!",
                description = "Stadium condition is ${agingTeam.stadiumCondition}%. Ownership demands a new arena package or threatens to take the franchise to open relocation bidding.",
                severity = "CRITICAL",
                affectedTeamId = agingTeam.id,
                options = listOf(
                    CrisisOption(
                        id = "stadium_public",
                        label = "Approve Public Taxpayer Stadium Bond",
                        subtitle = "Owners thrilled with free venue; local taxpayers & fans furious.",
                        smallMarketDelta = 6,
                        bigMarketDelta = 6,
                        fanDelta = -9,
                        specialEffect = "stadium_public:${agingTeam.id}"
                    ),
                    CrisisOption(
                        id = "stadium_private",
                        label = "Mandate 100% Private Owner Financing",
                        subtitle = "Protects taxpayers and delights fans; owners push back hard.",
                        fanDelta = 8,
                        smallMarketDelta = -6,
                        bigMarketDelta = -6,
                        specialEffect = "stadium_private:${agingTeam.id}"
                    ),
                    CrisisOption(
                        id = "stadium_subsidy",
                        label = "Grant $18M League Infrastructure Subsidy",
                        subtitle = "Balanced bridge deal funded from league treasury.",
                        cashDelta = -18.0,
                        smallMarketDelta = 7,
                        bigMarketDelta = 7,
                        fanDelta = 5,
                        specialEffect = "stadium_subsidy:${agingTeam.id}"
                    ),
                    CrisisOption(
                        id = "stadium_relocate",
                        label = "Open Relocation Auction (+$22M Fee)",
                        subtitle = "Triggers relocation & rebrand editor for ${agingTeam.name}; hometown outraged.",
                        cashDelta = 22.0,
                        tvHypeDelta = 5,
                        fanDelta = -8,
                        bigMarketDelta = 4,
                        specialEffect = "stadium_relocation_auction:${agingTeam.id}"
                    )
                )
            )
        }

        // 3. Tier-3 Naming Rights Startup Bankruptcy Scandal (20% chance)
        val startupTeam = state.teams.firstOrNull { (it.namingRights?.bankruptcyScandalRisk ?: 0.0) >= 0.20 }
        if (startupTeam != null && rng.nextDouble() < 0.08) {
            val deal = startupTeam.namingRights!!
            return ActiveCrisis(
                id = "crisis_nr_${state.year}_${state.week}_${startupTeam.id}",
                type = "naming_rights_scandal",
                stage = 1,
                title = "NAMING RIGHTS BANKRUPTCY SCANDAL",
                headline = "${deal.sponsorName} collapses in fraud probe — ${startupTeam.city} signage stripped!",
                description = "Your Tier-3 high-pay naming rights partner defaulted overnight, embarrassing the league and leaving ${startupTeam.city} without stadium naming revenue.",
                severity = "CRITICAL",
                affectedTeamId = startupTeam.id,
                options = listOf(
                    CrisisOption(
                        id = "strip_and_refund",
                        label = "Strip Signage & Cover $6M Fan Make-Good",
                        subtitle = "Clears scandal cleanly and stabilizes Sponsor Trust.",
                        cashDelta = -6.0,
                        sponsorDelta = 6,
                        fanDelta = 4,
                        specialEffect = "clear_naming_rights:${startupTeam.id}"
                    ),
                    CrisisOption(
                        id = "absorb_loss",
                        label = "Absorb Default & Downgrade Venue to Civic Tier",
                        subtitle = "No cash spent, takes PR & Sponsor Trust hit.",
                        sponsorDelta = -10,
                        fanDelta = -7,
                        specialEffect = "civic_naming_fallback:${startupTeam.id}"
                    )
                )
            )
        }

        // 4. Cable Carriage Blackout (Metro TV Pools / RSNs)
        val blackoutTeam = state.teams.firstOrNull { it.metroPoolSplit || it.localTvModel == "Metro_Pool_Split" }
            ?: state.teams.firstOrNull { it.localTvModel == "RSN_Traditional" }
        if (blackoutTeam != null && rng.nextFloat() < 0.07f) {
            return ActiveCrisis(
                id = "crisis_blackout_${state.year}_${state.week}",
                type = "cable_blackout",
                stage = 1,
                title = "CABLE CARRIAGE BLACKOUT",
                headline = "Metro cable carrier darks out ${blackoutTeam.city} RSN over carriage fees!",
                description = "Millions of households in ${blackoutTeam.city} lost game feeds ahead of this week's slate. Resolve the metro TV dispute before fans revolt.",
                severity = "WARNING",
                affectedTeamId = blackoutTeam.id,
                options = listOf(
                    CrisisOption(
                        id = "subsidize_carriage",
                        label = "Subsidize Carriage Deal (-$7M)",
                        subtitle = "Restores cable feeds immediately; eligible for insurance claim if covered.",
                        cashDelta = -7.0,
                        fanDelta = 7,
                        bigMarketDelta = 4
                    ),
                    CrisisOption(
                        id = "force_dtc",
                        label = "Break RSN & Launch DTC Stream (-$10M)",
                        subtitle = "Modernizes local TV permanently and boosts TV Hype.",
                        cashDelta = -10.0,
                        fanDelta = 8,
                        tvHypeDelta = 6,
                        specialEffect = "team_dtc_tv"
                    ),
                    CrisisOption(
                        id = "ride_out_blackout",
                        label = "Wait Out Carrier Standoff",
                        subtitle = "No cash cost, sharp fan anger and ratings dip.",
                        fanDelta = -9,
                        tvHypeDelta = -6
                    )
                )
            )
        }

        // 5. Catastrophe Claim (automatically reimbursed by Standard 50% / Comprehensive 85% insurance!)
        if (rng.nextFloat() < 0.045f) {
            val hitTeam = state.teams.randomOrNull(rng)
            return ActiveCrisis(
                id = "crisis_cat_${state.year}_${state.week}",
                type = "catastrophe_claim",
                stage = 1,
                title = "CATASTROPHE CLAIM: ARENA EMERGENCY",
                headline = "Severe storm damages ${hitTeam?.city ?: "League"} venue & forces emergency relocation!",
                description = "Emergency repairs and game-day logistics require an immediate $24M outlay. Active League Insurance will automatically reimburse covered losses (Standard 50% / Comprehensive 85%, triggering a 3-yr +40% rate hike).",
                severity = "CRITICAL",
                affectedTeamId = hitTeam?.id,
                options = listOf(
                    CrisisOption(
                        id = "file_cat_claim",
                        label = "Pay $24M Emergency Relief & File Claim",
                        subtitle = "Insured leagues recover 50%–85% automatically.",
                        cashDelta = -24.0,
                        fanDelta = 6,
                        smallMarketDelta = 4,
                        bigMarketDelta = 4
                    ),
                    CrisisOption(
                        id = "barebones_patch",
                        label = "Defer Repairs & Play Through ($8M Patch)",
                        subtitle = "Lower upfront cost, hurts stadium condition & safety.",
                        cashDelta = -8.0,
                        fanDelta = -8,
                        unionDelta = -7
                    )
                )
            )
        }

        // 6. Uninsurable Superstar Mini-Event
        val fragileStar = state.players
            .filter { !it.bannedForLife && it.injuryWeeks == 0 && (it.isGenerational || it.rating >= 86) }
            .maxByOrNull { it.careerInjuries * 10 + it.rating }
        if (fragileStar != null && rng.nextFloat() < 0.06f) {
            val starTeam = state.teams.find { it.id == fragileStar.teamId }
            return ActiveCrisis(
                id = "crisis_unins_${state.year}_${state.week}_${fragileStar.id}",
                type = "uninsurable_superstar",
                stage = 1,
                title = "UNINSURABLE SUPERSTAR ALERT",
                headline = "Underwriters drop ${fragileStar.name} (${starTeam?.abbreviation ?: "PRO"}) due to injury risk!",
                description = "Carriers refuse to insure ${fragileStar.name}'s massive contract unless the League Office backs a high-risk bond or mandates load management.",
                severity = "WARNING",
                affectedPlayerId = fragileStar.id,
                affectedTeamId = fragileStar.teamId,
                options = listOf(
                    CrisisOption(
                        id = "post_risk_bond",
                        label = "Post $10M League Risk Bond",
                        subtitle = "Keeps ${fragileStar.name} on the floor; covered by League Insurance claim.",
                        cashDelta = -10.0,
                        unionDelta = 6,
                        fanDelta = 5,
                        tvHypeDelta = 5
                    ),
                    CrisisOption(
                        id = "mandate_load_mgmt",
                        label = "Mandate 2-Week Load Management Protocol",
                        subtitle = "Sits ${fragileStar.name} 2 weeks to satisfy underwriters; fans boo rest.",
                        unionDelta = 4,
                        fanDelta = -5,
                        tvHypeDelta = -4,
                        specialEffect = "load_manage_player"
                    ),
                    CrisisOption(
                        id = "play_uninsured",
                        label = "Waive Insurance & Clear Uninsured Play",
                        subtitle = "Saves cash now, angers Players Union over safety.",
                        unionDelta = -9,
                        bigMarketDelta = 4
                    )
                )
            )
        }

        return null
    }
}
