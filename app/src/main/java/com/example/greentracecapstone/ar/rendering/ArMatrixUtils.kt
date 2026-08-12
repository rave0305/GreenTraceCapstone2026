package com.example.greentracecapstone.ar.rendering

import com.example.greentracecapstone.ar.model.Vector3
import kotlin.math.atan
import kotlin.math.tan

/**
 * Matrix math shared between Android (Filament) and future web (Three.js) renderers.
 */
object ArMatrixUtils {

    private val OPEN_CV_TO_FILAMENT = floatArrayOf(
        1f, 0f, 0f, 0f,
        0f, -1f, 0f, 0f,
        0f, 0f, -1f, 0f,
        0f, 0f, 0f, 1f
    )

    fun buildMarkerToCameraMatrix(rotation: FloatArray, translation: FloatArray): FloatArray {
        return floatArrayOf(
            rotation[0], rotation[3], rotation[6], 0f,
            rotation[1], rotation[4], rotation[7], 0f,
            rotation[2], rotation[5], rotation[8], 0f,
            translation[0], translation[1], translation[2], 1f
        )
    }

    fun buildTranslationMatrix(position: Vector3): FloatArray {
        return floatArrayOf(
            1f, 0f, 0f, 0f,
            0f, 1f, 0f, 0f,
            0f, 0f, 1f, 0f,
            position.x, position.y, position.z, 1f
        )
    }

    fun buildScaleMatrix(scale: Float): FloatArray {
        return floatArrayOf(
            scale, 0f, 0f, 0f,
            0f, scale, 0f, 0f,
            0f, 0f, scale, 0f,
            0f, 0f, 0f, 1f
        )
    }

    fun buildRotationXMatrix180(): FloatArray {
        return floatArrayOf(
            1f, 0f, 0f, 0f,
            0f, -1f, 0f, 0f,
            0f, 0f, -1f, 0f,
            0f, 0f, 0f, 1f
        )
    }

    fun multiply(a: FloatArray, b: FloatArray): FloatArray {
        val result = FloatArray(16)
        for (column in 0 until 4) {
            for (row in 0 until 4) {
                var sum = 0f
                for (index in 0 until 4) {
                    sum += a[row + index * 4] * b[index + column * 4]
                }
                result[row + column * 4] = sum
            }
        }
        return result
    }

    fun convertOpenCvToFilament(matrix: FloatArray): FloatArray {
        return multiply(multiply(OPEN_CV_TO_FILAMENT, matrix), OPEN_CV_TO_FILAMENT)
    }

    /**
     * Converts the camera frame's horizontal field of view to the effective
     * horizontal field of view after a center-crop into the preview viewport.
     * Keeping this projection consistent with solvePnP preserves real-world meters.
     */
    fun calculateCenterCropHorizontalFov(
        sourceHorizontalFovDegrees: Double,
        sourceAspect: Double,
        viewportAspect: Double
    ): Double {
        require(sourceHorizontalFovDegrees in 0.0..180.0)
        require(sourceAspect > 0.0)
        require(viewportAspect > 0.0)

        val sourceHalfFovRadians = Math.toRadians(sourceHorizontalFovDegrees / 2.0)
        val cropRatio = (viewportAspect / sourceAspect).coerceAtMost(1.0)
        return Math.toDegrees(2.0 * atan(tan(sourceHalfFovRadians) * cropRatio))
    }

    fun buildTreeTransform(
        markerToCamera: FloatArray,
        treeLocalPosition: Vector3,
        scale: Float,
        groundOffsetFromMarkerMeters: Float = 0f
    ): FloatArray {
        val groundedPosition = treeLocalPosition + Vector3(
            x = 0f,
            y = groundOffsetFromMarkerMeters,
            z = 0f
        )
        val localTransform = multiply(
            buildTranslationMatrix(groundedPosition),
            multiply(
                buildRotationXMatrix180(),
                buildScaleMatrix(scale)
            )
        )
        return convertOpenCvToFilament(multiply(markerToCamera, localTransform))
    }
}
