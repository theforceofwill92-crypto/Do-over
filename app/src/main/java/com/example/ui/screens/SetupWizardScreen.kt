package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.SportsConfig
import com.example.ui.theme.*

private val sampleCommishNames = listOf(
    "Alex Vance", "Jordan Sterling", "Elena Vasquez", "Marcus Thorne",
    "Claire Donovan", "Devon Brooks", "Nadia Okafor", "Arthur Pendelton"
)

private val sampleLeagueNames = listOf(
    "Premier Pro League", "Apex Championship Series", "Continental Pro Association",
    "United Pro Federation", "Global Crown League", "Metropolitan Athletic League"
)

@Composable
fun SetupWizardScreen(
    legacyCount: Int,
    onOpenLegacyArchive: () -> Unit,
    onLaunchDynasty: (
        commishName: String,
        leagueName: String,
        sport: String,
        makeup: String,
        eraId: String,
        archetype: String,
        startCash: Double,
        salaryCap: Double,
        revenueSharingRate: Int,
        teamCount: Int,
        simPace: String
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    var commishName by remember { mutableStateOf("Alex Vance") }
    var leagueName by remember { mutableStateOf("Premier Pro League") }
    var selectedSport by remember { mutableStateOf("football") }
    var selectedMakeup by remember { mutableStateOf("men") }
    var selectedEra by remember { mutableStateOf("modern_streaming") }
    var selectedArchetype by remember { mutableStateOf("mogul") }
    val activeEraMeta = SportsConfig.eras.find { it.id == selectedEra } ?: SportsConfig.eras[2]
    var startCash by remember(selectedEra) { mutableDoubleStateOf(activeEraMeta.startCash) }
    var salaryCap by remember(selectedEra) { mutableDoubleStateOf(activeEraMeta.salaryCap) }
    var revenueSharingRate by remember { mutableIntStateOf(20) }
    var teamCount by remember(selectedEra) { mutableIntStateOf(activeEraMeta.teamCount) }
    var simPace by remember { mutableStateOf("balanced") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(BroadcastBg)
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
    ) {
        // Hero Broadcast War Room Banner
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_broadcast_desk_1797503265599),
                contentDescription = "Broadcast War Room",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Black.copy(alpha = 0.25f), BroadcastBg)
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .statusBarsPadding()
                    .padding(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(BroadcastAmber)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "COMMISSIONER SIMULATOR",
                        style = MaterialTheme.typography.labelSmall,
                        color = BroadcastBg
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "TAKE THE GAVEL",
                    style = MaterialTheme.typography.displaySmall,
                    color = TextPrimary
                )
                Text(
                    text = "Manage owners, TV networks, labor lockouts, and crises across any sport.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            OutlinedButton(
                onClick = onOpenLegacyArchive,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("hall_of_commissioners_btn"),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = BroadcastAmber)
            ) {
                Icon(Icons.Filled.EmojiEvents, contentDescription = "Hall of Commissioners", modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    if (legacyCount > 0) "Hall of Commissioners ($legacyCount Plaques)" else "Hall of Commissioners"
                )
            }

            // Identity Inputs with Randomizer Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = commishName,
                    onValueChange = { commishName = it },
                    label = { Text("Commissioner Name") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("commissioner_name_input")
                )
                FilledTonalIconButton(
                    onClick = {
                        commishName = sampleCommishNames.filter { it != commishName }.random()
                    },
                    modifier = Modifier
                        .size(52.dp)
                        .testTag("randomize_commish_name_btn")
                ) {
                    Icon(Icons.Filled.Casino, contentDescription = "Randomize Commissioner Name", tint = BroadcastAmber)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = leagueName,
                    onValueChange = { leagueName = it },
                    label = { Text("League Name") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("league_name_input")
                )
                FilledTonalIconButton(
                    onClick = {
                        leagueName = sampleLeagueNames.filter { it != leagueName }.random()
                    },
                    modifier = Modifier
                        .size(52.dp)
                        .testTag("randomize_league_name_btn")
                ) {
                    Icon(Icons.Filled.Casino, contentDescription = "Randomize League Name", tint = BroadcastAmber)
                }
            }

            // Sport Selection
            SectionLabel("STARTING SPORT")
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val sportList = SportsConfig.sports.values.toList()
                for (row in sportList.chunked(2)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { sp ->
                            val selected = selectedSport == sp.id
                            val statCols = sp.statHeaders.joinToString("/")
                            SelectableTile(
                                title = sp.displayName,
                                subtitle = "${sp.gamesPerTeam} Games • $statCols\nDefault: ${sp.defaultPlayoffPreset.replace("_", " ").uppercase()}",
                                selected = selected,
                                onClick = { selectedSport = sp.id },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Player Makeup
            SectionLabel("ROSTER MAKEUP")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("men" to "Men's", "women" to "Women's", "mixed" to "Mixed Co-Ed").forEach { (id, label) ->
                    SelectableTile(
                        title = label,
                        subtitle = null,
                        selected = selectedMakeup == id,
                        onClick = { selectedMakeup = id },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Era Selection
            SectionLabel("STARTING ERA")
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SportsConfig.eras.forEach { era ->
                    SelectableTile(
                        title = "${era.title} (${era.startYear})",
                        subtitle = "${era.teamCount} Teams • Cap $${era.salaryCap.toInt()}M — ${era.subtitle}",
                        selected = selectedEra == era.id,
                        onClick = { selectedEra = era.id },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Commissioner Archetype
            SectionLabel("COMMISSIONER ARCHETYPE")
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SportsConfig.archetypes.forEach { arch ->
                    SelectableTile(
                        title = "${arch.title} — ${arch.subtitle}",
                        subtitle = arch.bonusDescription,
                        selected = selectedArchetype == arch.id,
                        onClick = { selectedArchetype = arch.id },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Initial League Financial Parameters
            com.example.ui.components.SetupFinancialsPanel(
                startCash = startCash,
                onStartCashChange = { startCash = it },
                salaryCap = salaryCap,
                onSalaryCapChange = { salaryCap = it },
                revenueSharingRate = revenueSharingRate,
                onRevenueSharingChange = { revenueSharingRate = it },
                teamCount = teamCount,
                onTeamCountChange = { teamCount = it }
            )

            // Simulation Pace & Crisis Frequency
            com.example.ui.components.SimPaceSelector(
                selectedPace = simPace,
                onSelectPace = { simPace = it }
            )

            Spacer(Modifier.height(6.dp))
            Button(
                onClick = {
                    onLaunchDynasty(
                        commishName,
                        leagueName,
                        selectedSport,
                        selectedMakeup,
                        selectedEra,
                        selectedArchetype,
                        startCash,
                        salaryCap,
                        revenueSharingRate,
                        teamCount,
                        simPace
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("launch_dynasty_button"),
                colors = ButtonDefaults.buttonColors(containerColor = BroadcastAmber, contentColor = BroadcastBg),
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("LAUNCH LEAGUE DYNASTY", style = MaterialTheme.typography.titleLarge)
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = BroadcastAmber
    )
}

@Composable
private fun SelectableTile(
    title: String,
    subtitle: String?,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val borderColor = if (selected) BroadcastAmber else BroadcastBorder
    val bgColor = if (selected) BroadcastAmberContainer.copy(alpha = 0.45f) else BroadcastSurface
    Column(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(bgColor)
            .border(if (selected) 1.5.dp else 1.dp, borderColor, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = if (selected) BroadcastAmber else TextPrimary
        )
        if (subtitle != null) {
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }
    }
}
