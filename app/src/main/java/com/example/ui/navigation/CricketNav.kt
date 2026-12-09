package com.example.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsCricket
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.CricketLiveApp
import com.example.auth.AuthCoordinator
import com.example.auth.authStateFlow
import com.example.data.remote.CloudUiState
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CameraStreamingSettingsScreen
import com.example.ui.screens.DashboardRoutes
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.LivePreviewScreen
import com.example.ui.screens.MatchesScreen
import com.example.ui.screens.OverlayScreen
import com.example.ui.screens.ScoringScreen
import com.example.ui.screens.SetupMatchScreen
import com.example.ui.screens.SystemSettingsScreen
import com.example.ui.theme.BarlowCondensedFamily
import com.example.ui.theme.ConsoleBackground
import com.example.ui.theme.GoldBright
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.TestModeAmberBg
import com.example.ui.theme.TestModeAmberText
import com.example.ui.viewmodel.CricketViewModel
import com.example.ui.viewmodel.StreamStudioViewModel
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth

object Routes {
    const val ROUTE_DASHBOARD = "dashboard"
    const val ROUTE_SETUP = "setup_match"
    const val ROUTE_SCORING = "scoring"
    const val ROUTE_PREVIEW = "live_preview"
    const val ROUTE_OVERLAY = "overlay"
    const val ROUTE_MATCHES = "matches"
    const val ROUTE_CAMERA_SETUP = "camera_setup"
    const val ROUTE_SYSTEM = "system"
}

private data class NavTab(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val tag: String
)

private val primaryTabs = listOf(
    NavTab(Routes.ROUTE_DASHBOARD, "Home", Icons.Filled.Dashboard, "nav_dashboard"),
    NavTab(Routes.ROUTE_SCORING, "Score", Icons.Filled.SportsCricket, "nav_scoring"),
    NavTab(Routes.ROUTE_PREVIEW, "Live", Icons.Filled.Videocam, "nav_preview"),
    NavTab(Routes.ROUTE_OVERLAY, "Overlay", Icons.Filled.Layers, "nav_overlay"),
    NavTab(Routes.ROUTE_MATCHES, "Matches", Icons.Filled.History, "nav_matches")
)

