package com.example.ui.modals

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.CityTemplate
import com.example.data.NamePools
import com.example.model.Team
import com.example.model.TeamBranding
import com.example.ui.components.TeamLogo
import com.example.ui.components.extractTeamMonogram
import com.example.ui.theme.*

private val brandColorPalette = listOf(
    0xFF1D4ED8L, 0xFFDC2626L, 0xFF047857L, 0xFF7C3AEDL,
    0xFFEA580CL, 0xFF0284C7L, 0xFF0F172AL, 0xFFF59E0BL,
    0xFFE11D48L, 0xFF0D9488L, 0xFFCA8A04L, 0xFFF8FAFC
)

private val badgeStyles = listOf(
    "shield" to "Shield",
    "circle" to "Circle",
    "hexagon" to "Hexagon",
    "diamond" to "Diamond"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeamRebrandEditor(
    team: Team,
    isRelocation: Boolean = false,
    onSave: (
        teamId: String,
        newCity: String,
        newName: String,
        newBranding: TeamBranding,
        relocateToTemplate: CityTemplate?
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var nameInput by remember(team.id) { mutableStateOf(team.name) }
    var cityInput by remember(team.id) { mutableStateOf(team.city) }
    var primaryColor by remember(team.id) { mutableLongStateOf(team.branding.primaryColor) }
    var secondaryColor by remember(team.id) { mutableLongStateOf(team.branding.secondaryColor) }
    var badgeStyle by remember(team.id) { mutableStateOf(team.branding.badgeStyle) }
    var selectedRelocation by remember(team.id) { mutableStateOf<CityTemplate?>(null) }

    val previewBranding = TeamBranding(primaryColor, secondaryColor, badgeStyle)
    val monogram = extractTeamMonogram(nameInput)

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
                Column {
                    Text(
                        text = if (isRelocation) "FRANCHISE RELOCATION & REBRAND" else "TEAM REBRAND EDITOR",
                        style = MaterialTheme.typography.labelMedium,
                        color = BroadcastAmber
                    )
                    Text(
                        text = "${cityInput.ifBlank { team.city }} ${nameInput.ifBlank { team.name }}",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close Rebrand Editor", tint = TextSecondary)
                }
            }

            // Live Preview Card
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(BroadcastSurfaceElevated)
                    .border(1.dp, BroadcastBorder, RoundedCornerShape(12.dp))
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                TeamLogo(
                    teamName = nameInput.ifBlank { team.name },
                    branding = previewBranding,
                    size = 72.dp
                )
                Column {
                    Text("LIVE BADGE PREVIEW", style = MaterialTheme.typography.labelMedium, color = BroadcastSky)
                    Text("Monogram: $monogram", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Text(
                        text = "Style: ${badgeStyle.replaceFirstChar { it.uppercase() }} • +5 Local Fan Sentiment",
                        style = MaterialTheme.typography.bodyMedium,
                        color = BroadcastEmerald
                    )
                }
            }

            if (isRelocation) {
                Text("DESTINATION MARKET", style = MaterialTheme.typography.labelMedium, color = BroadcastAmber)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NamePools.expansionPool.forEach { tpl ->
                        val selected = selectedRelocation?.city == tpl.city && selectedRelocation?.abbr == tpl.abbr
                        FilterChip(
                            selected = selected,
                            onClick = {
                                selectedRelocation = tpl
                                cityInput = tpl.city
                                nameInput = tpl.nickname
                                primaryColor = tpl.primaryColor
                                secondaryColor = tpl.secondaryColor
                                badgeStyle = tpl.badgeStyle
                            },
                            label = { Text("${tpl.city} (${tpl.continentBloc})") },
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }
            }

            OutlinedTextField(
                value = cityInput,
                onValueChange = { cityInput = it },
                label = { Text("City / Market") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = nameInput,
                onValueChange = { nameInput = it },
                label = { Text("Team Nickname (auto-generates $monogram monogram)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("rebrand_team_name_input")
            )

            Text("BADGE SHAPE", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                badgeStyles.forEach { (id, label) ->
                    FilterChip(
                        selected = badgeStyle == id,
                        onClick = { badgeStyle = id },
                        label = { Text(label) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    )
                }
            }

            Text("PRIMARY COLOR", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
            ColorSwatchRow(
                selectedColor = primaryColor,
                onSelect = { primaryColor = it }
            )

            Text("SECONDARY TRIM COLOR", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
            ColorSwatchRow(
                selectedColor = secondaryColor,
                onSelect = { secondaryColor = it }
            )

            Button(
                onClick = {
                    onSave(
                        team.id,
                        cityInput.trim().ifBlank { team.city },
                        nameInput.trim().ifBlank { team.name },
                        previewBranding,
                        selectedRelocation
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_rebrand_button"),
                colors = ButtonDefaults.buttonColors(containerColor = BroadcastEmerald, contentColor = BroadcastBg),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(
                    text = if (isRelocation) "RELOCATE & REBRAND (+5 FANS)" else "APPLY REBRAND (+5 FANS)",
                    style = MaterialTheme.typography.titleMedium
                )
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun ColorSwatchRow(
    selectedColor: Long,
    onSelect: (Long) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        brandColorPalette.forEach { hex ->
            val selected = selectedColor == hex
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color(hex))
                    .border(
                        width = if (selected) 3.dp else 1.dp,
                        color = if (selected) BroadcastAmber else BroadcastBorder,
                        shape = CircleShape
                    )
                    .clickable { onSelect(hex) }
            )
        }
    }
}
