package com.example.ui.modals

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Public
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
        customTeams: Map<String, Pair<String, TeamBranding>>,
        indemnityCities: Set<String>,
        overrideExclusivity: Boolean
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val openMarkets = remember(league.openMarketPool, league.teams) {
        val cityNames = league.openMarketPool.ifEmpty { WorldMarkets.refreshOpenMarketPool(league.teams) }
        cityNames.mapNotNull { WorldMarkets.findByCity(it) }.ifEmpty { WorldMarkets.all132.take(10) }
    }

    var step by remember { mutableIntStateOf(1) } // 1 = Cities & Indemnity, 2 = Brand & Rules, 3 = 8-Rd Snake Draft Preview
    var selectedCities by remember(openMarkets) {
        mutableStateOf(openMarkets.take(2).map { it.city }.toSet())
    }
    var customNames by remember(openMarkets) {
        mutableStateOf(openMarkets.associate { it.city to it.defaultNickname })
    }
    var customBrandings by remember(openMarkets) {
        mutableStateOf(openMarkets.associate { it.city to NamePools.toBranding(it.toCityTemplate()) })
    }
    var editingCity by remember { mutableStateOf<String?>(null) }

    var indemnityCities by remember { mutableStateOf<Set<String>>(emptySet()) }
    var overrideExclusivity by remember { mutableStateOf(false) }

    var protectionLimit by remember { mutableIntStateOf(league.expansionDraftConfig.protectionLimit) }
    var maxLossesPerTeam by remember { mutableIntStateOf(league.expansionDraftConfig.maxLossesPerTeam) }
    var lotteryBan by remember { mutableStateOf(league.alignment.expansionLotteryBan) }

    val selectedMarkets = remember(openMarkets, selectedCities) {
        openMarkets.filter { it.city in selectedCities }
    }
    val bigMarketConflicts = remember(selectedMarkets, league.teams) {
        selectedMarkets.filter { wm ->
            wm.marketTier == 3 && league.teams.any {
                it.city.equals(wm.city, ignoreCase = true) ||
                    (it.marketTier == "big" && it.country.equals(wm.country, ignoreCase = true))
            }
        }.map { it.city }.toSet()
    }
    val grossFees = selectedMarkets.sumOf { it.bidFeeMillions }
    val indemnityFeeTotal = if (overrideExclusivity) 0.0 else indemnityCities.count { it in bigMarketConflicts } * 30.0
    val netFee = grossFees - indemnityFeeTotal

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
                        Text("EXPANSION FRANCHISE MODULE", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        Text(
                            text = "Step $step of 3 • ${WorldMarkets.all132.size} Global Markets Database",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close Expansion Draft Modal", tint = TextSecondary)
                }
            }

            // Step indicator pills
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(1 to "1. Cities", 2 to "2. Brand", 3 to "3. Snake Draft").forEach { (idx, label) ->
                    FilterChip(
                        selected = step == idx,
                        onClick = { if (idx == 1 || selectedCities.size >= 2) step = idx },
                        label = { Text(label) },
                        modifier = Modifier.weight(1f).height(48.dp)
                    )
                }
            }

            when (step) {
                1 -> {
                    Text(
                        text = "EVALUATE 10 OPEN MARKETS (${selectedCities.size}/4 SELECTED • MIN 2)",
                        style = MaterialTheme.typography.labelSmall,
                        color = BroadcastSky
                    )
                    openMarkets.forEach { wm ->
                        val isSelected = wm.city in selectedCities
                        val hasConflict = wm.city in bigMarketConflicts
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSelected) BroadcastEmerald.copy(alpha = 0.14f) else BroadcastSurfaceElevated)
                                .border(1.dp, if (isSelected) BroadcastEmerald else BroadcastBorder, RoundedCornerShape(10.dp))
                                .clickable {
                                    selectedCities = if (isSelected) {
                                        if (selectedCities.size > 1) selectedCities - wm.city else selectedCities
                                    } else if (selectedCities.size < 4) {
                                        selectedCities + wm.city
                                    } else selectedCities
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${wm.city}, ${wm.country} • Tier ${wm.marketTier}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (isSelected) BroadcastEmerald else TextPrimary
                                )
                                Text(
                                    text = "${wm.stadiumName} • ${wm.continentBloc}" + if (hasConflict) " • Territorial Conflict" else "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (hasConflict) BroadcastAmber else TextSecondary
                                )
                            }
                            Text(
                                text = "+$${wm.bidFeeMillions.toInt()}M",
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                                color = BroadcastAmber
                            )
                        }
                    }

                    if (bigMarketConflicts.isNotEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(BroadcastBg)
                                .border(1.dp, BroadcastAmber.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("BIG-MARKET TERRITORIAL RIGHTS", style = MaterialTheme.typography.labelSmall, color = BroadcastAmber)
                            Text(
                                text = "Choose $30M indemnity compensation per overlapping big market, or override exclusivity (-20 Big Market Approval each).",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = !overrideExclusivity,
                                    onClick = {
                                        overrideExclusivity = false
                                        indemnityCities = bigMarketConflicts
                                    },
                                    label = { Text("Pay $30M Indemnity") },
                                    modifier = Modifier.weight(1f).height(48.dp)
                                )
                                FilterChip(
                                    selected = overrideExclusivity,
                                    onClick = {
                                        overrideExclusivity = true
                                        indemnityCities = emptySet()
                                    },
                                    label = { Text("Override (-20 BM)") },
                                    modifier = Modifier.weight(1f).height(48.dp)
                                )
                            }
                        }
                    }

                    Button(
                        onClick = { step = 2 },
                        enabled = selectedCities.size >= 2,
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("expansion_step1_next"),
                        colors = ButtonDefaults.buttonColors(containerColor = BroadcastEmerald, contentColor = BroadcastBg)
                    ) {
                        Text("Next: Brand & Protection Rules (${selectedCities.size} Clubs)")
                    }
                }

                2 -> {
                    Text("CUSTOMIZE CLUBS (70-COLOR PALETTE & BADGES)", style = MaterialTheme.typography.labelSmall, color = BroadcastAmber)
                    selectedCities.forEach { city ->
                        val clubName = customNames[city] ?: "Vanguard"
                        val branding = customBrandings[city] ?: TeamBranding(0xFF0EA5E9, 0xFFF59E0B, "shield")
                        val isEditing = editingCity == city
                        val wm = openMarkets.find { it.city == city }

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
                                        Text("${wm?.stadiumName ?: "Arena"} • T${wm?.marketTier ?: 2} ($${wm?.bidFeeMillions?.toInt() ?: 40}M)", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                    }
                                }
                                TextButton(
                                    onClick = { editingCity = if (isEditing) null else city },
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                ) {
                                    Text(if (isEditing) "Done" else "Edit", color = BroadcastAmber)
                                }
                            }
                            if (isEditing) {
                                OutlinedTextField(
                                    value = clubName,
                                    onValueChange = { customNames = customNames + (city to it) },
                                    label = { Text("Club Nickname") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf("shield", "circle", "hexagon", "diamond").forEach { styleId ->
                                        FilterChip(
                                            selected = branding.badgeStyle == styleId,
                                            onClick = { customBrandings = customBrandings + (city to branding.copy(badgeStyle = styleId)) },
                                            label = { Text(styleId.take(4).uppercase()) },
                                            modifier = Modifier.weight(1f).height(48.dp)
                                        )
                                    }
                                }
                                Text("Primary (70 Colors)", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                Palette70SwatchRow(
                                    selectedColor = branding.primaryColor,
                                    onSelect = { customBrandings = customBrandings + (city to branding.copy(primaryColor = it)) }
                                )
                                Text("Secondary Trim", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                Palette70SwatchRow(
                                    selectedColor = branding.secondaryColor,
                                    onSelect = { customBrandings = customBrandings + (city to branding.copy(secondaryColor = it)) }
                                )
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
                        Text("PROTECTION LIMIT ($protectionLimit • 1ST-YR ROOKIES AUTO-EXEMPT)", style = MaterialTheme.typography.labelSmall, color = BroadcastAmber)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(7, 10, 14).forEach { lim ->
                                FilterChip(
                                    selected = protectionLimit == lim,
                                    onClick = { protectionLimit = lim },
                                    label = { Text("Protect $lim") },
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("protect_limit_$lim")
                                )
                            }
                        }
                        Text("MAX LOSSES PER EXISTING TEAM ($maxLossesPerTeam)", style = MaterialTheme.typography.labelSmall, color = BroadcastSky)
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
                                Text("Prevents new clubs from landing the #1 pick in Year 1.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                            Switch(checked = lotteryBan, onCheckedChange = { lotteryBan = it })
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { step = 1 },
                            modifier = Modifier.weight(1f).height(50.dp)
                        ) { Text("Back") }
                        Button(
                            onClick = { step = 3 },
                            modifier = Modifier.weight(1.6f).height(50.dp).testTag("expansion_step2_next"),
                            colors = ButtonDefaults.buttonColors(containerColor = BroadcastAmber, contentColor = BroadcastBg)
                        ) { Text("Preview Snake Draft") }
                    }
                }

                else -> {
                    val snakeOrder = selectedCities.toList()
                    val overseasCount = selectedMarkets.count { it.continentBloc != "NorthAmerica" }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(BroadcastBg)
                            .border(1.dp, BroadcastEmerald.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.Public, contentDescription = null, tint = BroadcastSky)
                            Text("8-ROUND SNAKE DRAFT & REALIGNMENT", style = MaterialTheme.typography.titleMedium, color = BroadcastEmerald)
                        }
                        Text(
                            text = "Round 1 → 8 Order: ${(snakeOrder + snakeOrder.reversed()).joinToString(" → ")}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = "Rules: Protect $protectionLimit veterans (1st-year rookies exempt) • Max Losses: $maxLossesPerTeam/club • Lottery Ban: ${if (lotteryBan) "ON" else "OFF"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        Text(
                            text = if (overseasCount > 0) "Realignment: $overseasCount overseas club(s) will route to Global/Regional divisions automatically." else "Realignment: Domestic clubs balance evenly across conferences.",
                            style = MaterialTheme.typography.bodySmall,
                            color = BroadcastSky
                        )
                        HorizontalDivider(color = BroadcastBorder)
                        Text(
                            text = "Bid Fees: +$${grossFees.toInt()}M" +
                                (if (indemnityFeeTotal > 0) " • Indemnity: -$${indemnityFeeTotal.toInt()}M" else "") +
                                (if (overrideExclusivity && bigMarketConflicts.isNotEmpty()) " • Big Mkt: -${bigMarketConflicts.size * 20}" else "") +
                                " • Net Deposit: +$${netFee.toInt()}M",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                            color = BroadcastAmber
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { step = 2 },
                            modifier = Modifier.weight(1f).height(50.dp)
                        ) { Text("Back") }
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
                                    customMap,
                                    if (overrideExclusivity) emptySet() else (indemnityCities.ifEmpty { bigMarketConflicts }),
                                    overrideExclusivity
                                )
                            },
                            modifier = Modifier
                                .weight(1.8f)
                                .height(50.dp)
                                .testTag("launch_multi_expansion_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = BroadcastEmerald, contentColor = BroadcastBg)
                        ) {
                            Text("Launch Draft (+$${netFee.toInt()}M)")
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
