package com.example.greentracecapstone.ar.model

/**
 * A single tree placed in the AR scene.
 */
data class TreeInstance(
    val index: Int,
    val position: Vector3,
    val speciesName: String
)
