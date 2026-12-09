package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsCricket
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.model.AppSettings
import com.example.domain.model.BallDetectionState
import com.example.domain.model.MatchState
import com.example.domain.model.RecordingStatus
import com.example.domain.model.SavedMatchSummary
import com.example.ui.components.ConsoleCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.ActiveBatBorder
import com.example.ui.theme.ActiveBatCream
import com.example.ui.theme.BarlowCondensedFamily
import com.example.ui.theme.BorderLight
import com.example.ui.theme.CardMuted
import com.example.ui.theme.CardWhite
import com.example.ui.theme.CricketGreen
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.LiveGreenTint
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.SixPurple
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WicketBgTint
import com.example.ui.theme.WicketRed

@Composable
fun DashboardScreen(
    matchState: MatchState?,
    settings: AppSettings,
    ballDetection: BallDetectionState,
    cameraConnected: Boolean,
    recordingStatus: RecordingStatus,
    latestHistoryMatch: SavedMatchSummary?,
    onNavigate: (String) -> Unit,
    onResumeMatch: (SavedMatchSummary) -> Unit,
    routes: DashboardRoutes
) {
    LazyColumn(
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("dashboard_screen")
    ) {
        // Stadium Hero Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
                    .clip(RoundedCornerShape(12.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_stadium_hero_1796833711316),
                    contentDescription = "Cricket stadium broadcast lights",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    NavyDeep.copy(alpha = 0.90f),
                                    NavyPrimary.copy(alpha = 0.65f),
                                    Color.Transparent
                                )
                            )
                        )
                        .padding(16.dp)
                ) {
                    Column(
                        verticalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusPill(
                                text = if (matchState?.isStarted == true) "MATCH LIVE" else "READY",
                                dotColor = if (matchState?.isStarted == true) CricketGreen else GoldAccent,
                                backgroundColor = Color.White.copy(alpha = 0.92f),
                                textColor = NavyDeep
                            )
                            StatusPill(
                                text = if (cameraConnected) "CAM ONLINE" else "CAM IDLE",
                                dotColor = if (cameraConnected) CricketGreen else TextMuted,
                                backgroundColor = Color.White.copy(alpha = 0.92f),
                                textColor = NavyDeep
                            )
                        }
                        Column {
                            Text(
                                text = "CRICKET LIVE STUDIO",
                                color = Color.White,
                                fontFamily = BarlowCondensedFamily,
                                fontWeight = FontWeight.Black,
                                fontSize = 26.sp
                            )
                            Text(
                                text = "Scorekeeping, ball tracking, commentary & live broadcast overlay",
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Unfinished Match Resume Banner
        if ((matchState == null || !matchState.isStarted) && latestHistoryMatch != null && !latestHistoryMatch.fullState.isMatchFinished) {
            item {
                Surface(
                    color = ActiveBatCream,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, ActiveBatBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("resume_match_banner")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "UNFINISHED MATCH FOUND",
                                fontFamily = BarlowCondensedFamily,
                                fontWeight = FontWeight.Bold,
                                color = GoldAccent,
                                fontSize = 13.sp
                            )
                            Text(
                                text = "${latestHistoryMatch.title} · ${latestHistoryMatch.score} (${latestHistoryMatch.overs} ov)",
                                fontWeight = FontWeight.SemiBold,
                                color = TextPrimary,
                                fontSize = 13.sp
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                onResumeMatch(latestHistoryMatch)
                                onNavigate(routes.scoring)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = CricketGreen),
                            modifier = Modifier.testTag("resume_latest_match_button")
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Resume")
                        }
                    }
                }
            }
        }

        // Active Match Summary Card
        item {
            ConsoleCard(
                title = if (matchState?.isStarted == true) "Current Live Match" else "No Active Match",
                headerColor = if (matchState?.isStarted == true) CricketGreen else NavyPrimary,
                testTag = "dashboard_live_match_card"
            ) {
                if (matchState != null && matchState.isStarted) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${matchState.batTeam} vs ${matchState.bowlTeam}",
                                fontFamily = BarlowCondensedFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp,
                                color = NavyPrimary
                            )
                            Text(
                                text = "Innings ${matchState.innings} · CRR ${matchState.crr}" +
                                    if (matchState.target > 0) " · Target ${matchState.target}" else "",
                                color = TextSecondary,
                                fontSize = 12.sp
                            )
                            if (matchState.location.isNotBlank() || matchState.ground.isNotBlank()) {
                                Text(
                                    text = listOf(matchState.ground, matchState.location).filter { it.isNotBlank() }.joinToString(", "),
                                    color = TextMuted,
                                    fontSize = 11.sp
                                )
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "${matchState.runs}/${matchState.wkts}",
                                fontFamily = BarlowCondensedFamily,
                                fontWeight = FontWeight.Black,
                                fontSize = 32.sp,
                                color = NavyPrimary
                            )
                            Text(
                                text = "${matchState.oversDisplay} / ${matchState.maxOvers} ov",
                                color = CricketGreen,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Button(
                            onClick = { onNavigate(routes.scoring) },
                            colors = ButtonDefaults.buttonColors(containerColor = CricketGreen),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("dashboard_open_scoring_btn")
                        ) {
                            Text("Open Scoring")
                        }
                        Button(
                            onClick = { onNavigate(routes.preview) },
                            colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("dashboard_open_preview_btn")
                        ) {
                            Text("Live Preview")
                        }
                    }
                } else {
                    Text(
                        text = "Configure squads, teams, overs, and venue in Setup Match to begin live scoring and overlay broadcast.",
                        color = TextSecondary,
                        fontSize = 13.sp
                    )
                    Button(
                        onClick = { onNavigate(routes.setup) },
                        colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dashboard_setup_match_btn")
                    ) {
                        Icon(Icons.Filled.Build, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Setup Match & Squads")
                    }
                }
            }
        }

        // Quick Actions Grid
        item {
            ConsoleCard(title = "Control Modules", testTag = "dashboard_actions_card") {
                val actions = listOf(
                    QuickActionItem("Setup Match", "Teams & 11-player squads", Icons.Filled.Build, NavyPrimary, routes.setup, "qa_setup"),
                    QuickActionItem("Scoring", "Ball-by-ball console", Icons.Filled.SportsCricket, CricketGreen, routes.scoring, "qa_scoring"),
                    QuickActionItem("Live Preview", "CameraX, Ball AI & MP4", Icons.Filled.Videocam, SixPurple, routes.preview, "qa_preview"),
                    QuickActionItem("Overlay & Audio", "Broadcast bar & commentary", Icons.Filled.Layers, GoldAccent, routes.overlay, "qa_overlay"),
                    QuickActionItem("Saved Matches", "Scorecards, CSV & MP4s", Icons.Filled.History, NavyPrimary, routes.matches, "qa_matches"),
                    QuickActionItem("Camera & RTMP", "Sources, YouTube & FB", Icons.Filled.CenterFocusStrong, WicketRed, routes.cameraSetup, "qa_camera"),
                    QuickActionItem("System", "Telemetry & factory reset", Icons.Filled.Settings, TextSecondary, routes.system, "qa_system")
                )
                actions.chunked(2).forEach { pair ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        pair.forEach { item ->
                            QuickActionTile(
                                item = item,
                                onClick = { onNavigate(item.route) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        // Live Subsystem Status Cards
        item {
            ConsoleCard(title = "System & Broadcast Status", testTag = "dashboard_status_card") {
                StatusDetailRow(
                    label = "Camera Source",
                    value = settings.cameraSourceType.label + if (cameraConnected) " (Connected)" else " (Idle)",
                    ok = cameraConnected
                )
                StatusDetailRow(
                    label = "Ball Tracking",
                    value = if (ballDetection.active) {
                        if (ballDetection.detected) "Locked (${ballDetection.ballColor}) · ${ballDetection.fps.toInt()} FPS"
                        else "Scanning · ${ballDetection.fps.toInt()} FPS"
                    } else "Standby",
                    ok = ballDetection.active
                )
                StatusDetailRow(
                    label = "MP4 Recording",
                    value = recordingStatus.name,
                    ok = recordingStatus == RecordingStatus.RECORDING
                )
                StatusDetailRow(
                    label = "YouTube / Facebook",
                    value = listOfNotNull(
                        if (settings.youtubeStreamKey.isNotBlank()) "YT Key Configured" else null,
                        if (settings.facebookStreamKey.isNotBlank()) "FB Key Configured" else null
                    ).ifEmpty { listOf("Keys Not Set (Local Mode)") }.joinToString(" · "),
                    ok = settings.youtubeStreamKey.isNotBlank() || settings.facebookStreamKey.isNotBlank()
                )
            }
        }
    }
}

data class DashboardRoutes(
    val setup: String,
    val scoring: String,
    val preview: String,
    val overlay: String,
    val matches: String,
    val cameraSetup: String,
    val system: String
)

private data class QuickActionItem(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val tint: Color,
    val route: String,
    val tag: String
)

@Composable
private fun QuickActionTile(
    item: QuickActionItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = CardMuted,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, BorderLight),
        modifier = modifier
            .clickable { onClick() }
            .testTag(item.tag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(12.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(item.tint.copy(alpha = 0.14f))
            ) {
                Icon(
                    imageVector = item.icon,
                    contentDescription = item.title,
                    tint = item.tint,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.subtitle,
                    fontSize = 11.sp,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun StatusDetailRow(label: String, value: String, ok: Boolean) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(if (ok) LiveGreenTint else CardMuted)
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextSecondary)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(
                imageVector = Icons.Filled.FiberManualRecord,
                contentDescription = null,
                tint = if (ok) CricketGreen else TextMuted,
                modifier = Modifier.size(9.dp)
            )
            Text(value, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
        }
    }
}
