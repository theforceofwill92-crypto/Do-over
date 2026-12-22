package com.example.ui.modals

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.engine.HallOfFameEngine
import com.example.engine.HofBallotCandidate
import com.example.model.LeagueState
import com.example.model.SportsConfig
import com.example.ui.components.TeamLogo
import com.example.ui.theme.*
import java.util.Locale

private val BallotBarEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

/**
 * Sleek Hall of Fame Class Reveal & Committee Ballot modal launched in Step 2
 * of the Offseason Wizard. Shows animated vote-percentage bars toward the 75%
 * Induction Line, Rival League / PED controversial flags, and Executive
 * Committee tie-breaker rulings.
 */
@Composable
fun HallOfFameVotingModal(
    league: LeagueState,
    onCommitteeRuling: (playerId: String, endorse: Boolean) -> Unit,
    onCertifyClass: () -> Unit,
    onDismiss: () -> Unit
) {
    val candidates = remember(league.retiredPlayers, league.hallOfFame, league.year) {
        HallOfFameEngine.evaluateEligibleBallot(league)
    }
    val waitingCount = remember(league.retiredPlayers, league.hallOfFame, league.year) {
        HallOfFameEngine.waitingPeriodCount(league)
    }
    val decisions = league.offseasonWizard.hofCommitteeDecisions
    val sportMeta = SportsConfig.sports[league.sport] ?: SportsConfig.sports.getValue("football")

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.90f)
                .padding(horizontal = 12.dp, vertical = 20.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(BroadcastSurface)
                .border(1.5.dp, BroadcastAmber.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
                .testTag("hof_voting_modal")
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(BroadcastSurfaceElevated)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.AccountBalance, contentDescription = "Hall of Fame Committee", tint = BroadcastAmber)
                    Column {
                        Text(
                            text = "HALL OF FAME CLASS REVEAL",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = BroadcastAmber
                        )
                        Text(
                            text = "Class of ${league.year + 1} • 3-Yr Waiting Period • 75% to Induct",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }
                IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_hof_modal_button")) {
                    Icon(Icons.Filled.Close, contentDescription = "Close Hall of Fame Ballot", tint = TextSecondary)
                }
            }

            // Scrollable Nominees
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (candidates.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(BroadcastBg)
                            .border(1.dp, BroadcastBorder, RoundedCornerShape(12.dp))
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "NO ELIGIBLE WRITERS' BALLOT NOMINEES YET",
                            style = MaterialTheme.typography.titleSmall,
                            color = BroadcastAmber
                        )
                        Text(
                            text = "Retired players enter the ballot 3 full seasons after retirement (lifetime-banned players excluded). $waitingCount retiree(s) are currently inside the 3-year waiting window.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                } else {
                    candidates.forEach { c ->
                        HofCandidateCard(
                            candidate = c,
                            league = league,
                            statLabel = sportMeta.leaderLabel1,
                            committeeDecision = decisions[c.record.playerId],
                            onCommitteeRuling = onCommitteeRuling
                        )
                    }
                }
            }

            // Sticky Footer
            Surface(color = BroadcastSurfaceElevated, tonalElevation = 4.dp, modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = onCertifyClass,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp)
                        .height(50.dp)
                        .testTag("certify_hof_class_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = BroadcastEmerald, contentColor = BroadcastBg)
                ) {
                    Icon(Icons.Filled.MilitaryTech, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Certify Hall of Fame Class & Reveal →", style = MaterialTheme.typography.titleSmall)
                }
            }
        }
    }
}

