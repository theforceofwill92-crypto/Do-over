package com.example.ui.modals

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.engine.MergerAndExpansionEngine
import com.example.model.LeagueState
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProposeMergerModal(
    league: LeagueState,
    onProposeMerger: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val leverage = remember(league.rivalLeague, league.tvHype, league.fanSentiment) {
        MergerAndExpansionEngine.calculateRivalLeverage(league)
    }
    val recommendedId = remember(leverage) {
        MergerAndExpansionEngine.recommendedOutcomeForLeverage(leverage)
    }
    var selectedOutcome by remember(recommendedId) { mutableStateOf(recommendedId) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.Handshake, contentDescription = null, tint = BroadcastAmber)
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text("PROPOSE RIVAL MERGER", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        Text(league.rivalLeague.name, style = MaterialTheme.typography.bodyMedium, color = BroadcastAmber)
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close Propose Merger Modal", tint = TextSecondary)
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("RIVAL LEVERAGE INDEX", style = MaterialTheme.typography.labelMedium, color = BroadcastSky)
                    Text("$leverage / 100", style = MaterialTheme.typography.titleMedium, color = BroadcastAmber)
                }
                LinearProgressIndicator(
                    progress = { leverage / 100f },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                    color = if (leverage >= 65) BroadcastRed else if (leverage >= 35) BroadcastAmber else BroadcastEmerald,
                    trackColor = BroadcastSurfaceElevated
                )
                Text(
                    text = "Rival Hype: ${league.rivalLeague.hype}% • War Chest: $${league.rivalLeague.capital.toInt()}M • Poached Stars: ${league.rivalLeague.poachedPlayers.size}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }

            Text("4 HISTORICAL MERGER OUTCOMES", style = MaterialTheme.typography.labelMedium, color = BroadcastSky)

            MergerAndExpansionEngine.mergerOutcomes.forEach { outcome ->
                val isRec = outcome.outcomeId == recommendedId
                val isSelected = selectedOutcome == outcome.outcomeId
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 56.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isSelected) BroadcastEmeraldContainer.copy(alpha = 0.28f) else BroadcastBg)
                        .border(
                            1.dp,
                            if (isSelected) BroadcastEmerald else if (isRec) BroadcastAmber else BroadcastBorder,
                            RoundedCornerShape(10.dp)
                        )
                        .clickable { selectedOutcome = outcome.outcomeId }
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(outcome.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary, modifier = Modifier.weight(1f))
                        Text(
                            text = if (isRec) "LEVERAGE FIT (${outcome.leverageMin}-${outcome.leverageMax})" else "LEV ${outcome.leverageMin}-${outcome.leverageMax}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isRec) BroadcastAmber else TextMuted
                        )
                    }
                    Text(outcome.summary, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                }
            }

            val chosenMeta = MergerAndExpansionEngine.mergerOutcomes.first { it.outcomeId == selectedOutcome }
            Button(
                onClick = { onProposeMerger(selectedOutcome) },
                enabled = league.rivalLeague.isActive,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("execute_merger_button"),
                colors = ButtonDefaults.buttonColors(containerColor = BroadcastAmber, contentColor = BroadcastBg)
            ) {
                Text("Execute ${chosenMeta.title} (-$${chosenMeta.cashCost.toInt()}M)")
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}
