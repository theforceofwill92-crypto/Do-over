package com.example.ui.modals

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.InfractionsData
import com.example.model.LeagueState
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DisciplineDeskModal(
    league: LeagueState,
    onRuleCase: (caseId: String, rulingId: String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val openCases = league.disciplineCases.filter { !it.resolved }
    val resolvedCases = league.disciplineCases.filter { it.resolved }.take(4)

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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Gavel, contentDescription = "Discipline Desk", tint = BroadcastAmber)
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text("DISCIPLINE DESK", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        Text(
                            text = "${openCases.size} Pending Case${if (openCases.size == 1) "" else "s"} • Union ${league.unionHappiness}% • Sponsors ${league.sponsorTrust}%",
                            style = MaterialTheme.typography.bodySmall,
                            color = BroadcastSky
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close Discipline Desk", tint = TextSecondary)
                }
            }

            if (openCases.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(BroadcastBg)
                        .border(1.dp, BroadcastBorder, RoundedCornerShape(10.dp))
                        .padding(16.dp)
                ) {
                    Text(
                        text = "Docket clear! Simulate a week to receive new player conduct and officiating infractions.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            } else {
                openCases.forEach { dCase ->
                    val sevColor = when (dCase.severity) {
                        "MAJOR" -> BroadcastRed
                        "STANDARD" -> BroadcastAmber
                        else -> BroadcastSky
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(BroadcastSurfaceElevated)
                            .border(1.dp, sevColor.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "WK ${dCase.week} • ${dCase.infractionType.uppercase()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = sevColor
                            )
                            Text(
                                text = "${dCase.teamAbbr} • ${dCase.position}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                        Text(dCase.playerName, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text(dCase.summary, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            InfractionsData.rulingOptions.forEach { opt ->
                                val tint = when (opt.id) {
                                    "fine_only" -> BroadcastEmerald
                                    "heavy_hammer" -> BroadcastRed
                                    else -> BroadcastAmber
                                }
                                OutlinedButton(
                                    onClick = { onRuleCase(dCase.id, opt.id) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("ruling_${opt.id}"),
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = tint)
                                ) {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        Text(opt.label, style = MaterialTheme.typography.titleSmall, color = tint)
                                        Text(opt.subtitle, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (resolvedCases.isNotEmpty()) {
                Text("RECENT RULINGS", style = MaterialTheme.typography.labelMedium, color = TextMuted)
                resolvedCases.forEach { r ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(BroadcastBg)
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("${r.playerName} (${r.infractionType})", style = MaterialTheme.typography.bodySmall, color = TextSecondary, modifier = Modifier.weight(1f))
                        Text(r.rulingLabel ?: "Closed", style = MaterialTheme.typography.labelSmall, color = BroadcastEmerald)
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}
