package com.example.ui.modals

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.engine.EndgameEngine
import com.example.model.LeagueState
import com.example.model.LegacyArchiveEntry
import com.example.ui.components.TeamLogo
import com.example.ui.theme.*
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LegacyArchiveModal(
    entries: List<LegacyArchiveEntry>,
    league: LeagueState? = null,
    onStartNewDynasty: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedTab by remember { mutableStateOf("HALL") } // "HALL" | "RINGS" | "RECORDS"

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = BroadcastSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.92f)
                .navigationBarsPadding()
        ) {
            // Header + Tab Bar (fixed)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = BroadcastAmber)
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text("LEGACY ARCHIVE & HALL", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                            Text("${entries.size} Plaques • Vault of Commissioners", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close Legacy Archive", tint = TextSecondary)
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        "HALL" to "Hall of Commish",
                        "RINGS" to "Rings & Timeline",
                        "RECORDS" to "Record Book"
                    ).forEach { (id, label) ->
                        FilterChip(
                            selected = selectedTab == id,
                            onClick = { selectedTab = id },
                            label = { Text(label) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("legacy_tab_${id.lowercase()}")
                        )
                    }
                }
            }

            // Scrollable tab content
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (selectedTab) {
                    "HALL" -> HallOfCommissionersTab(entries = entries)
                    "RINGS" -> RingsAndTimelineTab(league = league)
                    "RECORDS" -> RecordBookVaultTab(league = league)
                }
                Spacer(Modifier.height(12.dp))
            }

            // Sticky bottom action
            if (onStartNewDynasty != null) {
                Surface(
                    color = BroadcastSurfaceElevated,
                    tonalElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Button(
                        onClick = onStartNewDynasty,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .height(50.dp)
                            .testTag("start_new_dynasty_reset_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = BroadcastAmber, contentColor = BroadcastBg)
                    ) {
                        Icon(Icons.Filled.RestartAlt, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("START NEW DYNASTY (RESET TO SEASON 1)", style = MaterialTheme.typography.titleSmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun HallOfCommissionersTab(entries: List<LegacyArchiveEntry>) {
    if (entries.isEmpty()) {
        Text(
            text = "No Legacy Plaques engraved yet. Retire or finish a dynasty to immortalize your tenure in the Hall of Commissioners.",
            style = MaterialTheme.typography.bodyLarge,
            color = TextSecondary
        )
        return
    }
    entries.forEach { e ->
        val statusColor = if (e.endStatus == "RETIRED") BroadcastEmerald else BroadcastRed
        val rank = e.rankTitle.ifBlank { EndgameEngine.rankTitleFor(e.legacyScore) }
        val startYr = if (e.startYear > 0) e.startYear else (e.finalYear - e.yearsServed).coerceAtLeast(1950)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(BroadcastSurfaceElevated)
                .border(1.dp, BroadcastBorder, RoundedCornerShape(10.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("${e.commissionerName} — ${e.leagueName}", style = MaterialTheme.typography.titleMedium, color = TextPrimary, modifier = Modifier.weight(1f))
                Text("${e.endStatus} • ${e.legacyScore}/1000", style = MaterialTheme.typography.labelSmall, color = statusColor)
            }
            Text(
                text = "RANK: $rank",
                style = MaterialTheme.typography.labelMedium,
                color = BroadcastAmber
            )
            Text(
                text = "${e.sport.uppercase()} • $startYr–${e.finalYear} (${e.yearsServed} yrs) • ${e.championshipsAwarded} Titles • ${e.franchiseCount} Clubs",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
            Text(
                text = String.format(Locale.US, "Peak Cap: $%.0fM • Final Cash: $%.1fM • Peak Cash: $%.1fM", e.peakSalaryCap, e.finalCash, e.peakCash),
                style = MaterialTheme.typography.labelSmall,
                color = BroadcastSky
            )
            if (!e.successorArchetype.isNullOrBlank()) {
                Text(
                    text = "Successor Chosen: ${EndgameEngine.successorLabel(e.successorArchetype)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = BroadcastEmerald
                )
            }
            Text(e.reason, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        }
    }
}

@Composable
private fun RingsAndTimelineTab(league: LeagueState?) {
    if (league == null) {
        Text(
            text = "Start or resume an active league to browse Championship Rings and your chronological Dynasty Timeline.",
            style = MaterialTheme.typography.bodyLarge,
            color = TextSecondary
        )
        return
    }
    com.example.ui.components.SeasonTrendChartsCard(league = league)
    HorizontalDivider(color = BroadcastBorder)
    Text("PAST CHAMPIONS & CUSTOM RINGS (${league.championsHistory.size})", style = MaterialTheme.typography.labelMedium, color = BroadcastAmber)
    if (league.championsHistory.isEmpty()) {
        Text("No champions crowned yet in ${league.leagueName}.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
    } else {
        league.championsHistory.reversed().forEach { champ ->
            val team = league.teams.find { it.id == champ.teamId || it.abbreviation == champ.teamAbbr }
            val ring = league.championshipRings.find { it.year == champ.year && it.teamAbbr == champ.teamAbbr }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(BroadcastSurfaceElevated)
                    .border(1.dp, BroadcastAmber.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (ring != null) {
                    ChampionshipRingBadge(ring = ring, size = 54.dp)
                } else if (team != null) {
                    TeamLogo(team = team, size = 46.dp)
                } else {
                    Icon(Icons.Filled.MilitaryTech, contentDescription = null, tint = BroadcastAmber, modifier = Modifier.size(36.dp))
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("${champ.year} ${champ.teamName} (${champ.teamAbbr})", style = MaterialTheme.typography.titleMedium, color = BroadcastAmber)
                    Text("Def. ${champ.runnerUpAbbr} • Series: ${champ.finalsScore}", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                    Text("Finals MVP: ${champ.mvpName}", style = MaterialTheme.typography.labelSmall, color = BroadcastEmerald)
                }
            }
        }
    }

    HorizontalDivider(color = BroadcastBorder)
    Text("DYNASTY MILESTONE TIMELINE (${league.dynastyMilestones.size})", style = MaterialTheme.typography.labelMedium, color = BroadcastSky)
    if (league.dynastyMilestones.isEmpty()) {
        Text("Major league expansions, mergers, titles, and historic milestones will appear here chronologically.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
    } else {
        league.dynastyMilestones.forEach { ms ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(BroadcastBg)
                    .border(1.dp, BroadcastBorder, RoundedCornerShape(8.dp))
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(ms, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
            }
        }
    }
}

@Composable
private fun RecordBookVaultTab(league: LeagueState?) {
    if (league == null) {
        Text(
            text = "Start or resume an active league to inspect Single-Game, Single-Season, Career records, and the Hall of Fame wing.",
            style = MaterialTheme.typography.bodyLarge,
            color = TextSecondary
        )
        return
    }
    Text("SINGLE-GAME, SEASON & CAREER LEADERS", style = MaterialTheme.typography.labelMedium, color = BroadcastAmber)
    if (league.recordBook.isEmpty()) {
        Text("No league records logged yet. Play games to establish benchmark records.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
    } else {
        league.recordBook.values.forEach { rec ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(BroadcastSurfaceElevated)
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(rec.label, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Text("${rec.holderName} (${rec.teamAbbr}) • ${rec.yearSet}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
                Text(rec.value.toString(), style = MaterialTheme.typography.headlineMedium, color = BroadcastEmerald)
            }
        }
    }

    HorizontalDivider(color = BroadcastBorder)
    Text("HALL OF FAME WING (${league.hallOfFame.size})", style = MaterialTheme.typography.labelMedium, color = BroadcastSky)
    if (league.hallOfFame.isEmpty()) {
        Text("No legends inducted yet. Complete Offseason Step 2 ballots to enshrine retired greats.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
    } else {
        league.hallOfFame.forEach { h ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(BroadcastSurfaceElevated)
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("${h.name} (${h.position} • ${h.primaryTeamAbbr})", style = MaterialTheme.typography.titleMedium, color = BroadcastAmber)
                    Text("Class of ${h.inductedYear} • ${h.careerHighlight}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
                Text("${h.careerPeakRating} OVR", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
            }
        }
    }
}
