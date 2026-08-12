package com.example.greentracecapstone

import java.io.Serializable
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable as KotlinSerializable

@KotlinSerializable
data class TreeSpecies(
    val name: String,
    @SerialName("scientific_name")
    val scientificName: String,
    val description: String = "",
    val importance: String = "",
    @SerialName("fun_fact")
    val funFact: String = "",
    @SerialName("image_url")
    val imageUrl: String = "",
    val category: String = ""
) : Serializable
