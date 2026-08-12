package com.example.greentracecapstone

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.example.greentracecapstone.ar.camera.CameraManager
import com.example.greentracecapstone.ar.detection.MarkerDetectionPipeline
import com.example.greentracecapstone.ar.detection.OpenCVInitializer
import com.example.greentracecapstone.ar.placement.PlacementError
import com.example.greentracecapstone.ar.placement.PlacementResult
import com.example.greentracecapstone.ar.placement.TreePlacementManager
import com.example.greentracecapstone.ar.rendering.TreeRenderer
import com.example.greentracecapstone.ar.species.SpeciesManager
import com.google.android.material.button.MaterialButton
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.textfield.MaterialAutoCompleteTextView
import android.util.Log
import java.util.Locale

class AugmentedRealityActivity : AppCompatActivity() {

    private lateinit var markerStatusText: TextView
    private lateinit var modeInstructionsText: TextView
    private lateinit var distanceText: TextView
    private lateinit var arModeDropdown: MaterialAutoCompleteTextView
    private lateinit var speciesDropdown: MaterialAutoCompleteTextView
    private lateinit var btnPlaceFirstTree: MaterialButton
    private lateinit var btnNextTree: MaterialButton
    private lateinit var btnReset: MaterialButton
    private lateinit var cameraPreviewContainer: FrameLayout

    private val speciesManager = SpeciesManager()
    private val treePlacementManager = TreePlacementManager()
    private lateinit var cameraManager: CameraManager
    private lateinit var markerDetectionPipeline: MarkerDetectionPipeline
    private lateinit var treeRenderer: TreeRenderer

