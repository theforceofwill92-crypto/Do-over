package com.example.ui.modals

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.ChampionshipRing
import com.example.model.LeagueState
import com.example.model.ScheduledGame
import com.example.model.SportsConfig
import com.example.model.TeamBranding
import com.example.ui.components.TeamLogo
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BracketAndTrophyModal(
    league: LeagueState,
    onOpenBoxScore: (ScheduledGame) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var tab by remember { mutableStateOf("BRACKET") } // "BRACKET" | "RINGS" | "RECORDS"
    val sportMeta = SportsConfig.sports[league.sport] ?: SportsConfig.sports.getValue("football")
    val playoffGames = remember(league.schedule) {
        league.schedule.filter { it.isPlayoff }.sortedBy { it.week }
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
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = BroadcastAmber)
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text("PLAYOFF BRACKET & TROPHY CASE", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        Text(
                            text = "${sportMeta.championshipName} • ${league.championshipRings.size} Rings • ${league.hallOfFame.size} HOF",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close Bracket and Trophy Modal", tint = TextSecondary)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    "BRACKET" to "Bracket",
                    "RINGS" to "Rings & Trophy",
                    "RECORDS" to "Record Book"
                ).forEach { (id, label) ->
                    FilterChip(
                        selected = tab == id,
                        onClick = { tab = id },
                        label = { Text(label) },
                        modifier = Modifier.weight(1f).height(48.dp)
                    )
                }
            }

            when (tab) {
                "BRACKET" -> {
                    val hasOverseas = league.teams.map { it.continentBloc }.distinct().size > 1
                    val modeLabel = when {
                        hasOverseas -> "REGIONAL-TO-WORLD CHAMPIONSHIP"
                        league.alignment.finalsFormat == "bestOf7" -> "BEST-OF-7 SERIES FORMAT"
                        else -> "SINGLE-ELIMINATION NEUTRAL-SITE FINAL"
                    }
                    Surface(
                        color = BroadcastSky.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth().border(1.dp, BroadcastSky.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                    ) {
                        Text(
                            text = "MODE: $modeLabel • ${league.alignment.playoffPreset.replace("_", " ").uppercase()}",
                            style = MaterialTheme.typography.labelMedium,
                            color = BroadcastSky,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }

                    val latestRing = league.championshipRings.lastOrNull()
                    val latestChamp = league.championsHistory.lastOrNull()
                    if (latestChamp != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(BroadcastBg)
                                .border(1.dp, BroadcastAmber, RoundedCornerShape(12.dp))
                                .clickable { tab = "RINGS" }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (latestRing != null) {
                                ChampionshipRingBadge(ring = latestRing, size = 56.dp)
                            } else {
                                Icon(Icons.Filled.EmojiEvents, contentDescription = "Champion Crowned", tint = BroadcastAmber, modifier = Modifier.size(40.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("CHAMPION CROWNED • ${latestChamp.year}", style = MaterialTheme.typography.labelSmall, color = BroadcastEmerald)
                                Text("${latestChamp.teamName} (${latestChamp.teamAbbr})", style = MaterialTheme.typography.titleMedium, color = BroadcastAmber)
                                Text("Def. ${latestChamp.runnerUpAbbr} (${latestChamp.finalsScore}) • Tap to open Rings Vault", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                        }
                    }

                    if (playoffGames.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(BroadcastBg)
                                .border(1.dp, BroadcastBorder, RoundedCornerShape(10.dp))
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text("POSTSEASON BRACKET PENDING", style = MaterialTheme.typography.titleMedium, color = BroadcastAmber)
                            Text(
                                text = "Current Preset: ${league.alignment.playoffPreset.replace("_", " ").uppercase()} • Finals: ${league.alignment.finalsFormat}. Top seeds qualify once the regular season finishes.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    } else {
                        val grouped = playoffGames.groupBy { it.week }
                        grouped.entries.forEach { (wk, games) ->
                            val roundTitle = games.firstOrNull()?.playoffRoundLabel ?: "Playoff Week $wk"
                            Text(roundTitle.uppercase(), style = MaterialTheme.typography.labelMedium, color = BroadcastAmber)
                            games.forEach { game ->
                                val away = league.teams.find { it.id == game.awayId }
                                val home = league.teams.find { it.id == game.homeId }
                                val box = game.boxScore
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 52.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(BroadcastBg)
                                        .border(1.dp, if (game.played) BroadcastEmerald.copy(alpha = 0.5f) else BroadcastBorder, RoundedCornerShape(10.dp))
                                        .clickable(enabled = game.played) { onOpenBoxScore(game) }
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                            if (away != null) {
                                                TeamLogo(team = away, size = 26.dp)
                                                Spacer(Modifier.width(6.dp))
                                            }
                                            Text("${away?.abbreviation ?: "AWY"} vs ${home?.abbreviation ?: "HOM"}", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                            if (home != null) {
                                                Spacer(Modifier.width(6.dp))
                                                TeamLogo(team = home, size = 26.dp)
                                            }
                                        }
                                        Text(
                                            text = if (box != null) "${box.awayScore}-${box.homeScore}" else "TBD",
                                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                                            color = if (box != null) BroadcastAmber else TextMuted
                                        )
                                    }
                                    if (!game.seriesScoreLabel.isNullOrBlank() || box?.penaltySummary != null) {
                                        Text(
                                            text = listOfNotNull(game.seriesScoreLabel, box?.penaltySummary).joinToString(" • "),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = BroadcastSky
                                        )
                                    }
                                    if (box != null) {
                                        Text(
                                            text = "Tap for Full Box Score • MVP: ${box.mvpName}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = BroadcastEmerald
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                "RINGS" -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(BroadcastBg)
                            .border(1.dp, BroadcastAmber.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_championship_trophy_1797503266443),
                            contentDescription = "Championship Trophy",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(72.dp).clip(RoundedCornerShape(10.dp))
                        )
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("${sportMeta.championshipName.uppercase()} VAULT", style = MaterialTheme.typography.titleMedium, color = BroadcastAmber)
                            Text("${league.championshipsAwarded} Titles • ${league.championshipRings.size} Custom Rings Minted", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                    }

                    if (league.championshipRings.isEmpty()) {
                        Text(
                            text = "No Championship Rings minted yet. Complete a postseason and Step 1 of the Offseason Wizard to mint your first ring!",
                            style = MaterialTheme.typography.bodyLarge,
                            color = TextSecondary,
                            modifier = Modifier.padding(8.dp)
                        )
                    } else {
                        league.championshipRings.forEach { ring ->
                            ChampionshipRingCard(ring = ring)
                        }
                    }
                }
                "RECORDS" -> {
                    Text("SINGLE-GAME, SEASON & CAREER RECORDS", style = MaterialTheme.typography.labelMedium, color = BroadcastAmber)
                    league.recordBook.values.forEach { rec ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(BroadcastBg)
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(rec.label, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text("${rec.holderName} (${rec.teamAbbr}) • ${rec.yearSet}", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            }
                            Text(rec.value.toString(), style = MaterialTheme.typography.headlineMedium, color = BroadcastEmerald)
                        }
                    }

                    if (league.hallOfFame.isNotEmpty()) {
                        Text("HALL OF FAME WING", style = MaterialTheme.typography.labelMedium, color = BroadcastSky)
                        league.hallOfFame.forEach { h ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(BroadcastBg)
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${h.name} (${h.position} • ${h.primaryTeamAbbr})", style = MaterialTheme.typography.titleMedium, color = BroadcastAmber)
                                    Text("Class of ${h.inductedYear} • ${h.careerHighlight}", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                }
                                Text("${h.careerPeakRating} OVR", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
fun ChampionshipRingCard(ring: ChampionshipRing) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(BroadcastBg)
            .border(1.dp, BroadcastAmber.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ChampionshipRingBadge(ring = ring, size = 64.dp)
        Column(modifier = Modifier.weight(1f)) {
            Text("${ring.year} ${ring.teamName} (${ring.teamAbbr})", style = MaterialTheme.typography.titleMedium, color = BroadcastAmber)
            Text("MVP: ${ring.mvpName}", style = MaterialTheme.typography.bodyMedium, color = BroadcastEmerald)
            Text("Finals: ${ring.finalsSummary}", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        }
    }
}

@Composable
fun ChampionshipRingBadge(ring: ChampionshipRing, size: Dp = 60.dp) {
    val primary = Color(ring.primaryColor)
    val secondary = Color(ring.secondaryColor)
    Box(modifier = Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = minOf(this.size.width, this.size.height) / 2f
            drawCircle(color = Color(0xFFD97706), radius = r - 2f)
            drawCircle(color = Color(0xFFFDE047), radius = r - 2f, style = Stroke(width = 3f))
            drawCircle(color = primary, radius = r * 0.72f)
            drawCircle(color = secondary, radius = r * 0.72f, style = Stroke(width = 2.5f))
            // Diamond accents around bezel
            val dOffsets = listOf(
                Offset(center.x, center.y - r * 0.85f),
                Offset(center.x, center.y + r * 0.85f),
                Offset(center.x - r * 0.85f, center.y),
                Offset(center.x + r * 0.85f, center.y)
            )
            dOffsets.forEach { pt ->
                drawCircle(color = Color.White, radius = 2.5f, center = pt)
            }
        }
        TeamLogo(
            teamName = ring.teamName,
            branding = TeamBranding(ring.primaryColor, ring.secondaryColor, ring.badgeStyle),
            size = size * 0.52f
        )
    }
}
