package com.example.data

import com.example.data.CrisisBatchACommercial.encodeCtx
import com.example.data.CrisisBatchACommercial.parseCtx
import com.example.model.ActiveCrisis
import com.example.model.CrisisOption
import com.example.model.LeagueState
import kotlin.random.Random

object CrisisBatchAIntegrity {

    private val manipulationModes = listOf(
        "Prop-Bet Manipulation",
        "Point-Shaving",
        "Outright Game-Throwing",
        "Insider Injury/Interpreter Leak"
    )

    fun injectGamblingAnomaly(
        state: LeagueState,
        gameId: String?,
        playerId: String?,
        manipulation: String
    ): LeagueState {
        if (gameId == null) return state
        val suspect = state.players.find { it.id == playerId }
        val anomalyNote = when (manipulation) {
            "Prop-Bet Manipulation" -> "ANOMALY LOG: ${suspect?.name ?: "Starter"} pulled after 3 MIN, 0 PTS ('Illness') as 94% of late micro-bets hammered the Under."
            "Point-Shaving" -> "ANOMALY LOG: Suspicious Q4 spread blow — 4 consecutive late turnovers swung the closing -4.5 line in the final 90 seconds."
            "Outright Game-Throwing" -> "ANOMALY LOG: Unexplained late-game tactical collapse; ${suspect?.name ?: "Star"} posted 3 MIN, 0 PTS before bizarre benching while offshore money poured in."
            else -> "ANOMALY LOG: Encrypted interpreter/injury leak 11 minutes before tipoff moved the Vegas total by 6.5 points; ${suspect?.name ?: "Player"} sat with 3 MIN, 0 PTS."
        }
        val updatedSchedule = state.schedule.map { g ->
            if (g.id != gameId) g
            else {
                val box = g.boxScore
                val updatedBox = box?.let { b ->
                    val patchedStats = if (playerId != null) {
                        b.playerStats.map { st ->
                            if (st.playerId == playerId) {
                                st.copy(stat1 = 0, stat2 = 0, stat3 = 0, stat4 = 3, gameGrade = 2.1)
                            } else st
                        }
                    } else b.playerStats
                    val patchedSplits = if (manipulation == "Point-Shaving" && b.periodSplits.isNotEmpty()) {
                        b.periodSplits.dropLast(1) + b.periodSplits.last().copy(
                            label = "${b.periodSplits.last().label}*",
                            homeScore = (b.periodSplits.last().homeScore - 9).coerceAtLeast(0)
                        )
                    } else b.periodSplits
                    b.copy(
                        isScandalTagged = true,
                        scandalAnomalyNote = anomalyNote,
                        playerStats = patchedStats,
                        periodSplits = patchedSplits
                    )
                }
                g.copy(isFlaggedScandal = true, boxScore = updatedBox)
            }
        }
        return state.copy(schedule = updatedSchedule)
    }

