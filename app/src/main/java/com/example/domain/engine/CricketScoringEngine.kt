package com.example.domain.engine

import com.example.domain.model.BatterRow
import com.example.domain.model.BowlerRow
import com.example.domain.model.DismissalType
import com.example.domain.model.ExtraType
import com.example.domain.model.MatchState
import com.example.domain.model.PendingScore
import java.util.Locale

sealed interface MatchEvent {
    data class FirstInningsComplete(val summary: String) : MatchEvent
    data class MatchWon(val title: String, val subtitle: String, val isTie: Boolean) : MatchEvent
}

object CricketScoringEngine {

    fun initializeMatch(
        teamAName: String,
        teamBName: String,
        squadA: List<String>,
        squadB: List<String>,
        maxOvers: Int,
        matchTitle: String,
        location: String,
        ground: String
    ): MatchState {
        val cleanA = squadA.map { it.trim() }.filter { it.isNotEmpty() }
        val cleanB = squadB.map { it.trim() }.filter { it.isNotEmpty() }
        val batNm = teamAName.trim().uppercase(Locale.US).ifBlank { "TEAM A" }
        val bowlNm = teamBName.trim().uppercase(Locale.US).ifBlank { "TEAM B" }
        val title = matchTitle.trim().ifBlank { "$batNm vs $bowlNm" }

        val batRows = cleanA.map { BatterRow(name = it) }
        val bowlRows = cleanB.map { BowlerRow(name = it) }

        return MatchState(
            batTeam = batNm,
            bowlTeam = bowlNm,
            matchTitle = title,
            location = location.trim(),
            ground = ground.trim(),
            runs = 0,
            wkts = 0,
            balls = 0,
            strikerSlot = 1,
            target = 0,
            p1n = cleanA.firstOrNull() ?: "Batter 1",
            p2n = cleanA.getOrNull(1) ?: cleanA.firstOrNull() ?: "Batter 2",
            bwn = cleanB.firstOrNull() ?: "Bowler 1",
            recentBalls = emptyList(),
            nextBatIdx = 2,
            freeHit = false,
            innings = 1,
            maxOvers = maxOvers.coerceAtLeast(1),
            batRows = batRows,
            bowlRows = bowlRows,
            matchStartedAt = System.currentTimeMillis()
        )
    }

