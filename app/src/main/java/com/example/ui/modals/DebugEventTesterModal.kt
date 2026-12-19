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
import com.example.data.CrisisBatchBCatalog
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DebugEventTesterModal(
    onTriggerCbaSummit: () -> Unit,
    onTriggerMergerModal: () -> Unit,
    onSpawnGenerationalProspect: () -> Unit,
    onMutateCash: (Double) -> Unit,
    onBoostApprovals: (Int) -> Unit,
    onTriggerOwnerMutiny: () -> Unit,
    onTriggerConflict100: () -> Unit,
    onTriggerIntegrityCollapse: () -> Unit,
    onFastForwardSeason30: () -> Unit,
    onTriggerBatchACrisis: (String) -> Unit,
    onTriggerDraftLottery: () -> Unit = {},
    onTriggerDeadlineDay: () -> Unit = {},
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
                        Text("DEV & EVENT TESTER DRAWER", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        Text("Trigger any of 24 Crises, CBA/Merger, Sandbox & Season 30", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close Debug Tester", tint = TextSecondary)
                }
            }

            // Dev Sandbox & Endgame Tools
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(BroadcastBg)
                    .border(1.dp, BroadcastAmber.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("SANDBOX, ENDGAME & STATE MUTATIONS", style = MaterialTheme.typography.labelMedium, color = BroadcastAmber)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onTriggerMergerModal,
                        modifier = Modifier.weight(1f).height(48.dp).testTag("debug_trigger_merger_modal"),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = BroadcastSky)
                    ) {
                        Text("4-Outcome Merger", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = onSpawnGenerationalProspect,
                        modifier = Modifier.weight(1f).height(48.dp).testTag("debug_spawn_wonderkid"),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = BroadcastEmerald)
                    ) {
                        Text("Spawn 95 OVR Star", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onTriggerDraftLottery,
                        modifier = Modifier.weight(1f).height(48.dp).testTag("debug_trigger_lottery"),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = BroadcastAmber)
                    ) {
                        Text("Draft Lottery Live", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = onTriggerDeadlineDay,
                        modifier = Modifier.weight(1f).height(48.dp).testTag("debug_trigger_deadline"),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = BroadcastRed)
                    ) {
                        Text("Deadline Day Live", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { onMutateCash(50.0) },
                        modifier = Modifier.weight(1f).height(48.dp).testTag("debug_cash_plus"),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = BroadcastEmerald)
                    ) {
                        Text("+$50M Cash", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = { onMutateCash(-40.0) },
                        modifier = Modifier.weight(1f).height(48.dp).testTag("debug_cash_minus"),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = BroadcastRed)
                    ) {
                        Text("-$40M Cash", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = { onBoostApprovals(20) },
                        modifier = Modifier.weight(1f).height(48.dp).testTag("debug_approvals_boost"),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = BroadcastSky)
                    ) {
                        Text("+20% Meters", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onTriggerOwnerMutiny,
                        modifier = Modifier.weight(1f).height(48.dp).testTag("debug_owner_mutiny"),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = BroadcastRed)
                    ) {
                        Text("Owner Mutiny", maxLines = 1, style = MaterialTheme.typography.labelSmall)
                    }
                    OutlinedButton(
                        onClick = onTriggerConflict100,
                        modifier = Modifier.weight(1f).height(48.dp).testTag("debug_conflict_100"),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = BroadcastRed)
                    ) {
                        Text("Conflict 100%", maxLines = 1, style = MaterialTheme.typography.labelSmall)
                    }
                    OutlinedButton(
                        onClick = onTriggerIntegrityCollapse,
                        modifier = Modifier.weight(1f).height(48.dp).testTag("debug_integrity_collapse"),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = BroadcastRed)
                    ) {
                        Text("Integrity <15%", maxLines = 1, style = MaterialTheme.typography.labelSmall)
                    }
                }
                Button(
                    onClick = onFastForwardSeason30,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("debug_fast_forward_s30"),
                    colors = ButtonDefaults.buttonColors(containerColor = BroadcastAmber, contentColor = BroadcastBg)
                ) {
                    Text("Fast-Forward to Season 30 (Unlock Retirement)", style = MaterialTheme.typography.titleSmall)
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

            HorizontalDivider(color = BroadcastBorder)
            Text("BATCH B • 14 BRANCHING 3-ACT CRISES", style = MaterialTheme.typography.labelMedium, color = BroadcastEmerald)

            CrisisBatchBCatalog.allBatchBKeys.forEach { meta ->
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
                        Text(meta.category, style = MaterialTheme.typography.labelSmall, color = BroadcastEmerald)
                        Text(meta.summary, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                    OutlinedButton(
                        onClick = { onTriggerBatchACrisis(meta.key) },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("debug_trigger_${meta.key}"),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = BroadcastEmerald)
                    ) {
                        Text("TRIGGER")
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}
