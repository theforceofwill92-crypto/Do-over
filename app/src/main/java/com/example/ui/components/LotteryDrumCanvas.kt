package com.example.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import com.example.model.LotteryOddsEntry
import com.example.ui.theme.BroadcastAmber
import com.example.ui.theme.BroadcastEmerald
import com.example.ui.theme.BroadcastRed
import com.example.ui.theme.BroadcastSky
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class BallPhysicsSeed(
    val color: Color,
    val label: String,
    val freqX: Float,
    val freqY: Float,
    val phaseX: Float,
    val phaseY: Float,
    val radiusRatio: Float
)

/**
 * Animated glass lottery drum with bouncing ping-pong balls tinted to lottery team colors.
 */
@Composable
fun LotteryDrumCanvas(
    oddsTable: List<LotteryOddsEntry>,
    isDrawing: Boolean,
    latestPickNumber: Int?,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()
    val infinite = rememberInfiniteTransition(label = "lottery_drum")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isDrawing) 1800 else 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "drum_phase"
    )
    val rimAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isDrawing) 2600 else 7200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rim_spin"
    )

    val balls = remember(oddsTable) {
        val source = oddsTable.take(12).ifEmpty { emptyList() }
        if (source.isEmpty()) {
            listOf(
                BallPhysicsSeed(BroadcastAmber, "1", 2f, 3f, 0.2f, 1.1f, 0.11f),
                BallPhysicsSeed(BroadcastSky, "2", 3f, 2f, 1.7f, 0.4f, 0.11f),
                BallPhysicsSeed(BroadcastEmerald, "3", 2f, 4f, 2.9f, 2.1f, 0.11f),
                BallPhysicsSeed(BroadcastRed, "4", 4f, 3f, 4.1f, 3.2f, 0.11f)
            )
        } else {
            source.mapIndexed { idx, entry ->
                BallPhysicsSeed(
                    color = Color(entry.primaryColor),
                    label = entry.teamAbbr.take(2),
                    freqX = (1 + (idx % 3)).toFloat(),
                    freqY = (2 + ((idx + 1) % 3)).toFloat(),
                    phaseX = idx * 0.9f,
                    phaseY = idx * 1.45f,
                    radiusRatio = 0.095f
                )
            }
        }
    }

    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val drumRadius = minOf(size.width, size.height) * 0.43f

        // Studio radial spotlight
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    (if (latestPickNumber == 1) BroadcastAmber else BroadcastSky).copy(alpha = 0.28f),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = drumRadius * 1.55f
            ),
            radius = drumRadius * 1.55f,
            center = Offset(cx, cy)
        )

        // Drum metallic stand base
        drawLine(
            color = Color(0xFF475569),
            start = Offset(cx - drumRadius * 0.72f, cy + drumRadius * 1.02f),
            end = Offset(cx + drumRadius * 0.72f, cy + drumRadius * 1.02f),
            strokeWidth = drumRadius * 0.12f
        )

        // Drum glass cavity
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF1E293B), Color(0xFF0B1120)),
                center = Offset(cx - drumRadius * 0.2f, cy - drumRadius * 0.2f),
                radius = drumRadius * 1.1f
            ),
            radius = drumRadius,
            center = Offset(cx, cy)
        )

        // Bouncing ping-pong balls confined inside drum
        val maxOrbit = drumRadius * 0.68f
        val speedBoost = if (isDrawing) 2f else 1f
        balls.forEach { ball ->
            val bx = cx + sin(phase * ball.freqX * speedBoost + ball.phaseX) * maxOrbit * 0.9f
            val by = cy + cos(phase * ball.freqY * speedBoost + ball.phaseY) * maxOrbit * 0.85f
            val br = drumRadius * ball.radiusRatio * 1.55f
            // Ball drop shadow
            drawCircle(
                color = Color.Black.copy(alpha = 0.35f),
                radius = br,
                center = Offset(bx + 2f, by + 3f)
            )
            // Ball body
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(ball.color.copy(alpha = 0.95f), ball.color.copy(alpha = 0.72f)),
                    center = Offset(bx - br * 0.3f, by - br * 0.3f),
                    radius = br * 1.4f
                ),
                radius = br,
                center = Offset(bx, by)
            )
            // Ball rim highlight
            drawCircle(
                color = Color.White.copy(alpha = 0.45f),
                radius = br,
                center = Offset(bx, by),
                style = Stroke(width = 1.6f)
            )
            val measured = textMeasurer.measure(
                text = ball.label,
                style = TextStyle(
                    color = Color.White,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            )
            drawText(
                textLayoutResult = measured,
                topLeft = Offset(bx - measured.size.width / 2f, by - measured.size.height / 2f)
            )
        }

        // Rotating broadcast bezel arc
        rotate(degrees = rimAngle, pivot = Offset(cx, cy)) {
            drawArc(
                color = if (latestPickNumber == 1) BroadcastAmber else BroadcastSky,
                startAngle = 0f,
                sweepAngle = 72f,
                useCenter = false,
                topLeft = Offset(cx - drumRadius, cy - drumRadius),
                size = Size(drumRadius * 2f, drumRadius * 2f),
                style = Stroke(width = 5f)
            )
            drawArc(
                color = BroadcastAmber.copy(alpha = 0.75f),
                startAngle = 180f,
                sweepAngle = 56f,
                useCenter = false,
                topLeft = Offset(cx - drumRadius, cy - drumRadius),
                size = Size(drumRadius * 2f, drumRadius * 2f),
                style = Stroke(width = 4f)
            )
        }

        // Glass specular glare highlight
        drawArc(
            color = Color.White.copy(alpha = 0.22f),
            startAngle = 210f,
            sweepAngle = 60f,
            useCenter = false,
            topLeft = Offset(cx - drumRadius * 0.88f, cy - drumRadius * 0.88f),
            size = Size(drumRadius * 1.76f, drumRadius * 1.76f),
            style = Stroke(width = 4f)
        )
    }
}

/**
 * Celebratory confetti burst overlay triggered when the #1 overall pick is revealed.
 */
@Composable
fun LotteryConfettiOverlay(modifier: Modifier = Modifier) {
    val infinite = rememberInfiniteTransition(label = "confetti")
    val progress by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing)),
        label = "confetti_t"
    )
    val palette = listOf(BroadcastAmber, BroadcastEmerald, BroadcastSky, BroadcastRed, Color.White)
    Canvas(modifier = modifier) {
        val count = 28
        for (i in 0 until count) {
            val baseX = ((i * 73) % 100) / 100f * size.width
            val drift = sin(progress * 2f * PI + i).toFloat() * 14f
            val y = ((progress + (i * 0.13f)) % 1f) * size.height
            drawRect(
                color = palette[i % palette.size].copy(alpha = 0.85f),
                topLeft = Offset(baseX + drift, y),
                size = Size(8f, 14f)
            )
        }
    }
}
