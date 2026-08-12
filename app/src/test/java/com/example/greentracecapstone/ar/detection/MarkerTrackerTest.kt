package com.example.greentracecapstone.ar.detection

import com.example.greentracecapstone.ar.model.MarkerDetectionResult
import com.example.greentracecapstone.ar.model.Vector3
import com.example.greentracecapstone.ar.rendering.ArMatrixUtils
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class MarkerTrackerTest {

    private lateinit var tracker: MarkerTracker

    private val sampleDetection = MarkerDetectionResult(
        markerId = 0,
        placementPose = MarkerDetector.MARKER_LOCAL_PLACEMENT_POSE,
        cameraPosition = Vector3(0f, 0f, 1f),
        cameraRightAxis = Vector3(1f, 0f, 0f),
        markerToCameraMatrix = ArMatrixUtils.buildMarkerToCameraMatrix(
            rotation = floatArrayOf(1f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 1f),
            translation = floatArrayOf(0f, 0f, 1f)
        ),
        imageWidth = 1280,
        imageHeight = 720
    )

    @Before
    fun setUp() {
        tracker = MarkerTracker(maxLostFrames = 2)
    }

    @Test
    fun detection_makesMarkerVisible() {
        val changed = tracker.update(sampleDetection)
        assertTrue(changed)
        assertTrue(tracker.isMarkerVisible())
        assertNotNull(tracker.getPlacementPose())
    }

    @Test
    fun briefLoss_keepsMarkerVisible() {
        tracker.update(sampleDetection)
        tracker.update(null)

        assertTrue(tracker.isMarkerVisible())
        assertNotNull(tracker.getPlacementPose())
    }

    @Test
    fun prolongedLoss_clearsMarker() {
        tracker.update(sampleDetection)
        tracker.update(null)
        tracker.update(null)
        val changed = tracker.update(null)

        assertTrue(changed)
        assertFalse(tracker.isMarkerVisible())
        assertNull(tracker.getPlacementPose())
    }
}
