package com.example.ui.modals

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.WorldMarket
import com.example.data.WorldMarkets
import com.example.model.LeagueState
import com.example.ui.theme.*
import java.util.Locale

/**
 * Phased Continental Territory Unlock Bar + Tier-Organized Market Browser
 * over all unlocked cities in WorldMarkets.all132.
 */
@Composable
fun TerritoryUnlockBar(
    league: LeagueState,
    onUnlockRegion: (String) -> Unit
) {
    val unlocked = league.alignment.unlockedRegions.ifEmpty { listOf("USA") }
    val naUnlocked = "NorthAmerica" in unlocked
    val naReady = league.teams.size >= WorldMarkets.NORTH_AMERICA_MIN_TEAMS &&
        league.leagueCash >= WorldMarkets.NORTH_AMERICA_UNLOCK_COST

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(BroadcastBg)
            .border(1.dp, BroadcastSky.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Public, contentDescription = "Unlock Territories", tint = BroadcastSky, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("UNLOCK NEXT TERRITORY", style = MaterialTheme.typography.labelMedium, color = BroadcastSky)
            }
            Text(
                text = "Cash $${String.format(Locale.US, "%.1f", league.leagueCash)}M",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                color = BroadcastAmber
            )
        }

        // Active unlocked region chips
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            WorldMarkets.ALL_REGIONS.forEach { region ->
                val isOpen = region in unlocked
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (isOpen) BroadcastEmerald.copy(alpha = 0.16f) else BroadcastSurfaceElevated)
                        .border(1.dp, if (isOpen) BroadcastEmerald else BroadcastBorder, RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (isOpen) "✓ ${WorldMarkets.continentLabel(region)}" else "🔒 ${WorldMarkets.continentLabel(region)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isOpen) BroadcastEmerald else TextMuted
                    )
                }
            }
        }

        // Stage 2: NorthAmerica (Canada & Mexico)
        if (!naUnlocked) {
            Button(
                onClick = { onUnlockRegion("NorthAmerica") },
                enabled = naReady,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("unlock_region_NorthAmerica"),
                colors = ButtonDefaults.buttonColors(containerColor = BroadcastAmber, contentColor = BroadcastBg)
            ) {
                Icon(
                    if (naReady) Icons.Filled.Public else Icons.Filled.Lock,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (league.teams.size < WorldMarkets.NORTH_AMERICA_MIN_TEAMS) {
                        "Stage 2: Canada & Mexico (Need ${league.teams.size}/${WorldMarkets.NORTH_AMERICA_MIN_TEAMS} teams)"
                    } else {
                        "Unlock Canada & Mexico (-$15M • +8 Big Mkt)"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1
                )
            }
        }

        // Stage 3: Individual Overseas Continents
        val lockedOverseas = WorldMarkets.OVERSEAS_CONTINENTS.filter { it !in unlocked }
        if (lockedOverseas.isNotEmpty()) {
            Text(
                text = "STAGE 3 OVERSEAS CHARTERS (-$25M PER CONTINENT)",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                lockedOverseas.forEach { bloc ->
                    val canAfford = WorldMarkets.canUnlockRegion(bloc, league)
                    OutlinedButton(
                        onClick = { onUnlockRegion(bloc) },
                        enabled = canAfford,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("unlock_region_$bloc"),
                        contentPadding = PaddingValues(horizontal = 12.dp)
                    ) {
                        Text(
                            text = "${WorldMarkets.continentLabel(bloc)} (-$25M)",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (canAfford) BroadcastSky else TextMuted,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TierOrganizedMarketBrowser(
    league: LeagueState,
    selectedCities: Set<String>,
    bigMarketConflicts: Set<String>,
    onToggleCity: (WorldMarket) -> Unit
) {
    val unlockedRegions = league.alignment.unlockedRegions.ifEmpty { listOf("USA") }
    var activeTierFilter by remember { mutableIntStateOf(0) } // 0 = All, 3/2/1 = specific tier
    var expandedTiers by remember { mutableStateOf(setOf(3, 2, 1)) }

    val totalUnlocked = remember(unlockedRegions) {
        WorldMarkets.unlockedMarkets(unlockedRegions).size
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "$totalUnlocked UNLOCKED MARKETS • ${selectedCities.size}/4 SELECTED (MIN 2)",
            style = MaterialTheme.typography.labelSmall,
            color = BroadcastSky
        )

        // Tier Filter Tabs
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                0 to "All ($totalUnlocked)",
                3 to "Tier 3 ($60M)",
                2 to "Tier 2 ($40M)",
                1 to "Tier 1 ($25M)"
            ).forEach { (tier, label) ->
                FilterChip(
                    selected = activeTierFilter == tier,
                    onClick = { activeTierFilter = tier },
                    label = { Text(label) },
                    modifier = Modifier.height(48.dp).testTag("tier_filter_$tier")
                )
            }
        }

        val tiersToShow = if (activeTierFilter == 0) listOf(3, 2, 1) else listOf(activeTierFilter)
        tiersToShow.forEach { tier ->
            val cities = remember(unlockedRegions, tier) {
                WorldMarkets.marketsByTier(unlockedRegions, tier)
            }
            if (cities.isEmpty()) return@forEach

            val isExpanded = activeTierFilter != 0 || tier in expandedTiers
            val tierAccent = when (tier) {
                3 -> BroadcastAmber
                2 -> BroadcastSky
                else -> BroadcastEmerald
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(BroadcastBg)
                    .border(1.dp, BroadcastBorder, RoundedCornerShape(10.dp))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clickable {
                            expandedTiers = if (tier in expandedTiers) expandedTiers - tier else expandedTiers + tier
                        }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${WorldMarkets.tierLabel(tier)} • ${cities.size} cities",
                        style = MaterialTheme.typography.labelMedium,
                        color = tierAccent
                    )
                    Icon(
                        imageVector = if (isExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = if (isExpanded) "Collapse Tier $tier" else "Expand Tier $tier",
                        tint = TextSecondary
                    )
                }

                if (isExpanded) {
                    Column(
                        modifier = Modifier.padding(start = 8.dp, end = 8.dp, bottom = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        cities.forEach { wm ->
                            val isSelected = wm.city in selectedCities
                            val existingCount = WorldMarkets.existingTeamCountForCity(wm, league.teams)
                            val maxCount = WorldMarkets.maxTeamsForCity(wm)
                            val isFull = existingCount >= maxCount
                            val hasConflict = wm.city in bigMarketConflicts
                            val revMult = WorldMarkets.projectedRevenueMultiplier(wm)

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 56.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        when {
                                            isSelected -> BroadcastEmerald.copy(alpha = 0.14f)
                                            isFull -> BroadcastSurface
                                            else -> BroadcastSurfaceElevated
                                        }
                                    )
                                    .border(
                                        1.dp,
                                        when {
                                            isSelected -> BroadcastEmerald
                                            hasConflict -> BroadcastAmber
                                            else -> BroadcastBorder
                                        },
                                        RoundedCornerShape(10.dp)
                                    )
                                    .clickable(enabled = !isFull || isSelected) { onToggleCity(wm) }
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                                    .testTag("market_city_${wm.abbr}"),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${wm.city}, ${wm.country}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = when {
                                            isSelected -> BroadcastEmerald
                                            isFull -> TextMuted
                                            else -> TextPrimary
                                        }
                                    )
                                    Text(
                                        text = "${wm.stadiumName} • ${wm.continentBloc} • Teams $existingCount/$maxCount" +
                                            if (wm.marketTier == 3) " (Dual)" else "",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (hasConflict) BroadcastAmber else TextSecondary
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "+$${wm.bidFeeMillions.toInt()}M",
                                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily),
                                        color = if (isFull && !isSelected) TextMuted else BroadcastAmber
                                    )
                                    Text(
                                        text = "${String.format(Locale.US, "%.2f", revMult)}x Rev",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                        color = BroadcastSky
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