@Composable
fun CricketLiveRoot(viewModel: CricketViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    remember(context) {
        runCatching {
            if (FirebaseApp.getApps(context).isEmpty()) {
                FirebaseApp.initializeApp(context)
            }
        }
    }
    val authFlow = remember { Firebase.auth.authStateFlow() }
    val currentUser by authFlow.collectAsStateWithLifecycle(
        initialValue = runCatching { Firebase.auth.currentUser }.getOrNull()
    )

    LaunchedEffect(Unit) {
        AuthCoordinator.attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            scope = scope,
            onAuthSuccess = { },
            onUnauthenticated = { }
        )
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onSignedIn = { })
    } else {
        key(user.uid) {
            AuthenticatedCricketShell(
                viewModel = viewModel,
                user = user,
                onSignOut = {
                    viewModel.stopCamera()
                    AuthCoordinator.signOut(credentialManager, scope)
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedCricketShell(
    viewModel: CricketViewModel,
    user: FirebaseUser,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val app = remember(context) { context.applicationContext as CricketLiveApp }

    LaunchedEffect(user.uid) {
        app.firestoreStreamRepository.ensureUserProfile(user)
    }

    val streamViewModel: StreamStudioViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer { StreamStudioViewModel(app.firestoreStreamRepository, user.uid) }
        }
    )

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: Routes.ROUTE_DASHBOARD

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val overlayConfig by viewModel.overlayConfig.collectAsStateWithLifecycle()
    val matchState by viewModel.matchState.collectAsStateWithLifecycle()
    val undoStack by viewModel.undoStack.collectAsStateWithLifecycle()
    val squadConfig by viewModel.squadConfig.collectAsStateWithLifecycle()
    val pendingScore by viewModel.pendingScore.collectAsStateWithLifecycle()
    val latestCommentary by viewModel.latestCommentary.collectAsStateWithLifecycle()
    val activeAnnouncement by viewModel.activeAnnouncement.collectAsStateWithLifecycle()
    val matchEvent by viewModel.matchEvent.collectAsStateWithLifecycle()
    val needsNewBowler by viewModel.needsNewBowler.collectAsStateWithLifecycle()
    val needsNewBatterSlot by viewModel.needsNewBatterSlot.collectAsStateWithLifecycle()
    val matchHistory by viewModel.matchHistory.collectAsStateWithLifecycle()
    val recordings by viewModel.recordings.collectAsStateWithLifecycle()
    val recordingStatus by viewModel.recordingStatus.collectAsStateWithLifecycle()
    val cameraRuntime by viewModel.cameraRuntime.collectAsStateWithLifecycle()
    val mjpegFrame by viewModel.mjpegFrame.collectAsStateWithLifecycle()
    val ballDetection by viewModel.ballDetection.collectAsStateWithLifecycle()
    val systemMetrics by viewModel.systemMetrics.collectAsStateWithLifecycle()
    val availableVoices by viewModel.availableTtsVoices.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()

    val profileState by streamViewModel.userProfile.collectAsStateWithLifecycle()
    val schedulesState by streamViewModel.schedules.collectAsStateWithLifecycle()
    val broadcastUi by streamViewModel.broadcastUi.collectAsStateWithLifecycle()

    val userProfile = (profileState as? CloudUiState.Success)?.data
    val schedules = (schedulesState as? CloudUiState.Success)?.data ?: emptyList()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(toastMessage) {
        val msg = toastMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearToast()
        }
    }
    LaunchedEffect(broadcastUi.statusMessage) {
        val msg = broadcastUi.statusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            streamViewModel.clearStatusMessage()
        }
    }
    val latestMatch = matchHistory.firstOrNull()
    LaunchedEffect(latestMatch?.id, latestMatch?.score, latestMatch?.overs) {
        if (latestMatch != null) {
            streamViewModel.syncMatchSummary(latestMatch)
        }
    }

    fun navigateTo(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    val isSecondaryScreen = currentRoute in setOf(
        Routes.ROUTE_SETUP,
        Routes.ROUTE_CAMERA_SETUP,
        Routes.ROUTE_SYSTEM
    )

    val screenTitle = when (currentRoute) {
        Routes.ROUTE_SETUP -> "SETUP MATCH"
        Routes.ROUTE_SCORING -> "SCORING CONSOLE"
        Routes.ROUTE_PREVIEW -> "LIVE STUDIO & AI"
        Routes.ROUTE_OVERLAY -> "OVERLAY & AUDIO"
        Routes.ROUTE_MATCHES -> "MATCHES & EXPORTS"
        Routes.ROUTE_CAMERA_SETUP -> "CHANNELS & RTMP"
        Routes.ROUTE_SYSTEM -> "SYSTEM SETTINGS"
        else -> "CRICKET LIVE"
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(ConsoleBackground)) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = ConsoleBackground,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = NavyPrimary,
                        titleContentColor = Color.White,
                        actionIconContentColor = Color.White,
                        navigationIconContentColor = Color.White
                    ),
                    navigationIcon = {
                        if (isSecondaryScreen) {
                            IconButton(
                                onClick = { navController.popBackStack() },
                                modifier = Modifier.testTag("topbar_back_btn")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                            }
                        }
                    },
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = screenTitle,
                                fontFamily = BarlowCondensedFamily,
                                fontWeight = FontWeight.Black,
                                fontSize = 20.sp,
                                letterSpacing = 1.sp
                            )
                            if (settings.testMode) {
                                Surface(color = TestModeAmberBg, shape = MaterialTheme.shapes.small) {
                                    Text(
                                        text = "TEST",
                                        color = TestModeAmberText,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { navigateTo(Routes.ROUTE_SETUP) },
                            modifier = Modifier.testTag("topbar_setup_btn")
                        ) {
                            Icon(Icons.Filled.Build, contentDescription = "Setup Match", tint = GoldBright)
                        }
                        IconButton(
                            onClick = { navigateTo(Routes.ROUTE_CAMERA_SETUP) },
                            modifier = Modifier.testTag("topbar_camera_btn")
                        ) {
                            Icon(Icons.Filled.CenterFocusStrong, contentDescription = "Channels & RTMP")
                        }
                        IconButton(
                            onClick = { navigateTo(Routes.ROUTE_SYSTEM) },
                            modifier = Modifier.testTag("topbar_system_btn")
                        ) {
                            Icon(Icons.Filled.Settings, contentDescription = "System Settings")
                        }
                    }
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(containerColor = Color.White) {
                        primaryTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTo(tab.route) },
                                icon = {
                                    Icon(tab.icon, contentDescription = tab.label, modifier = Modifier.size(22.dp))
                                },
                                label = { Text(tab.label, fontSize = 11.sp) },
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(containerColor = Color.White) {
                        primaryTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(tab.route) },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label, fontSize = 11.sp) },
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                }

                Box(
                    contentAlignment = Alignment.TopCenter,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Box(modifier = Modifier.widthIn(max = 840.dp).fillMaxSize()) {
                        NavHost(
                            navController = navController,
                            startDestination = Routes.ROUTE_DASHBOARD
                        ) {
                            composable(Routes.ROUTE_DASHBOARD) {
                                DashboardScreen(
                                    matchState = matchState,
                                    settings = settings,
                                    ballDetection = ballDetection,
                                    cameraConnected = cameraRuntime.connected,
                                    recordingStatus = recordingStatus,
                                    latestHistoryMatch = matchHistory.firstOrNull(),
                                    userProfile = userProfile,
                                    schedules = schedules,
                                    onCreateSchedule = { title, teamA, teamB, atMillis, dateLbl, timeLbl, plat, priv, chan, overlay ->
                                        streamViewModel.createSchedule(title, teamA, teamB, atMillis, dateLbl, timeLbl, plat, priv, chan, overlay)
                                    },
                                    onSelectScheduleAndGoLive = { sched ->
                                        streamViewModel.selectSchedule(sched.id)
                                    },
                                    onNavigate = ::navigateTo,
                                    onResumeMatch = viewModel::resumeSavedMatch,
                                    routes = DashboardRoutes(
                                        setup = Routes.ROUTE_SETUP,
                                        scoring = Routes.ROUTE_SCORING,
                                        preview = Routes.ROUTE_PREVIEW,
                                        overlay = Routes.ROUTE_OVERLAY,
                                        matches = Routes.ROUTE_MATCHES,
                                        cameraSetup = Routes.ROUTE_CAMERA_SETUP,
                                        system = Routes.ROUTE_SYSTEM
                                    )
                                )
                            }

                            composable(Routes.ROUTE_SETUP) {
                                SetupMatchScreen(
                                    squadConfig = squadConfig,
                                    matchState = matchState,
                                    onUpdateTeamName = viewModel::updateSquadTeamName,
                                    onUpdatePlayer = viewModel::updateSquadPlayer,
                                    onUpdatePlayerPhoto = viewModel::updatePlayerPhoto,
                                    onSwapToss = viewModel::swapTossTeams,
                                    onInitializeMatch = viewModel::initializeMatch,
                                    onGoToScoring = { navigateTo(Routes.ROUTE_SCORING) }
                                )
                            }

                            composable(Routes.ROUTE_SCORING) {
                                ScoringScreen(
                                    matchState = matchState,
                                    squadConfig = squadConfig,
                                    overlayConfig = overlayConfig,
                                    pendingScore = pendingScore,
                                    undoCount = undoStack.size,
                                    needsNewBowler = needsNewBowler,
                                    needsNewBatterSlot = needsNewBatterSlot,
                                    matchEvent = matchEvent,
                                    onStageRuns = viewModel::stageRuns,
                                    onStageExtra = viewModel::stageExtra,
                                    onConfirmPending = viewModel::confirmPendingScore,
                                    onClearPending = viewModel::clearPendingScore,
                                    onCommitWicket = viewModel::commitWicket,
                                    onSelectNewBatter = viewModel::selectNewBatter,
                                    onDismissNewBatterPicker = viewModel::dismissNewBatterPicker,
                                    onSelectBowler = viewModel::selectBowler,
                                    onDismissBowlerPicker = viewModel::dismissBowlerPicker,
                                    onChangeActiveBatter = viewModel::changeActiveBatter,
                                    onChangeActiveBowler = viewModel::changeActiveBowler,
                                    onSwapStrike = viewModel::swapStrike,
                                    onUndo = viewModel::undoLastBall,
                                    onSwapInnings = viewModel::swapInnings,
                                    onSetupManualTarget = viewModel::setupManualTarget,
                                    onSaveManual = viewModel::saveCurrentMatchManual,
                                    onResetAll = viewModel::resetAllMatchData,
                                    onDismissMatchEvent = viewModel::dismissMatchEvent,
                                    onGoToSetup = { navigateTo(Routes.ROUTE_SETUP) }
                                )
                            }

                            composable(Routes.ROUTE_PREVIEW) {
                                LivePreviewScreen(
                                    cameraController = viewModel.cameraController,
                                    cameraRuntime = cameraRuntime,
                                    mjpegFrame = mjpegFrame,
                                    ballDetection = ballDetection,
                                    settings = settings,
                                    matchState = matchState,
                                    squadConfig = squadConfig,
                                    overlayConfig = overlayConfig,
                                    latestCommentary = latestCommentary,
                                    activeAnnouncement = activeAnnouncement,
                                    recordingStatus = recordingStatus,
                                    userProfile = userProfile,
                                    schedules = schedules,
                                    broadcastUi = broadcastUi,
                                    onStartCamera = viewModel::startCamera,
                                    onStopCamera = viewModel::stopCamera,
                                    onCameraXReady = viewModel::onCameraXReady,
                                    onCameraXError = viewModel::onCameraXError,
                                    onToggleBallTracking = viewModel::toggleBallTracking,
                                    onToggleAutoZoom = viewModel::toggleAutoZoom,
                                    onCycleZoomSpeed = viewModel::cycleZoomSpeed,
                                    onSetPitchHome = viewModel::setPitchHome,
                                    onReturnToPitchHome = viewModel::returnToPitchHome,
                                    onToggleRecording = viewModel::toggleRecording,
                                    onTogglePauseRecording = viewModel::togglePauseRecording,
                                    onDismissAnnouncement = viewModel::dismissAnnouncement,
                                    onSelectScorecardTab = viewModel::setScorecardTab,
                                    onCloseScorecard = { viewModel.setScorecardVisible(false) },
                                    onSelectSchedule = streamViewModel::selectSchedule,
                                    onCreateSchedule = { title, teamA, teamB, atMillis, dateLbl, timeLbl, plat, priv, chan, overlay ->
                                        streamViewModel.createSchedule(title, teamA, teamB, atMillis, dateLbl, timeLbl, plat, priv, chan, overlay)
                                    },
                                    onStartStream = streamViewModel::startLiveBroadcast,
                                    onEndStream = streamViewModel::endLiveBroadcast,
                                    onDeleteSchedule = streamViewModel::deleteSchedule,
                                    onOpenChannelSettings = { navigateTo(Routes.ROUTE_CAMERA_SETUP) },
                                    onSwitchGoogleAccount = onSignOut
                                )
                            }

                            composable(Routes.ROUTE_OVERLAY) {
                                OverlayScreen(
                                    matchState = matchState,
                                    squadConfig = squadConfig,
                                    overlayConfig = overlayConfig,
                                    settings = settings,
                                    availableVoices = availableVoices,
                                    activeAnnouncement = activeAnnouncement,
                                    onSetScoreBar = viewModel::setScoreBarVisible,
                                    onSetScorecard = viewModel::setScorecardVisible,
                                    onSetScorecardTab = viewModel::setScorecardTab,
                                    onToggleAutoOver = viewModel::toggleAutoOverPopup,
                                    onSetOverDuration = viewModel::setOverPopupDuration,
                                    onToggleEventOverlay = viewModel::toggleEventOverlay,
                                    onToggleCommentary = viewModel::toggleCommentaryEnabled,
                                    onSelectVoice = viewModel::setCommentaryVoice,
                                    onPreviewVoice = viewModel::previewCommentaryVoice,
                                    onRefreshVoices = viewModel::refreshTtsVoices,
                                    onSendQuickAnnouncement = viewModel::sendQuickAnnouncement,
                                    onSendCustomAnnouncement = viewModel::sendCustomAnnouncement,
                                    onDismissAnnouncement = viewModel::dismissAnnouncement
                                )
                            }

                            composable(Routes.ROUTE_MATCHES) {
                                MatchesScreen(
                                    matchHistory = matchHistory,
                                    recordings = recordings,
                                    onResumeMatch = viewModel::resumeSavedMatch,
                                    onDeleteMatch = viewModel::deleteSavedMatch,
                                    onCreateExportFile = viewModel::createMatchExportFile,
                                    onRefreshRecordings = viewModel::refreshRecordings,
                                    onDeleteRecording = viewModel::deleteRecording,
                                    onGoToScoring = { navigateTo(Routes.ROUTE_SCORING) }
                                )
                            }

                            composable(Routes.ROUTE_CAMERA_SETUP) {
                                CameraStreamingSettingsScreen(
                                    settings = settings,
                                    userProfile = userProfile,
                                    onSaveSettings = viewModel::saveAppSettings,
                                    onSyncChannelProfile = streamViewModel::saveChannelLinks,
                                    onSwitchGoogleAccount = onSignOut,
                                    onTestNetworkSource = viewModel::testNetworkSource,
                                    onDetectCameras = viewModel::detectCameras
                                )
                            }

                            composable(Routes.ROUTE_SYSTEM) {
                                SystemSettingsScreen(
                                    metrics = systemMetrics,
                                    onRefreshMetrics = viewModel::refreshSystemMetrics,
                                    onClearMatchData = viewModel::resetAllMatchData,
                                    onFactoryReset = viewModel::factoryReset
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
