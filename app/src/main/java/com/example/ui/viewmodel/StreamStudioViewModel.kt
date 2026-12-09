package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.remote.CloudMatchRecord
import com.example.data.remote.CloudUiState
import com.example.data.remote.FirestoreStreamRepository
import com.example.data.remote.StreamPlatform
import com.example.data.remote.StreamPrivacy
import com.example.data.remote.StreamSchedule
import com.example.data.remote.StreamStatus
import com.example.data.remote.UserChannelProfile
import com.example.domain.model.SavedMatchSummary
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
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class BroadcastSessionUi(
    val selectedScheduleId: String? = null,
    val liveScheduleId: String? = null,
    val liveStartedAtMillis: Long = 0L,
    val elapsedSec: Long = 0L,
    val isBusy: Boolean = false,
    val statusMessage: String? = null
)

class StreamStudioViewModel(
    private val repository: FirestoreStreamRepository,
    private val currentUserId: String
) : ViewModel() {

    val userProfile: StateFlow<CloudUiState<UserChannelProfile?>> =
        repository.observeUserProfile(currentUserId)
            .map<UserChannelProfile?, CloudUiState<UserChannelProfile?>> { CloudUiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val msg = firestoreError?.localizedMessage ?: error.localizedMessage ?: "Failed to load channel profile"
                emit(CloudUiState.Error(msg))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CloudUiState.Loading)

    val schedules: StateFlow<CloudUiState<List<StreamSchedule>>> =
        repository.observeSchedules(currentUserId)
            .map<List<StreamSchedule>, CloudUiState<List<StreamSchedule>>> { CloudUiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val msg = firestoreError?.localizedMessage ?: error.localizedMessage ?: "Failed to load stream schedules"
                emit(CloudUiState.Error(msg))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CloudUiState.Loading)

    val cloudMatches: StateFlow<CloudUiState<List<CloudMatchRecord>>> =
        repository.observeSavedMatches(currentUserId)
            .map<List<CloudMatchRecord>, CloudUiState<List<CloudMatchRecord>>> { CloudUiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val msg = firestoreError?.localizedMessage ?: error.localizedMessage ?: "Failed to load cloud matches"
                emit(CloudUiState.Error(msg))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CloudUiState.Loading)

    private val _broadcastUi = MutableStateFlow(BroadcastSessionUi())
    val broadcastUi: StateFlow<BroadcastSessionUi> = _broadcastUi.asStateFlow()

    private var timerJob: Job? = null

    init {
        viewModelScope.launch {
            schedules.collect { state ->
                if (state is CloudUiState.Success) {
                    val list = state.data
                    val activeLive = list.firstOrNull { it.statusEnum == StreamStatus.LIVE }
                    val cur = _broadcastUi.value
                    val nextSelected = when {
                        activeLive != null -> activeLive.id
                        cur.selectedScheduleId != null && list.any { it.id == cur.selectedScheduleId } -> cur.selectedScheduleId
                        else -> list.firstOrNull { it.statusEnum == StreamStatus.SCHEDULED }?.id
                    }
                    if (activeLive != null && cur.liveScheduleId != activeLive.id) {
                        val startedAt = activeLive.startedAtMillis.takeIf { it > 0L } ?: System.currentTimeMillis()
                        _broadcastUi.value = cur.copy(
                            selectedScheduleId = activeLive.id,
                            liveScheduleId = activeLive.id,
                            liveStartedAtMillis = startedAt
                        )
                        startTimerLoop(startedAt)
                    } else if (activeLive == null && cur.liveScheduleId != null) {
                        stopTimerLoop()
                        _broadcastUi.value = cur.copy(
                            selectedScheduleId = nextSelected,
                            liveScheduleId = null,
                            liveStartedAtMillis = 0L,
                            elapsedSec = 0L
                        )
                    } else if (nextSelected != cur.selectedScheduleId) {
                        _broadcastUi.value = cur.copy(selectedScheduleId = nextSelected)
                    }
                }
            }
        }
    }

    fun selectSchedule(scheduleId: String) {
        _broadcastUi.value = _broadcastUi.value.copy(selectedScheduleId = scheduleId)
    }

    fun createSchedule(
        title: String,
        teamA: String,
        teamB: String,
        scheduledAtMillis: Long,
        dateLabel: String,
        timeLabel: String,
        platform: StreamPlatform,
        privacy: StreamPrivacy,
        channelName: String,
        overlayEnabled: Boolean,
        onCreated: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            _broadcastUi.value = _broadcastUi.value.copy(isBusy = true, statusMessage = null)
            val result = repository.createSchedule(
                title = title,
                teamA = teamA,
                teamB = teamB,
                scheduledAtMillis = scheduledAtMillis,
                dateLabel = dateLabel,
                timeLabel = timeLabel,
                platform = platform,
                privacy = privacy,
                channelName = channelName,
                overlayEnabled = overlayEnabled
            )
            result.onSuccess { newId ->
                _broadcastUi.value = _broadcastUi.value.copy(
                    isBusy = false,
                    selectedScheduleId = newId,
                    statusMessage = "Scheduled \"$title\" — tap STREAM to go live"
                )
                onCreated(newId)
            }.onFailure { err ->
                _broadcastUi.value = _broadcastUi.value.copy(
                    isBusy = false,
                    statusMessage = err.localizedMessage ?: "Failed to save schedule"
                )
            }
        }
    }

    fun startLiveBroadcast(schedule: StreamSchedule) {
        if (schedule.statusEnum == StreamStatus.LIVE) {
            val started = schedule.startedAtMillis.takeIf { it > 0L } ?: System.currentTimeMillis()
            _broadcastUi.value = _broadcastUi.value.copy(
                selectedScheduleId = schedule.id,
                liveScheduleId = schedule.id,
                liveStartedAtMillis = started
            )
            startTimerLoop(started)
            return
        }
        viewModelScope.launch {
            _broadcastUi.value = _broadcastUi.value.copy(isBusy = true, statusMessage = null)
            val result = repository.startBroadcast(schedule.id)
            result.onSuccess { startedAt ->
                _broadcastUi.value = _broadcastUi.value.copy(
                    isBusy = false,
                    selectedScheduleId = schedule.id,
                    liveScheduleId = schedule.id,
                    liveStartedAtMillis = startedAt,
                    elapsedSec = 0L,
                    statusMessage = "Streaming LIVE to ${schedule.platformEnum.label}"
                )
                startTimerLoop(startedAt)
            }.onFailure { err ->
                _broadcastUi.value = _broadcastUi.value.copy(
                    isBusy = false,
                    statusMessage = err.localizedMessage ?: "Could not start live stream"
                )
            }
        }
    }

    fun endLiveBroadcast() {
        val activeId = _broadcastUi.value.liveScheduleId ?: return
        viewModelScope.launch {
            _broadcastUi.value = _broadcastUi.value.copy(isBusy = true, statusMessage = null)
            val result = repository.endBroadcast(activeId)
            stopTimerLoop()
            result.onSuccess {
                _broadcastUi.value = _broadcastUi.value.copy(
                    isBusy = false,
                    liveScheduleId = null,
                    liveStartedAtMillis = 0L,
                    elapsedSec = 0L,
                    statusMessage = "Broadcast ended and archived"
                )
            }.onFailure { err ->
                _broadcastUi.value = _broadcastUi.value.copy(
                    isBusy = false,
                    statusMessage = err.localizedMessage ?: "Failed to stop broadcast"
                )
            }
        }
    }

    fun deleteSchedule(scheduleId: String) {
        viewModelScope.launch {
            val res = repository.deleteSchedule(scheduleId)
            res.onSuccess {
                val cur = _broadcastUi.value
                _broadcastUi.value = cur.copy(
                    selectedScheduleId = if (cur.selectedScheduleId == scheduleId) null else cur.selectedScheduleId,
                    statusMessage = "Schedule removed"
                )
            }.onFailure { err ->
                _broadcastUi.value = _broadcastUi.value.copy(
                    statusMessage = err.localizedMessage ?: "Failed to delete schedule"
                )
            }
        }
    }

    fun saveChannelLinks(
        youtubeChannelTitle: String,
        youtubeStreamKey: String,
        facebookPageName: String,
        facebookConnected: Boolean,
        facebookStreamKey: String
    ) {
        viewModelScope.launch {
            _broadcastUi.value = _broadcastUi.value.copy(isBusy = true, statusMessage = null)
            val res = repository.updateChannelLinks(
                youtubeChannelTitle = youtubeChannelTitle,
                youtubeStreamKey = youtubeStreamKey,
                facebookPageName = facebookPageName,
                facebookConnected = facebookConnected,
                facebookStreamKey = facebookStreamKey
            )
            _broadcastUi.value = _broadcastUi.value.copy(
                isBusy = false,
                statusMessage = res.fold(
                    onSuccess = { "Connected channel profile synced to your account" },
                    onFailure = { it.localizedMessage ?: "Failed to sync channels" }
                )
            )
        }
    }

    fun syncMatchSummary(summary: SavedMatchSummary) {
        viewModelScope.launch {
            repository.syncSavedMatch(summary)
        }
    }

    fun clearStatusMessage() {
        _broadcastUi.value = _broadcastUi.value.copy(statusMessage = null)
    }

    private fun startTimerLoop(startedAtMillis: Long) {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (isActive) {
                val secs = ((System.currentTimeMillis() - startedAtMillis) / 1000L).coerceAtLeast(0L)
                _broadcastUi.value = _broadcastUi.value.copy(elapsedSec = secs)
                delay(1000L)
            }
        }
    }

    private fun stopTimerLoop() {
        timerJob?.cancel()
        timerJob = null
    }

    override fun onCleared() {
        super.onCleared()
        stopTimerLoop()
    }
}
