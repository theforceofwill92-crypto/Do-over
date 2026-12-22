package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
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
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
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

private val SpringSlideEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
private const val TICKER_INTERVAL_MS = 4500L

/**
 * Animated priority news ticker displaying up to 15 league headlines with:
 * - Spring-physics cubic-bezier horizontal slides (450ms) and fade (350ms)
 * - Animated progress-bar cycle timer
 * - Active crisis / breaking override pinning with pulsing crimson/amber glow,
 *   live radar dot indicator, and direct "Respond Now ->" action.
 */
@Composable
fun NewsTickerBanner(
    league: LeagueState,
    onNavigate: (targetType: String, targetId: String?) -> Unit = { _, _ -> },
    onRespondCrisis: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val activeCrisis = league.activeCrisis
    val baseItems = remember(league.newsTicker, activeCrisis?.id) {
        val capped = NewsTickerHelper.cap(league.newsTicker)
        val pinned = if (activeCrisis != null) {
            listOf(
                NewsItem(
                    id = "pinned_crisis_${activeCrisis.id}",
                    year = league.year,
                    week = league.week,
                    category = "crisis",
                    headline = "ACTION REQUIRED: ${activeCrisis.title} — ${activeCrisis.headline}"
                )
            ) + capped
        } else {
            capped
        }
        if (pinned.isNotEmpty()) {
            pinned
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

    // Override rotation to pin breaking crisis/trade alert at index 0
    val topCat = remember(baseItems.firstOrNull()) {
        baseItems.firstOrNull()?.let { NewsTickerHelper.normalizeCategory(it) } ?: "general"
    }
    val isPinnedBreaking = activeCrisis != null || topCat == "crisis"

    var currentIndex by remember(baseItems.firstOrNull()?.id) { mutableIntStateOf(0) }
    var slideForward by remember { mutableStateOf(true) }
    var isPaused by remember { mutableStateOf(false) }

    val effectiveIndex = if (isPinnedBreaking && activeCrisis != null) 0 else currentIndex.mod(baseItems.size)
    val current = baseItems[effectiveIndex]
    val priorityCat = remember(current) { NewsTickerHelper.normalizeCategory(current) }
    val isAlertPulse = activeCrisis != null || priorityCat == "crisis" || priorityCat == "trade"

    // Animated cycle timer progress bar
    val timerProgress = remember { Animatable(0f) }
    LaunchedEffect(baseItems, isPaused, isPinnedBreaking, effectiveIndex) {
        timerProgress.snapTo(0f)
        if (baseItems.size > 1 && !isPaused && !isPinnedBreaking) {
            timerProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = TICKER_INTERVAL_MS.toInt(), easing = LinearEasing)
            )
            slideForward = true
            currentIndex = (effectiveIndex + 1) % baseItems.size
        }
    }

    // Pulsing glow & live radar dot when alert is active
    val infiniteTransition = rememberInfiniteTransition(label = "ticker_crisis_pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 820, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )
    val radarScale by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.45f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = SpringSlideEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "radar_scale"
    )

    val accentColor = when {
        activeCrisis != null || priorityCat == "crisis" -> Color(0xFFEF4444)
        priorityCat == "trade" -> BroadcastEmerald
        priorityCat == "injury" -> Color(0xFFF59E0B)
        else -> BroadcastSky
    }
    val baseBorderColor = when {
        activeCrisis != null || priorityCat == "crisis" -> Color(0xFFDC2626)
        priorityCat == "trade" -> BroadcastAmber
        priorityCat == "injury" -> Color(0xFFEA580C)
        else -> BroadcastSky.copy(alpha = 0.7f)
    }
    val borderColor = if (isAlertPulse) baseBorderColor.copy(alpha = pulseAlpha) else baseBorderColor
    val borderWidth = if (activeCrisis != null || priorityCat == "crisis") 2.dp else 1.5.dp
    val badgeBg = accentColor.copy(alpha = if (isAlertPulse) 0.24f else 0.18f)
    val badgeLabel = if (activeCrisis != null && effectiveIndex == 0) {
        "CRISIS ALERT"
    } else {
        NewsTickerHelper.badgeLabelFor(priorityCat)
    }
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
            .border(borderWidth, borderColor, RoundedCornerShape(12.dp))
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        isPaused = true
                        tryAwaitRelease()
                        isPaused = false
                    }
                )
            }
            .testTag("news_ticker_banner")
    ) {
        Column(
            modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 6.dp),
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
                    if (isAlertPulse) {
                        // Live radar dot indicator
                        Box(
                            modifier = Modifier.size(12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .scale(radarScale)
                                    .alpha(1f - (pulseAlpha * 0.45f))
                                    .clip(CircleShape)
                                    .background(accentColor)
                            )
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(accentColor)
                            )
                        }
                    }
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
                    if (isPinnedBreaking) {
                        Text(
                            text = "PINNED",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = BroadcastAmber
                        )
                    } else if (isPaused) {
                        Text(
                            text = "PAUSED",
                            style = MaterialTheme.typography.labelSmall,
                            color = BroadcastAmber
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "${effectiveIndex + 1}/${baseItems.size}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                        color = TextMuted
                    )
                    IconButton(
                        onClick = {
                            if (baseItems.size > 1 && activeCrisis == null) {
                                slideForward = false
                                currentIndex = (effectiveIndex - 1 + baseItems.size) % baseItems.size
                            }
                        },
                        enabled = activeCrisis == null,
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
                            if (baseItems.size > 1 && activeCrisis == null) {
                                slideForward = true
                                currentIndex = (effectiveIndex + 1) % baseItems.size
                            }
                        },
                        enabled = activeCrisis == null,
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
                    val slideSpec = tween<androidx.compose.ui.unit.IntOffset>(durationMillis = 450, easing = SpringSlideEasing)
                    val fadeInSpec = tween<Float>(durationMillis = 350, easing = FastOutSlowInEasing)
                    val fadeOutSpec = tween<Float>(durationMillis = 280, easing = FastOutSlowInEasing)
                    if (slideForward) {
                        (slideInHorizontally(slideSpec) { it / 2 } + fadeIn(fadeInSpec)) togetherWith
                            (slideOutHorizontally(slideSpec) { -it / 2 } + fadeOut(fadeOutSpec))
                    } else {
                        (slideInHorizontally(slideSpec) { -it / 2 } + fadeIn(fadeInSpec)) togetherWith
                            (slideOutHorizontally(slideSpec) { it / 2 } + fadeOut(fadeOutSpec))
                    }
                },
                label = "spring_priority_ticker_slide"
            ) { item ->
                val isPinnedCrisisItem = activeCrisis != null && item.id.startsWith("pinned_crisis_")
                val itemTarget = remember(item, league.players, league.schedule) {
                    NewsTickerHelper.resolveTarget(item, league)
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .then(
                            when {
                                isPinnedCrisisItem -> Modifier
                                    .clickable { onRespondCrisis() }
                                    .testTag("ticker_respond_crisis_button")
                                itemTarget != null -> Modifier
                                    .clickable { onNavigate(itemTarget.targetType, itemTarget.targetId) }
                                    .testTag("ticker_headline_clickable")
                                else -> Modifier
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
                    if (isPinnedCrisisItem) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Respond Now →",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFFEF4444)
                            )
                        }
                    } else if (itemTarget != null) {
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

        // Smooth cycle timer progress bar along bottom edge
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .background(BroadcastSurfaceElevated)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(if (isPinnedBreaking) 1f else timerProgress.value)
                    .background(if (isAlertPulse) accentColor.copy(alpha = pulseAlpha) else accentColor)
            )
        }
    }
}
