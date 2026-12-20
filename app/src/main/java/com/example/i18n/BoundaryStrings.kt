package com.example.i18n

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf

enum class AppLanguage(val code: String, val label: String) {
    EN("en", "EN"),
    BN("bn", "বাংলা")
}

data class BoundaryCopy(
    val appName: String,
    val dashboard: String,
    val liveScoring: String,
    val tournaments: String,
    val teamsPlayers: String,
    val leaderboards: String,
    val finance: String,
    val adminSettings: String,
    val newMatch: String,
    val quickMatch: String,
    val watchLive: String,
    val totalMatches: String,
    val liveMatches: String,
    val completed: String,
    val upcoming: String,
    val activeTournaments: String,
    val totalTeams: String,
    val totalPlayers: String,
    val venues: String,
    val topBatsmen: String,
    val topBowlers: String,
    val recentMatches: String,
    val recentActivity: String,
    val aiSummary: String,
    val generateSummary: String,
    val exportCsv: String,
    val offlineMode: String,
    val onlineMode: String,
    val syncNow: String,
    val language: String,
    val theme: String,
    val pointsTable: String,
    val fixtures: String,
    val income: String,
    val expense: String,
    val balance: String,
    val dlsCalculator: String,
    val superOver: String,
    val powerplay: String,
    val manualCorrection: String
)

private val EnglishCopy = BoundaryCopy(
    appName = "Cricket Scoring App",
    dashboard = "Dashboard",
    liveScoring = "Live Scoring",
    tournaments = "Tournaments",
    teamsPlayers = "Teams & Players",
    leaderboards = "Leaderboards",
    finance = "Finance",
    adminSettings = "Extra Settings",
    newMatch = "New Match",
    quickMatch = "Quick 6v6",
    watchLive = "Watch Live",
    totalMatches = "Matches",
    liveMatches = "Live",
    completed = "Completed",
    upcoming = "Upcoming",
    activeTournaments = "Tournaments",
    totalTeams = "Teams",
    totalPlayers = "Players",
    venues = "Venues",
    topBatsmen = "Top Run Scorers",
    topBowlers = "Top Wicket Takers",
    recentMatches = "Recent Matches",
    recentActivity = "Recent Activity",
    aiSummary = "AI Match Summary",
    generateSummary = "Generate AI Summary",
    exportCsv = "Export CSV",
    offlineMode = "OFFLINE",
    onlineMode = "ONLINE",
    syncNow = "Sync",
    language = "Language",
    theme = "Theme",
    pointsTable = "Points Table",
    fixtures = "Fixtures",
    income = "Income",
    expense = "Expenses",
    balance = "Net Balance",
    dlsCalculator = "DLS",
    superOver = "Super Over",
    powerplay = "Powerplay",
    manualCorrection = "Correct"
)

private val BengaliCopy = BoundaryCopy(
    appName = "ক্রিকেট স্কোরিং অ্যাপ",
    dashboard = "ড্যাশবোর্ড",
    liveScoring = "লাইভ স্কোরিং",
    tournaments = "টুর্নামেন্ট",
    teamsPlayers = "টিম ও প্লেয়ার",
    leaderboards = "লিডারবোর্ড",
    finance = "হিসাব-নিকাশ",
    adminSettings = "এক্সট্রা সেটিংস",
    newMatch = "নতুন ম্যাচ",
    quickMatch = "দ্রুত ৬v৬",
    watchLive = "লাইভ দেখুন",
    totalMatches = "মোট ম্যাচ",
    liveMatches = "লাইভ",
    completed = "সম্পন্ন",
    upcoming = "আসন্ন",
    activeTournaments = "টুর্নামেন্ট",
    totalTeams = "মোট দল",
    totalPlayers = "প্লেয়ার",
    venues = "মাঠ",
    topBatsmen = "সর্বোচ্চ রান",
    topBowlers = "সর্বোচ্চ উইকেট",
    recentMatches = "সাম্প্রতিক ম্যাচ",
    recentActivity = "সাম্প্রতিক কার্যক্রম",
    aiSummary = "এআই ম্যাচ সামারি",
    generateSummary = "এআই সামারি তৈরি করুন",
    exportCsv = "CSV এক্সপোর্ট",
    offlineMode = "অফলাইন",
    onlineMode = "অনলাইন",
    syncNow = "সিঙ্ক",
    language = "ভাষা",
    theme = "থিম",
    pointsTable = "পয়েন্ট টেবিল",
    fixtures = "সূচি",
    income = "আয়",
    expense = "ব্যয়",
    balance = "নেট ব্যালেন্স",
    dlsCalculator = "DLS",
    superOver = "সুপার ওভার",
    powerplay = "পাওয়ারপ্লে",
    manualCorrection = "সংশোধন"
)

fun copyFor(language: AppLanguage): BoundaryCopy = when (language) {
    AppLanguage.EN -> EnglishCopy
    AppLanguage.BN -> BengaliCopy
}

val LocalBoundaryCopy = staticCompositionLocalOf { EnglishCopy }
val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.EN }

object BoundaryI18n {
    val copy: BoundaryCopy
        @Composable get() = LocalBoundaryCopy.current

    val language: AppLanguage
        @Composable get() = LocalAppLanguage.current
}
