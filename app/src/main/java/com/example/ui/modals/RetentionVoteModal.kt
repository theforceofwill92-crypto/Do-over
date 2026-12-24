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
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.RetentionVoteEngine
import com.example.model.LeagueState
import com.example.model.RetentionVoteResult
import com.example.ui.theme.*

private data class RetentionPitchOption(
    val id: String,
    val title: String,
    val costLabel: String,
    val description: String
)

private val retentionPitches = listOf(
    RetentionPitchOption(
        id = "CASH_DIVIDEND",
        title = "Emergency Owner Dividend",
        costLabel = "-$15M Cash • Strongest Support",
        description = "Wire an immediate league cash payout to every club to buy broad confidence."
    ),
    RetentionPitchOption(
        id = "HARD_CAP_PLEDGE",
        title = "Hard Cap & Parity Pledge",
        costLabel = "-7 Union • Swings Small Markets",
        description = "Promise owners strict payroll containment and revenue discipline."
    ),
    RetentionPitchOption(
        id = "MEDIA_BLITZ",
        title = "Broadcast Rights Blitz",
        costLabel = "-$5M Cash • +6 TV Hype • Big Markets",
        description = "Unveil a primetime marketing push to calm flagship market owners."
    ),
    RetentionPitchOption(
        id = "DEFY_BOARD",
        title = "Defy the Owners Publicly",
        costLabel = "$0 • +8 Union • High Risk",
        description = "Stand behind players and fans, daring the Board to pull the trigger."
    )
)

/**
 * Emergency Board of Governors retention vote modal triggered when job security falls critical.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RetentionVoteModal(
    league: LeagueState,
    onExecuteVote: (pitchId: String) -> RetentionVoteResult,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedPitch by remember { mutableStateOf("CASH_DIVIDEND") }
    var voteResult by remember { mutableStateOf<RetentionVoteResult?>(null) }

    val projection = remember(selectedPitch, league.teams, league.jobSecurity) {
        RetentionVoteEngine.projectVotes(league, selectedPitch)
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
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .testTag("retention_vote_modal"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = if (league.retentionUltimatum.active) Icons.Filled.Warning else Icons.Filled.Gavel,
                        contentDescription = "Emergency Board Retention Vote",
                        tint = BroadcastRed
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "BOARD RETENTION VOTE",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                        Text(
                            text = "Job Security: ${league.jobSecurity}% • Threshold: ${RetentionVoteEngine.ULTIMATUM_THRESHOLD}%",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (league.jobSecurity <= 35) BroadcastRed else BroadcastAmber
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close Retention Vote", tint = TextSecondary)
                }
            }

            Surface(
                color = BroadcastRedContainer,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, BroadcastRed.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
            ) {
                Text(
                    text = league.retentionUltimatum.triggerReason.ifBlank {
                        league.retentionUltimatum.lastOutcomeSummary
                            ?: "Preview the Board's live sentiment. If job security drops to 35% or lower, owners call a binding no-confidence vote."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextPrimary,
                    modifier = Modifier.padding(12.dp)
                )
            }

            val display = voteResult ?: projection
            val yesRatio = (display.yesVotes.toFloat() / display.totalVotes.coerceAtLeast(1)).coerceIn(0f, 1f)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(BroadcastBg)
                    .border(1.dp, if (display.survived) BroadcastEmerald else BroadcastRed, RoundedCornerShape(10.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (voteResult == null) "PROJECTED TALLY" else "OFFICIAL RESULT",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (display.survived) BroadcastEmerald else BroadcastRed
                    )
                    Text(
                        text = "${display.yesVotes} YES — ${display.noVotes} NO",
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                        color = TextPrimary
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(12.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(BroadcastRed.copy(alpha = 0.75f))
                ) {
                    if (yesRatio > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .weight(yesRatio)
                                .background(BroadcastEmerald)
                        )
                    }
                    if (yesRatio < 1f) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .weight(1f - yesRatio)
                                .background(BroadcastRed)
                        )
                    }
                }
                Text(display.summary, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }

            if (voteResult == null) {
                Text("CHOOSE YOUR CLOSING ADDRESS", style = MaterialTheme.typography.labelMedium, color = BroadcastAmber)
                retentionPitches.forEach { pitch ->
                    val selected = selectedPitch == pitch.id
                    val affordable = when (pitch.id) {
                        "CASH_DIVIDEND" -> league.leagueCash >= 15.0
                        "MEDIA_BLITZ" -> league.leagueCash >= 5.0
                        else -> true
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) BroadcastSurfaceElevated else BroadcastBg)
                            .border(
                                1.dp,
                                if (selected) BroadcastAmber else BroadcastBorder,
                                RoundedCornerShape(10.dp)
                            )
                            .clickable(enabled = affordable) { selectedPitch = pitch.id }
                            .padding(12.dp)
                            .testTag("retention_pitch_${pitch.id.lowercase()}"),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = pitch.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (affordable) TextPrimary else TextMuted
                            )
                            RadioButton(
                                selected = selected,
                                onClick = { if (affordable) selectedPitch = pitch.id },
                                enabled = affordable
                            )
                        }
                        Text(pitch.costLabel, style = MaterialTheme.typography.labelSmall, color = BroadcastSky)
                        Text(pitch.description, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                }

                Button(
                    onClick = { voteResult = onExecuteVote(selectedPitch) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("call_retention_vote_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = BroadcastRed)
                ) {
                    Text("Call Binding Board Vote", style = MaterialTheme.typography.labelLarge)
                }
            } else {
                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("retention_vote_done_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (voteResult!!.survived) BroadcastEmerald else BroadcastRed
                    )
                ) {
                    Text(
                        text = if (voteResult!!.survived) "Return to Commissioner's Desk" else "View Career Epilogue",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}
