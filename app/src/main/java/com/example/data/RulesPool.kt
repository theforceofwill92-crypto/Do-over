package com.example.data

import com.example.model.RuleProposal

object RulesPool {

    val generalRules: List<RuleProposal> = listOf(
        RuleProposal(
            id = "gen_pace_clock",
            title = "20-Second Pace Clock",
            description = "Speeds up broadcast windows; +4 TV Hype, +3 Fans, slight Union pushback.",
            scope = "general",
            tvHypeMod = 4,
            unionMod = -2,
            fanMod = 3,
            injuryRiskMod = 1.03,
            favoredPersonalities = listOf("Global Mogul", "Win-Now"),
            opposedPersonalities = listOf("Traditionalist")
        ),
        RuleProposal(
            id = "gen_hard_cap_floor",
            title = "Strict Parity Hard Cap",
            description = "Caps big-market spending to lift small-market parity; owners split.",
            scope = "general",
            tvHypeMod = 0,
            unionMod = -4,
            fanMod = 2,
            injuryRiskMod = 1.0,
            favoredPersonalities = listOf("Penny-Pincher", "Traditionalist"),
            opposedPersonalities = listOf("Global Mogul", "Win-Now")
        ),
        RuleProposal(
            id = "gen_load_safety",
            title = "Enhanced Load & Safety Mandate",
            description = "Cuts injury risk 25% and delights the Union; slight broadcast dip.",
            scope = "general",
            tvHypeMod = -2,
            unionMod = 5,
            fanMod = 1,
            injuryRiskMod = 0.75,
            favoredPersonalities = listOf("Penny-Pincher"),
            opposedPersonalities = listOf("Win-Now")
        ),
        RuleProposal(
            id = "gen_intl_bonus_cap",
            title = "Global Showcase Cap Exemption",
            description = "Rewards clubs touring overseas with +$8M cap flexibility and TV hype.",
            scope = "general",
            tvHypeMod = 5,
            unionMod = 2,
            fanMod = 2,
            injuryRiskMod = 1.04,
            favoredPersonalities = listOf("Global Mogul"),
            opposedPersonalities = listOf("Penny-Pincher", "Traditionalist")
        )
    )

