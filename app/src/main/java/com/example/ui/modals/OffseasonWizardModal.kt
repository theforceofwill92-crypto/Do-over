package com.example.ui.modals

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.engine.OffseasonEngine
import com.example.model.*
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OffseasonWizardModal(
    league: LeagueState,
    onSelectStep: (Int) -> Unit,
    onStep1MintRing: () -> Unit,
    onStep2Ballot: (String, Boolean) -> Unit,
    onCommitteeRulingHof: (String, Boolean) -> Unit = { _, _ -> },
    onConductJerseyCeremony: (String) -> Unit = {},
    onStep3Progression: () -> Unit,
    onHireCoach: (String, String) -> Unit,
    onSetInsurance: (String) -> Unit,
    onOpenTeamDetail: (Team) -> Unit,
    onOpenVenuesHub: () -> Unit = {},
    onSignBroadcast: (BroadcastDeal) -> Unit,
    onSignSponsor: (SponsorDeal) -> Unit,
    onRefreshSponsors: () -> Unit,
    onOpenBroadcastHub: () -> Unit = {},
    onExtendCba: () -> Unit,
    onToggleLeagueRule: (String) -> Unit,
    onVoteSponsorRule: (PendingRuleVote, Boolean) -> Unit,
    onVoteCommitteeRule: (RuleProposal) -> Unit = {},
    onOpenMultiExpansionModal: () -> Unit,
    onOpenDivisionEditor: () -> Unit = {},
    onRunAutoRealign: () -> Unit,
    onSetPlayoffPreset: (String) -> Unit,
    onSetFinalsFormat: (String) -> Unit,
    onToggleSingleTable: () -> Unit,
    onToggleExpansionLotteryBan: () -> Unit,
    onFinishStep: (Int) -> Unit,
    onCompleteStep10: () -> Unit
) {
    val wiz = league.offseasonWizard
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = { /* Guided 10-step wizard completes at Step 10 */ },
        sheetState = sheetState,
        containerColor = BroadcastSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = BroadcastAmber)
                Spacer(Modifier.width(8.dp))
                Column {
                    Text("${league.year} -> ${league.year + 1} OFFSEASON WIZARD", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    Text(
                        text = "Step ${wiz.currentStep} of 10 • ${OffseasonEngine.stepTitles.getOrElse(wiz.currentStep - 1) { "" }}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = BroadcastAmber
                    )
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                itemsIndexed(OffseasonEngine.stepTitles) { idx, title ->
                    val stepNum = idx + 1
                    val selected = wiz.currentStep == stepNum
                    val done = stepNum in wiz.completedSteps
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectStep(stepNum) },
                        label = {
                            Text(
                                text = if (done) "✓ $stepNum" else title.substringBefore(" ") + " " + title.substringAfter(" ").take(10),
                                style = MaterialTheme.typography.labelSmall
                            )
                        },
                        modifier = Modifier.height(48.dp)
                    )
                }
            }

            HorizontalDivider(color = BroadcastBorder)

            if (wiz.currentStep <= 5) {
                OffseasonStep1To5Content(
                    step = wiz.currentStep,
                    league = league,
                    onStep1MintRing = onStep1MintRing,
                    onStep2Ballot = onStep2Ballot,
                    onCommitteeRulingHof = onCommitteeRulingHof,
                    onConductJerseyCeremony = onConductJerseyCeremony,
                    onStep3Progression = onStep3Progression,
                    onHireCoach = onHireCoach,
                    onSetInsurance = onSetInsurance,
                    onOpenTeamDetail = onOpenTeamDetail,
                    onOpenVenuesHub = onOpenVenuesHub,
                    onFinishStep = onFinishStep
                )
            } else {
                OffseasonStep6To10Content(
                    step = wiz.currentStep,
                    league = league,
                    onSignBroadcast = onSignBroadcast,
                    onSignSponsor = onSignSponsor,
                    onRefreshSponsors = onRefreshSponsors,
                    onOpenBroadcastHub = onOpenBroadcastHub,
                    onExtendCba = onExtendCba,
                    onToggleLeagueRule = onToggleLeagueRule,
                    onVoteSponsorRule = onVoteSponsorRule,
                    onVoteCommitteeRule = onVoteCommitteeRule,
                    onOpenMultiExpansionModal = onOpenMultiExpansionModal,
                    onOpenDivisionEditor = onOpenDivisionEditor,
                    onRunAutoRealign = onRunAutoRealign,
                    onSetPlayoffPreset = onSetPlayoffPreset,
                    onSetFinalsFormat = onSetFinalsFormat,
                    onToggleSingleTable = onToggleSingleTable,
                    onToggleExpansionLotteryBan = onToggleExpansionLotteryBan,
                    onFinishStep = onFinishStep,
                    onCompleteStep10 = onCompleteStep10
                )
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}
