package com.example.greentracecapstone.ar.placement

import com.example.greentracecapstone.ar.model.MarkerPose
import com.example.greentracecapstone.ar.model.Vector3
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class TreePlacementManagerTest {

    private lateinit var manager: TreePlacementManager

    private val markerPose = MarkerPose(
        position = Vector3(1f, 0f, 2f),
        rightAxis = Vector3(1f, 0f, 0f)
    )

    @Before
    fun setUp() {
        manager = TreePlacementManager()
        manager.updateSpacing(3f)
        manager.updateSpecies("Narra")
    }

    @Test
    fun placeFirstTree_withoutMarker_returnsError() {
        val result = manager.placeFirstTree()
        assertTrue(result is PlacementResult.Error)
        assertEquals(PlacementError.NO_MARKER, (result as PlacementResult.Error).reason)
    }

    @Test
    fun placeFirstTree_placesOnlyBaseTree() {
        manager.updateMarkerPose(markerPose)

        val result = manager.placeFirstTree()
        assertTrue(result is PlacementResult.Success)

        val state = manager.getState()
        assertEquals(1, state.treeCount)
        assertEquals(1f, state.trees[0].position.x, 0.0001f)
    }

    @Test
    fun placeNextTree_extendsRow() {
        manager.updateMarkerPose(markerPose)
        manager.placeFirstTree()

        val result = manager.placeNextTree()
        assertTrue(result is PlacementResult.Success)
        assertEquals(2, manager.getState().treeCount)
        assertEquals(4f, manager.getState().trees[1].position.x, 0.0001f)
    }

    @Test
    fun reset_clearsAllTrees() {
        manager.updateMarkerPose(markerPose)
        manager.placeFirstTree()

        val state = manager.reset()
        assertEquals(0, state.treeCount)
        assertTrue(state.canPlaceFirst)
    }
}
