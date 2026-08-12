package com.example.greentracecapstone.ar.detection

import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.camera.core.ImageProxy
import com.example.greentracecapstone.ar.camera.CameraFrameInfo
import com.example.greentracecapstone.ar.camera.CameraFrameListener
import com.example.greentracecapstone.ar.model.MarkerDetectionResult
import com.example.greentracecapstone.ar.model.MarkerPose

/**
 * Connects camera frames to ArUco detection and marker tracking.
 */
class MarkerDetectionPipeline(
    private val detector: MarkerDetector = MarkerDetector(),
    private val tracker: MarkerTracker = MarkerTracker(),
    private val onTrackingStateChanged: (isVisible: Boolean, placementPose: MarkerPose?) -> Unit
) : CameraFrameListener {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var lastVisible = false
    private var lastPose: MarkerPose? = null

    @Volatile
    var latestDetection: MarkerDetectionResult? = null
        private set

    override fun onFrame(imageProxy: ImageProxy, frameInfo: CameraFrameInfo) {
        if (!OpenCVInitializer.isReady()) {
            imageProxy.close()
            return
        }

        try {
            val detection = detector.detect(imageProxy, frameInfo)
            tracker.update(detection)
            latestDetection = tracker.getLastDetection()

            val visible = tracker.isMarkerVisible()
            val pose = tracker.getPlacementPose()
            if (visible != lastVisible || pose != lastPose) {
                Log.i(
                    TAG,
                    if (visible) {
                        "Tracking state: marker detected; pose available=${pose != null}"
                    } else {
                        "Tracking state: marker lost"
                    }
                )
                lastVisible = visible
                lastPose = pose
                mainHandler.post {
                    onTrackingStateChanged(visible, pose)
                }
            }
        } finally {
            imageProxy.close()
        }
    }

    fun release() {
        detector.release()
        tracker.reset()
        lastVisible = false
        lastPose = null
        latestDetection = null
    }

    fun getLastDetection() = tracker.getLastDetection()

    fun isMarkerVisible(): Boolean = tracker.isMarkerVisible()

    companion object {
        private const val TAG = "MarkerPipeline"
    }
}
