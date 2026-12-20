package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.SportsCricket
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.configureAppCheck
import com.example.auth.onGoogleSignInClicked
import com.example.auth.signOut
import com.example.data.BoundaryPlatformStore
import com.example.data.CricketRepository
import com.example.data.LocalMatchStore
import com.example.data.NetworkMonitor
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalBoundaryCopy
import com.example.i18n.copyFor
import com.example.model.FinanceType
import com.example.ui.screens.AdminSettingsScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.FinanceScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LeaderboardsScreen
import com.example.ui.screens.LiveScoringScreen
import com.example.ui.screens.MatchHistoryScreen
import com.example.ui.screens.MatchResultScreen
import com.example.ui.screens.MatchSetupScreen
import com.example.ui.screens.ScorecardScreen
import com.example.ui.screens.SpectatorScreen
import com.example.ui.screens.TeamsPlayersScreen
import com.example.ui.screens.TournamentsScreen
import com.example.ui.theme.CricketPulseTheme
import com.example.ui.theme.CricketTheme
import com.example.viewmodel.AppScreen
import com.example.viewmodel.MatchViewModel
import com.example.viewmodel.PlatformViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Configure Firebase App Check BEFORE any UI, ViewModels, or Firebase AI calls
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            BoundaryRoot()
        }
    }
}

@Composable
private fun BoundaryRoot() {
    val context = LocalContext.current
    val initialDark = remember(context) { LocalMatchStore(context).loadDarkTheme() }
    var showLaunchSplash by remember { mutableStateOf(true) }
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var offlineModeChosen by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
            if (auth.currentUser != null) {
                offlineModeChosen = false
            }
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    if (showLaunchSplash) {
        CricketPulseTheme(darkTheme = initialDark) {
            com.example.ui.components.CricketAppLaunchSplash(
                appTitle = "Cricket Scoring App",
                onFinished = { showLaunchSplash = false }
            )
        }
        return
    }

    val user = currentUser
    if (user == null && !offlineModeChosen) {
        CricketPulseTheme(darkTheme = initialDark) {
            AuthScreen(
                onAuthSuccess = {
                    currentUser = Firebase.auth.currentUser
                    offlineModeChosen = false
                },
                onContinueOffline = {
                    offlineModeChosen = true
                }
            )
        }
    } else {
        val isOnlineSignedIn = user != null
        val uid = user?.uid ?: "offline_local_user"
        val displayName = user?.displayName
            ?: user?.email?.substringBefore("@")
            ?: "Offline Scorer"
        val photoUrl = user?.photoUrl?.toString()
        key(uid) {
            BoundaryApp(
                currentUserId = uid,
                userDisplayName = displayName,
                userPhotoUrl = photoUrl,
                isOnlineSignedIn = isOnlineSignedIn,
                onExitOfflineToSignIn = { offlineModeChosen = false }
            )
        }
    }
}

