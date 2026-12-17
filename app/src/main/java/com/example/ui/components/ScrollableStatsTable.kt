package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.*

data class TableColumn(
    val title: String,
    val width: Dp = 56.dp,
    val alignEnd: Boolean = true
)

data class StickyTableRow(
    val id: String,
    val stickyTitle: String,
    val stickySubtitle: String? = null,
    val team: com.example.model.Team? = null,
    val badgeColor: Color? = null,
    val cells: List<String>,
    val highlight: Boolean = false
)

/**
 * Horizontally scrollable data table with a sticky first column for mobile viewports.
 */
@Composable
fun ScrollableStatsTable(
    stickyHeader: String,
    stickyWidth: Dp = 128.dp,
    columns: List<TableColumn>,
    rows: List<StickyTableRow>,
    onRowClick: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val hScroll = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(BroadcastSurface)
            .border(1.dp, BroadcastBorder, RoundedCornerShape(10.dp))
    ) {
        // Header Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(BroadcastSurfaceElevated)
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stickyHeader,
                style = MaterialTheme.typography.labelMedium,
                color = BroadcastAmber,
                modifier = Modifier
                    .width(stickyWidth)
                    .padding(horizontal = 10.dp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(hScroll)
            ) {
                columns.forEach { col ->
                    Text(
                        text = col.title,
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary,
                        textAlign = if (col.alignEnd) TextAlign.End else TextAlign.Start,
                        modifier = Modifier
                            .width(col.width)
                            .padding(horizontal = 6.dp),
                        maxLines = 1
                    )
                }
            }
        }
        HorizontalDivider(color = BroadcastBorder, thickness = 1.dp)

        // Data Rows
        rows.forEachIndexed { idx, row ->
            val bg = when {
                row.highlight -> BroadcastAmberContainer.copy(alpha = 0.35f)
                idx % 2 == 1 -> Color(0xFF0D1424)
                else -> BroadcastSurface
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(bg)
                    .then(
                        if (onRowClick != null) {
                            Modifier
                                .minimumInteractiveComponentSize()
                                .clickable { onRowClick(row.id) }
                        } else Modifier
                    )
                    .padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Sticky First Column
                Row(
                    modifier = Modifier
                        .width(stickyWidth)
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (row.team != null) {
                        TeamLogo(team = row.team, size = 24.dp)
                        Spacer(Modifier.width(6.dp))
                    } else if (row.badgeColor != null) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(row.badgeColor)
                        )
                        Spacer(Modifier.width(6.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = row.stickyTitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (row.stickySubtitle != null) {
                            Text(
                                text = row.stickySubtitle,
                                style = MaterialTheme.typography.labelMedium,
                                color = TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Synchronized Horizontally Scrollable Cells
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(hScroll),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    columns.forEachIndexed { colIdx, col ->
                        val valText = row.cells.getOrElse(colIdx) { "-" }
                        Text(
                            text = valText,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextPrimary,
                            textAlign = if (col.alignEnd) TextAlign.End else TextAlign.Start,
                            modifier = Modifier
                                .width(col.width)
                                .padding(horizontal = 6.dp),
                            maxLines = 1
                        )
                    }
                }
            }
            if (idx < rows.lastIndex) {
                HorizontalDivider(color = BroadcastBorder.copy(alpha = 0.45f), thickness = 0.5.dp)
            }
        }
    }
}
