package com.example.greentracecapstone.ar.rendering

import android.content.Context
import android.util.Log
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.lifecycle.LifecycleOwner
import com.example.greentracecapstone.ar.detection.MarkerDetectionPipeline
import com.example.greentracecapstone.ar.detection.MarkerDetector
import com.example.greentracecapstone.ar.model.MarkerDetectionResult
import com.example.greentracecapstone.ar.model.TreeInstance
import com.example.greentracecapstone.ar.model.Vector3
import com.google.android.filament.Camera
import com.google.android.filament.gltfio.FilamentAsset
import dev.romainguy.kotlin.math.Float4
import dev.romainguy.kotlin.math.Mat4
import io.github.sceneview.SceneView
import io.github.sceneview.node.ModelNode

/**
 * Renders [TREE_MODEL_PATH] instances with SceneView over the CameraX preview.
 *
 * SceneView owns the Filament engine, swap chain, frame loop, model loaders, and their lifecycle.
 * This class only adapts the marker transform and placement state to SceneView model nodes.
 */
class TreeRenderer(
    context: Context,
    parent: ViewGroup
) {

    private val sceneView = SceneView(
        context = context,
        cameraManipulator = null,
        isOpaque = false,
        sharedActivity = context as? ComponentActivity,
        sharedLifecycle = (context as? LifecycleOwner)?.lifecycle
    ).apply {
        layoutParams = FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )
        // Keep the transparent 3D surface above CameraX but below regular activity controls.
        setZOrderMediaOverlay(true)
        cameraNode.transform = Mat4()
    }

    private var treeModel: FilamentAsset? = null
    private val treeNodes = mutableListOf<ModelNode>()

    @Volatile
    private var placedTrees: List<TreeInstance> = emptyList()

    private var markerDetectionPipeline: MarkerDetectionPipeline? = null

    @Volatile
    private var markerDetection: MarkerDetectionResult? = null

    init {
        parent.addView(sceneView)
        sceneView.onFrame = {
            updateTreeTransforms()
            updateCameraProjection()
        }
    }

    fun loadTreeModel(): Boolean {
        return try {
            treeModel = sceneView.modelLoader.createModel(TREE_MODEL_PATH)
            syncTreeNodeCount(placedTrees.size)
            true
        } catch (exception: Exception) {
            Log.e(TAG, "Failed to load $TREE_MODEL_PATH", exception)
            false
        }
    }

    fun attachMarkerPipeline(pipeline: MarkerDetectionPipeline) {
        markerDetectionPipeline = pipeline
    }

    fun updatePlacedTrees(trees: List<TreeInstance>) {
        placedTrees = trees
        syncTreeNodeCount(trees.size)
    }

    fun updateRenderState(trees: List<TreeInstance>, detection: MarkerDetectionResult?) {
        placedTrees = trees
        markerDetection = detection
        syncTreeNodeCount(trees.size)
    }

    fun destroy() {
        sceneView.onFrame = null
        treeNodes.clear()
        treeModel = null
        (sceneView.parent as? ViewGroup)?.removeView(sceneView)
        sceneView.destroy()
    }

    private fun syncTreeNodeCount(desiredCount: Int) {
        val model = treeModel ?: return

        while (treeNodes.size < desiredCount) {
            val instance = sceneView.modelLoader.createInstance(model) ?: break
            val node = ModelNode(
                modelInstance = instance,
                autoAnimate = false
            )
            sceneView.addChildNode(node)
            treeNodes.add(node)
        }

        while (treeNodes.size > desiredCount) {
            val node = treeNodes.removeAt(treeNodes.lastIndex)
            sceneView.removeChildNode(node)
            node.destroy()
        }
    }

    private fun updateTreeTransforms() {
        val detection = markerDetectionPipeline?.latestDetection ?: markerDetection ?: return

        placedTrees.forEachIndexed { index, tree ->
            val node = treeNodes.getOrNull(index) ?: return@forEachIndexed
            val matrix = ArMatrixUtils.buildTreeTransform(
                markerToCamera = detection.markerToCameraMatrix,
                treeLocalPosition = calibratedTreePosition(tree.position),
                scale = TREE_DISPLAY_SCALE,
                groundOffsetFromMarkerMeters = TREE_GROUND_OFFSET_FROM_MARKER_METERS
            )
            node.transform = matrix.toSceneViewTransform()
        }
    }

    private fun calibratedTreePosition(position: Vector3): Vector3 {
        return Vector3(
            x = position.x * HORIZONTAL_DISTANCE_CALIBRATION,
            y = position.y,
            z = position.z * HORIZONTAL_DISTANCE_CALIBRATION
        )
    }

    private fun updateCameraProjection() {
        val viewWidth = sceneView.width
        val viewHeight = sceneView.height
        if (viewWidth <= 0 || viewHeight <= 0) return

        val detection = markerDetectionPipeline?.latestDetection ?: markerDetection
        val aspect = viewWidth.toDouble() / viewHeight.toDouble()
        val horizontalFov = if (detection != null) {
            val sourceAspect = detection.imageWidth.toDouble() / detection.imageHeight.toDouble()
            ArMatrixUtils.calculateCenterCropHorizontalFov(
                sourceHorizontalFovDegrees = MarkerDetector.DEFAULT_HORIZONTAL_FOV_DEGREES,
                sourceAspect = sourceAspect,
                viewportAspect = aspect
            )
        } else {
            MarkerDetector.DEFAULT_HORIZONTAL_FOV_DEGREES
        }

        sceneView.cameraNode.setProjection(
            fovInDegrees = horizontalFov,
            near = NEAR_PLANE,
            far = FAR_PLANE,
            direction = Camera.Fov.HORIZONTAL,
            aspect = aspect
        )
    }

    private fun FloatArray.toSceneViewTransform(): Mat4 {
        require(size == MATRIX_ELEMENT_COUNT) { "A 4x4 transform requires 16 values" }
        return Mat4(
            Float4(this[0], this[1], this[2], this[3]),
            Float4(this[4], this[5], this[6], this[7]),
            Float4(this[8], this[9], this[10], this[11]),
            Float4(this[12], this[13], this[14], this[15])
        )
    }

    companion object {
        const val TREE_MODEL_PATH = "models/tree.glb"
        // The GLB is 3.1227905 units tall. Render it as a realistic 10 m tree.
        private const val TREE_MODEL_MIN_Y = -0.05404418f
        private const val TREE_MODEL_MAX_Y = 3.0687463f
        private const val TARGET_TREE_HEIGHT_METERS = 10f
        private const val TREE_DISPLAY_SCALE =
            TARGET_TREE_HEIGHT_METERS / (TREE_MODEL_MAX_Y - TREE_MODEL_MIN_Y)

        // The marker is normally attached at Filipino average head height (5 ft).
        // Marker-local Y is inverted when converted from OpenCV to Filament, so
        // this offset must be negative here. Include the model's below-zero base
        // to land its lowest vertex exactly on the estimated ground plane.
        private const val MARKER_HEIGHT_METERS = 1.524f
        private const val GROUND_SEATING_METERS = 0.50f
        private const val TREE_GROUND_OFFSET_FROM_MARKER_METERS =
            -(MARKER_HEIGHT_METERS + GROUND_SEATING_METERS) +
                TREE_MODEL_MIN_Y * TREE_DISPLAY_SCALE

        // Calibrated against the user's physical 3 m wall measurement. CameraX's
        // preview/analysis transform currently renders row translations at ~50%.
        private const val HORIZONTAL_DISTANCE_CALIBRATION = 2f
        private const val NEAR_PLANE = 0.05f
        private const val FAR_PLANE = 100.0f
        private const val MATRIX_ELEMENT_COUNT = 16
        private const val TAG = "TreeRenderer"
    }
}
