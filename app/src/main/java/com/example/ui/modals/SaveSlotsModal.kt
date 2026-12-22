package com.example.ui.modals

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.LeaguePersistence
import com.example.model.LeagueState
import com.example.model.SaveSlotMeta
import com.example.ui.theme.*
import com.example.util.BroadcastCue
import com.example.util.BroadcastFeedback

@Composable
fun SaveSlotsModal(
    league: LeagueState,
    saveSlots: List<SaveSlotMeta>,
    onSaveToSlot: (String) -> Unit,
    onLoadSlot: (String) -> Unit,
    onDeleteSlot: (String) -> Unit,
    onStartNewInSlot: (String) -> Unit,
    onToggleSound: (Boolean) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val view = LocalView.current
    var pendingDeleteSlot by remember { mutableStateOf<String?>(null) }
    val slotMap = saveSlots.associateBy { it.slotId }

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
                            Icon(Icons.Filled.Save, contentDescription = "Dynasty Save Slots", tint = BroadcastEmerald, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("CAREERS & PREFERENCES", style = MaterialTheme.typography.labelMedium, color = BroadcastEmerald)
                        }
                        Text("Save Slots & Feedback", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_save_slots_button")) {
                        Icon(Icons.Filled.Close, contentDescription = "Close Save Slots", tint = TextSecondary)
                    }
                }

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Feedback Toggles
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(BroadcastSurface)
                                .border(1.dp, BroadcastBorder, RoundedCornerShape(12.dp))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("LIVE BROADCAST FEEDBACK", style = MaterialTheme.typography.labelSmall, color = BroadcastSky)
                            Row(
                                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.VolumeUp, contentDescription = null, tint = BroadcastSky, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("UI Sound Effects", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                }
                                Switch(
                                    checked = league.soundEffectsEnabled,
                                    onCheckedChange = { enabled ->
                                        onToggleSound(enabled)
                                        if (enabled) BroadcastFeedback.trigger(view, BroadcastCue.CLICK, true, false)
                                    },
                                    modifier = Modifier.testTag("toggle_sound_switch")
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.Vibration, contentDescription = null, tint = BroadcastAmber, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Tactile Haptics", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                }
                                Switch(
                                    checked = league.hapticsEnabled,
                                    onCheckedChange = { enabled ->
                                        onToggleHaptics(enabled)
                                        if (enabled) BroadcastFeedback.trigger(view, BroadcastCue.CLICK, false, true)
                                    },
                                    modifier = Modifier.testTag("toggle_haptics_switch")
                                )
                            }
                        }
                    }

                    item { Text("DYNASTY SAVE SLOTS (4)", style = MaterialTheme.typography.labelMedium, color = TextMuted) }

                    items(LeaguePersistence.ALL_SLOTS, key = { it }) { slotId ->
                        val meta = slotMap[slotId]
                        val slotLabel = "SLOT ${slotId.removePrefix("slot_")}"
                        val isActive = league.activeSaveSlotId == slotId
                        SaveSlotCard(
                            slotId = slotId,
                            slotLabel = slotLabel,
                            meta = meta,
                            isActive = isActive,
                            onSave = {
                                BroadcastFeedback.trigger(view, BroadcastCue.DRAFT_PICK, league.soundEffectsEnabled, league.hapticsEnabled)
                                onSaveToSlot(slotId)
                            },
                            onLoad = {
                                BroadcastFeedback.trigger(view, BroadcastCue.CLICK, league.soundEffectsEnabled, league.hapticsEnabled)
                                onLoadSlot(slotId)
                            },
                            onNew = {
                                BroadcastFeedback.trigger(view, BroadcastCue.CLICK, league.soundEffectsEnabled, league.hapticsEnabled)
                                onStartNewInSlot(slotId)
                            },
                            onDelete = { pendingDeleteSlot = slotId }
                        )
                    }
                }
            }
        }
    }

    pendingDeleteSlot?.let { slotToDelete ->
        AlertDialog(
            onDismissRequest = { pendingDeleteSlot = null },
            title = { Text("Delete Save Slot?") },
            text = { Text("Permanently remove the dynasty stored in ${slotToDelete.uppercase().replace("_", " ")}?") },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteSlot(slotToDelete)
                    pendingDeleteSlot = null
                }) { Text("Delete", color = BroadcastRed) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteSlot = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SaveSlotCard(
    slotId: String,
    slotLabel: String,
    meta: SaveSlotMeta?,
    isActive: Boolean,
    onSave: () -> Unit,
    onLoad: () -> Unit,
    onNew: () -> Unit,
    onDelete: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(BroadcastSurface)
            .border(1.dp, if (isActive) BroadcastEmerald else BroadcastBorder, RoundedCornerShape(12.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isActive) "$slotLabel • ACTIVE" else slotLabel,
                style = MaterialTheme.typography.labelSmall,
                color = if (isActive) BroadcastEmerald else TextMuted
            )
            if (meta != null) {
                IconButton(onClick = onDelete, modifier = Modifier.testTag("delete_$slotId")) {
                    Icon(Icons.Filled.Delete, contentDescription = "Delete $slotLabel", tint = BroadcastRed)
                }
            }
        }
        if (meta != null) {
            Text(meta.leagueName, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Text(
                "${meta.sport.replaceFirstChar { it.uppercase() }} • ${meta.year} Wk ${meta.week} • ${meta.teamsCount} teams • $${String.format("%.1f", meta.cashMillions)}M",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onSave,
                    modifier = Modifier.weight(1f).height(48.dp).testTag("save_$slotId"),
                    colors = ButtonDefaults.buttonColors(containerColor = BroadcastEmerald, contentColor = BroadcastBg)
                ) { Text("Save Here") }
                OutlinedButton(
                    onClick = onLoad,
                    enabled = !isActive,
                    modifier = Modifier.weight(1f).height(48.dp).testTag("load_$slotId")
                ) { Text(if (isActive) "Loaded" else "Switch") }
            }
        } else {
            Text("Empty Dynasty Slot", style = MaterialTheme.typography.titleSmall, color = TextSecondary)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onSave,
                    modifier = Modifier.weight(1f).height(48.dp).testTag("save_$slotId"),
                    colors = ButtonDefaults.buttonColors(containerColor = BroadcastSky, contentColor = BroadcastBg)
                ) { Text("Copy Current") }
                OutlinedButton(
                    onClick = onNew,
                    modifier = Modifier.weight(1f).height(48.dp).testTag("new_$slotId")
                ) { Text("New Career") }
            }
        }
    }
}
