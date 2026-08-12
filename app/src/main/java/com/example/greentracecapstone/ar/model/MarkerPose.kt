package com.example.greentracecapstone.ar.model

/**
 * Pose of a detected ArUco marker in world space (meters).
 *
 * [rightAxis] is the marker's local +X axis in world coordinates and defines
 * the direction new trees are placed along the planting row.
 */
data class MarkerPose(
    val position: Vector3,
    val rightAxis: Vector3
)
