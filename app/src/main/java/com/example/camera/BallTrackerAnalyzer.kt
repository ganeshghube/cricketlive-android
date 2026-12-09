package com.example.camera

import android.graphics.Bitmap
import android.os.SystemClock
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.example.domain.model.BallDetectionState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/**
 * Real-time cricket ball tracker running on CameraX YUV frames or decoded MJPEG bitmaps.
 * Detects red leather and white cricket balls using colour-chroma + motion gating with
 * velocity prediction and smooth confidence hysteresis. Never modifies match scores.
 */
class BallTrackerAnalyzer : ImageAnalysis.Analyzer {

    private val _detectionState = MutableStateFlow(BallDetectionState())
    val detectionState: StateFlow<BallDetectionState> = _detectionState.asStateFlow()

    @Volatile var trackingEnabled: Boolean = false
    @Volatile var minConfidence: Float = 0.35f
    @Volatile var maxFps: Int = 20

    private var prevLumaGrid: IntArray? = null
    private var prevGridW = 0
    private var prevGridH = 0
    private var lastAnalyzedNs = 0L
    private var lastDetectedMs = 0L

    private var estX = 0.5f
    private var estY = 0.5f
    private var estVx = 0f
    private var estVy = 0f
    private var hits = 0
    private var misses = 0
    private var fpsSmooth = 0f
    private var lastFpsTickMs = SystemClock.elapsedRealtime()
    private var framesSinceTick = 0

    fun setTrackingActive(active: Boolean) {
        trackingEnabled = active
        if (!active) {
            estVx = 0f
            estVy = 0f
            _detectionState.value = _detectionState.value.copy(
                active = false,
                detected = false,
                shotActive = false,
                zoomFactor = 1.0f
            )
        } else {
            _detectionState.value = _detectionState.value.copy(active = true)
        }
    }

    fun resetPitchHome() {
        estX = 0.5f
        estY = 0.5f
        estVx = 0f
        estVy = 0f
        _detectionState.value = _detectionState.value.copy(
            xNorm = 0.5f,
            yNorm = 0.5f,
            vxNorm = 0f,
            vyNorm = 0f,
            shotActive = false,
            zoomFactor = 1.0f
        )
    }

    override fun analyze(image: ImageProxy) {
        try {
            if (!trackingEnabled) return
            val nowNs = SystemClock.elapsedRealtimeNanos()
            val minIntervalNs = 1_000_000_000L / maxFps.coerceIn(5, 30)
            if (nowNs - lastAnalyzedNs < minIntervalNs) return
            lastAnalyzedNs = nowNs

            val startMs = SystemClock.elapsedRealtime()
            val width = image.width
            val height = image.height
            val yPlane = image.planes.getOrNull(0) ?: return
            val uPlane = image.planes.getOrNull(1) ?: return
            val vPlane = image.planes.getOrNull(2) ?: return

            val yBuf = yPlane.buffer
            val uBuf = uPlane.buffer
            val vBuf = vPlane.buffer
            val yRowStride = yPlane.rowStride
            val yPixStride = yPlane.pixelStride
            val uRowStride = uPlane.rowStride
            val uPixStride = uPlane.pixelStride
            val vRowStride = vPlane.rowStride
            val vPixStride = vPlane.pixelStride
            val rotationDegrees = image.imageInfo.rotationDegrees

            val step = max(4, min(width, height) / 72)
            val gw = (width / step).coerceAtLeast(1)
            val gh = (height / step).coerceAtLeast(1)
            val lumaGrid = IntArray(gw * gh)

            val prev = if (prevGridW == gw && prevGridH == gh) prevLumaGrid else null

            var redWeightSum = 0f
            var redXSum = 0f
            var redYSum = 0f
            var redCount = 0

            var whiteWeightSum = 0f
            var whiteXSum = 0f
            var whiteYSum = 0f
            var whiteCount = 0

            for (gy in 0 until gh) {
                val py = gy * step
                val uvy = py / 2
                for (gx in 0 until gw) {
                    val px = gx * step
                    val yIdx = py * yRowStride + px * yPixStride
                    val uvx = px / 2
                    val uIdx = uvy * uRowStride + uvx * uPixStride
                    val vIdx = uvy * vRowStride + uvx * vPixStride
                    if (yIdx >= yBuf.limit() || uIdx >= uBuf.limit() || vIdx >= vBuf.limit()) continue

                    val yVal = yBuf.get(yIdx).toInt() and 0xFF
                    val uVal = (uBuf.get(uIdx).toInt() and 0xFF) - 128
                    val vVal = (vBuf.get(vIdx).toInt() and 0xFF) - 128

                    val gIdx = gy * gw + gx
                    lumaGrid[gIdx] = yVal
                    val motion = if (prev != null) abs(yVal - prev[gIdx]) else 0

                    // Red cricket ball signature in YUV: high V (red-difference), low U, moderate Y
                    if (vVal > 28 && uVal < 5 && yVal in 28..210) {
                        val score = (vVal - 24) * 1.4f + (motion * 0.6f)
                        redWeightSum += score
                        redXSum += (px.toFloat() / width) * score
                        redYSum += (py.toFloat() / height) * score
                        redCount++
                    } else if (yVal > 215 && abs(uVal) < 12 && abs(vVal) < 12 && motion > 14) {
                        // Moving bright white cricket ball
                        val score = (yVal - 200) * 0.8f + motion * 1.3f
                        whiteWeightSum += score
                        whiteXSum += (px.toFloat() / width) * score
                        whiteYSum += (py.toFloat() / height) * score
                        whiteCount++
                    }
                }
            }

            prevLumaGrid = lumaGrid
            prevGridW = gw
            prevGridH = gh

            publishResult(
                width = width,
                height = height,
                rotationDegrees = rotationDegrees,
                redWeightSum = redWeightSum,
                redXSum = redXSum,
                redYSum = redYSum,
                redCount = redCount,
                whiteWeightSum = whiteWeightSum,
                whiteXSum = whiteXSum,
                whiteYSum = whiteYSum,
                whiteCount = whiteCount,
                latencyMs = SystemClock.elapsedRealtime() - startMs
            )
        } finally {
            image.close()
        }
    }

