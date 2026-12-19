package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Stadium
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.SatiricalBrandGenerator
import com.example.engine.RevenueNegotiationEngine
import com.example.model.*
import com.example.ui.components.TeamLogo
import com.example.ui.theme.*

/**
 * Full-screen Modal wrapper for Offseason Step 6 access to the Broadcast & Sponsor Negotiation Hub.
 */
@Composable
fun BroadcastSponsorHubModal(
    league: LeagueState,
    onSignNegotiatedBroadcast: (BroadcastDeal, Int, String) -> Unit,
    onCounterPitchSponsor: (SponsorDeal) -> Unit,
    onSignSponsor: (SponsorDeal) -> Unit,
    onRefreshSponsors: () -> Unit,
    onSignNamingRights: (String, NamingRightsDeal) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(BroadcastBg)
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(BroadcastSurface)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("BROADCAST & SPONSOR HUB", style = MaterialTheme.typography.titleMedium, color = BroadcastAmber, fontWeight = FontWeight.ExtraBold)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close Hub", tint = TextSecondary)
                }
            }
            BroadcastSponsorHubScreen(
                league = league,
                onSignNegotiatedBroadcast = onSignNegotiatedBroadcast,
                onCounterPitchSponsor = onCounterPitchSponsor,
                onSignSponsor = onSignSponsor,
                onRefreshSponsors = onRefreshSponsors,
                onSignNamingRights = onSignNamingRights
            )
        }
    }
}

/**
 * Unified 3-tab mobile hub consolidating Media & TV Rights, Global Brand Sponsors, and Stadium Naming Rights.
 */
