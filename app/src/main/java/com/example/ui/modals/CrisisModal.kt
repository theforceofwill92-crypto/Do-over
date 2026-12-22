package com.example.ui.modals

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import com.example.model.ActiveCrisis
import com.example.model.CrisisOption
import com.example.model.ScheduledGame
import com.example.ui.theme.*
import com.example.util.BroadcastCue
import com.example.util.BroadcastFeedback

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CrisisModal(
    crisis: ActiveCrisis,
    flaggedGame: ScheduledGame? = null,
    onInspectBoxScore: ((ScheduledGame) -> Unit)? = null,
    soundEnabled: Boolean = true,
    hapticsEnabled: Boolean = true,
    onSelectOption: (CrisisOption) -> Unit
) {
    val view = LocalView.current
    LaunchedEffect(crisis.id) {
        BroadcastFeedback.trigger(view, BroadcastCue.CRISIS_BREAK, soundEnabled, hapticsEnabled)
    }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val accent = if (crisis.severity == "EMERGENCY" || crisis.severity == "CRITICAL") BroadcastRed else BroadcastAmber

    ModalBottomSheet(
        onDismissRequest = { /* Mandatory commissioner ruling */ },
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
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(accent.copy(alpha = 0.16f))
                    .border(1.dp, accent, RoundedCornerShape(8.dp))
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.Warning, contentDescription = "Crisis Alert", tint = accent)
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    val actTag = if (crisis.totalActs > 1) " • ACT ${crisis.stage} OF ${crisis.totalActs}" else ""
                    Text(
                        text = "${crisis.severity}$actTag • BREAKING NEWS",
                        style = MaterialTheme.typography.labelSmall,
                        color = accent
                    )
                    Text(
                        text = crisis.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                }
            }

            Text(
                text = crisis.headline,
                style = MaterialTheme.typography.titleMedium,
                color = BroadcastAmber
            )
            Text(
                text = crisis.description,
                style = MaterialTheme.typography.bodyLarge,
                color = TextSecondary
            )
            if (crisis.stage < crisis.totalActs && crisis.options.any { it.nextAct != null }) {
                Text(
                    text = "Fallout from this ruling will develop over the next 1–2 weeks.",
                    style = MaterialTheme.typography.labelMedium,
                    color = BroadcastSky
                )
            }

            val anomalyNote = flaggedGame?.boxScore?.scandalAnomalyNote
            if (flaggedGame != null && flaggedGame.boxScore != null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(BroadcastRed.copy(alpha = 0.10f))
                        .border(1.dp, BroadcastRed.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "FLAGGED TELEMETRY • WEEK ${flaggedGame.week} (${flaggedGame.boxScore.awayScore}-${flaggedGame.boxScore.homeScore})",
                        style = MaterialTheme.typography.labelSmall,
                        color = BroadcastRed
                    )
                    if (!anomalyNote.isNullOrBlank()) {
                        Text(
                            text = anomalyNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary
                        )
                    }
                    if (onInspectBoxScore != null) {
                        OutlinedButton(
                            onClick = { onInspectBoxScore(flaggedGame) },
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = BroadcastAmber)
                        ) {
                            Text("Inspect Flagged Box Score Anomaly")
                        }
                    }
                }
            }

            HorizontalDivider(color = BroadcastBorder)

            Text(
                text = "COMMISSIONER RULING",
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary
            )

            crisis.options.forEach { option ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 56.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(BroadcastSurfaceElevated)
                        .border(1.dp, BroadcastBorder, RoundedCornerShape(10.dp))
                        .clickable { onSelectOption(option) }
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = option.label,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = option.subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    val chips = buildImpactTags(option)
                    if (chips.isNotEmpty()) {
                        Text(
                            text = chips.joinToString("  •  "),
                            style = MaterialTheme.typography.labelSmall,
                            color = BroadcastSky
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

private fun buildImpactTags(opt: CrisisOption): List<String> {
    val tags = mutableListOf<String>()
    if (opt.cashDelta != 0.0) tags += "${if (opt.cashDelta > 0) "+" else ""}$${opt.cashDelta.toInt()}M Cash"
    if (opt.fanDelta != 0) tags += "${if (opt.fanDelta > 0) "+" else ""}${opt.fanDelta}% Fans"
    if (opt.unionDelta != 0) tags += "${if (opt.unionDelta > 0) "+" else ""}${opt.unionDelta}% Union"
    if (opt.sponsorDelta != 0) tags += "${if (opt.sponsorDelta > 0) "+" else ""}${opt.sponsorDelta}% Sponsor"
    if (opt.tvHypeDelta != 0) tags += "${if (opt.tvHypeDelta > 0) "+" else ""}${opt.tvHypeDelta}% Hype"
    return tags
}
