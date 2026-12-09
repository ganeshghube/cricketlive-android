package com.example.data.local

import android.content.Context
import com.example.domain.model.LocalRecordingFile
import com.example.domain.model.MatchJsonCodec
import com.example.domain.model.MatchState
import com.example.domain.model.SavedMatchSummary
import com.example.domain.model.SquadConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class LiveMatchBundle(
    val matchState: MatchState? = null,
    val undoStack: List<MatchState> = emptyList(),
    val squadConfig: SquadConfig = SquadConfig(),
    val currentHistoryId: String? = null
)

class MatchRepository(
    private val dao: CricketDao,
    context: Context
) {
    private val appContext = context.applicationContext
    private val recordingsDir: File by lazy { File(appContext.filesDir, "recordings").apply { mkdirs() } }
    private val exportsDir: File by lazy { File(appContext.cacheDir, "exports").apply { mkdirs() } }

    val liveMatchFlow: Flow<LiveMatchBundle> = dao.observeLiveState().map { entity ->
        if (entity == null) {
            LiveMatchBundle()
        } else {
            LiveMatchBundle(
                matchState = MatchJsonCodec.decodeMatchState(entity.matchJson),
                undoStack = MatchJsonCodec.decodeUndoStack(entity.undoStackJson),
                squadConfig = MatchJsonCodec.decodeSquadConfig(entity.squadJson) ?: SquadConfig(),
                currentHistoryId = entity.currentHistoryId
            )
        }
    }.flowOn(Dispatchers.Default)

    val matchHistoryFlow: Flow<List<SavedMatchSummary>> = dao.observeSavedMatches().map { entities ->
        entities.mapNotNull { e ->
            val state = MatchJsonCodec.decodeMatchState(e.fullStateJson) ?: return@mapNotNull null
            SavedMatchSummary(
                id = e.id,
                title = e.title,
                location = e.location,
                ground = e.ground,
                venue = e.venue,
                savedAt = e.savedAt,
                dateLabel = e.dateLabel,
                batTeam = e.batTeam,
                bowlTeam = e.bowlTeam,
                score = e.score,
                overs = e.overs,
                maxOvers = e.maxOvers,
                innings = e.innings,
                target = e.target,
                fullState = state
            )
        }
    }.flowOn(Dispatchers.Default)

    suspend fun saveLiveState(
        matchState: MatchState?,
        undoStack: List<MatchState>,
        squadConfig: SquadConfig,
        currentHistoryId: String?
    ) {
        dao.upsertLiveState(
            LiveMatchEntity(
                id = 1,
                matchJson = if (matchState != null) MatchJsonCodec.encodeMatchState(matchState) else "",
                undoStackJson = MatchJsonCodec.encodeUndoStack(undoStack),
                squadJson = MatchJsonCodec.encodeSquadConfig(squadConfig),
                currentHistoryId = currentHistoryId,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun saveToHistory(state: MatchState, existingId: String?): String {
        val id = existingId?.takeIf { it.isNotBlank() }
            ?: "match_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val now = System.currentTimeMillis()
        val dateLabel = SimpleDateFormat("MMM d, yyyy · HH:mm", Locale.US).format(Date(now))
        val venue = listOf(state.ground, state.location).filter { it.isNotBlank() }.joinToString(", ")
        dao.upsertSavedMatch(
            SavedMatchEntity(
                id = id,
                title = state.matchTitle.ifBlank { "${state.batTeam} vs ${state.bowlTeam}" },
                location = state.location,
                ground = state.ground,
                venue = venue,
                savedAt = now,
                dateLabel = dateLabel,
                batTeam = state.batTeam,
                bowlTeam = state.bowlTeam,
                score = "${state.runs}/${state.wkts}",
                overs = state.oversDisplay,
                maxOvers = state.maxOvers,
                innings = state.innings,
                target = state.target,
                fullStateJson = MatchJsonCodec.encodeMatchState(state)
            )
        )
        return id
    }

    suspend fun deleteHistoryMatch(id: String) {
        dao.deleteSavedMatch(id)
    }

    suspend fun clearAllMatchData() {
        dao.clearLiveState()
        dao.clearAllSavedMatches()
    }

    fun createRecordingFile(title: String): File {
        val safe = title.replace(Regex("[^A-Za-z0-9]+"), "_").trim('_').take(28).ifBlank { "Cricket" }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        return File(recordingsDir, "${safe}_$stamp.mp4")
    }

    suspend fun listRecordings(): List<LocalRecordingFile> = withContext(Dispatchers.IO) {
        (recordingsDir.listFiles() ?: emptyArray())
            .filter { it.isFile && it.extension.equals("mp4", ignoreCase = true) }
            .sortedByDescending { it.lastModified() }
            .map {
                LocalRecordingFile(
                    name = it.name,
                    path = it.absolutePath,
                    sizeBytes = it.length(),
                    modifiedMs = it.lastModified()
                )
            }
    }

    suspend fun deleteRecording(name: String): Boolean = withContext(Dispatchers.IO) {
        val safeName = File(name).name
        val target = File(recordingsDir, safeName)
        val canonicalBase = recordingsDir.canonicalPath + File.separator
        if (!target.canonicalPath.startsWith(canonicalBase)) return@withContext false
        target.exists() && target.delete()
    }

    suspend fun writeExportFile(filename: String, content: String): File = withContext(Dispatchers.IO) {
        val safeName = File(filename).name
        val out = File(exportsDir, safeName)
        val canonicalBase = exportsDir.canonicalPath + File.separator
        require(out.canonicalPath.startsWith(canonicalBase)) { "Invalid export filename" }
        out.writeText(content)
        out
    }
}
