package com.example.engine

import com.example.model.CricketMatch
import com.example.model.DlsResult
import com.example.model.Fixture
import com.example.model.FixtureStage
import com.example.model.LeaderboardBatter
import com.example.model.LeaderboardBowler
import com.example.model.MatchStatus
import com.example.model.PointsTableRow
import com.example.model.TeamRankingRow
import com.example.model.Tournament
import com.example.model.TournamentFormat
import com.example.model.formatDecimal
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Pure Kotlin analytics & tournament calculation engine for Boundary:
 * Fixture generation, Points Table with NRR, DLS par score & revised target,
 * real Leaderboard aggregation from match records, and CSV export.
 */
object TournamentEngine {

    /**
     * Generates balanced Round-Robin / League / Group / Knockout fixtures for the given teams.
     */
    fun generateFixtures(
        tournament: Tournament,
        teamNames: List<String>
    ): List<Fixture> {
        val teams = teamNames.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        if (teams.size < 2) return emptyList()

        return when (tournament.format) {
            TournamentFormat.KNOCKOUT -> {
                val pairs = mutableListOf<Fixture>()
                val stage = when {
                    teams.size <= 2 -> FixtureStage.FINAL
                    teams.size <= 4 -> FixtureStage.SEMI_FINAL
                    else -> FixtureStage.QUARTER_FINAL
                }
                var i = 0
                while (i + 1 < teams.size) {
                    pairs += Fixture(
                        tournamentId = tournament.id,
                        stage = stage,
                        teamAName = teams[i],
                        teamBName = teams[i + 1],
                        venue = tournament.venue.ifBlank { "Main Ground" },
                        scheduledDateText = "Round 1 • Match ${(i / 2) + 1}",
                        oversLimit = tournament.oversPerMatch
                    )
                    i += 2
                }
                pairs
            }
            else -> {
                val stage = if (tournament.format == TournamentFormat.GROUP_STAGE) FixtureStage.GROUP else FixtureStage.LEAGUE
                val result = mutableListOf<Fixture>()
                var matchNum = 1
                for (i in teams.indices) {
                    for (j in (i + 1) until teams.size) {
                        result += Fixture(
                            tournamentId = tournament.id,
                            stage = stage,
                            teamAName = teams[i],
                            teamBName = teams[j],
                            venue = tournament.venue.ifBlank { "Main Ground" },
                            scheduledDateText = "Match $matchNum",
                            oversLimit = tournament.oversPerMatch
                        )
                        matchNum++
                    }
                }
                result
            }
        }
    }

    /**
     * Calculates official Points Table sorted by Points then Net Run Rate (NRR).
     */
    fun computePointsTable(teamNames: List<String>, fixtures: List<Fixture>): List<PointsTableRow> {
        val rows = linkedMapOf<String, PointsTableRow>()
        teamNames.distinct().forEach { name ->
            rows[name] = PointsTableRow(teamName = name)
        }
        fixtures.forEach { f ->
            rows.getOrPut(f.teamAName) { PointsTableRow(f.teamAName) }
            rows.getOrPut(f.teamBName) { PointsTableRow(f.teamBName) }
            if (f.status != "COMPLETED") return@forEach

            val a = rows[f.teamAName] ?: return@forEach
            val b = rows[f.teamBName] ?: return@forEach
            val aTied = f.winnerName.equals("TIE", ignoreCase = true)
            val noRes = f.winnerName.equals("NO RESULT", ignoreCase = true) || f.winnerName.equals("ABANDONED", ignoreCase = true)
            val aWon = f.winnerName.equals(f.teamAName, ignoreCase = true)
            val bWon = f.winnerName.equals(f.teamBName, ignoreCase = true)

            rows[f.teamAName] = a.copy(
                played = a.played + 1,
                won = a.won + if (aWon) 1 else 0,
                lost = a.lost + if (bWon) 1 else 0,
                tied = a.tied + if (aTied) 1 else 0,
                noResult = a.noResult + if (noRes) 1 else 0,
                points = a.points + when {
                    aWon -> 2
                    aTied || noRes -> 1
                    else -> 0
                },
                runsScored = a.runsScored + f.teamARuns,
                oversFaced = a.oversFaced + f.teamAOvers,
                runsConceded = a.runsConceded + f.teamBRuns,
                oversBowled = a.oversBowled + f.teamBOvers
            )
            rows[f.teamBName] = b.copy(
                played = b.played + 1,
                won = b.won + if (bWon) 1 else 0,
                lost = b.lost + if (aWon) 1 else 0,
                tied = b.tied + if (aTied) 1 else 0,
                noResult = b.noResult + if (noRes) 1 else 0,
                points = b.points + when {
                    bWon -> 2
                    aTied || noRes -> 1
                    else -> 0
                },
                runsScored = b.runsScored + f.teamBRuns,
                oversFaced = b.oversFaced + f.teamBOvers,
                runsConceded = b.runsConceded + f.teamARuns,
                oversBowled = b.oversBowled + f.teamAOvers
            )
        }
        return rows.values.sortedWith(
            compareByDescending<PointsTableRow> { it.points }
                .thenByDescending { it.won }
                .thenByDescending { it.netRunRate }
        )
    }

