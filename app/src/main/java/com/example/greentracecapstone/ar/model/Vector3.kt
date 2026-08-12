package com.example.greentracecapstone.ar.model

/**
 * Platform-agnostic 3D vector. Mirrors what a future web client would use with Three.js vectors.
 */
data class Vector3(
    val x: Float,
    val y: Float,
    val z: Float
) {
    operator fun plus(other: Vector3): Vector3 {
        return Vector3(x + other.x, y + other.y, z + other.z)
    }

    operator fun times(scalar: Float): Vector3 {
        return Vector3(x * scalar, y * scalar, z * scalar)
    }

    fun normalized(): Vector3 {
        val length = kotlin.math.sqrt(x * x + y * y + z * z)
        if (length == 0f) return this
        return Vector3(x / length, y / length, z / length)
    }
}
