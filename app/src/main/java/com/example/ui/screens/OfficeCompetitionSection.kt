package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.engine.PostseasonEngine
import com.example.model.LeagueState
import com.example.model.SportsConfig
import com.example.ui.components.OfficiatingCard
import com.example.ui.theme.*

/**
 * Extracted Rules, Playoff Format, Geography & Expansion section for FrontOfficeScreen.
 */
internal fun LazyListScope.officeCompetitionSection(
    league: LeagueState,
    onUpgradeReplayTech: () -> Unit,
    onAdjustRefPay: (Boolean) -> Unit,
    onReprimandCrew: () -> Unit,
    onSetPlayoffPreset: (String) -> Unit,
    onSetFinalsFormat: (String) -> Unit,
    onSetWorldChampionshipFormat: (String) -> Unit,
    onToggleLeagueRule: (String) -> Unit,
    onToggleConferenceRule: (String, String) -> Unit,
    onRunAutoRealign: () -> Unit,
    onToggleExpansionLotteryBan: () -> Unit,
    onOpenMultiExpansionModal: () -> Unit,
    onOpenVenuesHub: () -> Unit
) {
    item {
        OfficiatingCard(
            officiating = league.officiating,
            onUpgradeReplayTech = onUpgradeReplayTech,
            onAdjustPay = onAdjustRefPay,
            onReprimandCrew = onReprimandCrew
        )
    }
    item {
        Text(
            text = "PLAYOFF BRACKET PRESET",
            style = MaterialTheme.typography.labelMedium,
            color = BroadcastAmber
        )
        Text(
            text = PostseasonEngine.playoffFormatSummary(league),
            style = MaterialTheme.typography.bodySmall,
            color = BroadcastSky
        )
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
                text = "${league.teams.size} Clubs • ${league.alignment.divisions.size} Divisions • Overseas: ${league.teams.count { it.continentBloc != "NorthAmerica" }}",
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
            Text("UNIFIED EXPANSION & STADIUM CO-TENANCY", style = MaterialTheme.typography.labelMedium, color = BroadcastAmber)
            Text(
                text = "Aging Venues (>25 yrs): $agingCount • Shared Co-Tenant Clubs: ${league.teams.count { it.sharedStadiumWithTeamId != null }}",
                style = MaterialTheme.typography.bodyMedium,
                color = if (agingCount > 0) BroadcastAmber else TextSecondary
            )
            Button(
                onClick = onOpenMultiExpansionModal,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("open_multi_expansion_button"),
                colors = ButtonDefaults.buttonColors(containerColor = BroadcastEmerald, contentColor = BroadcastBg)
            ) {
                Text("Expansion Command Center (Global + Dual-Market)")
            }
            Button(
                onClick = onOpenVenuesHub,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("open_venues_hub_button"),
                colors = ButtonDefaults.buttonColors(containerColor = BroadcastAmber, contentColor = BroadcastBg)
            ) {
                Text("Venues & Relocation Hub (Upgrades • Bids • Mayor)")
            }
        }
    }
}
