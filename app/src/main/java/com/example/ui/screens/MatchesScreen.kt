package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.example.domain.model.BatterRow
import com.example.domain.model.BowlerRow
import com.example.domain.model.LocalRecordingFile
import com.example.domain.model.SavedMatchSummary
import com.example.ui.components.ConsoleCard
import com.example.ui.theme.BarlowCondensedFamily
import com.example.ui.theme.BorderLight
import com.example.ui.theme.CardMuted
import com.example.ui.theme.CricketGreen
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WicketRed
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MatchesScreen(
    matchHistory: List<SavedMatchSummary>,
    recordings: List<LocalRecordingFile>,
    onResumeMatch: (SavedMatchSummary) -> Unit,
    onDeleteMatch: (String) -> Unit,
    onCreateExportFile: suspend (SavedMatchSummary, String) -> File,
    onRefreshRecordings: () -> Unit,
    onDeleteRecording: (String) -> Unit,
    onGoToScoring: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var viewingScorecard by remember { mutableStateOf<SavedMatchSummary?>(null) }

    if (viewingScorecard != null) {
        val summary = viewingScorecard!!
        SavedScorecardDialog(
            summary = summary,
            onExport = { fmt ->
                scope.launch {
                    runCatching {
                        val file = onCreateExportFile(summary, fmt)
                        shareFile(
                            context,
                            file,
                            when (fmt) {
                                "json" -> "application/json"
                                "csv" -> "text/csv"
                                else -> "text/html"
                            }
                        )
                    }.onFailure {
                        Toast.makeText(context, "Unable to export scorecard: ${it.localizedMessage}", Toast.LENGTH_SHORT).show()
                    }
                }
            },
            onDismiss = { viewingScorecard = null }
        )
    }

    LazyColumn(
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("matches_screen")
    ) {
        // Saved Match History
        item {
            ConsoleCard(title = "Saved Match History (${matchHistory.size})", headerColor = NavyPrimary, testTag = "saved_matches_card") {
                if (matchHistory.isEmpty()) {
                    Text(
                        text = "No saved matches yet. Initialize and score a match to auto-save over-by-over.",
                        color = TextSecondary,
                        fontSize = 13.sp
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        matchHistory.forEach { summary ->
                            Surface(
                                color = CardMuted,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, BorderLight),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("match_card_${summary.id}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = summary.title,
                                                fontFamily = BarlowCondensedFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 18.sp,
                                                color = NavyPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${summary.dateLabel}${if (summary.venue.isNotBlank()) " · ${summary.venue}" else ""}",
                                                fontSize = 11.sp,
                                                color = TextSecondary
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = summary.score,
                                                fontFamily = BarlowCondensedFamily,
                                                fontWeight = FontWeight.Black,
                                                fontSize = 20.sp,
                                                color = CricketGreen
                                            )
                                            Text("${summary.overs} / ${summary.maxOvers} ov", fontSize = 11.sp, color = TextSecondary)
                                        }
                                    }

                                    if (summary.fullState.innings == 2) {
                                        Text(
                                            text = summary.fullState.resultSummary,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = GoldAccent
                                        )
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                        Button(
                                            onClick = { viewingScorecard = summary },
                                            colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("view_scorecard_${summary.id}")
                                        ) {
                                            Icon(Icons.Filled.TableChart, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Scorecard", fontSize = 12.sp)
                                        }
                                        Button(
                                            onClick = {
                                                onResumeMatch(summary)
                                                onGoToScoring()
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = CricketGreen),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("resume_match_${summary.id}")
                                        ) {
                                            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Resume", fontSize = 12.sp)
                                        }
                                        IconButton(
                                            onClick = { onDeleteMatch(summary.id) },
                                            modifier = Modifier.testTag("delete_match_${summary.id}")
                                        ) {
                                            Icon(Icons.Filled.Delete, contentDescription = "Delete match", tint = WicketRed)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Recorded MP4 Videos
        item {
            ConsoleCard(
                title = "Recorded Match Videos (${recordings.size})",
                headerColor = CricketGreen,
                testTag = "recordings_card",
                headerTrailing = {
                    IconButton(onClick = onRefreshRecordings, modifier = Modifier.testTag("refresh_recordings_btn")) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Refresh recordings", tint = Color.White)
                    }
                }
            ) {
                if (recordings.isEmpty()) {
                    Text(
                        text = "No recorded MP4 clips found yet. Start Phone Camera in Live Preview and tap Record MP4.",
                        color = TextSecondary,
                        fontSize = 13.sp
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        recordings.forEach { rec ->
                            val sizeMb = String.format(Locale.US, "%.1f MB", rec.sizeBytes / (1024.0 * 1024.0))
                            val dateStr = SimpleDateFormat("MMM d, HH:mm", Locale.US).format(Date(rec.modifiedMs))
                            Surface(
                                color = CardMuted,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, BorderLight),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("recording_${rec.name}")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.padding(10.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(rec.name, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("$sizeMb · $dateStr", fontSize = 11.sp, color = TextSecondary)
                                    }
                                    Row {
                                        IconButton(onClick = { playVideoFile(context, File(rec.path)) }) {
                                            Icon(Icons.Filled.PlayArrow, contentDescription = "Play video", tint = CricketGreen)
                                        }
                                        IconButton(onClick = { shareFile(context, File(rec.path), "video/mp4") }) {
                                            Icon(Icons.Filled.Share, contentDescription = "Share video", tint = NavyPrimary)
                                        }
                                        IconButton(onClick = { onDeleteRecording(rec.name) }) {
                                            Icon(Icons.Filled.Delete, contentDescription = "Delete video", tint = WicketRed)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SavedScorecardDialog(
    summary: SavedMatchSummary,
    onExport: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val st = summary.fullState
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(summary.title, fontFamily = BarlowCondensedFamily, fontWeight = FontWeight.Black, fontSize = 22.sp, color = NavyPrimary)
                Text("${summary.batTeam}: ${summary.score} (${summary.overs} ov)", fontSize = 13.sp, color = CricketGreen, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            LazyColumn(
                modifier = Modifier.heightIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    Text("${st.batTeam} BATTING", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = NavyPrimary)
                }
                items(st.batRows.filter { it.balls > 0 || it.out }) { b ->
                    BatterSummaryLine(b)
                }
                item {
                    HorizontalDivider()
                    Text("${st.bowlTeam} BOWLING", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = NavyPrimary)
                }
                items(st.bowlRows.filter { it.balls > 0 || it.runs > 0 }) { bw ->
                    BowlerSummaryLine(bw)
                }
                if (st.inn1BatRows.isNotEmpty()) {
                    item {
                        HorizontalDivider()
                        Text("1ST INNINGS — ${st.inn1Bat ?: ""}: ${st.inn1Score ?: ""}", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = GoldAccent)
                    }
                    items(st.inn1BatRows.filter { it.balls > 0 || it.out }) { b ->
                        BatterSummaryLine(b)
                    }
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(onClick = { onExport("csv") }, modifier = Modifier.testTag("export_csv_btn")) {
                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("CSV", fontSize = 11.sp)
                }
                OutlinedButton(onClick = { onExport("html") }, modifier = Modifier.testTag("export_html_btn")) {
                    Text("HTML", fontSize = 11.sp)
                }
                OutlinedButton(onClick = { onExport("json") }, modifier = Modifier.testTag("export_json_btn")) {
                    Text("JSON", fontSize = 11.sp)
                }
                TextButton(onClick = onDismiss) { Text("Close") }
            }
        }
    )
}

@Composable
private fun BatterSummaryLine(b: BatterRow) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(b.name, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = TextPrimary)
            if (b.howOut.isNotBlank()) Text(b.howOut, fontSize = 10.sp, color = TextSecondary)
        }
        Text("${b.runs} (${b.balls}) · SR ${b.strikeRate}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
    }
}

@Composable
private fun BowlerSummaryLine(bw: BowlerRow) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(bw.name, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = TextPrimary, modifier = Modifier.weight(1f))
        Text("${bw.oversDisplay} ov · ${bw.wkts}-${bw.runs} (Econ ${bw.economy})", fontSize = 12.sp, color = TextSecondary)
    }
}

private fun shareFile(context: Context, file: File, mimeType: String) {
    runCatching {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "Share ${file.name}").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }.onFailure {
        Toast.makeText(context, "No app available to share ${file.name}", Toast.LENGTH_SHORT).show()
    }
}

private fun playVideoFile(context: Context, file: File) {
    runCatching {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "video/mp4")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }.onFailure {
        Toast.makeText(context, "No video player found for ${file.name}", Toast.LENGTH_SHORT).show()
    }
}
