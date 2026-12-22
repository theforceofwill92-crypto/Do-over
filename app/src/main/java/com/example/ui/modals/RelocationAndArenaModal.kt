package com.example.ui.modals

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.Stadium
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.LeagueState
import com.example.model.RelocationBid
import com.example.ui.theme.*
import com.example.util.BroadcastCue
import com.example.util.BroadcastFeedback

@Composable
fun RelocationAndArenaModal(
    league: LeagueState,
    onGenerateBid: () -> Unit,
    onApproveSubsidy: (String) -> Unit,
    onForcePrivate: (String) -> Unit,
    onApproveRelocation: (String) -> Unit,
    onRejectBid: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val view = LocalView.current
    val pending = league.pendingRelocationBids.filter { it.status == "PENDING" }
    val resolved = league.pendingRelocationBids.filter { it.status != "PENDING" }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .background(BroadcastBg)
                .safeDrawingPadding(),
            color = BroadcastBg
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(BroadcastSurface)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Stadium, contentDescription = "Arena & Relocation Desk", tint = BroadcastAmber, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("STADIUM & RELOCATION DESK", style = MaterialTheme.typography.labelMedium, color = BroadcastAmber)
                        }
                        Text("Arena Bids & Moves", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                        Text("${pending.size} pending petition(s) • Treasury: $${String.format("%.1f", league.leagueCash)}M", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_relocation_button")) {
                        Icon(Icons.Filled.Close, contentDescription = "Close Relocation Desk", tint = TextSecondary)
                    }
                }

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Button(
                            onClick = {
                                BroadcastFeedback.trigger(view, BroadcastCue.CLICK, league.soundEffectsEnabled, league.hapticsEnabled)
                                onGenerateBid()
                            },
                            enabled = pending.size < 3,
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("convene_arena_audit_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = BroadcastSky, contentColor = BroadcastBg)
                        ) {
                            Icon(Icons.Filled.LocationCity, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (pending.size >= 3) "Max 3 Active Bids on Docket" else "Convene Arena Funding Review")
                        }
                    }

                    if (pending.isEmpty()) {
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(BroadcastSurface)
                                    .border(1.dp, BroadcastBorder, RoundedCornerShape(12.dp))
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text("No Active Relocation Threats", style = MaterialTheme.typography.titleMedium, color = BroadcastEmerald)
                                Text("All current petitions are settled. Run an Arena Funding Review above to surface the next stadium battle or expansion city courtship.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                        }
                    } else {
                        items(pending, key = { it.id }) { bid ->
                            RelocationBidCard(
                                bid = bid,
                                onSubsidy = {
                                    BroadcastFeedback.trigger(view, BroadcastCue.GAVEL, league.soundEffectsEnabled, league.hapticsEnabled)
                                    onApproveSubsidy(bid.id)
                                },
                                onPrivate = {
                                    BroadcastFeedback.trigger(view, BroadcastCue.GAVEL, league.soundEffectsEnabled, league.hapticsEnabled)
                                    onForcePrivate(bid.id)
                                },
                                onRelocate = {
                                    BroadcastFeedback.trigger(view, BroadcastCue.RELOCATE, league.soundEffectsEnabled, league.hapticsEnabled)
                                    onApproveRelocation(bid.id)
                                },
                                onReject = {
                                    BroadcastFeedback.trigger(view, BroadcastCue.GAVEL, league.soundEffectsEnabled, league.hapticsEnabled)
                                    onRejectBid(bid.id)
                                }
                            )
                        }
                    }

                    if (resolved.isNotEmpty()) {
                        item { Text("RECENT DECISIONS", style = MaterialTheme.typography.labelMedium, color = TextMuted) }
                        items(resolved, key = { it.id }) { bid ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(BroadcastSurface)
                                    .border(1.dp, BroadcastBorder, RoundedCornerShape(10.dp))
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${bid.currentCity} ${bid.teamName} → ${bid.targetCity}", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                    Text("Owner ${if (bid.ownerApprovalDelta >= 0) "+" else ""}${bid.ownerApprovalDelta} • Fans ${if (bid.fanDelta >= 0) "+" else ""}${bid.fanDelta}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                }
                                Text(bid.status.replace("_", " "), style = MaterialTheme.typography.labelSmall, color = BroadcastSky)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RelocationBidCard(
    bid: RelocationBid,
    onSubsidy: () -> Unit,
    onPrivate: () -> Unit,
    onRelocate: () -> Unit,
    onReject: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(BroadcastSurface)
            .border(1.5.dp, BroadcastAmber.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("${bid.currentCity} ${bid.teamName}", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
            Text("${bid.currentStadiumStatus} • ${bid.stadiumAge}y", style = MaterialTheme.typography.labelSmall, color = BroadcastAmber)
        }
        Text("Threatening move to ${bid.targetCity} (${bid.targetMarketTier.uppercase()} market)", style = MaterialTheme.typography.labelMedium, color = BroadcastSky)
        Text(bid.reason, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = onSubsidy,
                modifier = Modifier.weight(1f).height(48.dp).testTag("bid_subsidy_${bid.id}"),
                colors = ButtonDefaults.buttonColors(containerColor = BroadcastAmber, contentColor = BroadcastBg),
                contentPadding = PaddingValues(horizontal = 6.dp)
            ) { Text("Public Deal (-$4M)", style = MaterialTheme.typography.labelSmall, maxLines = 1) }
            OutlinedButton(
                onClick = onPrivate,
                modifier = Modifier.weight(1f).height(48.dp).testTag("bid_private_${bid.id}"),
                contentPadding = PaddingValues(horizontal = 6.dp)
            ) { Text("Private Fund", style = MaterialTheme.typography.labelSmall, maxLines = 1) }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = onRelocate,
                modifier = Modifier.weight(1f).height(48.dp).testTag("bid_relocate_${bid.id}"),
                colors = ButtonDefaults.buttonColors(containerColor = BroadcastEmerald, contentColor = BroadcastBg),
                contentPadding = PaddingValues(horizontal = 6.dp)
            ) { Text("Approve Move", style = MaterialTheme.typography.labelSmall, maxLines = 1) }
            OutlinedButton(
                onClick = onReject,
                modifier = Modifier.weight(1f).height(48.dp).testTag("bid_reject_${bid.id}"),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = BroadcastRed),
                contentPadding = PaddingValues(horizontal = 6.dp)
            ) { Text("Block Move", style = MaterialTheme.typography.labelSmall, maxLines = 1) }
        }
    }
}
