package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.engine.NewsTickerHelper
import com.example.model.LeagueState
import com.example.model.NewsItem
import com.example.ui.theme.*
import kotlinx.coroutines.delay

/**
 * Animated priority news ticker displaying the 15 most recent league headlines
 * with color-coded badges ('trade', 'injury', 'crisis', 'general'), 4.5s auto-cycle,
 * horizontal slide+fade transition, prev/next controls, and press-to-pause.
 */
@Composable
fun NewsTickerBanner(
    league: LeagueState,
    onNavigate: (targetType: String, targetId: String?) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val items = remember(league.newsTicker) {
        val capped = NewsTickerHelper.cap(league.newsTicker)
        if (capped.isNotEmpty()) {
            capped
        } else {
            listOf(
                NewsItem(
                    id = "fallback_wire",
                    year = league.year,
                    week = league.week,
                    category = "general",
                    headline = "Welcome to Season ${league.year} of ${league.leagueName}. Simulate a week to generate breaking headlines!"
                )
            )
        }
    }

    var currentIndex by remember(items.firstOrNull()?.id) { mutableIntStateOf(0) }
    var slideForward by remember { mutableStateOf(true) }
    var isPaused by remember { mutableStateOf(false) }

    val safeIndex = currentIndex.mod(items.size)
    val current = items[safeIndex]
    val priorityCat = remember(current) { NewsTickerHelper.normalizeCategory(current) }
    val resolvedTarget = remember(current, league.players, league.schedule) {
        NewsTickerHelper.resolveTarget(current, league)
    }

    LaunchedEffect(items, isPaused) {
        if (items.size > 1 && !isPaused) {
            while (true) {
                delay(4500L)
                slideForward = true
                currentIndex = (currentIndex + 1) % items.size
            }
        }
    }

    val accentColor = when (priorityCat) {
        "trade" -> BroadcastEmerald
        "injury" -> Color(0xFFF59E0B)
        "crisis" -> Color(0xFFEF4444)
        else -> BroadcastSky
    }
    val borderColor = when (priorityCat) {
        "trade" -> BroadcastEmerald.copy(alpha = 0.75f)
        "injury" -> Color(0xFFEA580C).copy(alpha = 0.8f)
        "crisis" -> Color(0xFFDC2626)
        else -> BroadcastSky.copy(alpha = 0.7f)
    }
    val badgeBg = when (priorityCat) {
        "trade" -> BroadcastEmerald.copy(alpha = 0.2f)
        "injury" -> Color(0xFFEA580C).copy(alpha = 0.22f)
        "crisis" -> Color(0xFFDC2626).copy(alpha = 0.26f)
        else -> BroadcastSky.copy(alpha = 0.18f)
    }
    val badgeLabel = NewsTickerHelper.badgeLabelFor(priorityCat)
    val icon = when (priorityCat) {
        "trade" -> Icons.Filled.SwapHoriz
        "injury" -> Icons.Filled.LocalHospital
        "crisis" -> Icons.Filled.Warning
        else -> Icons.Filled.Public
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(BroadcastSurface)
            .border(1.5.dp, borderColor, RoundedCornerShape(12.dp))
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        isPaused = true
                        tryAwaitRelease()
                        isPaused = false
                    }
                )
            }
            .padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 6.dp)
            .testTag("news_ticker_banner"),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(5.dp))
                        .background(badgeBg)
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = badgeLabel,
                        tint = accentColor,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = badgeLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = accentColor
                    )
                }
                Text(
                    text = "WK ${current.week}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                    color = TextSecondary
                )
                if (isPaused) {
                    Text(
                        text = "PAUSED",
                        style = MaterialTheme.typography.labelSmall,
                        color = BroadcastAmber
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "${safeIndex + 1}/${items.size}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                    color = TextMuted
                )
                IconButton(
                    onClick = {
                        if (items.size > 1) {
                            slideForward = false
                            currentIndex = (safeIndex - 1 + items.size) % items.size
                        }
                    },
                    modifier = Modifier.testTag("ticker_prev_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Previous headline",
                        tint = TextSecondary
                    )
                }
                IconButton(
                    onClick = {
                        if (items.size > 1) {
                            slideForward = true
                            currentIndex = (safeIndex + 1) % items.size
                        }
                    },
                    modifier = Modifier.testTag("ticker_next_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Next headline",
                        tint = TextSecondary
                    )
                }
            }
        }

        AnimatedContent(
            targetState = current,
            transitionSpec = {
                if (slideForward) {
                    (slideInHorizontally(tween(340)) { it / 2 } + fadeIn(tween(300))) togetherWith
                        (slideOutHorizontally(tween(260)) { -it / 2 } + fadeOut(tween(220)))
                } else {
                    (slideInHorizontally(tween(340)) { -it / 2 } + fadeIn(tween(300))) togetherWith
                        (slideOutHorizontally(tween(260)) { it / 2 } + fadeOut(tween(220)))
                }
            },
            label = "priority_ticker_slide"
        ) { item ->
            val itemTarget = remember(item, league.players, league.schedule) {
                NewsTickerHelper.resolveTarget(item, league)
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .then(
                        if (itemTarget != null) {
                            Modifier
                                .clickable {
                                    onNavigate(itemTarget.targetType, itemTarget.targetId)
                                }
                                .testTag("ticker_headline_clickable")
                        } else {
                            Modifier
                        }
                    )
                    .padding(end = 8.dp, bottom = 4.dp, top = 2.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = item.headline,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth()
                )
                if (itemTarget != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Tap to Inspect →",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = accentColor
                        )
                    }
                }
            }
        }
    }
}
