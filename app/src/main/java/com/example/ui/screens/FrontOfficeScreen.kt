package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import com.example.data.NamePools
import com.example.model.BroadcastDeal
import com.example.model.LeagueState
import com.example.model.SponsorDeal
import com.example.model.SportsConfig
import com.example.ui.theme.*

@Composable
fun FrontOfficeScreen(
    league: LeagueState,
    onSignBroadcast: (BroadcastDeal) -> Unit,
    onSignSponsor: (SponsorDeal) -> Unit,
    onRefreshSatiricalSponsors: () -> Unit,
    onSetInsurance: (String) -> Unit,
    onSetRevenueSharing: (Int) -> Unit,
    onToggleLeagueRule: (String) -> Unit,
    onToggleConferenceRule: (String, String) -> Unit,
    onSetPlayoffPreset: (String) -> Unit,
    onSetFinalsFormat: (String) -> Unit,
    onSetWorldChampionshipFormat: (String) -> Unit,
    onToggleExpansionLotteryBan: () -> Unit,
    onExtendCba: () -> Unit,
    onOpenCbaSummit: () -> Unit,
    onExpandLeague: (String) -> Unit,
    onOpenDualMarketModal: () -> Unit,
    onOpenMultiExpansionModal: () -> Unit,
    onOpenMergerModal: () -> Unit,
    onRunAutoRealign: () -> Unit,
    onRetireDynasty: () -> Unit,
    onOpenDevDrawer: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var section by remember { mutableStateOf("MEDIA") } // "MEDIA" | "LABOR" | "RULES"

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(BroadcastBg),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("MEDIA" to "Media & Sponsors", "LABOR" to "CBA & Insurance", "RULES" to "Rules & Expansion").forEach { (id, label) ->
                        FilterChip(
                            selected = section == id,
                            onClick = { section = id },
                            label = { Text(label) },
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }
                Spacer(Modifier.width(6.dp))
                OutlinedButton(
                    onClick = onOpenDevDrawer,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("dev_tools_button"),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TextSecondary)
                ) {
                    Text("🛠️ Dev", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        when (section) {
            "MEDIA" -> {
                item {
                    Text("3-PACKAGE BROADCASTS (TV Hype: ${league.tvHype}%)", style = MaterialTheme.typography.labelMedium, color = BroadcastAmber)
                }
                items(SportsConfig.broadcastCatalog, key = { it.id }) { deal ->
                    val currentForSlot = when (deal.slot) {
                        "flagshipNetwork" -> league.broadcastDeals.flagshipNetwork
                        "cablePackage" -> league.broadcastDeals.cablePackage
                        "streamingExclusive" -> league.broadcastDeals.streamingExclusive
                        else -> league.broadcastDeals.pacificStreamingSlot
                    }
                    val isActive = currentForSlot?.id == deal.id
                    val meetsReq = league.tvHype >= deal.marketRequirement
                    val fanTag = if (deal.fanDelta >= 0) "+${deal.fanDelta}% Fans" else "${deal.fanDelta}% Fans"

                    DealCard(
                        title = "${deal.partnerName} (${deal.slot.replace("Network", "").replace("Package", "")})",
                        subtitle = "$${deal.annualValueMillions.toInt()}M/yr • ${deal.yearsRemaining} yrs • +${deal.hypeBonus}% Hype • $fanTag • Req ${deal.marketRequirement}%",
                        isActive = isActive,
                        enabled = meetsReq && !isActive,
                        actionLabel = if (isActive) "ACTIVE" else if (meetsReq) "SIGN" else "LOCKED",
                        onClick = { onSignBroadcast(deal) }
                    )
                }

                item {
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("4-SLOT SATIRICAL SPONSORS (Trust: ${league.sponsorTrust}%)", style = MaterialTheme.typography.labelMedium, color = BroadcastSky)
                        TextButton(onClick = onRefreshSatiricalSponsors, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) {
                            Text("Roll Bids", color = BroadcastAmber)
                        }
                    }
                }
                val sponsorOffers = league.availableSatiricalSponsors.ifEmpty { SportsConfig.sponsorCatalog }
                items(sponsorOffers, key = { it.id }) { sp ->
                    val activeDeal = when (sp.category) {
                        "apparel" -> league.leagueSponsors.apparel
                        "beverage" -> league.leagueSponsors.beverage
                        "tech" -> league.leagueSponsors.tech
                        else -> league.leagueSponsors.betting
                    }
                    val isActive = activeDeal?.id == sp.id
                    val meetsReq = league.sponsorTrust >= sp.minSponsorTrust
                    val riskNote = if (sp.scandalMultiplier > 1) " • 3x SCANDAL RISK" else ""
                    val demandNote = sp.ruleDemandId?.let { rid ->
                        val rName = SportsConfig.availableRules.find { it.id == rid }?.name ?: rid
                        " • Demands: $rName"
                    } ?: ""
                    val slashNote = if (isActive && activeDeal?.slashedByDemandFailure == true) " • 50% SLASHED" else ""
                    DealCard(
                        title = "${sp.brandName} (${sp.category.uppercase()})",
                        subtitle = "$${sp.annualValueMillions.toInt()}M/yr • Req ${sp.minSponsorTrust}%$riskNote$demandNote$slashNote",
                        isActive = isActive,
                        enabled = meetsReq && !isActive,
                        actionLabel = if (isActive) "ACTIVE" else if (meetsReq) "SIGN" else "LOCKED",
                        onClick = { onSignSponsor(sp) }
                    )
                }
            }

            "LABOR" -> {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(BroadcastSurface)
                            .border(1.dp, BroadcastBorder, RoundedCornerShape(12.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("CBA & LABOR DESK", style = MaterialTheme.typography.titleLarge, color = BroadcastAmber)
                        Text(
                            text = "CBA Years Left: ${league.cbaYearsLeft} • Union Happiness: ${league.unionHappiness}% • Lockout Stage: ${league.lockoutState.stage}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary
                        )
                        Button(
                            onClick = onExtendCba,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("extend_cba_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = BroadcastEmerald, contentColor = BroadcastBg)
                        ) {
                            Text("Negotiate +3 Yr CBA Extension (-$8M)", style = MaterialTheme.typography.titleMedium)
                        }
                        OutlinedButton(
                            onClick = onOpenCbaSummit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("open_cba_summit_button"),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = BroadcastSky)
                        ) {
                            Text("Open 4-Clause CBA Bargaining Summit", style = MaterialTheme.typography.titleMedium)
                        }
                        if (league.rivalLeague.isActive) {
                            OutlinedButton(
                                onClick = onOpenMergerModal,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("open_merger_modal_button"),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = BroadcastAmber)
                            ) {
                                Text("Propose Rival Merger (${league.rivalLeague.name})", style = MaterialTheme.typography.titleMedium)
                            }
                        }
                    }
                }

                item {
                    Text("LEAGUE INSURANCE COVERAGE (AUTO-REIMBURSES CLAIMS)", style = MaterialTheme.typography.labelMedium, color = BroadcastSky)
                }
                items(listOf("none" to "Uninsured ($0M/yr)", "standard" to "Standard ($8M/yr)", "comprehensive" to "Comprehensive ($20M/yr)")) { (tier, label) ->
                    val selected = league.leagueInsurance.tier == tier
                    val effectiveCost = SportsConfig.insurancePremiumForTier(tier, league.leagueInsurance.rateHikeYears)
                    val covDesc = when (tier) {
                        "none" -> "0% reimbursement; no premium deducted."
                        "standard" -> "Reimburses 50% of covered claims (+40% 3-yr hike on claim)."
                        else -> "Reimburses 85% of covered claims (+40% 3-yr hike on claim)."
                    }
                    DealCard(
                        title = label,
                        subtitle = if (league.leagueInsurance.rateHikeYears > 0 && tier != "none") {
                            "3-Yr +40% Rate Hike (${league.leagueInsurance.rateHikeYears} yrs left): $${effectiveCost.toInt()}M/yr"
                        } else {
                            covDesc
                        },
                        isActive = selected,
                        enabled = !selected,
                        actionLabel = if (selected) "SELECTED" else "SELECT",
                        onClick = { onSetInsurance(tier) }
                    )
                }

                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(BroadcastSurface)
                            .border(1.dp, BroadcastBorder, RoundedCornerShape(12.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("REVENUE SHARING POOL (${league.revenueSharingRate}%)", style = MaterialTheme.typography.titleMedium, color = BroadcastEmerald)
                        Text("Redistributes national & metro TV pools to stabilize Small Market clubs.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(10, 20, 35, 50).forEach { pct ->
                                FilterChip(
                                    selected = league.revenueSharingRate == pct,
                                    onClick = { onSetRevenueSharing(pct) },
                                    label = { Text("$pct%") },
                                    modifier = Modifier.weight(1f).height(48.dp)
                                )
                            }
                        }
                    }
                }

                item {
                    val unlocked30 = league.seasonsCompleted >= 30
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(BroadcastSurface)
                            .border(1.dp, if (unlocked30) BroadcastAmber else BroadcastBorder, RoundedCornerShape(12.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (unlocked30) "30-SEASON GOLDEN GAVEL UNLOCKED" else "GOLDEN GAVEL RETIREMENT (${league.seasonsCompleted}/30 SEASONS)",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (unlocked30) BroadcastAmber else TextSecondary
                        )
                        Text(
                            text = if (unlocked30) {
                                "Your historic 30-season tenure qualifies for the full Successor Ceremony and Hall of Commissioners Legacy Plaque."
                            } else {
                                "Complete 30 seasons to unlock the official Retirement & Successor Ceremony (or step down early below)."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        if (unlocked30) {
                            Button(
                                onClick = onRetireDynasty,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("announce_retirement_button"),
                                colors = ButtonDefaults.buttonColors(containerColor = BroadcastAmber, contentColor = BroadcastBg)
                            ) {
                                Text("Announce Retirement & Choose Successor", style = MaterialTheme.typography.titleMedium)
                            }
                        } else {
                            OutlinedButton(
                                onClick = onRetireDynasty,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("retire_dynasty_button"),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = BroadcastAmber)
                            ) {
                                Text("Retire Early & Archive Commissioner Legacy")
                            }
                        }
                    }
                }
            }

            "RULES" -> {
                item {
                    Text("PLAYOFF BRACKET PRESET", style = MaterialTheme.typography.labelMedium, color = BroadcastAmber)
                }
                item {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            "pennant_only" to "Division Winners",
                            "wildcard" to "Standard Wild Card",
                            "expanded_14" to "Expanded 14-Team"
                        ).forEach { (id, label) ->
                            FilterChip(
                                selected = league.alignment.playoffPreset == id,
                                onClick = { onSetPlayoffPreset(id) },
                                label = { Text(label) },
                                modifier = Modifier.height(48.dp)
                            )
                        }
                    }
                }
                item {
                    Text("CHAMPIONSHIP FINALS MODE", style = MaterialTheme.typography.labelMedium, color = BroadcastSky)
                }
                item {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            "superBowlNeutral" to "Neutral Super Bowl (2-Wk Bye)",
                            "bestOf7" to "Best-of-7 (2-2-1-1-1)"
                        ).forEach { (id, label) ->
                            FilterChip(
                                selected = league.alignment.finalsFormat == id,
                                onClick = { onSetFinalsFormat(id) },
                                label = { Text(label) },
                                modifier = Modifier.height(48.dp)
                            )
                        }
                    }
                }
                item {
                    Text("WORLD CHAMPIONSHIP BRACKET", style = MaterialTheme.typography.labelMedium, color = BroadcastEmerald)
                }
                item {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            "neutralSuperBowl" to "World Super Bowl",
                            "split232" to "2-3-2 Best-of-7",
                            "finalFour" to "Host-City Final Four"
                        ).forEach { (id, label) ->
                            FilterChip(
                                selected = league.alignment.worldChampionshipFormat == id,
                                onClick = { onSetWorldChampionshipFormat(id) },
                                label = { Text(label) },
                                modifier = Modifier.height(48.dp)
                            )
                        }
                    }
                }

                item {
                    Text("LEAGUE-WIDE COMPETITION RULES", style = MaterialTheme.typography.labelMedium, color = BroadcastSky)
                }
                items(SportsConfig.availableRules, key = { it.id }) { rule ->
                    val enabled = rule.id in league.alignment.leagueRules
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(BroadcastSurface)
                            .border(1.dp, if (enabled) BroadcastEmerald else BroadcastBorder, RoundedCornerShape(10.dp))
                            .clickable { onToggleLeagueRule(rule.id) }
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(rule.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text(rule.description, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                        Switch(checked = enabled, onCheckedChange = { onToggleLeagueRule(rule.id) })
                    }
                }

                item {
                    Text("ASYMMETRIC CONFERENCE RULES", style = MaterialTheme.typography.labelMedium, color = BroadcastAmber)
                }
                items(league.alignment.conferences) { conf ->
                    val confRules = league.alignment.conferenceRules[conf].orEmpty()
                    val hasShootout = "overtime_shootout" in confRules
                    val hasDesignatedOffense = "designated_offense" in confRules
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(BroadcastSurface)
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("$conf Conference Home Rules", style = MaterialTheme.typography.titleMedium, color = BroadcastAmber)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Asymmetric Showcase OT", style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
                                Text("Breaks regulation ties at home venues.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            }
                            Switch(checked = hasShootout, onCheckedChange = { onToggleConferenceRule(conf, "overtime_shootout") })
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Designated Offense (+15% Scoring)", style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
                                Text("Applies when $conf club hosts.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            }
                            Switch(checked = hasDesignatedOffense, onCheckedChange = { onToggleConferenceRule(conf, "designated_offense") })
                        }
                    }
                }

                item {
                    Text("GEOGRAPHY & AUTO-REALIGNMENT", style = MaterialTheme.typography.labelMedium, color = BroadcastSky)
                }
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(BroadcastSurface)
                            .border(1.dp, BroadcastBorder, RoundedCornerShape(10.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Conferences: ${league.alignment.conferences.joinToString(" • ")}",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = "${league.alignment.divisions.size} Divisions • Overseas Clubs: ${league.teams.count { it.continentBloc != "NorthAmerica" }}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                        if (league.alignment.travelWarning != null) {
                            Text(
                                text = league.alignment.travelWarning,
                                style = MaterialTheme.typography.labelSmall,
                                color = BroadcastAmber
                            )
                        }
                        OutlinedButton(
                            onClick = onRunAutoRealign,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("auto_realign_button"),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = BroadcastSky)
                        ) {
                            Text("Run Auto-Realignment (2-Tier Geography)")
                        }
                    }
                }

                item {
                    Text("EXPANSION & LOTTERY", style = MaterialTheme.typography.labelMedium, color = BroadcastEmerald)
                }
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(BroadcastSurface)
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Expansion #1 Pick Lottery Ban", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text("Prevents brand-new teams from claiming #1 overall.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                        Switch(checked = league.alignment.expansionLotteryBan, onCheckedChange = { onToggleExpansionLotteryBan() })
                    }
                }
                item {
                    val agingCount = league.teams.count { it.stadiumAge > 25 }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(BroadcastSurface)
                            .border(1.dp, BroadcastBorder, RoundedCornerShape(10.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("DUAL-MARKET FRANCHISES & STADIUMS", style = MaterialTheme.typography.labelMedium, color = BroadcastAmber)
                        Text(
                            text = "Aging Venues (>25 yrs): $agingCount • Shared Co-Tenant Clubs: ${league.teams.count { it.sharedStadiumWithTeamId != null }}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (agingCount > 0) BroadcastAmber else TextSecondary
                        )
                        OutlinedButton(
                            onClick = onOpenDualMarketModal,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("open_dual_market_button"),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = BroadcastEmerald)
                        ) {
                            Text("Add 2nd Franchise to Big Market (Dual Market)")
                        }
                        OutlinedButton(
                            onClick = onOpenMultiExpansionModal,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("open_multi_expansion_button"),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = BroadcastSky)
                        ) {
                            Text("Simultaneous Multi-Team Expansion Draft (Protect ${league.expansionDraftConfig.protectionLimit})")
                        }
                    }
                }
                item {
                    var selectedExpCity by remember(league.alignment.promisedExpansionCity) {
                        mutableStateOf(league.alignment.promisedExpansionCity ?: NamePools.expansionPool.first().city)
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(BroadcastSurface)
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("SELECT EXPANSION MARKET", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            NamePools.expansionPool.forEach { tpl ->
                                FilterChip(
                                    selected = selectedExpCity == tpl.city,
                                    onClick = { selectedExpCity = tpl.city },
                                    label = { Text("${tpl.city} (${tpl.continentBloc.take(2)})") },
                                    modifier = Modifier.height(48.dp)
                                )
                            }
                        }
                        Button(
                            onClick = { onExpandLeague(selectedExpCity) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("expand_league_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = BroadcastEmerald, contentColor = BroadcastBg)
                        ) {
                            Text("Award Expansion Franchise to $selectedExpCity (+$35M)")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DealCard(
    title: String,
    subtitle: String,
    isActive: Boolean,
    enabled: Boolean,
    actionLabel: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(if (isActive) BroadcastEmeraldContainer.copy(alpha = 0.35f) else BroadcastSurface)
            .border(1.dp, if (isActive) BroadcastEmerald else BroadcastBorder, RoundedCornerShape(10.dp))
            .padding(12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        }
        Button(
            onClick = onClick,
            enabled = enabled,
            modifier = Modifier.height(48.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isActive) BroadcastEmerald else BroadcastAmber,
                contentColor = BroadcastBg
            )
        ) {
            Text(actionLabel, style = MaterialTheme.typography.labelSmall)
        }
    }
}