    /**
     * Duckworth-Lewis-Stern inspired exponential resource curve calculator for rain-affected
     * short-format & limited-overs local matches (supports 1..100 overs).
     */
    fun calculateDls(
        team1Score: Int,
        originalOvers: Int,
        team2RevisedOvers: Int,
        wicketsLostWhenStopped: Int
    ): DlsResult {
        val orig = originalOvers.coerceIn(1, 100).toDouble()
        val rev = team2RevisedOvers.coerceIn(1, originalOvers.coerceAtLeast(1)).toDouble()
        val wkts = wicketsLostWhenStopped.coerceIn(0, 9)

        // Exponential resource decay scaled by wickets remaining
        fun resourcePercent(oversRemaining: Double, wicketsLost: Int): Double {
            if (oversRemaining <= 0.0 || wicketsLost >= 10) return 0.0
            val wicketFactor = (1.0 - (wicketsLost / 10.0).pow(1.45)).coerceIn(0.08, 1.0)
            val b = 0.055 * (50.0 / orig.coerceAtLeast(5.0)).coerceIn(0.5, 4.0)
            val raw = (1.0 - kotlin.math.exp(-b * oversRemaining)) / (1.0 - kotlin.math.exp(-b * orig))
            return (raw * wicketFactor * 100.0).coerceIn(0.0, 100.0)
        }

        val r1 = resourcePercent(orig, 0)
        val r2Full = resourcePercent(rev, 0)
        val r2Remaining = resourcePercent(rev, wkts)

        val parScore = (team1Score * (r2Remaining / r1.coerceAtLeast(1.0))).roundToInt().coerceAtLeast(0)
        val revisedTarget = ((team1Score * (r2Full / r1.coerceAtLeast(1.0))) + 1.0).toInt().coerceAtLeast(1)

        return DlsResult(
            parScore = parScore,
            revisedTarget = revisedTarget,
            team1ResourcePct = r1,
            team2ResourcePct = r2Full
        )
    }

    /**
     * Aggregates real batting leaderboards across all stored CricketMatch objects.
     */
    fun aggregateBatters(matches: List<CricketMatch>): List<LeaderboardBatter> {
        data class Acc(
            var name: String,
            var team: String,
            val matchIds: MutableSet<String> = mutableSetOf(),
            var innings: Int = 0,
            var runs: Int = 0,
            var balls: Int = 0,
            var outs: Int = 0,
            var fours: Int = 0,
            var sixes: Int = 0,
            var high: Int = 0
        )
        val map = mutableMapOf<String, Acc>()
        matches.forEach { m ->
            listOfNotNull(m.innings1, m.innings2).forEach { inn ->
                inn.batterStats.values.forEach { b ->
                    if (b.runs == 0 && b.balls == 0 && !b.out) return@forEach
                    val key = b.name.trim().lowercase()
                    val acc = map.getOrPut(key) { Acc(b.name, inn.battingTeamName) }
                    acc.matchIds += m.id
                    acc.innings++
                    acc.runs += b.runs
                    acc.balls += b.balls
                    if (b.out) acc.outs++
                    acc.fours += b.fours
                    acc.sixes += b.sixes
                    if (b.runs > acc.high) acc.high = b.runs
                }
            }
        }
        return map.values.map {
            LeaderboardBatter(it.name, it.team, it.matchIds.size, it.innings, it.runs, it.balls, it.outs, it.fours, it.sixes, it.high)
        }.sortedByDescending { it.runs }
    }

