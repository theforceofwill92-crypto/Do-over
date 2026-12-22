package com.example.ui.modals

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import com.example.data.WorldMarkets
import com.example.model.*
import com.example.ui.components.TeamLogo
import com.example.ui.theme.*

@Composable
fun OffseasonStep1To5Content(
    step: Int,
    league: LeagueState,
    onStep1MintRing: () -> Unit,
    onStep2Ballot: (String, Boolean) -> Unit,
    onCommitteeRulingHof: (String, Boolean) -> Unit = { _, _ -> },
    onConductJerseyCeremony: (String) -> Unit = {},
    onStep3Progression: () -> Unit,
    onHireCoach: (String, String) -> Unit,
    onSetInsurance: (String) -> Unit,
    onOpenTeamDetail: (Team) -> Unit,
    onOpenVenuesHub: () -> Unit = {},
    onFinishStep: (Int) -> Unit
) {
    val wiz = league.offseasonWizard
    when (step) {
        1 -> {
            val latestChamp = league.championsHistory.firstOrNull { it.year == league.year }
            val topScorer = league.players.filter { !it.bannedForLife }.maxByOrNull { it.currentPrimaryStat }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("CHAMPIONSHIP RING & SEASON AWARDS", style = MaterialTheme.typography.titleMedium, color = BroadcastAmber)
                if (latestChamp != null) {
                    Text(
                        text = "Champion: ${latestChamp.teamName} (${latestChamp.finalsScore}) • Finals MVP: ${latestChamp.mvpName}",
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextPrimary
                    )
                } else {
                    Text(
                        text = "No champion crowned this year (Lockout / canceled postseason).",
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextSecondary
                    )
                }
                if (topScorer != null) {
                    val abbr = league.teams.find { it.id == topScorer.teamId }?.abbreviation ?: "PRO"
                    Text(
                        text = "Stat Leader: ${topScorer.name} ($abbr) — ${topScorer.currentPrimaryStat}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = BroadcastEmerald
                    )
                }
                league.championshipRings.firstOrNull { it.year == league.year }?.let { ring ->
                    ChampionshipRingCard(ring = ring)
                }
                Button(
                    onClick = onStep1MintRing,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("wiz_step1_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = BroadcastAmber, contentColor = BroadcastBg)
                ) {
                    Text(if (wiz.ringMinted) "Ring Minted • Proceed to Ballot ->" else "Mint Ring & Lock Awards ->")
                }
            }
        }
        2 -> {
            var showCommitteeModal by remember { mutableStateOf(false) }
            var showJerseyModal by remember { mutableStateOf(false) }
            val eligibleRetirees = remember(league.retiredPlayers, league.hallOfFame, league.year) {
                com.example.engine.HallOfFameEngine.evaluateEligibleBallot(league)
            }
            val waitingCount = remember(league.retiredPlayers, league.hallOfFame, league.year) {
                com.example.engine.HallOfFameEngine.waitingPeriodCount(league)
            }
            val ceremonyOffers = remember(league.offseasonWizard.jerseyCeremonies, league.hallOfFame, league.retiredPlayers) {
                com.example.engine.JerseyRetirementEngine.buildCeremonyOffers(league)
            }
            val pendingCeremonies = ceremonyOffers.count { !it.completed }
            val candidates = league.players.filter { it.id in wiz.hofBallotCandidateIds }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("HALL OF FAME COMMITTEE BALLOT", style = MaterialTheme.typography.titleMedium, color = BroadcastAmber)
                Button(
                    onClick = { showCommitteeModal = true },
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("open_hof_committee_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = BroadcastAmber, contentColor = BroadcastBg)
                ) {
                    Text("🏛️ Open Class Reveal & Committee Ballot (${eligibleRetirees.size})")
                }
                if (ceremonyOffers.isNotEmpty()) {
                    OutlinedButton(
                        onClick = { showJerseyModal = true },
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("open_jersey_ceremony_btn"),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = if (pendingCeremonies > 0) BroadcastAmber else BroadcastEmerald)
                    ) {
                        Text(
                            if (pendingCeremonies > 0) "🎖️ Jersey Retirement Ceremony ($pendingCeremonies Ready)"
                            else "🎖️ Jersey Retirement Ceremonies (Complete ✓)"
                        )
                    }
                }
                if (eligibleRetirees.isEmpty() && candidates.isEmpty()) {
                    Text(
                        text = "No nominees eligible yet (3-year waiting period). $waitingCount retiree(s) waiting.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                } else if (eligibleRetirees.isEmpty()) {
                    candidates.forEach { p ->
                        val team = league.teams.find { it.id == p.teamId }
                        val isInducted = p.id in wiz.hofInductedIds
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(BroadcastBg)
                                .border(1.dp, if (isInducted) BroadcastEmerald else BroadcastBorder, RoundedCornerShape(10.dp))
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text("${p.name} (${team?.abbreviation ?: "PRO"} • ${p.position})", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text("Age ${p.age} • ${p.rating} OVR • ${p.seasonLogs.size + 1} yrs", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                FilterChip(
                                    selected = isInducted,
                                    onClick = { onStep2Ballot(p.id, true) },
                                    label = { Text("Induct") },
                                    modifier = Modifier.height(48.dp)
                                )
                                FilterChip(
                                    selected = p.id in wiz.hofDeferredIds,
                                    onClick = { onStep2Ballot(p.id, false) },
                                    label = { Text("Defer") },
                                    modifier = Modifier.height(48.dp)
                                )
                            }
                        }
                    }
                }
                Button(
                    onClick = { onFinishStep(2) },
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("wiz_step2_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = BroadcastEmerald, contentColor = BroadcastBg)
                ) {
                    Text("Certify Hall of Fame Class ->")
                }
            }
            if (showCommitteeModal) {
                HallOfFameVotingModal(
                    league = league,
                    onCommitteeRuling = onCommitteeRulingHof,
                    onCertifyClass = {
                        showCommitteeModal = false
                        onFinishStep(2)
                    },
                    onDismiss = { showCommitteeModal = false }
                )
            }
            if (showJerseyModal) {
                JerseyRetirementModal(
                    league = league,
                    offers = ceremonyOffers,
                    onRetireJersey = onConductJerseyCeremony,
                    onDismiss = { showJerseyModal = false }
                )
            }
        }
        3 -> {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("RETIREMENTS, AGE CURVES & STADIUM AGING", style = MaterialTheme.typography.titleMedium, color = BroadcastAmber)
                Text(
                    text = "Applies 19–23 growth, 24–29 peak, 30+ decline, retires aging veterans, replaces retirees with rookies, and ages stadium condition.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                if (wiz.progressionApplied) {
                    wiz.progressionNotes.forEach { note ->
                        Text("• $note", style = MaterialTheme.typography.bodyMedium, color = BroadcastEmerald)
                    }
                }
                Button(
                    onClick = { if (!wiz.progressionApplied) onStep3Progression() else onFinishStep(3) },
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("wiz_step3_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = BroadcastAmber, contentColor = BroadcastBg)
                ) {
                    Text(if (wiz.progressionApplied) "Continue to Coaching Carousel ->" else "Run Player Progression & Retirements")
                }
            }
        }
        4 -> {
            var selectedTeamId by remember(league.teams) {
                mutableStateOf(league.teams.minByOrNull { it.wins }?.id ?: league.teams.firstOrNull()?.id.orEmpty())
            }
            val targetTeam = league.teams.find { it.id == selectedTeamId }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("COACHING CAROUSEL", style = MaterialTheme.typography.titleMedium, color = BroadcastAmber)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    league.teams.sortedBy { it.wins }.take(10).forEach { t ->
                        FilterChip(
                            selected = t.id == selectedTeamId,
                            onClick = { selectedTeamId = t.id },
                            label = { Text("${t.abbreviation} (${t.wins}-${t.losses})") },
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }
                if (targetTeam != null) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TeamLogo(team = targetTeam, size = 32.dp)
                        Column {
                            Text("${targetTeam.city} ${targetTeam.name}", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text("Coach: ${targetTeam.headCoach.name} • ${targetTeam.headCoach.scheme}", style = MaterialTheme.typography.bodyMedium, color = BroadcastSky)
                        }
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SportsConfig.coachSchemes.forEach { scheme ->
                            FilterChip(
                                selected = targetTeam.headCoach.scheme == scheme,
                                onClick = { onHireCoach(targetTeam.id, scheme) },
                                label = { Text(scheme) },
                                modifier = Modifier.height(48.dp)
                            )
                        }
                    }
                }
                wiz.coachingChanges.take(3).forEach { note ->
                    Text("• $note", style = MaterialTheme.typography.bodyMedium, color = BroadcastEmerald)
                }
                Button(
                    onClick = { onFinishStep(4) },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BroadcastEmerald, contentColor = BroadcastBg)
                ) {
                    Text("Next: Stadiums & Insurance ->")
                }
            }
        }
        else -> {
            val agingClubs = league.teams.filter { it.stadiumAge > 25 || it.namingRights == null }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("STADIUMS, INSURANCE & NAMING RIGHTS", style = MaterialTheme.typography.titleMedium, color = BroadcastAmber)
                Text(
                    text = "Insurance: ${league.leagueInsurance.tier.uppercase()} ($${league.leagueInsurance.annualPremium.toInt()}M/yr)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = BroadcastSky
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("none" to "None ($0M)", "standard" to "Standard", "comprehensive" to "Comprehensive").forEach { (tier, label) ->
                        FilterChip(
                            selected = league.leagueInsurance.tier == tier,
                            onClick = { onSetInsurance(tier) },
                            label = { Text(label) },
                            modifier = Modifier.weight(1f).height(48.dp)
                        )
                    }
                }
                if (agingClubs.isNotEmpty()) {
                    Text("Venues Needing Upgrades / Naming Deals:", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    agingClubs.take(4).forEach { t ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(BroadcastBg)
                                .clickable { onOpenTeamDetail(t) }
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("${t.city} ${t.name} (Age ${t.stadiumAge} • Cond ${t.stadiumCondition}%)", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                            Text("Manage", style = MaterialTheme.typography.labelSmall, color = BroadcastAmber)
                        }
                    }
                }
                Button(
                    onClick = onOpenVenuesHub,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("wiz_step5_venues_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = BroadcastSky, contentColor = BroadcastBg)
                ) {
                    Text("Open Venues & Relocation Hub")
                }
                Button(
                    onClick = { onFinishStep(5) },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BroadcastEmerald, contentColor = BroadcastBg)
                ) {
                    Text("Next: Broadcast & Sponsor Auctions ->")
                }
            }
        }
    }
}

