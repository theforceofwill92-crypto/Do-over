package com.example.data

import com.example.data.CrisisBatchACommercial.encodeCtx
import com.example.data.CrisisBatchACommercial.parseCtx
import com.example.model.ActiveCrisis
import com.example.model.CrisisOption
import com.example.model.LeagueState

object CrisisBatchBTalentRules {

    fun buildPartyYachtScandal(act: Int, state: LeagueState, ctxRaw: String): ActiveCrisis {
        val team = parseCtx(ctxRaw)["teamId"]?.let { tid -> state.teams.find { it.id == tid } }
            ?: state.teams.maxByOrNull { it.wins }
            ?: state.teams.firstOrNull()
        val star = parseCtx(ctxRaw)["playerId"]?.let { pid -> state.players.find { it.id == pid } }
            ?: state.players.filter { it.teamId == team?.id && !it.bannedForLife }.maxByOrNull { it.rating }
        val ctx = ctxRaw.ifBlank {
            encodeCtx(
                mapOf(
                    "teamId" to (team?.id ?: ""),
                    "teamAbbr" to (team?.abbreviation ?: "PRO"),
                    "city" to (team?.city ?: "Metro"),
                    "playerId" to (star?.id ?: ""),
                    "playerName" to (star?.name ?: "Star Captain")
                )
            )
        }
        val parsed = parseCtx(ctx)
        val abbr = parsed["teamAbbr"] ?: team?.abbreviation ?: "PRO"
        val city = parsed["city"] ?: team?.city ?: "Metro"
        val starName = parsed["playerName"] ?: star?.name ?: "Star Captain"

        return when (act) {
            1 -> ActiveCrisis(
                id = "batchb_yacht_${state.year}_${state.week}_1",
                type = "party_yacht_scandal",
                eventKey = "party_yacht_scandal",
                stage = 1,
                totalActs = 3,
                contextData = ctx,
                affectedTeamId = team?.id,
                affectedPlayerId = star?.id,
                title = "INFAMOUS BYE-WEEK YACHT TRIP",
                headline = "Act I: 8 $city contenders spotted on viral party yacht days before embarrassing collapse!",
                description = "Tabloid drones captured $starName and seven $abbr starters shirtless on a VIP party yacht during their bye week—and $abbr promptly laid an egg in a humiliating home blowout. Talk radio is apoplectic.",
                severity = "WARNING",
                options = listOf(
                    CrisisOption(
                        id = "yacht_suspend_2",
                        label = "Issue Conduct Fines & 2-Game Suspensions",
                        subtitle = "Satisfies furious sponsors and old-school fans; stars call it policing their off days.",
                        cashDelta = 1.5,
                        sponsorDelta = 6,
                        fanDelta = 4,
                        unionDelta = -10,
                        specialEffect = "load_manage_player",
                        nextAct = 2
                    ),
                    CrisisOption(
                        id = "yacht_laugh_off",
                        label = "Dismiss Controversy as Legal Bye-Week Bonding",
                        subtitle = "Protects player morale and generates massive viral podcast buzz; sponsors wince.",
                        unionDelta = 8,
                        tvHypeDelta = 6,
                        sponsorDelta = -8,
                        fanDelta = -4,
                        nextAct = 2
                    )
                )
            )
            2 -> ActiveCrisis(
                id = "batchb_yacht_${state.year}_${state.week}_2",
                type = "party_yacht_scandal",
                eventKey = "party_yacht_scandal",
                stage = 2,
                totalActs = 3,
                contextData = ctx,
                affectedTeamId = team?.id,
                affectedPlayerId = star?.id,
                title = "SPONSOR FREEZE ULTIMATUM",
                headline = "Act II: Blue-chip national partner threatens contract freeze over leaked yacht footage!",
                description = "More explicit video clips from the VIP deck hit social media overnight. Your top beverage and family-friendly sponsors have placed their marketing activation on hold awaiting a public accountability step.",
                severity = "CRITICAL",
                options = listOf(
                    CrisisOption(
                        id = "yacht_charity_tour",
                        label = "Mandate Apology Tour & $5M Youth Charity Match",
                        subtitle = "Calms corporate boardrooms and repairs community optics fast.",
                        cashDelta = -5.0,
                        sponsorDelta = 12,
                        fanDelta = 8,
                        unionDelta = -4,
                        nextAct = 3
                    ),
                    CrisisOption(
                        id = "yacht_defend_privacy",
                        label = "Defend Off-Duty Player Privacy Against Sponsors",
                        subtitle = "Cements massive locker-room loyalty; risks sponsor pullback.",
                        unionDelta = 10,
                        sponsorDelta = -12,
                        fanDelta = -2,
                        nextAct = 3
                    )
                )
            )
            else -> ActiveCrisis(
                id = "batchb_yacht_${state.year}_${state.week}_3",
                type = "party_yacht_scandal",
                eventKey = "party_yacht_scandal",
                stage = 3,
                totalActs = 3,
                contextData = ctx,
                affectedTeamId = team?.id,
                affectedPlayerId = star?.id,
                title = "PERSONAL CONDUCT POLICY VOTE",
                headline = "Act III: Codify strict off-field conduct rules or preserve player autonomy.",
                description = "Owners want broad Commissioner authority to punish embarrassing viral incidents, while the Union insists off-duty legal conduct is none of the league's business.",
                severity = "WARNING",
                options = listOf(
                    CrisisOption(
                        id = "yacht_strict_conduct",
                        label = "Enact Strict League Personal Conduct Policy",
                        subtitle = "Protects brand sponsors for years; triggers friction with Players Association.",
                        sponsorDelta = 12,
                        bigMarketDelta = 4,
                        smallMarketDelta = 4,
                        unionDelta = -12
                    ),
                    CrisisOption(
                        id = "yacht_union_autonomy",
                        label = "Preserve Union Off-Duty Privacy Shield",
                        subtitle = "Keeps labor peace intact ahead of next CBA; puts PR risk on individual clubs.",
                        unionDelta = 12,
                        sponsorDelta = -6,
                        tvHypeDelta = 4
                    )
                )
            )
        }
    }

