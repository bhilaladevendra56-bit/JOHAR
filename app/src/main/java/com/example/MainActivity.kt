package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.SportsScore
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.SportsScore
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.ProofStatus
import com.example.data.TournamentRepository
import com.example.data.UiState
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOut
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LeaderboardScreen
import com.example.ui.screens.MyMatchesScreen
import com.example.ui.screens.ProfileWalletScreen
import com.example.ui.screens.RoomManagerScreen
import com.example.ui.screens.TournamentDetailScreen
import com.example.ui.sheets.CreateTournamentSheet
import com.example.ui.theme.ArenaObsidian
import com.example.ui.theme.ArenaSurface
import com.example.ui.theme.BooyahArenaTheme
import com.example.ui.theme.FlameContainer
import com.example.ui.theme.FlamePrimary
import com.example.ui.theme.TextMuted
import com.example.ui.viewmodel.ArenaViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private const val ROUTE_HOME = "home"
private const val ROUTE_MY_MATCHES = "my_matches"
private const val ROUTE_ROOM_HUB = "room_hub"
private const val ROUTE_LEADERBOARD = "leaderboard"
private const val ROUTE_PROFILE = "profile"
private const val ROUTE_DETAIL = "tournament_detail/{tournamentId}"

private data class NavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val mainTabs = listOf(
    NavTab(ROUTE_HOME, "टूर्नामेंट", Icons.Rounded.LocalFireDepartment, Icons.Outlined.LocalFireDepartment, "nav_home"),
    NavTab(ROUTE_MY_MATCHES, "मेरे मैच", Icons.Rounded.SportsScore, Icons.Outlined.SportsScore, "nav_my_matches"),
    NavTab(ROUTE_ROOM_HUB, "रूम हब", Icons.Rounded.Key, Icons.Outlined.Key, "nav_room_hub"),
    NavTab(ROUTE_LEADERBOARD, "रैंकिंग", Icons.Rounded.EmojiEvents, Icons.Outlined.EmojiEvents, "nav_leaderboard"),
    NavTab(ROUTE_PROFILE, "वॉलेट", Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet, "nav_profile")
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BooyahArenaTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = ArenaObsidian
                ) {
                    AppNavigation()
                }
            }
        }
    }
}

@Composable
private fun AppNavigation() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            AuthenticatedArenaApp(
                currentUserId = user.uid,
                userDisplayName = user.displayName.orEmpty(),
                userEmail = user.email.orEmpty()
            )
        }
    }
}

