package com.example.ui.modals

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.AwardWinnerCard
import com.example.model.LeagueState
import com.example.model.SeasonAwardsGala
import com.example.model.Team
import com.example.ui.components.TeamLogo
import com.example.ui.theme.*
import com.example.util.BroadcastCue
import com.example.util.BroadcastFeedback

@Composable
fun AnnualAwardsGalaModal(
    league: LeagueState,
    gala: SeasonAwardsGala,
    proceedToOffseasonLabel: String? = null,
    onOpenPlayerId: (String) -> Unit,
    onProceedToOffseason: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val view = LocalView.current
    var tab by remember { mutableStateOf("ENVELOPES") } // "ENVELOPES" | "ALL_LEAGUE" | "ARCHIVE"
    var revealedKeys by remember(gala.year) { mutableStateOf(emptySet<String>()) }
    val allRevealed = gala.winners.all { it.awardKey in revealedKeys }

    LaunchedEffect(gala.year) {
        BroadcastFeedback.trigger(view, BroadcastCue.FANFARE, league.soundEffectsEnabled, league.hapticsEnabled)
    }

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
                // Dark-Gold Red Carpet Stage Header
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF422006), BroadcastSurface, BroadcastBg)
                            )
                        )
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.EmojiEvents, contentDescription = "Honors Gala Trophy", tint = BroadcastAmber, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("${gala.year} RED-CARPET BROADCAST", style = MaterialTheme.typography.labelMedium, color = BroadcastAmber)
                            }
                            Text("LEAGUE HONORS GALA", style = MaterialTheme.typography.headlineMedium, color = TextPrimary, fontWeight = FontWeight.Bold)
                            Text("Tap each gold envelope to unveil trophy winners & finalists", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("close_awards_gala_button")
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = "Close Honors Gala", tint = TextSecondary)
                        }
                    }
                }

                // Segmented Tabs + Reveal All Button
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf("ENVELOPES" to "Trophies", "ALL_LEAGUE" to "All-League", "ARCHIVE" to "Past (${league.awardsGalaHistory.size})").forEach { (id, label) ->
                        FilterChip(
                            selected = tab == id,
                            onClick = {
                                BroadcastFeedback.trigger(view, BroadcastCue.CLICK, league.soundEffectsEnabled, league.hapticsEnabled)
                                tab = id
                            },
                            label = { Text(label) },
                            modifier = Modifier.height(48.dp).testTag("gala_tab_${id.lowercase()}")
                        )
                    }
                }

                AnimatedContent(targetState = tab, modifier = Modifier.weight(1f), label = "galaTab") { activeTab ->
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        when (activeTab) {
                            "ENVELOPES" -> {
                                item { ChampionSpotlightCard(gala) }
                                if (!allRevealed) {
                                    item {
                                        Button(
                                            onClick = {
                                                BroadcastFeedback.trigger(view, BroadcastCue.FANFARE, league.soundEffectsEnabled, league.hapticsEnabled)
                                                revealedKeys = gala.winners.map { it.awardKey }.toSet()
                                            },
                                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("reveal_all_awards_btn"),
                                            colors = ButtonDefaults.buttonColors(containerColor = BroadcastAmber, contentColor = BroadcastBg)
                                        ) {
                                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Reveal All Winners", fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                                items(gala.winners, key = { it.awardKey }) { card ->
                                    val isOpen = card.awardKey in revealedKeys
                                    val team = league.teams.find { it.id == card.teamId }
                                    EnvelopeAwardCard(
                                        card = card,
                                        team = team,
                                        isRevealed = isOpen,
                                        onReveal = {
                                            BroadcastFeedback.trigger(view, BroadcastCue.FANFARE, league.soundEffectsEnabled, league.hapticsEnabled)
                                            revealedKeys = revealedKeys + card.awardKey
                                        },
                                        onInspectWinner = {
                                            if (!card.isCoachAward) onOpenPlayerId(card.playerId)
                                        }
                                    )
                                }
                            }
                            "ALL_LEAGUE" -> {
                                val first = gala.allLeagueTeams.filter { it.tierLabel == "1st Team" }
                                val second = gala.allLeagueTeams.filter { it.tierLabel == "2nd Team" }
                                item { Text("ALL-LEAGUE 1ST TEAM", style = MaterialTheme.typography.labelMedium, color = BroadcastAmber) }
                                items(first, key = { "1_${it.playerId}" }) { sel ->
                                    AllLeagueRow(sel.position, sel.playerName, sel.teamAbbr, sel.statLine, BroadcastAmber) {
                                        onOpenPlayerId(sel.playerId)
                                    }
                                }
                                item {
                                    Spacer(Modifier.height(4.dp))
                                    Text("ALL-LEAGUE 2ND TEAM", style = MaterialTheme.typography.labelMedium, color = BroadcastSky)
                                }
                                items(second, key = { "2_${it.playerId}" }) { sel ->
                                    AllLeagueRow(sel.position, sel.playerName, sel.teamAbbr, sel.statLine, BroadcastSky) {
                                        onOpenPlayerId(sel.playerId)
                                    }
                                }
                            }
                            else -> {
                                if (league.awardsGalaHistory.isEmpty()) {
                                    item {
                                        Text("No archived galas yet. Complete a season finale to record trophies.", color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
                                    }
                                } else {
                                    items(league.awardsGalaHistory, key = { it.year }) { past ->
                                        val mvp = past.winners.firstOrNull { it.awardKey == "MVP" }
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(BroadcastSurface)
                                                .border(1.dp, BroadcastBorder, RoundedCornerShape(10.dp))
                                                .padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Text("${past.year} • ${past.championTeamName}", style = MaterialTheme.typography.titleMedium, color = BroadcastAmber)
                                            mvp?.let { Text("MVP: ${it.playerName} (${it.teamAbbr}) • ${it.statLine}", style = MaterialTheme.typography.bodySmall, color = TextPrimary) }
                                            Text("Exec: ${past.executiveOfYearOwner}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Bottom Action Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(BroadcastSurface)
                        .border(1.dp, BroadcastBorder)
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f).height(48.dp)) {
                        Text("Close")
                    }
                    if (onProceedToOffseason != null && proceedToOffseasonLabel != null) {
                        Button(
                            onClick = {
                                BroadcastFeedback.trigger(view, BroadcastCue.FANFARE, league.soundEffectsEnabled, league.hapticsEnabled)
                                onProceedToOffseason()
                            },
                            modifier = Modifier.weight(1.4f).height(48.dp).testTag("gala_proceed_offseason_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = BroadcastAmber, contentColor = BroadcastBg)
                        ) {
                            Text(proceedToOffseasonLabel, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChampionSpotlightCard(gala: SeasonAwardsGala) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF422006), BroadcastSurfaceElevated)))
            .border(1.5.dp, BroadcastAmber, RoundedCornerShape(14.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text("WORLD CHAMPIONS", style = MaterialTheme.typography.labelSmall, color = BroadcastAmber)
        Text(gala.championTeamName, style = MaterialTheme.typography.headlineSmall, color = TextPrimary, fontWeight = FontWeight.Bold)
        Text(gala.finalsSummary, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
    }
}

@Composable
private fun EnvelopeAwardCard(
    card: AwardWinnerCard,
    team: Team?,
    isRevealed: Boolean,
    onReveal: () -> Unit,
    onInspectWinner: () -> Unit
) {
    val accent = when (card.awardKey) {
        "MVP" -> BroadcastAmber
        "ROY" -> BroadcastSky
        "DPOY" -> BroadcastEmerald
        else -> Color(0xFFC084FC)
    }
    if (!isRevealed) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 68.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF3F2305), BroadcastSurface)))
                .border(1.5.dp, BroadcastAmber.copy(alpha = 0.75f), RoundedCornerShape(14.dp))
                .clickable(onClick = onReveal)
                .padding(16.dp)
                .testTag("envelope_${card.awardKey}"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(Icons.Filled.Mail, contentDescription = "Sealed ${card.awardLabel} Envelope", tint = BroadcastAmber, modifier = Modifier.size(28.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(card.awardLabel.uppercase(), style = MaterialTheme.typography.titleSmall, color = BroadcastAmber, fontWeight = FontWeight.Bold)
                Text("Tap to break wax seal & reveal winner", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
            Text("OPEN", style = MaterialTheme.typography.labelMedium, color = BroadcastAmber)
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(BroadcastSurface)
                .border(1.5.dp, accent, RoundedCornerShape(14.dp))
                .clickable(onClick = onInspectWinner)
                .padding(14.dp)
                .testTag("revealed_${card.awardKey}"),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (team != null) {
                    TeamLogo(team = team, size = 44.dp)
                } else {
                    Icon(Icons.Filled.Star, contentDescription = card.awardLabel, tint = accent, modifier = Modifier.size(36.dp))
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(card.awardLabel.uppercase(), style = MaterialTheme.typography.labelSmall, color = accent)
                        if (card.isGenerational) {
                            Text("• WONDERKID", style = MaterialTheme.typography.labelSmall, color = BroadcastAmber)
                        }
                    }
                    Text("${card.playerName} (${card.teamAbbr})", style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Bold)
                    Text(card.statLine, style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily), color = BroadcastSky)
                }
            }
            Text(card.blurb, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            val runnersUp = card.finalists.filter { !it.isWinner }
            if (runnersUp.isNotEmpty()) {
                HorizontalDivider(color = BroadcastBorder)
                Text("FINALISTS", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                runnersUp.forEachIndexed { idx, f ->
                    Text(
                        text = "${idx + 2}. ${f.name} (${f.teamAbbr}) — ${f.statLine}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun AllLeagueRow(
    position: String,
    name: String,
    abbr: String,
    statLine: String,
    accent: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(BroadcastSurface)
            .border(1.dp, BroadcastBorder, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(42.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(accent.copy(alpha = 0.15f))
                .padding(vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(position, style = MaterialTheme.typography.labelSmall, color = accent)
        }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text("$name ($abbr)", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            Text(statLine, style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily), color = TextSecondary)
        }
    }
}
