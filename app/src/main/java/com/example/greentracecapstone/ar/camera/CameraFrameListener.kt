package com.example.greentracecapstone.ar.camera

import androidx.camera.core.ImageProxy

/**
 * Receives analyzed camera frames for marker detection.
 *
 * The listener must call [ImageProxy.close] when processing is finished.
 */
fun interface CameraFrameListener {
    fun onFrame(imageProxy: ImageProxy, frameInfo: CameraFrameInfo)
}