    private val sportRulesBySport: Map<String, List<RuleProposal>> = mapOf(
        "football" to listOf(
            RuleProposal(
                id = "fb_4th_15_onside",
                title = "4th & 15 Onside Alternative",
                description = "Replace low-odds onside kicks with one 4th-and-15 scrimmage snap.",
                scope = "sport", sport = "football",
                tvHypeMod = 6, unionMod = 2, fanMod = 4, injuryRiskMod = 0.96,
                favoredPersonalities = listOf("Global Mogul", "Win-Now"),
                opposedPersonalities = listOf("Traditionalist")
            ),
            RuleProposal(
                id = "fb_ban_tush_push",
                title = "Ban Tush Push QB Sneak",
                description = "Prohibits teammates from pushing ball-carriers from behind on short yardage.",
                scope = "sport", sport = "football",
                tvHypeMod = 0, unionMod = 1, fanMod = -1, injuryRiskMod = 0.92,
                favoredPersonalities = listOf("Traditionalist", "Penny-Pincher"),
                opposedPersonalities = listOf("Win-Now")
            ),
            RuleProposal(
                id = "fb_booth_sky_judge",
                title = "Full-Time Booth Sky Judge",
                description = "Allows immediate overhead replay fixes on pass interference & targeting.",
                scope = "sport", sport = "football",
                tvHypeMod = 3, unionMod = 3, fanMod = 5, injuryRiskMod = 0.98,
                favoredPersonalities = listOf("Win-Now", "Global Mogul"),
                opposedPersonalities = listOf("Penny-Pincher")
            )
        ),
        "basketball" to listOf(
            RuleProposal(
                id = "bk_elam_ending",
                title = "Elam Target-Score Ending",
                description = "Final 4 minutes turn untimed with a guaranteed game-winning bucket.",
                scope = "sport", sport = "basketball",
                tvHypeMod = 6, unionMod = 1, fanMod = 5, injuryRiskMod = 0.98,
                favoredPersonalities = listOf("Global Mogul", "Win-Now"),
                opposedPersonalities = listOf("Traditionalist")
            ),
            RuleProposal(
                id = "bk_four_point_arc",
                title = "4-Point Deep Arc (28 ft)",
                description = "Adds a deep perimeter shot line to reward elite range shooters.",
                scope = "sport", sport = "basketball",
                tvHypeMod = 7, unionMod = 2, fanMod = 3, injuryRiskMod = 1.0,
                favoredPersonalities = listOf("Global Mogul"),
                opposedPersonalities = listOf("Traditionalist", "Penny-Pincher")
            ),
            RuleProposal(
                id = "bk_coach_challenge_2",
                title = "Unlimited Won Challenges",
                description = "Teams keep their challenge whenever an overturned call stands.",
                scope = "sport", sport = "basketball",
                tvHypeMod = 2, unionMod = 3, fanMod = 4, injuryRiskMod = 1.0,
                favoredPersonalities = listOf("Win-Now", "Traditionalist"),
                opposedPersonalities = listOf("Penny-Pincher")
            )
        ),
        "baseball" to listOf(
            RuleProposal(
                id = "bb_abs_strike_zone",
                title = "ABS Automated Strike Zone",
                description = "Uses Hawk-Eye ball-tracking for instant automated ball/strike calls.",
                scope = "sport", sport = "baseball",
                tvHypeMod = 4, unionMod = 2, fanMod = 5, injuryRiskMod = 1.0,
                favoredPersonalities = listOf("Global Mogul", "Win-Now"),
                opposedPersonalities = listOf("Traditionalist")
            ),
            RuleProposal(
                id = "bb_golden_at_bat",
                title = "Golden At-Bat Rule",
                description = "Each manager may summon their top slugger once per game regardless of order.",
                scope = "sport", sport = "baseball",
                tvHypeMod = 6, unionMod = 1, fanMod = 2, injuryRiskMod = 1.0,
                favoredPersonalities = listOf("Global Mogul", "Win-Now"),
                opposedPersonalities = listOf("Traditionalist")
            ),
            RuleProposal(
                id = "bb_six_man_rotation",
                title = "Mandatory 6-Man Rotation Window",
                description = "Gives starting pitchers extra rest days to prevent arm injuries.",
                scope = "sport", sport = "baseball",
                tvHypeMod = -1, unionMod = 5, fanMod = 1, injuryRiskMod = 0.85,
                favoredPersonalities = listOf("Penny-Pincher"),
                opposedPersonalities = listOf("Win-Now")
            )
        ),
        "hockey" to listOf(
            RuleProposal(
                id = "hk_10min_3on3",
                title = "10-Minute 3-on-3 Overtime",
                description = "Doubles wide-open sudden-death OT before resorting to a shootout.",
                scope = "sport", sport = "hockey",
                tvHypeMod = 5, unionMod = -1, fanMod = 6, injuryRiskMod = 1.04,
                favoredPersonalities = listOf("Win-Now", "Global Mogul"),
                opposedPersonalities = listOf("Penny-Pincher")
            ),
            RuleProposal(
                id = "hk_remove_trapezoid",
                title = "Remove Goalie Trapezoid",
                description = "Allows puck-handling goalies to roam behind the net freely again.",
                scope = "sport", sport = "hockey",
                tvHypeMod = 3, unionMod = 2, fanMod = 4, injuryRiskMod = 1.02,
                favoredPersonalities = listOf("Traditionalist", "Win-Now"),
                opposedPersonalities = listOf("Penny-Pincher")
            ),
            RuleProposal(
                id = "hk_three_point_win",
                title = "3-2-1 Regulation Points System",
                description = "Awards 3 points for regulation wins to eliminate late-game coasting.",
                scope = "sport", sport = "hockey",
                tvHypeMod = 4, unionMod = 1, fanMod = 4, injuryRiskMod = 1.02,
                favoredPersonalities = listOf("Global Mogul", "Traditionalist"),
                opposedPersonalities = listOf("Penny-Pincher")
            )
        ),
        "soccer" to listOf(
            RuleProposal(
                id = "sc_sin_bin_cards",
                title = "10-Minute Sin-Bin Cards",
                description = "Tactical fouls and dissent send players off for 10 minutes instead of immediate reds.",
                scope = "sport", sport = "soccer",
                tvHypeMod = 4, unionMod = 1, fanMod = 3, injuryRiskMod = 0.94,
                favoredPersonalities = listOf("Global Mogul", "Win-Now"),
                opposedPersonalities = listOf("Traditionalist")
            ),
            RuleProposal(
                id = "sc_stop_clock_60",
                title = "Stop-Clock at 60 Minutes",
                description = "Pauses the match clock on every stoppage to end time-wasting forever.",
                scope = "sport", sport = "soccer",
                tvHypeMod = 5, unionMod = -2, fanMod = 5, injuryRiskMod = 1.03,
                favoredPersonalities = listOf("Global Mogul", "Win-Now"),
                opposedPersonalities = listOf("Traditionalist")
            ),
            RuleProposal(
                id = "sc_kick_ins",
                title = "Optional Touchline Kick-Ins",
                description = "Speeds up restarts and creates set-piece drama from midfield.",
                scope = "sport", sport = "soccer",
                tvHypeMod = 3, unionMod = 1, fanMod = 2, injuryRiskMod = 1.0,
                favoredPersonalities = listOf("Win-Now"),
                opposedPersonalities = listOf("Traditionalist", "Penny-Pincher")
            )
        )
    )

    /**
     * Returns exactly 2 General Rules and 3 Sport-Specific Rules for the given sport.
     */
    fun getCommitteeSlate(sport: String): List<RuleProposal> {
        val sportList = sportRulesBySport[sport] ?: sportRulesBySport.getValue("football")
        return generalRules.take(2) + sportList.take(3)
    }
}