    fun analyzeBitmap(bitmap: Bitmap) {
        if (!trackingEnabled) return
        val nowNs = SystemClock.elapsedRealtimeNanos()
        val minIntervalNs = 1_000_000_000L / maxFps.coerceIn(5, 30)
        if (nowNs - lastAnalyzedNs < minIntervalNs) return
        lastAnalyzedNs = nowNs

        val startMs = SystemClock.elapsedRealtime()
        val width = bitmap.width
        val height = bitmap.height
        val step = max(4, min(width, height) / 64)
        val gw = (width / step).coerceAtLeast(1)
        val gh = (height / step).coerceAtLeast(1)
        val lumaGrid = IntArray(gw * gh)
        val prev = if (prevGridW == gw && prevGridH == gh) prevLumaGrid else null

        var redWeightSum = 0f
        var redXSum = 0f
        var redYSum = 0f
        var redCount = 0

        var whiteWeightSum = 0f
        var whiteXSum = 0f
        var whiteYSum = 0f
        var whiteCount = 0

        for (gy in 0 until gh) {
            val py = gy * step
            for (gx in 0 until gw) {
                val px = gx * step
                val pixel = bitmap.getPixel(px, py)
                val r = (pixel shr 16) and 0xFF
                val g = (pixel shr 8) and 0xFF
                val b = pixel and 0xFF
                val yVal = (r * 30 + g * 59 + b * 11) / 100
                val gIdx = gy * gw + gx
                lumaGrid[gIdx] = yVal
                val motion = if (prev != null) abs(yVal - prev[gIdx]) else 0

                if (r > 110 && r - g > 48 && r - b > 48) {
                    val score = (r - max(g, b)) * 1.2f + motion * 0.5f
                    redWeightSum += score
                    redXSum += (px.toFloat() / width) * score
                    redYSum += (py.toFloat() / height) * score
                    redCount++
                } else if (r > 215 && g > 215 && b > 215 && motion > 14) {
                    val score = motion * 1.4f
                    whiteWeightSum += score
                    whiteXSum += (px.toFloat() / width) * score
                    whiteYSum += (py.toFloat() / height) * score
                    whiteCount++
                }
            }
        }

        prevLumaGrid = lumaGrid
        prevGridW = gw
        prevGridH = gh

        publishResult(
            width = width,
            height = height,
            rotationDegrees = 0,
            redWeightSum = redWeightSum,
            redXSum = redXSum,
            redYSum = redYSum,
            redCount = redCount,
            whiteWeightSum = whiteWeightSum,
            whiteXSum = whiteXSum,
            whiteYSum = whiteYSum,
            whiteCount = whiteCount,
            latencyMs = SystemClock.elapsedRealtime() - startMs
        )
    }

