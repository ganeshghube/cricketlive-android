package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.SportsCricket
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.domain.model.AnnouncementEvent
import com.example.domain.model.AnnouncementStyle
import com.example.domain.model.CommentaryEvent
import com.example.domain.model.MatchState
import com.example.domain.model.SquadConfig
import com.example.ui.theme.BarlowCondensedFamily
import com.example.ui.theme.BoundaryBlue
import com.example.ui.theme.BroadcastBarBorder
import com.example.ui.theme.BroadcastDarkBg
import com.example.ui.theme.BroadcastDarkPanel
import com.example.ui.theme.BroadcastDivider
import com.example.ui.theme.BroadcastMutedText
import com.example.ui.theme.CricketGreenBright
import com.example.ui.theme.ExtraOrange
import com.example.ui.theme.GoldBright
import com.example.ui.theme.SixPurpleBright
import com.example.ui.theme.WicketRedBright
import com.example.ui.theme.resolveTeamColor
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun BroadcastScoreBar(
    matchState: MatchState?,
    squadConfig: SquadConfig,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    onTapScorecard: (() -> Unit)? = null
) {
    if (matchState == null || !matchState.isStarted) return
    val teamColor = resolveTeamColor(matchState.batTeam)

    Surface(
        color = BroadcastDarkBg,
        shape = RoundedCornerShape(8.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, BroadcastBarBorder, RoundedCornerShape(8.dp))
            .then(
                if (onTapScorecard != null) {
                    Modifier
                        .clickable { onTapScorecard() }
                        .testTag("broadcast_scorebar")
                } else Modifier.testTag("broadcast_scorebar")
            )
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Top Gold + Team Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Team badge + score
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(teamColor)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Column {
                        Text(
                            text = matchState.batTeam.ifBlank { "TEAM A" },
                            color = Color.White,
                            fontFamily = BarlowCondensedFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = if (compact) 12.sp else 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "vs ${matchState.bowlTeam.ifBlank { "TEAM B" }}",
                            color = Color.White.copy(alpha = 0.78f),
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "${matchState.runs}/${matchState.wkts}",
                            color = Color.White,
                            fontFamily = BarlowCondensedFamily,
                            fontWeight = FontWeight.Black,
                            fontSize = if (compact) 22.sp else 26.sp,
                            lineHeight = if (compact) 22.sp else 26.sp
                        )
                        Text(
                            text = "${matchState.oversDisplay} ov (${matchState.maxOvers})",
                            color = GoldBright,
                            fontFamily = BarlowCondensedFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                    }
                }

                // Batters column
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    MiniBatterLine(
                        name = matchState.p1n,
                        runs = matchState.p1r,
                        balls = matchState.p1b,
                        isStriker = matchState.strikerSlot == 1,
                        photoUri = lookupPhoto(squadConfig, matchState.p1n)
                    )
                    MiniBatterLine(
                        name = matchState.p2n,
                        runs = matchState.p2r,
                        balls = matchState.p2b,
                        isStriker = matchState.strikerSlot == 2,
                        photoUri = lookupPhoto(squadConfig, matchState.p2n)
                    )
                }

                // Bowler + Recent Balls
                if (!compact) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "${matchState.bwn.ifBlank { "Bowler" }} ${matchState.bww}-${matchState.bwr} (${matchState.bwb / 6}.${matchState.bwb % 6})",
                            color = Color.White,
                            fontFamily = BarlowCondensedFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            items(matchState.recentBalls.takeLast(8)) { ball ->
                                OverBallChip(ball)
                            }
                        }
                    }
                }
            }

            // Bottom rates & target strip
            HorizontalDivider(color = BroadcastDivider, thickness = 1.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.35f))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "CRR ${matchState.crr}",
                        color = BroadcastMutedText,
                        fontFamily = BarlowCondensedFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                    if (matchState.target > 0) {
                        Text(
                            text = "TARGET ${matchState.target}",
                            color = GoldBright,
                            fontFamily = BarlowCondensedFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                        Text(
                            text = "NEED ${matchState.runsNeeded} off ${matchState.ballsRemaining}b (RRR ${matchState.rrr})",
                            color = CricketGreenBright,
                            fontFamily = BarlowCondensedFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else if (matchState.freeHit) {
                        Text(
                            text = "FREE HIT",
                            color = GoldBright,
                            fontFamily = BarlowCondensedFamily,
                            fontWeight = FontWeight.Black,
                            fontSize = 12.sp
                        )
                    }
                }
                if (compact && matchState.recentBalls.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        matchState.recentBalls.takeLast(6).forEach { OverBallChip(it) }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniBatterLine(
    name: String,
    runs: Int,
    balls: Int,
    isStriker: Boolean,
    photoUri: String?
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        if (!photoUri.isNullOrBlank()) {
            AsyncImage(
                model = photoUri,
                contentDescription = name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .border(1.dp, if (isStriker) GoldBright else BroadcastBarBorder, CircleShape)
            )
        } else {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(if (isStriker) GoldBright else Color.White.copy(alpha = 0.25f))
            )
        }
        Text(
            text = (if (isStriker) "* " else "") + name.ifBlank { "Batter" },
            color = if (isStriker) Color.White else BroadcastMutedText,
            fontFamily = BarlowCondensedFamily,
            fontWeight = if (isStriker) FontWeight.Bold else FontWeight.Medium,
            fontSize = 13.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
        )
        Text(
            text = "$runs($balls)",
            color = if (isStriker) GoldBright else BroadcastMutedText,
            fontFamily = BarlowCondensedFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp
        )
    }
}

@Composable
fun OverBallChip(ball: String, modifier: Modifier = Modifier) {
    val label = if (ball == "0") "•" else ball
    val (bg, fg) = when {
        ball == "W" -> WicketRedBright to Color.White
        ball == "6" -> SixPurpleBright to Color.White
        ball == "4" -> BoundaryBlue to Color.White
        ball.startsWith("Wd", ignoreCase = true) || ball.startsWith("Nb", ignoreCase = true) -> ExtraOrange to Color.White
        ball == "0" -> Color.White.copy(alpha = 0.14f) to BroadcastMutedText
        else -> Color.White.copy(alpha = 0.24f) to Color.White
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(bg)
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(
            text = label,
            color = fg,
            fontFamily = BarlowCondensedFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp
        )
    }
}

@Composable
fun BroadcastScorecardCard(
    matchState: MatchState?,
    activeTab: Int,
    onSelectTab: (Int) -> Unit,
    onClose: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    if (matchState == null || !matchState.isStarted) return
    val teamColor = resolveTeamColor(matchState.batTeam)

    Surface(
        color = BroadcastDarkPanel,
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, BroadcastBarBorder, RoundedCornerShape(10.dp))
            .testTag("broadcast_scorecard")
    ) {
        Column {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(teamColor)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${matchState.batTeam}  ${matchState.runs}/${matchState.wkts} (${matchState.oversDisplay} ov)",
                        color = Color.White,
                        fontFamily = BarlowCondensedFamily,
                        fontWeight = FontWeight.Black,
                        fontSize = 18.sp
                    )
                    if (!matchState.inn1Score.isNullOrBlank()) {
                        Text(
                            text = "${matchState.inn1Bat}: ${matchState.inn1Score} • Target ${matchState.target}",
                            color = GoldBright,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                if (onClose != null) {
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("close_broadcast_scorecard_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close broadcast scorecard",
                            tint = Color.White
                        )
                    }
                }
            }

            // Batting / Bowling Tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.45f))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(0 to "BATTING", 1 to "BOWLING").forEach { (idx, label) ->
                    val selected = activeTab == idx
                    Surface(
                        color = if (selected) GoldBright else Color.White.copy(alpha = 0.08f),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .clickable { onSelectTab(idx) }
                            .testTag("scorecard_tab_$idx")
                    ) {
                        Text(
                            text = label,
                            color = if (selected) Color.Black else Color.White,
                            fontFamily = BarlowCondensedFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            if (activeTab == 0) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text("BATTER", color = BroadcastMutedText, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Text("R", color = BroadcastMutedText, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(34.dp))
                    Text("B", color = BroadcastMutedText, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(34.dp))
                    Text("4s", color = BroadcastMutedText, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(30.dp))
                    Text("6s", color = BroadcastMutedText, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(30.dp))
                    Text("SR", color = BroadcastMutedText, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(42.dp))
                }
                HorizontalDivider(color = BroadcastDivider)
                LazyColumn(modifier = Modifier.height(190.dp)) {
                    items(matchState.batRows) { row ->
                        val isBat = row.name == matchState.p1n || row.name == matchState.p2n
                        val isStr = row.name == matchState.strikerName
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(if (isBat) Color.White.copy(alpha = 0.07f) else Color.Transparent)
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = (if (isStr) "* " else "") + row.name,
                                    color = when {
                                        isStr -> GoldBright
                                        row.out -> BroadcastMutedText
                                        else -> Color.White
                                    },
                                    fontWeight = if (isBat) FontWeight.Bold else FontWeight.Normal,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (row.out && row.howOut.isNotBlank()) {
                                    Text(
                                        text = row.howOut,
                                        color = BroadcastMutedText,
                                        fontSize = 10.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                } else if (isBat && !row.out) {
                                    Text("not out", color = CricketGreenBright, fontSize = 10.sp)
                                }
                            }
                            Text("${row.runs}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp, modifier = Modifier.width(34.dp))
                            Text("${row.balls}", color = BroadcastMutedText, fontSize = 12.sp, modifier = Modifier.width(34.dp))
                            Text("${row.fours}", color = BroadcastMutedText, fontSize = 12.sp, modifier = Modifier.width(30.dp))
                            Text("${row.sixes}", color = BroadcastMutedText, fontSize = 12.sp, modifier = Modifier.width(30.dp))
                            Text(row.strikeRate, color = BroadcastMutedText, fontSize = 12.sp, modifier = Modifier.width(42.dp))
                        }
                        HorizontalDivider(color = BroadcastDivider)
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text("BOWLER", color = BroadcastMutedText, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Text("O", color = BroadcastMutedText, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(40.dp))
                    Text("R", color = BroadcastMutedText, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(38.dp))
                    Text("W", color = BroadcastMutedText, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(34.dp))
                    Text("ECON", color = BroadcastMutedText, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(48.dp))
                }
                HorizontalDivider(color = BroadcastDivider)
                LazyColumn(modifier = Modifier.height(190.dp)) {
                    items(matchState.bowlRows) { row ->
                        val isCur = row.name == matchState.bwn
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(if (isCur) Color.White.copy(alpha = 0.07f) else Color.Transparent)
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = (if (isCur) "● " else "") + row.name,
                                color = if (isCur) GoldBright else Color.White,
                                fontWeight = if (isCur) FontWeight.Bold else FontWeight.Normal,
                                fontSize = 13.sp,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(row.oversDisplay, color = BroadcastMutedText, fontSize = 12.sp, modifier = Modifier.width(40.dp))
                            Text("${row.runs}", color = Color.White, fontSize = 13.sp, modifier = Modifier.width(38.dp))
                            Text("${row.wkts}", color = GoldBright, fontWeight = FontWeight.Bold, fontSize = 13.sp, modifier = Modifier.width(34.dp))
                            Text(row.economy, color = BroadcastMutedText, fontSize = 12.sp, modifier = Modifier.width(48.dp))
                        }
                        HorizontalDivider(color = BroadcastDivider)
                    }
                }
            }
        }
    }
}

@Composable
fun CommentaryTickerBanner(
    commentary: CommentaryEvent?,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = commentary != null && commentary.text.isNotBlank(),
        enter = fadeIn() + slideInVertically { it / 2 },
        exit = fadeOut() + slideOutVertically { it / 2 },
        modifier = modifier
    ) {
        if (commentary == null) return@AnimatedVisibility
        val (badgeLabel, badgeBg, badgeFg) = when (commentary.event) {
            "six" -> Triple("MAXIMUM", SixPurpleBright, Color.White)
            "four" -> Triple("BOUNDARY", BoundaryBlue, Color.White)
            "wicket" -> Triple("WICKET!", WicketRedBright, Color.White)
            "freehit" -> Triple("FREE HIT", GoldBright, Color.Black)
            "wide" -> Triple("WIDE", ExtraOrange, Color.White)
            "noball" -> Triple("NO BALL", ExtraOrange, Color.White)
            else -> Triple("LIVE", GoldBright, Color.Black)
        }
        Surface(
            color = BroadcastDarkBg,
            shape = RoundedCornerShape(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, BroadcastBarBorder, RoundedCornerShape(6.dp))
                .testTag("commentary_ticker")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Surface(color = badgeBg, shape = RoundedCornerShape(3.dp)) {
                    Text(
                        text = badgeLabel,
                        color = badgeFg,
                        fontFamily = BarlowCondensedFamily,
                        fontWeight = FontWeight.Black,
                        fontSize = 10.sp,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                Text(
                    text = commentary.text,
                    color = Color.White.copy(alpha = 0.88f),
                    fontSize = 12.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
fun AnnouncementOverlay(
    event: AnnouncementEvent?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = event != null,
        enter = fadeIn() + slideInVertically { -it / 3 },
        exit = fadeOut(),
        modifier = modifier
    ) {
        if (event == null) return@AnimatedVisibility
        val accentColor = when (event.style) {
            AnnouncementStyle.GOLD, AnnouncementStyle.WIN -> GoldBright
            AnnouncementStyle.RED -> WicketRedBright
            AnnouncementStyle.PURPLE -> SixPurpleBright
            AnnouncementStyle.BLUE -> BoundaryBlue
            AnnouncementStyle.TIE -> CricketGreenBright
            AnnouncementStyle.CUSTOM -> GoldBright
        }

        Box(modifier = Modifier.fillMaxSize()) {
            if (event.rain) {
                CelebrationRainCanvas(accentColor = accentColor, modifier = Modifier.fillMaxSize())
            }
            Surface(
                color = BroadcastDarkPanel,
                shape = RoundedCornerShape(14.dp),
                shadowElevation = 12.dp,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 24.dp)
                    .border(2.dp, accentColor, RoundedCornerShape(14.dp))
                    .clickable { onDismiss() }
                    .testTag("announcement_overlay_card")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)
                ) {
                    Text(text = event.emoji, fontSize = 30.sp)
                    Column(modifier = Modifier.weight(1f, fill = false)) {
                        Text(
                            text = event.title,
                            color = accentColor,
                            fontFamily = BarlowCondensedFamily,
                            fontWeight = FontWeight.Black,
                            fontSize = 22.sp
                        )
                        if (event.subtitle.isNotBlank()) {
                            Text(
                                text = event.subtitle,
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.Filled.SportsCricket,
                        contentDescription = "Announcement banner",
                        tint = accentColor.copy(alpha = 0.8f)
                    )
                }
            }
        }
    }
}

private data class RainParticle(val xFrac: Float, val speed: Float, val phase: Float, val radius: Float)

@Composable
private fun CelebrationRainCanvas(accentColor: Color, modifier: Modifier = Modifier) {
    val particles = remember {
        List(26) {
            RainParticle(
                xFrac = Random.nextFloat(),
                speed = 0.35f + Random.nextFloat() * 0.55f,
                phase = Random.nextFloat(),
                radius = 4f + Random.nextFloat() * 5f
            )
        }
    }
    val transition = rememberInfiniteTransition(label = "rainTransition")
    val tick by transition.animateFloat(
        initialValue = 0f,
        targetValue = 100f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 120000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rainTick"
    )
    Canvas(modifier = modifier) {
        particles.forEachIndexed { idx, p ->
            val yFrac = (p.phase + tick * p.speed) % 1.1f
            val sway = sin((tick * 4f + idx) * 1.1f) * 14f
            val x = p.xFrac * size.width + sway
            val y = yFrac * size.height
            drawCircle(
                color = if (idx % 2 == 0) accentColor.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.55f),
                radius = p.radius,
                center = Offset(x, y)
            )
        }
    }
}

private fun lookupPhoto(squadConfig: SquadConfig, name: String): String? {
    if (name.isBlank()) return null
    val key = name.trim().replace(Regex("[^a-zA-Z0-9]"), "_")
    return squadConfig.playerPhotos[key]
}
