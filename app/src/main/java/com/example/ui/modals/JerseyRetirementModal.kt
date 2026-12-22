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
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.JerseyCeremonyOffer
import com.example.model.LeagueState
import com.example.model.Team
import com.example.ui.components.TeamLogo
import com.example.ui.theme.*

/**
 * Interactive Jersey Retirement Ceremony modal launched from Step 2 of the Offseason Wizard.
 * Displays the hanging arena banner styled in the team's primary/secondary colors.
 */
@Composable
fun JerseyRetirementModal(
    league: LeagueState,
    offers: List<JerseyCeremonyOffer>,
    onRetireJersey: (playerId: String) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.84f)
                .padding(horizontal = 14.dp, vertical = 22.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(BroadcastSurface)
                .border(1.5.dp, BroadcastAmber.copy(alpha = 0.75f), RoundedCornerShape(16.dp))
                .testTag("jersey_retirement_modal")
        ) {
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
                    Icon(Icons.Filled.MilitaryTech, contentDescription = "Jersey Retirement Ceremony", tint = BroadcastAmber)
                    Column {
                        Text(
                            text = "JERSEY RETIREMENT CEREMONY",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = BroadcastAmber
                        )
                        Text(
                            text = "Permanent Arena Rafters • +8 Fans • +10% Merch",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }
                IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_jersey_modal_button")) {
                    Icon(Icons.Filled.Close, contentDescription = "Close Ceremony Modal", tint = TextSecondary)
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (offers.isEmpty()) {
                    Text(
                        text = "No eligible franchise icons for jersey retirement this offseason. First-Ballot HoF legends (88%+) and 2× Champions/MVPs earn rafter honors.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                } else {
                    offers.forEach { offer ->
                        val team = league.teams.find { it.id == offer.teamId }
                        val primary = Color(team?.branding?.primaryColor ?: 0xFF1D4ED8)
                        val secondary = Color(team?.branding?.secondaryColor ?: 0xFFF59E0B)

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    Brush.verticalGradient(
                                        listOf(primary.copy(alpha = 0.28f), BroadcastBg)
                                    )
                                )
                                .border(1.5.dp, if (offer.completed) BroadcastEmerald else secondary, RoundedCornerShape(14.dp))
                                .padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (team != null) TeamLogo(team = team, size = 36.dp)
                                Column {
                                    Text(
                                        text = "${team?.city ?: ""} ${team?.name ?: offer.teamAbbr}",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = TextPrimary
                                    )
                                    Text(offer.reason, style = MaterialTheme.typography.labelSmall, color = BroadcastAmber)
                                }
                            }

                            // Hanging Arena Rafters Banner Preview
                            Column(
                                modifier = Modifier
                                    .width(126.dp)
                                    .clip(RoundedCornerShape(bottomStart = 18.dp, bottomEnd = 18.dp, topStart = 4.dp, topEnd = 4.dp))
                                    .background(primary)
                                    .border(2.5.dp, secondary, RoundedCornerShape(bottomStart = 18.dp, bottomEnd = 18.dp, topStart = 4.dp, topEnd = 4.dp))
                                    .padding(vertical = 12.dp, horizontal = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = offer.teamAbbr,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = secondary
                                )
                                Text(
                                    text = "#${offer.number}",
                                    fontSize = 36.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = JetBrainsMonoFamily,
                                    color = Color.White
                                )
                                Text(
                                    text = offer.playerName.substringAfterLast(" ").uppercase(),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = secondary,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1
                                )
                                Text(
                                    text = "RETIRED ${offer.yearToRetire}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                            }

                            Button(
                                onClick = { onRetireJersey(offer.playerId) },
                                enabled = !offer.completed,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("retire_jersey_btn_${offer.playerId}"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (offer.completed) BroadcastEmerald else BroadcastAmber,
                                    contentColor = BroadcastBg
                                )
                            ) {
                                Icon(Icons.Filled.Stars, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (offer.completed) "Banner Raised to the Rafters ✓" else "Raise #${offer.number} to the Rafters",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Reusable visual "Arena Rafters: Retired Numbers" banner strip rendered inside
 * a team's Franchise Dossier (TeamDetailModal) and Depth Chart (TeamDepthChartModal).
 */
@Composable
fun ArenaRaftersBannerStrip(
    team: Team,
    modifier: Modifier = Modifier
) {
    val primary = Color(team.branding.primaryColor)
    val secondary = Color(team.branding.secondaryColor)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(BroadcastSurfaceElevated)
            .border(1.dp, secondary.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
            .padding(10.dp)
            .testTag("arena_rafters_strip_${team.abbreviation.lowercase()}"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Filled.MilitaryTech, contentDescription = "Arena Rafters", tint = secondary, modifier = Modifier.size(16.dp))
                Text(
                    text = "ARENA RAFTERS: RETIRED NUMBERS",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = BroadcastAmber
                )
            }
            Text(
                text = "${team.retiredNumbers.size} Hung",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                color = TextSecondary
            )
        }

        if (team.retiredNumbers.isEmpty()) {
            Text(
                text = "No jersey numbers hanging in the rafters yet. First-Ballot HoF legends & 2× Champions/MVPs qualify.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                team.retiredNumbers.sortedBy { it.number }.forEach { entry ->
                    Column(
                        modifier = Modifier
                            .width(74.dp)
                            .clip(RoundedCornerShape(bottomStart = 12.dp, bottomEnd = 12.dp, topStart = 3.dp, topEnd = 3.dp))
                            .background(primary)
                            .border(1.5.dp, secondary, RoundedCornerShape(bottomStart = 12.dp, bottomEnd = 12.dp, topStart = 3.dp, topEnd = 3.dp))
                            .padding(vertical = 8.dp, horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "#${entry.number}",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = Color.White
                        )
                        Text(
                            text = entry.playerName.substringAfterLast(" ").uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = secondary,
                            maxLines = 1
                        )
                        Text(
                            text = entry.yearRetired.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                    }
                }
            }
        }
    }
}