    fun commitBall(state: MatchState, pending: PendingScore): MatchState {
        val total = pending.totalRuns
        val batRuns = pending.batRuns
        val type = pending.extraType

        var nextRuns = state.runs + total
        var nextBalls = state.balls
        var nextStr = state.strikerSlot
        var nextFreeHit = state.freeHit
        var nextBwb = state.bwb
        var nextBwr = state.bwr
        var p1r = state.p1r
        var p1b = state.p1b
        var p1f = state.p1fours
        var p1s = state.p1sixes
        var p2r = state.p2r
        var p2b = state.p2b
        var p2f = state.p2fours
        var p2s = state.p2sixes
        val recent = state.recentBalls.toMutableList()
        var batRows = state.batRows
        var bowlRows = state.bowlRows

        when (type) {
            ExtraType.WD -> {
                nextBwr += total
                bowlRows = updateBowler(bowlRows, state.bwn, runs = total, wides = 1)
                if (batRuns % 2 != 0) nextStr = toggleSlot(nextStr)
                recent.add(if (batRuns > 0) "Wd+${batRuns}" else "Wd")
            }
            ExtraType.NB -> {
                nextBwr += total
                bowlRows = updateBowler(bowlRows, state.bwn, runs = total, noballs = 1)
                if (batRuns > 0) {
                    if (state.strikerSlot == 1) {
                        p1r += batRuns
                        if (batRuns == 4) p1f++
                        if (batRuns == 6) p1s++
                    } else {
                        p2r += batRuns
                        if (batRuns == 4) p2f++
                        if (batRuns == 6) p2s++
                    }
                    batRows = updateBatter(
                        batRows,
                        state.strikerName,
                        runs = batRuns,
                        fours = if (batRuns == 4) 1 else 0,
                        sixes = if (batRuns == 6) 1 else 0
                    )
                    if (batRuns % 2 != 0) nextStr = toggleSlot(nextStr)
                }
                nextFreeHit = true
                recent.add(if (batRuns > 0) "Nb+${batRuns}" else "Nb")
            }
            ExtraType.BY -> {
                nextFreeHit = false
                nextBalls++
                nextBwb++
                bowlRows = updateBowler(bowlRows, state.bwn, balls = 1, byes = total)
                if (total % 2 != 0) nextStr = toggleSlot(nextStr)
                recent.add(if (total > 1) "By$total" else "By")
                if (nextBalls % 6 == 0) {
                    nextStr = toggleSlot(nextStr)
                    recent.clear()
                }
            }
            ExtraType.LB -> {
                nextFreeHit = false
                nextBalls++
                nextBwb++
                bowlRows = updateBowler(bowlRows, state.bwn, balls = 1, legbyes = total)
                if (total % 2 != 0) nextStr = toggleSlot(nextStr)
                recent.add(if (total > 1) "Lb$total" else "Lb")
                if (nextBalls % 6 == 0) {
                    nextStr = toggleSlot(nextStr)
                    recent.clear()
                }
            }
            ExtraType.WD_BY -> {
                nextBwr += total
                bowlRows = updateBowler(bowlRows, state.bwn, runs = total, wides = 1, byes = batRuns)
                if (batRuns % 2 != 0) nextStr = toggleSlot(nextStr)
                recent.add(if (batRuns > 0) "Wd+By$batRuns" else "Wd+By")
            }
            ExtraType.WD_LB -> {
                nextBwr += total
                bowlRows = updateBowler(bowlRows, state.bwn, runs = total, wides = 1, legbyes = batRuns)
                if (batRuns % 2 != 0) nextStr = toggleSlot(nextStr)
                recent.add(if (batRuns > 0) "Wd+Lb$batRuns" else "Wd+Lb")
            }
            ExtraType.NB_BY -> {
                nextBwr += total
                bowlRows = updateBowler(bowlRows, state.bwn, runs = total, noballs = 1, byes = batRuns)
                if (batRuns % 2 != 0) nextStr = toggleSlot(nextStr)
                nextFreeHit = true
                recent.add(if (batRuns > 0) "Nb+By$batRuns" else "Nb+By")
            }
            ExtraType.NB_LB -> {
                nextBwr += total
                bowlRows = updateBowler(bowlRows, state.bwn, runs = total, noballs = 1, legbyes = batRuns)
                if (batRuns % 2 != 0) nextStr = toggleSlot(nextStr)
                nextFreeHit = true
                recent.add(if (batRuns > 0) "Nb+Lb$batRuns" else "Nb+Lb")
            }
            null -> {
                nextFreeHit = false
                nextBalls++
                nextBwb++
                nextBwr += total
                bowlRows = updateBowler(bowlRows, state.bwn, runs = total, balls = 1)
                if (state.strikerSlot == 1) {
                    p1r += total
                    p1b++
                    if (total == 4) p1f++
                    if (total == 6) p1s++
                } else {
                    p2r += total
                    p2b++
                    if (total == 4) p2f++
                    if (total == 6) p2s++
                }
                batRows = updateBatter(
                    batRows,
                    state.strikerName,
                    runs = total,
                    balls = 1,
                    fours = if (total == 4) 1 else 0,
                    sixes = if (total == 6) 1 else 0
                )
                if (total % 2 != 0) nextStr = toggleSlot(nextStr)
                if (nextBalls % 6 == 0) {
                    nextStr = toggleSlot(nextStr)
                    recent.clear()
                } else {
                    recent.add(total.toString())
                }
            }
        }

        return state.copy(
            runs = nextRuns,
            balls = nextBalls,
            strikerSlot = nextStr,
            freeHit = nextFreeHit,
            bwb = nextBwb,
            bwr = nextBwr,
            p1r = p1r,
            p1b = p1b,
            p1fours = p1f,
            p1sixes = p1s,
            p2r = p2r,
            p2b = p2b,
            p2fours = p2f,
            p2sixes = p2s,
            recentBalls = recent,
            batRows = batRows,
            bowlRows = bowlRows
        )
    }

