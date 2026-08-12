package com.example.greentracecapstone.ar.detection

import android.util.Log
import android.os.SystemClock
import androidx.camera.core.ImageProxy
import com.example.greentracecapstone.ar.camera.CameraFrameInfo
import com.example.greentracecapstone.ar.model.MarkerDetectionResult
import com.example.greentracecapstone.ar.model.MarkerPose
import com.example.greentracecapstone.ar.model.Vector3
import com.example.greentracecapstone.ar.rendering.ArMatrixUtils
import org.opencv.calib3d.Calib3d
import org.opencv.core.CvType
import org.opencv.core.Mat
import org.opencv.core.MatOfDouble
import org.opencv.core.MatOfPoint2f
import org.opencv.core.MatOfPoint3f
import org.opencv.core.Point
import org.opencv.objdetect.ArucoDetector
import org.opencv.objdetect.DetectorParameters
import org.opencv.objdetect.Objdetect
import kotlin.math.tan

/**
 * Detects a single ArUco marker and estimates its pose for tree placement.
 *
 * Default target: DICT_4X4_50, marker ID 0. Print one marker and place it on the ground.
 */
class MarkerDetector(
    private val targetMarkerId: Int = TARGET_MARKER_ID,
    private val markerLengthMeters: Double = DEFAULT_MARKER_LENGTH_METERS,
    private val dictionaryId: Int = Objdetect.DICT_4X4_50
) {

    private val detector = ArucoDetector(
        Objdetect.getPredefinedDictionary(dictionaryId),
        DetectorParameters()
    )

    private val distCoeffs = MatOfDouble(0.0, 0.0, 0.0, 0.0, 0.0)
    private var cameraMatrix: Mat? = null
    private var lastImageWidth = 0
    private var lastImageHeight = 0
    private var lastNoCandidateLogMs = 0L
    private var lastIdsLogMs = 0L
    private var lastPoseLogMs = 0L

    fun detect(imageProxy: ImageProxy, frameInfo: CameraFrameInfo): MarkerDetectionResult? {
        if (!OpenCVInitializer.isReady()) return null

        val grayMat = YuvImageConverter.toGrayMat(imageProxy, frameInfo)
        return try {
            detectInGrayMat(grayMat)
        } finally {
            grayMat.release()
        }
    }

    private fun detectInGrayMat(grayMat: Mat): MarkerDetectionResult? {
        val corners = mutableListOf<Mat>()
        val ids = Mat()
        detector.detectMarkers(grayMat, corners, ids)

        if (ids.empty() || corners.isEmpty()) {
            logRateLimited(
                lastLogTimeMs = lastNoCandidateLogMs,
                updateLastLogTime = { lastNoCandidateLogMs = it },
                message = "No ArUco candidates in ${grayMat.cols()}x${grayMat.rows()} frame"
            )
            ids.release()
            releaseCorners(corners)
            return null
        }

        val idValues = IntArray(ids.rows())
        val valuesRead = ids.get(0, 0, idValues)
        logRateLimited(
            lastLogTimeMs = lastIdsLogMs,
            updateLastLogTime = { lastIdsLogMs = it },
            message = "ArUco candidates=${corners.size}, ids=${idValues.contentToString()}, " +
                "valuesRead=$valuesRead, target=$targetMarkerId"
        )
        val markerIndex = idValues.indexOf(targetMarkerId)
        ids.release()

        if (markerIndex < 0) {
            Log.w(TAG, "ArUco marker(s) found, but target ID $targetMarkerId was absent")
            releaseCorners(corners)
            return null
        }

        val markerCorners = corners[markerIndex]
        releaseCorners(corners, skipIndex = markerIndex)

        return try {
            estimateMarkerPose(grayMat.cols(), grayMat.rows(), markerCorners)
        } finally {
            markerCorners.release()
        }
    }

    private fun estimateMarkerPose(
        imageWidth: Int,
        imageHeight: Int,
        markerCorners: Mat
    ): MarkerDetectionResult? {
        val imagePoints = createImagePoints(markerCorners) ?: return null
        val cameraMatrix = getCameraMatrix(imageWidth, imageHeight)
        val rvec = Mat()
        val tvec = Mat()
        val rotationMatrix = Mat()
        val objectPoints = buildMarkerObjectPoints(markerLengthMeters)

        return try {
            val solved = Calib3d.solvePnP(
                objectPoints,
                imagePoints,
                cameraMatrix,
                distCoeffs,
                rvec,
                tvec
            )

            if (!solved) {
                Log.w(TAG, "solvePnP returned false for marker ID $targetMarkerId")
                return null
            }

            val translation = DoubleArray(3)
            tvec.get(0, 0, translation)

            Calib3d.Rodrigues(rvec, rotationMatrix)

            logRateLimited(
                lastLogTimeMs = lastPoseLogMs,
                updateLastLogTime = { lastPoseLogMs = it },
                message = "Pose solved for marker ID $targetMarkerId: " +
                    "t=[${translation[0]}, ${translation[1]}, ${translation[2]}] m"
            )

            val rotation = FloatArray(9)
            for (row in 0 until 3) {
                rotation[row * 3] = rotationMatrix.get(row, 0)[0].toFloat()
                rotation[row * 3 + 1] = rotationMatrix.get(row, 1)[0].toFloat()
                rotation[row * 3 + 2] = rotationMatrix.get(row, 2)[0].toFloat()
            }

            val rightAxis = Vector3(
                x = rotation[0],
                y = rotation[3],
                z = rotation[6]
            ).normalized()

            val markerToCameraMatrix = ArMatrixUtils.buildMarkerToCameraMatrix(
                rotation = rotation,
                translation = floatArrayOf(
                    translation[0].toFloat(),
                    translation[1].toFloat(),
                    translation[2].toFloat()
                )
            )

            MarkerDetectionResult(
                markerId = targetMarkerId,
                placementPose = MARKER_LOCAL_PLACEMENT_POSE,
                cameraPosition = Vector3(
                    x = translation[0].toFloat(),
                    y = translation[1].toFloat(),
                    z = translation[2].toFloat()
                ),
                cameraRightAxis = rightAxis,
                markerToCameraMatrix = markerToCameraMatrix,
                imageWidth = imageWidth,
                imageHeight = imageHeight
            )
        } catch (exception: Exception) {
            Log.e(TAG, "Pose estimation failed", exception)
            null
        } finally {
            rvec.release()
            tvec.release()
            rotationMatrix.release()
            objectPoints.release()
            imagePoints.release()
        }
    }

    /**
     * ArUco returns marker corners as a generic [Mat]. solvePnP requires exactly four
     * CV_32FC2 image points, so validate and copy them into an owned MatOfPoint2f.
     */
    private fun createImagePoints(markerCorners: Mat): MatOfPoint2f? {
        val cornerCount = markerCorners.checkVector(2, CvType.CV_32F)
        if (cornerCount != MARKER_CORNER_COUNT) {
            Log.w(
                TAG,
                "Rejected marker corners: count=$cornerCount, rows=${markerCorners.rows()}, " +
                    "cols=${markerCorners.cols()}, type=${markerCorners.type()}"
            )
            return null
        }

        val coordinates = FloatArray(MARKER_CORNER_COUNT * COORDINATES_PER_POINT)
        // CV_32FC2 stores four matrix elements with two channels each. OpenCV's
        // return value counts the matrix elements read, while the destination is
        // populated with all eight flattened channel values.
        if (markerCorners.get(0, 0, coordinates) <= 0) {
            Log.w(TAG, "Rejected marker corners: unable to read ${coordinates.size} coordinates")
            return null
        }

        return MatOfPoint2f(
            Point(coordinates[0].toDouble(), coordinates[1].toDouble()),
            Point(coordinates[2].toDouble(), coordinates[3].toDouble()),
            Point(coordinates[4].toDouble(), coordinates[5].toDouble()),
            Point(coordinates[6].toDouble(), coordinates[7].toDouble())
        )
    }

    private fun buildMarkerObjectPoints(markerLengthMeters: Double): MatOfPoint3f {
        val half = markerLengthMeters / 2.0
        val objectPoints = MatOfPoint3f()
        objectPoints.fromArray(
            org.opencv.core.Point3(-half, half, 0.0),
            org.opencv.core.Point3(half, half, 0.0),
            org.opencv.core.Point3(half, -half, 0.0),
            org.opencv.core.Point3(-half, -half, 0.0)
        )
        return objectPoints
    }

    private fun getCameraMatrix(imageWidth: Int, imageHeight: Int): Mat {
        if (imageWidth != lastImageWidth || imageHeight != lastImageHeight || cameraMatrix == null) {
            lastImageWidth = imageWidth
            lastImageHeight = imageHeight
            cameraMatrix?.release()
            cameraMatrix = buildApproximateCameraMatrix(imageWidth, imageHeight)
        }
        return cameraMatrix!!
    }

    private fun buildApproximateCameraMatrix(imageWidth: Int, imageHeight: Int): Mat {
        val focalLength = imageWidth / (2.0 * tan(Math.toRadians(DEFAULT_HORIZONTAL_FOV_DEGREES / 2.0)))
        val matrix = Mat(3, 3, CvType.CV_64FC1)
        matrix.put(
            0,
            0,
            focalLength,
            0.0,
            imageWidth / 2.0,
            0.0,
            focalLength,
            imageHeight / 2.0,
            0.0,
            0.0,
            1.0
        )
        return matrix
    }

    private fun releaseCorners(corners: List<Mat>, skipIndex: Int = -1) {
        corners.forEachIndexed { index, corner ->
            if (index != skipIndex) {
                corner.release()
            }
        }
    }

    fun release() {
        cameraMatrix?.release()
        cameraMatrix = null
        distCoeffs.release()
    }

    private fun logRateLimited(
        lastLogTimeMs: Long,
        updateLastLogTime: (Long) -> Unit,
        message: String
    ) {
        val now = SystemClock.elapsedRealtime()
        if (now - lastLogTimeMs >= LOG_INTERVAL_MS) {
            updateLastLogTime(now)
            Log.i(TAG, message)
        }
    }

    companion object {
        const val TARGET_MARKER_ID = 0
        /**
         * Physical width of the detected black ArUco square, excluding the white
         * paper margin. This must match the printed marker for metric AR placement.
         */
        const val DEFAULT_MARKER_LENGTH_METERS = 0.075
        const val DEFAULT_HORIZONTAL_FOV_DEGREES = 63.0

        private const val MARKER_CORNER_COUNT = 4
        private const val COORDINATES_PER_POINT = 2

        private const val TAG = "MarkerDetector"
        private const val LOG_INTERVAL_MS = 2_000L

        /** Trees are laid out in marker-local coordinates (meters on the marker plane). */
        val MARKER_LOCAL_PLACEMENT_POSE = MarkerPose(
            position = Vector3(0f, 0f, 0f),
            rightAxis = Vector3(1f, 0f, 0f)
        )
    }
}
