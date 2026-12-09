package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.domain.model.MatchState
import com.example.domain.model.SquadConfig
import com.example.ui.components.ConsoleCard
import com.example.ui.theme.BarlowCondensedFamily
import com.example.ui.theme.BorderLight
import com.example.ui.theme.CardMuted
import com.example.ui.theme.CricketGreen
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun SetupMatchScreen(
    squadConfig: SquadConfig,
    matchState: MatchState?,
    onUpdateTeamName: (Boolean, String) -> Unit,
    onUpdatePlayer: (Boolean, Int, String) -> Unit,
    onUpdatePlayerPhoto: (String, String) -> Unit,
    onSwapToss: () -> Unit,
    onInitializeMatch: (maxOvers: Int, title: String, location: String, ground: String) -> Unit,
    onGoToScoring: () -> Unit
) {
    var selectedFormat by remember { mutableIntStateOf(matchState?.maxOvers ?: 20) }
    var customOversText by remember { mutableStateOf("15") }
    var matchTitle by remember { mutableStateOf(matchState?.matchTitle ?: "") }
    var location by remember { mutableStateOf(matchState?.location ?: "") }
    var ground by remember { mutableStateOf(matchState?.ground ?: "") }
    var pendingPhotoTargetName by remember { mutableStateOf("") }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null && pendingPhotoTargetName.isNotBlank()) {
            onUpdatePlayerPhoto(pendingPhotoTargetName, uri.toString())
        }
    }

    val effectiveOvers = if (selectedFormat == -1) {
        customOversText.toIntOrNull()?.coerceIn(1, 100) ?: 20
    } else {
        selectedFormat
    }

    LazyColumn(
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("setup_match_screen")
    ) {
        // Match Format & Details
        item {
            ConsoleCard(title = "Match Format & Venue", testTag = "setup_format_card") {
                Text("Select Match Format", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf(20 to "T20 (20)", 50 to "ODI (50)", 40 to "40 Ov", 10 to "T10 (10)", -1 to "Custom").forEach { (ov, label) ->
                        val active = selectedFormat == ov
                        Surface(
                            color = if (active) NavyPrimary else CardMuted,
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, if (active) NavyPrimary else BorderLight),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { selectedFormat = ov }
                                .testTag("format_chip_$ov")
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 12.dp)) {
                                Text(
                                    text = label,
                                    color = if (active) Color.White else TextPrimary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
                if (selectedFormat == -1) {
                    OutlinedTextField(
                        value = customOversText,
                        onValueChange = { customOversText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Custom Overs") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("custom_overs_input")
                    )
                }
                OutlinedTextField(
                    value = matchTitle,
                    onValueChange = { matchTitle = it },
                    label = { Text("Match Title (optional, e.g. Sunday Cup Final)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("match_title_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = location,
                        onValueChange = { location = it },
                        label = { Text("City / Location") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("match_location_input")
                    )
                    OutlinedTextField(
                        value = ground,
                        onValueChange = { ground = it },
                        label = { Text("Ground / Pitch") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("match_ground_input")
                    )
                }
            }
        }

        // Toss / Batting First Control
        item {
            ConsoleCard(title = "Toss & Batting Order", headerColor = GoldAccent) {
                Text(
                    text = "Team A bats first in the 1st innings; Team B bowls first. Tap Swap to reverse after the toss.",
                    fontSize = 12.sp,
                    color = TextSecondary
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("BATTING 1ST", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = CricketGreen)
                        Text(
                            text = squadConfig.teamAName.ifBlank { "Team A" },
                            fontFamily = BarlowCondensedFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = TextPrimary
                        )
                    }
                    OutlinedButton(
                        onClick = onSwapToss,
                        modifier = Modifier.testTag("swap_toss_button")
                    ) {
                        Icon(Icons.Filled.SwapHoriz, contentDescription = "Swap batting and bowling teams")
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Swap Toss")
                    }
                    Column(horizontalAlignment = Alignment.End, modifier = Modifier.weight(1f)) {
                        Text("BOWLING 1ST", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = NavyPrimary)
                        Text(
                            text = squadConfig.teamBName.ifBlank { "Team B" },
                            fontFamily = BarlowCondensedFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = TextPrimary
                        )
                    }
                }
            }
        }

        // Team A Squad Card
        item {
            SquadEditorCard(
                title = "Team A Squad (Batting 1st)",
                headerColor = CricketGreen,
                teamName = squadConfig.teamAName,
                players = squadConfig.playersA,
                playerPhotos = squadConfig.playerPhotos,
                testPrefix = "team_a",
                onTeamNameChange = { onUpdateTeamName(true, it) },
                onPlayerChange = { idx, name -> onUpdatePlayer(true, idx, name) },
                onPickPhoto = { playerName ->
                    pendingPhotoTargetName = playerName
                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }
            )
        }

        // Team B Squad Card
        item {
            SquadEditorCard(
                title = "Team B Squad (Bowling 1st)",
                headerColor = NavyPrimary,
                teamName = squadConfig.teamBName,
                players = squadConfig.playersB,
                playerPhotos = squadConfig.playerPhotos,
                testPrefix = "team_b",
                onTeamNameChange = { onUpdateTeamName(false, it) },
                onPlayerChange = { idx, name -> onUpdatePlayer(false, idx, name) },
                onPickPhoto = { playerName ->
                    pendingPhotoTargetName = playerName
                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }
            )
        }

        // Initialize Match Button
        item {
            Button(
                onClick = {
                    onInitializeMatch(effectiveOvers, matchTitle, location, ground)
                    onGoToScoring()
                },
                colors = ButtonDefaults.buttonColors(containerColor = CricketGreen),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp)
                    .testTag("initialize_match_button")
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "INITIALIZE MATCH ($effectiveOvers OVERS) & OPEN SCORING",
                    fontFamily = BarlowCondensedFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun SquadEditorCard(
    title: String,
    headerColor: Color,
    teamName: String,
    players: List<String>,
    playerPhotos: Map<String, String>,
    testPrefix: String,
    onTeamNameChange: (String) -> Unit,
    onPlayerChange: (Int, String) -> Unit,
    onPickPhoto: (String) -> Unit
) {
    ConsoleCard(title = title, headerColor = headerColor, testTag = "${testPrefix}_card") {
        OutlinedTextField(
            value = teamName,
            onValueChange = onTeamNameChange,
            label = { Text("Team Name") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("${testPrefix}_name_input")
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            players.forEachIndexed { idx, playerName ->
                val photoKey = playerName.trim().replace(Regex("[^a-zA-Z0-9]"), "_")
                val photoUri = if (playerName.isNotBlank()) playerPhotos[photoKey] else null
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "${idx + 1}.",
                        fontWeight = FontWeight.Bold,
                        color = TextSecondary,
                        modifier = Modifier.width(24.dp)
                    )
                    OutlinedTextField(
                        value = playerName,
                        onValueChange = { onPlayerChange(idx, it) },
                        label = { Text("Player ${idx + 1}") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("${testPrefix}_player_${idx + 1}")
                    )
                    IconButton(
                        onClick = { if (playerName.isNotBlank()) onPickPhoto(playerName) },
                        enabled = playerName.isNotBlank(),
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .border(1.dp, BorderLight, CircleShape)
                            .testTag("${testPrefix}_photo_btn_${idx + 1}")
                    ) {
                        if (!photoUri.isNullOrBlank()) {
                            AsyncImage(
                                model = photoUri,
                                contentDescription = "$playerName photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.AddAPhoto,
                                contentDescription = "Pick photo for Player ${idx + 1}",
                                tint = if (playerName.isNotBlank()) NavyPrimary else TextSecondary.copy(alpha = 0.4f)
                            )
                        }
                    }
                }
            }
        }
    }
}
