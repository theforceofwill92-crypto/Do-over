package com.example.data

import com.example.data.CrisisBatchACommercial.encodeCtx
import com.example.data.CrisisBatchACommercial.parseCtx
import com.example.model.ActiveCrisis
import com.example.model.CrisisOption
import com.example.model.LeagueState

object CrisisBatchBSafety {

    fun buildExtendedNetting(act: Int, state: LeagueState, ctxRaw: String): ActiveCrisis {
        val team = parseCtx(ctxRaw)["teamId"]?.let { tid -> state.teams.find { it.id == tid } }
            ?: state.teams.firstOrNull()
        val hazard = when (state.sport) {
            "baseball" -> "108-mph screaming foul ball"
            "hockey" -> "deflected slap-shot puck soaring over the glass"
            "basketball" -> "260-pound forward crashing into floor-seat stanchions"
            "soccer" -> "wayward 70-mph clearance volley into the front row"
            else -> "full-speed sideline collision out of bounds"
        }
        val barrierName = when (state.sport) {
            "baseball" -> "extended protective netting"
            "hockey" -> "elevated tempered safety glass & upper netting"
            "basketball" -> "setback court-side padding & stanchion buffers"
            "soccer" -> "touchline perimeter safety barriers"
            else -> "sideline restraint buffers & press-box setbacks"
        }
        val ctx = ctxRaw.ifBlank {
            encodeCtx(mapOf("teamId" to (team?.id ?: ""), "city" to (team?.city ?: "Metro")))
        }
        val city = parseCtx(ctx)["city"] ?: team?.city ?: "Metro"
        return when (act) {
            1 -> ActiveCrisis(
                id = "batchb_netting_${state.year}_${state.week}_1",
                type = "extended_netting",
                eventKey = "extended_netting",
                stage = 1,
                totalActs = 3,
                contextData = ctx,
                affectedTeamId = team?.id,
                title = "SPECTATOR HOSPITALIZED ON LIVE TV",
                headline = "Act I: $hazard hospitalizes front-row fan in $city during prime-time broadcast!",
                description = "Play stopped for 19 agonizing minutes tonight in $city after a $hazard struck a young supporter in Row A. Network cameras caught distraught players kneeling nearby as paramedics rushed the tunnel, igniting a national safety uproar.",
                severity = "EMERGENCY",
                options = listOf(
                    CrisisOption(
                        id = "netting_medical_fund",
                        label = "Establish $3M Medical Fund & Safety Advisory",
                        subtitle = "Covers family hospital bills immediately and signals compassion to sponsors and fans.",
                        cashDelta = -3.0,
                        fanDelta = 10,
                        sponsorDelta = 6,
                        unionDelta = 4,
                        nextAct = 2
                    ),
                    CrisisOption(
                        id = "netting_ticket_waiver",
                        label = "Cite Ticket-Holder Assumption-of-Risk Clause",
                        subtitle = "Protects league treasury from immediate payout, sparks viral outrage across evening news.",
                        fanDelta = -14,
                        sponsorDelta = -10,
                        bigMarketDelta = 4,
                        nextAct = 2
                    )
                )
            )
            2 -> ActiveCrisis(
                id = "batchb_netting_${state.year}_${state.week}_2",
                type = "extended_netting",
                eventKey = "extended_netting",
                stage = 2,
                totalActs = 3,
                contextData = ctx,
                affectedTeamId = team?.id,
                title = "SIGHTLINES VS. RETROFIT COSTS",
                headline = "Act II: Luxury suite holders blast obscured views while small markets balk at $barrierName!",
                description = "Premium VIP buyers threaten not to renew $80K season boxes if heavy netting blocks sightlines, while small-market owners claim venue retrofits will gut their operating budgets before playoffs.",
                severity = "CRITICAL",
                options = listOf(
                    CrisisOption(
                        id = "netting_owner_paid",
                        label = "Mandate Owner-Paid $barrierName",
                        subtitle = "Zero treasury cost; small-market owners bristle at the unfunded mandate.",
                        fanDelta = 6,
                        sponsorDelta = 6,
                        smallMarketDelta = -10,
                        bigMarketDelta = -4,
                        nextAct = 3
                    ),
                    CrisisOption(
                        id = "netting_league_subsidy",
                        label = "Fund $15M League-Wide Venue Retrofit Subsidy",
                        subtitle = "Solves small-market cost objections cleanly while preserving top-tier sponsor trust.",
                        cashDelta = -15.0,
                        smallMarketDelta = 10,
                        bigMarketDelta = 4,
                        fanDelta = 6,
                        sponsorDelta = 6,
                        nextAct = 3
                    ),
                    CrisisOption(
                        id = "netting_invisible_mesh",
                        label = "Pilot Ultra-Thin Micro-Mesh Tech (-$6M)",
                        subtitle = "Near-invisible fiber keeps VIP sightlines clear and satisfies safety advocates.",
                        cashDelta = -6.0,
                        fanDelta = 8,
                        bigMarketDelta = 6,
                        sponsorDelta = 4,
                        specialEffect = "batchb_invisible_netting",
                        nextAct = 3
                    )
                )
            )
            else -> ActiveCrisis(
                id = "batchb_netting_${state.year}_${state.week}_3",
                type = "extended_netting",
                eventKey = "extended_netting",
                stage = 3,
                totalActs = 3,
                contextData = ctx,
                affectedTeamId = team?.id,
                title = "PERMANENT VENUE SAFETY CHARTER",
                headline = "Act III: Board votes on league-wide perimeter safety standards.",
                description = "Safety engineers have delivered their final report. One last vote will determine whether every arena and stadium adopts full end-to-end protection or a scaled-back zone compromise.",
                severity = "WARNING",
                options = listOf(
                    CrisisOption(
                        id = "netting_full_perimeter",
                        label = "Mandate Full End-to-End Perimeter Protection",
                        subtitle = "Eliminates future spectator liability; purists miss unobstructed front-row access.",
                        fanDelta = 6,
                        sponsorDelta = 10,
                        unionDelta = 4,
                        specialEffect = "batchb_invisible_netting"
                    ),
                    CrisisOption(
                        id = "netting_zones_only",
                        label = "Approve High-Velocity Danger Zones Only",
                        subtitle = "Balances VIP sightlines with targeted protection; leaves marginal risk in corners.",
                        bigMarketDelta = 6,
                        fanDelta = -2,
                        sponsorDelta = 2
                    )
                )
            )
        }
    }

