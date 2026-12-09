package com.example.camera

import android.annotation.SuppressLint
import android.content.Context
import android.util.Size
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.FileOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import com.example.domain.model.RecordingStatus
import java.io.File
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class CameraController(
    private val context: Context,
    private val analyzer: BallTrackerAnalyzer
) {
    private var cameraProvider: ProcessCameraProvider? = null
    private var videoCapture: VideoCapture<Recorder>? = null
    private var activeRecording: Recording? = null
    private val analysisExecutor: ExecutorService = Executors.newSingleThreadExecutor()

    fun bindCamera(
        lifecycleOwner: LifecycleOwner,
        previewView: PreviewView,
        useFrontCamera: Boolean,
        targetResolution: String,
        onReady: (Int, Int) -> Unit,
        onError: (String) -> Unit
    ) {
        val providerFuture = ProcessCameraProvider.getInstance(context)
        providerFuture.addListener({
            if (lifecycleOwner.lifecycle.currentState == Lifecycle.State.DESTROYED) {
                return@addListener
            }
            try {
                val provider = providerFuture.get()
                cameraProvider = provider
                provider.unbindAll()

                val targetSize = when (targetResolution) {
                    "1920x1080" -> Size(1920, 1080)
                    "640x480" -> Size(640, 480)
                    else -> Size(1280, 720)
                }

                val resSelector = ResolutionSelector.Builder()
                    .setResolutionStrategy(
                        ResolutionStrategy(
                            targetSize,
                            ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER
                        )
                    )
                    .build()

                val preview = Preview.Builder()
                    .setResolutionSelector(resSelector)
                    .build()
                    .also { it.surfaceProvider = previewView.surfaceProvider }

                val imageAnalysis = ImageAnalysis.Builder()
                    .setResolutionSelector(resSelector)
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                    .also { it.setAnalyzer(analysisExecutor, analyzer) }

                val quality = when (targetResolution) {
                    "1920x1080" -> Quality.FHD
                    "640x480" -> Quality.SD
                    else -> Quality.HD
                }
                val recorder = Recorder.Builder()
                    .setQualitySelector(QualitySelector.from(quality))
                    .build()
                val vc = VideoCapture.withOutput(recorder)

                val selector = if (useFrontCamera) {
                    CameraSelector.DEFAULT_FRONT_CAMERA
                } else {
                    CameraSelector.DEFAULT_BACK_CAMERA
                }

                // Attempt full 3-usecase bind (Preview + Analysis + VideoCapture); fall back cleanly on
                // LIMITED/LEGACY Camera2 devices that only support 2 concurrent streams.
                val boundFull = runCatching {
                    provider.bindToLifecycle(lifecycleOwner, selector, preview, imageAnalysis, vc)
                    videoCapture = vc
                    true
                }.getOrElse { false }

                if (!boundFull) {
                    provider.unbindAll()
                    val boundVideo = runCatching {
                        provider.bindToLifecycle(lifecycleOwner, selector, preview, vc)
                        videoCapture = vc
                        true
                    }.getOrElse { false }

                    if (!boundVideo) {
                        provider.unbindAll()
                        videoCapture = null
                        val boundAnalysis = runCatching {
                            provider.bindToLifecycle(lifecycleOwner, selector, preview, imageAnalysis)
                            true
                        }.getOrElse { false }

                        if (!boundAnalysis) {
                            provider.unbindAll()
                            provider.bindToLifecycle(lifecycleOwner, selector, preview)
                        }
                    }
                }
                onReady(targetSize.width, targetSize.height)
            } catch (e: Exception) {
                onError(e.message ?: "Unable to start CameraX")
            }
        }, ContextCompat.getMainExecutor(context))
    }

    fun unbind() {
        runCatching {
            activeRecording?.stop()
            activeRecording = null
            videoCapture = null
            cameraProvider?.unbindAll()
        }
    }

    @SuppressLint("MissingPermission")
    fun startRecording(
        outputFile: File,
        hasAudioPermission: Boolean,
        onStatusChanged: (RecordingStatus, String?) -> Unit
    ) {
        val vc = videoCapture ?: run {
            onStatusChanged(RecordingStatus.ERROR, "Video capture unavailable — start Phone Camera first")
            return
        }
        if (activeRecording != null) return

        try {
            onStatusChanged(RecordingStatus.STARTING, null)
            outputFile.parentFile?.mkdirs()
            val outputOptions = FileOutputOptions.Builder(outputFile).build()
            var pending = vc.output.prepareRecording(context, outputOptions)
            if (hasAudioPermission) {
                pending = pending.withAudioEnabled()
            }

            activeRecording = pending.start(ContextCompat.getMainExecutor(context)) { event ->
                when (event) {
                    is VideoRecordEvent.Start -> onStatusChanged(RecordingStatus.RECORDING, null)
                    is VideoRecordEvent.Pause -> onStatusChanged(RecordingStatus.PAUSED, null)
                    is VideoRecordEvent.Resume -> onStatusChanged(RecordingStatus.RECORDING, null)
                    is VideoRecordEvent.Finalize -> {
                        activeRecording = null
                        if (event.hasError()) {
                            onStatusChanged(RecordingStatus.ERROR, "Recording failed (${event.error})")
                        } else {
                            onStatusChanged(RecordingStatus.IDLE, "Saved ${outputFile.name}")
                        }
                    }
                }
            }
        } catch (e: Exception) {
            activeRecording = null
            onStatusChanged(RecordingStatus.ERROR, e.localizedMessage ?: "Unable to start MP4 recording")
        }
    }

    fun pauseRecording() {
        runCatching { activeRecording?.pause() }
    }

    fun resumeRecording() {
        runCatching { activeRecording?.resume() }
    }

    fun stopRecording(onStopping: () -> Unit) {
        val rec = activeRecording ?: return
        runCatching {
            onStopping()
            rec.stop()
        }
    }

    fun shutdown() {
        unbind()
        runCatching { analysisExecutor.shutdown() }
    }
}
