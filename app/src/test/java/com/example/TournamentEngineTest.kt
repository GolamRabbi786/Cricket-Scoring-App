package com.example

import com.example.engine.CricketScoringEngine
import com.example.engine.TournamentEngine
import com.example.model.CricketBallFormat
import com.example.model.ExtraType
import com.example.model.Fixture
import com.example.model.MatchStatus
import com.example.model.Player
import com.example.model.TossDecision
import com.example.model.Tournament
import com.example.model.TournamentFormat
import com.example.ui.components.BallHistoryAnalyzer
import com.example.ui.components.MatchAnalysisEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TournamentEngineTest {

    private fun sampleMatch(overs: Int = 6) =
        CricketScoringEngine.createMatch(
            teamAName = "Dhaka Tigers",
            teamBName = "Sylhet Royals",
            teamAPlayers = CricketScoringEngine.defaultPlayers("Tiger", 6),
            teamBPlayers = CricketScoringEngine.defaultPlayers("Royal", 6),
            oversLimit = overs,
            tossWinner = "Dhaka Tigers",
            tossDecision = TossDecision.BAT,
            strikerId = "tiger_p1",
            nonStrikerId = "tiger_p2",
            openingBowlerId = "royal_p1",
            venue = "Mirpur Field"
        )

    @Test
    fun generateFixtures_roundRobinAndKnockout() {
        val rr = Tournament(name = "Village Cup", format = TournamentFormat.ROUND_ROBIN, oversPerMatch = 8)
        val rrFixtures = TournamentEngine.generateFixtures(rr, listOf("A", "B", "C", "D"))
        assertEquals(6, rrFixtures.size)

        val ko = Tournament(name = "Knockout Cup", format = TournamentFormat.KNOCKOUT, oversPerMatch = 6)
        val koFixtures = TournamentEngine.generateFixtures(ko, listOf("A", "B", "C", "D"))
        assertEquals(2, koFixtures.size)
    }

    @Test
    fun computePointsTable_sortsByPointsThenNrr() {
        val fixtures = listOf(
            Fixture(
                tournamentId = "t1",
                teamAName = "Alpha",
                teamBName = "Beta",
                status = "COMPLETED",
                winnerName = "Alpha",
                teamARuns = 100,
                teamAOvers = 10.0,
                teamBRuns = 70,
                teamBOvers = 10.0
            ),
            Fixture(
                tournamentId = "t1",
                teamAName = "Gamma",
                teamBName = "Delta",
                status = "COMPLETED",
                winnerName = "Gamma",
                teamARuns = 90,
                teamAOvers = 10.0,
                teamBRuns = 80,
                teamBOvers = 10.0
            )
        )
        val table = TournamentEngine.computePointsTable(listOf("Alpha", "Beta", "Gamma", "Delta"), fixtures)
        assertEquals("Alpha", table[0].teamName)
        assertEquals(2, table[0].points)
        assertEquals(3.0, table[0].netRunRate, 0.01)
        assertEquals("Gamma", table[1].teamName)
        assertEquals(1.0, table[1].netRunRate, 0.01)
    }

    @Test
    fun calculateDls_reducesTargetWhenOversReduced() {
        val full = TournamentEngine.calculateDls(team1Score = 120, originalOvers = 10, team2RevisedOvers = 10, wicketsLostWhenStopped = 0)
        val rain = TournamentEngine.calculateDls(team1Score = 120, originalOvers = 10, team2RevisedOvers = 6, wicketsLostWhenStopped = 2)
        assertEquals(121, full.revisedTarget)
        assertTrue(rain.revisedTarget in 1..120)
        assertTrue(rain.parScore <= rain.revisedTarget)
    }

    @Test
    fun aggregateBattersAndBowlers_computesRealStats() {
        var match = sampleMatch()
        match = CricketScoringEngine.recordBall(match, batRuns = 6, extraType = ExtraType.NONE).match
        match = CricketScoringEngine.recordBall(match, batRuns = 4, extraType = ExtraType.NONE).match
        match = CricketScoringEngine.recordBall(
            match,
            batRuns = 0,
            extraType = ExtraType.NONE,
            isWicket = true,
            dismissalType = com.example.model.DismissalType.BOWLED
        ).match

        val batters = TournamentEngine.aggregateBatters(listOf(match))
        assertEquals("Tiger 1", batters.first().name)
        assertEquals(10, batters.first().runs)
        assertEquals(1, batters.first().sixes)
        assertEquals(1, batters.first().fours)

        val bowlers = TournamentEngine.aggregateBowlers(listOf(match))
        assertEquals("Royal 1", bowlers.first().name)
        assertEquals(1, bowlers.first().wickets)
        assertEquals(10, bowlers.first().runsConceded)
    }

    @Test
    fun applyManualCorrectionAndSuperOverAndSpecialResult() {
        val base = sampleMatch()
        val corrected = CricketScoringEngine.applyManualCorrection(base, newTotalRuns = 42, newWickets = 2, newLegalBalls = 14)
        assertEquals(42, corrected.activeInnings.totalRuns)
        assertEquals(2, corrected.activeInnings.wickets)
        assertEquals(14, corrected.activeInnings.legalBalls)

        val superOver = CricketScoringEngine.createSuperOverMatch(base)
        assertEquals(1, superOver.oversLimit)
        assertEquals(MatchStatus.LIVE, superOver.status)

        val rainStopped = CricketScoringEngine.applySpecialResult(base, "Match Abandoned", markCompleted = true)
        assertEquals(MatchStatus.COMPLETED, rainStopped.status)
        assertEquals("Match Abandoned", rainStopped.resultText)
    }

    @Test
    fun exportMatchCsv_containsTeamsAndHeaders() {
        val m = sampleMatch()
        val csv = TournamentEngine.exportMatchCsv(m)
        assertTrue(csv.contains("Cricket Scoring App Scorecard CSV"))
        assertTrue(csv.contains("Dhaka Tigers"))
        assertTrue(csv.contains("Batter,Runs,Balls,4s,6s,SR,Dismissal"))
        assertTrue(csv.contains("Bowler,Overs,Maidens,Runs,Wickets,Economy"))
    }

    @Test
    fun computeWinProbability_tracksChaseAndCompletion() {
        var match = sampleMatch(overs = 6)
        val (startA, startB) = TournamentEngine.computeWinProbability(match)
        assertEquals(50, startA)
        assertEquals(50, startB)

        // Rapid start boosts batting team's (Team A) win probability
        match = CricketScoringEngine.recordBall(match, batRuns = 6, extraType = ExtraType.NONE).match
        match = CricketScoringEngine.recordBall(match, batRuns = 6, extraType = ExtraType.NONE).match
        val (afterSixesA, afterSixesB) = TournamentEngine.computeWinProbability(match)
        assertTrue(afterSixesA > 50)
        assertEquals(100, afterSixesA + afterSixesB)

        // Completed match gives 100/0 or 0/100 or 50/50 for tie
        val doneA = CricketScoringEngine.applySpecialResult(match, "Dhaka Tigers won by 10 runs", markCompleted = true)
        assertEquals(100 to 0, TournamentEngine.computeWinProbability(doneA))

        val tied = CricketScoringEngine.applySpecialResult(match, "Match Tied", markCompleted = true)
        assertEquals(50 to 50, TournamentEngine.computeWinProbability(tied))
    }

    @Test
    fun applyPenaltyRuns_addsRunsWithoutConsumingBall() {
        val base = sampleMatch()
        val withPen = CricketScoringEngine.applyPenaltyRuns(base, 5)
        assertEquals(base.activeInnings.totalRuns + 5, withPen.activeInnings.totalRuns)
        assertEquals(base.activeInnings.legalBalls, withPen.activeInnings.legalBalls)
    }

    @Test
    fun ballHistoryAnalyzer_buildsBatterLogsAndOverAnalysis() {
        var match = sampleMatch(overs = 6)
        // Complete a maiden over (6 dot balls)
        repeat(6) {
            match = CricketScoringEngine.recordBall(match, batRuns = 0, extraType = ExtraType.NONE).match
        }
        // Select next bowler as required by cricket rules after over completes
        match = CricketScoringEngine.selectBowler(match, "royal_p2")
        // Start over 2 with wide, 4, 6, wicket
        match = CricketScoringEngine.recordBall(match, batRuns = 0, extraType = ExtraType.WIDE).match
        match = CricketScoringEngine.recordBall(match, batRuns = 4, extraType = ExtraType.NONE).match
        match = CricketScoringEngine.recordBall(match, batRuns = 6, extraType = ExtraType.NONE).match
        match = CricketScoringEngine.recordBall(
            match,
            batRuns = 0,
            extraType = ExtraType.NONE,
            isWicket = true,
            dismissalType = com.example.model.DismissalType.CAUGHT
        ).match

        val overs = BallHistoryAnalyzer.buildOverAnalysisList(match.activeInnings)
        assertEquals(2, overs.size)
        // Sorted descending: Over 2 (live) first, Over 1 (maiden) second
        val over2 = overs[0]
        assertEquals(2, over2.overNumber)
        assertTrue(over2.isLive)
        assertEquals(11, over2.runs) // 1 wide + 4 + 6
        assertEquals(1, over2.extras)
        assertEquals(1, over2.wickets)
        assertEquals(1, over2.fours)
        assertEquals(1, over2.sixes)

        val over1 = overs[1]
        assertEquals(1, over1.overNumber)
        assertFalse(over1.isLive)
        assertTrue(over1.isMaiden)
        assertEquals(6, over1.dots)
        assertEquals(0, over1.runs)

        val batterLogs = BallHistoryAnalyzer.buildBatterBallLogs(match.activeInnings)
        assertTrue(batterLogs.isNotEmpty())
        val firstBatter = batterLogs.first()
        assertEquals(6, firstBatter.dots) // Faced 6 dot balls in over 1
        assertEquals(6, firstBatter.deliveries.size)
    }

    @Test
    fun matchAnalysisEngine_computesTeamWormAndPhases() {
        var match = sampleMatch(overs = 6)
        // Over 1: 4, 6, 0, 1, 2, 0 => 13 runs
        match = CricketScoringEngine.recordBall(match, batRuns = 4, extraType = ExtraType.NONE).match
        match = CricketScoringEngine.recordBall(match, batRuns = 6, extraType = ExtraType.NONE).match
        match = CricketScoringEngine.recordBall(match, batRuns = 0, extraType = ExtraType.NONE).match
        match = CricketScoringEngine.recordBall(match, batRuns = 1, extraType = ExtraType.NONE).match
        match = CricketScoringEngine.recordBall(match, batRuns = 2, extraType = ExtraType.NONE).match
        match = CricketScoringEngine.recordBall(match, batRuns = 0, extraType = ExtraType.NONE).match

        val summary = MatchAnalysisEngine.computeTeamSummary(match.activeInnings)
        assertEquals(13, summary.runs)
        assertEquals(1, summary.fours)
        assertEquals(1, summary.sixes)
        assertEquals(10, summary.boundaryRuns)
        assertEquals(2, summary.dots)
        assertEquals(2, summary.onesToThrees)

        val worm = MatchAnalysisEngine.computeWormPoints(match.activeInnings)
        assertEquals(1, worm.size)
        assertEquals(1, worm[0].overNumber)
        assertEquals(13, worm[0].cumulativeRuns)
        assertEquals(13, worm[0].overRuns)

        val phases = MatchAnalysisEngine.computePhaseStats(match.activeInnings, oversLimit = 6)
        assertEquals(3, phases.size)
        assertEquals("Powerplay", phases[0].label)
        assertEquals(13, phases[0].runs)
    }
}
