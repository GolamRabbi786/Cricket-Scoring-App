package com.example.data

import android.content.Context
import com.example.i18n.AppLanguage
import com.example.model.ActivityLogEntry
import com.example.model.CricketBallFormat
import com.example.model.FinanceEntry
import com.example.model.FinanceType
import com.example.model.Fixture
import com.example.model.FixtureStage
import com.example.model.MatchOfficial
import com.example.model.PlayerProfile
import com.example.model.TeamProfile
import com.example.model.Tournament
import com.example.model.TournamentFormat
import com.example.model.TournamentScope
import com.example.model.TournamentStatus
import com.example.model.UserRole
import com.example.model.Venue
import org.json.JSONArray
import org.json.JSONObject

/**
 * Offline-first persistent store for Boundary platform entities:
 * Tournaments, Fixtures, Teams, Players, Venues, Officials, Finance Ledger,
 * Activity Logs, Language, and Active Admin Role.
 */
class BoundaryPlatformStore(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadLanguage(): AppLanguage =
        runCatching { AppLanguage.valueOf(prefs.getString(KEY_LANG, AppLanguage.EN.name) ?: AppLanguage.EN.name) }
            .getOrDefault(AppLanguage.EN)

    fun saveLanguage(lang: AppLanguage) {
        prefs.edit().putString(KEY_LANG, lang.name).apply()
    }

    fun loadRole(): UserRole =
        runCatching { UserRole.valueOf(prefs.getString(KEY_ROLE, UserRole.SUPER_ADMIN.name) ?: UserRole.SUPER_ADMIN.name) }
            .getOrDefault(UserRole.SUPER_ADMIN)

    fun saveRole(role: UserRole) {
        prefs.edit().putString(KEY_ROLE, role.name).apply()
    }

    fun saveTournaments(list: List<Tournament>) {
        val arr = JSONArray()
        list.forEach { t ->
            arr.put(JSONObject().apply {
                put("id", t.id)
                put("name", t.name)
                put("season", t.season)
                put("ballFormat", t.ballFormat.name)
                put("format", t.format.name)
                put("scope", t.scope.name)
                put("status", t.status.name)
                put("oversPerMatch", t.oversPerMatch)
                put("entryFeeBdt", t.entryFeeBdt)
                put("prizePoolBdt", t.prizePoolBdt)
                put("venue", t.venue)
                put("rulesText", t.rulesText)
                put("teamIds", JSONArray(t.teamIds))
                put("winnerTeamName", t.winnerTeamName)
                put("runnerUpTeamName", t.runnerUpTeamName)
                put("createdAtMillis", t.createdAtMillis)
            })
        }
        prefs.edit().putString(KEY_TOURNAMENTS, arr.toString()).apply()
    }

    fun loadTournaments(): List<Tournament> = readArray(KEY_TOURNAMENTS) { o ->
        Tournament(
            id = o.optString("id"),
            name = o.optString("name"),
            season = o.optString("season", "2026"),
            ballFormat = runCatching { CricketBallFormat.valueOf(o.optString("ballFormat")) }.getOrDefault(CricketBallFormat.TAPE_TENNIS),
            format = runCatching { TournamentFormat.valueOf(o.optString("format")) }.getOrDefault(TournamentFormat.ROUND_ROBIN),
            scope = runCatching { TournamentScope.valueOf(o.optString("scope")) }.getOrDefault(TournamentScope.LOCAL_CLUB),
            status = runCatching { TournamentStatus.valueOf(o.optString("status")) }.getOrDefault(TournamentStatus.ACTIVE),
            oversPerMatch = o.optInt("oversPerMatch", 8),
            entryFeeBdt = o.optDouble("entryFeeBdt", 0.0),
            prizePoolBdt = o.optDouble("prizePoolBdt", 0.0),
            venue = o.optString("venue"),
            rulesText = o.optString("rulesText"),
            teamIds = o.optJSONArray("teamIds")?.let { ja -> (0 until ja.length()).map { ja.optString(it) } } ?: emptyList(),
            winnerTeamName = o.optString("winnerTeamName"),
            runnerUpTeamName = o.optString("runnerUpTeamName"),
            createdAtMillis = o.optLong("createdAtMillis")
        )
    }

    fun saveFixtures(list: List<Fixture>) {
        val arr = JSONArray()
        list.forEach { f ->
            arr.put(JSONObject().apply {
                put("id", f.id)
                put("tournamentId", f.tournamentId)
                put("stage", f.stage.name)
                put("teamAName", f.teamAName)
                put("teamBName", f.teamBName)
                put("venue", f.venue)
                put("scheduledDateText", f.scheduledDateText)
                put("oversLimit", f.oversLimit)
                put("status", f.status)
                put("winnerName", f.winnerName)
                put("summaryText", f.summaryText)
                put("teamARuns", f.teamARuns)
                put("teamAOvers", f.teamAOvers)
                put("teamBRuns", f.teamBRuns)
                put("teamBOvers", f.teamBOvers)
                put("linkedMatchId", f.linkedMatchId)
            })
        }
        prefs.edit().putString(KEY_FIXTURES, arr.toString()).apply()
    }

    fun loadFixtures(): List<Fixture> = readArray(KEY_FIXTURES) { o ->
        Fixture(
            id = o.optString("id"),
            tournamentId = o.optString("tournamentId"),
            stage = runCatching { FixtureStage.valueOf(o.optString("stage")) }.getOrDefault(FixtureStage.LEAGUE),
            teamAName = o.optString("teamAName"),
            teamBName = o.optString("teamBName"),
            venue = o.optString("venue"),
            scheduledDateText = o.optString("scheduledDateText", "TBD"),
            oversLimit = o.optInt("oversLimit", 8),
            status = o.optString("status", "UPCOMING"),
            winnerName = o.optString("winnerName"),
            summaryText = o.optString("summaryText"),
            teamARuns = o.optInt("teamARuns", 0),
            teamAOvers = o.optDouble("teamAOvers", 0.0),
            teamBRuns = o.optInt("teamBRuns", 0),
            teamBOvers = o.optDouble("teamBOvers", 0.0),
            linkedMatchId = o.optString("linkedMatchId")
        )
    }

    fun saveTeams(list: List<TeamProfile>) {
        val arr = JSONArray()
        list.forEach { t ->
            arr.put(JSONObject().apply {
                put("id", t.id)
                put("name", t.name)
                put("shortCode", t.shortCode)
                put("area", t.area)
                put("ballFormat", t.ballFormat.name)
                put("captainName", t.captainName)
                put("viceCaptainName", t.viceCaptainName)
                put("wicketKeeperName", t.wicketKeeperName)
                put("squadNames", JSONArray(t.squadNames))
                put("entryFeePaid", t.entryFeePaid)
                put("isFavorite", t.isFavorite)
                put("createdAtMillis", t.createdAtMillis)
            })
        }
        prefs.edit().putString(KEY_TEAMS, arr.toString()).apply()
    }

    fun loadTeams(): List<TeamProfile> = readArray(KEY_TEAMS) { o ->
        TeamProfile(
            id = o.optString("id"),
            name = o.optString("name"),
            shortCode = o.optString("shortCode"),
            area = o.optString("area"),
            ballFormat = runCatching { CricketBallFormat.valueOf(o.optString("ballFormat")) }.getOrDefault(CricketBallFormat.TAPE_TENNIS),
            captainName = o.optString("captainName"),
            viceCaptainName = o.optString("viceCaptainName"),
            wicketKeeperName = o.optString("wicketKeeperName"),
            squadNames = o.optJSONArray("squadNames")?.let { ja -> (0 until ja.length()).map { ja.optString(it) } } ?: emptyList(),
            entryFeePaid = o.optBoolean("entryFeePaid", false),
            isFavorite = o.optBoolean("isFavorite", false),
            createdAtMillis = o.optLong("createdAtMillis")
        )
    }

    fun savePlayers(list: List<PlayerProfile>) {
        val arr = JSONArray()
        list.forEach { p ->
            arr.put(JSONObject().apply {
                put("id", p.id)
                put("name", p.name)
                put("jerseyNumber", p.jerseyNumber)
                put("teamName", p.teamName)
                put("battingStyle", p.battingStyle)
                put("bowlingStyle", p.bowlingStyle)
                put("role", p.role)
                put("isFavorite", p.isFavorite)
                put("createdAtMillis", p.createdAtMillis)
            })
        }
        prefs.edit().putString(KEY_PLAYERS, arr.toString()).apply()
    }

    fun loadPlayers(): List<PlayerProfile> = readArray(KEY_PLAYERS) { o ->
        PlayerProfile(
            id = o.optString("id"),
            name = o.optString("name"),
            jerseyNumber = o.optInt("jerseyNumber", 7),
            teamName = o.optString("teamName"),
            battingStyle = o.optString("battingStyle", "Right-hand Bat"),
            bowlingStyle = o.optString("bowlingStyle", "Right-arm Medium"),
            role = o.optString("role", "All-Rounder"),
            isFavorite = o.optBoolean("isFavorite", false),
            createdAtMillis = o.optLong("createdAtMillis")
        )
    }

    fun saveVenues(list: List<Venue>) {
        val arr = JSONArray()
        list.forEach { v ->
            arr.put(JSONObject().apply {
                put("id", v.id)
                put("name", v.name)
                put("upazilaOrCity", v.upazilaOrCity)
                put("pitchType", v.pitchType)
                put("rentPerMatchBdt", v.rentPerMatchBdt)
            })
        }
        prefs.edit().putString(KEY_VENUES, arr.toString()).apply()
    }

    fun loadVenues(): List<Venue> = readArray(KEY_VENUES) { o ->
        Venue(
            id = o.optString("id"),
            name = o.optString("name"),
            upazilaOrCity = o.optString("upazilaOrCity"),
            pitchType = o.optString("pitchType", "Turf / Matting"),
            rentPerMatchBdt = o.optDouble("rentPerMatchBdt", 0.0)
        )
    }

    fun saveOfficials(list: List<MatchOfficial>) {
        val arr = JSONArray()
        list.forEach { off ->
            arr.put(JSONObject().apply {
                put("id", off.id)
                put("name", off.name)
                put("role", off.role)
                put("phone", off.phone)
                put("feePerMatchBdt", off.feePerMatchBdt)
            })
        }
        prefs.edit().putString(KEY_OFFICIALS, arr.toString()).apply()
    }

    fun loadOfficials(): List<MatchOfficial> = readArray(KEY_OFFICIALS) { o ->
        MatchOfficial(
            id = o.optString("id"),
            name = o.optString("name"),
            role = o.optString("role", "Umpire"),
            phone = o.optString("phone"),
            feePerMatchBdt = o.optDouble("feePerMatchBdt", 0.0)
        )
    }

    fun saveFinance(list: List<FinanceEntry>) {
        val arr = JSONArray()
        list.forEach { e ->
            arr.put(JSONObject().apply {
                put("id", e.id)
                put("title", e.title)
                put("category", e.category)
                put("type", e.type.name)
                put("amountBdt", e.amountBdt)
                put("isPaid", e.isPaid)
                put("tournamentId", e.tournamentId)
                put("note", e.note)
                put("timestampMillis", e.timestampMillis)
            })
        }
        prefs.edit().putString(KEY_FINANCE, arr.toString()).apply()
    }

    fun loadFinance(): List<FinanceEntry> = readArray(KEY_FINANCE) { o ->
        FinanceEntry(
            id = o.optString("id"),
            title = o.optString("title"),
            category = o.optString("category", "Other"),
            type = runCatching { FinanceType.valueOf(o.optString("type")) }.getOrDefault(FinanceType.INCOME),
            amountBdt = o.optDouble("amountBdt", 0.0),
            isPaid = o.optBoolean("isPaid", true),
            tournamentId = o.optString("tournamentId"),
            note = o.optString("note"),
            timestampMillis = o.optLong("timestampMillis")
        )
    }

    fun saveActivities(list: List<ActivityLogEntry>) {
        val arr = JSONArray()
        list.take(40).forEach { a ->
            arr.put(JSONObject().apply {
                put("id", a.id)
                put("title", a.title)
                put("subtitle", a.subtitle)
                put("timestampMillis", a.timestampMillis)
            })
        }
        prefs.edit().putString(KEY_ACTIVITIES, arr.toString()).apply()
    }

    fun loadActivities(): List<ActivityLogEntry> = readArray(KEY_ACTIVITIES) { o ->
        ActivityLogEntry(
            id = o.optString("id"),
            title = o.optString("title"),
            subtitle = o.optString("subtitle"),
            timestampMillis = o.optLong("timestampMillis")
        )
    }

    fun loadCelebrationFx(): Boolean = prefs.getBoolean(KEY_CELEBRATION_FX, true)
    fun saveCelebrationFx(enabled: Boolean) { prefs.edit().putBoolean(KEY_CELEBRATION_FX, enabled).apply() }

    fun loadHaptics(): Boolean = prefs.getBoolean(KEY_HAPTICS, true)
    fun saveHaptics(enabled: Boolean) { prefs.edit().putBoolean(KEY_HAPTICS, enabled).apply() }

    fun loadAutoRotate(): Boolean = prefs.getBoolean(KEY_AUTO_ROTATE, true)
    fun saveAutoRotate(enabled: Boolean) { prefs.edit().putBoolean(KEY_AUTO_ROTATE, enabled).apply() }

    fun loadDefaultOvers(): Int = prefs.getInt(KEY_DEFAULT_OVERS, 6).coerceIn(1, 50)
    fun saveDefaultOvers(overs: Int) { prefs.edit().putInt(KEY_DEFAULT_OVERS, overs.coerceIn(1, 50)).apply() }

    fun loadWidePenalty(): Int = prefs.getInt(KEY_WIDE_PENALTY, 1).coerceIn(1, 2)
    fun saveWidePenalty(runs: Int) { prefs.edit().putInt(KEY_WIDE_PENALTY, runs.coerceIn(1, 2)).apply() }

    private fun <T> readArray(key: String, parser: (JSONObject) -> T): List<T> {
        val raw = prefs.getString(key, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { idx ->
                arr.optJSONObject(idx)?.let(parser)
            }
        }.getOrDefault(emptyList())
    }

    private companion object {
        const val PREFS_NAME = "boundary_platform_store"
        const val KEY_LANG = "app_lang"
        const val KEY_ROLE = "active_role"
        const val KEY_TOURNAMENTS = "tournaments_json"
        const val KEY_FIXTURES = "fixtures_json"
        const val KEY_TEAMS = "teams_json"
        const val KEY_PLAYERS = "players_json"
        const val KEY_VENUES = "venues_json"
        const val KEY_OFFICIALS = "officials_json"
        const val KEY_FINANCE = "finance_json"
        const val KEY_ACTIVITIES = "activities_json"
        const val KEY_CELEBRATION_FX = "xtra_celebration_fx"
        const val KEY_HAPTICS = "xtra_haptics"
        const val KEY_AUTO_ROTATE = "xtra_auto_rotate"
        const val KEY_DEFAULT_OVERS = "xtra_default_overs"
        const val KEY_WIDE_PENALTY = "xtra_wide_penalty"
    }
}