    fun buildConcussionScienceArc(act: Int, state: LeagueState, ctxRaw: String): ActiveCrisis {
        val star = parseCtx(ctxRaw)["playerId"]?.let { pid -> state.players.find { it.id == pid } }
            ?: state.players.filter { !it.bannedForLife }.maxByOrNull { it.rating }
        val team = state.teams.find { it.id == star?.teamId } ?: state.teams.firstOrNull()
        val ctx = ctxRaw.ifBlank {
            encodeCtx(mapOf("playerId" to (star?.id ?: ""), "playerName" to (star?.name ?: "Franchise Star"), "teamId" to (team?.id ?: "")))
        }
        val starName = parseCtx(ctx)["playerName"] ?: star?.name ?: "Franchise Star"
        return when (act) {
            1 -> ActiveCrisis(
                id = "batchb_concuss_${state.year}_${state.week}_1",
                type = "concussion_science_arc",
                eventKey = "concussion_science_arc",
                stage = 1,
                totalActs = 3,
                contextData = ctx,
                affectedPlayerId = star?.id,
                affectedTeamId = team?.id,
                title = "CONCUSSION SCIENCE SPOTLIGHT",
                headline = "Act I: Peer-reviewed neuro study forces vote on independent spotters & blindside hit bans!",
                description = "A landmark medical journal investigation linked repeated unflagged head impacts in your league to long-term neurological decline. Player advocates and prime-time broadcast advertisers demand independent sideline spotters immediately.",
                severity = "CRITICAL",
                options = listOf(
                    CrisisOption(
                        id = "concuss_spotters_ban",
                        label = "Mandate Independent Spotters (-$5M) & Ban Blindside Hits",
                        subtitle = "Removes team-doctor bias and bans reckless hits; Union cheers while purists grumble.",
                        cashDelta = -5.0,
                        unionDelta = 12,
                        sponsorDelta = 8,
                        fanDelta = 4,
                        tvHypeDelta = -2,
                        nextAct = 2
                    ),
                    CrisisOption(
                        id = "concuss_team_doctors",
                        label = "Preserve Team-Doctor Discretion",
                        subtitle = "Keeps coaches and medical staffs in control; invites fierce medical-press criticism.",
                        bigMarketDelta = 5,
                        unionDelta = -12,
                        sponsorDelta = -8,
                        fanDelta = -6,
                        nextAct = 2
                    )
                )
            )
            2 -> ActiveCrisis(
                id = "batchb_concuss_${state.year}_${state.week}_2",
                type = "concussion_science_arc",
                eventKey = "concussion_science_arc",
                stage = 2,
                totalActs = 3,
                contextData = ctx,
                affectedPlayerId = star?.id,
                affectedTeamId = team?.id,
                title = "SHORT-REST REPEAT CONCUSSION",
                headline = "Act II: $starName suffers repeat head trauma on a short-rest showcase night!",
                description = "Cleared just days after a jarring collision, $starName stumbled visibly after routine contact on national television. Network ratings soared during the matchup, but medical experts are calling the league's clearance turnaround reckless.",
                severity = "EMERGENCY",
                options = listOf(
                    CrisisOption(
                        id = "concuss_14day_protocol",
                        label = "Enforce Mandatory 14-Day Neuro Clearance Protocol",
                        subtitle = "Shelves $starName for recovery; protects long-term health and sponsor credibility.",
                        unionDelta = 10,
                        sponsorDelta = 8,
                        fanDelta = 4,
                        tvHypeDelta = -4,
                        specialEffect = "load_manage_player",
                        nextAct = 3
                    ),
                    CrisisOption(
                        id = "concuss_fast_track",
                        label = "Allow Fast-Track 48-Hour Specialist Clearance",
                        subtitle = "Keeps $starName available for prime-time ratings, triggers Senate inquiry threats.",
                        tvHypeDelta = 6,
                        bigMarketDelta = 4,
                        unionDelta = -14,
                        sponsorDelta = -10,
                        fanDelta = -6,
                        nextAct = 3
                    )
                )
            )
            else -> ActiveCrisis(
                id = "batchb_concuss_${state.year}_${state.week}_3",
                type = "concussion_science_arc",
                eventKey = "concussion_science_arc",
                stage = 3,
                totalActs = 3,
                contextData = ctx,
                affectedPlayerId = star?.id,
                affectedTeamId = team?.id,
                title = "PRACTICE & HELMET TECH REFORM",
                headline = "Act III: Final vote on padded practice caps and next-gen protective gear.",
                description = "The Joint Medical Panel proposes subsidized impact-absorbing helmets and a hard cap on full-contact practices, projecting a 30% drop in league-wide injuries.",
                severity = "WARNING",
                options = listOf(
                    CrisisOption(
                        id = "concuss_helmet_tech",
                        label = "Fund Padded Practice Cap & Helmet Tech (-$8M, -30% Injuries)",
                        subtitle = "Permanently lowers injury rate by 30% across the league and wins Union & Sponsor trust.",
                        cashDelta = -8.0,
                        unionDelta = 12,
                        sponsorDelta = 10,
                        fanDelta = 6,
                        specialEffect = "batchb_concussion_protocol"
                    ),
                    CrisisOption(
                        id = "concuss_status_quo",
                        label = "Leave Contact Practices to Coaching Staffs",
                        subtitle = "Saves $8M in equipment grants; Hardliner coaches cheer, injury risk remains elevated.",
                        bigMarketDelta = 5,
                        unionDelta = -8,
                        sponsorDelta = -4
                    )
                )
            )
        }
    }