    fun commitWicket(
        state: MatchState,
        dismissalType: DismissalType,
        fielderName: String,
        runsOnBall: Int,
        creditBowler: Boolean
    ): MatchState {
        val bowler = state.bwn
        val fielder = fielderName.trim()
        val howOut = when (dismissalType) {
            DismissalType.BOWLED -> "b $bowler"
            DismissalType.CAUGHT -> "c $fielder b $bowler"
            DismissalType.LBW -> "lbw b $bowler"
            DismissalType.RUN_OUT -> if (fielder.isNotEmpty()) "run out ($fielder)" else "run out"
            DismissalType.STUMPED -> "st $fielder b $bowler"
            DismissalType.HIT_WICKET -> "hit wkt b $bowler"
            DismissalType.MANKAD -> "mankad b $bowler"
            DismissalType.OTHER -> "out"
        }

        val dismissedSlot = state.strikerSlot
        val dismissedName = state.strikerName
        val nextBalls = state.balls + 1
        val nextBwb = state.bwb + 1
        val nextBwr = state.bwr + runsOnBall
        val nextBww = if (creditBowler) state.bww + 1 else state.bww

        val bowlRows = updateBowler(
            state.bowlRows,
            bowler,
            runs = runsOnBall,
            balls = 1,
            wkts = if (creditBowler) 1 else 0
        )

        var p1r = state.p1r
        var p1b = state.p1b
        var p2r = state.p2r
        var p2b = state.p2b
        if (dismissedSlot == 1) {
            p1r += runsOnBall
            p1b++
        } else {
            p2r += runsOnBall
            p2b++
        }

        val batRows = state.batRows.map { row ->
            if (row.name == dismissedName) {
                row.copy(
                    runs = row.runs + runsOnBall,
                    balls = row.balls + 1,
                    out = true,
                    howOut = howOut
                )
            } else row
        }

        val recent = state.recentBalls.toMutableList()
        recent.add("W")
        var nextStr = state.strikerSlot
        if (nextBalls % 6 == 0) {
            nextStr = toggleSlot(nextStr)
            recent.clear()
        }

        return state.copy(
            runs = state.runs + runsOnBall,
            wkts = state.wkts + 1,
            balls = nextBalls,
            bwb = nextBwb,
            bwr = nextBwr,
            bww = nextBww,
            p1r = p1r,
            p1b = p1b,
            p2r = p2r,
            p2b = p2b,
            strikerSlot = nextStr,
            freeHit = false,
            recentBalls = recent,
            batRows = batRows,
            bowlRows = bowlRows
        )
    }

    fun selectNewBatter(
        state: MatchState,
        newName: String,
        slot: Int,
        markCurrentRetiredHurt: Boolean
    ): MatchState {
        val currentName = if (slot == 1) state.p1n else state.p2n
        var updatedBatRows = state.batRows.map { r ->
            when {
                markCurrentRetiredHurt && r.name == currentName -> r.copy(out = true, howOut = "retired hurt")
                r.name == newName && r.howOut == "retired hurt" -> r.copy(out = false, howOut = "")
                else -> r
            }
        }
        val existingNew = updatedBatRows.firstOrNull { it.name == newName }
        if (existingNew == null && newName.isNotBlank()) {
            updatedBatRows = updatedBatRows + BatterRow(name = newName)
        }

        return if (slot == 1) {
            state.copy(
                p1n = newName,
                p1r = existingNew?.runs ?: 0,
                p1b = existingNew?.balls ?: 0,
                p1fours = existingNew?.fours ?: 0,
                p1sixes = existingNew?.sixes ?: 0,
                batRows = updatedBatRows
            )
        } else {
            state.copy(
                p2n = newName,
                p2r = existingNew?.runs ?: 0,
                p2b = existingNew?.balls ?: 0,
                p2fours = existingNew?.fours ?: 0,
                p2sixes = existingNew?.sixes ?: 0,
                batRows = updatedBatRows
            )
        }
    }