    /**
     * Aggregates real bowling leaderboards across all stored CricketMatch objects.
     */
    fun aggregateBowlers(matches: List<CricketMatch>): List<LeaderboardBowler> {
        data class Acc(
            var name: String,
            var team: String,
            val matchIds: MutableSet<String> = mutableSetOf(),
            var legalBalls: Int = 0,
            var runs: Int = 0,
            var wickets: Int = 0,
            var maidens: Int = 0,
            var bestW: Int = 0,
            var bestR: Int = Int.MAX_VALUE
        )
        val map = mutableMapOf<String, Acc>()
        matches.forEach { m ->
            listOfNotNull(m.innings1, m.innings2).forEach { inn ->
                inn.bowlerStats.values.forEach { bw ->
                    if (bw.legalBalls == 0 && bw.runsConceded == 0 && bw.wickets == 0) return@forEach
                    val key = bw.name.trim().lowercase()
                    val acc = map.getOrPut(key) { Acc(bw.name, inn.bowlingTeamName) }
                    acc.matchIds += m.id
                    acc.legalBalls += bw.legalBalls
                    acc.runs += bw.runsConceded
                    acc.wickets += bw.wickets
                    acc.maidens += bw.maidens
                    if (bw.wickets > acc.bestW || (bw.wickets == acc.bestW && bw.runsConceded < acc.bestR)) {
                        acc.bestW = bw.wickets
                        acc.bestR = bw.runsConceded
                    }
                }
            }
        }
        return map.values.map {
            LeaderboardBowler(
                name = it.name,
                teamName = it.team,
                matches = it.matchIds.size,
                legalBalls = it.legalBalls,
                runsConceded = it.runs,
                wickets = it.wickets,
                maidens = it.maidens,
                bestWickets = it.bestW,
                bestRuns = if (it.bestR == Int.MAX_VALUE) 0 else it.bestR
            )
        }.sortedWith(compareByDescending<LeaderboardBowler> { it.wickets }.thenBy { it.economy })
    }

    /**
     * Aggregates real team win/loss rankings across completed & live matches.
     */
    fun aggregateTeamRankings(matches: List<CricketMatch>): List<TeamRankingRow> {
        data class Acc(var matches: Int = 0, var wins: Int = 0, var losses: Int = 0, var ties: Int = 0, var runs: Int = 0, var wkts: Int = 0)
        val map = mutableMapOf<String, Acc>()
        matches.forEach { m ->
            val a = map.getOrPut(m.teamAName) { Acc() }
            val b = map.getOrPut(m.teamBName) { Acc() }
            a.matches++
            b.matches++
            listOfNotNull(m.innings1, m.innings2).forEach { inn ->
                if (inn.battingTeamName == m.teamAName) {
                    a.runs += inn.totalRuns
                    b.wkts += inn.wickets
                } else {
                    b.runs += inn.totalRuns
                    a.wkts += inn.wickets
                }
            }
            if (m.status == MatchStatus.COMPLETED) {
                when {
                    m.resultText.contains("Tied", ignoreCase = true) -> {
                        a.ties++; b.ties++
                    }
                    m.resultText.startsWith(m.teamAName, ignoreCase = true) -> {
                        a.wins++; b.losses++
                    }
                    m.resultText.startsWith(m.teamBName, ignoreCase = true) -> {
                        b.wins++; a.losses++
                    }
                }
            }
        }
        return map.entries.map { (name, acc) ->
            TeamRankingRow(name, acc.matches, acc.wins, acc.losses, acc.ties, acc.runs, acc.wkts)
        }.sortedWith(compareByDescending<TeamRankingRow> { it.wins }.thenByDescending { it.winPct })
    }