@Composable
private fun HofCandidateCard(
    candidate: HofBallotCandidate,
    league: LeagueState,
    statLabel: String,
    committeeDecision: String?,
    onCommitteeRuling: (playerId: String, endorse: Boolean) -> Unit
) {
    val r = candidate.record
    val team = league.teams.find { it.id == r.primaryTeamId || it.abbreviation == r.primaryTeamAbbr }
    val isInducted = candidate.autoInducted && committeeDecision != "UPHELD" || committeeDecision == "ENDORSED"
    val borderColor = when {
        isInducted -> BroadcastEmerald
        candidate.isFlaggedPed -> BroadcastRed.copy(alpha = 0.75f)
        candidate.isFlaggedRival || candidate.isBorderline -> BroadcastAmber.copy(alpha = 0.8f)
        else -> BroadcastBorder
    }

    var targetProgress by remember(r.playerId) { mutableFloatStateOf(0f) }
    LaunchedEffect(candidate.votePercent) {
        targetProgress = (candidate.votePercent / 100.0).toFloat().coerceIn(0f, 1f)
    }
    val animatedPct by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(durationMillis = 850, easing = BallotBarEasing),
        label = "hof_vote_bar_${r.playerId}"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(BroadcastBg)
            .border(1.2.dp, borderColor, RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (team != null) {
                TeamLogo(team = team, size = 40.dp)
            } else {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(BroadcastSurfaceElevated),
                    contentAlignment = Alignment.Center
                ) {
                    Text(r.primaryTeamAbbr, style = MaterialTheme.typography.labelSmall, color = BroadcastAmber)
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${r.name} (${r.position})",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary
                )
                Text(
                    text = "${r.primaryTeamAbbr} • ${r.draftYear}–${r.retiredYear} • Ballot Yr ${r.yearsOnBallot + 1}/10",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }
            Text(
                text = String.format(Locale.US, "%.1f%%", candidate.votePercent),
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold),
                color = if (candidate.votePercent >= 75.0) BroadcastEmerald else if (candidate.isBorderline) BroadcastAmber else TextSecondary
            )
        }

        // Career totals line
        Text(
            text = "${r.mvps} MVP • ${r.championships} Rings • ${r.allStarNods} All-Star • ${r.potwAwards} POTW • ${r.careerPrimaryStat} $statLabel",
            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
            color = BroadcastSky
        )

        // Flag chips
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            if (isInducted) {
                HofChip(label = "INDUCTED ✓", tint = BroadcastEmerald)
            }
            if (candidate.isBorderline && !isInducted) {
                HofChip(label = "BORDERLINE", tint = BroadcastAmber)
            }
            if (candidate.isFlaggedRival) {
                HofChip(label = "RIVAL LEAGUE ERA", tint = BroadcastAmber)
            }
            if (candidate.isFlaggedPed) {
                HofChip(label = "PED / TAINT FLAG", tint = BroadcastRed)
            }
        }

        // Animated progress bar with 75% Induction Line marker
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(BroadcastSurfaceElevated)
            ) {
                val fillColor = when {
                    isInducted -> BroadcastEmerald
                    candidate.votePercent >= 75.0 -> BroadcastEmerald
                    candidate.isBorderline -> BroadcastAmber
                    else -> BroadcastSky
                }
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(animatedPct)
                        .clip(RoundedCornerShape(7.dp))
                        .background(fillColor)
                )
                // 75% Induction Line
                Box(
                    modifier = Modifier
                        .offset(x = maxWidth * 0.75f)
                        .width(2.dp)
                        .fillMaxHeight()
                        .background(TextPrimary)
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Score: ${candidate.ballotScore} pts", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                Text("75.0% Induction Line", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            }
        }

        // Commissioner Committee Tie-Breaker / Ruling
        if (candidate.needsCommitteeRuling) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(BroadcastSurfaceElevated)
                    .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(
                        if (candidate.isFlaggedPed) Icons.Filled.Warning else Icons.Filled.Gavel,
                        contentDescription = "Committee Ruling",
                        tint = BroadcastAmber,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "EXECUTIVE COMMITTEE RULING",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = BroadcastAmber
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { onCommitteeRuling(r.playerId, true) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("hof_endorse_${r.playerId}"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (committeeDecision == "ENDORSED") BroadcastEmerald else BroadcastSurface,
                            contentColor = if (committeeDecision == "ENDORSED") BroadcastBg else BroadcastEmerald
                        ),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Endorse Induction", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1)
                            Text("+8 Union • -6 Fans", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                        }
                    }
                    OutlinedButton(
                        onClick = { onCommitteeRuling(r.playerId, false) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("hof_uphold_${r.playerId}"),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (committeeDecision == "UPHELD") BroadcastSky.copy(alpha = 0.2f) else Color.Transparent,
                            contentColor = BroadcastSky
                        ),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Uphold Standards", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1)
                            Text("+8 Spon • +6 Fan • -6 Uni", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HofChip(label: String, tint: Color) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(5.dp))
            .background(tint.copy(alpha = 0.16f))
            .padding(horizontal = 6.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        if (label.startsWith("INDUCTED")) {
            Icon(Icons.Filled.CheckCircle, contentDescription = label, tint = tint, modifier = Modifier.size(12.dp))
        }
        Text(label, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = tint)
    }
}
