package com.example.domain.model

import java.util.Locale

data class BatterRow(
    val name: String,
    val runs: Int = 0,
    val balls: Int = 0,
    val fours: Int = 0,
    val sixes: Int = 0,
    val out: Boolean = false,
    val howOut: String = ""
) {
    val strikeRate: String
        get() = if (balls > 0) String.format(Locale.US, "%.0f", (runs * 100.0) / balls) else "—"
}

data class BowlerRow(
    val name: String,
    val balls: Int = 0,
    val runs: Int = 0,
    val wkts: Int = 0,
    val wides: Int = 0,
    val noballs: Int = 0,
    val byes: Int = 0,
    val legbyes: Int = 0,
    val maidens: Int = 0
) {
    val oversDisplay: String
        get() = "${balls / 6}.${balls % 6}"

    val economy: String
        get() = if (balls > 0) String.format(Locale.US, "%.1f", runs / (balls / 6.0)) else "—"
}

data class MatchState(
    val batTeam: String = "",
    val bowlTeam: String = "",
    val matchTitle: String = "",
    val location: String = "",
    val ground: String = "",
    val runs: Int = 0,
    val wkts: Int = 0,
    val balls: Int = 0,
    val strikerSlot: Int = 1, // 1 = p1, 2 = p2
    val target: Int = 0,
    val p1n: String = "",
    val p1r: Int = 0,
    val p1b: Int = 0,
    val p1fours: Int = 0,
    val p1sixes: Int = 0,
    val p2n: String = "",
    val p2r: Int = 0,
    val p2b: Int = 0,
    val p2fours: Int = 0,
    val p2sixes: Int = 0,
    val bwn: String = "",
    val bwr: Int = 0,
    val bww: Int = 0,
    val bwb: Int = 0,
    val recentBalls: List<String> = emptyList(),
    val nextBatIdx: Int = 2,
    val freeHit: Boolean = false,
    val innings: Int = 1,
    val maxOvers: Int = 20,
    val batRows: List<BatterRow> = emptyList(),
    val bowlRows: List<BowlerRow> = emptyList(),
    val inn1Score: String? = null,
    val inn1Bat: String? = null,
    val inn1BatRows: List<BatterRow> = emptyList(),
    val inn1BowlRows: List<BowlerRow> = emptyList(),
    val matchStartedAt: Long = 0L
) {
    val isStarted: Boolean get() = matchStartedAt > 0L && batTeam.isNotBlank()
    val oversDisplay: String get() = "${balls / 6}.${balls % 6}"
    val crr: String
        get() = if (balls > 0) String.format(Locale.US, "%.2f", runs / (balls / 6.0)) else "0.00"
    val maxBalls: Int get() = maxOvers * 6
    val ballsRemaining: Int get() = (maxBalls - balls).coerceAtLeast(0)
    val runsNeeded: Int get() = if (target > 0) (target - runs).coerceAtLeast(0) else 0
    val rrr: String
        get() = when {
            target <= 0 -> "—"
            ballsRemaining <= 0 -> "∞"
            else -> String.format(Locale.US, "%.2f", runsNeeded / (ballsRemaining / 6.0))
        }
    val strikerName: String get() = if (strikerSlot == 1) p1n else p2n
    val nonStrikerName: String get() = if (strikerSlot == 1) p2n else p1n
    val strikerRuns: Int get() = if (strikerSlot == 1) p1r else p2r
    val strikerBalls: Int get() = if (strikerSlot == 1) p1b else p2b
    val isInningsComplete: Boolean get() = isStarted && (balls >= maxBalls || wkts >= 10)
    val isMatchFinished: Boolean
        get() {
            if (!isStarted || innings != 2 || target <= 0) return false
            return runs >= target || wkts >= 10 || balls >= maxBalls
        }
    val resultSummary: String
        get() {
            if (innings != 2 || target <= 0) return "—"
            val runsDiff = target - runs
            return when {
                runsDiff <= 0 -> "$batTeam won by ${10 - wkts} wkt${if (10 - wkts != 1) "s" else ""}"
                runsDiff == 1 && (wkts >= 10 || balls >= maxBalls) -> "Match Tied"
                wkts >= 10 || balls >= maxBalls -> "$bowlTeam won by ${runsDiff - 1} run${if (runsDiff - 1 != 1) "s" else ""}"
                else -> "In progress"
            }
        }
}

enum class ExtraType(
    val code: String,
    val label: String,
    val isIllegal: Boolean,
    val penaltyRuns: Int
) {
    WD("WD", "WIDE", true, 1),
    NB("NB", "NO BALL", true, 1),
    BY("BY", "BYES", false, 0),
    LB("LB", "LEG BYES", false, 0),
    WD_BY("WD_BY", "WIDE + BYES", true, 1),
    WD_LB("WD_LB", "WIDE + LEG BYES", true, 1),
    NB_BY("NB_BY", "NO BALL + BYES", true, 1),
    NB_LB("NB_LB", "NO BALL + LEG BYES", true, 1);
}

data class PendingScore(
    val active: Boolean = false,
    val batRuns: Int = 0,
    val extraType: ExtraType? = null
) {
    val totalRuns: Int get() = (extraType?.penaltyRuns ?: 0) + batRuns
    val isLegalBall: Boolean get() = extraType?.isIllegal != true
}

enum class DismissalType(val code: String, val label: String, val needsFielder: Boolean, val defaultCreditBowler: Boolean) {
    BOWLED("b", "Bowled", false, true),
    CAUGHT("c", "Caught", true, true),
    LBW("lbw", "LBW", false, true),
    RUN_OUT("ro", "Run Out", true, false),
    STUMPED("st", "Stumped", true, true),
    HIT_WICKET("hb", "Hit Wicket", false, true),
    MANKAD("mo", "Mankad", false, true),
    OTHER("ob", "Other", false, true)
}

