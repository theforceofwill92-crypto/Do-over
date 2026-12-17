package com.example.ui.modals

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.NamePools
import com.example.data.WorldMarkets
import com.example.model.LeagueState
import com.example.model.TeamBranding
import com.example.ui.components.TeamLogo
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MultiTeamExpansionModal(
    league: LeagueState,
    onLaunchMultiExpansion: (
        cities: List<String>,
        protectionLimit: Int,
        maxLossesPerTeam: Int,
        expansionLotteryBan: Boolean,
        customTeams: Map<String, Pair<String, TeamBranding>>
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val openMarkets = remember(league.openMarketPool, league.teams) {
        val cityNames = league.openMarketPool.ifEmpty { WorldMarkets.refreshOpenMarketPool(league.teams) }
        cityNames.mapNotNull { WorldMarkets.findByCity(it) }.ifEmpty { WorldMarkets.all132.take(10) }
    }

    var selectedCities by remember(openMarkets) {
        mutableStateOf(openMarkets.take(2).map { it.city }.toSet())
    }
    var customNames by remember(openMarkets) {
        mutableStateOf(
            openMarkets.associate { wm ->
                wm.city to wm.defaultNickname
            }
        )
    }
    var customBrandings by remember(openMarkets) {
        mutableStateOf(
            openMarkets.associate { wm ->
                val tpl = wm.toCityTemplate()
                wm.city to NamePools.toBranding(tpl)
            }
        )
    }
    var editingCity by remember { mutableStateOf<String?>(null) }

    var protectionLimit by remember { mutableIntStateOf(league.expansionDraftConfig.protectionLimit) }
    var maxLossesPerTeam by remember { mutableIntStateOf(league.expansionDraftConfig.maxLossesPerTeam) }
    var lotteryBan by remember { mutableStateOf(league.alignment.expansionLotteryBan) }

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
                    Icon(Icons.Filled.AddCircle, contentDescription = null, tint = BroadcastEmerald)
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text("EXPANSION DRAFT (10 OPEN MARKETS)", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        Text("Pick 2–4 cities & brand each club with 70-color badges", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close Expansion Draft Modal", tint = TextSecondary)
                }
            }

            Text(
                text = "10 OPEN MARKETS POOL (${selectedCities.size}/4 SELECTED • MIN 2)",
                style = MaterialTheme.typography.labelSmall,
                color = BroadcastSky
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                openMarkets.forEach { wm ->
                    val isSelected = wm.city in selectedCities
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            selectedCities = if (isSelected) {
                                if (selectedCities.size > 1) selectedCities - wm.city else selectedCities
                            } else if (selectedCities.size < 4) {
                                selectedCities + wm.city
                            } else selectedCities
                        },
                        label = { Text("${wm.city} (${wm.country} • T${wm.marketTier})") },
                        modifier = Modifier.height(48.dp)
                    )
                }
            }

            // Customize picked teams (Name + 70-color SVG Badge)
            if (selectedCities.isNotEmpty()) {
                Text("EXPANSION CLUB BRANDING", style = MaterialTheme.typography.labelSmall, color = BroadcastAmber)
                selectedCities.forEach { city ->
                    val clubName = customNames[city] ?: "Vanguard"
                    val branding = customBrandings[city] ?: TeamBranding(0xFF0EA5E9, 0xFFF59E0B, "shield")
                    val isEditing = editingCity == city

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(BroadcastSurfaceElevated)
                            .border(1.dp, if (isEditing) BroadcastAmber else BroadcastBorder, RoundedCornerShape(10.dp))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                TeamLogo(teamName = clubName, branding = branding, size = 38.dp)
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text("$city $clubName", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                    val wm = openMarkets.find { it.city == city }
                                    Text(
                                        text = "${wm?.stadiumName ?: "Arena"} • ${wm?.continentBloc ?: "Global"}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextSecondary
                                    )
                                }
                            }
                            TextButton(
                                onClick = { editingCity = if (isEditing) null else city },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) {
                                Text(if (isEditing) "Done" else "Customize", color = BroadcastAmber)
                            }
                        }

                        if (isEditing) {
                            OutlinedTextField(
                                value = clubName,
                                onValueChange = { next ->
                                    customNames = customNames + (city to next)
                                },
                                label = { Text("Club Name") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("shield", "circle", "hexagon", "diamond").forEach { styleId ->
                                    FilterChip(
                                        selected = branding.badgeStyle == styleId,
                                        onClick = {
                                            customBrandings = customBrandings + (city to branding.copy(badgeStyle = styleId))
                                        },
                                        label = { Text(styleId.take(4).uppercase()) },
                                        modifier = Modifier.weight(1f).height(48.dp)
                                    )
                                }
                            }
                            Text("Primary (70 Colors)", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            Palette70SwatchRow(
                                selectedColor = branding.primaryColor,
                                onSelect = { hex ->
                                    customBrandings = customBrandings + (city to branding.copy(primaryColor = hex))
                                }
                            )
                            Text("Secondary Trim", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            Palette70SwatchRow(
                                selectedColor = branding.secondaryColor,
                                onSelect = { hex ->
                                    customBrandings = customBrandings + (city to branding.copy(secondaryColor = hex))
                                }
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(BroadcastBg)
                    .border(1.dp, BroadcastBorder, RoundedCornerShape(10.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("PROTECTION LIMIT PER CLUB ($protectionLimit PLAYERS)", style = MaterialTheme.typography.labelSmall, color = BroadcastAmber)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(3, 4, 5, 6).forEach { lim ->
                        FilterChip(
                            selected = protectionLimit == lim,
                            onClick = { protectionLimit = lim },
                            label = { Text("$lim") },
                            modifier = Modifier.weight(1f).height(48.dp)
                        )
                    }
                }

                Text("MAX LOSSES PER EXISTING TEAM ($maxLossesPerTeam PLAYERS)", style = MaterialTheme.typography.labelSmall, color = BroadcastSky)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(1, 2, 3).forEach { maxL ->
                        FilterChip(
                            selected = maxLossesPerTeam == maxL,
                            onClick = { maxLossesPerTeam = maxL },
                            label = { Text("Max $maxL") },
                            modifier = Modifier.weight(1f).height(48.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Expansion #1 Pick Lottery Ban", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text("Prevents expansion clubs from claiming #1 Wonderkid pick.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    }
                    Switch(checked = lotteryBan, onCheckedChange = { lotteryBan = it })
                }
            }

            val totalFee = selectedCities.size * 35
            Button(
                onClick = {
                    val customMap = selectedCities.associateWith { city ->
                        val cName = customNames[city] ?: "Vanguard"
                        val cBrand = customBrandings[city] ?: TeamBranding(0xFF0EA5E9, 0xFFF59E0B, "shield")
                        cName to cBrand
                    }
                    onLaunchMultiExpansion(
                        selectedCities.toList(),
                        protectionLimit,
                        maxLossesPerTeam,
                        lotteryBan,
                        customMap
                    )
                },
                enabled = selectedCities.size >= 2,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("launch_multi_expansion_button"),
                colors = ButtonDefaults.buttonColors(containerColor = BroadcastEmerald, contentColor = BroadcastBg)
            ) {
                Text(
                    if (selectedCities.size < 2) "Select at least 2 open markets"
                    else "Launch ${selectedCities.size}-Club Expansion Draft (+$${totalFee}M)"
                )
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
