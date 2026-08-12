package com.example.greentracecapstone.ar.placement

import com.example.greentracecapstone.ar.model.MarkerPose
import com.example.greentracecapstone.ar.model.Vector3

/**
 * Computes world positions for trees along a straight row to the right of the marker.
 *
 * Tree 0 sits on the marker origin. Each subsequent tree is spaced by [spacingMeters]
 * along the marker's right axis.
 */
class DistanceCalculator {

    fun computeTreePosition(
        markerPose: MarkerPose,
        treeIndex: Int,
        spacingMeters: Float
    ): Vector3 {
        require(treeIndex >= 0) { "treeIndex must be >= 0" }
        require(spacingMeters > 0f) { "spacingMeters must be > 0" }

        val offset = markerPose.rightAxis.normalized() * spacingMeters * treeIndex.toFloat()
        return markerPose.position + offset
    }

    fun computeRowPositions(
        markerPose: MarkerPose,
        treeCount: Int,
        spacingMeters: Float
    ): List<Vector3> {
        require(treeCount >= 0) { "treeCount must be >= 0" }
        return (0 until treeCount).map { index ->
            computeTreePosition(markerPose, index, spacingMeters)
        }
    }
}
