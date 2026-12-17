package com.example.data

import com.example.model.ActiveCrisis
import com.example.model.CrisisOption
import com.example.model.LeagueState
import com.example.model.SportsConfig
import kotlin.random.Random

object TalentRivalCrisisBuilders {

    fun evaluateTalentAndRivalCrises(state: LeagueState, rng: Random): ActiveCrisis? {
        if (state.activeCrisis != null) return null
        val regWeeks = SportsConfig.totalRegularWeeks(state.sport, state.alignment.byeWeeksPerTeam)

        // 1. Mid-Season All-Star Weekend Format Vote
        val allStarWeek = (regWeeks / 2).coerceAtLeast(3)
        if (state.week == allStarWeek && state.lastAllStarYear != state.year) {
            return ActiveCrisis(
                id = "crisis_allstar_${state.year}_${state.week}",
                type = "all_star_weekend",
                stage = 1,
                title = "ALL-STAR WEEKEND FORMAT VOTE",
                headline = "Select the mid-season All-Star Showcase format for ${state.year}!",
                description = "Broadcasters and the Union want a fresh mid-season tentpole event. Your vote sets the format and awards the All-Star MVP milestone.",
                severity = "WARNING",
                options = listOf(
                    CrisisOption(
                        id = "as_east_west",
                        label = "East vs. West Classic",
                        subtitle = "Traditional conference rivalry; +4 Fans, +4 Small Market, +3 TV Hype.",
                        fanDelta = 4,
                        smallMarketDelta = 4,
                        tvHypeDelta = 3,
                        specialEffect = "all_star_east_west"
                    ),
                    CrisisOption(
                        id = "as_usa_world",
                        label = "USA vs. World Showcase (+$4M TV)",
                        subtitle = "Global marketing tentpole; +8 TV Hype, +5 Big Market.",
                        cashDelta = 4.0,
                        tvHypeDelta = 8,
                        bigMarketDelta = 5,
                        fanDelta = 3,
                        specialEffect = "all_star_usa_world"
                    ),
                    CrisisOption(
                        id = "as_elam_target",
                        label = "Elam Target Score + $1M Bonus",
                        subtitle = "Untimed target-score finish with $1M charity/player purse; +9 Fans, +6 Union, +7 TV Hype.",
                        cashDelta = -1.0,
                        fanDelta = 9,
                        unionDelta = 6,
                        tvHypeDelta = 7,
                        sponsorDelta = 4,
                        specialEffect = "all_star_elam_target"
                    )
                )
            )
        }

        // 2. Rival League 1-Week Flight Risk Alert (morale < 40)
        if (state.rivalLeague.isActive) {
            val flightStar = state.players
                .filter {
                    !it.bannedForLife &&
                        it.id !in state.rivalLeague.poachedPlayers &&
                        it.rating >= 82 &&
                        (it.morale < 40 || it.flightRiskWeeks > 0)
                }
                .maxByOrNull { it.rating }

            if (flightStar != null) {
                val team = state.teams.find { it.id == flightStar.teamId }
                return ActiveCrisis(
                    id = "crisis_flight_${state.year}_${state.week}_${flightStar.id}",
                    type = "flight_risk_defection",
                    stage = 1,
                    title = "FLIGHT RISK ALERT: ${flightStar.name.uppercase()}",
                    headline = "${flightStar.name} (${team?.abbreviation ?: "PRO"} • Morale ${flightStar.morale}%) threatens defection to ${state.rivalLeague.name}!",
                    description = "With morale below 40%, ${flightStar.name} entered a 1-week Flight Risk window. Intervene now or lose ${flightStar.name} to the rival (+20 Rival Hype).",
                    severity = "CRITICAL",
                    affectedPlayerId = flightStar.id,
                    affectedTeamId = flightStar.teamId,
                    options = listOf(
                        CrisisOption(
                            id = "flight_retain_cash",
                            label = "Approve $10M Marketing & Role Intervention",
                            subtitle = "Resets ${flightStar.name}'s morale, clears Flight Risk, boosts Union.",
                            cashDelta = -10.0,
                            unionDelta = 6,
                            fanDelta = 4,
                            tvHypeDelta = 3,
                            specialEffect = "flight_risk_intervene"
                        ),
                        CrisisOption(
                            id = "flight_broker_reset",
                            label = "Broker Front-Office Mediation (-3 Owners)",
                            subtitle = "Saves cash and calms ${flightStar.name}'s grievance without a payout.",
                            smallMarketDelta = -3,
                            bigMarketDelta = -3,
                            unionDelta = 4,
                            specialEffect = "flight_risk_intervene"
                        ),
                        CrisisOption(
                            id = "flight_let_defect",
                            label = "Refuse Demands (Star Defects to Rival)",
                            subtitle = "${flightStar.name} jumps to ${state.rivalLeague.name}, surging Rival Hype +20!",
                            tvHypeDelta = -8,
                            fanDelta = -6,
                            unionDelta = -5,
                            specialEffect = "flight_risk_defect"
                        )
                    )
                )
            }
        }

        // 3. Periodic Rule Unification Vote (after MLB Dual-Circuit Truce)
        if (state.periodicRuleUnificationActive && state.week == 6 && state.seasonsCompleted % 2 == 1) {
            return ActiveCrisis(
                id = "crisis_unify_${state.year}",
                type = "rule_unification_vote",
                stage = 1,
                title = "PERIODIC RULE UNIFICATION VOTE",
                headline = "Dual-Circuit Joint Committee convenes to vote on unifying asymmetric conference rules!",
                description = "Under the Dual-Circuit Truce, owners & fans periodically vote whether to harmonize conference-specific rules across the entire league.",
                severity = "WARNING",
                options = listOf(
                    CrisisOption(
                        id = "unify_all_rules",
                        label = "Unify Rules Across All Conferences",
                        subtitle = "Standardizes play nationwide; +6 Purists/Sponsors, +4 TV Hype.",
                        sponsorDelta = 6,
                        tvHypeDelta = 4,
                        fanDelta = 3,
                        specialEffect = "unify_rules_yes"
                    ),
                    CrisisOption(
                        id = "keep_asymmetric",
                        label = "Preserve Asymmetric Conference Identity",
                        subtitle = "Keeps unique conference rules intact; +6 Big/Small Market pride.",
                        smallMarketDelta = 4,
                        bigMarketDelta = 4,
                        fanDelta = 4,
                        specialEffect = "unify_rules_no"
                    )
                )
            )
        }

        // 4. Coaching Event: Rule Loophole
        if (rng.nextFloat() < 0.055f) {
            val exploiter = state.teams.firstOrNull {
                it.headCoach.scheme in listOf("Pace & Space", "Grind-It-Out")
            } ?: state.teams.randomOrNull(rng)
            if (exploiter != null) {
                return ActiveCrisis(
                    id = "crisis_loophole_${state.year}_${state.week}_${exploiter.id}",
                    type = "rule_loophole",
                    stage = 1,
                    title = "COACHING RULE LOOPHOLE EXPLOITED",
                    headline = "Coach ${exploiter.headCoach.name} (${exploiter.abbreviation} • ${exploiter.headCoach.scheme}) breaks clock mechanics!",
                    description = "Rival GMs are furious after ${exploiter.city}'s staff exploited an unintended substitution/clock gray area to manufacture wins.",
                    severity = "WARNING",
                    affectedTeamId = exploiter.id,
                    options = listOf(
                        CrisisOption(
                            id = "ban_loophole_now",
                            label = "Issue Immediate Mid-Season Clarification",
                            subtitle = "Closes loophole today; restores integrity and Sponsor Trust.",
                            sponsorDelta = 6,
                            fanDelta = 4,
                            smallMarketDelta = 4,
                            bigMarketDelta = -3,
                            specialEffect = "rule_loophole_ban"
                        ),
                        CrisisOption(
                            id = "table_to_offseason",
                            label = "Allow Until Offseason Committee (+5 Hype)",
                            subtitle = "Drives viral debate & scoring buzz while irritating purists.",
                            tvHypeDelta = 6,
                            fanDelta = -4,
                            sponsorDelta = -3
                        ),
                        CrisisOption(
                            id = "codify_loophole",
                            label = "Codify Technique Into Official Rulebook",
                            subtitle = "Adopts Pace Clock / high-tempo standard permanently.",
                            tvHypeDelta = 5,
                            unionDelta = -4,
                            bigMarketDelta = 5,
                            specialEffect = "rule_loophole_codify"
                        )
                    )
                )
            }
        }

        // 5. Coaching Event: Coaching Scandal
        if (rng.nextFloat() < 0.05f) {
            val coachTeam = state.teams.firstOrNull {
                it.headCoach.scheme in listOf("Hardliner", "Player Developer")
            } ?: state.teams.randomOrNull(rng)
            if (coachTeam != null) {
                return ActiveCrisis(
                    id = "crisis_coach_scan_${state.year}_${state.week}_${coachTeam.id}",
                    type = "coaching_scandal",
                    stage = 1,
                    title = "COACHING STAFF SCANDAL: ${coachTeam.abbreviation}",
                    headline = "Whistleblowers accuse ${coachTeam.city} coach ${coachTeam.headCoach.name} (${coachTeam.headCoach.scheme}) of locker-room violations!",
                    description = "Leaked audio reveals harsh practice abuses and tampering allegations inside ${coachTeam.city}'s facility.",
                    severity = "CRITICAL",
                    affectedTeamId = coachTeam.id,
                    options = listOf(
                        CrisisOption(
                            id = "suspend_coach",
                            label = "Suspend Coach & Levy $4M Club Fine",
                            subtitle = "Replaces coach scheme cleanly and satisfies Union & Sponsors.",
                            cashDelta = 4.0,
                            unionDelta = 8,
                            sponsorDelta = 7,
                            fanDelta = 5,
                            bigMarketDelta = -4,
                            specialEffect = "coaching_scandal_suspend"
                        ),
                        CrisisOption(
                            id = "independent_audit",
                            label = "Launch $3M Independent Culture Audit",
                            subtitle = "Protects due process with moderate PR relief.",
                            cashDelta = -3.0,
                            unionDelta = 3,
                            sponsorDelta = 3,
                            specialEffect = "coaching_scandal_audit"
                        ),
                        CrisisOption(
                            id = "shield_coach",
                            label = "Back Ownership & Dismiss Allegations",
                            subtitle = "Owners appreciate loyalty, Union & Fans revolt.",
                            bigMarketDelta = 6,
                            smallMarketDelta = 4,
                            unionDelta = -10,
                            fanDelta = -9
                        )
                    )
                )
            }
        }

        return null
    }

