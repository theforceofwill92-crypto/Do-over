package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.Team
import com.example.model.TeamBranding
import com.example.ui.theme.BarlowCondensedFamily
import kotlin.math.cos
import kotlin.math.sin

fun extractTeamMonogram(teamName: String): String {
    val words = teamName.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    return when {
        words.isEmpty() -> "PRO"
        words.size >= 2 -> words.take(3).joinToString("") { it.first().uppercaseChar().toString() }
        else -> words[0].take(3).uppercase()
    }
}

@Composable
fun TeamLogo(
    team: Team,
    size: Dp = 32.dp,
    modifier: Modifier = Modifier
) {
    TeamLogo(
        teamName = team.name,
        branding = team.branding,
        size = size,
        modifier = modifier
    )
}

@Composable
fun TeamLogo(
    teamName: String,
    branding: TeamBranding,
    size: Dp = 32.dp,
    modifier: Modifier = Modifier
) {
    val primary = Color(branding.primaryColor)
    val secondary = Color(branding.secondaryColor)
    val monogram = remember(teamName) { extractTeamMonogram(teamName) }
    val textColor = if (primary.luminance() > 0.55f) Color(0xFF0A0F1C) else Color(0xFFF8FAFC)
    val fontSize = (size.value * 0.36f).coerceIn(8f, 28f).sp

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val strokeW = (w * 0.08f).coerceIn(1.5f, 5f)
            val pad = strokeW / 2f

            when (branding.badgeStyle.lowercase()) {
                "circle" -> {
                    drawCircle(color = primary, radius = (minOf(w, h) / 2f) - pad)
                    drawCircle(
                        color = secondary,
                        radius = (minOf(w, h) / 2f) - pad,
                        style = Stroke(width = strokeW)
                    )
                    drawCircle(
                        color = secondary.copy(alpha = 0.25f),
                        radius = (minOf(w, h) * 0.36f),
                        style = Stroke(width = strokeW * 0.55f)
                    )
                }
                "hexagon" -> {
                    val path = Path().apply {
                        val cx = w / 2f
                        val cy = h / 2f
                        val r = (minOf(w, h) / 2f) - pad
                        for (i in 0 until 6) {
                            val angle = Math.toRadians((60 * i - 90).toDouble())
                            val x = cx + (r * cos(angle)).toFloat()
                            val y = cy + (r * sin(angle)).toFloat()
                            if (i == 0) moveTo(x, y) else lineTo(x, y)
                        }
                        close()
                    }
                    drawPath(path, color = primary)
                    drawPath(path, color = secondary, style = Stroke(width = strokeW))
                }
                "diamond" -> {
                    val path = Path().apply {
                        moveTo(w / 2f, pad)
                        lineTo(w - pad, h / 2f)
                        lineTo(w / 2f, h - pad)
                        lineTo(pad, h / 2f)
                        close()
                    }
                    drawPath(path, color = primary)
                    drawPath(path, color = secondary, style = Stroke(width = strokeW))
                }
                else -> {
                    // "shield" (also fallback for any legacy style)
                    val path = Path().apply {
                        moveTo(w * 0.14f, h * 0.10f)
                        lineTo(w * 0.86f, h * 0.10f)
                        lineTo(w * 0.86f, h * 0.52f)
                        cubicTo(w * 0.86f, h * 0.76f, w * 0.58f, h * 0.90f, w * 0.50f, h * 0.94f)
                        cubicTo(w * 0.42f, h * 0.90f, w * 0.14f, h * 0.76f, w * 0.14f, h * 0.52f)
                        close()
                    }
                    drawPath(path, color = primary)
                    drawPath(path, color = secondary, style = Stroke(width = strokeW))
                }
            }
        }
        Text(
            text = monogram,
            fontFamily = BarlowCondensedFamily,
            fontWeight = FontWeight.Bold,
            fontSize = fontSize,
            color = textColor,
            maxLines = 1
        )
    }
}
