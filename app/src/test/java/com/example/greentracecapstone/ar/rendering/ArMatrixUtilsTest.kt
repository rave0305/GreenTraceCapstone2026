package com.example.greentracecapstone.ar.rendering

import com.example.greentracecapstone.ar.model.Vector3
import org.junit.Assert.assertEquals
import org.junit.Test

class ArMatrixUtilsTest {

    @Test
    fun calculateCenterCropHorizontalFov_matchesFocalLengthAfterPortraitCrop() {
        val fov = ArMatrixUtils.calculateCenterCropHorizontalFov(
            sourceHorizontalFovDegrees = 63.0,
            sourceAspect = 4.0 / 3.0,
            viewportAspect = 9.0 / 16.0
        )

        assertEquals(29.0, fov, 0.2)
    }

    @Test
    fun calculateCenterCropHorizontalFov_keepsSourceFovForWiderViewport() {
        val fov = ArMatrixUtils.calculateCenterCropHorizontalFov(
            sourceHorizontalFovDegrees = 63.0,
            sourceAspect = 4.0 / 3.0,
            viewportAspect = 16.0 / 9.0
        )

        assertEquals(63.0, fov, 0.0001)
    }

    @Test
    fun buildTreeTransform_placesTreeAlongMarkerXAxis() {
        val markerToCamera = ArMatrixUtils.buildMarkerToCameraMatrix(
            rotation = floatArrayOf(1f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 1f),
            translation = floatArrayOf(0f, 0f, 2f)
        )

        val matrix = ArMatrixUtils.buildTreeTransform(
            markerToCamera = markerToCamera,
            treeLocalPosition = Vector3(3f, 0f, 0f),
            scale = 1f
        )

        assertEquals(3f, matrix[12], 0.0001f)
        assertEquals(0f, matrix[13], 0.0001f)
        assertEquals(-2f, matrix[14], 0.0001f)
    }

    @Test
    fun buildTreeTransform_rotatesModelToMatchMarkerVerticalAxis() {
        val markerToCamera = ArMatrixUtils.buildMarkerToCameraMatrix(
            rotation = floatArrayOf(1f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 1f),
            translation = floatArrayOf(0f, 0f, 2f)
        )

        val matrix = ArMatrixUtils.buildTreeTransform(
            markerToCamera = markerToCamera,
            treeLocalPosition = Vector3(0f, 0f, 0f),
            scale = 1f
        )

        assertEquals(-1f, matrix[5], 0.0001f)
        assertEquals(-1f, matrix[10], 0.0001f)
    }

    @Test
    fun buildTreeTransform_offsetsTreeBaseBelowHeadHeightMarker() {
        val markerToCamera = ArMatrixUtils.buildMarkerToCameraMatrix(
            rotation = floatArrayOf(1f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 1f),
            translation = floatArrayOf(0f, 0f, 2f)
        )

        val matrix = ArMatrixUtils.buildTreeTransform(
            markerToCamera = markerToCamera,
            treeLocalPosition = Vector3(0f, 0f, 0f),
            scale = 1f,
            groundOffsetFromMarkerMeters = 1.5f
        )

        assertEquals(-1.5f, matrix[13], 0.0001f)
    }
}