    fun buildTankAThonCrisis(year: Int, wonderkidName: String, teamAbbr: String): ActiveCrisis {
        return ActiveCrisis(
            id = "crisis_tankathon_$year",
            type = "tankathon_lottery",
            stage = 1,
            title = "TANK-A-THON DRAFT LOTTERY VOTE",
            headline = "Generational Wonderkid $wonderkidName enters $year draft ($teamAbbr front-runner)!",
            description = "Clubs are blatantly resting healthy veterans to win the $wonderkidName sweepstakes (+15 Hype on every Wonderkid game). Set the Draft Lottery integrity rules.",
            severity = "WARNING",
            options = listOf(
                CrisisOption(
                    id = "tank_reform",
                    label = "Flatten Lottery Odds & Levy Anti-Tank Fines",
                    subtitle = "Strips guaranteed #1 from worst record; +7 Fans, +6 Sponsors, +4 Big Markets.",
                    fanDelta = 7,
                    sponsorDelta = 6,
                    bigMarketDelta = 4,
                    smallMarketDelta = -5,
                    tvHypeDelta = 5,
                    specialEffect = "tankathon_lottery_reform"
                ),
                CrisisOption(
                    id = "tank_traditional",
                    label = "Keep Traditional Worst-to-First Order",
                    subtitle = "Helps small markets rebuild fast; sparks fan outrage over tanking.",
                    smallMarketDelta = 8,
                    fanDelta = -7,
                    sponsorDelta = -4,
                    specialEffect = "tankathon_traditional"
                )
            )
        )
    }
}
