package com.example.engine

import com.example.data.CrisisBatchACatalog
import com.example.data.CrisisBatchACommercial
import com.example.data.SatiricalBrandGenerator
import com.example.data.WorldMarkets
import com.example.model.*
import kotlin.math.roundToInt
import kotlin.random.Random

data class CbaClauseOption(
    val index: Int,
    val label: String,
    val detail: String,
    val ownerDelta: Int,
    val unionDelta: Int
)

data class CbaClauseGroup(
    val id: String,
    val title: String,
    val options: List<CbaClauseOption>
)

data class CbaApprovalResult(
    val ownerApproval: Int,
    val unionApproval: Int,
    val canRatify: Boolean
)

object CbaBargainingEngine {

    val clauses: List<CbaClauseGroup> = listOf(
        CbaClauseGroup(
            id = "revenueSplit",
            title = "1. Revenue Split",
            options = listOf(
                CbaClauseOption(0, "53% Owners / 47% Players", "Owners capture extra TV upside.", +18, -18),
                CbaClauseOption(1, "50% / 50% Balanced Split", "Even national media & gate parity.", +4, +4),
                CbaClauseOption(2, "47% Owners / 53% Players", "Players take majority BRI share.", -18, +18)
            )
        ),
        CbaClauseGroup(
            id = "capStructure",
            title = "2. Cap Structure",
            options = listOf(
                CbaClauseOption(0, "Hard Cap + Floor Freeze", "Strict cost certainty; stalls top spenders.", +16, -15),
                CbaClauseOption(1, "Soft Cap + Luxury Tax", "Balanced flexibility with small-market tax pool.", +5, +5),
                CbaClauseOption(2, "+12% Cap Surge & Bird Rights", "Expands cap 12%; fuels mega-contracts.", -14, +16)
            )
        ),
        CbaClauseGroup(
            id = "scheduleBye",
            title = "3. Schedule & 2nd Bye Week",
            options = listOf(
                CbaClauseOption(0, "Standard Slate + 1 Bye", "Status quo calendar without added rest.", +6, -4),
                CbaClauseOption(1, "+1 Showcase Game & 2nd Bye Week", "Extra TV inventory plus 2nd recovery bye!", +8, +10),
                CbaClauseOption(2, "Reduced Slate & Load Rest", "Cuts travel fatigue; trims gate receipts.", -12, +14)
            )
        ),
        CbaClauseGroup(
            id = "discipline",
            title = "4. Discipline & Endorsements",
            options = listOf(
                CbaClauseOption(0, "Commish Final Authority", "Strict commissioner discipline & gear rules.", +14, -14),
                CbaClauseOption(1, "Neutral Arbiter + Podium Carve-Out", "Balanced appeals and podium shoe freedom.", +4, +8),
                CbaClauseOption(2, "Player Speech Shield + Royalty Pool", "Protects podcasts & guarantees merch cut.", -14, +16)
            )
        )
    )

    fun computeApproval(state: LeagueState, summit: CbaSummitState): CbaApprovalResult {
        val baseOwner = ((state.smallMarketApproval + state.bigMarketApproval) / 2.0).roundToInt()
        val baseUnion = state.unionHappiness
        val c0 = clauses[0].options.getOrElse(summit.revenueSplitClause) { clauses[0].options[1] }
        val c1 = clauses[1].options.getOrElse(summit.capStructureClause) { clauses[1].options[1] }
        val c2 = clauses[2].options.getOrElse(summit.scheduleByeClause) { clauses[2].options[0] }
        val c3 = clauses[3].options.getOrElse(summit.disciplineClause) { clauses[3].options[1] }
        val dipBonus = if (state.archetype == "diplomat") 5 else 0
        val owner = (baseOwner + c0.ownerDelta + c1.ownerDelta + c2.ownerDelta + c3.ownerDelta - (if (state.lockoutState.stage >= 2) 6 else 0)).coerceIn(0, 100)
        val union = (baseUnion + c0.unionDelta + c1.unionDelta + c2.unionDelta + c3.unionDelta + dipBonus).coerceIn(0, 100)
        return CbaApprovalResult(owner, union, canRatify = owner >= 50 && union >= 50)
    }

