package com.example

import com.example.engine.CricketScoringEngine
import com.example.model.DismissalType
import com.example.model.ExtraType
import com.example.model.MatchStatus
import com.example.model.TossDecision
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CricketScoringEngineTest {

    private fun sampleMatch(playersPerTeam: Int = 4, oversLimit: Int = 2) =
        CricketScoringEngine.createMatch(
            teamAName = "Dhaka Tigers",
            teamBName = "Chittagong Kings",
            teamAPlayers = CricketScoringEngine.defaultPlayers("Tiger", playersPerTeam),
            teamBPlayers = CricketScoringEngine.defaultPlayers("King", playersPerTeam),
            oversLimit = oversLimit,
            tossWinner = "Dhaka Tigers",
            tossDecision = TossDecision.BAT,
            strikerId = "tiger_p1",
            nonStrikerId = "tiger_p2",
            openingBowlerId = "king_p1",
            venue = "Mirpur"
        )

    @Test
    fun ballByBallScoringAndStrikeRotation() {
        var match = sampleMatch()
        match = CricketScoringEngine.recordBall(match, batRuns = 1).match
        assertEquals(1, match.activeInnings.totalRuns)
        assertEquals(1, match.activeInnings.legalBalls)
        assertEquals("tiger_p2", match.activeInnings.strikerId)
        assertEquals("tiger_p1", match.activeInnings.nonStrikerId)

        match = CricketScoringEngine.recordBall(match, batRuns = 4).match
        assertEquals(5, match.activeInnings.totalRuns)
        assertEquals(2, match.activeInnings.legalBalls)
        assertEquals(4, match.activeInnings.batterStats["tiger_p2"]?.runs)
        assertEquals(1, match.activeInnings.batterStats["tiger_p2"]?.fours)

        match = CricketScoringEngine.recordBall(match, batRuns = 6).match
        assertEquals(11, match.activeInnings.totalRuns)
        assertEquals(1, match.activeInnings.batterStats["tiger_p2"]?.sixes)
    }

    @Test
    fun wideNoBallFreeHitAndExtrasRules() {
        var match = sampleMatch()

        // Wide adds penalty + extra runs, illegal delivery
        match = CricketScoringEngine.recordBall(match, extraType = ExtraType.WIDE, extraAdditionalRuns = 1).match
        assertEquals(2, match.activeInnings.totalRuns)
        assertEquals(2, match.activeInnings.wides)
        assertEquals(0, match.activeInnings.legalBalls)
        // Running 1 extra on wide swaps strike
        assertEquals("tiger_p2", match.activeInnings.strikerId)

        // No Ball sets Free Hit
        match = CricketScoringEngine.recordBall(match, batRuns = 2, extraType = ExtraType.NO_BALL).match
        assertEquals(5, match.activeInnings.totalRuns)
        assertEquals(1, match.activeInnings.noBalls)
        assertEquals(0, match.activeInnings.legalBalls)
        assertTrue(match.activeInnings.nextBallFreeHit)

        // Bowled on Free Hit must NOT dismiss batter
        match = CricketScoringEngine.recordBall(
            match,
            batRuns = 0,
            isWicket = true,
            dismissalType = DismissalType.BOWLED
        ).match
        assertEquals(0, match.activeInnings.wickets)
        assertFalse(match.activeInnings.nextBallFreeHit)
        assertEquals(1, match.activeInnings.legalBalls)

        // Bye & Leg Bye don't charge bowler runs
        val bowlerRunsBefore = match.activeInnings.bowlerStats["king_p1"]?.runsConceded ?: 0
        match = CricketScoringEngine.recordBall(match, extraType = ExtraType.BYE, extraAdditionalRuns = 2).match
        match = CricketScoringEngine.recordBall(match, extraType = ExtraType.LEG_BYE, extraAdditionalRuns = 1).match
        assertEquals(8, match.activeInnings.totalRuns)
        assertEquals(2, match.activeInnings.byes)
        assertEquals(1, match.activeInnings.legByes)
        assertEquals(bowlerRunsBefore, match.activeInnings.bowlerStats["king_p1"]?.runsConceded)
    }

    @Test
    fun runOutNonStrikerAndNextBatterFlow() {
        var match = sampleMatch(playersPerTeam = 3)
        match = CricketScoringEngine.recordBall(
            match,
            batRuns = 1,
            isWicket = true,
            dismissalType = DismissalType.RUN_OUT,
            dismissedBatterId = "tiger_p2",
            fielderName = "King 2"
        ).match

        val inn = match.activeInnings
        assertEquals(1, inn.wickets)
        assertTrue(inn.needsNewBatter)
        assertTrue(inn.batterStats["tiger_p2"]?.out == true)
        assertEquals("run out (King 2)", inn.batterStats["tiger_p2"]?.dismissalText)
        assertEquals(0, inn.bowlerStats["king_p1"]?.wickets)

        // Select next batter clears needsNewBatter
        match = CricketScoringEngine.selectNextBatter(match, "tiger_p3")
        assertFalse(match.activeInnings.needsNewBatter)
        assertEquals("tiger_p3", match.activeInnings.strikerId)
    }

    @Test
    fun overCompletionPromptsNewBowlerAndSwapsStrike() {
        var match = sampleMatch()
        repeat(6) {
            match = CricketScoringEngine.recordBall(match, batRuns = 0).match
        }
        val inn = match.activeInnings
        assertEquals(6, inn.legalBalls)
        assertTrue(inn.needsNewBowler)
        assertEquals("tiger_p2", inn.strikerId)
        assertEquals(1, inn.bowlerStats["king_p1"]?.maidens)
        assertEquals(1, inn.overSummaries.size)
        assertTrue(inn.overSummaries[0].isMaiden)

        match = CricketScoringEngine.selectBowler(match, "king_p2")
        assertFalse(match.activeInnings.needsNewBowler)
        assertEquals("king_p2", match.activeInnings.currentBowlerId)
    }

    @Test
    fun twoPlayerMatchAllOutNeverDeadlocksOnNeedsNewBatter() {
        var match = sampleMatch(playersPerTeam = 2, oversLimit = 2)
        match = CricketScoringEngine.recordBall(
            match,
            isWicket = true,
            dismissalType = DismissalType.LBW
        ).match
        assertEquals(MatchStatus.INNINGS_BREAK, match.status)
        assertFalse(match.activeInnings.needsNewBatter)
        assertTrue(match.activeInnings.isCompleted)
    }

    @Test
    fun renameMatchEntitiesUpdatesAllStatsAndHandlesSwappedNames() {
        var match = sampleMatch(playersPerTeam = 3, oversLimit = 2)
        match = CricketScoringEngine.recordBall(
            match,
            isWicket = true,
            dismissalType = DismissalType.CAUGHT,
            fielderName = "King 2"
        ).match
        match = CricketScoringEngine.selectNextBatter(match, "tiger_p3")

        val renamedTeamA = match.teamAPlayers.map {
            when (it.id) {
                "tiger_p1" -> it.copy(name = "Tamim")
                "tiger_p3" -> it.copy(name = "Shakib")
                else -> it
            }
        }
        val renamedTeamB = match.teamBPlayers.map {
            when (it.id) {
                "king_p1" -> it.copy(name = "Taskin")
                "king_p2" -> it.copy(name = "Mushfiq")
                else -> it
            }
        }

        // Also test swapping Team A <-> Team B names cleanly
        val updated = CricketScoringEngine.renameMatchEntities(
            match = match,
            newTeamAName = "Chittagong Kings",
            newTeamBName = "Dhaka Tigers",
            newVenue = "Sylhet Stadium",
            updatedTeamAPlayers = renamedTeamA,
            updatedTeamBPlayers = renamedTeamB
        )

        assertEquals("Chittagong Kings vs Dhaka Tigers", updated.title)
        assertEquals("Sylhet Stadium", updated.venue)
        assertEquals("Chittagong Kings", updated.innings1.battingTeamName)
        assertEquals("Dhaka Tigers", updated.innings1.bowlingTeamName)
        assertEquals("Chittagong Kings", updated.tossWinner)
        assertTrue(updated.resultText.startsWith("Chittagong Kings"))
        assertEquals("Tamim", updated.innings1.batterStats["tiger_p1"]?.name)
        assertEquals("Shakib", updated.innings1.batterStats["tiger_p3"]?.name)
        assertEquals("Taskin", updated.innings1.bowlerStats["king_p1"]?.name)
        assertEquals("c Mushfiq b Taskin", updated.innings1.batterStats["tiger_p1"]?.dismissalText)
        assertEquals("Tamim", updated.innings1.fallOfWickets.first().batterName)
        assertEquals("c Mushfiq b Taskin", updated.innings1.fallOfWickets.first().dismissalText)
        assertNotNull(updated.innings1.ballHistory.firstOrNull())
        assertEquals("Tamim", updated.innings1.ballHistory.first().batterName)
        assertEquals("Taskin", updated.innings1.ballHistory.first().bowlerName)
    }

    @Test
    fun repairCreaseFixesDeadlockedEmptySlots() {
        val base = sampleMatch(playersPerTeam = 3)
        val broken = base.copy(
            innings1 = base.innings1.copy(strikerId = "", needsNewBatter = false, currentBowlerId = "", needsNewBowler = false)
        )
        val fixed = CricketScoringEngine.repairCreaseIfNeeded(broken)
        assertTrue(fixed.activeInnings.needsNewBatter)
        assertTrue(fixed.activeInnings.needsNewBowler)
    }

    @Test
    fun customOversSupportedAndClampedSafely() {
        val customMatch = sampleMatch(playersPerTeam = 5, oversLimit = 17)
        assertEquals(17, customMatch.oversLimit)

        val overHundred = sampleMatch(playersPerTeam = 5, oversLimit = 150)
        assertEquals(100, overHundred.oversLimit)

        // Play 1 over + 1 ball (so at least 2 overs needed)
        var live = sampleMatch(playersPerTeam = 5, oversLimit = 10)
        repeat(6) { live = CricketScoringEngine.recordBall(live, batRuns = 1).match }
        live = CricketScoringEngine.selectBowler(live, "king_p2")
        live = CricketScoringEngine.recordBall(live, batRuns = 0).match

        val clamped = CricketScoringEngine.renameMatchEntities(
            match = live,
            newTeamAName = live.teamAName,
            newTeamBName = live.teamBName,
            newOversLimit = 1
        )
        assertEquals(2, clamped.oversLimit)
    }
}
