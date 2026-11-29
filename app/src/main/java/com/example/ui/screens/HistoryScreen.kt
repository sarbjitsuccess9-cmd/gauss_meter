package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.SavedReadingEntity
import com.example.domain.MagneticMath
import com.example.domain.MagneticUnit
import com.example.ui.theme.LedAmber
import com.example.ui.theme.LedRed
import com.example.ui.theme.LocalInstrumentPalette
import com.example.ui.theme.TabularReadoutStyle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    readings: List<SavedReadingEntity>,
    searchQuery: String,
    activeUnit: MagneticUnit,
    onSearchQueryChange: (String) -> Unit,
    onDeleteReading: (Long) -> Unit,
    onDeleteAll: () -> Unit,
    onExportCsv: () -> Unit,
    onBack: () -> Unit
) {
    val palette = LocalInstrumentPalette.current
    var showClearAllDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = palette.chassisBg,
        topBar = {
            TopAppBar(
                title = { Text("Saved Readings", style = MaterialTheme.typography.titleMedium) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("history_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Navigate back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = onExportCsv,
                        enabled = readings.isNotEmpty(),
                        modifier = Modifier.testTag("btn_export_csv")
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = "Export CSV")
                    }
                    IconButton(
                        onClick = { showClearAllDialog = true },
                        enabled = readings.isNotEmpty(),
                        modifier = Modifier.testTag("btn_clear_all_history")
                    ) {
                        Icon(Icons.Filled.DeleteSweep, contentDescription = "Delete all readings")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = palette.panelSurface,
                    titleContentColor = palette.textPrimary,
                    navigationIconContentColor = palette.textPrimary,
                    actionIconContentColor = palette.traceAccent
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                placeholder = { Text("Search by note, mode (DC/AC), or level...") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("history_search_input")
            )

            if (readings.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.History,
                            contentDescription = null,
                            tint = palette.textSecondary.copy(alpha = 0.5f),
                            modifier = Modifier.size(48.dp)
                        )
                        Text(
                            text = if (searchQuery.isBlank()) "No Saved Readings Yet" else "No Matching Readings",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary
                        )
                        Text(
                            text = "Tap SAVE on the meter deck to log a timestamped reading with X, Y, Z components and an optional note. Everything stays offline on your device.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(readings, key = { it.id }) { item ->
                        ReadingHistoryCard(
                            item = item,
                            unit = activeUnit,
                            onDelete = { onDeleteReading(item.id) }
                        )
                    }
                }
            }
        }
    }

    if (showClearAllDialog) {
        AlertDialog(
            onDismissRequest = { showClearAllDialog = false },
            title = { Text("Delete All Saved Readings?") },
            text = { Text("This permanently removes all locally logged readings from the device database.") },
            confirmButton = {
                Button(
                    onClick = {
                        showClearAllDialog = false
                        onDeleteAll()
                    }
                ) {
                    Text("Delete All")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearAllDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun ReadingHistoryCard(
    item: SavedReadingEntity,
    unit: MagneticUnit,
    onDelete: () -> Unit
) {
    val palette = LocalInstrumentPalette.current
    val dateStr = remember(item.timestampMillis) {
        SimpleDateFormat("yyyy-MM-dd  HH:mm:ss", Locale.US).format(Date(item.timestampMillis))
    }
    val mainStr = MagneticMath.formatReading(item.signalUt, unit)
    val levelColor = when (item.levelName) {
        "OVERLOAD", "DANGER", "HIGH" -> com.example.ui.theme.LedGreen
        "MEDIUM" -> com.example.ui.theme.LedYellow
        "LOW" -> com.example.ui.theme.LedAmber
        else -> LedRed
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(palette.panelSurface)
            .border(1.dp, palette.bezelHighlight.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "$mainStr ${unit.symbol}",
                    style = TabularReadoutStyle.copy(
                        fontSize = MaterialTheme.typography.headlineSmall.fontSize,
                        fontWeight = FontWeight.Bold
                    ),
                    color = levelColor
                )
                Text(
                    text = "$dateStr  ·  ${item.modeName}  ·  ${item.levelName}",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary
                )
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("delete_reading_${item.id}")
            ) {
                Icon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = "Delete reading",
                    tint = palette.textSecondary
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = String.format(
                Locale.US,
                "Mag: %.1f µT  |  Base: %.1f µT  |  X: %+.1f  Y: %+.1f  Z: %+.1f µT",
                item.magnitudeUt,
                item.baselineUt,
                item.xUt,
                item.yUt,
                item.zUt
            ),
            style = MaterialTheme.typography.bodySmall,
            color = palette.textPrimary
        )

        if (item.note.isNotBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Note: ${item.note}",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.traceAccent
            )
        }
    }
}
