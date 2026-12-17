package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.LeagueState
import com.example.ui.theme.*

@Composable
fun ApprovalMetersGrid(
    league: LeagueState,
    modifier: Modifier = Modifier
) {
    val meters = listOf(
        Triple("Small Mkt", league.smallMarketApproval, "Owners"),
        Triple("Big Mkt", league.bigMarketApproval, "Owners"),
        Triple("Union", league.unionHappiness, "CBA ${league.cbaYearsLeft}y"),
        Triple("Fans", league.fanSentiment, if (league.fanSentiment < 25) "BOYCOTT!" else "Crowd"),
        Triple("Sponsors", league.sponsorTrust, if (league.leagueSponsors.betting != null) "3x Risk" else "Trust"),
        Triple("TV Hype", league.tvHype, "Ratings")
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(BroadcastSurface)
            .border(1.dp, BroadcastBorder, RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "STAKEHOLDER PULSE",
            style = MaterialTheme.typography.labelMedium,
            color = TextSecondary
        )

        for (rowIdx in 0 until 2) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                for (colIdx in 0 until 3) {
                    val item = meters[rowIdx * 3 + colIdx]
                    MeterTile(
                        title = item.first,
                        value = item.second,
                        tag = item.third,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun MeterTile(
    title: String,
    value: Int,
    tag: String,
    modifier: Modifier = Modifier
) {
    val accent = when {
        value < 25 -> BroadcastRed
        value < 45 -> BroadcastAmber
        else -> BroadcastEmerald
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(BroadcastSurfaceElevated)
            .padding(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary,
                fontSize = 10.sp
            )
            Text(
                text = "$value%",
                style = MaterialTheme.typography.labelSmall,
                color = accent
            )
        }
        Spacer(Modifier.height(5.dp))
        LinearProgressIndicator(
            progress = { (value / 100f).coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = accent,
            trackColor = Color(0xFF0F172A)
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = tag,
            style = MaterialTheme.typography.labelMedium,
            color = if (tag == "BOYCOTT!" || tag == "3x Risk") BroadcastAmber else TextMuted,
            fontSize = 9.sp
        )
    }
}
