package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.model.ScheduledGame
import com.example.model.SportsConfig
import com.example.model.Team
import com.example.ui.theme.*

data class DeskAlertData(
    val title: String,
    val body: String,
    val accent: Color,
    val onClick: () -> Unit
)

@Composable
fun PriorityAlertStack(alerts: List<DeskAlertData>) {
    if (alerts.isEmpty()) return
    var expanded by remember { mutableStateOf(false) }
    val primary = alerts.first()
    val extraCount = alerts.size - 1

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        AlertCard(
            title = primary.title,
            body = primary.body,
            accent = primary.accent,
            trailingText = if (extraCount > 0 && !expanded) "+$extraCount" else null,
            onClick = primary.onClick
        )
        if (extraCount > 0) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 40.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(BroadcastSurface)
                    .border(1.dp, BroadcastBorder, RoundedCornerShape(8.dp))
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .testTag("toggle_extra_alerts_button"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (expanded) "Hide $extraCount additional alert(s)" else "Show $extraCount more desk alert(s)",
                    style = MaterialTheme.typography.labelMedium,
                    color = BroadcastSky
                )
                Icon(
                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = if (expanded) "Collapse alerts" else "Expand alerts",
                    tint = BroadcastSky
                )
            }
            if (expanded) {
                alerts.drop(1).forEach { alert ->
                    AlertCard(
                        title = alert.title,
                        body = alert.body,
                        accent = alert.accent,
                        onClick = alert.onClick
                    )
                }
            }
        }
    }
}

@Composable
fun TeamsOnByeStrip(
    week: Int,
    teamsOnBye: List<Team>,
    onOpenTeamDetail: (Team) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(BroadcastSurface)
            .border(1.dp, BroadcastBorder, RoundedCornerShape(10.dp))
            .padding(10.dp)
            .testTag("teams_on_bye_strip"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "TEAMS ON BYE • WEEK $week",
                style = MaterialTheme.typography.labelMedium,
                color = BroadcastSky
            )
            Text(
                text = if (teamsOnBye.isEmpty()) "Full Slate" else "${teamsOnBye.size} Rested",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )
        }
        if (teamsOnBye.isEmpty()) {
            Text(
                text = "All franchises in action this week.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        } else {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                teamsOnBye.forEach { t ->
                    Row(
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(BroadcastSurfaceElevated)
                            .border(1.dp, BroadcastBorder, RoundedCornerShape(8.dp))
                            .clickable { onOpenTeamDetail(t) }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TeamLogo(team = t, size = 24.dp)
                        Spacer(Modifier.width(6.dp))
                        Column {
                            Text(t.abbreviation, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text("BYE", style = MaterialTheme.typography.labelSmall, color = BroadcastEmerald)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AlertCard(
    title: String,
    body: String,
    accent: Color,
    trailingText: String? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(accent.copy(alpha = 0.12f))
            .border(1.dp, accent.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Filled.Warning, contentDescription = null, tint = accent)
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium, color = accent)
            Text(text = body, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
        }
        if (trailingText != null) {
            Spacer(Modifier.width(8.dp))
            BadgeTag(trailingText, accent)
        }
    }
}

@Composable
fun MatchupCard(
    game: ScheduledGame,
    teams: List<Team>,
    onClick: () -> Unit
) {
    val home = teams.find { it.id == game.homeId }
    val away = teams.find { it.id == game.awayId }
    val box = game.boxScore

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(BroadcastSurface)
            .border(
                1.dp,
                if (game.isFlaggedScandal) BroadcastRed else if (game.isPlayoff || game.isLockedMatchup) BroadcastAmber else BroadcastBorder,
                RoundedCornerShape(10.dp)
            )
            .clickable(enabled = game.played, onClick = onClick)
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = game.playoffRoundLabel ?: game.holidayTag ?: SportsConfig.formatBroadcastSlot(game.broadcastSlot),
                style = MaterialTheme.typography.labelMedium,
                color = if (game.isPlayoff || game.isLockedMatchup) BroadcastAmber else BroadcastSky
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (!game.seriesScoreLabel.isNullOrBlank()) BadgeTag(game.seriesScoreLabel, BroadcastEmerald)
                if (game.isLockedMatchup) BadgeTag("LOCKED", BroadcastAmber)
                if (game.isOverseasShowcase) BadgeTag("INTL", BroadcastSky)
                if (box?.isRecordBreaking == true) BadgeTag("RECORD", BroadcastEmerald)
                if (game.isFlaggedScandal) BadgeTag("SCANDAL", BroadcastRed)
                BadgeTag("HYPE ${game.hypeScore}", BroadcastSurfaceElevated, TextSecondary)
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                if (away != null) {
                    TeamLogo(team = away, size = 28.dp)
                    Spacer(Modifier.width(6.dp))
                }
                Text(
                    text = "${away?.city ?: ""} ${away?.abbreviation ?: "AWY"}",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    maxLines = 1
                )
            }
            Text(
                text = if (box != null) "${box.awayScore} - ${box.homeScore}" else "VS",
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFamily),
                color = if (box != null) BroadcastAmber else TextMuted,
                modifier = Modifier.padding(horizontal = 6.dp)
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End,
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = "${home?.abbreviation ?: "HOM"} ${home?.city ?: ""}",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    maxLines = 1,
                    textAlign = TextAlign.End
                )
                if (home != null) {
                    Spacer(Modifier.width(6.dp))
                    TeamLogo(team = home, size = 28.dp)
                }
            }
        }
        if (box != null) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = "MVP: ${box.mvpName} (${box.mvpSummary}) • ${box.tvViewersMillions}M Viewers • Tap for Box Score",
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary
            )
        }
    }
}

@Composable
fun BadgeTag(text: String, bg: Color, fg: Color = BroadcastBg) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(bg)
            .padding(horizontal = 5.dp, vertical = 2.dp)
    ) {
        Text(text = text, style = MaterialTheme.typography.labelSmall, color = fg)
    }
}
