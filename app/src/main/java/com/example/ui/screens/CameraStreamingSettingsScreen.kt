package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.AppSettings
import com.example.domain.model.CameraSourceType
import com.example.domain.model.YouTubeProfile
import com.example.ui.components.ConsoleCard
import com.example.ui.theme.BorderLight
import com.example.ui.theme.CardMuted
import com.example.ui.theme.CricketGreen
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.LiveGreenTint
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.SixPurple
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun CameraStreamingSettingsScreen(
    settings: AppSettings,
    onSaveSettings: (AppSettings) -> Unit,
    onTestNetworkSource: (String, (String) -> Unit) -> Unit,
    onDetectCameras: ((List<String>) -> Unit) -> Unit
) {
    var draft by remember(settings) { mutableStateOf(settings) }
    var probeStatus by remember { mutableStateOf<String?>(null) }
    var detectedList by remember { mutableStateOf<List<String>>(emptyList()) }
    var showYtKey by remember { mutableStateOf(false) }
    var showFbKey by remember { mutableStateOf(false) }

    LaunchedEffect(settings) {
        draft = settings
    }

    LazyColumn(
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("camera_streaming_screen")
    ) {
        // Camera Source Cards
        item {
            ConsoleCard(title = "Camera Source", headerColor = NavyPrimary, testTag = "camera_source_card") {
                CameraSourceType.entries.forEach { src ->
                    val selected = draft.cameraSourceType == src
                    Surface(
                        color = if (selected) LiveGreenTint else CardMuted,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, if (selected) CricketGreen else BorderLight),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { draft = draft.copy(cameraSourceType = src) }
                            .testTag("cam_source_${src.id}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(10.dp)
                        ) {
                            RadioButton(selected = selected, onClick = { draft = draft.copy(cameraSourceType = src) })
                            Column(modifier = Modifier.weight(1f)) {
                                Text(src.label, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = TextPrimary)
                                Text(src.subtitle, fontSize = 11.sp, color = TextSecondary)
                            }
                        }
                    }
                }

                if (draft.cameraSourceType == CameraSourceType.NETWORK_MJPEG || draft.cameraSourceType == CameraSourceType.LOCAL_LOOPBACK) {
                    OutlinedTextField(
                        value = draft.streamUrl,
                        onValueChange = { draft = draft.copy(streamUrl = it) },
                        label = { Text("MJPEG / IP Camera URL") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("stream_url_input")
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { onDetectCameras { detectedList = it } },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("detect_cameras_btn")
                    ) {
                        Icon(Icons.Filled.Search, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Detect Cameras")
                    }
                    OutlinedButton(
                        onClick = { onTestNetworkSource(draft.streamUrl) { probeStatus = it } },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("test_stream_endpoint_btn")
                    ) {
                        Icon(Icons.Filled.NetworkCheck, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Test URL")
                    }
                }

                if (probeStatus != null) {
                    Text("Endpoint Check: $probeStatus", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = NavyPrimary)
                }
                if (detectedList.isNotEmpty()) {
                    detectedList.forEach { cam ->
                        Text("• $cam", fontSize = 12.sp, color = CricketGreen, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // Video Quality & Broadcast Options
        item {
            ConsoleCard(title = "Video Quality & Overlay", testTag = "video_quality_card") {
                Text("Resolution", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf("1920x1080", "1280x720", "640x480").forEach { res ->
                        val active = draft.resolution == res
                        Surface(
                            color = if (active) NavyPrimary else CardMuted,
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, BorderLight),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { draft = draft.copy(resolution = res) }
                                .testTag("res_$res")
                        ) {
                            Text(
                                text = res,
                                color = if (active) Color.White else TextPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp)
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Compose Scoreboard Overlay on Preview", fontSize = 13.sp, color = TextPrimary)
                    Switch(
                        checked = draft.broadcastOverlay,
                        onCheckedChange = { draft = draft.copy(broadcastOverlay = it) }
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Local Test Mode (No RTMP broadcast)", fontSize = 13.sp, color = TextPrimary)
                    Switch(
                        checked = draft.testMode,
                        onCheckedChange = { draft = draft.copy(testMode = it) }
                    )
                }
            }
        }

        // YouTube & Facebook & Custom RTMP Profiles
        item {
            ConsoleCard(title = "YouTube, Facebook & RTMP Profiles", headerColor = GoldAccent, testTag = "rtmp_profiles_card") {
                Text("YouTube Streaming Profile", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                YouTubeProfile.entries.forEach { profile ->
                    val sel = draft.youtubeProfile == profile
                    Surface(
                        color = if (sel) LiveGreenTint else CardMuted,
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, if (sel) CricketGreen else BorderLight),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                draft = draft.copy(
                                    youtubeProfile = profile,
                                    fps = profile.fps,
                                    videoBitrateKbps = profile.bitrateKbps
                                )
                            }
                            .testTag("yt_profile_${profile.id}")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(8.dp)) {
                            RadioButton(selected = sel, onClick = { draft = draft.copy(youtubeProfile = profile) })
                            Text(profile.title, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                        }
                    }
                }

                OutlinedTextField(
                    value = draft.youtubeServerUrl,
                    onValueChange = { draft = draft.copy(youtubeServerUrl = it) },
                    label = { Text("YouTube RTMP Server") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = draft.youtubeStreamKey,
                    onValueChange = { draft = draft.copy(youtubeStreamKey = it) },
                    label = { Text("YouTube Stream Key") },
                    singleLine = true,
                    visualTransformation = if (showYtKey) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showYtKey = !showYtKey }) {
                            Icon(if (showYtKey) Icons.Filled.VisibilityOff else Icons.Filled.Visibility, contentDescription = "Toggle YouTube key")
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("youtube_stream_key_input")
                )
                OutlinedTextField(
                    value = draft.facebookStreamKey,
                    onValueChange = { draft = draft.copy(facebookStreamKey = it) },
                    label = { Text("Facebook Live Stream Key") },
                    singleLine = true,
                    visualTransformation = if (showFbKey) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showFbKey = !showFbKey }) {
                            Icon(if (showFbKey) Icons.Filled.VisibilityOff else Icons.Filled.Visibility, contentDescription = "Toggle Facebook key")
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = draft.customRtmpUrl,
                    onValueChange = { draft = draft.copy(customRtmpUrl = it) },
                    label = { Text("Custom RTMP Destination (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "Note: On-device MP4 VideoCapture works natively; live RTMP ingest keys are stored securely for studio relay.",
                    fontSize = 11.sp,
                    color = TextSecondary
                )
            }
        }

        // Ball Tracking & Pan-Tilt Hardware Settings
        item {
            ConsoleCard(title = "Ball Tracker & Hardware Tuning", headerColor = SixPurple, testTag = "tracker_tuning_card") {
                Text("Min Detection Confidence: ${(draft.minTrackConfidence * 100).toInt()}%", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Slider(
                    value = draft.minTrackConfidence,
                    onValueChange = { draft = draft.copy(minTrackConfidence = it) },
                    valueRange = 0.15f..0.80f
                )
                Text("Analysis Rate Cap: ${draft.aiMaxFps} FPS", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Slider(
                    value = draft.aiMaxFps.toFloat(),
                    onValueChange = { draft = draft.copy(aiMaxFps = it.toInt()) },
                    valueRange = 5f..30f
                )
                Text("Pan-Tilt Motor Interface", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf("none" to "Digital Zoom Only", "esp32_usb" to "ESP32 USB/BT").forEach { (id, label) ->
                        val active = draft.motorDriver == id
                        Surface(
                            color = if (active) NavyPrimary else CardMuted,
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, BorderLight),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { draft = draft.copy(motorDriver = id) }
                        ) {
                            Text(
                                text = label,
                                color = if (active) Color.White else TextPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }
        }

        // Save Settings Action
        item {
            Button(
                onClick = { onSaveSettings(draft) },
                colors = ButtonDefaults.buttonColors(containerColor = CricketGreen),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp)
                    .testTag("save_camera_settings_btn")
            ) {
                Icon(Icons.Filled.Save, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("SAVE CAMERA & STREAMING SETTINGS", modifier = Modifier.padding(vertical = 8.dp))
            }
        }
    }
}