@Composable
private fun AuthenticatedArenaApp(
    currentUserId: String,
    userDisplayName: String,
    userEmail: String
) {
    val arenaViewModel: ArenaViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                ArenaViewModel(
                    repository = TournamentRepository(db),
                    currentUserId = currentUserId,
                    userDisplayName = userDisplayName,
                    userEmail = userEmail
                )
            }
        }
    )

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomChrome = mainTabs.any { it.route == currentRoute }

    val profileState by arenaViewModel.profileState.collectAsStateWithLifecycle()
    val tournamentsState by arenaViewModel.tournamentsState.collectAsStateWithLifecycle()
    val registrationsState by arenaViewModel.registrationsState.collectAsStateWithLifecycle()
    val transactionsState by arenaViewModel.transactionsState.collectAsStateWithLifecycle()
    val myProofsState by arenaViewModel.myProofsState.collectAsStateWithLifecycle()
    val hostProofsState by arenaViewModel.hostProofsState.collectAsStateWithLifecycle()
    val leaderboardState by arenaViewModel.leaderboardState.collectAsStateWithLifecycle()
    val selectedMode by arenaViewModel.selectedMode.collectAsStateWithLifecycle()
    val isBusy by arenaViewModel.isBusy.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var showCreateSheet by remember { mutableStateOf(false) }

    LaunchedEffect(arenaViewModel) {
        arenaViewModel.events.collect { event ->
            when (event) {
                is ArenaViewModel.UiEvent.Snackbar -> snackbarHostState.showSnackbar(event.message)
            }
        }
    }

    val walletBalance = (profileState as? UiState.Success)?.data?.walletBalance ?: 0L
    val tournaments = (tournamentsState as? UiState.Success)?.data.orEmpty()
    val registrations = (registrationsState as? UiState.Success)?.data.orEmpty()
    val joinedIds = remember(registrations) { registrations.map { it.tournamentId }.toSet() }
    val regMap = remember(registrations) { registrations.associateBy { it.tournamentId } }
    val pendingReviewCount = remember(hostProofsState) {
        (hostProofsState as? UiState.Success)?.data?.count { it.proofStatus == ProofStatus.PENDING } ?: 0
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = ArenaObsidian,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (showBottomChrome && !useRail) {
                    NavigationBar(
                        containerColor = ArenaSurface,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        mainTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo(ROUTE_HOME) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    if (tab.route == ROUTE_ROOM_HUB && pendingReviewCount > 0) {
                                        BadgedBox(
                                            badge = {
                                                Badge(containerColor = FlamePrimary, contentColor = Color.White) {
                                                    Text("$pendingReviewCount")
                                                }
                                            }
                                        ) {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label
                                            )
                                        }
                                    } else {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    }
                                },
                                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = FlamePrimary,
                                    selectedTextColor = FlamePrimary,
                                    indicatorColor = FlameContainer,
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(if (showBottomChrome) innerPadding else androidx.compose.foundation.layout.PaddingValues(0.dp))
            ) {
                if (showBottomChrome && useRail) {
                    NavigationRail(
                        containerColor = ArenaSurface,
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        mainTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo(ROUTE_HOME) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    if (tab.route == ROUTE_ROOM_HUB && pendingReviewCount > 0) {
                                        BadgedBox(
                                            badge = {
                                                Badge(containerColor = FlamePrimary, contentColor = Color.White) {
                                                    Text("$pendingReviewCount")
                                                }
                                            }
                                        ) {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label
                                            )
                                        }
                                    } else {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    }
                                },
                                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = FlamePrimary,
                                    selectedTextColor = FlamePrimary,
                                    indicatorColor = FlameContainer,
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted
                                )
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_HOME
                    ) {
                        composable(ROUTE_HOME) {
                            HomeScreen(
                                tournamentsState = tournamentsState,
                                joinedTournamentIds = joinedIds,
                                selectedMode = selectedMode,
                                walletBalance = walletBalance,
                                onSelectMode = arenaViewModel::selectMode,
                                onTournamentClick = { id ->
                                    navController.navigate("tournament_detail/$id")
                                },
                                onWalletClick = {
                                    navController.navigate(ROUTE_PROFILE) {
                                        popUpTo(ROUTE_HOME) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                onCreateMatchClick = { showCreateSheet = true }
                            )
                        }

                        composable(ROUTE_MY_MATCHES) {
                            MyMatchesScreen(
                                registrationsState = registrationsState,
                                myProofsState = myProofsState,
                                tournaments = tournaments,
                                walletBalance = walletBalance,
                                isBusy = isBusy,
                                onOpenTournament = { id ->
                                    navController.navigate("tournament_detail/$id")
                                },
                                onWalletClick = {
                                    navController.navigate(ROUTE_PROFILE) {
                                        popUpTo(ROUTE_HOME) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                onSubmitProof = arenaViewModel::submitKillProof,
                                onLogResult = arenaViewModel::logMatchResult,
                                onShowMessage = arenaViewModel::emitMessage
                            )
                        }

                        composable(ROUTE_ROOM_HUB) {
                            RoomManagerScreen(
                                tournamentsState = tournamentsState,
                                hostProofsState = hostProofsState,
                                currentUserId = currentUserId,
                                walletBalance = walletBalance,
                                isBusy = isBusy,
                                onWalletClick = {
                                    navController.navigate(ROUTE_PROFILE) {
                                        popUpTo(ROUTE_HOME) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                onOpenTournament = { id ->
                                    navController.navigate("tournament_detail/$id")
                                },
                                onUpdateRoom = arenaViewModel::updateTournamentRoom,
                                onReviewProof = arenaViewModel::reviewKillProof
                            )
                        }

                        composable(ROUTE_LEADERBOARD) {
                            LeaderboardScreen(
                                leaderboardState = leaderboardState,
                                currentUserId = currentUserId,
                                walletBalance = walletBalance,
                                onWalletClick = {
                                    navController.navigate(ROUTE_PROFILE) {
                                        popUpTo(ROUTE_HOME) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            )
                        }

                        composable(ROUTE_PROFILE) {
                            ProfileWalletScreen(
                                profileState = profileState,
                                transactionsState = transactionsState,
                                isBusy = isBusy,
                                onUpdateProfile = arenaViewModel::updateProfile,
                                onSignOut = {
                                    signOut(credentialManager = credentialManager, scope = scope)
                                }
                            )
                        }

                        composable(
                            route = ROUTE_DETAIL,
                            arguments = listOf(navArgument("tournamentId") { type = NavType.StringType })
                        ) { entry ->
                            val tournamentId = entry.arguments?.getString("tournamentId").orEmpty()
                            val tournament = tournaments.firstOrNull { it.id == tournamentId }
                            val rosterFlow = remember(tournamentId) {
                                arenaViewModel.observeTournamentRoster(tournamentId)
                            }
                            val rosterState by rosterFlow.collectAsStateWithLifecycle(initialValue = UiState.Loading)

                            TournamentDetailScreen(
                                tournament = tournament,
                                registration = regMap[tournamentId],
                                rosterState = rosterState,
                                userProfile = (profileState as? UiState.Success)?.data,
                                currentUserId = currentUserId,
                                isBusy = isBusy,
                                onBack = { navController.popBackStack() },
                                onJoin = { ign, uid, mates, onDone ->
                                    if (tournament != null) {
                                        arenaViewModel.joinTournament(tournament, ign, uid, mates, onDone)
                                    }
                                },
                                onUpdateRoom = { roomId, pass, status, roomReleased, roomAutoRelease, matchStartTimeMs, matchTimeLabel, onDone ->
                                    if (tournament != null) {
                                        arenaViewModel.updateTournamentRoom(
                                            tournamentId = tournament.id,
                                            roomId = roomId,
                                            roomPassword = pass,
                                            status = status,
                                            roomReleased = roomReleased,
                                            roomAutoRelease = roomAutoRelease,
                                            matchStartTimeMs = matchStartTimeMs,
                                            matchTimeLabel = matchTimeLabel,
                                            onDone = onDone
                                        )
                                    }
                                },
                                onShowMessage = arenaViewModel::emitMessage
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCreateSheet) {
        CreateTournamentSheet(
            isBusy = isBusy,
            onDismiss = { showCreateSheet = false },
            onCreate = { title, mode, mapName, entryFee, perKill, booyah, maxSlots, timeLabel, startTimeMs, autoRelease, roomId, roomPass ->
                arenaViewModel.createTournament(
                    title = title,
                    mode = mode,
                    mapName = mapName,
                    entryFee = entryFee,
                    perKillReward = perKill,
                    booyahPrize = booyah,
                    maxSlots = maxSlots,
                    matchTimeLabel = timeLabel,
                    matchStartTimeMs = startTimeMs,
                    roomAutoRelease = autoRelease,
                    roomId = roomId,
                    roomPassword = roomPass,
                    onCreated = { createdId ->
                        showCreateSheet = false
                        navController.navigate("tournament_detail/$createdId")
                    }
                )
            }
        )
    }
}
