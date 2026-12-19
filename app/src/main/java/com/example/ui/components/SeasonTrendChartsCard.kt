package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.LeagueState
import com.example.model.SeasonTrendSnapshot
import com.example.ui.theme.*
import java.util.Locale

private data class TrendSeries(
    val label: String,
    val color: Color,
    val values: List<Float>
)

@Composable
fun SeasonTrendChartsCard(
    league: LeagueState,
    modifier: Modifier = Modifier
) {
    var mode by remember { mutableStateOf("FINANCE") } // "FINANCE" | "APPROVAL"

    val liveSnapshot = remember(
        league.year,
        league.leagueCash,
        league.salaryCap,
        league.smallMarketApproval,
        league.bigMarketApproval,
        league.unionHappiness,
        league.fanSentiment,
        league.sponsorTrust,
        league.tvHype,
        league.teams.size
    ) {
        SeasonTrendSnapshot(
            year = league.year,
            leagueCash = league.leagueCash,
            salaryCap = league.salaryCap,
            avgOwnerApproval = ((league.smallMarketApproval + league.bigMarketApproval) / 2.0).toInt().coerceIn(0, 100),
            unionHappiness = league.unionHappiness,
            fanSentiment = league.fanSentiment,
            sponsorTrust = league.sponsorTrust,
            tvHype = league.tvHype,
            franchiseCount = league.teams.size
        )
    }

    val points = remember(league.trendHistory, liveSnapshot) {
        (league.trendHistory.filterNot { it.year == liveSnapshot.year } + liveSnapshot)
            .sortedBy { it.year }
            .takeLast(20)
    }

    val isFinance = mode == "FINANCE"
    val series = remember(points, isFinance) {
        if (isFinance) {
            listOf(
                TrendSeries("Cash", BroadcastEmerald, points.map { it.leagueCash.toFloat() }),
                TrendSeries("Cap", BroadcastAmber, points.map { it.salaryCap.toFloat() })
            )
        } else {
            listOf(
                TrendSeries("Owners", BroadcastAmber, points.map { it.avgOwnerApproval.toFloat() }),
                TrendSeries("Union", BroadcastSky, points.map { it.unionHappiness.toFloat() }),
                TrendSeries("Fans", BroadcastEmerald, points.map { it.fanSentiment.toFloat() }),
                TrendSeries("Sponsors", BroadcastRed, points.map { it.sponsorTrust.toFloat() })
            )
        }
    }

    val (minVal, maxVal) = remember(series, isFinance) {
        if (!isFinance) {
            0f to 100f
        } else {
            val all = series.flatMap { it.values }
            val lo = ((all.minOrNull() ?: 0f) - 15f).coerceAtMost(0f)
            val hi = ((all.maxOrNull() ?: 150f) + 20f).coerceAtLeast(lo + 40f)
            lo to hi
        }
    }

    val firstYear = points.firstOrNull()?.year ?: league.year
    val lastYear = points.lastOrNull()?.year ?: league.year

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(BroadcastSurface)
            .border(1.dp, BroadcastBorder, RoundedCornerShape(12.dp))
            .padding(14.dp)
            .testTag("season_trend_charts_card"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("MULTI-SEASON TRENDS", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Text(
                    text = if (points.size <= 1) "Baseline S$lastYear • Complete seasons to extend curve" else "S$firstYear – S$lastYear (${points.size} seasons logged)",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }
            Text(
                text = if (isFinance) "$${league.salaryCap.toInt()}M Cap" else "${liveSnapshot.fanSentiment}% Fans",
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                color = if (isFinance) BroadcastAmber else BroadcastEmerald
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = isFinance,
                onClick = { mode = "FINANCE" },
                label = { Text("Financials (\u0024M)") },
                modifier = Modifier.weight(1f).height(48.dp).testTag("trend_tab_finance")
            )
            FilterChip(
                selected = !isFinance,
                onClick = { mode = "APPROVAL" },
                label = { Text("Approvals (%)") },
                modifier = Modifier.weight(1f).height(48.dp).testTag("trend_tab_approval")
            )
        }

        // Line chart canvas
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(156.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(BroadcastBg)
                .border(1.dp, BroadcastBorder, RoundedCornerShape(8.dp))
                .padding(10.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val span = (maxVal - minVal).coerceAtLeast(1f)

                // Horizontal reference gridlines
                for (i in 0..4) {
                    val y = h * (i / 4f)
                    drawLine(
                        color = BroadcastBorder.copy(alpha = 0.55f),
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1.2f
                    )
                }

                series.forEach { line ->
                    val vals = line.values
                    if (vals.isEmpty()) return@forEach
                    if (vals.size == 1) {
                        val y = h - ((vals.first() - minVal) / span) * h
                        drawLine(
                            color = line.color.copy(alpha = 0.65f),
                            start = Offset(0f, y),
                            end = Offset(w, y),
                            strokeWidth = 3f
                        )
                        drawCircle(color = line.color, radius = 6f, center = Offset(w * 0.5f, y))
                    } else {
                        val path = Path()
                        vals.forEachIndexed { idx, v ->
                            val x = w * (idx.toFloat() / (vals.size - 1).coerceAtLeast(1))
                            val y = h - ((v - minVal) / span) * h
                            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                        }
                        drawPath(
                            path = path,
                            color = line.color,
                            style = Stroke(width = 4f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                        val lastX = w
                        val lastY = h - ((vals.last() - minVal) / span) * h
                        drawCircle(color = line.color, radius = 5.5f, center = Offset(lastX, lastY))
                    }
                }
            }

            // Min / Max axis labels
            Text(
                text = if (isFinance) String.format(Locale.US, "$%.0fM", maxVal) else "100%",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
                modifier = Modifier.align(Alignment.TopStart)
            )
            Text(
                text = if (isFinance) String.format(Locale.US, "$%.0fM", minVal) else "0%",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
                modifier = Modifier.align(Alignment.BottomStart)
            )
        }

        // Legend with current values and delta
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            series.forEach { s ->
                val cur = s.values.lastOrNull() ?: 0f
                val prev = s.values.firstOrNull() ?: cur
                val delta = cur - prev
                val valueStr = if (isFinance) String.format(Locale.US, "$%.0fM", cur) else "${cur.toInt()}%"
                val deltaStr = if (points.size > 1 && delta != 0f) {
                    val sign = if (delta > 0) "+" else ""
                    if (isFinance) " ($sign${delta.toInt()}M)" else " ($sign${delta.toInt()})"
                } else ""
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(s.color))
                    Column {
                        Text(s.label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        Text(
                            text = "$valueStr$deltaStr",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                            color = s.color
                        )
                    }
                }
            }
        }
    }
}
