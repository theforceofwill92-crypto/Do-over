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
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.DynastyRecords
import com.example.model.LeagueState
import com.example.model.LegacyArchiveEntry
import com.example.ui.theme.*
import java.util.Locale

/**
 * Clean, screenshot-ready gold-bordered Almanac summary card showing the
 * commissioner's plaque, top 3 Hall of Famers, and minted dynasty rings.
 */
@Composable
fun PrintableAlmanacModal(
    league: LeagueState?,
    entries: List<LegacyArchiveEntry>,
    onDismiss: () -> Unit
) {
    val topEntry = remember(entries) { entries.maxByOrNull { it.legacyScore } }
    val liveScore = remember(league) { league?.let { DynastyRecords.calculateLegacyScore(it, "Retired") } }

    val leagueTitle = league?.leagueName ?: topEntry?.leagueName ?: "Commissioner Dynasty"
    val commishName = league?.commissionerName ?: topEntry?.commissionerName ?: "Commissioner"
    val legacyScore = liveScore?.finalScore ?: topEntry?.legacyScore ?: 0
    val rankTitle = liveScore?.rankTitle
        ?: topEntry?.rankTitle?.ifBlank { DynastyRecords.rankTitleFor(legacyScore) }
        ?: DynastyRecords.rankTitleFor(legacyScore)
    val peakCap = league?.let { maxOf(it.peakSalaryCap, it.salaryCap) } ?: topEntry?.peakSalaryCap ?: 0.0
    val yearsServed = league?.seasonsCompleted?.coerceAtLeast(1) ?: topEntry?.yearsServed ?: 0
    val sportLabel = (league?.sport ?: topEntry?.sport ?: "League").uppercase(Locale.US)
    val clubCount = league?.teams?.size ?: topEntry?.franchiseCount ?: 0
    val titlesCount = league?.championshipRings?.size ?: topEntry?.championshipsAwarded ?: 0
    val topHof = remember(league?.hallOfFame) {
        league?.hallOfFame.orEmpty()
            .sortedByDescending { it.careerPeakRating }
            .take(3)
    }
    val featuredRings = remember(league?.championshipRings) {
        league?.championshipRings.orEmpty().takeLast(4).reversed()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0xFF171412),
                                Color(0xFF0E131D),
                                Color(0xFF0A0F17)
                            )
                        )
                    )
                    .border(
                        width = 2.dp,
                        brush = Brush.linearGradient(
                            listOf(
                                Color(0xFFFDE68A),
                                BroadcastAmber,
                                Color(0xFFB45309),
                                BroadcastAmber
                            )
                        ),
                        shape = RoundedCornerShape(18.dp)
                    )
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp)
                    .testTag("printable_almanac_card"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Filled.Verified,
                            contentDescription = "Official Almanac",
                            tint = BroadcastAmber,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "OFFICIAL DYNASTY ALMANAC",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = BroadcastAmber
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_almanac_button")
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Close Almanac Card", tint = TextSecondary)
                    }
                }

                // Commissioner Plaque Header
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(BroadcastSurface.copy(alpha = 0.85f))
                        .border(1.dp, BroadcastAmber.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                        .padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        Icons.Filled.EmojiEvents,
                        contentDescription = "Commissioner Trophy",
                        tint = BroadcastAmber,
                        modifier = Modifier.size(34.dp)
                    )
                    Text(
                        text = leagueTitle.uppercase(Locale.US),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "COMMISSIONER $commishName",
                        style = MaterialTheme.typography.labelMedium,
                        color = BroadcastSky,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "$legacyScore / 1000",
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = BroadcastAmber
                    )
                    Text(
                        text = rankTitle,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = BroadcastEmerald,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "$sportLabel • $yearsServed SEASONS • $clubCount CLUBS",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                        color = TextSecondary
                    )
                }

                // Compact Stats Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AlmanacStatPill(
                        label = "PEAK CAP",
                        value = "$${peakCap.toInt()}M",
                        tint = BroadcastSky,
                        modifier = Modifier.weight(1f)
                    )
                    AlmanacStatPill(
                        label = "RINGS",
                        value = titlesCount.toString(),
                        tint = BroadcastAmber,
                        modifier = Modifier.weight(1f)
                    )
                    AlmanacStatPill(
                        label = "PLAQUES",
                        value = entries.size.toString(),
                        tint = BroadcastEmerald,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Top 3 Hall of Famers
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "TOP HALL OF FAME IMMORTALS",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = BroadcastSky
                    )
                    if (topHof.isEmpty()) {
                        Text(
                            text = "No legends enshrined yet — finish Offseason ballots to fill this plaque.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    } else {
                        topHof.forEachIndexed { idx, h ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(BroadcastSurfaceElevated)
                                    .border(1.dp, BroadcastBorder, RoundedCornerShape(8.dp))
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = "#${idx + 1}",
                                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                                        color = BroadcastAmber
                                    )
                                    Column {
                                        Text(
                                            text = "${h.name} (${h.position})",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = TextPrimary
                                        )
                                        Text(
                                            text = "${h.primaryTeamAbbr} • Class of ${h.inductedYear}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary
                                        )
                                    }
                                }
                                Text(
                                    text = "${h.careerPeakRating} OVR",
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                                    color = BroadcastEmerald
                                )
                            }
                        }
                    }
                }

                // Minted Dynasty Rings Strip
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "DYNASTY CHAMPIONSHIP RINGS",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = BroadcastAmber
                    )
                    if (featuredRings.isEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(BroadcastSurfaceElevated)
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.MilitaryTech, contentDescription = null, tint = BroadcastAmber)
                            Text(
                                text = "Crown your first champion to display custom rings here.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            featuredRings.forEach { ring ->
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    ChampionshipRingBadge(ring = ring, size = 50.dp)
                                    Text(
                                        text = "${ring.year} ${ring.teamAbbr}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                        color = TextPrimary
                                    )
                                }
                            }
                        }
                    }
                }

                Text(
                    text = "Screenshot this card to share your dynasty legacy.",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun AlmanacStatPill(
    label: String,
    value: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(BroadcastSurfaceElevated)
            .border(1.dp, tint.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
            .padding(vertical = 8.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold
            ),
            color = tint
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary
        )
    }
}