    fun ratifyCba(state: LeagueState): LeagueState {
        val summit = state.cbaSummit
        val approval = computeApproval(state, summit)
        if (!approval.canRatify) return state

        val nextCap = when (summit.capStructureClause) {
            2 -> (state.salaryCap * 1.12).roundToInt().toDouble()
            0 -> (state.salaryCap * 0.96).roundToInt().toDouble()
            else -> state.salaryCap
        }
        val nextByes = if (summit.scheduleByeClause == 1) 2 else state.alignment.byeWeeksPerTeam.coerceAtLeast(1)
        val nextRevShare = when (summit.revenueSplitClause) {
            0 -> (state.revenueSharingRate + 5).coerceAtMost(50)
            2 -> (state.revenueSharingRate - 5).coerceAtLeast(10)
            else -> state.revenueSharingRate
        }
        val nextMerchBoost = state.merchBoostActive || summit.disciplineClause == 2
        val smNext = ((state.smallMarketApproval * 0.4) + (approval.ownerApproval * 0.6)).roundToInt().coerceIn(25, 100)
        val bmNext = ((state.bigMarketApproval * 0.4) + (approval.ownerApproval * 0.6)).roundToInt().coerceIn(25, 100)
        val unionNext = ((state.unionHappiness * 0.4) + (approval.unionApproval * 0.6)).roundToInt().coerceIn(25, 100)

        val news = listOf(
            NewsItem(
                id = "n_cba_rat_${state.year}_${state.week}",
                year = state.year,
                week = state.week,
                category = "LABOR",
                headline = "NEW 5-YEAR CBA RATIFIED! Owners (${approval.ownerApproval}%) & Union (${approval.unionApproval}%) end labor standoff (Byes: $nextByes, Cap: $${nextCap.toInt()}M)."
            )
        ) + state.newsTicker

        return state.copy(
            salaryCap = nextCap,
            cbaYearsLeft = 5,
            revenueSharingRate = nextRevShare,
            merchBoostActive = nextMerchBoost,
            smallMarketApproval = smNext,
            bigMarketApproval = bmNext,
            unionHappiness = unionNext,
            fanSentiment = (state.fanSentiment + 8).coerceIn(0, 100),
            sponsorTrust = (state.sponsorTrust + 6).coerceIn(0, 100),
            lockoutState = LockoutState(active = false, stage = 0, consecutiveCanceledSeasons = 0),
            alignment = state.alignment.copy(byeWeeksPerTeam = nextByes),
            cbaSummit = summit.copy(active = false),
            newsTicker = news.take(40)
        )
    }

    fun escalateLockout(state: LeagueState, rng: Random = Random.Default): LeagueState {
        val nextStage = (state.lockoutState.stage + 1).coerceIn(1, 3)
        var rival = state.rivalLeague
        var players = state.players
        var schedule = state.schedule
        var firedReason = state.firedReason
        var nextConsec = state.lockoutState.consecutiveCanceledSeasons
        val news = state.newsTicker.toMutableList()
        var headline = ""

        when (nextStage) {
            1 -> {
                headline = "LOCKOUT STAGE 1: Preseason wiped out as CBA talks stall!"
            }
            2 -> {
                // Half-season canceled + Rival League Poaching Blitz!
                val regWeeks = SportsConfig.totalRegularWeeks(state.sport, state.alignment.byeWeeksPerTeam)
                schedule = schedule.map { g ->
                    if (!g.played && g.week > regWeeks / 2) g.copy(canceledByLockout = true) else g
                }
                val topStars = players.filter { !it.bannedForLife && it.id !in rival.poachedPlayers }
                    .sortedByDescending { it.rating }
                    .take(2)
                val poachedIds = topStars.map { it.id }
                rival = rival.copy(
                    isActive = true,
                    name = rival.name.ifBlank { "Apex Rebel League" },
                    capital = (rival.capital + 75.0).coerceAtLeast(120.0),
                    hype = (rival.hype + 28).coerceIn(35, 100),
                    poachedPlayers = (rival.poachedPlayers + poachedIds).distinct()
                )
                players = players.filterNot { it.id in poachedIds }
                val names = topStars.joinToString(" & ") { it.name }.ifBlank { "2 franchise stars" }
                headline = "LOCKOUT STAGE 2: Half-season canceled + RIVAL POACHING BLITZ! ${rival.name} steals $names!"
            }
            3 -> {
                schedule = schedule.map { g -> if (!g.played) g.copy(canceledByLockout = true) else g }
                nextConsec += 1
                if (nextConsec >= 2) {
                    firedReason = "Labor Collapse: Two consecutive canceled seasons under Lockout Stage 3 forced your firing."
                }
                headline = "LOCKOUT STAGE 3: ENTIRE ${state.year} SEASON CANCELED! (Canceled streak: $nextConsec/2)"
            }
        }

        news.add(0, NewsItem("n_lock_stg_${state.year}_$nextStage", state.year, state.week, "LABOR", headline))
        val keepSummitOpen = nextStage < 3 && firedReason == null
        return state.copy(
            fanSentiment = (state.fanSentiment - (6 * nextStage)).coerceIn(0, 100),
            sponsorTrust = (state.sponsorTrust - (5 * nextStage)).coerceIn(0, 100),
            tvHype = (state.tvHype - 6).coerceIn(0, 100),
            leagueCash = ((state.leagueCash - 6.0 * nextStage) * 10.0).roundToInt() / 10.0,
            lockoutState = LockoutState(active = true, stage = nextStage, consecutiveCanceledSeasons = nextConsec),
            rivalLeague = rival,
            players = players,
            schedule = schedule,
            cbaSummit = state.cbaSummit.copy(active = keepSummitOpen),
            firedReason = firedReason,
            newsTicker = news.take(40)
        )
    }

