package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.AppSettings
import com.example.domain.model.CameraSourceType
import com.example.domain.model.OverlayConfig
import com.example.domain.model.YouTubeProfile
import com.example.domain.model.ZoomSpeedMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "cricket_live_settings")

class SettingsRepository(context: Context) {
    private val dataStore = context.applicationContext.settingsDataStore

    private object Keys {
        val CAMERA_SOURCE = stringPreferencesKey("camera_source")
        val STREAM_URL = stringPreferencesKey("stream_url")
        val RESOLUTION = stringPreferencesKey("resolution")
        val FPS = intPreferencesKey("fps")
        val BITRATE_KBPS = intPreferencesKey("bitrate_kbps")
        val BROADCAST_OVERLAY = booleanPreferencesKey("broadcast_overlay")
        val TEST_MODE = booleanPreferencesKey("test_mode")
        val YT_SERVER = stringPreferencesKey("yt_server")
        val YT_KEY = stringPreferencesKey("yt_key")
        val YT_TITLE = stringPreferencesKey("yt_title")
        val YT_PRIVACY = stringPreferencesKey("yt_privacy")
        val YT_PROFILE = stringPreferencesKey("yt_profile")
        val FB_SERVER = stringPreferencesKey("fb_server")
        val FB_KEY = stringPreferencesKey("fb_key")
        val CUSTOM_RTMP = stringPreferencesKey("custom_rtmp")
        val CUSTOM_KEY = stringPreferencesKey("custom_key")
        val AUTO_TRACK = booleanPreferencesKey("auto_track")
        val MIN_CONF = floatPreferencesKey("min_conf")
        val AI_MAX_FPS = intPreferencesKey("ai_max_fps")
        val MOTOR_DRIVER = stringPreferencesKey("motor_driver")
        val ZOOM_SPEED = stringPreferencesKey("zoom_speed")
        val COMMENTARY_ENABLED = booleanPreferencesKey("commentary_enabled")
        val COMMENTARY_VOICE = stringPreferencesKey("commentary_voice")

        val OV_SCORE_BAR = booleanPreferencesKey("ov_score_bar")
        val OV_SCORECARD = booleanPreferencesKey("ov_scorecard")
        val OV_AUTO_OVER = booleanPreferencesKey("ov_auto_over")
        val OV_OVER_DUR = intPreferencesKey("ov_over_dur")
        val OV_AUTO_WICKET = booleanPreferencesKey("ov_auto_wicket")
        val OV_AUTO_SIX = booleanPreferencesKey("ov_auto_six")
        val OV_AUTO_FOUR = booleanPreferencesKey("ov_auto_four")
        val OV_TAB = intPreferencesKey("ov_tab")
    }

    val appSettings: Flow<AppSettings> = dataStore.data.map { prefs ->
        val srcId = prefs[Keys.CAMERA_SOURCE] ?: CameraSourceType.DEVICE_REAR.id
        val profileId = prefs[Keys.YT_PROFILE] ?: YouTubeProfile.PERFORMANCE.id
        val zoomName = prefs[Keys.ZOOM_SPEED] ?: ZoomSpeedMode.SLOW.name
        AppSettings(
            cameraSourceType = CameraSourceType.entries.firstOrNull { it.id == srcId } ?: CameraSourceType.DEVICE_REAR,
            streamUrl = prefs[Keys.STREAM_URL] ?: "http://127.0.0.1:8080/video",
            resolution = prefs[Keys.RESOLUTION] ?: "1280x720",
            fps = prefs[Keys.FPS] ?: 30,
            videoBitrateKbps = prefs[Keys.BITRATE_KBPS] ?: 4500,
            broadcastOverlay = prefs[Keys.BROADCAST_OVERLAY] ?: true,
            testMode = prefs[Keys.TEST_MODE] ?: true,
            youtubeServerUrl = prefs[Keys.YT_SERVER] ?: "rtmp://a.rtmp.youtube.com/live2",
            youtubeStreamKey = prefs[Keys.YT_KEY] ?: "",
            youtubeTitle = prefs[Keys.YT_TITLE] ?: "Cricket Live Match",
            youtubePrivacy = prefs[Keys.YT_PRIVACY] ?: "unlisted",
            youtubeProfile = YouTubeProfile.entries.firstOrNull { it.id == profileId } ?: YouTubeProfile.PERFORMANCE,
            facebookServerUrl = prefs[Keys.FB_SERVER] ?: "rtmps://live-api-s.facebook.com:443/rtmp/",
            facebookStreamKey = prefs[Keys.FB_KEY] ?: "",
            customRtmpUrl = prefs[Keys.CUSTOM_RTMP] ?: "",
            customStreamKey = prefs[Keys.CUSTOM_KEY] ?: "",
            autoCameraTrack = prefs[Keys.AUTO_TRACK] ?: true,
            minTrackConfidence = prefs[Keys.MIN_CONF] ?: 0.35f,
            aiMaxFps = prefs[Keys.AI_MAX_FPS] ?: 20,
            motorDriver = prefs[Keys.MOTOR_DRIVER] ?: "none",
            zoomSpeed = ZoomSpeedMode.entries.firstOrNull { it.name == zoomName } ?: ZoomSpeedMode.SLOW,
            commentaryEnabled = prefs[Keys.COMMENTARY_ENABLED] ?: false,
            commentaryVoiceName = prefs[Keys.COMMENTARY_VOICE] ?: ""
        )
    }