    private var currentSpeciesName = speciesManager.getDefaultSpecies().displayName
    private var arMode = ArMode.WITHOUT_EXISTING_TREE
    private var cameraStarted = false
    private var permissionDenied = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_augmented_reality)

        if (!OpenCVInitializer.init()) {
            Toast.makeText(this, R.string.ar_opencv_init_failed, Toast.LENGTH_LONG).show()
        }

        markerStatusText = findViewById(R.id.tvMarkerStatus)
        modeInstructionsText = findViewById(R.id.tvModeInstructions)
        distanceText = findViewById(R.id.tvDistanceValue)
        arModeDropdown = findViewById(R.id.dropdownArMode)
        speciesDropdown = findViewById(R.id.dropdownSpecies)
        btnPlaceFirstTree = findViewById(R.id.btnPlaceFirstTree)
        btnNextTree = findViewById(R.id.btnNextTree)
        btnReset = findViewById(R.id.btnReset)
        cameraPreviewContainer = findViewById(R.id.cameraPreviewContainer)

        markerDetectionPipeline = MarkerDetectionPipeline { isVisible, placementPose ->
            updateMarkerStatus(isVisible)
            treePlacementManager.updateMarkerPose(placementPose)
            refreshPlacementUi()
            updateTreeRenderer()
        }

        treeRenderer = TreeRenderer(this, cameraPreviewContainer)
        treeRenderer.attachMarkerPipeline(markerDetectionPipeline)
        if (!treeRenderer.loadTreeModel()) {
            Toast.makeText(this, R.string.ar_tree_model_missing, Toast.LENGTH_LONG).show()
        }

        cameraManager = CameraManager(this, this)
        cameraManager.setFrameListener(markerDetectionPipeline)

        treePlacementManager.updateSpecies(currentSpeciesName)
        treePlacementManager.updateSpacing(
            speciesManager.getPlantingDistanceMeters(currentSpeciesName)
        )

        setupUI()
        setupBottomControls()

        if (!hasCameraPermission()) {
            permissionDenied = false
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.CAMERA),
                REQUEST_CAMERA_PERMISSION
            )
        }
    }

    override fun onResume() {
        super.onResume()
        updateTreeRenderer()
        if (hasCameraPermission() && !cameraStarted) {
            startCamera()
        }
    }

    private fun setupUI() {
        findViewById<ImageButton>(R.id.btnBack).setOnClickListener { finish() }

        setupArModeDropdown()
        setupSpeciesDropdown()
        updateDistanceDisplay()
        updateMarkerStatus(false)

        btnPlaceFirstTree.setOnClickListener { onPlaceFirstTree() }
        btnNextTree.setOnClickListener { onNextTree() }
        btnReset.setOnClickListener { onReset() }
    }

    private fun setupBottomControls() {
        val controlsSheet = findViewById<android.view.View>(R.id.bottomControlsSheet)
        val behavior = BottomSheetBehavior.from(controlsSheet).apply {
            isHideable = false
            skipCollapsed = false
            isDraggable = true
            state = BottomSheetBehavior.STATE_EXPANDED
        }
        findViewById<android.view.View>(R.id.bottomSheetHandle).setOnClickListener {
            behavior.state = if (behavior.state == BottomSheetBehavior.STATE_EXPANDED) {
                BottomSheetBehavior.STATE_COLLAPSED
            } else {
                BottomSheetBehavior.STATE_EXPANDED
            }
        }
    }

    private fun setupArModeDropdown() {
        val modeLabels = listOf(
            getString(R.string.ar_mode_without_tree),
            getString(R.string.ar_mode_existing_tree)
        )
        arModeDropdown.setAdapter(
            ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, modeLabels)
        )
        arModeDropdown.setText(modeLabels.first(), false)
        updateModeInstructions()
        arModeDropdown.setOnItemClickListener { _, _, position, _ ->
            arMode = if (position == 1) {
                ArMode.EXISTING_TREE
            } else {
                ArMode.WITHOUT_EXISTING_TREE
            }
            treePlacementManager.reset()
            btnPlaceFirstTree.setText(
                if (arMode == ArMode.EXISTING_TREE) {
                    R.string.use_existing_tree_as_base
                } else {
                    R.string.place_first_tree
                }
            )
            updateModeInstructions()
            refreshPlacementUi()
            updateTreeRenderer()
        }
    }

    private fun updateModeInstructions() {
        modeInstructionsText.setText(
            if (arMode == ArMode.EXISTING_TREE) {
                R.string.ar_existing_tree_instructions
            } else {
                R.string.ar_no_tree_instructions
            }
        )
    }

    private fun setupSpeciesDropdown() {
        val speciesNames = speciesManager.getDisplayNames()
        speciesDropdown.setAdapter(
            ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, speciesNames)
        )
        speciesDropdown.setText(currentSpeciesName, false)
        speciesDropdown.setOnItemClickListener { _, _, position, _ ->
            currentSpeciesName = speciesNames[position]
            val spacing = speciesManager.getPlantingDistanceMeters(currentSpeciesName)
            treePlacementManager.updateSpecies(currentSpeciesName)
            treePlacementManager.updateSpacing(spacing)
            treePlacementManager.reset()
            updateDistanceDisplay()
            refreshPlacementUi()
            updateTreeRenderer()
        }
    }

    private fun startCamera() {
        if (cameraStarted) return
        cameraManager.bind(cameraPreviewContainer)
        cameraStarted = true
    }

    private fun onPlaceFirstTree() {
        when (val result = treePlacementManager.placeFirstTree()) {
            is PlacementResult.Success -> {
                refreshPlacementUi()
                updateTreeRenderer()
            }
            is PlacementResult.Error -> showPlacementError(result.reason)
        }
    }

    private fun onNextTree() {
        when (val result = treePlacementManager.placeNextTree()) {
            is PlacementResult.Success -> {
                refreshPlacementUi()
                updateTreeRenderer()
            }
            is PlacementResult.Error -> showPlacementError(result.reason)
        }
    }

    private fun onReset() {
        treePlacementManager.reset()
        refreshPlacementUi()
        updateTreeRenderer()
    }

    private fun updateTreeRenderer() {
        val trees = treePlacementManager.getState().trees
        val virtualTrees = if (arMode == ArMode.EXISTING_TREE) trees.drop(1) else trees
        // A full-size nearby tree can physically occlude every later position.
        // Keep all placements in state, but render the newest one as the active guide.
        treeRenderer.updatePlacedTrees(virtualTrees.takeLast(1))
    }

    private fun showPlacementError(reason: PlacementError) {
        val message = when (reason) {
            PlacementError.NO_MARKER -> getString(R.string.ar_marker_searching)
            PlacementError.ALREADY_PLACED -> "Trees are already placed. Use Next Tree or Reset."
            PlacementError.NO_TREES_TO_EXTEND -> "Place the first tree before adding more."
        }
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    private fun updateDistanceDisplay() {
        val distanceMeters = speciesManager.getPlantingDistanceMeters(currentSpeciesName)
        distanceText.text = String.format(Locale.US, "%.0f m", distanceMeters)
    }

    private fun updateMarkerStatus(detected: Boolean) {
        markerStatusText.text = getString(
            if (detected) R.string.ar_marker_detected else R.string.ar_marker_searching
        )
    }

    private fun refreshPlacementUi() {
        val state = treePlacementManager.getState()
        btnPlaceFirstTree.isEnabled = state.canPlaceFirst
        btnNextTree.isEnabled = state.canPlaceNext
        btnReset.isEnabled = state.treeCount > 0
    }

    private fun hasCameraPermission(): Boolean {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        when {
            requestCode == REQUEST_CAMERA_PERMISSION &&
                grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED -> {
                startCamera()
            }
            requestCode == REQUEST_CAMERA_PERMISSION -> {
                Toast.makeText(this, R.string.ar_camera_permission_required, Toast.LENGTH_LONG).show()
                finish()
            }
        }
    }

    override fun onDestroy() {
        try {
            markerDetectionPipeline.release()
            cameraManager.shutdown()
            treeRenderer.destroy()
        } catch (e: Exception) {
            Log.e(TAG, "Error during cleanup", e)
        }
        super.onDestroy()
    }

    companion object {
        private const val REQUEST_CAMERA_PERMISSION = 42
        private const val TAG = "AugmentedRealityActivity"
    }

    private enum class ArMode {
        WITHOUT_EXISTING_TREE,
        EXISTING_TREE
    }
}
