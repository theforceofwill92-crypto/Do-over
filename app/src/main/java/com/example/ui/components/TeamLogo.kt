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
import com.example.model.displayNickname
import com.example.ui.theme.BarlowCondensedFamily
import kotlin.math.cos
import kotlin.math.sin

data class NamedBrandColor(
    val name: String,
    val hex: Long
)

val COLOR_PALETTE_70: List<NamedBrandColor> = listOf(
    // Blues & Navies (12)
    NamedBrandColor("Classic Navy", 0xFF0F172A),
    NamedBrandColor("Midnight Navy", 0xFF172554),
    NamedBrandColor("Royal Blue", 0xFF1D4ED8),
    NamedBrandColor("Cobalt Blue", 0xFF2563EB),
    NamedBrandColor("Sapphire", 0xFF1E40AF),
    NamedBrandColor("Powder Blue", 0xFF38BDF8),
    NamedBrandColor("Carolina Sky", 0xFF0EA5E9),
    NamedBrandColor("Deep Cerulean", 0xFF0369A1),
    NamedBrandColor("Electric Cyan", 0xFF06B6D4),
    NamedBrandColor("Ice Blue", 0xFF7DD3FC),
    NamedBrandColor("Steel Blue", 0xFF475569),
    NamedBrandColor("Periwinkle", 0xFF6366F1),
    // Reds, Crimsons & Maroons (12)
    NamedBrandColor("Crimson Red", 0xFFDC2626),
    NamedBrandColor("Scarlet", 0xFFEF4444),
    NamedBrandColor("Cardinal", 0xFFB91C1C),
    NamedBrandColor("Deep Maroon", 0xFF7F1D1D),
    NamedBrandColor("Burgundy", 0xFF881337),
    NamedBrandColor("Rosewood", 0xFF9F1239),
    NamedBrandColor("Ruby Rose", 0xFFE11D48),
    NamedBrandColor("Hot Magenta", 0xFFEC4899),
    NamedBrandColor("Coral Punch", 0xFFF43F5E),
    NamedBrandColor("Brick Red", 0xFF9A3412),
    NamedBrandColor("Garnet", 0xFF6B1D2F),
    NamedBrandColor("Ruby", 0xFFBE123C),
    // Greens & Teals (12)
    NamedBrandColor("Kelly Green", 0xFF16A34A),
    NamedBrandColor("Forest Green", 0xFF14532D),
    NamedBrandColor("Emerald", 0xFF047857),
    NamedBrandColor("Shamrock", 0xFF15803D),
    NamedBrandColor("British Racing", 0xFF064E3B),
    NamedBrandColor("Pine Green", 0xFF065F46),
    NamedBrandColor("Mint Spark", 0xFF10B981),
    NamedBrandColor("Neon Volt", 0xFF84CC16),
    NamedBrandColor("Lime Electric", 0xFF65A30D),
    NamedBrandColor("Teal Tide", 0xFF0D9488),
    NamedBrandColor("Deep Teal", 0xFF0F766E),
    NamedBrandColor("Seafoam", 0xFF2DD4BF),
    // Golds, Yellows & Oranges (12)
    NamedBrandColor("Metallic Gold", 0xFFD97706),
    NamedBrandColor("Vegas Gold", 0xFFB45309),
    NamedBrandColor("Championship Gold", 0xFFF59E0B),
    NamedBrandColor("Athletic Gold", 0xFFFACC15),
    NamedBrandColor("Solar Yellow", 0xFFFDE047),
    NamedBrandColor("Lemon Cream", 0xFFFEF08A),
    NamedBrandColor("Bronze", 0xFF92400E),
    NamedBrandColor("Burnt Orange", 0xFFEA580C),
    NamedBrandColor("Tennessee Orange", 0xFFF97316),
    NamedBrandColor("Copper Flame", 0xFFC2410C),
    NamedBrandColor("Amber Glow", 0xFFFBBF24),
    NamedBrandColor("Tangerine", 0xFFFB923C),
    // Purples & Violets (10)
    NamedBrandColor("Royal Purple", 0xFF7C3AED),
    NamedBrandColor("Imperial Purple", 0xFF5B21B6),
    NamedBrandColor("Deep Plum", 0xFF4C1D95),
    NamedBrandColor("Orchid", 0xFFA855F7),
    NamedBrandColor("Ultraviolet", 0xFF9333EA),
    NamedBrandColor("Grape", 0xFF6D28D9),
    NamedBrandColor("Indigo Ink", 0xFF4338CA),
    NamedBrandColor("Fuchsia", 0xFFD946EF),
    NamedBrandColor("Mulberry", 0xFF86198F),
    NamedBrandColor("Lavender", 0xFFC084FC),
    // Neutrals, Metallics & Earth (12)
    NamedBrandColor("Obsidian Black", 0xFF090D16),
    NamedBrandColor("Jet Black", 0xFF111827),
    NamedBrandColor("Charcoal", 0xFF1E293B),
    NamedBrandColor("Graphite", 0xFF334155),
    NamedBrandColor("Pewter", 0xFF64748B),
    NamedBrandColor("Silver Slate", 0xFF94A3B8),
    NamedBrandColor("Platinum", 0xFFCBD5E1),
    NamedBrandColor("Titanium", 0xFFE2E8F0),
    NamedBrandColor("Crisp White", 0xFFFFFFFF),
    NamedBrandColor("Ice White", 0xFFF8FAFC),
    NamedBrandColor("Vintage Cream", 0xFFFDE68A),
    NamedBrandColor("Espresso Brown", 0xFF7C2D12)
)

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
        teamName = team.displayNickname(),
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
