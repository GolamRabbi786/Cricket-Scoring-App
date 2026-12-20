package com.example.model

import java.util.Locale

enum class TossDecision(val label: String) {
    BAT("Bat First"),
    BOWL("Bowl First")
}

enum class MatchStatus(val label: String) {
    LIVE("LIVE"),
    INNINGS_BREAK("INNINGS BREAK"),
    COMPLETED("COMPLETED")
}

enum class ExtraType(val shortCode: String, val displayName: String) {
    NONE("", "Legal Ball"),
    WIDE("WD", "Wide"),
    NO_BALL("NB", "No Ball"),
    BYE("B", "Bye"),
    LEG_BYE("LB", "Leg Bye")
}

enum class DismissalType(
    val shortCode: String,
    val displayName: String,
    val bowlerCredited: Boolean,
    val needsFielder: Boolean,
    val needsKeeper: Boolean,
    val allowedOnFreeHit: Boolean,
    val allowedOnWide: Boolean,
    val allowedOnNoBall: Boolean
) {
    BOWLED("b", "Bowled", true, false, false, false, false, false),
    CAUGHT("c", "Caught", true, true, false, false, false, false),
    LBW("lbw", "LBW", true, false, false, false, false, false),
    RUN_OUT("run out", "Run Out", false, true, false, true, true, true),
    STUMPED("st", "Stumped", true, false, true, false, true, false),
    HIT_WICKET("hit wkt", "Hit Wicket", true, false, false, false, true, false)
}

data class MatchRules(
    val freeHitOnNoBall: Boolean = true,
    val wideRunPenalty: Int = 1,
    val noBallRunPenalty: Int = 1,
    val lastManStanding: Boolean = false
)

data class Player(
    val id: String,
    val name: String,
    val jerseyNumber: Int = 0,
    val roleTag: String = "" // e.g. "C", "WK", "C/WK"
)

data class BatterStat(
    val playerId: String,
    val name: String,
    val runs: Int = 0,
    val balls: Int = 0,
    val fours: Int = 0,
    val sixes: Int = 0,
    val out: Boolean = false,
    val dismissalText: String = "not out",
    val dismissalType: DismissalType? = null,
    val battedOrder: Int = 0
) {
    val strikeRate: Double
        get() = if (balls > 0) (runs * 100.0) / balls else 0.0
}

data class BowlerStat(
    val playerId: String,
    val name: String,
    val legalBalls: Int = 0,
    val runsConceded: Int = 0,
    val wickets: Int = 0,
    val maidens: Int = 0,
    val wides: Int = 0,
    val noBalls: Int = 0,
    val dots: Int = 0,
    val foursConceded: Int = 0,
    val sixesConceded: Int = 0
) {
    val oversText: String
        get() = "${legalBalls / 6}.${legalBalls % 6}"

    val economy: Double
        get() = if (legalBalls > 0) (runsConceded * 6.0) / legalBalls else 0.0
}

data class FallOfWicket(
    val wicketNumber: Int,
    val batterName: String,
    val scoreAtFall: Int,
    val oversText: String,
    val dismissalText: String
)

data class BallEvent(
    val overNumber: Int,          // 0-based over index
    val ballInOver: Int,          // legal ball count after this delivery (0..6)
    val batterId: String,
    val batterName: String,
    val bowlerId: String,
    val bowlerName: String,
    val batRuns: Int,             // runs credited to batter off bat
    val extraRuns: Int,           // extra runs (penalty + running byes/wides)
    val extraType: ExtraType,
    val isLegal: Boolean,
    val wicket: Boolean,
    val dismissalType: DismissalType? = null,
    val dismissedBatterId: String? = null,
    val dismissedBatterName: String? = null,
    val fielderName: String = "",
    val dismissalText: String = "",
    val freeHitDelivery: Boolean = false,
    val totalRunsOnBall: Int = batRuns + extraRuns,
    val label: String = ""        // e.g. "4", "6", "W", "1Wd", "Nb+4", "2Lb"
)

data class OverSummary(
    val overNumber: Int,          // 1-based for display
    val bowlerName: String,
    val runs: Int,
    val wickets: Int,
    val isMaiden: Boolean,
    val ballLabels: List<String>
)

