package com.example.greentracecapstone.ar.camera

/**
 * Portable description of a camera frame for the detection pipeline.
 *
 * The raw pixel buffer stays platform-specific; this metadata can be shared with a web client.
 */
data class CameraFrameInfo(
    val width: Int,
    val height: Int,
    val rotationDegrees: Int,
    val timestampNs: Long
)
