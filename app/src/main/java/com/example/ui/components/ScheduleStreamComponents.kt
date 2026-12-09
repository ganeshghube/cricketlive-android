package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.remote.StreamPlatform
import com.example.data.remote.StreamPrivacy
import com.example.data.remote.StreamSchedule
import com.example.data.remote.StreamStatus
import com.example.data.remote.UserChannelProfile
import com.example.domain.model.MatchState
import com.example.ui.theme.BarlowCondensedFamily
import com.example.ui.theme.BorderLight
import com.example.ui.theme.CardMuted
import com.example.ui.theme.CardWhite
import com.example.ui.theme.CricketGreen
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.LiveGreenTint
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WicketBgTint
import com.example.ui.theme.WicketRed
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

fun formatBroadcastDuration(totalSeconds: Long): String {
    val safe = totalSeconds.coerceAtLeast(0L)
    val hrs = safe / 3600L
    val mins = (safe % 3600L) / 60L
    val secs = safe % 60L
    return if (hrs > 0L) {
        String.format(Locale.US, "%02d:%02d:%02d", hrs, mins, secs)
    } else {
        String.format(Locale.US, "%02d:%02d", mins, secs)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateScheduleDialog(
    userProfile: UserChannelProfile?,
    activeMatch: MatchState?,
    onCreate: (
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
    onDismiss: () -> Unit
) {
    val defaultTitle = if (activeMatch?.isStarted == true) {
        "${activeMatch.batTeam} vs ${activeMatch.bowlTeam}"
    } else {
        ""
    }
    var title by remember { mutableStateOf(defaultTitle) }
    var teamA by remember { mutableStateOf(activeMatch?.batTeam ?: "") }
    var teamB by remember { mutableStateOf(activeMatch?.bowlTeam ?: "") }
    var platform by remember { mutableStateOf(StreamPlatform.YOUTUBE) }
    var privacy by remember { mutableStateOf(StreamPrivacy.PUBLIC) }
    var overlayEnabled by remember { mutableStateOf(true) }

    val initialCal = remember {
        Calendar.getInstance().apply {
            add(Calendar.MINUTE, 10)
        }
    }
    var selectedDateMillis by remember { mutableLongStateOf(initialCal.timeInMillis) }
    var selectedHour by remember { mutableStateOf(initialCal.get(Calendar.HOUR_OF_DAY)) }
    var selectedMinute by remember { mutableStateOf(initialCal.get(Calendar.MINUTE)) }

    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val dateFormatter = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
    val dateLabel = dateFormatter.format(Date(selectedDateMillis))
    val timeLabel = String.format(Locale.US, "%02d:%02d", selectedHour, selectedMinute)

    val combinedMillis = remember(selectedDateMillis, selectedHour, selectedMinute) {
        Calendar.getInstance().apply {
            timeInMillis = selectedDateMillis
            set(Calendar.HOUR_OF_DAY, selectedHour)
            set(Calendar.MINUTE, selectedMinute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    val resolvedChannelName = when (platform) {
        StreamPlatform.YOUTUBE -> userProfile?.youtubeChannelTitle?.ifBlank { userProfile.displayName } ?: "My YouTube Channel"
        StreamPlatform.FACEBOOK -> userProfile?.facebookPageName?.ifBlank { userProfile.displayName } ?: "My Facebook Page"
        StreamPlatform.CUSTOM_RTMP -> "Custom RTMP Server"
        StreamPlatform.LOCAL_STUDIO -> "Local MP4 Studio"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Create Live Schedule",
                fontFamily = BarlowCondensedFamily,
                fontWeight = FontWeight.Black,
                fontSize = 24.sp,
                color = NavyPrimary
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "Set your match title, date, time, and destination channel before hitting Stream.",
                    fontSize = 12.sp,
                    color = TextSecondary
                )

                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        validationError = null
                    },
                    label = { Text("Event Title") },
                    placeholder = { Text("e.g. Blues vs Ramblers") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("schedule_title_input")
                )

                if (activeMatch?.isStarted == true) {
                    OutlinedButton(
                        onClick = {
                            title = "${activeMatch.batTeam} vs ${activeMatch.bowlTeam}"
                            teamA = activeMatch.batTeam
                            teamB = activeMatch.bowlTeam
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("schedule_autofill_match_btn")
                    ) {
                        Text("Use Current Match: ${activeMatch.batTeam} vs ${activeMatch.bowlTeam}", fontSize = 12.sp)
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = teamA,
                        onValueChange = { teamA = it },
                        label = { Text("Team A") },
                        placeholder = { Text("Blues") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("schedule_team_a_input")
                    )
                    OutlinedTextField(
                        value = teamB,
                        onValueChange = { teamB = it },
                        label = { Text("Team B") },
                        placeholder = { Text("Ramblers") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("schedule_team_b_input")
                    )
                }

                // Date & Time Row
                Text("Date & Time", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = TextPrimary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { showDatePicker = true },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("schedule_pick_date_btn")
                    ) {
                        Icon(Icons.Filled.CalendarMonth, contentDescription = "Pick date", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(dateLabel, fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = { showTimePicker = true },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("schedule_pick_time_btn")
                    ) {
                        Icon(Icons.Filled.Schedule, contentDescription = "Pick time", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(timeLabel, fontSize = 12.sp)
                    }
                }

                // Quick time offset presets
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf("Now" to 0, "+15m" to 15, "+1h" to 60).forEach { (label, mins) ->
                        Surface(
                            color = CardMuted,
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, BorderLight),
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    val cal = Calendar.getInstance().apply { add(Calendar.MINUTE, mins) }
                                    selectedDateMillis = cal.timeInMillis
                                    selectedHour = cal.get(Calendar.HOUR_OF_DAY)
                                    selectedMinute = cal.get(Calendar.MINUTE)
                                }
                                .testTag("schedule_preset_${label.replace("+", "plus_")}")
                        ) {
                            Text(
                                text = label,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = NavyPrimary,
                                modifier = Modifier.padding(vertical = 8.dp, horizontal = 10.dp)
                            )
                        }
                    }
                }

                Text("Streaming Channel", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = TextPrimary)
                StreamPlatform.entries.chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        pair.forEach { plat ->
                            val selected = platform == plat
                            Surface(
                                color = if (selected) LiveGreenTint else CardMuted,
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(1.dp, if (selected) CricketGreen else BorderLight),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { platform = plat }
                                    .testTag("schedule_platform_${plat.name.lowercase()}")
                            ) {
                                Text(
                                    text = plat.label,
                                    color = if (selected) CricketGreen else TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }
                }
                Text(
                    text = "Target: $resolvedChannelName",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = NavyPrimary
                )

                Text("Privacy", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = TextPrimary)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    StreamPrivacy.entries.forEach { priv ->
                        val selected = privacy == priv
                        Surface(
                            color = if (selected) NavyPrimary else CardMuted,
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, BorderLight),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { privacy = priv }
                                .testTag("schedule_privacy_${priv.name.lowercase()}")
                        ) {
                            Text(
                                text = priv.label,
                                color = if (selected) Color.White else TextPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Include Live Scoreboard Overlay", fontSize = 12.sp, color = TextPrimary)
                    Switch(
                        checked = overlayEnabled,
                        onCheckedChange = { overlayEnabled = it }
                    )
                }

                if (validationError != null) {
                    Text(
                        text = validationError.orEmpty(),
                        color = WicketRed,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val clean = title.trim()
                    if (clean.isEmpty()) {
                        validationError = "Please enter an event title (e.g. Blues vs Ramblers)"
                        return@Button
                    }
                    onCreate(
                        clean,
                        teamA.trim(),
                        teamB.trim(),
                        combinedMillis,
                        dateLabel,
                        timeLabel,
                        platform,
                        privacy,
                        resolvedChannelName,
                        overlayEnabled
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = CricketGreen),
                modifier = Modifier.testTag("confirm_create_schedule_btn")
            ) {
                Text("Save Schedule")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.testTag("cancel_create_schedule_btn")) {
                Text("Cancel")
            }
        }
    )

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = selectedDateMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { selectedDateMillis = it }
                        showDatePicker = false
                    }
                ) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showTimePicker) {
        val timePickerState = rememberTimePickerState(
            initialHour = selectedHour,
            initialMinute = selectedMinute,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("Select Broadcast Time", fontWeight = FontWeight.Bold) },
            text = { TimePicker(state = timePickerState) },
            confirmButton = {
                TextButton(
                    onClick = {
                        selectedHour = timePickerState.hour
                        selectedMinute = timePickerState.minute
                        showTimePicker = false
                    }
                ) { Text("Set Time") }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun LiveSchedulePickerDialog(
    schedules: List<StreamSchedule>,
    selectedScheduleId: String?,
    onSelectSchedule: (StreamSchedule) -> Unit,
    onCreateNewClick: () -> Unit,
    onDeleteSchedule: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Go Live — Select Schedule",
                fontFamily = BarlowCondensedFamily,
                fontWeight = FontWeight.Black,
                fontSize = 23.sp,
                color = NavyPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onCreateNewClick,
                    colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("picker_new_schedule_btn")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Create schedule")
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Create New Live Schedule")
                }

                if (schedules.isEmpty()) {
                    Text(
                        text = "No schedules yet. Create a schedule (for example: Blues vs Ramblers) with date & time, then tap STREAM.",
                        fontSize = 13.sp,
                        color = TextSecondary
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.heightIn(max = 300.dp)
                    ) {
                        items(schedules, key = { it.id }) { sched ->
                            ScheduleRowCard(
                                schedule = sched,
                                selected = sched.id == selectedScheduleId,
                                onSelect = { onSelectSchedule(sched) },
                                onDelete = { onDeleteSchedule(sched.id) }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.testTag("close_schedule_picker_btn")) {
                Text("Close")
            }
        }
    )
}

@Composable
fun ScheduleRowCard(
    schedule: StreamSchedule,
    selected: Boolean,
    onSelect: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isLive = schedule.statusEnum == StreamStatus.LIVE
    val isEnded = schedule.statusEnum == StreamStatus.ENDED
    val borderColor = when {
        isLive -> WicketRed
        selected -> CricketGreen
        else -> BorderLight
    }
    val bgColor = when {
        isLive -> WicketBgTint
        selected -> LiveGreenTint
        else -> CardWhite
    }

    Surface(
        color = bgColor,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.5.dp, borderColor),
        modifier = modifier
            .fillMaxWidth()
            .clickable(enabled = !isEnded) { onSelect() }
            .testTag("schedule_item_${schedule.id}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(10.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.LiveTv,
                contentDescription = schedule.platformEnum.label,
                tint = if (isLive) WicketRed else NavyPrimary,
                modifier = Modifier.size(22.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = schedule.title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${schedule.scheduledDateLabel} · ${schedule.scheduledTimeLabel} · ${schedule.platformEnum.label}",
                    fontSize = 11.sp,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (schedule.channelName.isNotBlank()) {
                    Text(
                        text = "${schedule.channelName} · ${schedule.privacyEnum.label}",
                        fontSize = 11.sp,
                        color = TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            StatusPill(
                text = schedule.status,
                dotColor = when (schedule.statusEnum) {
                    StreamStatus.LIVE -> WicketRed
                    StreamStatus.SCHEDULED -> GoldAccent
                    StreamStatus.ENDED -> TextMuted
                },
                backgroundColor = CardWhite,
                textColor = TextPrimary
            )
            if (!isLive) {
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("delete_schedule_${schedule.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = "Delete schedule ${schedule.title}",
                        tint = TextMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
