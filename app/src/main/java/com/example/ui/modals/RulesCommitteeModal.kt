package com.example.ui.modals

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.LeagueState
import com.example.model.PendingRuleVote
import com.example.model.SportsConfig
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RulesCommitteeModal(
    league: LeagueState,
    onVoteSponsorRule: (PendingRuleVote, Boolean) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val vote = league.pendingRuleVotes.firstOrNull() ?: return
    val ruleMeta = SportsConfig.availableRules.find { it.id == vote.ruleId }

    ModalBottomSheet(
        onDismissRequest = { /* Mandatory Offseason Rules Committee Vote */ },
        sheetState = sheetState,
        containerColor = BroadcastSurface,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Gavel, contentDescription = null, tint = BroadcastAmber)
                Spacer(Modifier.width(8.dp))
                Column {
                    Text("OFFSEASON RULES COMMITTEE", style = MaterialTheme.typography.labelMedium, color = BroadcastAmber)
                    Text("Sponsor Mandate Vote (${league.pendingRuleVotes.size} Remaining)", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(BroadcastBg)
                    .border(1.dp, BroadcastBorder, RoundedCornerShape(10.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "${vote.sponsorBrandName} (${vote.category.uppercase()}) • $${vote.annualValueMillions.toInt()}M/yr",
                    style = MaterialTheme.typography.titleMedium,
                    color = BroadcastSky
                )
                Text(
                    text = "Demanded Rule: ${ruleMeta?.name ?: vote.ruleId}",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                if (ruleMeta != null) {
                    Text(ruleMeta.description, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                }
                Text(
                    text = "Warning: Rejecting or repealing this rule slashes ${vote.sponsorBrandName}'s annual payout by 50%.",
                    style = MaterialTheme.typography.labelSmall,
                    color = BroadcastAmber
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = { onVoteSponsorRule(vote, false) },
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("reject_sponsor_rule_btn"),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = BroadcastRed)
                ) {
                    Text("Reject (-50% Pay)")
                }
                Button(
                    onClick = { onVoteSponsorRule(vote, true) },
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("approve_sponsor_rule_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = BroadcastEmerald, contentColor = BroadcastBg)
                ) {
                    Text("Enact Rule (100%)")
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}