    /**
     * Builds a clean CSV scorecard string for zero-permission sharing via Android Share Sheet.
     */
    fun exportMatchCsv(match: CricketMatch): String = buildString {
        appendLine("Cricket Scoring App Scorecard CSV")
        appendLine("Match,\"${match.title}\"")
        appendLine("Venue,\"${match.venue}\"")
        appendLine("Overs,${match.oversLimit}")
        appendLine("Status,${match.status.label}")
        appendLine("Result,\"${match.resultText}\"")
        appendLine()
        listOfNotNull(match.innings1, match.innings2).forEach { inn ->
            appendLine("INNINGS ${inn.inningsNumber}: ${inn.battingTeamName} ${inn.totalRuns}/${inn.wickets} (${inn.oversText} ov)")
            appendLine("Batter,Runs,Balls,4s,6s,SR,Dismissal")
            inn.batterStats.values.sortedBy { it.battedOrder }.forEach { b ->
                appendLine("\"${b.name}\",${b.runs},${b.balls},${b.fours},${b.sixes},${formatDecimal(b.strikeRate, 1)},\"${b.dismissalText}\"")
            }
            appendLine()
            appendLine("Bowler,Overs,Maidens,Runs,Wickets,Economy")
            inn.bowlerStats.values.forEach { bw ->
                appendLine("\"${bw.name}\",${bw.oversText},${bw.maidens},${bw.runsConceded},${bw.wickets},${formatDecimal(bw.economy, 2)}")
            }
            appendLine()
        }
    }

    /**
     * Computes live Win Percentage (Team A %, Team B %) dynamically from match state:
     * - Completed match: 100/0 or 50/50 for tie/no result
     * - 2nd innings chase: factors runs needed, balls remaining, wickets in hand & CRR vs RRR
     * - 1st innings: factors current run rate momentum & wickets lost relative to par
     */
    fun computeWinProbability(match: CricketMatch): Pair<Int, Int> {
        if (match.status == MatchStatus.COMPLETED) {
            val res = match.resultText.lowercase()
            return when {
                "tied" in res || "abandoned" in res || "no result" in res -> 50 to 50
                match.resultText.startsWith(match.teamAName, ignoreCase = true) -> 100 to 0
                match.resultText.startsWith(match.teamBName, ignoreCase = true) -> 0 to 100
                else -> 50 to 50
            }
        }

        val totalBalls = (match.oversLimit * 6).coerceAtLeast(6)
        val maxWkts = (match.playersPerTeam - 1).coerceAtLeast(1)
        val inn = match.activeInnings

        // Batting team's live win probability (0.04 .. 0.96)
        val battingProb: Double = if (match.currentInningsNumber == 2 && (inn.targetRuns ?: 0) > 0) {
            val target = inn.targetRuns ?: 1
            val runsNeeded = (target - inn.totalRuns).coerceAtLeast(0)
            val ballsLeft = (totalBalls - inn.legalBalls).coerceAtLeast(0)
            val wktsInHand = (maxWkts - inn.wickets).coerceAtLeast(0)

            when {
                runsNeeded == 0 -> 1.0
                ballsLeft == 0 || wktsInHand == 0 -> 0.0
                else -> {
                    val reqRate = (runsNeeded * 6.0) / ballsLeft
                    val curRate = if (inn.legalBalls > 0) inn.runRate else 7.5
                    val parRate = ((target - 1) * 6.0) / totalBalls
                    val resourceFactor = (wktsInHand.toDouble() / maxWkts.toDouble()).coerceIn(0.1, 1.0)
                    val rateMargin = (parRate - reqRate) * 0.14 + (curRate - parRate) * 0.04
                    val wktBonus = (resourceFactor - 0.5) * 1.15
                    val z = rateMargin + wktBonus
                    (1.0 / (1.0 + kotlin.math.exp(-z * 1.45))).coerceIn(0.03, 0.97)
                }
            }
        } else {
            // 1st innings live momentum vs par 8.0 rpo baseline
            val ballsDone = inn.legalBalls
            if (ballsDone == 0 && inn.wickets == 0) {
                0.50
            } else {
                val crr = inn.runRate
                val wktRatio = inn.wickets.toDouble() / maxWkts.toDouble()
                val rateEdge = ((crr - 7.8) / 8.0).coerceIn(-0.4, 0.4)
                val wktPenalty = (wktRatio - 0.25) * 0.55
                val progressWeight = (ballsDone.toDouble() / totalBalls.toDouble()).coerceIn(0.25, 0.95)
                val raw = 0.50 + (rateEdge - wktPenalty) * (0.45 + 0.55 * progressWeight)
                raw.coerceIn(0.12, 0.88)
            }
        }

        val battingIsTeamA = inn.battingTeamName.equals(match.teamAName, ignoreCase = true)
        val battingPct = (battingProb * 100.0).roundToInt().coerceIn(0, 100)
        return if (battingIsTeamA) {
            battingPct to (100 - battingPct)
        } else {
            (100 - battingPct) to battingPct
        }
    }
}
