package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.CrisisDirector
import com.example.ui.theme.*

/**
 * Reusable 3-mode Simulation Pace & Crisis Frequency selector
 * ('calm' | 'balanced' | 'chaos') used on New Game Setup and League Settings.
 */
@Composable
fun SimPaceSelector(
    selectedPace: String,
    onSelectPace: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeProfile = CrisisDirector.paceProfileFor(selectedPace)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(BroadcastSurface)
            .border(1.dp, BroadcastBorder, RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "SIMULATION PACE & CRISIS FREQUENCY",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = BroadcastAmber
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CrisisDirector.paceProfiles.forEach { profile ->
                val selected = activeProfile.id == profile.id
                val tint = when (profile.id) {
                    "calm" -> BroadcastEmerald
                    "chaos" -> BroadcastRed
                    else -> BroadcastSky
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) tint.copy(alpha = 0.2f) else BroadcastSurfaceElevated)
                        .border(if (selected) 1.5.dp else 1.dp, if (selected) tint else BroadcastBorder, RoundedCornerShape(10.dp))
                        .clickable { onSelectPace(profile.id) }
                        .testTag("sim_pace_${profile.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = profile.label,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = if (selected) tint else TextPrimary
                    )
                }
            }
        }
        Text(
            text = activeProfile.subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )
    }
}