    fun selectBowler(state: MatchState, bowlerName: String, @Suppress("UNUSED_PARAMETER") midOver: Boolean): MatchState {
        val existing = state.bowlRows.firstOrNull { it.name == bowlerName }
        val updatedRows = if (existing != null || bowlerName.isBlank()) {
            state.bowlRows
        } else {
            state.bowlRows + BowlerRow(name = bowlerName)
        }
        return state.copy(
            bwn = bowlerName,
            bwr = existing?.runs ?: 0,
            bww = existing?.wkts ?: 0,
            bwb = existing?.balls ?: 0,
            bowlRows = updatedRows
        )
    }

    fun swapInnings(state: MatchState, squadA: List<String>, squadB: List<String>): MatchState {
        val cleanA = squadA.map { it.trim() }.filter { it.isNotEmpty() }
        val cleanB = squadB.map { it.trim() }.filter { it.isNotEmpty() }
        val newBatSquad = if (state.innings == 1) cleanB else cleanA
        val newBowlSquad = if (state.innings == 1) cleanA else cleanB
        val fallbackBat = newBatSquad.ifEmpty { state.bowlRows.map { it.name } }
        val fallbackBowl = newBowlSquad.ifEmpty { state.batRows.map { it.name } }

        val batRows = fallbackBat.map { BatterRow(name = it) }
        val bowlRows = fallbackBowl.map { BowlerRow(name = it) }
        val inn1Score = "${state.runs}/${state.wkts} (${state.oversDisplay} ovs)"

        return state.copy(
            batTeam = state.bowlTeam,
            bowlTeam = state.batTeam,
            runs = 0,
            wkts = 0,
            balls = 0,
            strikerSlot = 1,
            target = state.runs + 1,
            p1n = fallbackBat.firstOrNull() ?: "Bat 1",
            p1r = 0,
            p1b = 0,
            p1fours = 0,
            p1sixes = 0,
            p2n = fallbackBat.getOrNull(1) ?: fallbackBat.firstOrNull() ?: "Bat 2",
            p2r = 0,
            p2b = 0,
            p2fours = 0,
            p2sixes = 0,
            bwn = fallbackBowl.firstOrNull() ?: "Bowler 1",
            bwr = 0,
            bww = 0,
            bwb = 0,
            recentBalls = emptyList(),
            nextBatIdx = 2,
            freeHit = false,
            innings = 2,
            batRows = batRows,
            bowlRows = bowlRows,
            inn1Score = inn1Score,
            inn1Bat = state.batTeam,
            inn1BatRows = state.batRows,
            inn1BowlRows = state.bowlRows
        )
    }