    val overlayConfig: Flow<OverlayConfig> = dataStore.data.map { prefs ->
        OverlayConfig(
            showScoreBar = prefs[Keys.OV_SCORE_BAR] ?: true,
            showScorecard = prefs[Keys.OV_SCORECARD] ?: false,
            autoOverPopup = prefs[Keys.OV_AUTO_OVER] ?: false,
            overPopupDurationSec = prefs[Keys.OV_OVER_DUR] ?: 8,
            autoWicketOverlay = prefs[Keys.OV_AUTO_WICKET] ?: true,
            autoSixOverlay = prefs[Keys.OV_AUTO_SIX] ?: true,
            autoFourOverlay = prefs[Keys.OV_AUTO_FOUR] ?: true,
            scorecardTab = prefs[Keys.OV_TAB] ?: 0
        )
    }

    suspend fun saveSettings(settings: AppSettings) {
        dataStore.edit { prefs ->
            prefs[Keys.CAMERA_SOURCE] = settings.cameraSourceType.id
            prefs[Keys.STREAM_URL] = settings.streamUrl
            prefs[Keys.RESOLUTION] = settings.resolution
            prefs[Keys.FPS] = settings.fps
            prefs[Keys.BITRATE_KBPS] = settings.videoBitrateKbps
            prefs[Keys.BROADCAST_OVERLAY] = settings.broadcastOverlay
            prefs[Keys.TEST_MODE] = settings.testMode
            prefs[Keys.YT_SERVER] = settings.youtubeServerUrl
            prefs[Keys.YT_KEY] = settings.youtubeStreamKey
            prefs[Keys.YT_TITLE] = settings.youtubeTitle
            prefs[Keys.YT_PRIVACY] = settings.youtubePrivacy
            prefs[Keys.YT_PROFILE] = settings.youtubeProfile.id
            prefs[Keys.FB_SERVER] = settings.facebookServerUrl
            prefs[Keys.FB_KEY] = settings.facebookStreamKey
            prefs[Keys.CUSTOM_RTMP] = settings.customRtmpUrl
            prefs[Keys.CUSTOM_KEY] = settings.customStreamKey
            prefs[Keys.AUTO_TRACK] = settings.autoCameraTrack
            prefs[Keys.MIN_CONF] = settings.minTrackConfidence
            prefs[Keys.AI_MAX_FPS] = settings.aiMaxFps
            prefs[Keys.MOTOR_DRIVER] = settings.motorDriver
            prefs[Keys.ZOOM_SPEED] = settings.zoomSpeed.name
            prefs[Keys.COMMENTARY_ENABLED] = settings.commentaryEnabled
            prefs[Keys.COMMENTARY_VOICE] = settings.commentaryVoiceName
        }
    }

    suspend fun updateOverlayConfig(transform: (OverlayConfig) -> OverlayConfig) {
        dataStore.edit { prefs ->
            val current = OverlayConfig(
                showScoreBar = prefs[Keys.OV_SCORE_BAR] ?: true,
                showScorecard = prefs[Keys.OV_SCORECARD] ?: false,
                autoOverPopup = prefs[Keys.OV_AUTO_OVER] ?: false,
                overPopupDurationSec = prefs[Keys.OV_OVER_DUR] ?: 8,
                autoWicketOverlay = prefs[Keys.OV_AUTO_WICKET] ?: true,
                autoSixOverlay = prefs[Keys.OV_AUTO_SIX] ?: true,
                autoFourOverlay = prefs[Keys.OV_AUTO_FOUR] ?: true,
                scorecardTab = prefs[Keys.OV_TAB] ?: 0
            )
            val next = transform(current)
            prefs[Keys.OV_SCORE_BAR] = next.showScoreBar
            prefs[Keys.OV_SCORECARD] = next.showScorecard
            prefs[Keys.OV_AUTO_OVER] = next.autoOverPopup
            prefs[Keys.OV_OVER_DUR] = next.overPopupDurationSec
            prefs[Keys.OV_AUTO_WICKET] = next.autoWicketOverlay
            prefs[Keys.OV_AUTO_SIX] = next.autoSixOverlay
            prefs[Keys.OV_AUTO_FOUR] = next.autoFourOverlay
            prefs[Keys.OV_TAB] = next.scorecardTab
        }
    }

    suspend fun resetAllPreferences() {
        dataStore.edit { it.clear() }
    }
}