    fun buildSuperteamTampering(act: Int, state: LeagueState, ctxRaw: String): ActiveCrisis {
        val bigTeam = parseCtx(ctxRaw)["teamId"]?.let { tid -> state.teams.find { it.id == tid } }
            ?: state.teams.filter { it.marketTier == "big" }.randomOrNull()
            ?: state.teams.firstOrNull()
        val ctx = ctxRaw.ifBlank {
            encodeCtx(
                mapOf(
                    "teamId" to (bigTeam?.id ?: ""),
                    "city" to (bigTeam?.city ?: "Metro"),
                    "teamAbbr" to (bigTeam?.abbreviation ?: "MET")
                )
            )
        }
        val city = parseCtx(ctx)["city"] ?: bigTeam?.city ?: "Metro"
        val abbr = parseCtx(ctx)["teamAbbr"] ?: bigTeam?.abbreviation ?: "MET"

        return when (act) {
            1 -> ActiveCrisis(
                id = "batchb_tamper_${state.year}_${state.week}_1",
                type = "superteam_tampering",
                eventKey = "superteam_tampering",
                stage = 1,
                totalActs = 3,
                contextData = ctx,
                affectedTeamId = bigTeam?.id,
                title = "LIVE TV SUPERTEAM COLLUSION",
                headline = "Act I: 3 superstars announce coordinated pay cuts on TV special to join $city ($abbr)!",
                description = "In a glossy 1-hour prime-time special, three All-League superstars declared they are taking steep below-market discounts to stack $abbr's roster—amid whispers of off-book real-estate and media side deals.",
                severity = "CRITICAL",
                options = listOf(
                    CrisisOption(
                        id = "tamper_void_perks",
                        label = "Launch Tampering Probe & Void Off-Book Perks (-$3M)",
                        subtitle = "Defends small-market competitive parity; outrages $city powerhouse ownership.",
                        cashDelta = -3.0,
                        smallMarketDelta = 12,
                        bigMarketDelta = -12,
                        sponsorDelta = 6,
                        nextAct = 2
                    ),
                    CrisisOption(
                        id = "tamper_bless_ratings",
                        label = "Bless Legal Pay Cuts as a Ratings Juggernaut",
                        subtitle = "Superteam fever spikes national TV hype; 18 small-market owners scream collusion.",
                        tvHypeDelta = 12,
                        bigMarketDelta = 10,
                        smallMarketDelta = -16,
                        unionDelta = 6,
                        nextAct = 2
                    )
                )
            )
            2 -> ActiveCrisis(
                id = "batchb_tamper_${state.year}_${state.week}_2",
                type = "superteam_tampering",
                eventKey = "superteam_tampering",
                stage = 2,
                totalActs = 3,
                contextData = ctx,
                affectedTeamId = bigTeam?.id,
                title = "SMALL-MARKET BOYCOTT THREAT",
                headline = "Act II: Small-market coalition threatens 10-team boycott & draft strike over $abbr!",
                description = "Forensic emails revealed a $abbr minority governor met with all three players' agents months before free agency. Small-market governors warn they will boycott the upcoming Rookie Draft unless $abbr is hammered.",
                severity = "EMERGENCY",
                options = listOf(
                    CrisisOption(
                        id = "tamper_strip_picks_fine",
                        label = "Strip 2 First-Round Picks & Fine $abbr $15M",
                        subtitle = "Historic penalty restores small-market faith and refills league treasury.",
                        cashDelta = 15.0,
                        smallMarketDelta = 14,
                        bigMarketDelta = -14,
                        fanDelta = 6,
                        nextAct = 3
                    ),
                    CrisisOption(
                        id = "tamper_luxury_transfer",
                        label = "Broker $10M Competitive-Balance Revenue Transfer",
                        subtitle = "Keeps the ratings superteam intact while writing checks to small markets.",
                        cashDelta = -10.0,
                        smallMarketDelta = 8,
                        bigMarketDelta = 4,
                        tvHypeDelta = 4,
                        nextAct = 3
                    )
                )
            )
            else -> ActiveCrisis(
                id = "batchb_tamper_${state.year}_${state.week}_3",
                type = "superteam_tampering",
                eventKey = "superteam_tampering",
                stage = 3,
                totalActs = 3,
                contextData = ctx,
                affectedTeamId = bigTeam?.id,
                title = "CAP COUNTERMEASURE ARCHITECTURE",
                headline = "Act III: Prevent artificial superteams via Supermax or punitive Second Apron.",
                description = "To stop small-market stars from fleeing to coastal superteams, the Board votes on your permanent salary cap architecture.",
                severity = "WARNING",
                options = listOf(
                    CrisisOption(
                        id = "tamper_supermax_exception",
                        label = "Enact Homegrown Supermax Exception",
                        subtitle = "Lets drafting teams pay stars 35% of the cap without crippling luxury tax; Union loves it.",
                        smallMarketDelta = 10,
                        unionDelta = 10,
                        fanDelta = 4,
                        specialEffect = "batchb_supermax_exception"
                    ),
                    CrisisOption(
                        id = "tamper_second_apron",
                        label = "Enact Punitive Second-Apron Luxury Tax & Pick Freeze",
                        subtitle = "Hard-caps superteam spending and boosts small-market tax pool.",
                        smallMarketDelta = 14,
                        bigMarketDelta = -10,
                        unionDelta = -8,
                        specialEffect = "batchb_second_apron"
                    )
                )
            )
        }
    }