    fun buildBrawlInStands(act: Int, state: LeagueState, ctxRaw: String): ActiveCrisis {
        val parsedPrev = parseCtx(ctxRaw)
        val star = parsedPrev["playerId"]?.let { pid -> state.players.find { it.id == pid } }
            ?: state.players.filter { !it.bannedForLife }.maxByOrNull { it.rating }
        val team = state.teams.find { it.id == star?.teamId } ?: state.teams.firstOrNull()
        val ctx = ctxRaw.ifBlank {
            encodeCtx(mapOf("playerId" to (star?.id ?: ""), "playerName" to (star?.name ?: "Star"), "teamId" to (team?.id ?: ""), "city" to (team?.city ?: "Metro")))
        }
        val starName = parseCtx(ctx)["playerName"] ?: star?.name ?: "Star"
        val city = parseCtx(ctx)["city"] ?: team?.city ?: "Metro"
        return when (act) {
            1 -> ActiveCrisis(
                id = "batcha_brawl_${state.year}_${state.week}_1",
                type = "brawl_in_stands",
                eventKey = "brawl_in_stands",
                stage = 1,
                totalActs = 3,
                contextData = ctx,
                affectedPlayerId = star?.id,
                affectedTeamId = team?.id,
                title = "BRAWL IN THE STANDS",
                headline = "Act I: Fan throws drink at $starName in $city, sparking live TV stand-clearing melee!",
                description = "With 4:12 left in the fourth quarter on national television, a front-row spectator hurled a full cup of beer onto $starName, triggering a chaotic 6-minute brawl in the lower bowl. Cable news loops the footage nonstop as families and blue-chip sponsors recoil.",
                severity = "EMERGENCY",
                options = listOf(
                    CrisisOption(
                        id = "brawl_season_ban",
                        label = "Hand $starName Season-Long Suspension",
                        subtitle = "Shock-and-awe discipline; calms sponsors, outrages the Players Union.",
                        sponsorDelta = 12,
                        fanDelta = 4,
                        unionDelta = -18,
                        tvHypeDelta = 6,
                        specialEffect = "suspend_player",
                        nextAct = 2
                    ),
                    CrisisOption(
                        id = "brawl_15_game",
                        label = "15-Game Suspension & Anger Counseling",
                        subtitle = "Balanced precedent that leaves neither hardliners nor the Union fully satisfied.",
                        sponsorDelta = 4,
                        unionDelta = -8,
                        fanDelta = 2,
                        specialEffect = "load_manage_player",
                        nextAct = 2
                    ),
                    CrisisOption(
                        id = "brawl_5_game_owner",
                        label = "5-Game Ban + $5M Security Fine on $city Owner",
                        subtitle = "Places blame squarely on arena security; protects player morale, infuriates owners.",
                        cashDelta = 5.0,
                        unionDelta = 6,
                        bigMarketDelta = -10,
                        smallMarketDelta = -6,
                        sponsorDelta = -4,
                        nextAct = 2
                    )
                )
            )
            2 -> ActiveCrisis(
                id = "batcha_brawl_${state.year}_${state.week}_2",
                type = "brawl_in_stands",
                eventKey = "brawl_in_stands",
                stage = 2,
                totalActs = 3,
                contextData = ctx,
                affectedPlayerId = star?.id,
                affectedTeamId = team?.id,
                title = "UNION APPEAL VS. MORALITY CLAUSE",
                headline = "Act II: Union demands reinstatement while Beverage Partner invokes morality clause!",
                description = "The Players Association filed an emergency federal appeal claiming fans provoked $starName without arena protection. Simultaneously, national sponsors gave your office 24 hours to prove the league isn't soft on spectator violence.",
                severity = "CRITICAL",
                options = listOf(
                    CrisisOption(
                        id = "brawl_stand_firm",
                        label = "Stand Firm & Reject Union Appeal",
                        subtitle = "Reassures sponsors and conservative fans, deepens labor hostility.",
                        sponsorDelta = 10,
                        unionDelta = -10,
                        fanDelta = 4,
                        nextAct = 3
                    ),
                    CrisisOption(
                        id = "brawl_arbitration",
                        label = "Send Case to Independent Arbitration (-$2M)",
                        subtitle = "De-escalates Union tensions while slightly disappointing hardline sponsors.",
                        cashDelta = -2.0,
                        unionDelta = 9,
                        sponsorDelta = -4,
                        nextAct = 3
                    ),
                    CrisisOption(
                        id = "brawl_sue_fans",
                        label = "Lifetime-Ban & Sue Instigating Spectators (-$3M)",
                        subtitle = "Unites players and fans against unruly spectators; expensive legal optics.",
                        cashDelta = -3.0,
                        unionDelta = 10,
                        fanDelta = 8,
                        sponsorDelta = 6,
                        nextAct = 3
                    )
                )
            )
            else -> ActiveCrisis(
                id = "batcha_brawl_${state.year}_${state.week}_3",
                type = "brawl_in_stands",
                eventKey = "brawl_in_stands",
                stage = 3,
                totalActs = 3,
                contextData = ctx,
                affectedPlayerId = star?.id,
                affectedTeamId = team?.id,
                title = "ARENA SAFETY MANDATE",
                headline = "Act III: Board votes on permanent fan-player barrier reforms.",
                description = "To close the book on the melee, governors demand a permanent league-wide protocol governing alcohol service and player entry into seating areas.",
                severity = "WARNING",
                options = listOf(
                    CrisisOption(
                        id = "brawl_alcohol_cutoff",
                        label = "Mandate Strict Arena Alcohol Cutoffs (-12% Concessions)",
                        subtitle = "Sharply reduces future fan incidents and boosts Sponsor Trust, trims venue receipts.",
                        sponsorDelta = 12,
                        fanDelta = 6,
                        bigMarketDelta = -6,
                        smallMarketDelta = -4,
                        specialEffect = "batcha_concessions_penalty"
                    ),
                    CrisisOption(
                        id = "brawl_1yr_bylaw",
                        label = "Pass Automatic 1-Year Ban for Entering Stands",
                        subtitle = "Zero cost to owner concessions; Union vows to fight it in CBA talks.",
                        sponsorDelta = 8,
                        bigMarketDelta = 6,
                        unionDelta = -12
                    )
                )
            )
        }
    }

