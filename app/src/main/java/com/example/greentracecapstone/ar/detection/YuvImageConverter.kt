package com.example.greentracecapstone.ar.detection

import androidx.camera.core.ImageProxy
import com.example.greentracecapstone.ar.camera.CameraFrameInfo
import org.opencv.core.Core
import org.opencv.core.CvType
import org.opencv.core.Mat

/**
 * Converts CameraX YUV frames into grayscale Mats for ArUco detection.
 */
internal object YuvImageConverter {

    fun toGrayMat(imageProxy: ImageProxy, frameInfo: CameraFrameInfo): Mat {
        val width = imageProxy.width
        val height = imageProxy.height
        val yPlane = imageProxy.planes[0]
        val yBuffer = yPlane.buffer
        val rowStride = yPlane.rowStride
        val pixelStride = yPlane.pixelStride

        val grayMat = Mat(height, width, CvType.CV_8UC1)
        val matData = ByteArray(width * height)
        yBuffer.rewind()

        if (pixelStride == 1 && rowStride == width) {
            yBuffer.get(matData)
        } else {
            var outputIndex = 0
            for (row in 0 until height) {
                val rowStart = row * rowStride
                for (col in 0 until width) {
                    matData[outputIndex++] = yBuffer.get(rowStart + col * pixelStride)
                }
            }
        }
        grayMat.put(0, 0, matData)

        return rotateToDisplayOrientation(grayMat, frameInfo.rotationDegrees)
    }

    private fun rotateToDisplayOrientation(source: Mat, rotationDegrees: Int): Mat {
        return when (rotationDegrees) {
            90 -> {
                val rotated = Mat()
                Core.rotate(source, rotated, Core.ROTATE_90_CLOCKWISE)
                source.release()
                rotated
            }
            180 -> {
                val rotated = Mat()
                Core.rotate(source, rotated, Core.ROTATE_180)
                source.release()
                rotated
            }
            270 -> {
                val rotated = Mat()
                Core.rotate(source, rotated, Core.ROTATE_90_COUNTERCLOCKWISE)
                source.release()
                rotated
            }
            else -> source
        }
    }
}