    fun setupManualTarget(
        opponentTeam: String,
        yourTeam: String,
        oppRuns: Int,
        oppWkts: Int,
        oppOversStr: String,
        maxOvers: Int,
        squadA: List<String>,
        squadB: List<String>,
        location: String,
        ground: String
    ): MatchState {
        val cleanA = squadA.map { it.trim() }.filter { it.isNotEmpty() }
        val cleanB = squadB.map { it.trim() }.filter { it.isNotEmpty() }
        val batNm = yourTeam.trim().uppercase(Locale.US).ifBlank { "YOUR TEAM" }
        val bowlNm = opponentTeam.trim().uppercase(Locale.US).ifBlank { "OPPONENT" }
        val inn1Score = "$oppRuns/$oppWkts ($oppOversStr ovs)"
        val target = oppRuns + 1

        return MatchState(
            batTeam = batNm,
            bowlTeam = bowlNm,
            matchTitle = "$batNm vs $bowlNm",
            location = location.trim(),
            ground = ground.trim(),
            runs = 0,
            wkts = 0,
            balls = 0,
            strikerSlot = 1,
            target = target,
            p1n = cleanA.firstOrNull() ?: "Bat 1",
            p2n = cleanA.getOrNull(1) ?: cleanA.firstOrNull() ?: "Bat 2",
            bwn = cleanB.firstOrNull() ?: "Bowler 1",
            recentBalls = emptyList(),
            nextBatIdx = 2,
            freeHit = false,
            innings = 2,
            maxOvers = maxOvers.coerceAtLeast(1),
            batRows = cleanA.map { BatterRow(name = it) },
            bowlRows = cleanB.map { BowlerRow(name = it) },
            inn1Score = inn1Score,
            inn1Bat = bowlNm,
            inn1BatRows = emptyList(),
            inn1BowlRows = emptyList(),
            matchStartedAt = System.currentTimeMillis()
        )
    }

    fun evaluateMatchEvent(state: MatchState): MatchEvent? {
        if (!state.isStarted) return null
        val allOut = state.wkts >= 10
        val oversUp = state.balls >= state.maxBalls
        if (state.innings == 1 && (allOut || oversUp)) {
            val reason = if (allOut) "All Out" else "Overs Up"
            return MatchEvent.FirstInningsComplete(
                "${state.batTeam}: ${state.runs}/${state.wkts} (${state.oversDisplay} ovs) — $reason"
            )
        }
        if (state.innings == 2 && state.target > 0) {
            val needed = state.target - state.runs
            val wLeft = (10 - state.wkts).coerceAtLeast(0)
            val bLeft = (state.maxBalls - state.balls).coerceAtLeast(0)
            return when {
                needed <= 0 -> MatchEvent.MatchWon(
                    title = "${state.batTeam} WIN!",
                    subtitle = "Won by $wLeft wicket${if (wLeft != 1) "s" else ""} ($bLeft ball${if (bLeft != 1) "s" else ""} to spare)",
                    isTie = false
                )
                needed == 1 && (allOut || oversUp) -> MatchEvent.MatchWon(
                    title = "IT'S A TIE!",
                    subtitle = "Both teams tied on ${state.runs}!",
                    isTie = true
                )
                allOut || oversUp -> {
                    val margin = needed - 1
                    MatchEvent.MatchWon(
                        title = "${state.bowlTeam} WIN!",
                        subtitle = "Won by $margin run${if (margin != 1) "s" else ""}",
                        isTie = false
                    )
                }
                else -> null
            }
        }
        return null
    }

    private fun toggleSlot(slot: Int) = if (slot == 1) 2 else 1

    private fun updateBatter(
        rows: List<BatterRow>,
        name: String,
        runs: Int = 0,
        balls: Int = 0,
        fours: Int = 0,
        sixes: Int = 0
    ): List<BatterRow> {
        return rows.map { r ->
            if (r.name == name) {
                r.copy(
                    runs = r.runs + runs,
                    balls = r.balls + balls,
                    fours = r.fours + fours,
                    sixes = r.sixes + sixes
                )
            } else r
        }
    }

    private fun updateBowler(
        rows: List<BowlerRow>,
        name: String,
        runs: Int = 0,
        balls: Int = 0,
        wkts: Int = 0,
        wides: Int = 0,
        noballs: Int = 0,
        byes: Int = 0,
        legbyes: Int = 0
    ): List<BowlerRow> {
        return rows.map { r ->
            if (r.name == name) {
                r.copy(
                    balls = r.balls + balls,
                    runs = r.runs + runs,
                    wkts = r.wkts + wkts,
                    wides = r.wides + wides,
                    noballs = r.noballs + noballs,
                    byes = r.byes + byes,
                    legbyes = r.legbyes + legbyes
                )
            } else r
        }
    }
}
