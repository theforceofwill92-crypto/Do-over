package com.example.ui.modals

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.example.model.LegacyArchiveEntry
import com.example.ui.theme.*
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LegacyArchiveModal(
    entries: List<LegacyArchiveEntry>,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = BroadcastAmber)
                    Spacer(Modifier.width(8.dp))
                    Text("HALL OF COMMISSIONERS", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close Hall of Commissioners", tint = TextSecondary)
                }
            }

            if (entries.isEmpty()) {
                Text(
                    text = "No Legacy Plaques engraved yet. Retire or finish a dynasty to immortalize your tenure in the Hall of Commissioners.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextSecondary
                )
            } else {
                entries.forEach { e ->
                    val statusColor = if (e.endStatus == "RETIRED") BroadcastEmerald else BroadcastRed
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(BroadcastSurfaceElevated)
                            .border(1.dp, BroadcastBorder, RoundedCornerShape(10.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("${e.commissionerName} — ${e.leagueName}", style = MaterialTheme.typography.titleMedium, color = TextPrimary, modifier = Modifier.weight(1f))
                            Text("${e.endStatus} • ${e.legacyScore}/1000", style = MaterialTheme.typography.labelSmall, color = statusColor)
                        }
                        Text(
                            text = "${e.sport.uppercase()} • ${e.yearsServed} yrs (ended ${e.finalYear}) • ${e.championshipsAwarded} Titles",
                            style = MaterialTheme.typography.bodyMedium,
                            color = BroadcastAmber
                        )
                        Text(
                            text = String.format(Locale.US, "Final Cash: $%.1fM • Peak Cash: $%.1fM", e.finalCash, e.peakCash),
                            style = MaterialTheme.typography.labelSmall,
                            color = BroadcastSky
                        )
                        if (!e.successorArchetype.isNullOrBlank()) {
                            Text(
                                text = "Successor Chosen: ${com.example.engine.EndgameEngine.successorLabel(e.successorArchetype)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = BroadcastEmerald
                            )
                        }
                        Text(e.reason, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
