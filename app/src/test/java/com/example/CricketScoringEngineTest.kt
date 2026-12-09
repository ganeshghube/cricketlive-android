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
}
