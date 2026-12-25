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
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

enum class CommishTab(val label: String) {
    DESK("Desk"),
    STANDINGS("League"),
    PLAYERS("Talent"),
    MEDIA("Media"),
    STATS("Stats"),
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
    val showDisciplineDesk: Boolean = false,
    val depthChartTeam: Team? = null,
    val quickEditTeam: Team? = null,
    val showDivisionEditor: Boolean = false,
    val pendingLotteryResult: DraftLotteryResult? = null,
    val draftNightSession: RookieDraftNightSession? = null,
    val showBroadcastHubModal: Boolean = false,
    val showTradeDeadlineDay: Boolean = false,
    val showLeagueHub: Boolean = false,
    val showAwardsGala: Boolean = false,
    val pendingOffseasonAfterGala: Boolean = false,
    val activeAwardsGala: SeasonAwardsGala? = null,
    val showBoardroom: Boolean = false,
    val showRelocationDesk: Boolean = false,
    val showVenuesHub: Boolean = false,
    val showRivalries: Boolean = false,
    val showSaveSlots: Boolean = false,
    val showFreeAgencyDesk: Boolean = false,
    val showPressConference: Boolean = false,
    val liveBroadcastSession: com.example.engine.LiveBroadcastSession? = null,
    val showCoachingCarousel: Boolean = false,
    val showFranchiseHistory: Boolean = false,
    val showRetentionVote: Boolean = false,
    val expansionInitialMode: String = "GLOBAL",
    val saveSlots: List<SaveSlotMeta> = emptyList(),
    val statusMessage: String? = null,
    val persistenceError: String? = null
)

class CommissionerViewModel(application: Application) : AndroidViewModel(application) {
    private val persistence = LeaguePersistence(application)
    private val _uiState = MutableStateFlow(CommissionerUiState())
    val uiState: StateFlow<CommissionerUiState> = _uiState.asStateFlow()

    // Single unbounded FIFO channel guaranteeing strict write/delete/read ordering on Dispatchers.IO
    private val persistenceQueue = Channel<suspend () -> Unit>(capacity = Channel.UNLIMITED)

    @Volatile
    private var pendingNewDynastySlotId: String? = null

    private fun enqueuePersistence(block: suspend () -> Unit) {
        persistenceQueue.trySend(block)
    }

    init {
        viewModelScope.launch(Dispatchers.IO) {
            for (task in persistenceQueue) {
                task()
            }
        }
        enqueuePersistence {
            val saved = persistence.loadActiveLeague()
            val archive = persistence.loadLegacyArchive()
            val slots = persistence.listSaveSlots()
            _uiState.update {
                it.copy(
                    isLoading = false,
                    activeLeague = saved,
                    legacyArchive = archive,
                    saveSlots = slots
                )
            }
        }
    }

