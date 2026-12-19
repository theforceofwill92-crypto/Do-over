package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.theme.*
import kotlin.math.roundToInt

@Composable
fun SetupFinancialsPanel(
    startCash: Double,
    onStartCashChange: (Double) -> Unit,
    salaryCap: Double,
    onSalaryCapChange: (Double) -> Unit,
    revenueSharingRate: Int,
    onRevenueSharingChange: (Int) -> Unit,
    teamCount: Int,
    onTeamCountChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(BroadcastSurface)
            .border(1.dp, BroadcastBorder, RoundedCornerShape(12.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "INITIAL FINANCIAL PARAMETERS",
            style = MaterialTheme.typography.labelMedium,
            color = BroadcastAmber
        )

        // Starting League Cash
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Starting Treasury", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
            Text(
                "$${startCash.toInt()}M",
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                color = BroadcastEmerald
            )
        }
        Slider(
            value = startCash.toFloat(),
            onValueChange = { onStartCashChange(((it / 5f).roundToInt() * 5).toDouble()) },
            valueRange = 10f..200f,
            modifier = Modifier.testTag("setup_cash_slider"),
            colors = SliderDefaults.colors(thumbColor = BroadcastAmber, activeTrackColor = BroadcastAmber)
        )

        // Salary Cap
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Initial Salary Cap", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
            Text(
                "$${salaryCap.toInt()}M",
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                color = BroadcastSky
            )
        }
        Slider(
            value = salaryCap.toFloat(),
            onValueChange = { onSalaryCapChange(((it / 5f).roundToInt() * 5).toDouble()) },
            valueRange = 10f..500f,
            modifier = Modifier.testTag("setup_cap_slider"),
            colors = SliderDefaults.colors(thumbColor = BroadcastSky, activeTrackColor = BroadcastSky)
        )

        // Team Count (Compact 6 / 8 / 10 + Standard 12 / 16 / 20 / 24)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Starting League Size", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
            Text(
                "$teamCount Teams",
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                color = BroadcastAmber
            )
        }
        Text(
            text = if (teamCount <= 10) "Compact start: 2 conferences, 1 division each — built to expand!" else "Full start: 2 conferences, 2 divisions each.",
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(6, 8, 10).forEach { count ->
                FilterChip(
                    selected = teamCount == count,
                    onClick = { onTeamCountChange(count) },
                    label = { Text("$count Teams") },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("setup_teams_$count")
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(12, 16, 20, 24).forEach { count ->
                FilterChip(
                    selected = teamCount == count,
                    onClick = { onTeamCountChange(count) },
                    label = { Text("$count") },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("setup_teams_$count")
                )
            }
        }

        // Revenue Sharing Rate
        Text("Revenue Sharing Pool ($revenueSharingRate%)", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(10, 20, 35, 50).forEach { pct ->
                FilterChip(
                    selected = revenueSharingRate == pct,
                    onClick = { onRevenueSharingChange(pct) },
                    label = { Text("$pct%") },
                    modifier = Modifier.weight(1f).height(48.dp)
                )
            }
        }
    }
}