    fun buildPedRecordScandal(act: Int, state: LeagueState, ctxRaw: String): ActiveCrisis {
        val star = parseCtx(ctxRaw)["playerId"]?.let { pid -> state.players.find { it.id == pid } }
            ?: state.players.filter { !it.bannedForLife }.maxByOrNull { it.currentPrimaryStat + it.rating * 5 }
        val team = state.teams.find { it.id == star?.teamId } ?: state.teams.firstOrNull()
        val ctx = ctxRaw.ifBlank {
            encodeCtx(
                mapOf(
                    "playerId" to (star?.id ?: ""),
                    "playerName" to (star?.name ?: "Record MVP"),
                    "teamId" to (team?.id ?: ""),
                    "teamAbbr" to (team?.abbreviation ?: "PRO")
                )
            )
        }
        val parsed = parseCtx(ctx)
        val starName = parsed["playerName"] ?: star?.name ?: "Record MVP"
        val abbr = parsed["teamAbbr"] ?: team?.abbreviation ?: "PRO"

        return when (act) {
            1 -> ActiveCrisis(
                id = "batchb_ped_${state.year}_${state.week}_1",
                type = "ped_record_scandal",
                eventKey = "ped_record_scandal",
                stage = 1,
                totalActs = 3,
                contextData = ctx,
                affectedPlayerId = star?.id,
                affectedTeamId = team?.id,
                title = "BIO-LAB RAID: 18 STARS IMPLICATED",
                headline = "Act I: Federal bio-lab raid leaks 18 players — including record-chasing MVP $starName ($abbr)!",
                description = "A morning DEA raid on an anti-aging clinic uncovered coded dosing ledgers naming 18 active players, topped by $starName during a historic record chase. Television broadcasts cut away from highlights as shockwaves hit the sport.",
                severity = "EMERGENCY",
                options = listOf(
                    CrisisOption(
                        id = "ped_suspend_seize",
                        label = "Suspend Implicated Stars & Buy Lab Ledgers (-$4M)",
                        subtitle = "Aggressive cleanup earns sponsor & Congressional praise; Union threatens emergency injunction.",
                        cashDelta = -4.0,
                        sponsorDelta = 10,
                        fanDelta = 6,
                        unionDelta = -12,
                        specialEffect = "suspend_player",
                        nextAct = 2
                    ),
                    CrisisOption(
                        id = "ped_wait_b_sample",
                        label = "Wait for Formal B-Sample Union Arbitration",
                        subtitle = "Honors due-process clauses in the CBA; critics accuse the league of protecting tainted records.",
                        unionDelta = 8,
                        sponsorDelta = -10,
                        fanDelta = -8,
                        nextAct = 2
                    )
                )
            )
            2 -> ActiveCrisis(
                id = "batchb_ped_${state.year}_${state.week}_2",
                type = "ped_record_scandal",
                eventKey = "ped_record_scandal",
                stage = 2,
                totalActs = 3,
                contextData = ctx,
                affectedPlayerId = star?.id,
                affectedTeamId = team?.id,
                title = "CONGRESSIONAL SUBPOENA & RECORD BOOK",
                headline = "Act II: Congress subpoenas the league while writers clash over $starName's tainted numbers!",
                description = "Lawmakers hauled league executives to Capitol Hill demanding to know whether tainted single-season records will be erased from the official Record Book and flagged on player Career Cards.",
                severity = "CRITICAL",
                options = listOf(
                    CrisisOption(
                        id = "ped_void_and_flag",
                        label = "Void Single-Season Record & Flag [TAINTED*] Career Cards",
                        subtitle = "Marks $starName's tainted seasons permanently on Career Cards and resets the season record!",
                        sponsorDelta = 12,
                        fanDelta = 8,
                        unionDelta = -12,
                        specialEffect = "batchb_ped_void_records",
                        nextAct = 3
                    ),
                    CrisisOption(
                        id = "ped_defer_hof",
                        label = "Leave Record Intact & Defer Judgment to HoF Voters",
                        subtitle = "Keeps historical stats untouched in the Record Book; writers & sponsors blast weak stance.",
                        unionDelta = 6,
                        tvHypeDelta = 4,
                        sponsorDelta = -8,
                        fanDelta = -6,
                        nextAct = 3
                    )
                )
            )
            else -> ActiveCrisis(
                id = "batchb_ped_${state.year}_${state.week}_3",
                type = "ped_record_scandal",
                eventKey = "ped_record_scandal",
                stage = 3,
                totalActs = 3,
                contextData = ctx,
                affectedPlayerId = star?.id,
                affectedTeamId = team?.id,
                title = "BIOLOGICAL PASSPORT MANDATE",
                headline = "Act III: Install Olympic-style blood testing or keep light urine screening.",
                description = "With Congressional oversight watching, your final anti-doping directive defines competitive integrity for the next generation.",
                severity = "WARNING",
                options = listOf(
                    CrisisOption(
                        id = "ped_olympic_passport",
                        label = "Enact Olympic-Style Blood & Bio-Passport Testing (-$7M)",
                        subtitle = "Gold-standard deterrence restores complete Sponsor & Congressional trust.",
                        cashDelta = -7.0,
                        sponsorDelta = 14,
                        fanDelta = 8,
                        unionDelta = -8
                    ),
                    CrisisOption(
                        id = "ped_urine_only",
                        label = "Keep Light Annual Urine-Only Policy",
                        subtitle = "Saves testing overhead and placates Union privacy hawks, keeps skepticism lingering.",
                        unionDelta = 8,
                        sponsorDelta = -6,
                        fanDelta = -4
                    )
                )
            )
        }
    }
}
