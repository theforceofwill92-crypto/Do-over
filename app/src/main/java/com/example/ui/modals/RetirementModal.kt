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
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.engine.EndgameEngine
import com.example.model.LeagueState
import com.example.model.SportsConfig
import com.example.ui.theme.*
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RetirementModal(
    league: LeagueState,
    onConfirmRetirement: (successorArchetype: String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedSuccessor by remember { mutableStateOf(league.archetype) }
    val score = remember(league) { EndgameEngine.calculateLegacyScore(league, isFired = false) }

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
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = BroadcastAmber)
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text("RETIREMENT & LEGACY PLAQUE", style = MaterialTheme.typography.titleLarge, color = BroadcastAmber)
                        Text(
                            text = "${league.seasonsCompleted} Seasons Completed • Golden Gavel Ceremony",
                            style = MaterialTheme.typography.labelMedium,
                            color = BroadcastEmerald
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close Retirement Ceremony", tint = TextSecondary)
                }
            }

            // 0-1000 Legacy Score Plaque
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(BroadcastBg)
                    .border(1.dp, BroadcastAmber, RoundedCornerShape(12.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("LEGACY SCORE PLAQUE", style = MaterialTheme.typography.labelMedium, color = BroadcastSky)
                    Text(
                        text = "${score.finalScore} / 1000",
                        style = MaterialTheme.typography.headlineMedium.copy(fontFamily = JetBrainsMonoFamily),
                        color = BroadcastAmber
                    )
                }
                Text(
                    text = "${league.commissionerName} • ${league.leagueName} (${league.sport.uppercase()})",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Text(
                    text = "Rank: ${score.rankTitle}",
                    style = MaterialTheme.typography.labelMedium,
                    color = BroadcastAmber
                )
                Text(
                    text = "Finance ${score.financePts}/250 • Rings/HoF ${score.championshipPts}/250 • Global ${score.expansionPts}/200 • Harmony ${score.harmonyPts}/200 • Tenure ${score.longevityPts}/100",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
                Text(
                    text = String.format(Locale.US, "Championships: %d • Peak Cash: $%.1fM • HoF Inductees: %d", league.championshipsAwarded, league.peakCash, league.hallOfFame.size),
                    style = MaterialTheme.typography.bodySmall,
                    color = BroadcastEmerald
                )
            }

            HorizontalDivider(color = BroadcastBorder)

            Text("CHOOSE YOUR SUCCESSOR", style = MaterialTheme.typography.labelMedium, color = BroadcastSky)
            Text(
                text = "Hand the commissioner's gavel to your chosen heir before archiving your Hall of Commissioners plaque.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )

            SportsConfig.archetypes.forEach { arch ->
                val isSelected = selectedSuccessor == arch.id
                val successorTitle = when (arch.id) {
                    "mogul" -> "Media Mogul"
                    "diplomat" -> "Labor Diplomat"
                    else -> "Traditionalist Purist"
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 56.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isSelected) BroadcastEmeraldContainer.copy(alpha = 0.25f) else BroadcastSurfaceElevated)
                        .border(1.dp, if (isSelected) BroadcastEmerald else BroadcastBorder, RoundedCornerShape(10.dp))
                        .clickable { selectedSuccessor = arch.id }
                        .padding(12.dp)
                        .testTag("successor_${arch.id}"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(successorTitle, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text(arch.bonusDescription, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                    if (isSelected) {
                        Icon(Icons.Filled.Verified, contentDescription = "Selected Successor", tint = BroadcastEmerald)
                    } else {
                        RadioButton(selected = false, onClick = { selectedSuccessor = arch.id })
                    }
                }
            }

            Button(
                onClick = { onConfirmRetirement(selectedSuccessor) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("start_new_dynasty_button"),
                colors = ButtonDefaults.buttonColors(containerColor = BroadcastEmerald, contentColor = BroadcastBg),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("SAVE PLAQUE & START NEW DYNASTY", style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}
