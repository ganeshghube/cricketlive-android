package com.example

import com.example.domain.engine.CricketScoringEngine
import com.example.domain.engine.MatchEvent
import com.example.domain.model.DismissalType
import com.example.domain.model.ExtraType
import com.example.domain.model.PendingScore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CricketScoringEngineTest {

    private fun startSampleMatch() = CricketScoringEngine.initializeMatch(
        teamAName = "India",
        teamBName = "Australia",
        squadA = (1..11).map { "IND $it" },
        squadB = (1..11).map { "AUS $it" },
        maxOvers = 2,
        matchTitle = "Final",
        location = "Mumbai",
        ground = "Wankhede"
    )

    @Test
    fun runsAndStrikeRotationAndOverRolloverWorkCorrectly() {
        var st = startSampleMatch()
        assertEquals("IND 1", st.strikerName)

        // Ball 1: single rotates strike
        st = CricketScoringEngine.commitBall(st, PendingScore(active = true, batRuns = 1))
        assertEquals(1, st.runs)
        assertEquals(1, st.balls)
        assertEquals(2, st.strikerSlot)
        assertEquals("IND 2", st.strikerName)

        // Ball 2..5: dots keep IND 2 on strike
        repeat(4) {
            st = CricketScoringEngine.commitBall(st, PendingScore(active = true, batRuns = 0))
        }
        assertEquals(5, st.balls)
        assertEquals(2, st.strikerSlot)

        // Ball 6: four runs, end of over toggles strike back to IND 1
        st = CricketScoringEngine.commitBall(st, PendingScore(active = true, batRuns = 4))
        assertEquals(5, st.runs)
        assertEquals(6, st.balls)
        assertEquals("1.0", st.oversDisplay)
        assertEquals(1, st.strikerSlot)
        assertTrue(st.recentBalls.isEmpty())
    }

    @Test
    fun noBallGrantsFreeHitAndWideDoesNotIncrementBallCount() {
        var st = startSampleMatch()
        st = CricketScoringEngine.commitBall(st, PendingScore(active = true, batRuns = 0, extraType = ExtraType.WD))
        assertEquals(1, st.runs)
        assertEquals(0, st.balls)
        assertFalse(st.freeHit)

        st = CricketScoringEngine.commitBall(st, PendingScore(active = true, batRuns = 2, extraType = ExtraType.NB))
        assertEquals(4, st.runs) // 1 + 1 nb + 2 bat
        assertEquals(0, st.balls)
        assertTrue(st.freeHit)

        // Next legal delivery clears free hit
        st = CricketScoringEngine.commitBall(st, PendingScore(active = true, batRuns = 6))
        assertEquals(10, st.runs)
        assertEquals(1, st.balls)
        assertFalse(st.freeHit)
    }

    @Test
    fun wicketAndSecondInningsChaseDetectWin() {
        var st = startSampleMatch()
        st = CricketScoringEngine.commitWicket(
            state = st,
            dismissalType = DismissalType.BOWLED,
            fielderName = "",
            runsOnBall = 0,
            creditBowler = true
        )
        assertEquals(1, st.wkts)
        assertEquals(1, st.balls)
        assertEquals(1, st.bww)

        // Finish 1st innings (12 balls total in 2 overs)
        repeat(11) {
            st = CricketScoringEngine.commitBall(st, PendingScore(active = true, batRuns = 1))
        }
        val inn1Evt = CricketScoringEngine.evaluateMatchEvent(st)
        assertTrue(inn1Evt is MatchEvent.FirstInningsComplete)

        // Swap innings -> Target should be runs + 1 = 12
        var chase = CricketScoringEngine.swapInnings(st, (1..11).map { "IND $it" }, (1..11).map { "AUS $it" })
        assertEquals(2, chase.innings)
        assertEquals(12, chase.target)
        assertEquals("AUSTRALIA", chase.batTeam)

        // Score two sixes -> win
        chase = CricketScoringEngine.commitBall(chase, PendingScore(active = true, batRuns = 6))
        chase = CricketScoringEngine.commitBall(chase, PendingScore(active = true, batRuns = 6))
        val winEvt = CricketScoringEngine.evaluateMatchEvent(chase)
        assertTrue(winEvt is MatchEvent.MatchWon)
        assertFalse((winEvt as MatchEvent.MatchWon).isTie)
    }

    @Test
    fun noBallAndWideByesCreditRunsAndRotateStrikeAccurately() {
        var st = startSampleMatch()

        // Plain No Ball (0 bat runs) -> team +1, batter stays at 0, striker does NOT swap
        st = CricketScoringEngine.commitBall(st, PendingScore(active = true, batRuns = 0, extraType = ExtraType.NB))
        assertEquals(1, st.runs)
        assertEquals(0, st.p1r)
        assertEquals(1, st.strikerSlot)
        assertTrue(st.freeHit)

        // No Ball + 4 bat runs -> team +5, batter gets 4 & fours=1 (not 5!), striker stays slot 1
        st = CricketScoringEngine.commitBall(st, PendingScore(active = true, batRuns = 4, extraType = ExtraType.NB))
        assertEquals(6, st.runs)
        assertEquals(4, st.p1r)
        assertEquals(1, st.p1fours)
        assertEquals(1, st.strikerSlot)
        assertTrue(st.freeHit)

        // Wide + 1 Bye -> team +2, bowler concedes 2, batter gets 0, strike rotates to slot 2
        st = CricketScoringEngine.commitBall(st, PendingScore(active = true, batRuns = 1, extraType = ExtraType.WD_BY))
        assertEquals(8, st.runs)
        assertEquals(4, st.p1r)
        assertEquals(0, st.p2r)
        assertEquals(8, st.bwr)
        assertEquals(2, st.strikerSlot)
    }

    @Test
    fun bowlerAndRetiredBatterRestoreCumulativeStatsOnReturn() {
        var st = startSampleMatch()

        // AUS 1 bowls 1 over conceding 6 runs
        repeat(6) {
            st = CricketScoringEngine.commitBall(st, PendingScore(active = true, batRuns = 1))
        }
        assertEquals(6, st.bwr)
        assertEquals(6, st.bwb)

        // Switch to AUS 2 for over 2
        st = CricketScoringEngine.selectBowler(st, "AUS 2", midOver = false)
        assertEquals("AUS 2", st.bwn)
        assertEquals(0, st.bwr)
        assertEquals(0, st.bwb)

        // Bring AUS 1 back mid-over -> cumulative figures 6 runs, 6 balls must restore
        st = CricketScoringEngine.selectBowler(st, "AUS 1", midOver = true)
        assertEquals("AUS 1", st.bwn)
        assertEquals(6, st.bwr)
        assertEquals(6, st.bwb)

        // Retire IND 1 hurt (scored 3 runs earlier), bring IND 3, then bring IND 1 back
        val ind1Runs = st.p1r
        st = CricketScoringEngine.selectNewBatter(st, "IND 3", slot = 1, markCurrentRetiredHurt = true)
        assertEquals("IND 3", st.p1n)
        assertEquals(0, st.p1r)
        assertTrue(st.batRows.first { it.name == "IND 1" }.out)

        st = CricketScoringEngine.selectNewBatter(st, "IND 1", slot = 1, markCurrentRetiredHurt = false)
        assertEquals("IND 1", st.p1n)
        assertEquals(ind1Runs, st.p1r)
        assertFalse(st.batRows.first { it.name == "IND 1" }.out)
    }
}
