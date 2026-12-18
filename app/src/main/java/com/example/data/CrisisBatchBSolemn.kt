package com.example.data

import com.example.data.CrisisBatchACommercial.encodeCtx
import com.example.data.CrisisBatchACommercial.parseCtx
import com.example.model.ActiveCrisis
import com.example.model.CrisisOption
import com.example.model.LeagueState

object CrisisBatchBSolemn {

    fun buildDisasterDraft(act: Int, state: LeagueState, ctxRaw: String): ActiveCrisis {
        val team = parseCtx(ctxRaw)["teamId"]?.let { tid -> state.teams.find { it.id == tid } }
            ?: state.teams.lastOrNull()
            ?: state.teams.firstOrNull()
        val ctx = ctxRaw.ifBlank {
            encodeCtx(
                mapOf(
                    "teamId" to (team?.id ?: ""),
                    "city" to (team?.city ?: "Metro"),
                    "teamName" to (team?.name ?: "Club"),
                    "teamAbbr" to (team?.abbreviation ?: "PRO")
                )
            )
        }
        val parsed = parseCtx(ctx)
        val city = parsed["city"] ?: team?.city ?: "Metro"
        val name = parsed["teamName"] ?: team?.name ?: "Club"
        val abbr = parsed["teamAbbr"] ?: team?.abbreviation ?: "PRO"

        return when (act) {
            1 -> ActiveCrisis(
                id = "batchb_disaster_${state.year}_${state.week}_1",
                type = "disaster_draft",
                eventKey = "disaster_draft",
                stage = 1,
                totalActs = 3,
                contextData = ctx,
                affectedTeamId = team?.id,
                title = "SOLEMN PROTOCOL: LEAGUE TRAGEDY",
                headline = "Act I: Tragic travel incident strikes $city $name. All tabloid headlines are muted.",
                description = "A devastating offseason/road travel tragedy has left the $city $name organization and the entire sports world in mourning. Broadcast partners have suspended all commercial promos as owners, players, and fans stand united in grief.",
                severity = "EMERGENCY",
                options = listOf(
                    CrisisOption(
                        id = "disaster_pause_memorial",
                        label = "Order 1-Week League Pause & $15M Memorial Relief Fund",
                        subtitle = "Halts all games for solemn league-wide tributes and establishes perpetual family support.",
                        cashDelta = -15.0,
                        fanDelta = 10,
                        unionDelta = 12,
                        sponsorDelta = 8,
                        smallMarketDelta = 8,
                        bigMarketDelta = 8,
                        specialEffect = "batchb_solemn_tribute",
                        nextAct = 2
                    ),
                    CrisisOption(
                        id = "disaster_counseling_tribute",
                        label = "Launch League-Wide Memorial & $8M Crisis Counseling",
                        subtitle = "Mobilizes trauma counselors and charitable ribbon tributes across every city.",
                        cashDelta = -8.0,
                        fanDelta = 6,
                        unionDelta = 8,
                        sponsorDelta = 4,
                        specialEffect = "batchb_solemn_tribute",
                        nextAct = 2
                    )
                )
            )
            2 -> ActiveCrisis(
                id = "batchb_disaster_${state.year}_${state.week}_2",
                type = "disaster_draft",
                eventKey = "disaster_draft",
                stage = 2,
                totalActs = 3,
                contextData = ctx,
                affectedTeamId = team?.id,
                title = "DISASTER RESTOCKING DRAFT",
                headline = "Act II: Activate the Special Disaster Restocking Draft for $city ($abbr).",
                description = "Under the league's sacred emergency constitution, rival franchises may protect their core starters before $city selects from the remaining pool—strictly capped at 1 player lost per contributing franchise.",
                severity = "CRITICAL",
                options = listOf(
                    CrisisOption(
                        id = "disaster_run_restock_draft",
                        label = "Execute 1-Player-Cap Disaster Restocking Draft",
                        subtitle = "Each non-affected club contributes up to 1 unprotected player to rebuild $abbr's active roster.",
                        unionDelta = 8,
                        smallMarketDelta = 8,
                        bigMarketDelta = 6,
                        fanDelta = 6,
                        specialEffect = "batchb_disaster_restock",
                        nextAct = 3
                    ),
                    CrisisOption(
                        id = "disaster_free_agent_pool",
                        label = "Sign Emergency Free-Agent Replacement Cohort (-$6M)",
                        subtitle = "Leaves existing club rosters untouched while stocking $abbr from unsigned veterans.",
                        cashDelta = -6.0,
                        bigMarketDelta = 6,
                        unionDelta = 6,
                        nextAct = 3
                    )
                )
            )
            else -> ActiveCrisis(
                id = "batchb_disaster_${state.year}_${state.week}_3",
                type = "disaster_draft",
                eventKey = "disaster_draft",
                stage = 3,
                totalActs = 3,
                contextData = ctx,
                affectedTeamId = team?.id,
                title = "LONG-TERM RECOVERY GUARANTEE",
                headline = "Act III: Ensure $city $name can rebuild competitively with dignity.",
                description = "In its final solemn resolution, the Board votes on whether to award $city the automatic #1 overall selection in the upcoming Rookie Draft or grant a 5-year salary-cap recovery exception.",
                severity = "WARNING",
                options = listOf(
                    CrisisOption(
                        id = "disaster_auto_pick_one",
                        label = "Grant Automatic #1 Overall Pick to $abbr",
                        subtitle = "Guarantees $city lands the top franchise cornerstone in the next Rookie Draft.",
                        fanDelta = 8,
                        smallMarketDelta = 8,
                        unionDelta = 4,
                        specialEffect = "batchb_disaster_pick1"
                    ),
                    CrisisOption(
                        id = "disaster_cap_exception",
                        label = "Grant 5-Year Cap Recovery Exception (-$5M Grant)",
                        subtitle = "Gives $city expanded cap room without displacing lottery odds for other rebuilding teams.",
                        cashDelta = -5.0,
                        bigMarketDelta = 8,
                        smallMarketDelta = 6,
                        unionDelta = 6
                    )
                )
            )
        }
    }

