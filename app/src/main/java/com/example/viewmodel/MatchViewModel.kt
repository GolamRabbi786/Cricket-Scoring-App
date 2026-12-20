package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CricketRepository
import com.example.data.LocalMatchStore
import com.example.engine.CricketScoringEngine
import com.example.model.CelebrationEvent
import com.example.model.CloudMatchCard
import com.example.model.CricketMatch
import com.example.model.DismissalType
import com.example.model.ExtraType
import com.example.model.MatchRules
import com.example.model.MatchStatus
import com.example.model.Player
import com.example.model.SharedMatchSnapshot
import com.example.model.TossDecision
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class AppScreen {
    HOME, SETUP, LIVE, SCORECARD, RESULT, HISTORY, SPECTATOR,
    TOURNAMENTS, TEAMS_PLAYERS, LEADERBOARDS, FINANCE, ADMIN
}

class MatchViewModel(
    private val repository: CricketRepository?,
    private val localStore: LocalMatchStore,
    val currentUserId: String,
    val userDisplayName: String,
    val userPhotoUrl: String?,
    val isOnlineSignedIn: Boolean
) : ViewModel() {

    private val _currentScreen = MutableStateFlow(AppScreen.HOME)
    val currentScreen: StateFlow<AppScreen> = _currentScreen.asStateFlow()

    private val _darkTheme = MutableStateFlow(localStore.loadDarkTheme())
    val darkTheme: StateFlow<Boolean> = _darkTheme.asStateFlow()

    private val _activeMatch = MutableStateFlow(
        localStore.loadActiveMatch()?.let { CricketScoringEngine.repairCreaseIfNeeded(it) }
    )
    val activeMatch: StateFlow<CricketMatch?> = _activeMatch.asStateFlow()

    private val _undoStack = MutableStateFlow(localStore.loadUndoStack())
    val canUndo: StateFlow<Boolean> = _undoStack
        .map { it.isNotEmpty() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), _undoStack.value.isNotEmpty())

    private val _localHistory = MutableStateFlow(localStore.loadLocalHistory())
    val localHistory: StateFlow<List<CricketMatch>> = _localHistory.asStateFlow()

    private val _celebration = MutableStateFlow<CelebrationEvent?>(null)
    val celebration: StateFlow<CelebrationEvent?> = _celebration.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private val _spectatorState = MutableStateFlow<UiState<SharedMatchSnapshot?>>(UiState.Loading)
    val spectatorState: StateFlow<UiState<SharedMatchSnapshot?>> = _spectatorState.asStateFlow()

    private val _spectatorCode = MutableStateFlow("")
    val spectatorCode: StateFlow<String> = _spectatorCode.asStateFlow()

    private val _spectatorCelebration = MutableStateFlow<CelebrationEvent?>(null)
    val spectatorCelebration: StateFlow<CelebrationEvent?> = _spectatorCelebration.asStateFlow()

    private val _isLoadingHistoryMatch = MutableStateFlow(false)
    val isLoadingHistoryMatch: StateFlow<Boolean> = _isLoadingHistoryMatch.asStateFlow()

    private var spectatorJob: Job? = null
    private var celebrationClearJob: Job? = null
    private var autoResultJob: Job? = null

    val cloudMatches: StateFlow<UiState<List<CloudMatchCard>>> = if (repository != null) {
        repository.observeUserMatches(currentUserId)
            .map<List<CloudMatchCard>, UiState<List<CloudMatchCard>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing matches", rootError)
                emit(UiState.Error(rootError.message ?: "Unable to sync cloud matches"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )
    } else {
        MutableStateFlow<UiState<List<CloudMatchCard>>>(UiState.Success(emptyList())).asStateFlow()
    }

    init {
        if (repository != null) {
            viewModelScope.launch {
                repository.upsertUserProfile(userDisplayName, userPhotoUrl)
                syncAllLocalMatchesToCloud(silent = true)
            }
        }
    }

    fun syncAllLocalMatchesToCloud(silent: Boolean = false) {
        val repo = repository ?: run {
            if (!silent) showBanner("Offline Mode — sign in with Google to sync online")
            return
        }
        val toSync = (_localHistory.value + listOfNotNull(_activeMatch.value)).distinctBy { it.id }
        if (toSync.isEmpty()) {
            if (!silent) showBanner("All matches are already up to date!")
            return
        }
        viewModelScope.launch {
            _isSyncing.value = true
            toSync.forEach { m ->
                repo.syncMatch(m)
                if (m.sharingEnabled && m.shareCode.length >= 4) {
                    repo.publishSharedMatch(m)
                }
            }
            _isSyncing.value = false
            if (!silent) showBanner("Synced ${toSync.size} match(es) to cloud!")
        }
    }

    fun navigateTo(screen: AppScreen) {
        _currentScreen.value = screen
    }

    fun navigateBack() {
        autoResultJob?.cancel()
        when (_currentScreen.value) {
            AppScreen.SCORECARD -> _currentScreen.value = when {
                _activeMatch.value?.status == MatchStatus.COMPLETED -> AppScreen.RESULT
                _activeMatch.value != null -> AppScreen.LIVE
                else -> AppScreen.HOME
            }
            AppScreen.RESULT, AppScreen.HISTORY,
            AppScreen.LIVE, AppScreen.SETUP,
            AppScreen.TOURNAMENTS, AppScreen.TEAMS_PLAYERS,
            AppScreen.LEADERBOARDS, AppScreen.FINANCE,
            AppScreen.ADMIN -> _currentScreen.value = AppScreen.HOME
            AppScreen.SPECTATOR -> {
                stopWatchingSpectator()
                _currentScreen.value = AppScreen.HOME
            }
            AppScreen.HOME -> Unit
        }
    }

    fun toggleTheme() {
        val next = !_darkTheme.value
        _darkTheme.value = next
        localStore.saveDarkTheme(next)
    }

    fun clearBanner() {
        _statusBanner.value = null
    }

    fun dismissCelebration() {
        _celebration.value = null
    }

    fun startQuickMatch() {
        val teamA = CricketScoringEngine.defaultPlayers("Strikers", 6)
        val teamB = CricketScoringEngine.defaultPlayers("Titans", 6)
        val match = CricketScoringEngine.createMatch(
            teamAName = "Strikers",
            teamBName = "Titans",
            teamAPlayers = teamA,
            teamBPlayers = teamB,
            oversLimit = 6,
            tossWinner = "Strikers",
            tossDecision = TossDecision.BAT,
            strikerId = teamA[0].id,
            nonStrikerId = teamA[1].id,
            openingBowlerId = teamB[0].id,
            venue = "Quick Turf"
        )
        setActiveMatch(match, pushUndo = false, clearUndo = true)
        _currentScreen.value = AppScreen.LIVE
        showBanner("Quick 6-over match ready! Auto-save is ON.")
    }

    fun startCustomMatch(
        teamAName: String,
        teamBName: String,
        teamAPlayers: List<Player>,
        teamBPlayers: List<Player>,
        oversLimit: Int,
        tossWinner: String,
        tossDecision: TossDecision,
        strikerId: String,
        nonStrikerId: String,
        openingBowlerId: String,
        venue: String,
        rules: MatchRules
    ) {
        val match = CricketScoringEngine.createMatch(
            teamAName = teamAName,
            teamBName = teamBName,
            teamAPlayers = teamAPlayers,
            teamBPlayers = teamBPlayers,
            oversLimit = oversLimit,
            tossWinner = tossWinner,
            tossDecision = tossDecision,
            strikerId = strikerId,
            nonStrikerId = nonStrikerId,
            openingBowlerId = openingBowlerId,
            venue = venue,
            rules = rules
        )
        setActiveMatch(match, pushUndo = false, clearUndo = true)
        _currentScreen.value = AppScreen.LIVE
    }

    private var lastBallSubmitMs: Long = 0L

    fun recordBall(
        batRuns: Int = 0,
        extraType: ExtraType = ExtraType.NONE,
        extraAdditionalRuns: Int = 0,
        isWicket: Boolean = false,
        dismissalType: DismissalType? = null,
        dismissedBatterId: String? = null,
        fielderName: String = ""
    ) {
        // Prevent duplicate accidental rapid double-taps
        val now = System.currentTimeMillis()
        if (now - lastBallSubmitMs < 200L) return
        lastBallSubmitMs = now

        val current = _activeMatch.value ?: return
        val result = CricketScoringEngine.recordBall(
            match = current,
            batRuns = batRuns,
            extraType = extraType,
            extraAdditionalRuns = extraAdditionalRuns,
            isWicket = isWicket,
            dismissalType = dismissalType,
            dismissedBatterId = dismissedBatterId,
            fielderName = fielderName
        )
        if (result.match == current) return
        setActiveMatch(result.match, pushUndo = true)

        val event = result.milestone ?: result.celebration
        if (event != null) {
            triggerCelebration(event)
        }
        maybeOpenResultOnCompletion(previous = current, updated = result.match, waitForCelebration = event != null)
    }

    fun applyManualCorrection(newRuns: Int, newWickets: Int, newLegalBalls: Int) {
        val current = _activeMatch.value ?: return
        val corrected = CricketScoringEngine.applyManualCorrection(current, newRuns, newWickets, newLegalBalls)
        setActiveMatch(corrected, pushUndo = true)
        showBanner("Score manually corrected!")
        maybeOpenResultOnCompletion(previous = current, updated = corrected, waitForCelebration = false)
    }

    fun startSuperOver() {
        autoResultJob?.cancel()
        val current = _activeMatch.value ?: return
        val superOver = CricketScoringEngine.createSuperOverMatch(current)
        setActiveMatch(superOver, pushUndo = false, clearUndo = true)
        _currentScreen.value = AppScreen.LIVE
        showBanner("SUPER OVER started! 1 over each.")
    }

    fun applySpecialStatus(statusText: String, markCompleted: Boolean) {
        val current = _activeMatch.value ?: return
        val updated = CricketScoringEngine.applySpecialResult(current, statusText, markCompleted)
        setActiveMatch(updated, pushUndo = true)
        showBanner(statusText)
        maybeOpenResultOnCompletion(previous = current, updated = updated, waitForCelebration = false)
    }

    fun addPenaltyRuns(runs: Int = 5) {
        val current = _activeMatch.value ?: return
        val updated = CricketScoringEngine.applyPenaltyRuns(current, runs)
        if (updated != current) {
            setActiveMatch(updated, pushUndo = true)
            showBanner("+$runs Penalty Runs awarded!")
        }
    }

    fun undoLastBall() {
        autoResultJob?.cancel()
        val stack = _undoStack.value
        if (stack.isEmpty()) {
            showBanner("Nothing to undo yet")
            return
        }
        val previous = stack.last()
        val newStack = stack.dropLast(1)
        _undoStack.value = newStack
        localStore.saveUndoStack(newStack)
        _activeMatch.value = previous
        localStore.saveActiveMatch(previous)
        upsertLocalHistory(previous)
        syncMatchToCloud(previous)
        showBanner("Last ball undone")
    }

    fun swapStrike() {
        val current = _activeMatch.value ?: return
        val updated = CricketScoringEngine.swapStrike(current)
        if (updated != current) {
            setActiveMatch(updated, pushUndo = true)
        }
    }

    fun selectNextBatter(playerId: String) {
        val current = _activeMatch.value ?: return
        val updated = CricketScoringEngine.selectNextBatter(current, playerId)
        if (updated != current) {
            setActiveMatch(updated, pushUndo = false)
        }
    }

    fun selectBowler(playerId: String) {
        val current = _activeMatch.value ?: return
        val updated = CricketScoringEngine.selectBowler(current, playerId)
        if (updated != current) {
            setActiveMatch(updated, pushUndo = false)
        }
    }

    fun startSecondInnings(strikerId: String, nonStrikerId: String, openingBowlerId: String) {
        val current = _activeMatch.value ?: return
        if (current.status != MatchStatus.INNINGS_BREAK) return
        val updated = CricketScoringEngine.startSecondInnings(current, strikerId, nonStrikerId, openingBowlerId)
        setActiveMatch(updated, pushUndo = true)
        showBanner("2nd Innings underway! Target ${updated.innings2?.targetRuns ?: 0}")
    }

    fun resumeLocalMatch(match: CricketMatch) {
        autoResultJob?.cancel()
        val repaired = CricketScoringEngine.repairCreaseIfNeeded(match)
        _activeMatch.value = repaired
        localStore.saveActiveMatch(repaired)
        _currentScreen.value = if (repaired.status == MatchStatus.COMPLETED) AppScreen.RESULT else AppScreen.LIVE
    }

    fun openCloudMatchFromHistory(card: CloudMatchCard) {
        val localMatch = _localHistory.value.firstOrNull { it.id == card.id }
        if (localMatch != null) {
            resumeLocalMatch(localMatch)
            return
        }
        val repo = repository ?: run {
            showBanner("Sign in with Google to open cloud history")
            return
        }
        viewModelScope.launch {
            _isLoadingHistoryMatch.value = true
            val res = repo.loadUserMatchById(currentUserId, card.id)
            _isLoadingHistoryMatch.value = false
            res.onSuccess { match ->
                if (match != null) {
                    val repaired = CricketScoringEngine.repairCreaseIfNeeded(match)
                    _activeMatch.value = repaired
                    localStore.saveActiveMatch(repaired)
                    upsertLocalHistory(repaired)
                    _currentScreen.value = if (repaired.status == MatchStatus.COMPLETED) AppScreen.RESULT else AppScreen.LIVE
                } else {
                    showBanner("Match details were not found in your account")
                }
            }.onFailure { err ->
                showBanner(err.localizedMessage ?: "Couldn't load match from your account")
            }
        }
    }

    private fun maybeOpenResultOnCompletion(
        previous: CricketMatch,
        updated: CricketMatch,
        waitForCelebration: Boolean
    ) {
        if (previous.status == MatchStatus.COMPLETED || updated.status != MatchStatus.COMPLETED) return
        autoResultJob?.cancel()
        autoResultJob = viewModelScope.launch {
            if (waitForCelebration) {
                delay(750L)
            }
            if (_activeMatch.value?.id == updated.id && _activeMatch.value?.status == MatchStatus.COMPLETED) {
                _currentScreen.value = AppScreen.RESULT
            }
        }
    }

    fun updateTeamsAndPlayers(
        newTeamAName: String,
        newTeamBName: String,
        newVenue: String,
        updatedTeamAPlayers: List<Player>,
        updatedTeamBPlayers: List<Player>
    ) {
        val current = _activeMatch.value ?: return
        val updated = CricketScoringEngine.renameMatchEntities(
            match = current,
            newTeamAName = newTeamAName,
            newTeamBName = newTeamBName,
            newVenue = newVenue,
            updatedTeamAPlayers = updatedTeamAPlayers,
            updatedTeamBPlayers = updatedTeamBPlayers
        )
        // Propagate renamed team & player names across saved undo snapshots so Undo never reverts names
        val renamedStack = _undoStack.value.map { snap ->
            if (snap.id == current.id) {
                CricketScoringEngine.renameMatchEntities(
                    match = snap,
                    newTeamAName = newTeamAName,
                    newTeamBName = newTeamBName,
                    newVenue = newVenue,
                    updatedTeamAPlayers = updatedTeamAPlayers,
                    updatedTeamBPlayers = updatedTeamBPlayers
                )
            } else snap
        }
        _undoStack.value = renamedStack
        localStore.saveUndoStack(renamedStack)
        _activeMatch.value = updated
        localStore.saveActiveMatch(updated)
        upsertLocalHistory(updated)
        syncMatchToCloud(updated)
        showBanner("Teams & players updated everywhere!")
    }

    fun enableLiveSharing() {
        val repo = repository ?: run {
            showBanner("Offline Mode — sign in with Google to share live!")
            return
        }
        val current = _activeMatch.value ?: return
        val updated = current.copy(sharingEnabled = true, updatedAtMillis = System.currentTimeMillis())
        setActiveMatch(updated, pushUndo = false)
        viewModelScope.launch {
            _isSyncing.value = true
            val res = repo.publishSharedMatch(updated)
            _isSyncing.value = false
            res.onSuccess { code ->
                showBanner("Live match shared! Code: $code")
            }.onFailure { err ->
                showBanner(err.localizedMessage ?: "Couldn't publish live share right now")
            }
        }
    }

    fun disableLiveSharing() {
        val repo = repository ?: return
        val current = _activeMatch.value ?: return
        val updated = current.copy(sharingEnabled = false, updatedAtMillis = System.currentTimeMillis())
        setActiveMatch(updated, pushUndo = false)
        viewModelScope.launch {
            repo.stopSharingMatch(current.shareCode)
            showBanner("Live sharing stopped")
        }
    }

    fun deleteCloudMatch(matchId: String) {
        val repo = repository
        if (repo != null) {
            viewModelScope.launch {
                repo.deleteUserMatch(matchId).onSuccess {
                    showBanner("Match removed from cloud & device")
                }.onFailure {
                    showBanner("Removed locally (cloud delete failed)")
                }
            }
        } else {
            showBanner("Match removed from device")
        }
        val filtered = _localHistory.value.filterNot { it.id == matchId }
        _localHistory.value = filtered
        localStore.saveLocalHistory(filtered)
        if (_activeMatch.value?.id == matchId) {
            _activeMatch.value = null
            localStore.saveActiveMatch(null)
        }
    }

    fun watchLiveByCode(rawCode: String) {
        val repo = repository ?: run {
            showBanner("Sign in with Google to watch live online matches!")
            return
        }
        val code = rawCode.uppercase().trim().filter { it.isLetterOrDigit() }
        if (code.length < 4) {
            showBanner("Enter a valid share code (4+ characters)")
            return
        }
        _spectatorCode.value = code
        _spectatorState.value = UiState.Loading
        _currentScreen.value = AppScreen.SPECTATOR
        spectatorJob?.cancel()
        var lastTotalRuns = -1
        var lastWickets = -1

        spectatorJob = viewModelScope.launch {
            repo.observeSharedMatch(code)
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    _spectatorState.value = UiState.Error(
                        firestoreError?.message ?: error.message ?: "Unable to connect to live match"
                    )
                }
                .collect { snapshot ->
                    if (snapshot != null) {
                        val active = if (snapshot.currentInnings == 2 && snapshot.innings2 != null) snapshot.innings2 else snapshot.innings1
                        if (active != null && lastTotalRuns >= 0) {
                            val diffRuns = active.totalRuns - lastTotalRuns
                            val diffWkts = active.wickets - lastWickets
                            when {
                                diffWkts > 0 -> triggerSpectatorCelebration(
                                    CelebrationEvent(type = com.example.model.CelebrationType.WICKET, title = "WICKET!", subtitle = active.fallOfWickets.lastOrNull()?.batterName ?: "")
                                )
                                diffRuns >= 6 -> triggerSpectatorCelebration(
                                    CelebrationEvent(type = com.example.model.CelebrationType.SIX, title = "MAXIMUM SIX!", subtitle = "${active.battingTeamName} ${active.totalRuns}/${active.wickets}")
                                )
                                diffRuns == 4 -> triggerSpectatorCelebration(
                                    CelebrationEvent(type = com.example.model.CelebrationType.FOUR, title = "FOUR!", subtitle = "${active.battingTeamName} ${active.totalRuns}/${active.wickets}")
                                )
                            }
                        }
                        if (active != null) {
                            lastTotalRuns = active.totalRuns
                            lastWickets = active.wickets
                        }
                    }
                    _spectatorState.value = UiState.Success(snapshot)
                }
        }
    }

    fun stopWatchingSpectator() {
        spectatorJob?.cancel()
        spectatorJob = null
    }

    private fun setActiveMatch(match: CricketMatch, pushUndo: Boolean, clearUndo: Boolean = false) {
        val current = _activeMatch.value
        val nextStack = when {
            clearUndo -> emptyList()
            pushUndo && current != null -> (_undoStack.value + current).takeLast(30)
            else -> _undoStack.value
        }
        _undoStack.value = nextStack
        localStore.saveUndoStack(nextStack)

        _activeMatch.value = match
        localStore.saveActiveMatch(match)
        upsertLocalHistory(match)
        syncMatchToCloud(match)
    }

    private fun upsertLocalHistory(match: CricketMatch) {
        val updatedList = (listOf(match) + _localHistory.value.filterNot { it.id == match.id }).take(50)
        _localHistory.value = updatedList
        localStore.saveLocalHistory(updatedList)
    }

    private fun syncMatchToCloud(match: CricketMatch) {
        val repo = repository ?: return
        viewModelScope.launch {
            _isSyncing.value = true
            repo.syncMatch(match)
            if (match.sharingEnabled && match.shareCode.length >= 4) {
                repo.publishSharedMatch(match)
            }
            _isSyncing.value = false
        }
    }

    private fun triggerCelebration(event: CelebrationEvent) {
        celebrationClearJob?.cancel()
        _celebration.value = event
        celebrationClearJob = viewModelScope.launch {
            val holdMs = when (event.type) {
                com.example.model.CelebrationType.MATCH_WON,
                com.example.model.CelebrationType.CENTURY -> 3600L
                com.example.model.CelebrationType.INNINGS_BREAK -> 2400L
                else -> 1900L
            }
            delay(holdMs)
            if (_celebration.value?.id == event.id) _celebration.value = null
        }
    }

    private fun triggerSpectatorCelebration(event: CelebrationEvent) {
        _spectatorCelebration.value = event
        viewModelScope.launch {
            delay(2000L)
            if (_spectatorCelebration.value?.id == event.id) _spectatorCelebration.value = null
        }
    }

    private fun showBanner(message: String) {
        _statusBanner.value = message
    }

    override fun onCleared() {
        super.onCleared()
        autoResultJob?.cancel()
        stopWatchingSpectator()
    }

    private companion object {
        const val TAG = "MatchVM"
    }
}