@Composable
private fun BoundaryApp(
    currentUserId: String,
    userDisplayName: String,
    userPhotoUrl: String?,
    isOnlineSignedIn: Boolean,
    onExitOfflineToSignIn: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val networkMonitor = remember(context) { NetworkMonitor(context) }
    DisposableEffect(networkMonitor) {
        onDispose { networkMonitor.unregister() }
    }
    val isNetworkAvailable by networkMonitor.isConnected.collectAsStateWithLifecycle()

    val viewModel: MatchViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val repo = if (isOnlineSignedIn) {
                    val databaseId = app.getString(R.string.firestore_database_id)
                    val db = FirebaseFirestore.getInstance(databaseId)
                    CricketRepository(db)
                } else {
                    null
                }
                MatchViewModel(
                    repository = repo,
                    localStore = LocalMatchStore(app),
                    currentUserId = currentUserId,
                    userDisplayName = userDisplayName,
                    userPhotoUrl = userPhotoUrl,
                    isOnlineSignedIn = isOnlineSignedIn
                )
            }
        }
    )

    val platformViewModel: PlatformViewModel = viewModel(
        key = "platform_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                PlatformViewModel(store = BoundaryPlatformStore(app))
            }
        }
    )

    LaunchedEffect(isNetworkAvailable, isOnlineSignedIn) {
        if (isNetworkAvailable && isOnlineSignedIn) {
            viewModel.syncAllLocalMatchesToCloud(silent = true)
        }
    }

    val darkTheme by viewModel.darkTheme.collectAsStateWithLifecycle()
    val currentScreen by viewModel.currentScreen.collectAsStateWithLifecycle()
    val activeMatch by viewModel.activeMatch.collectAsStateWithLifecycle()
    val canUndo by viewModel.canUndo.collectAsStateWithLifecycle()
    val localHistory by viewModel.localHistory.collectAsStateWithLifecycle()
    val cloudMatches by viewModel.cloudMatches.collectAsStateWithLifecycle()
    val celebration by viewModel.celebration.collectAsStateWithLifecycle()
    val isSyncing by viewModel.isSyncing.collectAsStateWithLifecycle()
    val isLoadingHistoryMatch by viewModel.isLoadingHistoryMatch.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val spectatorCode by viewModel.spectatorCode.collectAsStateWithLifecycle()
    val spectatorState by viewModel.spectatorState.collectAsStateWithLifecycle()
    val spectatorCelebration by viewModel.spectatorCelebration.collectAsStateWithLifecycle()

    val language by platformViewModel.language.collectAsStateWithLifecycle()
    val activeRole by platformViewModel.activeRole.collectAsStateWithLifecycle()
    val tournaments by platformViewModel.tournaments.collectAsStateWithLifecycle()
    val fixtures by platformViewModel.fixtures.collectAsStateWithLifecycle()
    val teams by platformViewModel.teams.collectAsStateWithLifecycle()
    val players by platformViewModel.players.collectAsStateWithLifecycle()
    val venues by platformViewModel.venues.collectAsStateWithLifecycle()
    val officials by platformViewModel.officials.collectAsStateWithLifecycle()
    val finance by platformViewModel.finance.collectAsStateWithLifecycle()
    val activities by platformViewModel.activities.collectAsStateWithLifecycle()
    val aiSummaryState by platformViewModel.aiSummaryState.collectAsStateWithLifecycle()
    val celebrationFxEnabled by platformViewModel.celebrationFxEnabled.collectAsStateWithLifecycle()
    val hapticsEnabled by platformViewModel.hapticsEnabled.collectAsStateWithLifecycle()
    val autoRotateStrike by platformViewModel.autoRotateStrike.collectAsStateWithLifecycle()
    val defaultOversLimit by platformViewModel.defaultOversLimit.collectAsStateWithLifecycle()
    val widePenaltyRuns by platformViewModel.widePenaltyRuns.collectAsStateWithLifecycle()

    val netBalanceBdt = remember(finance) {
        val inc = finance.filter { it.type == FinanceType.INCOME }.sumOf { it.amountBdt }
        val exp = finance.filter { it.type == FinanceType.EXPENSE }.sumOf { it.amountBdt }
        inc - exp
    }

    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val openDrawer: () -> Unit = { scope.launch { drawerState.open() } }
    val navigateFromDrawer: (AppScreen) -> Unit = { target ->
        scope.launch { drawerState.close() }
        viewModel.navigateTo(target)
    }

    val handleSyncAction: () -> Unit = {
        if (isOnlineSignedIn) {
            viewModel.syncAllLocalMatchesToCloud(silent = false)
        } else {
            onGoogleSignInClicked(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { /* AuthStateListener upgrades cleanly */ },
                onAuthError = { _ -> onExitOfflineToSignIn() },
                scope = scope,
                onAuthCancelled = {}
            )
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusBanner) {
        val msg = statusBanner
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearBanner()
        }
    }

    val localizedCopy = remember(language) { copyFor(language) }

    CompositionLocalProvider(
        LocalBoundaryCopy provides localizedCopy,
        LocalAppLanguage provides language
    ) {
        CricketPulseTheme(darkTheme = darkTheme) {
            val accents = CricketTheme.accents
            ModalNavigationDrawer(
                drawerState = drawerState,
                gesturesEnabled = currentScreen != AppScreen.LIVE,
                drawerContent = {
                    ModalDrawerSheet(
                        drawerContainerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.width(292.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 14.dp, vertical = 18.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
                            ) {
                                com.example.ui.components.AnimatedBoundaryLogo(size = 42.dp)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(localizedCopy.appName, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black))
                                    Text("Live Scoring & Stats", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = accents.emerald)
                                }
                            }
                            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                            val itemColors = NavigationDrawerItemDefaults.colors(
                                selectedContainerColor = accents.emerald.copy(alpha = 0.16f),
                                selectedIconColor = accents.emerald,
                                selectedTextColor = accents.emerald
                            )
                            NavigationDrawerItem(
                                label = { Text(localizedCopy.dashboard) },
                                icon = { Icon(Icons.Rounded.Dashboard, null) },
                                selected = currentScreen == AppScreen.HOME,
                                onClick = { navigateFromDrawer(AppScreen.HOME) },
                                colors = itemColors
                            )
                            NavigationDrawerItem(
                                label = { Text(if (language == AppLanguage.BN) "ম্যাচ হিস্ট্রি" else "Match History") },
                                icon = { Icon(Icons.Rounded.History, null) },
                                selected = currentScreen == AppScreen.HISTORY,
                                onClick = { navigateFromDrawer(AppScreen.HISTORY) },
                                colors = itemColors
                            )
                            NavigationDrawerItem(
                                label = { Text(localizedCopy.tournaments) },
                                icon = { Icon(Icons.Rounded.EmojiEvents, null) },
                                selected = currentScreen == AppScreen.TOURNAMENTS,
                                onClick = { navigateFromDrawer(AppScreen.TOURNAMENTS) },
                                colors = itemColors
                            )
                            NavigationDrawerItem(
                                label = { Text(localizedCopy.teamsPlayers) },
                                icon = { Icon(Icons.Rounded.Groups, null) },
                                selected = currentScreen == AppScreen.TEAMS_PLAYERS,
                                onClick = { navigateFromDrawer(AppScreen.TEAMS_PLAYERS) },
                                colors = itemColors
                            )
                            NavigationDrawerItem(
                                label = { Text(localizedCopy.leaderboards) },
                                icon = { Icon(Icons.Rounded.Leaderboard, null) },
                                selected = currentScreen == AppScreen.LEADERBOARDS,
                                onClick = { navigateFromDrawer(AppScreen.LEADERBOARDS) },
                                colors = itemColors
                            )
                            NavigationDrawerItem(
                                label = { Text(localizedCopy.finance) },
                                icon = { Icon(Icons.Rounded.AccountBalanceWallet, null) },
                                selected = currentScreen == AppScreen.FINANCE,
                                onClick = { navigateFromDrawer(AppScreen.FINANCE) },
                                colors = itemColors
                            )
                            NavigationDrawerItem(
                                label = { Text(localizedCopy.adminSettings) },
                                icon = { Icon(Icons.Rounded.AdminPanelSettings, null) },
                                selected = currentScreen == AppScreen.ADMIN,
                                onClick = { navigateFromDrawer(AppScreen.ADMIN) },
                                colors = itemColors
                            )

                            Spacer(modifier = Modifier.weight(1f))
                            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                            NavigationDrawerItem(
                                label = { Text(if (language == AppLanguage.EN) "Switch to বাংলা" else "Switch to English") },
                                icon = { Icon(Icons.Rounded.Translate, null) },
                                selected = false,
                                onClick = { platformViewModel.toggleLanguage() },
                                colors = itemColors
                            )
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)
                            ) {
                                Text(
                                    text = if (isOnlineSignedIn) "${localizedCopy.onlineMode} • $userDisplayName" else "${localizedCopy.offlineMode} • Auto-Save",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isOnlineSignedIn) accents.emerald else accents.gold,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                        }
                    }
                }
            ) {
                Scaffold(
                    snackbarHost = { SnackbarHost(snackbarHostState) }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottom = innerPadding.calculateBottomPadding())
                    ) {
                        AnimatedContent(
                            targetState = currentScreen,
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                            label = "screen_nav"
                        ) { screen ->
                            when (screen) {
                                AppScreen.HOME -> {
                                    HomeScreen(
                                        userDisplayName = userDisplayName,
                                        isOnlineSignedIn = isOnlineSignedIn,
                                        isNetworkAvailable = isNetworkAvailable,
                                        isSyncing = isSyncing,
                                        darkTheme = darkTheme,
                                        language = language,
                                        activeMatch = activeMatch,
                                        localHistory = localHistory,
                                        cloudState = cloudMatches,
                                        tournamentCount = tournaments.size,
                                        teamCount = teams.size,
                                        playerCount = players.size,
                                        venueCount = venues.size,
                                        netBalanceBdt = netBalanceBdt,
                                        recentActivities = activities,
                                        onOpenDrawer = openDrawer,
                                        onToggleLanguage = platformViewModel::toggleLanguage,
                                        onToggleTheme = viewModel::toggleTheme,
                                        onSyncNow = handleSyncAction,
                                        onSignOut = {
                                            viewModel.stopWatchingSpectator()
                                            if (isOnlineSignedIn) {
                                                signOut(credentialManager, scope)
                                            } else {
                                                onExitOfflineToSignIn()
                                            }
                                        },
                                        onNewMatch = { viewModel.navigateTo(AppScreen.SETUP) },
                                        onQuickMatch = viewModel::startQuickMatch,
                                        onResumeMatch = viewModel::resumeLocalMatch,
                                        onWatchLiveCode = viewModel::watchLiveByCode,
                                        onDeleteMatch = viewModel::deleteCloudMatch,
                                        onOpenTournaments = { viewModel.navigateTo(AppScreen.TOURNAMENTS) },
                                        onOpenTeamsPlayers = { viewModel.navigateTo(AppScreen.TEAMS_PLAYERS) },
                                        onOpenLeaderboards = { viewModel.navigateTo(AppScreen.LEADERBOARDS) },
                                        onOpenHistory = { viewModel.navigateTo(AppScreen.HISTORY) },
                                        onOpenCloudMatch = viewModel::openCloudMatchFromHistory,
                                        onOpenFinance = { viewModel.navigateTo(AppScreen.FINANCE) },
                                        onOpenAdmin = { viewModel.navigateTo(AppScreen.ADMIN) }
                                    )
                                }

                                AppScreen.SETUP -> {
                                    MatchSetupScreen(
                                        onBack = viewModel::navigateBack,
                                        onStartMatch = viewModel::startCustomMatch
                                    )
                                }

                                AppScreen.LIVE -> {
                                    val match = activeMatch
                                    if (match != null) {
                                        LiveScoringScreen(
                                            match = match,
                                            canUndo = canUndo,
                                            isSyncing = isSyncing,
                                            isOnlineSignedIn = isOnlineSignedIn,
                                            isNetworkAvailable = isNetworkAvailable,
                                            celebration = celebration,
                                            onBack = viewModel::navigateBack,
                                            onScorecard = { viewModel.navigateTo(AppScreen.SCORECARD) },
                                            onRecordBall = viewModel::recordBall,
                                            onUndo = viewModel::undoLastBall,
                                            onSwapStrike = viewModel::swapStrike,
                                            onSelectNextBatter = viewModel::selectNextBatter,
                                            onSelectBowler = viewModel::selectBowler,
                                            onStartSecondInnings = viewModel::startSecondInnings,
                                            onEditTeamsPlayers = viewModel::updateTeamsAndPlayers,
                                            onEnableShare = viewModel::enableLiveSharing,
                                            onDisableShare = viewModel::disableLiveSharing,
                                            onDismissCelebration = viewModel::dismissCelebration,
                                            onApplyManualCorrection = viewModel::applyManualCorrection,
                                            onStartSuperOver = viewModel::startSuperOver,
                                            onApplySpecialStatus = viewModel::applySpecialStatus,
                                            onTriggerAiSummary = { platformViewModel.generateAiMatchSummary(match) },
                                            onAddPenaltyRuns = { viewModel.addPenaltyRuns(it) },
                                            celebrationFxEnabled = celebrationFxEnabled,
                                            hapticsEnabled = hapticsEnabled
                                        )
                                    } else {
                                        LaunchedEffect(Unit) { viewModel.navigateTo(AppScreen.HOME) }
                                    }
                                }

                                AppScreen.SCORECARD -> {
                                    val match = activeMatch
                                    if (match != null) {
                                        ScorecardScreen(
                                            match = match,
                                            onBack = viewModel::navigateBack,
                                            aiSummaryState = aiSummaryState,
                                            onGenerateAiSummary = { platformViewModel.generateAiMatchSummary(match) },
                                            onEditTeamsPlayers = viewModel::updateTeamsAndPlayers
                                        )
                                    } else {
                                        LaunchedEffect(Unit) { viewModel.navigateTo(AppScreen.HOME) }
                                    }
                                }

                                AppScreen.RESULT -> {
                                    val match = activeMatch
                                    if (match != null) {
                                        MatchResultScreen(
                                            match = match,
                                            isOnlineSignedIn = isOnlineSignedIn,
                                            userDisplayName = userDisplayName,
                                            onScorecard = { viewModel.navigateTo(AppScreen.SCORECARD) },
                                            onOpenHistory = { viewModel.navigateTo(AppScreen.HISTORY) },
                                            onStartSuperOver = viewModel::startSuperOver,
                                            onNewMatch = { viewModel.navigateTo(AppScreen.SETUP) },
                                            onHome = { viewModel.navigateTo(AppScreen.HOME) }
                                        )
                                    } else {
                                        LaunchedEffect(Unit) { viewModel.navigateTo(AppScreen.HOME) }
                                    }
                                }

                                AppScreen.HISTORY -> {
                                    MatchHistoryScreen(
                                        userDisplayName = userDisplayName,
                                        isOnlineSignedIn = isOnlineSignedIn,
                                        isSyncing = isSyncing,
                                        isLoadingCloudMatch = isLoadingHistoryMatch,
                                        localHistory = localHistory,
                                        cloudState = cloudMatches,
                                        onBack = viewModel::navigateBack,
                                        onSyncNow = handleSyncAction,
                                        onNewMatch = { viewModel.navigateTo(AppScreen.SETUP) },
                                        onOpenLocalMatch = viewModel::resumeLocalMatch,
                                        onOpenCloudMatch = viewModel::openCloudMatchFromHistory,
                                        onDeleteMatch = viewModel::deleteCloudMatch
                                    )
                                }

                                AppScreen.SPECTATOR -> {
                                    SpectatorScreen(
                                        shareCode = spectatorCode,
                                        state = spectatorState,
                                        celebration = spectatorCelebration,
                                        onBack = viewModel::navigateBack
                                    )
                                }

                                AppScreen.TOURNAMENTS -> {
                                    TournamentsScreen(
                                        tournaments = tournaments,
                                        fixtures = fixtures,
                                        teams = teams,
                                        onOpenDrawer = openDrawer,
                                        onBack = viewModel::navigateBack,
                                        onAddTournament = platformViewModel::addTournament,
                                        onDeleteTournament = platformViewModel::deleteTournament,
                                        onUpdateTournamentStatus = platformViewModel::updateTournamentStatus,
                                        onGenerateFixtures = platformViewModel::generateFixturesForTournament,
                                        onRecordFixtureResult = platformViewModel::recordFixtureResult
                                    )
                                }

                                AppScreen.TEAMS_PLAYERS -> {
                                    TeamsPlayersScreen(
                                        teams = teams,
                                        players = players,
                                        matches = localHistory,
                                        onOpenDrawer = openDrawer,
                                        onBack = viewModel::navigateBack,
                                        onAddTeam = platformViewModel::addTeam,
                                        onToggleTeamFav = platformViewModel::toggleTeamFavorite,
                                        onToggleTeamFee = platformViewModel::toggleTeamEntryFee,
                                        onDeleteTeam = platformViewModel::deleteTeam,
                                        onAddPlayer = platformViewModel::addPlayer,
                                        onTogglePlayerFav = platformViewModel::togglePlayerFavorite,
                                        onDeletePlayer = platformViewModel::deletePlayer
                                    )
                                }

                                AppScreen.LEADERBOARDS -> {
                                    LeaderboardsScreen(
                                        matches = localHistory,
                                        onOpenDrawer = openDrawer,
                                        onBack = viewModel::navigateBack
                                    )
                                }

                                AppScreen.FINANCE -> {
                                    FinanceScreen(
                                        entries = finance,
                                        onBack = viewModel::navigateBack,
                                        onAddEntry = platformViewModel::addFinanceEntry,
                                        onTogglePaid = platformViewModel::toggleFinancePaid,
                                        onDeleteEntry = platformViewModel::deleteFinanceEntry
                                    )
                                }

                                AppScreen.ADMIN -> {
                                    AdminSettingsScreen(
                                        activeRole = activeRole,
                                        language = language,
                                        darkTheme = darkTheme,
                                        isOnlineSignedIn = isOnlineSignedIn,
                                        isNetworkAvailable = isNetworkAvailable,
                                        isSyncing = isSyncing,
                                        celebrationFxEnabled = celebrationFxEnabled,
                                        hapticsEnabled = hapticsEnabled,
                                        autoRotateStrike = autoRotateStrike,
                                        defaultOversLimit = defaultOversLimit,
                                        widePenaltyRuns = widePenaltyRuns,
                                        venues = venues,
                                        officials = officials,
                                        activities = activities,
                                        onBack = viewModel::navigateBack,
                                        onSelectRole = platformViewModel::setRole,
                                        onToggleLanguage = platformViewModel::toggleLanguage,
                                        onToggleTheme = viewModel::toggleTheme,
                                        onToggleCelebrationFx = platformViewModel::toggleCelebrationFx,
                                        onToggleHaptics = platformViewModel::toggleHaptics,
                                        onToggleAutoRotate = platformViewModel::toggleAutoRotate,
                                        onSetDefaultOvers = platformViewModel::setDefaultOvers,
                                        onSetWidePenalty = platformViewModel::setWidePenalty,
                                        onSyncNow = handleSyncAction,
                                        onAddVenue = platformViewModel::addVenue,
                                        onDeleteVenue = platformViewModel::deleteVenue,
                                        onAddOfficial = platformViewModel::addOfficial,
                                        onDeleteOfficial = platformViewModel::deleteOfficial
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
