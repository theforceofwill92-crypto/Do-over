package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingFlat
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.RuleImpactReport
import com.example.engine.SeasonAnalyticsEngine
import com.example.engine.TeamRatingRow
import com.example.model.LeagueState
import com.example.model.SeasonAnalyticsSnapshot
import com.example.model.Team
import com.example.ui.components.TeamLogo
import com.example.ui.theme.*
import java.util.Locale

@Composable
fun LeagueStatsTab(
    league: LeagueState,
    onOpenTeamDetail: (Team) -> Unit,
    onGoToOfficeRules: () -> Unit,
    modifier: Modifier = Modifier
) {
    val allRules = remember(league.alignment.leagueRules, league.alignment.conferenceRules, league.seasonAnalytics, league.pendingNewlyPassedRules) {
        SeasonAnalyticsEngine.allEverPassedRules(league)
    }
    var selectedRuleId by remember(allRules) { mutableStateOf(allRules.firstOrNull()) }
    var sortBy by remember { mutableStateOf("OFF") } // "OFF" | "DEF" | "FATIGUE"

    val liveSnap = remember(league.schedule, league.teams, league.players, league.alignment.leagueRules, league.alignment.conferenceRules, league.year) {
        SeasonAnalyticsEngine.computeSeasonSnapshot(league)
    }
    val chartSnaps = remember(league.seasonAnalytics, liveSnap) {
        (league.seasonAnalytics.filterNot { it.year == liveSnap.year } + liveSnap)
            .sortedBy { it.year }
            .takeLast(20)
    }
    val impactReport = remember(league, selectedRuleId) {
        selectedRuleId?.let { SeasonAnalyticsEngine.analyzeRuleImpact(league, it) }
    }
    val teamRatings = remember(league.teams, league.schedule, league.sport, sortBy) {
        val rows = SeasonAnalyticsEngine.computeCurrentTeamRatings(league)
        when (sortBy) {
            "DEF" -> rows.sortedBy { it.defRating }
            "FATIGUE" -> rows.sortedByDescending { it.avgFatigue }
            else -> rows.sortedByDescending { it.offRating }
        }
    }
    val unit = SeasonAnalyticsEngine.scoringUnit(league.sport)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(BroadcastBg)
            .testTag("league_stats_tab"),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header Snapshot Card
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(BroadcastSurface)
                    .border(1.dp, BroadcastBorder, RoundedCornerShape(12.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Assessment, contentDescription = null, tint = BroadcastAmber)
                        Text("STATS & RULE IMPACT LAB", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    }
                    Text("${league.seasonAnalytics.size} SZN LOGGED", style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily), color = BroadcastSky)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MiniStatTile("AVG SCORE", "${liveSnap.avgScore} $unit", BroadcastAmber, Modifier.weight(1f))
                    MiniStatTile(liveSnap.efficiencyLabel.uppercase(), "${liveSnap.efficiencyMetric}", BroadcastEmerald, Modifier.weight(1f))
                    MiniStatTile("INJURIES", "${liveSnap.injuryCount}", BroadcastRed, Modifier.weight(1f))
                }
                Text(
                    text = "Top Offense: ${liveSnap.topOffense} • Top Defense: ${liveSnap.topDefense} • Avg Fatigue: ${liveSnap.avgFatigue}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }
        }

        // Interactive Rule Impact Analyzer
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(BroadcastSurface)
                    .border(1.dp, BroadcastBorder, RoundedCornerShape(12.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("INTERACTIVE RULE IMPACT ANALYZER", style = MaterialTheme.typography.titleMedium, color = BroadcastSky)
                if (allRules.isEmpty()) {
                    Text(
                        text = "No competition or conference rules passed yet. Adopt a rule in Office to track before-and-after scoring, efficiency, and injury shifts.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    OutlinedButton(
                        onClick = onGoToOfficeRules,
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("Open Front Office Rules")
                    }
                } else {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        allRules.forEach { rid ->
                            FilterChip(
                                selected = selectedRuleId == rid,
                                onClick = { selectedRuleId = rid },
                                label = { Text(SeasonAnalyticsEngine.ruleDisplayName(rid)) },
                                modifier = Modifier.height(48.dp).testTag("rule_pill_$rid")
                            )
                        }
                    }

                    RuleImpactTrendChart(
                        snapshots = chartSnaps,
                        enactedYear = impactReport?.enactedYear,
                        unit = unit
                    )

                    if (impactReport != null) {
                        BeforeAfterImpactCard(report = impactReport, unit = unit)
                    }
                }
            }
        }

        // Current Season Team & Era Leaders Sortable Table
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("TEAM RATINGS & FATIGUE", style = MaterialTheme.typography.labelMedium, color = BroadcastAmber)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("OFF" to "Offense", "DEF" to "Defense", "FATIGUE" to "Fatigue").forEach { (id, label) ->
                        FilterChip(
                            selected = sortBy == id,
                            onClick = { sortBy = id },
                            label = { Text(label) },
                            modifier = Modifier.height(48.dp).testTag("sort_teams_${id.lowercase()}")
                        )
                    }
                }
            }
        }

        items(teamRatings, key = { it.team.id }) { row ->
            TeamRatingRowCard(row = row, unit = unit, onClick = { onOpenTeamDetail(row.team) })
        }
    }
}

