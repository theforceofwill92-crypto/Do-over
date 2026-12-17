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
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.engine.CbaBargainingEngine
import com.example.model.LeagueState
import com.example.ui.theme.*

@Composable
fun CbaBargainingModal(
    league: LeagueState,
    onSelectClause: (clauseId: String, optionIndex: Int) -> Unit,
    onRatify: () -> Unit,
    onEscalateLockout: () -> Unit,
    onDismiss: () -> Unit
) {
    val summit = league.cbaSummit
    val approval = CbaBargainingEngine.computeApproval(league, summit)
    val lockoutStage = league.lockoutState.stage

    Dialog(
        onDismissRequest = { if (league.cbaYearsLeft > 0 && !league.lockoutState.active) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .background(BroadcastBg)
                .systemBarsPadding(),
            color = BroadcastBg
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(BroadcastSurface)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.Gavel, contentDescription = null, tint = BroadcastAmber)
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "CBA BARGAINING SUMMIT",
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary
                            )
                            Text(
                                text = "Lockout Stage $lockoutStage/3 • Canceled Streak: ${league.lockoutState.consecutiveCanceledSeasons}/2",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (lockoutStage > 0) BroadcastRed else BroadcastSky
                            )
                        }
                    }
                    if (league.cbaYearsLeft > 0 && !league.lockoutState.active) {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Filled.Close, contentDescription = "Close CBA Summit", tint = TextSecondary)
                        }
                    }
                }

                // Live Owner Coalition vs Union Approval Bars (50% required each)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(BroadcastSurfaceElevated)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ApprovalBar(
                        label = "OWNER COALITION APPROVAL",
                        pct = approval.ownerApproval,
                        accent = BroadcastAmber
                    )
                    ApprovalBar(
                        label = "PLAYERS UNION APPROVAL",
                        pct = approval.unionApproval,
                        accent = BroadcastSky
                    )
                    Text(
                        text = if (approval.canRatify) {
                            "Both sides >= 50% — Ready to ratify new 5-Year CBA!"
                        } else {
                            "Both Owner Coalition and Players Union must reach >= 50% to ratify."
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (approval.canRatify) BroadcastEmerald else BroadcastAmber
                    )
                }

                // 4 Clauses Scroll List
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CbaBargainingEngine.clauses.forEach { group ->
                        val selectedIdx = when (group.id) {
                            "revenueSplit" -> summit.revenueSplitClause
                            "capStructure" -> summit.capStructureClause
                            "scheduleBye" -> summit.scheduleByeClause
                            else -> summit.disciplineClause
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(BroadcastSurface)
                                .border(1.dp, BroadcastBorder, RoundedCornerShape(12.dp))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(group.title, style = MaterialTheme.typography.titleMedium, color = BroadcastAmber)
                            group.options.forEach { opt ->
                                val isSelected = selectedIdx == opt.index
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 52.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isSelected) BroadcastEmeraldContainer.copy(alpha = 0.35f) else BroadcastBg)
                                        .border(
                                            1.dp,
                                            if (isSelected) BroadcastEmerald else BroadcastBorder,
                                            RoundedCornerShape(8.dp)
                                        )
                                        .clickable { onSelectClause(group.id, opt.index) }
                                        .padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                        Text(opt.label, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                        Text(opt.detail, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        val ownSign = if (opt.ownerDelta >= 0) "+" else ""
                                        val uniSign = if (opt.unionDelta >= 0) "+" else ""
                                        Text("Own $ownSign${opt.ownerDelta}%", style = MaterialTheme.typography.labelSmall, color = BroadcastAmber)
                                        Text("Uni $uniSign${opt.unionDelta}%", style = MaterialTheme.typography.labelSmall, color = BroadcastSky)
                                    }
                                }
                            }
                        }
                    }
                }

                // Bottom Action Bar
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(BroadcastSurface)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onRatify,
                        enabled = approval.canRatify,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("cba_ratify_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BroadcastEmerald,
                            contentColor = BroadcastBg
                        ),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("RATIFY 5-YEAR CBA", style = MaterialTheme.typography.titleMedium)
                    }
                    val nextStageLabel = when (lockoutStage) {
                        0 -> "DEADLOCK -> STAGE 1: CANCEL PRESEASON"
                        1 -> "ESCALATE -> STAGE 2: HALF-SEASON + RIVAL POACHING"
                        else -> "ESCALATE -> STAGE 3: FULL SEASON CANCELED"
                    }
                    OutlinedButton(
                        onClick = onEscalateLockout,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("cba_escalate_lockout_button"),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = BroadcastRed),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(nextStageLabel, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun ApprovalBar(label: String, pct: Int, accent: Color) {
    val barColor = if (pct >= 50) BroadcastEmerald else accent
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            Text(
                text = "$pct% (Req >= 50%)",
                style = MaterialTheme.typography.labelSmall,
                color = if (pct >= 50) BroadcastEmerald else BroadcastRed
            )
        }
        LinearProgressIndicator(
            progress = { (pct / 100f).coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = barColor,
            trackColor = BroadcastBg
        )
    }
}
