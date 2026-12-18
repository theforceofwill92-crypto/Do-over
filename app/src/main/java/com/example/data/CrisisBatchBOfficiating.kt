package com.example.data

import com.example.data.CrisisBatchACommercial.encodeCtx
import com.example.data.CrisisBatchACommercial.parseCtx
import com.example.model.ActiveCrisis
import com.example.model.CrisisOption
import com.example.model.LeagueState

object CrisisBatchBOfficiating {

    fun buildBlownCallOverride(act: Int, state: LeagueState, ctxRaw: String): ActiveCrisis {
        val parsedPrev = parseCtx(ctxRaw)
        val game = parsedPrev["gameId"]?.let { gid -> state.schedule.find { it.id == gid } }
            ?: state.schedule.filter { it.played && it.boxScore != null }.lastOrNull()
        val team = state.teams.find { it.id == (parsedPrev["teamId"] ?: game?.homeId) } ?: state.teams.firstOrNull()
        val ctx = ctxRaw.ifBlank {
            encodeCtx(
                mapOf(
                    "teamId" to (team?.id ?: ""),
                    "city" to (team?.city ?: "Metro"),
                    "gameId" to (game?.id ?: "")
                )
            )
        }
        val city = parseCtx(ctx)["city"] ?: team?.city ?: "Metro"
        val gameId = parseCtx(ctx)["gameId"]?.takeIf { it.isNotBlank() }

        return when (act) {
            1 -> ActiveCrisis(
                id = "batchb_blown_${state.year}_${state.week}_1",
                type = "blown_call_override",
                eventKey = "blown_call_override",
                stage = 1,
                totalActs = 3,
                contextData = ctx,
                affectedTeamId = team?.id,
                affectedGameId = gameId,
                title = "HISTORIC BLOWN CALL",
                headline = "Act I: Official blows final-second call in $city, ruining a historic shutout/title berth!",
                description = "High-definition replays shown from six camera angles proved the official missed the call by a mile as the horn sounded. Millions of furious fans demand you use emergency executive authority to overturn the result inside the official box score.",
                severity = "CRITICAL",
                options = listOf(
                    CrisisOption(
                        id = "blown_exec_override",
                        label = "Issue Rare Executive Override & Flip Result",
                        subtitle = "Corrects the historic injustice for $city fans; sends shockwaves through rulebook purists.",
                        fanDelta = 10,
                        tvHypeDelta = 8,
                        sponsorDelta = -4,
                        unionDelta = 4,
                        specialEffect = "batchb_override_game",
                        nextAct = 2
                    ),
                    CrisisOption(
                        id = "blown_human_element",
                        label = "Uphold 'Human Element' Finality of the Box Score",
                        subtitle = "Protects league precedent against endless litigation; leaves $city supporters heartbroken.",
                        fanDelta = -10,
                        sponsorDelta = 4,
                        bigMarketDelta = 4,
                        specialEffect = "batchb_mark_blown_call",
                        nextAct = 2
                    )
                )
            )
            2 -> ActiveCrisis(
                id = "batchb_blown_${state.year}_${state.week}_2",
                type = "blown_call_override",
                eventKey = "blown_call_override",
                stage = 2,
                totalActs = 3,
                contextData = ctx,
                affectedTeamId = team?.id,
                affectedGameId = gameId,
                title = "REFEREES UNION WALKOUT THREAT",
                headline = "Act II: Referees Union threatens wildcat strike over executive second-guessing!",
                description = "The Officials Association issued a midnight ultimatum demanding immunity from commissioner reversals, while $city's head coach held a scorching 12-minute rant calling the crew 'incompetent on prime-time TV.'",
                severity = "EMERGENCY",
                options = listOf(
                    CrisisOption(
                        id = "blown_apologize_bench_crew",
                        label = "Issue Public Apology & Bench Crew 4 Weeks",
                        subtitle = "Shows accountability to fans and coaches; angers Ref Union leadership.",
                        fanDelta = 8,
                        unionDelta = 6,
                        sponsorDelta = 6,
                        tvHypeDelta = 2,
                        nextAct = 3
                    ),
                    CrisisOption(
                        id = "blown_back_refs_fine_coach",
                        label = "Back Ref Union & Fine Complaining Coach $250K",
                        subtitle = "Averts immediate referee walkout; fans blast perceived officiating cover-up.",
                        cashDelta = 0.25,
                        fanDelta = -8,
                        bigMarketDelta = -4,
                        sponsorDelta = 2,
                        nextAct = 3
                    )
                )
            )
            else -> ActiveCrisis(
                id = "batchb_blown_${state.year}_${state.week}_3",
                type = "blown_call_override",
                eventKey = "blown_call_override",
                stage = 3,
                totalActs = 3,
                contextData = ctx,
                affectedTeamId = team?.id,
                affectedGameId = gameId,
                title = "COACH CHALLENGE & SKY JUDGE",
                headline = "Act III: Modernize officiating or protect traditional whistle flow.",
                description = "Competition executives offer two paths forward before the postseason spotlight hits: real-time Sky Judge technology with expanded coach challenges, or keeping rulings strictly on the field.",
                severity = "WARNING",
                options = listOf(
                    CrisisOption(
                        id = "blown_sky_judge",
                        label = "Launch Coach Challenge & Sky Judge (-$6M)",
                        subtitle = "Activates Automated Replay & Sensor Tech; slashes future scandal & blown-call odds.",
                        cashDelta = -6.0,
                        fanDelta = 10,
                        sponsorDelta = 10,
                        tvHypeDelta = 4,
                        specialEffect = "batchb_central_replay"
                    ),
                    CrisisOption(
                        id = "blown_traditional_whistle",
                        label = "Keep Traditional On-Field Rulings Only",
                        subtitle = "Zero tech cost and faster broadcasts; hot-take radio keeps roaring after tight finishes.",
                        tvHypeDelta = 4,
                        fanDelta = -4,
                        sponsorDelta = -4
                    )
                )
            )
        }
    }

