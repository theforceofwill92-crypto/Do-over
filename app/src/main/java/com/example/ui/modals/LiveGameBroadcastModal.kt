package com.example.ui.modals

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.engine.LiveBroadcastSession
import com.example.model.LeagueState
import com.example.ui.components.TeamLogo
import com.example.ui.theme.*
import kotlinx.coroutines.delay

/**
 * Live game-day and Finals play-by-play broadcast modal with playback controls,
 * momentum bar, live scoreboard, and a mid-game producer commercial choice.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiveGameBroadcastModal(
    league: LeagueState,
    session: LiveBroadcastSession,
    onFinalize: (producerChoice: String?) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val home = remember(league.teams, session.game.homeId) { league.teams.find { it.id == session.game.homeId } }
    val away = remember(league.teams, session.game.awayId) { league.teams.find { it.id == session.game.awayId } }

    var currentIndex by remember(session.game.id) { mutableIntStateOf(0) }
    var isPlaying by remember(session.game.id) { mutableStateOf(true) }
    var producerChoice by remember(session.game.id) { mutableStateOf<String?>(null) }

    val totalEvents = session.events.size.coerceAtLeast(1)
    val atEnd = currentIndex >= totalEvents - 1
    val midpoint = (totalEvents / 2).coerceAtLeast(1)
    val awaitingProducer = producerChoice == null && currentIndex >= midpoint && !atEnd

    LaunchedEffect(isPlaying, currentIndex, awaitingProducer, session.game.id) {
        if (isPlaying && !atEnd && !awaitingProducer) {
            delay(850L)
            currentIndex = (currentIndex + 1).coerceAtMost(totalEvents - 1)
        }
    }

    val currentEvent = session.events.getOrElse(currentIndex) { session.events.last() }
    val visibleFeed = remember(currentIndex, session.events) {
        session.events.subList(0, (currentIndex + 1).coerceAtMost(session.events.size)).reversed()
    }
    val totalPoints = (currentEvent.homeScore + currentEvent.awayScore).coerceAtLeast(1)
    val homeMomentum = currentEvent.homeScore.toFloat() / totalPoints.toFloat()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = BroadcastSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .testTag("live_game_broadcast_modal"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.LiveTv, contentDescription = "Live Broadcast", tint = BroadcastRed)
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = if (session.game.isPlayoff) "PLAYOFF BROADCAST" else "LIVE GAME-DAY",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary
                        )
                        Text(
                            text = session.game.playoffRoundLabel ?: "Week ${session.game.week} Marquee",
                            style = MaterialTheme.typography.labelSmall,
                            color = BroadcastAmber
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close Broadcast", tint = TextSecondary)
                }
            }

            // Scoreboard Header
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(BroadcastBg)
                    .border(1.dp, if (atEnd) BroadcastEmerald else BroadcastAmber.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        if (away != null) TeamLogo(team = away, size = 34.dp)
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(away?.abbreviation ?: "AWY", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text(away?.city ?: "Away", style = MaterialTheme.typography.labelSmall, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${currentEvent.awayScore} – ${currentEvent.homeScore}",
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = BroadcastAmber
                        )
                        Surface(color = BroadcastSurfaceElevated, shape = RoundedCornerShape(4.dp)) {
                            Text(
                                text = "${currentEvent.periodLabel} • ${currentEvent.clockLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (atEnd) BroadcastEmerald else BroadcastSky,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.End,
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(horizontalAlignment = Alignment.End) {
                            Text(home?.abbreviation ?: "HOM", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text(home?.city ?: "Home", style = MaterialTheme.typography.labelSmall, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Spacer(Modifier.width(8.dp))
                        if (home != null) TeamLogo(team = home, size = 34.dp)
                    }
                }

                // Momentum Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(BroadcastSurfaceElevated)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .weight((1f - homeMomentum).coerceIn(0.08f, 0.92f))
                            .background(BroadcastSky)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .weight(homeMomentum.coerceIn(0.08f, 0.92f))
                            .background(BroadcastAmber)
                    )
                }
            }

            // Mid-Game Producer Decision
            if (awaitingProducer) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(BroadcastAmberContainer)
                        .border(1.dp, BroadcastAmber, RoundedCornerShape(10.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "PRODUCER CALL • HALFTIME BREAK",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = BroadcastAmber
                    )
                    Text(
                        text = "Insert extra prime-time ad spots for revenue, or stay commercial-free for fans?",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                producerChoice = "AD_BREAK"
                                isPlaying = true
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("broadcast_ad_break_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = BroadcastEmerald)
                        ) {
                            Text("+$2.5M Ads", style = MaterialTheme.typography.labelMedium)
                        }
                        OutlinedButton(
                            onClick = {
                                producerChoice = "UNINTERRUPTED"
                                isPlaying = true
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("broadcast_uninterrupted_button")
                        ) {
                            Text("+Fans / Hype", style = MaterialTheme.typography.labelMedium, color = BroadcastSky)
                        }
                    }
                }
            }

            // Playback Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = { isPlaying = !isPlaying },
                    enabled = !atEnd,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("broadcast_play_pause_button")
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play"
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(if (isPlaying) "Pause" else "Play")
                }
                OutlinedButton(
                    onClick = {
                        isPlaying = false
                        currentIndex = (currentIndex + 1).coerceAtMost(totalEvents - 1)
                    },
                    enabled = !atEnd,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("broadcast_step_button")
                ) {
                    Icon(Icons.Filled.SkipNext, contentDescription = "Next Play")
                    Spacer(Modifier.width(4.dp))
                    Text("Step")
                }
                OutlinedButton(
                    onClick = {
                        isPlaying = false
                        currentIndex = totalEvents - 1
                    },
                    enabled = !atEnd,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("broadcast_skip_button")
                ) {
                    Icon(Icons.Filled.FastForward, contentDescription = "Skip to Final")
                    Spacer(Modifier.width(4.dp))
                    Text("Final")
                }
            }

            // Play-by-Play Feed
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 160.dp, max = 260.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(visibleFeed, key = { it.id }) { ev ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (ev.isKeyMoment) BroadcastSurfaceElevated else BroadcastBg)
                            .border(
                                1.dp,
                                if (ev.isKeyMoment) BroadcastAmber.copy(alpha = 0.6f) else BroadcastBorder,
                                RoundedCornerShape(8.dp)
                            )
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(50.dp)) {
                            Text(ev.periodLabel, style = MaterialTheme.typography.labelSmall, color = BroadcastAmber)
                            Text(
                                "${ev.awayScore}-${ev.homeScore}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                color = TextSecondary
                            )
                        }
                        Text(
                            text = ev.headline,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Button(
                onClick = { onFinalize(producerChoice) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("broadcast_finalize_button"),
                colors = ButtonDefaults.buttonColors(containerColor = if (atEnd) BroadcastEmerald else BroadcastSky)
            ) {
                Text(
                    text = if (atEnd) "Record Final & Open Box Score" else "Finish & Save Result",
                    style = MaterialTheme.typography.labelLarge
                )
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}