    private fun publishResult(
        width: Int,
        height: Int,
        rotationDegrees: Int,
        redWeightSum: Float,
        redXSum: Float,
        redYSum: Float,
        redCount: Int,
        whiteWeightSum: Float,
        whiteXSum: Float,
        whiteYSum: Float,
        whiteCount: Int,
        latencyMs: Long
    ) {
        val nowMs = SystemClock.elapsedRealtime()
        framesSinceTick++
        val elapsedFpsMs = nowMs - lastFpsTickMs
        if (elapsedFpsMs >= 500L) {
            fpsSmooth = (framesSinceTick * 1000f) / elapsedFpsMs
            framesSinceTick = 0
            lastFpsTickMs = nowMs
        }

        // Reject giant red/white regions (e.g. jerseys or sky) by capping blob count
        val validRed = redCount in 2..140 && redWeightSum > 0f
        val validWhite = whiteCount in 2..90 && whiteWeightSum > 0f

        val rawConfidence: Float
        val rawX: Float
        val rawY: Float
        val ballColor: String

        when {
            validRed && (!validWhite || redWeightSum >= whiteWeightSum) -> {
                rawX = (redXSum / redWeightSum).coerceIn(0.02f, 0.98f)
                rawY = (redYSum / redWeightSum).coerceIn(0.02f, 0.98f)
                rawConfidence = (redWeightSum / 320f).coerceIn(0f, 0.96f)
                ballColor = "red"
            }
            validWhite -> {
                rawX = (whiteXSum / whiteWeightSum).coerceIn(0.02f, 0.98f)
                rawY = (whiteYSum / whiteWeightSum).coerceIn(0.02f, 0.98f)
                rawConfidence = (whiteWeightSum / 280f).coerceIn(0f, 0.92f)
                ballColor = "white"
            }
            else -> {
                rawX = -1f
                rawY = -1f
                rawConfidence = 0f
                ballColor = "unknown"
            }
        }

        val (measX, measY) = if (rawX < 0f) {
            estX to estY
        } else {
            when (((rotationDegrees % 360) + 360) % 360) {
                90 -> (1f - rawY) to rawX
                180 -> (1f - rawX) to (1f - rawY)
                270 -> rawY to (1f - rawX)
                else -> rawX to rawY
            }
        }

        val threshold = if (_detectionState.value.detected) minConfidence * 0.65f else minConfidence
        val detected = rawConfidence >= threshold

        if (detected) {
            val dt = ((nowMs - lastDetectedMs).coerceIn(16L, 250L)) / 1000f
            val newVx = (measX - estX) / dt
            val newVy = (measY - estY) / dt
            estVx = estVx * 0.45f + newVx * 0.55f
            estVy = estVy * 0.45f + newVy * 0.55f
            estX = estX * 0.30f + measX * 0.70f
            estY = estY * 0.30f + measY * 0.70f
            lastDetectedMs = nowMs
            hits++
        } else {
            misses++
            // Coast briefly for <= 250ms, then mark lost
            val coasting = (nowMs - lastDetectedMs) < 250L && lastDetectedMs > 0L
            if (!coasting) {
                estVx *= 0.7f
                estVy *= 0.7f
            }
        }

        val inPitchZone = abs(estX - 0.5f) <= 0.20f && abs(estY - 0.5f) <= 0.25f
        val speed = hypot(estVx, estVy)
        val shotActive = detected && (!inPitchZone || speed > 0.35f)
        val targetZoom = if (shotActive) (1.6f + speed * 0.9f).coerceIn(1.6f, 2.8f) else 1.0f

        _detectionState.value = BallDetectionState(
            active = trackingEnabled,
            detected = detected,
            xNorm = estX,
            yNorm = estY,
            vxNorm = estVx,
            vyNorm = estVy,
            radiusNorm = 0.03f,
            confidence = rawConfidence,
            ballColor = ballColor,
            shotActive = shotActive,
            zoomFactor = targetZoom,
            fps = fpsSmooth,
            latencyMs = latencyMs,
            hits = hits,
            misses = misses,
            frameWidth = width,
            frameHeight = height,
            timestampMs = System.currentTimeMillis()
        )
    }
}
