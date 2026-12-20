package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiSummaryState
import com.example.ai.BoundaryAiService
import com.example.data.BoundaryPlatformStore
import com.example.engine.TournamentEngine
import com.example.i18n.AppLanguage
import com.example.model.ActivityLogEntry
import com.example.model.CricketMatch
import com.example.model.FinanceEntry
import com.example.model.FinanceType
import com.example.model.Fixture
import com.example.model.MatchOfficial
import com.example.model.PlayerProfile
import com.example.model.TeamProfile
import com.example.model.Tournament
import com.example.model.TournamentStatus
import com.example.model.UserRole
import com.example.model.Venue
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Manages Boundary platform state with real offline-first persistence:
 * Tournaments, Fixtures, Teams, Players, Venues, Officials, Finance Ledger,
 * Activity Logs, Language (EN/BN), Admin Role, and Gemini AI Match Summary.
 */
class PlatformViewModel(
    private val store: BoundaryPlatformStore,
    private val aiService: BoundaryAiService = BoundaryAiService()
) : ViewModel() {

    private val _language = MutableStateFlow(store.loadLanguage())
    val language: StateFlow<AppLanguage> = _language.asStateFlow()

    private val _activeRole = MutableStateFlow(store.loadRole())
    val activeRole: StateFlow<UserRole> = _activeRole.asStateFlow()

    private val _tournaments = MutableStateFlow(store.loadTournaments())
    val tournaments: StateFlow<List<Tournament>> = _tournaments.asStateFlow()

    private val _fixtures = MutableStateFlow(store.loadFixtures())
    val fixtures: StateFlow<List<Fixture>> = _fixtures.asStateFlow()

    private val _teams = MutableStateFlow(store.loadTeams())
    val teams: StateFlow<List<TeamProfile>> = _teams.asStateFlow()

    private val _players = MutableStateFlow(store.loadPlayers())
    val players: StateFlow<List<PlayerProfile>> = _players.asStateFlow()

    private val _venues = MutableStateFlow(store.loadVenues())
    val venues: StateFlow<List<Venue>> = _venues.asStateFlow()

    private val _officials = MutableStateFlow(store.loadOfficials())
    val officials: StateFlow<List<MatchOfficial>> = _officials.asStateFlow()

    private val _finance = MutableStateFlow(store.loadFinance())
    val finance: StateFlow<List<FinanceEntry>> = _finance.asStateFlow()

    private val _activities = MutableStateFlow(store.loadActivities())
    val activities: StateFlow<List<ActivityLogEntry>> = _activities.asStateFlow()

    private val _aiSummaryState = MutableStateFlow<AiSummaryState>(AiSummaryState.Idle)
    val aiSummaryState: StateFlow<AiSummaryState> = _aiSummaryState.asStateFlow()

    private val _celebrationFxEnabled = MutableStateFlow(store.loadCelebrationFx())
    val celebrationFxEnabled: StateFlow<Boolean> = _celebrationFxEnabled.asStateFlow()

    private val _hapticsEnabled = MutableStateFlow(store.loadHaptics())
    val hapticsEnabled: StateFlow<Boolean> = _hapticsEnabled.asStateFlow()

    private val _autoRotateStrike = MutableStateFlow(store.loadAutoRotate())
    val autoRotateStrike: StateFlow<Boolean> = _autoRotateStrike.asStateFlow()

    private val _defaultOversLimit = MutableStateFlow(store.loadDefaultOvers())
    val defaultOversLimit: StateFlow<Int> = _defaultOversLimit.asStateFlow()

    private val _widePenaltyRuns = MutableStateFlow(store.loadWidePenalty())
    val widePenaltyRuns: StateFlow<Int> = _widePenaltyRuns.asStateFlow()

    private var aiJob: Job? = null

    fun toggleCelebrationFx() {
        val next = !_celebrationFxEnabled.value
        _celebrationFxEnabled.value = next
        store.saveCelebrationFx(next)
        logActivity("Xtra Setting updated", "Celebration FX → ${if (next) "ON" else "OFF"}")
    }

    fun toggleHaptics() {
        val next = !_hapticsEnabled.value
        _hapticsEnabled.value = next
        store.saveHaptics(next)
        logActivity("Xtra Setting updated", "Button Haptics → ${if (next) "ON" else "OFF"}")
    }

    fun toggleAutoRotate() {
        val next = !_autoRotateStrike.value
        _autoRotateStrike.value = next
        store.saveAutoRotate(next)
        logActivity("Xtra Setting updated", "Auto-Rotate Strike → ${if (next) "ON" else "OFF"}")
    }

    fun setDefaultOvers(overs: Int) {
        val safe = overs.coerceIn(1, 50)
        _defaultOversLimit.value = safe
        store.saveDefaultOvers(safe)
        logActivity("Xtra Setting updated", "Default Match Overs → $safe ov")
    }

    fun setWidePenalty(runs: Int) {
        val safe = runs.coerceIn(1, 2)
        _widePenaltyRuns.value = safe
        store.saveWidePenalty(safe)
        logActivity("Xtra Setting updated", "Wide/NB Penalty → +$safe run")
    }

    fun toggleLanguage() {
        val next = if (_language.value == AppLanguage.EN) AppLanguage.BN else AppLanguage.EN
        _language.value = next
        store.saveLanguage(next)
        logActivity("Language switched", if (next == AppLanguage.BN) "বাংলা (Bengali)" else "English")
    }

    fun setRole(role: UserRole) {
        _activeRole.value = role
        store.saveRole(role)
        logActivity("Role updated", "Switched to ${role.label}")
    }

    // --- Tournaments CRUD ---
    fun addTournament(tournament: Tournament) {
        val next = listOf(tournament) + _tournaments.value.filterNot { it.id == tournament.id }
        _tournaments.value = next
        store.saveTournaments(next)
        logActivity("Tournament created", "${tournament.name} • ${tournament.oversPerMatch} ov")
    }

    fun updateTournamentStatus(id: String, status: TournamentStatus, winner: String = "", runnerUp: String = "") {
        val next = _tournaments.value.map { t ->
            if (t.id == id) t.copy(
                status = status,
                winnerTeamName = winner.ifBlank { t.winnerTeamName },
                runnerUpTeamName = runnerUp.ifBlank { t.runnerUpTeamName }
            ) else t
        }
        _tournaments.value = next
        store.saveTournaments(next)
        logActivity("Tournament updated", "Status → ${status.label}")
    }

    fun deleteTournament(id: String) {
        val next = _tournaments.value.filterNot { it.id == id }
        _tournaments.value = next
        store.saveTournaments(next)
        val nextFix = _fixtures.value.filterNot { it.tournamentId == id }
        _fixtures.value = nextFix
        store.saveFixtures(nextFix)
        logActivity("Tournament deleted", "Removed tournament & fixtures")
    }

    fun generateFixturesForTournament(tournament: Tournament, teamNames: List<String>) {
        val generated = TournamentEngine.generateFixtures(tournament, teamNames)
        if (generated.isEmpty()) return
        val kept = _fixtures.value.filterNot { it.tournamentId == tournament.id }
        val next = kept + generated
        _fixtures.value = next
        store.saveFixtures(next)
        logActivity("Fixtures generated", "${generated.size} matches for ${tournament.name}")
    }

    fun addManualFixture(fixture: Fixture) {
        val next = _fixtures.value + fixture
        _fixtures.value = next
        store.saveFixtures(next)
        logActivity("Fixture scheduled", "${fixture.teamAName} vs ${fixture.teamBName}")
    }

    fun recordFixtureResult(
        fixtureId: String,
        winnerName: String,
        teamARuns: Int,
        teamAOvers: Double,
        teamBRuns: Int,
        teamBOvers: Double
    ) {
        val next = _fixtures.value.map { f ->
            if (f.id == fixtureId) f.copy(
                status = "COMPLETED",
                winnerName = winnerName,
                teamARuns = teamARuns,
                teamAOvers = teamAOvers,
                teamBRuns = teamBRuns,
                teamBOvers = teamBOvers,
                summaryText = "$winnerName • $teamARuns vs $teamBRuns"
            ) else f
        }
        _fixtures.value = next
        store.saveFixtures(next)
        logActivity("Fixture result saved", "Winner: $winnerName")
    }

    // --- Teams CRUD ---
    fun addTeam(team: TeamProfile) {
        val next = listOf(team) + _teams.value.filterNot { it.id == team.id }
        _teams.value = next
        store.saveTeams(next)
        logActivity("Team registered", team.name)
    }

    fun toggleTeamFavorite(id: String) {
        val next = _teams.value.map { if (it.id == id) it.copy(isFavorite = !it.isFavorite) else it }
        _teams.value = next
        store.saveTeams(next)
    }

    fun toggleTeamEntryFee(id: String) {
        val next = _teams.value.map { if (it.id == id) it.copy(entryFeePaid = !it.entryFeePaid) else it }
        _teams.value = next
        store.saveTeams(next)
    }

    fun deleteTeam(id: String) {
        val next = _teams.value.filterNot { it.id == id }
        _teams.value = next
        store.saveTeams(next)
    }

    // --- Players CRUD ---
    fun addPlayer(player: PlayerProfile) {
        val next = listOf(player) + _players.value.filterNot { it.id == player.id }
        _players.value = next
        store.savePlayers(next)
        logActivity("Player added", "#${player.jerseyNumber} ${player.name} (${player.role})")
    }

    fun togglePlayerFavorite(id: String) {
        val next = _players.value.map { if (it.id == id) it.copy(isFavorite = !it.isFavorite) else it }
        _players.value = next
        store.savePlayers(next)
    }

    fun deletePlayer(id: String) {
        val next = _players.value.filterNot { it.id == id }
        _players.value = next
        store.savePlayers(next)
    }

    // --- Venues & Officials CRUD ---
    fun addVenue(venue: Venue) {
        val next = listOf(venue) + _venues.value
        _venues.value = next
        store.saveVenues(next)
        logActivity("Venue added", venue.name)
    }

    fun deleteVenue(id: String) {
        val next = _venues.value.filterNot { it.id == id }
        _venues.value = next
        store.saveVenues(next)
    }

    fun addOfficial(official: MatchOfficial) {
        val next = listOf(official) + _officials.value
        _officials.value = next
        store.saveOfficials(next)
        logActivity("${official.role} added", official.name)
    }

    fun deleteOfficial(id: String) {
        val next = _officials.value.filterNot { it.id == id }
        _officials.value = next
        store.saveOfficials(next)
    }

    // --- Finance CRUD ---
    fun addFinanceEntry(entry: FinanceEntry) {
        val next = listOf(entry) + _finance.value
        _finance.value = next
        store.saveFinance(next)
        val sign = if (entry.type == FinanceType.INCOME) "+" else "-"
        logActivity("Finance: ${entry.category}", "$sign৳${entry.amountBdt.toInt()} • ${entry.title}")
    }

    fun toggleFinancePaid(id: String) {
        val next = _finance.value.map { if (it.id == id) it.copy(isPaid = !it.isPaid) else it }
        _finance.value = next
        store.saveFinance(next)
    }

    fun deleteFinanceEntry(id: String) {
        val next = _finance.value.filterNot { it.id == id }
        _finance.value = next
        store.saveFinance(next)
    }

    fun logActivity(title: String, subtitle: String) {
        val entry = ActivityLogEntry(title = title, subtitle = subtitle)
        val next = (listOf(entry) + _activities.value).take(40)
        _activities.value = next
        store.saveActivities(next)
    }

    // --- Gemini AI Match Summary ---
    fun generateAiMatchSummary(match: CricketMatch) {
        aiJob?.cancel()
        _aiSummaryState.value = AiSummaryState.Loading
        aiJob = viewModelScope.launch {
            val result = aiService.streamMatchSummary(
                match = match,
                language = _language.value,
                onChunk = { partial ->
                    _aiSummaryState.value = AiSummaryState.Streaming(partial)
                }
            )
            _aiSummaryState.value = result
        }
    }

    fun resetAiSummary() {
        aiJob?.cancel()
        _aiSummaryState.value = AiSummaryState.Idle
    }
}
