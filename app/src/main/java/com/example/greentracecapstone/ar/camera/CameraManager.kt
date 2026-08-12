package com.example.greentracecapstone.ar.camera

import android.content.Context
import android.util.Log
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

/**
 * Manages the rear CameraX preview and delivers frames to [CameraFrameListener].
 */
class CameraManager(
    private val context: Context,
    private val lifecycleOwner: LifecycleOwner
) {

    private val cameraExecutor: ExecutorService = Executors.newSingleThreadExecutor()
    private val isBound = AtomicBoolean(false)
    private val analyzedFrameCount = AtomicLong(0)

    private var previewView: PreviewView? = null
    private var frameListener: CameraFrameListener? = null
    private var cameraProvider: ProcessCameraProvider? = null

    fun setFrameListener(listener: CameraFrameListener?) {
        frameListener = listener
    }

    /**
     * Attaches a full-screen preview inside [container] and starts the rear camera.
     */
    fun bind(container: ViewGroup) {
        if (!isBound.compareAndSet(false, true)) return

        previewView?.let { oldPreview ->
            (oldPreview.parent as? ViewGroup)?.removeView(oldPreview)
        }
        val preview = PreviewView(context).apply {
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
        previewView = preview
        // Preserve the renderer overlay and insert only the camera preview behind it.
        container.addView(preview, 0)

        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        cameraProviderFuture.addListener({
            try {
                val provider = cameraProviderFuture.get()
                cameraProvider = provider
                bindUseCases(provider, preview)
            } catch (exception: Exception) {
                Log.e(TAG, "Failed to bind camera", exception)
                isBound.set(false)
            }
        }, ContextCompat.getMainExecutor(context))
    }

    fun shutdown() {
        frameListener = null
        cameraProvider?.unbindAll()
        cameraProvider = null
        previewView = null
        isBound.set(false)
        cameraExecutor.shutdown()
    }

    private fun bindUseCases(provider: ProcessCameraProvider, previewView: PreviewView) {
        provider.unbindAll()

        val previewUseCase = Preview.Builder().build()
        previewUseCase.setSurfaceProvider(previewView.surfaceProvider)

        val imageAnalysis = ImageAnalysis.Builder()
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_YUV_420_888)
            .build()
            .also { analysis ->
                analysis.setAnalyzer(cameraExecutor, ::analyzeFrame)
            }

        provider.bindToLifecycle(
            lifecycleOwner,
            CameraSelector.DEFAULT_BACK_CAMERA,
            previewUseCase,
            imageAnalysis
        )
    }

    private fun analyzeFrame(imageProxy: ImageProxy) {
        val frameNumber = analyzedFrameCount.incrementAndGet()
        if (frameNumber == 1L || frameNumber % FRAME_LOG_INTERVAL == 0L) {
            Log.i(
                TAG,
                "Analysis frame #$frameNumber: ${imageProxy.width}x${imageProxy.height}, " +
                    "rotation=${imageProxy.imageInfo.rotationDegrees}, planes=${imageProxy.planes.size}"
            )
        }

        val listener = frameListener
        if (listener == null) {
            imageProxy.close()
            return
        }

        val frameInfo = CameraFrameInfo(
            width = imageProxy.width,
            height = imageProxy.height,
            rotationDegrees = imageProxy.imageInfo.rotationDegrees,
            timestampNs = imageProxy.imageInfo.timestamp
        )

        try {
            listener.onFrame(imageProxy, frameInfo)
        } catch (exception: Exception) {
            Log.e(TAG, "Frame listener failed", exception)
            imageProxy.close()
        }
    }

    companion object {
        private const val TAG = "CameraManager"
        private const val FRAME_LOG_INTERVAL = 120L
    }
}
