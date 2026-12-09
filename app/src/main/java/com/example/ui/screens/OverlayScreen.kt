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
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.AnnouncementEvent
import com.example.domain.model.AppSettings
import com.example.domain.model.MatchState
import com.example.domain.model.OverlayConfig
import com.example.domain.model.SquadConfig
import com.example.ui.components.BroadcastScoreBar
import com.example.ui.components.BroadcastScorecardCard
import com.example.ui.components.ConsoleCard
import com.example.ui.theme.BorderLight
import com.example.ui.theme.BoundaryBlue
import com.example.ui.theme.CardMuted
import com.example.ui.theme.CricketGreen
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.SixPurple
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WicketRed

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OverlayScreen(
    matchState: MatchState?,
    squadConfig: SquadConfig,
    overlayConfig: OverlayConfig,
    settings: AppSettings,
    availableVoices: List<String>,
    activeAnnouncement: AnnouncementEvent?,
    onSetScoreBar: (Boolean) -> Unit,
    onSetScorecard: (Boolean) -> Unit,
    onSetScorecardTab: (Int) -> Unit,
    onToggleAutoOver: () -> Unit,
    onSetOverDuration: (Int) -> Unit,
    onToggleEventOverlay: (String) -> Unit,
    onToggleCommentary: () -> Unit,
    onSelectVoice: (String) -> Unit,
    onPreviewVoice: () -> Unit,
    onRefreshVoices: () -> Unit,
    onSendQuickAnnouncement: (kind: String, rain: Boolean) -> Unit,
    onSendCustomAnnouncement: (emoji: String, message: String, durationSec: Int, rain: Boolean) -> Unit,
    onDismissAnnouncement: () -> Unit
) {
    var customEmoji by remember { mutableStateOf("🎉") }
    var customMsg by remember { mutableStateOf("") }
    var customDuration by remember { mutableIntStateOf(10) }
    var rainEnabled by remember { mutableStateOf(true) }
    var voiceMenuExpanded by remember { mutableStateOf(false) }

    LazyColumn(
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("overlay_screen")
    ) {
        // Live Overlay Preview Card
        item {
            ConsoleCard(title = "Overlay Preview", headerColor = NavyPrimary, testTag = "overlay_preview_card") {
                if (matchState == null || !matchState.isStarted) {
                    Text("Initialize a match to preview live broadcast graphics.", color = TextSecondary, fontSize = 13.sp)
                } else {
                    if (overlayConfig.showScoreBar) {
                        BroadcastScoreBar(
                            matchState = matchState,
                            squadConfig = squadConfig,
                            compact = true,
                            onTapScorecard = { onSetScorecard(!overlayConfig.showScorecard) }
                        )
                    } else {
                        Text("Score Bar currently hidden.", color = TextSecondary, fontSize = 12.sp)
                    }
                    if (overlayConfig.showScorecard) {
                        BroadcastScorecardCard(
                            matchState = matchState,
                            activeTab = overlayConfig.scorecardTab,
                            onSelectTab = onSetScorecardTab,
                            onClose = { onSetScorecard(false) }
                        )
                    }
                }
            }
        }

        // Scoreboard & Event Controls
        item {
            ConsoleCard(title = "Broadcast Overlay Controls", testTag = "overlay_controls_card") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { onSetScoreBar(true) },
                        colors = ButtonDefaults.buttonColors(containerColor = if (overlayConfig.showScoreBar) CricketGreen else NavyPrimary),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("show_scorebar_btn")
                    ) { Text("Show Bar") }
                    OutlinedButton(
                        onClick = { onSetScoreBar(false) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("hide_scorebar_btn")
                    ) { Text("Hide Bar") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { onSetScorecard(true) },
                        colors = ButtonDefaults.buttonColors(containerColor = if (overlayConfig.showScorecard) CricketGreen else NavyPrimary),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("show_scorecard_btn")
                    ) { Text("Show Card") }
                    OutlinedButton(
                        onClick = { onSetScorecard(false) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("hide_scorecard_btn")
                    ) { Text("Hide Card") }
                }

                ToggleOptionRow(
                    title = "Auto Scorecard Every Over",
                    checked = overlayConfig.autoOverPopup,
                    onToggle = onToggleAutoOver,
                    tag = "toggle_auto_over_popup"
                )
                if (overlayConfig.autoOverPopup) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Duration:", fontSize = 12.sp, color = TextSecondary)
                        listOf(5, 8, 12, 15).forEach { sec ->
                            val active = overlayConfig.overPopupDurationSec == sec
                            Surface(
                                color = if (active) NavyPrimary else CardMuted,
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(1.dp, BorderLight),
                                modifier = Modifier
                                    .clickable { onSetOverDuration(sec) }
                                    .testTag("over_popup_dur_$sec")
                            ) {
                                Text(
                                    text = "${sec}s",
                                    color = if (active) Color.White else TextPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }

                ToggleOptionRow(
                    title = "Auto Wicket Celebration Banner",
                    checked = overlayConfig.autoWicketOverlay,
                    onToggle = { onToggleEventOverlay("wicket") },
                    tag = "toggle_auto_wicket"
                )
                ToggleOptionRow(
                    title = "Auto Six Celebration Banner",
                    checked = overlayConfig.autoSixOverlay,
                    onToggle = { onToggleEventOverlay("six") },
                    tag = "toggle_auto_six"
                )
                ToggleOptionRow(
                    title = "Auto Four Boundary Banner",
                    checked = overlayConfig.autoFourOverlay,
                    onToggle = { onToggleEventOverlay("four") },
                    tag = "toggle_auto_four"
                )
            }
        }

        // Live Commentary Audio (TTS)
        item {
            ConsoleCard(title = "Live Commentary Audio (TTS)", headerColor = SixPurple, testTag = "overlay_commentary_card") {
                ToggleOptionRow(
                    title = "Enable Spoken Ball-by-Ball Commentary",
                    checked = settings.commentaryEnabled,
                    onToggle = onToggleCommentary,
                    tag = "toggle_commentary_tts"
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExposedDropdownMenuBox(
                        expanded = voiceMenuExpanded,
                        onExpandedChange = { voiceMenuExpanded = it },
                        modifier = Modifier.weight(1f)
                    ) {
                        OutlinedTextField(
                            value = settings.commentaryVoiceName.ifBlank { "System Default Voice" },
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("TTS Voice") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = voiceMenuExpanded) },
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                                .testTag("tts_voice_dropdown")
                        )
                        ExposedDropdownMenu(
                            expanded = voiceMenuExpanded,
                            onDismissRequest = { voiceMenuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("System Default Voice") },
                                onClick = {
                                    onSelectVoice("")
                                    voiceMenuExpanded = false
                                }
                            )
                            availableVoices.take(25).forEach { v ->
                                DropdownMenuItem(
                                    text = { Text(v) },
                                    onClick = {
                                        onSelectVoice(v)
                                        voiceMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                    IconButton(onClick = onRefreshVoices, modifier = Modifier.testTag("refresh_tts_voices_btn")) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Refresh TTS voices")
                    }
                }
                OutlinedButton(
                    onClick = onPreviewVoice,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("preview_tts_voice_btn")
                ) {
                    Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Test Commentary Voice")
                }
            }
        }

        // Quick Fire & Custom Announcements
        item {
            ConsoleCard(title = "Announcements & Celebrations", headerColor = GoldAccent, testTag = "overlay_announcements_card") {
                ToggleOptionRow(
                    title = "Confetti / Particle Rain",
                    checked = rainEnabled,
                    onToggle = { rainEnabled = !rainEnabled },
                    tag = "toggle_rain_particles"
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    QuickBannerBtn("🏆 100", GoldAccent, Modifier.weight(1f), "ann_century") { onSendQuickAnnouncement("century", rainEnabled) }
                    QuickBannerBtn("⭐ 50", GoldAccent, Modifier.weight(1f), "ann_fifty") { onSendQuickAnnouncement("fifty", rainEnabled) }
                    QuickBannerBtn("🎩 Hat-Trick", SixPurple, Modifier.weight(1f), "ann_hattrick") { onSendQuickAnnouncement("hattrick", rainEnabled) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    QuickBannerBtn("💥 Wicket", WicketRed, Modifier.weight(1f), "ann_wicket") { onSendQuickAnnouncement("wicket", rainEnabled) }
                    QuickBannerBtn("🚀 Six!", SixPurple, Modifier.weight(1f), "ann_six") { onSendQuickAnnouncement("six", rainEnabled) }
                    QuickBannerBtn("🔥 Four!", BoundaryBlue, Modifier.weight(1f), "ann_four") { onSendQuickAnnouncement("four", rainEnabled) }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = customEmoji,
                        onValueChange = { customEmoji = it.take(4) },
                        label = { Text("Icon") },
                        singleLine = true,
                        modifier = Modifier
                            .width(76.dp)
                            .testTag("custom_ann_emoji")
                    )
                    OutlinedTextField(
                        value = customMsg,
                        onValueChange = { customMsg = it },
                        label = { Text("Custom Broadcast Message") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("custom_ann_message")
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(5, 10, 15).forEach { sec ->
                        val active = customDuration == sec
                        Surface(
                            color = if (active) NavyPrimary else CardMuted,
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, BorderLight),
                            modifier = Modifier
                                .clickable { customDuration = sec }
                                .testTag("custom_ann_dur_$sec")
                        ) {
                            Text(
                                text = "${sec}s",
                                color = if (active) Color.White else TextPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }
                    }
                    Button(
                        onClick = {
                            onSendCustomAnnouncement(customEmoji, customMsg, customDuration, rainEnabled)
                            customMsg = ""
                        },
                        enabled = customMsg.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = CricketGreen),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("send_custom_ann_btn")
                    ) {
                        Icon(Icons.Filled.Campaign, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Send Banner")
                    }
                }
                if (activeAnnouncement != null) {
                    OutlinedButton(
                        onClick = onDismissAnnouncement,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dismiss_active_ann_btn")
                    ) {
                        Icon(Icons.Filled.RecordVoiceOver, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Dismiss Active Banner (${activeAnnouncement.title})")
                    }
                }
            }
        }
    }
}

@Composable
private fun ToggleOptionRow(
    title: String,
    checked: Boolean,
    onToggle: () -> Unit,
    tag: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onToggle() }
            .padding(vertical = 2.dp)
            .testTag(tag)
    ) {
        Text(title, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = TextPrimary, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = { onToggle() })
    }
}

@Composable
private fun QuickBannerBtn(
    label: String,
    color: Color,
    modifier: Modifier,
    tag: String,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(containerColor = color),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
        modifier = modifier.testTag(tag)
    ) {
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}