data class InningsState(
    val inningsNumber: Int,
    val battingTeamName: String,
    val bowlingTeamName: String,
    val totalRuns: Int = 0,
    val wickets: Int = 0,
    val legalBalls: Int = 0,
    val targetRuns: Int? = null,
    val wides: Int = 0,
    val noBalls: Int = 0,
    val byes: Int = 0,
    val legByes: Int = 0,
    val strikerId: String = "",
    val nonStrikerId: String = "",
    val currentBowlerId: String = "",
    val lastCompletedBowlerId: String = "",
    val nextBallFreeHit: Boolean = false,
    val partnershipRuns: Int = 0,
    val partnershipBalls: Int = 0,
    val needsNewBatter: Boolean = false,
    val needsNewBowler: Boolean = false,
    val isCompleted: Boolean = false,
    val batterStats: Map<String, BatterStat> = emptyMap(),
    val bowlerStats: Map<String, BowlerStat> = emptyMap(),
    val fallOfWickets: List<FallOfWicket> = emptyList(),
    val currentOverBalls: List<BallEvent> = emptyList(),
    val ballHistory: List<BallEvent> = emptyList(),
    val overSummaries: List<OverSummary> = emptyList(),
    val currentOverRuns: Int = 0,
    val currentOverLegalBalls: Int = 0,
    val currentOverWickets: Int = 0,
    val currentOverBatExtrasRuns: Int = 0 // runs charged to bowler for maiden check
) {
    val totalExtras: Int get() = wides + noBalls + byes + legByes
    val oversText: String get() = formatOvers(legalBalls)
    val runRate: Double get() = if (legalBalls > 0) (totalRuns * 6.0) / legalBalls else 0.0

    fun requiredRunRate(oversLimit: Int): Double? {
        val target = targetRuns ?: return null
        val ballsLeft = (oversLimit * 6 - legalBalls).coerceAtLeast(0)
        val runsNeeded = (target - totalRuns).coerceAtLeast(0)
        if (runsNeeded == 0) return 0.0
        if (ballsLeft == 0) return null
        return (runsNeeded * 6.0) / ballsLeft
    }

    fun projectedScore(oversLimit: Int): Int {
        if (legalBalls == 0) return 0
        return (runRate * oversLimit).toInt()
    }
}

data class CricketMatch(
    val id: String,
    val title: String,
    val venue: String = "",
    val teamAName: String,
    val teamBName: String,
    val teamAPlayers: List<Player>,
    val teamBPlayers: List<Player>,
    val oversLimit: Int,
    val playersPerTeam: Int,
    val tossWinner: String,
    val tossDecision: TossDecision,
    val rules: MatchRules = MatchRules(),
    val status: MatchStatus = MatchStatus.LIVE,
    val currentInningsNumber: Int = 1,
    val innings1: InningsState,
    val innings2: InningsState? = null,
    val resultText: String = "",
    val shareCode: String = "",
    val sharingEnabled: Boolean = false,
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    val activeInnings: InningsState
        get() = if (currentInningsNumber == 2 && innings2 != null) innings2 else innings1

    val battingPlayers: List<Player>
        get() = if (activeInnings.battingTeamName == teamAName) teamAPlayers else teamBPlayers

    val bowlingPlayers: List<Player>
        get() = if (activeInnings.bowlingTeamName == teamAName) teamAPlayers else teamBPlayers

    fun maxWickets(): Int = if (rules.lastManStanding) playersPerTeam else (playersPerTeam - 1).coerceAtLeast(1)
}

enum class CelebrationType {
    FOUR, SIX, WICKET, FREE_HIT, FIFTY, CENTURY, OVER_COMPLETE, INNINGS_BREAK, MATCH_WON
}

data class CelebrationEvent(
    val id: Long = System.nanoTime(),
    val type: CelebrationType,
    val title: String,
    val subtitle: String = ""
)

data class CloudMatchCard(
    val id: String = "",
    val title: String = "",
    val teamAName: String = "",
    val teamBName: String = "",
    val status: String = "LIVE",
    val oversLimit: Int = 6,
    val innings1Summary: String = "",
    val innings2Summary: String = "",
    val resultText: String = "",
    val shareCode: String = "",
    val sharingEnabled: Boolean = false,
    val updatedAtMillis: Long = 0L
)

data class SharedMatchSnapshot(
    val shareCode: String = "",
    val ownerId: String = "",
    val title: String = "",
    val venue: String = "",
    val teamAName: String = "",
    val teamBName: String = "",
    val oversLimit: Int = 6,
    val playersPerTeam: Int = 11,
    val tossWinner: String = "",
    val tossDecision: String = "BAT",
    val status: String = "LIVE",
    val currentInnings: Int = 1,
    val resultText: String = "",
    val sharingEnabled: Boolean = true,
    val innings1: InningsState? = null,
    val innings2: InningsState? = null,
    val updatedAtMillis: Long = 0L
)

fun formatOvers(legalBalls: Int): String = "${legalBalls / 6}.${legalBalls % 6}"

fun formatDecimal(value: Double, decimals: Int = 2): String =
    String.format(Locale.US, "%.${decimals}f", value)
