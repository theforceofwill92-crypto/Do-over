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
    val showPrDrawer: Boolean = false,
    val showDualMarketModal: Boolean = false,
    val showMergerModal: Boolean = false,
    val showMultiExpansionModal: Boolean = false,
    val showTradeWire: Boolean = false,
    val showBracketTrophy: Boolean = false,
    val showDebugEventTester: Boolean = false,
    val showRetirementModal: Boolean = false,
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

    fun openPrDrawer(show: Boolean) {
        _uiState.update { it.copy(showPrDrawer = show) }
    }

    fun openDualMarketModal(show: Boolean) {
        _uiState.update { it.copy(showDualMarketModal = show) }
    }

    fun openMergerModal(show: Boolean) {
        _uiState.update { it.copy(showMergerModal = show) }
    }

    fun openMultiExpansionModal(show: Boolean) {
        _uiState.update { it.copy(showMultiExpansionModal = show) }
    }

    fun openTradeWire(show: Boolean) {
        _uiState.update { it.copy(showTradeWire = show) }
    }

    fun openBracketTrophy(show: Boolean) {
        _uiState.update { it.copy(showBracketTrophy = show) }
    }

    fun openDebugEventTester(show: Boolean) {
        _uiState.update { it.copy(showDebugEventTester = show) }
    }

    fun openCbaSummit(show: Boolean = true) {
        val current = _uiState.value.activeLeague ?: return
        _uiState.update { it.copy(showDebugEventTester = false) }
        commitLeague(current.copy(cbaSummit = current.cbaSummit.copy(active = show)))
    }

    fun updateCbaClause(clauseId: String, optionIndex: Int) {
        val current = _uiState.value.activeLeague ?: return
        val summit = current.cbaSummit
        val updatedSummit = when (clauseId) {
            "revenueSplit" -> summit.copy(revenueSplitClause = optionIndex)
            "capStructure" -> summit.copy(capStructureClause = optionIndex)
            "scheduleBye" -> summit.copy(scheduleByeClause = optionIndex)
            else -> summit.copy(disciplineClause = optionIndex)
        }
        commitLeague(current.copy(cbaSummit = updatedSummit))
    }

    fun ratifyCbaSummit() {
        val current = _uiState.value.activeLeague ?: return
        val next = com.example.engine.CbaBargainingEngine.ratifyCba(current)
        if (next === current || next.cbaSummit.active) {
            _uiState.update { it.copy(statusMessage = "Both Owners and Union must reach >= 50% approval to ratify.") }
            return
        }
        commitLeague(next, "New 5-Year CBA ratified!")
    }

    fun escalateCbaLockout() {
        val current = _uiState.value.activeLeague ?: return
        val next = com.example.engine.CbaBargainingEngine.escalateLockout(current)
        commitLeague(next, "Lockout escalated to Stage ${next.lockoutState.stage}!")
    }

    fun triggerDebugBatchACrisis(key: String) {
        val current = _uiState.value.activeLeague ?: return
        val (prepared, crisis) = if (com.example.data.CrisisBatchBCatalog.isBatchBKey(key)) {
            com.example.data.CrisisBatchBCatalog.triggerBatchBCrisis(
                key = key,
                act = 1,
                state = current
            )
        } else {
            com.example.data.CrisisBatchACatalog.triggerBatchACrisis(
                key = key,
                act = 1,
                state = current
            )
        }
        _uiState.update { it.copy(showDebugEventTester = false) }
        commitLeague(prepared.copy(activeCrisis = crisis), "Triggered $key (Act 1 of ${crisis.totalActs})")
    }

    fun openRetirementModal(show: Boolean) {
        _uiState.update { it.copy(showRetirementModal = show) }
    }

    fun debugOpenMergerModal() {
        val current = _uiState.value.activeLeague ?: return
        val prepped = com.example.engine.DebugToolsEngine.prepareMergerModalState(current)
        _uiState.update { it.copy(showDebugEventTester = false, showMergerModal = true) }
        commitLeague(prepped, "Rival League Merger Desk ready!")
    }

    fun debugSpawnGenerationalProspect() {
        val current = _uiState.value.activeLeague ?: return
        val next = com.example.engine.DebugToolsEngine.spawnGenerationalProspect(current)
        _uiState.update { it.copy(showDebugEventTester = false) }
        commitLeague(next, "Spawned 95 OVR Generational Prospect!")
    }

    fun debugMutateCash(deltaMillions: Double) {
        val current = _uiState.value.activeLeague ?: return
        val next = com.example.engine.DebugToolsEngine.mutateCash(current, deltaMillions)
        val sign = if (deltaMillions >= 0) "+" else ""
        commitLeague(next, "Cash adjusted ($sign$${deltaMillions.toInt()}M)")
    }

    fun debugBoostApprovals(delta: Int) {
        val current = _uiState.value.activeLeague ?: return
        val next = com.example.engine.DebugToolsEngine.boostAllApprovals(current, delta)
        commitLeague(next, "All stakeholder meters +$delta%!")
    }

    fun debugTriggerOwnerMutiny() {
        val current = _uiState.value.activeLeague ?: return
        _uiState.update { it.copy(showDebugEventTester = false) }
        commitLeague(com.example.engine.DebugToolsEngine.triggerOwnerMutinyTest(current))
    }

    fun debugTriggerConflict100() {
        val current = _uiState.value.activeLeague ?: return
        _uiState.update { it.copy(showDebugEventTester = false) }
        commitLeague(com.example.engine.DebugToolsEngine.triggerConflictOfInterestTest(current))
    }

    fun debugTriggerIntegrityCollapse() {
        val current = _uiState.value.activeLeague ?: return
        _uiState.update { it.copy(showDebugEventTester = false) }
        commitLeague(com.example.engine.DebugToolsEngine.triggerIntegrityCollapseTest(current))
    }

    fun debugFastForwardSeason30() {
        val current = _uiState.value.activeLeague ?: return
        val next = com.example.engine.DebugToolsEngine.fastForwardToSeason30(current)
        _uiState.update { it.copy(showDebugEventTester = false) }
        commitLeague(next, "Fast-forwarded to Season 30! Retirement unlocked.")
    }

    fun toggleSingleTableStandings() {
        val current = _uiState.value.activeLeague ?: return
        val next = !current.alignment.singleTableStandings
        commitLeague(
            current.copy(alignment = current.alignment.copy(singleTableStandings = next)),
            if (next) "Switched to Single-Table League Standings." else "Switched to Conference Standings."
        )
    }

    fun approveTrade(proposalId: String) {
        val current = _uiState.value.activeLeague ?: return
        val next = com.example.engine.TradeEngine.approveTrade(current, proposalId)
        commitLeague(next, "Trade approved and rosters updated!")
    }

    fun vetoTrade(proposalId: String) {
        val current = _uiState.value.activeLeague ?: return
        val next = com.example.engine.TradeEngine.vetoTrade(current, proposalId)
        commitLeague(next, "Trade vetoed for League Reasons (-10 Union, -10 Owners).")
    }

    fun startOffseasonWizard() {
        val current = _uiState.value.activeLeague ?: return
        val next = com.example.engine.OffseasonEngine.startOffseasonWizard(current)
        commitLeague(next)
    }

    fun selectOffseasonStep(step: Int) {
        val current = _uiState.value.activeLeague ?: return
        commitLeague(com.example.engine.OffseasonEngine.goToStep(current, step))
    }

    fun runOffseasonStep1Mint() {
        val current = _uiState.value.activeLeague ?: return
        commitLeague(com.example.engine.OffseasonEngine.executeStep1RingsAndAwards(current), "Championship Ring minted & awards locked!")
    }

    fun castOffseasonHofBallot(playerId: String, induct: Boolean) {
        val current = _uiState.value.activeLeague ?: return
        commitLeague(com.example.engine.OffseasonEngine.castHofBallot(current, playerId, induct))
    }

    fun finishOffseasonStep(step: Int) {
        val current = _uiState.value.activeLeague ?: return
        val next = if (step == 2) {
            com.example.engine.OffseasonEngine.finishStep2Hof(current)
        } else {
            com.example.engine.OffseasonEngine.finishStep(current, step)
        }
        commitLeague(next)
    }

    fun runOffseasonStep3Progression() {
        val current = _uiState.value.activeLeague ?: return
        commitLeague(com.example.engine.OffseasonEngine.executeStep3Progression(current), "Age curves, retirements & stadium aging complete.")
    }

    fun hireOffseasonCoach(teamId: String, scheme: String) {
        val current = _uiState.value.activeLeague ?: return
        commitLeague(com.example.engine.OffseasonEngine.hireCoachScheme(current, teamId, scheme), "Coach scheme updated to $scheme.")
    }

    fun completeOffseasonStep10() {
        val current = _uiState.value.activeLeague ?: return
        val next = com.example.engine.OffseasonEngine.completeStep10AndLaunchNextSeason(current)
        commitLeague(next, "Draft Lottery complete — Welcome to ${next.year}!")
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
        val maxPlayoffWeek = com.example.engine.PostseasonEngine.maxPlayoffWeekFor(current)
        if (current.week > maxPlayoffWeek || current.lockoutState.stage == 3) {
            commitLeague(com.example.engine.OffseasonEngine.startOffseasonWizard(current))
            return
        }
        val next = SimEngine.advanceWeek(current)
        commitLeague(next)
    }

    fun simWeeks(count: Int) {
        var state = _uiState.value.activeLeague ?: return
        if (state.activeCrisis != null || state.firedReason != null || state.isRetired) return
        val maxPlayoffWeek = com.example.engine.PostseasonEngine.maxPlayoffWeekFor(state)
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
        if (option.specialEffect.startsWith("stadium_relocation_auction:")) {
            val tid = option.specialEffect.substringAfter(":")
            val relocatedTeam = next.teams.find { it.id == tid }
            if (relocatedTeam != null) {
                _uiState.update {
                    it.copy(
                        rebrandTargetTeam = relocatedTeam,
                        rebrandIsRelocation = true
                    )
                }
            }
        }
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
        val fanSign = if (deal.fanDelta >= 0) "+${deal.fanDelta}" else "${deal.fanDelta}"
        val news = listOf(
            NewsItem(
                "n_bc_${System.currentTimeMillis()}",
                current.year,
                current.week,
                "BUSINESS",
                "Signed $${deal.annualValueMillions.toInt()}M/yr deal with ${deal.partnerName} ($fanSign% Fans)!"
            )
        ) + current.newsTicker
        commitLeague(
            current.copy(
                broadcastDeals = updatedDeals,
                tvHype = (current.tvHype + deal.hypeBonus).coerceIn(0, 100),
                fanSentiment = (current.fanSentiment + deal.fanDelta).coerceIn(0, 100),
                bigMarketApproval = (current.bigMarketApproval + 4).coerceIn(0, 100),
                smallMarketApproval = (current.smallMarketApproval + 4).coerceIn(0, 100),
                newsTicker = news.take(40)
            ),
            "Broadcast signed: ${deal.partnerName} ($fanSign% Fans)"
        )
    }

    fun signSponsorDeal(deal: SponsorDeal) {
        val current = _uiState.value.activeLeague ?: return
        if (current.sponsorTrust < deal.minSponsorTrust) {
            _uiState.update { it.copy(statusMessage = "Requires ${deal.minSponsorTrust}% Sponsor Trust for ${deal.brandName}.") }
            return
        }
        val cleanDeal = deal.copy(slashedByDemandFailure = false)
        val sponsors = current.leagueSponsors
        val updatedSponsors = when (deal.category) {
            "apparel" -> sponsors.copy(apparel = cleanDeal)
            "beverage" -> sponsors.copy(beverage = cleanDeal)
            "tech" -> sponsors.copy(tech = cleanDeal)
            "betting" -> sponsors.copy(betting = cleanDeal)
            else -> sponsors
        }
        val demandText = cleanDeal.ruleDemandId?.let { rid ->
            val rName = SportsConfig.availableRules.find { it.id == rid }?.name ?: rid
            " (Demands: $rName)"
        } ?: ""
        val news = listOf(
            NewsItem(
                "n_sp_${System.currentTimeMillis()}",
                current.year,
                current.week,
                "BUSINESS",
                "Official ${deal.category.uppercase()} partner signed: ${deal.brandName} ($${deal.annualValueMillions.toInt()}M/yr)$demandText."
            )
        ) + current.newsTicker
        commitLeague(
            current.copy(
                leagueSponsors = updatedSponsors,
                newsTicker = news.take(40)
            ),
            if (deal.category == "betting") "Betting partner signed (3x Scandal Risk active)" else "Sponsor signed: ${deal.brandName}"
        )
    }

    fun refreshSatiricalSponsors() {
        val current = _uiState.value.activeLeague ?: return
        val slate = com.example.data.SatiricalBrandGenerator.generateSponsorSlate()
        commitLeague(
            current.copy(availableSatiricalSponsors = slate),
            "Fresh satirical sponsor bids arrived!"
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

    fun setRevenueSharingRate(rate: Int) {
        val current = _uiState.value.activeLeague ?: return
        val clamped = rate.coerceIn(10, 50)
        val smDelta = when {
            clamped >= 35 -> 3
            clamped <= 10 -> -3
            else -> 0
        }
        val bmDelta = when {
            clamped >= 35 -> -3
            clamped <= 10 -> 3
            else -> 0
        }
        commitLeague(
            current.copy(
                revenueSharingRate = clamped,
                smallMarketApproval = (current.smallMarketApproval + smDelta).coerceIn(0, 100),
                bigMarketApproval = (current.bigMarketApproval + bmDelta).coerceIn(0, 100)
            ),
            "Revenue sharing pool set to $clamped%."
        )
    }

    fun signTeamNamingRights(teamId: String, deal: NamingRightsDeal) {
        val current = _uiState.value.activeLeague ?: return
        val updatedTeams = current.teams.map { t ->
            if (t.id == teamId) t.copy(namingRights = deal) else t
        }
        val updatedTeam = updatedTeams.find { it.id == teamId }
        val news = listOf(
            NewsItem(
                "n_nr_${System.currentTimeMillis()}",
                current.year,
                current.week,
                "BUSINESS",
                "${updatedTeam?.city ?: "Club"} signed Tier-${deal.tier} naming deal: ${deal.sponsorName} ($${deal.annualRevenueMillions.toInt()}M/yr)."
            )
        ) + current.newsTicker
        _uiState.update { it.copy(selectedTeamDetail = if (it.selectedTeamDetail?.id == teamId) updatedTeam else it.selectedTeamDetail) }
        commitLeague(
            current.copy(teams = updatedTeams, newsTicker = news.take(40)),
            "Venue renamed to ${deal.sponsorName}"
        )
    }

    fun executePrAction(action: SportsConfig.PrActionMeta) {
        val current = _uiState.value.activeLeague ?: return
        val uses = current.prActionUsageThisSeason[action.id] ?: 0
        val mult = when (uses) {
            0 -> 1.0
            1 -> 0.6
            else -> 0.3
        }
        val actualFanGain = (action.baseFanGain * mult).toInt().coerceAtLeast(1)
        val updatedUsage = current.prActionUsageThisSeason + (action.id to (uses + 1))
        val news = listOf(
            NewsItem(
                "n_pr_${System.currentTimeMillis()}",
                current.year,
                current.week,
                "PR",
                "PR CAMPAIGN: ${action.title} boosted Fan Sentiment +$actualFanGain% (${(mult * 100).toInt()}% efficacy)."
            )
        ) + current.newsTicker
        val withPr = current.copy(
            leagueCash = ((current.leagueCash - action.costMillions) * 10.0).toInt() / 10.0,
            fanSentiment = (current.fanSentiment + actualFanGain).coerceIn(0, 100),
            sponsorTrust = (current.sponsorTrust + action.sponsorGain).coerceIn(0, 100),
            unionHappiness = (current.unionHappiness + action.unionGain).coerceIn(0, 100),
            tvHype = (current.tvHype + action.tvHypeGain).coerceIn(0, 100),
            bigMarketApproval = (current.bigMarketApproval + action.bigMarketDelta).coerceIn(0, 100),
            prActionUsageThisSeason = updatedUsage,
            newsTicker = news.take(40)
        )
        commitLeague(
            com.example.engine.SportsTalkTickerEngine.recordEvent(
                withPr,
                "PR",
                "${action.title} (+$actualFanGain% Fans)"
            ),
            "${action.title}: +$actualFanGain% Fans (-$${action.costMillions.toInt()}M)"
        )
    }

    fun voteOnSponsorRule(vote: PendingRuleVote, approved: Boolean) {
        val current = _uiState.value.activeLeague ?: return
        val rules = current.alignment.leagueRules.toMutableList()
        if (approved) {
            if (vote.ruleId !in rules) rules.add(vote.ruleId)
        } else {
            rules.remove(vote.ruleId)
        }
        val slash = !approved
        val sp = current.leagueSponsors
        val updatedSponsors = sp.copy(
            apparel = sp.apparel?.let { if (it.id == vote.sponsorId) it.copy(slashedByDemandFailure = slash) else it },
            beverage = sp.beverage?.let { if (it.id == vote.sponsorId) it.copy(slashedByDemandFailure = slash) else it },
            tech = sp.tech?.let { if (it.id == vote.sponsorId) it.copy(slashedByDemandFailure = slash) else it },
            betting = sp.betting?.let { if (it.id == vote.sponsorId) it.copy(slashedByDemandFailure = slash) else it }
        )
        val remainingVotes = current.pendingRuleVotes.filterNot { it.sponsorId == vote.sponsorId && it.ruleId == vote.ruleId }
        val rName = SportsConfig.availableRules.find { it.id == vote.ruleId }?.name ?: vote.ruleId
        val headline = if (approved) {
            "RULES COMMITTEE: Enacted $rName for ${vote.sponsorBrandName} (100% payout secured)."
        } else {
            "RULES COMMITTEE: Rejected $rName — ${vote.sponsorBrandName} slashed payout by 50%!"
        }
        val news = listOf(
            NewsItem("n_rc_${System.currentTimeMillis()}", current.year, current.week, "BUSINESS", headline)
        ) + current.newsTicker
        val withVote = current.copy(
            alignment = current.alignment.copy(leagueRules = rules),
            leagueSponsors = updatedSponsors,
            pendingRuleVotes = remainingVotes,
            sponsorTrust = (current.sponsorTrust + if (approved) 2 else -4).coerceIn(0, 100),
            newsTicker = news.take(40)
        )
        commitLeague(
            com.example.engine.SportsTalkTickerEngine.recordEvent(
                withVote,
                "RULE",
                if (approved) "Enacted $rName for ${vote.sponsorBrandName}" else "Rejected $rName (${vote.sponsorBrandName} slashed 50%)"
            ),
            if (approved) "Rule enacted for ${vote.sponsorBrandName}" else "${vote.sponsorBrandName} payout slashed 50%"
        )
    }

    fun launchDualMarketFranchise(
        targetCity: String,
        nickname: String,
        indemnifyIncumbent: Boolean,
        sharedStadium: Boolean,
        splitMetroTvPool: Boolean
    ) {
        val current = _uiState.value.activeLeague ?: return
        val incumbent = current.teams.firstOrNull { it.city.equals(targetCity, ignoreCase = true) } ?: return
        val rng = Random(System.currentTimeMillis())
        val sportMeta = SportsConfig.sports[current.sport] ?: SportsConfig.sports.getValue("football")
        val netCash = 40.0 - (if (indemnifyIncumbent) 15.0 else 0.0) - (if (!sharedStadium) 10.0 else 0.0)
        val bmDelta = if (indemnifyIncumbent) 4 else -10
        val smDelta = if (indemnifyIncumbent) 2 else -3

        val cleanNick = nickname.trim().ifBlank { "Metros" }
        val abbrCandidate = (targetCity.take(2) + cleanNick.take(1)).uppercase()
        val finalAbbr = if (abbrCandidate == incumbent.abbreviation) {
            (targetCity.take(1) + cleanNick.take(2)).uppercase()
        } else abbrCandidate

        val altConference = current.alignment.conferences.firstOrNull { it != incumbent.conferenceId } ?: incumbent.conferenceId
        val altDiv = current.alignment.divisions.firstOrNull { it.conferenceId == altConference } ?: current.alignment.divisions.first()
        val newTeamId = "team_dual_${current.teams.size}_${rng.nextInt(100, 999)}"
        val newClub = Team(
            id = newTeamId,
            name = cleanNick,
            city = incumbent.city,
            abbreviation = finalAbbr,
            country = incumbent.country,
            continentBloc = incumbent.continentBloc,
            timeZoneBelt = incumbent.timeZoneBelt,
            currencyZone = incumbent.currencyZone,
            marketTier = "big",
            conferenceId = altConference,
            divisionId = altDiv.id,
            stadiumStatus = if (sharedStadium) "Shared" else "Separate_Rival",
            stadiumAge = if (sharedStadium) incumbent.stadiumAge else 0,
            stadiumCondition = if (sharedStadium) incumbent.stadiumCondition else 100,
            localTvModel = if (splitMetroTvPool) "Metro_Pool_Split" else "RSN_Traditional",
            metroPoolSplit = splitMetroTvPool,
            namingRights = com.example.data.SatiricalBrandGenerator.generateNamingRightsCatalog(incumbent.city, rng).first(),
            headCoach = HeadCoach(
                name = "${NamePools.coachFirstNames.random(rng)} ${NamePools.coachLastNames.random(rng)}",
                scheme = SportsConfig.coachSchemes.random(rng)
            ),
            branding = TeamBranding(
                primaryColor = incumbent.branding.secondaryColor,
                secondaryColor = incumbent.branding.primaryColor,
                badgeStyle = "hexagon"
            ),
            cinderellaBuffWeeks = 6
        )

        var counter = current.players.size + 3000
        val newPlayers = (0 until 7).map { idx ->
            LeagueGenerator.generatePlayer(
                id = "pl_${counter++}",
                teamId = newTeamId,
                position = sportMeta.positions[idx % sportMeta.positions.size],
                rating = if (idx == 0 && !current.alignment.expansionLotteryBan) 89 else rng.nextInt(72, 84),
                isGenerational = false,
                playerMakeup = current.playerMakeup,
                currentYear = current.year,
                rng = rng,
                slotIndex = idx
            )
        }

        val updatedTeams = current.teams.map { t ->
            if (t.id == incumbent.id) {
                t.copy(
                    stadiumStatus = if (sharedStadium) "Shared" else t.stadiumStatus,
                    metroPoolSplit = if (splitMetroTvPool) true else t.metroPoolSplit,
                    localTvModel = if (splitMetroTvPool) "Metro_Pool_Split" else t.localTvModel
                )
            } else t
        } + newClub

        val news = listOf(
            NewsItem(
                "n_dual_${System.currentTimeMillis()}",
                current.year,
                current.week,
                "BUSINESS",
                "DUAL MARKET LAUNCHED: ${newClub.city} ${newClub.name} (${if (sharedStadium) "Co-Tenant" else "Separate Rival"} Stadium, ${if (splitMetroTvPool) "Split RSN Pool" else "Sole RSN"})!"
            )
        ) + current.newsTicker

        val expandedState = current.copy(
            leagueCash = current.leagueCash + netCash,
            peakCash = maxOf(current.peakCash, current.leagueCash + netCash),
            bigMarketApproval = (current.bigMarketApproval + bmDelta).coerceIn(0, 100),
            smallMarketApproval = (current.smallMarketApproval + smDelta).coerceIn(0, 100),
            tvHype = (current.tvHype + 7).coerceIn(0, 100),
            teams = updatedTeams,
            players = current.players + newPlayers,
            newsTicker = news.take(40)
        )
        val realigned = AlignmentEngine.autoRealign(expandedState)
        val finalNewClub = realigned.teams.find { it.id == newTeamId } ?: newClub
        _uiState.update {
            it.copy(
                showDualMarketModal = false,
                rebrandTargetTeam = finalNewClub,
                rebrandIsRelocation = false
            )
        }
        commitLeague(realigned, "${newClub.city} ${newClub.name} added to opposite conference (+$${netCash.toInt()}M)!")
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
        val sp = current.leagueSponsors
        val updatedSponsors = sp.copy(
            apparel = sp.apparel?.let { if (it.ruleDemandId == ruleId) it.copy(slashedByDemandFailure = !added) else it },
            beverage = sp.beverage?.let { if (it.ruleDemandId == ruleId) it.copy(slashedByDemandFailure = !added) else it },
            tech = sp.tech?.let { if (it.ruleDemandId == ruleId) it.copy(slashedByDemandFailure = !added) else it },
            betting = sp.betting?.let { if (it.ruleDemandId == ruleId) it.copy(slashedByDemandFailure = !added) else it }
        )
        val ruleMeta = SportsConfig.availableRules.find { it.id == ruleId }
        val news = listOf(
            NewsItem("n_rule_${System.currentTimeMillis()}", current.year, current.week, "BUSINESS", "${if (added) "Adopted" else "Repealed"} league rule: ${ruleMeta?.name ?: ruleId}")
        ) + current.newsTicker
        val ruleLabel = ruleMeta?.name ?: ruleId
        val withRule = current.copy(
            alignment = current.alignment.copy(leagueRules = rules),
            leagueSponsors = updatedSponsors,
            newsTicker = news.take(40)
        )
        commitLeague(
            com.example.engine.SportsTalkTickerEngine.recordEvent(
                withRule,
                "RULE",
                "${if (added) "Adopted" else "Repealed"} $ruleLabel"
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

    fun setFinalsFormat(format: String) {
        val current = _uiState.value.activeLeague ?: return
        commitLeague(current.copy(alignment = current.alignment.copy(finalsFormat = format)), "Finals mode updated.")
    }

    fun setWorldChampionshipFormat(format: String) {
        val current = _uiState.value.activeLeague ?: return
        commitLeague(current.copy(alignment = current.alignment.copy(worldChampionshipFormat = format)), "World Championship format updated.")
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

    fun proposeMerger(outcomeId: String) {
        val current = _uiState.value.activeLeague ?: return
        if (!current.rivalLeague.isActive) return
        val merged = com.example.engine.MergerAndExpansionEngine.executeMerger(current, outcomeId)
        _uiState.update { it.copy(showMergerModal = false) }
        commitLeague(merged, "Merger complete: ${merged.lastMergerOutcome ?: outcomeId}")
    }

    fun runMultiTeamExpansionDraft(
        cities: List<String>,
        protectionLimit: Int,
        maxLossesPerTeam: Int,
        expansionLotteryBan: Boolean,
        customTeams: Map<String, Pair<String, TeamBranding>> = emptyMap()
    ) {
        val current = _uiState.value.activeLeague ?: return
        val expanded = com.example.engine.MergerAndExpansionEngine.executeMultiTeamExpansionDraft(
            state = current,
            selectedCities = cities,
            protectionLimit = protectionLimit,
            maxLossesPerTeam = maxLossesPerTeam,
            expansionLotteryBan = expansionLotteryBan,
            customTeams = customTeams
        )
        _uiState.update { it.copy(showMultiExpansionModal = false) }
        commitLeague(expanded, "Expansion draft complete for ${cities.joinToString(", ")}!")
    }

    fun interveneFlightRisk(playerId: String) {
        val current = _uiState.value.activeLeague ?: return
        val target = current.players.find { it.id == playerId } ?: return
        val updatedPlayers = current.players.map {
            if (it.id == playerId) it.copy(morale = 74, flightRiskWeeks = 0, grievanceTag = null) else it
        }
        val updatedDetail = updatedPlayers.find { it.id == playerId }
        val news = listOf(
            NewsItem("n_ret_${System.currentTimeMillis()}", current.year, current.week, "LABOR", "RETENTION: ${target.name} calmed with -$8M package; Flight Risk cleared!")
        ) + current.newsTicker
        _uiState.update { it.copy(selectedPlayerDetail = updatedDetail) }
        commitLeague(
            current.copy(
                leagueCash = ((current.leagueCash - 8.0) * 10.0).toInt() / 10.0,
                unionHappiness = (current.unionHappiness + 4).coerceIn(0, 100),
                players = updatedPlayers,
                newsTicker = news.take(40)
            ),
            "Retained ${target.name} (-$8M)"
        )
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

    fun archiveCurrentAndReset(isRetirement: Boolean, successorArchetype: String? = null) {
        val current = _uiState.value.activeLeague ?: return
        val score = com.example.engine.EndgameEngine.calculateLegacyScore(current, isFired = !isRetirement)
        val successorNote = successorArchetype?.let {
            " Successor: ${com.example.engine.EndgameEngine.successorLabel(it)}."
        } ?: ""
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
            reason = current.firedReason ?: "Stepped down honorably after ${current.seasonsCompleted} seasons.$successorNote",
            legacyScore = score.finalScore,
            successorArchetype = successorArchetype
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
                    showRetirementModal = false,
                    showDebugEventTester = false,
                    showLegacyArchive = true
                )
            }
        }
    }
}
