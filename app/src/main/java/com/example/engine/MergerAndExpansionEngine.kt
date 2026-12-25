package com.example.engine

import com.example.data.NamePools
import com.example.data.SatiricalBrandGenerator
import com.example.data.WorldMarkets
import com.example.model.*
import kotlin.math.roundToInt
import kotlin.random.Random

data class MergerPreview(
    val outcomeId: String,
    val title: String,
    val summary: String,
    val cashCost: Double,
    val leverageMin: Int,
    val leverageMax: Int
)

object MergerAndExpansionEngine {

    fun calculateRivalLeverage(state: LeagueState): Int {
        if (!state.rivalLeague.isActive) return 0
        val rival = state.rivalLeague
        val raw = (rival.hype * 0.58) +
            (rival.capital.coerceAtMost(120.0) * 0.24) +
            (rival.poachedPlayers.size * 8.5) -
            ((state.tvHype - 55) * 0.35) -
            ((state.fanSentiment - 60) * 0.20)
        return raw.roundToInt().coerceIn(0, 100)
    }

    fun recommendedOutcomeForLeverage(leverage: Int): String = when {
        leverage >= 70 -> "afl_nfl_equal"
        leverage >= 45 -> "mlb_dual_circuit"
        leverage >= 25 -> "nba_selective_absorption"
        else -> "nhl_wha_annexation"
    }

    val mergerOutcomes: List<MergerPreview> = listOf(
        MergerPreview(
            outcomeId = "afl_nfl_equal",
            title = "AFL–NFL Equal Merger",
            summary = "Adds 4 rival franchises as equal partners, restores poached stars, +15 TV Hype, +10 Union, -$15M.",
            cashCost = 15.0,
            leverageMin = 70,
            leverageMax = 100
        ),
        MergerPreview(
            outcomeId = "mlb_dual_circuit",
            title = "MLB Dual-Circuit Truce",
            summary = "Integrates rival as co-equal circuit with Asymmetric Conference Rules + periodic Rule Unification Votes, +2 teams, -$10M.",
            cashCost = 10.0,
            leverageMin = 45,
            leverageMax = 69
        ),
        MergerPreview(
            outcomeId = "nba_selective_absorption",
            title = "NBA Selective Absorption",
            summary = "Cherry-picks top 2 rival clubs and returns poached stars while dissolving the rest, -$22M, +10 Big Market.",
            cashCost = 22.0,
            leverageMin = 25,
            leverageMax = 44
        ),
        MergerPreview(
            outcomeId = "nhl_wha_annexation",
            title = "NHL–WHA Predatory Annexation",
            summary = "Hostile liquidation adding 1 rival franchise at steep discount, +12 Owners, -8 Union, -$8M.",
            cashCost = 8.0,
            leverageMin = 0,
            leverageMax = 24
        )
    )

