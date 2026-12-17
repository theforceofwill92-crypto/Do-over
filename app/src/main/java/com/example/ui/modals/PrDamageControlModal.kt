package com.example.ui.modals

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.LeagueState
import com.example.model.SportsConfig
import com.example.ui.theme.*
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrDamageControlModal(
    league: LeagueState,
    onExecutePrAction: (SportsConfig.PrActionMeta) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val statusColor = when {
        league.fanSentiment < 25 -> BroadcastRed
        league.fanSentiment < 40 -> BroadcastAmber
        else -> BroadcastEmerald
    }
    val statusLabel = when {
        league.fanSentiment < 25 -> "BOYCOTT ACTIVE (${(2 - league.lowFanBoycottWeeks).coerceAtLeast(0)} WK GRACE LEFT)"
        league.fanSentiment < 40 -> "SOCIAL OUTRAGE ALERT (<40%)"
        else -> "FAN SENTIMENT: ${league.fanSentiment}%"
    }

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
                    Icon(Icons.Filled.Campaign, contentDescription = null, tint = BroadcastAmber)
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text("PR DAMAGE CONTROL DRAWER", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        Text(statusLabel, style = MaterialTheme.typography.labelMedium, color = statusColor)
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close PR Drawer", tint = TextSecondary)
                }
            }

            Text(
                text = "Repeated PR campaigns suffer diminishing returns within the same season (100% -> 60% -> 30%).",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )

            SportsConfig.prActions.forEach { action ->
                val uses = league.prActionUsageThisSeason[action.id] ?: 0
                val mult = when (uses) {
                    0 -> 1.0
                    1 -> 0.6
                    else -> 0.3
                }
                val effPct = (mult * 100).roundToInt()
                val actualFanGain = (action.baseFanGain * mult).roundToInt().coerceAtLeast(1)
                val canAfford = league.leagueCash >= action.costMillions - 20.0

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
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(action.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary, modifier = Modifier.weight(1f))
                        Text("$effPct% EFF", style = MaterialTheme.typography.labelSmall, color = if (uses == 0) BroadcastEmerald else BroadcastAmber)
                    }
                    Text(action.description, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "-$${action.costMillions.toInt()}M • +${actualFanGain}% Fans (Used ${uses}x)",
                            style = MaterialTheme.typography.labelSmall,
                            color = BroadcastSky
                        )
                        Button(
                            onClick = { onExecutePrAction(action) },
                            enabled = canAfford,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("pr_action_${action.id}"),
                            colors = ButtonDefaults.buttonColors(containerColor = BroadcastAmber, contentColor = BroadcastBg)
                        ) {
                            Text("RUN CAMPAIGN")
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}
