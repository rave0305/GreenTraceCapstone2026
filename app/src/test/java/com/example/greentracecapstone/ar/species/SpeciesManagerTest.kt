package com.example.greentracecapstone.ar.species

import org.junit.Assert.assertEquals
import org.junit.Test

class SpeciesManagerTest {

    private val manager = SpeciesManager()

    @Test
    fun narra_hasThreeMeterSpacing() {
        assertEquals(3f, manager.getPlantingDistanceMeters("Narra"), 0.0001f)
    }

    @Test
    fun mahogany_hasFiveMeterSpacing() {
        assertEquals(5f, manager.getPlantingDistanceMeters("Mahogany"), 0.0001f)
    }

    @Test
    fun unknownSpecies_fallsBackToDefault() {
        assertEquals(
            manager.getDefaultSpecies().plantingDistanceMeters,
            manager.getPlantingDistanceMeters("Unknown"),
            0.0001f
        )
    }

    @Test
    fun allSpecies_areAvailable() {
        assertEquals(5, manager.getAllSpecies().size)
    }
}