    fun buildMedicalEmergency(act: Int, state: LeagueState, ctxRaw: String): ActiveCrisis {
        val star = parseCtx(ctxRaw)["playerId"]?.let { pid -> state.players.find { it.id == pid } }
            ?: state.players.filter { !it.bannedForLife }.maxByOrNull { it.rating }
        val team = state.teams.find { it.id == star?.teamId } ?: state.teams.firstOrNull()
        val game = parseCtx(ctxRaw)["gameId"]?.let { gid -> state.schedule.find { it.id == gid } }
            ?: state.schedule.filter { it.played && it.boxScore != null }.lastOrNull()
        val ctx = ctxRaw.ifBlank {
            encodeCtx(
                mapOf(
                    "playerId" to (star?.id ?: ""),
                    "playerName" to (star?.name ?: "Starter"),
                    "teamId" to (team?.id ?: ""),
                    "teamAbbr" to (team?.abbreviation ?: "PRO"),
                    "gameId" to (game?.id ?: "")
                )
            )
        }
        val parsed = parseCtx(ctx)
        val starName = parsed["playerName"] ?: star?.name ?: "Starter"
        val abbr = parsed["teamAbbr"] ?: team?.abbreviation ?: "PRO"
        val gameId = parsed["gameId"]?.takeIf { it.isNotBlank() }

        return when (act) {
            1 -> ActiveCrisis(
                id = "batchb_med_${state.year}_${state.week}_1",
                type = "medical_emergency",
                eventKey = "medical_emergency",
                stage = 1,
                totalActs = 3,
                contextData = ctx,
                affectedPlayerId = star?.id,
                affectedTeamId = team?.id,
                affectedGameId = gameId,
                title = "LIVE BROADCAST MEDICAL EMERGENCY",
                headline = "Act I: $starName ($abbr) suffers sudden on-field cardiac collapse during prime-time broadcast!",
                description = "A hushed stadium stood in silent prayer as paramedics administered CPR and an AED shock to $starName on national television. Tabloid commentary is muted immediately as captains and broadcasters await your order.",
                severity = "EMERGENCY",
                options = listOf(
                    CrisisOption(
                        id = "med_suspend_immediately",
                        label = "Suspend Game Immediately & Dispatch Medical Airlift (-$4M)",
                        subtitle = "Places player life and teammate trauma above broadcast schedules unconditionally.",
                        cashDelta = -4.0,
                        unionDelta = 14,
                        fanDelta = 10,
                        sponsorDelta = 8,
                        specialEffect = "batchb_solemn_tribute",
                        nextAct = 2
                    ),
                    CrisisOption(
                        id = "med_45min_captains",
                        label = "Pause 45 Minutes & Let Team Captains Decide",
                        subtitle = "Respects on-field leadership once ambulance clears, risks mixed reactions from players.",
                        unionDelta = -4,
                        fanDelta = -2,
                        specialEffect = "batchb_solemn_tribute",
                        nextAct = 2
                    )
                )
            )
            2 -> ActiveCrisis(
                id = "batchb_med_${state.year}_${state.week}_2",
                type = "medical_emergency",
                eventKey = "medical_emergency",
                stage = 2,
                totalActs = 3,
                contextData = ctx,
                affectedPlayerId = star?.id,
                affectedTeamId = team?.id,
                affectedGameId = gameId,
                title = "ICU VIGIL & COMPASSIONATE SCHEDULE",
                headline = "Act II: $starName is stabilized in ICU; teammates are emotionally shaken ahead of next game.",
                description = "Doctors report $starName is responsive in intensive care after emergency intervention, while broadcasters ask politely when $abbr will return to action.",
                severity = "CRITICAL",
                options = listOf(
                    CrisisOption(
                        id = "med_postpone_icu_wing",
                        label = "Postpone $abbr's Week & Fund Hospital ICU Wing (-$6M)",
                        subtitle = "Gives teammates emotional space to visit $starName and cements deep Union & fan respect.",
                        cashDelta = -6.0,
                        unionDelta = 12,
                        fanDelta = 10,
                        sponsorDelta = 8,
                        specialEffect = "load_manage_player",
                        nextAct = 3
                    ),
                    CrisisOption(
                        id = "med_resume_48h",
                        label = "Resume Slate in 48 Hours With Pregame Tribute",
                        subtitle = "Keeps TV schedule intact while honoring $starName on broadcasts.",
                        tvHypeDelta = 2,
                        unionDelta = -6,
                        fanDelta = -2,
                        specialEffect = "load_manage_player",
                        nextAct = 3
                    )
                )
            )
            else -> ActiveCrisis(
                id = "batchb_med_${state.year}_${state.week}_3",
                type = "medical_emergency",
                eventKey = "medical_emergency",
                stage = 3,
                totalActs = 3,
                contextData = ctx,
                affectedPlayerId = star?.id,
                affectedTeamId = team?.id,
                affectedGameId = gameId,
                title = "CARDIAC SAFETY MANDATE & TRIBUTE",
                headline = "Act III: Mandate league-wide cardiac screening & honor $starName.",
                description = "Doctors credited on-site AED readiness for saving $starName's life. Your final act can mandate advanced cardiac ECG screening across every team and permanently honor $starName's jersey number.",
                severity = "WARNING",
                options = listOf(
                    CrisisOption(
                        id = "med_cardiac_mandate",
                        label = "Mandate AED/ECG Screening (-$6M) & Retire $starName's Jersey",
                        subtitle = "Establishes universal cardiac emergency drills, cuts injury risk, and honors $starName forever.",
                        cashDelta = -6.0,
                        unionDelta = 12,
                        fanDelta = 10,
                        sponsorDelta = 10,
                        specialEffect = "batchb_cardiac_mandate"
                    ),
                    CrisisOption(
                        id = "med_voluntary_screening",
                        label = "Fund Voluntary Team Cardiac Screening Grants (-$2M)",
                        subtitle = "Improves emergency kits across clubs without mandatory pre-season ECG delays.",
                        cashDelta = -2.0,
                        unionDelta = 4,
                        sponsorDelta = 4
                    )
                )
            )
        }
    }
}
