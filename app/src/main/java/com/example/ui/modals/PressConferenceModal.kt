package com.example.ui.modals

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.engine.PressConferenceEngine
import com.example.model.LeagueState
import com.example.model.PressAnswerOption
import com.example.model.PressQuestion
import com.example.ui.theme.*
import com.example.util.BroadcastCue
import com.example.util.BroadcastFeedback

@Composable
fun PressConferenceModal(
    league: LeagueState,
    onAnswerQuestion: (PressQuestion, PressAnswerOption) -> Unit,
    onFinishPresser: () -> Unit,
    onDismiss: () -> Unit
) {
    val view = LocalView.current
    val questions = remember(league.year, league.week) { PressConferenceEngine.generateSession(league) }
    var currentIndex by remember { mutableIntStateOf(0) }
    val activeQ = questions.getOrNull(currentIndex)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .background(BroadcastBg)
                .safeDrawingPadding(),
            color = BroadcastBg
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(BroadcastSurface)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Mic, contentDescription = "Press Conference", tint = BroadcastSky, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("WEEKLY PRESSER • WK ${league.week}", style = MaterialTheme.typography.labelMedium, color = BroadcastSky)
                        }
                        Text(
                            text = if (activeQ != null) "Question ${currentIndex + 1} of ${questions.size}" else "Press Conference Complete",
                            style = MaterialTheme.typography.headlineSmall,
                            color = TextPrimary
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_presser_btn")) {
                        Icon(Icons.Filled.Close, contentDescription = "Close Press Conference", tint = TextSecondary)
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (activeQ != null) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(BroadcastSurface)
                                .border(1.dp, BroadcastSky.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${activeQ.outlet.uppercase()} • ${activeQ.topic.uppercase()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BroadcastAmber,
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(
                                    color = if (activeQ.eventTag == "GENERAL") BroadcastSurfaceElevated else BroadcastSky.copy(alpha = 0.18f),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = activeQ.eventTag.replace("_", " "),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (activeQ.eventTag == "GENERAL") TextSecondary else BroadcastSky,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text("\"${activeQ.prompt}\"", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        }

                        activeQ.options.forEach { opt ->
                            val toneColor = when (opt.tone) {
                                "BOLD" -> BroadcastAmber
                                "TRANSPARENT" -> BroadcastEmerald
                                else -> BroadcastSky
                            }
                            val deltaSummary = buildList {
                                if (opt.fanDelta != 0) add("Fans ${if (opt.fanDelta > 0) "+" else ""}${opt.fanDelta}")
                                if (opt.ownerDelta != 0) add("Own ${if (opt.ownerDelta > 0) "+" else ""}${opt.ownerDelta}")
                                if (opt.unionDelta != 0) add("Union ${if (opt.unionDelta > 0) "+" else ""}${opt.unionDelta}")
                                if (opt.sponsorDelta != 0) add("Spon ${if (opt.sponsorDelta > 0) "+" else ""}${opt.sponsorDelta}")
                                if (opt.tvHypeDelta != 0) add("Hype ${if (opt.tvHypeDelta > 0) "+" else ""}${opt.tvHypeDelta}")
                                if (opt.securityDelta != 0) add("Job ${if (opt.securityDelta > 0) "+" else ""}${opt.securityDelta}")
                            }.joinToString(" • ")

                            Surface(
                                onClick = {
                                    BroadcastFeedback.trigger(view, BroadcastCue.CLICK, league.soundEffectsEnabled, league.hapticsEnabled)
                                    onAnswerQuestion(activeQ, opt)
                                    currentIndex++
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = BroadcastSurface,
                                border = androidx.compose.foundation.BorderStroke(1.dp, toneColor.copy(alpha = 0.6f)),
                                modifier = Modifier.fillMaxWidth().testTag("press_opt_${opt.id}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(opt.label, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                        Text(opt.tone, style = MaterialTheme.typography.labelSmall, color = toneColor)
                                    }
                                    Text("\"${opt.quote}\"", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                    Text(deltaSummary, style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily), color = toneColor)
                                }
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(BroadcastSurface)
                                .border(1.dp, BroadcastEmerald.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("Mic Drop — Headlines Filed", style = MaterialTheme.typography.titleLarge, color = BroadcastEmerald)
                            Text(
                                "Your quotes have hit the League Wire. Next press availability opens in 3 weeks.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                            Button(
                                onClick = onFinishPresser,
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("finish_presser_btn"),
                                colors = ButtonDefaults.buttonColors(containerColor = BroadcastEmerald, contentColor = BroadcastBg)
                            ) {
                                Text("Return to Desk")
                            }
                        }
                    }
                }
            }
        }
    }
}