    private fun commitLeague(newState: LeagueState?, statusMsg: String? = null) {
        val snapshot = newState
        _uiState.update {
            it.copy(
                activeLeague = snapshot,
                statusMessage = statusMsg
            )
        }
        enqueuePersistence {
            val result = persistence.saveActiveLeague(snapshot)
            result.onSuccess { slots ->
                _uiState.update { it.copy(saveSlots = slots, persistenceError = null) }
            }.onFailure { err ->
                val msg = "Save failed: ${err.message ?: "Unable to write save file."}"
                _uiState.update { it.copy(statusMessage = msg, persistenceError = msg) }
            }
        }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    fun clearPersistenceError() {
        _uiState.update { it.copy(persistenceError = null) }
    }

    fun selectTab(tab: CommishTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun postStatusMessage(message: String) {
        _uiState.update { it.copy(statusMessage = message) }
    }

    fun navigateFromTicker(targetType: String, targetId: String?) {
        val current = _uiState.value.activeLeague ?: return
        when (targetType) {
            "boxScore" -> {
                val game = targetId?.let { id ->
                    current.schedule.find { it.id == id }
                        ?: current.finalsSeries?.games?.find { it.id == id }
                        ?: current.notableArchiveGames.find { it.id == id }
                } ?: current.finalsSeries?.games?.lastOrNull { it.played && it.boxScore != null }
                    ?: current.schedule.lastOrNull { it.played && it.boxScore != null }
                if (game != null) {
                    openBoxScore(game)
                } else {
                    postStatusMessage("No box score available for that headline yet.")
                }
            }
            "player" -> {
                val player = targetId?.let { id -> current.players.find { it.id == id } }
                if (player != null) {
                    openPlayerDetail(player)
                } else {
                    selectTab(CommishTab.PLAYERS)
                }
            }
            "team" -> {
                val team = targetId?.let { id -> current.teams.find { it.id == id } }
                if (team != null) {
                    openDepthChart(team)
                } else {
                    selectTab(CommishTab.STANDINGS)
                }
            }
            "tradeWire" -> openTradeWire(true)
            "stats" -> selectTab(CommishTab.STATS)
        }
    }

    fun importLegacyArchiveJson(json: String) {
        val parsed = com.example.data.DynastyRecords.parseArchiveJson(json)
        val bundle = parsed.getOrElse { err ->
            postStatusMessage("Import failed: ${err.message ?: "Invalid archive JSON."}")
            return
        }
        val mergedEntries = (bundle.legacyArchive + _uiState.value.legacyArchive)
            .distinctBy { it.id }
            .sortedByDescending { it.finalYear }
        val current = _uiState.value.activeLeague
        val updatedLeague = if (current != null && (
                bundle.hallOfFame.isNotEmpty() ||
                    bundle.championshipRings.isNotEmpty() ||
                    bundle.recordBook.isNotEmpty() ||
                    bundle.dynastyMilestones.isNotEmpty()
                )
        ) {
            val mergedHof = (current.hallOfFame + bundle.hallOfFame).distinctBy { it.playerId }
            val mergedRings = (current.championshipRings + bundle.championshipRings)
                .distinctBy { "${it.year}_${it.teamAbbr}" }
            val mergedRecords = current.recordBook.toMutableMap().apply {
                bundle.recordBook.forEach { (k, v) -> if (k !in this) this[k] = v }
            }
            val mergedMilestones = (current.dynastyMilestones + bundle.dynastyMilestones).distinct()
            current.copy(
                hallOfFame = mergedHof,
                championshipRings = mergedRings,
                recordBook = mergedRecords,
                dynastyMilestones = mergedMilestones
            )
        } else {
            current
        }
        _uiState.update {
            it.copy(
                legacyArchive = mergedEntries,
                activeLeague = updatedLeague,
                statusMessage = "Imported ${bundle.legacyArchive.size} plaque(s) & ${bundle.hallOfFame.size} HoF legend(s)."
            )
        }
        enqueuePersistence {
            val savedEntries = persistence.replaceLegacyArchive(mergedEntries)
            _uiState.update { it.copy(legacyArchive = savedEntries) }
            if (updatedLeague != null && updatedLeague !== current) {
                persistence.saveActiveLeague(updatedLeague)
                    .onSuccess { slots ->
                        _uiState.update { it.copy(saveSlots = slots, persistenceError = null) }
                    }
                    .onFailure { err ->
                        val msg = "Save failed: ${err.message ?: "Unable to write imported archive."}"
                        _uiState.update { it.copy(statusMessage = msg, persistenceError = msg) }
                    }
            }
        }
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

    fun openDisciplineDesk(show: Boolean) {
        _uiState.update { it.copy(showDisciplineDesk = show) }
    }

    fun openDepthChart(team: Team?) {
        _uiState.update {
            it.copy(
                selectedTeamDetail = if (team != null) null else it.selectedTeamDetail,
                depthChartTeam = team
            )
        }
    }

    fun ruleOnDisciplineCase(caseId: String, rulingId: String) {
        val current = _uiState.value.activeLeague ?: return
        val ruled = com.example.data.InfractionsData.applyRuling(current, caseId, rulingId)
        val next = ruled.copy(weeklyEventTags = (ruled.weeklyEventTags + "DISCIPLINE").distinct())
        val rulingLabel = com.example.data.InfractionsData.rulingOptions.find { it.id == rulingId }?.label ?: "Enacted"
        commitLeague(next, "Discipline ruling issued: $rulingLabel")
    }

    fun callUpMinorPlayer(playerId: String) {
        val current = _uiState.value.activeLeague ?: return
        val next = com.example.engine.MinorLeagueEngine.callUpPlayer(current, playerId)
        if (next != current) commitLeague(next, "Prospect called up to the major roster!")
    }

    fun optionDownMajorPlayer(playerId: String) {
        val current = _uiState.value.activeLeague ?: return
        val next = com.example.engine.MinorLeagueEngine.optionDownPlayer(current, playerId)
        if (next != current) commitLeague(next, "Player optioned to minor league affiliate!")
    }

    fun upgradeReplayTech() {
        val current = _uiState.value.activeLeague ?: return
        commitLeague(com.example.engine.RosterDepthEngine.upgradeReplayTech(current), "Hawk-Eye / Sky Judge installed (-$6M)!")
    }

    fun adjustRefereePay(raise: Boolean) {
        val current = _uiState.value.activeLeague ?: return
        commitLeague(
            com.example.engine.RosterDepthEngine.adjustRefereePay(current, raise),
            if (raise) "Referee pay raised (+12% Ref Union)." else "Referee pay frozen (-10% Ref Union)."
        )
    }

    fun reprimandRefCrew() {
        val current = _uiState.value.activeLeague ?: return
        commitLeague(com.example.engine.RosterDepthEngine.reprimandCrew(current), "Crew publicly reprimanded (+5% Fans).")
    }

    fun voteOnCommitteeRule(proposal: RuleProposal) {
        val current = _uiState.value.activeLeague ?: return
        val tally = com.example.data.OwnerProfiles.tallyRuleVote(current.teams, proposal)
        val alreadyActive = proposal.id in current.alignment.leagueRules
        val updatedRules = if (tally.passed && !alreadyActive) {
            current.alignment.leagueRules + proposal.id
        } else {
            current.alignment.leagueRules
        }
        val next = if (tally.passed && !alreadyActive) {
            current.copy(
                alignment = current.alignment.copy(leagueRules = updatedRules),
                tvHype = (current.tvHype + proposal.tvHypeMod).coerceIn(0, 100),
                unionHappiness = (current.unionHappiness + proposal.unionMod).coerceIn(0, 100),
                fanSentiment = (current.fanSentiment + proposal.fanMod).coerceIn(0, 100),
                pendingNewlyPassedRules = (current.pendingNewlyPassedRules + proposal.id).distinct(),
                newsTicker = com.example.engine.NewsTickerHelper.prepend(
                    current.newsTicker,
                    NewsItem(
                        "n_rule_${current.year}_${proposal.id}",
                        current.year,
                        current.week,
                        "general",
                        "RULES PASSED (${tally.yesVotes}-${tally.noVotes}): ${proposal.title} enacted!",
                        targetType = "stats",
                        targetId = proposal.id
                    )
                )
            )
        } else {
            current.copy(
                newsTicker = com.example.engine.NewsTickerHelper.prepend(
                    current.newsTicker,
                    NewsItem(
                        "n_rule_${current.year}_${proposal.id}",
                        current.year,
                        current.week,
                        "general",
                        "RULE VOTE (${tally.yesVotes}-${tally.noVotes}): ${proposal.title} ${if (tally.passed) "already active" else "defeated by owners"}.",
                        targetType = "stats",
                        targetId = proposal.id
                    )
                )
            )
        }
        commitLeague(next, "Owner Vote ${tally.yesVotes}–${tally.noVotes}: ${proposal.title} ${if (tally.passed) "PASSED" else "FAILED"}")
    }

    fun openPrDrawer(show: Boolean) {
        _uiState.update { it.copy(showPrDrawer = show) }
    }

    fun openDualMarketModal(show: Boolean) {
        _uiState.update {
            it.copy(
                showDualMarketModal = false,
                showMultiExpansionModal = show,
                expansionInitialMode = if (show) "DUAL" else "GLOBAL"
            )
        }
    }

    fun openMergerModal(show: Boolean) {
        _uiState.update { it.copy(showMergerModal = show) }
    }

    fun openMultiExpansionModal(show: Boolean) {
        _uiState.update {
            it.copy(
                showDualMarketModal = false,
                showMultiExpansionModal = show,
                expansionInitialMode = "GLOBAL"
            )
        }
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
        val cleanedPending = prepared.pendingCrisisActs.filterNot { it.eventKey == key }
        commitLeague(
            prepared.copy(activeCrisis = crisis, pendingCrisisActs = cleanedPending),
            "Triggered $key (Act 1 of ${crisis.totalActs})"
        )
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
        if (com.example.engine.TradeEngine.isDeadlinePassed(current)) {
            _uiState.update { it.copy(statusMessage = "Trade Deadline has passed — rosters are locked!") }
            return
        }
        val traded = com.example.engine.TradeEngine.approveTrade(current, proposalId)
        val next = traded.copy(weeklyEventTags = (traded.weeklyEventTags + "TRADE").distinct())
        commitLeague(next, "Trade approved! Rosters & depth charts updated.")
    }

    fun vetoTrade(proposalId: String) {
        val current = _uiState.value.activeLeague ?: return
        val next = com.example.engine.TradeEngine.vetoTrade(current, proposalId)
        commitLeague(next, "Trade vetoed (-10 Union, -10 Big Market).")
    }

    fun openQuickEditTeam(team: Team?) {
        _uiState.update { it.copy(quickEditTeam = team) }
    }

    fun updateTeamQuickIdentity(teamId: String, newName: String, newNickname: String) {
        val current = _uiState.value.activeLeague ?: return
        val updatedTeams = current.teams.map { t ->
            if (t.id == teamId) t.copy(name = newName, nickname = newNickname) else t
        }
        val refreshedDetail = _uiState.value.selectedTeamDetail?.let { sel ->
            if (sel.id == teamId) updatedTeams.find { it.id == teamId } else sel
        }
        _uiState.update { it.copy(quickEditTeam = null, selectedTeamDetail = refreshedDetail) }
        commitLeague(current.copy(teams = updatedTeams), "Updated $newName ($newNickname) & logo monogram!")
    }

    fun updatePlayerNickname(playerId: String, newNickname: String) {
        val current = _uiState.value.activeLeague ?: return
        val cleaned = newNickname.trim().ifBlank { null }
        val updatedPlayers = current.players.map { p ->
            if (p.id == playerId) p.copy(nickname = cleaned) else p
        }
        val refreshedDetail = updatedPlayers.find { it.id == playerId }
        _uiState.update { it.copy(selectedPlayerDetail = refreshedDetail) }
        commitLeague(
            current.copy(players = updatedPlayers),
            if (cleaned != null) "Nickname set to \"$cleaned\"!" else "Nickname cleared."
        )
    }

    fun openDivisionEditor(show: Boolean) {
        _uiState.update { it.copy(showDivisionEditor = show) }
    }

    fun saveCustomAlignment(
        conferences: List<String>,
        divisions: List<Division>,
        updatedTeams: List<Team>
    ) {
        val current = _uiState.value.activeLeague ?: return
        val warnings = AlignmentEngine.evaluateDivisionWarnings(conferences, divisions, updatedTeams)
        val confRules = conferences.associateWith { current.alignment.conferenceRules[it].orEmpty() }
        val news = listOf(
            NewsItem(
                id = "n_dived_${System.currentTimeMillis()}",
                year = current.year,
                week = current.week,
                category = "BUSINESS",
                headline = "CUSTOM REALIGNMENT: ${conferences.size} conferences, ${divisions.size} divisions approved${if (warnings.isNotEmpty()) " (${warnings.size} travel/rival alert(s))." else "."}"
            )
        ) + current.newsTicker
        _uiState.update { it.copy(showDivisionEditor = false) }
        commitLeague(
            current.copy(
                teams = updatedTeams,
                alignment = current.alignment.copy(
                    conferences = conferences,
                    divisions = divisions,
                    conferenceRules = confRules,
                    travelWarning = warnings.firstOrNull()
                ),
                newsTicker = news.take(40)
            ),
            "Alignment saved (${conferences.size} Conf • ${divisions.size} Div)!"
        )
    }

    fun startOffseasonWizard() {
        val current = _uiState.value.activeLeague ?: return
        // Show the Annual Awards Gala first when entering offseason for a fresh season
        if (current.lastAwardsGala?.year != current.year && current.lockoutState.stage < 3) {
            val (withGala, gala) = com.example.engine.AwardsGalaEngine.recordGala(current)
            commitLeague(withGala)
            _uiState.update {
                it.copy(
                    showAwardsGala = true,
                    activeAwardsGala = gala,
                    pendingOffseasonAfterGala = true
                )
            }
            return
        }
        val next = com.example.engine.OffseasonEngine.startOffseasonWizard(current)
        commitLeague(next)
    }

    fun proceedFromGalaToOffseason() {
        val current = _uiState.value.activeLeague ?: return
        _uiState.update {
            it.copy(
                showAwardsGala = false,
                pendingOffseasonAfterGala = false
            )
        }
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

    fun ruleOnHofNominee(playerId: String, endorse: Boolean) {
        val current = _uiState.value.activeLeague ?: return
        val next = com.example.engine.HallOfFameEngine.applyCommitteeRuling(current, playerId, endorse)
        val msg = if (endorse) {
            "Committee endorsed induction (+8 Union, -6 Fans)."
        } else {
            "Strict standards upheld (+8 Sponsors, +6 Fans, -6 Union)."
        }
        commitLeague(next, msg)
    }

    fun conductJerseyCeremony(playerId: String) {
        val current = _uiState.value.activeLeague ?: return
        val next = com.example.engine.JerseyRetirementEngine.conductCeremony(current, playerId)
        commitLeague(next, "Jersey raised to the rafters! (+8 Fans, +10% Merch)")
    }

    fun setSimPace(pace: String) {
        val current = _uiState.value.activeLeague ?: return
        val profile = com.example.engine.CrisisDirector.paceProfileFor(pace)
        commitLeague(
            current.copy(simPace = profile.id),
            "Simulation Pace set to ${profile.label} (Max ${profile.maxCrisesPerSeason}/yr, ${profile.cooldownWeeks}-wk cooldown)."
        )
    }

    fun focusActiveCrisis() {
        _uiState.update {
            it.copy(
                selectedBoxScoreGame = null,
                showDebugEventTester = false,
                showRetirementModal = false,
                selectedTab = CommishTab.DESK
            )
        }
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

    fun openDraftLotteryBroadcast() {
        val current = _uiState.value.activeLeague ?: return
        val drawn = com.example.engine.DraftPickEngine.drawLottery(current)
        _uiState.update { it.copy(pendingLotteryResult = drawn) }
    }

    fun dismissDraftLotteryBroadcast() {
        _uiState.update { it.copy(pendingLotteryResult = null) }
    }

    fun completeOffseasonStep10(lotteryResult: DraftLotteryResult? = null) {
        val current = _uiState.value.activeLeague ?: return
        val next = com.example.engine.OffseasonEngine.completeStep10AndLaunchNextSeason(
            state = current,
            lotteryResult = lotteryResult
        )
        _uiState.update { it.copy(pendingLotteryResult = null, draftNightSession = null) }
        commitLeague(next, "Draft complete — Welcome to ${next.year}!")
    }

    fun launchRookieDraftNight(lotteryResult: DraftLotteryResult) {
        val current = _uiState.value.activeLeague ?: return
        val res = com.example.engine.RookieDraftEngine.createSession(current, lotteryResult)
        val initialOffer = com.example.engine.RookieDraftEngine.checkForTradeUpOffer(res.session, current)
        _uiState.update {
            it.copy(
                pendingLotteryResult = null,
                draftNightSession = res.session.copy(pendingTradeUp = initialOffer)
            )
        }
    }

    fun draftSimNextPick() {
        val current = _uiState.value.activeLeague ?: return
        val sess = _uiState.value.draftNightSession ?: return
        val next = com.example.engine.RookieDraftEngine.makeCurrentPick(sess, current)
        _uiState.update { it.copy(draftNightSession = next) }
    }

    fun draftSelectProspect(prospectId: String) {
        val current = _uiState.value.activeLeague ?: return
        val sess = _uiState.value.draftNightSession ?: return
        val next = com.example.engine.RookieDraftEngine.makeCurrentPick(sess, current, chosenProspectId = prospectId)
        _uiState.update { it.copy(draftNightSession = next) }
    }

    fun draftSimToNextTrade() {
        val current = _uiState.value.activeLeague ?: return
        val sess = _uiState.value.draftNightSession ?: return
        val next = com.example.engine.RookieDraftEngine.simToNextEventOrTrade(sess, current)
        _uiState.update { it.copy(draftNightSession = next) }
    }

    fun draftSimRestOfDraft() {
        val current = _uiState.value.activeLeague ?: return
        val sess = _uiState.value.draftNightSession ?: return
        val next = com.example.engine.RookieDraftEngine.simRestOfDraft(sess, current)
        _uiState.update { it.copy(draftNightSession = next) }
    }

    fun draftAcceptTradeUp() {
        val sess = _uiState.value.draftNightSession ?: return
        val next = com.example.engine.RookieDraftEngine.acceptTradeUp(sess)
        _uiState.update { it.copy(draftNightSession = next, statusMessage = "On-the-Clock Trade-Up executed!") }
    }

    fun draftDeclineTradeUp() {
        val sess = _uiState.value.draftNightSession ?: return
        val next = com.example.engine.RookieDraftEngine.declineTradeUp(sess)
        _uiState.update { it.copy(draftNightSession = next) }
    }

    fun finalizeDraftNight() {
        val current = _uiState.value.activeLeague ?: return
        val sess = _uiState.value.draftNightSession ?: return
        val next = com.example.engine.OffseasonEngine.completeStep10AndLaunchNextSeason(
            state = current,
            draftSession = sess
        )
        _uiState.update { it.copy(draftNightSession = null, pendingLotteryResult = null) }
        commitLeague(next, "Rookie Draft finalized — Welcome to ${next.year}!")
    }

    fun dismissDraftNight() {
        _uiState.update { it.copy(draftNightSession = null) }
    }

    fun openBroadcastHubModal(show: Boolean) {
        _uiState.update { it.copy(showBroadcastHubModal = show) }
    }

    fun signNegotiatedBroadcast(deal: BroadcastDeal, contractYears: Int, clauseMode: String) {
        val current = _uiState.value.activeLeague ?: return
        if (current.tvHype < deal.marketRequirement) {
            _uiState.update { it.copy(statusMessage = "Requires ${deal.marketRequirement}% TV Hype for ${deal.partnerName}.") }
            return
        }
        val next = com.example.engine.RevenueNegotiationEngine.applyNegotiatedBroadcast(current, deal, contractYears, clauseMode)
        commitLeague(next, "Signed ${deal.partnerName} (${contractYears}y ${clauseMode.uppercase()}) • Cap boosted!")
    }

    fun counterPitchSponsor(deal: SponsorDeal) {
        val current = _uiState.value.activeLeague ?: return
        if (current.sponsorTrust < deal.minSponsorTrust) {
            _uiState.update { it.copy(statusMessage = "Requires ${deal.minSponsorTrust}% Sponsor Trust for ${deal.brandName}.") }
            return
        }
        val result = com.example.engine.RevenueNegotiationEngine.attemptSponsorCounterPitch(current, deal)
        commitLeague(result.nextState, result.message)
    }

    fun openTradeDeadlineDay(show: Boolean) {
        val current = _uiState.value.activeLeague ?: return
        if (show) {
            val prepped = if (current.tradeProposals.none { it.status == "PENDING" }) {
                val (rumors, proposals, news) = com.example.engine.TradeEngine.generateWeeklyTradeActivity(current)
                current.copy(
                    tradeRumors = rumors,
                    tradeProposals = proposals,
                    newsTicker = (news + current.newsTicker).take(40)
                )
            } else current
            _uiState.update { it.copy(showDebugEventTester = false, showTradeDeadlineDay = true) }
            commitLeague(prepped)
        } else {
            _uiState.update { it.copy(showTradeDeadlineDay = false) }
        }
    }

    fun generateLiveDeadlineTrade() {
        val current = _uiState.value.activeLeague ?: return
        if (com.example.engine.TradeEngine.isDeadlinePassed(current)) return
        val (rumors, proposals, news) = com.example.engine.TradeEngine.generateWeeklyTradeActivity(current)
        commitLeague(
            current.copy(
                tradeRumors = rumors,
                tradeProposals = proposals,
                newsTicker = (news + current.newsTicker).take(40)
            )
        )
    }

    fun resolveOwnerInterferenceCall(call: OwnerInterferenceCall, greenlight: Boolean) {
        val current = _uiState.value.activeLeague ?: return
        val next = com.example.engine.TradeDeadlineEngine.applyOwnerInterferenceDecision(current, call, greenlight)
        commitLeague(
            next,
            if (greenlight) "Blockbuster greenlit (+10 Owners, -8 Union)!" else "Collusion vetoed (+10 Small, -12 Big)!"
        )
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
        archetype: String,
        startCash: Double? = null,
        salaryCap: Double? = null,
        revenueSharingRate: Int = 20,
        teamCount: Int? = null,
        simPace: String = "balanced",
        targetSlotId: String = pendingNewDynastySlotId ?: persistence.getActiveSlotId()
    ) {
        val cleanSlot = targetSlotId.filter { it.isLetterOrDigit() || it == '_' }.ifBlank { "slot_1" }
        pendingNewDynastySlotId = null
        val created = LeagueGenerator.createNewLeague(
            commissionerName = commissionerName,
            leagueName = leagueName,
            sport = sport,
            playerMakeup = playerMakeup,
            eraId = eraId,
            archetype = archetype,
            customStartCash = startCash,
            customSalaryCap = salaryCap,
            customRevenueSharing = revenueSharingRate,
            customTeamCount = teamCount,
            simPace = simPace
        ).copy(activeSaveSlotId = cleanSlot)
        _uiState.update {
            it.copy(
                activeLeague = created,
                selectedTab = CommishTab.DESK,
                selectedBoxScoreGame = null,
                selectedTeamDetail = null,
                selectedPlayerDetail = null,
                showLegacyArchive = false,
                persistenceError = null,
                statusMessage = "Dynasty launched in ${cleanSlot.uppercase().replace("_", " ")}! Week 1 ready."
            )
        }
        enqueuePersistence {
            persistence.saveLeagueToSlot(cleanSlot, created)
                .onSuccess { slots ->
                    _uiState.update { it.copy(saveSlots = slots, persistenceError = null) }
                }
                .onFailure { err ->
                    val msg = "Save failed: ${err.message ?: "Unable to write new dynasty."}"
                    _uiState.update { it.copy(statusMessage = msg, persistenceError = msg) }
                }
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
        var next = SimEngine.advanceWeek(current)
        val deadlineWk = com.example.engine.TradeEngine.tradeDeadlineWeek(next)
        if (next.week == deadlineWk && next.lastDeadlineDayYear != next.year && next.firedReason == null && next.activeCrisis == null) {
            next = next.copy(lastDeadlineDayYear = next.year)
            _uiState.update { it.copy(showTradeDeadlineDay = true) }
        }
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
            val deadlineWk = com.example.engine.TradeEngine.tradeDeadlineWeek(state)
            if (state.week == deadlineWk && state.lastDeadlineDayYear != state.year && state.firedReason == null) {
                state = state.copy(lastDeadlineDayYear = state.year)
                _uiState.update { it.copy(showTradeDeadlineDay = true) }
                break
            }
            if (prevWeek > maxPlayoffWeek) break // stop after offseason rollover
        }
        commitLeague(state)
    }

    fun simUntilNextEvent() {
        val current = _uiState.value.activeLeague ?: return
        if (current.activeCrisis != null || current.firedReason != null || current.isRetired) return
        val maxPlayoffWeek = com.example.engine.PostseasonEngine.maxPlayoffWeekFor(current)
        if (current.week > maxPlayoffWeek || current.lockoutState.stage == 3) {
            commitLeague(com.example.engine.OffseasonEngine.startOffseasonWizard(current))
            return
        }
        val result = com.example.engine.SimEventPauseHelper.simUntilNextEvent(current)
        if (result.openDeadlineDay) {
            _uiState.update { it.copy(showTradeDeadlineDay = true) }
        }
        commitLeague(result.state, result.pauseReason)
    }

    fun resolveCrisis(option: CrisisOption) {
        val current = _uiState.value.activeLeague ?: return
        val active = current.activeCrisis ?: return
        val resolvedKey = active.eventKey
        val next = SimEngine.applyCrisisResolution(current, option)
        val queuedAct = next.pendingCrisisActs.find { it.eventKey == resolvedKey && it.nextAct == option.nextAct }
        val toastMsg = if (queuedAct != null) {
            "Decision enacted • Act ${queuedAct.nextAct} of ${queuedAct.totalActs} develops in ${queuedAct.weeksUntilDue} wk${if (queuedAct.weeksUntilDue > 1) "s" else ""}."
        } else {
            "Decision enacted: ${option.label}"
        }
        commitLeague(next, toastMsg)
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
        val news = com.example.engine.NewsTickerHelper.prepend(
            current.newsTicker,
            NewsItem(
                "n_rc_${System.currentTimeMillis()}",
                current.year,
                current.week,
                "BUSINESS",
                headline,
                targetType = "stats",
                targetId = vote.ruleId
            )
        )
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
        val realigned = com.example.engine.MergerAndExpansionEngine.syncAfterTeamCountChange(
            AlignmentEngine.autoRealign(expandedState),
            rng
        )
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
            NewsItem(
                "n_rule_${System.currentTimeMillis()}",
                current.year,
                current.week,
                "BUSINESS",
                "${if (added) "Adopted" else "Repealed"} league rule: ${ruleMeta?.name ?: ruleId}",
                targetType = "stats",
                targetId = ruleId
            )
        ) + current.newsTicker
        val ruleLabel = ruleMeta?.name ?: ruleId
        val nextPending = if (added) (current.pendingNewlyPassedRules + ruleId).distinct() else current.pendingNewlyPassedRules
        val withRule = current.copy(
            alignment = current.alignment.copy(leagueRules = rules),
            leagueSponsors = updatedSponsors,
            pendingNewlyPassedRules = nextPending,
            newsTicker = com.example.engine.NewsTickerHelper.cap(news)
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
        val added = if (ruleId in list) {
            list.remove(ruleId)
            false
        } else {
            list.add(ruleId)
            true
        }
        confMap[conferenceId] = list
        val nextPending = if (added) (current.pendingNewlyPassedRules + ruleId).distinct() else current.pendingNewlyPassedRules
        val ruleLabel = com.example.engine.SeasonAnalyticsEngine.ruleDisplayName(ruleId)
        val news = com.example.engine.NewsTickerHelper.prepend(
            current.newsTicker,
            NewsItem(
                "n_crule_${System.currentTimeMillis()}",
                current.year,
                current.week,
                "general",
                "${if (added) "Enacted" else "Repealed"} $conferenceId rule: $ruleLabel",
                targetType = "stats",
                targetId = ruleId
            )
        )
        commitLeague(
            current.copy(
                alignment = current.alignment.copy(conferenceRules = confMap),
                pendingNewlyPassedRules = nextPending,
                newsTicker = news
            )
        )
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
        val tpl = NamePools.findMarketTemplate(cityName)
        val rng = Random(System.currentTimeMillis())
        val sportMeta = SportsConfig.sports[current.sport] ?: SportsConfig.sports.getValue("football")
        val conf = current.alignment.conferences.firstOrNull() ?: "National"
        val div = current.alignment.divisions.firstOrNull { it.conferenceId == conf } ?: current.alignment.divisions.first()
        val abbr = tpl?.abbr ?: cityName.take(3).uppercase()
        val newTeamId = "team_exp_${current.teams.size}_${rng.nextInt(100, 999)}"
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
        val realigned = com.example.engine.MergerAndExpansionEngine.syncAfterTeamCountChange(
            AlignmentEngine.autoRealign(withExpansion),
            rng
        )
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
        customTeams: Map<String, Pair<String, TeamBranding>> = emptyMap(),
        indemnityCities: Set<String> = emptySet(),
        overrideExclusivity: Boolean = false
    ) {
        val current = _uiState.value.activeLeague ?: return
        val expanded = com.example.engine.MergerAndExpansionEngine.executeMultiTeamExpansionDraft(
            state = current,
            selectedCities = cities,
            protectionLimit = protectionLimit,
            maxLossesPerTeam = maxLossesPerTeam,
            expansionLotteryBan = expansionLotteryBan,
            customTeams = customTeams,
            indemnityCities = indemnityCities,
            overrideExclusivity = overrideExclusivity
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

    fun startNewDynastyReset() {
        val activeSlot = _uiState.value.activeLeague?.activeSaveSlotId ?: persistence.getActiveSlotId()
        enqueuePersistence {
            persistence.deleteSaveSlot(activeSlot)
                .onSuccess { remaining ->
                    _uiState.update {
                        it.copy(
                            activeLeague = null,
                            saveSlots = remaining,
                            selectedBoxScoreGame = null,
                            selectedTeamDetail = null,
                            selectedPlayerDetail = null,
                            showRetirementModal = false,
                            showDebugEventTester = false,
                            showLegacyArchive = false,
                            persistenceError = null
                        )
                    }
                }
                .onFailure { err ->
                    val msg = "Delete failed: ${err.message ?: "Unable to clear active dynasty."}"
                    _uiState.update { it.copy(statusMessage = msg, persistenceError = msg) }
                }
        }
    }

    fun archiveCurrentAndReset(isRetirement: Boolean, successorArchetype: String? = null) {
        val current = _uiState.value.activeLeague ?: return
        val slotToClear = current.activeSaveSlotId
        enqueuePersistence {
            val updatedArchive = com.example.data.DynastyRecords.archiveCommissionerCareer(
                persistence = persistence,
                league = current,
                status = if (isRetirement) "Retired" else "Fired",
                successorArchetype = successorArchetype
            )
            persistence.deleteSaveSlot(slotToClear)
                .onSuccess { remaining ->
                    _uiState.update {
                        it.copy(
                            activeLeague = null,
                            legacyArchive = updatedArchive,
                            saveSlots = remaining,
                            selectedBoxScoreGame = null,
                            selectedTeamDetail = null,
                            selectedPlayerDetail = null,
                            showRetirementModal = false,
                            showDebugEventTester = false,
                            showLegacyArchive = true,
                            persistenceError = null
                        )
                    }
                }
                .onFailure { err ->
                    val msg = "Archive reset failed: ${err.message ?: "Unable to clear save slot."}"
                    _uiState.update {
                        it.copy(
                            legacyArchive = updatedArchive,
                            statusMessage = msg,
                            persistenceError = msg
                        )
                    }
                }
        }
    }

    // --- Commissioner Suite Hub, Awards Gala, Boardroom, Relocation, Rivalries, Save Slots & Feedback ---

    fun openLeagueHub(show: Boolean) {
        _uiState.update { it.copy(showLeagueHub = show) }
    }

    fun openAwardsGala(show: Boolean) {
        val current = _uiState.value.activeLeague ?: run {
            _uiState.update { it.copy(showAwardsGala = false, pendingOffseasonAfterGala = false) }
            return
        }
        if (show) {
            val gala = current.lastAwardsGala ?: com.example.engine.AwardsGalaEngine.generateGala(current)
            _uiState.update {
                it.copy(
                    showLeagueHub = false,
                    showAwardsGala = true,
                    activeAwardsGala = gala,
                    pendingOffseasonAfterGala = false
                )
            }
        } else {
            _uiState.update { it.copy(showAwardsGala = false, pendingOffseasonAfterGala = false) }
        }
    }

    fun openBoardroom(show: Boolean) {
        _uiState.update { it.copy(showLeagueHub = false, showBoardroom = show) }
    }

    fun lobbyBoardOwner(teamId: String, action: com.example.engine.BoardLobbyAction) {
        val current = _uiState.value.activeLeague ?: return
        val next = com.example.engine.BoardroomEngine.lobbyOwner(current, teamId, action)
        if (next != current) commitLeague(next, "Owner summit complete (${action.label}).")
    }

    fun openRelocationDesk(show: Boolean) {
        _uiState.update { it.copy(showLeagueHub = false, showRelocationDesk = false, showVenuesHub = show) }
    }

    fun generateRelocationBid() {
        val current = _uiState.value.activeLeague ?: return
        val next = com.example.engine.RelocationEngine.generateBidIfNeeded(current, Random.Default, force = true)
        val msg = if (next.pendingRelocationBids.size > current.pendingRelocationBids.size) {
            "New stadium funding & relocation petition filed!"
        } else {
            "Maximum pending petitions already on the docket."
        }
        commitLeague(next, msg)
    }

    fun resolveRelocationSubsidy(bidId: String) {
        val current = _uiState.value.activeLeague ?: return
        commitLeague(com.example.engine.RelocationEngine.approvePublicSubsidy(current, bidId), "Public stadium deal approved.")
    }

    fun resolveRelocationPrivate(bidId: String) {
        val current = _uiState.value.activeLeague ?: return
        commitLeague(com.example.engine.RelocationEngine.forcePrivateFunding(current, bidId), "Private arena funding mandated.")
    }

    fun resolveRelocationApproveMove(bidId: String) {
        val current = _uiState.value.activeLeague ?: return
        commitLeague(com.example.engine.RelocationEngine.approveRelocation(current, bidId), "Franchise relocation approved!")
    }

    fun resolveRelocationReject(bidId: String) {
        val current = _uiState.value.activeLeague ?: return
        commitLeague(com.example.engine.RelocationEngine.rejectBid(current, bidId), "Relocation bid blocked by Board.")
    }

    fun openRivalries(show: Boolean) {
        if (show) {
            val current = _uiState.value.activeLeague
            if (current != null && current.rivalries.isEmpty()) {
                commitLeague(com.example.engine.RivalryEngine.ensureSeedRivalries(current))
            }
        }
        _uiState.update { it.copy(showLeagueHub = false, showRivalries = show) }
    }

    fun openSaveSlots(show: Boolean) {
        if (show) {
            enqueuePersistence {
                val slots = persistence.listSaveSlots()
                _uiState.update { it.copy(showLeagueHub = false, showSaveSlots = true, saveSlots = slots) }
            }
        } else {
            _uiState.update { it.copy(showSaveSlots = false) }
        }
    }

    fun saveCurrentToSlot(slotId: String) {
        val current = _uiState.value.activeLeague ?: return
        val clean = slotId.filter { it.isLetterOrDigit() || it == '_' }.ifBlank { "slot_1" }
        val stamped = current.copy(activeSaveSlotId = clean)
        enqueuePersistence {
            persistence.saveLeagueToSlot(clean, stamped)
                .onSuccess { updatedSlots ->
                    _uiState.update {
                        it.copy(
                            activeLeague = stamped,
                            saveSlots = updatedSlots,
                            persistenceError = null,
                            statusMessage = "Saved to ${clean.uppercase().replace("_", " ")}."
                        )
                    }
                }
                .onFailure { err ->
                    val msg = "Save failed: ${err.message ?: "Unable to write slot."}"
                    _uiState.update {
                        it.copy(
                            statusMessage = msg,
                            persistenceError = msg
                        )
                    }
                }
        }
    }

    fun loadLeagueFromSlot(slotId: String) {
        val clean = slotId.filter { it.isLetterOrDigit() || it == '_' }.ifBlank { "slot_1" }
        enqueuePersistence {
            val loaded = persistence.loadLeagueFromSlot(clean)
            if (loaded != null) {
                persistence.setActiveSlotId(clean)
                    .onFailure { err ->
                        val msg = "Failed to switch active slot pointer: ${err.message ?: "Storage error"}"
                        _uiState.update { it.copy(statusMessage = msg, persistenceError = msg) }
                    }
                val slots = persistence.listSaveSlots()
                pendingNewDynastySlotId = null
                _uiState.update {
                    it.copy(
                        activeLeague = loaded,
                        saveSlots = slots,
                        showSaveSlots = false,
                        persistenceError = null,
                        statusMessage = "Loaded ${loaded.leagueName} (${clean.uppercase().replace("_", " ")})."
                    )
                }
            } else {
                val msg = "Could not load ${clean.uppercase().replace("_", " ")} — save file missing or unreadable."
                _uiState.update { it.copy(statusMessage = msg, persistenceError = msg) }
            }
        }
    }

    fun deleteSaveSlot(slotId: String) {
        val clean = slotId.filter { it.isLetterOrDigit() || it == '_' }.ifBlank { "slot_1" }
        val wasActiveInUi = _uiState.value.activeLeague?.activeSaveSlotId == clean
        enqueuePersistence {
            persistence.deleteSaveSlot(clean)
                .onSuccess { remaining ->
                    val clearedActive = wasActiveInUi || remaining.none { it.isActive }
                    if (clearedActive) pendingNewDynastySlotId = null
                    _uiState.update {
                        it.copy(
                            activeLeague = if (clearedActive) null else it.activeLeague,
                            saveSlots = remaining,
                            showSaveSlots = if (clearedActive) false else it.showSaveSlots,
                            showLeagueHub = if (clearedActive) false else it.showLeagueHub,
                            selectedBoxScoreGame = if (clearedActive) null else it.selectedBoxScoreGame,
                            selectedTeamDetail = if (clearedActive) null else it.selectedTeamDetail,
                            selectedPlayerDetail = if (clearedActive) null else it.selectedPlayerDetail,
                            persistenceError = null,
                            statusMessage = "Cleared ${clean.uppercase().replace("_", " ")}."
                        )
                    }
                }
                .onFailure { err ->
                    val msg = "Delete failed: ${err.message ?: "Unable to delete save slot."}"
                    _uiState.update {
                        it.copy(
                            statusMessage = msg,
                            persistenceError = msg
                        )
                    }
                }
        }
    }

    fun startNewDynastyInSlot(slotId: String) {
        val clean = slotId.filter { it.isLetterOrDigit() || it == '_' }.ifBlank { "slot_1" }
        pendingNewDynastySlotId = clean
        enqueuePersistence {
            persistence.setActiveSlotId(clean)
                .onFailure { err ->
                    val msg = "Failed to select slot: ${err.message ?: "Storage error"}"
                    _uiState.update { it.copy(statusMessage = msg, persistenceError = msg) }
                }
            _uiState.update {
                it.copy(
                    activeLeague = null,
                    showSaveSlots = false,
                    showLeagueHub = false,
                    selectedBoxScoreGame = null,
                    selectedTeamDetail = null,
                    selectedPlayerDetail = null,
                    statusMessage = "Starting new dynasty in ${clean.uppercase().replace("_", " ")}."
                )
            }
        }
    }

    fun setSoundEffectsEnabled(enabled: Boolean) {
        val current = _uiState.value.activeLeague ?: return
        commitLeague(current.copy(soundEffectsEnabled = enabled))
    }

    fun setHapticsEnabled(enabled: Boolean) {
        val current = _uiState.value.activeLeague ?: return
        commitLeague(current.copy(hapticsEnabled = enabled))
    }

    fun unlockExpansionRegion(region: String) {
        val current = _uiState.value.activeLeague ?: return
        val next = com.example.engine.ContinentalExpansionEngine.unlockTerritory(current, region)
        if (next != current) {
            commitLeague(next, "Unlocked ${com.example.data.WorldMarkets.continentLabel(region)} markets!")
        }
    }

    fun createOverseasConference(continentBloc: String) {
        val current = _uiState.value.activeLeague ?: return
        val next = com.example.engine.ContinentalExpansionEngine.createOverseasConference(current, continentBloc)
        if (next != current) {
            val label = com.example.data.WorldMarkets.continentLabel(continentBloc)
            commitLeague(next, "$label Conference launched — World Championship Finals activated!")
        }
    }

    // --- Venues & Relocation Hub ---

    fun openVenuesHub(show: Boolean) {
        _uiState.update { it.copy(showLeagueHub = false, showVenuesHub = show) }
    }

    fun refreshTeamVenue(teamId: String) {
        val current = _uiState.value.activeLeague ?: return
        val next = com.example.engine.StadiumRelocationEngine.applyRoutineRefresh(current, teamId)
        if (next != current) commitLeague(next, "Routine turf & concourse refresh complete (-$4M, +15% condition).")
    }

    fun upgradeTeamLuxurySuites(teamId: String) {
        val current = _uiState.value.activeLeague ?: return
        val next = com.example.engine.StadiumRelocationEngine.applyLuxuryExpansion(current, teamId)
        if (next != current) commitLeague(next, "Luxury Suites & LED Mega-Expansion complete (-$15M, +20% gate rev, +6 Big Mkt).")
    }

    fun negotiateTeamMayor(teamId: String, subsidyPct: Int): Pair<Boolean, String> {
        val current = _uiState.value.activeLeague ?: return false to "No active league."
        val res = com.example.engine.StadiumRelocationEngine.negotiateWithMayor(current, teamId, subsidyPct, Random.Default)
        commitLeague(res.state, if (res.approved) "New $1.5B stadium deal approved!" else "City Council rejected funding — relocation bidding open!")
        return res.approved to res.summary
    }

    fun approveVenueRelocation(teamId: String, option: MunicipalityBidOption) {
        val current = _uiState.value.activeLeague ?: return
        commitLeague(
            com.example.engine.StadiumRelocationEngine.approveRelocation(current, teamId, option),
            "Relocation approved to ${option.city} (+$${option.cashIncentiveMillions.toInt()}M incentive)!"
        )
    }

    fun brokerTeamG4Loan(teamId: String) {
        val current = _uiState.value.activeLeague ?: return
        val next = com.example.engine.StadiumRelocationEngine.brokerG4Loan(current, teamId)
        if (next != current) commitLeague(next, "League G-4 Stadium Loan approved (-$18M) — team stays home!")
    }

    fun vetoTeamRelocation(teamId: String) {
        val current = _uiState.value.activeLeague ?: return
        commitLeague(
            com.example.engine.StadiumRelocationEngine.vetoRelocation(current, teamId),
            "Relocation vetoed (+10 Fan Sentiment, -18 Owner Approval)."
        )
    }

    // --- Free Agency & Cap Desk ---

    fun openFreeAgencyDesk(show: Boolean) {
        _uiState.update { it.copy(showFreeAgencyDesk = show) }
    }

    fun signFreeAgent(playerId: String, teamId: String) {
        val current = _uiState.value.activeLeague ?: return
        val next = com.example.engine.FreeAgencyMarketEngine.signFreeAgent(current, playerId, teamId)
        if (next != current) commitLeague(next, "Free agent signed!")
    }

    fun waivePlayer(playerId: String) {
        val current = _uiState.value.activeLeague ?: return
        val next = com.example.engine.FreeAgencyMarketEngine.waivePlayer(current, playerId)
        if (next != current) commitLeague(next, "Contract waived — cap space cleared!")
    }

    // --- Weekly Press Conference ---

    fun openPressConference(show: Boolean) {
        _uiState.update { it.copy(showPressConference = show) }
    }

    fun answerPressQuestion(question: PressQuestion, option: PressAnswerOption) {
        val current = _uiState.value.activeLeague ?: return
        val next = com.example.engine.PressConferenceEngine.applyAnswer(current, question, option)
        commitLeague(next)
    }

    fun finishPressConference() {
        val current = _uiState.value.activeLeague ?: return
        val completed = com.example.engine.PressConferenceEngine.markCompleted(current)
        _uiState.update { it.copy(showPressConference = false) }
        commitLeague(completed, "Press conference wrapped — quotes filed to League Wire!")
    }

    // --- Deep Gameplay Loops: Broadcast, Economy, Coaching, History, Retention Vote ---

    fun openLiveBroadcast(game: ScheduledGame) {
        val current = _uiState.value.activeLeague ?: return
        val session = com.example.engine.LiveGameBroadcastEngine.buildSession(current, game)
        _uiState.update {
            it.copy(
                showBracketTrophy = false,
                showLeagueHub = false,
                liveBroadcastSession = session
            )
        }
    }

    fun dismissLiveBroadcast() {
        _uiState.update { it.copy(liveBroadcastSession = null) }
    }

    fun finalizeLiveBroadcast(producerChoice: String?) {
        val current = _uiState.value.activeLeague ?: return
        val session = _uiState.value.liveBroadcastSession ?: return
        val box = session.finalBoxScore
        val rawGame = current.schedule.find { it.id == session.game.id }
        val wasAlreadyPlayed = rawGame?.played == true || session.game.boxScore != null && current.finalsSeries?.games?.any { it.id == session.game.id && it.played } == true

        val updatedSchedule = current.schedule.map { g ->
            if (g.id == session.game.id && !g.played) session.game else g
        }
        val updatedFinalsSeries = current.finalsSeries?.let { fs ->
            fs.copy(games = fs.games.map { g -> if (g.id == session.game.id && !g.played) session.game else g })
        }
        val updatedTeams = if (!wasAlreadyPlayed && rawGame != null && !rawGame.isPlayoff) {
            current.teams.map { t ->
                when (t.id) {
                    session.game.homeId -> t.copy(
                        wins = t.wins + if (box.homeScore > box.awayScore) 1 else 0,
                        losses = t.losses + if (box.homeScore < box.awayScore) 1 else 0,
                        ties = t.ties + if (box.homeScore == box.awayScore) 1 else 0,
                        pointsFor = t.pointsFor + box.homeScore,
                        pointsAgainst = t.pointsAgainst + box.awayScore
                    )
                    session.game.awayId -> t.copy(
                        wins = t.wins + if (box.awayScore > box.homeScore) 1 else 0,
                        losses = t.losses + if (box.awayScore < box.homeScore) 1 else 0,
                        ties = t.ties + if (box.awayScore == box.homeScore) 1 else 0,
                        pointsFor = t.pointsFor + box.awayScore,
                        pointsAgainst = t.pointsAgainst + box.homeScore
                    )
                    else -> t
                }
            }
        } else current.teams

        val cashDelta = if (producerChoice == "AD_BREAK") 2.5 else 0.0
        val fanDelta = when (producerChoice) {
            "AD_BREAK" -> -1
            "UNINTERRUPTED" -> 3
            else -> 0
        }
        val hypeDelta = if (producerChoice == "UNINTERRUPTED") 3 else 0
        val nextCash = ((current.leagueCash + cashDelta) * 10.0).toInt() / 10.0
        val nextState = current.copy(
            leagueCash = nextCash,
            peakCash = maxOf(current.peakCash, nextCash),
            fanSentiment = (current.fanSentiment + fanDelta).coerceIn(0, 100),
            tvHype = (current.tvHype + hypeDelta).coerceIn(0, 100),
            schedule = updatedSchedule,
            finalsSeries = updatedFinalsSeries,
            teams = updatedTeams
        )
        _uiState.update {
            it.copy(
                liveBroadcastSession = null,
                selectedBoxScoreGame = session.game
            )
        }
        val note = when (producerChoice) {
            "AD_BREAK" -> "Broadcast complete (+$2.5M ad break revenue)."
            "UNINTERRUPTED" -> "Broadcast complete (+3 Fan Sentiment, +3 TV Hype)."
            else -> "Broadcast final recorded."
        }
        commitLeague(nextState, note)
    }

    fun distributeLuxuryTax() {
        val current = _uiState.value.activeLeague ?: return
        val next = com.example.engine.EconomyCycleEngine.distributeLuxuryTax(current)
        if (next != current) commitLeague(next, next.economyState.lastRedistributionSummary)
    }

    fun openCoachingCarousel(show: Boolean) {
        val current = _uiState.value.activeLeague
        if (show && current != null && current.coachMarket.size < 4) {
            val refreshed = current.copy(coachMarket = com.example.engine.CoachingMarketEngine.ensureCandidates(current))
            commitLeague(refreshed)
        }
        _uiState.update { it.copy(showCoachingCarousel = show) }
    }

    fun hireCoachFromMarket(teamId: String, candidate: CoachCandidate) {
        val current = _uiState.value.activeLeague ?: return
        val next = com.example.engine.CoachingMarketEngine.hireCoach(current, teamId, candidate)
        if (next != current) commitLeague(next, "Hired ${candidate.name} (${candidate.scheme})!")
    }

    fun openFranchiseHistory(show: Boolean) {
        _uiState.update { it.copy(showFranchiseHistory = show) }
    }

    fun openRetentionVote(show: Boolean) {
        _uiState.update { it.copy(showRetentionVote = show) }
    }

    fun executeRetentionVote(pitchId: String): RetentionVoteResult {
        val current = _uiState.value.activeLeague
            ?: return RetentionVoteResult(0, 0, 1, false, "No active league.")
        val (nextState, result) = com.example.engine.RetentionVoteEngine.executeVote(current, pitchId)
        commitLeague(nextState, result.summary)
        return result
    }
}

