package com.example.greentracecapstone.ar.detection

import com.example.greentracecapstone.ar.model.MarkerDetectionResult
import com.example.greentracecapstone.ar.model.MarkerPose

/**
 * Smooths marker detection and tolerates brief tracking loss.
 */
class MarkerTracker(
    private val maxLostFrames: Int = DEFAULT_MAX_LOST_FRAMES
) {

    private var framesWithoutDetection = 0
    private var isTracking = false
    private var placementPose: MarkerPose? = null
    private var lastDetection: MarkerDetectionResult? = null

    /**
     * @return true when the visible tracking state changed (for UI updates).
     */
    fun update(detection: MarkerDetectionResult?): Boolean {
        if (detection != null) {
            framesWithoutDetection = 0
            placementPose = detection.placementPose
            lastDetection = detection
            return setTracking(true)
        }

        framesWithoutDetection++
        if (framesWithoutDetection > maxLostFrames) {
            placementPose = null
            lastDetection = null
            return setTracking(false)
        }

        return false
    }

    fun isMarkerVisible(): Boolean = isTracking

    fun getPlacementPose(): MarkerPose? = placementPose

    fun getLastDetection(): MarkerDetectionResult? = lastDetection

    fun reset() {
        framesWithoutDetection = 0
        isTracking = false
        placementPose = null
        lastDetection = null
    }

    private fun setTracking(tracking: Boolean): Boolean {
        if (isTracking == tracking) return false
        isTracking = tracking
        return true
    }

    companion object {
        const val DEFAULT_MAX_LOST_FRAMES = 12
    }
}
