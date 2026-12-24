package com.example.ui.modals

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.engine.FreeAgencyMarketEngine
import com.example.model.LeagueState
import com.example.ui.theme.*
import com.example.util.BroadcastCue
import com.example.util.BroadcastFeedback
import java.util.Locale

@Composable
fun FreeAgencyDeskModal(
    league: LeagueState,
    onSignFreeAgent: (playerId: String, teamId: String) -> Unit,
    onWaivePlayer: (playerId: String) -> Unit,
    onDismiss: () -> Unit
) {
    val view = LocalView.current
    var tab by remember { mutableStateOf("FA") } // "FA" | "CAP"
    var selectedTeamId by remember(league.teams) { mutableStateOf(league.teams.firstOrNull()?.id ?: "") }

    val capAlerts = remember(league.teams, league.players, league.salaryCap) {
        FreeAgencyMarketEngine.capOverview(league)
    }
    val overCount = capAlerts.count { it.status != "UNDER_CAP" }
    val selectedTeamCap = capAlerts.find { it.teamId == selectedTeamId }
    val sortedFas = remember(league.freeAgents) {
        league.freeAgents.sortedByDescending { it.rating }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .background(BroadcastBg)
                .safeDrawingPadding(),
            color = BroadcastBg
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(BroadcastSurface)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.AttachMoney, contentDescription = "Free Agency & Cap Desk", tint = BroadcastEmerald, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("FREE AGENCY & CAP DESK", style = MaterialTheme.typography.labelMedium, color = BroadcastEmerald)
                        }
                        Text(
                            text = "Cap \$${league.salaryCap.toInt()}M • ${sortedFas.size} FAs • $overCount Over Cap",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (overCount > 0) BroadcastAmber else TextSecondary
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_fa_desk_btn")) {
                        Icon(Icons.Filled.Close, contentDescription = "Close Free Agency Desk", tint = TextSecondary)
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = tab == "FA",
                        onClick = { tab = "FA" },
                        label = { Text("Free Agents (${sortedFas.size})") },
                        modifier = Modifier.weight(1f).height(48.dp).testTag("fa_tab_agents")
                    )
                    FilterChip(
                        selected = tab == "CAP",
                        onClick = { tab = "CAP" },
                        label = { Text(if (overCount > 0) "Cap Alerts ($overCount)" else "Team Payrolls") },
                        modifier = Modifier.weight(1f).height(48.dp).testTag("fa_tab_cap")
                    )
                }

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (tab == "FA") {
                        item {
                            Text("SIGN TO CLUB", style = MaterialTheme.typography.labelSmall, color = BroadcastSky)
                            Spacer(Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                league.teams.forEach { t ->
                                    val alert = capAlerts.find { it.teamId == t.id }
                                    FilterChip(
                                        selected = selectedTeamId == t.id,
                                        onClick = { selectedTeamId = t.id },
                                        label = {
                                            Text(
                                                text = if (alert != null && alert.status != "UNDER_CAP") "${t.abbreviation} !" else t.abbreviation,
                                                maxLines = 1
                                            )
                                        },
                                        modifier = Modifier.height(48.dp)
                                    )
                                }
                            }
                            selectedTeamCap?.let { tc ->
                                val spaceColor = if (tc.delta > 0) BroadcastRed else BroadcastEmerald
                                val spaceText = if (tc.delta > 0) {
                                    "OVER CAP by \$${String.format(Locale.US, "%.1f", tc.delta)}M (${tc.status.replace("_", " ")})"
                                } else {
                                    "Cap Space: \$${String.format(Locale.US, "%.1f", -tc.delta)}M remaining"
                                }
                                Text(
                                    text = "${tc.teamName} • Payroll \$${String.format(Locale.US, "%.1f", tc.payroll)}M • $spaceText",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = spaceColor,
                                    modifier = Modifier.padding(top = 6.dp)
                                )
                            }
                        }
                        if (sortedFas.isEmpty()) {
                            item {
                                Text("No free agents available right now.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            }
                        } else {
                            items(sortedFas, key = { it.id }) { fa ->
                                val wouldExceed = selectedTeamCap != null && (selectedTeamCap.payroll + fa.salaryMillions) > league.salaryCap
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(BroadcastSurface)
                                        .border(1.dp, BroadcastBorder, RoundedCornerShape(12.dp))
                                        .padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${fa.name} • ${fa.position}", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                        Text(
                                            text = "OVR ${fa.rating} • Age ${fa.age} • \$${fa.salaryMillions}M/yr" + if (wouldExceed) " • Tax Hit" else "",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (wouldExceed) BroadcastAmber else TextSecondary
                                        )
                                    }
                                    Button(
                                        onClick = {
                                            BroadcastFeedback.trigger(view, BroadcastCue.DRAFT_PICK, league.soundEffectsEnabled, league.hapticsEnabled)
                                            onSignFreeAgent(fa.id, selectedTeamId)
                                        },
                                        enabled = selectedTeamId.isNotBlank(),
                                        modifier = Modifier.height(48.dp).testTag("sign_fa_${fa.id}"),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (wouldExceed) BroadcastAmber else BroadcastEmerald,
                                            contentColor = BroadcastBg
                                        )
                                    ) {
                                        Text("Sign", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        }
                    } else {
                        items(capAlerts, key = { it.teamId }) { tc ->
                            val statusColor = when (tc.status) {
                                "SECOND_APRON" -> BroadcastRed
                                "LUXURY_TAX" -> BroadcastAmber
                                else -> BroadcastEmerald
                            }
                            val priciest = league.players
                                .filter { it.teamId == tc.teamId && !it.bannedForLife }
                                .maxByOrNull { it.salaryMillions }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(BroadcastSurface)
                                    .border(1.dp, if (tc.status != "UNDER_CAP") statusColor.copy(alpha = 0.7f) else BroadcastBorder, RoundedCornerShape(12.dp))
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        if (tc.status != "UNDER_CAP") {
                                            Icon(Icons.Filled.Warning, contentDescription = "Over salary cap", tint = statusColor, modifier = Modifier.size(16.dp))
                                        }
                                        Text(tc.teamName, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                    }
                                    Text(tc.status.replace("_", " "), style = MaterialTheme.typography.labelSmall, color = statusColor)
                                }
                                Text(
                                    text = "Payroll \$${String.format(Locale.US, "%.1f", tc.payroll)}M / \$${tc.salaryCap.toInt()}M (${if (tc.delta >= 0) "+" else ""}\$${String.format(Locale.US, "%.1f", tc.delta)}M)",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                                    color = statusColor
                                )
                                if (tc.status != "UNDER_CAP" && priciest != null) {
                                    OutlinedButton(
                                        onClick = {
                                            BroadcastFeedback.trigger(view, BroadcastCue.GAVEL, league.soundEffectsEnabled, league.hapticsEnabled)
                                            onWaivePlayer(priciest.id)
                                        },
                                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("waive_top_${tc.teamAbbr}"),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = BroadcastRed)
                                    ) {
                                        Text("Waive ${priciest.name} (\$${priciest.salaryMillions}M) for Relief", maxLines = 1)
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