    /**
     * Applies Batch A crisis special effects and schedules Act 2 / Act 3 1–2 weeks later.
     */
    fun applyBatchAResolution(
        state: LeagueState,
        option: CrisisOption,
        crisis: ActiveCrisis,
        rng: kotlin.random.Random = kotlin.random.Random.Default
    ): LeagueState {
        var updated = state
        when (option.specialEffect) {
            "batcha_force_rev_share" -> {
                updated = updated.copy(revenueSharingRate = maxOf(updated.revenueSharingRate, 35))
            }
            "batcha_drop_cap" -> {
                updated = updated.copy(salaryCap = (updated.salaryCap * 0.92).roundToInt().toDouble())
            }
            "batcha_void_apparel" -> {
                updated = updated.copy(leagueSponsors = updated.leagueSponsors.copy(apparel = null))
            }
            "batcha_enable_merch_boost" -> {
                updated = updated.copy(merchBoostActive = true)
            }
            "batcha_concessions_penalty" -> {
                updated = updated.copy(concessionsPenaltyActive = true)
            }
            "batcha_ban_prop_bets" -> {
                updated = updated.copy(propBetsBanned = true)
            }
            "batcha_podcast_rival_poach" -> {
                val pid = crisis.affectedPlayerId
                if (pid != null) {
                    val rival = updated.rivalLeague
                    updated = updated.copy(
                        players = updated.players.filterNot { it.id == pid },
                        rivalLeague = rival.copy(
                            isActive = true,
                            name = rival.name.ifBlank { "Outlaw Rebel League" },
                            capital = rival.capital.coerceAtLeast(90.0),
                            hype = (rival.hype + 18).coerceIn(25, 100),
                            poachedPlayers = (rival.poachedPlayers + pid).distinct()
                        )
                    )
                }
            }
            "batcha_cinderella_buff" -> {
                val tid = crisis.affectedTeamId
                updated = updated.copy(
                    teams = updated.teams.map { t ->
                        if (t.id == tid) t.copy(cinderellaBuffWeeks = 8) else t
                    }
                )
            }
            "batcha_relocate_heritage", "batcha_relocate_full", "batcha_auction_relocate" -> {
                val tid = crisis.affectedTeamId
                val parsed = CrisisBatchACommercial.parseCtx(crisis.contextData)
                val destCity = parsed["destCity"] ?: parsed["tycoonCity"] ?: updated.openMarketPool.firstOrNull() ?: "Las Vegas"
                val destTemplate = WorldMarkets.all132.find { it.city.equals(destCity, ignoreCase = true) }
                updated = updated.copy(
                    teams = updated.teams.map { t ->
                        if (t.id == tid) {
                            t.copy(
                                city = destTemplate?.city ?: destCity,
                                abbreviation = destTemplate?.abbr ?: destCity.take(3).uppercase(),
                                country = destTemplate?.country ?: t.country,
                                continentBloc = destTemplate?.continentBloc ?: t.continentBloc,
                                timeZoneBelt = destTemplate?.timeZoneBelt ?: t.timeZoneBelt,
                                currencyZone = destTemplate?.currencyZone ?: t.currencyZone,
                                isLeagueOwned = false,
                                blindTrustActive = false,
                                conflictMeter = 0
                            )
                        } else t
                    }
                )
                updated = AlignmentEngine.autoRealign(updated)
            }
            "batcha_supermajority_reloc" -> {
                updated = updated.copy(supermajorityRelocationRequired = true)
            }
            "batcha_seize_receivership" -> {
                val tid = crisis.affectedTeamId
                updated = updated.copy(
                    teams = updated.teams.map { t ->
                        if (t.id == tid) t.copy(isLeagueOwned = true, conflictMeter = 35, blindTrustActive = false) else t
                    }
                )
            }
            "batcha_standalone_arena" -> {
                val tid = crisis.affectedTeamId
                updated = updated.copy(
                    teams = updated.teams.map { t ->
                        if (t.id == tid) {
                            val secondNr = SatiricalBrandGenerator.generateNamingRightsCatalog(t.city).getOrNull(1)
                                ?: SatiricalBrandGenerator.generateNamingRightsCatalog(t.city).first()
                            t.copy(
                                stadiumStatus = "Separate_Rival",
                                stadiumAge = 0,
                                stadiumCondition = 100,
                                sharedStadiumWithTeamId = null,
                                namingRights = secondNr
                            )
                        } else t
                    }
                )
            }
            "batcha_safety_rule" -> {
                val rules = (updated.alignment.leagueRules + "player_safety_protocol").distinct()
                updated = updated.copy(alignment = updated.alignment.copy(leagueRules = rules))
            }
            "batcha_blacklist_city" -> {
                val parsed = CrisisBatchACommercial.parseCtx(crisis.contextData)
                val city = parsed["city"]
                if (!city.isNullOrBlank()) {
                    updated = updated.copy(blacklistHostCities = (updated.blacklistHostCities + city).distinct())
                }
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
            updated
        }
    }
}
