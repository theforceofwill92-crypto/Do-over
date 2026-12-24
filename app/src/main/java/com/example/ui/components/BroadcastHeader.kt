package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.LeagueState
import com.example.model.SportsConfig
import com.example.ui.theme.*
import java.util.Locale

@Composable
fun BroadcastHeader(
    league: LeagueState,
    onOpenArchive: () -> Unit,
    onOpenHub: () -> Unit = {},
    onOpenDevDrawer: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var headerTapCount by remember { mutableIntStateOf(0) }
    var lastTapMs by remember { mutableLongStateOf(0L) }
    val sportMeta = SportsConfig.sports[league.sport]
    val regWeeks = SportsConfig.totalRegularWeeks(league.sport, league.alignment.byeWeeksPerTeam)
    val phaseLabel = when {
        league.lockoutState.active -> "LOCKOUT STG ${league.lockoutState.stage}"
        league.week <= regWeeks -> "WK ${league.week}/$regWeeks"
        else -> "PLAYOFFS R${league.week - regWeeks}"
    }
    val cashColor = when {
        league.leagueCash < 0 -> BroadcastRed
        league.leagueCash < 15 -> BroadcastAmber
        else -> BroadcastEmerald
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF0F172A), BroadcastSurface)
                )
            )
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable {
                        val now = System.currentTimeMillis()
                        headerTapCount = if (now - lastTapMs <= 2500L) headerTapCount + 1 else 1
                        lastTapMs = now
                        if (headerTapCount >= 5) {
                            headerTapCount = 0
                            onOpenDevDrawer()
                        }
                    }
                    .testTag("league_header_5tap")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(BroadcastAmber)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "${league.year} • $phaseLabel",
                            style = MaterialTheme.typography.labelSmall,
                            color = BroadcastBg
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "${sportMeta?.displayName?.uppercase() ?: league.sport.uppercase()} • ${league.teams.size} TEAMS",
                        style = MaterialTheme.typography.labelMedium,
                        color = BroadcastSky,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = league.leagueName,
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "TREASURY",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextMuted,
                        fontSize = 9.sp
                    )
                    Text(
                        text = String.format(Locale.US, "$%.1fM", league.leagueCash),
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                        color = cashColor
                    )
                }
                Spacer(Modifier.width(4.dp))
                IconButton(
                    onClick = onOpenHub,
                    modifier = Modifier.testTag("open_league_hub_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Apps,
                        contentDescription = "Commissioner Suite Hub",
                        tint = BroadcastSky
                    )
                }
                IconButton(
                    onClick = onOpenArchive,
                    modifier = Modifier.testTag("open_archive_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.EmojiEvents,
                        contentDescription = "Commissioner Legacy Archive",
                        tint = BroadcastAmber
                    )
                }
            }
        }

        // Live News Ticker Bar
        val latestNews = league.newsTicker.firstOrNull()
        if (latestNews != null) {
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp))
                    .background(BroadcastBg)
                    .border(1.dp, BroadcastBorder, RoundedCornerShape(6.dp))
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (latestNews.category == "CRISIS" || latestNews.category == "LABOR") {
                        Icons.Filled.Warning
                    } else {
                        Icons.Filled.LiveTv
                    },
                    contentDescription = null,
                    tint = if (latestNews.category == "CRISIS" || latestNews.category == "LABOR") BroadcastRed else BroadcastEmerald,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = latestNews.headline,
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                )
            }
        }
    }
}
