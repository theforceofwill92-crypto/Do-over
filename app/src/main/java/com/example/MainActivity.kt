package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.FormatListNumbered
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.LiveTv
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.components.BroadcastHeader
import com.example.ui.modals.*
import com.example.ui.screens.*
import com.example.ui.theme.*
import com.example.viewmodel.CommishTab
import com.example.viewmodel.CommissionerViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CommishSimTheme {
                CommissionerApp()
            }
        }
    }
}

@Composable
fun CommissionerApp(viewModel: CommissionerViewModel = viewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.statusMessage) {
        val msg = uiState.statusMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    if (uiState.isLoading) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = BroadcastAmber)
        }
        return
    }

    val league = uiState.activeLeague

    if (league == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
        ) {
            SetupWizardScreen(
                legacyCount = uiState.legacyArchive.size,
                onOpenLegacyArchive = { viewModel.setShowLegacyArchive(true) },
                onLaunchDynasty = { commishName, leagueName, sport, makeup, eraId, archetype, startCash, salaryCap, revShare, teamCount, simPace ->
                    viewModel.startNewDynasty(
                        commissionerName = commishName,
                        leagueName = leagueName,
                        sport = sport,
                        playerMakeup = makeup,
                        eraId = eraId,
                        archetype = archetype,
                        startCash = startCash,
                        salaryCap = salaryCap,
                        revenueSharingRate = revShare,
                        teamCount = teamCount,
                        simPace = simPace
                    )
                }
            )
            uiState.persistenceError?.let { errorMsg ->
                PersistenceErrorBanner(
                    message = errorMsg,
                    onDismiss = viewModel::clearPersistenceError,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
            )
            if (uiState.showLegacyArchive) {
                LegacyArchiveModal(
                    entries = uiState.legacyArchive,
                    league = null,
                    onStartNewDynasty = { viewModel.setShowLegacyArchive(false) },
                    onImportArchiveJson = viewModel::importLegacyArchiveJson,
                    onStatusMessage = viewModel::postStatusMessage,
                    onDismiss = { viewModel.setShowLegacyArchive(false) }
                )
            }
        }
        return
    }

    if (uiState.selectedTab != CommishTab.DESK) {
        BackHandler {
            viewModel.selectTab(CommishTab.DESK)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideLayout = maxWidth >= 720.dp

        @Composable
        fun tabIconFor(tab: CommishTab, selected: Boolean) = when (tab) {
            CommishTab.DESK -> if (selected) Icons.Filled.Dashboard else Icons.Outlined.Dashboard
            CommishTab.STANDINGS -> if (selected) Icons.Filled.FormatListNumbered else Icons.Outlined.FormatListNumbered
            CommishTab.PLAYERS -> if (selected) Icons.Filled.Groups else Icons.Outlined.Groups
            CommishTab.MEDIA -> if (selected) Icons.Filled.LiveTv else Icons.Outlined.LiveTv
            CommishTab.STATS -> if (selected) Icons.Filled.Assessment else Icons.Outlined.Assessment
            CommishTab.OFFICE -> if (selected) Icons.Filled.AccountBalance else Icons.Outlined.AccountBalance
        }

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = BroadcastBg,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                BroadcastHeader(
                    league = league,
                    onOpenArchive = { viewModel.setShowLegacyArchive(true) },
                    onOpenHub = { viewModel.openLeagueHub(true) },
                    onOpenDevDrawer = { viewModel.openDebugEventTester(true) }
                )
            },
            bottomBar = {
                if (!isWideLayout) {
                    NavigationBar(
                        containerColor = BroadcastSurface,
                        contentColor = TextPrimary,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        CommishTab.entries.forEach { tab ->
                            val selected = uiState.selectedTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = { Icon(tabIconFor(tab, selected), contentDescription = tab.label) },
                                label = { Text(tab.label, maxLines = 1, softWrap = false, style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}"),
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = BroadcastBg,
                                    selectedTextColor = BroadcastAmber,
                                    indicatorColor = BroadcastAmber,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary
                                )
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isWideLayout) {
                    NavigationRail(
                        containerColor = BroadcastSurface,
                        contentColor = TextPrimary,
                        windowInsets = WindowInsets.navigationBars,
                        modifier = Modifier.testTag("tablet_navigation_rail")
                    ) {
                        Spacer(Modifier.height(8.dp))
                        CommishTab.entries.forEach { tab ->
                            val selected = uiState.selectedTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = { Icon(tabIconFor(tab, selected), contentDescription = tab.label) },
                                label = { Text(tab.label, maxLines = 1, style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.testTag("rail_${tab.name.lowercase()}"),
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = BroadcastBg,
                                    selectedTextColor = BroadcastAmber,
                                    indicatorColor = BroadcastAmber,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary
                                )
                            )
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(if (isWideLayout) Modifier.widthIn(max = 960.dp) else Modifier)
                    ) {
                        when (uiState.selectedTab) {
                            CommishTab.DESK -> DeskScreen(
                                league = league,
                                onSimWeek = viewModel::simOneWeek,
                                onSimFourWeeks = { viewModel.simWeeks(4) },
                                onSimToEvent = viewModel::simUntilNextEvent,
                                onOpenBoxScore = viewModel::openBoxScore,
                                onOpenTeamDetail = viewModel::openTeamDetail,
                                onOpenScheduleCustomizer = { viewModel.openScheduleCustomizer(true) },
                                onOpenPrDrawer = { viewModel.openPrDrawer(true) },
                                onOpenTradeWire = { viewModel.openTradeWire(true) },
                                onOpenBracketTrophy = { viewModel.openBracketTrophy(true) },
                                onOpenMergerModal = { viewModel.openMergerModal(true) },
                                onStartOffseasonWizard = viewModel::startOffseasonWizard,
                                onOpenDebugTester = { viewModel.openDebugEventTester(true) },
                                onOpenCbaSummit = { viewModel.openCbaSummit(true) },
                                onGoToOffice = { viewModel.selectTab(CommishTab.OFFICE) },
                                onAnnounceRetirement = { viewModel.openRetirementModal(true) },
                                onOpenDisciplineDesk = { viewModel.openDisciplineDesk(true) },
                                onOpenPlayerDetail = viewModel::openPlayerDetail,
                                onOpenDeadlineDay = { viewModel.openTradeDeadlineDay(true) },
                                onTickerNavigate = viewModel::navigateFromTicker,
                                onRespondCrisis = viewModel::focusActiveCrisis,
                                onOpenRelocation = { viewModel.openVenuesHub(true) },
                                onOpenHub = { viewModel.openLeagueHub(true) },
                                onOpenFreeAgency = { viewModel.openFreeAgencyDesk(true) },
                                onOpenPressConference = { viewModel.openPressConference(true) },
                                onWatchLive = viewModel::openLiveBroadcast,
                                onOpenRetentionVote = { viewModel.openRetentionVote(true) }
                            )
                            CommishTab.STANDINGS -> StandingsScreen(
                                league = league,
                                onOpenTeamDetail = viewModel::openTeamDetail,
                                onOpenBoxScore = viewModel::openBoxScore,
                                onOpenScheduleCustomizer = { viewModel.openScheduleCustomizer(true) },
                                onToggleSingleTable = viewModel::toggleSingleTableStandings,
                                onOpenPlayerDetail = viewModel::openPlayerDetail,
                                onQuickEditTeam = viewModel::openQuickEditTeam
                            )
                            CommishTab.PLAYERS -> PlayersScreen(
                                league = league,
                                onOpenPlayerDetail = viewModel::openPlayerDetail,
                                onOpenFreeAgency = { viewModel.openFreeAgencyDesk(true) }
                            )
                            CommishTab.MEDIA -> BroadcastSponsorHubScreen(
                    league = league,
                    onSignNegotiatedBroadcast = viewModel::signNegotiatedBroadcast,
                    onCounterPitchSponsor = viewModel::counterPitchSponsor,
                    onSignSponsor = viewModel::signSponsorDeal,
                    onRefreshSponsors = viewModel::refreshSatiricalSponsors,
                    onSignNamingRights = viewModel::signTeamNamingRights
                )
                CommishTab.STATS -> LeagueStatsTab(
                    league = league,
                    onOpenTeamDetail = viewModel::openTeamDetail,
                    onGoToOfficeRules = { viewModel.selectTab(CommishTab.OFFICE) }
                )
                CommishTab.OFFICE -> FrontOfficeScreen(
                    league = league,
                    onSignBroadcast = viewModel::signBroadcastDeal,
                    onSignSponsor = viewModel::signSponsorDeal,
                    onRefreshSatiricalSponsors = viewModel::refreshSatiricalSponsors,
                    onSetInsurance = viewModel::setInsuranceTier,
                    onSetRevenueSharing = viewModel::setRevenueSharingRate,
                    onToggleLeagueRule = viewModel::toggleLeagueRule,
                    onToggleConferenceRule = viewModel::toggleConferenceRule,
                    onSetPlayoffPreset = viewModel::setPlayoffPreset,
                    onSetFinalsFormat = viewModel::setFinalsFormat,
                    onSetWorldChampionshipFormat = viewModel::setWorldChampionshipFormat,
                    onToggleExpansionLotteryBan = viewModel::toggleExpansionLotteryBan,
                    onExtendCba = viewModel::negotiateEarlyCbaExtension,
                    onOpenCbaSummit = { viewModel.openCbaSummit(true) },
                    onExpandLeague = viewModel::expandLeague,
                    onOpenDualMarketModal = { viewModel.openDualMarketModal(true) },
                    onOpenMultiExpansionModal = { viewModel.openMultiExpansionModal(true) },
                    onOpenMergerModal = { viewModel.openMergerModal(true) },
                    onRunAutoRealign = viewModel::runAutoRealignment,
                    onRetireDynasty = { viewModel.openRetirementModal(true) },
                    onOpenDevDrawer = { viewModel.openDebugEventTester(true) },
                    onUpgradeReplayTech = viewModel::upgradeReplayTech,
                    onAdjustRefPay = viewModel::adjustRefereePay,
                    onReprimandCrew = viewModel::reprimandRefCrew,
                    onGoToMediaHub = { viewModel.selectTab(CommishTab.MEDIA) },
                    onSetSimPace = viewModel::setSimPace,
                    onOpenVenuesHub = { viewModel.openVenuesHub(true) },
                    onDistributeLuxuryTax = viewModel::distributeLuxuryTax
                )
            }
            uiState.persistenceError?.let { errorMsg ->
                PersistenceErrorBanner(
                    message = errorMsg,
                    onDismiss = viewModel::clearPersistenceError,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }
        }
        }
        }
    }

    // Single Active Modal Guard: strictly one active bottom-sheet at a time
    when {
        league.firedReason != null -> {
            GameOverModal(
                league = league,
                onArchiveAndStartNew = { viewModel.archiveCurrentAndReset(isRetirement = false) }
            )
        }
        uiState.selectedBoxScoreGame != null -> {
            BoxScoreModal(
                game = uiState.selectedBoxScoreGame!!,
                league = league,
                onDismiss = { viewModel.openBoxScore(null) }
            )
        }
        uiState.showDebugEventTester -> {
            DebugEventTesterModal(
                onTriggerCbaSummit = { viewModel.openCbaSummit(true) },
                onTriggerMergerModal = viewModel::debugOpenMergerModal,
                onSpawnGenerationalProspect = viewModel::debugSpawnGenerationalProspect,
                onMutateCash = viewModel::debugMutateCash,
                onBoostApprovals = viewModel::debugBoostApprovals,
                onTriggerOwnerMutiny = viewModel::debugTriggerOwnerMutiny,
                onTriggerConflict100 = viewModel::debugTriggerConflict100,
                onTriggerIntegrityCollapse = viewModel::debugTriggerIntegrityCollapse,
                onFastForwardSeason30 = viewModel::debugFastForwardSeason30,
                onTriggerBatchACrisis = viewModel::triggerDebugBatchACrisis,
                onTriggerDraftLottery = {
                    viewModel.openDebugEventTester(false)
                    viewModel.openDraftLotteryBroadcast()
                },
                onTriggerDeadlineDay = { viewModel.openTradeDeadlineDay(true) },
                onDismiss = { viewModel.openDebugEventTester(false) }
            )
        }
        uiState.showRetirementModal -> {
            RetirementModal(
                league = league,
                onConfirmRetirement = { successor ->
                    viewModel.archiveCurrentAndReset(isRetirement = true, successorArchetype = successor)
                },
                onDismiss = { viewModel.openRetirementModal(false) }
            )
        }
        league.cbaSummit.active -> {
            CbaBargainingModal(
                league = league,
                onSelectClause = viewModel::updateCbaClause,
                onRatify = viewModel::ratifyCbaSummit,
                onEscalateLockout = viewModel::escalateCbaLockout,
                onDismiss = { viewModel.openCbaSummit(false) }
            )
        }
        league.activeCrisis != null -> {
            val flaggedGame = league.activeCrisis.affectedGameId?.let { gid ->
                league.schedule.find { it.id == gid } ?: league.notableArchiveGames.find { it.id == gid }
            }
            CrisisModal(
                crisis = league.activeCrisis,
                flaggedGame = flaggedGame,
                onInspectBoxScore = viewModel::openBoxScore,
                soundEnabled = league.soundEffectsEnabled,
                hapticsEnabled = league.hapticsEnabled,
                onSelectOption = viewModel::resolveCrisis
            )
        }
        league.pendingRuleVotes.isNotEmpty() -> {
            RulesCommitteeModal(
                league = league,
                onVoteSponsorRule = viewModel::voteOnSponsorRule
            )
        }
        uiState.draftNightSession != null -> {
            RookieDraftNightModal(
                league = league,
                session = uiState.draftNightSession!!,
                onSimNextPick = viewModel::draftSimNextPick,
                onDraftSpecificProspect = viewModel::draftSelectProspect,
                onSimToNextTrade = viewModel::draftSimToNextTrade,
                onSimRestOfDraft = viewModel::draftSimRestOfDraft,
                onAcceptTradeUp = viewModel::draftAcceptTradeUp,
                onDeclineTradeUp = viewModel::draftDeclineTradeUp,
                onFinalizeDraft = viewModel::finalizeDraftNight,
                onDismiss = viewModel::dismissDraftNight
            )
        }
        uiState.showBroadcastHubModal -> {
            BroadcastSponsorHubModal(
                league = league,
                onSignNegotiatedBroadcast = viewModel::signNegotiatedBroadcast,
                onCounterPitchSponsor = viewModel::counterPitchSponsor,
                onSignSponsor = viewModel::signSponsorDeal,
                onRefreshSponsors = viewModel::refreshSatiricalSponsors,
                onSignNamingRights = viewModel::signTeamNamingRights,
                onDismiss = { viewModel.openBroadcastHubModal(false) }
            )
        }
        uiState.pendingLotteryResult != null -> {
            DraftLotteryModal(
                league = league,
                result = uiState.pendingLotteryResult!!,
                onFinalizeAndLaunchSeason = { result -> viewModel.launchRookieDraftNight(result) },
                onCancel = viewModel::dismissDraftLotteryBroadcast
            )
        }
        uiState.showTradeDeadlineDay -> {
            TradeDeadlineDayModal(
                league = league,
                onApproveTrade = viewModel::approveTrade,
                onVetoTrade = viewModel::vetoTrade,
                onGenerateLiveTrade = viewModel::generateLiveDeadlineTrade,
                onResolveOwnerCall = viewModel::resolveOwnerInterferenceCall,
                onCloseBroadcast = { viewModel.openTradeDeadlineDay(false) }
            )
        }
        uiState.showTradeWire -> {
            TradeWireModal(
                league = league,
                onApproveTrade = viewModel::approveTrade,
                onVetoTrade = viewModel::vetoTrade,
                onDismiss = { viewModel.openTradeWire(false) }
            )
        }
        uiState.showBracketTrophy -> {
            BracketAndTrophyModal(
                league = league,
                onOpenBoxScore = { game ->
                    viewModel.openBracketTrophy(false)
                    viewModel.openBoxScore(game)
                },
                onWatchLive = viewModel::openLiveBroadcast,
                onOpenHistory = {
                    viewModel.openBracketTrophy(false)
                    viewModel.openFranchiseHistory(true)
                },
                onDismiss = { viewModel.openBracketTrophy(false) }
            )
        }
        uiState.showPrDrawer -> {
            PrDamageControlModal(
                league = league,
                onExecutePrAction = viewModel::executePrAction,
                onDismiss = { viewModel.openPrDrawer(false) }
            )
        }
        uiState.showMergerModal -> {
            ProposeMergerModal(
                league = league,
                onProposeMerger = viewModel::proposeMerger,
                onDismiss = { viewModel.openMergerModal(false) }
            )
        }
        uiState.showMultiExpansionModal -> {
            MultiTeamExpansionModal(
                league = league,
                onUnlockRegion = viewModel::unlockExpansionRegion,
                onLaunchMultiExpansion = viewModel::runMultiTeamExpansionDraft,
                onLaunchDualMarket = viewModel::launchDualMarketFranchise,
                initialMode = uiState.expansionInitialMode,
                onDismiss = { viewModel.openMultiExpansionModal(false) }
            )
        }
        uiState.showScheduleCustomizer -> {
            ScheduleCustomizerModal(
                league = league,
                onSwapByes = viewModel::swapTeamByes,
                onLockMatchup = viewModel::lockPrimeMatchup,
                onUnlockMatchup = viewModel::unlockPrimeMatchup,
                onDismiss = { viewModel.openScheduleCustomizer(false) }
            )
        }
        uiState.rebrandTargetTeam != null -> {
            TeamRebrandEditor(
                team = uiState.rebrandTargetTeam!!,
                isRelocation = uiState.rebrandIsRelocation,
                openMarkets = league.openMarketPool,
                onSave = viewModel::applyTeamRebrand,
                onDismiss = { viewModel.openRebrandEditor(null) }
            )
        }
        uiState.selectedBoxScoreGame != null -> {
            BoxScoreModal(
                game = uiState.selectedBoxScoreGame!!,
                league = league,
                onDismiss = { viewModel.openBoxScore(null) }
            )
        }
        uiState.quickEditTeam != null -> {
            InlineTeamEditDialog(
                team = uiState.quickEditTeam!!,
                onSave = viewModel::updateTeamQuickIdentity,
                onDismiss = { viewModel.openQuickEditTeam(null) }
            )
        }
        uiState.showDivisionEditor -> {
            DivisionEditorModal(
                league = league,
                onSaveAlignment = viewModel::saveCustomAlignment,
                onCreateOverseasConference = viewModel::createOverseasConference,
                onDismiss = { viewModel.openDivisionEditor(false) }
            )
        }
        uiState.selectedPlayerDetail != null -> {
            PlayerDetailModal(
                player = uiState.selectedPlayerDetail!!,
                league = league,
                onInterveneFlightRisk = viewModel::interveneFlightRisk,
                onUpdatePlayerNickname = viewModel::updatePlayerNickname,
                onDismiss = { viewModel.openPlayerDetail(null) }
            )
        }
        uiState.showDisciplineDesk -> {
            DisciplineDeskModal(
                league = league,
                onRuleCase = viewModel::ruleOnDisciplineCase,
                onDismiss = { viewModel.openDisciplineDesk(false) }
            )
        }
        uiState.depthChartTeam != null -> {
            TeamDepthChartModal(
                team = uiState.depthChartTeam!!,
                league = league,
                onOpenPlayer = { player ->
                    viewModel.openDepthChart(null)
                    viewModel.openPlayerDetail(player)
                },
                onOpenTeamDossier = { team ->
                    viewModel.openDepthChart(null)
                    viewModel.openTeamDetail(team)
                },
                onCallUpPlayer = viewModel::callUpMinorPlayer,
                onOptionDownPlayer = viewModel::optionDownMajorPlayer,
                onDismiss = { viewModel.openDepthChart(null) }
            )
        }
        uiState.selectedTeamDetail != null -> {
            TeamDetailModal(
                team = uiState.selectedTeamDetail!!,
                league = league,
                onPlaceBlindTrust = viewModel::placeTeamInBlindTrust,
                onSellTeam = viewModel::sellLeagueOwnedTeam,
                onSignNamingRights = viewModel::signTeamNamingRights,
                onOpenRebrand = { team, isRelocation -> viewModel.openRebrandEditor(team, isRelocation) },
                onOpenDepthChart = { team ->
                    viewModel.openTeamDetail(null)
                    viewModel.openDepthChart(team)
                },
                onQuickEditTeam = { team ->
                    viewModel.openQuickEditTeam(team)
                },
                onOpenPlayer = { player ->
                    viewModel.openTeamDetail(null)
                    viewModel.openPlayerDetail(player)
                },
                onOpenBoxScore = { game ->
                    viewModel.openTeamDetail(null)
                    viewModel.openBoxScore(game)
                },
                onDismiss = { viewModel.openTeamDetail(null) }
            )
        }
        uiState.showLeagueHub -> {
            LeagueHubDrawer(
                league = league,
                onOpenAwardsGala = { viewModel.openAwardsGala(true) },
                onOpenBoardroom = { viewModel.openBoardroom(true) },
                onOpenRelocation = { viewModel.openVenuesHub(true) },
                onOpenRivalries = { viewModel.openRivalries(true) },
                onOpenSaveSlots = { viewModel.openSaveSlots(true) },
                onOpenCoachingCarousel = {
                    viewModel.openLeagueHub(false)
                    viewModel.openCoachingCarousel(true)
                },
                onOpenFranchiseHistory = {
                    viewModel.openLeagueHub(false)
                    viewModel.openFranchiseHistory(true)
                },
                onOpenRetentionVote = {
                    viewModel.openLeagueHub(false)
                    viewModel.openRetentionVote(true)
                },
                onDismiss = { viewModel.openLeagueHub(false) }
            )
        }
        uiState.liveBroadcastSession != null -> {
            LiveGameBroadcastModal(
                league = league,
                session = uiState.liveBroadcastSession!!,
                onFinalize = viewModel::finalizeLiveBroadcast,
                onDismiss = viewModel::dismissLiveBroadcast
            )
        }
        uiState.showCoachingCarousel -> {
            CoachingCarouselModal(
                league = league,
                onHireCoach = viewModel::hireCoachFromMarket,
                onDismiss = { viewModel.openCoachingCarousel(false) }
            )
        }
        uiState.showFranchiseHistory -> {
            FranchiseHistoryModal(
                league = league,
                onDismiss = { viewModel.openFranchiseHistory(false) }
            )
        }
        uiState.showRetentionVote -> {
            RetentionVoteModal(
                league = league,
                onExecuteVote = viewModel::executeRetentionVote,
                onDismiss = { viewModel.openRetentionVote(false) }
            )
        }
        uiState.showVenuesHub -> {
            StadiumRelocationHubModal(
                league = league,
                onRoutineRefresh = viewModel::refreshTeamVenue,
                onLuxuryExpansion = viewModel::upgradeTeamLuxurySuites,
                onNegotiateMayor = viewModel::negotiateTeamMayor,
                onApproveRelocation = viewModel::approveVenueRelocation,
                onBrokerG4Loan = viewModel::brokerTeamG4Loan,
                onVetoRelocation = viewModel::vetoTeamRelocation,
                onGenerateRelocationBid = viewModel::generateRelocationBid,
                onApprovePendingSubsidy = viewModel::resolveRelocationSubsidy,
                onForcePendingPrivate = viewModel::resolveRelocationPrivate,
                onApprovePendingMove = viewModel::resolveRelocationApproveMove,
                onRejectPendingBid = viewModel::resolveRelocationReject,
                onDismiss = { viewModel.openVenuesHub(false) }
            )
        }
        uiState.showFreeAgencyDesk -> {
            FreeAgencyDeskModal(
                league = league,
                onSignFreeAgent = viewModel::signFreeAgent,
                onWaivePlayer = viewModel::waivePlayer,
                onDismiss = { viewModel.openFreeAgencyDesk(false) }
            )
        }
        uiState.showPressConference -> {
            PressConferenceModal(
                league = league,
                onAnswerQuestion = viewModel::answerPressQuestion,
                onFinishPresser = viewModel::finishPressConference,
                onDismiss = { viewModel.openPressConference(false) }
            )
        }
        uiState.showAwardsGala && uiState.activeAwardsGala != null -> {
            val gala = uiState.activeAwardsGala!!
            AnnualAwardsGalaModal(
                league = league,
                gala = gala,
                proceedToOffseasonLabel = if (uiState.pendingOffseasonAfterGala) "Begin Offseason" else null,
                onOpenPlayerId = { pid ->
                    league.players.find { it.id == pid }?.let { player ->
                        viewModel.openAwardsGala(false)
                        viewModel.openPlayerDetail(player)
                    }
                },
                onProceedToOffseason = if (uiState.pendingOffseasonAfterGala) viewModel::proceedFromGalaToOffseason else null,
                onDismiss = { viewModel.openAwardsGala(false) }
            )
        }
        uiState.showBoardroom -> {
            BoardOfGovernorsModal(
                league = league,
                onLobbyOwner = viewModel::lobbyBoardOwner,
                onOpenTeam = { team ->
                    viewModel.openBoardroom(false)
                    viewModel.openTeamDetail(team)
                },
                onDismiss = { viewModel.openBoardroom(false) }
            )
        }
        uiState.showRivalries -> {
            RivalriesModal(
                league = league,
                onOpenTeam = { team ->
                    viewModel.openRivalries(false)
                    viewModel.openTeamDetail(team)
                },
                onDismiss = { viewModel.openRivalries(false) }
            )
        }
        uiState.showSaveSlots -> {
            SaveSlotsModal(
                league = league,
                saveSlots = uiState.saveSlots,
                onSaveToSlot = viewModel::saveCurrentToSlot,
                onLoadSlot = viewModel::loadLeagueFromSlot,
                onDeleteSlot = viewModel::deleteSaveSlot,
                onStartNewInSlot = viewModel::startNewDynastyInSlot,
                onToggleSound = viewModel::setSoundEffectsEnabled,
                onToggleHaptics = viewModel::setHapticsEnabled,
                onDismiss = { viewModel.openSaveSlots(false) }
            )
        }
        uiState.showLegacyArchive -> {
            LegacyArchiveModal(
                entries = uiState.legacyArchive,
                league = league,
                onStartNewDynasty = viewModel::startNewDynastyReset,
                onImportArchiveJson = viewModel::importLegacyArchiveJson,
                onStatusMessage = viewModel::postStatusMessage,
                onDismiss = { viewModel.setShowLegacyArchive(false) }
            )
        }
        league.offseasonWizard.active -> {
            OffseasonWizardModal(
                league = league,
                onSelectStep = viewModel::selectOffseasonStep,
                onStep1MintRing = viewModel::runOffseasonStep1Mint,
                onStep2Ballot = viewModel::castOffseasonHofBallot,
                onCommitteeRulingHof = viewModel::ruleOnHofNominee,
                onConductJerseyCeremony = viewModel::conductJerseyCeremony,
                onStep3Progression = viewModel::runOffseasonStep3Progression,
                onHireCoach = viewModel::hireOffseasonCoach,
                onSetInsurance = viewModel::setInsuranceTier,
                onOpenTeamDetail = { team -> viewModel.openTeamDetail(team) },
                onOpenVenuesHub = { viewModel.openVenuesHub(true) },
                onSignBroadcast = viewModel::signBroadcastDeal,
                onSignSponsor = viewModel::signSponsorDeal,
                onRefreshSponsors = viewModel::refreshSatiricalSponsors,
                onOpenBroadcastHub = { viewModel.openBroadcastHubModal(true) },
                onExtendCba = viewModel::negotiateEarlyCbaExtension,
                onToggleLeagueRule = viewModel::toggleLeagueRule,
                onVoteSponsorRule = viewModel::voteOnSponsorRule,
                onVoteCommitteeRule = viewModel::voteOnCommitteeRule,
                onOpenMultiExpansionModal = { viewModel.openMultiExpansionModal(true) },
                onOpenDivisionEditor = { viewModel.openDivisionEditor(true) },
                onRunAutoRealign = viewModel::runAutoRealignment,
                onSetPlayoffPreset = viewModel::setPlayoffPreset,
                onSetFinalsFormat = viewModel::setFinalsFormat,
                onToggleSingleTable = viewModel::toggleSingleTableStandings,
                onToggleExpansionLotteryBan = viewModel::toggleExpansionLotteryBan,
                onFinishStep = viewModel::finishOffseasonStep,
                onCompleteStep10 = viewModel::openDraftLotteryBroadcast
            )
        }
    }
}

@Composable
private fun PersistenceErrorBanner(
    message: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = BroadcastRed,
        contentColor = TextPrimary,
        shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
        tonalElevation = 4.dp,
        shadowElevation = 6.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("persistence_error_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.ErrorOutline,
                contentDescription = "Save Error",
                tint = TextPrimary
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = TextPrimary,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("dismiss_persistence_error")
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Dismiss save error",
                    tint = TextPrimary
                )
            }
        }
    }
}

