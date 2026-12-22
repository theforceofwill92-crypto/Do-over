package com.example.ui.modals

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Stadium
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.model.LeagueState
import com.example.ui.theme.*
import com.example.util.BroadcastCue
import com.example.util.BroadcastFeedback

/**
 * Clean modal hub sheet consolidating Commissioner Suite tools without
 * bloating the bottom navigation bar.
 */
@Composable
fun LeagueHubDrawer(
    league: LeagueState,
    onOpenAwardsGala: () -> Unit,
    onOpenBoardroom: () -> Unit,
    onOpenRelocation: () -> Unit,
    onOpenRivalries: () -> Unit,
    onOpenSaveSlots: () -> Unit,
    onDismiss: () -> Unit
) {
    val view = LocalView.current
    val pendingBids = league.pendingRelocationBids.count { it.status == "PENDING" }
    val hotRivalries = league.rivalries.count { it.heat >= 60 }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(BroadcastSurface)
                .border(1.dp, BroadcastBorder, RoundedCornerShape(16.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("COMMISSIONER SUITE", style = MaterialTheme.typography.labelSmall, color = BroadcastAmber)
                    Text("League Hub", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                }
                IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_hub_drawer_button")) {
                    Icon(Icons.Filled.Close, contentDescription = "Close League Hub", tint = TextSecondary)
                }
            }

            HubRow("Annual Awards Gala", "MVP, DPOY, ROY, All-League & History", Icons.Filled.EmojiEvents, BroadcastAmber, "hub_awards_button") {
                BroadcastFeedback.trigger(view, BroadcastCue.CLICK, league.soundEffectsEnabled, league.hapticsEnabled)
                onOpenAwardsGala()
            }
            HubRow("Board of Governors", "Owner blocs, vote odds & lobbying", Icons.Filled.Groups, BroadcastSky, "hub_boardroom_button") {
                BroadcastFeedback.trigger(view, BroadcastCue.CLICK, league.soundEffectsEnabled, league.hapticsEnabled)
                onOpenBoardroom()
            }
            HubRow(
                title = if (pendingBids > 0) "Arena & Relocation ($pendingBids)" else "Arena & Relocation",
                subtitle = "Stadium funding battles & franchise moves",
                icon = Icons.Filled.Stadium,
                accent = if (pendingBids > 0) BroadcastRed else BroadcastAmber,
                tag = "hub_relocation_button"
            ) {
                BroadcastFeedback.trigger(view, BroadcastCue.CLICK, league.soundEffectsEnabled, league.hapticsEnabled)
                onOpenRelocation()
            }
            HubRow(
                title = if (hotRivalries > 0) "Rivalries ($hotRivalries Hot)" else "Rivalries & Rematches",
                subtitle = "Head-to-head heat meters & streaks",
                icon = Icons.Filled.LocalFireDepartment,
                accent = BroadcastRed,
                tag = "hub_rivalries_button"
            ) {
                BroadcastFeedback.trigger(view, BroadcastCue.CLICK, league.soundEffectsEnabled, league.hapticsEnabled)
                onOpenRivalries()
            }
            HubRow(
                title = "Save Slots & Sound",
                subtitle = "4 dynasty slots • SFX ${if (league.soundEffectsEnabled) "ON" else "OFF"} • Haptics ${if (league.hapticsEnabled) "ON" else "OFF"}",
                icon = Icons.Filled.Save,
                accent = BroadcastEmerald,
                tag = "hub_saves_button"
            ) {
                BroadcastFeedback.trigger(view, BroadcastCue.CLICK, league.soundEffectsEnabled, league.hapticsEnabled)
                onOpenSaveSlots()
            }
        }
    }
}

@Composable
private fun HubRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    tag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(BroadcastSurfaceElevated)
            .border(1.dp, BroadcastBorder, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(24.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
    }
}
