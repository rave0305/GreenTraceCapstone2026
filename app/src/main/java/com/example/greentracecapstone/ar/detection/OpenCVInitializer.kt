package com.example.greentracecapstone.ar.detection

import android.util.Log
import org.opencv.android.OpenCVLoader
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Loads the OpenCV native library once for marker detection.
 */
object OpenCVInitializer {

    private val initialized = AtomicBoolean(false)

    fun init(): Boolean {
        if (initialized.get()) return true
        return try {
            val success = OpenCVLoader.initLocal()
            if (success) {
                initialized.set(true)
                Log.i(TAG, "OpenCV loaded successfully")
            } else {
                Log.e(TAG, "OpenCV initialization failed")
            }
            success
        } catch (exception: Exception) {
            Log.e(TAG, "OpenCV initialization error", exception)
            false
        }
    }

    fun isReady(): Boolean = initialized.get()

    private const val TAG = "OpenCVInitializer"
}
