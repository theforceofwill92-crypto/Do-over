package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CityTemplate
import com.example.data.LeaguePersistence
import com.example.data.NamePools
import com.example.engine.AlignmentEngine
import com.example.engine.LeagueGenerator
import com.example.engine.SimEngine
import com.example.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

enum class CommishTab(val label: String) {
    DESK("Desk"),
    STANDINGS("Standings"),
    PLAYERS("Players"),
    OFFICE("Office")
}

data class CommissionerUiState(
    val isLoading: Boolean = true,
    val activeLeague: LeagueState? = null,
    val legacyArchive: List<LegacyArchiveEntry> = emptyList(),
    val selectedTab: CommishTab = CommishTab.DESK,
    val selectedBoxScoreGame: ScheduledGame? = null,
    val selectedTeamDetail: Team? = null,
    val selectedPlayerDetail: Player? = null,
    val rebrandTargetTeam: Team? = null,
    val rebrandIsRelocation: Boolean = false,
    val showLegacyArchive: Boolean = false,
    val showScheduleCustomizer: Boolean = false,
    val statusMessage: String? = null
)

class CommissionerViewModel(application: Application) : AndroidViewModel(application) {
    private val persistence = LeaguePersistence(application)
    private val _uiState = MutableStateFlow(CommissionerUiState())
    val uiState: StateFlow<CommissionerUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch(Dispatchers.IO) {
            val saved = persistence.loadActiveLeague()
            val archive = persistence.loadLegacyArchive()
            _uiState.update {
                it.copy(
                    isLoading = false,
                    activeLeague = saved,
                    legacyArchive = archive
                )
            }
        }
    }

    private fun commitLeague(newState: LeagueState?, statusMsg: String? = null) {
        _uiState.update {
            it.copy(
                activeLeague = newState,
                statusMessage = statusMsg
            )
        }
        viewModelScope.launch(Dispatchers.IO) {
            persistence.saveActiveLeague(newState)
        }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    fun selectTab(tab: CommishTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun openBoxScore(game: ScheduledGame?) {
        _uiState.update { it.copy(selectedBoxScoreGame = game) }
    }

    fun openTeamDetail(team: Team?) {
        _uiState.update { it.copy(selectedTeamDetail = team) }
    }

    fun openPlayerDetail(player: Player?) {
        _uiState.update { it.copy(selectedPlayerDetail = player) }
    }

    fun openRebrandEditor(team: Team?, isRelocation: Boolean = false) {
        _uiState.update {
            it.copy(
                selectedTeamDetail = if (team != null) null else it.selectedTeamDetail,
                rebrandTargetTeam = team,
                rebrandIsRelocation = isRelocation
            )
        }
    }

    fun setShowLegacyArchive(show: Boolean) {
        _uiState.update { it.copy(showLegacyArchive = show) }
    }

    fun openScheduleCustomizer(show: Boolean) {
        _uiState.update { it.copy(showScheduleCustomizer = show) }
    }

    fun swapTeamByes(teamAId: String, teamBId: String) {
        val current = _uiState.value.activeLeague ?: return
        if (current.week != 1 || current.schedule.any { it.played }) return
        val sportMeta = SportsConfig.sports[current.sport] ?: SportsConfig.sports.getValue("football")
        val updatedSchedule = com.example.engine.ScheduleEngine.swapTeamByes(
            schedule = current.schedule,
            teams = current.teams,
            players = current.players,
            teamAId = teamAId,
            teamBId = teamBId,
            gamesPerTeam = sportMeta.gamesPerTeam,
            byeWeeksPerTeam = current.alignment.byeWeeksPerTeam,
            lockedMatchups = current.alignment.lockedMatchups
        )
        if (updatedSchedule == null) {
            _uiState.update { it.copy(statusMessage = "Cannot swap byes (locked matchup or same bye week conflict).") }
            return
        }
        val tA = current.teams.find { it.id == teamAId }?.abbreviation ?: "Club A"
        val tB = current.teams.find { it.id == teamBId }?.abbreviation ?: "Club B"
        commitLeague(current.copy(schedule = updatedSchedule), "Swapped bye weeks for $tA and $tB.")
    }

    fun lockPrimeMatchup(week: Int, homeId: String, awayId: String, holidayTag: String) {
        val current = _uiState.value.activeLeague ?: return
        if (current.week != 1 || current.schedule.any { it.played }) return
        if (current.alignment.lockedMatchups.size >= 3 || homeId == awayId) return
        val sportMeta = SportsConfig.sports[current.sport] ?: SportsConfig.sports.getValue("football")
        val newSpec = LockedMatchupSpec(
            id = "lock_${System.currentTimeMillis()}",
            week = week,
            homeId = homeId,
            awayId = awayId,
            holidayTag = holidayTag
        )
        val updatedLocks = current.alignment.lockedMatchups + newSpec
        val regenerated = com.example.engine.ScheduleEngine.generateRegularSchedule(
            teams = current.teams,
            players = current.players,
            gamesPerTeam = sportMeta.gamesPerTeam,
            byeWeeksPerTeam = current.alignment.byeWeeksPerTeam,
            lockedMatchups = updatedLocks
        )
        commitLeague(
            current.copy(
                alignment = current.alignment.copy(lockedMatchups = updatedLocks),
                schedule = regenerated
            ),
            "Locked $holidayTag matchup for Week $week!"
        )
    }

    fun unlockPrimeMatchup(specId: String) {
        val current = _uiState.value.activeLeague ?: return
        if (current.week != 1 || current.schedule.any { it.played }) return
        val sportMeta = SportsConfig.sports[current.sport] ?: SportsConfig.sports.getValue("football")
        val updatedLocks = current.alignment.lockedMatchups.filterNot { it.id == specId }
        val regenerated = com.example.engine.ScheduleEngine.generateRegularSchedule(
            teams = current.teams,
            players = current.players,
            gamesPerTeam = sportMeta.gamesPerTeam,
            byeWeeksPerTeam = current.alignment.byeWeeksPerTeam,
            lockedMatchups = updatedLocks
        )
        commitLeague(
            current.copy(
                alignment = current.alignment.copy(lockedMatchups = updatedLocks),
                schedule = regenerated
            ),
            "Unlocked prime-time matchup."
        )
    }

    fun startNewDynasty(
        commissionerName: String,
        leagueName: String,
        sport: String,
        playerMakeup: String,
        eraId: String,
        archetype: String
    ) {
        val created = LeagueGenerator.createNewLeague(
            commissionerName = commissionerName,
            leagueName = leagueName,
            sport = sport,
            playerMakeup = playerMakeup,
            eraId = eraId,
            archetype = archetype
        )
        _uiState.update {
            it.copy(
                activeLeague = created,
                selectedTab = CommishTab.DESK,
                selectedBoxScoreGame = null,
                selectedTeamDetail = null,
                selectedPlayerDetail = null,
                showLegacyArchive = false,
                statusMessage = "Dynasty launched! Week 1 ready."
            )
        }
        viewModelScope.launch(Dispatchers.IO) {
            persistence.saveActiveLeague(created)
        }
    }

    fun simOneWeek() {
        val current = _uiState.value.activeLeague ?: return
        if (current.activeCrisis != null || current.firedReason != null || current.isRetired) return
        val next = SimEngine.advanceWeek(current)
        commitLeague(next)
    }

    fun simWeeks(count: Int) {
        var state = _uiState.value.activeLeague ?: return
        if (state.activeCrisis != null || state.firedReason != null || state.isRetired) return
        val regWeeks = SportsConfig.totalRegularWeeks(state.sport, state.alignment.byeWeeksPerTeam)
        val maxPlayoffWeek = regWeeks + if (state.alignment.playoffPreset == "pennant_only") 1 else 3
        for (step in 0 until count) {
            if (state.activeCrisis != null || state.firedReason != null) break
            val prevWeek = state.week
            state = SimEngine.advanceWeek(state)
            if (prevWeek > maxPlayoffWeek) break // stop after offseason rollover
        }
        commitLeague(state)
    }

    fun resolveCrisis(option: CrisisOption) {
        val current = _uiState.value.activeLeague ?: return
        if (current.activeCrisis == null) return
        val next = SimEngine.applyCrisisResolution(current, option)
        commitLeague(next, "Decision enacted: ${option.label}")
    }

    fun signBroadcastDeal(deal: BroadcastDeal) {
        val current = _uiState.value.activeLeague ?: return
        if (current.tvHype < deal.marketRequirement) {
            _uiState.update { it.copy(statusMessage = "Requires ${deal.marketRequirement}% TV Hype to sign ${deal.partnerName}.") }
            return
        }
        val deals = current.broadcastDeals
        val updatedDeals = when (deal.slot) {
            "flagshipNetwork" -> deals.copy(flagshipNetwork = deal)
            "cablePackage" -> deals.copy(cablePackage = deal)
            "streamingExclusive" -> deals.copy(streamingExclusive = deal)
            "pacificStreamingSlot" -> deals.copy(pacificStreamingSlot = deal)
            else -> deals
        }
        val news = listOf(
            NewsItem("n_bc_${System.currentTimeMillis()}", current.year, current.week, "BUSINESS", "Signed $${deal.annualValueMillions.toInt()}M/yr deal with ${deal.partnerName}!")
        ) + current.newsTicker
        commitLeague(
            current.copy(
                broadcastDeals = updatedDeals,
                tvHype = (current.tvHype + deal.hypeBonus).coerceIn(0, 100),
                bigMarketApproval = (current.bigMarketApproval + 4).coerceIn(0, 100),
                smallMarketApproval = (current.smallMarketApproval + 4).coerceIn(0, 100),
                newsTicker = news.take(40)
            ),
            "Broadcast deal signed: ${deal.partnerName}"
        )
    }

    fun signSponsorDeal(deal: SponsorDeal) {
        val current = _uiState.value.activeLeague ?: return
        if (current.sponsorTrust < deal.minSponsorTrust) {
            _uiState.update { it.copy(statusMessage = "Requires ${deal.minSponsorTrust}% Sponsor Trust for ${deal.brandName}.") }
            return
        }
        val sponsors = current.leagueSponsors
        val updatedSponsors = when (deal.category) {
            "apparel" -> sponsors.copy(apparel = deal)
            "beverage" -> sponsors.copy(beverage = deal)
            "tech" -> sponsors.copy(tech = deal)
            "betting" -> sponsors.copy(betting = deal)
            else -> sponsors
        }
        val news = listOf(
            NewsItem("n_sp_${System.currentTimeMillis()}", current.year, current.week, "BUSINESS", "Official ${deal.category.uppercase()} partner signed: ${deal.brandName} ($${deal.annualValueMillions.toInt()}M/yr).")
        ) + current.newsTicker
        commitLeague(
            current.copy(
                leagueSponsors = updatedSponsors,
                newsTicker = news.take(40)
            ),
            if (deal.category == "betting") "Betting partner signed (3x Scandal Risk active)" else "Sponsor signed: ${deal.brandName}"
        )
    }

    fun setInsuranceTier(tier: String) {
        val current = _uiState.value.activeLeague ?: return
        val premium = SportsConfig.insurancePremiumForTier(tier, current.leagueInsurance.rateHikeYears)
        commitLeague(
            current.copy(leagueInsurance = current.leagueInsurance.copy(tier = tier, annualPremium = premium)),
            "Insurance updated to ${tier.uppercase()} ($${premium.toInt()}M/yr)"
        )
    }

    fun toggleLeagueRule(ruleId: String) {
        val current = _uiState.value.activeLeague ?: return
        val rules = current.alignment.leagueRules.toMutableList()
        val added = if (ruleId in rules) {
            rules.remove(ruleId)
            false
        } else {
            rules.add(ruleId)
            true
        }
        val ruleMeta = SportsConfig.availableRules.find { it.id == ruleId }
        val news = listOf(
            NewsItem("n_rule_${System.currentTimeMillis()}", current.year, current.week, "BUSINESS", "${if (added) "Adopted" else "Repealed"} league rule: ${ruleMeta?.name ?: ruleId}")
        ) + current.newsTicker
        commitLeague(
            current.copy(
                alignment = current.alignment.copy(leagueRules = rules),
                newsTicker = news.take(40)
            )
        )
    }

    fun toggleConferenceRule(conferenceId: String, ruleId: String) {
        val current = _uiState.value.activeLeague ?: return
        val confMap = current.alignment.conferenceRules.toMutableMap()
        val list = confMap[conferenceId].orEmpty().toMutableList()
        if (ruleId in list) list.remove(ruleId) else list.add(ruleId)
        confMap[conferenceId] = list
        commitLeague(current.copy(alignment = current.alignment.copy(conferenceRules = confMap)))
    }

    fun setPlayoffPreset(preset: String) {
        val current = _uiState.value.activeLeague ?: return
        commitLeague(current.copy(alignment = current.alignment.copy(playoffPreset = preset)), "Playoff format updated.")
    }

    fun setWorldChampionshipFormat(format: String) {
        val current = _uiState.value.activeLeague ?: return
        commitLeague(current.copy(alignment = current.alignment.copy(worldChampionshipFormat = format)), "Finals format updated.")
    }

    fun toggleExpansionLotteryBan() {
        val current = _uiState.value.activeLeague ?: return
        val next = !current.alignment.expansionLotteryBan
        commitLeague(current.copy(alignment = current.alignment.copy(expansionLotteryBan = next)))
    }

    fun negotiateEarlyCbaExtension() {
        val current = _uiState.value.activeLeague ?: return
        if (current.leagueCash < 8.0) {
            _uiState.update { it.copy(statusMessage = "Need at least $8M cash to sweeten CBA extension.") }
            return
        }
        val news = listOf(
            NewsItem("n_cba_${System.currentTimeMillis()}", current.year, current.week, "LABOR", "CBA extended by +3 years after early Union summit!")
        ) + current.newsTicker
        commitLeague(
            current.copy(
                leagueCash = current.leagueCash - 8.0,
                cbaYearsLeft = current.cbaYearsLeft + 3,
                unionHappiness = (current.unionHappiness + 10).coerceIn(0, 100),
                lockoutState = current.lockoutState.copy(active = false, stage = 0),
                newsTicker = news.take(40)
            ),
            "CBA extended +3 years (-$8M)"
        )
    }

    fun expandLeague(cityName: String) {
        val current = _uiState.value.activeLeague ?: return
        val tpl = NamePools.expansionPool.find { it.city.equals(cityName, ignoreCase = true) }
        val rng = Random(System.currentTimeMillis())
        val sportMeta = SportsConfig.sports[current.sport] ?: SportsConfig.sports.getValue("football")
        val conf = current.alignment.conferences.firstOrNull() ?: "National"
        val div = current.alignment.divisions.firstOrNull { it.conferenceId == conf } ?: current.alignment.divisions.first()
        val abbr = tpl?.abbr ?: cityName.take(3).uppercase()
        val newTeamId = "team_exp_${current.teams.size}"
        val newTeam = Team(
            id = newTeamId,
            name = tpl?.nickname ?: "Titans",
            city = tpl?.city ?: cityName,
            abbreviation = abbr,
            country = tpl?.country ?: "USA",
            continentBloc = tpl?.continentBloc ?: "NorthAmerica",
            timeZoneBelt = tpl?.timeZoneBelt ?: "UTC-5",
            currencyZone = tpl?.currencyZone ?: "USD",
            marketTier = tpl?.marketTier ?: "medium",
            conferenceId = conf,
            divisionId = div.id,
            stadiumStatus = "Expansion_Temp",
            headCoach = HeadCoach(
                name = "${NamePools.coachFirstNames.random(rng)} ${NamePools.coachLastNames.random(rng)}",
                scheme = SportsConfig.coachSchemes.random(rng)
            ),
            branding = tpl?.let { NamePools.toBranding(it) } ?: TeamBranding(0xFF0EA5E9, 0xFFF59E0B, "shield"),
            cinderellaBuffWeeks = 6
        )
        var counter = current.players.size + 2000
        val newPlayers = (0 until 7).map { idx ->
            LeagueGenerator.generatePlayer(
                id = "pl_${counter++}",
                teamId = newTeamId,
                position = sportMeta.positions[idx % sportMeta.positions.size],
                rating = if (idx == 0 && !current.alignment.expansionLotteryBan) 89 else rng.nextInt(70, 82),
                isGenerational = false,
                playerMakeup = current.playerMakeup,
                currentYear = current.year,
                rng = rng,
                slotIndex = idx
            )
        }
        val news = listOf(
            NewsItem("n_exp_${System.currentTimeMillis()}", current.year, current.week, "BUSINESS", "EXPANSION OFFICIAL: ${newTeam.city} ${newTeam.name} join the league (+$35M expansion fee)!")
        ) + current.newsTicker

        val withExpansion = current.copy(
            leagueCash = current.leagueCash + 35.0,
            peakCash = maxOf(current.peakCash, current.leagueCash + 35.0),
            tvHype = (current.tvHype + 8).coerceIn(0, 100),
            fanSentiment = (current.fanSentiment + 5).coerceIn(0, 100),
            alignment = current.alignment.copy(promisedExpansionCity = null),
            teams = current.teams + newTeam,
            players = current.players + newPlayers,
            newsTicker = news.take(40)
        )
        val realigned = AlignmentEngine.autoRealign(withExpansion)
        val expandedFinal = realigned.teams.find { it.id == newTeamId } ?: newTeam
        commitLeague(realigned, "${newTeam.city} ${newTeam.name} expanded! Customize their logo.")
        _uiState.update { it.copy(rebrandTargetTeam = expandedFinal, rebrandIsRelocation = false) }
    }

    fun applyTeamRebrand(
        teamId: String,
        newCity: String,
        newName: String,
        newBranding: TeamBranding,
        relocateToTemplate: CityTemplate?
    ) {
        val current = _uiState.value.activeLeague ?: return
        val updatedTeams = current.teams.map { t ->
            if (t.id == teamId) {
                t.copy(
                    city = relocateToTemplate?.city ?: newCity,
                    name = newName,
                    abbreviation = relocateToTemplate?.abbr ?: t.abbreviation,
                    country = relocateToTemplate?.country ?: t.country,
                    continentBloc = relocateToTemplate?.continentBloc ?: t.continentBloc,
                    timeZoneBelt = relocateToTemplate?.timeZoneBelt ?: t.timeZoneBelt,
                    currencyZone = relocateToTemplate?.currencyZone ?: t.currencyZone,
                    marketTier = relocateToTemplate?.marketTier ?: t.marketTier,
                    branding = newBranding
                )
            } else t
        }
        val verb = if (relocateToTemplate != null) "relocated & rebranded to" else "rebranded as"
        val news = listOf(
            NewsItem("n_reb_${System.currentTimeMillis()}", current.year, current.week, "BUSINESS", "BRANDING: Franchise $verb $newCity $newName (+5 Fan Sentiment)!")
        ) + current.newsTicker

        val updatedState = current.copy(
            teams = updatedTeams,
            fanSentiment = (current.fanSentiment + 5).coerceIn(0, 100),
            newsTicker = news.take(40)
        )
        val finalState = if (relocateToTemplate != null || current.teams.find { it.id == teamId }?.city != newCity) {
            AlignmentEngine.autoRealign(updatedState)
        } else updatedState

        _uiState.update { it.copy(rebrandTargetTeam = null, rebrandIsRelocation = false) }
        commitLeague(finalState, "$newCity $newName rebrand complete (+5 Fan Sentiment)")
    }

    fun runAutoRealignment() {
        val current = _uiState.value.activeLeague ?: return
        val realigned = AlignmentEngine.autoRealign(current)
        val msg = realigned.alignment.travelWarning ?: "Auto-Realignment complete (${realigned.alignment.conferences.joinToString(", ")})."
        commitLeague(realigned, msg)
    }

    fun placeTeamInBlindTrust(teamId: String) {
        val current = _uiState.value.activeLeague ?: return
        if (current.leagueCash < 6.0) return
        val updated = current.teams.map {
            if (it.id == teamId) it.copy(blindTrustActive = true, conflictMeter = 0) else it
        }
        val updatedDetail = updated.find { it.id == teamId }
        _uiState.update { it.copy(selectedTeamDetail = updatedDetail) }
        commitLeague(current.copy(leagueCash = current.leagueCash - 6.0, teams = updated), "Blind trust established (-$6M).")
    }

    fun sellLeagueOwnedTeam(teamId: String) {
        val current = _uiState.value.activeLeague ?: return
        val updated = current.teams.map {
            if (it.id == teamId) it.copy(isLeagueOwned = false, blindTrustActive = false, conflictMeter = 0) else it
        }
        val updatedDetail = updated.find { it.id == teamId }
        _uiState.update { it.copy(selectedTeamDetail = updatedDetail) }
        commitLeague(current.copy(leagueCash = current.leagueCash + 25.0, teams = updated), "Franchise sold (+$25M).")
    }

    fun archiveCurrentAndReset(isRetirement: Boolean) {
        val current = _uiState.value.activeLeague ?: return
        val entry = LegacyArchiveEntry(
            id = "leg_${System.currentTimeMillis()}",
            commissionerName = current.commissionerName,
            leagueName = current.leagueName,
            sport = current.sport,
            eraId = current.eraId,
            archetype = current.archetype,
            yearsServed = current.seasonsCompleted.coerceAtLeast(1),
            finalYear = current.year,
            championshipsAwarded = current.championshipsAwarded,
            finalCash = current.leagueCash,
            peakCash = current.peakCash,
            endStatus = if (isRetirement) "RETIRED" else "FIRED",
            reason = current.firedReason ?: "Stepped down honorably after ${current.seasonsCompleted} seasons."
        )
        viewModelScope.launch(Dispatchers.IO) {
            val updatedArchive = persistence.appendLegacyEntry(entry)
            persistence.saveActiveLeague(null)
            _uiState.update {
                it.copy(
                    activeLeague = null,
                    legacyArchive = updatedArchive,
                    selectedBoxScoreGame = null,
                    selectedTeamDetail = null,
                    selectedPlayerDetail = null,
                    showLegacyArchive = true
                )
            }
        }
    }
}
