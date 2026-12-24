package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.EconomyCycleEngine
import com.example.model.LeagueState
import com.example.ui.theme.*
import kotlin.math.roundToInt

/**
 * Compact macroeconomic cycle & luxury tax redistribution card for the Front Office Finance tab.
 */
@Composable
fun EconomyCycleCard(
    league: LeagueState,
    onDistributeLuxuryTax: () -> Unit,
    modifier: Modifier = Modifier
) {
    val econ = league.economyState
    val summary = remember(league.teams, league.players, league.salaryCap) {
        EconomyCycleEngine.liveLuxuryTaxSummary(league)
    }
    val cycleLabel = EconomyCycleEngine.cycleLabel(econ.cycle)
    val cycleColor = when (econ.cycle) {
        "BOOM" -> BroadcastEmerald
        "CORD_CUTTING" -> BroadcastAmber
        "RECESSION" -> BroadcastRed
        else -> BroadcastSky
    }
    val alreadyPaidThisYear = econ.lastRedistributionYear == league.year
    val canDistribute = !alreadyPaidThisYear && summary.totalTaxPoolMillions > 0.0
    val capGrowthPct = ((econ.capGrowthMultiplier - 1.0) * 100.0).roundToInt()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(BroadcastBg)
            .border(1.dp, cycleColor.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
            .padding(12.dp)
            .testTag("economy_cycle_card"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.TrendingUp,
                    contentDescription = "League Economy Cycle",
                    tint = cycleColor,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "MACRO ECONOMY",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary
                )
            }
            Surface(
                color = cycleColor.copy(alpha = 0.16f),
                shape = RoundedCornerShape(6.dp)
            ) {
                Text(
                    text = cycleLabel.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = cycleColor,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            EconomyMetricTile(
                label = "Inflation",
                value = "${econ.inflationRatePct}%",
                valueColor = TextPrimary,
                modifier = Modifier.weight(1f)
            )
            EconomyMetricTile(
                label = "Cap Growth",
                value = "${if (capGrowthPct >= 0) "+" else ""}$capGrowthPct%",
                valueColor = if (capGrowthPct >= 0) BroadcastEmerald else BroadcastRed,
                modifier = Modifier.weight(1f)
            )
            EconomyMetricTile(
                label = "Ad Demand",
                value = "${econ.tvAdDemandIndex}",
                valueColor = BroadcastSky,
                modifier = Modifier.weight(1f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(BroadcastSurface)
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.AccountBalance,
                        contentDescription = "Luxury Tax Pool",
                        tint = BroadcastAmber,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Luxury Tax Pool", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                }
                Text(
                    text = "$${summary.totalTaxPoolMillions}M",
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                    color = BroadcastAmber
                )
            }
            Text(
                text = "${summary.overCapClubs} tax clubs • ${summary.recipientClubs} recipients (~$${summary.checkPerRecipientMillions}M each)",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
            Text(
                text = econ.lastRedistributionSummary,
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )
        }

        Button(
            onClick = onDistributeLuxuryTax,
            enabled = canDistribute,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("distribute_luxury_tax_button"),
            colors = ButtonDefaults.buttonColors(
                containerColor = BroadcastEmerald,
                disabledContainerColor = BroadcastSurfaceElevated
            )
        ) {
            Text(
                text = when {
                    alreadyPaidThisYear -> "Tax Checks Distributed (${league.year})"
                    summary.totalTaxPoolMillions <= 0.0 -> "No Tax Pool Available"
                    else -> "Distribute Tax Checks (+$${((summary.totalTaxPoolMillions * 0.15) * 10).roundToInt() / 10.0}M Fee)"
                },
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

@Composable
private fun EconomyMetricTile(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(BroadcastSurface)
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold
            ),
            color = valueColor
        )
    }
}
