package com.ivantorbey.ecran.domain

import kotlinx.serialization.Serializable

/** A town whose weather is shown. */
@Serializable
data class Place(
    val name: String,
    val latitude: Double,
    val longitude: Double,
    /** Tells towns of the same name apart, e.g. "Haute-Savoie, France". */
    val details: String = "",
) {
    companion object {
        /** Home, and the default choice. Trains and sea temperature always stay here. */
        val GolfeJuan = Place("Golfe-Juan", 43.57, 7.07, "Alpes-Maritimes, France")
    }
}
