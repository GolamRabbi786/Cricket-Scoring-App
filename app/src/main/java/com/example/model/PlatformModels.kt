package com.example.model

import java.util.UUID

enum class CricketBallFormat(val label: String, val bnLabel: String) {
    TAPE_TENNIS("Tape Tennis", "টেপ টেনিস"),
    TENNIS_BALL("Tennis Ball", "টেনিস বল"),
    HARD_BALL("Hard Ball", "হার্ড বল")
}

enum class TournamentFormat(val label: String) {
    LEAGUE("League"),
    ROUND_ROBIN("Round Robin"),
    KNOCKOUT("Knockout"),
    GROUP_STAGE("Group Stage")
}

enum class TournamentScope(val label: String) {
    VILLAGE("Village / Gram"),
    LOCAL_CLUB("Local Club"),
    UNION("Union Cup"),
    UPAZILA("Upazila Championship"),
    DISTRICT("District League")
}

enum class TournamentStatus(val label: String) {
    UPCOMING("UPCOMING"),
    ACTIVE("ACTIVE"),
    COMPLETED("COMPLETED")
}

enum class FixtureStage(val label: String) {
    GROUP("Group"),
    LEAGUE("League"),
    QUARTER_FINAL("Quarter Final"),
    SEMI_FINAL("Semi Final"),
    FINAL("Final")
}

enum class UserRole(
    val label: String,
    val canManageSystem: Boolean,
    val canManageTournaments: Boolean,
    val canScoreLive: Boolean,
    val canManageTeams: Boolean,
    val canManageFinance: Boolean,
    val permissionsSummary: String
) {
    SUPER_ADMIN("Super Admin", true, true, true, true, true, "Full platform access, approvals, roles, finance & settings"),
    TOURNAMENT_ADMIN("Tournament Admin", false, true, true, true, true, "Create tournaments, fixtures, teams & budget"),
    SCORER("Scorer", false, false, true, false, false, "Live ball-by-ball scoring, DLS, undo & corrections"),
    UMPIRE("Umpire", false, false, true, false, false, "Match status, toss, rain delay, walkover & review"),
    TEAM_MANAGER("Team Manager", false, false, false, true, false, "Manage squads, playing XI & entry fees"),
    PLAYER("Player", false, false, false, false, false, "View profile, rankings, fixtures & live scores"),
    PUBLIC_VIEWER("Public Viewer", false, false, false, false, false, "Watch live scores, leaderboards & scorecards")
}

data class Tournament(
    val id: String = "trn_${UUID.randomUUID().toString().take(8)}",
    val name: String,
    val season: String = "2026",
    val ballFormat: CricketBallFormat = CricketBallFormat.TAPE_TENNIS,
    val format: TournamentFormat = TournamentFormat.ROUND_ROBIN,
    val scope: TournamentScope = TournamentScope.LOCAL_CLUB,
    val status: TournamentStatus = TournamentStatus.ACTIVE,
    val oversPerMatch: Int = 8,
    val entryFeeBdt: Double = 0.0,
    val prizePoolBdt: Double = 0.0,
    val venue: String = "",
    val rulesText: String = "Standard local cricket rules. Free hit on No Ball.",
    val teamIds: List<String> = emptyList(),
    val winnerTeamName: String = "",
    val runnerUpTeamName: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)

data class Fixture(
    val id: String = "fix_${UUID.randomUUID().toString().take(8)}",
    val tournamentId: String,
    val stage: FixtureStage = FixtureStage.LEAGUE,
    val teamAName: String,
    val teamBName: String,
    val venue: String = "",
    val scheduledDateText: String = "TBD",
    val oversLimit: Int = 8,
    val status: String = "UPCOMING", // UPCOMING, LIVE, COMPLETED
    val winnerName: String = "",
    val summaryText: String = "",
    val teamARuns: Int = 0,
    val teamAOvers: Double = 0.0,
    val teamBRuns: Int = 0,
    val teamBOvers: Double = 0.0,
    val linkedMatchId: String = ""
)

