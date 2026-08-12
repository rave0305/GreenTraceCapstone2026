package com.example.greentracecapstone.ar.species

/**
 * Lookup for species-specific planting distances.
 *
 * Pure Kotlin — no Android dependencies so the same rules can be reused on web.
 */
class SpeciesManager {

    private val speciesByName: LinkedHashMap<String, ArTreeSpecies> = linkedMapOf(
        "Narra" to ArTreeSpecies("Narra", 3f),
        "Mahogany" to ArTreeSpecies("Mahogany", 5f),
        "Lauan" to ArTreeSpecies("Lauan", 4f),
        "Apitong" to ArTreeSpecies("Apitong", 4f),
        "Fire Tree" to ArTreeSpecies("Fire Tree", 6f)
    )

    fun getAllSpecies(): List<ArTreeSpecies> = speciesByName.values.toList()

    fun getDisplayNames(): List<String> = speciesByName.keys.toList()

    fun getDefaultSpecies(): ArTreeSpecies = speciesByName.values.first()

    fun getSpecies(displayName: String): ArTreeSpecies? = speciesByName[displayName]

    fun getPlantingDistanceMeters(displayName: String): Float {
        return getSpecies(displayName)?.plantingDistanceMeters
            ?: getDefaultSpecies().plantingDistanceMeters
    }
}
