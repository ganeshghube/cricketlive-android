package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.engine.MatchEvent
import com.example.domain.model.BatterRow
import com.example.domain.model.BowlerRow
import com.example.domain.model.DismissalType
import com.example.ui.theme.BarlowCondensedFamily
import com.example.ui.theme.BorderLight
import com.example.ui.theme.CardMuted
import com.example.ui.theme.CardWhite
import com.example.ui.theme.CricketGreen
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WicketRed

@Composable
fun ConsoleCard(
    title: String,
    modifier: Modifier = Modifier,
    headerColor: Color = NavyPrimary,
    testTag: String? = null,
    headerTrailing: @Composable (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = CardWhite),
        border = BorderStroke(1.dp, BorderLight),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier
            .fillMaxWidth()
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(headerColor)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Text(
                    text = title.uppercase(),
                    color = Color.White,
                    fontFamily = BarlowCondensedFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    letterSpacing = 1.1.sp,
                    modifier = Modifier.weight(1f)
                )
                if (headerTrailing != null) {
                    headerTrailing()
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                content = content
            )
        }
    }
}

@Composable
fun StatusPill(
    text: String,
    dotColor: Color,
    backgroundColor: Color,
    textColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = backgroundColor,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, dotColor.copy(alpha = 0.45f)),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(
                text = text,
                color = textColor,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun BowlerPickerDialog(
    bowlers: List<BowlerRow>,
    currentBowler: String,
    onSelectBowler: (name: String, midOver: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var midOver by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Select Next Bowler",
                fontFamily = BarlowCondensedFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
                color = NavyPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Over complete. Choose who bowls the next over:",
                    fontSize = 13.sp,
                    color = TextSecondary
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { midOver = !midOver }
                        .testTag("bowler_mid_over_checkbox")
                ) {
                    Checkbox(checked = midOver, onCheckedChange = { midOver = it })
                    Text("Mid-over change (keep over ball count)", fontSize = 13.sp, color = TextPrimary)
                }
                LazyColumn(
                    modifier = Modifier.heightIn(max = 260.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(bowlers) { bowler ->
                        val isCurrent = bowler.name == currentBowler
                        Surface(
                            color = if (isCurrent) CardMuted else CardWhite,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, if (isCurrent) GoldAccent else BorderLight),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectBowler(bowler.name, midOver) }
                                .testTag("pick_bowler_${bowler.name}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                            ) {
                                Text(
                                    text = bowler.name,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TextPrimary,
                                    fontSize = 14.sp
                                )
                                Text(
                                    text = "${bowler.oversDisplay} ov · ${bowler.wkts}-${bowler.runs}",
                                    color = TextSecondary,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.testTag("dismiss_bowler_dialog")) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun NewBatterPickerDialog(
    availableBatters: List<BatterRow>,
    outBatterName: String,
    isInjuryReplacement: Boolean,
    onSelectBatter: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isInjuryReplacement) "Replace Batter ($outBatterName)" else "New Batter In ($outBatterName Out)",
                fontFamily = BarlowCondensedFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 21.sp,
                color = WicketRed
            )
        },
        text = {
            if (availableBatters.isEmpty()) {
                Text("No remaining batters available in this squad.", color = TextSecondary)
            } else {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 280.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(availableBatters) { batter ->
                        Surface(
                            color = CardWhite,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, BorderLight),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectBatter(batter.name) }
                                .testTag("pick_new_batter_${batter.name}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                            ) {
                                Text(batter.name, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                                Text("Ready", color = CricketGreen, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.testTag("dismiss_new_batter_dialog")) {
                Text("Close")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WicketDismissalDialog(
    strikerName: String,
    fieldingPlayers: List<String>,
    onConfirmWicket: (DismissalType, String, Int, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedType by remember { mutableStateOf(DismissalType.BOWLED) }
    var fielder by remember { mutableStateOf(fieldingPlayers.firstOrNull() ?: "") }
    var runsOnBall by remember { mutableIntStateOf(0) }
    var creditBowler by remember { mutableStateOf(DismissalType.BOWLED.defaultCreditBowler) }
    var fielderExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Wicket — $strikerName",
                fontFamily = BarlowCondensedFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 22.sp,
                color = WicketRed
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Dismissal Method", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = TextPrimary)
                DismissalType.entries.chunked(2).forEach { pair ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        pair.forEach { dtype ->
                            val selected = selectedType == dtype
                            Surface(
                                color = if (selected) WicketRed else CardMuted,
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(1.dp, if (selected) WicketRed else BorderLight),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable {
                                        selectedType = dtype
                                        creditBowler = dtype.defaultCreditBowler
                                    }
                                    .testTag("wicket_type_${dtype.code}")
                            ) {
                                Text(
                                    text = dtype.label,
                                    color = if (selected) Color.White else TextPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }
                }

                if (selectedType.needsFielder) {
                    ExposedDropdownMenuBox(
                        expanded = fielderExpanded,
                        onExpandedChange = { fielderExpanded = it }
                    ) {
                        OutlinedTextField(
                            value = fielder,
                            onValueChange = { fielder = it },
                            label = { Text("Fielder / Keeper") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = fielderExpanded) },
                            singleLine = true,
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryEditable)
                                .fillMaxWidth()
                                .testTag("wicket_fielder_input")
                        )
                        ExposedDropdownMenu(
                            expanded = fielderExpanded,
                            onDismissRequest = { fielderExpanded = false }
                        ) {
                            fieldingPlayers.forEach { player ->
                                DropdownMenuItem(
                                    text = { Text(player) },
                                    onClick = {
                                        fielder = player
                                        fielderExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Runs on ball:", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                    listOf(0, 1, 2, 3).forEach { r ->
                        val sel = runsOnBall == r
                        Surface(
                            color = if (sel) NavyPrimary else CardMuted,
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, BorderLight),
                            modifier = Modifier
                                .clickable { runsOnBall = r }
                                .testTag("wicket_runs_$r")
                        ) {
                            Text(
                                text = "$r",
                                color = if (sel) Color.White else TextPrimary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { creditBowler = !creditBowler }
                        .testTag("wicket_credit_bowler_checkbox")
                ) {
                    Checkbox(checked = creditBowler, onCheckedChange = { creditBowler = it })
                    Text("Credit wicket to bowler", fontSize = 13.sp, color = TextPrimary)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmWicket(selectedType, fielder, runsOnBall, creditBowler) },
                colors = ButtonDefaults.buttonColors(containerColor = WicketRed),
                modifier = Modifier.testTag("confirm_wicket_button")
            ) {
                Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Confirm Out")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss, modifier = Modifier.testTag("cancel_wicket_button")) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun MatchEventDialog(
    event: MatchEvent,
    onStartSecondInnings: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Filled.EmojiEvents,
                contentDescription = null,
                tint = GoldAccent,
                modifier = Modifier.size(36.dp)
            )
        },
        title = {
            Text(
                text = when (event) {
                    is MatchEvent.FirstInningsComplete -> "End of 1st Innings"
                    is MatchEvent.MatchWon -> event.title
                },
                fontFamily = BarlowCondensedFamily,
                fontWeight = FontWeight.Black,
                fontSize = 24.sp,
                color = NavyPrimary
            )
        },
        text = {
            Text(
                text = when (event) {
                    is MatchEvent.FirstInningsComplete -> "${event.summary}\nReady to swap teams for the 2nd innings chase?"
                    is MatchEvent.MatchWon -> event.subtitle
                },
                color = TextPrimary,
                fontSize = 14.sp
            )
        },
        confirmButton = {
            if (event is MatchEvent.FirstInningsComplete) {
                Button(
                    onClick = onStartSecondInnings,
                    colors = ButtonDefaults.buttonColors(containerColor = CricketGreen),
                    modifier = Modifier.testTag("dialog_start_second_innings")
                ) {
                    Text("Start 2nd Innings")
                }
            } else {
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("dialog_match_won_ok")
                ) {
                    Text("Done")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.testTag("dialog_match_event_dismiss")) {
                Text("Close")
            }
        }
    )
}
