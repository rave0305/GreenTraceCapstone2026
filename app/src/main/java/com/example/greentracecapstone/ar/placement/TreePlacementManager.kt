package com.example.greentracecapstone.ar.placement

import com.example.greentracecapstone.ar.model.MarkerPose
import com.example.greentracecapstone.ar.model.PlacementState
import com.example.greentracecapstone.ar.model.TreeInstance

/**
 * Manages tree placement along a row starting at a detected ArUco marker.
 *
 * [placeFirstTree] places Tree A on the marker. [placeNextTree] adds each
 * subsequent position one spacing interval farther along the row.
 */
class TreePlacementManager(
    private val distanceCalculator: DistanceCalculator = DistanceCalculator()
) {

    private var markerPose: MarkerPose? = null
    private var spacingMeters: Float = 3f
    private var speciesName: String = "Narra"
    private val trees = mutableListOf<TreeInstance>()

    fun updateMarkerPose(pose: MarkerPose?) {
        markerPose = pose
    }

    fun updateSpacing(spacingMeters: Float) {
        this.spacingMeters = spacingMeters
    }

    fun updateSpecies(speciesName: String) {
        this.speciesName = speciesName
    }

    fun getState(): PlacementState {
        return PlacementState(
            trees = trees.toList(),
            spacingMeters = spacingMeters,
            speciesName = speciesName,
            hasMarker = markerPose != null
        )
    }

    fun placeFirstTree(): PlacementResult {
        val pose = markerPose ?: return PlacementResult.Error(PlacementError.NO_MARKER)
        if (trees.isNotEmpty()) {
            return PlacementResult.Error(PlacementError.ALREADY_PLACED)
        }

        trees.add(createTree(pose, index = 0))
        return PlacementResult.Success(getState())
    }

    fun placeNextTree(): PlacementResult {
        val pose = markerPose ?: return PlacementResult.Error(PlacementError.NO_MARKER)
        if (trees.isEmpty()) {
            return PlacementResult.Error(PlacementError.NO_TREES_TO_EXTEND)
        }

        trees.add(createTree(pose, index = trees.size))
        return PlacementResult.Success(getState())
    }

    fun reset(): PlacementState {
        trees.clear()
        return getState()
    }

    private fun createTree(markerPose: MarkerPose, index: Int): TreeInstance {
        return TreeInstance(
            index = index,
            position = distanceCalculator.computeTreePosition(
                markerPose = markerPose,
                treeIndex = index,
                spacingMeters = spacingMeters
            ),
            speciesName = speciesName
        )
    }
}
