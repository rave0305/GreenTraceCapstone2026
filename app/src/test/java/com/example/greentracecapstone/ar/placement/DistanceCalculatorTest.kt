package com.example.greentracecapstone.ar.placement

import com.example.greentracecapstone.ar.model.MarkerPose
import com.example.greentracecapstone.ar.model.Vector3
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DistanceCalculatorTest {

    private val calculator = DistanceCalculator()

    private val markerPose = MarkerPose(
        position = Vector3(0f, 0f, 0f),
        rightAxis = Vector3(1f, 0f, 0f)
    )

    @Test
    fun firstTree_isOnMarkerOrigin() {
        val position = calculator.computeTreePosition(markerPose, treeIndex = 0, spacingMeters = 3f)
        assertEquals(0f, position.x, 0.0001f)
        assertEquals(0f, position.y, 0.0001f)
        assertEquals(0f, position.z, 0.0001f)
    }

    @Test
    fun secondTree_isSpacingMetersToTheRight() {
        val position = calculator.computeTreePosition(markerPose, treeIndex = 1, spacingMeters = 5f)
        assertEquals(5f, position.x, 0.0001f)
    }

    @Test
    fun rowPositions_followLinearSpacing() {
        val positions = calculator.computeRowPositions(markerPose, treeCount = 4, spacingMeters = 3f)
        assertEquals(4, positions.size)
        assertEquals(0f, positions[0].x, 0.0001f)
        assertEquals(3f, positions[1].x, 0.0001f)
        assertEquals(6f, positions[2].x, 0.0001f)
        assertEquals(9f, positions[3].x, 0.0001f)
    }
}
