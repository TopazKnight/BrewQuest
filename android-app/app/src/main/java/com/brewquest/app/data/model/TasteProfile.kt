package com.brewquest.app.data.model

import com.google.gson.annotations.SerializedName

data class TasteProfile(
    @SerializedName("preferredDrinks")
    val preferredDrinks: List<String> = listOf("Ceremonial Matcha"),
    @SerializedName("sweetnessLevel")
    val sweetnessLevel: Int = 50,
    @SerializedName("maxBudgetIdr")
    val maxBudgetIdr: Int = 55_000,
    @SerializedName("vibePreference")
    val vibePreference: String = "Quiet WFC"
)
