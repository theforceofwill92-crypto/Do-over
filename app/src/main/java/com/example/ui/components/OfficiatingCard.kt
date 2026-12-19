package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.OfficiatingState
import com.example.ui.theme.*

@Composable
fun OfficiatingCard(
    officiating: OfficiatingState,
    onUpgradeReplayTech: () -> Unit,
    onAdjustPay: (Boolean) -> Unit,
    onReprimandCrew: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isUpgraded = officiating.replayTech == "Hawk-Eye / Sky Judge"
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(BroadcastSurface)
            .border(1.dp, if (isUpgraded) BroadcastEmerald else BroadcastBorder, RoundedCornerShape(10.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("OFFICIATING & REPLAY TECH", style = MaterialTheme.typography.labelMedium, color = BroadcastAmber)
        Text(
            text = "Tech: ${officiating.replayTech} • Crew Quality: ${officiating.crewQuality}% • Ref Union: ${officiating.refUnionHappiness}% • Blown Calls: ${officiating.blownCallCount}",
            style = MaterialTheme.typography.bodySmall,
            color = TextPrimary
        )
        Button(
            onClick = onUpgradeReplayTech,
            enabled = !isUpgraded,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("upgrade_replay_tech_btn"),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isUpgraded) BroadcastEmerald else BroadcastSky,
                contentColor = BroadcastBg
            )
        ) {
            Text(
                if (isUpgraded) "Hawk-Eye / Sky Judge Active ✓" else "Upgrade to Hawk-Eye / Sky Judge (-$6M)",
                style = MaterialTheme.typography.titleSmall
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { onAdjustPay(true) },
                modifier = Modifier.weight(1f).height(48.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = BroadcastEmerald)
            ) {
                Text("Raise Pay (-$3M)", style = MaterialTheme.typography.labelSmall)
            }
            OutlinedButton(
                onClick = onReprimandCrew,
                modifier = Modifier.weight(1f).height(48.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = BroadcastAmber)
            ) {
                Text("Reprimand Crew", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}
