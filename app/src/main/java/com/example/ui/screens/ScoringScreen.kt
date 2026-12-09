package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.engine.MatchEvent
import com.example.domain.model.BatterRow
import com.example.domain.model.DismissalType
import com.example.domain.model.ExtraType
import com.example.domain.model.MatchState
import com.example.domain.model.OverlayConfig
import com.example.domain.model.PendingScore
import com.example.domain.model.SquadConfig
import com.example.ui.components.BowlerPickerDialog
import com.example.ui.components.BroadcastScoreBar
import com.example.ui.components.ConsoleCard
import com.example.ui.components.MatchEventDialog
import com.example.ui.components.NewBatterPickerDialog
import com.example.ui.components.OverBallChip
import com.example.ui.components.WicketDismissalDialog
import com.example.ui.theme.ActiveBatBorder
import com.example.ui.theme.ActiveBatCream
import com.example.ui.theme.BarlowCondensedFamily
import com.example.ui.theme.BorderLight
import com.example.ui.theme.BoundaryBlue
import com.example.ui.theme.CardMuted
import com.example.ui.theme.CricketGreen
import com.example.ui.theme.ExtraOrange
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.SixPurple
import com.example.ui.theme.TestModeAmberBg
import com.example.ui.theme.TestModeAmberText
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WicketRed

