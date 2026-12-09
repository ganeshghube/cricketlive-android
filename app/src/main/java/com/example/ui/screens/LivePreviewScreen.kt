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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.camera.CameraController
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
import com.example.ui.components.StatusPill
import com.example.ui.theme.BarlowCondensedFamily
import com.example.ui.theme.BroadcastDarkBg
import com.example.ui.theme.CricketGreen
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldBright
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.SixPurple
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WicketRed
import com.example.ui.viewmodel.CameraRuntimeUi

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
    onCloseScorecard: () -> Unit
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

    DisposableEffect(Unit) {
        onDispose {
            // Keep clean lifecycle if user navigates away while recording isn't active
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

    LazyColumn(
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("live_preview_screen")
    ) {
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
                                    text = cameraRuntime.error ?: "Tap Start Camera to begin live feed",
                                    color = Color.White.copy(alpha = 0.78f),
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }

                    // Real-time Ball Tracking Bounding Box + Velocity Vector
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
                    StatusPill(
                        text = if (cameraRuntime.connected) "LIVE ${cameraRuntime.resolutionLabel}" else cameraRuntime.statusLabel,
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
                            text = "${ballDetection.fps.toInt()} FPS · ${String.format("%.2fx", animatedZoom)}",
                            dotColor = if (ballDetection.detected) CricketGreen else GoldBright,
                            backgroundColor = Color.Black.copy(alpha = 0.72f),
                            textColor = Color.White
                        )
                    }
                }

                // Live Broadcast Overlay inside Preview Stage
                if (settings.broadcastOverlay && overlayConfig.showScoreBar && matchState?.isStarted == true) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(6.dp)
                    ) {
                        CommentaryTickerBanner(commentary = latestCommentary)
                        BroadcastScoreBar(matchState = matchState, squadConfig = squadConfig, compact = true)
                    }
                }

                // Celebration Overlay inside Stage
                AnnouncementOverlay(
                    event = activeAnnouncement,
                    onDismiss = onDismissAnnouncement,
                    modifier = Modifier.fillMaxSize()
                )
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
                            .testTag("return_pitch_home_btn")
                    ) {
                        Text("Recenter 1x")
                    }
                    OutlinedButton(
                        onClick = onCycleZoomSpeed,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("cycle_zoom_speed_btn")
                    ) {
                        Text(settings.zoomSpeed.name.replace("_", " "), fontSize = 11.sp)
                    }
                }

                // Telemetry Summary
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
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
                        .testTag("pick_test_video_btn")
                ) {
                    Icon(Icons.Filled.VideoFile, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Open Local Video Clip to Review")
                }
            }
        }
    }
}