    fun executeMerger(
        state: LeagueState,
        outcomeId: String,
        rng: Random = Random.Default
    ): LeagueState {
        if (!state.rivalLeague.isActive) return state
        val sportMeta = SportsConfig.sports[state.sport] ?: SportsConfig.sports.getValue("football")
        val existingCities = state.teams.map { it.city.lowercase() }.toSet()
        val candidatePool = NamePools.expansionPool.filter { it.city.lowercase() !in existingCities }
            .ifEmpty { NamePools.expansionPool }

        val addCount = when (outcomeId) {
            "afl_nfl_equal" -> 4
            "mlb_dual_circuit" -> 2
            "nba_selective_absorption" -> 2
            else -> 1
        }
        val chosenTemplates = candidatePool.take(addCount)
        var playerCounter = state.players.size + 4000
        val newTeams = mutableListOf<Team>()
        val newPlayers = mutableListOf<Player>()

        chosenTemplates.forEachIndexed { idx, tpl ->
            val tid = "team_mrg_${state.teams.size + idx}_${rng.nextInt(100, 999)}"
            val conf = state.alignment.conferences.getOrElse(idx % state.alignment.conferences.size) {
                state.alignment.conferences.first()
            }
            val div = state.alignment.divisions.firstOrNull { it.conferenceId == conf } ?: state.alignment.divisions.first()
            newTeams += Team(
                id = tid,
                name = tpl.nickname,
                city = tpl.city,
                abbreviation = tpl.abbr,
                country = tpl.country,
                continentBloc = tpl.continentBloc,
                timeZoneBelt = tpl.timeZoneBelt,
                currencyZone = tpl.currencyZone,
                marketTier = tpl.marketTier,
                conferenceId = conf,
                divisionId = div.id,
                stadiumStatus = "Modern",
                stadiumAge = rng.nextInt(4, 15),
                stadiumCondition = 88,
                namingRights = SatiricalBrandGenerator.generateNamingRightsCatalog(tpl.city, rng).first(),
                headCoach = HeadCoach(
                    name = "${NamePools.coachFirstNames.random(rng)} ${NamePools.coachLastNames.random(rng)}",
                    scheme = SportsConfig.coachSchemes.random(rng)
                ),
                branding = NamePools.toBranding(tpl),
                cinderellaBuffWeeks = 4,
                payroll = if (tpl.country != "USA") ((state.salaryCap * 1.08) * 10.0).roundToInt() / 10.0 else state.salaryCap
            )
            repeat(7) { slot ->
                newPlayers += LeagueGenerator.generatePlayer(
                    id = "pl_${playerCounter++}",
                    teamId = tid,
                    position = sportMeta.positions[slot % sportMeta.positions.size],
                    rating = if (slot == 0) rng.nextInt(84, 92) else rng.nextInt(72, 83),
                    isGenerational = false,
                    playerMakeup = state.playerMakeup,
                    currentYear = state.year,
                    rng = rng,
                    slotIndex = slot
                )
            }
        }

        // Restore any poached stars back into the merged clubs / existing clubs
        val poachedIds = state.rivalLeague.poachedPlayers.toSet()
        val restoredPlayers = state.players.mapIndexed { idx, p ->
            if (p.id in poachedIds && newTeams.isNotEmpty()) {
                p.copy(
                    teamId = newTeams[idx % newTeams.size].id,
                    morale = 75,
                    flightRiskWeeks = 0
                )
            } else {
                p.copy(flightRiskWeeks = 0)
            }
        }

        val outcomeMeta = mergerOutcomes.find { it.outcomeId == outcomeId } ?: mergerOutcomes[0]
        val confs = state.alignment.conferences
        val updatedConfRules = if (outcomeId == "mlb_dual_circuit" && confs.size >= 2) {
            state.alignment.conferenceRules + mapOf(
                confs[0] to (state.alignment.conferenceRules[confs[0]].orEmpty() + "overtime_shootout").distinct(),
                confs[1] to (state.alignment.conferenceRules[confs[1]].orEmpty() + "designated_offense").distinct()
            )
        } else {
            state.alignment.conferenceRules
        }

        val (tvMod, unionMod, fanMod, smMod, bmMod) = when (outcomeId) {
            "afl_nfl_equal" -> listOf(15, 10, 8, 6, 6)
            "mlb_dual_circuit" -> listOf(10, 6, 8, 5, 5)
            "nba_selective_absorption" -> listOf(8, 2, 4, -2, 10)
            else -> listOf(5, -8, 2, 12, 12)
        }

        val nextCash = ((state.leagueCash - outcomeMeta.cashCost) * 10.0).roundToInt() / 10.0
        val news = listOf(
            NewsItem(
                id = "n_mrg_${System.currentTimeMillis()}",
                year = state.year,
                week = state.week,
                category = "BUSINESS",
                headline = "HISTORIC MERGER: ${outcomeMeta.title} absorbs ${state.rivalLeague.name} (+${newTeams.size} clubs)!"
            )
        ) + state.newsTicker

        val merged = state.copy(
            leagueCash = nextCash,
            peakCash = maxOf(state.peakCash, nextCash),
            tvHype = (state.tvHype + tvMod).coerceIn(0, 100),
            unionHappiness = (state.unionHappiness + unionMod).coerceIn(0, 100),
            fanSentiment = (state.fanSentiment + fanMod).coerceIn(0, 100),
            smallMarketApproval = (state.smallMarketApproval + smMod).coerceIn(0, 100),
            bigMarketApproval = (state.bigMarketApproval + bmMod).coerceIn(0, 100),
            rivalLeague = state.rivalLeague.copy(isActive = false, poachedPlayers = emptyList(), hype = 0, capital = 0.0),
            alignment = state.alignment.copy(conferenceRules = updatedConfRules),
            teams = state.teams + newTeams,
            players = restoredPlayers + newPlayers,
            periodicRuleUnificationActive = state.periodicRuleUnificationActive || outcomeId == "mlb_dual_circuit",
            lastMergerOutcome = outcomeMeta.title,
            newsTicker = news.take(40)
        )
        val realigned = AlignmentEngine.autoRealign(merged)
        return syncAfterTeamCountChange(realigned, rng)
    }

