package com.example.ui.modals

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import com.example.data.WorldMarket
import com.example.data.WorldMarkets
import com.example.model.Team
import com.example.model.TeamBranding
import com.example.ui.components.COLOR_PALETTE_70
import com.example.ui.components.TeamLogo
import com.example.ui.components.extractTeamMonogram
import com.example.ui.theme.*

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
    openMarkets: List<String> = emptyList(),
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
    var marketFilter by remember { mutableStateOf("OPEN10") }

    val previewBranding = TeamBranding(primaryColor, secondaryColor, badgeStyle)
    val monogram = extractTeamMonogram(nameInput)
    val primaryLabel = COLOR_PALETTE_70.find { it.hex == primaryColor }?.name ?: "Custom"
    val secondaryLabel = COLOR_PALETTE_70.find { it.hex == secondaryColor }?.name ?: "Custom"
    val openWorldMarkets = remember(openMarkets) {
        openMarkets.mapNotNull { WorldMarkets.findByCity(it) }.ifEmpty { WorldMarkets.all132.take(10) }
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
                Column {
                    Text(
                        text = if (isRelocation) "FRANCHISE RELOCATION & REBRAND" else "TEAM REBRAND EDITOR (70 COLORS)",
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
                    Text("LIVE VECTOR BADGE PREVIEW", style = MaterialTheme.typography.labelMedium, color = BroadcastSky)
                    Text("Monogram: $monogram • ${badgeStyle.replaceFirstChar { it.uppercase() }}", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Text(
                        text = "$primaryLabel + $secondaryLabel • +5 Fan Sentiment",
                        style = MaterialTheme.typography.bodyMedium,
                        color = BroadcastEmerald
                    )
                }
            }

            if (isRelocation) {
                Text("DESTINATION MARKET (132 GLOBAL CITIES)", style = MaterialTheme.typography.labelMedium, color = BroadcastAmber)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "OPEN10" to "Open 10",
                        "NorthAmerica" to "North America",
                        "Europe" to "Europe",
                        "SouthAmerica" to "South America",
                        "AsiaOceania" to "Asia/Oceania"
                    ).forEach { (id, label) ->
                        FilterChip(
                            selected = marketFilter == id,
                            onClick = { marketFilter = id },
                            label = { Text(label) },
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }
                val marketsToShow = remember(marketFilter, openWorldMarkets) {
                    if (marketFilter == "OPEN10") {
                        openWorldMarkets
                    } else {
                        WorldMarkets.all132.filter { it.continentBloc == marketFilter }
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(marketsToShow, key = { "${it.city}_${it.country}" }) { wm ->
                        val selected = selectedRelocation?.city == wm.city
                        FilterChip(
                            selected = selected,
                            onClick = {
                                val tpl = wm.toCityTemplate()
                                selectedRelocation = tpl
                                cityInput = tpl.city
                                nameInput = tpl.nickname
                                primaryColor = tpl.primaryColor
                                secondaryColor = tpl.secondaryColor
                                badgeStyle = tpl.badgeStyle
                            },
                            label = { Text("${wm.city}, ${wm.country} (T${wm.marketTier})") },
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

            Text("PRIMARY COLOR (${COLOR_PALETTE_70.size} SWATCHES • $primaryLabel)", style = MaterialTheme.typography.labelMedium, color = BroadcastSky)
            Palette70SwatchRow(
                selectedColor = primaryColor,
                onSelect = { primaryColor = it }
            )

            Text("SECONDARY TRIM COLOR ($secondaryLabel)", style = MaterialTheme.typography.labelMedium, color = BroadcastSky)
            Palette70SwatchRow(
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
fun Palette70SwatchRow(
    selectedColor: Long,
    onSelect: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(COLOR_PALETTE_70, key = { "${it.name}_${it.hex}" }) { swatch ->
            val selected = selectedColor == swatch.hex
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(Color(swatch.hex))
                    .border(
                        width = if (selected) 3.dp else 1.dp,
                        color = if (selected) BroadcastAmber else BroadcastBorder,
                        shape = CircleShape
                    )
                    .clickable { onSelect(swatch.hex) }
            )
        }
    }
}