data class OverlayConfig(
    val showScoreBar: Boolean = true,
    val showScorecard: Boolean = false,
    val autoOverPopup: Boolean = false,
    val overPopupDurationSec: Int = 8,
    val autoWicketOverlay: Boolean = true,
    val autoSixOverlay: Boolean = true,
    val autoFourOverlay: Boolean = true,
    val scorecardTab: Int = 0 // 0 = Batting, 1 = Bowling
)

enum class AnnouncementStyle { GOLD, RED, PURPLE, BLUE, CUSTOM, WIN, TIE }

data class AnnouncementEvent(
    val id: String = "",
    val emoji: String = "🎉",
    val title: String = "",
    val subtitle: String = "",
    val style: AnnouncementStyle = AnnouncementStyle.CUSTOM,
    val durationSec: Int = 10,
    val rain: Boolean = true,
    val sentAt: Long = 0L
)

data class CommentaryEvent(
    val id: String = "",
    val text: String = "",
    val event: String = "",
    val sentAt: Long = 0L,
    val balls: Int = 0
)

data class SquadConfig(
    val teamAName: String = "",
    val teamBName: String = "",
    val playersA: List<String> = List(11) { "" },
    val playersB: List<String> = List(11) { "" },
    val playerPhotos: Map<String, String> = emptyMap()
)

data class SavedMatchSummary(
    val id: String,
    val title: String,
    val location: String,
    val ground: String,
    val venue: String,
    val savedAt: Long,
    val dateLabel: String,
    val batTeam: String,
    val bowlTeam: String,
    val score: String,
    val overs: String,
    val maxOvers: Int,
    val innings: Int,
    val target: Int,
    val fullState: MatchState
)

enum class CameraSourceType(val id: String, val label: String, val subtitle: String) {
    DEVICE_REAR("device_rear", "Phone Camera (Rear)", "Built-in rear camera via CameraX with real-time tracking & MP4 recording."),
    DEVICE_FRONT("device_front", "Phone Camera (Front)", "Built-in front camera via CameraX."),
    NETWORK_MJPEG("network", "Wi-Fi / IP Camera", "External HTTP MJPEG / IP Webcam stream (e.g. http://192.168.1.50:8080/video)."),
    LOCAL_LOOPBACK("android", "IP Webcam Loopback", "Local loopback stream at http://127.0.0.1:8080/video.")
}

enum class RecordingStatus { IDLE, STARTING, RECORDING, PAUSED, STOPPING, ERROR }

enum class YouTubeProfile(
    val id: String,
    val title: String,
    val resolution: String,
    val fps: Int,
    val bitrateKbps: Int,
    val latency: String,
    val audioKbps: Int
) {
    PERFORMANCE("performance", "Real-time cricket — 720p30 · 4.5 Mbps · Ultra Low", "720p", 30, 4500, "Ultra Low", 128),
    BALANCED("balanced", "Balanced — 1080p30 · 6 Mbps · Ultra Low", "1080p", 30, 6000, "Ultra Low", 128),
    QUALITY("quality", "High motion — 1080p60 · 12 Mbps · Low", "1080p", 60, 12000, "Low", 128)
}

enum class ZoomSpeedMode(val label: String, val multiplier: Float) {
    ULTRA_SLOW("Ultra Slow (0.35x)", 0.35f),
    SLOW("Slow (0.6x)", 0.6f),
    NORMAL("Normal (1.0x)", 1.0f),
    FAST("Fast (1.5x)", 1.5f)
}

data class AppSettings(
    val cameraSourceType: CameraSourceType = CameraSourceType.DEVICE_REAR,
    val streamUrl: String = "http://127.0.0.1:8080/video",
    val resolution: String = "1280x720",
    val fps: Int = 30,
    val videoBitrateKbps: Int = 4500,
    val broadcastOverlay: Boolean = true,
    val testMode: Boolean = true,
    val youtubeServerUrl: String = "rtmp://a.rtmp.youtube.com/live2",
    val youtubeStreamKey: String = "",
    val youtubeTitle: String = "Cricket Live Match",
    val youtubePrivacy: String = "unlisted",
    val youtubeProfile: YouTubeProfile = YouTubeProfile.PERFORMANCE,
    val facebookServerUrl: String = "rtmps://live-api-s.facebook.com:443/rtmp/",
    val facebookStreamKey: String = "",
    val customRtmpUrl: String = "",
    val customStreamKey: String = "",
    val autoCameraTrack: Boolean = true,
    val minTrackConfidence: Float = 0.35f,
    val aiMaxFps: Int = 20,
    val motorDriver: String = "none", // none | esp32_usb | bluetooth_spp
    val zoomSpeed: ZoomSpeedMode = ZoomSpeedMode.SLOW,
    val commentaryEnabled: Boolean = false,
    val commentaryVoiceName: String = ""
)

data class BallDetectionState(
    val active: Boolean = false,
    val detected: Boolean = false,
    val xNorm: Float = 0.5f,
    val yNorm: Float = 0.5f,
    val vxNorm: Float = 0f,
    val vyNorm: Float = 0f,
    val radiusNorm: Float = 0.025f,
    val confidence: Float = 0f,
    val ballColor: String = "unknown",
    val shotActive: Boolean = false,
    val zoomFactor: Float = 1.0f,
    val fps: Float = 0f,
    val latencyMs: Long = 0L,
    val hits: Int = 0,
    val misses: Int = 0,
    val frameWidth: Int = 0,
    val frameHeight: Int = 0,
    val timestampMs: Long = 0L
)

data class LocalRecordingFile(
    val name: String,
    val path: String,
    val sizeBytes: Long,
    val modifiedMs: Long
)
