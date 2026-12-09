package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.BroadcastOnHome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.example.camera.CameraController
import com.example.data.remote.StreamPlatform
import com.example.data.remote.StreamPrivacy
import com.example.data.remote.StreamSchedule
import com.example.data.remote.StreamStatus
import com.example.data.remote.UserChannelProfile
import com.example.domain.model.AnnouncementEvent
import com.example.domain.model.AppSettings
import com.example.domain.model.BallDetectionState
import com.example.domain.model.CameraSourceType
import com.example.domain.model.CommentaryEvent
import com.example.domain.model.MatchState
import com.example.domain.model.OverlayConfig
import com.example.domain.model.RecordingStatus
import com.example.domain.model.SquadConfig
import com.example.ui.components.AnnouncementOverlay
import com.example.ui.components.BroadcastScoreBar
import com.example.ui.components.BroadcastScorecardCard
import com.example.ui.components.CommentaryTickerBanner
import com.example.ui.components.ConsoleCard
import com.example.ui.components.CreateScheduleDialog
import com.example.ui.components.LiveSchedulePickerDialog
import com.example.ui.components.StatusPill
import com.example.ui.components.formatBroadcastDuration
import com.example.ui.theme.BorderLight
import com.example.ui.theme.BroadcastDarkBg
import com.example.ui.theme.CardMuted
import com.example.ui.theme.CardWhite
import com.example.ui.theme.CricketGreen
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldBright
import com.example.ui.theme.LiveGreenTint
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.SixPurple
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WicketBgTint
import com.example.ui.theme.WicketRed
import com.example.ui.viewmodel.BroadcastSessionUi
import com.example.ui.viewmodel.CameraRuntimeUi
import java.util.Locale

