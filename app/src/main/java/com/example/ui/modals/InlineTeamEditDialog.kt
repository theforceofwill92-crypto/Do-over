package com.example.ui.modals

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.Team
import com.example.model.displayNickname
import com.example.ui.components.TeamLogo
import com.example.ui.components.extractTeamMonogram
import com.example.ui.theme.*

@Composable
fun InlineTeamEditDialog(
    team: Team,
    onSave: (teamId: String, newName: String, newNickname: String) -> Unit,
    onDismiss: () -> Unit
) {
    var nameInput by remember(team.id) { mutableStateOf(team.name) }
    var nicknameInput by remember(team.id) { mutableStateOf(team.displayNickname()) }
    val previewLabel = nicknameInput.ifBlank { nameInput.ifBlank { team.name } }
    val monogram = extractTeamMonogram(previewLabel)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BroadcastSurface,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Edit, contentDescription = "Edit Team", tint = BroadcastAmber)
                    Spacer(Modifier.width(8.dp))
                    Text("Edit Team Identity", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", tint = TextSecondary)
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(BroadcastBg)
                        .border(1.dp, BroadcastBorder, RoundedCornerShape(10.dp))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    TeamLogo(
                        teamName = previewLabel,
                        branding = team.branding,
                        size = 56.dp
                    )
                    Column {
                        Text("${team.city} ${nameInput.ifBlank { team.name }}", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text(
                            text = "Live Monogram: $monogram",
                            style = MaterialTheme.typography.labelSmall,
                            color = BroadcastEmerald
                        )
                    }
                }
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    label = { Text("Team Name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("inline_team_name_input")
                )
                OutlinedTextField(
                    value = nicknameInput,
                    onValueChange = { nicknameInput = it },
                    label = { Text("Team Nickname (updates logo monogram)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("inline_team_nickname_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanName = nameInput.trim().ifBlank { team.name }
                    val cleanNick = nicknameInput.trim().ifBlank { cleanName }
                    onSave(team.id, cleanName, cleanNick)
                },
                modifier = Modifier
                    .height(48.dp)
                    .testTag("save_inline_team_btn"),
                colors = ButtonDefaults.buttonColors(containerColor = BroadcastEmerald, contentColor = BroadcastBg)
            ) {
                Text("Save & Update Logo")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}
