package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.SportsTalkTickerEngine
import com.example.model.LeagueState
import com.example.ui.theme.*
import kotlinx.coroutines.delay

@Composable
fun LiveSportsTalkTicker(
    league: LeagueState,
    modifier: Modifier = Modifier
) {
    val solemn = SportsTalkTickerEngine.isSolemnActive(league)
    val items = remember(league.sportsTalkFeed, league.solemnNewsMuted, league.activeCrisis?.eventKey) {
        SportsTalkTickerEngine.visibleFeed(league)
    }
    var index by remember(items.size, solemn) { mutableIntStateOf(0) }

    LaunchedEffect(items, solemn) {
        if (items.size > 1) {
            while (true) {
                delay(if (solemn) 6500L else 4500L)
                index = (index + 1) % items.size
            }
        }
    }

    val current = items.getOrElse(index % items.size.coerceAtLeast(1)) { items.first() }
    val borderColor = if (solemn) TextMuted else when (current.category) {
        "TALK_RADIO" -> BroadcastAmber
        "PODCAST" -> BroadcastEmerald
        "SOCIAL" -> BroadcastSky
        else -> TextMuted
    }
    val badgeLabel = if (solemn) "IN MEMORIAM" else when (current.category) {
        "TALK_RADIO" -> "RADIO"
        "PODCAST" -> "PODCAST"
        "SOCIAL" -> "SOCIAL"
        else -> "WIRE"
    }
    val badgeBg = if (solemn) Color(0xFF1F2937) else borderColor.copy(alpha = 0.2f)
    val icon = when {
        solemn -> Icons.Filled.Favorite
        current.category == "PODCAST" -> Icons.Filled.Mic
        current.category == "SOCIAL" -> Icons.Filled.Tag
        else -> Icons.Filled.Campaign
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (solemn) Color(0xFF0B1120) else BroadcastSurface)
            .border(1.dp, borderColor.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
            .clickable {
                if (items.size > 1) index = (index + 1) % items.size
            }
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag("live_sports_talk_ticker"),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(badgeBg)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = icon,
                            contentDescription = badgeLabel,
                            tint = if (solemn) TextSecondary else borderColor,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = badgeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (solemn) TextSecondary else borderColor
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = current.author,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary,
                    maxLines = 1
                )
            }
            Text(
                text = if (solemn) "TABLOID MUTED" else "${(index % items.size) + 1}/${items.size} • TAP",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )
        }

        AnimatedContent(
            targetState = current,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "sports_talk_quote"
        ) { item ->
            Text(
                text = item.quote,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontStyle = if (item.category == "PODCAST" || solemn) FontStyle.Italic else FontStyle.Normal
                ),
                color = if (solemn) TextSecondary else TextPrimary,
                maxLines = 2,
                modifier = Modifier.horizontalScroll(rememberScrollState())
            )
        }
    }
}
