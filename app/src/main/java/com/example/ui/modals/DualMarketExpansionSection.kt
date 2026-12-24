package com.example.ui.modals

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.LeagueState
import com.example.ui.theme.*

@Composable
internal fun DualMarketInlineSection(
    league: LeagueState,
    onLaunchDualMarket: (String, String, Boolean, Boolean, Boolean) -> Unit
) {
    val cityCounts = league.teams.groupBy { it.city }
    val eligibleCities = league.teams
        .filter { it.marketTier == "big" && (cityCounts[it.city]?.size ?: 0) == 1 }
        .map { it.city }
        .distinct()

    var selectedCity by remember(eligibleCities) { mutableStateOf(eligibleCities.firstOrNull() ?: "") }
    var nickname by remember { mutableStateOf("Metros") }
    var indemnifyIncumbent by remember { mutableStateOf(true) }
    var sharedStadium by remember { mutableStateOf(true) }
    var splitMetroTvPool by remember { mutableStateOf(true) }

    if (eligibleCities.isEmpty()) {
        Text(
            text = "All Tier-3 Big Markets already host dual franchises.",
            style = MaterialTheme.typography.bodyLarge,
            color = BroadcastAmber
        )
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Place a 2nd club in an existing Tier-3 Big Market.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                eligibleCities.forEach { city ->
                    FilterChip(
                        selected = selectedCity == city,
                        onClick = { selectedCity = city },
                        label = { Text(city, maxLines = 1) },
                        modifier = Modifier.height(48.dp)
                    )
                }
            }
            OutlinedTextField(
                value = nickname,
                onValueChange = { nickname = it.take(18) },
                label = { Text("New Franchise Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = indemnifyIncumbent,
                    onClick = { indemnifyIncumbent = true },
                    label = { Text("Indemnify (-\$15M)", maxLines = 1) },
                    modifier = Modifier.weight(1f).height(48.dp)
                )
                FilterChip(
                    selected = !indemnifyIncumbent,
                    onClick = { indemnifyIncumbent = false },
                    label = { Text("Override (-10 Own)", maxLines = 1) },
                    modifier = Modifier.weight(1f).height(48.dp)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = sharedStadium,
                    onClick = { sharedStadium = true },
                    label = { Text("Shared Arena (\$0)", maxLines = 1) },
                    modifier = Modifier.weight(1f).height(48.dp)
                )
                FilterChip(
                    selected = !sharedStadium,
                    onClick = { sharedStadium = false },
                    label = { Text("New Arena (-\$10M)", maxLines = 1) },
                    modifier = Modifier.weight(1f).height(48.dp)
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(BroadcastBg)
                    .border(1.dp, BroadcastBorder, RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Split Metro RSN TV Pool", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                    Text("Opposite conferences, higher blackout risk.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
                Switch(checked = splitMetroTvPool, onCheckedChange = { splitMetroTvPool = it })
            }
            val netCash = 40 - (if (indemnifyIncumbent) 15 else 0) - (if (!sharedStadium) 10 else 0)
            Button(
                onClick = {
                    onLaunchDualMarket(selectedCity, nickname.ifBlank { "Metros" }, indemnifyIncumbent, sharedStadium, splitMetroTvPool)
                },
                enabled = selectedCity.isNotBlank(),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("launch_dual_market_button"),
                colors = ButtonDefaults.buttonColors(containerColor = BroadcastEmerald, contentColor = BroadcastBg)
            ) {
                Text("Award 2nd Club to $selectedCity (Net +\$${netCash}M)")
            }
        }
    }
}