    fun buildReplacementRefs(act: Int, state: LeagueState, ctxRaw: String): ActiveCrisis {
        val parsedPrev = parseCtx(ctxRaw)
        val game = parsedPrev["gameId"]?.let { gid -> state.schedule.find { it.id == gid } }
            ?: state.schedule.filter { it.played && it.boxScore != null }.lastOrNull()
        val ctx = ctxRaw.ifBlank { encodeCtx(mapOf("gameId" to (game?.id ?: ""))) }
        val gameId = parseCtx(ctx)["gameId"]?.takeIf { it.isNotBlank() }

        return when (act) {
            1 -> ActiveCrisis(
                id = "batchb_repref_${state.year}_${state.week}_1",
                type = "replacement_refs",
                eventKey = "replacement_refs",
                stage = 1,
                totalActs = 3,
                contextData = ctx,
                affectedGameId = gameId,
                title = "REF UNION PENSION STRIKE",
                headline = "Act I: Veteran officials walk out; league forced to deploy amateur replacement crews!",
                description = "Contract talks with the Referees Association collapsed over pension guarantees at dawn. With national broadcasts locked in tonight, Division-III and retired collegiate crews are suiting up on short notice.",
                severity = "CRITICAL",
                options = listOf(
                    CrisisOption(
                        id = "repref_pension_bridge",
                        label = "Fund $12M Emergency Pension Bridge Immediately",
                        subtitle = "Resolves most union demands fast, though crews still miss tonight's slate.",
                        cashDelta = -12.0,
                        sponsorDelta = 6,
                        fanDelta = 4,
                        bigMarketDelta = -4,
                        nextAct = 2
                    ),
                    CrisisOption(
                        id = "repref_dig_in",
                        label = "Dig In & Deploy Replacement Refs Full-Time",
                        subtitle = "Saves $12M today; coaches and sportsbooks brace for chaotic officiating.",
                        bigMarketDelta = 6,
                        fanDelta = -6,
                        sponsorDelta = -6,
                        nextAct = 2
                    )
                )
            )
            2 -> ActiveCrisis(
                id = "batchb_repref_${state.year}_${state.week}_2",
                type = "replacement_refs",
                eventKey = "replacement_refs",
                stage = 2,
                totalActs = 3,
                contextData = ctx,
                affectedGameId = gameId,
                title = "PRIME-TIME FAIL MARY FIASCO",
                headline = "Act II: Replacement crew botches obvious prime-time ending on national TV!",
                description = "Two replacement officials signaled opposite calls on the deciding play of your biggest prime-time showcase, gifting a shocking upset that triggered 4 million angry social posts and a flagged box score.",
                severity = "EMERGENCY",
                options = listOf(
                    CrisisOption(
                        id = "repref_cave_union",
                        label = "End Strike Tonight: Cave to Ref Union Demands (-$16M)",
                        subtitle = "Restores veteran officials immediately before chaos undermines playoff credibility.",
                        cashDelta = -16.0,
                        fanDelta = 12,
                        sponsorDelta = 10,
                        unionDelta = 6,
                        specialEffect = "batchb_mark_replacement_ref",
                        nextAct = 3
                    ),
                    CrisisOption(
                        id = "repref_fine_critics",
                        label = "Fine Ripping Players & Weather Fan Outrage",
                        subtitle = "Holds the line on referee payroll, drags fan & sponsor trust downward.",
                        cashDelta = 1.0,
                        fanDelta = -14,
                        sponsorDelta = -12,
                        unionDelta = -10,
                        specialEffect = "batchb_mark_replacement_ref",
                        nextAct = 3
                    )
                )
            )
            else -> ActiveCrisis(
                id = "batchb_repref_${state.year}_${state.week}_3",
                type = "replacement_refs",
                eventKey = "replacement_refs",
                stage = 3,
                totalActs = 3,
                contextData = ctx,
                affectedGameId = gameId,
                title = "CENTRALIZED REPLAY COMMAND",
                headline = "Act III: Build permanent HQ officiating backstop to prevent another disaster.",
                description = "Broadcast networks demand a full-time replay command center in league headquarters so no rogue on-field error can ever hijack a marquee game again.",
                severity = "WARNING",
                options = listOf(
                    CrisisOption(
                        id = "repref_central_replay",
                        label = "Build Centralized Replay Command Center (-$8M)",
                        subtitle = "Activates Automated Replay & Sensor Tech permanently and restores advertiser confidence.",
                        cashDelta = -8.0,
                        sponsorDelta = 12,
                        fanDelta = 8,
                        tvHypeDelta = 4,
                        specialEffect = "batchb_central_replay"
                    ),
                    CrisisOption(
                        id = "repref_part_time",
                        label = "Keep Part-Time Seasonal Officiating Crews",
                        subtitle = "Avoids $8M capital buildout; leaves margin for human error in big spots.",
                        bigMarketDelta = 4,
                        sponsorDelta = -4
                    )
                )
            )
        }
    }