@Composable
fun BroadcastSponsorHubScreen(
    league: LeagueState,
    onSignNegotiatedBroadcast: (BroadcastDeal, Int, String) -> Unit,
    onCounterPitchSponsor: (SponsorDeal) -> Unit,
    onSignSponsor: (SponsorDeal) -> Unit,
    onRefreshSponsors: () -> Unit,
    onSignNamingRights: (String, NamingRightsDeal) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableStateOf(0) } // 0 = Media, 1 = Sponsors, 2 = Naming Rights
    var selectedYears by remember { mutableStateOf(5) } // 3 | 5 | 7
    var clauseMode by remember { mutableStateOf("balanced") } // "flexible" | "balanced" | "exclusive"
    var auctionTeamId by remember { mutableStateOf<String?>(null) }
    var auctionBids by remember { mutableStateOf<List<NamingRightsDeal>>(emptyList()) }

    val mediaSlots = listOf(
        "flagshipNetwork" to ("Flagship OTA" to league.broadcastDeals.flagshipNetwork),
        "cablePackage" to ("Cable Package" to league.broadcastDeals.cablePackage),
        "streamingExclusive" to ("Streaming Exclusive" to league.broadcastDeals.streamingExclusive),
        "pacificStreamingSlot" to ("Pacific Late Stream" to league.broadcastDeals.pacificStreamingSlot)
    )
    val mediaCatalog = remember { RevenueNegotiationEngine.mediaCatalog() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(BroadcastBg)
    ) {
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = BroadcastSurface,
            contentColor = BroadcastAmber
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                icon = { Icon(Icons.Filled.LiveTv, contentDescription = "Media & TV", modifier = Modifier.size(18.dp)) },
                text = { Text("Media & TV", maxLines = 1) },
                modifier = Modifier.testTag("hub_tab_media")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                icon = { Icon(Icons.Filled.Verified, contentDescription = "Sponsors", modifier = Modifier.size(18.dp)) },
                text = { Text("Sponsors", maxLines = 1) },
                modifier = Modifier.testTag("hub_tab_sponsors")
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                icon = { Icon(Icons.Filled.Stadium, contentDescription = "Naming Rights", modifier = Modifier.size(18.dp)) },
                text = { Text("Naming", maxLines = 1) },
                modifier = Modifier.testTag("hub_tab_naming")
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (selectedTab) {
                0 -> {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(BroadcastSurface)
                                .border(1.dp, BroadcastBorder, RoundedCornerShape(12.dp))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("NEGOTIATION TERMS", style = MaterialTheme.typography.labelMedium, color = BroadcastAmber)
                            Text("TV Hype: ${league.tvHype}% • Cap: $${league.salaryCap}M • Fans: ${league.fanSentiment}% • Union: ${league.unionHappiness}%", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(3, 5, 7).forEach { yrs ->
                                    FilterChip(
                                        selected = selectedYears == yrs,
                                        onClick = { selectedYears = yrs },
                                        label = { Text("$yrs Yrs") },
                                        modifier = Modifier.weight(1f).height(48.dp).testTag("media_years_$yrs")
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("flexible" to "Flex", "balanced" to "Balanced", "exclusive" to "Exclusive").forEach { (id, label) ->
                                    FilterChip(
                                        selected = clauseMode == id,
                                        onClick = { clauseMode = id },
                                        label = { Text(label) },
                                        modifier = Modifier.weight(1f).height(48.dp).testTag("media_clause_$id")
                                    )
                                }
                            }
                        }
                    }
                    items(mediaSlots, key = { it.first }) { (slotId, meta) ->
                        val (slotLabel, activeDeal) = meta
                        val offers = mediaCatalog.filter { it.slot == slotId }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(BroadcastSurface)
                                .border(1.dp, if (activeDeal != null) BroadcastEmerald.copy(alpha = 0.5f) else BroadcastBorder, RoundedCornerShape(12.dp))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(slotLabel.uppercase(), style = MaterialTheme.typography.titleSmall, color = BroadcastSky)
                                Text(
                                    text = if (activeDeal != null) "${activeDeal.partnerName} ($${activeDeal.annualValueMillions}M • ${activeDeal.yearsRemaining}y)" else "VACANT",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (activeDeal != null) BroadcastEmerald else BroadcastAmber
                                )
                            }
                            offers.forEach { baseDeal ->
                                val preview = RevenueNegotiationEngine.computeBroadcastOffer(baseDeal, selectedYears, clauseMode)
                                val unionMod = RevenueNegotiationEngine.unionDeltaForTerms(selectedYears, clauseMode)
                                val eligible = league.tvHype >= baseDeal.marketRequirement
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(BroadcastBg)
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                        Text(baseDeal.partnerName, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                                        Text(
                                            text = "$${preview.annualValueMillions}M/yr • Req ${baseDeal.marketRequirement}% Hype • Fans ${if (preview.fanDelta >= 0) "+" else ""}${preview.fanDelta}% • Union ${if (unionMod >= 0) "+" else ""}${unionMod}%",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary
                                        )
                                    }
                                    Button(
                                        onClick = { onSignNegotiatedBroadcast(baseDeal, selectedYears, clauseMode) },
                                        enabled = eligible,
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Text("Sign")
                                    }
                                }
                            }
                        }
                    }
                }
                1 -> {
                    item {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Text("GLOBAL BRAND SPONSORS", style = MaterialTheme.typography.titleMedium, color = BroadcastAmber)
                                Text("Sponsor Trust: ${league.sponsorTrust}% • TV Hype: ${league.tvHype}%", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                            TextButton(onClick = onRefreshSponsors, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) {
                                Text("Roll New Bids", color = BroadcastSky)
                            }
                        }
                    }
                    val activeMap = mapOf(
                        "apparel" to league.leagueSponsors.apparel,
                        "beverage" to league.leagueSponsors.beverage,
                        "tech" to league.leagueSponsors.tech,
                        "betting" to league.leagueSponsors.betting
                    )
                    val catalog = league.availableSatiricalSponsors.ifEmpty { SatiricalBrandGenerator.generateSponsorSlate() }
                    items(listOf("apparel", "beverage", "tech", "betting"), key = { it }) { cat ->
                        val active = activeMap[cat]
                        val catOffers = catalog.filter { it.category == cat }.ifEmpty { SportsConfig.sponsorCatalog.filter { it.category == cat } }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(BroadcastSurface)
                                .border(1.dp, if (active != null) BroadcastEmerald.copy(alpha = 0.5f) else BroadcastBorder, RoundedCornerShape(12.dp))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(cat.uppercase(), style = MaterialTheme.typography.titleSmall, color = BroadcastSky)
                                Text(
                                    text = if (active != null) "${active.brandName} ($${active.annualValueMillions}M/yr)" else "OPEN SLOT",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active != null) BroadcastEmerald else BroadcastAmber
                                )
                            }
                            catOffers.take(2).forEach { sp ->
                                val odds = RevenueNegotiationEngine.counterPitchSuccessChance(league, sp)
                                val ruleLabel = sp.ruleDemandId?.let { rid -> SportsConfig.availableRules.find { it.id == rid }?.name ?: rid } ?: "None"
                                val eligible = league.sponsorTrust >= sp.minSponsorTrust
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(BroadcastBg)
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text("${sp.brandName} • $${sp.annualValueMillions}M/yr (Req ${sp.minSponsorTrust}% Trust)", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                                    Text(
                                        text = "Scandal Risk: ${sp.scandalMultiplier}x • Rule Demand: $ruleLabel",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (sp.scandalMultiplier >= 3) BroadcastRed else TextSecondary
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = { onSignSponsor(sp) },
                                            enabled = eligible,
                                            modifier = Modifier.weight(1f).height(48.dp)
                                        ) {
                                            Text("Accept")
                                        }
                                        OutlinedButton(
                                            onClick = { onCounterPitchSponsor(sp) },
                                            enabled = eligible,
                                            modifier = Modifier.weight(1.3f).height(48.dp).testTag("counter_pitch_${sp.id}")
                                        ) {
                                            Icon(Icons.Filled.Gavel, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("+15% Pitch ($odds%)", maxLines = 1, style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                else -> {
                    item {
                        Text("STADIUM NAMING RIGHTS (${league.teams.size} VENUES)", style = MaterialTheme.typography.titleMedium, color = BroadcastAmber)
                    }
                    items(league.teams, key = { it.id }) { team ->
                        val nr = team.namingRights
                        val needsAuction = nr == null || nr.yearsRemaining <= 1
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(BroadcastSurface)
                                .border(1.dp, if (needsAuction) BroadcastAmber else BroadcastBorder, RoundedCornerShape(12.dp))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                                    TeamLogo(team = team, size = 32.dp)
                                    Column {
                                        Text("${team.city} ${team.name}", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                        Text(
                                            text = if (nr != null) "${nr.sponsorName} • Tier ${nr.tier} • $${nr.annualRevenueMillions}M/yr • ${nr.yearsRemaining}y left" else "No active sponsor • OPEN FOR BIDDING",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (needsAuction) BroadcastAmber else BroadcastEmerald
                                        )
                                    }
                                }
                                Button(
                                    onClick = {
                                        auctionTeamId = team.id
                                        auctionBids = RevenueNegotiationEngine.generateNamingBidsForTeam(team)
                                    },
                                    modifier = Modifier.height(48.dp).testTag("auction_naming_${team.id}"),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (needsAuction) BroadcastAmber else BroadcastSurfaceElevated,
                                        contentColor = if (needsAuction) BroadcastBg else TextPrimary
                                    )
                                ) {
                                    Text(if (needsAuction) "Auction" else "Renew", maxLines = 1)
                                }
                            }
                            if (auctionTeamId == team.id && auctionBids.isNotEmpty()) {
                                HorizontalDivider(color = BroadcastBorder)
                                auctionBids.forEach { bid ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(BroadcastBg)
                                            .padding(8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("Tier ${bid.tier}: ${bid.sponsorName}", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                                            Text("$${bid.annualRevenueMillions}M/yr • ${bid.yearsRemaining} yrs${if (bid.bankruptcyScandalRisk > 0) " • 20% Risk" else ""}", style = MaterialTheme.typography.labelSmall, color = if (bid.tier == 3) BroadcastRed else BroadcastSky)
                                        }
                                        Button(
                                            onClick = {
                                                onSignNamingRights(team.id, bid)
                                                auctionTeamId = null
                                            },
                                            modifier = Modifier.height(48.dp)
                                        ) {
                                            Text("Award")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
