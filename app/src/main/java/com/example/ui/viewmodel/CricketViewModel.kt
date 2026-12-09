package com.example.ui.viewmodel

import android.app.ActivityManager
import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.net.ConnectivityManager
import android.net.LinkProperties
import android.os.BatteryManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.CricketLiveApp
import com.example.camera.BallTrackerAnalyzer
import com.example.camera.CameraController
import com.example.camera.MjpegStreamClient
import com.example.domain.engine.CommentaryGenerator
import com.example.domain.engine.CricketScoringEngine
import com.example.domain.engine.MatchEvent
import com.example.domain.model.AnnouncementEvent
import com.example.domain.model.AnnouncementStyle
import com.example.domain.model.AppSettings
import com.example.domain.model.BallDetectionState
import com.example.domain.model.CameraSourceType
import com.example.domain.model.CommentaryEvent
import com.example.domain.model.DismissalType
import com.example.domain.model.ExtraType
import com.example.domain.model.LocalRecordingFile
import com.example.domain.model.MatchJsonCodec
import com.example.domain.model.MatchState
import com.example.domain.model.OverlayConfig
import com.example.domain.model.PendingScore
import com.example.domain.model.RecordingStatus
import com.example.domain.model.SavedMatchSummary
import com.example.domain.model.SquadConfig
import com.example.domain.model.ZoomSpeedMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.net.Inet4Address
import java.util.UUID

data class SystemMetricsUi(
    val appVersion: String = BuildConfig.VERSION_NAME,
    val memoryPercent: Int = 0,
    val batteryTempC: Float = 0f,
    val deviceIp: String = "127.0.0.1"
)

data class CameraRuntimeUi(
    val running: Boolean = false,
    val connected: Boolean = false,
    val statusLabel: String = "STOPPED",
    val resolutionLabel: String = "—",
    val error: String? = null,
    val autoZoomEnabled: Boolean = false,
    val zoomMultiplier: Float = 1.0f
)

class CricketViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as CricketLiveApp
    private val matchRepo = app.matchRepository
    private val settingsRepo = app.settingsRepository
    private val speaker = app.commentarySpeaker
    private val commentaryGen = CommentaryGenerator()

    val analyzer = BallTrackerAnalyzer()
    val cameraController = CameraController(application, analyzer)
    private val mjpegClient: MjpegStreamClient by lazy { MjpegStreamClient() }

    val settings: StateFlow<AppSettings> = settingsRepo.appSettings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())

    val overlayConfig: StateFlow<OverlayConfig> = settingsRepo.overlayConfig
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), OverlayConfig())

    val matchHistory: StateFlow<List<SavedMatchSummary>> = matchRepo.matchHistoryFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val ballDetection: StateFlow<BallDetectionState> = analyzer.detectionState
    val availableTtsVoices: StateFlow<List<String>> = speaker.availableVoices

    private val _matchState = MutableStateFlow<MatchState?>(null)
    val matchState: StateFlow<MatchState?> = _matchState.asStateFlow()

    private val _undoStack = MutableStateFlow<List<MatchState>>(emptyList())
    val undoStack: StateFlow<List<MatchState>> = _undoStack.asStateFlow()

    private val _squadConfig = MutableStateFlow(SquadConfig())
    val squadConfig: StateFlow<SquadConfig> = _squadConfig.asStateFlow()

    private val _currentHistoryId = MutableStateFlow<String?>(null)

    private val _pendingScore = MutableStateFlow(PendingScore())
    val pendingScore: StateFlow<PendingScore> = _pendingScore.asStateFlow()

    private val _latestCommentary = MutableStateFlow<CommentaryEvent?>(null)
    val latestCommentary: StateFlow<CommentaryEvent?> = _latestCommentary.asStateFlow()

    private val _activeAnnouncement = MutableStateFlow<AnnouncementEvent?>(null)
    val activeAnnouncement: StateFlow<AnnouncementEvent?> = _activeAnnouncement.asStateFlow()

    private val _matchEvent = MutableStateFlow<MatchEvent?>(null)
    val matchEvent: StateFlow<MatchEvent?> = _matchEvent.asStateFlow()

    private val _needsNewBowler = MutableStateFlow(false)
    val needsNewBowler: StateFlow<Boolean> = _needsNewBowler.asStateFlow()

    private val _needsNewBatterSlot = MutableStateFlow<Int?>(null)
    val needsNewBatterSlot: StateFlow<Int?> = _needsNewBatterSlot.asStateFlow()

    private val _recordings = MutableStateFlow<List<LocalRecordingFile>>(emptyList())
    val recordings: StateFlow<List<LocalRecordingFile>> = _recordings.asStateFlow()

    private val _recordingStatus = MutableStateFlow(RecordingStatus.IDLE)
    val recordingStatus: StateFlow<RecordingStatus> = _recordingStatus.asStateFlow()

    private val _cameraRuntime = MutableStateFlow(CameraRuntimeUi())
    val cameraRuntime: StateFlow<CameraRuntimeUi> = _cameraRuntime.asStateFlow()

    private val _mjpegFrame = MutableStateFlow<Bitmap?>(null)
    val mjpegFrame: StateFlow<Bitmap?> = _mjpegFrame.asStateFlow()

    private val _systemMetrics = MutableStateFlow(SystemMetricsUi())
    val systemMetrics: StateFlow<SystemMetricsUi> = _systemMetrics.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private var lastCompletedOverNotified = -1
    private var inn1EndFired = false
    private var winFired = false
    private var mjpegJob: Job? = null
    private var announcementJob: Job? = null
    private var overPopupJob: Job? = null

    init {
        viewModelScope.launch {
            val bundle = matchRepo.liveMatchFlow.first()
            _matchState.value = bundle.matchState
            _undoStack.value = bundle.undoStack
            _squadConfig.value = bundle.squadConfig
            _currentHistoryId.value = bundle.currentHistoryId
            bundle.matchState?.let { lastCompletedOverNotified = it.balls / 6 }
        }
        viewModelScope.launch {
            settingsRepo.appSettings.collectLatest { s ->
                analyzer.minConfidence = s.minTrackConfidence
                analyzer.maxFps = s.aiMaxFps
            }
        }
        viewModelScope.launch(Dispatchers.IO) {
            refreshRecordings()
            refreshSystemMetrics()
        }
        viewModelScope.launch {
            delay(400)
            speaker.ensureInitialized()
        }
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    private fun showToast(msg: String) {
        _toastMessage.value = msg
    }

    // ── Squad & Match Setup ──────────────────────────────────────────

    fun updateSquadTeamName(isTeamA: Boolean, name: String) {
        val cur = _squadConfig.value
        _squadConfig.value = if (isTeamA) cur.copy(teamAName = name) else cur.copy(teamBName = name)
        persistLive()
    }

    fun updateSquadPlayer(isTeamA: Boolean, index: Int, name: String) {
        val cur = _squadConfig.value
        if (isTeamA) {
            val list = cur.playersA.toMutableList()
            if (index in list.indices) list[index] = name
            _squadConfig.value = cur.copy(playersA = list)
        } else {
            val list = cur.playersB.toMutableList()
            if (index in list.indices) list[index] = name
            _squadConfig.value = cur.copy(playersB = list)
        }
        persistLive()
    }

    fun updatePlayerPhoto(playerName: String, uriString: String) {
        if (playerName.isBlank()) return
        val cur = _squadConfig.value
        val key = playerName.trim().replace(Regex("[^a-zA-Z0-9]"), "_")
        val updated = cur.playerPhotos.toMutableMap().apply { put(key, uriString) }
        _squadConfig.value = cur.copy(playerPhotos = updated)
        persistLive()
    }

    fun swapTossTeams() {
        val cur = _squadConfig.value
        _squadConfig.value = cur.copy(
            teamAName = cur.teamBName,
            teamBName = cur.teamAName,
            playersA = cur.playersB,
            playersB = cur.playersA
        )
        persistLive()
    }

    fun initializeMatch(maxOvers: Int, matchTitle: String, location: String, ground: String) {
        val sq = _squadConfig.value
        val cleanA = sq.playersA.map { it.trim() }.filter { it.isNotEmpty() }
        val cleanB = sq.playersB.map { it.trim() }.filter { it.isNotEmpty() }
        if (cleanA.isEmpty() || cleanB.isEmpty()) {
            showToast("Enter at least one player in each squad")
            return
        }
        val state = CricketScoringEngine.initializeMatch(
            teamAName = sq.teamAName,
            teamBName = sq.teamBName,
            squadA = cleanA,
            squadB = cleanB,
            maxOvers = maxOvers,
            matchTitle = matchTitle,
            location = location,
            ground = ground
        )
        commentaryGen.resetContext()
        lastCompletedOverNotified = 0
        inn1EndFired = false
        winFired = false
        _pendingScore.value = PendingScore()
        _undoStack.value = emptyList()
        _currentHistoryId.value = null
        _matchEvent.value = null
        _matchState.value = state

        viewModelScope.launch {
            settingsRepo.updateOverlayConfig { it.copy(showScoreBar = true, showScorecard = true) }
            val savedId = matchRepo.saveToHistory(state, null)
            _currentHistoryId.value = savedId
            persistLiveImmediate()
        }
        showToast("Match initialized — scoring is live")
    }

    // ── Pending Score & Scoring Actions ──────────────────────────────

    fun stageRuns(runs: Int) {
        if (_matchState.value == null) {
            showToast("Initialize a match in Setup Match first")
            return
        }
        val cur = _pendingScore.value
        _pendingScore.value = if (!cur.active) {
            PendingScore(active = true, batRuns = runs, extraType = null)
        } else {
            cur.copy(batRuns = cur.batRuns + runs)
        }
    }

    fun stageExtra(extra: ExtraType) {
        if (_matchState.value == null) {
            showToast("Initialize a match in Setup Match first")
            return
        }
        val cur = _pendingScore.value
        _pendingScore.value = if (cur.active) {
            cur.copy(extraType = extra)
        } else {
            PendingScore(active = true, batRuns = 0, extraType = extra)
        }
    }

    fun clearPendingScore() {
        _pendingScore.value = PendingScore()
    }

    fun confirmPendingScore() {
        val pending = _pendingScore.value
        val curState = _matchState.value ?: return
        if (!pending.active) return
        _pendingScore.value = PendingScore()

        val prevStrikerName = curState.strikerName
        val prevStrikerRuns = curState.strikerRuns
        val nextState = CricketScoringEngine.commitBall(curState, pending)
        val newUndo = (_undoStack.value + curState).takeLast(40)
        _undoStack.value = newUndo
        _matchState.value = nextState

        val eventKey = when (pending.extraType) {
            ExtraType.WD, ExtraType.WD_BY, ExtraType.WD_LB -> "wide"
            ExtraType.NB, ExtraType.NB_BY, ExtraType.NB_LB -> "noball"
            ExtraType.BY -> "bye"
            ExtraType.LB -> "legbye"
            null -> when (pending.totalRuns) {
                6 -> "six"
                4 -> "four"
                0 -> "dot"
                else -> "run"
            }
        }
        handlePostBallEffects(
            state = nextState,
            commEvent = eventKey,
            runsScored = pending.totalRuns,
            isNoBall = pending.extraType == ExtraType.NB || pending.extraType == ExtraType.NB_BY || pending.extraType == ExtraType.NB_LB,
            actorBatterName = prevStrikerName,
            prevBatterRuns = prevStrikerRuns
        )
    }

    fun commitWicket(
        dismissalType: DismissalType,
        fielderName: String,
        runsOnBall: Int,
        creditBowler: Boolean
    ) {
        val curState = _matchState.value ?: return
        _pendingScore.value = PendingScore()
        val dismissedSlot = curState.strikerSlot
        val prevStrikerName = curState.strikerName
        val prevStrikerRuns = curState.strikerRuns
        val nextState = CricketScoringEngine.commitWicket(
            curState,
            dismissalType,
            fielderName,
            runsOnBall,
            creditBowler
        )
        _undoStack.value = (_undoStack.value + curState).takeLast(40)
        _matchState.value = nextState

        handlePostBallEffects(
            state = nextState,
            commEvent = "wicket",
            runsScored = runsOnBall,
            isNoBall = false,
            actorBatterName = prevStrikerName,
            prevBatterRuns = prevStrikerRuns
        )
        if (nextState.wkts < 10) {
            val hasAvailable = nextState.batRows.any { !it.out && it.name != nextState.p1n && it.name != nextState.p2n }
            if (hasAvailable) {
                _needsNewBatterSlot.value = dismissedSlot
            }
        }
    }

    fun selectNewBatter(name: String, slot: Int, markRetiredHurt: Boolean) {
        val cur = _matchState.value ?: return
        _matchState.value = CricketScoringEngine.selectNewBatter(cur, name, slot, markRetiredHurt)
        _needsNewBatterSlot.value = null
        persistLive()
    }

    fun dismissNewBatterPicker() {
        _needsNewBatterSlot.value = null
    }

    fun selectBowler(name: String, midOver: Boolean) {
        val cur = _matchState.value ?: return
        _matchState.value = CricketScoringEngine.selectBowler(cur, name, midOver)
        _needsNewBowler.value = false
        persistLive()
    }

    fun dismissBowlerPicker() {
        _needsNewBowler.value = false
    }

    fun changeActiveBatter(slot: Int, name: String) {
        val cur = _matchState.value ?: return
        _matchState.value = CricketScoringEngine.selectNewBatter(cur, name, slot, markCurrentRetiredHurt = false)
        persistLive()
    }

    fun changeActiveBowler(name: String) {
        val cur = _matchState.value ?: return
        _matchState.value = CricketScoringEngine.selectBowler(cur, name, midOver = true)
        persistLive()
    }

    fun swapStrike() {
        val cur = _matchState.value ?: return
        _matchState.value = cur.copy(strikerSlot = if (cur.strikerSlot == 1) 2 else 1)
        persistLive()
    }

    fun undoLastBall() {
        val stack = _undoStack.value
        if (stack.isEmpty()) return
        val restored = stack.last()
        _undoStack.value = stack.dropLast(1)
        _matchState.value = restored
        lastCompletedOverNotified = restored.balls / 6
        persistLive()
        showToast("Last ball undone")
    }

    fun swapInnings() {
        val cur = _matchState.value ?: return
        val sq = _squadConfig.value
        val next = CricketScoringEngine.swapInnings(cur, sq.playersA, sq.playersB)
        commentaryGen.resetContext()
        lastCompletedOverNotified = 0
        inn1EndFired = false
        winFired = false
        _pendingScore.value = PendingScore()
        _undoStack.value = emptyList()
        _matchEvent.value = null
        _matchState.value = next
        persistLive()
        showToast("2nd Innings started! Target: ${next.target}")
    }

    fun setupManualTarget(
        opponentTeam: String,
        yourTeam: String,
        oppRuns: Int,
        oppWkts: Int,
        oppOvers: String,
        maxOvers: Int
    ) {
        val sq = _squadConfig.value
        val cleanA = sq.playersA.map { it.trim() }.filter { it.isNotEmpty() }
        val cleanB = sq.playersB.map { it.trim() }.filter { it.isNotEmpty() }
        if (cleanA.isEmpty() || cleanB.isEmpty()) {
            showToast("Fill Squad A & Squad B in Setup Match first")
            return
        }
        val state = CricketScoringEngine.setupManualTarget(
            opponentTeam, yourTeam, oppRuns, oppWkts, oppOvers, maxOvers, cleanA, cleanB,
            _matchState.value?.location ?: "", _matchState.value?.ground ?: ""
        )
        commentaryGen.resetContext()
        lastCompletedOverNotified = 0
        inn1EndFired = false
        winFired = false
        _pendingScore.value = PendingScore()
        _undoStack.value = emptyList()
        _currentHistoryId.value = null
        _matchEvent.value = null
        _matchState.value = state
        viewModelScope.launch {
            settingsRepo.updateOverlayConfig { it.copy(showScoreBar = true, showScorecard = true) }
            _currentHistoryId.value = matchRepo.saveToHistory(state, null)
            persistLiveImmediate()
        }
        showToast("2nd Innings target set: ${state.target}")
    }

    fun dismissMatchEvent() {
        _matchEvent.value = null
    }

    fun resetAllMatchData() {
        _matchState.value = null
        _undoStack.value = emptyList()
        _pendingScore.value = PendingScore()
        _currentHistoryId.value = null
        _matchEvent.value = null
        lastCompletedOverNotified = -1
        inn1EndFired = false
        winFired = false
        commentaryGen.resetContext()
        viewModelScope.launch {
            matchRepo.saveLiveState(null, emptyList(), _squadConfig.value, null)
            settingsRepo.updateOverlayConfig { OverlayConfig() }
        }
        showToast("Match data cleared")
    }

    private fun handlePostBallEffects(
        state: MatchState,
        commEvent: String,
        runsScored: Int,
        isNoBall: Boolean,
        actorBatterName: String = state.strikerName,
        prevBatterRuns: Int = state.strikerRuns
    ) {
        val ovCfg = overlayConfig.value
        val appCfg = settings.value

        val newBatterRow = state.batRows.firstOrNull { it.name == actorBatterName }
        val newBatterRuns = newBatterRow?.runs ?: when (actorBatterName) {
            state.p1n -> state.p1r
            state.p2n -> state.p2r
            else -> prevBatterRuns
        }
        val reachedCentury = prevBatterRuns < 100 && newBatterRuns >= 100
        val reachedFifty = !reachedCentury && prevBatterRuns < 50 && newBatterRuns >= 50

        // Trigger auto event overlays (Wicket / Milestone 100 / Milestone 50 / Six / Four)
        when {
            commEvent == "wicket" && ovCfg.autoWicketOverlay -> {
                triggerAnnouncement(
                    AnnouncementEvent(
                        id = UUID.randomUUID().toString(),
                        emoji = "💥",
                        title = "${state.bwn} — WICKET!",
                        subtitle = "${state.runs}/${state.wkts} (${state.oversDisplay} ov)",
                        style = AnnouncementStyle.RED,
                        durationSec = 5,
                        rain = true,
                        sentAt = System.currentTimeMillis()
                    )
                )
            }
            reachedCentury -> {
                triggerAnnouncement(
                    AnnouncementEvent(
                        id = UUID.randomUUID().toString(),
                        emoji = "👑",
                        title = "$actorBatterName — CENTURY!",
                        subtitle = "$newBatterRuns runs off ${newBatterRow?.balls ?: 0} balls!",
                        style = AnnouncementStyle.GOLD,
                        durationSec = 8,
                        rain = true,
                        sentAt = System.currentTimeMillis()
                    )
                )
            }
            reachedFifty -> {
                triggerAnnouncement(
                    AnnouncementEvent(
                        id = UUID.randomUUID().toString(),
                        emoji = "🌟",
                        title = "$actorBatterName — HALF CENTURY!",
                        subtitle = "$newBatterRuns runs off ${newBatterRow?.balls ?: 0} balls!",
                        style = AnnouncementStyle.GOLD,
                        durationSec = 7,
                        rain = true,
                        sentAt = System.currentTimeMillis()
                    )
                )
            }
            commEvent == "six" && ovCfg.autoSixOverlay -> {
                triggerAnnouncement(
                    AnnouncementEvent(
                        id = UUID.randomUUID().toString(),
                        emoji = "🚀",
                        title = "$actorBatterName — MAXIMUM!",
                        subtitle = "6 runs over the rope!",
                        style = AnnouncementStyle.PURPLE,
                        durationSec = 5,
                        rain = true,
                        sentAt = System.currentTimeMillis()
                    )
                )
            }
            commEvent == "four" && ovCfg.autoFourOverlay -> {
                triggerAnnouncement(
                    AnnouncementEvent(
                        id = UUID.randomUUID().toString(),
                        emoji = "🔥",
                        title = "$actorBatterName — BOUNDARY!",
                        subtitle = "4 runs to the fence!",
                        style = AnnouncementStyle.BLUE,
                        durationSec = 4,
                        rain = true,
                        sentAt = System.currentTimeMillis()
                    )
                )
            }
        }

        // End of over handling
        val completedOvers = state.balls / 6
        val innDone = state.isInningsComplete || state.isMatchFinished
        if (completedOvers > lastCompletedOverNotified && state.balls % 6 == 0 && state.balls > 0) {
            lastCompletedOverNotified = completedOvers
            if (!innDone) {
                _needsNewBowler.value = true
            }
            if (ovCfg.autoOverPopup) {
                overPopupJob?.cancel()
                overPopupJob = viewModelScope.launch {
                    settingsRepo.updateOverlayConfig { it.copy(showScorecard = true) }
                    delay(ovCfg.overPopupDurationSec * 1000L)
                    settingsRepo.updateOverlayConfig { it.copy(showScorecard = false) }
                }
            }
            viewModelScope.launch {
                _currentHistoryId.value = matchRepo.saveToHistory(state, _currentHistoryId.value)
            }
        }

        // Evaluate 1st innings end or 2nd innings win/tie
        when (val evt = CricketScoringEngine.evaluateMatchEvent(state)) {
            is MatchEvent.FirstInningsComplete -> {
                if (!inn1EndFired) {
                    inn1EndFired = true
                    _matchEvent.value = evt
                    triggerAnnouncement(
                        AnnouncementEvent(
                            id = UUID.randomUUID().toString(),
                            emoji = "🏏",
                            title = "END OF 1ST INNINGS",
                            subtitle = evt.summary,
                            style = AnnouncementStyle.CUSTOM,
                            durationSec = 10,
                            rain = false,
                            sentAt = System.currentTimeMillis()
                        )
                    )
                }
            }
            is MatchEvent.MatchWon -> {
                if (!winFired) {
                    winFired = true
                    _matchEvent.value = evt
                    triggerAnnouncement(
                        AnnouncementEvent(
                            id = UUID.randomUUID().toString(),
                            emoji = if (evt.isTie) "🤝" else "🏆",
                            title = evt.title,
                            subtitle = evt.subtitle,
                            style = if (evt.isTie) AnnouncementStyle.TIE else AnnouncementStyle.WIN,
                            durationSec = 14,
                            rain = true,
                            sentAt = System.currentTimeMillis()
                        )
                    )
                    viewModelScope.launch {
                        _currentHistoryId.value = matchRepo.saveToHistory(state, _currentHistoryId.value)
                    }
                }
            }
            null -> Unit
        }

        // Ball-by-ball commentary + TTS (including milestone callout if reached)
        if (appCfg.commentaryEnabled) {
            val milestoneEvent = when {
                reachedCentury -> "century"
                reachedFifty -> "fifty"
                else -> null
            }
            val effectiveCommEvent = milestoneEvent ?: commEvent
            val commState = if (milestoneEvent != null) {
                val actorSlot = when (actorBatterName) {
                    state.p1n -> 1
                    state.p2n -> 2
                    else -> state.strikerSlot
                }
                state.copy(strikerSlot = actorSlot)
            } else state
            val line = commentaryGen.generateForBall(commState, effectiveCommEvent, runsScored)
            _latestCommentary.value = line
            speaker.speak(line.text, appCfg.commentaryVoiceName)
            if (isNoBall) {
                viewModelScope.launch {
                    delay(1800)
                    val fhLine = commentaryGen.generateForBall(state, "freehit", runsScored)
                    _latestCommentary.value = fhLine
                    speaker.speak(fhLine.text, appCfg.commentaryVoiceName)
                }
            }
        }

        persistLive()
    }

    // ── Overlay, Announcements & Commentary Controls ─────────────────

    fun setScoreBarVisible(visible: Boolean) {
        viewModelScope.launch {
            settingsRepo.updateOverlayConfig { it.copy(showScoreBar = visible) }
        }
    }

    fun setScorecardVisible(visible: Boolean) {
        viewModelScope.launch {
            settingsRepo.updateOverlayConfig { it.copy(showScorecard = visible) }
        }
    }

    fun setScorecardTab(tab: Int) {
        viewModelScope.launch {
            settingsRepo.updateOverlayConfig { it.copy(scorecardTab = tab) }
        }
    }

    fun toggleAutoOverPopup() {
        viewModelScope.launch {
            settingsRepo.updateOverlayConfig { it.copy(autoOverPopup = !it.autoOverPopup) }
        }
    }

    fun setOverPopupDuration(seconds: Int) {
        viewModelScope.launch {
            settingsRepo.updateOverlayConfig { it.copy(overPopupDurationSec = seconds) }
        }
    }

    fun toggleEventOverlay(type: String) {
        viewModelScope.launch {
            settingsRepo.updateOverlayConfig {
                when (type) {
                    "wicket" -> it.copy(autoWicketOverlay = !it.autoWicketOverlay)
                    "six" -> it.copy(autoSixOverlay = !it.autoSixOverlay)
                    else -> it.copy(autoFourOverlay = !it.autoFourOverlay)
                }
            }
        }
    }

    fun sendQuickAnnouncement(kind: String, rain: Boolean) {
        val state = _matchState.value
        val striker = state?.strikerName?.ifBlank { "Batter" } ?: "Batter"
        val bowler = state?.bwn?.ifBlank { "Bowler" } ?: "Bowler"
        val ann = when (kind) {
            "century" -> AnnouncementEvent(UUID.randomUUID().toString(), "🏆", "$striker — CENTURY!", "100 runs off the bat!", AnnouncementStyle.GOLD, 12, rain, System.currentTimeMillis())
            "fifty" -> AnnouncementEvent(UUID.randomUUID().toString(), "⭐", "$striker — HALF CENTURY!", "50 runs milestone!", AnnouncementStyle.GOLD, 10, rain, System.currentTimeMillis())
            "hattrick" -> AnnouncementEvent(UUID.randomUUID().toString(), "🎩", "$bowler — HAT TRICK!", "Three in three!", AnnouncementStyle.GOLD, 12, rain, System.currentTimeMillis())
            "wicket" -> AnnouncementEvent(UUID.randomUUID().toString(), "💥", "$bowler — WICKET!", "A big breakthrough!", AnnouncementStyle.RED, 8, rain, System.currentTimeMillis())
            "six" -> AnnouncementEvent(UUID.randomUUID().toString(), "🚀", "$striker — MAXIMUM!", "Six over the boundary!", AnnouncementStyle.PURPLE, 8, rain, System.currentTimeMillis())
            else -> AnnouncementEvent(UUID.randomUUID().toString(), "🔥", "$striker — BOUNDARY!", "Four to the fence!", AnnouncementStyle.BLUE, 8, rain, System.currentTimeMillis())
        }
        triggerAnnouncement(ann)
    }

    fun sendCustomAnnouncement(emoji: String, message: String, durationSec: Int, rain: Boolean) {
        if (message.isBlank()) return
        triggerAnnouncement(
            AnnouncementEvent(
                id = UUID.randomUUID().toString(),
                emoji = emoji.ifBlank { "📣" },
                title = message.trim(),
                subtitle = "",
                style = AnnouncementStyle.CUSTOM,
                durationSec = durationSec,
                rain = rain,
                sentAt = System.currentTimeMillis()
            )
        )
    }

    private fun triggerAnnouncement(event: AnnouncementEvent) {
        announcementJob?.cancel()
        _activeAnnouncement.value = event
        announcementJob = viewModelScope.launch {
            delay(event.durationSec * 1000L)
            _activeAnnouncement.value = null
        }
    }

    fun dismissAnnouncement() {
        announcementJob?.cancel()
        _activeAnnouncement.value = null
    }

    fun toggleCommentaryEnabled() {
        viewModelScope.launch {
            val cur = settings.value
            settingsRepo.saveSettings(cur.copy(commentaryEnabled = !cur.commentaryEnabled))
        }
    }

    fun setCommentaryVoice(voiceName: String) {
        viewModelScope.launch {
            val cur = settings.value
            settingsRepo.saveSettings(cur.copy(commentaryVoiceName = voiceName))
        }
    }

    fun previewCommentaryVoice() {
        speaker.preview(settings.value.commentaryVoiceName)
    }

    fun refreshTtsVoices() {
        speaker.refreshVoices()
    }

    // ── Camera, Ball Tracking, MJPEG & Recording ─────────────────────

    fun startCamera() {
        val cfg = settings.value
        if (cfg.cameraSourceType == CameraSourceType.NETWORK_MJPEG || cfg.cameraSourceType == CameraSourceType.LOCAL_LOOPBACK) {
            startMjpegStream(cfg.streamUrl)
        } else {
            _cameraRuntime.value = _cameraRuntime.value.copy(
                running = true,
                connected = false,
                statusLabel = "STARTING",
                error = null
            )
        }
    }

    fun onCameraXReady(width: Int, height: Int) {
        _cameraRuntime.value = _cameraRuntime.value.copy(
            running = true,
            connected = true,
            statusLabel = "CONNECTED",
            resolutionLabel = "${width}×${height}",
            error = null
        )
    }

    fun onCameraXError(msg: String) {
        _cameraRuntime.value = _cameraRuntime.value.copy(
            running = false,
            connected = false,
            statusLabel = "ERROR",
            error = msg
        )
    }

    fun stopCamera() {
        mjpegJob?.cancel()
        mjpegJob = null
        _mjpegFrame.value = null
        cameraController.unbind()
        analyzer.setTrackingActive(false)
        _cameraRuntime.value = _cameraRuntime.value.copy(
            running = false,
            connected = false,
            statusLabel = "STOPPED",
            autoZoomEnabled = false,
            zoomMultiplier = 1.0f
        )
    }

    private fun startMjpegStream(url: String) {
        mjpegJob?.cancel()
        _cameraRuntime.value = _cameraRuntime.value.copy(
            running = true,
            connected = false,
            statusLabel = "CONNECTING",
            error = null
        )
        mjpegJob = viewModelScope.launch {
            try {
                mjpegClient.streamFrames(url).collect { bmp ->
                    _mjpegFrame.value = bmp
                    _cameraRuntime.value = _cameraRuntime.value.copy(
                        running = true,
                        connected = true,
                        statusLabel = "CONNECTED",
                        resolutionLabel = "${bmp.width}×${bmp.height}",
                        error = null
                    )
                    if (analyzer.trackingEnabled) {
                        analyzer.analyzeBitmap(bmp)
                    }
                }
            } catch (e: Exception) {
                _cameraRuntime.value = _cameraRuntime.value.copy(
                    running = false,
                    connected = false,
                    statusLabel = "ERROR",
                    error = e.message ?: "Stream disconnected"
                )
            }
        }
    }

    fun toggleBallTracking() {
        if (!_cameraRuntime.value.running) {
            showToast("Start Camera first")
            return
        }
        val next = !analyzer.trackingEnabled
        analyzer.setTrackingActive(next)
        if (!next) {
            _cameraRuntime.value = _cameraRuntime.value.copy(autoZoomEnabled = false, zoomMultiplier = 1.0f)
        }
    }

    fun toggleAutoZoom() {
        val next = !_cameraRuntime.value.autoZoomEnabled
        if (next && !analyzer.trackingEnabled && _cameraRuntime.value.running) {
            analyzer.setTrackingActive(true)
        }
        _cameraRuntime.value = _cameraRuntime.value.copy(
            autoZoomEnabled = next,
            zoomMultiplier = if (next) _cameraRuntime.value.zoomMultiplier else 1.0f
        )
    }

    fun cycleZoomSpeed() {
        val modes = ZoomSpeedMode.entries
        val cur = settings.value.zoomSpeed
        val next = modes[(modes.indexOf(cur) + 1) % modes.size]
        viewModelScope.launch {
            settingsRepo.saveSettings(settings.value.copy(zoomSpeed = next))
        }
    }

    fun setPitchHome() {
        analyzer.resetPitchHome()
        showToast("Pitch Home centered")
    }

    fun returnToPitchHome() {
        analyzer.resetPitchHome()
        _cameraRuntime.value = _cameraRuntime.value.copy(zoomMultiplier = 1.0f)
        showToast("Returned to Pitch Home")
    }

    fun toggleRecording(hasAudioPermission: Boolean) {
        when (_recordingStatus.value) {
            RecordingStatus.RECORDING, RecordingStatus.PAUSED -> {
                cameraController.stopRecording {
                    _recordingStatus.value = RecordingStatus.STOPPING
                }
            }
            RecordingStatus.IDLE, RecordingStatus.ERROR -> {
                if (!_cameraRuntime.value.running ||
                    (settings.value.cameraSourceType != CameraSourceType.DEVICE_REAR &&
                        settings.value.cameraSourceType != CameraSourceType.DEVICE_FRONT)
                ) {
                    showToast("Start Phone Camera in Live Preview to record MP4")
                    return
                }
                val title = _matchState.value?.matchTitle ?: "Cricket_Match"
                val outFile = matchRepo.createRecordingFile(title)
                cameraController.startRecording(outFile, hasAudioPermission) { status, msg ->
                    _recordingStatus.value = status
                    if (msg != null) showToast(msg)
                    if (status == RecordingStatus.IDLE) refreshRecordings()
                }
            }
            else -> Unit
        }
    }

    fun togglePauseRecording() {
        when (_recordingStatus.value) {
            RecordingStatus.RECORDING -> cameraController.pauseRecording()
            RecordingStatus.PAUSED -> cameraController.resumeRecording()
            else -> Unit
        }
    }

    // ── Saved Matches & Local Recordings ─────────────────────────────

    fun saveCurrentMatchManual() {
        val cur = _matchState.value ?: run {
            showToast("No active match to save")
            return
        }
        viewModelScope.launch {
            _currentHistoryId.value = matchRepo.saveToHistory(cur, _currentHistoryId.value)
            showToast("Saved: ${cur.matchTitle}")
        }
    }

    fun resumeSavedMatch(summary: SavedMatchSummary) {
        _matchState.value = summary.fullState
        _undoStack.value = emptyList()
        _currentHistoryId.value = summary.id
        _pendingScore.value = PendingScore()
        lastCompletedOverNotified = summary.fullState.balls / 6
        inn1EndFired = summary.fullState.innings == 2
        winFired = summary.fullState.isMatchFinished
        persistLive()
        showToast("Resumed: ${summary.title}")
    }

    fun deleteSavedMatch(id: String) {
        viewModelScope.launch {
            matchRepo.deleteHistoryMatch(id)
            if (_currentHistoryId.value == id) _currentHistoryId.value = null
            showToast("Match deleted")
        }
    }

    suspend fun createMatchExportFile(summary: SavedMatchSummary, format: String): File {
        val safeName = summary.title.replace(Regex("[^A-Za-z0-9]+"), "_").trim('_').take(36).ifBlank { "match" }
        return when (format) {
            "json" -> matchRepo.writeExportFile("match_${safeName}.json", MatchJsonCodec.exportJson(summary))
            "csv" -> matchRepo.writeExportFile("match_${safeName}.csv", MatchJsonCodec.exportCsv(summary))
            else -> matchRepo.writeExportFile("scorecard_${safeName}.html", MatchJsonCodec.exportHtml(summary))
        }
    }

    fun refreshRecordings() {
        viewModelScope.launch {
            _recordings.value = matchRepo.listRecordings()
        }
    }

    fun deleteRecording(name: String) {
        viewModelScope.launch {
            if (matchRepo.deleteRecording(name)) {
                refreshRecordings()
                showToast("Recording deleted")
            }
        }
    }

    // ── Settings & System Administration ─────────────────────────────

    fun saveAppSettings(newSettings: AppSettings) {
        viewModelScope.launch {
            settingsRepo.saveSettings(newSettings)
            showToast("Camera & streaming settings saved")
        }
    }

    fun testNetworkSource(url: String, onResult: (String) -> Unit) {
        viewModelScope.launch {
            val res = mjpegClient.testStreamEndpoint(url)
            onResult(res.getOrElse { "Failed: ${it.message}" })
        }
    }

    fun detectCameras(onResult: (List<String>) -> Unit) {
        viewModelScope.launch {
            val found = mutableListOf(
                "Phone Rear Camera (CameraX)",
                "Phone Front Camera (CameraX)"
            )
            if (mjpegClient.probeIpWebcamLoopback()) {
                found.add("Android IP Webcam Loopback (http://127.0.0.1:8080/video)")
            }
            onResult(found)
        }
    }

    fun refreshSystemMetrics() {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val am = app.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
                val memInfo = ActivityManager.MemoryInfo()
                am?.getMemoryInfo(memInfo)
                val usedPct = if (memInfo.totalMem > 0L) {
                    (((memInfo.totalMem - memInfo.availMem) * 100L) / memInfo.totalMem).toInt()
                } else 0

                val batIntent = runCatching {
                    app.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
                }.getOrNull()
                val tempTenths = batIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
                val tempC = tempTenths / 10f

                val ip = resolveLocalIp()
                _systemMetrics.value = SystemMetricsUi(
                    appVersion = BuildConfig.VERSION_NAME,
                    memoryPercent = usedPct,
                    batteryTempC = tempC,
                    deviceIp = ip
                )
            }
        }
    }

    private fun resolveLocalIp(): String {
        return runCatching {
            val cm = app.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return@runCatching "127.0.0.1"
            val network = cm.activeNetwork ?: return@runCatching "127.0.0.1"
            val props: LinkProperties = cm.getLinkProperties(network) ?: return@runCatching "127.0.0.1"
            props.linkAddresses
                .map { it.address }
                .firstOrNull { it is Inet4Address && !it.isLoopbackAddress }
                ?.hostAddress ?: "127.0.0.1"
        }.getOrDefault("127.0.0.1")
    }

    fun factoryReset() {
        viewModelScope.launch {
            stopCamera()
            matchRepo.clearAllMatchData()
            settingsRepo.resetAllPreferences()
            _matchState.value = null
            _undoStack.value = emptyList()
            _squadConfig.value = SquadConfig()
            _pendingScore.value = PendingScore()
            _currentHistoryId.value = null
            showToast("Factory reset complete — recordings preserved")
        }
    }

    private fun persistLive() {
        viewModelScope.launch {
            persistLiveImmediate()
        }
    }

    private suspend fun persistLiveImmediate() {
        matchRepo.saveLiveState(
            matchState = _matchState.value,
            undoStack = _undoStack.value,
            squadConfig = _squadConfig.value,
            currentHistoryId = _currentHistoryId.value
        )
    }

    override fun onCleared() {
        super.onCleared()
        mjpegJob?.cancel()
        cameraController.shutdown()
    }
}