    fun buildGamblingScandal(act: Int, state: LeagueState, ctxRaw: String, rng: Random): ActiveCrisis {
        val parsedPrev = parseCtx(ctxRaw)
        val star = parsedPrev["playerId"]?.let { pid -> state.players.find { it.id == pid } }
            ?: state.players.filter { !it.bannedForLife }.randomOrNull(rng)
        val manipulation = parsedPrev["manip"] ?: manipulationModes.random(rng)
        val game = parsedPrev["gameId"]?.let { gid -> state.schedule.find { it.id == gid } }
            ?: state.schedule.filter { it.played && it.boxScore != null }.lastOrNull()
        val team = state.teams.find { it.id == star?.teamId } ?: state.teams.firstOrNull()
        val ctx = ctxRaw.ifBlank {
            encodeCtx(
                mapOf(
                    "playerId" to (star?.id ?: ""),
                    "playerName" to (star?.name ?: "Starter"),
                    "teamId" to (team?.id ?: ""),
                    "teamAbbr" to (team?.abbreviation ?: "PRO"),
                    "gameId" to (game?.id ?: ""),
                    "manip" to manipulation
                )
            )
        }
        val parsed = parseCtx(ctx)
        val starName = parsed["playerName"] ?: star?.name ?: "Starter"
        val abbr = parsed["teamAbbr"] ?: team?.abbreviation ?: "PRO"
        val manip = parsed["manip"] ?: manipulation
        val gameId = parsed["gameId"]?.takeIf { it.isNotBlank() }

        return when (act) {
            1 -> ActiveCrisis(
                id = "batcha_gamble_${state.year}_${state.week}_1",
                type = "gambling_scandal",
                eventKey = "gambling_scandal",
                stage = 1,
                totalActs = 3,
                contextData = ctx,
                affectedPlayerId = star?.id,
                affectedTeamId = team?.id,
                affectedGameId = gameId,
                title = "INTEGRITY ALERT: ${manip.uppercase()}",
                headline = "Act I: $starName ($abbr) flagged by integrity monitors for $manip!",
                description = "Sportsbook surveillance flagged massive irregular wagers tied to $manip involving $starName ($abbr). Game telemetry from the flagged box score shows a suspicious anomaly (${if (manip == "Point-Shaving") "Q4 spread blow" else "3 MIN, 0 PTS Illness"}). Inspect the Box Score evidence before ruling.",
                severity = "EMERGENCY",
                options = listOf(
                    CrisisOption(
                        id = "gamble_fbi_audit",
                        label = "Immediate Suspension & Call FBI Integrity Audit (-$4M)",
                        subtitle = "Transparent nuclear option; protects Sponsor Trust, shocks TV broadcast partners.",
                        cashDelta = -4.0,
                        sponsorDelta = 10,
                        fanDelta = 6,
                        unionDelta = -10,
                        specialEffect = "load_manage_player",
                        nextAct = 2
                    ),
                    CrisisOption(
                        id = "gamble_quiet_probe",
                        label = "Launch Quiet Internal League Probe",
                        subtitle = "Contains media panic short-term, risks cover-up backlash if leaks surface.",
                        unionDelta = 4,
                        sponsorDelta = -8,
                        fanDelta = -6,
                        nextAct = 2
                    )
                )
            )
            2 -> ActiveCrisis(
                id = "batcha_gamble_${state.year}_${state.week}_2",
                type = "gambling_scandal",
                eventKey = "gambling_scandal",
                stage = 2,
                totalActs = 3,
                contextData = ctx,
                affectedPlayerId = star?.id,
                affectedTeamId = team?.id,
                affectedGameId = gameId,
                title = "THE INTEGRITY VERDICT",
                headline = "Act II: Federal subpoenas link encrypted messages to $starName's inner circle.",
                description = "Forensic investigators verified the $manip trail inside the flagged box score. Congress's oversight committee and your betting sponsor demand a definitive punishment on $starName today.",
                severity = "CRITICAL",
                options = listOf(
                    CrisisOption(
                        id = "gamble_lifetime_ban",
                        label = "Issue Lifetime Ban & HoF Disqualification",
                        subtitle = "Maximum integrity shield; permanent Union scar.",
                        sponsorDelta = 14,
                        fanDelta = 8,
                        unionDelta = -15,
                        specialEffect = "ban_player_for_life",
                        nextAct = 3
                    ),
                    CrisisOption(
                        id = "gamble_1yr_rehab",
                        label = "1-Year Ban & Mandatory Gambling Rehab",
                        subtitle = "Gives $starName a path back; critics blast perceived leniency.",
                        unionDelta = 4,
                        sponsorDelta = -8,
                        fanDelta = -6,
                        specialEffect = "suspend_player",
                        nextAct = 3
                    ),
                    CrisisOption(
                        id = "gamble_fall_guy",
                        label = "Accept 'Fall Guy / Victim' Narrative to Protect Star",
                        subtitle = "Keeps superstar on the field for TV ratings, ignites cynical fan outrage.",
                        tvHypeDelta = 6,
                        fanDelta = -14,
                        sponsorDelta = -12,
                        unionDelta = 6,
                        nextAct = 3
                    )
                )
            )
            else -> ActiveCrisis(
                id = "batcha_gamble_${state.year}_${state.week}_3",
                type = "gambling_scandal",
                eventKey = "gambling_scandal",
                stage = 3,
                totalActs = 3,
                contextData = ctx,
                affectedPlayerId = star?.id,
                affectedTeamId = team?.id,
                affectedGameId = gameId,
                title = "SPORTSBOOK GUARDRAILS VOTE",
                headline = "Act III: Prevent the next $manip scandal before playoffs.",
                description = "Lawmakers warn that unchecked prop betting invites manipulation. Choose how the league polices sportsbook partnerships moving forward.",
                severity = "CRITICAL",
                options = listOf(
                    CrisisOption(
                        id = "gamble_ban_props",
                        label = "Ban Player Prop Bets (-25% Betting Cash, -75% Fixing)",
                        subtitle = "Slashes betting partner payout 25%, cuts future gambling scandal odds by 75%.",
                        sponsorDelta = 14,
                        fanDelta = 12,
                        unionDelta = 4,
                        specialEffect = "batcha_ban_prop_bets"
                    ),
                    CrisisOption(
                        id = "gamble_device_audits",
                        label = "Mandatory Player Bank & Device Audits (-$5M)",
                        subtitle = "Preserves 100% sportsbook cash, sparks fierce Union privacy revolt.",
                        cashDelta = -5.0,
                        sponsorDelta = 8,
                        unionDelta = -16,
                        bigMarketDelta = 4
                    )
                )
            )
        }
    }
}
