package com.example.greentracecapstone.ar.model

/**
 * Result of detecting the planting-origin ArUco marker in a single camera frame.
 */
data class MarkerDetectionResult(
    val markerId: Int,
    /** Marker-local pose used by [com.example.greentracecapstone.ar.placement.TreePlacementManager]. */
    val placementPose: MarkerPose,
    /** Marker center position relative to the camera (meters). */
    val cameraPosition: Vector3,
    /** Marker +X axis in camera coordinates (unit vector, meters direction). */
    val cameraRightAxis: Vector3,
    /** Column-major 4x4 transform from marker space to OpenCV camera space. */
    val markerToCameraMatrix: FloatArray,
    val imageWidth: Int,
    val imageHeight: Int
)
