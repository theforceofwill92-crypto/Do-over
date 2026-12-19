package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.example.model.WeeklyAwardEntry
import com.example.ui.theme.*

@Composable
fun PlayersOfWeekBanner(
    awards: List<WeeklyAwardEntry>,
    onClickPlayerId: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (awards.isEmpty()) return
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(BroadcastSurfaceElevated)
            .border(1.dp, BroadcastAmber.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Filled.EmojiEvents, contentDescription = "Players of the Week", tint = BroadcastAmber, modifier = Modifier.size(16.dp))
            Text(
                text = "WEEK ${awards.first().week} PLAYERS OF THE WEEK (+5 MORALE)",
                style = MaterialTheme.typography.labelSmall,
                color = BroadcastAmber
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            awards.take(2).forEach { entry ->
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(BroadcastBg)
                        .clickable { onClickPlayerId(entry.playerId) }
                        .padding(8.dp)
                ) {
                    Text(
                        text = entry.conferenceId.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = BroadcastSky,
                        maxLines = 1
                    )
                    Text(
                        text = "${entry.playerName} (${entry.teamAbbr})",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        maxLines = 1
                    )
                    Text(
                        text = entry.statSummary,
                        style = MaterialTheme.typography.labelSmall,
                        color = BroadcastEmerald,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