    /**
     * Synchronizes dependent league systems after expansion or merger:
     * ensures future draft picks, jersey numbers, refreshed open markets,
     * and rebuilds the regular-season schedule if still in Pre-Season (Wk 1, no games played).
     */
    fun syncAfterTeamCountChange(
        state: LeagueState,
        rng: Random = Random.Default
    ): LeagueState {
        val sportMeta = SportsConfig.sports[state.sport] ?: SportsConfig.sports.getValue("football")
        val updatedPicks = DraftPickEngine.ensureLeaguePicks(state.teams, state.year, state.draftPicks)
        val refreshedPool = WorldMarkets.refreshOpenMarketPool(state.teams, rng)
        val rebuiltSchedule = if (state.week == 1 && state.schedule.none { it.played }) {
            ScheduleEngine.generateRegularSchedule(
                teams = state.teams,
                players = state.players,
                gamesPerTeam = sportMeta.gamesPerTeam,
                byeWeeksPerTeam = state.alignment.byeWeeksPerTeam,
                lockedMatchups = state.alignment.lockedMatchups,
                rng = rng
            )
        } else {
            state.schedule
        }
        val withAffiliates = MinorLeagueEngine.ensureAffiliates(
            state.copy(
                draftPicks = updatedPicks,
                openMarketPool = refreshedPool,
                schedule = rebuiltSchedule
            ),
            rng = rng
        )
        return JerseyRetirementEngine.ensureLeagueJerseyNumbers(
            withAffiliates,
            seed = rng.nextLong()
        )
            .let { FreeAgentPoolManager.replenishFreeAgentsIfLow(it, rng) }
    }

