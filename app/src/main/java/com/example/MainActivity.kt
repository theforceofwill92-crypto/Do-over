package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.FormatListNumbered
import androidx.compose.material.icons.outlined.Groups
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
                onLaunchDynasty = viewModel::startNewDynasty
            )
            if (uiState.showLegacyArchive) {
                LegacyArchiveModal(
                    entries = uiState.legacyArchive,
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

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = BroadcastBg,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            BroadcastHeader(
                league = league,
                onOpenArchive = { viewModel.setShowLegacyArchive(true) },
                onOpenDevDrawer = { viewModel.openDebugEventTester(true) }
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = BroadcastSurface,
                contentColor = TextPrimary,
                windowInsets = WindowInsets.navigationBars
            ) {
                CommishTab.entries.forEach { tab ->
                    val selected = uiState.selectedTab == tab
                    val icon = when (tab) {
                        CommishTab.DESK -> if (selected) Icons.Filled.Dashboard else Icons.Outlined.Dashboard
                        CommishTab.STANDINGS -> if (selected) Icons.Filled.FormatListNumbered else Icons.Outlined.FormatListNumbered
                        CommishTab.PLAYERS -> if (selected) Icons.Filled.Groups else Icons.Outlined.Groups
                        CommishTab.OFFICE -> if (selected) Icons.Filled.AccountBalance else Icons.Outlined.AccountBalance
                    }
                    NavigationBarItem(
                        selected = selected,
                        onClick = { viewModel.selectTab(tab) },
                        icon = { Icon(icon, contentDescription = tab.label) },
                        label = { Text(tab.label) },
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
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (uiState.selectedTab) {
                CommishTab.DESK -> DeskScreen(
                    league = league,
                    onSimWeek = viewModel::simOneWeek,
                    onSimFourWeeks = { viewModel.simWeeks(4) },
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
                    onAnnounceRetirement = { viewModel.openRetirementModal(true) }
                )
                CommishTab.STANDINGS -> StandingsScreen(
                    league = league,
                    onOpenTeamDetail = viewModel::openTeamDetail,
                    onOpenBoxScore = viewModel::openBoxScore,
                    onOpenScheduleCustomizer = { viewModel.openScheduleCustomizer(true) },
                    onToggleSingleTable = viewModel::toggleSingleTableStandings
                )
                CommishTab.PLAYERS -> PlayersScreen(
                    league = league,
                    onOpenPlayerDetail = viewModel::openPlayerDetail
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
                    onOpenDevDrawer = { viewModel.openDebugEventTester(true) }
                )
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
                onSelectOption = viewModel::resolveCrisis
            )
        }
        league.pendingRuleVotes.isNotEmpty() -> {
            RulesCommitteeModal(
                league = league,
                onVoteSponsorRule = viewModel::voteOnSponsorRule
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
        uiState.showDualMarketModal -> {
            DualMarketExpansionModal(
                league = league,
                onLaunchDualMarket = viewModel::launchDualMarketFranchise,
                onDismiss = { viewModel.openDualMarketModal(false) }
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
                onLaunchMultiExpansion = viewModel::runMultiTeamExpansionDraft,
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
        uiState.selectedPlayerDetail != null -> {
            PlayerDetailModal(
                player = uiState.selectedPlayerDetail!!,
                league = league,
                onInterveneFlightRisk = viewModel::interveneFlightRisk,
                onDismiss = { viewModel.openPlayerDetail(null) }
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
        uiState.showLegacyArchive -> {
            LegacyArchiveModal(
                entries = uiState.legacyArchive,
                onDismiss = { viewModel.setShowLegacyArchive(false) }
            )
        }
        league.offseasonWizard.active -> {
            OffseasonWizardModal(
                league = league,
                onSelectStep = viewModel::selectOffseasonStep,
                onStep1MintRing = viewModel::runOffseasonStep1Mint,
                onStep2Ballot = viewModel::castOffseasonHofBallot,
                onStep3Progression = viewModel::runOffseasonStep3Progression,
                onHireCoach = viewModel::hireOffseasonCoach,
                onSetInsurance = viewModel::setInsuranceTier,
                onOpenTeamDetail = { team -> viewModel.openTeamDetail(team) },
                onSignBroadcast = viewModel::signBroadcastDeal,
                onSignSponsor = viewModel::signSponsorDeal,
                onRefreshSponsors = viewModel::refreshSatiricalSponsors,
                onExtendCba = viewModel::negotiateEarlyCbaExtension,
                onToggleLeagueRule = viewModel::toggleLeagueRule,
                onVoteSponsorRule = viewModel::voteOnSponsorRule,
                onOpenMultiExpansionModal = { viewModel.openMultiExpansionModal(true) },
                onRunAutoRealign = viewModel::runAutoRealignment,
                onSetPlayoffPreset = viewModel::setPlayoffPreset,
                onSetFinalsFormat = viewModel::setFinalsFormat,
                onToggleSingleTable = viewModel::toggleSingleTableStandings,
                onToggleExpansionLotteryBan = viewModel::toggleExpansionLotteryBan,
                onFinishStep = viewModel::finishOffseasonStep,
                onCompleteStep10 = viewModel::completeOffseasonStep10
            )
        }
    }
}
