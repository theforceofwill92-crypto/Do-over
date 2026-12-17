package com.example.ui.modals

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.example.model.LeagueState
import com.example.ui.theme.*
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameOverModal(
    league: LeagueState,
    onArchiveAndStartNew: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = { /* Mandatory reset */ },
        sheetState = sheetState,
        containerColor = BroadcastSurface,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(BroadcastRedContainer)
                    .border(1.dp, BroadcastRed, RoundedCornerShape(8.dp))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.Gavel, contentDescription = null, tint = BroadcastRed)
                Spacer(Modifier.width(10.dp))
                Text("BOARD TERMINATION NOTICE", style = MaterialTheme.typography.titleLarge, color = BroadcastRed)
            }

            Text(
                text = "Commissioner ${league.commissionerName} Ousted",
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary
            )
            Text(
                text = league.firedReason ?: "The Board of Governors voted to relieve you of duty.",
                style = MaterialTheme.typography.bodyLarge,
                color = TextSecondary
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(BroadcastSurfaceElevated)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text("League: ${league.leagueName} (${league.sport.uppercase()})", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                Text("Seasons Completed: ${league.seasonsCompleted} • Championships: ${league.championshipsAwarded}", style = MaterialTheme.typography.bodyMedium, color = BroadcastAmber)
                Text(String.format(Locale.US, "Final Cash: $%.1fM • Peak Cash: $%.1fM", league.leagueCash, league.peakCash), style = MaterialTheme.typography.labelSmall, color = BroadcastSky)
            }

            Button(
                onClick = onArchiveAndStartNew,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                colors = ButtonDefaults.buttonColors(containerColor = BroadcastAmber, contentColor = BroadcastBg)
            ) {
                Text("ARCHIVE TENURE & START NEW LEAGUE", style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}
