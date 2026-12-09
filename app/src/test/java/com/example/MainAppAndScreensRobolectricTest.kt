package com.example

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import androidx.core.content.res.ResourcesCompat
import androidx.test.core.app.ApplicationProvider
import com.example.camera.BallTrackerAnalyzer
import com.example.camera.CameraController
import com.example.data.remote.StreamPlatform
import com.example.data.remote.StreamPrivacy
import com.example.data.remote.StreamSchedule
import com.example.data.remote.StreamStatus
import com.example.data.remote.UserChannelProfile
import com.example.domain.engine.CricketScoringEngine
import com.example.domain.model.AnnouncementEvent
import com.example.domain.model.AnnouncementStyle
import com.example.domain.model.AppSettings
import com.example.domain.model.BallDetectionState
import com.example.domain.model.CommentaryEvent
import com.example.domain.model.LocalRecordingFile
import com.example.domain.model.MatchState
import com.example.domain.model.OverlayConfig
import com.example.domain.model.PendingScore
import com.example.domain.model.RecordingStatus
import com.example.domain.model.SavedMatchSummary
import com.example.domain.model.SquadConfig
import com.example.ui.components.AnnouncementOverlay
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
import com.example.ui.theme.CricketLiveTheme
import com.example.ui.viewmodel.BroadcastSessionUi
import com.example.ui.viewmodel.CameraRuntimeUi
import com.example.ui.viewmodel.CricketViewModel
import com.example.ui.viewmodel.SystemMetricsUi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MainAppAndScreensRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun scrollLazyTo(listTag: String, itemTag: String) {
        composeRule.onNodeWithTag(listTag).performScrollToNode(hasTestTag(itemTag))
    }

    private fun sampleSquad(): SquadConfig = SquadConfig(
        teamAName = "Blues",
        teamBName = "Ramblers",
        playersA = (1..11).map { "Blues P$it" },
        playersB = (1..11).map { "Ramblers P$it" }
    )

    private fun sampleMatch(): MatchState = CricketScoringEngine.initializeMatch(
        teamAName = "Blues",
        teamBName = "Ramblers",
        squadA = (1..11).map { "Blues P$it" },
        squadB = (1..11).map { "Ramblers P$it" },
        maxOvers = 20,
        matchTitle = "Blues vs Ramblers",
        location = "Sydney",
        ground = "Oval 1"
    )

    private fun sampleProfile(): UserChannelProfile = UserChannelProfile(
        userId = "user_test_1",
        displayName = "Ganesh Broadcaster",
        email = "ganesh@example.com",
        youtubeChannelTitle = "Ganesh Cricket TV",
        youtubeStreamKey = "yt-key-123",
        facebookPageName = "Blues Official Page",
        facebookConnected = true,
        facebookStreamKey = "fb-key-456"
    )

    private fun sampleSchedule(status: StreamStatus = StreamStatus.SCHEDULED): StreamSchedule = StreamSchedule(
        id = "sched_blues_ramblers",
        userId = "user_test_1",
        title = "Blues vs Ramblers",
        teamA = "Blues",
        teamB = "Ramblers",
        scheduledAtMillis = System.currentTimeMillis() + 600_000L,
        scheduledDateLabel = "2026-12-10",
        scheduledTimeLabel = "18:30",
        platform = StreamPlatform.YOUTUBE.name,
        privacy = StreamPrivacy.PUBLIC.name,
        channelName = "Ganesh Cricket TV",
        status = status.name,
        overlayEnabled = true
    )

    @Test
    fun mainActivityAndResourcesBootWithoutCrashing() {
        val context = ApplicationProvider.getApplicationContext<CricketLiveApp>()
        assertEquals("Cricket Live", context.getString(R.string.app_name))
        assertTrue(context.getString(R.string.firestore_database_id).isNotBlank())
        assertNotNull(ResourcesCompat.getFont(context, R.font.barlow_condensed))
        assertNotNull(ResourcesCompat.getFont(context, R.font.inter))

        // Instantiate CricketViewModel and exercise core ViewModel flows without crashes
        val vm = CricketViewModel(context)
        vm.updateSquadTeamName(true, "Blues")
        vm.updateSquadTeamName(false, "Ramblers")
        vm.updateSquadPlayer(true, 0, "Player A1")
        vm.updateSquadPlayer(false, 0, "Player B1")
        vm.initializeMatch(10, "Blues vs Ramblers", "Perth", "WACA")
        vm.stageRuns(4)
        vm.confirmPendingScore()
        assertEquals(4, vm.matchState.value?.runs)
        vm.undoLastBall()
        assertEquals(0, vm.matchState.value?.runs)

        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        assertNotNull(activity)
        controller.pause().stop().destroy()
    }

    @Test
    fun authScreenRendersGoogleSignInWithAccessibleTarget() {
        composeRule.setContent {
            CricketLiveTheme {
                AuthScreen(onSignedIn = {})
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("auth_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("google_sign_in_button")
            .performScrollTo()
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .assertIsEnabled()
    }

    @Test
    fun dashboardScreenDisplaysMatchScheduleAndOpensCreateDialog() {
        var createdTitle: String? = null
        var navigatedRoute: String? = null
        val match = sampleMatch()

        composeRule.setContent {
            CricketLiveTheme {
                DashboardScreen(
                    matchState = match,
                    settings = AppSettings(),
                    ballDetection = BallDetectionState(),
                    cameraConnected = false,
                    recordingStatus = RecordingStatus.IDLE,
                    latestHistoryMatch = null,
                    userProfile = sampleProfile(),
                    schedules = listOf(sampleSchedule()),
                    onCreateSchedule = { title, _, _, _, _, _, _, _, _, _ -> createdTitle = title },
                    onSelectScheduleAndGoLive = {},
                    onNavigate = { navigatedRoute = it },
                    onResumeMatch = {},
                    routes = DashboardRoutes("setup", "scoring", "preview", "overlay", "matches", "cam", "sys")
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("dashboard_screen").assertIsDisplayed()
        scrollLazyTo("dashboard_screen", "dashboard_schedule_card")
        composeRule.onNodeWithText("Blues vs Ramblers").assertIsDisplayed()

        composeRule.onNodeWithTag("dashboard_create_schedule_btn").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("schedule_title_input").assertIsDisplayed()
        composeRule.onNodeWithTag("confirm_create_schedule_btn").performClick()
        composeRule.waitForIdle()

        assertEquals("BLUES vs RAMBLERS", createdTitle)
        assertEquals("preview", navigatedRoute)
    }

    @Test
    fun setupMatchScreenSupportsFormatTossSwapAndInitialization() {
        var tossSwapped = false
        var initializedOvers = -1
        var wentToScoring = false

        composeRule.setContent {
            CricketLiveTheme {
                SetupMatchScreen(
                    squadConfig = sampleSquad(),
                    matchState = null,
                    onUpdateTeamName = { _, _ -> },
                    onUpdatePlayer = { _, _, _ -> },
                    onUpdatePlayerPhoto = { _, _ -> },
                    onSwapToss = { tossSwapped = true },
                    onInitializeMatch = { overs, _, _, _ -> initializedOvers = overs },
                    onGoToScoring = { wentToScoring = true }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("format_chip_-1").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("custom_overs_input").assertIsDisplayed()

        composeRule.onNodeWithTag("format_chip_10").performClick()
        scrollLazyTo("setup_match_screen", "swap_toss_button")
        composeRule.onNodeWithTag("swap_toss_button").performClick()
        scrollLazyTo("setup_match_screen", "initialize_match_button")
        composeRule.onNodeWithTag("initialize_match_button").performClick()
        composeRule.waitForIdle()

        assertTrue(tossSwapped)
        assertEquals(10, initializedOvers)
        assertTrue(wentToScoring)
    }

    @Test
    fun scoringScreenSupportsStagingConfirmWicketAndManualChase() {
        var stagedRun: Int? = null
        var confirmed = false
        var wicketConfirmed = false
        var manualTargetApplied = false

        composeRule.setContent {
            CricketLiveTheme {
                ScoringScreen(
                    matchState = sampleMatch(),
                    squadConfig = sampleSquad(),
                    overlayConfig = OverlayConfig(),
                    pendingScore = PendingScore(active = true, batRuns = 4),
                    undoCount = 2,
                    needsNewBowler = false,
                    needsNewBatterSlot = null,
                    matchEvent = null,
                    onStageRuns = { stagedRun = it },
                    onStageExtra = {},
                    onConfirmPending = { confirmed = true },
                    onClearPending = {},
                    onCommitWicket = { _, _, _, _ -> wicketConfirmed = true },
                    onSelectNewBatter = { _, _, _ -> },
                    onDismissNewBatterPicker = {},
                    onSelectBowler = { _, _ -> },
                    onDismissBowlerPicker = {},
                    onChangeActiveBatter = { _, _ -> },
                    onChangeActiveBowler = {},
                    onSwapStrike = {},
                    onUndo = {},
                    onSwapInnings = {},
                    onSetupManualTarget = { _, _, _, _, _, _ -> manualTargetApplied = true },
                    onSaveManual = {},
                    onResetAll = {},
                    onDismissMatchEvent = {},
                    onGoToSetup = {}
                )
            }
        }
        composeRule.waitForIdle()

        scrollLazyTo("scoring_screen", "pending_score_card")
        composeRule.onNodeWithTag("pending_confirm_correct_btn").performClick()
        composeRule.waitForIdle()
        assertTrue(confirmed)

        scrollLazyTo("scoring_screen", "scoring_pad_card")
        composeRule.onNodeWithTag("run_6").performClick()
        assertEquals(6, stagedRun)

        composeRule.onNodeWithTag("wicket_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("confirm_wicket_button").performClick()
        composeRule.waitForIdle()
        assertTrue(wicketConfirmed)

        scrollLazyTo("scoring_screen", "manual_target_card")
        composeRule.onNodeWithTag("toggle_manual_target_btn").performClick()
        composeRule.waitForIdle()
        scrollLazyTo("scoring_screen", "manual_target_card")
        composeRule.onNodeWithTag("apply_manual_target_btn").performClick()
        composeRule.waitForIdle()
        assertTrue(manualTargetApplied)
    }

    @Test
    fun livePreviewScreenPrismScheduleCreateStreamAndTrackingFlow() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val controller = CameraController(context, BallTrackerAnalyzer())
        var createdTitle: String? = null
        var trackingToggled = false
        var zoomToggled = false

        composeRule.setContent {
            CricketLiveTheme {
                LivePreviewScreen(
                    cameraController = controller,
                    cameraRuntime = CameraRuntimeUi(running = false, connected = false),
                    mjpegFrame = Bitmap.createBitmap(8, 8, Bitmap.Config.ARGB_8888),
                    ballDetection = BallDetectionState(),
                    settings = AppSettings(),
                    matchState = null,
                    squadConfig = sampleSquad(),
                    overlayConfig = OverlayConfig(),
                    latestCommentary = CommentaryEvent("1", "Four runs!", "four", 0L, 1),
                    activeAnnouncement = null,
                    recordingStatus = RecordingStatus.IDLE,
                    userProfile = sampleProfile(),
                    schedules = emptyList(),
                    broadcastUi = BroadcastSessionUi(),
                    onStartCamera = {},
                    onStopCamera = {},
                    onCameraXReady = { _, _ -> },
                    onCameraXError = {},
                    onToggleBallTracking = { trackingToggled = true },
                    onToggleAutoZoom = { zoomToggled = true },
                    onCycleZoomSpeed = {},
                    onSetPitchHome = {},
                    onReturnToPitchHome = {},
                    onToggleRecording = {},
                    onTogglePauseRecording = {},
                    onDismissAnnouncement = {},
                    onSelectScorecardTab = {},
                    onCloseScorecard = {},
                    onSelectSchedule = {},
                    onCreateSchedule = { title, _, _, _, _, _, _, _, _, _ -> createdTitle = title },
                    onStartStream = {},
                    onEndStream = {},
                    onDeleteSchedule = {},
                    onOpenChannelSettings = {},
                    onSwitchGoogleAccount = {}
                )
            }
        }
        composeRule.waitForIdle()

        scrollLazyTo("live_preview_screen", "prism_live_studio_card")
        composeRule.onNodeWithTag("prism_live_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("picker_new_schedule_btn").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("schedule_title_input").performTextInput("Blues vs Ramblers")
        composeRule.onNodeWithTag("schedule_platform_facebook").performScrollTo().performClick()
        composeRule.onNodeWithTag("confirm_create_schedule_btn").performClick()
        composeRule.waitForIdle()

        assertEquals("Blues vs Ramblers", createdTitle)

        scrollLazyTo("live_preview_screen", "preview_tracking_controls")
        composeRule.onNodeWithTag("toggle_ball_tracking_btn").performClick()
        composeRule.onNodeWithTag("toggle_auto_zoom_btn").performClick()
        assertTrue(trackingToggled)
        assertTrue(zoomToggled)

        controller.shutdown()
    }

    @Test
    fun livePreviewScreenStreamAndEndStreamButtonsTransition() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val controller = CameraController(context, BallTrackerAnalyzer())
        val sched = sampleSchedule(StreamStatus.LIVE)
        var endedClicked = false

        composeRule.setContent {
            CricketLiveTheme {
                LivePreviewScreen(
                    cameraController = controller,
                    cameraRuntime = CameraRuntimeUi(),
                    mjpegFrame = null,
                    ballDetection = BallDetectionState(),
                    settings = AppSettings(),
                    matchState = sampleMatch(),
                    squadConfig = sampleSquad(),
                    overlayConfig = OverlayConfig(),
                    latestCommentary = null,
                    activeAnnouncement = null,
                    recordingStatus = RecordingStatus.IDLE,
                    userProfile = sampleProfile(),
                    schedules = listOf(sched),
                    broadcastUi = BroadcastSessionUi(selectedScheduleId = sched.id, liveScheduleId = sched.id, elapsedSec = 65L),
                    onStartCamera = {},
                    onStopCamera = {},
                    onCameraXReady = { _, _ -> },
                    onCameraXError = {},
                    onToggleBallTracking = {},
                    onToggleAutoZoom = {},
                    onCycleZoomSpeed = {},
                    onSetPitchHome = {},
                    onReturnToPitchHome = {},
                    onToggleRecording = {},
                    onTogglePauseRecording = {},
                    onDismissAnnouncement = {},
                    onSelectScorecardTab = {},
                    onCloseScorecard = {},
                    onSelectSchedule = {},
                    onCreateSchedule = { _, _, _, _, _, _, _, _, _, _ -> },
                    onStartStream = {},
                    onEndStream = { endedClicked = true },
                    onDeleteSchedule = {},
                    onOpenChannelSettings = {},
                    onSwitchGoogleAccount = {}
                )
            }
        }
        composeRule.waitForIdle()

        scrollLazyTo("live_preview_screen", "prism_live_studio_card")
        composeRule.onNodeWithTag("prism_end_stream_btn").performClick()
        composeRule.waitForIdle()
        assertTrue(endedClicked)
        controller.shutdown()
    }

    @Test
    fun overlayScreenAndAnnouncementRainRenderCleanly() {
        var sentCustomMsg: String? = null
        var quickKind: String? = null
        var dismissed = false

        composeRule.setContent {
            var showAnnouncement by remember { mutableStateOf(true) }
            CricketLiveTheme {
                Box(modifier = Modifier.fillMaxSize()) {
                    OverlayScreen(
                        matchState = sampleMatch(),
                        squadConfig = sampleSquad(),
                        overlayConfig = OverlayConfig(showScoreBar = true, showScorecard = true, autoOverPopup = true),
                        settings = AppSettings(commentaryEnabled = true),
                        availableVoices = listOf("en-gb-x-gba-local"),
                        activeAnnouncement = null,
                        onSetScoreBar = {},
                        onSetScorecard = {},
                        onSetScorecardTab = {},
                        onToggleAutoOver = {},
                        onSetOverDuration = {},
                        onToggleEventOverlay = {},
                        onToggleCommentary = {},
                        onSelectVoice = {},
                        onPreviewVoice = {},
                        onRefreshVoices = {},
                        onSendQuickAnnouncement = { k, _ -> quickKind = k },
                        onSendCustomAnnouncement = { _, m, _, _ -> sentCustomMsg = m },
                        onDismissAnnouncement = {
                            dismissed = true
                            showAnnouncement = false
                        }
                    )
                    if (showAnnouncement) {
                        AnnouncementOverlay(
                            event = AnnouncementEvent("ann2", "🏆", "CENTURY!", "100 runs", AnnouncementStyle.GOLD, 5, true),
                            onDismiss = {
                                dismissed = true
                                showAnnouncement = false
                            }
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("announcement_overlay_card").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertTrue(dismissed)

        scrollLazyTo("overlay_screen", "overlay_announcements_card")
        composeRule.onNodeWithTag("ann_six").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals("six", quickKind)

        composeRule.onNodeWithTag("custom_ann_message").performScrollTo().performTextInput("Rain Delay")
        composeRule.onNodeWithTag("send_custom_ann_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals("Rain Delay", sentCustomMsg)
    }

    @Test
    fun matchesScreenOpensScorecardAndHandlesExportSafely() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val match = sampleMatch()
        val summary = SavedMatchSummary(
            id = "m_1",
            title = "Blues vs Ramblers",
            location = "Sydney",
            ground = "Oval",
            venue = "Oval, Sydney",
            savedAt = System.currentTimeMillis(),
            dateLabel = "Dec 9, 2026",
            batTeam = "BLUES",
            bowlTeam = "RAMBLERS",
            score = "120/3",
            overs = "14.2",
            maxOvers = 20,
            innings = 1,
            target = 0,
            fullState = match
        )
        var exportedFormat: String? = null

        composeRule.setContent {
            CricketLiveTheme {
                MatchesScreen(
                    matchHistory = listOf(summary),
                    recordings = listOf(LocalRecordingFile("test_clip.mp4", File(context.filesDir, "recordings/test_clip.mp4").absolutePath, 2048L, System.currentTimeMillis())),
                    onResumeMatch = {},
                    onDeleteMatch = {},
                    onCreateExportFile = { _, fmt ->
                        exportedFormat = fmt
                        File(context.cacheDir, "exports/test.$fmt").apply {
                            parentFile?.mkdirs()
                            writeText("test")
                        }
                    },
                    onRefreshRecordings = {},
                    onDeleteRecording = {},
                    onGoToScoring = {}
                )
            }
        }
        composeRule.waitForIdle()

        scrollLazyTo("matches_screen", "saved_matches_card")
        composeRule.onNodeWithTag("view_scorecard_m_1").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("export_csv_btn").performClick()
        composeRule.waitForIdle()
        assertEquals("csv", exportedFormat)
    }

    @Test
    fun cameraStreamingSettingsSyncsChannelsAndKeys() {
        var syncedYtTitle: String? = null
        var syncedFbPage: String? = null

        composeRule.setContent {
            CricketLiveTheme {
                CameraStreamingSettingsScreen(
                    settings = AppSettings(),
                    userProfile = sampleProfile(),
                    onSaveSettings = {},
                    onSyncChannelProfile = { yt, _, fb, _, _ ->
                        syncedYtTitle = yt
                        syncedFbPage = fb
                    },
                    onSwitchGoogleAccount = {},
                    onTestNetworkSource = { _, cb -> cb("OK") },
                    onDetectCameras = { cb -> cb(listOf("Rear Camera")) }
                )
            }
        }
        composeRule.waitForIdle()

        scrollLazyTo("camera_streaming_screen", "save_camera_settings_btn")
        composeRule.onNodeWithTag("save_camera_settings_btn").performClick()
        composeRule.waitForIdle()
        assertEquals("Ganesh Cricket TV", syncedYtTitle)
        assertEquals("Blues Official Page", syncedFbPage)
    }

    @Test
    fun systemSettingsFactoryResetRequiresExactPhrase() {
        var factoryResetTriggered = false

        composeRule.setContent {
            CricketLiveTheme {
                SystemSettingsScreen(
                    metrics = SystemMetricsUi("2.9.5", 42, 31.5f, "192.168.1.10"),
                    onRefreshMetrics = {},
                    onClearMatchData = {},
                    onFactoryReset = { factoryResetTriggered = true }
                )
            }
        }
        composeRule.waitForIdle()

        scrollLazyTo("system_settings_screen", "system_reset_card")
        composeRule.onNodeWithTag("open_factory_reset_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("confirm_factory_reset_btn").assertIsNotEnabled()
        composeRule.onNodeWithTag("factory_reset_phrase_input").performTextInput("FACTORY RESET")
        composeRule.onNodeWithTag("confirm_factory_reset_btn").assertIsEnabled().performClick()
        composeRule.waitForIdle()
        assertTrue(factoryResetTriggered)
    }
}
