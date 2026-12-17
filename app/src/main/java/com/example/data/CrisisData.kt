package com.example.data

import com.example.model.ActiveCrisis
import com.example.model.CrisisOption
import com.example.model.LeagueState
import com.example.model.Player
import com.example.model.Team
import kotlin.random.Random

object CrisisData {

    fun evaluateWeeklyCrisis(state: LeagueState, rng: Random): ActiveCrisis? {
        // Single Active Modal Guard
        if (state.activeCrisis != null) return null

        // Check Economy, Media, Flex, Stadium & Insurance crises first
        EconomyCrisisBuilders.evaluateEconomyAndMediaCrisis(state, rng)?.let { return it }

        // Check Talent, All-Star, Coaching & Rival Flight-Risk crises
        TalentRivalCrisisBuilders.evaluateTalentAndRivalCrises(state, rng)?.let { return it }

        // Check Cross-Border non-US Currency Exchange Squeeze & Border Visa/Customs Delay events
        InternationalCrisisBuilders.evaluateSeasonalInternationalCrisis(state, rng)?.let { return it }

        // 1. Confidence Vote if Fan Sentiment < 10
        if (state.fanSentiment < 10) {
            return ActiveCrisis(
                id = "crisis_conf_${state.year}_${state.week}",
                type = "confidence_vote",
                stage = 1,
                title = "OWNERS CALL CONFIDENCE VOTE",
                headline = "Fan revolt sinks sentiment below 10%! Board convenes emergency vote.",
                description = "Empty arenas and sponsor panic have forced the Board of Governors to weigh your immediate removal. You have one emergency move to appease the owners.",
                severity = "EMERGENCY",
                options = listOf(
                    CrisisOption(
                        id = "rebate_tickets",
                        label = "Fund $18M Fan Ticket Rebate",
                        subtitle = "Drains league cash to buy back goodwill immediately.",
                        cashDelta = -18.0,
                        fanDelta = 22,
                        smallMarketDelta = 6,
                        bigMarketDelta = 4,
                        sponsorDelta = 8
                    ),
                    CrisisOption(
                        id = "revenue_concession",
                        label = "Slash League Office Overhead",
                        subtitle = "Hand owners TV surplus and freeze league fees.",
                        cashDelta = -10.0,
                        fanDelta = 15,
                        smallMarketDelta = 10,
                        bigMarketDelta = 10,
                        tvHypeDelta = -4
                    ),
                    CrisisOption(
                        id = "defy_board",
                        label = "Defy the Board in Press Conference",
                        subtitle = "High risk: if Fan Sentiment stays below 12, you will be fired.",
                        fanDelta = 3,
                        smallMarketDelta = -8,
                        bigMarketDelta = -8,
                        specialEffect = "confidence_gamble"
                    )
                )
            )
        }

        // 2. Fan Boycott Warning when fanSentiment < 25
        if (state.fanSentiment < 25 && rng.nextFloat() < 0.65f) {
            return ActiveCrisis(
                id = "crisis_boycott_${state.year}_${state.week}",
                type = "fan_boycott",
                stage = 1,
                title = "ORGANIZED FAN BOYCOTT",
                headline = "#EmptySeats movement spreads across major broadcasts!",
                description = "Fan Sentiment has collapsed to ${state.fanSentiment}%. TV ratings are sliding and sponsors are threatening clawbacks if this continues another week.",
                severity = "CRITICAL",
                options = listOf(
                    CrisisOption(
                        id = "town_hall",
                        label = "Host Fan Town Hall & Price Freeze",
                        subtitle = "Mandate $10M concession & ticket relief fund.",
                        cashDelta = -10.0,
                        fanDelta = 16,
                        bigMarketDelta = -4,
                        tvHypeDelta = 4
                    ),
                    CrisisOption(
                        id = "marquee_flex",
                        label = "Flex Marquee Rematches to Free TV",
                        subtitle = "Boosts viewership and hype at minor sponsor cost.",
                        fanDelta = 12,
                        tvHypeDelta = 8,
                        sponsorDelta = -3
                    )
                )
            )
        }

        // 3. Gambling Scandal (3x frequency multiplier when betting sponsor is active!)
        val bettingMult = if (state.leagueSponsors.betting != null) 3 else 1
        val defenseFactor = if (state.archetype == "traditionalist") 0.5 else 1.0
        val gamblingChance = 0.045 * bettingMult * defenseFactor
        if (rng.nextDouble() < gamblingChance) {
            val suspect = state.players.filter { !it.bannedForLife }.randomOrNull(rng)
            val flaggedGame = state.schedule.filter { it.played }.lastOrNull()
            if (suspect != null) {
                val team = state.teams.find { it.id == suspect.teamId }
                return ActiveCrisis(
                    id = "crisis_gamble_${state.year}_${state.week}",
                    type = "gambling_scandal",
                    stage = 1,
                    title = "INTEGRITY ALERT: GAMBLING RING",
                    headline = "${suspect.name} (${team?.abbreviation ?: "PRO"}) linked to suspicious prop bets!",
                    description = if (state.leagueSponsors.betting != null) {
                        "Your active sportsbook partnership (${state.leagueSponsors.betting.brandName}) flagged irregular wagering spikes on ${suspect.name}. Congress and media demand answers."
                    } else {
                        "Independent integrity monitors flagged abnormal betting patterns around ${suspect.name}."
                    },
                    severity = "CRITICAL",
                    affectedPlayerId = suspect.id,
                    affectedTeamId = suspect.teamId,
                    affectedGameId = flaggedGame?.id,
                    options = listOf(
                        CrisisOption(
                            id = "lifetime_ban",
                            label = "Issue Lifetime Ban & Flag Game",
                            subtitle = "Zero tolerance. Protects Sponsor Trust, angers the Union.",
                            sponsorDelta = 10,
                            fanDelta = 6,
                            unionDelta = -12,
                            tvHypeDelta = 4,
                            specialEffect = "ban_player_for_life"
                        ),
                        CrisisOption(
                            id = "quiet_suspension",
                            label = "8-Week Quiet Suspension & Rehab",
                            subtitle = "Keeps Union calm, hurts Sponsor Trust & Fan integrity.",
                            unionDelta = 4,
                            sponsorDelta = -10,
                            fanDelta = -8,
                            specialEffect = "suspend_player"
                        ),
                        CrisisOption(
                            id = "drop_betting_partner",
                            label = "Ban Player + Cancel Sportsbook Deal",
                            subtitle = "Maximum integrity reset, loses annual betting revenue.",
                            sponsorDelta = 16,
                            fanDelta = 12,
                            unionDelta = -8,
                            specialEffect = "ban_and_drop_betting"
                        )
                    )
                )
            }
        }

        // 4. League-Owned Franchise Conflict
        val ownedTeam = state.teams.firstOrNull { it.isLeagueOwned && it.conflictMeter >= 55 && !it.blindTrustActive }
        if (ownedTeam != null && rng.nextFloat() < 0.55f) {
            return ActiveCrisis(
                id = "crisis_owned_${state.year}_${state.week}",
                type = "league_owned_conflict",
                stage = 1,
                title = "CONFLICT OF INTEREST: ${ownedTeam.city.uppercase()}",
                headline = "Owners accuse League Office of favoring league-owned ${ownedTeam.name}!",
                description = "The league has operated ${ownedTeam.city} ${ownedTeam.name} for ${ownedTeam.weeksHeld} weeks (Conflict Meter: ${ownedTeam.conflictMeter}%). Rival owners allege favorable scheduling and officiating.",
                severity = "WARNING",
                affectedTeamId = ownedTeam.id,
                options = listOf(
                    CrisisOption(
                        id = "blind_trust",
                        label = "Place Franchise in Independent Blind Trust",
                        subtitle = "Costs $6M legal setup, neutralizes conflict permanently.",
                        cashDelta = -6.0,
                        smallMarketDelta = 8,
                        bigMarketDelta = 8,
                        specialEffect = "enable_blind_trust"
                    ),
                    CrisisOption(
                        id = "fire_sale",
                        label = "Force Immediate Discount Sale (+$22M)",
                        subtitle = "Quick cash infusion, depresses franchise valuations.",
                        cashDelta = 22.0,
                        bigMarketDelta = -6,
                        smallMarketDelta = 4,
                        specialEffect = "sell_league_team"
                    ),
                    CrisisOption(
                        id = "ignore_conflict",
                        label = "Reject Allegations & Keep Operating",
                        subtitle = "Saves cash now, worsens owner approval.",
                        smallMarketDelta = -8,
                        bigMarketDelta = -8,
                        fanDelta = -4
                    )
                )
            )
        }

        // 5. Rival League Poaching
        if (state.rivalLeague.isActive && rng.nextFloat() < 0.30f) {
            val targetStar = state.players
                .filter { !it.bannedForLife && it.rating >= 85 && it.id !in state.rivalLeague.poachedPlayers }
                .maxByOrNull { it.rating }
            if (targetStar != null) {
                return ActiveCrisis(
                    id = "crisis_rival_${state.year}_${state.week}",
                    type = "rival_poaching",
                    stage = 1,
                    title = "${state.rivalLeague.name.uppercase()} POACHING RAID",
                    headline = "Rival league offers ${targetStar.name} (${targetStar.rating} OVR) record equity stake!",
                    description = "${state.rivalLeague.name} has $${state.rivalLeague.capital.toInt()}M in war-chest capital and is trying to steal ${targetStar.name} mid-season.",
                    severity = "CRITICAL",
                    affectedPlayerId = targetStar.id,
                    options = listOf(
                        CrisisOption(
                            id = "match_retention",
                            label = "Approve $12M Marketing Retention Bonus",
                            subtitle = "Keeps ${targetStar.name} in the league and boosts TV Hype.",
                            cashDelta = -12.0,
                            unionDelta = 6,
                            tvHypeDelta = 6,
                            fanDelta = 4
                        ),
                        CrisisOption(
                            id = "blackball_threat",
                            label = "Threaten Lifetime Ban for Jumpers",
                            subtitle = "Deters defection, infuriates the Players Union.",
                            unionDelta = -14,
                            bigMarketDelta = 4,
                            fanDelta = -4
                        ),
                        CrisisOption(
                            id = "let_walk",
                            label = "Let ${targetStar.name} Walk to Rival",
                            subtitle = "Preserves cash, boosts Rival League hype and loses star power.",
                            tvHypeDelta = -8,
                            fanDelta = -6,
                            specialEffect = "rival_poach_player"
                        )
                    )
                )
            }
        }

        // 6. Regional / Local TV Collapse
        val rsnTeam = state.teams.firstOrNull { it.localTvModel == "RSN_Traditional" }
        if (rsnTeam != null && rng.nextFloat() < 0.08f) {
            return ActiveCrisis(
                id = "crisis_rsn_${state.year}_${state.week}",
                type = "tv_collapse",
                stage = 1,
                title = "REGIONAL SPORTS NETWORK BANKRUPTCY",
                headline = "${rsnTeam.city} local TV broadcaster misses rights payment!",
                description = "Cord-cutting has bankrupted the regional carrier for ${rsnTeam.city} ${rsnTeam.name}. Small-market owners fear a domino effect.",
                severity = "WARNING",
                affectedTeamId = rsnTeam.id,
                options = listOf(
                    CrisisOption(
                        id = "dtc_takeover",
                        label = "Launch League Direct-To-Consumer Stream",
                        subtitle = "Costs $9M tech rollout, modernizes broadcast & delights fans.",
                        cashDelta = -9.0,
                        smallMarketDelta = 8,
                        fanDelta = 7,
                        tvHypeDelta = 5,
                        specialEffect = "team_dtc_tv"
                    ),
                    CrisisOption(
                        id = "emergency_bailout",
                        label = "Advance $6M Bridge Loan to ${rsnTeam.abbreviation}",
                        subtitle = "Keeps status quo alive short-term.",
                        cashDelta = -6.0,
                        smallMarketDelta = 5,
                        bigMarketDelta = -3,
                        specialEffect = "team_pooled_tv"
                    )
                )
            )
        }

        // 7. Social Outrage / Rule & Officiating Controversy (when fanSentiment 30-45 or random)
        if ((state.fanSentiment in 26..42 && rng.nextFloat() < 0.35f) || rng.nextFloat() < 0.06f) {
            val recentGame = state.schedule.filter { it.played && !it.isPlayoff }.lastOrNull()
            val home = state.teams.find { it.id == recentGame?.homeId }
            val away = state.teams.find { it.id == recentGame?.awayId }
            val matchupText = if (home != null && away != null) "${away.abbreviation} vs ${home.abbreviation}" else "Prime-Time Marquee"
            return ActiveCrisis(
                id = "crisis_social_${state.year}_${state.week}",
                type = "rule_controversy",
                stage = 1,
                title = "SOCIAL OUTRAGE OVER OFFICIATING",
                headline = "Viral blown call in $matchupText sparks #FixTheLeague trend!",
                description = "Slow-motion replays show a decisive officiating error. Fans and analysts are demanding accountability before next week's slate.",
                severity = "WARNING",
                affectedGameId = recentGame?.id,
                options = listOf(
                    CrisisOption(
                        id = "public_apology",
                        label = "Issue Transparent Review & Suspend Crew",
                        subtitle = "Restores fan trust and flags game for rematch hype.",
                        fanDelta = 8,
                        sponsorDelta = 4,
                        tvHypeDelta = 5,
                        specialEffect = "flag_rematch_target"
                    ),
                    CrisisOption(
                        id = "fine_critics",
                        label = "Fine Coaches Who Criticized Refs (+$1.5M)",
                        subtitle = "Collects fine revenue, sparks backlash among fans & union.",
                        cashDelta = 1.5,
                        fanDelta = -7,
                        unionDelta = -5
                    )
                )
            )
        }

        // 8. Expansion & Generational Prospect Drama
        if (state.alignment.promisedExpansionCity == null && state.week in 5..12 && rng.nextFloat() < 0.07f) {
            val candidate = NamePools.expansionCandidates.firstOrNull { city ->
                state.teams.none { it.city.equals(city, ignoreCase = true) }
            } ?: "Las Vegas"
            return ActiveCrisis(
                id = "crisis_exp_${state.year}_${state.week}",
                type = "expansion_drama",
                stage = 1,
                title = "EXPANSION BID: $candidate".uppercase(),
                headline = "Billionaire ownership group in $candidate tables $40M expansion fee!",
                description = "A surging market wants an immediate franchise promise. Big Markets want the cash split; Small Markets worry about diluting TV shares.",
                severity = "WARNING",
                options = listOf(
                    CrisisOption(
                        id = "promise_expansion",
                        label = "Approve $candidate Expansion Roadmap (+$15M)",
                        subtitle = "Receive upfront deposit and lock in $candidate as next expansion city.",
                        cashDelta = 15.0,
                        bigMarketDelta = 6,
                        smallMarketDelta = -4,
                        tvHypeDelta = 7,
                        specialEffect = "promise_city:$candidate"
                    ),
                    CrisisOption(
                        id = "defer_expansion",
                        label = "Reject Bid to Protect Existing Shares",
                        subtitle = "Keeps Small Markets happy, misses immediate cash.",
                        smallMarketDelta = 7,
                        bigMarketDelta = -4,
                        tvHypeDelta = -2
                    )
                )
            )
        }

        return null
    }
}