    fun buildLoadManagementStrike(act: Int, state: LeagueState, ctxRaw: String): ActiveCrisis {
        val star = parseCtx(ctxRaw)["playerId"]?.let { pid -> state.players.find { it.id == pid } }
            ?: state.players.filter { !it.bannedForLife }.maxByOrNull { it.rating }
        val team = state.teams.find { it.id == star?.teamId } ?: state.teams.firstOrNull()
        val ctx = ctxRaw.ifBlank {
            encodeCtx(mapOf("playerId" to (star?.id ?: ""), "playerName" to (star?.name ?: "MVP Star"), "teamId" to (team?.id ?: ""), "teamAbbr" to (team?.abbreviation ?: "PRO")))
        }
        val starName = parseCtx(ctx)["playerName"] ?: star?.name ?: "MVP Star"
        val abbr = parseCtx(ctx)["teamAbbr"] ?: team?.abbreviation ?: "PRO"

        return when (act) {
            1 -> ActiveCrisis(
                id = "batchb_load_${state.year}_${state.week}_1",
                type = "load_management_strike",
                eventKey = "load_management_strike",
                stage = 1,
                totalActs = 3,
                contextData = ctx,
                affectedPlayerId = star?.id,
                affectedTeamId = team?.id,
                title = "PRIME-TIME LOAD MANAGEMENT",
                headline = "Act I: Healthy $starName ($abbr) sits out flagship national TV showcase for 'Rest'!",
                description = "Families paid $450 a ticket and flagship broadcasters built a week of promos around $starName, only for $abbr to rule the healthy superstar out two hours before start time. Network executives are livid.",
                severity = "CRITICAL",
                options = listOf(
                    CrisisOption(
                        id = "load_fine_500k",
                        label = "Fine $abbr $500K & Mandate National-TV Availability",
                        subtitle = "Pleases TV partners and ticket holders; players bristle at workload interference.",
                        cashDelta = 0.5,
                        tvHypeDelta = 6,
                        fanDelta = 6,
                        unionDelta = -8,
                        nextAct = 2
                    ),
                    CrisisOption(
                        id = "load_respect_science",
                        label = "Defer to Team Sports-Science Load Protocol",
                        subtitle = "Protects player health & Union harmony; flagship TV ratings dip sharply.",
                        unionDelta = 8,
                        tvHypeDelta = -8,
                        fanDelta = -6,
                        sponsorDelta = -4,
                        nextAct = 2
                    )
                )
            )
            2 -> ActiveCrisis(
                id = "batchb_load_${state.year}_${state.week}_2",
                type = "load_management_strike",
                eventKey = "load_management_strike",
                stage = 2,
                totalActs = 3,
                contextData = ctx,
                affectedPlayerId = star?.id,
                affectedTeamId = team?.id,
                title = "PHANTOM INJURY REPORTS",
                headline = "Act II: Stars game the rulebook by listing vague 'General Soreness' on national dates!",
                description = "To dodge prime-time resting fines, multiple teams began filing dubious 'lower-body soreness' tags before showcase games while stars laughed courtside/sideline in designer coats.",
                severity = "WARNING",
                options = listOf(
                    CrisisOption(
                        id = "load_medical_spot_check",
                        label = "Deploy Independent League Medical Spot-Checks (-$4M)",
                        subtitle = "Audits suspicious scratches before national games; restores broadcaster & betting trust.",
                        cashDelta = -4.0,
                        sponsorDelta = 10,
                        tvHypeDelta = 6,
                        unionDelta = -10,
                        nextAct = 3
                    ),
                    CrisisOption(
                        id = "load_regional_rest",
                        label = "Allow Strategic Rest Only on Non-National Dates",
                        subtitle = "Pragmatic truce protecting flagship TV while giving stars scheduled breathers.",
                        unionDelta = 6,
                        tvHypeDelta = 4,
                        fanDelta = 2,
                        nextAct = 3
                    )
                )
            )
            else -> ActiveCrisis(
                id = "batchb_load_${state.year}_${state.week}_3",
                type = "load_management_strike",
                eventKey = "load_management_strike",
                stage = 3,
                totalActs = 3,
                contextData = ctx,
                affectedPlayerId = star?.id,
                affectedTeamId = team?.id,
                title = "65-GAME AWARD ELIGIBILITY VOTE",
                headline = "Act III: Tie MVP & All-League honors to playing time or keep unlimited rest.",
                description = "Owners and TV networks propose disqualifying players from MVP and end-of-season honors unless they play at least 65% of the schedule (65-Game Award Rule).",
                severity = "WARNING",
                options = listOf(
                    CrisisOption(
                        id = "load_65_game_rule",
                        label = "Enact 65-Game Minimum Award Eligibility Rule",
                        subtitle = "Incentivizes stars to suit up for fans & TV; boosts ratings and Sponsor Trust.",
                        fanDelta = 10,
                        tvHypeDelta = 8,
                        sponsorDelta = 8,
                        unionDelta = -8,
                        specialEffect = "batchb_award_65_rule"
                    ),
                    CrisisOption(
                        id = "load_unlimited_rest",
                        label = "Preserve Unlimited Load-Rest Autonomy",
                        subtitle = "Keeps Players Union thrilled and lowers late-season fatigue; TV partners grumble.",
                        unionDelta = 10,
                        tvHypeDelta = -6,
                        fanDelta = -4
                    )
                )
            )
        }
    }
}
