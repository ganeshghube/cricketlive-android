package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.camera.BallTrackerAnalyzer
import com.example.data.local.CricketDatabase
import com.example.data.local.MatchRepository
import com.example.data.local.SettingsRepository
import com.example.domain.engine.CommentaryGenerator
import com.example.domain.engine.CricketScoringEngine
import com.example.domain.model.AppSettings
import com.example.domain.model.CameraSourceType
import com.example.domain.model.MatchJsonCodec
import com.example.domain.model.PendingScore
import com.example.domain.model.SavedMatchSummary
import com.example.domain.model.SquadConfig
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RepositoryAndEngineTest {

    private lateinit var context: Context
    private lateinit var db: CricketDatabase
    private lateinit var matchRepo: MatchRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, CricketDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        matchRepo = MatchRepository(db.cricketDao(), context)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun roomMatchRepositorySavesLoadsHistoryAndExportsFiles() = runBlocking {
        val squad = SquadConfig(
            teamAName = "Blues",
            teamBName = "Ramblers",
            playersA = (1..11).map { "B$it" },
            playersB = (1..11).map { "R$it" }
        )
        var match = CricketScoringEngine.initializeMatch(
            teamAName = "Blues",
            teamBName = "Ramblers",
            squadA = squad.playersA,
            squadB = squad.playersB,
            maxOvers = 20,
            matchTitle = "Blues vs Ramblers",
            location = "Melbourne",
            ground = "Junction"
        )
        match = CricketScoringEngine.commitBall(match, PendingScore(active = true, batRuns = 6))

        val savedId = matchRepo.saveToHistory(match, null)
        matchRepo.saveLiveState(match, listOf(match), squad, savedId)

        val liveBundle = matchRepo.liveMatchFlow.first()
        assertNotNull(liveBundle.matchState)
        assertEquals("Blues vs Ramblers", liveBundle.matchState?.matchTitle)
        assertEquals(6, liveBundle.matchState?.runs)

        val history = matchRepo.matchHistoryFlow.first()
        assertEquals(1, history.size)
        assertEquals("6/0", history.first().score)

        // Exports (CSV, HTML, JSON)
        val csv = MatchJsonCodec.exportCsv(history.first())
        val html = MatchJsonCodec.exportHtml(history.first())
        val json = MatchJsonCodec.exportJson(history.first())
        assertTrue(csv.contains("BLUES") || csv.contains("B1"))
        assertTrue(html.contains("<table>"))
        assertTrue(json.contains("\"fullState\""))

        val exportFile = matchRepo.writeExportFile("test_export.csv", csv)
        assertTrue(exportFile.exists())

        // Recording file listing + deletion
        val recFile = matchRepo.createRecordingFile("Blues vs Ramblers")
        recFile.parentFile?.mkdirs()
        recFile.writeBytes(byteArrayOf(1, 2, 3, 4))
        val recs = matchRepo.listRecordings()
        assertTrue(recs.any { it.name == recFile.name })
        assertTrue(matchRepo.deleteRecording(recFile.name))

        matchRepo.deleteHistoryMatch(savedId)
        assertTrue(matchRepo.matchHistoryFlow.first().isEmpty())
    }

    @Test
    fun settingsRepositoryPersistsAppSettingsAndOverlayConfig() = runBlocking {
        val settingsRepo = SettingsRepository(context)
        settingsRepo.resetAllPreferences()

        settingsRepo.saveSettings(
            AppSettings(
                cameraSourceType = CameraSourceType.DEVICE_FRONT,
                resolution = "1920x1080",
                fps = 60,
                commentaryEnabled = true,
                youtubeStreamKey = "yt-abc",
                facebookStreamKey = "fb-xyz"
            )
        )
        settingsRepo.updateOverlayConfig {
            it.copy(showScoreBar = false, showScorecard = true, overPopupDurationSec = 12)
        }

        val loadedSettings = settingsRepo.appSettings.first()
        val loadedOverlay = settingsRepo.overlayConfig.first()
        assertEquals(CameraSourceType.DEVICE_FRONT, loadedSettings.cameraSourceType)
        assertEquals("1920x1080", loadedSettings.resolution)
        assertEquals(60, loadedSettings.fps)
        assertTrue(loadedSettings.commentaryEnabled)
        assertFalse(loadedOverlay.showScoreBar)
        assertTrue(loadedOverlay.showScorecard)
        assertEquals(12, loadedOverlay.overPopupDurationSec)
    }

    @Test
    fun ballTrackerAnalyzerDetectsRedCricketBallAndResetsHome() {
        val analyzer = BallTrackerAnalyzer()
        analyzer.maxFps = 30
        analyzer.minConfidence = 0.25f
        analyzer.setTrackingActive(true)

        // Draw a red cricket ball near the edge (shotActive expected) on dark grass green background
        val bmp = Bitmap.createBitmap(192, 192, Bitmap.Config.ARGB_8888)
        bmp.eraseColor(Color.rgb(22, 90, 35))
        for (y in 12..34) {
            for (x in 12..34) {
                bmp.setPixel(x, y, Color.rgb(210, 22, 22))
            }
        }
        analyzer.analyzeBitmap(bmp)

        val state = analyzer.detectionState.value
        assertTrue(state.active)
        assertTrue(state.detected)
        assertEquals("red", state.ballColor)
        assertTrue(state.shotActive)
        assertTrue(state.zoomFactor > 1.0f)

        analyzer.resetPitchHome()
        assertEquals(0.5f, analyzer.detectionState.value.xNorm, 0.01f)
        assertEquals(1.0f, analyzer.detectionState.value.zoomFactor, 0.01f)
    }

    @Test
    fun commentaryGeneratorCoversAllBallEventsWithoutBlankLines() {
        val gen = CommentaryGenerator()
        val match = CricketScoringEngine.initializeMatch(
            teamAName = "Blues",
            teamBName = "Ramblers",
            squadA = listOf("A1", "A2", "A3"),
            squadB = listOf("B1", "B2"),
            maxOvers = 5,
            matchTitle = "Blues vs Ramblers",
            location = "",
            ground = ""
        )

        val events = listOf("dot", "one", "two", "three", "four", "six", "wicket", "wide", "noball", "freehit", "bye", "legbye", "win", "tie")
        events.forEach { evt ->
            val line = gen.generateForBall(match, evt, runsScored = 1)
            assertTrue("Expected non-blank commentary for $evt", line.text.isNotBlank())
        }
    }

    @Test
    fun matchJsonCodecRoundTripPreservesStateAndSquads() {
        val squad = SquadConfig(
            teamAName = "Blues",
            teamBName = "Ramblers",
            playersA = List(11) { "PlayerA${it + 1}" },
            playersB = List(11) { "PlayerB${it + 1}" },
            playerPhotos = mapOf("PlayerA1" to "content://media/1")
        )
        val match = CricketScoringEngine.initializeMatch(
            teamAName = squad.teamAName,
            teamBName = squad.teamBName,
            squadA = squad.playersA,
            squadB = squad.playersB,
            maxOvers = 15,
            matchTitle = "Blues vs Ramblers",
            location = "London",
            ground = "Club Ground"
        )
        val encodedMatch = MatchJsonCodec.encodeMatchState(match)
        val decodedMatch = MatchJsonCodec.decodeMatchState(encodedMatch)
        assertNotNull(decodedMatch)
        assertEquals(match.batTeam, decodedMatch?.batTeam)
        assertEquals(match.maxOvers, decodedMatch?.maxOvers)

        val encodedSquad = MatchJsonCodec.encodeSquadConfig(squad)
        val decodedSquad = MatchJsonCodec.decodeSquadConfig(encodedSquad)
        assertNotNull(decodedSquad)
        assertEquals("Blues", decodedSquad?.teamAName)
        assertEquals("content://media/1", decodedSquad?.playerPhotos?.get("PlayerA1"))
    }
}
