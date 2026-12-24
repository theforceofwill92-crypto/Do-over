package com.example.ui.modals

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.HistoryEdu
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.FranchiseHistoryEngine
import com.example.model.LeagueState
import com.example.model.TeamBranding
import com.example.ui.components.TeamLogo
import com.example.ui.theme.*

/**
 * Franchise All-Time Leaders & Dynasty Timeline browser modal with 3 tabs:
 * Franchises, All-Time Leaders, and Dynasty Timeline.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FranchiseHistoryModal(
    league: LeagueState,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var tab by remember { mutableStateOf("FRANCHISES") }

    val franchiseRows = remember(league.teams, league.players, league.hallOfFame, league.championsHistory) {
        FranchiseHistoryEngine.buildFranchiseRows(league)
    }
    val leaderRows = remember(league.players, league.retiredPlayers, league.hallOfFame) {
        FranchiseHistoryEngine.buildAllTimeLeaders(league)
    }
    val timelineRows = remember(league.championsHistory, league.hallOfFame, league.dynastyMilestones, league.year) {
        FranchiseHistoryEngine.buildDynastyTimeline(league)
    }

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
                .testTag("franchise_history_modal"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.HistoryEdu, contentDescription = "Franchise History", tint = BroadcastAmber)
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text("DYNASTY ARCHIVES", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        Text(
                            text = "${franchiseRows.size} Clubs • ${league.hallOfFame.size} HOF • ${timelineRows.size} Moments",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close Dynasty Archives", tint = TextSecondary)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    "FRANCHISES" to "Franchises",
                    "LEADERS" to "Leaders",
                    "TIMELINE" to "Timeline"
                ).forEach { (id, label) ->
                    FilterChip(
                        selected = tab == id,
                        onClick = { tab = id },
                        label = { Text(label) },
                        modifier = Modifier.weight(1f).height(48.dp).testTag("history_tab_${id.lowercase()}")
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 260.dp, max = 460.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                when (tab) {
                    "FRANCHISES" -> {
                        items(franchiseRows, key = { it.teamId }) { row ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(BroadcastBg)
                                    .border(1.dp, BroadcastBorder, RoundedCornerShape(10.dp))
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                TeamLogo(
                                    teamName = "${row.city} ${row.name}",
                                    branding = TeamBranding(row.primaryColor, row.secondaryColor, row.badgeStyle),
                                    size = 34.dp
                                )
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("${row.city} ${row.name}", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                    Text(
                                        "Legend: ${row.legendName} (${row.legendSummary})",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = BroadcastSky
                                    )
                                    Text(
                                        "Record ${row.currentRecord} • ${row.retiredJerseyCount} Retired #s",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "${row.titles}",
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontFamily = JetBrainsMonoFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = if (row.titles > 0) BroadcastAmber else TextMuted
                                    )
                                    Text("TITLES", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                }
                            }
                        }
                    }
                    "LEADERS" -> {
                        itemsIndexed(leaderRows, key = { _, it -> "${it.playerId}_${it.isRetired}" }) { idx, row ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(BroadcastBg)
                                    .border(
                                        1.dp,
                                        if (row.isHallOfFame) BroadcastAmber.copy(alpha = 0.6f) else BroadcastBorder,
                                        RoundedCornerShape(10.dp)
                                    )
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "#${idx + 1}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily),
                                    color = if (idx < 3) BroadcastAmber else TextSecondary,
                                    modifier = Modifier.width(30.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${row.playerName}${if (row.isHallOfFame) " ★" else ""}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = "${row.teamAbbr} • ${row.position} • ${if (row.isRetired) "Retired" else "Active"} • Peak ${row.peakRating}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "${row.primaryStatTotal}",
                                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                                        color = BroadcastEmerald
                                    )
                                    if (row.championships > 0 || row.mvps > 0) {
                                        Text(
                                            text = "${row.championships}R • ${row.mvps}MVP",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = BroadcastAmber
                                        )
                                    }
                                }
                            }
                        }
                    }
                    "TIMELINE" -> {
                        if (timelineRows.isEmpty()) {
                            item {
                                Text(
                                    text = "Complete seasons, crown champions, and induct legends to build your dynasty timeline.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        } else {
                            items(timelineRows, key = { it.id }) { entry ->
                                val tagColor = when (entry.tag) {
                                    "TITLE" -> BroadcastAmber
                                    "HOF" -> BroadcastSky
                                    else -> BroadcastEmerald
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(BroadcastBg)
                                        .border(1.dp, BroadcastBorder, RoundedCornerShape(10.dp))
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(52.dp)) {
                                        Text(
                                            text = "${entry.year}",
                                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily),
                                            color = tagColor
                                        )
                                        Text(entry.tag, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(entry.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                        Text(entry.subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}