data class PointsTableRow(
    val teamName: String,
    val played: Int = 0,
    val won: Int = 0,
    val lost: Int = 0,
    val tied: Int = 0,
    val noResult: Int = 0,
    val points: Int = 0,
    val runsScored: Int = 0,
    val oversFaced: Double = 0.0,
    val runsConceded: Int = 0,
    val oversBowled: Double = 0.0
) {
    val netRunRate: Double
        get() {
            val forRate = if (oversFaced > 0.0) runsScored / oversFaced else 0.0
            val againstRate = if (oversBowled > 0.0) runsConceded / oversBowled else 0.0
            return forRate - againstRate
        }
}

data class TeamProfile(
    val id: String = "tm_${UUID.randomUUID().toString().take(8)}",
    val name: String,
    val shortCode: String = "",
    val area: String = "",
    val ballFormat: CricketBallFormat = CricketBallFormat.TAPE_TENNIS,
    val captainName: String = "",
    val viceCaptainName: String = "",
    val wicketKeeperName: String = "",
    val squadNames: List<String> = emptyList(),
    val entryFeePaid: Boolean = false,
    val isFavorite: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis()
)

data class PlayerProfile(
    val id: String = "pl_${UUID.randomUUID().toString().take(8)}",
    val name: String,
    val jerseyNumber: Int = 7,
    val teamName: String = "",
    val battingStyle: String = "Right-hand Bat",
    val bowlingStyle: String = "Right-arm Medium",
    val role: String = "All-Rounder",
    val isFavorite: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis()
)

data class Venue(
    val id: String = "vn_${UUID.randomUUID().toString().take(8)}",
    val name: String,
    val upazilaOrCity: String = "",
    val pitchType: String = "Turf / Matting",
    val rentPerMatchBdt: Double = 0.0
)

data class MatchOfficial(
    val id: String = "off_${UUID.randomUUID().toString().take(8)}",
    val name: String,
    val role: String = "Umpire", // Umpire, Scorer
    val phone: String = "",
    val feePerMatchBdt: Double = 0.0
)

enum class FinanceType(val label: String) {
    INCOME("Income"),
    EXPENSE("Expense")
}

data class FinanceEntry(
    val id: String = "fin_${UUID.randomUUID().toString().take(8)}",
    val title: String,
    val category: String, // Entry Fee, Sponsorship, Prize Money, Umpire Fee, Ground Rent, Equipment, Other
    val type: FinanceType,
    val amountBdt: Double,
    val isPaid: Boolean = true,
    val tournamentId: String = "",
    val note: String = "",
    val timestampMillis: Long = System.currentTimeMillis()
)

data class ActivityLogEntry(
    val id: String = "act_${UUID.randomUUID().toString().take(8)}",
    val title: String,
    val subtitle: String,
    val timestampMillis: Long = System.currentTimeMillis()
)

data class LeaderboardBatter(
    val name: String,
    val teamName: String,
    val matches: Int,
    val innings: Int,
    val runs: Int,
    val balls: Int,
    val outs: Int,
    val fours: Int,
    val sixes: Int,
    val highestScore: Int
) {
    val strikeRate: Double get() = if (balls > 0) (runs * 100.0) / balls else 0.0
    val average: Double get() = if (outs > 0) runs.toDouble() / outs else runs.toDouble()
}

data class LeaderboardBowler(
    val name: String,
    val teamName: String,
    val matches: Int,
    val legalBalls: Int,
    val runsConceded: Int,
    val wickets: Int,
    val maidens: Int,
    val bestWickets: Int,
    val bestRuns: Int
) {
    val oversText: String get() = formatOvers(legalBalls)
    val economy: Double get() = if (legalBalls > 0) (runsConceded * 6.0) / legalBalls else 0.0
    val bestFigures: String get() = "$bestWickets/$bestRuns"
}

data class TeamRankingRow(
    val teamName: String,
    val matches: Int,
    val wins: Int,
    val losses: Int,
    val ties: Int,
    val totalRunsFor: Int,
    val totalWicketsTaken: Int
) {
    val winPct: Double get() = if (matches > 0) (wins * 100.0) / matches else 0.0
}

data class DlsResult(
    val parScore: Int,
    val revisedTarget: Int,
    val team1ResourcePct: Double,
    val team2ResourcePct: Double
)
