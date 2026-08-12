package com.example.greentracecapstone.ar.model

/**
 * Snapshot of the current tree placement session.
 */
data class PlacementState(
    val trees: List<TreeInstance>,
    val spacingMeters: Float,
    val speciesName: String,
    val hasMarker: Boolean
) {
    val treeCount: Int get() = trees.size
    val canPlaceFirst: Boolean get() = hasMarker && trees.isEmpty()
    val canPlaceNext: Boolean get() = hasMarker && trees.isNotEmpty()
}
