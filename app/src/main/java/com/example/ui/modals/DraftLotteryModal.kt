package com.example.ui.modals

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.engine.DraftPickEngine
import com.example.model.DraftLotteryResult
import com.example.model.LeagueState
import com.example.model.LotteryRevealEntry
import com.example.ui.components.LotteryConfettiOverlay
import com.example.ui.components.LotteryDrumCanvas
import com.example.ui.theme.*
import java.util.Locale

@Composable
fun DraftLotteryModal(
    league: LeagueState,
    result: DraftLotteryResult,
    onFinalizeAndLaunchSeason: (DraftLotteryResult) -> Unit,
    onCancel: () -> Unit
) {
    val view = androidx.compose.ui.platform.LocalView.current
    val totalSlots = result.reveals.size
    // revealedCount = how many envelopes from #totalSlots down to #1 have been opened
    var revealedCount by remember(result.draftYear) { mutableStateOf(0) }
    val revealedEntries = remember(revealedCount, result) {
        if (revealedCount <= 0) emptyList()
        else result.reveals.takeLast(revealedCount).reversed()
    }
    val latestReveal = revealedEntries.lastOrNull()
    val allRevealed = revealedCount >= totalSlots
    LaunchedEffect(revealedCount) {
        if (revealedCount > 0) {
            val cue = if (allRevealed) com.example.util.BroadcastCue.FANFARE else com.example.util.BroadcastCue.LOTTERY_TICK
            com.example.util.BroadcastFeedback.trigger(view, cue, league.soundEffectsEnabled, league.hapticsEnabled)
        }
    }
    val winnerReveal = if (allRevealed) result.reveals.firstOrNull { it.pickNumber == 1 } else null
    val nextPickNumber = if (allRevealed) null else totalSlots - revealedCount
    val isDrawing = !allRevealed && revealedCount > 0

    // Flashing border pulse when protection triggers
    val pulseInf = rememberInfiniteTransition(label = "prot_flash")
    val flashAlpha by pulseInf.animateFloat(
        initialValue = 0.55f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(420), RepeatMode.Reverse),
        label = "flash_a"
    )

    Dialog(
        onDismissRequest = { if (!allRevealed && revealedCount == 0) onCancel() },
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF070C18), BroadcastBg, Color(0xFF0A1120))
                    )
                )
        ) {
            if (winnerReveal != null) {
                LotteryConfettiOverlay(modifier = Modifier.fillMaxSize())
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Live Broadcast Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(BroadcastRed.copy(alpha = flashAlpha))
                        )
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "LIVE • ${result.draftYear} DRAFT LOTTERY BROADCAST",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = if (result.wonderkidName != null) {
                                    "⭐ GENERATIONAL SWEEPSTAKES: ${result.wonderkidName} (${result.wonderkidPosition}, ${result.wonderkidRating} OVR)"
                                } else {
                                    "Official Weighted Ping-Pong Ball Drawing • ${league.leagueName}"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (result.wonderkidName != null) BroadcastAmber else BroadcastSky
                            )
                        }
                    }
                    Icon(Icons.Filled.Tv, contentDescription = "Broadcast", tint = BroadcastAmber)
                }

                // Animated Drum + Live Commentary Ticker
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(BroadcastSurface)
                        .border(1.dp, if (winnerReveal != null) BroadcastAmber else BroadcastBorder, RoundedCornerShape(16.dp))
                        .padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LotteryDrumCanvas(
                        oddsTable = result.oddsTable,
                        isDrawing = isDrawing,
                        latestPickNumber = latestReveal?.pickNumber,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(145.dp)
                    )
                    val commentaryText = latestReveal?.commentary
                        ?: "Envelopes sealed for #${totalSlots} down to #1. Tap 'Reveal Next Pick' to go live on air!"
                    Surface(
                        color = BroadcastBg,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (latestReveal != null) "PICK #${latestReveal.pickNumber}: $commentaryText" else commentaryText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = when {
                                latestReveal?.protectionTriggered == true -> BroadcastAmber
                                latestReveal?.pickNumber == 1 -> BroadcastEmerald
                                else -> TextPrimary
                            },
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                // Flashing Protection Triggered Alert Banner
                AnimatedVisibility(
                    visible = latestReveal?.protectionTriggered == true,
                    enter = fadeIn() + expandVertically()
                ) {
                    latestReveal?.let { prot ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(BroadcastRedContainer)
                                .border(2.dp, BroadcastAmber.copy(alpha = flashAlpha), RoundedCornerShape(12.dp))
                                .padding(12.dp)
                                .testTag("lottery_protection_banner"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Filled.Lock, contentDescription = "Protected", tint = BroadcastAmber)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "🔒 PROTECTION TRIGGERED — PICK STAYS IN ${prot.drawnTeamAbbr}!",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = BroadcastAmber,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = "${prot.protection} activated at #${prot.pickNumber}. Debt rolls to ${prot.rolloverYear} Round 1 (Unprotected).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextPrimary
                                )
                            }
                        }
                    }
                }

                // #1 Pick Winner & Wonderkid Celebration Banner
                AnimatedVisibility(
                    visible = winnerReveal != null,
                    enter = fadeIn() + expandVertically()
                ) {
                    winnerReveal?.let { win ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(Color(win.primaryColor).copy(alpha = 0.55f), BroadcastAmberContainer)
                                    )
                                )
                                .border(2.dp, BroadcastAmber, RoundedCornerShape(14.dp))
                                .padding(14.dp)
                                .testTag("lottery_winner_card"),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Filled.Star, contentDescription = "Winner", tint = BroadcastAmber)
                                Text(
                                    text = "#1 OVERALL PICK WINNER",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = BroadcastAmber,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Text(
                                text = win.winningTeamName.uppercase(),
                                style = MaterialTheme.typography.headlineSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.Black
                            )
                            if (result.wonderkidName != null) {
                                Text(
                                    text = "GENERATIONAL WONDERKID: ${result.wonderkidName} (${result.wonderkidPosition}, ${result.wonderkidRating} OVR) heads to ${win.winningTeamAbbr}!",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = BroadcastEmerald
                                )
                            }
                        }
                    }
                }

                // Controls: Reveal Next Pick / Jump to Top 4 / Finalize
                if (!allRevealed) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { if (revealedCount < totalSlots) revealedCount += 1 },
                            modifier = Modifier
                                .weight(1.3f)
                                .height(50.dp)
                                .testTag("lottery_reveal_next_btn"),
                            colors = ButtonDefaults.buttonColors(containerColor = BroadcastAmber, contentColor = BroadcastBg)
                        ) {
                            Text("Reveal Pick #${nextPickNumber ?: 1}", fontWeight = FontWeight.Bold)
                        }
                        if (totalSlots > 4 && revealedCount < totalSlots - 4) {
                            OutlinedButton(
                                onClick = { revealedCount = totalSlots - 4 },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("lottery_jump_top4_btn")
                            ) {
                                Text("Jump to Top 4", color = BroadcastSky)
                            }
                        }
                    }
                } else {
                    Button(
                        onClick = { onFinalizeAndLaunchSeason(result) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("lottery_finalize_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = BroadcastEmerald, contentColor = BroadcastBg)
                    ) {
                        Text("ENTER ${result.draftYear} LIVE ROOKIE DRAFT NIGHT ->", fontWeight = FontWeight.ExtraBold)
                    }
                }

                // Revealed Reverse-Order Envelopes
                if (revealedEntries.isNotEmpty()) {
                    Text(
                        text = "REVEALED DRAFT ORDER (${revealedCount}/${totalSlots})",
                        style = MaterialTheme.typography.labelMedium,
                        color = BroadcastAmber
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        revealedEntries.reversed().forEach { entry ->
                            RevealedPickRow(entry = entry)
                        }
                    }
                }

                // Pre-Draw Odds Table
                Text(
                    text = "PRE-DRAW LOTTERY ODDS TABLE",
                    style = MaterialTheme.typography.labelMedium,
                    color = BroadcastSky
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(BroadcastSurface)
                        .border(1.dp, BroadcastBorder, RoundedCornerShape(12.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Text("SEED / TEAM", style = MaterialTheme.typography.labelSmall, color = TextMuted, modifier = Modifier.weight(1.8f))
                        Text("REC", style = MaterialTheme.typography.labelSmall, color = TextMuted, modifier = Modifier.weight(0.7f))
                        Text("#1 %", style = MaterialTheme.typography.labelSmall, color = TextMuted, modifier = Modifier.weight(0.7f))
                        Text("TOP-4 %", style = MaterialTheme.typography.labelSmall, color = TextMuted, modifier = Modifier.weight(0.8f))
                    }
                    HorizontalDivider(color = BroadcastBorder)
                    result.oddsTable.forEach { row ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1.8f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(Color(row.primaryColor))
                                )
                                Text(
                                    text = "${row.oddsRank}. ${row.teamAbbr} ${if (row.expansionBanned) "(BAN)" else ""}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (row.expansionBanned) BroadcastRed else TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(row.recordLabel, style = MaterialTheme.typography.bodySmall, color = TextSecondary, modifier = Modifier.weight(0.7f))
                            Text(
                                text = String.format(Locale.US, "%.1f%%", row.numberOnePct),
                                style = MaterialTheme.typography.bodySmall,
                                color = if (row.expansionBanned) TextMuted else BroadcastAmber,
                                modifier = Modifier.weight(0.7f)
                            )
                            Text(
                                text = String.format(Locale.US, "%.1f%%", row.topFourPct),
                                style = MaterialTheme.typography.bodySmall,
                                color = if (row.expansionBanned) TextMuted else BroadcastSky,
                                modifier = Modifier.weight(0.8f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RevealedPickRow(entry: LotteryRevealEntry) {
    val borderColor = when {
        entry.pickNumber == 1 -> BroadcastAmber
        entry.protectionTriggered -> BroadcastRed
        entry.isTraded -> BroadcastSky
        else -> BroadcastBorder
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(BroadcastSurface)
            .border(1.dp, borderColor, RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(if (entry.pickNumber == 1) BroadcastAmber else BroadcastBg),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "#${entry.pickNumber}",
                style = MaterialTheme.typography.labelLarge,
                color = if (entry.pickNumber == 1) BroadcastBg else BroadcastAmber,
                fontWeight = FontWeight.Black
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = entry.winningTeamName,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            val subText = when {
                entry.protectionTriggered -> "🔒 ${DraftPickEngine.shortProtectionTag(entry.protection)} kept pick (debt -> ${entry.rolloverYear} Unprot.)"
                entry.isTraded -> "Traded from ${entry.drawnTeamAbbr} (${DraftPickEngine.shortProtectionTag(entry.protection)})"
                else -> "Original owner retains pick"
            }
            Text(
                text = subText,
                style = MaterialTheme.typography.bodySmall,
                color = when {
                    entry.protectionTriggered -> BroadcastAmber
                    entry.isTraded -> BroadcastSky
                    else -> TextSecondary
                }
            )
        }
    }
}
