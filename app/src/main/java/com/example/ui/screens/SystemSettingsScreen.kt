package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.ConsoleCard
import com.example.ui.theme.BarlowCondensedFamily
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WicketRed
import com.example.ui.viewmodel.SystemMetricsUi
import java.util.Locale

@Composable
fun SystemSettingsScreen(
    metrics: SystemMetricsUi,
    onRefreshMetrics: () -> Unit,
    onClearMatchData: () -> Unit,
    onFactoryReset: () -> Unit
) {
    var showFactoryDialog by remember { mutableStateOf(false) }
    var resetPhrase by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        onRefreshMetrics()
    }

    if (showFactoryDialog) {
        val phraseMatches = resetPhrase.trim() == "FACTORY RESET"
        AlertDialog(
            onDismissRequest = {
                showFactoryDialog = false
                resetPhrase = ""
            },
            icon = { Icon(Icons.Filled.Warning, contentDescription = null, tint = WicketRed) },
            title = {
                Text("Confirm Factory Reset", fontFamily = BarlowCondensedFamily, fontWeight = FontWeight.Black, fontSize = 22.sp, color = WicketRed)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "This clears all match history, active squads, and app preferences. Recorded MP4 video files remain intact.",
                        fontSize = 13.sp,
                        color = TextPrimary
                    )
                    OutlinedTextField(
                        value = resetPhrase,
                        onValueChange = { resetPhrase = it },
                        label = { Text("Type FACTORY RESET to confirm") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("factory_reset_phrase_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showFactoryDialog = false
                        resetPhrase = ""
                        onFactoryReset()
                    },
                    enabled = phraseMatches,
                    colors = ButtonDefaults.buttonColors(containerColor = WicketRed),
                    modifier = Modifier.testTag("confirm_factory_reset_btn")
                ) { Text("Reset Everything") }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showFactoryDialog = false
                        resetPhrase = ""
                    }
                ) { Text("Cancel") }
            }
        )
    }

    LazyColumn(
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("system_settings_screen")
    ) {
        item {
            ConsoleCard(
                title = "Device Telemetry & Version",
                headerColor = NavyPrimary,
                testTag = "system_telemetry_card",
                headerTrailing = {
                    TextButton(onClick = onRefreshMetrics, modifier = Modifier.testTag("refresh_metrics_btn")) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Refresh telemetry", tint = androidx.compose.ui.graphics.Color.White)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Refresh", color = androidx.compose.ui.graphics.Color.White)
                    }
                }
            ) {
                MetricRow("App Version", "Cricket Live v${metrics.appVersion}")
                MetricRow("System Memory Used", "${metrics.memoryPercent}%")
                MetricRow("Battery Temperature", String.format(Locale.US, "%.1f °C", metrics.batteryTempC))
                MetricRow("Local Network IP", metrics.deviceIp)
            }
        }

        item {
            ConsoleCard(title = "Maintenance & Data", headerColor = WicketRed, testTag = "system_reset_card") {
                Text(
                    text = "Clear only the active live scoreboard or perform a full factory reset of squads and settings.",
                    fontSize = 12.sp,
                    color = TextSecondary
                )
                OutlinedButton(
                    onClick = onClearMatchData,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("clear_live_match_btn")
                ) {
                    Text("Clear Active Live Match Only", color = WicketRed, fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = { showFactoryDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = WicketRed),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("open_factory_reset_btn")
                ) {
                    Icon(Icons.Filled.DeleteForever, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Factory Reset App Data")
                }
            }
        }
    }
}

@Composable
private fun MetricRow(label: String, value: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Text(label, fontSize = 13.sp, color = TextSecondary, fontWeight = FontWeight.Medium)
        Text(value, fontSize = 13.sp, color = TextPrimary, fontWeight = FontWeight.Bold)
    }
}