    /**
     * Simultaneous Multi-Team Expansion Draft respecting protectionLimit, maxLossesPerTeam, and expansionLotteryBan.
     */
    fun executeMultiTeamExpansionDraft(
        state: LeagueState,
        selectedCities: List<String>,
        protectionLimit: Int,
        maxLossesPerTeam: Int,
        expansionLotteryBan: Boolean,
        customTeams: Map<String, Pair<String, TeamBranding>> = emptyMap(),
        indemnityCities: Set<String> = emptySet(),
        overrideExclusivity: Boolean = false,
        rng: Random = Random.Default
    ): LeagueState {
        val cleanCities = selectedCities.distinct().take(4)
        if (cleanCities.isEmpty()) return state

        val sportMeta = SportsConfig.sports[state.sport] ?: SportsConfig.sports.getValue("football")
        val clampedProtect = protectionLimit.coerceIn(2, 14)
        val clampedMaxLoss = maxLossesPerTeam.coerceIn(1, 3)

        val newTeams = mutableListOf<Team>()
        var grossBidFees = 0.0
        var totalIndemnityCost = 0.0
        var overriddenBigMarkets = 0

        cleanCities.forEachIndexed { idx, city ->
            val wm = WorldMarkets.findByCity(city)
            val tpl = NamePools.findMarketTemplate(city)
            val custom = customTeams[city]
            val tierInt = wm?.marketTier ?: when (tpl?.marketTier) {
                "big" -> 3
                "medium" -> 2
                else -> 1
            }
            grossBidFees += WorldMarkets.bidFeeMillions(tierInt)

            val sharesExistingBigMarket = tierInt == 3 && state.teams.any {
                it.city.equals(city, ignoreCase = true) ||
                    (it.marketTier == "big" && it.country.equals(wm?.country ?: tpl?.country ?: "USA", ignoreCase = true) && city in indemnityCities)
            }
            if (sharesExistingBigMarket) {
                if (city in indemnityCities && !overrideExclusivity) {
                    totalIndemnityCost += 30.0
                } else if (overrideExclusivity) {
                    overriddenBigMarkets += 1
                }
            }

            val tid = "team_mexp_${state.teams.size + idx}_${rng.nextInt(100, 999)}"
            val bloc = wm?.continentBloc ?: tpl?.continentBloc ?: "NorthAmerica"
            val isOverseas = bloc != "NorthAmerica"
            val matchingConf = if (isOverseas) {
                state.alignment.conferences.firstOrNull {
                    it.contains("Global", ignoreCase = true) ||
                        it.contains("World", ignoreCase = true) ||
                        it.contains(bloc, ignoreCase = true)
                }
            } else null
            val conf = matchingConf ?: state.alignment.conferences.getOrElse(idx % state.alignment.conferences.size) {
                state.alignment.conferences.first()
            }
            val div = state.alignment.divisions.firstOrNull { it.conferenceId == conf } ?: state.alignment.divisions.first()
            val teamName = custom?.first?.trim()?.ifBlank { null } ?: wm?.defaultNickname ?: tpl?.nickname ?: "Vanguard"
            val branding = custom?.second ?: wm?.let { WorldMarkets.toTeamBranding(it) } ?: tpl?.let { NamePools.toBranding(it) } ?: TeamBranding(0xFF0EA5E9, 0xFFF59E0B, "shield")
            newTeams += Team(
                id = tid,
                name = teamName,
                nickname = teamName,
                city = wm?.city ?: tpl?.city ?: city,
                abbreviation = wm?.abbr ?: tpl?.abbr ?: city.take(3).uppercase(),
                country = wm?.country ?: tpl?.country ?: "USA",
                continentBloc = bloc,
                timeZoneBelt = wm?.timeZoneBelt ?: tpl?.timeZoneBelt ?: "UTC-5",
                currencyZone = wm?.currencyZone ?: tpl?.currencyZone ?: "USD",
                marketTier = wm?.marketTierLabel() ?: tpl?.marketTier ?: "medium",
                conferenceId = conf,
                divisionId = div.id,
                stadiumStatus = "Expansion_Temp",
                stadiumAge = 1,
                stadiumCondition = 96,
                namingRights = SatiricalBrandGenerator.generateNamingRightsCatalog(wm?.city ?: tpl?.city ?: city, rng).first(),
                headCoach = HeadCoach(
                    name = "${NamePools.coachFirstNames.random(rng)} ${NamePools.coachLastNames.random(rng)}",
                    scheme = SportsConfig.coachSchemes.random(rng)
                ),
                branding = branding,
                cinderellaBuffWeeks = 6,
                payroll = if ((wm?.country ?: tpl?.country ?: "USA") != "USA") ((state.salaryCap * 1.08) * 10.0).roundToInt() / 10.0 else state.salaryCap
            )
        }

        // Build protection lists: rookies (seasonsPlayed <= 1) are automatically exempt from needing a slot
        val existingTeamIds = state.teams.map { it.id }.toSet()
        val lossesByTeam = mutableMapOf<String, Int>()
        val protectedIds = mutableSetOf<String>()
        existingTeamIds.forEach { tid ->
            val teamRoster = state.players.filter { it.teamId == tid && !it.bannedForLife }
            val veterans = teamRoster
                .filter { it.seasonLogs.size > 1 }
                .sortedByDescending { it.rating }
            val rookiesExempt = teamRoster.filter { it.seasonLogs.size <= 1 }
            rookiesExempt.forEach { protectedIds.add(it.id) }
            veterans.take(clampedProtect).forEach { protectedIds.add(it.id) }
        }

        val unprotectedPool = state.players
            .filter { it.teamId in existingTeamIds && it.id !in protectedIds && !it.bannedForLife }
            .sortedByDescending { it.rating }
            .toMutableList()

        // 8-Round position-aware Snake Draft across new expansion clubs (A->B->C->C->B->A)
        val draftedAssignments = mutableMapOf<String, String>() // playerId -> newTeamId
        val draftedPositionsByTeam = newTeams.associate { it.id to mutableSetOf<String>() }
        val picksPerNewTeam = mutableMapOf<String, Int>()
        val totalRounds = maxOf(8, sportMeta.positions.size)

        for (round in 0 until totalRounds) {
            val order = if (round % 2 == 0) newTeams else newTeams.reversed()
            for (picker in order) {
                val neededPositions = sportMeta.positions.filter { it !in draftedPositionsByTeam.getValue(picker.id) }.toSet()
                val chosen = unprotectedPool.firstOrNull {
                    (lossesByTeam[it.teamId] ?: 0) < clampedMaxLoss && it.position in neededPositions
                } ?: unprotectedPool.firstOrNull {
                    (lossesByTeam[it.teamId] ?: 0) < clampedMaxLoss
                }
                if (chosen != null) {
                    unprotectedPool.remove(chosen)
                    draftedAssignments[chosen.id] = picker.id
                    draftedPositionsByTeam.getValue(picker.id).add(chosen.position)
                    lossesByTeam[chosen.teamId] = (lossesByTeam[chosen.teamId] ?: 0) + 1
                    picksPerNewTeam[picker.id] = (picksPerNewTeam[picker.id] ?: 0) + 1
                }
            }
        }

        val updatedExistingPlayers = state.players.map { p ->
            val assignedNewTeam = draftedAssignments[p.id]
            if (assignedNewTeam != null) {
                p.copy(teamId = assignedNewTeam, milestones = (p.milestones + "${state.year} Expansion Snake Pick").distinct())
            } else p
        }

        // Fill any remaining positions so every expansion franchise exits with a complete Depth Chart
        var counter = state.players.size + 5000
        val supplementalPlayers = mutableListOf<Player>()
        newTeams.forEach { nt ->
            val havePos = draftedPositionsByTeam.getValue(nt.id)
            val missingPositions = sportMeta.positions.filter { it !in havePos }
            val draftedCount = picksPerNewTeam[nt.id] ?: 0
            val fillSlots = (missingPositions + sportMeta.positions).take((8 - draftedCount).coerceAtLeast(missingPositions.size))
            fillSlots.forEachIndexed { slot, pos ->
                supplementalPlayers += LeagueGenerator.generatePlayer(
                    id = "pl_${counter++}",
                    teamId = nt.id,
                    position = pos,
                    rating = if (slot == 0 && !expansionLotteryBan) 86 else rng.nextInt(69, 80),
                    isGenerational = false,
                    playerMakeup = state.playerMakeup,
                    currentYear = state.year,
                    rng = rng,
                    slotIndex = slot
                )
            }
        }

        val netFee = (grossBidFees - totalIndemnityCost)
        val bigMarketDelta = if (overriddenBigMarkets > 0) -20 * overriddenBigMarkets else 0
        val clubsLabel = newTeams.joinToString(" & ") { "${it.city} ${it.name}" }
        val indemnityNote = when {
            totalIndemnityCost > 0.0 -> " • Indemnity -$${totalIndemnityCost.toInt()}M"
            overriddenBigMarkets > 0 -> " • Exclusivity overridden ($bigMarketDelta Big Mkt)"
            else -> ""
        }
        val news = listOf(
            NewsItem(
                id = "n_mexp_${System.currentTimeMillis()}",
                year = state.year,
                week = state.week,
                category = "BUSINESS",
                headline = "8-ROUND SNAKE EXPANSION: $clubsLabel join (Net +$${netFee.toInt()}M$indemnityNote; Protect $clampedProtect / Max Loss $clampedMaxLoss)!"
            )
        ) + state.newsTicker

        val nextCash = state.leagueCash + netFee
        val updated = state.copy(
            leagueCash = nextCash,
            peakCash = maxOf(state.peakCash, nextCash),
            peakSalaryCap = maxOf(state.peakSalaryCap, state.salaryCap),
            bigMarketApproval = (state.bigMarketApproval + bigMarketDelta).coerceIn(0, 100),
            tvHype = (state.tvHype + 5 * newTeams.size).coerceIn(0, 100),
            fanSentiment = (state.fanSentiment + 4).coerceIn(0, 100),
            alignment = state.alignment.copy(
                expansionLotteryBan = expansionLotteryBan,
                promisedExpansionCity = null
            ),
            expansionDraftConfig = ExpansionDraftConfig(
                protectionLimit = clampedProtect,
                maxLossesPerTeam = clampedMaxLoss,
                expansionLotteryBan = expansionLotteryBan
            ),
            teams = state.teams + newTeams,
            players = updatedExistingPlayers + supplementalPlayers,
            openMarketPool = WorldMarkets.refreshOpenMarketPool(state.teams + newTeams, rng),
            newsTicker = news.take(40)
        )
        val withMilestone = EndgameEngine.logDynastyMilestone(
            updated,
            "Expanded by ${newTeams.size} franchises ($clubsLabel) for net +$${netFee.toInt()}M."
        )
        val attached = ContinentalExpansionEngine.attachOverseasToCoastalDivisions(withMilestone)
        return syncAfterTeamCountChange(attached, rng)
    }
}
