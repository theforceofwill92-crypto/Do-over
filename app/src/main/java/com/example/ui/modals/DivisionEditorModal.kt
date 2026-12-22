package com.example.ui.modals

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.engine.AlignmentEngine
import com.example.engine.ContinentalExpansionEngine
import com.example.data.WorldMarkets
import com.example.model.Division
import com.example.model.LeagueState
import com.example.model.Team
import com.example.ui.components.TeamLogo
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DivisionEditorModal(
    league: LeagueState,
    onSaveAlignment: (
        conferences: List<String>,
        divisions: List<Division>,
        updatedTeams: List<Team>
    ) -> Unit,
    onCreateOverseasConference: ((String) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var confNames by remember(league.alignment.conferences) {
        mutableStateOf(league.alignment.conferences)
    }
    var divisions by remember(league.alignment.divisions) {
        mutableStateOf(
            league.alignment.divisions.ifEmpty {
                confNames.mapIndexed { i, c -> Division("div_$i", "$c Division", c, "NorthAmerica") }
            }
        )
    }
    var teamAssignments by remember(league.teams) {
        mutableStateOf(league.teams.associate { it.id to (it.conferenceId to it.divisionId) })
    }
    var activeTab by remember { mutableStateOf("DIVISIONS") } // "DIVISIONS" | "TEAMS"

    val workingTeams = remember(league.teams, teamAssignments) {
        league.teams.map { t ->
            val pair = teamAssignments[t.id]
            if (pair != null) t.copy(conferenceId = pair.first, divisionId = pair.second) else t
        }
    }
    val liveWarnings = remember(confNames, divisions, workingTeams) {
        AlignmentEngine.evaluateDivisionWarnings(confNames, divisions, workingTeams)
    }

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
                Column(modifier = Modifier.weight(1f)) {
                    Text("CONFERENCE & DIVISION EDITOR", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    Text(
                        text = "${confNames.size} Conferences • ${divisions.size} Divisions (1–4 per conf)",
                        style = MaterialTheme.typography.bodySmall,
                        color = BroadcastSky
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close Division Editor", tint = TextSecondary)
                }
            }

            val eligibleOverseas = remember(confNames, divisions, workingTeams) {
                ContinentalExpansionEngine.eligibleOverseasBlocs(confNames, divisions, workingTeams)
            }
            if (eligibleOverseas.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(BroadcastEmerald.copy(alpha = 0.12f))
                        .border(1.dp, BroadcastEmerald, RoundedCornerShape(10.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "WORLD CHAMPIONSHIP CONFERENCE BUILDER",
                        style = MaterialTheme.typography.labelSmall,
                        color = BroadcastEmerald
                    )
                    Text(
                        text = "Separate overseas clubs out of coastal North American divisions to launch Regional Playoffs → World Finals.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    eligibleOverseas.forEach { bloc ->
                        val count = workingTeams.count { it.continentBloc == bloc }
                        val label = WorldMarkets.continentLabel(bloc)
                        Button(
                            onClick = {
                                if (onCreateOverseasConference != null) {
                                    onCreateOverseasConference(bloc)
                                }
                                val built = ContinentalExpansionEngine.buildOverseasConferenceUpdate(
                                    conferences = confNames,
                                    divisions = divisions,
                                    teams = workingTeams,
                                    continentBloc = bloc
                                )
                                confNames = built.conferences
                                divisions = built.divisions
                                teamAssignments = built.teams.associate { it.id to (it.conferenceId to it.divisionId) }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("create_conf_$bloc"),
                            colors = ButtonDefaults.buttonColors(containerColor = BroadcastEmerald, contentColor = BroadcastBg)
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Create $label Conference ($count teams)")
                        }
                    }
                }
            }

            if (liveWarnings.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(BroadcastAmber.copy(alpha = 0.14f))
                        .border(1.dp, BroadcastAmber, RoundedCornerShape(10.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Warning, contentDescription = "Alignment Warning", tint = BroadcastAmber, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("REAL-TIME ALIGNMENT WARNINGS", style = MaterialTheme.typography.labelSmall, color = BroadcastAmber)
                    }
                    liveWarnings.forEach { w ->
                        Text("• $w", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = activeTab == "DIVISIONS",
                    onClick = { activeTab = "DIVISIONS" },
                    label = { Text("Conferences & Divisions") },
                    modifier = Modifier.weight(1f).height(48.dp)
                )
                FilterChip(
                    selected = activeTab == "TEAMS",
                    onClick = { activeTab = "TEAMS" },
                    label = { Text("Assign Teams (${league.teams.size})") },
                    modifier = Modifier.weight(1f).height(48.dp)
                )
            }

            if (activeTab == "DIVISIONS") {
                confNames.forEachIndexed { confIdx, confName ->
                    val confDivs = divisions.filter { it.conferenceId == confName }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(BroadcastBg)
                            .border(1.dp, BroadcastBorder, RoundedCornerShape(10.dp))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = confName,
                            onValueChange = { nextRaw ->
                                val nextName = nextRaw.ifBlank { "Conf ${confIdx + 1}" }
                                val oldName = confNames[confIdx]
                                if (nextName != oldName && nextName !in confNames) {
                                    confNames = confNames.toMutableList().also { it[confIdx] = nextName }
                                    divisions = divisions.map { d ->
                                        if (d.conferenceId == oldName) d.copy(conferenceId = nextName) else d
                                    }
                                    teamAssignments = teamAssignments.mapValues { (_, pair) ->
                                        if (pair.first == oldName) nextName to pair.second else pair
                                    }
                                }
                            },
                            label = { Text("Conference ${confIdx + 1} Name") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("conf_name_input_$confIdx")
                        )

                        confDivs.forEach { div ->
                            val count = workingTeams.count { it.divisionId == div.id }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                OutlinedTextField(
                                    value = div.name,
                                    onValueChange = { newDivName ->
                                        divisions = divisions.map { d ->
                                            if (d.id == div.id) d.copy(name = newDivName) else d
                                        }
                                    },
                                    label = { Text("Division ($count teams)") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = {
                                        if (confDivs.size > 1) {
                                            val fallback = confDivs.first { it.id != div.id }
                                            divisions = divisions.filterNot { it.id == div.id }
                                            teamAssignments = teamAssignments.mapValues { (_, pair) ->
                                                if (pair.second == div.id) confName to fallback.id else pair
                                            }
                                        }
                                    },
                                    enabled = confDivs.size > 1,
                                    modifier = Modifier.testTag("remove_div_${div.id}")
                                ) {
                                    Icon(
                                        Icons.Filled.Delete,
                                        contentDescription = "Remove ${div.name}",
                                        tint = if (confDivs.size > 1) BroadcastRed else TextMuted
                                    )
                                }
                            }
                        }

                        if (confDivs.size < 4) {
                            OutlinedButton(
                                onClick = {
                                    val newId = "div_${System.currentTimeMillis()}_${divisions.size}"
                                    val newDiv = Division(
                                        id = newId,
                                        name = "$confName Div ${confDivs.size + 1}",
                                        conferenceId = confName,
                                        continentBloc = "NorthAmerica"
                                    )
                                    divisions = divisions + newDiv
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("add_div_conf_$confIdx")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Add Division to $confName (${confDivs.size}/4)")
                            }
                        }
                    }
                }
            } else {
                workingTeams.forEach { t ->
                    var menuExpanded by remember(t.id) { mutableStateOf(false) }
                    val currentDiv = divisions.find { it.id == t.divisionId }
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(BroadcastBg)
                                .border(1.dp, BroadcastBorder, RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                TeamLogo(team = t, size = 30.dp)
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text("${t.city} ${t.name}", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                    Text(
                                        text = "${t.continentBloc} (${t.timeZoneBelt}) • ${currentDiv?.name ?: t.conferenceId}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                }
                            }
                            TextButton(
                                onClick = { menuExpanded = true },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) {
                                Text("Move ▾", color = BroadcastAmber)
                            }
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false }
                        ) {
                            divisions.forEach { div ->
                                DropdownMenuItem(
                                    text = { Text("${div.conferenceId} — ${div.name}") },
                                    onClick = {
                                        teamAssignments = teamAssignments + (t.id to (div.conferenceId to div.id))
                                        menuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            }

            Button(
                onClick = {
                    val cleanDivs = divisions.map { it.copy(name = it.name.trim().ifBlank { "Division" }) }
                    onSaveAlignment(confNames, cleanDivs, workingTeams)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("save_division_editor_btn"),
                colors = ButtonDefaults.buttonColors(containerColor = BroadcastEmerald, contentColor = BroadcastBg)
            ) {
                Text("Save Alignment (${confNames.size} Conf • ${divisions.size} Div)")
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