@Composable
fun ScoringScreen(
    matchState: MatchState?,
    squadConfig: SquadConfig,
    overlayConfig: OverlayConfig,
    pendingScore: PendingScore,
    undoCount: Int,
    needsNewBowler: Boolean,
    needsNewBatterSlot: Int?,
    matchEvent: MatchEvent?,
    onStageRuns: (Int) -> Unit,
    onStageExtra: (ExtraType) -> Unit,
    onConfirmPending: () -> Unit,
    onClearPending: () -> Unit,
    onCommitWicket: (DismissalType, String, Int, Boolean) -> Unit,
    onSelectNewBatter: (String, Int, Boolean) -> Unit,
    onDismissNewBatterPicker: () -> Unit,
    onSelectBowler: (String, Boolean) -> Unit,
    onDismissBowlerPicker: () -> Unit,
    onChangeActiveBatter: (Int, String) -> Unit,
    onChangeActiveBowler: (String) -> Unit,
    onSwapStrike: () -> Unit,
    onUndo: () -> Unit,
    onSwapInnings: () -> Unit,
    onSetupManualTarget: (String, String, Int, Int, String, Int) -> Unit,
    onSaveManual: () -> Unit,
    onResetAll: () -> Unit,
    onDismissMatchEvent: () -> Unit,
    onGoToSetup: () -> Unit
) {
    var showWicketDialog by remember { mutableStateOf(false) }
    var manualReplaceSlot by remember { mutableStateOf<Int?>(null) }
    var showResetConfirm by remember { mutableStateOf(false) }
    var showManualTargetCard by remember { mutableStateOf(false) }

    if (showWicketDialog && matchState != null) {
        WicketDismissalDialog(
            strikerName = matchState.strikerName,
            fieldingPlayers = matchState.bowlRows.map { it.name },
            onConfirmWicket = { type, fielder, runs, credit ->
                showWicketDialog = false
                onCommitWicket(type, fielder, runs, credit)
            },
            onDismiss = { showWicketDialog = false }
        )
    }

    if (needsNewBowler && matchState != null) {
        BowlerPickerDialog(
            bowlers = matchState.bowlRows,
            currentBowler = matchState.bwn,
            onSelectBowler = onSelectBowler,
            onDismiss = onDismissBowlerPicker
        )
    }

    val activeReplaceSlot = needsNewBatterSlot ?: manualReplaceSlot
    if (activeReplaceSlot != null && matchState != null) {
        val isInjury = needsNewBatterSlot == null
        val available: List<BatterRow> = matchState.batRows.filter {
            !it.out && it.name != matchState.p1n && it.name != matchState.p2n
        }
        val replacedName = if (activeReplaceSlot == 1) matchState.p1n else matchState.p2n
        NewBatterPickerDialog(
            availableBatters = available,
            outBatterName = replacedName,
            isInjuryReplacement = isInjury,
            onSelectBatter = { chosen ->
                onSelectNewBatter(chosen, activeReplaceSlot, isInjury)
                manualReplaceSlot = null
            },
            onDismiss = {
                manualReplaceSlot = null
                onDismissNewBatterPicker()
            }
        )
    }

    if (matchEvent != null) {
        MatchEventDialog(
            event = matchEvent,
            onStartSecondInnings = onSwapInnings,
            onDismiss = onDismissMatchEvent
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("Reset Match Data?", fontWeight = FontWeight.Bold, color = WicketRed) },
            text = { Text("This clears the active live match state and undo history.") },
            confirmButton = {
                Button(
                    onClick = {
                        showResetConfirm = false
                        onResetAll()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = WicketRed),
                    modifier = Modifier.testTag("confirm_reset_match_btn")
                ) { Text("Clear Match") }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text("Cancel") }
            }
        )
    }

    LazyColumn(
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("scoring_screen")
    ) {
        if (matchState == null || !matchState.isStarted) {
            item {
                ConsoleCard(title = "No Active Match", testTag = "scoring_empty_card") {
                    Text(
                        text = "Initialize a match in Setup Match or configure a 2nd innings chase target directly below.",
                        color = TextSecondary,
                        fontSize = 13.sp
                    )
                    Button(
                        onClick = onGoToSetup,
                        colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("scoring_go_setup_btn")
                    ) {
                        Text("Go to Setup Match")
                    }
                }
            }
        } else {
            // Live Broadcast Scorebar Preview
            if (overlayConfig.showScoreBar) {
                item {
                    BroadcastScoreBar(matchState = matchState, squadConfig = squadConfig, compact = true)
                }
            }

            // Current Batters & Bowler Control Card
            item {
                ConsoleCard(
                    title = "${matchState.batTeam}  ${matchState.runs}/${matchState.wkts}  (${matchState.oversDisplay}/${matchState.maxOvers})",
                    headerColor = NavyPrimary,
                    testTag = "scoring_creased_card",
                    headerTrailing = {
                        IconButtonAction("Save", Icons.Filled.Save) { onSaveManual() }
                    }
                ) {
                    BatterSlotRow(
                        label = "Batter 1",
                        name = matchState.p1n,
                        runs = matchState.p1r,
                        balls = matchState.p1b,
                        isStriker = matchState.strikerSlot == 1,
                        options = matchState.batRows.filter { !it.out && it.name != matchState.p2n }.map { it.name },
                        onSelectName = { onChangeActiveBatter(1, it) },
                        onRetireReplace = { manualReplaceSlot = 1 },
                        tag = "batter1"
                    )
                    BatterSlotRow(
                        label = "Batter 2",
                        name = matchState.p2n,
                        runs = matchState.p2r,
                        balls = matchState.p2b,
                        isStriker = matchState.strikerSlot == 2,
                        options = matchState.batRows.filter { !it.out && it.name != matchState.p1n }.map { it.name },
                        onSelectName = { onChangeActiveBatter(2, it) },
                        onRetireReplace = { manualReplaceSlot = 2 },
                        tag = "batter2"
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(CardMuted)
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        var bowlExpanded by remember { mutableStateOf(false) }
                        Box(modifier = Modifier.weight(1f)) {
                            Column(
                                modifier = Modifier
                                    .clickable { bowlExpanded = true }
                                    .testTag("bowler_selector")
                            ) {
                                Text("CURRENT BOWLER (Tap to change)", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextSecondary)
                                Text(
                                    text = "${matchState.bwn.ifBlank { "Select Bowler" }} · ${matchState.bww}-${matchState.bwr} (${matchState.bwb / 6}.${matchState.bwb % 6})",
                                    fontWeight = FontWeight.Bold,
                                    color = NavyPrimary,
                                    fontSize = 14.sp
                                )
                            }
                            DropdownMenu(expanded = bowlExpanded, onDismissRequest = { bowlExpanded = false }) {
                                matchState.bowlRows.forEach { b ->
                                    DropdownMenuItem(
                                        text = { Text("${b.name} (${b.oversDisplay} ov, ${b.wkts}-${b.runs})") },
                                        onClick = {
                                            onChangeActiveBowler(b.name)
                                            bowlExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                        OutlinedButton(
                            onClick = onSwapStrike,
                            modifier = Modifier.testTag("swap_strike_btn")
                        ) {
                            Icon(Icons.Filled.SwapHoriz, contentDescription = "Swap striker", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Strike")
                        }
                    }

                    // This Over Ball Strip
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("This Over:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextSecondary)
                        if (matchState.recentBalls.isEmpty()) {
                            Text("New over ready", fontSize = 12.sp, color = TextSecondary)
                        } else {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                items(matchState.recentBalls) { b -> OverBallChip(b) }
                            }
                        }
                    }
                }
            }

            // Pending Score Review Card (Scorer Confirm CORRECT / INCORRECT)
            if (pendingScore.active) {
                item {
                    Surface(
                        color = TestModeAmberBg,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(2.dp, GoldAccent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pending_score_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column {
                                    Text(
                                        text = "PENDING BALL REVIEW",
                                        fontFamily = BarlowCondensedFamily,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 13.sp,
                                        color = TestModeAmberText
                                    )
                                    val desc = buildString {
                                        if (pendingScore.extraType != null) {
                                            append(pendingScore.extraType.label)
                                            if (pendingScore.batRuns > 0) append(" + ${pendingScore.batRuns} runs")
                                        } else {
                                            append("${pendingScore.batRuns} run${if (pendingScore.batRuns != 1) "s" else ""}")
                                        }
                                        append("  =  ${pendingScore.totalRuns} total")
                                    }
                                    Text(
                                        text = desc,
                                        fontFamily = BarlowCondensedFamily,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 22.sp,
                                        color = TextPrimary
                                    )
                                }
                                Text(
                                    text = if (pendingScore.isLegalBall) "Legal Ball" else "Extra (Re-bowl)",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = NavyPrimary
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(
                                    onClick = onConfirmPending,
                                    colors = ButtonDefaults.buttonColors(containerColor = CricketGreen),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("pending_confirm_correct_btn")
                                ) {
                                    Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("CORRECT", fontWeight = FontWeight.Bold)
                                }
                                Button(
                                    onClick = onClearPending,
                                    colors = ButtonDefaults.buttonColors(containerColor = WicketRed),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("pending_clear_incorrect_btn")
                                ) {
                                    Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("INCORRECT", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            // Scoring Pad: Runs, Wicket & Extras
            item {
                ConsoleCard(title = "Score Ball", headerColor = CricketGreen, testTag = "scoring_pad_card") {
                    Text("Bat Runs (Tap to stage -> tap CORRECT)", fontSize = 12.sp, color = TextSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        ScoreRunBtn("●", "0", NavyPrimary, Modifier.weight(1f), "run_0") { onStageRuns(0) }
                        ScoreRunBtn("1", "1", NavyPrimary, Modifier.weight(1f), "run_1") { onStageRuns(1) }
                        ScoreRunBtn("2", "2", NavyPrimary, Modifier.weight(1f), "run_2") { onStageRuns(2) }
                        ScoreRunBtn("3", "3", NavyPrimary, Modifier.weight(1f), "run_3") { onStageRuns(3) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        ScoreRunBtn("4", "FOUR", BoundaryBlue, Modifier.weight(1f), "run_4") { onStageRuns(4) }
                        ScoreRunBtn("6", "SIX", SixPurple, Modifier.weight(1f), "run_6") { onStageRuns(6) }
                        Button(
                            onClick = { showWicketDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = WicketRed),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .weight(1.4f)
                                .height(56.dp)
                                .testTag("wicket_button")
                        ) {
                            Text("WICKET", fontFamily = BarlowCondensedFamily, fontWeight = FontWeight.Black, fontSize = 18.sp)
                        }
                    }

                    Text("Extras (Combine with runs above if needed)", fontSize = 12.sp, color = TextSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        ExtraBtn("Wd", ExtraType.WD, Modifier.weight(1f), onStageExtra)
                        ExtraBtn("Nb", ExtraType.NB, Modifier.weight(1f), onStageExtra)
                        ExtraBtn("By", ExtraType.BY, Modifier.weight(1f), onStageExtra)
                        ExtraBtn("Lb", ExtraType.LB, Modifier.weight(1f), onStageExtra)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        ExtraBtn("Wd+By", ExtraType.WD_BY, Modifier.weight(1f), onStageExtra)
                        ExtraBtn("Wd+Lb", ExtraType.WD_LB, Modifier.weight(1f), onStageExtra)
                        ExtraBtn("Nb+By", ExtraType.NB_BY, Modifier.weight(1f), onStageExtra)
                        ExtraBtn("Nb+Lb", ExtraType.NB_LB, Modifier.weight(1f), onStageExtra)
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = onUndo,
                            enabled = undoCount > 0,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("undo_ball_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Undo ($undoCount)")
                        }
                        if (matchState.innings == 1) {
                            Button(
                                onClick = onSwapInnings,
                                colors = ButtonDefaults.buttonColors(containerColor = GoldAccent),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("start_second_innings_btn")
                            ) {
                                Text("2nd Innings", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                        OutlinedButton(
                            onClick = { showResetConfirm = true },
                            modifier = Modifier.testTag("reset_match_btn")
                        ) {
                            Text("Reset", color = WicketRed)
                        }
                    }
                }
            }
        }

        // Collapsible Manual 2nd-Innings Target Setup
        item {
            ConsoleCard(
                title = "Manual 2nd Innings Target Chase",
                headerColor = GoldAccent,
                testTag = "manual_target_card",
                headerTrailing = {
                    TextButton(
                        onClick = { showManualTargetCard = !showManualTargetCard },
                        modifier = Modifier.testTag("toggle_manual_target_btn")
                    ) {
                        Text(if (showManualTargetCard) "Hide" else "Configure", color = Color.White)
                    }
                }
            ) {
                if (!showManualTargetCard) {
                    Text(
                        text = "Tap Configure to enter a 1st innings opponent total directly and start chasing.",
                        fontSize = 12.sp,
                        color = TextSecondary
                    )
                } else {
                    ManualTargetForm(
                        defaultOpp = squadConfig.teamBName.ifBlank { "Opponent" },
                        defaultYours = squadConfig.teamAName.ifBlank { "Your Team" },
                        onApply = { opp, yours, runs, wkts, ovStr, maxOv ->
                            onSetupManualTarget(opp, yours, runs, wkts, ovStr, maxOv)
                            showManualTargetCard = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun IconButtonAction(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    TextButton(onClick = onClick, modifier = Modifier.testTag("save_match_manual_btn")) {
        Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text(label, color = Color.White, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun BatterSlotRow(
    label: String,
    name: String,
    runs: Int,
    balls: Int,
    isStriker: Boolean,
    options: List<String>,
    onSelectName: (String) -> Unit,
    onRetireReplace: () -> Unit,
    tag: String
) {
    var expanded by remember { mutableStateOf(false) }
    Surface(
        color = if (isStriker) ActiveBatCream else CardMuted,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, if (isStriker) ActiveBatBorder else BorderLight),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("${tag}_row")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            Box(modifier = Modifier.weight(1f)) {
                Column(
                    modifier = Modifier
                        .clickable { expanded = true }
                        .testTag("${tag}_selector")
                ) {
                    Text(
                        text = if (isStriker) "★ STRIKER ($label)" else "NON-STRIKER ($label)",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isStriker) GoldAccent else TextSecondary
                    )
                    Text(
                        text = "${name.ifBlank { "Batter" }}  $runs ($balls)",
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        fontSize = 15.sp
                    )
                }
                DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    options.forEach { n ->
                        DropdownMenuItem(
                            text = { Text(n) },
                            onClick = {
                                onSelectName(n)
                                expanded = false
                            }
                        )
                    }
                }
            }
            OutlinedButton(
                onClick = onRetireReplace,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier.testTag("${tag}_replace_btn")
            ) {
                Text("Replace", fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun ScoreRunBtn(
    mainText: String,
    subText: String,
    color: Color,
    modifier: Modifier,
    tag: String,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(containerColor = color),
        shape = RoundedCornerShape(8.dp),
        contentPadding = PaddingValues(vertical = 6.dp),
        modifier = modifier
            .height(56.dp)
            .testTag(tag)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(mainText, fontFamily = BarlowCondensedFamily, fontWeight = FontWeight.Black, fontSize = 20.sp)
            if (subText != mainText) {
                Text(subText, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun ExtraBtn(
    label: String,
    type: ExtraType,
    modifier: Modifier,
    onClick: (ExtraType) -> Unit
) {
    OutlinedButton(
        onClick = { onClick(type) },
        border = BorderStroke(1.dp, ExtraOrange),
        shape = RoundedCornerShape(6.dp),
        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 10.dp),
        modifier = modifier.testTag("extra_${type.code.lowercase()}")
    ) {
        Text(label, color = ExtraOrange, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
private fun ManualTargetForm(
    defaultOpp: String,
    defaultYours: String,
    onApply: (String, String, Int, Int, String, Int) -> Unit
) {
    var oppTeam by remember { mutableStateOf(defaultOpp) }
    var yourTeam by remember { mutableStateOf(defaultYours) }
    var oppRuns by remember { mutableStateOf("145") }
    var oppWkts by remember { mutableStateOf("7") }
    var oppOvers by remember { mutableStateOf("20.0") }
    var maxOvers by remember { mutableStateOf("20") }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = oppTeam,
                onValueChange = { oppTeam = it },
                label = { Text("1st Inn Team") },
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("manual_opp_team")
            )
            OutlinedTextField(
                value = yourTeam,
                onValueChange = { yourTeam = it },
                label = { Text("Chasing Team") },
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("manual_your_team")
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = oppRuns,
                onValueChange = { oppRuns = it.filter { c -> c.isDigit() } },
                label = { Text("1st Inn Runs") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("manual_opp_runs")
            )
            OutlinedTextField(
                value = oppWkts,
                onValueChange = { oppWkts = it.filter { c -> c.isDigit() } },
                label = { Text("Wkts") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("manual_opp_wkts")
            )
            OutlinedTextField(
                value = oppOvers,
                onValueChange = { oppOvers = it },
                label = { Text("Ovs Bowled") },
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("manual_opp_overs")
            )
            OutlinedTextField(
                value = maxOvers,
                onValueChange = { maxOvers = it.filter { c -> c.isDigit() } },
                label = { Text("Max Ov") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("manual_max_overs")
            )
        }
        Button(
            onClick = {
                onApply(
                    oppTeam,
                    yourTeam,
                    oppRuns.toIntOrNull() ?: 100,
                    (oppWkts.toIntOrNull() ?: 0).coerceIn(0, 10),
                    oppOvers.ifBlank { "20.0" },
                    (maxOvers.toIntOrNull() ?: 20).coerceIn(1, 100)
                )
            },
            colors = ButtonDefaults.buttonColors(containerColor = CricketGreen),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("apply_manual_target_btn")
        ) {
            Text("Start 2nd Innings Chase")
        }
    }
}