    fun buildBountygateScandal(act: Int, state: LeagueState, ctxRaw: String): ActiveCrisis {
        val team = parseCtx(ctxRaw)["teamId"]?.let { tid -> state.teams.find { it.id == tid } }
            ?: state.teams.firstOrNull()
        val star = parseCtx(ctxRaw)["playerId"]?.let { pid -> state.players.find { it.id == pid } }
            ?: state.players.filter { it.teamId == team?.id && !it.bannedForLife }.maxByOrNull { it.rating }
        val ctx = ctxRaw.ifBlank {
            encodeCtx(
                mapOf(
                    "teamId" to (team?.id ?: ""),
                    "teamName" to "${team?.city ?: "Metro"} ${team?.name ?: "Club"}",
                    "playerId" to (star?.id ?: ""),
                    "playerName" to (star?.name ?: "Team Captain")
                )
            )
        }
        val parsed = parseCtx(ctx)
        val teamLabel = parsed["teamName"] ?: "${team?.city ?: "Metro"} ${team?.name ?: "Club"}"
        val captainName = parsed["playerName"] ?: star?.name ?: "Team Captain"

        return when (act) {
            1 -> ActiveCrisis(
                id = "batchb_bounty_${state.year}_${state.week}_1",
                type = "bountygate_scandal",
                eventKey = "bountygate_scandal",
                stage = 1,
                totalActs = 3,
                contextData = ctx,
                affectedTeamId = team?.id,
                affectedPlayerId = star?.id,
                title = "BOUNTYGATE AUDIO LEAK",
                headline = "Act I: Leaked locker-room audio catches $teamLabel assistant offering cash-for-injury bonuses!",
                description = "A former video intern leaked explosive pregame audio where a $teamLabel defensive assistant promised $25,000 envelopes for 'cart-offs' targeting opposing superstars. Rival owners demand immediate blood.",
                severity = "EMERGENCY",
                options = listOf(
                    CrisisOption(
                        id = "bounty_forensic_audit",
                        label = "Freeze Coach & Launch Forensic Locker Audit (-$4M)",
                        subtitle = "Seizes team tablets and slush-fund ledgers immediately; spares no reputation.",
                        cashDelta = -4.0,
                        sponsorDelta = 10,
                        fanDelta = 6,
                        unionDelta = -4,
                        nextAct = 2
                    ),
                    CrisisOption(
                        id = "bounty_quiet_fine",
                        label = "Levy $2M Team Fine & Seal Audio Tapes",
                        subtitle = "Contains media bloodletting today, risks explosive cover-up backlash if feds subpoena.",
                        cashDelta = 2.0,
                        sponsorDelta = -10,
                        fanDelta = -10,
                        bigMarketDelta = 4,
                        nextAct = 2
                    )
                )
            )
            2 -> ActiveCrisis(
                id = "batchb_bounty_${state.year}_${state.week}_2",
                type = "bountygate_scandal",
                eventKey = "bountygate_scandal",
                stage = 2,
                totalActs = 3,
                contextData = ctx,
                affectedTeamId = team?.id,
                affectedPlayerId = star?.id,
                title = "UNION APPEAL VS. VICTIM LAWSUIT",
                headline = "Act II: Victimized stars sue while Union fights suspensions of $captainName!",
                description = "Investigators confirmed $captainName helped pool cash envelopes, but the Players Union claims the league lacks recorded proof of actual on-field intent—while injured opponents threaten a federal civil suit.",
                severity = "CRITICAL",
                options = listOf(
                    CrisisOption(
                        id = "bounty_ban_coach_suspend_cap",
                        label = "Lifetime Ban Coach & Suspend $captainName 8 Games",
                        subtitle = "Maximum deterrence; satisfies injured stars and sponsors while infuriating Union hardliners.",
                        sponsorDelta = 12,
                        fanDelta = 8,
                        unionDelta = -14,
                        specialEffect = "suspend_player",
                        nextAct = 3
                    ),
                    CrisisOption(
                        id = "bounty_plea_deal",
                        label = "Broker 4-Game Plea Deal & Coach 1-Year Suspension",
                        subtitle = "Avoids prolonged federal litigation with Union; purists call penalty too soft.",
                        unionDelta = 4,
                        sponsorDelta = -4,
                        fanDelta = -4,
                        specialEffect = "load_manage_player",
                        nextAct = 3
                    )
                )
            )
            else -> ActiveCrisis(
                id = "batchb_bounty_${state.year}_${state.week}_3",
                type = "bountygate_scandal",
                eventKey = "bountygate_scandal",
                stage = 3,
                totalActs = 3,
                contextData = ctx,
                affectedTeamId = team?.id,
                affectedPlayerId = star?.id,
                title = "ZERO-TOLERANCE INTEGRITY AUDIT",
                headline = "Act III: Finalize permanent anti-bounty enforcement across all clubhouses.",
                description = "The Competition Committee awaits your final directive to guarantee cash-for-injury pools can never return inside any locker room.",
                severity = "WARNING",
                options = listOf(
                    CrisisOption(
                        id = "bounty_zero_tolerance",
                        label = "Mandate Zero-Tolerance Audits & Player Safety Protocol",
                        subtitle = "Installs random clubhouse audits and automatic draft-pick forfeiture; boosts Sponsor Trust.",
                        sponsorDelta = 12,
                        fanDelta = 6,
                        unionDelta = -4,
                        specialEffect = "batcha_safety_rule"
                    ),
                    CrisisOption(
                        id = "bounty_hotline_only",
                        label = "Create Anonymous Whistleblower Hotline",
                        subtitle = "Preserves locker-room privacy and Union peace without intrusive sweeps.",
                        unionDelta = 8,
                        sponsorDelta = 2,
                        fanDelta = 2
                    )
                )
            )
        }
    }
}