@Composable
fun LivePreviewScreen(
    cameraController: CameraController,
    cameraRuntime: CameraRuntimeUi,
    mjpegFrame: Bitmap?,
    ballDetection: BallDetectionState,
    settings: AppSettings,
    matchState: MatchState?,
    squadConfig: SquadConfig,
    overlayConfig: OverlayConfig,
    latestCommentary: CommentaryEvent?,
    activeAnnouncement: AnnouncementEvent?,
    recordingStatus: RecordingStatus,
    userProfile: UserChannelProfile?,
    schedules: List<StreamSchedule>,
    broadcastUi: BroadcastSessionUi,
    onStartCamera: () -> Unit,
    onStopCamera: () -> Unit,
    onCameraXReady: (Int, Int) -> Unit,
    onCameraXError: (String) -> Unit,
    onToggleBallTracking: () -> Unit,
    onToggleAutoZoom: () -> Unit,
    onCycleZoomSpeed: () -> Unit,
    onSetPitchHome: () -> Unit,
    onReturnToPitchHome: () -> Unit,
    onToggleRecording: (hasAudioPermission: Boolean) -> Unit,
    onTogglePauseRecording: () -> Unit,
    onDismissAnnouncement: () -> Unit,
    onSelectScorecardTab: (Int) -> Unit,
    onCloseScorecard: () -> Unit,
    onSelectSchedule: (String) -> Unit,
    onCreateSchedule: (
        title: String,
        teamA: String,
        teamB: String,
        scheduledAtMillis: Long,
        dateLabel: String,
        timeLabel: String,
        platform: StreamPlatform,
        privacy: StreamPrivacy,
        channelName: String,
        overlayEnabled: Boolean
    ) -> Unit,
    onStartStream: (StreamSchedule) -> Unit,
    onEndStream: () -> Unit,
    onDeleteSchedule: (String) -> Unit,
    onOpenChannelSettings: () -> Unit,
    onSwitchGoogleAccount: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasCameraPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    var hasAudioPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }

    var showSchedulePicker by remember { mutableStateOf(false) }
    var showCreateSchedule by remember { mutableStateOf(false) }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        hasCameraPerm = grants[Manifest.permission.CAMERA] == true || hasCameraPerm
        hasAudioPerm = grants[Manifest.permission.RECORD_AUDIO] == true || hasAudioPerm
        if (hasCameraPerm) {
            onStartCamera()
        } else {
            onCameraXError("Camera permission denied")
        }
    }

    val testVideoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val viewIntent = Intent(Intent.ACTION_VIEW, uri).apply {
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                setDataAndType(uri, "video/*")
            }
            runCatching { context.startActivity(viewIntent) }
        }
    }

    val isDeviceCamera = settings.cameraSourceType == CameraSourceType.DEVICE_REAR ||
        settings.cameraSourceType == CameraSourceType.DEVICE_FRONT

    var previewViewRef by remember { mutableStateOf<PreviewView?>(null) }

    DisposableEffect(cameraRuntime.running) {
        onDispose {
            if (!cameraRuntime.running) {
                previewViewRef = null
            }
        }
    }

    LaunchedEffect(cameraRuntime.running, previewViewRef, settings.cameraSourceType, settings.resolution, hasCameraPerm) {
        val pv = previewViewRef
        if (cameraRuntime.running && isDeviceCamera && hasCameraPerm && pv != null) {
            cameraController.bindCamera(
                lifecycleOwner = lifecycleOwner,
                previewView = pv,
                useFrontCamera = settings.cameraSourceType == CameraSourceType.DEVICE_FRONT,
                targetResolution = settings.resolution,
                onReady = onCameraXReady,
                onError = onCameraXError
            )
        }
    }

    val targetZoom = if (cameraRuntime.autoZoomEnabled && ballDetection.active) {
        ballDetection.zoomFactor
    } else 1.0f
    val zoomDurationMs = (420f / settings.zoomSpeed.multiplier).toInt().coerceIn(180, 1200)
    val animatedZoom by animateFloatAsState(
        targetValue = targetZoom,
        animationSpec = tween(durationMillis = zoomDurationMs),
        label = "autoZoom"
    )
    val focusX by animateFloatAsState(
        targetValue = if (cameraRuntime.autoZoomEnabled && ballDetection.detected) ballDetection.xNorm else 0.5f,
        animationSpec = tween(durationMillis = zoomDurationMs),
        label = "focusX"
    )
    val focusY by animateFloatAsState(
        targetValue = if (cameraRuntime.autoZoomEnabled && ballDetection.detected) ballDetection.yNorm else 0.5f,
        animationSpec = tween(durationMillis = zoomDurationMs),
        label = "focusY"
    )

    val liveSchedule = schedules.firstOrNull { it.id == broadcastUi.liveScheduleId || it.statusEnum == StreamStatus.LIVE }
    val queuedSchedule = liveSchedule ?: schedules.firstOrNull { it.id == broadcastUi.selectedScheduleId }
        ?: schedules.firstOrNull { it.statusEnum == StreamStatus.SCHEDULED }
    val isLiveStreaming = liveSchedule != null

    LazyColumn(
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("live_preview_screen")
    ) {
        // Connected Broadcaster Channel Header (Google SSO + Facebook status)
        item {
            Surface(
                color = CardWhite,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, BorderLight),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("preview_channel_banner")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(10.dp)
                ) {
                    if (!userProfile?.photoUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = userProfile?.photoUrl,
                            contentDescription = "Broadcaster profile photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.AccountCircle,
                            contentDescription = "Broadcaster account",
                            tint = NavyPrimary,
                            modifier = Modifier.size(38.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = userProfile?.displayName?.ifBlank { "Signed-In Broadcaster" } ?: "Signed-In Broadcaster",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val profile = userProfile
                        val fbLabel = if (profile?.facebookConnected == true) {
                            "FB: ${profile.facebookPageName.ifBlank { "Linked" }}"
                        } else {
                            "FB: Link in Channels"
                        }
                        Text(
                            text = "YT: ${profile?.youtubeChannelTitle?.ifBlank { "My Channel" } ?: "My Channel"} · $fbLabel",
                            fontSize = 11.sp,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    OutlinedButton(
                        onClick = onOpenChannelSettings,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("preview_channels_btn")
                    ) {
                        Text("Channels", fontSize = 11.sp)
                    }
                    OutlinedButton(
                        onClick = onSwitchGoogleAccount,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("preview_switch_account_btn")
                    ) {
                        Icon(Icons.Filled.SwapHoriz, contentDescription = "Switch Google account", modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        // 16:9 Live Preview Stage + Broadcast HUD Overlay
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(12.dp))
                    .clipToBounds()
                    .background(BroadcastDarkBg)
                    .testTag("preview_stage")
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = animatedZoom
                            scaleY = animatedZoom
                            transformOrigin = TransformOrigin(focusX.coerceIn(0.15f, 0.85f), focusY.coerceIn(0.15f, 0.85f))
                        }
                ) {
                    if (cameraRuntime.running && isDeviceCamera && hasCameraPerm) {
                        AndroidView(
                            factory = { ctx ->
                                PreviewView(ctx).apply {
                                    implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                                    scaleType = PreviewView.ScaleType.FILL_CENTER
                                    previewViewRef = this
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    } else if (cameraRuntime.running && mjpegFrame != null) {
                        Image(
                            bitmap = mjpegFrame.asImageBitmap(),
                            contentDescription = "Network camera live stream",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Filled.Videocam,
                                    contentDescription = "Camera standby",
                                    tint = Color.White.copy(alpha = 0.5f),
                                    modifier = Modifier.size(44.dp)
                                )
                                Text(
                                    text = cameraRuntime.error ?: "Tap LIVE to schedule, then STREAM to go live",
                                    color = Color.White.copy(alpha = 0.78f),
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }

                    if (ballDetection.active) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            if (ballDetection.detected) {
                                val cx = ballDetection.xNorm * size.width
                                val cy = ballDetection.yNorm * size.height
                                val rad = (ballDetection.radiusNorm * size.minDimension).coerceAtLeast(18f)
                                drawCircle(
                                    color = if (ballDetection.shotActive) WicketRed else GoldBright,
                                    radius = rad,
                                    center = Offset(cx, cy),
                                    style = Stroke(width = 4f)
                                )
                                val vxPx = ballDetection.vxNorm * size.width * 0.12f
                                val vyPx = ballDetection.vyNorm * size.height * 0.12f
                                drawLine(
                                    color = Color.Cyan,
                                    start = Offset(cx, cy),
                                    end = Offset(cx + vxPx, cy + vyPx),
                                    strokeWidth = 3f
                                )
                            }
                        }
                    }
                }

                // Top-left Live HUD pills
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                ) {
                    if (isLiveStreaming) {
                        StatusPill(
                            text = "ON AIR · ${formatBroadcastDuration(broadcastUi.elapsedSec)}",
                            dotColor = WicketRed,
                            backgroundColor = WicketRed.copy(alpha = 0.90f),
                            textColor = Color.White
                        )
                    }
                    StatusPill(
                        text = if (cameraRuntime.connected) "CAM ${cameraRuntime.resolutionLabel}" else cameraRuntime.statusLabel,
                        dotColor = if (cameraRuntime.connected) CricketGreen else GoldAccent,
                        backgroundColor = Color.Black.copy(alpha = 0.72f),
                        textColor = Color.White
                    )
                    if (recordingStatus == RecordingStatus.RECORDING || recordingStatus == RecordingStatus.PAUSED) {
                        StatusPill(
                            text = if (recordingStatus == RecordingStatus.RECORDING) "REC" else "PAUSED",
                            dotColor = WicketRed,
                            backgroundColor = Color.Black.copy(alpha = 0.78f),
                            textColor = Color.White
                        )
                    }
                    if (ballDetection.active) {
                        StatusPill(
                            text = "${ballDetection.fps.toInt()} FPS · ${String.format(Locale.US, "%.2fx", animatedZoom)}",
                            dotColor = if (ballDetection.detected) CricketGreen else GoldBright,
                            backgroundColor = Color.Black.copy(alpha = 0.72f),
                            textColor = Color.White
                        )
                    }
                }

                val activeMatch = matchState
                val showOverlayOnStream = (queuedSchedule?.overlayEnabled ?: true) &&
                    settings.broadcastOverlay && overlayConfig.showScoreBar && activeMatch?.isStarted == true
                if (showOverlayOnStream) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(6.dp)
                    ) {
                        CommentaryTickerBanner(commentary = latestCommentary)
                        BroadcastScoreBar(matchState = activeMatch, squadConfig = squadConfig, compact = true)
                    }
                }

                AnnouncementOverlay(
                    event = activeAnnouncement,
                    onDismiss = onDismissAnnouncement,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        // Prism-Style Live Schedule & Stream Control Card
        item {
            ConsoleCard(
                title = if (isLiveStreaming) "Broadcast On Air" else "Go Live & Schedule Stream",
                headerColor = if (isLiveStreaming) WicketRed else NavyPrimary,
                testTag = "prism_live_studio_card"
            ) {
                if (queuedSchedule != null) {
                    Surface(
                        color = if (isLiveStreaming) WicketBgTint else LiveGreenTint,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, if (isLiveStreaming) WicketRed else CricketGreen),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(10.dp)
                        ) {
                            Text(
                                text = queuedSchedule.title,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp,
                                color = TextPrimary
                            )
                            Text(
                                text = "${queuedSchedule.scheduledDateLabel} · ${queuedSchedule.scheduledTimeLabel} · ${queuedSchedule.platformEnum.label}",
                                fontSize = 12.sp,
                                color = TextSecondary
                            )
                            Text(
                                text = "Channel: ${queuedSchedule.channelName.ifBlank { "My Channel" }} (${queuedSchedule.privacyEnum.label})",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = NavyPrimary
                            )
                        }
                    }
                } else {
                    Surface(
                        color = CardMuted,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, BorderLight),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Tap LIVE to create a schedule (e.g. Blues vs Ramblers with date & time), then tap STREAM to start broadcasting.",
                            fontSize = 12.sp,
                            color = TextSecondary,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { showSchedulePicker = true },
                        enabled = !isLiveStreaming,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("prism_live_btn")
                    ) {
                        Icon(Icons.Filled.CalendarMonth, contentDescription = "Live schedule", modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (queuedSchedule == null) "LIVE (Schedule)" else "Change Schedule")
                    }

                    if (isLiveStreaming) {
                        Button(
                            onClick = onEndStream,
                            enabled = !broadcastUi.isBusy,
                            colors = ButtonDefaults.buttonColors(containerColor = WicketRed),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("prism_end_stream_btn")
                        ) {
                            Icon(Icons.Filled.Stop, contentDescription = "End stream")
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("END STREAM")
                        }
                    } else {
                        Button(
                            onClick = {
                                if (queuedSchedule == null || queuedSchedule.statusEnum == StreamStatus.ENDED) {
                                    showCreateSchedule = true
                                } else {
                                    if (!cameraRuntime.running) {
                                        if (isDeviceCamera && !hasCameraPerm) {
                                            cameraPermissionLauncher.launch(
                                                arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
                                            )
                                        } else {
                                            onStartCamera()
                                        }
                                    }
                                    onStartStream(queuedSchedule)
                                }
                            },
                            enabled = !broadcastUi.isBusy,
                            colors = ButtonDefaults.buttonColors(containerColor = CricketGreen),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("prism_stream_btn")
                        ) {
                            Icon(Icons.Filled.BroadcastOnHome, contentDescription = "Start stream")
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (queuedSchedule == null) "SCHEDULE & STREAM" else "STREAM")
                        }
                    }
                }
            }
        }

        if (settings.broadcastOverlay && overlayConfig.showScorecard && matchState?.isStarted == true) {
            item {
                BroadcastScorecardCard(
                    matchState = matchState,
                    activeTab = overlayConfig.scorecardTab,
                    onSelectTab = onSelectScorecardTab,
                    onClose = onCloseScorecard
                )
            }
        }

        // Camera & Recording Controls
        item {
            ConsoleCard(title = "Camera & MP4 Recording", headerColor = NavyPrimary, testTag = "preview_camera_controls") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            if (cameraRuntime.running) {
                                onStopCamera()
                            } else if (isDeviceCamera && !hasCameraPerm) {
                                cameraPermissionLauncher.launch(
                                    arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
                                )
                            } else {
                                onStartCamera()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (cameraRuntime.running) WicketRed else CricketGreen
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("toggle_camera_btn")
                    ) {
                        Icon(if (cameraRuntime.running) Icons.Filled.Stop else Icons.Filled.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (cameraRuntime.running) "Stop Camera" else "Start Camera")
                    }

                    Button(
                        onClick = {
                            if (!hasAudioPerm && isDeviceCamera) {
                                cameraPermissionLauncher.launch(arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO))
                            }
                            onToggleRecording(hasAudioPerm)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (recordingStatus == RecordingStatus.RECORDING || recordingStatus == RecordingStatus.PAUSED) WicketRed else NavyPrimary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("toggle_recording_btn")
                    ) {
                        Icon(Icons.Filled.FiberManualRecord, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            when (recordingStatus) {
                                RecordingStatus.RECORDING, RecordingStatus.PAUSED -> "Stop Rec"
                                RecordingStatus.STARTING -> "Starting..."
                                else -> "Record MP4"
                            }
                        )
                    }
                }

                if (recordingStatus == RecordingStatus.RECORDING || recordingStatus == RecordingStatus.PAUSED) {
                    OutlinedButton(
                        onClick = onTogglePauseRecording,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("pause_recording_btn")
                    ) {
                        Icon(if (recordingStatus == RecordingStatus.PAUSED) Icons.Filled.PlayArrow else Icons.Filled.Pause, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (recordingStatus == RecordingStatus.PAUSED) "Resume Recording" else "Pause Recording")
                    }
                }
            }
        }

        // Ball Tracking & Auto Zoom Card
        item {
            ConsoleCard(title = "Ball Tracking & Auto Zoom", headerColor = SixPurple, testTag = "preview_tracking_controls") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = onToggleBallTracking,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (ballDetection.active) CricketGreen else NavyPrimary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("toggle_ball_tracking_btn")
                    ) {
                        Icon(Icons.Filled.CenterFocusStrong, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (ballDetection.active) "Tracking ON" else "Start Tracking")
                    }
                    Button(
                        onClick = onToggleAutoZoom,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (cameraRuntime.autoZoomEnabled) GoldAccent else NavyPrimary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("toggle_auto_zoom_btn")
                    ) {
                        Icon(Icons.Filled.ZoomIn, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (cameraRuntime.autoZoomEnabled) "Auto Zoom ON" else "Auto Zoom")
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = onSetPitchHome,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("set_pitch_home_btn")
                    ) {
                        Icon(Icons.Filled.Home, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Pitch Home")
                    }
                    OutlinedButton(
                        onClick = onReturnToPitchHome,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("return_pitch_home_btn")
                    ) {
                        Text("Recenter 1x")
                    }
                    OutlinedButton(
                        onClick = onCycleZoomSpeed,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("cycle_zoom_speed_btn")
                    ) {
                        Text(settings.zoomSpeed.name.replace("_", " "), fontSize = 11.sp)
                    }
                }

                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Detected: ${if (ballDetection.detected) "${ballDetection.ballColor.uppercase()} (${(ballDetection.confidence * 100).toInt()}%)" else "Searching"}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary
                    )
                    Text(
                        text = "Hits ${ballDetection.hits} · Latency ${ballDetection.latencyMs}ms",
                        fontSize = 12.sp,
                        color = TextSecondary
                    )
                }

                OutlinedButton(
                    onClick = {
                        testVideoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("pick_test_video_btn")
                ) {
                    Icon(Icons.Filled.VideoFile, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Open Local Video Clip to Review")
                }
            }
        }
    }

    if (showSchedulePicker) {
        LiveSchedulePickerDialog(
            schedules = schedules,
            selectedScheduleId = queuedSchedule?.id,
            onSelectSchedule = { sched ->
                onSelectSchedule(sched.id)
                showSchedulePicker = false
            },
            onCreateNewClick = {
                showSchedulePicker = false
                showCreateSchedule = true
            },
            onDeleteSchedule = onDeleteSchedule,
            onDismiss = { showSchedulePicker = false }
        )
    }

    if (showCreateSchedule) {
        CreateScheduleDialog(
            userProfile = userProfile,
            activeMatch = matchState,
            onCreate = { title, teamA, teamB, atMillis, dateLbl, timeLbl, plat, priv, chan, overlay ->
                onCreateSchedule(title, teamA, teamB, atMillis, dateLbl, timeLbl, plat, priv, chan, overlay)
                showCreateSchedule = false
            },
            onDismiss = { showCreateSchedule = false }
        )
    }
}