@Composable
private fun RuleImpactTrendChart(
    snapshots: List<SeasonAnalyticsSnapshot>,
    enactedYear: Int?,
    unit: String
) {
    val scores = snapshots.map { it.avgScore.toFloat() }
    val minVal = ((scores.minOrNull() ?: 0f) - 4f).coerceAtLeast(0f)
    val maxVal = ((scores.maxOrNull() ?: 30f) + 4f).coerceAtLeast(minVal + 6f)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(150.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(BroadcastBg)
            .border(1.dp, BroadcastBorder, RoundedCornerShape(8.dp))
            .padding(10.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val span = (maxVal - minVal).coerceAtLeast(1f)

            for (i in 0..3) {
                val y = h * (i / 3f)
                drawLine(BroadcastBorder.copy(alpha = 0.5f), Offset(0f, y), Offset(w, y), strokeWidth = 1.2f)
            }

            if (enactedYear != null && snapshots.isNotEmpty()) {
                val idx = snapshots.indexOfFirst { it.year == enactedYear }
                if (idx >= 0) {
                    val x = if (snapshots.size == 1) w * 0.5f else w * (idx.toFloat() / (snapshots.size - 1))
                    drawLine(
                        color = BroadcastAmber,
                        start = Offset(x, 0f),
                        end = Offset(x, h),
                        strokeWidth = 3f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                    )
                }
            }

            if (scores.size == 1) {
                val y = h - ((scores.first() - minVal) / span) * h
                drawLine(BroadcastEmerald.copy(alpha = 0.65f), Offset(0f, y), Offset(w, y), strokeWidth = 3f)
                drawCircle(BroadcastEmerald, radius = 6f, center = Offset(w * 0.5f, y))
            } else if (scores.size > 1) {
                val path = Path()
                scores.forEachIndexed { idx, v ->
                    val x = w * (idx.toFloat() / (scores.size - 1))
                    val y = h - ((v - minVal) / span) * h
                    if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(
                    path = path,
                    color = BroadcastEmerald,
                    style = Stroke(width = 4f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                scores.forEachIndexed { idx, v ->
                    val x = w * (idx.toFloat() / (scores.size - 1))
                    val y = h - ((v - minVal) / span) * h
                    val dotColor = if (snapshots[idx].year == enactedYear) BroadcastAmber else BroadcastEmerald
                    drawCircle(dotColor, radius = if (snapshots[idx].year == enactedYear) 7f else 4.5f, center = Offset(x, y))
                }
            }
        }
        Text(
            text = String.format(Locale.US, "%.1f %s", maxVal, unit),
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted,
            modifier = Modifier.align(Alignment.TopStart)
        )
        Text(
            text = if (enactedYear != null) "Enacted S$enactedYear" else "Baseline",
            style = MaterialTheme.typography.labelSmall,
            color = BroadcastAmber,
            modifier = Modifier.align(Alignment.TopEnd)
        )
        Text(
            text = String.format(Locale.US, "%.1f %s", minVal, unit),
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted,
            modifier = Modifier.align(Alignment.BottomStart)
        )
    }
}

@Composable
private fun BeforeAfterImpactCard(report: RuleImpactReport, unit: String) {
    val deltaColor = when {
        report.scoringDelta > 0.1 -> BroadcastEmerald
        report.scoringDelta < -0.1 -> BroadcastRed
        else -> BroadcastSky
    }
    val deltaIcon = when {
        report.scoringDelta > 0.1 -> Icons.Filled.TrendingUp
        report.scoringDelta < -0.1 -> Icons.Filled.TrendingDown
        else -> Icons.Filled.TrendingFlat
    }
    val sign = if (report.scoringDelta > 0) "+" else ""
    val injSign = if (report.injuryDelta > 0) "+" else ""

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(BroadcastBg)
            .border(1.dp, deltaColor.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("BEFORE VS. AFTER IMPACT", style = MaterialTheme.typography.labelSmall, color = BroadcastAmber)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(deltaIcon, contentDescription = null, tint = deltaColor, modifier = Modifier.size(16.dp))
                Text(
                    text = String.format(Locale.US, "%s%.1f %s", sign, report.scoringDelta, unit),
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                    color = deltaColor
                )
            }
        }
        Text(
            text = if (report.hasBeforeAndAfter) {
                String.format(Locale.US, "Scoring: %.1f -> %.1f %s • %s: %.1f -> %.1f", report.beforeAvgScore, report.afterAvgScore, unit, report.efficiencyLabel, report.beforeEfficiency, report.afterEfficiency)
            } else {
                "Enacted in ${report.enactedYear ?: "current era"} — complete more regular seasons to compute full Before vs. After delta."
            },
            style = MaterialTheme.typography.bodySmall,
            color = TextPrimary
        )
        Text(
            text = String.format(Locale.US, "Injury Shift: %s%.1f/szn • Avg Fatigue: %.1f -> %.1f", injSign, report.injuryDelta, report.beforeFatigue, report.afterFatigue),
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary
        )
    }
}

@Composable
private fun MiniStatTile(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(BroadcastBg)
            .border(1.dp, BroadcastBorder, RoundedCornerShape(8.dp))
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary, maxLines = 1)
        Text(value, style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily), color = color, maxLines = 1)
    }
}

@Composable
private fun TeamRatingRowCard(row: TeamRatingRow, unit: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 52.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(BroadcastSurface)
            .border(1.dp, BroadcastBorder, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1.3f)) {
            TeamLogo(team = row.team, size = 30.dp)
            Spacer(Modifier.width(8.dp))
            Column {
                Text("${row.team.abbreviation} • ${row.record}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = TextPrimary)
                Text(row.team.city, style = MaterialTheme.typography.labelSmall, color = TextSecondary, maxLines = 1)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(horizontalAlignment = Alignment.End) {
                Text("OFF", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                Text(String.format(Locale.US, "%.1f", row.offRating), style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily), color = BroadcastEmerald)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("DEF", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                Text(String.format(Locale.US, "%.1f", row.defRating), style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily), color = BroadcastSky)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("FAT", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                Text(String.format(Locale.US, "%.0f", row.avgFatigue), style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily), color = if (row.avgFatigue >= 40) BroadcastRed else BroadcastAmber)
            }
        }
    }
}
