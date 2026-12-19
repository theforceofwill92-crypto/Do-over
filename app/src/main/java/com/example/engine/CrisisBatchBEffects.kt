package com.example.engine

import com.example.data.CrisisBatchBCatalog
import com.example.data.CrisisBatchBChaos
import com.example.model.*
import kotlin.random.Random

object CrisisBatchBEffects {

    fun applyBatchBResolution(
        state: LeagueState,
        option: CrisisOption,
        crisis: ActiveCrisis,
        rng: Random = Random.Default
    ): LeagueState {
        var updated = state
        when (option.specialEffect) {
            "batchb_invisible_netting" -> {
                updated = updated.copy(invisibleNettingMandated = true)
            }
            "batchb_concussion_protocol" -> {
                val rules = (updated.alignment.leagueRules + "player_safety_protocol").distinct()
                updated = updated.copy(
                    concussionProtocolActive = true,
                    alignment = updated.alignment.copy(leagueRules = rules)
                )
            }
            "batchb_promo_forfeit" -> {
                updated = CrisisBatchBChaos.injectBoxScoreEventNote(
                    state = updated,
                    gameId = crisis.affectedGameId,
                    note = "OFFICIAL FORFEIT: Game halted after field invasion during 5-Cent Brew / Bonfire promo.",
                    asForfeit = true
                )
            }
            "batchb_upgrade_arena_loan" -> {
                val tid = crisis.affectedTeamId
                updated = updated.copy(
                    teams = updated.teams.map { t ->
                        if (t.id == tid) t.copy(stadiumAge = 0, stadiumCondition = 96, stadiumStatus = "Modern") else t
                    }
                )
            }
            "batchb_override_game" -> {
                val gid = crisis.affectedGameId
                if (gid != null) {
                    val patched = updated.schedule.map { g ->
                        if (g.id != gid || g.boxScore == null) g
                        else {
                            val b = g.boxScore
                            val flippedHome = b.awayScore + 1
                            val flippedAway = b.homeScore
                            g.copy(
                                isFlaggedScandal = true,
                                boxScore = b.copy(
                                    homeScore = flippedHome,
                                    awayScore = flippedAway,
                                    isScandalTagged = true,
                                    scandalAnomalyNote = "EXECUTIVE OVERRIDE: Commissioner reversed blown final-second ruling (${flippedAway}-${flippedHome})."
                                )
                            )
                        }
                    }
                    updated = updated.copy(schedule = patched)
                }
            }
            "batchb_mark_blown_call" -> {
                updated = CrisisBatchBChaos.injectBoxScoreEventNote(
                    state = updated,
                    gameId = crisis.affectedGameId,
                    note = "BLOWN CALL UPHELD: 'Human Element' ruling upheld despite video replay outcry."
                )
            }
            "batchb_mark_replacement_ref" -> {
                updated = CrisisBatchBChaos.injectBoxScoreEventNote(
                    state = updated,
                    gameId = crisis.affectedGameId,
                    note = "REPLACEMENT REF ERROR: Prime-time officiating blunder flagged in league archive."
                )
            }
            "batchb_central_replay" -> {
                val rules = (updated.alignment.leagueRules + "automated_officiating").distinct()
                updated = updated.copy(
                    centralReplayCenterActive = true,
                    alignment = updated.alignment.copy(leagueRules = rules)
                )
            }
            "batchb_award_65_rule" -> {
                updated = updated.copy(award65GameRuleActive = true)
            }
            "batchb_supermax_exception" -> {
                updated = updated.copy(supermaxExceptionActive = true)
            }
            "batchb_second_apron" -> {
                updated = updated.copy(
                    secondApronTaxActive = true,
                    luxuryTaxPool = updated.luxuryTaxPool + 12.0
                )
            }
            "batchb_ped_void_records" -> {
                val pid = crisis.affectedPlayerId
                val suspect = updated.players.find { it.id == pid }
                val updatedPlayers = updated.players.map { p ->
                    if (p.id == pid) {
                        val taintedLogs = p.seasonLogs.mapIndexed { idx, log ->
                            if (idx >= p.seasonLogs.lastIndex - 1) log.copy(isTainted = true) else log
                        }
                        val taintedMilestones = (p.milestones + "${updated.year} [TAINTED* PED Audit]").distinct()
                        p.copy(
                            pedTainted = true,
                            seasonLogs = taintedLogs,
                            milestones = taintedMilestones
                        )
                    } else p
                }
                val updatedRecords = updated.recordBook.toMutableMap()
                val currentSeasonRec = updatedRecords["season_1"]
                if (suspect != null && (currentSeasonRec == null || currentSeasonRec.holderName == suspect.name || currentSeasonRec.yearSet == updated.year)) {
                    val sportMeta = SportsConfig.sports[updated.sport] ?: SportsConfig.sports.getValue("football")
                    updatedRecords["season_1"] = RecordEntry(
                        recordKey = "season_1",
                        label = "Single-Season ${sportMeta.leaderLabel1}",
                        holderName = "VACATED (PED Audit)",
                        teamAbbr = "---",
                        value = 0,
                        yearSet = updated.year
                    )
                }
                updated = updated.copy(players = updatedPlayers, recordBook = updatedRecords)
            }
            "batchb_solemn_tribute" -> {
                updated = updated.copy(solemnNewsMuted = true)
            }
            "batchb_disaster_restock" -> {
                val affectedId = crisis.affectedTeamId
                if (affectedId != null) {
                    val mutablePlayers = updated.players.toMutableList()
                    val takenFromTeams = mutableSetOf<String>()
                    val transferred = mutableListOf<String>()
                    // 1-player cap per contributing franchise
                    val donorTeams = updated.teams.filter { it.id != affectedId }
                    for (donor in donorTeams) {
                        if (donor.id in takenFromTeams) continue
                        val donorRoster = mutablePlayers
                            .filter { it.teamId == donor.id && !it.bannedForLife }
                            .sortedByDescending { it.rating }
                        // Protect top 3 players on each donor team; draft 1 unprotected player
                        val unprotected = donorRoster.drop(3).firstOrNull() ?: donorRoster.lastOrNull()
                        if (unprotected != null) {
                            val idx = mutablePlayers.indexOfFirst { it.id == unprotected.id }
                            if (idx >= 0) {
                                mutablePlayers[idx] = unprotected.copy(
                                    teamId = affectedId,
                                    morale = 75,
                                    milestones = (unprotected.milestones + "${updated.year} Disaster Restock Pick").distinct()
                                )
                                takenFromTeams += donor.id
                                transferred += unprotected.name
                                if (transferred.size >= 6) break
                            }
                        }
                    }
                    val targetAbbr = updated.teams.find { it.id == affectedId }?.abbreviation ?: "CLUB"
                    val tributeNews = NewsItem(
                        id = "n_dis_draft_${updated.year}_${updated.week}",
                        year = updated.year,
                        week = updated.week,
                        category = "BUSINESS",
                        headline = "DISASTER RESTOCKING DRAFT: ${transferred.size} players selected by $targetAbbr (strict 1-player cap per club)."
                    )
                    updated = updated.copy(
                        players = mutablePlayers,
                        newsTicker = (listOf(tributeNews) + updated.newsTicker).take(40)
                    )
                }
            }
            "batchb_disaster_pick1" -> {
                updated = updated.copy(disasterDraftPriorityTeamId = crisis.affectedTeamId)
            }
            "batchb_cardiac_mandate" -> {
                val rules = (updated.alignment.leagueRules + "player_safety_protocol").distinct()
                val pid = crisis.affectedPlayerId
                val star = updated.players.find { it.id == pid }
                val teamAbbr = updated.teams.find { it.id == crisis.affectedTeamId }?.abbreviation ?: "PRO"
                val retiredTag = if (star != null) "${star.name} ($teamAbbr)" else "$teamAbbr #24"
                updated = updated.copy(
                    concussionProtocolActive = true,
                    alignment = updated.alignment.copy(leagueRules = rules),
                    retiredJerseyNumbers = (updated.retiredJerseyNumbers + retiredTag).distinct()
                )
            }
        }

        val nextActNum = option.nextAct
        return if (nextActNum != null && crisis.eventKey.isNotBlank() && updated.firedReason == null) {
            val delayWeeks = rng.nextInt(1, 3) // 1 to 2 weeks between acts
            val pending = PendingCrisisAct(
                eventKey = crisis.eventKey,
                title = crisis.title,
                nextAct = nextActNum,
                totalActs = crisis.totalActs,
                contextData = crisis.contextData,
                weeksUntilDue = delayWeeks
            )
            val devHeadline = NewsItem(
                id = "n_dev_${crisis.id}_a$nextActNum",
                year = updated.year,
                week = updated.week,
                category = "CRISIS",
                headline = "DEVELOPING (${crisis.title}): Act $nextActNum of ${crisis.totalActs} escalation expected in $delayWeeks week${if (delayWeeks > 1) "s" else ""}."
            )
            val filteredPending = updated.pendingCrisisActs.filterNot { it.eventKey == crisis.eventKey }
            updated.copy(
                activeCrisis = null,
                pendingCrisisActs = filteredPending + pending,
                newsTicker = (listOf(devHeadline) + updated.newsTicker).take(40)
            )
        } else {
            // If a solemn crisis concluded its final act, unmute normal ticker after final tribute unless still in same moment
            if (crisis.eventKey == "disaster_draft" || crisis.eventKey == "medical_emergency") {
                updated.copy(solemnNewsMuted = false)
            } else {
                updated
            }
        }
    }
}
