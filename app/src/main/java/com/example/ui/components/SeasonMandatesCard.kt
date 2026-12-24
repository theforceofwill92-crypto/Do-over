package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.engine.CommissionerMandatesEngine
import com.example.model.LeagueState
import com.example.ui.theme.*

@Composable
fun SeasonMandatesCard(
    league: LeagueState,
    modifier: Modifier = Modifier
) {
    val mandates = remember(league.seasonMandates, league.year, league.leagueCash, league.tvHype, league.fanSentiment, league.smallMarketApproval, league.bigMarketApproval, league.teams) {
        CommissionerMandatesEngine.ensureMandates(league)
    }
    val metCount = mandates.count { it.met }
    val security = league.jobSecurity.coerceIn(0, 100)
    val secColor = when {
        security >= 70 -> BroadcastEmerald
        security >= 45 -> BroadcastAmber
        else -> BroadcastRed
    }
    val secLabel = when {
        security >= 70 -> "SECURE"
        security >= 45 -> "WATCH"
        else -> "HOT SEAT"
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(BroadcastSurface)
            .border(1.dp, if (security < 45) BroadcastRed.copy(alpha = 0.6f) else BroadcastBorder, RoundedCornerShape(12.dp))
            .padding(10.dp)
            .testTag("season_mandates_card"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Filled.Shield, contentDescription = "Job Security", tint = secColor, modifier = Modifier.size(16.dp))
                Text("OWNER MANDATES ($metCount/3)", style = MaterialTheme.typography.labelMedium, color = BroadcastAmber)
            }
            Text(
                text = "JOB $security% • $secLabel",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                color = secColor
            )
        }
        LinearProgressIndicator(
            progress = { security / 100f },
            modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)),
            color = secColor,
            trackColor = BroadcastSurfaceElevated
        )
        mandates.forEach { m ->
            val progressText = when (m.metricKey) {
                "CASH" -> "\$${m.currentValue}M / \$${m.targetValue}M"
                "VENUES" -> "${m.currentValue} risk / ${m.targetValue}"
                else -> "${m.currentValue}% / ${m.targetValue}%"
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (m.met) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                        contentDescription = if (m.met) "Mandate met" else "Mandate in progress",
                        tint = if (m.met) BroadcastEmerald else TextMuted,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = m.title,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (m.met) BroadcastEmerald else TextPrimary
                    )
                }
                Text(
                    text = progressText,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                    color = if (m.met) BroadcastEmerald else TextSecondary
                )
            }
        }
    }
}
