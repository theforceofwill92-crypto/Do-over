package com.example.ui.modals

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.LeagueState
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DualMarketExpansionModal(
    league: LeagueState,
    onLaunchDualMarket: (
        targetCity: String,
        nickname: String,
        indemnifyIncumbent: Boolean,
        sharedStadium: Boolean,
        splitMetroTvPool: Boolean
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val cityCounts = league.teams.groupBy { it.city }
    val eligibleCities = league.teams
        .filter { it.marketTier == "big" && (cityCounts[it.city]?.size ?: 0) == 1 }
        .map { it.city }
        .distinct()

    var selectedCity by remember(eligibleCities) { mutableStateOf(eligibleCities.firstOrNull() ?: "") }
    val defaultNicknames = listOf("Metros", "Condors", "Royals", "Republic", "Aces", "Knights")
    var nickname by remember { mutableStateOf(defaultNicknames.first()) }
    var indemnifyIncumbent by remember { mutableStateOf(true) }
    var sharedStadium by remember { mutableStateOf(true) }
    var splitMetroTvPool by remember { mutableStateOf(true) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = BroadcastSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.LocationCity, contentDescription = null, tint = BroadcastEmerald)
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text("DUAL-MARKET SECOND FRANCHISE", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        Text("Place a 2nd club in a Tier-3 Big Market", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close Dual Market Modal", tint = TextSecondary)
                }
            }

            if (eligibleCities.isEmpty()) {
                Text(
                    text = "All Tier-3 Big Markets already host dual franchises.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = BroadcastAmber
                )
            } else {
                Text("TARGET BIG MARKET", style = MaterialTheme.typography.labelSmall, color = BroadcastSky)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    eligibleCities.forEach { city ->
                        FilterChip(
                            selected = selectedCity == city,
                            onClick = { selectedCity = city },
                            label = { Text(city) },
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

                Text("TERRITORIAL RIGHTS", style = MaterialTheme.typography.labelSmall, color = BroadcastAmber)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = indemnifyIncumbent,
                        onClick = { indemnifyIncumbent = true },
                        label = { Text("Indemnify (-$15M)") },
                        modifier = Modifier.weight(1f).height(48.dp)
                    )
                    FilterChip(
                        selected = !indemnifyIncumbent,
                        onClick = { indemnifyIncumbent = false },
                        label = { Text("Override Vote (-10 Owners)") },
                        modifier = Modifier.weight(1f).height(48.dp)
                    )
                }

                Text("STADIUM PLAN", style = MaterialTheme.typography.labelSmall, color = BroadcastSky)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = sharedStadium,
                        onClick = { sharedStadium = true },
                        label = { Text("Shared Co-Tenant ($0)") },
                        modifier = Modifier.weight(1f).height(48.dp)
                    )
                    FilterChip(
                        selected = !sharedStadium,
                        onClick = { sharedStadium = false },
                        label = { Text("Separate Rival (-$10M)") },
                        modifier = Modifier.weight(1f).height(48.dp)
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(BroadcastBg)
                        .border(1.dp, BroadcastBorder, RoundedCornerShape(10.dp))
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Split Local RSN Metro TV Pools", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text("Splits metro cable pools (+Blackout risk, opposite conferences).", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    }
                    Switch(checked = splitMetroTvPool, onCheckedChange = { splitMetroTvPool = it })
                }

                val netCash = 40 - (if (indemnifyIncumbent) 15 else 0) - (if (!sharedStadium) 10 else 0)
                Button(
                    onClick = {
                        onLaunchDualMarket(
                            selectedCity,
                            nickname.ifBlank { "Metros" },
                            indemnifyIncumbent,
                            sharedStadium,
                            splitMetroTvPool
                        )
                    },
                    enabled = selectedCity.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("launch_dual_market_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = BroadcastEmerald, contentColor = BroadcastBg)
                ) {
                    Text("Award 2nd Club to $selectedCity (Net +$${netCash}M)")
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
