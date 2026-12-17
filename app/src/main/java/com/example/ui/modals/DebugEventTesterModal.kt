package com.example.ui.modals

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.CrisisBatchACatalog
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DebugEventTesterModal(
    onTriggerCbaSummit: () -> Unit,
    onTriggerBatchACrisis: (String) -> Unit,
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
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.BugReport, contentDescription = null, tint = BroadcastAmber)
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text("DEBUG EVENT TESTER DRAWER", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        Text("Trigger CBA Summit or any 3-Act Crisis immediately", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close Debug Tester", tint = TextSecondary)
                }
            }

            // CBA Bargaining Summit card
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(BroadcastEmeraldContainer.copy(alpha = 0.25f))
                    .border(1.dp, BroadcastEmerald, RoundedCornerShape(10.dp))
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Gavel, contentDescription = null, tint = BroadcastEmerald, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("CBA Bargaining Summit & 3-Stage Lockout", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    }
                    Text("4-clause negotiation, Owner/Union >=50% bars, Stages 1-3.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
                Button(
                    onClick = onTriggerCbaSummit,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("debug_trigger_cba_summit"),
                    colors = ButtonDefaults.buttonColors(containerColor = BroadcastEmerald, contentColor = BroadcastBg)
                ) {
                    Text("OPEN")
                }
            }

            HorizontalDivider(color = BroadcastBorder)
            Text("BATCH A • 10 BRANCHING 3-ACT CRISES", style = MaterialTheme.typography.labelMedium, color = BroadcastSky)

            CrisisBatchACatalog.allBatchAKeys.forEach { meta ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(BroadcastSurfaceElevated)
                        .border(1.dp, BroadcastBorder, RoundedCornerShape(10.dp))
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text("${meta.title} (${meta.key})", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        Text(meta.category, style = MaterialTheme.typography.labelSmall, color = BroadcastAmber)
                        Text(meta.summary, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                    OutlinedButton(
                        onClick = { onTriggerBatchACrisis(meta.key) },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("debug_trigger_${meta.key}"),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = BroadcastAmber)
                    ) {
                        Text("TRIGGER")
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}