@Composable
fun OffseasonStep6To10Content(
    step: Int,
    league: LeagueState,
    onSignBroadcast: (BroadcastDeal) -> Unit,
    onSignSponsor: (SponsorDeal) -> Unit,
    onRefreshSponsors: () -> Unit,
    onOpenBroadcastHub: () -> Unit = {},
    onExtendCba: () -> Unit,
    onToggleLeagueRule: (String) -> Unit,
    onVoteSponsorRule: (PendingRuleVote, Boolean) -> Unit,
    onVoteCommitteeRule: (RuleProposal) -> Unit = {},
    onOpenMultiExpansionModal: () -> Unit,
    onOpenDivisionEditor: () -> Unit = {},
    onRunAutoRealign: () -> Unit,
    onSetPlayoffPreset: (String) -> Unit,
    onSetFinalsFormat: (String) -> Unit,
    onToggleSingleTable: () -> Unit,
    onToggleExpansionLotteryBan: () -> Unit,
    onFinishStep: (Int) -> Unit,
    onCompleteStep10: () -> Unit
) {
    when (step) {
        6 -> {
            val offers = league.availableSatiricalSponsors.ifEmpty { SportsConfig.sponsorCatalog }.take(3)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("BROADCAST & SPONSOR AUCTIONS", style = MaterialTheme.typography.titleMedium, color = BroadcastAmber)
                Text("TV Hype: ${league.tvHype}% • Sponsor Trust: ${league.sponsorTrust}%", style = MaterialTheme.typography.bodyMedium, color = BroadcastSky)
                Button(
                    onClick = onOpenBroadcastHub,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("open_broadcast_hub_step6_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = BroadcastAmber, contentColor = BroadcastBg)
                ) {
                    Text("Open 3-Tab Broadcast, Sponsor & Naming Hub")
                }
                SportsConfig.broadcastCatalog.take(3).forEach { deal ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(BroadcastBg)
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(deal.partnerName, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text("$${deal.annualValueMillions.toInt()}M/yr • Req ${deal.marketRequirement}% Hype", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                        Button(
                            onClick = { onSignBroadcast(deal) },
                            enabled = league.tvHype >= deal.marketRequirement,
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("Sign")
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Satirical Sponsors", style = MaterialTheme.typography.labelMedium, color = BroadcastSky)
                    TextButton(onClick = onRefreshSponsors, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) {
                        Text("Roll New Bids", color = BroadcastAmber)
                    }
                }
                offers.forEach { sp ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(BroadcastBg)
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${sp.brandName} (${sp.category.uppercase()})", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text("$${sp.annualValueMillions.toInt()}M/yr • Req ${sp.minSponsorTrust}%", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                        Button(
                            onClick = { onSignSponsor(sp) },
                            enabled = league.sponsorTrust >= sp.minSponsorTrust,
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("Sign")
                        }
                    }
                }
                Button(
                    onClick = { onFinishStep(6) },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BroadcastEmerald, contentColor = BroadcastBg)
                ) {
                    Text("Next: CBA & Rules Committee ->")
                }
            }
        }
        7 -> {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("CBA & RULES COMMITTEE", style = MaterialTheme.typography.titleMedium, color = BroadcastAmber)
                Text("CBA Years Left: ${league.cbaYearsLeft} • Union: ${league.unionHappiness}%", style = MaterialTheme.typography.bodyMedium, color = BroadcastSky)
                OutlinedButton(
                    onClick = onExtendCba,
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Extend CBA +3 Years (-$8M, +10% Union)")
                }
                league.pendingRuleVotes.forEach { vote ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(BroadcastBg)
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("${vote.sponsorBrandName}: ${vote.ruleId}", style = MaterialTheme.typography.bodyMedium, color = BroadcastAmber, modifier = Modifier.weight(1f))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Button(onClick = { onVoteSponsorRule(vote, true) }, modifier = Modifier.height(48.dp)) { Text("Pass") }
                            OutlinedButton(onClick = { onVoteSponsorRule(vote, false) }, modifier = Modifier.height(48.dp)) { Text("Reject") }
                        }
                    }
                }
                OffseasonStep7RulesVoting(
                    league = league,
                    onVoteCommitteeRule = onVoteCommitteeRule
                )
                SportsConfig.availableRules.take(4).forEach { rule ->
                    val enabled = rule.id in league.alignment.leagueRules
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(BroadcastBg)
                            .clickable { onToggleLeagueRule(rule.id) }
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(rule.name, style = MaterialTheme.typography.bodyMedium, color = TextPrimary, modifier = Modifier.weight(1f))
                        Switch(checked = enabled, onCheckedChange = { onToggleLeagueRule(rule.id) })
                    }
                }
                Button(
                    onClick = { onFinishStep(7) },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BroadcastEmerald, contentColor = BroadcastBg)
                ) {
                    Text("Next: 2–4 Team Expansion Draft ->")
                }
            }
        }
        8 -> {
            val openPool = league.openMarketPool.ifEmpty { WorldMarkets.refreshOpenMarketPool(league.teams) }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("EXPANSION DRAFT (10 OPEN GLOBAL MARKETS)", style = MaterialTheme.typography.titleMedium, color = BroadcastAmber)
                Text(
                    text = "Open Pool: ${openPool.joinToString(", ")}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = BroadcastSky
                )
                Button(
                    onClick = onOpenMultiExpansionModal,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BroadcastAmber, contentColor = BroadcastBg)
                ) {
                    Text("Open 2–4 Team Snake Expansion Draft & Badge Builder")
                }
                Button(
                    onClick = { onFinishStep(8) },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BroadcastEmerald, contentColor = BroadcastBg)
                ) {
                    Text("Next: Realignment & Playoff Format ->")
                }
            }
        }
        9 -> {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("REALIGNMENT & PLAYOFF STRUCTURE", style = MaterialTheme.typography.titleMedium, color = BroadcastAmber)
                Button(
                    onClick = onOpenDivisionEditor,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("open_division_editor_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = BroadcastSky, contentColor = BroadcastBg)
                ) {
                    Text("Customize Conferences, Divisions & Teams (1–4/Conf)")
                }
                OutlinedButton(
                    onClick = onRunAutoRealign,
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Run 2-Tier Geographic Auto-Realignment")
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(BroadcastBg)
                        .clickable { onToggleSingleTable() }
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Single-Table League Standings", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text("Recommended for Soccer leagues or unified tables.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    }
                    Switch(checked = league.alignment.singleTableStandings, onCheckedChange = { onToggleSingleTable() })
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("pennant_only" to "Division Winners", "wildcard" to "Wild Card", "expanded_14" to "14-Team").forEach { (id, label) ->
                        FilterChip(
                            selected = league.alignment.playoffPreset == id,
                            onClick = { onSetPlayoffPreset(id) },
                            label = { Text(label) },
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("superBowlNeutral" to "Single Final", "bestOf7" to "Best-of-7").forEach { (id, label) ->
                        FilterChip(
                            selected = league.alignment.finalsFormat == id,
                            onClick = { onSetFinalsFormat(id) },
                            label = { Text(label) },
                            modifier = Modifier.weight(1f).height(48.dp)
                        )
                    }
                }
                Button(
                    onClick = { onFinishStep(9) },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BroadcastEmerald, contentColor = BroadcastBg)
                ) {
                    Text("Next: Draft Lottery & Launch Season ->")
                }
            }
        }
        else -> {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("DRAFT LOTTERY, WONDERKIDS & SCHEDULE", style = MaterialTheme.typography.titleMedium, color = BroadcastAmber)
                Text(
                    text = "Go live on air for the ${league.year + 1} Draft Lottery Broadcast: inspect exact pre-draw odds, spin the bouncing ball drum, reveal #14 to #1 in reverse order, trigger pick protections & rollovers, and launch the season!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                OffseasonStep10ScoutingBoard(league = league)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(BroadcastBg)
                        .clickable { onToggleExpansionLotteryBan() }
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Expansion #1 Pick Lottery Ban", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text("Blocks brand-new expansion clubs from #1 Wonderkid.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    }
                    Switch(checked = league.alignment.expansionLotteryBan, onCheckedChange = { onToggleExpansionLotteryBan() })
                }
                Button(
                    onClick = onCompleteStep10,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("wiz_complete_step10_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = BroadcastEmerald, contentColor = BroadcastBg)
                ) {
                    Text("GO LIVE: ${league.year + 1} DRAFT LOTTERY BROADCAST", style = MaterialTheme.typography.titleSmall)
                }
            }
        }
    }
}
